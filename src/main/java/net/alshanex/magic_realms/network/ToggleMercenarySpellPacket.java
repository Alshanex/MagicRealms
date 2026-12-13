package net.alshanex.magic_realms.network;

import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.data.ContractData;
import net.alshanex.magic_realms.entity.humans.AbstractMercenaryEntity;
import net.alshanex.magic_realms.registry.MRDataAttachments;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

/**
 * Sent when the contractor toggles whether a contracted mercenary may cast a specific spell.
 */
public class ToggleMercenarySpellPacket implements CustomPacketPayload {

    public static final Type<ToggleMercenarySpellPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "toggle_mercenary_spell"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ToggleMercenarySpellPacket> STREAM_CODEC =
            CustomPacketPayload.codec(ToggleMercenarySpellPacket::write, ToggleMercenarySpellPacket::new);

    private final UUID entityUUID;
    private final String spellName;
    private final boolean disabled;

    public ToggleMercenarySpellPacket(UUID entityUUID, String spellName, boolean disabled) {
        this.entityUUID = entityUUID;
        this.spellName = spellName == null ? "" : spellName;
        this.disabled = disabled;
    }

    public ToggleMercenarySpellPacket(FriendlyByteBuf buf) {
        this.entityUUID = buf.readUUID();
        this.spellName = buf.readUtf();
        this.disabled = buf.readBoolean();
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeUUID(entityUUID);
        buf.writeUtf(spellName);
        buf.writeBoolean(disabled);
    }

    public static void handle(ToggleMercenarySpellPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer serverPlayer)) return;
            if (packet.spellName.isEmpty()) return;

            ServerLevel level = serverPlayer.serverLevel();
            Entity entity = level.getEntity(packet.entityUUID);
            if (!(entity instanceof AbstractMercenaryEntity mercenary)) return;

            ContractData contract = mercenary.getData(MRDataAttachments.CONTRACT_DATA);
            if (contract == null || !contract.hasActiveContract(level)) return;
            UUID contractor = contract.getContractorUUID();
            if (contractor == null || !contractor.equals(serverPlayer.getUUID())) return;

            mercenary.setSpellDisabled(packet.spellName, packet.disabled);
        });
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
