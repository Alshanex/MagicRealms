package net.alshanex.magic_realms.entity.marcus;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.alshanex.magic_realms.entity.chimera.ChimeraEntity;
import net.alshanex.magic_realms.registry.MRSpellRegistry;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.alshanex.magic_realms.entity.humans.AbstractMercenaryEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Phase-aware combat goal for Marcus, tailored to his Ice Coat + Blizzard (Phase 1),
 * Tupilaq command & Blood/Ice mix (Phase 2), and relentless Blood Frenzy (Phase 3).
 */
public class MarcusCombatGoal extends Goal {
    private final MarcusEntity marcus;
    private final Map<AbstractSpell, Integer> spellCooldowns = new HashMap<>();

    private LivingEntity target;
    private int seeTime = 0;
    private int castDelay = 30;
    private int strafeTime = 0;
    private boolean strafingClockwise = false;
    private int fleeCooldown = 0;

    public MarcusCombatGoal(MarcusEntity marcus) {
        this.marcus = marcus;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!isCombatActive()) return false;
        LivingEntity currentTarget = marcus.getTarget();
        if (currentTarget != null && currentTarget.isAlive()) {
            this.target = currentTarget;
            return true;
        }
        return false;
    }

    @Override
    public boolean canContinueToUse() {
        return isCombatActive() && this.target != null && this.target.isAlive() && canUse();
    }

    private boolean isCombatActive() {
        return marcus.getIntroState() == MarcusEntity.INTRO_ACTIVE
                && !marcus.isTransitioning()
                && !marcus.isSummoningBlizzard()
                && !marcus.isStunned()
                && !marcus.isDying();
    }

    @Override
    public void start() {
        super.start();
        marcus.setAggressive(true);
        this.castDelay = 20;
    }

    @Override
    public void stop() {
        super.stop();
        this.target = null;
        this.seeTime = 0;
        marcus.setAggressive(false);
        marcus.getNavigation().stop();
        marcus.getMoveControl().strafe(0, 0);
        if (marcus.isCasting()) {
            marcus.cancelCast();
        }
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (target == null) return;

        tickCooldowns();
        if (fleeCooldown > 0) fleeCooldown--;

        double distSqr = marcus.distanceToSqr(target);
        boolean hasLos = marcus.getSensing().hasLineOfSight(target);
        seeTime = hasLos ? Math.min(seeTime + 1, 60) : Math.max(seeTime - 1, -60);

        marcus.getLookControl().setLookAt(target, 35.0f, 35.0f);
        handleMovement(distSqr, hasLos);
        handleSpellcasting(distSqr);
    }

    private void tickCooldowns() {
        if (spellCooldowns.isEmpty()) return;
        Iterator<Map.Entry<AbstractSpell, Integer>> it = spellCooldowns.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<AbstractSpell, Integer> entry = it.next();
            int next = entry.getValue() - 1;
            if (next <= 0) {
                it.remove();
            } else {
                entry.setValue(next);
            }
        }
    }

    private void handleMovement(double distSqr, boolean hasLos) {
        int phase = marcus.getPhase();
        double dist = Math.sqrt(distSqr);
        double speedMod = marcus.isCasting() ? 0.65 : 1.05;

        double minRange;
        double maxRange;
        boolean shouldKite = true;

        if (phase == 1) {
            if (marcus.isBlizzardActive()) {
                // During Blizzard, Marcus presses into Freeze Aura range (8 blocks) while faster
                minRange = 3.5;
                maxRange = 8.5;
                speedMod *= 1.15;
            } else {
                minRange = 5.5;
                maxRange = 14.0;
            }
        } else if (phase == 2) {
            int aliveTupilaqs = marcus.countAliveTupilaqs();
            // Stay behind Tupilaqs when pack is healthy; kite harder if exposed
            minRange = aliveTupilaqs >= 2 ? 7.0 : 8.5;
            maxRange = 15.0;
        } else {
            // Phase 3 Frenzy: relentless pursuit, no kiting
            minRange = 0.0;
            maxRange = 9.0;
            shouldKite = false;
            speedMod *= 1.25;
        }

        if (shouldKite && dist < minRange && !marcus.isCasting() && fleeCooldown <= 0) {
            Vec3 flee = DefaultRandomPos.getPosAway(marcus, 10, 4, target.position());
            if (flee != null) {
                marcus.getNavigation().moveTo(flee.x, flee.y, flee.z, speedMod * 1.25);
                fleeCooldown = 25;
                return;
            }
        }

        if (dist > maxRange || !hasLos) {
            if (marcus.tickCount % 5 == 0) {
                marcus.getNavigation().moveTo(target, speedMod);
            }
            return;
        }

        marcus.getNavigation().stop();
        if (++strafeTime > 25) {
            if (marcus.getRandom().nextFloat() < 0.25f) {
                strafingClockwise = !strafingClockwise;
                strafeTime = 0;
            }
        }
        float forward = 0.0f;
        if (dist > maxRange * 0.85) {
            forward = 0.35f;
        } else if (shouldKite && dist < minRange + 1.5) {
            forward = -0.4f;
        }
        float strafe = (strafingClockwise ? 1.0f : -1.0f) * (float) (0.55 * speedMod);
        marcus.getMoveControl().strafe(forward, strafe);
    }

    private void handleSpellcasting(double distSqr) {
        if (marcus.isCasting()) {
            var casting = MagicData.getPlayerMagicData(marcus).getCastingSpell();
            if (casting != null && (target.isDeadOrDying() || casting.getSpell().shouldAIStopCasting(casting.getLevel(), marcus, target))) {
                marcus.cancelCast();
            }
            return;
        }

        if (seeTime < -40) return;

        if (castDelay > 0) {
            castDelay--;
            return;
        }

        if (marcus.getPhase() == 1 && marcus.isBlizzardActive()
                && marcus.getCloneSummonCooldown() <= 0
                && marcus.countAliveIceClones() < 2
                && marcus.summonIceClone()) {
            castDelay = 24;
            return;
        }

        double dist = Math.sqrt(distSqr);
        AbstractSpell chosen = chooseSpellForPhase(marcus.getPhase(), dist);
        if (chosen != null) {
            int level = getSpellLevelForPhase(marcus.getPhase());
            marcus.initiateCastSpell(chosen, level);
            spellCooldowns.put(chosen, getInternalCooldown(chosen, marcus.getPhase()));
            castDelay = getNextCastDelay(marcus.getPhase());
        } else {
            castDelay = 15;
        }
    }

    private AbstractSpell chooseSpellForPhase(int phase, double dist) {
        int nearbyHostiles = countNearbyHostiles(5.5);

        if (phase == 1) {
            if ((dist <= 5.2 || nearbyHostiles >= 1) && isReady(MRSpellRegistry.SPIKE_BARRAGE.get())) {
                return MRSpellRegistry.SPIKE_BARRAGE.get();
            }
            List<AbstractSpell> candidates = new ArrayList<>();
            addIfReady(candidates, MRSpellRegistry.GLACIER_BREAKDOWN.get());
            if (nearbyHostiles >= 2 && isReady(MRSpellRegistry.GLACIER_BREAKDOWN.get())) {
                return MRSpellRegistry.GLACIER_BREAKDOWN.get();
            }
            addIfReady(candidates, MRSpellRegistry.ICE_SNAKE.get());
            addIfReady(candidates, MRSpellRegistry.ICE_SPIKE.get());
            return pickRandomOrFallback(candidates, MRSpellRegistry.ICE_SPIKE.get());
        }

        if (phase == 2) {
            // 1. Punish close players or swarming minions with Blood Wave
            if ((dist <= 5.5 || nearbyHostiles >= 1) && isReady(MRSpellRegistry.BLOOD_WAVE.get())) {
                return MRSpellRegistry.BLOOD_WAVE.get();
            }
            // 2. Reassemble downed Tupilaqs to maintain damage reduction
            if (marcus.hasDownedTupilaqs()
                    && marcus.getHealth() > marcus.getMaxHealth() * 0.18f
                    && isReady(MRSpellRegistry.AWAKENING.get())) {
                return MRSpellRegistry.AWAKENING.get();
            }
            // 3. Empower active Tupilaqs with Blood Transfusion
            int aliveTupilaqs = marcus.countAliveTupilaqs();
            if (aliveTupilaqs >= 2
                    && marcus.getHealth() > marcus.getMaxHealth() * 0.25f
                    && isReady(MRSpellRegistry.BLOOD_TRANSFUSION.get())
                    && hasUnbuffedTupilaq()) {
                return MRSpellRegistry.BLOOD_TRANSFUSION.get();
            }
            // 4. Offensive Blood + Ice mix (prefer AoE Glacier Breakdown when enemies cluster)
            List<AbstractSpell> candidates = new ArrayList<>();
            if (nearbyHostiles >= 2 && isReady(MRSpellRegistry.BLOODY_GLACIER_BREAKDOWN.get())) {
                return MRSpellRegistry.BLOODY_GLACIER_BREAKDOWN.get();
            }
            addIfReady(candidates, MRSpellRegistry.BLOODY_GLACIER_BREAKDOWN.get());
            addIfReady(candidates, MRSpellRegistry.BLOODY_ICE_SPIKE.get());
            addIfReady(candidates, MRSpellRegistry.BLOOD_SAMPLE.get());
            addIfReady(candidates, MRSpellRegistry.ICE_SNAKE.get());
            addIfReady(candidates, MRSpellRegistry.ICE_SPIKE.get());
            return pickRandomOrFallback(candidates, MRSpellRegistry.BLOODY_ICE_SPIKE.get());
        }

        // Phase 3 Frenzy
        if ((dist <= 5.5 || nearbyHostiles >= 1) && isReady(MRSpellRegistry.BLOOD_WAVE.get())) {
            return MRSpellRegistry.BLOOD_WAVE.get();
        }
        List<AbstractSpell> candidates = new ArrayList<>();
        addIfReady(candidates, MRSpellRegistry.BLOODY_ICE_SERPENT.get());
        addIfReady(candidates, MRSpellRegistry.BLOODY_GLACIER_BREAKDOWN.get());
        addIfReady(candidates, MRSpellRegistry.BLOODY_ICE_SPIKE.get());
        addIfReady(candidates, MRSpellRegistry.BLOOD_SAMPLE.get());
        return pickRandomOrFallback(candidates, MRSpellRegistry.BLOODY_ICE_SPIKE.get());
    }

    private int countNearbyHostiles(double radius) {
        return marcus.level().getEntitiesOfClass(LivingEntity.class, marcus.getBoundingBox().inflate(radius),
                e -> e != marcus && e.isAlive()
                        && !(e instanceof Player p && (p.isCreative() || p.isSpectator()))
                        && !(e instanceof MarcusEntity)
                        && !(e instanceof MarcusIceCloneEntity)
                        && !(e instanceof ChimeraEntity c && marcus.getUUID().equals(c.getMasterUUID().orElse(null)) && !c.hasBetrayedMaster())
                        && !(e instanceof AbstractMercenaryEntity merc && merc.isStunned())
        ).size();
    }

    private boolean isReady(AbstractSpell spell) {
        return spellCooldowns.getOrDefault(spell, 0) <= 0;
    }

    private void addIfReady(List<AbstractSpell> list, AbstractSpell spell) {
        if (isReady(spell)) {
            list.add(spell);
        }
    }

    private AbstractSpell pickRandomOrFallback(List<AbstractSpell> list, AbstractSpell fallback) {
        if (list.isEmpty()) return fallback;
        return list.get(marcus.getRandom().nextInt(list.size()));
    }

    private boolean hasUnbuffedTupilaq() {
        int activeTransfusions = 0;
        boolean hasUnbuffed = false;
        for (ChimeraEntity c : marcus.getOwnedTupilaqs()) {
            if (c.isAlive() && !c.isDowned() && !c.isScattering()) {
                if (c.isBloodTransfusionActive()) {
                    activeTransfusions++;
                } else {
                    hasUnbuffed = true;
                }
            }
        }
        return activeTransfusions < 2 && hasUnbuffed;
    }

    private int getSpellLevelForPhase(int phase) {
        return switch (phase) {
            case 1 -> 2 + marcus.getRandom().nextInt(2); // 2-3
            case 2 -> 3 + marcus.getRandom().nextInt(2); // 3-4
            default -> 4 + marcus.getRandom().nextInt(2); // 4-5
        };
    }

    private int getInternalCooldown(AbstractSpell spell, int phase) {
        if (spell == MRSpellRegistry.BLOOD_TRANSFUSION.get()) return 440;
        if (spell == MRSpellRegistry.AWAKENING.get()) return 140;
        if (spell == MRSpellRegistry.BLOOD_WAVE.get() || spell == MRSpellRegistry.SPIKE_BARRAGE.get()) return 110;
        if (spell == MRSpellRegistry.GLACIER_BREAKDOWN.get() || spell == MRSpellRegistry.BLOODY_GLACIER_BREAKDOWN.get()) {
            return phase == 3 ? 70 : 110;
        }
        if (spell == MRSpellRegistry.BLOODY_ICE_SERPENT.get()) return 80;
        return phase == 3 ? 45 : 65;
    }

    private int getNextCastDelay(int phase) {
        if (phase == 1) {
            return marcus.isBlizzardActive()
                    ? Mth.nextInt(marcus.getRandom(), 28, 46)
                    : Mth.nextInt(marcus.getRandom(), 42, 68);
        }
        if (phase == 2) {
            return Mth.nextInt(marcus.getRandom(), 40, 65);
        }
        return Mth.nextInt(marcus.getRandom(), 18, 34);
    }
}
