package net.alshanex.magic_realms.util.reputation;

import net.alshanex.magic_realms.data.GodsReputationData;
import net.alshanex.magic_realms.registry.MRDataAttachments;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;

/**
 * Central API for reading and modifying a player's two-faction Gods Reputation.
 */
public final class GodsReputationManager {

    private GodsReputationManager() {}

    public static GodsReputationData getData(Player player) {
        return player.getData(MRDataAttachments.GODS_REPUTATION);
    }

    public static int getReputation(Player player) {
        return getData(player).getReputation();
    }

    public static GodsReputationData.ReputationTier getTier(Player player) {
        return getData(player).getTier();
    }

    public static GodsReputationData.GodFaction getFaction(Player player) {
        return getData(player).getFaction();
    }

    public static boolean isEnemyOfHumanity(Player player) {
        return getData(player).isEnemyOfHumanity();
    }

    public static boolean isDistrusted(Player player) {
        return getData(player).isDistrusted();
    }

    public static boolean isPreservationistFavored(Player player) {
        return getData(player).isPreservationistFavored();
    }

    public static boolean isPreservationistChampion(Player player) {
        return getData(player).isPreservationistChampion();
    }

    public static void setReputation(ServerPlayer player, int value) {
        GodsReputationData data = getData(player).copy();
        GodsReputationData.ReputationTier oldTier = data.getTier();
        data.setReputation(value);
        GodsReputationData.ReputationTier newTier = data.getTier();
        player.setData(MRDataAttachments.GODS_REPUTATION, data);

        if (oldTier != newTier) {
            notifyTierChange(player, newTier);
        }
    }

    public static int shiftReputation(ServerPlayer player, int delta, @Nullable Component reason) {
        if (delta == 0) return 0;
        GodsReputationData data = getData(player).copy();
        GodsReputationData.ReputationTier oldTier = data.getTier();
        int actualDelta = data.shift(delta);
        GodsReputationData.ReputationTier newTier = data.getTier();
        player.setData(MRDataAttachments.GODS_REPUTATION, data);

        if (actualDelta != 0 && oldTier != newTier) {
            notifyTierChange(player, newTier);
        }
        return actualDelta;
    }

    public static void recordRegularMonsterKill(ServerPlayer player) {
        GodsReputationData data = getData(player).copy();
        boolean grant = data.incrementMonsterKillProgress();
        player.setData(MRDataAttachments.GODS_REPUTATION, data);
        if (grant) {
            shiftReputation(player, 1, null);
        }
    }

    private static void notifyTierChange(ServerPlayer player, GodsReputationData.ReputationTier newTier) {
        ChatFormatting color = switch (newTier.getFaction()) {
            case PRESERVATIONISTS -> ChatFormatting.GOLD;
            case ERADICATORS -> ChatFormatting.DARK_RED;
            case NEUTRAL -> ChatFormatting.GRAY;
        };
        Component tierName = Component.translatable(newTier.getTranslationKey()).withStyle(color);
        Component msg = Component.translatable("message.magic_realms.reputation.tier_changed", tierName)
                .withStyle(ChatFormatting.WHITE);
        player.sendSystemMessage(msg);
    }
}
