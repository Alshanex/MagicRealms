package net.alshanex.magic_realms.screens;

import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.network.ClaimRaidSpoilPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * Client screen based on {@link MercenaryGiftScreen} allowing victorious Eradicators
 * to pick the villager trade loot they want from a completed raid.
 */
public class RaidSpoilsScreen extends Screen {
    private static final ResourceLocation BG_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "textures/gui/raid_spoils_screen.png");
    private static final ResourceLocation BUTTON_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "textures/gui/raid_spoils_button.png");

    private static final int PANEL_WIDTH = 232;
    private static final int PANEL_HEIGHT = 156;
    private static final int COLS = 9;
    private static final int MAX_SLOTS = 36;
    private static final int SLOT_SIZE = 18;

    private List<ItemStack> items;
    private int panelX;
    private int panelY;
    private int gridX;
    private int gridY;

    public RaidSpoilsScreen(List<ItemStack> items) {
        super(Component.translatable("screen.magic_realms.raid_spoils.title"));
        this.items = new ArrayList<>(items);
    }

    public void updateItems(List<ItemStack> updated) {
        this.items = new ArrayList<>(updated);
        if (this.items.isEmpty()) {
            super.onClose();
        }
    }

    @Override
    protected void init() {
        super.init();
        this.panelX = (this.width - PANEL_WIDTH) / 2;
        this.panelY = (this.height - PANEL_HEIGHT) / 2;
        this.gridX = this.panelX + (PANEL_WIDTH - COLS * SLOT_SIZE) / 2;
        this.gridY = this.panelY + 38;

        this.addRenderableWidget(new TexturedButton(
                this.panelX + 28, this.panelY + 130, 80, 18,
                Component.translatable("screen.magic_realms.raid_spoils.take_all"),
                btn -> PacketDistributor.sendToServer(new ClaimRaidSpoilPacket(ClaimRaidSpoilPacket.ACTION_TAKE_ALL)),
                BUTTON_TEXTURE));

        this.addRenderableWidget(new TexturedButton(
                this.panelX + 124, this.panelY + 130, 80, 18,
                CommonComponents.GUI_DONE,
                btn -> this.onClose(),
                BUTTON_TEXTURE));
    }

    @Override
    public void onClose() {
        PacketDistributor.sendToServer(new ClaimRaidSpoilPacket(ClaimRaidSpoilPacket.ACTION_CLOSE));
        super.onClose();
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        guiGraphics.fill(0, 0, this.width, this.height, 0x90000000);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics, mouseX, mouseY, partialTick);

        guiGraphics.blit(BG_TEXTURE, panelX, panelY, 0, 0, PANEL_WIDTH, PANEL_HEIGHT, PANEL_WIDTH, PANEL_HEIGHT);

        super.render(guiGraphics, mouseX, mouseY, partialTick);

        drawCenteredScaled(guiGraphics, this.title, panelX + PANEL_WIDTH / 2, panelY + 7, PANEL_WIDTH - 24, 0xFFFFB8B8);
        drawCenteredScaled(guiGraphics,
                Component.translatable("screen.magic_realms.raid_spoils.hint"),
                panelX + PANEL_WIDTH / 2, panelY + 18, PANEL_WIDTH - 24, 0xFFD6C4A0);

        ItemStack hoveredStack = ItemStack.EMPTY;
        int count = Math.min(MAX_SLOTS, items.size());
        for (int idx = 0; idx < count; idx++) {
            int row = idx / COLS;
            int col = idx % COLS;
            int sx = gridX + col * SLOT_SIZE + 1;
            int sy = gridY + row * SLOT_SIZE + (row == 3 ? 4 : 0) + 1;

            ItemStack stack = items.get(idx);
            if (!stack.isEmpty()) {
                guiGraphics.fill(sx, sy, sx + 16, sy + 16, 0x35B02030);
                guiGraphics.renderOutline(sx - 1, sy - 1, 18, 18, 0xFFD96060);
                guiGraphics.renderItem(stack, sx, sy);
                guiGraphics.renderItemDecorations(this.font, stack, sx, sy);
                if (isMouseOverSlot(mouseX, mouseY, sx, sy)) {
                    guiGraphics.fill(sx, sy, sx + 16, sy + 16, 0x55FFFFFF);
                    hoveredStack = stack;
                }
            }
        }

        if (!hoveredStack.isEmpty()) {
            guiGraphics.renderTooltip(this.font, hoveredStack, mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (button != 0) return false;

        int count = Math.min(MAX_SLOTS, items.size());
        for (int idx = 0; idx < count; idx++) {
            int row = idx / COLS;
            int col = idx % COLS;
            int sx = gridX + col * SLOT_SIZE + 1;
            int sy = gridY + row * SLOT_SIZE + (row == 3 ? 4 : 0) + 1;

            ItemStack stack = items.get(idx);
            if (!stack.isEmpty() && isMouseOverSlot(mouseX, mouseY, sx, sy)) {
                PacketDistributor.sendToServer(new ClaimRaidSpoilPacket(idx));
                return true;
            }
        }
        return false;
    }

    private void drawCenteredScaled(GuiGraphics g, Component text, int centerX, int y, int maxWidth, int color) {
        int textWidth = this.font.width(text);
        if (textWidth <= maxWidth) {
            g.drawCenteredString(this.font, text, centerX, y, color);
        } else {
            float scale = (float) maxWidth / textWidth;
            g.pose().pushPose();
            g.pose().translate(centerX, y, 0);
            g.pose().scale(scale, scale, 1.0f);
            g.drawString(this.font, text, -textWidth / 2, 0, color, true);
            g.pose().popPose();
        }
    }

    private static boolean isMouseOverSlot(double mouseX, double mouseY, int sx, int sy) {
        return mouseX >= sx - 1 && mouseX < sx + 17 && mouseY >= sy - 1 && mouseY < sy + 17;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
