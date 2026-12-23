package net.alshanex.magic_realms.world.dimension;

import io.redspace.ironsspellbooks.api.events.CounterSpellEvent;
import io.redspace.ironsspellbooks.api.events.SpellOnCastEvent;
import io.redspace.ironsspellbooks.api.events.SpellPreCastEvent;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.capabilities.magic.MagicManager;
import io.redspace.ironsspellbooks.entity.mobs.frozen_humanoid.FrozenHumanoid;
import io.redspace.ironsspellbooks.item.SpellBook;
import io.redspace.ironsspellbooks.registries.BlockRegistry;
import io.redspace.ironsspellbooks.util.ParticleHelper;
import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.block.GeoDecorBlockEntity;
import net.alshanex.magic_realms.block.IcePedestalBlock;
import net.alshanex.magic_realms.block.IceTombBlock;
import net.alshanex.magic_realms.entity.chimera.ChimeraEntity;
import net.alshanex.magic_realms.entity.humans.AbstractMercenaryEntity;
import net.alshanex.magic_realms.entity.marcus.MarcusEntity;
import net.alshanex.magic_realms.entity.marcus.MarcusIceCloneEntity;
import net.alshanex.magic_realms.entity.tim.TimEntity;
import net.alshanex.magic_realms.item.MarcusSpellbookItem;
import net.alshanex.magic_realms.registry.MRDataComponentRegistry;
import net.alshanex.magic_realms.registry.MRItems;
import net.alshanex.magic_realms.story.BossStory;
import net.alshanex.magic_realms.story.ChapterUnlocker;
import net.alshanex.magic_realms.util.ModTags;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundInitializeBorderPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.LecternMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityMobGriefingEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.alshanex.magic_realms.util.reputation.GodsReputationManager;

import java.util.Set;
import io.redspace.ironsspellbooks.damage.ISSDamageTypes;
import io.redspace.ironsspellbooks.entity.spells.ender_chain.EnderChain;
import io.redspace.ironsspellbooks.entity.spells.ice_tomb.IceTombEntity;
import io.redspace.ironsspellbooks.registries.MobEffectRegistry;
import net.alshanex.magic_realms.spells.MRBossSpellHelper;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;

@EventBusSubscriber(modid = MagicRealms.MODID, bus = EventBusSubscriber.Bus.GAME)
public class MarcusSanctuaryEvents {

    private static final String RETURN_TAG = "MarcusSanctuaryReturn";
    public static final ResourceLocation MARCUS_TOMBS_NOTE_DIALOGUE =
            ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "marcus_tombs_note");
    private static final ResourceLocation MARCUS_STORY_ID =
            ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "marcus_thorpan");
    private static final int SUBSTORY_2_CHAPTER = 6;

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
            double rx = data.getDouble("X");
            double ry = data.getDouble("Y");
            double rz = data.getDouble("Z");
            returnMercenariesWithPlayer(player, targetLevel, rx, ry, rz);
            player.teleportTo(
                    targetLevel,
                    rx, ry, rz,
                    data.getFloat("Yaw"),
                    data.getFloat("Pitch")
            );
        } else {
            ServerLevel overworld = player.server.overworld();
            BlockPos spawn = overworld.getSharedSpawnPos();
            double rx = spawn.getX() + 0.5;
            double ry = spawn.getY() + 1.0;
            double rz = spawn.getZ() + 0.5;
            returnMercenariesWithPlayer(player, overworld, rx, ry, rz);
            player.teleportTo(overworld, rx, ry, rz, 0.0F, 0.0F);
        }
    }

    public static void returnMercenariesWithPlayer(ServerPlayer player, ServerLevel targetLevel, double x, double y, double z) {
        if (targetLevel == null || targetLevel.dimension().equals(MRDimensions.MARCUS_SANCTUARY)) return;
        ServerLevel sanctuary = player.server.getLevel(MRDimensions.MARCUS_SANCTUARY);
        if (sanctuary == null) return;
        var mercs = sanctuary.getEntitiesOfClass(AbstractMercenaryEntity.class,
                new AABB(-200, -64, -200, 200, 320, 200),
                m -> m.isAlive() && player.getUUID().equals(m.getSummonerUUID()));
        for (int i = 0; i < mercs.size(); i++) {
            AbstractMercenaryEntity merc = mercs.get(i);
            merc.setStunned(false);
            merc.clearCombatState();
            double offsetX = (i - (mercs.size() - 1) / 2.0) * 1.4;
            merc.teleportTo(targetLevel, x + offsetX, y, z, Set.of(), player.getYRot(), 0.0F);
            merc.setStunned(false);
            merc.clearCombatState();
        }
    }

    public static void returnMercenariesToSavedOrigin(ServerPlayer player) {
        CompoundTag data = player.getPersistentData().getCompound(RETURN_TAG);
        ServerLevel targetLevel = null;
        if (!data.isEmpty() && data.contains("Dimension")) {
            ResourceLocation dimId = ResourceLocation.tryParse(data.getString("Dimension"));
            if (dimId != null) {
                targetLevel = player.server.getLevel(ResourceKey.create(Registries.DIMENSION, dimId));
            }
        }
        if (targetLevel != null) {
            returnMercenariesWithPlayer(player, targetLevel, data.getDouble("X"), data.getDouble("Y"), data.getDouble("Z"));
        } else {
            ServerLevel overworld = player.server.overworld();
            BlockPos spawn = overworld.getSharedSpawnPos();
            returnMercenariesWithPlayer(player, overworld, spawn.getX() + 0.5, spawn.getY() + 1.0, spawn.getZ() + 0.5);
        }
    }

    private static boolean isSanctuary(Level level) {
        return level != null && level.dimension().equals(MRDimensions.MARCUS_SANCTUARY);
    }

    @SubscribeEvent
    public static void onLevelLoad(LevelEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel serverLevel && isSanctuary(serverLevel)) {
            serverLevel.getWorldBorder().setCenter(0.0, 0.0);
            serverLevel.getWorldBorder().setSize(200.0);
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
        Entity entity = event.getEntity();
        if (entity instanceof EnderChain chain
                && chain.getVictim() instanceof MarcusEntity) {
            event.setCanceled(true);
            return;
        }
        if (!isSanctuary(event.getLevel())) return;
        if (entity instanceof TimEntity || entity instanceof Bat) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onSpellPreCast(SpellPreCastEvent event) {
        if (!isSanctuary(event.getEntity().level())) return;
        if (SpellRegistry.COUNTERSPELL_SPELL.get().getSpellId().equals(event.getSpellId())) {
            event.setCanceled(true);
            if (event.getEntity() instanceof ServerPlayer player) {
                player.displayClientMessage(
                        Component.translatable("message.magic_realms.sanctuary.counterspell_disabled").withStyle(ChatFormatting.RED),
                        true
                );
            }
        }
    }

    @SubscribeEvent
    public static void onCounterSpell(CounterSpellEvent event) {
        if (isSanctuary(event.caster.level())
                || event.target instanceof MarcusEntity
                || (event.target instanceof ChimeraEntity chimera && chimera.getMasterUUID().isPresent())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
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

        if (clicked.getBlock() instanceof IceTombBlock) {
            if (event.getEntity() instanceof ServerPlayer serverPlayer && level instanceof ServerLevel serverLevel) {
                BlockPos footPos = IceTombBlock.resolveFootPos(event.getPos(), clicked);
                BlockState footState = serverLevel.getBlockState(footPos);
                if (footState.getBlock() instanceof IceTombBlock && !footState.getValue(IceTombBlock.HAS_FLOWER)) {
                    ItemStack held = serverPlayer.getMainHandItem();
                    if (MarcusEntity.isMarcusTombFlower(held)) {
                        if (!serverPlayer.getAbilities().instabuild) {
                            held.shrink(1);
                        }
                        serverLevel.setBlock(footPos, footState.setValue(IceTombBlock.HAS_FLOWER, true), 3);
                        serverLevel.playSound(null, footPos, SoundEvents.GRASS_PLACE, SoundSource.BLOCKS, 0.9f, 1.15f);
                        serverLevel.sendParticles(ParticleTypes.SNOWFLAKE,
                                footPos.getX() + 0.5, footPos.getY() + 1.25, footPos.getZ() + 0.5,
                                8, 0.25, 0.15, 0.25, 0.01);
                        MarcusSanctuarySavedData.get(serverLevel).setArenaDirty(true);

                        if (areAllTombsFlowered(serverLevel)) {
                            spawnSpellbookOnAltar(serverLevel);
                        }
                    } else {
                        serverPlayer.displayClientMessage(
                                Component.translatable("message.magic_realms.tomb_needs_marcus_flower").withStyle(ChatFormatting.AQUA),
                                true
                        );
                    }
                    event.setCancellationResult(InteractionResult.SUCCESS);
                    event.setCanceled(true);
                    return;
                }
            }
        }

        if (clicked.getBlock() instanceof IcePedestalBlock) {
            if (event.getEntity() instanceof ServerPlayer serverPlayer && level instanceof ServerLevel serverLevel) {
                if (serverLevel.getBlockEntity(event.getPos()) instanceof GeoDecorBlockEntity pedestal) {
                    if (!pedestal.getStoredSpellbook().isEmpty()) {
                        openAltarLectern(serverPlayer, serverLevel, event.getPos(), pedestal);
                        event.setCancellationResult(InteractionResult.SUCCESS);
                        event.setCanceled(true);
                        return;
                    }
                    if (!pedestal.getRitualItem().isEmpty()) {
                        if (!pedestal.isRitualActive()) {
                            ItemStack result = pedestal.getRitualItem().copy();
                            pedestal.setRitualItem(ItemStack.EMPTY);
                            if (!serverPlayer.getInventory().add(result)) {
                                serverPlayer.drop(result, false);
                            }
                            serverLevel.playSound(null, event.getPos(), SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.8f, 1.1f);
                            MarcusSanctuarySavedData.get(serverLevel).setArenaDirty(true);
                        }
                        event.setCancellationResult(InteractionResult.SUCCESS);
                        event.setCanceled(true);
                        return;
                    }
                    ItemStack held = serverPlayer.getMainHandItem();
                    if (event.getPos().getY() < 40 && held.is(MRItems.CONTRACT_PERMANENT.get())) {
                        if (!serverPlayer.getAbilities().instabuild) {
                            held.shrink(1);
                        }
                        pedestal.startBloodPactRitual();
                        serverLevel.playSound(null, event.getPos(), SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.9f, 0.85f);
                        MarcusSanctuarySavedData.get(serverLevel).setArenaDirty(true);
                        event.setCancellationResult(InteractionResult.SUCCESS);
                        event.setCanceled(true);
                        return;
                    }
                    if (held.getItem() instanceof MarcusSpellbookItem) {
                        pedestal.setStoredSpellbook(held.copyWithCount(1));
                        if (!serverPlayer.getAbilities().instabuild) {
                            held.shrink(1);
                        }
                        serverLevel.playSound(null, event.getPos(), SoundEvents.BOOK_PUT, SoundSource.BLOCKS, 1.0f, 1.0f);
                        MarcusSanctuarySavedData.get(serverLevel).setArenaDirty(true);
                        event.setCancellationResult(InteractionResult.SUCCESS);
                        event.setCanceled(true);
                        return;
                    } else if (held.getItem() instanceof SpellBook) {
                        serverPlayer.displayClientMessage(
                                Component.translatable("message.magic_realms.altar_marcus_book_only").withStyle(ChatFormatting.RED),
                                true
                        );
                        event.setCancellationResult(InteractionResult.FAIL);
                        event.setCanceled(true);
                        return;
                    }
                }
            }
        }

        if (level instanceof ServerLevel serverLevel) {
            MarcusSanctuarySavedData.get(serverLevel).setArenaDirty(true);
        }
    }

    private static boolean areAllTombsFlowered(ServerLevel level) {
        int total = 0;
        for (BlockPos pos : BlockPos.betweenClosed(-10, 22, -10, 10, 25, 10)) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof IceTombBlock && state.getValue(IceTombBlock.PART) == BedPart.FOOT) {
                total++;
                if (!state.getValue(IceTombBlock.HAS_FLOWER)) {
                    return false;
                }
            }
        }
        return total > 0;
    }

    private static void spawnSpellbookOnAltar(ServerLevel serverLevel) {
        BlockPos altarPos = new BlockPos(0, 25, 0);
        if (!(serverLevel.getBlockEntity(altarPos) instanceof GeoDecorBlockEntity pedestal)) return;

        // Fancy effects from each tomb converging on the central altar
        for (BlockPos pos : BlockPos.betweenClosed(-10, 22, -10, 10, 25, 10)) {
            BlockState state = serverLevel.getBlockState(pos);
            if (state.getBlock() instanceof IceTombBlock && state.getValue(IceTombBlock.PART) == BedPart.FOOT) {
                double sx = pos.getX() + 0.5;
                double sy = pos.getY() + 1.3;
                double sz = pos.getZ() + 0.5;
                serverLevel.sendParticles(ParticleTypes.END_ROD, sx, sy, sz, 10, 0.2, 0.2, 0.2, 0.02);
                for (int step = 1; step <= 6; step++) {
                    double t = step / 6.0;
                    double px = sx + (0.5 - sx) * t;
                    double py = sy + (26.2 - sy) * t + Math.sin(t * Math.PI) * 0.8;
                    double pz = sz + (0.5 - sz) * t;
                    serverLevel.sendParticles(ParticleTypes.ENCHANT, px, py, pz, 2, 0.05, 0.05, 0.05, 0.02);
                }
            }
        }

        serverLevel.sendParticles(ParticleTypes.END_ROD, 0.5, 26.3, 0.5, 35, 0.4, 0.5, 0.4, 0.04);
        serverLevel.sendParticles(ParticleTypes.SOUL, 0.5, 26.2, 0.5, 16, 0.3, 0.3, 0.3, 0.02);
        serverLevel.playSound(null, altarPos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.9f, 1.3f);
        serverLevel.playSound(null, altarPos, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1.0f, 1.1f);
        serverLevel.playSound(null, altarPos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0f, 1.2f);

        ItemStack altarBook = new ItemStack(MRItems.MARCUS_SPELLBOOK.get());
        altarBook.set(MRDataComponentRegistry.ALTAR_STORY_BOOK.get(), true);
        pedestal.setStoredSpellbook(altarBook);
        pedestal.setHasStoryBook(true);
        MarcusSanctuarySavedData.get(serverLevel).setArenaDirty(true);
    }

    private static void openAltarLectern(ServerPlayer player, ServerLevel serverLevel, BlockPos altarPos, GeoDecorBlockEntity pedestal) {
        Container altarContainer = new Container() {
            @Override public int getContainerSize() { return 1; }
            @Override public boolean isEmpty() { return pedestal.getStoredSpellbook().isEmpty(); }
            @Override public ItemStack getItem(int slot) { return slot == 0 ? pedestal.getStoredSpellbook() : ItemStack.EMPTY; }

            @Override
            public ItemStack removeItem(int slot, int amount) {
                return slot == 0 ? removeItemNoUpdate(0) : ItemStack.EMPTY;
            }

            @Override
            public ItemStack removeItemNoUpdate(int slot) {
                if (slot != 0) return ItemStack.EMPTY;
                ItemStack book = pedestal.getStoredSpellbook().copy();
                if (book.isEmpty()) return ItemStack.EMPTY;

                boolean wasStoryBook = pedestal.hasStoryBook();
                pedestal.setStoredSpellbook(ItemStack.EMPTY);
                pedestal.setHasStoryBook(false);
                book.remove(MRDataComponentRegistry.ALTAR_STORY_BOOK.get());
                serverLevel.playSound(null, altarPos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.8f, 1.1f);
                MarcusSanctuarySavedData.get(serverLevel).setArenaDirty(true);

                if (wasStoryBook) {
                    onAltarStoryBookTaken(player, serverLevel);
                }
                return book;
            }

            @Override
            public void setItem(int slot, ItemStack stack) {
                if (slot == 0) pedestal.setStoredSpellbook(stack);
            }

            @Override public void setChanged() { pedestal.setChanged(); }

            @Override
            public boolean stillValid(Player p) {
                return !pedestal.isRemoved()
                        && !pedestal.getStoredSpellbook().isEmpty()
                        && p.distanceToSqr(altarPos.getX() + 0.5, altarPos.getY() + 0.5, altarPos.getZ() + 0.5) <= 64.0;
            }

            @Override public void clearContent() { pedestal.setStoredSpellbook(ItemStack.EMPTY); }
        };

        player.openMenu(new SimpleMenuProvider(
                (containerId, inv, p) -> new LecternMenu(containerId, altarContainer, new SimpleContainerData(1)),
                pedestal.getStoredSpellbook().getHoverName()
        ));
    }

    private static void onAltarStoryBookTaken(ServerPlayer player, ServerLevel serverLevel) {
        // Turn Lila's tomb flower (ICE_TOMB_WITH_HAT) light purple
        for (BlockPos pos : BlockPos.betweenClosed(-10, 22, -10, 10, 25, 10)) {
            BlockState state = serverLevel.getBlockState(pos);
            if (state.getBlock() instanceof IceTombBlock tomb
                    && tomb.isWithHat()
                    && state.getValue(IceTombBlock.PART) == BedPart.FOOT
                    && state.getValue(IceTombBlock.HAS_FLOWER)
                    && !state.getValue(IceTombBlock.LILA_FLOWER)) {
                serverLevel.setBlock(pos, state.setValue(IceTombBlock.LILA_FLOWER, true), 3);
                serverLevel.sendParticles(ParticleTypes.END_ROD,
                        pos.getX() + 0.5, pos.getY() + 1.3, pos.getZ() + 0.5,
                        16, 0.3, 0.3, 0.3, 0.02);
                serverLevel.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0f, 1.3f);
            }
        }

        // Unlock Substory 2 ("The Last Grave") in the same style as discovery unlocks
        Component unlockMsg = Component.translatable("message.magic_realms.structure_memory_unlocked",
                        BossStory.chapterTitleComponent(MARCUS_STORY_ID, SUBSTORY_2_CHAPTER)
                                .withStyle(ChatFormatting.GOLD))
                .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC);

        ChapterUnlocker.Result result = ChapterUnlocker.tryUnlock(
                player, MARCUS_STORY_ID, SUBSTORY_2_CHAPTER, unlockMsg, null
        );
        if (result.isUnlocked()) {
            player.giveExperiencePoints(200);
            GodsReputationManager.shiftReputation(player, 20, null);
            double x = player.getX();
            double y = player.getY();
            double z = player.getZ();
            for (int i = 0; i < 40; i++) {
                double angle = (Math.PI * 2.0 / 40) * i;
                double spread = 1.5 + serverLevel.random.nextDouble();
                serverLevel.sendParticles(ParticleTypes.ENCHANT, x, y + 1.0, z, 0,
                        Math.cos(angle) * spread,
                        (serverLevel.random.nextDouble() - 0.25) * spread,
                        Math.sin(angle) * spread,
                        1.0);
            }
            serverLevel.sendParticles(ParticleTypes.END_ROD, x, y + 0.1, z, 14, 0.2, 0.4, 0.2, 0.02);
            serverLevel.sendParticles(ParticleTypes.SOUL, x, y + 0.1, z, 6, 0.3, 0.05, 0.3, 0.01);
            serverLevel.playSound(null, x, y, z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9F, 1.2F);
            serverLevel.playSound(null, x, y, z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.3F, 1.7F);
        }
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getSource().getEntity() instanceof MarcusIceCloneEntity clone && !clone.isShattering()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent.Post event) {
        if (event.getEntity().level() instanceof ServerLevel serverLevel && isSanctuary(serverLevel)) {
            MarcusSanctuarySavedData.get(serverLevel).setArenaDirty(true);
        }

        if (!(event.getEntity().level() instanceof ServerLevel serverLevel)) return;

        // Marcus Phase 2 Lifesteal & Freeze effect clearing
        if (event.getSource().getEntity() instanceof MarcusEntity marcus) {
            if (marcus.getPhase() == 2 && event.getNewDamage() > 0) {
                marcus.heal(event.getNewDamage() * 0.25f);
            }
            if (event.getSource().is(ISSDamageTypes.ICE_MAGIC)
                    || event.getEntity().hasEffect(MobEffectRegistry.CHILLED)
                    || event.getEntity().getTicksFrozen() > 0) {
                MarcusEntity.clearFreezeBlockedEffects(event.getEntity());
            }
        }

        // Tupilaq revival when any non-Marcus entity is hurt within 3 blocks of downed parts (Phase 2 only)
        if (!(event.getEntity() instanceof MarcusEntity)
                && !(event.getEntity() instanceof MarcusIceCloneEntity)
                && !(event.getEntity() instanceof ChimeraEntity)) {
            for (ChimeraEntity chimera : serverLevel.getEntitiesOfClass(ChimeraEntity.class,
                    event.getEntity().getBoundingBox().inflate(3.0), ChimeraEntity::isDowned)) {
                if (isMasterInPhase3(serverLevel, chimera)) continue;
                chimera.reassemble();
            }
        }
    }

    @SubscribeEvent
    public static void onMobEffectAdded(MobEffectEvent.Added event) {
        if (event.getEntity().level().isClientSide) return;
        if (event.getEffectSource() instanceof MarcusEntity
                && event.getEffectInstance().getEffect().is(MobEffectRegistry.CHILLED)) {
            MarcusEntity.clearFreezeBlockedEffects(event.getEntity());
        }
    }

    private static boolean isMasterInPhase3(ServerLevel level, ChimeraEntity chimera) {
        return chimera.getMasterUUID()
                .map(level::getEntity)
                .filter(e -> e instanceof MarcusEntity)
                .map(e -> ((MarcusEntity) e).isPhase3OrTransitioningTo3())
                .orElse(false);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onPlayerDeath(LivingDeathEvent event) {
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
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onSanctuaryPlayerDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !isSanctuary(player.level())) {
            return;
        }

        // Only runs if no other mod prevented the death; cancel death so inventory/curios/XP stay intact
        event.setCanceled(true);

        if (MagicData.getPlayerMagicData(player).isCasting()) {
            Utils.serverSideCancelCast(player);
        }
        player.stopUsingItem();
        player.closeContainer();
        player.removeAllEffects();
        player.clearFire();
        player.setTicksFrozen(0);
        player.setAirSupply(player.getMaxAirSupply());
        player.setHealth(player.getMaxHealth());
        player.getFoodData().setFoodLevel(20);
        player.getFoodData().setSaturation(5.0f);
        player.fallDistance = 0.0f;
        player.setDeltaMovement(0.0, 0.0, 0.0);
        player.setLastHurtByMob(null);
        player.setLastHurtMob(null);
        player.getCombatTracker().recheckStatus();
        player.awardStat(Stats.DEATHS);

        if (player.level() instanceof ServerLevel sl) {
            MarcusSanctuarySavedData.get(sl).setArenaDirty(true);
        }

        // Return brought mercenaries to the original dimension first, resetting stun and combat state
        returnMercenariesToSavedOrigin(player);

        // Teleport the player to their spawnpoint
        DimensionTransition respawn = player.findRespawnPositionAndUseSpawnBlock(true, DimensionTransition.DO_NOTHING);
        player.teleportTo(
                respawn.newLevel(),
                respawn.pos().x,
                respawn.pos().y,
                respawn.pos().z,
                Set.of(),
                respawn.yRot(),
                respawn.xRot()
        );
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            returnMercenariesWithPlayer(player, player.serverLevel(), player.getX(), player.getY(), player.getZ());
            ServerLevel sanctuary = player.server.getLevel(MRDimensions.MARCUS_SANCTUARY);
            if (sanctuary != null) {
                sanctuary.getServer().execute(() -> MarcusSanctuaryGenerator.resetIfNeeded(sanctuary));
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getFrom().equals(MRDimensions.MARCUS_SANCTUARY) && event.getEntity() instanceof ServerPlayer player) {
            returnMercenariesWithPlayer(player, player.serverLevel(), player.getX(), player.getY(), player.getZ());
            player.server.execute(() ->
                    player.connection.send(new ClientboundInitializeBorderPacket(player.serverLevel().getWorldBorder())));
            ServerLevel sanctuary = player.server.getLevel(MRDimensions.MARCUS_SANCTUARY);
            if (sanctuary != null) {
                sanctuary.getServer().execute(() -> MarcusSanctuaryGenerator.resetIfNeeded(sanctuary));
            }
        } else if (event.getTo().equals(MRDimensions.MARCUS_SANCTUARY) && event.getEntity() instanceof ServerPlayer player) {
            ServerLevel sanctuary = player.server.getLevel(MRDimensions.MARCUS_SANCTUARY);
            if (sanctuary != null) {
                sanctuary.getWorldBorder().setCenter(0.0, 0.0);
                sanctuary.getWorldBorder().setSize(200.0);
                player.server.execute(() ->
                        player.connection.send(new ClientboundInitializeBorderPacket(sanctuary.getWorldBorder())));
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
    public static void onFireSpellThaw(SpellOnCastEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !isSanctuary(player.level())) return;
        if (event.getSchoolType().equals(SchoolRegistry.FIRE.get()) && player.getTicksFrozen() > 0) {
            player.setTicksFrozen(Math.max(0, player.getTicksFrozen() - 45));
        }
    }

    public static boolean isBossfightActive(ServerLevel sl) {
        return !sl.getEntitiesOfClass(MarcusEntity.class, new AABB(-40, 50, -40, 40, 90, 40),
                m -> m.isAlive() && !m.isDying() && (m.getIntroState() != MarcusEntity.INTRO_SITTING
                        || m.getTarget() != null || m.getPhase() > 1 || m.getHealth() < m.getMaxHealth())).isEmpty();
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!(player.level() instanceof ServerLevel sl) || !isSanctuary(sl)) return;
        if (player.getVehicle() instanceof IceTombEntity tomb && !tomb.isRemoved()) {
            player.setShiftKeyDown(false);
        }
        if (player.getTicksFrozen() > 0 && MRBossSpellHelper.isWarmFromFire(player)) {
            player.setTicksFrozen(Math.max(0, player.getTicksFrozen() - 3));
        }

        if (isBossfightActive(sl)) {
            // Prevent anyone (players, mercenaries, Marcus, Tupilaqs) from going behind the throne (z < -16.0) during the fight
            if (!player.isCreative() && !player.isSpectator()
                    && player.getY() >= 62.0 && Math.abs(player.getX()) <= 16.0 && player.getZ() < -16.0) {
                player.teleportTo(sl, player.getX(), Math.max(64.0, player.getY()), -15.5, player.getYRot(), player.getXRot());
            }
            for (MarcusEntity marcus : sl.getEntitiesOfClass(MarcusEntity.class,
                    new AABB(-20, 62, -22, 20, 90, 22),
                    m -> m.isAlive() && m.getIntroState() != MarcusEntity.INTRO_SITTING)) {
                if (marcus.getZ() < -16.0) {
                    marcus.teleportTo(sl, marcus.getX(), Math.max(64.0, marcus.getY()), -15.2, Set.of(), marcus.getYRot(), marcus.getXRot());
                    marcus.getNavigation().stop();
                }
            }
            for (ChimeraEntity tupilaq : sl.getEntitiesOfClass(ChimeraEntity.class,
                    new AABB(-20, 62, -22, 20, 90, 22),
                    ChimeraEntity::isAlive)) {
                if (tupilaq.getZ() < -16.0) {
                    tupilaq.teleportTo(sl, tupilaq.getX(), Math.max(64.0, tupilaq.getY()), -15.2, Set.of(), tupilaq.getYRot(), tupilaq.getXRot());
                    tupilaq.getNavigation().stop();
                }
            }
        }

        if (player.tickCount % 5 != 0) return;

        if (!isBossfightActive(sl)) return;

        for (AbstractMercenaryEntity merc : sl.getEntitiesOfClass(AbstractMercenaryEntity.class,
                new AABB(-200, -64, -200, 200, 320, 200),
                m -> m.isAlive() && player.getUUID().equals(m.getSummonerUUID()))) {
            if (merc.getZ() > 19.2 || merc.getZ() < -16.0 || Math.abs(merc.getX()) > 16.0 || merc.getY() < 62.0) {
                merc.teleportTo(sl, 0.5, 65.0, 12.0, Set.of(), 180.0f, 0.0f);
                merc.getNavigation().stop();
            }
        }

        if (player.isCreative() || player.isSpectator()) return;

        if (player.getZ() > 19.2 || player.getZ() < -19.0 || Math.abs(player.getX()) > 16.0 || player.getY() < 62.0) {
            player.teleportTo(sl, 0.5, 65.0, 12.0, 180.0f, 0.0f);
            player.displayClientMessage(
                    Component.translatable("message.magic_realms.igloo_locked_bossfight").withStyle(ChatFormatting.RED),
                    true
            );
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isSanctuary(player.level())) {
            ServerLevel sanctuary = player.serverLevel();
            sanctuary.getWorldBorder().setCenter(0.0, 0.0);
            sanctuary.getWorldBorder().setSize(200.0);
            player.server.execute(() ->
                    player.connection.send(new ClientboundInitializeBorderPacket(sanctuary.getWorldBorder())));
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

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onMarcusEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getTarget() instanceof MarcusEntity
                || event.getTarget() instanceof MarcusIceCloneEntity
                || event.getTarget() instanceof ChimeraEntity) {
            event.setCancellationResult(InteractionResult.FAIL);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onMarcusEntityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (event.getTarget() instanceof MarcusEntity
                || event.getTarget() instanceof MarcusIceCloneEntity
                || event.getTarget() instanceof ChimeraEntity) {
            event.setCancellationResult(InteractionResult.FAIL);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onIceTombDismount(EntityMountEvent event) {
        if (event.isMounting() && (event.getEntityMounting() instanceof MarcusEntity
                || event.getEntityMounting() instanceof MarcusIceCloneEntity
                || event.getEntityMounting() instanceof ChimeraEntity)) {
            event.setCanceled(true);
            return;
        }
        if (!event.isDismounting()) return;
        if (!(event.getEntity() instanceof Player player) || player.isCreative() || player.isSpectator()) return;
        if (event.getEntityBeingMounted() instanceof IceTombEntity tomb
                && !tomb.isRemoved()
                && !player.isRemoved()
                && (isSanctuary(tomb.level()) || !tomb.canEntityDismount(player))) {
            event.setCanceled(true);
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
