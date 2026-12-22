package net.alshanex.magic_realms.network;

import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.screens.RaidSpoilsScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;

/**
 * Sent from server to client to open or refresh the Eradicator Raid Spoils screen.
 */
public record OpenRaidSpoilsPacket(List<ItemStack> items) implements CustomPacketPayload {

    public static final Type<OpenRaidSpoilsPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "open_raid_spoils"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenRaidSpoilsPacket> STREAM_CODEC =
            StreamCodec.composite(
                    ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list()), OpenRaidSpoilsPacket::items,
                    OpenRaidSpoilsPacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(OpenRaidSpoilsPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen instanceof RaidSpoilsScreen spoilsScreen) {
                spoilsScreen.updateItems(packet.items());
            } else {
                mc.setScreen(new RaidSpoilsScreen(packet.items()));
            }
        });
    }
}
