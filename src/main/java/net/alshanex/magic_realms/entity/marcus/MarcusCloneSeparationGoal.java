package net.alshanex.magic_realms.entity.marcus;

import io.redspace.ironsspellbooks.entity.mobs.abstract_spell_casting_mob.AbstractSpellCastingMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

/**
 * Keeps Marcus and his Phase 1 Blizzard ice clones separated by at least 5 blocks
 * using smooth pathfinding within the safe igloo arena bounds.
 */
public class MarcusCloneSeparationGoal extends Goal {
    private static final double MIN_SEPARATION = 5.0;
    private static final double TARGET_SEPARATION = 6.5;
    private static final double MIN_SEPARATION_SQ = MIN_SEPARATION * MIN_SEPARATION;
    private static final double ARENA_MIN_X = -14.0;
    private static final double ARENA_MAX_X = 14.0;
    private static final double ARENA_MIN_Z = -15.0;
    private static final double ARENA_MAX_Z = 17.0;

    private final PathfinderMob mob;
    private final double speedModifier;
    private int activeTicks;
    private int repathCooldown;

    public MarcusCloneSeparationGoal(PathfinderMob mob, double speedModifier) {
        this.mob = mob;
        this.speedModifier = speedModifier;
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (!canSeparateNow()) return false;
        return !findTooClosePeers(MIN_SEPARATION_SQ).isEmpty();
    }

    @Override
    public boolean canContinueToUse() {
        if (!canSeparateNow() || activeTicks >= 40) return false;
        if (findTooClosePeers(TARGET_SEPARATION * TARGET_SEPARATION).isEmpty()) return false;
        return !mob.getNavigation().isDone() || repathCooldown <= 0;
    }

    @Override
    public void start() {
        activeTicks = 0;
        repathCooldown = 0;
        navigateAway();
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
        activeTicks = 0;
        repathCooldown = 0;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        activeTicks++;
        if (repathCooldown > 0) {
            repathCooldown--;
        }
        if (repathCooldown <= 0 || mob.getNavigation().isDone()) {
            navigateAway();
        }
    }

    private boolean canSeparateNow() {
        if (!mob.isAlive()) return false;
        if (mob instanceof AbstractSpellCastingMob caster && caster.isCasting()) return false;
        if (mob instanceof MarcusEntity marcus) {
            return marcus.isBlizzardActive()
                    && !marcus.isSummoningBlizzard()
                    && !marcus.isTransitioning()
                    && !marcus.isStunned()
                    && !marcus.isDying();
        }
        return true;
    }

    private List<LivingEntity> findTooClosePeers(double maxDistSq) {
        List<LivingEntity> peers = new ArrayList<>();
        for (MarcusEntity marcus : mob.level().getEntitiesOfClass(MarcusEntity.class, mob.getBoundingBox().inflate(12.0))) {
            if (marcus != mob && marcus.isAlive() && horizontalDistSq(mob, marcus) < maxDistSq) {
                peers.add(marcus);
            }
        }
        for (MarcusIceCloneEntity clone : mob.level().getEntitiesOfClass(MarcusIceCloneEntity.class, mob.getBoundingBox().inflate(12.0))) {
            if (clone != mob && clone.isAlive() && horizontalDistSq(mob, clone) < maxDistSq) {
                peers.add(clone);
            }
        }
        return peers;
    }

    private void navigateAway() {
        List<LivingEntity> peers = findTooClosePeers(TARGET_SEPARATION * TARGET_SEPARATION);
        if (peers.isEmpty()) return;

        double pushX = 0.0;
        double pushZ = 0.0;
        for (LivingEntity peer : peers) {
            double dx = mob.getX() - peer.getX();
            double dz = mob.getZ() - peer.getZ();
            double distSq = dx * dx + dz * dz;
            double dist = Math.sqrt(distSq);
            double weight = 1.0 / Math.max(0.5, dist);
            if (dist > 0.01) {
                pushX += (dx / dist) * weight;
                pushZ += (dz / dist) * weight;
            } else {
                double angle = mob.getRandom().nextDouble() * Math.PI * 2.0;
                pushX += Math.cos(angle);
                pushZ += Math.sin(angle);
            }
        }

        double len = Math.sqrt(pushX * pushX + pushZ * pushZ);
        if (len < 0.01) {
            double angle = mob.getRandom().nextDouble() * Math.PI * 2.0;
            pushX = Math.cos(angle);
            pushZ = Math.sin(angle);
            len = 1.0;
        }
        double nx = pushX / len;
        double nz = pushZ / len;

        // Try direct away vector first, then angled fallbacks if near arena edge
        double bestX = clampX(mob.getX() + nx * 6.0);
        double bestZ = clampZ(mob.getZ() + nz * 6.0);
        double bestMinDistSq = minPeerDistSq(bestX, bestZ, peers);

        double baseAngle = Math.atan2(nz, nx);
        double[] offsets = {0.0, 0.65, -0.65, 1.3, -1.3};
        for (double offset : offsets) {
            double a = baseAngle + offset;
            double cx = clampX(mob.getX() + Math.cos(a) * 6.0);
            double cz = clampZ(mob.getZ() + Math.sin(a) * 6.0);
            double minSq = minPeerDistSq(cx, cz, peers);
            if (minSq > bestMinDistSq) {
                bestMinDistSq = minSq;
                bestX = cx;
                bestZ = cz;
            }
        }

        mob.getNavigation().moveTo(bestX, Math.max(64.0, mob.getY()), bestZ, speedModifier);
        repathCooldown = 8;
    }

    private static double horizontalDistSq(LivingEntity a, LivingEntity b) {
        double dx = a.getX() - b.getX();
        double dz = a.getZ() - b.getZ();
        return dx * dx + dz * dz;
    }

    private static double minPeerDistSq(double x, double z, List<LivingEntity> peers) {
        double minSq = Double.MAX_VALUE;
        for (LivingEntity peer : peers) {
            double dx = x - peer.getX();
            double dz = z - peer.getZ();
            minSq = Math.min(minSq, dx * dx + dz * dz);
        }
        return minSq;
    }

    private static double clampX(double x) {
        return Math.max(ARENA_MIN_X, Math.min(ARENA_MAX_X, x));
    }

    private static double clampZ(double z) {
        return Math.max(ARENA_MIN_Z, Math.min(ARENA_MAX_Z, z));
    }
}
