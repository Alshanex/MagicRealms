package net.alshanex.magic_realms.entity.marcus;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.util.Color;

public class MarcusRenderer extends GeoEntityRenderer<MarcusEntity> {
    public MarcusRenderer(EntityRendererProvider.Context context) {
        super(context, new MarcusGeoModel());
        this.shadowRadius = 0.65f;
    }

    @Override
    protected float getDeathMaxRotation(MarcusEntity animatable) {
        return 0.0f;
    }

    @Override
    public RenderType getRenderType(MarcusEntity animatable, ResourceLocation texture,
                                    @Nullable MultiBufferSource bufferSource, float partialTick) {
        if (animatable.isDying()) {
            return RenderType.entityTranslucent(texture);
        }
        return super.getRenderType(animatable, texture, bufferSource, partialTick);
    }

    @Override
    public Color getRenderColor(MarcusEntity animatable, float partialTick, int packedLight) {
        if (animatable.isDying()) {
            float alpha = animatable.getDeathFadeAlpha(partialTick);
            return Color.ofRGBA(1.0f, 1.0f, 1.0f, alpha);
        }
        return super.getRenderColor(animatable, partialTick, packedLight);
    }
}
