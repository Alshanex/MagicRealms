package net.alshanex.magic_realms.world.dimension;

import io.redspace.ironsspellbooks.registries.BlockRegistry;
import net.alshanex.magic_realms.MagicRealms;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityMobGriefingEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = MagicRealms.MODID, bus = EventBusSubscriber.Bus.GAME)
public class MarcusSanctuaryEvents {

    private static final String RETURN_TAG = "MarcusSanctuaryReturn";

    private record SavedInventory(ListTag items, int expLevel, int totalExp, float expProgress) {}
    private static final Map<UUID, SavedInventory> SAVED_INVENTORIES = new ConcurrentHashMap<>();

    public static void saveReturnPosition(ServerPlayer player) {
        CompoundTag tag = new CompoundTag();
        tag.putString("Dimension", player.level().dimension().location().toString());
        tag.putDouble("X", player.getX());
        tag.putDouble("Y", player.getY());
        tag.putDouble("Z", player.getZ());
        tag.putFloat("Yaw", player.getYRot());
        tag.putFloat("Pitch", player.getXRot());
        player.getPersistentData().put(RETURN_TAG, tag);
    }

    public static void returnFromSanctuary(ServerPlayer player) {
        CompoundTag data = player.getPersistentData().getCompound(RETURN_TAG);
        ServerLevel targetLevel = null;
        if (!data.isEmpty() && data.contains("Dimension")) {
            ResourceLocation dimId = ResourceLocation.tryParse(data.getString("Dimension"));
            if (dimId != null) {
                targetLevel = player.server.getLevel(ResourceKey.create(Registries.DIMENSION, dimId));
            }
        }
        if (targetLevel != null) {
            player.teleportTo(
                    targetLevel,
                    data.getDouble("X"),
                    data.getDouble("Y"),
                    data.getDouble("Z"),
                    data.getFloat("Yaw"),
                    data.getFloat("Pitch")
            );
        } else {
            ServerLevel overworld = player.server.overworld();
            BlockPos spawn = overworld.getSharedSpawnPos();
            player.teleportTo(overworld, spawn.getX() + 0.5, spawn.getY() + 1.0, spawn.getZ() + 0.5, 0.0F, 0.0F);
        }
    }

    private static boolean isSanctuary(Level level) {
        return level != null && level.dimension().equals(MRDimensions.MARCUS_SANCTUARY);
    }

    @SubscribeEvent
    public static void onLevelLoad(LevelEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel serverLevel && isSanctuary(serverLevel)) {
            serverLevel.getWorldBorder().setCenter(0.0, 0.0);
            serverLevel.getWorldBorder().setSize(400.0);
            MarcusSanctuaryGenerator.ensureInitialized(serverLevel);
        }
    }

    @SubscribeEvent
    public static void onPlayerBreakBlock(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof Level level && isSanctuary(level)) {
            Player player = event.getPlayer();
            if (player == null || !player.isCreative()) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onEntityPlaceBlock(BlockEvent.EntityPlaceEvent event) {
        if (event.getLevel() instanceof Level level && isSanctuary(level)) {
            if (!(event.getEntity() instanceof Player player && player.isCreative())) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onEntityMultiPlaceBlock(BlockEvent.EntityMultiPlaceEvent event) {
        if (event.getLevel() instanceof Level level && isSanctuary(level)) {
            if (!(event.getEntity() instanceof Player player && player.isCreative())) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onExplosionDetonate(ExplosionEvent.Detonate event) {
        if (isSanctuary(event.getLevel())) {
            event.getAffectedBlocks().clear();
        }
    }

    @SubscribeEvent
    public static void onMobGriefing(EntityMobGriefingEvent event) {
        if (isSanctuary(event.getEntity().level())) {
            event.setCanGrief(false);
        }
    }

    @SubscribeEvent
    public static void onFinalizeSpawn(FinalizeSpawnEvent event) {
        if (!isSanctuary(event.getLevel().getLevel())) return;
        MobSpawnType type = event.getSpawnType();
        if (type == MobSpawnType.NATURAL
                || type == MobSpawnType.CHUNK_GENERATION
                || type == MobSpawnType.PATROL
                || type == MobSpawnType.REINFORCEMENT) {
            event.setSpawnCancelled(true);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (!isSanctuary(event.getLevel())) return;
        if (event.getEntity() instanceof Bat) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        if (!isSanctuary(level) || level.isClientSide) return;

        if (level.getBlockState(event.getPos()).is(BlockRegistry.POCKET_PORTAL_FRAME.get())) {
            if (event.getEntity() instanceof ServerPlayer serverPlayer) {
                returnFromSanctuary(serverPlayer);
                event.setCancellationResult(InteractionResult.SUCCESS);
                event.setCanceled(true);
                return;
            }
        }

        if (level instanceof ServerLevel serverLevel) {
            MarcusSanctuarySavedData.get(serverLevel).setArenaDirty(true);
        }
    }

    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent.Post event) {
        if (event.getEntity().level() instanceof ServerLevel serverLevel && isSanctuary(serverLevel)) {
            MarcusSanctuarySavedData.get(serverLevel).setArenaDirty(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onPlayerDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isSanctuary(player.level())) {
            ListTag invTag = new ListTag();
            player.getInventory().save(invTag);
            SAVED_INVENTORIES.put(player.getUUID(), new SavedInventory(
                    invTag,
                    player.experienceLevel,
                    player.totalExperience,
                    player.experienceProgress
            ));
        }
    }

    @SubscribeEvent
    public static void onPlayerDrops(LivingDropsEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isSanctuary(player.level())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlayerXpDrop(LivingExperienceDropEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isSanctuary(player.level())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        if (!event.isWasDeath()) return;
        if (!(event.getEntity() instanceof ServerPlayer newPlayer)) return;
        SavedInventory saved = SAVED_INVENTORIES.remove(newPlayer.getUUID());
        if (saved != null) {
            newPlayer.getInventory().load(saved.items());
            newPlayer.experienceLevel = saved.expLevel();
            newPlayer.totalExperience = saved.totalExp();
            newPlayer.experienceProgress = saved.expProgress();
        }
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getFrom().equals(MRDimensions.MARCUS_SANCTUARY) && event.getEntity() instanceof ServerPlayer player) {
            ServerLevel sanctuary = player.server.getLevel(MRDimensions.MARCUS_SANCTUARY);
            if (sanctuary != null) {
                MarcusSanctuaryGenerator.resetIfNeeded(sanctuary);
            }
        } else if (event.getTo().equals(MRDimensions.MARCUS_SANCTUARY) && event.getEntity() instanceof ServerPlayer player) {
            ServerLevel sanctuary = player.server.getLevel(MRDimensions.MARCUS_SANCTUARY);
            if (sanctuary != null) {
                MarcusSanctuaryGenerator.ensureInitialized(sanctuary);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isSanctuary(player.level())) {
            ServerLevel sanctuary = player.server.getLevel(MRDimensions.MARCUS_SANCTUARY);
            if (sanctuary != null) {
                sanctuary.getServer().execute(() -> MarcusSanctuaryGenerator.resetIfNeeded(sanctuary));
            }
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % 40 != 0) return;
        ServerLevel sanctuary = event.getServer().getLevel(MRDimensions.MARCUS_SANCTUARY);
        if (sanctuary != null) {
            MarcusSanctuaryGenerator.resetIfNeeded(sanctuary);
        }
    }
}
