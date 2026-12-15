package net.alshanex.magic_realms.entity.spells;

import io.redspace.ironsspellbooks.entity.spells.ice_spike.IceSpikeEntity;
import io.redspace.ironsspellbooks.entity.spells.ice_spike.IceSpikeRenderer;
import net.alshanex.magic_realms.MagicRealms;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class BloodIceSpikeRenderer extends IceSpikeRenderer {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            MagicRealms.MODID, "textures/entity/blood_ice_spike.png");

    public BloodIceSpikeRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(IceSpikeEntity entity) {
        return TEXTURE;
    }
}
