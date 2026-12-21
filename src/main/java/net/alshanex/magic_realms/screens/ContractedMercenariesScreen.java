package net.alshanex.magic_realms.screens;

import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.data.ContractedMercenaryEntry;
import net.alshanex.magic_realms.network.TeleportMercenaryPacket;
import net.alshanex.magic_realms.util.humans.mercenaries.ClientContractedMercenaries;
import net.alshanex.magic_realms.util.humans.mercenaries.chat.MercenaryFaceDrawer;
import net.alshanex.magic_realms.util.humans.mercenaries.chat.MercenaryMessageFormatter;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Lists the player's contracted mercenaries <b>in their current dimension</b> as cards (face, name, class, health) and lets
 * them teleport the selected one.
 */
@OnlyIn(Dist.CLIENT)
public class ContractedMercenariesScreen extends Screen {
    private static final ResourceLocation BG_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "textures/gui/mercenary_recall_screen.png");
    private static final ResourceLocation ENTRY_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "textures/gui/mercenary_recall_entry.png");
    private static final ResourceLocation BUTTON_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "textures/gui/mercenary_recall_button.png");

    private static final int PANEL_W = 240;
    private static final int PANEL_H = 244;
    private static final int CARD_W = 210;
    private static final int CARD_H = 34;
    private static final int CARD_GAP = 3;
    private static final int STRIDE = CARD_H + CARD_GAP;
    private static final int FACE_SIZE = 24;
    private static final int HEALTH_BAR_W = 70;

    private static final int LIST_OFFSET_X = 12;
    private static final int LIST_OFFSET_Y = 28;
    private static final int LIST_H = 182;
    private static final int SCROLLBAR_OFFSET_X = 224;
    private static final int SCROLLBAR_OFFSET_Y = 28;
    private static final int SCROLLBAR_W = 5;
    private static final int SCROLLBAR_H = 180;

    private int left, top;
    private int listX, listY;
    private double scrollOffset;
    @Nullable private UUID selected;
    private Button teleportButton;

    public ContractedMercenariesScreen() {
        super(Component.translatable("gui.magic_realms.mercenaries.title"));
    }

    @Override
    protected void init() {
        left = (this.width - PANEL_W) / 2;
        top = (this.height - PANEL_H) / 2;
        listX = left + LIST_OFFSET_X;
        listY = top + LIST_OFFSET_Y;

        teleportButton = addRenderableWidget(new TexturedButton(
                left + 16, top + 218, 208, 18,
                Component.translatable("gui.magic_realms.mercenaries.teleport"),
                b -> teleportSelected(),
                BUTTON_TEXTURE));
        updateButtonState();
    }

    private List<ContractedMercenaryEntry> entries() {
        LocalPlayer player = this.minecraft == null ? null : this.minecraft.player;
        if (player == null) return List.of();
        long now = player.level().getGameTime();
        return ClientContractedMercenaries.get().stream()
                .filter(e -> !e.isExpired(now))
                .toList();
    }

    private void updateButtonState() {
        if (selected != null && entries().stream().noneMatch(e -> e.uuid().equals(selected))) {
            selected = null;
        }
        teleportButton.active = selected != null;
    }

    private void teleportSelected() {
        if (selected == null) return;
        PacketDistributor.sendToServer(new TeleportMercenaryPacket(selected));
        onClose();
    }

    @Override
    public void tick() {
        super.tick();
        updateButtonState();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        g.blit(BG_TEXTURE, left, top, 0, 0, PANEL_W, PANEL_H, PANEL_W, PANEL_H);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);

        List<ContractedMercenaryEntry> list = entries();
        clampScroll(list.size());

        if (list.isEmpty()) {
            g.drawCenteredString(font, Component.translatable("gui.magic_realms.mercenaries.empty"),
                    left + PANEL_W / 2, listY + LIST_H / 2 - 4, 0xFFBBBBBB);
            return;
        }

        boolean scrollable = contentHeight(list.size()) > LIST_H;
        long now = this.minecraft.player.level().getGameTime();

        g.enableScissor(listX, listY, listX + CARD_W, listY + LIST_H);
        for (int i = 0; i < list.size(); i++) {
            int y = listY + i * STRIDE - (int) scrollOffset;
            if (y + CARD_H < listY || y > listY + LIST_H) continue;

            boolean hovered = mouseX >= listX && mouseX < listX + CARD_W
                    && mouseY >= Math.max(y, listY) && mouseY < Math.min(y + CARD_H, listY + LIST_H);
            ContractedMercenaryEntry e = list.get(i);
            renderCard(g, e, listX, y, hovered, e.uuid().equals(selected), now);
        }
        g.disableScissor();

        if (scrollable) renderScrollbar(g, list.size());
    }

    private void renderCard(GuiGraphics g, ContractedMercenaryEntry e, int x, int y, boolean hovered, boolean isSelected, long now) {
        g.blit(ENTRY_TEXTURE, x, y, 0, 0, CARD_W, CARD_H, CARD_W, CARD_H);
        if (isSelected) {
            g.fill(x + 1, y + 1, x + CARD_W - 1, y + CARD_H - 1, 0x28FFB800);
            g.renderOutline(x - 1, y - 1, CARD_W + 2, CARD_H + 2, 0xFF8B4500);
            g.renderOutline(x, y, CARD_W, CARD_H, 0xFFFFD24C);
        } else if (hovered) {
            g.fill(x + 1, y + 1, x + CARD_W - 1, y + CARD_H - 1, 0x22FFFFFF);
        }

        int faceX = x + 5;
        int faceY = y + (CARD_H - FACE_SIZE) / 2;
        MercenaryFaceDrawer.draw(g, e.face(), faceX, faceY, FACE_SIZE);

        int tx = faceX + FACE_SIZE + 6;
        int right = x + CARD_W - 5;

        Component tag = e.permanent()
                ? Component.translatable("gui.magic_realms.mercenaries.permanent")
                : Component.translatable("gui.magic_realms.mercenaries.remaining", remainingMinutes(e, now));
        int tagColor = e.permanent() ? 0xFF7A4200 : 0xFF555555;
        int tagW = font.width(tag);
        g.drawString(font, tag, right - tagW, y + 4, tagColor, false);

        Integer rgb = MercenaryMessageFormatter.colorFor(e.uuid()).getColor();
        String name = font.plainSubstrByWidth(e.name(), Math.max(0, right - tagW - 4 - tx));
        g.drawString(font, name, tx, y + 4, (rgb == null ? 0xFFFFFF : rgb) | 0xFF000000, true);

        List<FormattedCharSequence> classLines = font.split(e.combatClass(), Math.max(1, right - tx));
        if (!classLines.isEmpty()) g.drawString(font, classLines.get(0), tx, y + 14, 0xFF4A3728, false);

        float ratio = e.maxHealth() > 0 ? Mth.clamp(e.health() / e.maxHealth(), 0f, 1f) : 0f;
        int barY = y + 25;
        g.fill(tx, barY, tx + HEALTH_BAR_W, barY + 5, 0xFF1A120B);
        g.fill(tx + 1, barY + 1, tx + 1 + (int) ((HEALTH_BAR_W - 2) * ratio), barY + 4, healthColor(ratio));
        g.drawString(font, formatHp(e.health()) + " / " + formatHp(e.maxHealth()),
                tx + HEALTH_BAR_W + 4, y + 23, 0xFF3B2818, false);
    }

    private void renderScrollbar(GuiGraphics g, int count) {
        int x = left + SCROLLBAR_OFFSET_X;
        int y = top + SCROLLBAR_OFFSET_Y;
        int content = contentHeight(count);
        int thumbH = Math.max(12, SCROLLBAR_H * LIST_H / content);
        double maxScroll = content - LIST_H;
        int thumbY = y + (int) ((SCROLLBAR_H - thumbH) * (scrollOffset / maxScroll));
        g.fill(x, thumbY, x + SCROLLBAR_W, thumbY + thumbH, 0xFFE0B354);
        g.fill(x + 1, thumbY + 1, x + SCROLLBAR_W - 1, thumbY + thumbH - 1, 0xFFB0822B);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) return true;

        if (button == 0 && mouseX >= listX && mouseX < listX + CARD_W && mouseY >= listY && mouseY < listY + LIST_H) {
            int rel = (int) (mouseY - listY + scrollOffset);
            if (rel % STRIDE < CARD_H) {
                int index = rel / STRIDE;
                List<ContractedMercenaryEntry> list = entries();
                if (index >= 0 && index < list.size()) {
                    selected = list.get(index).uuid();
                    updateButtonState();
                    this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scrollOffset -= scrollY * 16;
        clampScroll(entries().size());
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private int contentHeight(int count) {
        return Math.max(0, count * STRIDE - CARD_GAP);
    }

    private void clampScroll(int count) {
        scrollOffset = Mth.clamp(scrollOffset, 0, Math.max(0, contentHeight(count) - LIST_H));
    }

    private static long remainingMinutes(ContractedMercenaryEntry e, long now) {
        long ticks = Math.max(0, e.expiresAt() - now);
        return (ticks + 1199) / 1200;
    }

    private static int healthColor(float ratio) {
        if (ratio > 0.5f) return 0xFF4CC24C;
        if (ratio > 0.25f) return 0xFFE0C040;
        return 0xFFD04040;
    }

    private static String formatHp(float v) {
        return v == Math.floor(v) ? String.valueOf((int) v) : String.format(Locale.ROOT, "%.1f", v);
    }
}
