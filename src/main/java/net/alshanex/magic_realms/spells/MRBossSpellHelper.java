package net.alshanex.magic_realms.spells;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.capabilities.magic.TargetEntityCastData;
import io.redspace.ironsspellbooks.entity.spells.ice_block.IceBlockProjectile;
import io.redspace.ironsspellbooks.entity.spells.ice_spike.IceSpikeEntity;
import io.redspace.ironsspellbooks.registries.MobEffectRegistry;
import net.alshanex.magic_realms.entity.spells.BloodIceBlockProjectile;
import net.alshanex.magic_realms.entity.spells.BloodIceSpikeEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

public final class MRBossSpellHelper {
    private MRBossSpellHelper() {}

    @Nullable
    public static LivingEntity getTargetedEntity(Level level, MagicData magicData) {
        if (level instanceof ServerLevel serverLevel && magicData.getAdditionalCastData() instanceof TargetEntityCastData data) {
            return data.getTarget(serverLevel);
        }
        return null;
    }

    public static Vec3 resolveTargetPos(Level level, LivingEntity caster, MagicData magicData, float range) {
        LivingEntity target = getTargetedEntity(level, magicData);
        if (target != null) {
            return target.position();
        }
        Vec3 hit = Utils.raycastForBlock(level, caster.getEyePosition(), caster.getEyePosition().add(caster.getLookAngle().scale(range)), net.minecraft.world.level.ClipContext.Fluid.NONE).getLocation();
        return Utils.moveToRelativeGroundLevel(level, hit, 3, 5);
    }

    public static void spawnIceSpike(Level level, LivingEntity caster, Vec3 pos, float damage, float size, int waitTime, boolean bloody) {
        if (level.isClientSide) return;
        Vec3 grounded = Utils.moveToRelativeGroundLevel(level, pos, 2, 4);
        BlockPos below = BlockPos.containing(grounded).below();
        if (!level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) {
            grounded = pos;
        }
        IceSpikeEntity spike = bloody ? new BloodIceSpikeEntity(level, caster) : new IceSpikeEntity(level, caster);
        spike.setSpikeSize(size);
        spike.setWaitTime(waitTime);
        spike.setDamage(damage);
        spike.moveTo(grounded.x, grounded.y + 0.05, grounded.z);
        level.addFreshEntity(spike);
    }

    public static void spawnGlacierBlocks(Level level, LivingEntity caster, @Nullable LivingEntity target, Vec3 centerPos, float damage, int count, boolean bloody) {
        if (level.isClientSide) return;
        for (int i = 0; i < count; i++) {
            double angle = (Math.PI * 2.0 * i) / count + Utils.random.nextDouble() * 0.4;
            double radius = i == 0 ? 0.0 : 1.5 + Utils.random.nextDouble() * 3.5;
            double spawnX = centerPos.x + Math.cos(angle) * radius;
            double spawnZ = centerPos.z + Math.sin(angle) * radius;
            double spawnY = centerPos.y + 5.5 + Utils.random.nextDouble() * 2.5;

            IceBlockProjectile block = bloody
                    ? new BloodIceBlockProjectile(level, caster, target)
                    : new IceBlockProjectile(level, caster, target);
            block.setPos(spawnX, spawnY, spawnZ);
            block.setDamage(damage);
            block.setAirTime(14 + i * 3);
            block.setDeltaMovement(0, 0, 0);
            level.addFreshEntity(block);
        }
    }

    public static void freezeEntity(LivingEntity target, int frozenTicks, int chilledTicks) {
        target.addEffect(new MobEffectInstance(MobEffectRegistry.CHILLED, chilledTicks, 1));
        target.setTicksFrozen(Math.min(target.getTicksRequiredToFreeze() + 100, target.getTicksFrozen() + frozenTicks));
    }
}
