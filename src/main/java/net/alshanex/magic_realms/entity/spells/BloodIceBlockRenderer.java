package net.alshanex.magic_realms.entity.spells;

import io.redspace.ironsspellbooks.entity.spells.ice_block.IceBlockProjectile;
import io.redspace.ironsspellbooks.entity.spells.ice_block.IceBlockRenderer;
import net.alshanex.magic_realms.MagicRealms;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class BloodIceBlockRenderer extends IceBlockRenderer {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            MagicRealms.MODID, "textures/entity/blood_ice_block.png");

    public BloodIceBlockRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(IceBlockProjectile animatable) {
        return TEXTURE;
    }
}
