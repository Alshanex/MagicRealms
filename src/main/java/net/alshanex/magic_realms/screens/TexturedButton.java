package net.alshanex.magic_realms.screens;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * Simple 3-state textured button backed by a vertical sprite sheet
 * (top = normal, middle = hovered/focused, bottom = disabled).
 */
@OnlyIn(Dist.CLIENT)
public class TexturedButton extends Button {
    private final ResourceLocation spriteSheet;
    private boolean highlighted;

    public TexturedButton(int x, int y, int width, int height, Component message, OnPress onPress, ResourceLocation spriteSheet) {
        super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
        this.spriteSheet = spriteSheet;
    }

    public void setHighlighted(boolean highlighted) {
        this.highlighted = highlighted;
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int vOffset = !this.active || this.highlighted ? this.height * 2 : (this.isHoveredOrFocused() ? this.height : 0);
        graphics.blit(this.spriteSheet, this.getX(), this.getY(), 0, vOffset, this.width, this.height, this.width, this.height * 3);
        int textColor = this.active ? 0xFFFFFF : 0x909090;
        graphics.drawCenteredString(Minecraft.getInstance().font, this.getMessage(),
                this.getX() + this.width / 2, this.getY() + (this.height - 8) / 2, textColor);
    }
}
