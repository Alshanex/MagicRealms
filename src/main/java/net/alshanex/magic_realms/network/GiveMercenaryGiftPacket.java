package net.alshanex.magic_realms.network;

import io.netty.buffer.ByteBuf;
import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.entity.humans.AbstractMercenaryEntity;
import net.alshanex.magic_realms.util.humans.mercenaries.personality_management.MercenaryRelationManager;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

/** Sent when the player clicks a giftable item slot in {@code MercenaryGiftScreen}. */
public record GiveMercenaryGiftPacket(UUID mercenaryId, int inventorySlot) implements CustomPacketPayload {
    public static final Type<GiveMercenaryGiftPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "give_mercenary_gift"));

    public static final StreamCodec<ByteBuf, GiveMercenaryGiftPacket> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, GiveMercenaryGiftPacket::mercenaryId,
            ByteBufCodecs.VAR_INT, GiveMercenaryGiftPacket::inventorySlot,
            GiveMercenaryGiftPacket::new
    );

    public static void handle(GiveMercenaryGiftPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            Entity entity = player.serverLevel().getEntity(packet.mercenaryId());
            if (!(entity instanceof AbstractMercenaryEntity merc) || !merc.isAlive()) return;
            if (merc.distanceToSqr(player) > 64.0) return;

            int slot = packet.inventorySlot();
            if (slot < 0 || slot >= player.getInventory().getContainerSize()) return;
            ItemStack stack = player.getInventory().getItem(slot);
            if (!stack.isEmpty()) {
                MercenaryRelationManager.tryGiveGift(merc, player, stack);
            }
        });
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
