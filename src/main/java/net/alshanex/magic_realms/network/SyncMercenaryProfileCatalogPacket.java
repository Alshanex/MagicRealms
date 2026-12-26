package net.alshanex.magic_realms.network;

import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.util.humans.profiles.MercenaryProfile;
import net.alshanex.magic_realms.util.humans.profiles.MercenaryProfileCatalog;
import net.alshanex.magic_realms.util.humans.profiles.MercenaryProfileCatalogHolder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

/**
 * Ships the mercenary profile catalog (datapack-loaded definitions) from server to client on datapack sync.
 */
public class SyncMercenaryProfileCatalogPacket implements CustomPacketPayload {

    public static final Type<SyncMercenaryProfileCatalogPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "sync_mercenary_profile_catalog"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncMercenaryProfileCatalogPacket> STREAM_CODEC =
            CustomPacketPayload.codec(SyncMercenaryProfileCatalogPacket::write, SyncMercenaryProfileCatalogPacket::new);

    private final List<MercenaryProfile> profiles;

    public SyncMercenaryProfileCatalogPacket(MercenaryProfileCatalog catalog) {
        this.profiles = catalog.all();
    }

    public SyncMercenaryProfileCatalogPacket(List<MercenaryProfile> profiles) {
        this.profiles = profiles;
    }

    public SyncMercenaryProfileCatalogPacket(FriendlyByteBuf buf) {
        int count = buf.readVarInt();
        List<MercenaryProfile> list = new ArrayList<>(count);
        for (int i = 0; i < count; i++) list.add(MercenaryProfile.readFromBuf(buf));
        this.profiles = list;
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(profiles.size());
        for (MercenaryProfile p : profiles) MercenaryProfile.writeToBuf(buf, p);
    }

    public static void handle(SyncMercenaryProfileCatalogPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> MercenaryProfileCatalogHolder.setClient(new MercenaryProfileCatalog(packet.profiles)));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
