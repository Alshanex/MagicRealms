package net.alshanex.magic_realms.data;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;
import net.neoforged.neoforge.common.util.INBTSerializable;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Per-mercenary, per-player affinity/relation state, separate from the global two-faction Gods Reputation.
 * Scores range from {@code -100} (Hostile) to {@code +100} (Devoted).
 */
public class MercenaryRelationData implements INBTSerializable<CompoundTag> {
    public static final int MIN_RELATION = -100;
    public static final int MAX_RELATION = 100;

    public enum RelationTier {
        HOSTILE("hostile"),
        WARY("wary"),
        NEUTRAL("neutral"),
        FRIENDLY("friendly"),
        TRUSTED("trusted"),
        DEVOTED("devoted");

        private final String id;

        RelationTier(String id) {
            this.id = id;
        }

        public String getId() {
            return id;
        }

        public String getTranslationKey() {
            return "relation.magic_realms.tier." + id;
        }

        public static RelationTier fromScore(int score) {
            if (score >= 80) return DEVOTED;
            if (score >= 50) return TRUSTED;
            if (score >= 20) return FRIENDLY;
            if (score <= -50) return HOSTILE;
            if (score <= -15) return WARY;
            return NEUTRAL;
        }
    }

    private final Map<UUID, Integer> relations = new HashMap<>();
    private final Map<UUID, Long> lastSocialTick = new HashMap<>();
    private final Map<UUID, Long> lastGiftTick = new HashMap<>();

    public MercenaryRelationData() {}

    public int getRelation(UUID playerId) {
        return relations.getOrDefault(playerId, 0);
    }

    public void setRelation(UUID playerId, int score) {
        relations.put(playerId, clamp(score));
    }

    public int shiftRelation(UUID playerId, int delta) {
        int before = getRelation(playerId);
        int after = clamp(before + delta);
        relations.put(playerId, after);
        return after - before;
    }

    public RelationTier getTier(UUID playerId) {
        return RelationTier.fromScore(getRelation(playerId));
    }

    public long getLastSocialTick(UUID playerId) {
        return lastSocialTick.getOrDefault(playerId, -10000L);
    }

    public void setLastSocialTick(UUID playerId, long tick) {
        lastSocialTick.put(playerId, tick);
    }

    public long getLastGiftTick(UUID playerId) {
        return lastGiftTick.getOrDefault(playerId, -10000L);
    }

    public void setLastGiftTick(UUID playerId, long tick) {
        lastGiftTick.put(playerId, tick);
    }

    public MercenaryRelationData copy() {
        MercenaryRelationData copy = new MercenaryRelationData();
        copy.relations.putAll(this.relations);
        copy.lastSocialTick.putAll(this.lastSocialTick);
        copy.lastGiftTick.putAll(this.lastGiftTick);
        return copy;
    }

    private static int clamp(int value) {
        return Math.max(MIN_RELATION, Math.min(MAX_RELATION, value));
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        CompoundTag relTag = new CompoundTag();
        for (Map.Entry<UUID, Integer> entry : relations.entrySet()) {
            relTag.putInt(entry.getKey().toString(), entry.getValue());
        }
        tag.put("relations", relTag);

        CompoundTag socialTag = new CompoundTag();
        for (Map.Entry<UUID, Long> entry : lastSocialTick.entrySet()) {
            socialTag.putLong(entry.getKey().toString(), entry.getValue());
        }
        tag.put("last_social", socialTag);

        CompoundTag giftTag = new CompoundTag();
        for (Map.Entry<UUID, Long> entry : lastGiftTick.entrySet()) {
            giftTag.putLong(entry.getKey().toString(), entry.getValue());
        }
        tag.put("last_gift", giftTag);
        return tag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        relations.clear();
        lastSocialTick.clear();
        lastGiftTick.clear();

        if (tag.contains("relations")) {
            CompoundTag relTag = tag.getCompound("relations");
            for (String key : relTag.getAllKeys()) {
                try {
                    relations.put(UUID.fromString(key), clamp(relTag.getInt(key)));
                } catch (IllegalArgumentException ignored) {}
            }
        }
        if (tag.contains("last_social")) {
            CompoundTag socialTag = tag.getCompound("last_social");
            for (String key : socialTag.getAllKeys()) {
                try {
                    lastSocialTick.put(UUID.fromString(key), socialTag.getLong(key));
                } catch (IllegalArgumentException ignored) {}
            }
        }
        if (tag.contains("last_gift")) {
            CompoundTag giftTag = tag.getCompound("last_gift");
            for (String key : giftTag.getAllKeys()) {
                try {
                    lastGiftTick.put(UUID.fromString(key), giftTag.getLong(key));
                } catch (IllegalArgumentException ignored) {}
            }
        }
    }

    public static class Serializer implements IAttachmentSerializer<CompoundTag, MercenaryRelationData> {
        @Override
        public MercenaryRelationData read(IAttachmentHolder holder, CompoundTag tag, HolderLookup.Provider provider) {
            MercenaryRelationData data = new MercenaryRelationData();
            data.deserializeNBT(provider, tag);
            return data;
        }

        @Override
        public @Nullable CompoundTag write(MercenaryRelationData attachment, HolderLookup.Provider provider) {
            return attachment.serializeNBT(provider);
        }
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, MercenaryRelationData> STREAM_CODEC =
            new StreamCodec<>() {
                @Override
                public MercenaryRelationData decode(RegistryFriendlyByteBuf buf) {
                    CompoundTag tag = ByteBufCodecs.COMPOUND_TAG.decode(buf);
                    RegistryAccess access = buf.registryAccess();
                    MercenaryRelationData data = new MercenaryRelationData();
                    data.deserializeNBT(access, tag);
                    return data;
                }

                @Override
                public void encode(RegistryFriendlyByteBuf buf, MercenaryRelationData data) {
                    RegistryAccess access = buf.registryAccess();
                    ByteBufCodecs.COMPOUND_TAG.encode(buf, data.serializeNBT(access));
                }
            };
}
