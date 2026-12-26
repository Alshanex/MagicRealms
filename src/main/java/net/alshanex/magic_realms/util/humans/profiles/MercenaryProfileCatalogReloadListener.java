package net.alshanex.magic_realms.util.humans.profiles;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import net.alshanex.magic_realms.MagicRealms;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class MercenaryProfileCatalogReloadListener extends SimpleJsonResourceReloadListener {

    private static final Gson GSON = new Gson();
    private static final String FOLDER = "mercenaries/profiles";

    public MercenaryProfileCatalogReloadListener() {
        super(GSON, FOLDER);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> map, ResourceManager resourceManager, ProfilerFiller profiler) {
        List<MercenaryProfile> loaded = new ArrayList<>();

        for (Map.Entry<ResourceLocation, JsonElement> entry : map.entrySet()) {
            ResourceLocation key = entry.getKey();
            MercenaryProfile.BODY_CODEC.parse(JsonOps.INSTANCE, entry.getValue())
                    .resultOrPartial(err -> MagicRealms.LOGGER.error(
                            "Failed to parse mercenary profile {}: {}", key, err))
                    .ifPresent(def -> loaded.add(def.withId(key.toString())));
        }

        MercenaryProfileCatalog catalog = new MercenaryProfileCatalog(loaded);
        MercenaryProfileCatalogHolder.setServer(catalog);

        if (catalog.isEmpty()) {
            MagicRealms.LOGGER.debug("Mercenary profile catalog loaded empty - no profiles JSONs found");
        } else {
            MagicRealms.LOGGER.debug("Mercenary profile catalog rebuilt: {} profiles", catalog.size());
        }
    }
}
