package net.alshanex.magic_realms.data;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.saveddata.SavedData;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * World-level SavedData persisted on the Overworld so each exclusive mercenary type
 * can exist at most once per world across chunk unloads, dimensions, and restarts.
 */
public class ExclusiveMercenarySavedData extends SavedData {
    private static final String DATA_NAME = "magic_realms_exclusive_mercenaries";

    private final Map<ResourceLocation, UUID> activeExclusives = new HashMap<>();

    public static ExclusiveMercenarySavedData get(ServerLevel level) {
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(
                new Factory<>(ExclusiveMercenarySavedData::new, ExclusiveMercenarySavedData::load),
                DATA_NAME
        );
    }

    public boolean contains(EntityType<?> type) {
        return containsKey(BuiltInRegistries.ENTITY_TYPE.getKey(type));
    }

    public boolean containsKey(ResourceLocation id) {
        return activeExclusives.containsKey(id);
    }

    @Nullable
    public UUID getUUID(EntityType<?> type) {
        return getUUIDByKey(BuiltInRegistries.ENTITY_TYPE.getKey(type));
    }

    @Nullable
    public UUID getUUIDByKey(ResourceLocation id) {
        return activeExclusives.get(id);
    }

    public void register(EntityType<?> type, UUID uuid) {
        registerKey(BuiltInRegistries.ENTITY_TYPE.getKey(type), uuid);
    }

    public void registerKey(ResourceLocation id, UUID uuid) {
        activeExclusives.put(id, uuid);
        setDirty();
    }

    public void unregisterIfMatches(EntityType<?> type, UUID uuid) {
        unregisterKeyIfMatches(BuiltInRegistries.ENTITY_TYPE.getKey(type), uuid);
    }

    public void unregisterKeyIfMatches(ResourceLocation id, UUID uuid) {
        UUID existing = activeExclusives.get(id);
        if (existing != null && existing.equals(uuid)) {
            activeExclusives.remove(id);
            setDirty();
        }
    }

    public int count() {
        return activeExclusives.size();
    }

    public Map<EntityType<?>, UUID> asEntityTypeMap() {
        Map<EntityType<?>, UUID> result = new HashMap<>();
        activeExclusives.forEach((id, uuid) -> {
            BuiltInRegistries.ENTITY_TYPE.getOptional(id).ifPresent(type -> result.put(type, uuid));
        });
        return Collections.unmodifiableMap(result);
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        CompoundTag entries = new CompoundTag();
        for (Map.Entry<ResourceLocation, UUID> entry : activeExclusives.entrySet()) {
            entries.putUUID(entry.getKey().toString(), entry.getValue());
        }
        tag.put("exclusives", entries);
        return tag;
    }

    public static ExclusiveMercenarySavedData load(CompoundTag tag, HolderLookup.Provider provider) {
        ExclusiveMercenarySavedData data = new ExclusiveMercenarySavedData();
        if (tag.contains("exclusives")) {
            CompoundTag entries = tag.getCompound("exclusives");
            for (String key : entries.getAllKeys()) {
                ResourceLocation id = ResourceLocation.tryParse(key);
                if (id != null && entries.hasUUID(key)) {
                    data.activeExclusives.put(id, entries.getUUID(key));
                }
            }
        }
        return data;
    }
}
