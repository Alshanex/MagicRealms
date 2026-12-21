package net.alshanex.magic_realms.network;

import io.netty.buffer.ByteBuf;
import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.util.MRUtils;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

/** Sent from server to client to open the mercenary gift picker screen. */
public record OpenMercenaryGiftPacket(UUID mercenaryId, int entityId, String mercenaryName) implements CustomPacketPayload {
    public static final Type<OpenMercenaryGiftPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "open_mercenary_gift"));

    public static final StreamCodec<ByteBuf, OpenMercenaryGiftPacket> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, OpenMercenaryGiftPacket::mercenaryId,
            ByteBufCodecs.VAR_INT, OpenMercenaryGiftPacket::entityId,
            ByteBufCodecs.STRING_UTF8, OpenMercenaryGiftPacket::mercenaryName,
            OpenMercenaryGiftPacket::new
    );

    public static void handle(OpenMercenaryGiftPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> MRUtils.openMercenaryGiftScreen(packet));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
