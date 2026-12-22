package net.alshanex.magic_realms.network;

import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.util.reputation.RaidManagerHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Sent from client to server when an Eradicator claims (or finishes) raid spoils.
 * {@code slotIndex >= 0} claims that slot; {@code -1} claims all; {@code -2} clears unclaimed spoils.
 */
public record ClaimRaidSpoilPacket(int slotIndex) implements CustomPacketPayload {

    public static final int ACTION_TAKE_ALL = -1;
    public static final int ACTION_CLOSE = -2;

    public static final Type<ClaimRaidSpoilPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "claim_raid_spoil"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ClaimRaidSpoilPacket> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, ClaimRaidSpoilPacket::slotIndex,
                    ClaimRaidSpoilPacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ClaimRaidSpoilPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                RaidManagerHelper.handleClaimSpoil(player, packet.slotIndex());
            }
        });
    }
}
