package net.alshanex.magic_realms.screens;

import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.data.ChimeraBlueprint;
import net.alshanex.magic_realms.data.ChimeraMobDefinition;
import net.alshanex.magic_realms.data.ChimeraSlot;
import net.alshanex.magic_realms.entity.chimera.ChimeraEntity;
import net.alshanex.magic_realms.network.SaveBlueprintPayload;
import net.alshanex.magic_realms.registry.ChimeraPartRegistry;
import net.alshanex.magic_realms.registry.MREntityRegistry;
import net.alshanex.magic_realms.util.chimera.ChimeraAssembly;
import net.alshanex.magic_realms.util.chimera.EntityAttributeHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.*;
import net.alshanex.magic_realms.registry.MRDataAttachments;

/**
 * Frankenstein-themed Tupilaq/Chimera Assembly GUI Screen.
 * <p>
 * Layout:
 * - Left side: 6 body-part tabs (using vanilla item icons) + scrollable list of unlocked parts.
 * - Right side: Stone operating table with 3D entity preview under leather straps,
 *   6 slot buttons around the table, and custom name input box.
 * - Bottom: Assemble (Save) and Cancel buttons.
 */
public class ChimeraAssemblyScreen extends Screen {
    private static final ResourceLocation BG_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "textures/gui/chimera_assembly_screen.png");
    private static final ResourceLocation ENTRY_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "textures/gui/chimera_assembly_entry.png");
    private static final ResourceLocation SLOT_BTN_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "textures/gui/chimera_slot_button.png");
    private static final ResourceLocation ASSEMBLE_BTN_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "textures/gui/chimera_assemble_button.png");
    private static final ResourceLocation CANCEL_BTN_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "textures/gui/chimera_cancel_button.png");
    private static final ResourceLocation TABLE_STRAPS_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "textures/gui/chimera_table_straps.png");

    private static final int GUI_WIDTH = 440;
    private static final int GUI_HEIGHT = 280;

    private static final int LIST_X = 16;
    private static final int LIST_Y = 36;
    private static final int ENTRY_W = 202;
    private static final int ENTRY_H = 46;
    private static final int ENTRY_STRIDE = 48;
    private static final int LIST_HEIGHT = 202;
    private static final int SCROLLBAR_X = 221;
    private static final int SCROLLBAR_W = 5;

    // Right operating table & preview (clipped strictly inside the stone slab)
    private static final int TABLE_X = 300;
    private static final int TABLE_Y = 70;
    private static final int TABLE_W = 64;
    private static final int TABLE_H = 104;

    private static final int PREVIEW_X = TABLE_X + 4;
    private static final int PREVIEW_Y = TABLE_Y + 4;
    private static final int PREVIEW_WIDTH = TABLE_W - 8;
    private static final int PREVIEW_HEIGHT = TABLE_H - 8;

    private static final int SLOT_BTN_WIDTH = 48;
    private static final int SLOT_BTN_HEIGHT = 20;

    // State
    private final ItemStack catalystStack;
    private final int slotType;
    private final ChimeraAssembly assembly;
    private ChimeraSlot selectedSlot = ChimeraSlot.HEAD;
    private String customName = "";

    private List<ChimeraMobDefinition> availableMobs = new ArrayList<>();
    private double mobListScrollOffset = 0;

    private final Map<ResourceLocation, LivingEntity> entityCache = new HashMap<>();
    private ChimeraEntity previewChimera;
    private float previewRotation = 0f;

    private final Map<ChimeraSlot, TexturedButton> slotButtons = new EnumMap<>(ChimeraSlot.class);
    private EditBox nameField;
    private TexturedButton saveButton;

    private int guiLeft;
    private int guiTop;

    private boolean isDraggingPreview = false;
    private double lastDragX = 0;

    public ChimeraAssemblyScreen(ItemStack catalystStack, int slotType, @Nullable ChimeraBlueprint existing) {
        super(Component.translatable("screen.chimera.assembly"));
        this.catalystStack = catalystStack;
        this.slotType = slotType;

        if (existing != null && existing.assembly().isPresent()) {
            this.assembly = existing.assembly().get();
        } else {
            this.assembly = new ChimeraAssembly();
        }
    }

    @Override
    protected void init() {
        super.init();

        guiLeft = (this.width - GUI_WIDTH) / 2;
        guiTop = (this.height - GUI_HEIGHT) / 2;

        // 6 slot buttons around the centered operating table inside the right leather workspace
        addSlotButton(ChimeraSlot.HEAD,      guiLeft + 280, guiTop + 42,  SLOT_BTN_WIDTH, SLOT_BTN_HEIGHT);
        addSlotButton(ChimeraSlot.TORSO,     guiLeft + 336, guiTop + 42,  SLOT_BTN_WIDTH, SLOT_BTN_HEIGHT);
        addSlotButton(ChimeraSlot.RIGHT_ARM, guiLeft + 244, guiTop + 88,  SLOT_BTN_WIDTH, SLOT_BTN_HEIGHT);
        addSlotButton(ChimeraSlot.LEFT_ARM,  guiLeft + 372, guiTop + 88,  SLOT_BTN_WIDTH, SLOT_BTN_HEIGHT);
        addSlotButton(ChimeraSlot.RIGHT_LEG, guiLeft + 244, guiTop + 136, SLOT_BTN_WIDTH, SLOT_BTN_HEIGHT);
        addSlotButton(ChimeraSlot.LEFT_LEG,  guiLeft + 372, guiTop + 136, SLOT_BTN_WIDTH, SLOT_BTN_HEIGHT);

        // Custom Name Field inside bottom of leather mat
        nameField = new EditBox(this.font, guiLeft + 252, guiTop + 210, 160, 18,
                Component.translatable("screen.magic_realms.assembly.name_field"));
        nameField.setMaxLength(50);
        nameField.setValue(customName);
        nameField.setHint(Component.literal("Custom name...").withStyle(ChatFormatting.DARK_GRAY));
        nameField.setResponder(s -> customName = s);
        addRenderableWidget(nameField);

        // Bottom Assemble & Cancel buttons
        saveButton = new TexturedButton(
                guiLeft + 114, guiTop + 250, 100, 20,
                Component.translatable("screen.magic_realms.assembly.save"),
                b -> onSave(),
                ASSEMBLE_BTN_TEXTURE
        );
        addRenderableWidget(saveButton);

        addRenderableWidget(new TexturedButton(
                guiLeft + 226, guiTop + 250, 100, 20,
                CommonComponents.GUI_CANCEL,
                b -> onClose(),
                CANCEL_BTN_TEXTURE
        ));

        refreshAvailableMobs();
        updateSlotButtonStyles();
        rebuildPreviewChimera();
    }

    private void addSlotButton(ChimeraSlot slot, int x, int y, int w, int h) {
        TexturedButton btn = new TexturedButton(x, y, w, h, getSlotLabel(slot), b -> onSlotSelected(slot), SLOT_BTN_TEXTURE);
        btn.setTooltip(Tooltip.create(getSlotTooltip(slot)));
        slotButtons.put(slot, btn);
        addRenderableWidget(btn);
    }

    private void onSlotSelected(ChimeraSlot slot) {
        this.selectedSlot = slot;
        this.mobListScrollOffset = 0;
        refreshAvailableMobs();
        updateSlotButtonStyles();
    }

    private void updateSlotButtonStyles() {
        for (Map.Entry<ChimeraSlot, TexturedButton> entry : slotButtons.entrySet()) {
            ChimeraSlot slot = entry.getKey();
            TexturedButton btn = entry.getValue();
            btn.setMessage(getSlotLabel(slot));
            btn.setTooltip(Tooltip.create(getSlotTooltip(slot)));
            btn.setHighlighted(slot == selectedSlot);
        }
        saveButton.active = assembly.isComplete();
    }

    private Component getSlotLabel(ChimeraSlot slot) {
        Optional<ResourceLocation> assigned = assembly.getEntityForSlot(slot);
        ChatFormatting color;
        if (slot == selectedSlot) {
            color = ChatFormatting.YELLOW;
        } else if (assigned.isPresent()) {
            color = ChatFormatting.GREEN;
        } else {
            color = ChatFormatting.GRAY;
        }

        String shortName = switch (slot) {
            case HEAD -> "Head";
            case LEFT_ARM -> "L. Arm";
            case RIGHT_ARM -> "R. Arm";
            case TORSO -> "Torso";
            case LEFT_LEG -> "L. Leg";
            case RIGHT_LEG -> "R. Leg";
        };

        return Component.literal(shortName).withStyle(color);
    }

    private Component getSlotTooltip(ChimeraSlot slot) {
        Optional<ResourceLocation> assigned = assembly.getEntityForSlot(slot);
        if (assigned.isPresent()) {
            ResourceLocation entityId = assigned.get();
            String translationKey = "entity." + entityId.getNamespace() + "." + entityId.getPath();
            return Component.translatable(translationKey).withStyle(ChatFormatting.GREEN);
        }
        return Component.literal("Empty - Click to select").withStyle(ChatFormatting.GRAY);
    }

    private void refreshAvailableMobs() {
        ChimeraPartRegistry registry = ChimeraPartRegistry.getInstance();
        Minecraft mc = Minecraft.getInstance();
        if (registry == null || mc.player == null) {
            availableMobs = Collections.emptyList();
            return;
        }
        var unlocked = mc.player.getData(MRDataAttachments.UNLOCKED_CHIMERA_PARTS);
        availableMobs = registry.getEntitiesWithSlot(selectedSlot).stream()
                .filter(def -> unlocked.hasEntity(def.entity()))
                .toList();
    }

    private void onMobSelected(ResourceLocation entityId) {
        Optional<ResourceLocation> current = assembly.getEntityForSlot(selectedSlot);
        if (current.isPresent() && current.get().equals(entityId)) {
            assembly.clearSlot(selectedSlot);
        } else {
            assembly.setSlot(selectedSlot, entityId);
        }
        rebuildPreviewChimera();
        updateSlotButtonStyles();
    }

    private void rebuildPreviewChimera() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        if (previewChimera == null) {
            previewChimera = new ChimeraEntity(MREntityRegistry.CHIMERA_ENTITY.get(), mc.level);
        }
        previewChimera.setAssembly(assembly);
    }

    @Nullable
    private LivingEntity getOrCreateEntity(ResourceLocation entityId) {
        if (entityCache.containsKey(entityId)) {
            return entityCache.get(entityId);
        }

        Minecraft mc = Minecraft.getInstance();
        Level level = mc.level;
        if (level == null) return null;

        Optional<EntityType<? extends LivingEntity>> typeOpt = EntityAttributeHelper.resolveEntityType(entityId);
        if (typeOpt.isEmpty()) {
            entityCache.put(entityId, null);
            return null;
        }

        try {
            LivingEntity living = typeOpt.get().create(level);
            entityCache.put(entityId, living);
            return living;
        } catch (Exception e) {
            MagicRealms.LOGGER.warn("Could not create preview entity for {}: {}", entityId, e.getMessage());
        }

        entityCache.put(entityId, null);
        return null;
    }

    private void onSave() {
        if (!assembly.isComplete()) return;

        PacketDistributor.sendToServer(new SaveBlueprintPayload(slotType, assembly.toNbt(), customName));
        onClose();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int listX = guiLeft + LIST_X;
        int listY = guiTop + LIST_Y;
        if (mouseX >= listX && mouseX <= listX + ENTRY_W + 10
                && mouseY >= listY && mouseY <= listY + LIST_HEIGHT) {
            double maxScroll = getMaxScrollOffset();
            mobListScrollOffset = Math.max(0, Math.min(mobListScrollOffset - scrollY * 20, maxScroll));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            // Check entity list entries
            int listX = guiLeft + LIST_X;
            int listY = guiTop + LIST_Y;
            if (mouseX >= listX && mouseX <= listX + ENTRY_W
                    && mouseY >= listY && mouseY <= listY + LIST_HEIGHT) {
                double relativeY = mouseY - listY + mobListScrollOffset;
                if (relativeY % ENTRY_STRIDE < ENTRY_H) {
                    int index = (int) (relativeY / ENTRY_STRIDE);
                    if (index >= 0 && index < availableMobs.size()) {
                        onMobSelected(availableMobs.get(index).entity());
                        return true;
                    }
                }
            }

            // Check preview dragging
            int previewScreenX = guiLeft + PREVIEW_X;
            int previewScreenY = guiTop + PREVIEW_Y;
            if (mouseX >= previewScreenX && mouseX <= previewScreenX + PREVIEW_WIDTH
                    && mouseY >= previewScreenY && mouseY <= previewScreenY + PREVIEW_HEIGHT) {
                isDraggingPreview = true;
                lastDragX = mouseX;
                return true;
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (isDraggingPreview && button == 0) {
            previewRotation += (float) (mouseX - lastDragX) * 1.0f;
            lastDragX = mouseX;
            return true;
        }

        int scrollbarX = guiLeft + SCROLLBAR_X;
        int listY = guiTop + LIST_Y;
        if (button == 0 && mouseX >= scrollbarX && mouseX <= scrollbarX + SCROLLBAR_W
                && mouseY >= listY && mouseY <= listY + LIST_HEIGHT) {
            double maxScroll = getMaxScrollOffset();
            if (maxScroll > 0) {
                double ratio = (mouseY - listY) / LIST_HEIGHT;
                mobListScrollOffset = Math.max(0, Math.min(ratio * maxScroll, maxScroll));
            }
            return true;
        }

        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0) {
            isDraggingPreview = false;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (nameField != null && nameField.isFocused()) {
            if (keyCode == 256) {
                nameField.setFocused(false);
                return true;
            }
            return nameField.keyPressed(keyCode, scanCode, modifiers);
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderTransparentBackground(graphics);

        graphics.blit(BG_TEXTURE, guiLeft, guiTop, 0, 0, GUI_WIDTH, GUI_HEIGHT, GUI_WIDTH, GUI_HEIGHT);

        // Nameplate title
        graphics.drawString(this.font, this.title,
                guiLeft + 220 - this.font.width(this.title) / 2, guiTop + 11, 0xFF3B2818, false);

        // Left Entity List
        renderEntityList(graphics, mouseX, mouseY);

        // Right 3D Chimera Preview + Leather Straps Overlay
        int previewScreenX = guiLeft + PREVIEW_X;
        int previewScreenY = guiTop + PREVIEW_Y;
        renderChimeraPreview(graphics, previewScreenX, previewScreenY);

        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 200);
        graphics.blit(TABLE_STRAPS_TEXTURE, guiLeft + TABLE_X, guiTop + TABLE_Y, 0, 0, TABLE_W, TABLE_H, TABLE_W, TABLE_H);
        graphics.pose().popPose();

        // Slot completion indicator above name box
        int filled = 0;
        for (ChimeraSlot slot : ChimeraSlot.values()) {
            if (assembly.getEntityForSlot(slot).isPresent()) filled++;
        }
        graphics.drawCenteredString(this.font,
                Component.literal(filled + "/6").withStyle(filled == 6 ? ChatFormatting.GREEN : ChatFormatting.GRAY),
                guiLeft + 332, guiTop + 194, 0xFFFFFF);

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void renderChimeraPreview(GuiGraphics graphics, int x, int y) {
        if (previewChimera == null) return;

        boolean hasAnySlot = false;
        for (ChimeraSlot slot : ChimeraSlot.values()) {
            if (assembly.getEntityForSlot(slot).isPresent()) {
                hasAnySlot = true;
                break;
            }
        }
        if (!hasAnySlot) {
            return;
        }

        int scale = 26;
        graphics.enableScissor(x, y, x + PREVIEW_WIDTH, y + PREVIEW_HEIGHT);

        try {
            float rotation = previewRotation;
            float oldYBodyRot = previewChimera.yBodyRot;
            float oldYRot = previewChimera.getYRot();
            float oldXRot = previewChimera.getXRot();
            float oldYHeadRot = previewChimera.yHeadRot;
            float oldYHeadRotO = previewChimera.yHeadRotO;

            previewChimera.yBodyRot = rotation;
            previewChimera.setYRot(rotation);
            previewChimera.setXRot(0);
            previewChimera.yHeadRot = rotation;
            previewChimera.yHeadRotO = rotation;

            float fixedMouseX = x + PREVIEW_WIDTH / 2.0f;
            float fixedMouseY = y + PREVIEW_HEIGHT / 3.0f;
            InventoryScreen.renderEntityInInventoryFollowsMouse(
                    graphics, x, y, x + PREVIEW_WIDTH, y + PREVIEW_HEIGHT,
                    scale, 0.0625F, fixedMouseX, fixedMouseY, previewChimera);

            previewChimera.yBodyRot = oldYBodyRot;
            previewChimera.setYRot(oldYRot);
            previewChimera.setXRot(oldXRot);
            previewChimera.yHeadRot = oldYHeadRot;
            previewChimera.yHeadRotO = oldYHeadRotO;
        } catch (Exception ignored) {
        }

        graphics.disableScissor();
    }

    private void renderEntityList(GuiGraphics graphics, int mouseX, int mouseY) {
        int listX = guiLeft + LIST_X;
        int listY = guiTop + LIST_Y;

        if (availableMobs.isEmpty()) {
            graphics.drawWordWrap(this.font,
                    Component.translatable("screen.magic_realms.assembly.no_unlocked_parts").withStyle(ChatFormatting.GRAY),
                    listX + 6, listY + LIST_HEIGHT / 2 - 12, ENTRY_W - 12, 0xAAAAAA);
            return;
        }

        graphics.enableScissor(listX, listY, listX + ENTRY_W, listY + LIST_HEIGHT);

        for (int i = 0; i < availableMobs.size(); i++) {
            ChimeraMobDefinition def = availableMobs.get(i);
            ResourceLocation entityId = def.entity();
            int entryY = (int) (listY + i * ENTRY_STRIDE - mobListScrollOffset);

            if (entryY + ENTRY_H < listY || entryY > listY + LIST_HEIGHT) continue;

            boolean isAssigned = assembly.getEntityForSlot(selectedSlot)
                    .map(rl -> rl.equals(entityId))
                    .orElse(false);

            boolean isHovered = mouseX >= listX && mouseX <= listX + ENTRY_W
                    && mouseY >= Math.max(listY, entryY)
                    && mouseY <= Math.min(listY + LIST_HEIGHT, entryY + ENTRY_H);

            graphics.blit(ENTRY_TEXTURE, listX, entryY, 0, 0, ENTRY_W, ENTRY_H, ENTRY_W, ENTRY_H);

            if (isAssigned) {
                graphics.fill(listX + 1, entryY + 1, listX + ENTRY_W - 1, entryY + ENTRY_H - 1, 0x3030A030);
                graphics.renderOutline(listX, entryY, ENTRY_W, ENTRY_H, 0xFF55FF55);
            } else if (isHovered) {
                graphics.fill(listX + 1, entryY + 1, listX + ENTRY_W - 1, entryY + ENTRY_H - 1, 0x20FFFFFF);
            }

            LivingEntity entityInstance = getOrCreateEntity(entityId);
            if (entityInstance != null) {
                int entityScale = getEntityRenderScale(entityInstance);
                graphics.enableScissor(listX + 4, Math.max(listY, entryY + 4),
                        listX + 42, Math.min(listY + LIST_HEIGHT, entryY + ENTRY_H - 4));
                try {
                    InventoryScreen.renderEntityInInventoryFollowsMouse(
                            graphics, listX + 4, Math.max(listY, entryY + 4),
                            listX + 42, Math.min(listY + LIST_HEIGHT, entryY + ENTRY_H - 4),
                            entityScale, 0.0625F, (float) listX + 23, (float) entryY + 12, entityInstance);
                } catch (Exception e) {
                    graphics.drawCenteredString(this.font, "?", listX + 23, entryY + 18, 0x888888);
                }
                graphics.disableScissor();
            }

            String translationKey = "entity." + entityId.getNamespace() + "." + entityId.getPath();
            Component name = Component.translatable(translationKey);
            ChatFormatting nameColor = isAssigned ? ChatFormatting.GREEN : ChatFormatting.WHITE;
            graphics.drawString(this.font, name.copy().withStyle(nameColor),
                    listX + 48, entryY + 9, 0xFFFFFF, true);

            String attrInfo = getAttributeInfo(entityId);
            if (!attrInfo.isEmpty()) {
                graphics.drawString(this.font,
                        Component.literal(attrInfo).withStyle(ChatFormatting.GRAY),
                        listX + 48, entryY + 23, 0xAAAAAA, false);
            }
        }

        graphics.disableScissor();

        int totalContentHeight = availableMobs.size() * ENTRY_STRIDE;
        if (totalContentHeight > LIST_HEIGHT) {
            int scrollbarX = guiLeft + SCROLLBAR_X;
            double maxScroll = getMaxScrollOffset();
            double scrollRatio = maxScroll > 0 ? mobListScrollOffset / maxScroll : 0;
            int thumbHeight = Math.max(20, (int) ((double) LIST_HEIGHT * LIST_HEIGHT / totalContentHeight));
            int thumbY = listY + (int) (scrollRatio * (LIST_HEIGHT - thumbHeight));

            graphics.fill(scrollbarX, thumbY, scrollbarX + SCROLLBAR_W, thumbY + thumbHeight, 0xFFE0B354);
            graphics.fill(scrollbarX + 1, thumbY + 1, scrollbarX + SCROLLBAR_W - 1, thumbY + thumbHeight - 1, 0xFFB0822B);
        }
    }

    private String getAttributeInfo(ResourceLocation entityId) {
        if (selectedSlot.isMainArm()) {
            return "ATK: %.1f  ATKSPD: %.1f".formatted(
                    EntityAttributeHelper.getAttackDamage(entityId),
                    EntityAttributeHelper.getAttackSpeed(entityId));
        } else if (selectedSlot.isTorso()) {
            return "HP: %.0f  ARM: %.0f".formatted(
                    Math.min(EntityAttributeHelper.getMaxHealth(entityId), 100.0),
                    EntityAttributeHelper.getArmor(entityId));
        } else if (selectedSlot.isLeg()) {
            return "SPD: %.3f".formatted(EntityAttributeHelper.getMovementSpeed(entityId));
        }
        return "Cosmetic";
    }

    private int getEntityRenderScale(LivingEntity entity) {
        float height = entity.getBbHeight();
        if (height <= 0.5f) return 26;
        if (height <= 1.0f) return 20;
        if (height <= 2.0f) return 15;
        if (height <= 3.0f) return 11;
        return 8;
    }

    private double getMaxScrollOffset() {
        int totalContentHeight = Math.max(0, availableMobs.size() * ENTRY_STRIDE - 2);
        return Math.max(0, totalContentHeight - LIST_HEIGHT);
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void removed() {
        super.removed();
        entityCache.clear();
    }
}
