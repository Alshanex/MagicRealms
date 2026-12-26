package net.alshanex.magic_realms.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.alshanex.magic_realms.registry.MRBiomeModifiers;
import net.alshanex.magic_realms.registry.MREntityRegistry;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.common.world.ModifiableBiomeInfo;

import java.util.List;

/**
 * Adds mercenary natural spawns to a set of biomes, optionally pinning the spawned entities to one or more MercenaryProfiles.
 */
public record AddMercenarySpawnsModifier(
        HolderSet<Biome> biomes,
        int weight,
        int minCount,
        int maxCount,
        List<ProfileEntry> profiles
) implements BiomeModifier {

    public record ProfileEntry(ResourceLocation id, int weight) {
        public static final Codec<ProfileEntry> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                ResourceLocation.CODEC.fieldOf("id").forGetter(ProfileEntry::id),
                Codec.intRange(1, Integer.MAX_VALUE).optionalFieldOf("weight", 1).forGetter(ProfileEntry::weight)
        ).apply(inst, ProfileEntry::new));
    }

    public static final MapCodec<AddMercenarySpawnsModifier> CODEC = RecordCodecBuilder
            .<AddMercenarySpawnsModifier>mapCodec(inst -> inst.group(
                    Biome.LIST_CODEC.fieldOf("biomes")
                            .forGetter(AddMercenarySpawnsModifier::biomes),
                    Codec.intRange(0, Integer.MAX_VALUE).fieldOf("weight")
                            .forGetter(AddMercenarySpawnsModifier::weight),
                    Codec.intRange(1, Integer.MAX_VALUE).optionalFieldOf("minCount", 1)
                            .forGetter(AddMercenarySpawnsModifier::minCount),
                    Codec.intRange(1, Integer.MAX_VALUE).optionalFieldOf("maxCount", 1)
                            .forGetter(AddMercenarySpawnsModifier::maxCount),
                    ProfileEntry.CODEC.listOf().optionalFieldOf("profiles", List.of())
                            .forGetter(AddMercenarySpawnsModifier::profiles)
            ).apply(inst, AddMercenarySpawnsModifier::new))
            .validate(m -> m.maxCount() >= m.minCount()
                    ? DataResult.success(m)
                    : DataResult.error(() -> "maxCount (" + m.maxCount()
                    + ") must be >= minCount (" + m.minCount() + ")"));

    @Override
    public void modify(Holder<Biome> biome, Phase phase, ModifiableBiomeInfo.BiomeInfo.Builder builder) {
        if (phase != Phase.ADD) return;
        if (!this.biomes.contains(biome)) return;

        EntityType<?> type = MREntityRegistry.HUMAN.get();
        builder.getMobSpawnSettings()
                .getSpawner(type.getCategory())
                .add(new MobSpawnSettings.SpawnerData(type, weight, minCount, maxCount));
    }

    public int totalProfileWeight() {
        int total = 0;
        for (ProfileEntry e : profiles) total += e.weight();
        return total;
    }

    public ResourceLocation pickProfile(RandomSource random) {
        int total = totalProfileWeight();
        if (total <= 0) return null;

        int roll = random.nextInt(total);
        int acc = 0;
        for (ProfileEntry e : profiles) {
            acc += e.weight();
            if (roll < acc) return e.id();
        }
        return profiles.getLast().id();
    }

    @Override
    public MapCodec<? extends BiomeModifier> codec() {
        return MRBiomeModifiers.ADD_MERCENARY_SPAWNS.get();
    }
}
