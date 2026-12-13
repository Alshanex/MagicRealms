package net.alshanex.magic_realms.block.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.alshanex.magic_realms.MagicRealms;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/**
 * Renders the translucent outer ice shell (`bb_main`) using `ice_tomb_ice.png`
 * after the opaque inner bone (`skeleton` or `hat`) has been rendered.
 */
public class IceShellRenderLayer<T extends GeoAnimatable> extends GeoRenderLayer<T> {
    private static final ResourceLocation ICE_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "textures/block/ice_tomb_ice.png");

    private final String innerBoneName;

    public IceShellRenderLayer(GeoRenderer<T> renderer, String innerBoneName) {
        super(renderer);
        this.innerBoneName = innerBoneName;
    }

    @Override
    public void render(PoseStack poseStack, T animatable, BakedGeoModel bakedModel,
                       RenderType renderType, MultiBufferSource bufferSource, VertexConsumer buffer,
                       float partialTick, int packedLight, int packedOverlay) {
        bakedModel.getBone("bb_main").ifPresent(b -> b.setHidden(false));
        bakedModel.getBone(innerBoneName).ifPresent(b -> b.setHidden(true));

        RenderType iceType = RenderType.entityTranslucent(ICE_TEXTURE);
        getRenderer().reRender(
                bakedModel,
                poseStack,
                bufferSource,
                animatable,
                iceType,
                bufferSource.getBuffer(iceType),
                partialTick,
                packedLight,
                packedOverlay,
                0x88FFFFFF
        );

        bakedModel.getBone("bb_main").ifPresent(b -> b.setHidden(false));
        bakedModel.getBone(innerBoneName).ifPresent(b -> b.setHidden(false));
    }
}
