package net.alshanex.magic_realms.world.dimension;

import io.redspace.ironsspellbooks.api.events.SpellPreCastEvent;
import io.redspace.ironsspellbooks.entity.spells.sunbeam.SunbeamEntity;
import io.redspace.ironsspellbooks.registries.SoundRegistry;
import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.entity.tavernkeep.TrialBunnyEntity;
import net.alshanex.magic_realms.entity.tavernkeep.TrialTavernKeeperEntity;
import net.alshanex.magic_realms.registry.MRItems;
import net.alshanex.magic_realms.story.StoryHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundInitializeBorderPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.EnumSet;
import java.util.List;

/**
 * Manages the Tavernkeeper's Trial of Light dimension:
 * <ul>
 *     <li>Allocates isolated 50x50 arenas divided into 5x5 (10x10) sections per player.</li>
 *     <li>Bans spellcasting and clears/blocks all active mob effects inside the Trial.</li>
 *     <li>Enforces the 50x50 arena boundary via per-player world border and position clamping.</li>
 *     <li>Fails and returns the player if hit once; rewards the Blood Altar upon surviving 2 minutes.</li>
 * </ul>
 */
@EventBusSubscriber(modid = MagicRealms.MODID, bus = EventBusSubscriber.Bus.GAME)
public final class TavernTrialEvents {
    private static final int ARENA_SPACING = 512;
    private static final ResourceLocation MARCUS_STORY_ID =
            ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "marcus_thorpan");
    private static final int TOMBS_SUBSTORY_CHAPTER = 6;

    private TavernTrialEvents() {}

    public static boolean isTrial(Level level) {
        return level != null && level.dimension().equals(MRDimensions.TAVERNKEEPER_TRIAL);
    }

    public static void startTrial(ServerPlayer player) {
        if (isTrial(player.level())) return;
        if (!StoryHelper.getPlayerLoreProgress(player).hasPage(MARCUS_STORY_ID, TOMBS_SUBSTORY_CHAPTER)) {
            return;
        }
        ServerLevel trialLevel = player.server.getLevel(MRDimensions.TAVERNKEEPER_TRIAL);
        if (trialLevel == null) {
            player.sendSystemMessage(Component.literal("Trial dimension is not loaded.").withStyle(ChatFormatting.RED));
            return;
        }

        TavernTrialSavedData data = TavernTrialSavedData.get(trialLevel);
        int slot = data.allocateSlot();
        int centerX = slot * ARENA_SPACING;

        data.putTrial(player.getUUID(), new TavernTrialSavedData.TrialEntry(
                slot,
                player.level().dimension().location(),
                player.getX(),
                player.getY(),
                player.getZ(),
                player.getYRot(),
                player.getXRot()
        ));

        buildArena(trialLevel, centerX);
        cleanupArenaEntities(trialLevel, centerX);

        player.removeAllEffects();
        player.teleportTo(trialLevel, centerX + 0.5, 64.0, 16.5, EnumSet.noneOf(RelativeMovement.class), 180.0f, 0.0f);
        sendTrialBorder(player, centerX);

        TrialTavernKeeperEntity keeper = new TrialTavernKeeperEntity(trialLevel, player.getUUID(), centerX);
        keeper.moveTo(centerX + 0.5, 65.0, 0.5, 0.0f, 0.0f);
        trialLevel.addFreshEntity(keeper);

        TrialBunnyEntity bunny = new TrialBunnyEntity(trialLevel, player.getUUID(), centerX);
        bunny.moveTo(centerX + 0.5, 64.0, -16.5, 0.0f, 0.0f);
        trialLevel.addFreshEntity(bunny);

        trialLevel.playSound(null, centerX + 0.5, 65.0, 0.5, SoundRegistry.CLEANSE_CAST.get(), SoundSource.HOSTILE, 1.4f, 1.0f);
        player.sendSystemMessage(Component.translatable("message.magic_realms.trial.start").withStyle(ChatFormatting.GOLD));
    }

    public static void failTrial(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel trialLevel) || !isTrial(trialLevel)) return;
        player.sendSystemMessage(Component.translatable("message.magic_realms.trial.failed").withStyle(ChatFormatting.RED));
        returnPlayerFromTrial(player, trialLevel, false);
    }

    public static void completeTrial(ServerPlayer player, TrialTavernKeeperEntity keeper) {
        if (!(player.level() instanceof ServerLevel trialLevel) || !isTrial(trialLevel)) return;
        player.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0f, 1.0f);
        player.sendSystemMessage(Component.translatable("message.magic_realms.trial.success").withStyle(ChatFormatting.GOLD));
        returnPlayerFromTrial(player, trialLevel, true);
    }

    private static void returnPlayerFromTrial(ServerPlayer player, ServerLevel trialLevel, boolean grantReward) {
        TavernTrialSavedData data = TavernTrialSavedData.get(trialLevel);
        TavernTrialSavedData.TrialEntry entry = data.removeTrial(player.getUUID());

        int centerX = entry != null ? entry.slotIndex() * ARENA_SPACING : Math.round((float) player.getX() / ARENA_SPACING) * ARENA_SPACING;
        cleanupArenaEntities(trialLevel, centerX);

        ServerLevel targetLevel = null;
        if (entry != null) {
            ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, entry.returnDim());
            targetLevel = player.server.getLevel(key);
        }
        if (targetLevel == null || targetLevel == trialLevel) {
            targetLevel = player.server.overworld();
        }

        double rx = entry != null ? entry.x() : targetLevel.getSharedSpawnPos().getX() + 0.5;
        double ry = entry != null ? entry.y() : targetLevel.getSharedSpawnPos().getY() + 1.0;
        double rz = entry != null ? entry.z() : targetLevel.getSharedSpawnPos().getZ() + 0.5;
        float yRot = entry != null ? entry.yRot() : player.getYRot();
        float xRot = entry != null ? entry.xRot() : player.getXRot();

        player.teleportTo(targetLevel, rx, ry, rz, EnumSet.noneOf(RelativeMovement.class), yRot, xRot);
        player.connection.send(new ClientboundInitializeBorderPacket(targetLevel.getWorldBorder()));

        if (grantReward) {
            ItemStack reward = new ItemStack(MRItems.BLOOD_ALTAR.get(), 1);
            if (!player.getInventory().add(reward)) {
                player.drop(reward, false);
            }
        }
    }

    private static void buildArena(ServerLevel level, int centerX) {
        int minX = centerX - 25;
        int maxX = centerX + 24;
        int minZ = -25;
        int maxZ = 24;

        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                int localX = (x - minX) % 10;
                int localZ = (z - minZ) % 10;
                boolean isCorner = (localX == 0 && localZ == 0)
                        || (x == maxX && localZ == 0)
                        || (localX == 0 && z == maxZ)
                        || (x == maxX && z == maxZ);
                boolean isSectionBorder = localX == 0 || localZ == 0 || x == maxX || z == maxZ;

                BlockState floorState;
                if (isCorner) {
                    floorState = Blocks.OCHRE_FROGLIGHT.defaultBlockState();
                } else if (isSectionBorder) {
                    floorState = Blocks.GOLD_BLOCK.defaultBlockState();
                } else {
                    floorState = ((x + z) & 1) == 0
                            ? Blocks.SMOOTH_QUARTZ.defaultBlockState()
                            : Blocks.QUARTZ_BRICKS.defaultBlockState();
                }
                level.setBlock(new BlockPos(x, 63, z), floorState, 2);
                level.setBlock(new BlockPos(x, 62, z), Blocks.BEDROCK.defaultBlockState(), 2);
            }
        }

        // Enclose the center 10x10 section along its symmetrical 1-block gold grid lines so players cannot enter it
        int cMinX = centerX - 5;
        int cMaxX = centerX + 5;
        int cMinZ = -5;
        int cMaxZ = 5;
        for (int x = cMinX; x <= cMaxX; x++) {
            for (int z = cMinZ; z <= cMaxZ; z++) {
                boolean onEdge = x == cMinX || x == cMaxX || z == cMinZ || z == cMaxZ;
                if (onEdge) {
                    for (int y = 64; y <= 67; y++) {
                        level.setBlock(new BlockPos(x, y, z), Blocks.BARRIER.defaultBlockState(), 2);
                    }
                }
            }
        }

        // Raised 3x3 center dais for the Trial Tavernkeeper
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockState dais = (dx == 0 && dz == 0)
                        ? Blocks.GOLD_BLOCK.defaultBlockState()
                        : Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState();
                level.setBlock(new BlockPos(centerX + dx, 64, dz), dais, 2);
            }
        }
    }

    private static void cleanupArenaEntities(ServerLevel trialLevel, int centerX) {
        AABB box = new AABB(centerX - 32, -64, -32, centerX + 32, 320, 32);
        List<TrialTavernKeeperEntity> keepers = trialLevel.getEntitiesOfClass(TrialTavernKeeperEntity.class, box);
        for (TrialTavernKeeperEntity k : keepers) {
            k.cleanupBossBar();
            k.discard();
        }
        List<SunbeamEntity> beams = trialLevel.getEntitiesOfClass(SunbeamEntity.class, box);
        for (SunbeamEntity b : beams) {
            b.discard();
        }
        List<TrialBunnyEntity> bunnies = trialLevel.getEntitiesOfClass(TrialBunnyEntity.class, box);
        for (TrialBunnyEntity bunny : bunnies) {
            bunny.discard();
        }
    }

    private static void sendTrialBorder(ServerPlayer player, int centerX) {
        WorldBorder border = new WorldBorder();
        border.setCenter(centerX, 0.0);
        border.setSize(50.0);
        border.setWarningBlocks(0);
        border.setWarningTime(0);
        player.connection.send(new ClientboundInitializeBorderPacket(border));
    }

    @SubscribeEvent
    public static void onSpellPreCast(SpellPreCastEvent event) {
        if (!isTrial(event.getEntity().level())) return;
        event.setCanceled(true);
        if (event.getEntity() instanceof ServerPlayer player) {
            player.displayClientMessage(
                    Component.translatable("message.magic_realms.trial.no_spells").withStyle(ChatFormatting.RED),
                    true
            );
        }
    }

    @SubscribeEvent
    public static void onEffectApplicable(MobEffectEvent.Applicable event) {
        if (isTrial(event.getEntity().level())) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!isTrial(player.level())) return;

        if (!player.getActiveEffects().isEmpty()) {
            player.removeAllEffects();
        }

        TavernTrialSavedData.TrialEntry entry = TavernTrialSavedData.get(player.serverLevel()).getTrial(player.getUUID());
        if (entry == null) return;

        int centerX = entry.slotIndex() * ARENA_SPACING;
        double minX = centerX - 24.5;
        double maxX = centerX + 24.5;
        double minZ = -24.5;
        double maxZ = 24.5;
        double cx = Mth.clamp(player.getX(), minX, maxX);
        double cz = Mth.clamp(player.getZ(), minZ, maxZ);

        // Keep players outside the central 10x10 Tavernkeeper sanctuary zone
        double cMinX = centerX - 5.3;
        double cMaxX = centerX + 5.8;
        double cMinZ = -5.3;
        double cMaxZ = 5.8;
        if (cx > cMinX && cx < cMaxX && cz > cMinZ && cz < cMaxZ) {
            double dLeft = cx - cMinX;
            double dRight = cMaxX - cx;
            double dTop = cz - cMinZ;
            double dBottom = cMaxZ - cz;
            double minD = Math.min(Math.min(dLeft, dRight), Math.min(dTop, dBottom));
            if (minD == dLeft) cx = cMinX;
            else if (minD == dRight) cx = cMaxX;
            else if (minD == dTop) cz = cMinZ;
            else cz = cMaxZ;
        }

        if (cx != player.getX() || cz != player.getZ()) {
            player.teleportTo(cx, Math.max(64.0, player.getY()), cz);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getTarget() instanceof TrialBunnyEntity || isTrial(event.getLevel())) {
            event.setCancellationResult(InteractionResult.FAIL);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onEntityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (event.getTarget() instanceof TrialBunnyEntity || isTrial(event.getLevel())) {
            event.setCancellationResult(InteractionResult.FAIL);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (isTrial(event.getLevel())) {
            event.setCancellationResult(InteractionResult.FAIL);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlayerDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!isTrial(player.level())) return;

        event.setCanceled(true);
        failTrial(player);
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (isTrial(player.level()) && player.level() instanceof ServerLevel trialLevel) {
            returnPlayerFromTrial(player, trialLevel, false);
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (isTrial(player.level()) && player.level() instanceof ServerLevel trialLevel) {
            returnPlayerFromTrial(player, trialLevel, false);
        }
    }
}
