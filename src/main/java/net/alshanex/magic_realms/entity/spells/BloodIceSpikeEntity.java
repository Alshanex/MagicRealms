package net.alshanex.magic_realms.entity.spells;

import io.redspace.ironsspellbooks.damage.DamageSources;
import io.redspace.ironsspellbooks.entity.spells.AoeEntity;
import io.redspace.ironsspellbooks.entity.spells.ice_spike.IceSpikeEntity;
import io.redspace.ironsspellbooks.registries.MobEffectRegistry;
import io.redspace.ironsspellbooks.util.ParticleHelper;
import net.alshanex.magic_realms.registry.MREntityRegistry;
import net.alshanex.magic_realms.registry.MRSpellRegistry;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;

import java.util.Optional;

public class BloodIceSpikeEntity extends IceSpikeEntity {
    public BloodIceSpikeEntity(EntityType<? extends AoeEntity> pEntityType, Level pLevel) {
        super(pEntityType, pLevel);
    }

    public BloodIceSpikeEntity(Level level, LivingEntity owner) {
        this(MREntityRegistry.BLOOD_ICE_SPIKE.get(), level);
        this.setOwner(owner);
    }

    @Override
    public void applyEffect(LivingEntity target) {
        var owner = getOwner();
        if (target == owner || (owner != null && owner.isAlliedTo(target))) return;
        if (DamageSources.applyDamage(target, getDamage(), MRSpellRegistry.BLOODY_ICE_SPIKE.get().getDamageSource(this, owner))) {
            target.addEffect(new MobEffectInstance(MobEffectRegistry.CHILLED, 100, 1));
            target.setTicksFrozen(Math.min(target.getTicksRequiredToFreeze() + 80, target.getTicksFrozen() + 140));
        }
    }

    @Override
    public Optional<ParticleOptions> getParticle() {
        return Optional.of(ParticleHelper.BLOOD);
    }
}
