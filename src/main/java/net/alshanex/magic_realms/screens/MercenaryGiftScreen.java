package net.alshanex.magic_realms.screens;

import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.network.GiveMercenaryGiftPacket;
import net.alshanex.magic_realms.network.OpenMercenaryGiftPacket;
import net.alshanex.magic_realms.util.humans.mercenaries.personality_management.MercenaryRelationManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.UUID;
import net.minecraft.world.entity.Entity;

/**
 * Client screen allowing the player to pick a giftable item from their inventory
 * to give to a contracted mercenary.
 */
public class MercenaryGiftScreen extends Screen {
    private static final ResourceLocation BG_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "textures/gui/mercenary_gift_screen.png");
    private static final ResourceLocation BUTTON_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "textures/gui/mercenary_gift_button.png");

    private static final int PANEL_WIDTH = 232;
    private static final int PANEL_HEIGHT = 156;
    private static final int COLS = 9;
    private static final int SLOT_SIZE = 18;

    private final UUID mercenaryId;
    private final int mercenaryEntityId;
    private final String mercenaryName;

    private int panelX;
    private int panelY;
    private int gridX;
    private int gridY;

    public MercenaryGiftScreen(OpenMercenaryGiftPacket packet) {
        super(Component.translatable("screen.magic_realms.mercenary_gift.title", packet.mercenaryName()));
        this.mercenaryId = packet.mercenaryId();
        this.mercenaryEntityId = packet.entityId();
        this.mercenaryName = packet.mercenaryName();
    }

    @Override
    protected void init() {
        super.init();
        this.panelX = (this.width - PANEL_WIDTH) / 2;
        this.panelY = (this.height - PANEL_HEIGHT) / 2;
        this.gridX = this.panelX + (PANEL_WIDTH - COLS * SLOT_SIZE) / 2;
        this.gridY = this.panelY + 38;

        this.addRenderableWidget(new TexturedButton(
                this.panelX + 76, this.panelY + 130, 80, 18,
                CommonComponents.GUI_CANCEL, btn -> this.onClose(), BUTTON_TEXTURE));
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

        drawCenteredScaled(guiGraphics, this.title, panelX + PANEL_WIDTH / 2, panelY + 10, PANEL_WIDTH - 24, 0xFFF2D8A7);
        drawCenteredScaled(guiGraphics,
                Component.translatable("screen.magic_realms.mercenary_gift.hint"),
                panelX + PANEL_WIDTH / 2, panelY + 23, PANEL_WIDTH - 24, 0xFFD6C4A0);

        if (this.minecraft == null || this.minecraft.player == null) return;
        Inventory inv = this.minecraft.player.getInventory();
        Entity merc = this.minecraft.level != null
                ? this.minecraft.level.getEntity(this.mercenaryEntityId) : null;

        ItemStack hoveredStack = ItemStack.EMPTY;
        for (int visualRow = 0; visualRow < 4; visualRow++) {
            for (int col = 0; col < COLS; col++) {
                int invSlot = getInventorySlot(visualRow, col);
                int sx = gridX + col * SLOT_SIZE + 1;
                int sy = gridY + visualRow * SLOT_SIZE + (visualRow == 3 ? 4 : 0) + 1;

                ItemStack stack = inv.getItem(invSlot);
                boolean giftable = !stack.isEmpty() && MercenaryRelationManager.isGiftCandidate(stack);
                boolean signatureGift = giftable && MercenaryRelationManager.isExclusiveSignatureGift(merc, stack);

                if (signatureGift) {
                    guiGraphics.fill(sx, sy, sx + 16, sy + 16, 0x65FFCC33);
                    guiGraphics.renderOutline(sx - 1, sy - 1, 18, 18, 0xFFFFD84D);
                } else if (giftable) {
                    guiGraphics.fill(sx, sy, sx + 16, sy + 16, 0x45FFE29A);
                    guiGraphics.renderOutline(sx - 1, sy - 1, 18, 18, 0xFFD9AE5F);
                }

                if (!stack.isEmpty()) {
                    guiGraphics.renderItem(stack, sx, sy);
                    guiGraphics.renderItemDecorations(this.font, stack, sx, sy);
                    if (!giftable) {
                        guiGraphics.fill(sx, sy, sx + 16, sy + 16, 0xA0101014);
                    } else if (isMouseOverSlot(mouseX, mouseY, sx, sy)) {
                        guiGraphics.fill(sx, sy, sx + 16, sy + 16, 0x55FFFFFF);
                        hoveredStack = stack;
                    }
                }
            }
        }

        if (!hoveredStack.isEmpty()) {
            guiGraphics.renderTooltip(this.font, hoveredStack, mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && this.minecraft != null && this.minecraft.player != null) {
            Inventory inv = this.minecraft.player.getInventory();
            for (int visualRow = 0; visualRow < 4; visualRow++) {
                for (int col = 0; col < COLS; col++) {
                    int sx = gridX + col * SLOT_SIZE + 1;
                    int sy = gridY + visualRow * SLOT_SIZE + (visualRow == 3 ? 4 : 0) + 1;
                    if (isMouseOverSlot((int) mouseX, (int) mouseY, sx, sy)) {
                        int invSlot = getInventorySlot(visualRow, col);
                        ItemStack stack = inv.getItem(invSlot);
                        if (!stack.isEmpty() && MercenaryRelationManager.isGiftCandidate(stack)) {
                            PacketDistributor.sendToServer(new GiveMercenaryGiftPacket(this.mercenaryId, invSlot));
                            this.onClose();
                            return true;
                        }
                    }
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private static int getInventorySlot(int visualRow, int col) {
        // Rows 0..2 -> main inventory (slots 9..35); Row 3 -> hotbar (slots 0..8)
        return visualRow < 3 ? (visualRow + 1) * COLS + col : col;
    }

    private static boolean isMouseOverSlot(int mouseX, int mouseY, int sx, int sy) {
        return mouseX >= sx && mouseX < sx + 16 && mouseY >= sy && mouseY < sy + 16;
    }

    private void drawCenteredScaled(GuiGraphics guiGraphics, Component text, int cx, int y, int maxWidth, int color) {
        int w = this.font.width(text);
        if (w <= maxWidth) {
            guiGraphics.drawCenteredString(this.font, text, cx, y, color);
            return;
        }
        float scale = (float) maxWidth / w;
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(cx, y + (this.font.lineHeight * (1.0f - scale)) * 0.5f, 0);
        guiGraphics.pose().scale(scale, scale, 1.0f);
        guiGraphics.drawString(this.font, text, -w / 2, 0, color, true);
        guiGraphics.pose().popPose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
