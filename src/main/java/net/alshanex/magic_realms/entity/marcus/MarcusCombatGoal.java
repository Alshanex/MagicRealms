package net.alshanex.magic_realms.entity.marcus;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.capabilities.magic.MagicManager;
import io.redspace.ironsspellbooks.util.ParticleHelper;
import net.alshanex.magic_realms.entity.chimera.ChimeraEntity;
import net.alshanex.magic_realms.entity.humans.AbstractMercenaryEntity;
import net.alshanex.magic_realms.registry.MRSpellRegistry;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Phase-aware combat goal for Marcus, tailored to his Ice Coat + Blizzard (Phase 1),
 * Tupilaq command & Blood/Ice mix (Phase 2), and relentless Blood Frenzy (Phase 3).
 * Scales attack cadency with enemy count, weaves/dashes dynamically, and picks spells situationally.
 */
public class MarcusCombatGoal extends Goal {
    private static final double ARENA_MIN_X = -13.5;
    private static final double ARENA_MAX_X = 13.5;
    private static final double ARENA_MIN_Z = -14.5;
    private static final double ARENA_MAX_Z = 16.5;

    private final MarcusEntity marcus;
    private final Map<AbstractSpell, Integer> spellCooldowns = new HashMap<>();

    private LivingEntity target;
    private UUID lastTargetUuid;
    private int seeTime = 0;
    private int castDelay = 20;
    private int strafeTime = 0;
    private boolean strafingClockwise = false;
    private int fleeCooldown = 0;
    private int dashCooldown = 0;
    private int weaveForwardTicks = 0;
    private float weaveForwardDir = 0.0f;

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
        this.castDelay = 12;
        this.lastTargetUuid = target != null ? target.getUUID() : null;
    }

    @Override
    public void stop() {
        super.stop();
        this.target = null;
        this.lastTargetUuid = null;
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

        // Smoothly handle retargeting so Marcus doesn't stall staring around
        if (!target.getUUID().equals(lastTargetUuid)) {
            lastTargetUuid = target.getUUID();
            seeTime = Math.max(0, seeTime);
            castDelay = Math.min(castDelay, 10);
        }

        int activeEnemies = countActiveEnemies();
        tickCooldowns(activeEnemies >= 3 ? 2 : 1);
        if (fleeCooldown > 0) fleeCooldown--;
        if (dashCooldown > 0) dashCooldown--;

        double distSqr = marcus.distanceToSqr(target);
        boolean hasLos = marcus.getSensing().hasLineOfSight(target);
        seeTime = hasLos ? Math.min(seeTime + 2, 60) : Math.max(seeTime - 1, -60);

        marcus.getLookControl().setLookAt(target, 45.0f, 45.0f);
        handleMovement(distSqr, hasLos, activeEnemies);
        handleSpellcasting(distSqr, hasLos, activeEnemies);
    }

    private void tickCooldowns(int step) {
        if (spellCooldowns.isEmpty()) return;
        Iterator<Map.Entry<AbstractSpell, Integer>> it = spellCooldowns.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<AbstractSpell, Integer> entry = it.next();
            int next = entry.getValue() - step;
            if (next <= 0) {
                it.remove();
            } else {
                entry.setValue(next);
            }
        }
    }

    private void handleMovement(double distSqr, boolean hasLos, int activeEnemies) {
        int phase = marcus.getPhase();
        double dist = Math.sqrt(distSqr);
        double speedMod = marcus.isCasting() ? 0.85 : 1.15;

        double minRange;
        double maxRange;
        boolean shouldKite = true;

        if (phase == 1) {
            if (marcus.isBlizzardActive()) {
                minRange = 3.5;
                maxRange = 9.0;
                speedMod *= 1.15;
            } else {
                minRange = 5.0;
                maxRange = 13.5;
            }
        } else if (phase == 2) {
            int aliveTupilaqs = marcus.countAliveTupilaqs();
            minRange = aliveTupilaqs >= 2 ? 6.5 : 8.0;
            maxRange = 14.5;
        } else {
            minRange = 0.0;
            maxRange = 8.5;
            shouldKite = false;
            speedMod *= 1.25;
        }

        // Tactical dash when crowded in melee or pressed too close while kiting
        int closeThreats = countNearbyHostiles(marcus.position(), 4.8);
        if (shouldKite && !marcus.isCasting() && dashCooldown <= 0 && (closeThreats >= 2 || dist < minRange - 0.5)) {
            if (tryTacticalDash(target.position())) {
                dashCooldown = Math.max(45, 75 - activeEnemies * 5);
                return;
            }
        }

        if (shouldKite && dist < minRange && !marcus.isCasting() && fleeCooldown <= 0) {
            Vec3 flee = DefaultRandomPos.getPosAway(marcus, 10, 4, target.position());
            if (flee != null) {
                double fx = Mth.clamp(flee.x, ARENA_MIN_X, ARENA_MAX_X);
                double fz = Mth.clamp(flee.z, ARENA_MIN_Z, ARENA_MAX_Z);
                marcus.getNavigation().moveTo(fx, Math.max(64.0, flee.y), fz, speedMod * 1.25);
                fleeCooldown = 20;
                return;
            }
        }

        if (dist > maxRange || !hasLos) {
            if (marcus.tickCount % 4 == 0) {
                marcus.getNavigation().moveTo(target, speedMod);
            }
            return;
        }

        marcus.getNavigation().stop();
        if (++strafeTime > 16) {
            if (marcus.getRandom().nextFloat() < 0.38f) {
                strafingClockwise = !strafingClockwise;
                strafeTime = 0;
            }
        }
        if (--weaveForwardTicks <= 0) {
            weaveForwardTicks = 12 + marcus.getRandom().nextInt(14);
            weaveForwardDir = (marcus.getRandom().nextFloat() - 0.45f) * 0.55f;
        }

        float forward = weaveForwardDir;
        if (dist > maxRange * 0.85) {
            forward = 0.45f;
        } else if (shouldKite && dist < minRange + 1.5) {
            forward = -0.45f;
        } else if (phase == 3 && dist > 4.0) {
            forward = 0.55f;
        }
        float strafe = (strafingClockwise ? 1.0f : -1.0f) * (float) (0.68 * speedMod);
        marcus.getMoveControl().strafe(forward, strafe);
    }

    private boolean tryTacticalDash(Vec3 threatPos) {
        double dx = marcus.getX() - threatPos.x;
        double dz = marcus.getZ() - threatPos.z;
        double len = Math.sqrt(dx * dx + dz * dz);
        double baseAngle = len > 0.05 ? Math.atan2(dz, dx) : marcus.getRandom().nextDouble() * Math.PI * 2.0;
        double sideOffset = (marcus.getRandom().nextBoolean() ? 1.0 : -1.0) * (0.4 + marcus.getRandom().nextDouble() * 0.5);
        double angle = baseAngle + sideOffset;

        double destX = Mth.clamp(marcus.getX() + Math.cos(angle) * 5.5, ARENA_MIN_X, ARENA_MAX_X);
        double destZ = Mth.clamp(marcus.getZ() + Math.sin(angle) * 5.5, ARENA_MIN_Z, ARENA_MAX_Z);
        double moveX = destX - marcus.getX();
        double moveZ = destZ - marcus.getZ();
        double moveLen = Math.sqrt(moveX * moveX + moveZ * moveZ);
        if (moveLen < 1.5) return false;

        marcus.setDeltaMovement(
                (moveX / moveLen) * 0.78,
                0.24,
                (moveZ / moveLen) * 0.78
        );
        marcus.getNavigation().moveTo(destX, Math.max(64.0, marcus.getY()), destZ, 1.35);
        if (marcus.level() instanceof ServerLevel sl) {
            MagicManager.spawnParticles(sl, ParticleHelper.SNOWFLAKE,
                    marcus.getX(), marcus.getY() + 0.8, marcus.getZ(), 10, 0.4, 0.4, 0.4, 0.08, false);
        }
        return true;
    }

    private void handleSpellcasting(double distSqr, boolean hasLos, int activeEnemies) {
        if (marcus.isCasting()) {
            var casting = MagicData.getPlayerMagicData(marcus).getCastingSpell();
            if (casting != null && (target.isDeadOrDying() || casting.getSpell().shouldAIStopCasting(casting.getLevel(), marcus, target))) {
                marcus.cancelCast();
            }
            return;
        }

        if (castDelay > 0) {
            castDelay--;
            return;
        }

        if (marcus.getPhase() == 1 && marcus.isBlizzardActive()
                && marcus.getCloneSummonCooldown() <= 0
                && marcus.countAliveIceClones() < 2
                && marcus.summonIceClone()) {
            castDelay = 16;
            return;
        }

        double dist = Math.sqrt(distSqr);
        AbstractSpell chosen = chooseSpellForPhase(marcus.getPhase(), dist, hasLos);
        if (chosen != null) {
            int level = getSpellLevelForPhase(marcus.getPhase());
            marcus.initiateCastSpell(chosen, level);
            spellCooldowns.put(chosen, getInternalCooldown(chosen, marcus.getPhase(), activeEnemies));
            castDelay = getNextCastDelay(marcus.getPhase(), activeEnemies);
        } else {
            castDelay = 8;
        }
    }

    private AbstractSpell chooseSpellForPhase(int phase, double dist, boolean hasLos) {
        int nearbyHostiles = countNearbyHostiles(marcus.position(), 5.5);
        int clusterNearTarget = countNearbyHostiles(target.position(), 4.5);

        if (phase == 1) {
            // Punish close-range crowding with Spike Barrage
            if ((dist <= 5.2 || nearbyHostiles >= 1) && isReady(MRSpellRegistry.SPIKE_BARRAGE.get())) {
                return MRSpellRegistry.SPIKE_BARRAGE.get();
            }
            // Drop Glacier Breakdown on clustered enemies or behind-cover targets
            if ((clusterNearTarget >= 2 || !hasLos) && isReady(MRSpellRegistry.GLACIER_BREAKDOWN.get())) {
                return MRSpellRegistry.GLACIER_BREAKDOWN.get();
            }
            // Long-range kiting target: Ice Snake chases well
            if (dist >= 9.0 && isReady(MRSpellRegistry.ICE_SNAKE.get())) {
                return MRSpellRegistry.ICE_SNAKE.get();
            }
            List<AbstractSpell> candidates = new ArrayList<>();
            addIfReady(candidates, MRSpellRegistry.GLACIER_BREAKDOWN.get());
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
            // 4. Prioritize AoE on clusters or cover, Blood Sample when injured
            if ((clusterNearTarget >= 2 || !hasLos) && isReady(MRSpellRegistry.BLOODY_GLACIER_BREAKDOWN.get())) {
                return MRSpellRegistry.BLOODY_GLACIER_BREAKDOWN.get();
            }
            if (marcus.getHealth() < marcus.getMaxHealth() * 0.70f && isReady(MRSpellRegistry.BLOOD_SAMPLE.get())) {
                return MRSpellRegistry.BLOOD_SAMPLE.get();
            }
            List<AbstractSpell> candidates = new ArrayList<>();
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
        if ((clusterNearTarget >= 2 || !hasLos) && isReady(MRSpellRegistry.BLOODY_GLACIER_BREAKDOWN.get())) {
            return MRSpellRegistry.BLOODY_GLACIER_BREAKDOWN.get();
        }
        if (dist >= 8.5 && isReady(MRSpellRegistry.BLOODY_ICE_SERPENT.get())) {
            return MRSpellRegistry.BLOODY_ICE_SERPENT.get();
        }
        List<AbstractSpell> candidates = new ArrayList<>();
        addIfReady(candidates, MRSpellRegistry.BLOODY_ICE_SERPENT.get());
        addIfReady(candidates, MRSpellRegistry.BLOODY_GLACIER_BREAKDOWN.get());
        addIfReady(candidates, MRSpellRegistry.BLOODY_ICE_SPIKE.get());
        addIfReady(candidates, MRSpellRegistry.BLOOD_SAMPLE.get());
        return pickRandomOrFallback(candidates, MRSpellRegistry.BLOODY_ICE_SPIKE.get());
    }

    private int countActiveEnemies() {
        return countNearbyHostiles(marcus.position(), 36.0);
    }

    private int countNearbyHostiles(Vec3 center, double radius) {
        return marcus.level().getEntitiesOfClass(LivingEntity.class,
                new net.minecraft.world.phys.AABB(
                        center.x - radius, center.y - radius, center.z - radius,
                        center.x + radius, center.y + radius, center.z + radius),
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

    private int getInternalCooldown(AbstractSpell spell, int phase, int activeEnemies) {
        double scale = Math.max(0.55, 1.0 - Math.max(0, activeEnemies - 1) * 0.08);
        int base;
        if (spell == MRSpellRegistry.BLOOD_TRANSFUSION.get()) base = 400;
        else if (spell == MRSpellRegistry.AWAKENING.get()) base = 130;
        else if (spell == MRSpellRegistry.BLOOD_WAVE.get() || spell == MRSpellRegistry.SPIKE_BARRAGE.get()) base = 90;
        else if (spell == MRSpellRegistry.GLACIER_BREAKDOWN.get() || spell == MRSpellRegistry.BLOODY_GLACIER_BREAKDOWN.get()) {
            base = phase == 3 ? 60 : 90;
        } else if (spell == MRSpellRegistry.BLOODY_ICE_SERPENT.get()) {
            base = 65;
        } else {
            base = phase == 3 ? 35 : 50;
        }
        return Math.max(20, (int) Math.round(base * scale));
    }

    private int getNextCastDelay(int phase, int activeEnemies) {
        int base;
        if (phase == 1) {
            base = marcus.isBlizzardActive()
                    ? Mth.nextInt(marcus.getRandom(), 16, 28)
                    : Mth.nextInt(marcus.getRandom(), 24, 38);
        } else if (phase == 2) {
            base = Mth.nextInt(marcus.getRandom(), 22, 36);
        } else {
            base = Mth.nextInt(marcus.getRandom(), 10, 20);
        }
        int extra = Math.max(0, activeEnemies - 1);
        double scale = Math.max(0.45, 1.0 - extra * 0.12);
        int minFloor = phase == 3 ? 6 : 10;
        return Math.max(minFloor, (int) Math.round(base * scale));
    }
}
