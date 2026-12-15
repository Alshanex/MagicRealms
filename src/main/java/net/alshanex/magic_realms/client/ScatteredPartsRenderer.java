package net.alshanex.magic_realms.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.data.ChimeraSlot;
import net.alshanex.magic_realms.entity.marcus.MarcusEntity;
import net.alshanex.magic_realms.util.chimera.ChimeraModelResolver;
import net.alshanex.magic_realms.util.chimera.ChimeraPartSource;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;

@EventBusSubscriber(modid = MagicRealms.MODID, value = Dist.CLIENT)
public final class ScatteredPartsRenderer {
    private static final ChimeraSlot[] DISPLAY_SLOTS = {
            ChimeraSlot.HEAD, ChimeraSlot.TORSO, ChimeraSlot.LEFT_ARM, ChimeraSlot.RIGHT_ARM
    };
    private static final float[][] SLOT_OFFSETS = {
            {0.0f, 0.0f, 0.0f},
            {-0.35f, 0.0f, 0.25f},
            {0.38f, 0.0f, -0.22f},
            {-0.28f, 0.0f, -0.35f}
    };
    private static final float[] SLOT_YAW = {25f, 110f, -65f, 155f};

    private ScatteredPartsRenderer() {}

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;

        AABB box = mc.player.getBoundingBox().inflate(64);
        var marcuses = mc.level.getEntitiesOfClass(MarcusEntity.class, box);
        if (marcuses.isEmpty()) return;

        PoseStack poseStack = event.getPoseStack();
        Vec3 cam = event.getCamera().getPosition();
        MultiBufferSource.BufferSource bufferSource = mc.renderBuffers().bufferSource();

        for (MarcusEntity marcus : marcuses) {
            CompoundTag root = marcus.getScatteredPartsTag();
            if (!root.contains("Parts", Tag.TAG_LIST)) continue;
            ListTag list = root.getList("Parts", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag entry = list.getCompound(i);
                double x = entry.getDouble("x");
                double y = entry.getDouble("y");
                double z = entry.getDouble("z");
                ResourceLocation entityId = ResourceLocation.tryParse(entry.getString("id"));
                if (entityId == null) continue;

                int packedLight = LevelRenderer.getLightColor(mc.level, BlockPos.containing(x, y + 0.2, z));

                for (int s = 0; s < DISPLAY_SLOTS.length; s++) {
                    ChimeraSlot slot = DISPLAY_SLOTS[s];
                    var resolved = ChimeraModelResolver.buildPartSource(entityId, slot);
                    if (resolved.isEmpty()) continue;

                    ChimeraPartSource source = resolved.get();
                    poseStack.pushPose();
                    poseStack.translate(
                            x - cam.x + SLOT_OFFSETS[s][0],
                            y - cam.y + 0.05,
                            z - cam.z + SLOT_OFFSETS[s][2]
                    );
                    poseStack.mulPose(Axis.YP.rotationDegrees(SLOT_YAW[s] + (i * 47 % 360)));
                    poseStack.mulPose(Axis.XP.rotationDegrees(90f));
                    renderPartSource(poseStack, bufferSource, source, packedLight);
                    poseStack.popPose();
                }
            }
        }
        bufferSource.endBatch();
    }

    private static void renderPartSource(PoseStack poseStack, MultiBufferSource bufferSource,
                                         ChimeraPartSource source, int packedLight) {
        VertexConsumer vc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(source.texture()));
        float scale = source.scale();

        if (!source.vanillaParts().isEmpty()) {
            for (ModelPart part : source.vanillaParts()) {
                poseStack.pushPose();
                poseStack.scale(-1.0f, -1.0f, 1.0f);
                poseStack.translate(0.0f, -24.0f / 16.0f, 0.0f);
                if (Math.abs(scale - 1.0f) > 0.001f) {
                    poseStack.scale(scale, scale, scale);
                }
                float ox = part.xRot, oy = part.yRot, oz = part.zRot;
                part.xRot = 0; part.yRot = 0; part.zRot = 0;
                part.render(poseStack, vc, packedLight, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
                part.xRot = ox; part.yRot = oy; part.zRot = oz;
                poseStack.popPose();
            }
        } else {
            for (GeoBone bone : source.geoParts()) {
                poseStack.pushPose();
                float dpx = bone.getPivotX() / 16.0f;
                float dpy = bone.getPivotY() / 16.0f;
                float dpz = bone.getPivotZ() / 16.0f;
                poseStack.translate(-dpx * scale, -dpy * scale, -dpz * scale);
                if (Math.abs(scale - 1.0f) > 0.001f) {
                    poseStack.scale(scale, scale, scale);
                }
                renderGeoBone(poseStack, vc, bone, packedLight);
                poseStack.popPose();
            }
        }
    }

    private static void renderGeoBone(PoseStack poseStack, VertexConsumer vc, GeoBone bone, int packedLight) {
        if (!bone.getCubes().isEmpty()) {
            PoseStack.Pose pose = poseStack.last();
            for (GeoCube cube : bone.getCubes()) {
                for (GeoQuad quad : cube.quads()) {
                    if (quad == null) continue;
                    Vector3f normal = new Vector3f((float) quad.normal().x(), (float) quad.normal().y(), (float) quad.normal().z());
                    pose.normal().transform(normal);
                    for (GeoVertex v : quad.vertices()) {
                        Vector3f pos = new Vector3f(v.position().x(), v.position().y(), v.position().z());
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
        }
        for (GeoBone child : bone.getChildBones()) {
            poseStack.pushPose();
            float px = child.getPivotX() / 16.0f;
            float py = child.getPivotY() / 16.0f;
            float pz = child.getPivotZ() / 16.0f;
            poseStack.translate(px, py, pz);
            if (child.getRotX() != 0 || child.getRotY() != 0 || child.getRotZ() != 0) {
                poseStack.mulPose(new Quaternionf().rotationZYX(child.getRotZ(), child.getRotY(), child.getRotX()));
            }
            poseStack.translate(-px, -py, -pz);
            renderGeoBone(poseStack, vc, child, packedLight);
            poseStack.popPose();
        }
    }
}
