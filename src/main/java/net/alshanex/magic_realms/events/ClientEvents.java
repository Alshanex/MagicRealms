package net.alshanex.magic_realms.events;

import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;
import io.redspace.ironsspellbooks.registries.SoundRegistry;
import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.entity.marcus.MarcusEntity;
import net.alshanex.magic_realms.util.MRClientUtils;
import net.alshanex.magic_realms.util.humans.mercenaries.ClientContractedMercenaries;
import net.alshanex.magic_realms.world.dimension.MRDimensions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

import static net.alshanex.magic_realms.setup.KeyMappings.OPEN_ASSEMBLY;

@EventBusSubscriber(modid = MagicRealms.MODID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public class ClientEvents {
    private static final ResourceLocation POWDER_SNOW_OUTLINE = ResourceLocation.withDefaultNamespace("textures/misc/powder_snow_outline.png");
    private static float blizzardIntensity = 0.0f;
    private static float thickBlizzardIntensity = 0.0f;
    private static int blizzardSoundCooldown = 0;

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        handleKeybinds();
        updateBlizzardIntensity();
    }

    private static void updateBlizzardIntensity() {
        Minecraft mc = Minecraft.getInstance();
        boolean active = false;
        boolean thick = false;
        if (mc.level != null && mc.player != null) {
            for (MarcusEntity marcus : mc.level.getEntitiesOfClass(MarcusEntity.class, mc.player.getBoundingBox().inflate(64.0))) {
                if (marcus.isAlive() && marcus.isBlizzardActive()) {
                    active = true;
                    if (marcus.isThickBlizzard()) {
                        thick = true;
                    }
                }
            }
        }
        if (thick && active) {
            thickBlizzardIntensity = Math.min(1.0f, thickBlizzardIntensity + 0.06f);
        } else {
            thickBlizzardIntensity = Math.max(0.0f, thickBlizzardIntensity - 0.04f);
        }
        if (active) {
            blizzardIntensity = Math.min(1.0f, blizzardIntensity + 0.04f);
            if (mc.level != null && mc.player != null && !mc.isPaused()) {
                if (blizzardSoundCooldown <= 0) {
                    float pitch = mc.level.random.nextIntBetweenInclusive(15, 20) * 0.1f;
                    float volume = 0.45f + 0.75f * blizzardIntensity;
                    mc.level.playLocalSound(
                            mc.player.getX(), mc.player.getY(), mc.player.getZ(),
                            SoundRegistry.CONE_OF_COLD_LOOP.get(), SoundSource.HOSTILE,
                            volume, pitch, false
                    );
                    blizzardSoundCooldown = 10;
                } else {
                    blizzardSoundCooldown--;
                }
            }
        } else {
            blizzardIntensity = Math.max(0.0f, blizzardIntensity - 0.06f);
            blizzardSoundCooldown = 0;
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onBlizzardFogColor(ViewportEvent.ComputeFogColor event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.level.dimension().equals(MRDimensions.TAVERNKEEPER_TRIAL)) {
            event.setRed(1.0f);
            event.setGreen(0.96f);
            event.setBlue(0.82f);
            return;
        }
        if (blizzardIntensity <= 0.001f) return;
        float t = blizzardIntensity * 0.85f;
        event.setRed(Mth.lerp(t, event.getRed(), 0.72f));
        event.setGreen(Mth.lerp(t, event.getGreen(), 0.82f));
        event.setBlue(Mth.lerp(t, event.getBlue(), 0.92f));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onBlizzardRenderFog(ViewportEvent.RenderFog event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.level.dimension().equals(MRDimensions.TAVERNKEEPER_TRIAL)) {
            event.setNearPlaneDistance(26.0f);
            event.setFarPlaneDistance(48.0f);
            event.setFogShape(FogShape.SPHERE);
            event.setCanceled(true);
            return;
        }
        if (blizzardIntensity <= 0.001f) return;
        float baseNear = Mth.lerp(blizzardIntensity, event.getNearPlaneDistance(), 0.5f);
        float baseFar = Mth.lerp(blizzardIntensity, event.getFarPlaneDistance(), 11.0f);
        float near = Mth.lerp(thickBlizzardIntensity, baseNear, 0.1f);
        float far = Mth.lerp(thickBlizzardIntensity, baseFar, 3.6f);
        event.setNearPlaneDistance(near);
        event.setFarPlaneDistance(Math.max(near + 1.5f, far));
        event.setFogShape(FogShape.SPHERE);
        event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onBlizzardScreenOverlay(RenderGuiEvent.Pre event) {
        if (blizzardIntensity <= 0.001f) return;
        Minecraft mc = Minecraft.getInstance();
        int w = mc.getWindow().getGuiScaledWidth();
        int h = mc.getWindow().getGuiScaledHeight();
        GuiGraphics g = event.getGuiGraphics();

        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(0.85f, 0.94f, 1.0f, 0.55f * blizzardIntensity);
        g.blit(POWDER_SNOW_OUTLINE, 0, 0, w, h, 0.0f, 0.0f, 256, 256, 256, 256);
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);

        int hazeAlpha = (int) (46 * blizzardIntensity + 115 * thickBlizzardIntensity);
        g.fill(0, 0, w, h, (Math.min(200, hazeAlpha) << 24) | 0xDDEEFF);

        double timeSec = System.currentTimeMillis() / 1000.0;
        int streakCount = 42 + (int) (24 * thickBlizzardIntensity);
        for (int i = 0; i < streakCount; i++) {
            float speed = 180.0f + (i % 5) * 45.0f;
            float sx = (float) (((i * 97.3 + timeSec * speed) % (w + 60)) - 30);
            float sy = (float) (((i * 53.7 + timeSec * (speed * 0.45)) % (h + 40)) - 20);
            int streakW = 8 + (i % 4) * 4;
            int streakH = 1 + (i % 2);
            int alpha = (int) ((110 + (i % 4) * 30) * blizzardIntensity);
            int color = (Math.min(255, alpha) << 24) | 0xEAF6FF;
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

    private static final ResourceLocation[] MARCUS_BOSSBAR_BG = {
            ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "textures/gui/bossbars/marcus_phase1_bg.png"),
            ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "textures/gui/bossbars/marcus_phase2_bg.png"),
            ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "textures/gui/bossbars/marcus_phase3_bg.png")
    };
    private static final ResourceLocation[] MARCUS_BOSSBAR_FILL = {
            ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "textures/gui/bossbars/marcus_phase1_fill.png"),
            ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "textures/gui/bossbars/marcus_phase2_fill.png"),
            ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "textures/gui/bossbars/marcus_phase3_fill.png")
    };
    private static final ResourceLocation[] MARCUS_BOSSBAR_FG = {
            ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "textures/gui/bossbars/marcus_phase1_fg.png"),
            ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "textures/gui/bossbars/marcus_phase2_fg.png"),
            ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "textures/gui/bossbars/marcus_phase3_fg.png")
    };
    private static final ResourceLocation MARCUS_BOSSBAR_INVINCIBLE_FILL =
            ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "textures/gui/bossbars/marcus_invincible_fill.png");

    @SubscribeEvent
    public static void onBossBarPre(CustomizeGuiOverlayEvent.BossEventProgress event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        String eventId = event.getBossEvent().getId().toString();
        for (MarcusEntity marcus : mc.level.getEntitiesOfClass(MarcusEntity.class, mc.player.getBoundingBox().inflate(128.0))) {
            if (eventId.equals(marcus.getBossBarIdString())) {
                event.setCanceled(true);
                event.setIncrement(36);

                int phaseIdx = Mth.clamp(marcus.getPhase() - 1, 0, 2);
                float progress = phaseIdx == 2 ? 1.0f : Mth.clamp(event.getBossEvent().getProgress(), 0.0f, 1.0f);
                float shield = marcus.getShieldBarValue();

                final int texW = 320;
                final int texH = 76;
                final int barWidth = 232;
                final int barHeight = 7;
                final float scale = 0.62f;

                int centerX = event.getX() + 91;
                int baseY = event.getY();

                GuiGraphics g = event.getGuiGraphics();

                g.pose().pushPose();
                g.pose().translate(centerX, baseY - 11, 0);
                g.pose().scale(scale, scale, 1.0f);

                int texX = -texW / 2;
                int texY = 0;
                int fillX = texX + 44;
                int fillY = texY + 32;

                // 1. Background frame, wings, horns, snow, and crystals
                g.blit(MARCUS_BOSSBAR_BG[phaseIdx], texX, texY, 0, 0, texW, texH, texW, texH);

                // 2. Clipped health bar fill (swaps to white faceted fill when invulnerable)
                boolean invulnerable = shield < 0.0f
                        || marcus.isSummoningBlizzard()
                        || event.getBossEvent().getColor() == BossEvent.BossBarColor.WHITE;
                ResourceLocation fillTex = invulnerable ? MARCUS_BOSSBAR_INVINCIBLE_FILL : MARCUS_BOSSBAR_FILL[phaseIdx];
                int filledWidth = Math.round(barWidth * progress);
                if (filledWidth > 0) {
                    g.blit(fillTex, fillX, fillY, 0, 0, filledWidth, barHeight, barWidth, barHeight);
                }

                // 3. Damage reduction overlay (underneath portrait & Phase 3 chains)
                if (!invulnerable && shield > 0.001f) {
                    int drWidth = Math.max(1, Math.round(barWidth * Math.min(1.0f, shield)));
                    int fillColor = phaseIdx == 0 ? 0x9955DDFF : 0x99EE2233;
                    int edgeColor = phaseIdx == 0 ? 0xFFAAEEFF : 0xFFFF8899;
                    g.fill(fillX, fillY, fillX + drWidth, fillY + barHeight, fillColor);
                    g.fill(fillX + drWidth - 1, fillY, fillX + drWidth, fillY + barHeight, edgeColor);
                }

                // 4. Foreground Marcus portrait and Phase 3 chains
                g.blit(MARCUS_BOSSBAR_FG[phaseIdx], texX, texY, 0, 0, texW, texH, texW, texH);

                g.pose().popPose();

                // 5. Boss name centered above the bar at normal font scale
                g.drawCenteredString(mc.font, event.getBossEvent().getName(), centerX, baseY - 9, 0xFFFFFF);
                break;
            }
        }
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        blizzardIntensity = 0.0f;
        thickBlizzardIntensity = 0.0f;
        blizzardSoundCooldown = 0;
        ClientContractedMercenaries.clear();
    }
}
