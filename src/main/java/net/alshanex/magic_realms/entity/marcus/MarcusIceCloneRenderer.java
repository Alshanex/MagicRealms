package net.alshanex.magic_realms.entity.marcus;

import net.alshanex.magic_realms.MagicRealms;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class MarcusIceCloneRenderer extends GeoEntityRenderer<MarcusIceCloneEntity> {
    private static final ResourceLocation MODEL = ResourceLocation.fromNamespaceAndPath(
            MagicRealms.MODID, "geo/marcus.geo.json");
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            MagicRealms.MODID, "textures/entity/marcus.png");
    private static final ResourceLocation ANIMATIONS = ResourceLocation.fromNamespaceAndPath(
            MagicRealms.MODID, "animations/marcus.animation.json");

    public MarcusIceCloneRenderer(EntityRendererProvider.Context context) {
        super(context, new GeoModel<>() {
            @Override
            public ResourceLocation getModelResource(MarcusIceCloneEntity animatable) {
                return MODEL;
            }

            @Override
            public ResourceLocation getTextureResource(MarcusIceCloneEntity animatable) {
                return TEXTURE;
            }

            @Override
            public ResourceLocation getAnimationResource(MarcusIceCloneEntity animatable) {
                return ANIMATIONS;
            }
        });
        this.shadowRadius = 0.65f;
    }
}
