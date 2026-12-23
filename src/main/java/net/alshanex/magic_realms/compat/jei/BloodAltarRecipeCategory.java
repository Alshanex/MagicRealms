package net.alshanex.magic_realms.compat.jei;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.recipe.BloodAltarRecipe;
import net.alshanex.magic_realms.registry.MRItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * JEI recipe category for Blood Altar ritual conversions.
 */
public class BloodAltarRecipeCategory implements IRecipeCategory<BloodAltarRecipe> {
    public static final RecipeType<BloodAltarRecipe> TYPE =
            RecipeType.create(MagicRealms.MODID, "blood_altar", BloodAltarRecipe.class);

    private static final int WIDTH = 118;
    private static final int HEIGHT = 38;

    private final IDrawable background;
    private final IDrawable icon;
    private final IDrawable slotDrawable;
    private final IDrawable recipeArrow;

    public BloodAltarRecipeCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createBlankDrawable(WIDTH, HEIGHT);
        this.icon = guiHelper.createDrawableItemStack(new ItemStack(MRItems.BLOOD_ALTAR.get()));
        this.slotDrawable = guiHelper.getSlotDrawable();
        this.recipeArrow = guiHelper.getRecipeArrow();
    }

    @Override
    public RecipeType<BloodAltarRecipe> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.magic_realms.blood_altar");
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return HEIGHT;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, BloodAltarRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 18, 11)
                .addIngredients(recipe.ingredient())
                .setBackground(slotDrawable, -1, -1);

        builder.addSlot(RecipeIngredientRole.OUTPUT, 84, 11)
                .addItemStack(recipe.result())
                .setBackground(slotDrawable, -1, -1);
    }

    @Override
    public void draw(BloodAltarRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics guiGraphics, double mouseX, double mouseY) {
        background.draw(guiGraphics);
        recipeArrow.draw(guiGraphics, 48, 11);
    }
}
