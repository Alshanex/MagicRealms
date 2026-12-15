package net.alshanex.magic_realms.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Tracks which entity types a player has unlocked for Chimera assembly
 * by defeating them while wearing/holding the Codex of Frozen Blood.
 */
public record UnlockedChimeraParts(Set<ResourceLocation> unlockedEntities) {

    public static final UnlockedChimeraParts EMPTY = new UnlockedChimeraParts(Set.of());

    public static final Codec<UnlockedChimeraParts> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    ResourceLocation.CODEC.listOf()
                            .xmap(Set::copyOf, List::copyOf)
                            .fieldOf("unlocked_entities")
                            .forGetter(UnlockedChimeraParts::unlockedEntities)
            ).apply(instance, UnlockedChimeraParts::new)
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, UnlockedChimeraParts> STREAM_CODEC =
            ByteBufCodecs.fromCodecWithRegistries(CODEC);

    public boolean hasEntity(ResourceLocation entityId) {
        return unlockedEntities.contains(entityId);
    }

    public UnlockedChimeraParts withEntity(ResourceLocation entityId) {
        if (hasEntity(entityId)) return this;
        Set<ResourceLocation> next = new HashSet<>(unlockedEntities);
        next.add(entityId);
        return new UnlockedChimeraParts(Set.copyOf(next));
    }
}
