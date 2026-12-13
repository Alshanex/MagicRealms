package net.alshanex.magic_realms.network;

import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.world.dimension.MRDimensions;
import net.alshanex.magic_realms.world.dimension.MarcusSanctuaryEvents;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Sent when a player clicks "Exit Sanctuary" in the Chronicle Book while inside Marcus's Sanctuary.
 */
public class ExitMarcusSanctuaryPacket implements CustomPacketPayload {

    public static final Type<ExitMarcusSanctuaryPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "exit_marcus_sanctuary"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ExitMarcusSanctuaryPacket> STREAM_CODEC =
            CustomPacketPayload.codec(ExitMarcusSanctuaryPacket::write, ExitMarcusSanctuaryPacket::new);

    public ExitMarcusSanctuaryPacket() {}

    public ExitMarcusSanctuaryPacket(FriendlyByteBuf buf) {}

    public void write(FriendlyByteBuf buf) {}

    public static void handle(ExitMarcusSanctuaryPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer serverPlayer)) return;
            if (serverPlayer.level().dimension().equals(MRDimensions.MARCUS_SANCTUARY)) {
                MarcusSanctuaryEvents.returnFromSanctuary(serverPlayer);
            }
        });
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
