package net.alshanex.magic_realms.item;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.alshanex.magic_realms.block.client.GeoDecorBlockModel;
import net.alshanex.magic_realms.block.client.IceShellRenderLayer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.function.Consumer;

public class GeoDecorBlockItem extends BlockItem implements GeoItem {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final String modelPath;
    private final String texturePath;
    @Nullable
    private final String innerBoneName;

    public GeoDecorBlockItem(Block block, Properties properties,
                             String modelPath, String texturePath, @Nullable String innerBoneName) {
        super(block, properties);
        this.modelPath = modelPath;
        this.texturePath = texturePath;
        this.innerBoneName = innerBoneName;
    }

    @Override
    public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
        consumer.accept(new GeoRenderProvider() {
            private GeoItemRenderer<GeoDecorBlockItem> renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getGeoItemRenderer() {
                if (this.renderer == null) {
                    this.renderer = new GeoItemRenderer<>(new GeoDecorBlockModel<>(modelPath, texturePath)) {
                        {
                            if (innerBoneName != null) {
                                this.addRenderLayer(new IceShellRenderLayer<>(this, innerBoneName));
                            }
                        }

                        @Override
                        public RenderType getRenderType(GeoDecorBlockItem animatable, ResourceLocation texture,
                                                        @Nullable MultiBufferSource bufferSource, float partialTick) {
                            return RenderType.entityCutoutNoCull(texture);
                        }

                        @Override
                        public void preRender(PoseStack poseStack, GeoDecorBlockItem animatable, BakedGeoModel model,
                                              @Nullable MultiBufferSource bufferSource, @Nullable VertexConsumer buffer,
                                              boolean isReRender, float partialTick, int packedLight, int packedOverlay, int colour) {
                            if (innerBoneName != null && !isReRender) {
                                poseStack.translate(0.0, 0.0, -0.5);
                                poseStack.scale(1.0f, 1.0f, 32.0f / 34.0f);
                                model.getBone("bb_main").ifPresent(b -> b.setHidden(true));
                                model.getBone(innerBoneName).ifPresent(b -> b.setHidden(false));
                            }
                            super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, colour);
                        }
                    };
                }
                return this.renderer;
            }
        });
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
