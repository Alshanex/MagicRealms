package net.alshanex.magic_realms.compat.familiars;

import io.redspace.ironsspellbooks.registries.ItemRegistry;
import net.alshanex.familiarslib.entity.AbstractSpellCastingPet;
import net.alshanex.familiarslib.util.familiars.FamiliarCosmeticSlot;
import net.alshanex.familiarslib.util.familiars.FamiliarCosmetics;
import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.entity.humans.AbstractMercenaryEntity;
import net.alshanex.magic_realms.entity.humans.exclusive.alshanex.AlshanexEntity;
import net.alshanex.magic_realms.entity.tavernkeep.TavernKeeperEntity;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Runtime lifecycle, appearance, and stun-on-death immortality handling for Alshanex's bound Archmage familiar.
 */
public final class AlshanexFamiliarHelper {

    private static final ResourceLocation ARCHMAGE_PET_ID =
            ResourceLocation.fromNamespaceAndPath(FamiliarsCompat.ALSHANEX_FAMILIARS_MODID, "archmage_pet");
    private static final int WHITE_RGB = 0xFFFFFF;
    private static final int ALSHANEX_EYE_PURPLE = 0x731F8C;
    private static final int FAMILIAR_STUN_TICKS = 200;

    private AlshanexFamiliarHelper() {}

    public static void tickMercenary(AbstractMercenaryEntity merc) {
        if (!(merc instanceof AlshanexEntity)) return;
        if (!(merc.level() instanceof ServerLevel serverLevel)) return;
        if (!merc.isAlive() || merc.isRemoved()) return;

        if (merc.tickCount > 1 && merc.tickCount % 10 != 0) return;

        AbstractSpellCastingPet familiar = findBoundFamiliar(serverLevel.getServer(), merc.getBoundFamiliarUUID());

        if (familiar == null) {
            familiar = spawnBoundArchmage(serverLevel, merc);
            if (familiar == null) return;
        }

        if (!merc.getUUID().equals(familiar.getOwnerUUID())) {
            familiar.setOwnerUUID(merc.getUUID());
        }

        if (familiar.level() != serverLevel) {
            Vec3 dest = merc.position().add(1.2, 0.0, 1.2);
            Entity moved = familiar.changeDimension(new DimensionTransition(
                    serverLevel, dest, Vec3.ZERO, familiar.getYRot(), familiar.getXRot(),
                    DimensionTransition.DO_NOTHING));
            if (moved instanceof AbstractSpellCastingPet movedPet) {
                familiar = movedPet;
            }
        }

        if (merc.isSittingInChair() != familiar.getIsSitting()) {
            familiar.setSitting(merc.isSittingInChair());
        }

        if (merc.isInsideTavern() && familiar.getTarget() != null) {
            LivingEntity target = familiar.getTarget();
            if (target instanceof AbstractMercenaryEntity || target instanceof TavernKeeperEntity) {
                familiar.setTarget(null);
            }
        }

        if (familiar.getTarget() == null
                && !familiar.getIsSitting()
                && !familiar.isStunned()
                && !merc.isSittingInChair()
                && familiar.distanceToSqr(merc) > 25.0) {
            familiar.getNavigation().moveTo(merc, 1.2);
        }
    }

    @Nullable
    private static AbstractSpellCastingPet spawnBoundArchmage(ServerLevel level, AbstractMercenaryEntity merc) {
        EntityType<?> archmageType = BuiltInRegistries.ENTITY_TYPE.getOptional(ARCHMAGE_PET_ID).orElse(null);
        if (archmageType == null) {
            MagicRealms.LOGGER.warn("Archmage familiar entity type {} not found", ARCHMAGE_PET_ID);
            return null;
        }

        Entity created = archmageType.create(level);
        if (!(created instanceof AbstractSpellCastingPet familiar)) {
            if (created != null) created.discard();
            MagicRealms.LOGGER.warn("Entity type {} is not an AbstractSpellCastingPet", ARCHMAGE_PET_ID);
            return null;
        }

        double angle = merc.getRandom().nextDouble() * Math.PI * 2.0;
        double offsetX = Math.cos(angle) * 1.5;
        double offsetZ = Math.sin(angle) * 1.5;
        familiar.moveTo(merc.getX() + offsetX, merc.getY(), merc.getZ() + offsetZ, merc.getYRot(), 0.0f);
        familiar.setOwnerUUID(merc.getUUID());
        familiar.setPersistenceRequired();
        familiar.finalizeSpawn(level, level.getCurrentDifficultyAt(familiar.blockPosition()),
                MobSpawnType.MOB_SUMMONED, null);

        applyAlshanexAppearance(familiar);

        if (!level.addFreshEntity(familiar)) {
            return null;
        }

        merc.setBoundFamiliarUUID(familiar.getUUID());
        merc.setBoundFamiliarType(ARCHMAGE_PET_ID);
        return familiar;
    }

    private static void applyAlshanexAppearance(AbstractSpellCastingPet familiar) {
        familiar.setLayerColor(AbstractSpellCastingPet.DYE_LAYER_SLOT, WHITE_RGB);
        int eyeSlot = familiar.getEyeDyeLayerSlot();
        if (eyeSlot >= 0) {
            familiar.setLayerColor(eyeSlot, ALSHANEX_EYE_PURPLE);
        }

        ItemStack hat = new ItemStack(ItemRegistry.WIZARD_HAT.get());
        hat.set(DataComponents.DYED_COLOR, new DyedItemColor(WHITE_RGB, false));
        familiar.setCosmetic(FamiliarCosmeticSlot.HAT, FamiliarCosmetics.shrink(hat));

        ItemStack staff = FamiliarCosmetics.shrink(new ItemStack(ItemRegistry.ARTIFICER_STAFF.get()));
        familiar.setCosmetic(FamiliarCosmeticSlot.WEAPON, staff);
    }

    @Nullable
    private static AbstractSpellCastingPet findBoundFamiliar(@Nullable MinecraftServer server, @Nullable UUID familiarUuid) {
        if (server == null || familiarUuid == null) return null;
        for (ServerLevel level : server.getAllLevels()) {
            Entity found = level.getEntity(familiarUuid);
            if (found instanceof AbstractSpellCastingPet pet && !pet.isRemoved()) {
                return pet;
            }
        }
        return null;
    }

    public static void onMercenaryPermanentDeath(AbstractMercenaryEntity merc) {
        if (!(merc.level() instanceof ServerLevel serverLevel)) return;
        AbstractSpellCastingPet familiar = findBoundFamiliar(serverLevel.getServer(), merc.getBoundFamiliarUUID());
        if (familiar != null) {
            familiar.discard();
        }
    }

    public static boolean isAlliedFamiliar(AbstractMercenaryEntity self, Entity entity) {
        if (!(entity instanceof AbstractSpellCastingPet familiar)) return false;
        if (self.getUUID().equals(familiar.getOwnerUUID())) return true;
        LivingEntity famOwner = familiar.getSummoner();
        if (famOwner == null) return false;
        if (famOwner == self) return true;
        if (famOwner instanceof AbstractMercenaryEntity otherMerc) {
            return self.isAlliedTo(otherMerc);
        }
        LivingEntity selfOwner = self.getSummoner();
        return selfOwner != null && (famOwner == selfOwner || selfOwner.isAlliedTo(famOwner));
    }

    public static boolean isBoundFamiliar(AbstractMercenaryEntity self, LivingEntity candidate) {
        return candidate instanceof AbstractSpellCastingPet familiar
                && self.getUUID().equals(familiar.getOwnerUUID());
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onFamiliarDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide) return;
        if (!(event.getEntity() instanceof AbstractSpellCastingPet familiar)) return;
        if (!(familiar.getSummoner() instanceof AlshanexEntity)) return;

        event.setCanceled(true);
        familiar.setHealth(1.0f);
        familiar.setStunned(true, FAMILIAR_STUN_TICKS);
        familiar.setTarget(null);
        familiar.getNavigation().stop();
        familiar.removeAllEffects();
    }
}
