package net.alshanex.magic_realms.entity.marcus;

import net.alshanex.magic_realms.entity.chimera.ChimeraEntity;
import net.alshanex.magic_realms.entity.humans.AbstractMercenaryEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.player.Player;

import java.util.List;

/**
 * Threat-aware targeting goal for Marcus.
 * Balances pressuring players (the commanders) while defending against close-range
 * summons/mercenaries and ignoring downed/stunned immortal mercenaries.
 */
public class MarcusTargetGoal extends TargetGoal {
    private static final int REEVALUATE_INTERVAL = 35;
    private final MarcusEntity marcus;
    private int reevaluateTimer = 0;

    public MarcusTargetGoal(MarcusEntity marcus) {
        super(marcus, false, false);
        this.marcus = marcus;
    }

    @Override
    public boolean canUse() {
        if (marcus.getIntroState() != MarcusEntity.INTRO_ACTIVE || marcus.isDying() || marcus.isStunned()) {
            return false;
        }
        LivingEntity best = findBestTarget();
        if (best != null) {
            this.targetMob = best;
            return true;
        }
        return false;
    }

    @Override
    public boolean canContinueToUse() {
        if (marcus.getIntroState() != MarcusEntity.INTRO_ACTIVE || marcus.isDying() || marcus.isStunned()) {
            return false;
        }
        LivingEntity current = marcus.getTarget();
        if (!isValidHostile(current)) {
            return false;
        }
        if (--reevaluateTimer <= 0) {
            reevaluateTimer = REEVALUATE_INTERVAL;
            if (!marcus.isCasting()) {
                LivingEntity best = findBestTarget();
                if (best != null && best != current) {
                    this.targetMob = best;
                    marcus.setTarget(best);
                }
            }
        }
        return true;
    }

    @Override
    public void start() {
        marcus.setTarget(this.targetMob);
        this.reevaluateTimer = REEVALUATE_INTERVAL;
        super.start();
    }

    private boolean isValidHostile(LivingEntity entity) {
        if (entity == null || !entity.isAlive() || entity == marcus) return false;
        if (entity instanceof Player p && (p.isCreative() || p.isSpectator())) return false;
        if (entity instanceof MarcusEntity || entity instanceof MarcusIceCloneEntity) return false;
        if (entity instanceof ChimeraEntity chimera && marcus.getUUID().equals(chimera.getMasterUUID().orElse(null)) && !chimera.hasBetrayedMaster()) {
            return false;
        }
        if (entity instanceof AbstractMercenaryEntity merc && merc.isStunned()) {
            return false;
        }
        return marcus.distanceToSqr(entity) <= 48.0 * 48.0;
    }

    private LivingEntity findBestTarget() {
        List<LivingEntity> candidates = marcus.level().getEntitiesOfClass(
                LivingEntity.class,
                marcus.getBoundingBox().inflate(42.0),
                this::isValidHostile
        );
        if (candidates.isEmpty()) return null;

        LivingEntity current = marcus.getTarget();
        LivingEntity best = null;
        double bestScore = Double.NEGATIVE_INFINITY;

        for (LivingEntity candidate : candidates) {
            double score = scoreCandidate(candidate, candidate == current);
            if (score > bestScore) {
                bestScore = score;
                best = candidate;
            }
        }
        return best;
    }

    private double scoreCandidate(LivingEntity entity, boolean isCurrent) {
        double dist = Math.sqrt(marcus.distanceToSqr(entity));
        double recentDamage = marcus.getRecentThreatFrom(entity.getUUID());
        boolean hasLos = marcus.getSensing().hasLineOfSight(entity);

        double score = 0.0;

        if (entity instanceof Player) {
            // Players are high-priority commanders, especially when dealing damage or in line of sight
            score += 65.0;
            score += Math.max(0.0, 22.0 - dist * 0.9);
            score += recentDamage * 1.6;
        } else if (entity instanceof AbstractMercenaryEntity merc) {
            // Mercenaries in melee range are a real threat (even immortal ones can be stunned to neutralize them)
            score += 20.0;
            if (dist <= 6.0) {
                score += 45.0;
            } else {
                score += Math.max(0.0, 18.0 - dist * 0.8);
            }
            score += recentDamage * 1.25;
            if (merc.isImmortal()) {
                // Slightly deprioritize immortal tanks at range so Marcus doesn't get baited away from the player
                score -= dist > 6.0 ? 22.0 : 8.0;
            }
        } else {
            // Summons / other hostile mobs: punish if swarming close, otherwise keep secondary to the player
            score += 15.0;
            if (dist <= 5.5) {
                score += 42.0;
            } else {
                score += Math.max(0.0, 14.0 - dist * 0.7);
            }
            score += recentDamage * 1.1;
            // In Phase 2, killing non-immortal summons feeds Marcus's Tupilaq part pool
            if (marcus.getPhase() == 2 && dist <= 10.0) {
                score += 10.0;
            }
        }

        if (!hasLos) {
            score -= 20.0;
        }
        if (isCurrent) {
            // Hysteresis prevents rapid target ping-ponging
            score += 18.0;
        }
        return score;
    }
}
