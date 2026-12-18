package net.alshanex.magic_realms.block.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.alshanex.magic_realms.block.GeoDecorBlockEntity;
import net.alshanex.magic_realms.block.IcePedestalBlock;
import net.alshanex.magic_realms.block.IceTombBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoBlockRenderer;

public class GeoDecorBlockRenderer extends GeoBlockRenderer<GeoDecorBlockEntity> {
    @Nullable
    private final String innerBoneName;

    public GeoDecorBlockRenderer(String modelPath, String texturePath, @Nullable String innerBoneName) {
        super(new GeoDecorBlockModel<>(modelPath, texturePath));
        this.innerBoneName = innerBoneName;
        if (innerBoneName != null) {
            this.addRenderLayer(new IceShellRenderLayer<>(this, innerBoneName));
        }
    }

    @Override
    public RenderType getRenderType(GeoDecorBlockEntity animatable, ResourceLocation texture,
                                    @Nullable MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityCutoutNoCull(texture);
    }

    @Override
    public AABB getRenderBoundingBox(GeoDecorBlockEntity blockEntity) {
        return new AABB(blockEntity.getBlockPos()).inflate(1.5);
    }

    @Override
    protected void rotateBlock(Direction facing, PoseStack poseStack) {
        super.rotateBlock(facing, poseStack);
        if (innerBoneName != null) {
            poseStack.translate(0.0, 0.0, 0.5);
            poseStack.scale(1.0f, 1.0f, 32.0f / 34.0f);
            poseStack.translate(0.0, 0.0, -0.5);
        }
    }

    @Override
    public void preRender(PoseStack poseStack, GeoDecorBlockEntity animatable, BakedGeoModel model,
                          @Nullable MultiBufferSource bufferSource, @Nullable VertexConsumer buffer,
                          boolean isReRender, float partialTick, int packedLight, int packedOverlay, int colour) {
        if (innerBoneName != null && !isReRender) {
            model.getBone("bb_main").ifPresent(b -> b.setHidden(true));
            model.getBone(innerBoneName).ifPresent(b -> b.setHidden(false));
        }
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, colour);
    }

    @Override
    public void postRender(PoseStack poseStack, GeoDecorBlockEntity animatable, BakedGeoModel model,
                           MultiBufferSource bufferSource, @Nullable VertexConsumer buffer,
                           boolean isReRender, float partialTick, int packedLight, int packedOverlay, int colour) {
        super.postRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, colour);
        if (!isReRender && animatable.getBlockState().getBlock() instanceof IceTombBlock
                && animatable.getBlockState().getValue(IceTombBlock.HAS_FLOWER)) {
            BlockState flowerState = animatable.getBlockState().getValue(IceTombBlock.LILA_FLOWER)
                    ? Blocks.ALLIUM.defaultBlockState()
                    : Blocks.BLUE_ORCHID.defaultBlockState();
            poseStack.pushPose();
            poseStack.translate(-0.425, 1.0, 0.075);
            poseStack.scale(0.85f, 0.85f, 0.85f);
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(
                    flowerState, poseStack, bufferSource, packedLight, packedOverlay, ModelData.EMPTY, null
            );
            poseStack.popPose();
        }
        if (!isReRender && animatable.getBlockState().getBlock() instanceof IcePedestalBlock) {
            ItemStack book = animatable.getStoredSpellbook();
            if (!book.isEmpty()) {
                poseStack.pushPose();
                poseStack.translate(0.0F, 1.0625F, 0.0F);
                poseStack.mulPose(Axis.YP.rotationDegrees(-90.0F));
                poseStack.mulPose(Axis.ZP.rotationDegrees(67.5F));
                poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F));
                poseStack.mulPose(Axis.ZP.rotationDegrees(90.0F));
                poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
                poseStack.translate(0.125F, -0.625F, 0.125F);
                Minecraft.getInstance().getItemRenderer().renderStatic(
                        book, ItemDisplayContext.HEAD, packedLight, packedOverlay,
                        poseStack, bufferSource, animatable.getLevel(), 0
                );
                poseStack.popPose();
            }
            ItemStack ritualItem = animatable.getRitualItem();
            if (!ritualItem.isEmpty()) {
                double time = animatable.getLevel() != null ? animatable.getLevel().getGameTime() + partialTick : partialTick;
                float bob = (float) Math.sin(time * 0.12) * 0.06f;
                float speed = animatable.isRitualActive() ? 9.0f : 2.0f;
                poseStack.pushPose();
                poseStack.translate(0.0F, 1.28F + bob, 0.0F);
                poseStack.mulPose(Axis.YP.rotationDegrees((float) (time * speed % 360.0)));
                poseStack.scale(0.85F, 0.85F, 0.85F);
                Minecraft.getInstance().getItemRenderer().renderStatic(
                        ritualItem, ItemDisplayContext.GROUND, packedLight, packedOverlay,
                        poseStack, bufferSource, animatable.getLevel(), 0
                );
                poseStack.popPose();
            }
        }
    }
}
