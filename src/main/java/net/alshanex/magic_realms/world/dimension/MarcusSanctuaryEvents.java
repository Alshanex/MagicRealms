package net.alshanex.magic_realms.world.dimension;

import io.redspace.ironsspellbooks.api.events.CounterSpellEvent;
import io.redspace.ironsspellbooks.api.events.SpellOnCastEvent;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.capabilities.magic.MagicManager;
import io.redspace.ironsspellbooks.entity.mobs.frozen_humanoid.FrozenHumanoid;
import io.redspace.ironsspellbooks.registries.BlockRegistry;
import io.redspace.ironsspellbooks.util.ParticleHelper;
import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.entity.chimera.ChimeraEntity;
import net.alshanex.magic_realms.entity.marcus.MarcusEntity;
import net.alshanex.magic_realms.entity.tim.TimEntity;
import net.alshanex.magic_realms.registry.MRItems;
import net.alshanex.magic_realms.util.ModTags;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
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
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.event.CurioDropsEvent;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = MagicRealms.MODID, bus = EventBusSubscriber.Bus.GAME)
public class MarcusSanctuaryEvents {

    private static final String RETURN_TAG = "MarcusSanctuaryReturn";

    private record SavedInventory(ListTag items, Tag curiosTag, int expLevel, int totalExp, float expProgress) {}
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
        Entity entity = event.getEntity();
        if (entity instanceof TimEntity || entity instanceof Bat) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onCounterSpell(CounterSpellEvent event) {
        if (event.target instanceof ChimeraEntity chimera && chimera.getMasterUUID().isPresent()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) return;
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

        BlockState clicked = level.getBlockState(event.getPos());
        if (clicked.is(Blocks.IRON_TRAPDOOR) || clicked.is(Blocks.SPRUCE_TRAPDOOR)) {
            Player player = event.getEntity();
            boolean hasKey = player.getMainHandItem().is(MRItems.DEN_KEY.get())
                    || player.getOffhandItem().is(MRItems.DEN_KEY.get());
            if (!hasKey) {
                player.displayClientMessage(
                        Component.translatable("message.magic_realms.den_trapdoor_locked").withStyle(ChatFormatting.RED),
                        true
                );
                event.setCancellationResult(InteractionResult.FAIL);
                event.setCanceled(true);
                return;
            }
            if (clicked.is(Blocks.IRON_TRAPDOOR)) {
                boolean nowOpen = !clicked.getValue(TrapDoorBlock.OPEN);
                level.setBlock(event.getPos(), clicked.setValue(TrapDoorBlock.OPEN, nowOpen), 3);
                level.playSound(null, event.getPos(),
                        nowOpen ? SoundEvents.IRON_TRAPDOOR_OPEN : SoundEvents.IRON_TRAPDOOR_CLOSE,
                        SoundSource.BLOCKS, 1.0f, 1.0f);
                if (nowOpen) {
                    player.displayClientMessage(
                            Component.translatable("message.magic_realms.den_trapdoor_unlocked").withStyle(ChatFormatting.AQUA),
                            true
                    );
                }
                if (level instanceof ServerLevel serverLevel) {
                    MarcusSanctuarySavedData.get(serverLevel).setArenaDirty(true);
                }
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

        if (!(event.getEntity().level() instanceof ServerLevel serverLevel)) return;

        // Marcus Phase 2 Lifesteal
        if (event.getSource().getEntity() instanceof MarcusEntity marcus && marcus.getPhase() == 2 && event.getNewDamage() > 0) {
            marcus.heal(event.getNewDamage() * 0.25f);
        }

        // Tupilaq revival when any non-Marcus entity is hurt within 3 blocks of downed parts (Phase 2 only)
        if (!(event.getEntity() instanceof MarcusEntity) && !(event.getEntity() instanceof ChimeraEntity)) {
            for (ChimeraEntity chimera : serverLevel.getEntitiesOfClass(ChimeraEntity.class,
                    event.getEntity().getBoundingBox().inflate(3.0), ChimeraEntity::isDowned)) {
                if (isMasterInPhase3(serverLevel, chimera)) continue;
                chimera.reassemble();
            }
        }
    }

    private static boolean isMasterInPhase3(ServerLevel level, ChimeraEntity chimera) {
        return chimera.getMasterUUID()
                .map(level::getEntity)
                .filter(e -> e instanceof MarcusEntity)
                .map(e -> ((MarcusEntity) e).getPhase() == 3)
                .orElse(false);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onPlayerDeath(LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof MarcusEntity marcus && marcus.isPhase3Frenzy()) {
            marcus.resetToPhaseOne();
        }
        if (event.getEntity().level() instanceof ServerLevel sl && isSanctuary(sl)) {
            var killed = event.getEntity();
            if (!(killed instanceof Player)
                    && !(killed instanceof MarcusEntity)
                    && !(killed instanceof ChimeraEntity)
                    && !(killed instanceof FrozenHumanoid)
                    && killed.getType().is(ModTags.TUPILAQ_PARTS)) {
                ResourceLocation typeId = BuiltInRegistries.ENTITY_TYPE.getKey(killed.getType());
                MagicManager.spawnParticles(sl, ParticleHelper.BLOOD, killed.getX(), killed.getY() + 0.5, killed.getZ(), 25, 0.4, 0.3, 0.4, 0.1, false);
                for (MarcusEntity marcus : sl.getEntitiesOfClass(MarcusEntity.class, killed.getBoundingBox().inflate(64), MarcusEntity::isAlive)) {
                    marcus.recordScatteredPart(killed.position(), typeId);
                }
            }
        }
        if (event.getEntity() instanceof ServerPlayer player && isSanctuary(player.level())) {
            ListTag invTag = new ListTag();
            player.getInventory().save(invTag);
            Tag curiosTag = CuriosApi.getCuriosInventory(player).map(ICuriosItemHandler::writeTag).orElse(null);
            SAVED_INVENTORIES.put(player.getUUID(), new SavedInventory(
                    invTag,
                    curiosTag,
                    player.experienceLevel,
                    player.totalExperience,
                    player.experienceProgress
            ));
            if (player.level() instanceof ServerLevel sl) {
                MarcusSanctuarySavedData.get(sl).setArenaDirty(true);
            }
        }
    }

    @SubscribeEvent
    public static void onCurioDrops(CurioDropsEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isSanctuary(player.level())) {
            event.setCanceled(true);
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
            if (saved.curiosTag() != null) {
                CuriosApi.getCuriosInventory(newPlayer).ifPresent(handler -> handler.readTag(saved.curiosTag()));
            }
            newPlayer.experienceLevel = saved.expLevel();
            newPlayer.totalExperience = saved.totalExp();
            newPlayer.experienceProgress = saved.expProgress();
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ServerLevel sanctuary = player.server.getLevel(MRDimensions.MARCUS_SANCTUARY);
            if (sanctuary != null) {
                sanctuary.getServer().execute(() -> MarcusSanctuaryGenerator.resetIfNeeded(sanctuary));
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getFrom().equals(MRDimensions.MARCUS_SANCTUARY) && event.getEntity() instanceof ServerPlayer player) {
            ServerLevel sanctuary = player.server.getLevel(MRDimensions.MARCUS_SANCTUARY);
            if (sanctuary != null) {
                sanctuary.getServer().execute(() -> MarcusSanctuaryGenerator.resetIfNeeded(sanctuary));
            }
        } else if (event.getTo().equals(MRDimensions.MARCUS_SANCTUARY) && event.getEntity() instanceof ServerPlayer player) {
            ServerLevel sanctuary = player.server.getLevel(MRDimensions.MARCUS_SANCTUARY);
            if (sanctuary != null) {
                if (sanctuary.players().size() <= 1 && MarcusSanctuarySavedData.get(sanctuary).isArenaDirty()) {
                    MarcusSanctuaryGenerator.buildSanctuary(sanctuary);
                    MarcusSanctuarySavedData.get(sanctuary).setInitialized(true);
                    MarcusSanctuarySavedData.get(sanctuary).setArenaDirty(false);
                } else {
                    MarcusSanctuaryGenerator.ensureInitialized(sanctuary);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!(player.level() instanceof ServerLevel sl) || !isSanctuary(sl)) return;
        if (player.isCreative() || player.isSpectator()) return;
        if (player.tickCount % 5 != 0) return;

        boolean fightActive = !sl.getEntitiesOfClass(MarcusEntity.class, new AABB(-40, 50, -40, 40, 90, 40),
                m -> m.isAlive() && !m.isDying() && (m.getTarget() != null || m.getPhase() > 1 || m.getHealth() < m.getMaxHealth())).isEmpty();
        if (!fightActive) return;

        if (player.getZ() > 19.2 || player.getY() < 62.0) {
            double clampedZ = Math.min(player.getZ(), 18.0);
            double clampedY = Math.max(player.getY(), 65.0);
            player.teleportTo(sl, Math.max(-14.0, Math.min(14.0, player.getX())), clampedY, clampedZ, player.getYRot(), player.getXRot());
            player.displayClientMessage(
                    Component.translatable("message.magic_realms.igloo_locked_bossfight").withStyle(ChatFormatting.RED),
                    true
            );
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
