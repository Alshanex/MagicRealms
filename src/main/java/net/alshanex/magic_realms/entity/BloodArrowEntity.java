package net.alshanex.magic_realms.entity;

import io.redspace.ironsspellbooks.capabilities.magic.MagicManager;
import io.redspace.ironsspellbooks.registries.SoundRegistry;
import io.redspace.ironsspellbooks.util.ParticleHelper;
import net.alshanex.magic_realms.entity.humans.AbstractMercenaryEntity;
import net.alshanex.magic_realms.registry.MREntityRegistry;
import net.alshanex.magic_realms.registry.MRItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;

import javax.annotation.Nullable;

/**
 * Arrow projectile that strips immortality from any mercenary it hits.
 */
public class BloodArrowEntity extends AbstractArrow {

    public BloodArrowEntity(EntityType<? extends BloodArrowEntity> entityType, Level level) {
        super(entityType, level);
    }

    public BloodArrowEntity(Level level, LivingEntity owner, ItemStack pickupItemStack, @Nullable ItemStack firedFromWeapon) {
        super(MREntityRegistry.BLOOD_ARROW.get(), owner, level, pickupItemStack, firedFromWeapon);
    }

    public BloodArrowEntity(Level level, double x, double y, double z, ItemStack pickupItemStack, @Nullable ItemStack firedFromWeapon) {
        super(MREntityRegistry.BLOOD_ARROW.get(), x, y, z, level, pickupItemStack, firedFromWeapon);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (!this.level().isClientSide && result.getEntity() instanceof AbstractMercenaryEntity mercenary
                && mercenary.isImmortal() && !mercenary.isExclusiveMercenary()) {
            mercenary.setImmortal(false);
            if (this.level() instanceof ServerLevel serverLevel) {
                MagicManager.spawnParticles(serverLevel, ParticleHelper.BLOOD,
                        mercenary.getX(), mercenary.getY() + mercenary.getBbHeight() * 0.5, mercenary.getZ(),
                        20, 0.3, 0.4, 0.3, 0.08, false);
                serverLevel.playSound(null, mercenary.blockPosition(),
                        SoundRegistry.HEARTSTOP_CAST.get(), SoundSource.NEUTRAL, 0.9f, 0.75f);
            }
        }
        super.onHitEntity(result);
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(MRItems.BLOOD_ARROW.get());
    }
}
