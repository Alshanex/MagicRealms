package net.alshanex.magic_realms.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.registry.MRItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;

@EventBusSubscriber(modid = MagicRealms.MODID, value = Dist.CLIENT)
public final class MarcusDrumOffhandRenderer {
    private static final ResourceLocation DRUMSTICK_GEO =
            ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "geo/marcus_drumstick.geo.json");
    private static final ResourceLocation MARCUS_TEX =
            ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "textures/entity/marcus.png");

    private MarcusDrumOffhandRenderer() {}

    @EventBusSubscriber(modid = MagicRealms.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class LayerRegistrar {
        @SubscribeEvent
        @SuppressWarnings({"unchecked", "rawtypes"})
        public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
            for (PlayerSkin.Model skin : event.getSkins()) {
                PlayerRenderer renderer = event.getSkin(skin);
                if (renderer != null) {
                    renderer.addLayer(new DrumstickOffhandLayer(renderer));
                }
            }
            for (EntityType<?> type : event.getEntityTypes()) {
                var renderer = event.getRenderer(type);
                if (renderer instanceof LivingEntityRenderer livingRenderer
                        && livingRenderer.getModel() instanceof HumanoidModel<?>) {
                    livingRenderer.addLayer(new DrumstickOffhandLayer(livingRenderer));
                }
            }
        }
    }

    private static final class DrumstickOffhandLayer<T extends LivingEntity, M extends HumanoidModel<T>>
            extends RenderLayer<T, M> {
        DrumstickOffhandLayer(RenderLayerParent<T, M> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource bufferSource, int packedLight,
                           T entity, float limbSwing, float limbSwingAmount, float partialTicks,
                           float ageInTicks, float netHeadYaw, float headPitch) {
            if (!entity.getMainHandItem().is(MRItems.MARCUS_DRUM.get())) return;
            if (!entity.getOffhandItem().isEmpty()) return;

            poseStack.pushPose();
            HumanoidArm offArm = entity.getMainArm().getOpposite();
            getParentModel().translateToHand(offArm, poseStack);
            // translateToHand ends at the shoulder; move down along +Y to the fist, with Z-aligned stick pointing forward
            boolean left = offArm == HumanoidArm.LEFT;
            poseStack.translate((left ? 1.0f : -1.0f) / 16.0f, 0.56f, -0.10f);
            renderDrumstick(poseStack, bufferSource, packedLight);
            poseStack.popPose();
        }
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        if (event.getHand() != InteractionHand.OFF_HAND) return;
        var player = Minecraft.getInstance().player;
        if (player == null) return;
        if (!player.getMainHandItem().is(MRItems.MARCUS_DRUM.get())) return;
        if (!player.getOffhandItem().isEmpty()) return;

        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        int sign = player.getMainArm() == HumanoidArm.RIGHT ? -1 : 1;
        poseStack.translate(sign * 0.36f, -0.25f, -0.45f);
        poseStack.mulPose(Axis.XP.rotationDegrees(30f));
        poseStack.mulPose(Axis.YP.rotationDegrees(sign * 15f));
        renderDrumstick(poseStack, event.getMultiBufferSource(), event.getPackedLight());
        poseStack.popPose();
    }

    private static void renderDrumstick(PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        BakedGeoModel model = GeckoLibCache.getBakedModels().get(DRUMSTICK_GEO);
        if (model == null) return;
        VertexConsumer vc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(MARCUS_TEX));
        PoseStack.Pose pose = poseStack.last();
        for (GeoBone bone : model.topLevelBones()) {
            renderBone(vc, pose, bone, packedLight);
        }
    }

    private static void renderBone(VertexConsumer vc, PoseStack.Pose pose, GeoBone bone, int packedLight) {
        for (GeoCube cube : bone.getCubes()) {
            for (GeoQuad quad : cube.quads()) {
                if (quad == null) continue;
                org.joml.Vector3f normal = new org.joml.Vector3f((float) quad.normal().x(), (float) quad.normal().y(), (float) quad.normal().z());
                pose.normal().transform(normal);
                for (GeoVertex v : quad.vertices()) {
                    org.joml.Vector3f pos = new org.joml.Vector3f(v.position().x(), v.position().y(), v.position().z());
                    pose.pose().transformPosition(pos);
                    vc.addVertex(pos.x, pos.y, pos.z)
                            .setColor(255, 255, 255, 255)
                            .setUv(v.texU(), v.texV())
                            .setOverlay(OverlayTexture.NO_OVERLAY)
                            .setLight(packedLight)
                            .setNormal(normal.x, normal.y, normal.z);
                }
            }
        }
        for (GeoBone child : bone.getChildBones()) {
            renderBone(vc, pose, child, packedLight);
        }
    }
}
