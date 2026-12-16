package net.alshanex.magic_realms.network;

import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.data.PlayerLoreProgress;
import net.alshanex.magic_realms.registry.MRBossStoryRegistry;
import net.alshanex.magic_realms.registry.MRDataAttachments;
import net.alshanex.magic_realms.world.dimension.MRDimensions;
import net.alshanex.magic_realms.world.dimension.MarcusSanctuaryEvents;
import net.alshanex.magic_realms.world.dimension.MarcusSanctuaryGenerator;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Sent when a player clicks "Enter Sanctuary" in the Chronicle Book after unlocking
 * all main story chapters of Marcus Thorpan.
 */
public class EnterMarcusSanctuaryPacket implements CustomPacketPayload {

    public static final Type<EnterMarcusSanctuaryPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "enter_marcus_sanctuary"));

    public static final StreamCodec<RegistryFriendlyByteBuf, EnterMarcusSanctuaryPacket> STREAM_CODEC =
            CustomPacketPayload.codec(EnterMarcusSanctuaryPacket::write, EnterMarcusSanctuaryPacket::new);

    public EnterMarcusSanctuaryPacket() {}

    public EnterMarcusSanctuaryPacket(FriendlyByteBuf buf) {}

    public void write(FriendlyByteBuf buf) {}

    public static void handle(EnterMarcusSanctuaryPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer serverPlayer)) return;

            PlayerLoreProgress progress = serverPlayer.getData(MRDataAttachments.PLAYER_LORE);
            if (!progress.isStoryComplete(MRBossStoryRegistry.MARCUS_THORPAN.getId())) {
                serverPlayer.displayClientMessage(
                        Component.translatable("message.magic_realms.sanctuary_locked").withStyle(ChatFormatting.RED),
                        true);
                return;
            }

            if (serverPlayer.level().dimension().equals(MRDimensions.MARCUS_SANCTUARY)) {
                return;
            }

            ServerLevel sanctuaryLevel = serverPlayer.server.getLevel(MRDimensions.MARCUS_SANCTUARY);
            if (sanctuaryLevel == null) {
                MagicRealms.LOGGER.error("Marcus Sanctuary dimension is not registered!");
                return;
            }

            if (MarcusSanctuaryEvents.isBossfightActive(sanctuaryLevel)) {
                serverPlayer.displayClientMessage(
                        Component.translatable("message.magic_realms.sanctuary_fight_in_progress").withStyle(ChatFormatting.RED),
                        true);
                return;
            }

            MarcusSanctuaryEvents.saveReturnPosition(serverPlayer);
            MarcusSanctuaryGenerator.ensureInitialized(sanctuaryLevel);

            serverPlayer.teleportTo(
                    sanctuaryLevel,
                    MarcusSanctuaryGenerator.PLAYER_SPAWN.getX() + 0.5,
                    MarcusSanctuaryGenerator.PLAYER_SPAWN.getY(),
                    MarcusSanctuaryGenerator.PLAYER_SPAWN.getZ() + 0.5,
                    180.0F,
                    0.0F
            );
        });
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
