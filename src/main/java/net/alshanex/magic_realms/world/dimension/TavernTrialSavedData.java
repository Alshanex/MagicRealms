package net.alshanex.magic_realms.world.dimension;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import javax.annotation.Nullable;
import java.util.BitSet;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Persists per-player Trial slot allocations and return coordinates on the
 * {@code magic_realms:tavernkeeper_trial} dimension.
 */
public class TavernTrialSavedData extends SavedData {
    private static final String DATA_NAME = "magic_realms_tavernkeeper_trial";

    public record TrialEntry(int slotIndex, ResourceLocation returnDim, double x, double y, double z, float yRot, float xRot) {}

    private final Map<UUID, TrialEntry> activeTrials = new HashMap<>();

    public static TavernTrialSavedData get(ServerLevel trialLevel) {
        return trialLevel.getDataStorage().computeIfAbsent(
                new Factory<>(TavernTrialSavedData::new, TavernTrialSavedData::load),
                DATA_NAME
        );
    }

    public int allocateSlot() {
        BitSet used = new BitSet();
        for (TrialEntry entry : activeTrials.values()) {
            if (entry.slotIndex() >= 0) {
                used.set(entry.slotIndex());
            }
        }
        return used.nextClearBit(0);
    }

    public void putTrial(UUID playerId, TrialEntry entry) {
        activeTrials.put(playerId, entry);
        setDirty();
    }

    @Nullable
    public TrialEntry getTrial(UUID playerId) {
        return activeTrials.get(playerId);
    }

    @Nullable
    public TrialEntry removeTrial(UUID playerId) {
        TrialEntry removed = activeTrials.remove(playerId);
        if (removed != null) {
            setDirty();
        }
        return removed;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Map.Entry<UUID, TrialEntry> e : activeTrials.entrySet()) {
            CompoundTag item = new CompoundTag();
            item.putUUID("Player", e.getKey());
            TrialEntry v = e.getValue();
            item.putInt("Slot", v.slotIndex());
            item.putString("ReturnDim", v.returnDim().toString());
            item.putDouble("X", v.x());
            item.putDouble("Y", v.y());
            item.putDouble("Z", v.z());
            item.putFloat("YRot", v.yRot());
            item.putFloat("XRot", v.xRot());
            list.add(item);
        }
        tag.put("Trials", list);
        return tag;
    }

    public static TavernTrialSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        TavernTrialSavedData data = new TavernTrialSavedData();
        if (tag.contains("Trials", Tag.TAG_LIST)) {
            ListTag list = tag.getList("Trials", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag item = list.getCompound(i);
                if (!item.hasUUID("Player")) continue;
                UUID playerId = item.getUUID("Player");
                ResourceLocation dim = ResourceLocation.tryParse(item.getString("ReturnDim"));
                if (dim == null) continue;
                data.activeTrials.put(playerId, new TrialEntry(
                        item.getInt("Slot"),
                        dim,
                        item.getDouble("X"),
                        item.getDouble("Y"),
                        item.getDouble("Z"),
                        item.getFloat("YRot"),
                        item.getFloat("XRot")
                ));
            }
        }
        return data;
    }
}
