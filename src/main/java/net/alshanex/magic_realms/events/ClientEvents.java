package net.alshanex.magic_realms.events;

import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.entity.marcus.MarcusEntity;
import net.alshanex.magic_realms.util.MRClientUtils;
import net.alshanex.magic_realms.util.humans.mercenaries.ClientContractedMercenaries;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

import java.util.ArrayList;
import java.util.List;

import static net.alshanex.magic_realms.setup.KeyMappings.OPEN_ASSEMBLY;

@EventBusSubscriber(modid = MagicRealms.MODID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public class ClientEvents {
    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        handleKeybinds();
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
        ClientContractedMercenaries.clear();
    }
}
