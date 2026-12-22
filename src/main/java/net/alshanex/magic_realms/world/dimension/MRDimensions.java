package net.alshanex.magic_realms.world.dimension;

import net.alshanex.magic_realms.MagicRealms;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;

public final class MRDimensions {
    private MRDimensions() {}

    public static final ResourceLocation MARCUS_SANCTUARY_ID =
            ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "marcus_sanctuary");

    public static final ResourceKey<Level> MARCUS_SANCTUARY =
            ResourceKey.create(Registries.DIMENSION, MARCUS_SANCTUARY_ID);

    public static final ResourceKey<DimensionType> MARCUS_SANCTUARY_TYPE =
            ResourceKey.create(Registries.DIMENSION_TYPE, MARCUS_SANCTUARY_ID);

    public static final ResourceLocation TAVERNKEEPER_TRIAL_ID =
            ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "tavernkeeper_trial");

    public static final ResourceKey<Level> TAVERNKEEPER_TRIAL =
            ResourceKey.create(Registries.DIMENSION, TAVERNKEEPER_TRIAL_ID);

    public static final ResourceKey<DimensionType> TAVERNKEEPER_TRIAL_TYPE =
            ResourceKey.create(Registries.DIMENSION_TYPE, TAVERNKEEPER_TRIAL_ID);
}
