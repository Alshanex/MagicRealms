package net.alshanex.magic_realms.block.client;

import net.alshanex.magic_realms.MagicRealms;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.model.GeoModel;

public class GeoDecorBlockModel<T extends GeoAnimatable> extends GeoModel<T> {
    private static final ResourceLocation EMPTY_ANIMATION =
            ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "animations/empty.animation.json");

    private final ResourceLocation model;
    private final ResourceLocation texture;

    public GeoDecorBlockModel(String modelPath, String texturePath) {
        this.model = ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, modelPath);
        this.texture = ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, texturePath);
    }

    @Override
    public ResourceLocation getModelResource(T animatable) {
        return model;
    }

    @Override
    public ResourceLocation getTextureResource(T animatable) {
        return texture;
    }

    @Override
    public ResourceLocation getAnimationResource(T animatable) {
        return EMPTY_ANIMATION;
    }
}
