package net.alshanex.magic_realms.screens;

import net.alshanex.magic_realms.data.ContractedMercenaryEntry;
import net.alshanex.magic_realms.network.EnterMarcusSanctuaryPacket;
import net.alshanex.magic_realms.util.humans.mercenaries.chat.MercenaryFaceDrawer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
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
    private static final int MAX_SELECTED = 3;
    private static final int PANEL_W = 300;
    private static final int PANEL_H = 244;
    private static final int ROW_H = 28;
    private static final int FACE_SIZE = 20;
    private static final int VISIBLE_ROWS = 5;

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
        int btnY = top + PANEL_H - 28;

        this.addRenderableWidget(Button.builder(
                Component.translatable("screen.magic_realms.book.enter_sanctuary"),
                btn -> {
                    PacketDistributor.sendToServer(new EnterMarcusSanctuaryPacket(new ArrayList<>(selected)));
                    this.onClose();
                })
                .bounds(left + PANEL_W - 128, btnY, 114, 20)
                .build());

        this.addRenderableWidget(Button.builder(
                Component.translatable("gui.back"),
                btn -> Minecraft.getInstance().setScreen(this.parent))
                .bounds(left + 14, btnY, 80, 20)
                .build());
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

        graphics.fill(left, top, left + PANEL_W, top + PANEL_H, 0xEE18202C);
        drawBorder(graphics, left, top, PANEL_W, PANEL_H, 0xFF5D8AA8);

        Component header = Component.translatable("screen.magic_realms.sanctuary_select.header", selected.size(), MAX_SELECTED);
        graphics.drawCenteredString(this.font, header, left + PANEL_W / 2, top + 10, 0xFFFFFF);

        Component subtitle = Component.translatable("screen.magic_realms.sanctuary_select.subtitle");
        var subLines = this.font.split(subtitle, PANEL_W - 28);
        int subY = top + 23;
        for (var line : subLines) {
            graphics.drawCenteredString(this.font, line, left + PANEL_W / 2, subY, 0xB8C7D9);
            subY += 10;
        }

        int listLeft = left + 14;
        int listTop = top + 48;
        int listW = PANEL_W - 28;

        int maxScroll = Math.max(0, entries.size() - VISIBLE_ROWS);
        scrollOffset = Math.max(0, Math.min(scrollOffset, maxScroll));

        for (int i = 0; i < VISIBLE_ROWS; i++) {
            int idx = scrollOffset + i;
            if (idx >= entries.size()) break;
            ContractedMercenaryEntry entry = entries.get(idx);
            int ry = listTop + i * (ROW_H + 3);
            boolean isSelected = selected.contains(entry.uuid());
            boolean hovered = mouseX >= listLeft && mouseX <= listLeft + listW && mouseY >= ry && mouseY <= ry + ROW_H;

            int bg = isSelected ? 0xCC244663 : (hovered ? 0xCC253040 : 0xCC1E2633);
            int border = isSelected ? 0xFF7FD1FF : 0xFF3E4C5E;
            graphics.fill(listLeft, ry, listLeft + listW, ry + ROW_H, bg);
            drawBorder(graphics, listLeft, ry, listW, ROW_H, border);

            int faceX = listLeft + 6;
            int faceY = ry + (ROW_H - FACE_SIZE) / 2;
            graphics.fill(faceX - 1, faceY - 1, faceX + FACE_SIZE + 1, faceY + FACE_SIZE + 1, 0xFF000000);
            MercenaryFaceDrawer.draw(graphics, entry.face(), faceX, faceY, FACE_SIZE);

            int tx = faceX + FACE_SIZE + 8;
            String mark = isSelected ? "[x] " : "[ ] ";
            String name = entry.name().isEmpty() ? "Mercenary" : entry.name();
            graphics.drawString(this.font, mark + name, tx, ry + 5, isSelected ? 0xFFE680 : 0xFFFFFF, false);

            String info = entry.combatClass().getString() + " - HP " + (int) entry.health() + "/" + (int) entry.maxHealth();
            graphics.drawString(this.font, info, tx, ry + 16, 0x9FB3C8, false);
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
            int listLeft = left + 14;
            int listTop = top + 48;
            int listW = PANEL_W - 28;

            for (int i = 0; i < VISIBLE_ROWS; i++) {
                int idx = scrollOffset + i;
                if (idx >= entries.size()) break;
                int ry = listTop + i * (ROW_H + 3);
                if (mouseX >= listLeft && mouseX <= listLeft + listW && mouseY >= ry && mouseY <= ry + ROW_H) {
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

    private static void drawBorder(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
