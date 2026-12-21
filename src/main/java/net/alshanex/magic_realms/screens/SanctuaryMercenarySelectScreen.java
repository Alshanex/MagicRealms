package net.alshanex.magic_realms.screens;

import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.data.ContractedMercenaryEntry;
import net.alshanex.magic_realms.network.EnterMarcusSanctuaryPacket;
import net.alshanex.magic_realms.util.humans.mercenaries.chat.MercenaryFaceDrawer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Intermediate screen shown before entering Marcus's Sanctuary when the player
 * has contracted mercenaries, allowing up to 3 to accompany them.
 */
public class SanctuaryMercenarySelectScreen extends Screen {
    private static final ResourceLocation BG_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "textures/gui/sanctuary_select_screen.png");
    private static final ResourceLocation ENTRY_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "textures/gui/sanctuary_select_entry.png");
    private static final ResourceLocation BACK_BTN_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "textures/gui/sanctuary_back_button.png");
    private static final ResourceLocation ENTER_BTN_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "textures/gui/sanctuary_enter_button.png");

    private static final int MAX_SELECTED = 3;
    private static final int PANEL_W = 300;
    private static final int PANEL_H = 244;
    private static final int ENTRY_W = 260;
    private static final int ROW_H = 30;
    private static final int ROW_STRIDE = 31;
    private static final int FACE_SIZE = 20;
    private static final int VISIBLE_ROWS = 5;

    private static final int LIST_OFFSET_X = 18;
    private static final int LIST_OFFSET_Y = 51;
    private static final int SCROLLBAR_OFFSET_X = 279;
    private static final int SCROLLBAR_OFFSET_Y = 28;
    private static final int SCROLLBAR_W = 5;
    private static final int SCROLLBAR_H = 178;

    private final Screen parent;
    private final List<ContractedMercenaryEntry> entries;
    private final Set<UUID> selected = new LinkedHashSet<>();
    private int scrollOffset = 0;

    public SanctuaryMercenarySelectScreen(Screen parent, List<ContractedMercenaryEntry> entries) {
        super(Component.translatable("screen.magic_realms.sanctuary_select.title"));
        this.parent = parent;
        this.entries = entries;
    }

    @Override
    protected void init() {
        int left = (this.width - PANEL_W) / 2;
        int top = (this.height - PANEL_H) / 2;
        int btnY = top + 214;

        this.addRenderableWidget(new TexturedButton(
                left + 168, btnY, 114, 20,
                Component.translatable("screen.magic_realms.book.enter_sanctuary"),
                btn -> {
                    PacketDistributor.sendToServer(new EnterMarcusSanctuaryPacket(new ArrayList<>(selected)));
                    this.onClose();
                },
                ENTER_BTN_TEXTURE));

        this.addRenderableWidget(new TexturedButton(
                left + 18, btnY, 78, 20,
                Component.translatable("gui.back"),
                btn -> Minecraft.getInstance().setScreen(this.parent),
                BACK_BTN_TEXTURE));
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderTransparentBackground(graphics);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);

        int left = (this.width - PANEL_W) / 2;
        int top = (this.height - PANEL_H) / 2;

        graphics.blit(BG_TEXTURE, left, top, 0, 0, PANEL_W, PANEL_H, PANEL_W, PANEL_H);

        Component header = Component.translatable("screen.magic_realms.sanctuary_select.header", selected.size(), MAX_SELECTED);
        graphics.drawCenteredString(this.font, header, left + PANEL_W / 2, top + 8, 0xFFE6F7FF);

        Component subtitle = Component.translatable("screen.magic_realms.sanctuary_select.subtitle");
        var subLines = this.font.split(subtitle, ENTRY_W);
        int subY = top + 29;
        for (int i = 0; i < Math.min(2, subLines.size()); i++) {
            graphics.drawCenteredString(this.font, subLines.get(i), left + 148, subY, 0xFFB8C7D9);
            subY += 9;
        }

        int listLeft = left + LIST_OFFSET_X;
        int listTop = top + LIST_OFFSET_Y;

        int maxScroll = Math.max(0, entries.size() - VISIBLE_ROWS);
        scrollOffset = Math.max(0, Math.min(scrollOffset, maxScroll));

        for (int i = 0; i < VISIBLE_ROWS; i++) {
            int idx = scrollOffset + i;
            if (idx >= entries.size()) break;
            ContractedMercenaryEntry entry = entries.get(idx);
            int ry = listTop + i * ROW_STRIDE;
            boolean isSelected = selected.contains(entry.uuid());
            boolean hovered = mouseX >= listLeft && mouseX <= listLeft + ENTRY_W && mouseY >= ry && mouseY <= ry + ROW_H;

            graphics.blit(ENTRY_TEXTURE, listLeft, ry, 0, 0, ENTRY_W, ROW_H, ENTRY_W, ROW_H);
            if (isSelected) {
                graphics.fill(listLeft + 1, ry + 1, listLeft + ENTRY_W - 1, ry + ROW_H - 1, 0x2A5CC8FF);
                graphics.renderOutline(listLeft, ry, ENTRY_W, ROW_H, 0xFF7FD1FF);
            } else if (hovered) {
                graphics.fill(listLeft + 1, ry + 1, listLeft + ENTRY_W - 1, ry + ROW_H - 1, 0x1AFFFFFF);
            }

            int faceX = listLeft + 5;
            int faceY = ry + (ROW_H - FACE_SIZE) / 2;
            MercenaryFaceDrawer.draw(graphics, entry.face(), faceX, faceY, FACE_SIZE);

            if (isSelected) {
                int cbX = listLeft + 240;
                int cbY = ry + 10;
                graphics.fill(cbX, cbY, cbX + 10, cbY + 10, 0xFF5CB8EB);
                graphics.fill(cbX + 2, cbY + 2, cbX + 8, cbY + 8, 0xFFE8FAFF);
            }

            int tx = listLeft + 32;
            String name = entry.name().isEmpty() ? "Mercenary" : entry.name();
            graphics.drawString(this.font, name, tx, ry + 5, isSelected ? 0xFFFFE680 : 0xFFFFFFFF, false);

            String info = entry.combatClass().getString() + " - HP " + (int) entry.health() + "/" + (int) entry.maxHealth();
            graphics.drawString(this.font, info, tx, ry + 16, 0xFF9FB3C8, false);
        }

        if (maxScroll > 0) {
            int sbX = left + SCROLLBAR_OFFSET_X;
            int sbY = top + SCROLLBAR_OFFSET_Y;
            int thumbH = Math.max(14, SCROLLBAR_H * VISIBLE_ROWS / entries.size());
            int thumbY = sbY + (int) ((SCROLLBAR_H - thumbH) * ((float) scrollOffset / maxScroll));
            graphics.fill(sbX, thumbY, sbX + SCROLLBAR_W, thumbY + thumbH, 0xFF5CB8EB);
            graphics.fill(sbX, thumbY, sbX + SCROLLBAR_W - 1, thumbY + 1, 0xFFA2DDFC);
        }

        for (var child : this.renderables) {
            child.render(graphics, mouseX, mouseY, partialTick);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int left = (this.width - PANEL_W) / 2;
            int top = (this.height - PANEL_H) / 2;
            int listLeft = left + LIST_OFFSET_X;
            int listTop = top + LIST_OFFSET_Y;

            for (int i = 0; i < VISIBLE_ROWS; i++) {
                int idx = scrollOffset + i;
                if (idx >= entries.size()) break;
                int ry = listTop + i * ROW_STRIDE;
                if (mouseX >= listLeft && mouseX <= listLeft + ENTRY_W && mouseY >= ry && mouseY <= ry + ROW_H) {
                    UUID uuid = entries.get(idx).uuid();
                    if (selected.contains(uuid)) {
                        selected.remove(uuid);
                    } else if (selected.size() < MAX_SELECTED) {
                        selected.add(uuid);
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int maxScroll = Math.max(0, entries.size() - VISIBLE_ROWS);
        if (maxScroll > 0) {
            scrollOffset = Math.max(0, Math.min(maxScroll, scrollOffset - (int) Math.signum(scrollY)));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
