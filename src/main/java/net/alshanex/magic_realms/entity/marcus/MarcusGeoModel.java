package net.alshanex.magic_realms.entity.marcus;

import net.alshanex.magic_realms.MagicRealms;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class MarcusGeoModel extends GeoModel<MarcusEntity> {
    private static final ResourceLocation MODEL = ResourceLocation.fromNamespaceAndPath(
            MagicRealms.MODID, "geo/marcus.geo.json");
    private static final ResourceLocation TEXTURE_PHASE_1 = ResourceLocation.fromNamespaceAndPath(
            MagicRealms.MODID, "textures/entity/marcus.png");
    private static final ResourceLocation TEXTURE_PHASE_2 = ResourceLocation.fromNamespaceAndPath(
            MagicRealms.MODID, "textures/entity/marcus_phase2.png");
    private static final ResourceLocation TEXTURE_PHASE_3 = ResourceLocation.fromNamespaceAndPath(
            MagicRealms.MODID, "textures/entity/marcus_phase3.png");
    private static final ResourceLocation ANIMATIONS = ResourceLocation.fromNamespaceAndPath(
            MagicRealms.MODID, "animations/marcus.animation.json");

    @Override
    public ResourceLocation getModelResource(MarcusEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(MarcusEntity animatable) {
        int phase = animatable.getPhase();
        if (phase >= 3) return TEXTURE_PHASE_3;
        if (phase == 2) return TEXTURE_PHASE_2;
        return TEXTURE_PHASE_1;
    }

    @Override
    public ResourceLocation getAnimationResource(MarcusEntity animatable) {
        return ANIMATIONS;
    }
}
