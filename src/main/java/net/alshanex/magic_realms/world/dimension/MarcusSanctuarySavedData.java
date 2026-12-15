package net.alshanex.magic_realms.world.dimension;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

public class MarcusSanctuarySavedData extends SavedData {
    private static final String DATA_NAME = "magic_realms_marcus_sanctuary";
    public static final int CURRENT_LAYOUT_VERSION = 11;

    private boolean initialized = false;
    private boolean dirty = false;
    private int layoutVersion = 0;

    public MarcusSanctuarySavedData() {}

    public static MarcusSanctuarySavedData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                new Factory<>(MarcusSanctuarySavedData::new, MarcusSanctuarySavedData::load, null),
                DATA_NAME
        );
    }

    public boolean isInitialized() {
        return initialized && layoutVersion == CURRENT_LAYOUT_VERSION;
    }

    public void setInitialized(boolean initialized) {
        this.initialized = initialized;
        this.layoutVersion = initialized ? CURRENT_LAYOUT_VERSION : 0;
        setDirty();
    }

    public boolean isArenaDirty() {
        return dirty;
    }

    public void setArenaDirty(boolean dirty) {
        this.dirty = dirty;
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putBoolean("Initialized", initialized);
        tag.putBoolean("ArenaDirty", dirty);
        tag.putInt("LayoutVersion", layoutVersion);
        return tag;
    }

    public static MarcusSanctuarySavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        MarcusSanctuarySavedData data = new MarcusSanctuarySavedData();
        data.initialized = tag.getBoolean("Initialized");
        data.dirty = tag.getBoolean("ArenaDirty");
        data.layoutVersion = tag.getInt("LayoutVersion");
        return data;
    }
}
