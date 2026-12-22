package net.alshanex.magic_realms.entity;

import net.alshanex.magic_realms.MagicRealms;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class BloodArrowRenderer extends ArrowRenderer<BloodArrowEntity> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "textures/entity/projectiles/blood_arrow.png");

    public BloodArrowRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(BloodArrowEntity entity) {
        return TEXTURE;
    }
}
