package net.alshanex.magic_realms.entity.tavernkeep;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.redspace.ironsspellbooks.entity.mobs.abstract_spell_casting_mob.AbstractSpellCastingMob;
import io.redspace.ironsspellbooks.entity.mobs.abstract_spell_casting_mob.AbstractSpellCastingMobRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.layer.ItemArmorGeoLayer;

public class TavernKeeperEntityRenderer extends AbstractSpellCastingMobRenderer {
    public TavernKeeperEntityRenderer(EntityRendererProvider.Context context) {
        super(context, new TavernKeeperEntityModel());
        try {
            this.getRenderLayers().removeIf(layer -> layer instanceof ItemArmorGeoLayer);
        } catch (UnsupportedOperationException ignored) {
        }
    }

    @Override
    public void preRender(PoseStack poseStack, AbstractSpellCastingMob animatable, BakedGeoModel model,
                          @Nullable MultiBufferSource bufferSource, @Nullable VertexConsumer buffer,
                          boolean isReRender, float partialTick, int packedLight, int packedOverlay, int colour) {
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, colour);
        model.getBone("head").ifPresent(b -> b.setHidden(false));
        model.getBone("bipedHead").ifPresent(b -> b.setHidden(false));
    }
}
