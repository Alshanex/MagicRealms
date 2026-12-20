package net.alshanex.magic_realms.network;

import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.data.PlayerLoreProgress;
import net.alshanex.magic_realms.entity.humans.AbstractMercenaryEntity;
import net.alshanex.magic_realms.registry.MRBossStoryRegistry;
import net.alshanex.magic_realms.registry.MRDataAttachments;
import net.alshanex.magic_realms.world.dimension.MRDimensions;
import net.alshanex.magic_realms.world.dimension.MarcusSanctuaryEvents;
import net.alshanex.magic_realms.world.dimension.MarcusSanctuaryGenerator;
import net.minecraft.ChatFormatting;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Sent when a player enters Marcus's Sanctuary from the Chronicle Book,
 * optionally bringing up to 3 selected contracted mercenaries.
 */
public record EnterMarcusSanctuaryPacket(List<UUID> mercenaryUuids) implements CustomPacketPayload {

    public static final Type<EnterMarcusSanctuaryPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "enter_marcus_sanctuary"));

    public static final StreamCodec<RegistryFriendlyByteBuf, EnterMarcusSanctuaryPacket> STREAM_CODEC =
            StreamCodec.composite(
                    UUIDUtil.STREAM_CODEC.apply(ByteBufCodecs.list(3)),
                    EnterMarcusSanctuaryPacket::mercenaryUuids,
                    EnterMarcusSanctuaryPacket::new
            );

    public EnterMarcusSanctuaryPacket() {
        this(List.of());
    }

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

            // Gather up to 3 valid contracted mercenaries from the player's current level
            ServerLevel originLevel = serverPlayer.serverLevel();
            List<AbstractMercenaryEntity> companions = new ArrayList<>();
            for (UUID uuid : packet.mercenaryUuids()) {
                if (companions.size() >= 3) break;
                Entity entity = originLevel.getEntity(uuid);
                if (entity instanceof AbstractMercenaryEntity merc
                        && merc.isAlive()
                        && serverPlayer.equals(merc.getSummoner())
                        && !companions.contains(merc)) {
                    companions.add(merc);
                }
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

            for (int i = 0; i < companions.size(); i++) {
                AbstractMercenaryEntity merc = companions.get(i);
                merc.clearCombatState();
                double offsetX = (i - (companions.size() - 1) / 2.0) * 1.6;
                merc.teleportTo(
                        sanctuaryLevel,
                        MarcusSanctuaryGenerator.PLAYER_SPAWN.getX() + 0.5 + offsetX,
                        MarcusSanctuaryGenerator.PLAYER_SPAWN.getY(),
                        MarcusSanctuaryGenerator.PLAYER_SPAWN.getZ() - 1.5,
                        Set.of(),
                        180.0F,
                        0.0F
                );
                merc.clearCombatState();
            }
        });
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
