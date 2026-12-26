package net.alshanex.magic_realms.events;

import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.data.ExclusiveMercenarySavedData;
import net.alshanex.magic_realms.entity.humans.AbstractMercenaryEntity;
import net.alshanex.magic_realms.entity.humans.RandomHumanEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

import java.util.*;

@EventBusSubscriber(modid = MagicRealms.MODID, bus = EventBusSubscriber.Bus.GAME)
public class ExclusiveMercenaryTracker {

    public static boolean canSpawnExclusiveMercenary(ServerLevel level, EntityType<?> entityType) {
        return !ExclusiveMercenarySavedData.get(level).contains(entityType);
    }

    public static boolean canSpawnExclusiveProfile(ServerLevel level, String profileId) {
        ResourceLocation key = profileKey(profileId);
        return key == null || !ExclusiveMercenarySavedData.get(level).containsKey(key);
    }

    public static ResourceLocation profileKey(String profileId) {
        ResourceLocation loc = ResourceLocation.tryParse(profileId);
        if (loc == null) return null;
        return ResourceLocation.fromNamespaceAndPath(loc.getNamespace(), "profile/" + loc.getPath());
    }

    private static ResourceLocation getExclusiveKey(AbstractMercenaryEntity mercenary) {
        if (mercenary instanceof RandomHumanEntity rh && rh.hasProfile()) {
            var profile = rh.getProfile();
            if (profile != null && profile.exclusive()) {
                ResourceLocation key = profileKey(rh.getProfileId());
                if (key != null) return key;
            }
        }
        return BuiltInRegistries.ENTITY_TYPE.getKey(mercenary.getType());
    }

    public static List<EntityType<?>> getAvailableExclusiveMercenaries(ServerLevel level, List<EntityType<?>> allExclusiveTypes) {
        ExclusiveMercenarySavedData data = ExclusiveMercenarySavedData.get(level);
        return allExclusiveTypes.stream()
                .filter(type -> !data.contains(type))
                .toList();
    }

    public static int getExclusiveMercenaryCount(ServerLevel level) {
        return ExclusiveMercenarySavedData.get(level).count();
    }

    public static Map<EntityType<?>, UUID> getExclusiveMercenaryInstances(ServerLevel level) {
        return ExclusiveMercenarySavedData.get(level).asEntityTypeMap();
    }

    @SubscribeEvent
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getLevel() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!(event.getEntity() instanceof AbstractMercenaryEntity mercenary) || !mercenary.isExclusiveMercenary()) {
            return;
        }

        ExclusiveMercenarySavedData data = ExclusiveMercenarySavedData.get(serverLevel);
        ResourceLocation exclusiveKey = getExclusiveKey(mercenary);
        UUID entityUUID = mercenary.getUUID();
        UUID existing = data.getUUIDByKey(exclusiveKey);

        if (existing != null) {
            if (!existing.equals(entityUUID)) {
                MagicRealms.LOGGER.debug("Blocked duplicate exclusive mercenary {} (existing: {}, duplicate: {})",
                        exclusiveKey, existing, entityUUID);
                event.setCanceled(true);
                mercenary.discard();
            }
            return;
        }

        data.registerKey(exclusiveKey, entityUUID);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.isCanceled()) {
            return;
        }
        if (event.getEntity().level().isClientSide() || !(event.getEntity().level() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!(event.getEntity() instanceof AbstractMercenaryEntity mercenary) || !mercenary.isExclusiveMercenary()) {
            return;
        }

        ExclusiveMercenarySavedData.get(serverLevel).unregisterKeyIfMatches(getExclusiveKey(mercenary), mercenary.getUUID());
    }
}
