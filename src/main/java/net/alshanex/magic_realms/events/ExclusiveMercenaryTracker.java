package net.alshanex.magic_realms.events;

import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.data.ExclusiveMercenarySavedData;
import net.alshanex.magic_realms.entity.humans.AbstractMercenaryEntity;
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
        EntityType<?> entityType = mercenary.getType();
        UUID entityUUID = mercenary.getUUID();
        UUID existing = data.getUUID(entityType);

        if (existing != null) {
            if (!existing.equals(entityUUID)) {
                MagicRealms.LOGGER.debug("Blocked duplicate exclusive mercenary {} (existing: {}, duplicate: {})",
                        entityType.getDescriptionId(), existing, entityUUID);
                event.setCanceled(true);
                mercenary.discard();
            }
            return;
        }

        data.register(entityType, entityUUID);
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

        ExclusiveMercenarySavedData.get(serverLevel).unregisterIfMatches(mercenary.getType(), mercenary.getUUID());
    }
}
