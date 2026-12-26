package net.alshanex.magic_realms.util.reputation;

import net.alshanex.magic_realms.data.GodsReputationData;
import net.alshanex.magic_realms.entity.humans.RandomHumanEntity;
import net.alshanex.magic_realms.registry.MREntityRegistry;
import net.alshanex.magic_realms.network.ClaimRaidSpoilPacket;
import net.alshanex.magic_realms.network.OpenRaidSpoilsPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Coordinates bandit participation in raids and faction-specific raid objectives/rewards
 * for Preservationists vs. Eradicators (including mixed-faction multiplayer).
 */
public final class RaidManagerHelper {

    private static final double RAID_PARTICIPANT_RADIUS = 96.0;
    private static final int RAID_VICTORY_REP = 12;
    private static final int MAX_LOOT_PER_VILLAGER = 3;
    private static final int MAX_SPOILS_SLOTS = 36;
    private static final Map<UUID, List<ItemStack>> PENDING_SPOILS = new ConcurrentHashMap<>();

    public static void onWaveSpawn(Raid raid, ServerLevel level, BlockPos spawnPos, int groupsSpawned) {
        if (!(raid instanceof IRaidExtension ext)) return;

        int banditCount = groupsSpawned >= 3 ? 2 : 1;
        for (int i = 0; i < banditCount; i++) {
            double ox = (level.random.nextDouble() - 0.5) * 4.0;
            double oz = (level.random.nextDouble() - 0.5) * 4.0;
            BlockPos candidate = BlockPos.containing(spawnPos.getX() + 0.5 + ox, spawnPos.getY(), spawnPos.getZ() + 0.5 + oz);
            BlockPos surface = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, candidate);

            RandomHumanEntity bandit = new RandomHumanEntity(MREntityRegistry.HUMAN.get(), level);
            bandit.setFaction(GodsReputationData.GodFaction.ERADICATORS);
            bandit.moveTo(surface.getX() + 0.5, surface.getY(), surface.getZ() + 0.5, level.random.nextFloat() * 360.0f, 0.0f);
            bandit.finalizeSpawn(level, level.getCurrentDifficultyAt(surface), MobSpawnType.EVENT, null);
            var followRange = bandit.getAttribute(Attributes.FOLLOW_RANGE);
            if (followRange != null && followRange.getBaseValue() < 48.0) {
                followRange.setBaseValue(48.0);
            }
            bandit.joinRaid(raid.getId(), raid.getCenter());

            if (level.addFreshEntity(bandit)) {
                ext.magic_realms$getRaidBandits().add(bandit.getUUID());
                ext.magic_realms$addTotalHealth(bandit.getMaxHealth());
            }
        }
    }

    public static int countAliveBandits(Raid raid, ServerLevel level) {
        if (!(raid instanceof IRaidExtension ext)) return 0;
        Set<UUID> ids = ext.magic_realms$getRaidBandits();
        if (ids.isEmpty()) return 0;

        int count = 0;
        Iterator<UUID> it = ids.iterator();
        while (it.hasNext()) {
            Entity e = level.getEntity(it.next());
            if (e instanceof RandomHumanEntity bandit && bandit.isAlive()) {
                count++;
            } else {
                it.remove();
            }
        }
        return count;
    }

    public static float sumAliveBanditHealth(Raid raid, ServerLevel level) {
        if (!(raid instanceof IRaidExtension ext)) return 0.0f;
        Set<UUID> ids = ext.magic_realms$getRaidBandits();
        if (ids.isEmpty()) return 0.0f;

        float total = 0.0f;
        for (UUID id : ids) {
            Entity e = level.getEntity(id);
            if (e instanceof RandomHumanEntity bandit && bandit.isAlive()) {
                total += bandit.getHealth();
            }
        }
        return total;
    }

    public static void recordVillagerLoot(Raid raid, Villager villager) {
        if (!(raid instanceof IRaidExtension ext)) return;
        MerchantOffers offers = villager.getOffers();
        if (offers.isEmpty()) return;

        List<ItemStack> specials = new ArrayList<>();
        List<ItemStack> fallbacks = new ArrayList<>();
        for (MerchantOffer offer : offers) {
            ItemStack result = offer.getResult();
            if (result.isEmpty()) continue;
            if (!result.is(Items.EMERALD)) {
                specials.add(result.copy());
            } else {
                fallbacks.add(result.copy());
            }
        }

        List<ItemStack> pool = !specials.isEmpty() ? specials : fallbacks;
        int added = 0;
        for (ItemStack stack : pool) {
            if (added >= MAX_LOOT_PER_VILLAGER) break;
            ext.magic_realms$getCapturedVillagerLoot().add(stack);
            added++;
        }
    }

    public static void syncBossBarPlayers(Raid raid, ServerLevel level) {
        if (!(raid instanceof IRaidExtension ext)) return;

        ServerBossEvent vanillaBar = ext.magic_realms$getVanillaRaidEvent();
        ServerBossEvent eradBar = ext.magic_realms$getEradicatorRaidEvent();
        AABB area = new AABB(raid.getCenter()).inflate(RAID_PARTICIPANT_RADIUS);

        Set<UUID> inRangeEradicators = new HashSet<>();
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, area, p -> !p.isSpectator())) {
            if (GodsReputationManager.getFaction(player) == GodsReputationData.GodFaction.ERADICATORS) {
                inRangeEradicators.add(player.getUUID());
                vanillaBar.removePlayer(player);
                eradBar.addPlayer(player);
            } else {
                eradBar.removePlayer(player);
            }
        }

        for (ServerPlayer tracked : new ArrayList<>(eradBar.getPlayers())) {
            if (!inRangeEradicators.contains(tracked.getUUID())) {
                eradBar.removePlayer(tracked);
            }
        }
    }

    public static void onRaidTick(Raid raid, ServerLevel level) {
        if (!(raid instanceof IRaidExtension ext)) return;

        // Track Eradicator players entering the active raid and update their separate villager-based bossbar
        if (raid.isStarted() && !raid.isStopped()) {
            AABB area = new AABB(raid.getCenter()).inflate(RAID_PARTICIPANT_RADIUS);
            for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, area, p -> !p.isSpectator())) {
                if (GodsReputationManager.getFaction(player) == GodsReputationData.GodFaction.ERADICATORS) {
                    if (ext.magic_realms$getEradicatorParticipants().add(player.getUUID())) {
                        player.sendSystemMessage(Component.translatable("message.magic_realms.raid.eradicator_joined")
                                .withStyle(ChatFormatting.DARK_RED));
                    }
                }
            }
        }

        if (level.getGameTime() % 10L == 0L || raid.isVictory() || raid.isLoss()) {
            updateEradicatorBossBar(raid, ext, level);
        }

        if (!ext.magic_realms$isRewardsGranted() && (raid.isVictory() || raid.isLoss())) {
            ext.magic_realms$setRewardsGranted(true);
            grantCompletionRewards(raid, ext, level);
        }

        if (raid.isStopped()) {
            for (UUID id : ext.magic_realms$getRaidBandits()) {
                Entity e = level.getEntity(id);
                if (e instanceof RandomHumanEntity bandit) {
                    bandit.leaveRaid();
                }
            }
        }
    }

    private static void grantCompletionRewards(Raid raid, IRaidExtension ext, ServerLevel level) {
        AABB area = new AABB(raid.getCenter()).inflate(RAID_PARTICIPANT_RADIUS);
        List<ServerPlayer> nearby = level.getEntitiesOfClass(ServerPlayer.class, area, p -> !p.isSpectator());

        if (raid.isVictory()) {
            // Preservationist / non-Eradicator victory: grant Preservationist reputation
            for (ServerPlayer player : nearby) {
                if (GodsReputationManager.getFaction(player) != GodsReputationData.GodFaction.ERADICATORS) {
                    GodsReputationManager.shiftReputation(player, RAID_VICTORY_REP, null);
                }
            }
        } else if (raid.isLoss()) {
            // Village wiped out -> Eradicator victory: grant Eradicator reputation + villager trade loot
            List<ServerPlayer> eradicators = new ArrayList<>();
            for (ServerPlayer player : nearby) {
                if (GodsReputationManager.getFaction(player) == GodsReputationData.GodFaction.ERADICATORS) {
                    eradicators.add(player);
                }
            }
            for (UUID uuid : ext.magic_realms$getEradicatorParticipants()) {
                if (level.getPlayerByUUID(uuid) instanceof ServerPlayer sp
                        && !sp.isSpectator()
                        && !eradicators.contains(sp)
                        && sp.distanceToSqr(raid.getCenter().getX() + 0.5, raid.getCenter().getY(), raid.getCenter().getZ() + 0.5) <= 128.0 * 128.0
                        && GodsReputationManager.getFaction(sp) == GodsReputationData.GodFaction.ERADICATORS) {
                    eradicators.add(sp);
                }
            }

            if (eradicators.isEmpty()) return;

            for (ServerPlayer player : eradicators) {
                GodsReputationManager.shiftReputation(player, -RAID_VICTORY_REP, null);
                player.sendSystemMessage(Component.translatable("message.magic_realms.raid.eradicator_victory")
                        .withStyle(ChatFormatting.DARK_RED));
            }

            List<ItemStack> loot = ext.magic_realms$getCapturedVillagerLoot();
            if (!loot.isEmpty()) {
                List<List<ItemStack>> perPlayer = new ArrayList<>();
                for (int i = 0; i < eradicators.size(); i++) {
                    perPlayer.add(new ArrayList<>());
                }
                for (int i = 0; i < loot.size(); i++) {
                    List<ItemStack> bucket = perPlayer.get(i % eradicators.size());
                    if (bucket.size() < MAX_SPOILS_SLOTS) {
                        bucket.add(loot.get(i).copy());
                    }
                }
                for (int i = 0; i < eradicators.size(); i++) {
                    List<ItemStack> spoils = perPlayer.get(i);
                    if (!spoils.isEmpty()) {
                        ServerPlayer recipient = eradicators.get(i);
                        PENDING_SPOILS.put(recipient.getUUID(), spoils);
                        PacketDistributor.sendToPlayer(recipient, new OpenRaidSpoilsPacket(spoils));
                    }
                }
                loot.clear();
            }
        }
    }

    public static void handleClaimSpoil(ServerPlayer player, int slotIndex) {
        List<ItemStack> spoils = PENDING_SPOILS.get(player.getUUID());
        if (spoils == null || spoils.isEmpty()) {
            PENDING_SPOILS.remove(player.getUUID());
            return;
        }

        if (slotIndex == ClaimRaidSpoilPacket.ACTION_CLOSE) {
            PENDING_SPOILS.remove(player.getUUID());
            return;
        }

        if (slotIndex == ClaimRaidSpoilPacket.ACTION_TAKE_ALL) {
            for (ItemStack stack : spoils) {
                if (!stack.isEmpty() && !player.getInventory().add(stack)) {
                    player.drop(stack, false);
                }
            }
            PENDING_SPOILS.remove(player.getUUID());
            PacketDistributor.sendToPlayer(player, new OpenRaidSpoilsPacket(List.of()));
            return;
        }

        if (slotIndex >= 0 && slotIndex < spoils.size()) {
            ItemStack chosen = spoils.remove(slotIndex);
            if (!chosen.isEmpty() && !player.getInventory().add(chosen)) {
                player.drop(chosen, false);
            }
            if (spoils.isEmpty()) {
                PENDING_SPOILS.remove(player.getUUID());
            }
            PacketDistributor.sendToPlayer(player, new OpenRaidSpoilsPacket(spoils));
        }
    }

    private static void updateEradicatorBossBar(Raid raid, IRaidExtension ext, ServerLevel level) {
        ServerBossEvent eradBar = ext.magic_realms$getEradicatorRaidEvent();
        if (raid.isLoss()) {
            eradBar.setProgress(0.0f);
            eradBar.setName(Component.translatable("message.magic_realms.raid.eradicator_bar_victory"));
            return;
        }
        if (raid.isVictory()) {
            eradBar.setName(Component.translatable("message.magic_realms.raid.eradicator_bar_defeat"));
            return;
        }

        AABB villageArea = new AABB(raid.getCenter()).inflate(RAID_PARTICIPANT_RADIUS);
        int aliveVillagers = level.getEntitiesOfClass(Villager.class, villageArea, Villager::isAlive).size();
        int initial = Math.max(ext.magic_realms$getInitialVillagers(), Math.max(1, aliveVillagers));
        if (initial != ext.magic_realms$getInitialVillagers()) {
            ext.magic_realms$setInitialVillagers(initial);
        }

        eradBar.setProgress(Mth.clamp((float) aliveVillagers / initial, 0.0f, 1.0f));
        eradBar.setName(Component.translatable("message.magic_realms.raid.eradicator_bar", aliveVillagers));
    }
}
