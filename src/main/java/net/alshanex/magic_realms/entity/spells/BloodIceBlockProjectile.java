package net.alshanex.magic_realms.entity.spells;

import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.damage.DamageSources;
import io.redspace.ironsspellbooks.entity.spells.ice_block.IceBlockProjectile;
import io.redspace.ironsspellbooks.registries.MobEffectRegistry;
import io.redspace.ironsspellbooks.util.ParticleHelper;
import net.alshanex.magic_realms.registry.MREntityRegistry;
import net.alshanex.magic_realms.registry.MRSpellRegistry;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

public class BloodIceBlockProjectile extends IceBlockProjectile {
    public BloodIceBlockProjectile(EntityType<? extends Projectile> entityType, Level level) {
        super(entityType, level);
    }

    public BloodIceBlockProjectile(Level level, LivingEntity shooter, LivingEntity target) {
        this(MREntityRegistry.BLOOD_ICE_BLOCK.get(), level);
        this.setOwner(shooter);
        this.setTarget(target);
    }

    @Override
    public void trailParticles() {
        for (int i = 0; i < 3; i++) {
            double x = getX() + Utils.random.nextGaussian() * 0.45;
            double y = getY() + Utils.random.nextGaussian() * 0.45;
            double z = getZ() + Utils.random.nextGaussian() * 0.45;
            level().addParticle(ParticleHelper.BLOOD, x, y, z, 0, -0.05, 0);
        }
    }

    @Override
    public void impactParticles(double x, double y, double z) {
        for (int i = 0; i < 20; i++) {
            double vx = Utils.random.nextGaussian() * 0.18;
            double vy = Utils.random.nextDouble() * 0.2;
            double vz = Utils.random.nextGaussian() * 0.18;
            level().addParticle(ParticleHelper.BLOOD, x, y + 0.25, z, vx, vy, vz);
        }
    }

    @Override
    protected void onHit(HitResult hitResult) {
        if (!level().isClientSide) {
            var owner = getOwner();
            var entities = level().getEntities(this, getBoundingBox().inflate(2.5), e -> e instanceof LivingEntity && canHitEntity(e));
            for (Entity entity : entities) {
                if (entity instanceof LivingEntity living && living != owner && (owner == null || !owner.isAlliedTo(living))) {
                    if (DamageSources.applyDamage(living, damage, MRSpellRegistry.BLOODY_GLACIER_BREAKDOWN.get().getDamageSource(this, owner))) {
                        living.addEffect(new MobEffectInstance(MobEffectRegistry.CHILLED, 100, 1));
                        living.setTicksFrozen(Math.min(living.getTicksRequiredToFreeze() + 80, living.getTicksFrozen() + 140));
                    }
                }
            }
            impactParticles(getX(), getY(), getZ());
            doImpactSound(getImpactSound().orElse(null));
            discard();
        }
    }
}
