package net.alshanex.magic_realms.events;

import com.mojang.blaze3d.systems.RenderSystem;
import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.entity.marcus.MarcusEntity;
import net.alshanex.magic_realms.util.MRClientUtils;
import net.alshanex.magic_realms.util.humans.mercenaries.ClientContractedMercenaries;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

import java.util.ArrayList;
import java.util.List;

import static net.alshanex.magic_realms.setup.KeyMappings.OPEN_ASSEMBLY;

@EventBusSubscriber(modid = MagicRealms.MODID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public class ClientEvents {
    private static final ResourceLocation POWDER_SNOW_OUTLINE = ResourceLocation.withDefaultNamespace("textures/misc/powder_snow_outline.png");
    private static float blizzardIntensity = 0.0f;

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        handleKeybinds();
        updateBlizzardIntensity();
    }

    private static void updateBlizzardIntensity() {
        Minecraft mc = Minecraft.getInstance();
        boolean active = false;
        if (mc.level != null && mc.player != null) {
            for (MarcusEntity marcus : mc.level.getEntitiesOfClass(MarcusEntity.class, mc.player.getBoundingBox().inflate(64.0))) {
                if (marcus.isAlive() && marcus.isBlizzardActive()) {
                    active = true;
                    break;
                }
            }
        }
        if (active) {
            blizzardIntensity = Math.min(1.0f, blizzardIntensity + 0.04f);
        } else {
            blizzardIntensity = Math.max(0.0f, blizzardIntensity - 0.06f);
        }
    }

    @SubscribeEvent
    public static void onBlizzardFogColor(ViewportEvent.ComputeFogColor event) {
        if (blizzardIntensity <= 0.001f) return;
        float t = blizzardIntensity * 0.85f;
        event.setRed(Mth.lerp(t, event.getRed(), 0.72f));
        event.setGreen(Mth.lerp(t, event.getGreen(), 0.82f));
        event.setBlue(Mth.lerp(t, event.getBlue(), 0.92f));
    }

    @SubscribeEvent
    public static void onBlizzardRenderFog(ViewportEvent.RenderFog event) {
        if (blizzardIntensity <= 0.001f) return;
        float near = Mth.lerp(blizzardIntensity, event.getNearPlaneDistance(), 0.5f);
        float far = Mth.lerp(blizzardIntensity, event.getFarPlaneDistance(), 11.0f);
        event.setNearPlaneDistance(near);
        event.setFarPlaneDistance(Math.max(near + 2.0f, far));
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onBlizzardScreenOverlay(RenderGuiLayerEvent.Post event) {
        if (!event.getName().equals(VanillaGuiLayers.CAMERA_OVERLAYS) || blizzardIntensity <= 0.001f) return;
        Minecraft mc = Minecraft.getInstance();
        int w = mc.getWindow().getGuiScaledWidth();
        int h = mc.getWindow().getGuiScaledHeight();
        GuiGraphics g = event.getGuiGraphics();

        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(0.85f, 0.94f, 1.0f, 0.52f * blizzardIntensity);
        g.blit(POWDER_SNOW_OUTLINE, 0, 0, w, h, 0.0f, 0.0f, 256, 256, 256, 256);
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);

        int hazeAlpha = (int) (42 * blizzardIntensity);
        g.fill(0, 0, w, h, (hazeAlpha << 24) | 0xDDEEFF);

        double timeSec = System.currentTimeMillis() / 1000.0;
        for (int i = 0; i < 42; i++) {
            float speed = 180.0f + (i % 5) * 45.0f;
            float sx = (float) (((i * 97.3 + timeSec * speed) % (w + 60)) - 30);
            float sy = (float) (((i * 53.7 + timeSec * (speed * 0.45)) % (h + 40)) - 20);
            int streakW = 8 + (i % 4) * 4;
            int streakH = 1 + (i % 2);
            int alpha = (int) ((110 + (i % 4) * 30) * blizzardIntensity);
            int color = (alpha << 24) | 0xEAF6FF;
            g.fill((int) sx, (int) sy, (int) sx + streakW, (int) sy + streakH, color);
        }

        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }

    private static void handleKeybinds() {
        while (OPEN_ASSEMBLY.consume()) {
            MRClientUtils.openAssemblyScreen();
        }
    }

    private record MarcusBossBarOverlay(int x, int y, int phase, float shield) {}
    private static final List<MarcusBossBarOverlay> PENDING_BOSS_BARS = new ArrayList<>();

    @SubscribeEvent
    public static void onBossBarPre(CustomizeGuiOverlayEvent.BossEventProgress event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        String eventId = event.getBossEvent().getId().toString();
        for (MarcusEntity marcus : mc.level.getEntitiesOfClass(MarcusEntity.class, mc.player.getBoundingBox().inflate(128.0))) {
            if (eventId.equals(marcus.getBossBarIdString())) {
                PENDING_BOSS_BARS.add(new MarcusBossBarOverlay(event.getX(), event.getY(), marcus.getPhase(), marcus.getShieldBarValue()));
                break;
            }
        }
    }

    @SubscribeEvent
    public static void onBossBarPost(RenderGuiLayerEvent.Post event) {
        if (!event.getName().equals(VanillaGuiLayers.BOSS_OVERLAY) || PENDING_BOSS_BARS.isEmpty()) return;
        GuiGraphics g = event.getGuiGraphics();
        final int barWidth = 182;
        final int barHeight = 5;

        for (MarcusBossBarOverlay bar : PENDING_BOSS_BARS) {
            int x = bar.x();
            int y = bar.y();
            if (bar.shield() < 0.0f) {
                // Invulnerable overlay across the full boss bar
                g.fill(x, y, x + barWidth, y + barHeight, 0x66FFFFFF);
                g.fill(x, y, x + barWidth, y + 1, 0xCCFFFFFF);
                g.fill(x, y + barHeight - 1, x + barWidth, y + barHeight, 0xCCFFFFFF);
            } else if (bar.shield() > 0.001f) {
                // Damage reduction overlay on the boss health bar
                int drWidth = Math.max(1, Math.round(barWidth * Math.min(1.0f, bar.shield())));
                int fillColor = bar.phase() == 1 ? 0x9955DDFF : 0x99EE2233;
                int edgeColor = bar.phase() == 1 ? 0xFFAAEEFF : 0xFFFF8899;
                g.fill(x, y, x + drWidth, y + barHeight, fillColor);
                g.fill(x + drWidth - 1, y, x + drWidth, y + barHeight, edgeColor);
            }
        }
        PENDING_BOSS_BARS.clear();
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        blizzardIntensity = 0.0f;
        ClientContractedMercenaries.clear();
    }
}
