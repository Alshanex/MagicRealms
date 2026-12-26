package net.alshanex.magic_realms.screens;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import io.redspace.ironsspellbooks.api.spells.SchoolType;
import io.redspace.ironsspellbooks.registries.ItemRegistry;
import io.redspace.ironsspellbooks.util.TooltipsUtils;
import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.data.GodsReputationData;
import net.alshanex.magic_realms.data.MercenaryRelationData;
import net.alshanex.magic_realms.entity.humans.AbstractMercenaryEntity;
import net.alshanex.magic_realms.entity.humans.RandomHumanEntity;
import net.alshanex.magic_realms.network.SwitchTabPacket;
import net.alshanex.magic_realms.network.ToggleMercenarySpellPacket;
import net.alshanex.magic_realms.network.TogglePatrolModePacket;
import net.alshanex.magic_realms.util.humans.combat.CombatClasses;
import net.alshanex.magic_realms.util.humans.mercenaries.EntityClass;
import net.alshanex.magic_realms.util.humans.mercenaries.EntitySnapshot;
import net.alshanex.magic_realms.util.humans.mercenaries.skins_management.TextureComponents;
import net.alshanex.magic_realms.util.humans.mercenaries.personality_management.Archetype;
import net.alshanex.magic_realms.util.humans.mercenaries.personality_management.ArchetypeCatalogHolder;
import net.alshanex.magic_realms.util.humans.mercenaries.personality_management.Hobby;
import net.alshanex.magic_realms.util.humans.mercenaries.personality_management.HobbyCatalogHolder;
import net.alshanex.magic_realms.util.humans.titles.TitleSelectorWidget;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.util.*;

@OnlyIn(Dist.CLIENT)
public class ContractHumanInfoScreen extends AbstractContainerScreen<ContractHumanInfoMenu> {
    private static final ResourceLocation IRON_SPELLS_TEXTURE = ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "textures/gui/human_info_iron_spells.png");

    // Color constants for improved readability
    private static final int HEADER_COLOR = 0xFFD700;      // Gold for headers
    private static final int LABEL_COLOR = 0xE0E0E0;       // Light gray for labels
    private static final int VALUE_COLOR = 0xFFFFFF;       // White for values
    private static final int POSITIVE_COLOR = 0x00FF88;    // Green for positive values
    private static final int NEGATIVE_COLOR = 0xFF6B6B;    // Red for negative values
    private static final int NEUTRAL_COLOR = 0x87CEEB;     // Sky blue for neutral values
    private static final int BACKGROUND_TINT = 0x22000000; // Semi-transparent background
    private static final int SECTION_BG = 0x33000000;      // Section background
    private static final int SEPARATOR_COLOR = 0x66FFFFFF; // Line separator color
    private static final int ALTERNATE_ROW = 0x11FFFFFF;   // Alternating row background

    private final EntitySnapshot snapshot;
    private final AbstractMercenaryEntity entity;
    private ContractHumanInfoMenu.Tab currentTab = ContractHumanInfoMenu.Tab.IRON_SPELLS;

    private int scrollOffset = 0;
    private int maxScroll = 0;
    private boolean isScrolling = false;
    private int lastMouseY = 0;
    private int attributeRowCounter = 0;

    // UI coordinates
    private static final int ENTITY_RENDER_X = 13;
    private static final int ENTITY_RENDER_Y = 30;
    private static final int ENTITY_RENDER_WIDTH = 56;
    private static final int ENTITY_RENDER_HEIGHT = 83;

    private static final int TAB_1_X = 120;
    private static final int TAB_1_Y = 3;
    private static final int TAB_3_X = 204;
    private static final int TAB_3_Y = 3;
    private static final int TAB_WIDTH = 42;
    private static final int TAB_HEIGHT = 10;

    private static final int ATTRIBUTES_X = 132;
    private static final int ATTRIBUTES_Y = 25;
    private static final int ATTRIBUTES_WIDTH = 112;
    private static final int ATTRIBUTES_HEIGHT = 124;
    private static final int TEXT_HEIGHT = 9;
    private static final int LINE_SPACING = 3;
    private static final int LINE_HEIGHT = TEXT_HEIGHT + LINE_SPACING;

    private static final int LABEL_WIDTH = 80;
    private static final int VALUE_X_OFFSET = 76;

    private static final int SYMBOL_X = 98;
    private static final int SYMBOL_Y = 20;

    private float mouseX = 0.0f;
    private float mouseY = 0.0f;
    private float targetHeadYaw = 0.0f;
    private float targetHeadPitch = 0.0f;
    private float currentHeadYaw = 0.0f;
    private float currentHeadPitch = 0.0f;

    private static final int EXP_BAR_X = 12;
    private static final int EXP_BAR_Y = 114;
    private static final int EXP_BAR_WIDTH = 96;
    private static final int EXP_BAR_HEIGHT = 3;

    private static final int ATTRIBUTES_START_X = 13;
    private static final int ATTRIBUTES_START_Y = 135;
    private static final int ATTRIBUTES_END_X = ATTRIBUTES_START_X + 85;

    private record SpellRowBounds(int x, int y, int width, int height, String spellName, AbstractSpell spell, Component fullName, boolean disabled) {}
    private final List<SpellRowBounds> spellRowBounds = new ArrayList<>();

    private static final int ICON_SIZE = 9;
    private static final int ICON_SPACING = 2;

    private static final Map<String, AbstractMercenaryEntity> virtualEntityCache = new LinkedHashMap<>(8, 0.75f, true);

    private Button patrolToggleButton;

    public ContractHumanInfoScreen(ContractHumanInfoMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.snapshot = menu.getSnapshot();
        this.entity = menu.getEntity();

        this.imageWidth = 256;
        this.imageHeight = 250;
    }

    @Override
    protected void init() {
        super.init();
        this.inventoryLabelY = 10000;
        this.titleLabelY = 10000;
        this.scrollOffset = 0;
        calculateMaxScroll();

        // Patrol/follow toggle button. Same coords in both screens so it stays in place when switching tabs.
        int buttonX = leftPos + 12;
        int buttonY = topPos;
        int buttonW = 100;
        int buttonH = 14;

        this.patrolToggleButton = Button.builder(
                getPatrolButtonLabel(),
                b -> onPatrolButtonClicked()
        ).bounds(buttonX, buttonY, buttonW, buttonH).build();
        this.addRenderableWidget(this.patrolToggleButton);

        TitleSelectorWidget titleSelector = TitleSelectorWidget.create(
                leftPos + 12, topPos + 117, 96, 12,
                this.menu.getSnapshot(), this.menu.getEntity());
        if (titleSelector != null) {
            this.addRenderableWidget(titleSelector);
        }
    }

    private Component getPatrolButtonLabel() {
        boolean patrolling = this.menu.isPatrolMode();
        String key = patrolling
                ? "ui.magic_realms.button.switch_to_follow"
                : "ui.magic_realms.button.switch_to_patrol";
        return Component.translatable(key);
    }

    private void onPatrolButtonClicked() {
        if (minecraft == null || minecraft.level == null) return;
        UUID entityUUID = this.menu.getSnapshot() != null ? this.menu.getSnapshot().entityUUID : null;
        if (entityUUID == null) return;

        boolean newState = !this.menu.isPatrolMode();
        this.menu.setPatrolModeLocal(newState);
        PacketDistributor.sendToServer(new TogglePatrolModePacket(entityUUID));

        if (this.patrolToggleButton != null) {
            this.patrolToggleButton.setMessage(getPatrolButtonLabel());
        }
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

        ResourceLocation texture = getCurrentTexture();
        RenderSystem.setShaderTexture(0, texture);

        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;

        guiGraphics.blit(texture, x, y, 0, 0, imageWidth, imageHeight);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics, mouseX, mouseY, partialTick);
        super.render(guiGraphics, mouseX, mouseY, partialTick);

        // Render entity and other elements first
        renderEntity3D(guiGraphics);
        renderStats(guiGraphics);
        renderClassSymbol(guiGraphics);

        // Calculate actual screen coordinates for scissor
        int scissorLeft = leftPos + ATTRIBUTES_X;
        int scissorTop = topPos + ATTRIBUTES_Y;
        int scissorRight = scissorLeft + ATTRIBUTES_WIDTH;
        int scissorBottom = scissorTop + ATTRIBUTES_HEIGHT;

        // Enable scissor with correct coordinates
        guiGraphics.enableScissor(scissorLeft, scissorTop, scissorRight, scissorBottom);

        // Reset row counter for each render
        attributeRowCounter = 0;

        // Render scrollable content
        renderIronSpellsAttributesScrollable(guiGraphics, mouseX, mouseY);

        guiGraphics.disableScissor();

        // Render scroll indicator if needed
        if (maxScroll > 0) {
            renderScrollIndicator(guiGraphics);
        }

        this.renderTooltip(guiGraphics, mouseX, mouseY);
        renderClassSymbolTooltip(guiGraphics, mouseX, mouseY);
        renderSpellTooltip(guiGraphics, mouseX, mouseY);
    }

    private boolean isInsideAttributesViewport(double mx, double my) {
        int left = leftPos + ATTRIBUTES_X;
        int top = topPos + ATTRIBUTES_Y;
        return mx >= left && mx < left + ATTRIBUTES_WIDTH - 6 && my >= top && my < top + ATTRIBUTES_HEIGHT;
    }

    private void renderSpellTooltip(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        if (snapshot == null || !isInsideAttributesViewport(mouseX, mouseY)) return;
        for (SpellRowBounds row : spellRowBounds) {
            if (mouseX >= row.x() && mouseX < row.x() + row.width()
                    && mouseY >= row.y() && mouseY < row.y() + row.height()) {
                List<FormattedCharSequence> tooltip = new ArrayList<>();
                AbstractSpell spell = row.spell();

                if (minecraft != null && minecraft.player != null && spell != null) {
                    int schoolColor = getImprovedSchoolColor(spell.getSchoolType().getId());
                    tooltip.add(row.fullName().copy()
                            .withColor(schoolColor)
                            .getVisualOrderText());

                    Component description = Component.translatable(spell.getComponentId() + ".guide")
                            .withStyle(ChatFormatting.GRAY);
                    tooltip.addAll(this.font.split(description, 180));

                    ItemStack scrollStack = new ItemStack(ItemRegistry.SCROLL.get());
                    ISpellContainer.createScrollContainer(spell, spell.getMinLevel(), scrollStack);
                    List<Component> scrollLines = TooltipsUtils.formatScrollTooltip(scrollStack, minecraft.player);

                    List<Component> statsLines = new ArrayList<>();
                    for (int i = 1; i < scrollLines.size() - 1; i++) {
                        Component line = scrollLines.get(i);
                        if (line.getString().isEmpty()) {
                            break;
                        }
                        statsLines.add(line);
                    }

                    if (!statsLines.isEmpty()) {
                        tooltip.add(FormattedCharSequence.EMPTY);
                        for (Component stat : statsLines) {
                            tooltip.add(stat.getVisualOrderText());
                        }
                    }

                    tooltip.add(FormattedCharSequence.EMPTY);
                    tooltip.add(spell.getSchoolType().getDisplayName().getVisualOrderText());
                } else {
                    tooltip.add(row.fullName().getVisualOrderText());
                }

                tooltip.add(Component.literal(row.disabled() ? "Disabled — click to enable" : "Enabled — click to disable")
                        .withStyle(row.disabled() ? ChatFormatting.RED : ChatFormatting.GREEN)
                        .getVisualOrderText());

                guiGraphics.renderTooltip(this.font, tooltip, mouseX, mouseY);
                return;
            }
        }
    }

    private void renderClassSymbolTooltip(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        if (snapshot == null) return;
        if (getSymbolItemForClass().isEmpty()) return;

        int symbolX = leftPos + SYMBOL_X;
        int symbolY = topPos + SYMBOL_Y;

        boolean hovering = mouseX >= symbolX && mouseX < symbolX + 16 && mouseY >= symbolY && mouseY < symbolY + 16;
        if (!hovering) return;

        Component label = getClassDisplayName();
        guiGraphics.renderTooltip(font, label, mouseX, mouseY);
    }

    private Component getClassDisplayName() {
        AbstractMercenaryEntity virtual = getOrCreateVirtualEntity();
        if (virtual == null) return Component.translatable("gui.magic_realms.human_info.class.unknown");
        return virtual.getCombatClass().displayName(virtual);
    }

    private AbstractMercenaryEntity getOrCreateVirtualEntity() {
        if (snapshot == null || minecraft.level == null) {
            return null;
        }

        String cacheKey = createCacheKey();
        EntityType<? extends AbstractMercenaryEntity> entityType = menu.getEntityType();

        // Check cache first
        AbstractMercenaryEntity cachedEntity = virtualEntityCache.get(cacheKey);
        if (cachedEntity != null && cachedEntity.level() == minecraft.level &&
                cachedEntity.getType() == entityType) {
            if (menu != null && menu.getEquipmentContainer() != null) {
                applyEquipmentFromContainer(cachedEntity, menu.getEquipmentContainer());
            }
            return cachedEntity;
        }

        // Create new virtual entity
        AbstractMercenaryEntity virtualEntity = createVirtualEntityForSnapshot();
        if (virtualEntity != null) {
            virtualEntityCache.put(cacheKey, virtualEntity);

            // Clean cache if too large
            if (virtualEntityCache.size() > 5) {
                String oldestKey = virtualEntityCache.keySet().iterator().next();
                virtualEntityCache.remove(oldestKey);
            }
        }

        return virtualEntity;
    }

    private AbstractMercenaryEntity createVirtualEntityForSnapshot() {
        if (snapshot == null || minecraft.level == null) {
            return null;
        }

        try {
            EntityType<? extends AbstractMercenaryEntity> entityType = menu.getEntityType();
            AbstractMercenaryEntity virtualEntity = entityType.create(minecraft.level);
            if (virtualEntity == null) {
                MagicRealms.LOGGER.error("Failed to create virtual entity of type: {}", entityType);
                return null;
            }

            // Configure basic properties
            virtualEntity.setGender(snapshot.gender);
            virtualEntity.setCombatClass(CombatClasses.getOrFallback(snapshot.combatClassId));
            virtualEntity.setEntityName(snapshot.entityName);
            virtualEntity.setStarLevel(snapshot.starLevel);
            virtualEntity.setHasShield(snapshot.hasShield);
            virtualEntity.setIsArcher(snapshot.isArcher);
            virtualEntity.setInitialized(true);

            setEntityUUID(virtualEntity, snapshot.entityUUID);

            // Handle texture components for RandomHumanEntity
            if (virtualEntity instanceof RandomHumanEntity randomHuman && snapshot.textureComponents != null) {
                // Set the texture metadata from snapshot
                randomHuman.setTextureMetadata(snapshot.textureComponents);

                // Force generate client-side texture components
                forceGenerateTextureComponents(randomHuman, snapshot.textureComponents);
            }

            // Apply equipment
            if (menu != null && menu.getEquipmentContainer() != null) {
                applyEquipmentFromContainer(virtualEntity, menu.getEquipmentContainer());
            }

            virtualEntity.setPos(0, 0, 0);
            return virtualEntity;

        } catch (Exception e) {
            MagicRealms.LOGGER.error("Failed to create virtual entity: {}", e.getMessage(), e);
            return null;
        }
    }

    // Force texture generation for virtual entities
    private void forceGenerateTextureComponents(RandomHumanEntity randomHuman, CompoundTag textureMetadata) {
        if (!minecraft.level.isClientSide() || textureMetadata.isEmpty()) {
            return;
        }
        try {
            TextureComponents components = TextureComponents.fromMetadata(textureMetadata);
            setTextureComponentsReflective(randomHuman, components);
        } catch (Exception e) {
            MagicRealms.LOGGER.error("Failed to force generate texture components for virtual entity", e);
        }
    }

    private void setTextureComponentsReflective(RandomHumanEntity randomHuman, TextureComponents components) {
        try {
            Field field = RandomHumanEntity.class.getDeclaredField("textureComponents");
            field.setAccessible(true);
            field.set(randomHuman, components);
        } catch (Exception e) {
            MagicRealms.LOGGER.error("Failed to set texture components reflectively", e);
        }
    }

    // Cache key
    private String createCacheKey() {
        StringBuilder keyBuilder = new StringBuilder();
        keyBuilder.append(menu.getEntityType().toString()).append("_");

        // Use texture components hash instead of textureUUID
        if (snapshot.textureComponents != null) {
            keyBuilder.append(snapshot.textureComponents.hashCode());
        } else {
            keyBuilder.append("null");
        }

        keyBuilder.append("_").append(snapshot.gender.name());
        keyBuilder.append("_").append(snapshot.combatClassId);
        keyBuilder.append("_").append(snapshot.starLevel);
        keyBuilder.append("_").append(snapshot.hasShield);
        keyBuilder.append("_").append(snapshot.isArcher);
        keyBuilder.append("_").append(snapshot.entityName);
        keyBuilder.append("_").append(snapshot.entityUUID);

        // Also include equipment state since that affects rendering
        if (menu != null && menu.getEquipmentContainer() != null) {
            keyBuilder.append("_eq:");
            for (int i = 0; i < 6; i++) { // 6 equipment slots
                keyBuilder.append(menu.getEquipmentContainer().getItem(i).hashCode()).append(",");
            }
        }

        return keyBuilder.toString();
    }

    // Updated to work with base class
    private void setEntityUUID(AbstractMercenaryEntity entity, UUID originalUUID) {
        try {
            if (originalUUID != null) {
                // Use reflection to set the exact UUID
                Field uuidField = Entity.class.getDeclaredField("uuid");
                uuidField.setAccessible(true);
                uuidField.set(entity, originalUUID);
                //MagicRealms.LOGGER.debug("Set exact UUID for virtual entity: {}", originalUUID);
            }
        } catch (IllegalArgumentException e) {
            MagicRealms.LOGGER.warn("Invalid UUID format: {}, error: {}", originalUUID, e.getMessage());
        } catch (Exception e) {
            MagicRealms.LOGGER.warn("Failed to set exact UUID: {}", e.getMessage());
        }
    }

    // Updated to work with base class
    private void applyEquipmentFromContainer(AbstractMercenaryEntity entity, Container equipmentContainer) {
        try {
            // Apply armor equipment
            entity.setItemSlot(EquipmentSlot.HEAD, equipmentContainer.getItem(0).copy());
            entity.setItemSlot(EquipmentSlot.CHEST, equipmentContainer.getItem(1).copy());
            entity.setItemSlot(EquipmentSlot.LEGS, equipmentContainer.getItem(2).copy());
            entity.setItemSlot(EquipmentSlot.FEET, equipmentContainer.getItem(3).copy());

            // Apply hand equipment
            entity.setItemSlot(EquipmentSlot.MAINHAND, equipmentContainer.getItem(4).copy());
            entity.setItemSlot(EquipmentSlot.OFFHAND, equipmentContainer.getItem(5).copy());

        } catch (Exception e) {
            MagicRealms.LOGGER.warn("Failed to apply equipment to virtual entity: {}", e.getMessage());
        }
    }

    // Main 3D rendering method
    private boolean renderEntity3D(GuiGraphics guiGraphics) {
        AbstractMercenaryEntity entityToRender = entity;

        // If we don't have the real entity, use the virtual entity with cache
        if (entityToRender == null && snapshot != null) {
            try {
                entityToRender = getOrCreateVirtualEntity();
                if (entityToRender != null) {
                    // MagicRealms.LOGGER.debug("Using cached/created virtual entity for 3D rendering");
                }
            } catch (Exception e) {
                MagicRealms.LOGGER.warn("Failed to get virtual entity: {}", e.getMessage());
                return false;
            }
        }

        if (entityToRender == null) {
            MagicRealms.LOGGER.debug("Cannot render 3D: no entity available");
            return false;
        }

        try {
            // Update head rotation based on mouse position
            updateHeadRotation(0); // You can pass partialTick if available

            // Store original head rotation
            float originalHeadYaw = entityToRender.getYHeadRot();
            float originalHeadPitch = entityToRender.getXRot();

            // Apply mouse look rotation
            entityToRender.setYHeadRot(currentHeadYaw);
            entityToRender.setXRot(currentHeadPitch);

            int entityX = leftPos + ENTITY_RENDER_X;
            int entityY = topPos + ENTITY_RENDER_Y;

            float centerX = entityX + ENTITY_RENDER_WIDTH / 2.0f + 1.0f;
            float centerY = entityY + ENTITY_RENDER_HEIGHT / 2.0f - 8.0f;
            float scale = 35.0f;

            Quaternionf pose = new Quaternionf().rotateZ((float) Math.PI);
            Quaternionf cameraOrientation = new Quaternionf().rotateX(0.0f);

            float frontFacingAngle = 180.0f;
            pose.rotateY(frontFacingAngle * (float) (Math.PI / 180.0));

            Vector3f translate = new Vector3f(0.0F, 1.2F, 0.0F);

            renderEntityInInventory(
                    guiGraphics, centerX, centerY, scale, translate, pose, cameraOrientation,
                    entityToRender, entityX, entityY, entityX + ENTITY_RENDER_WIDTH, entityY + ENTITY_RENDER_HEIGHT
            );

            // Restore original head rotation to avoid affecting the actual entity
            entityToRender.setYHeadRot(originalHeadYaw);
            entityToRender.setXRot(originalHeadPitch);

            return true;

        } catch (Exception e) {
            MagicRealms.LOGGER.error("Error rendering entity 3D: {}", e.getMessage(), e);
            return false;
        }
    }

    private void updateMouseLookTarget() {
        // Get entity render bounds
        int entityCenterX = leftPos + ENTITY_RENDER_X + ENTITY_RENDER_WIDTH / 2;
        int entityCenterY = topPos + ENTITY_RENDER_Y + ENTITY_RENDER_HEIGHT / 2;

        // Calculate relative mouse position
        float relativeX = mouseX - entityCenterX;
        float relativeY = mouseY - entityCenterY;

        // Convert to angles (adjust sensitivity as needed)
        float sensitivity = 0.8f;
        targetHeadYaw = -relativeX * sensitivity; // Negative for correct direction
        targetHeadPitch = relativeY * sensitivity * 0.5f; // Reduced vertical sensitivity

        // Clamp angles to reasonable limits
        targetHeadYaw = Math.max(-45.0f, Math.min(45.0f, targetHeadYaw));
        targetHeadPitch = Math.max(-20.0f, Math.min(20.0f, targetHeadPitch));
    }

    private void updateHeadRotation(float partialTick) {
        float lerpSpeed = 0.15f; // Adjust for smoother/snappier movement

        currentHeadYaw = lerp(currentHeadYaw, targetHeadYaw, lerpSpeed);
        currentHeadPitch = lerp(currentHeadPitch, targetHeadPitch, lerpSpeed);
    }

    private float lerp(float start, float end, float factor) {
        return start + factor * (end - start);
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        super.mouseMoved(mouseX, mouseY);
        this.mouseX = (float) mouseX;
        this.mouseY = (float) mouseY;
        updateMouseLookTarget();
    }

    // Helper methods for rendering UI elements
    private int renderSectionHeader(GuiGraphics guiGraphics, String title, int x, int y, ChatFormatting color) {
        int backgroundStartX = x - 4;
        int backgroundEndX = x + ATTRIBUTES_WIDTH - 10;
        int backgroundStartY = y - 2;
        int backgroundEndY = y + 11;

        guiGraphics.fill(backgroundStartX, backgroundStartY, backgroundEndX, backgroundEndY, SECTION_BG);

        Component headerComponent = Component.literal(title).withStyle(color, ChatFormatting.BOLD);
        guiGraphics.drawString(font, headerComponent, x + 2, y + 1, HEADER_COLOR, true);

        return y + 12;
    }

    private int renderSectionSeparator(GuiGraphics guiGraphics, int x, int y, int width) {
        guiGraphics.fill(x, y, x + width - 10, y + 1, SEPARATOR_COLOR);
        return y + 4;
    }

    private void renderAttributeBackground(GuiGraphics guiGraphics, int x, int y, int width, boolean alternate) {
        if (alternate) {
            guiGraphics.fill(x - 1, y - 1, x + width + 1, y + TEXT_HEIGHT + 1, ALTERNATE_ROW);
        }
    }

    private int getValueColor(double value, boolean isPercentage, String attributeKey) {
        switch (attributeKey) {
            // Non-zero neutral baselines
            case "attack_speed" -> { return value > 4.0 ? POSITIVE_COLOR : (value < 4.0 ? NEUTRAL_COLOR : VALUE_COLOR); }
            case "movement_speed" -> { return value > 0.25 ? POSITIVE_COLOR : VALUE_COLOR; }
            case "safe_fall_distance" -> { return value > 3.0 ? POSITIVE_COLOR : VALUE_COLOR; }
            case "follow_range" -> { return value > 32.0 ? POSITIVE_COLOR : VALUE_COLOR; }
            case "step_height" -> { return value > 0.6 ? POSITIVE_COLOR : VALUE_COLOR; }
            case "scale" -> { return value != 1.0 ? POSITIVE_COLOR : VALUE_COLOR; }

            // Lower is better (isPercentage means these arrive already x100)
            case "burning_time", "fall_damage_multiplier" -> {
                double neutral = isPercentage ? 100.0 : 1.0;
                return value < neutral ? POSITIVE_COLOR : (value > neutral ? NEUTRAL_COLOR : VALUE_COLOR);
            }

            // Plain "any amount is a bonus"
            case "max_absorption", "attack_knockback", "armor_toughness",
                 "oxygen_bonus", "water_movement_efficiency", "movement_efficiency" -> {
                return value > 0 ? POSITIVE_COLOR : VALUE_COLOR;
            }

            default -> { /* fall through to the substring rules */ }
        }

        if (attributeKey.contains("resist") || attributeKey.contains("armor") || attributeKey.contains("health")) {
            return value > 0 ? POSITIVE_COLOR : NEUTRAL_COLOR;
        } else if (attributeKey.contains("damage") || attributeKey.contains("power")) {
            return value > (isPercentage ? 100 : 1) ? POSITIVE_COLOR : NEUTRAL_COLOR;
        } else if (attributeKey.contains("regen") || attributeKey.contains("speed")) {
            return value > (isPercentage ? 100 : 1) ? POSITIVE_COLOR : NEUTRAL_COLOR;
        }
        return VALUE_COLOR;
    }

    private int getImprovedSchoolColor(ResourceLocation schoolRL) {
        SchoolType schoolType = SchoolRegistry.getSchool(schoolRL);
        Vector3f color = schoolType.getTargetingColor();
        return ((int)(color.x * 255) << 16) | ((int)(color.y * 255) << 8) | (int)(color.z * 255);
    }

    private void renderClassSymbol(GuiGraphics guiGraphics) {
        if (snapshot == null) return;

        ResourceLocation frame = ResourceLocation.withDefaultNamespace("advancements/challenge_frame_obtained");

        ItemStack symbolItem = getSymbolItemForClass();
        if (symbolItem.isEmpty()) return;

        int frameX = leftPos + SYMBOL_X - 4;
        int frameY = topPos + SYMBOL_Y - 4;
        int symbolX = leftPos + SYMBOL_X;
        int symbolY = topPos + SYMBOL_Y;

        guiGraphics.blitSprite(frame, frameX, frameY, 24, 24);
        guiGraphics.renderItem(symbolItem, symbolX, symbolY);
    }

    private ItemStack getSymbolItemForClass() {
        AbstractMercenaryEntity virtual = getOrCreateVirtualEntity();
        return virtual == null ? ItemStack.EMPTY
                : virtual.getCombatClass().symbolItem(virtual);
    }

    public static void renderEntityInInventory(
            GuiGraphics guiGraphics,
            float x,
            float y,
            float scale,
            Vector3f translate,
            Quaternionf pose,
            @Nullable Quaternionf cameraOrientation,
            LivingEntity entity,
            int scissorX1,
            int scissorY1,
            int scissorX2,
            int scissorY2
    ) {
        guiGraphics.enableScissor(scissorX1, scissorY1, scissorX2, scissorY2);

        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate((double)x, (double)y, 50.0);
        guiGraphics.pose().scale(scale, scale, -scale);
        guiGraphics.pose().translate(translate.x, translate.y, translate.z);
        guiGraphics.pose().mulPose(pose);

        Lighting.setupForEntityInInventory();
        EntityRenderDispatcher entityRenderDispatcher = Minecraft.getInstance().getEntityRenderDispatcher();

        if (cameraOrientation != null) {
            entityRenderDispatcher.overrideCameraOrientation(
                    cameraOrientation.conjugate(new Quaternionf()).rotateY((float) Math.PI)
            );
        }

        entityRenderDispatcher.setRenderShadow(false);

        RenderSystem.runAsFancy(() -> {
            entityRenderDispatcher.render(
                    entity,
                    0.0,
                    0.0,
                    0.0,
                    0.0F,
                    1.0F,
                    guiGraphics.pose(),
                    guiGraphics.bufferSource(),
                    15728880
            );
        });

        guiGraphics.flush();
        entityRenderDispatcher.setRenderShadow(true);
        guiGraphics.pose().popPose();
        Lighting.setupFor3DItems();

        guiGraphics.disableScissor();
    }

    private void renderStats(GuiGraphics guiGraphics) {
        if (snapshot == null) return;

        CompoundTag attributes = snapshot.attributes;

        int startX = leftPos + ATTRIBUTES_START_X;
        int endX = leftPos + ATTRIBUTES_END_X;
        int firstLineY = topPos + ATTRIBUTES_START_Y;
        int totalWidth = endX - startX;

        // Prepare attribute strings
        float health = attributes.contains("health") ? (float) attributes.getDouble("health") : 20.0f;
        float maxHealth = attributes.contains("max_health") ? (float) attributes.getDouble("max_health") : 20.0f;
        String healthText = String.format("%.0f/%.0f", health, maxHealth);

        double armor = attributes.contains("armor") ? attributes.getDouble("armor") : 0.0;
        String armorText = String.format("%.1f", armor);

        double damage = attributes.contains("attack_damage") ? attributes.getDouble("attack_damage") : 1.0;
        String damageText = String.format("%.1f", damage);

        // Calculate widths for first line (health and armor)
        int healthWidth = ICON_SIZE + ICON_SPACING + font.width(healthText);
        int armorWidth = ICON_SIZE + ICON_SPACING + font.width(armorText);
        int firstLineContentWidth = healthWidth + armorWidth;
        int firstLineSpacing = totalWidth - firstLineContentWidth;

        // Ensure spacing is not negative
        if (firstLineSpacing < 0) firstLineSpacing = 2;

        // Render first line: Health and Armor
        int currentX = startX;

        // Render Health
        currentX = renderAttributeWithIcon(guiGraphics, currentX, firstLineY,
                ResourceLocation.withDefaultNamespace("hud/heart/container"),
                ResourceLocation.withDefaultNamespace("hud/heart/full"),
                healthText, 0xFF5555);

        currentX += firstLineSpacing;

        // Render Damage
        renderAttributeWithIcon(guiGraphics, currentX, firstLineY,
                null,
                ResourceLocation.withDefaultNamespace("hud/armor_full"),
                armorText, 0xAAAAAA);
    }

    private int renderAttributeWithIcon(GuiGraphics guiGraphics, int x, int y,
                                        ResourceLocation backgroundSprite,
                                        ResourceLocation iconSprite,
                                        String value, int color) {
        // Render background sprite if present (for health container)
        if (backgroundSprite != null) {
            guiGraphics.blitSprite(backgroundSprite, x, y, ICON_SIZE, ICON_SIZE);
        }

        // Render main icon sprite
        guiGraphics.blitSprite(iconSprite, x, y, ICON_SIZE, ICON_SIZE);

        // Render value text next to icon
        int textX = x + ICON_SIZE + ICON_SPACING;
        guiGraphics.drawString(font, value, textX, y + 1, color, true);

        // Return next X position
        int textWidth = font.width(value);
        return textX + textWidth + ICON_SPACING;
    }

    // Input handling methods
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double relativeX = mouseX - leftPos;
        double relativeY = mouseY - topPos;

        // Tab clicking
        if (relativeX >= TAB_1_X - 2 && relativeX < TAB_1_X + (TAB_WIDTH + 2) * 2 &&
                relativeY >= TAB_1_Y - 2 && relativeY < TAB_1_Y + TAB_HEIGHT + 2) {
            return true;
        }

        if (relativeX >= TAB_3_X - 2 && relativeX < TAB_3_X + TAB_WIDTH + 2 &&
                relativeY >= TAB_3_Y - 2 && relativeY < TAB_3_Y + TAB_HEIGHT + 2) {
            switchToInventoryMenu();
            return true;
        }

        // Check if clicking on scroll bar
        int scrollBarX = ATTRIBUTES_X + ATTRIBUTES_WIDTH - 6;
        int scrollBarY = ATTRIBUTES_Y;
        int scrollBarHeight = ATTRIBUTES_HEIGHT;

        if (relativeX >= scrollBarX && relativeX < scrollBarX + 5 &&
                relativeY >= scrollBarY && relativeY < scrollBarY + scrollBarHeight && maxScroll > 0) {
            isScrolling = true;
            lastMouseY = (int) mouseY;

            int thumbHeight = Math.max(12, (scrollBarHeight * scrollBarHeight) / (scrollBarHeight + maxScroll));
            int clickY = (int) relativeY - scrollBarY;

            float scrollRatio = (float) clickY / scrollBarHeight;
            scrollOffset = Math.max(0, Math.min(maxScroll, (int) (scrollRatio * maxScroll)));

            return true;
        }

        if (relativeX >= ATTRIBUTES_X && relativeX < ATTRIBUTES_X + ATTRIBUTES_WIDTH &&
                relativeY >= ATTRIBUTES_Y && relativeY < ATTRIBUTES_Y + ATTRIBUTES_HEIGHT) {
            if (button == 0 && snapshot != null && isInsideAttributesViewport(mouseX, mouseY)) {
                for (SpellRowBounds row : spellRowBounds) {
                    if (mouseX >= row.x() && mouseX < row.x() + row.width()
                            && mouseY >= row.y() && mouseY < row.y() + row.height()) {
                        boolean nowDisabled = !snapshot.disabledSpells.contains(row.spellName());
                        if (nowDisabled) {
                            snapshot.disabledSpells.add(row.spellName());
                        } else {
                            snapshot.disabledSpells.remove(row.spellName());
                        }
                        Minecraft.getInstance().getSoundManager().play(
                                SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                        PacketDistributor.sendToServer(
                                new ToggleMercenarySpellPacket(snapshot.entityUUID, row.spellName(), nowDisabled));
                        return true;
                    }
                }
            }
            return true;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void switchToInventoryMenu() {
        // Send packet to server to switch to inventory menu
        if (minecraft.level.isClientSide()) {
            PacketDistributor.sendToServer(new SwitchTabPacket("INVENTORY")); // Special case for inventory
        }
        //MagicRealms.LOGGER.debug("Client requested switch to inventory menu");
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0) {
            isScrolling = false;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (isScrolling && button == 0 && maxScroll > 0) {
            int currentMouseY = (int) mouseY;
            int mouseDelta = currentMouseY - lastMouseY;

            int scrollBarHeight = ATTRIBUTES_HEIGHT;
            int thumbHeight = Math.max(12, (scrollBarHeight * scrollBarHeight) / (scrollBarHeight + maxScroll));

            float scrollRatio = (float) maxScroll / (scrollBarHeight - thumbHeight);
            int scrollDelta = (int) (mouseDelta * scrollRatio);

            scrollOffset = Math.max(0, Math.min(maxScroll, scrollOffset + scrollDelta));
            lastMouseY = currentMouseY;

            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double deltaX, double deltaY) {
        double relativeX = mouseX - leftPos;
        double relativeY = mouseY - topPos;

        // Only handle scrolling for non-inventory tabs
        if (relativeX >= ATTRIBUTES_X && relativeX < ATTRIBUTES_X + ATTRIBUTES_WIDTH &&
                relativeY >= ATTRIBUTES_Y && relativeY < ATTRIBUTES_Y + ATTRIBUTES_HEIGHT) {

            int scrollAmount = (int) (deltaY * -10);
            scrollOffset = Math.max(0, Math.min(maxScroll, scrollOffset + scrollAmount));
            return true;
        }

        return super.mouseScrolled(mouseX, mouseY, deltaX, deltaY);
    }

    // Utility methods
    private ResourceLocation getCurrentTexture() {
        return switch (currentTab) {
            case IRON_SPELLS -> IRON_SPELLS_TEXTURE;
        };
    }

    private void calculateMaxScroll() {
        int totalLines = getTotalAttributeLines();
        int visibleLines = ATTRIBUTES_HEIGHT / LINE_HEIGHT;
        this.maxScroll = Math.max(0, (totalLines - visibleLines) * LINE_HEIGHT);
    }

    private int getTotalAttributeLines() {
        switch (currentTab) {
            case IRON_SPELLS -> {
                return getIronSpellsAttributeLines();
            }
            default -> {
                return 0;
            }
        }
    }

    private int getIronSpellsAttributeLines() {
        // Personality section: 3 sub-sections (Personality, Hobby, Quirks).
        // Each header + 1 row = 2 lines minimum; quirks can have multiple rows.
        int lines = 0;
        lines += 2; // Personality header + 1 archetype line
        lines += 2; // Hobby header + 1 hobby line
        lines += 2; // Quirks header
        if (snapshot != null && snapshot.quirkIds != null && !snapshot.quirkIds.isEmpty()) {
            lines += snapshot.quirkIds.size();
        } else {
            lines += 1; // "• None"
        }
        lines += 2; // Bond header + 1 bond line

        lines += 2;
        lines += 8;
        lines += 2;
        try {
            List<SchoolType> schools = SchoolRegistry.REGISTRY.stream().toList();
            lines += schools.size();
        } catch (Exception e) {
            lines += 9;
        }
        lines += 2;
        try {
            List<SchoolType> schools = SchoolRegistry.REGISTRY.stream().toList();
            lines += schools.size();
        } catch (Exception e) {
            lines += 9;
        }
        if (snapshot != null && CombatClasses.getOrFallback(snapshot.combatClassId).usesMagicSchools()) {
            lines += 2;
            lines += Math.max(1, snapshot.magicSchools.size());
        }
        lines += 2;
        if (snapshot != null) {
            lines += Math.max(1, snapshot.entitySpells.size());
        }
        lines += 6;
        lines += 16;
        return lines;
    }

    private void renderScrollIndicator(GuiGraphics guiGraphics) {
        int scrollBarX = leftPos + ATTRIBUTES_X + ATTRIBUTES_WIDTH - 6;
        int scrollBarY = topPos + ATTRIBUTES_Y;
        int scrollBarHeight = ATTRIBUTES_HEIGHT;

        guiGraphics.fill(scrollBarX, scrollBarY, scrollBarX + 5, scrollBarY + scrollBarHeight, 0x88000000);

        if (maxScroll > 0) {
            int thumbHeight = Math.max(12, (scrollBarHeight * scrollBarHeight) / (scrollBarHeight + maxScroll));
            int thumbY = scrollBarY + (int)((scrollBarHeight - thumbHeight) * (scrollOffset / (float)maxScroll));

            guiGraphics.fill(scrollBarX + 1, thumbY, scrollBarX + 4, thumbY + thumbHeight, 0xFFAAAAAA);
            guiGraphics.fill(scrollBarX, thumbY, scrollBarX + 5, thumbY + 1, 0xFFFFFFFF);
            guiGraphics.fill(scrollBarX, thumbY + thumbHeight - 1, scrollBarX + 5, thumbY + thumbHeight, 0xFFFFFFFF);
        }
    }

    // Scrollable content rendering methods
    private void renderIronSpellsAttributesScrollable(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        spellRowBounds.clear();
        if (snapshot == null) return;

        int x = leftPos + ATTRIBUTES_X;
        int y = topPos + ATTRIBUTES_Y - scrollOffset;

        y = renderPersonalitySectionScrollable(guiGraphics, x, y);

        if (CombatClasses.getOrFallback(snapshot.combatClassId).usesMagicSchools()) {
            y = renderSectionSeparator(guiGraphics, x, y, ATTRIBUTES_WIDTH);
            y = renderSectionHeader(guiGraphics, "Schools", x, y, ChatFormatting.GOLD);
            y = renderSectionSeparator(guiGraphics, x, y, ATTRIBUTES_WIDTH);

            if (snapshot.magicSchools.isEmpty()) {
                renderAttributeBackground(guiGraphics, x, y, ATTRIBUTES_WIDTH, attributeRowCounter % 2 == 1);
                guiGraphics.drawString(font, Component.literal("None").withStyle(ChatFormatting.GRAY), x, y, 0xFFFFFF, true);
                y += LINE_HEIGHT;
                attributeRowCounter++;
            } else {
                for (String schoolId : snapshot.magicSchools) {
                    String schoolName = extractSchoolName(schoolId);
                    schoolName = capitalizeFirst(schoolName);
                    int color = getImprovedSchoolColor(ResourceLocation.parse(schoolId));

                    renderAttributeBackground(guiGraphics, x, y, ATTRIBUTES_WIDTH, attributeRowCounter % 2 == 1);
                    guiGraphics.drawString(font, Component.literal("• " + schoolName).withColor(color), x, y, 0xFFFFFF, true);
                    y += LINE_HEIGHT;
                    attributeRowCounter++;
                }
            }
        }

        y = renderSectionSeparator(guiGraphics, x, y, ATTRIBUTES_WIDTH);
        y = renderSectionHeader(guiGraphics, "Spells", x, y, ChatFormatting.YELLOW);
        y = renderSectionSeparator(guiGraphics, x, y, ATTRIBUTES_WIDTH);

        if (snapshot.entitySpells.isEmpty()) {
            renderAttributeBackground(guiGraphics, x, y, ATTRIBUTES_WIDTH, attributeRowCounter % 2 == 1);
            guiGraphics.drawString(font, Component.literal("No spells").withStyle(ChatFormatting.GRAY), x, y, 0xFFFFFF, true);
            y += LINE_HEIGHT;
            attributeRowCounter++;
        } else {
            List<AbstractSpell> enabledSpells = SpellRegistry.getEnabledSpells();

            for (String spellName : snapshot.entitySpells) {
                AbstractSpell foundSpell = enabledSpells.stream()
                        .filter(spell -> spell.getSpellName().equals(spellName))
                        .findFirst()
                        .orElse(null);

                if (foundSpell != null && foundSpell != SpellRegistry.none()) {
                    String componentId = foundSpell.getComponentId();
                    Component displayNameComponent = Component.translatable(componentId);
                    boolean disabled = snapshot.disabledSpells.contains(spellName);
                    String prefix = disabled ? "[x] " : "[+] ";
                    int prefixWidth = font.width(prefix);
                    String displayName = truncateText(displayNameComponent.getString(), ATTRIBUTES_WIDTH - 14 - prefixWidth);
                    int color = getImprovedSchoolColor(foundSpell.getSchoolType().getId());

                    renderAttributeBackground(guiGraphics, x, y, ATTRIBUTES_WIDTH, attributeRowCounter % 2 == 1);
                    boolean hovered = isInsideAttributesViewport(mouseX, mouseY)
                            && mouseX >= x - 2 && mouseX < x + ATTRIBUTES_WIDTH - 10
                            && mouseY >= y - 2 && mouseY < y - 2 + LINE_HEIGHT;
                    if (hovered) {
                        guiGraphics.fill(x - 2, y - 2, x + ATTRIBUTES_WIDTH - 10, y - 2 + LINE_HEIGHT, 0x33FFFFFF);
                    }

                    Component prefixComp = Component.literal(prefix)
                            .withStyle(disabled ? ChatFormatting.RED : ChatFormatting.GREEN);
                    Component nameComp = disabled
                            ? Component.literal(displayName).withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.STRIKETHROUGH)
                            : Component.literal(displayName).withColor(color);
                    guiGraphics.drawString(font, Component.empty().append(prefixComp).append(nameComp), x, y, 0xFFFFFF, true);

                    spellRowBounds.add(new SpellRowBounds(x - 2, y - 2, ATTRIBUTES_WIDTH - 8, LINE_HEIGHT, spellName, foundSpell, displayNameComponent, disabled));
                    y += LINE_HEIGHT;
                    attributeRowCounter++;
                }
            }
        }

        y = renderSectionSeparator(guiGraphics, x, y, ATTRIBUTES_WIDTH);
        y = renderSectionHeader(guiGraphics, "Iron's Spells", x, y, ChatFormatting.AQUA);
        y = renderSectionSeparator(guiGraphics, x, y, ATTRIBUTES_WIDTH);

        CompoundTag attributes = snapshot.attributes;

        y = renderAttributeWithTruncation(guiGraphics, "Max Mana", attributes, "max_mana", 100.0, "%.0f", x, y, ChatFormatting.BLUE);
        y = renderAttributeWithTruncation(guiGraphics, "Mana Regen", attributes, "mana_regen", 1.0, "%.2f", x, y, ChatFormatting.AQUA);
        y = renderAttributeWithTruncation(guiGraphics, "Spell Power", attributes, "spell_power", 1.0, "%.0f%%", x, y, ChatFormatting.RED, true, 1.0);
        y = renderAttributeWithTruncation(guiGraphics, "Spell Resist", attributes, "spell_resist", 1.0, "%.0f%%", x, y, ChatFormatting.LIGHT_PURPLE, true, 1.0);
        y = renderAttributeWithTruncation(guiGraphics, "Cooldown Red.", attributes, "cooldown_reduction", 1.0, "%.0f%%", x, y, ChatFormatting.YELLOW, true, 1.0);
        y = renderAttributeWithTruncation(guiGraphics, "Cast Time Red.", attributes, "cast_time_reduction", 1.0, "%.0f%%", x, y, ChatFormatting.YELLOW, true, 1.0);
        y = renderAttributeWithTruncation(guiGraphics, "Cast Speed", attributes, "casting_movespeed", 1.0, "%.0f%%", x, y, ChatFormatting.YELLOW, true, 1.0);
        y = renderAttributeWithTruncation(guiGraphics, "Summon Dmg", attributes, "summon_damage", 1.0, "%.0f%%", x, y, ChatFormatting.DARK_PURPLE, true, 1.0);

        y = renderSectionSeparator(guiGraphics, x, y, ATTRIBUTES_WIDTH);
        y = renderSectionHeader(guiGraphics, "School Power", x, y, ChatFormatting.RED);
        y = renderSectionSeparator(guiGraphics, x, y, ATTRIBUTES_WIDTH);

        try {
            List<SchoolType> schools = SchoolRegistry.REGISTRY.stream().toList();
            for (SchoolType school : schools) {
                String powerKey = school.getId().getPath() + "_spell_power";
                String schoolName = capitalizeFirst(school.getId().getPath());
                int color = getImprovedSchoolColor(school.getId());
                y = renderAttributeWithTruncation(guiGraphics, schoolName, attributes, powerKey, 1.0, "%.0f%%", x, y, color, true, 1.0);
            }
        } catch (Exception e) {
            MagicRealms.LOGGER.debug("Error rendering school powers: {}", e.getMessage());
        }

        y = renderSectionSeparator(guiGraphics, x, y, ATTRIBUTES_WIDTH);
        y = renderSectionHeader(guiGraphics, "Magic Resist", x, y, ChatFormatting.LIGHT_PURPLE);
        y = renderSectionSeparator(guiGraphics, x, y, ATTRIBUTES_WIDTH);

        try {
            List<SchoolType> schools = SchoolRegistry.REGISTRY.stream().toList();
            for (SchoolType school : schools) {
                String resistKey = school.getId().getPath() + "_magic_resist";
                String schoolName = capitalizeFirst(school.getId().getPath());
                int color = getImprovedSchoolColor(school.getId());
                y = renderAttributeWithTruncation(guiGraphics, schoolName, attributes, resistKey, 1.0, "%.0f%%", x, y, color, true, 1.0);
            }
        } catch (Exception e) {
            MagicRealms.LOGGER.debug("Error rendering school resistances: {}", e.getMessage());
        }

        y = renderVanillaAttributesScrollable(guiGraphics, x, y);
    }

    private int renderVanillaAttributesScrollable(GuiGraphics guiGraphics, int x, int y) {
        CompoundTag attributes = snapshot.attributes;

        // Combat
        y = renderSectionSeparator(guiGraphics, x, y, ATTRIBUTES_WIDTH);
        y = renderSectionHeader(guiGraphics, "Combat", x, y, ChatFormatting.RED);
        y = renderSectionSeparator(guiGraphics, x, y, ATTRIBUTES_WIDTH);

        y = renderAttributeWithTruncation(guiGraphics, "Attack Dmg", attributes, "attack_damage", 1.0, "%.1f", x, y, ChatFormatting.RED);
        y = renderAttributeWithTruncation(guiGraphics, "Attack Speed", attributes, "attack_speed", 4.0, "%.2f", x, y, ChatFormatting.GOLD);
        y = renderAttributeWithTruncation(guiGraphics, "Attack KB", attributes, "attack_knockback", 0.0, "%.2f", x, y, ChatFormatting.GOLD);
        y = renderAttributeWithTruncation(guiGraphics, "Move Speed", attributes, "movement_speed", 0.25, "%.3f", x, y, ChatFormatting.WHITE);

        // Defense
        y = renderSectionSeparator(guiGraphics, x, y, ATTRIBUTES_WIDTH);
        y = renderSectionHeader(guiGraphics, "Defense", x, y, ChatFormatting.BLUE);
        y = renderSectionSeparator(guiGraphics, x, y, ATTRIBUTES_WIDTH);

        y = renderAttributeWithTruncation(guiGraphics, "Max Health", attributes, "max_health", 20.0, "%.1f", x, y, ChatFormatting.GREEN);
        y = renderAttributeWithTruncation(guiGraphics, "Armor", attributes, "armor", 0.0, "%.1f", x, y, ChatFormatting.GRAY);
        y = renderAttributeWithTruncation(guiGraphics, "Toughness", attributes, "armor_toughness", 0.0, "%.1f", x, y, ChatFormatting.GRAY);
        y = renderAttributeWithTruncation(guiGraphics, "Knockback Res", attributes, "knockback_resistance", 0.0, "%.0f%%", x, y, ChatFormatting.AQUA, true);
        y = renderAttributeWithTruncation(guiGraphics, "Blast Res", attributes, "explosion_knockback_resistance", 0.0, "%.0f%%", x, y, ChatFormatting.AQUA, true);
        y = renderAttributeWithTruncation(guiGraphics, "Absorption", attributes, "max_absorption", 0.0, "%.1f", x, y, ChatFormatting.YELLOW);
        y = renderAttributeWithTruncation(guiGraphics, "Safe Fall", attributes, "safe_fall_distance", 3.0, "%.1f", x, y, ChatFormatting.WHITE);
        y = renderAttributeWithTruncation(guiGraphics, "Fall Dmg", attributes, "fall_damage_multiplier", 1.0, "%.0f%%", x, y, ChatFormatting.WHITE, true);

        // Other
        y = renderSectionSeparator(guiGraphics, x, y, ATTRIBUTES_WIDTH);
        y = renderSectionHeader(guiGraphics, "Other", x, y, ChatFormatting.DARK_GRAY);
        y = renderSectionSeparator(guiGraphics, x, y, ATTRIBUTES_WIDTH);

        y = renderAttributeWithTruncation(guiGraphics, "Burn Time", attributes, "burning_time", 1.0, "%.0f%%", x, y, ChatFormatting.GOLD, true);
        y = renderAttributeWithTruncation(guiGraphics, "Oxygen", attributes, "oxygen_bonus", 0.0, "%.1f", x, y, ChatFormatting.AQUA);
        y = renderAttributeWithTruncation(guiGraphics, "Swim Speed", attributes, "water_movement_efficiency", 0.0, "%.0f%%", x, y, ChatFormatting.AQUA, true);
        y = renderAttributeWithTruncation(guiGraphics, "Footing", attributes, "movement_efficiency", 0.0, "%.0f%%", x, y, ChatFormatting.WHITE, true);
        y = renderAttributeWithTruncation(guiGraphics, "Size", attributes, "scale", 1.0, "%.2f", x, y, ChatFormatting.WHITE);
        y = renderAttributeWithTruncation(guiGraphics, "Follow Range", attributes, "follow_range", 32.0, "%.0f", x, y, ChatFormatting.WHITE);

        return y;
    }

    private int renderPersonalitySectionScrollable(GuiGraphics guiGraphics, int x, int y) {
        // Archetype
        y = renderSectionSeparator(guiGraphics, x, y, ATTRIBUTES_WIDTH);
        y = renderSectionHeader(guiGraphics, "Personality", x, y, ChatFormatting.GREEN);
        y = renderSectionSeparator(guiGraphics, x, y, ATTRIBUTES_WIDTH);

        Component archetypeLine;
        if (snapshot.archetypeId != null && !snapshot.archetypeId.isEmpty()) {
            Archetype archetype = ArchetypeCatalogHolder.client().byId(snapshot.archetypeId);
            Component archetypeName = (archetype != null && archetype.displayKey() != null && !archetype.displayKey().isEmpty())
                    ? Component.translatable(archetype.displayKey())
                    : Component.literal(capitalizeFirst(snapshot.archetypeId));
            archetypeLine = Component.literal("• ").append(archetypeName).withStyle(ChatFormatting.WHITE);
        } else {
            archetypeLine = Component.literal("• Unknown").withStyle(ChatFormatting.GRAY);
        }
        renderAttributeBackground(guiGraphics, x, y, ATTRIBUTES_WIDTH, attributeRowCounter % 2 == 1);
        String archetypeText = truncateText(archetypeLine.getString(), ATTRIBUTES_WIDTH - 10);
        guiGraphics.drawString(font, Component.literal(archetypeText).withStyle(ChatFormatting.WHITE), x, y, 0xFFFFFF, true);
        y += LINE_HEIGHT;
        attributeRowCounter++;

        // Hobby
        y = renderSectionSeparator(guiGraphics, x, y, ATTRIBUTES_WIDTH);
        y = renderSectionHeader(guiGraphics, "Hobby", x, y, ChatFormatting.BLUE);
        y = renderSectionSeparator(guiGraphics, x, y, ATTRIBUTES_WIDTH);

        Component hobbyLine;
        if (snapshot.hobbyId != null && !snapshot.hobbyId.isEmpty()) {
            Hobby hobby = HobbyCatalogHolder.client().byId(snapshot.hobbyId);
            Component hobbyName = (hobby != null && hobby.displayKey() != null && !hobby.displayKey().isEmpty())
                    ? Component.translatable(hobby.displayKey())
                    : Component.literal(capitalizeFirst(snapshot.hobbyId));
            hobbyLine = Component.literal("• ").append(hobbyName).withStyle(ChatFormatting.WHITE);
        } else {
            hobbyLine = Component.literal("• None").withStyle(ChatFormatting.GRAY);
        }
        renderAttributeBackground(guiGraphics, x, y, ATTRIBUTES_WIDTH, attributeRowCounter % 2 == 1);
        String hobbyText = truncateText(hobbyLine.getString(), ATTRIBUTES_WIDTH - 10);
        guiGraphics.drawString(font, Component.literal(hobbyText).withStyle(ChatFormatting.WHITE), x, y, 0xFFFFFF, true);
        y += LINE_HEIGHT;
        attributeRowCounter++;

        // Quirks
        y = renderSectionSeparator(guiGraphics, x, y, ATTRIBUTES_WIDTH);
        y = renderSectionHeader(guiGraphics, "Quirks", x, y, ChatFormatting.AQUA);
        y = renderSectionSeparator(guiGraphics, x, y, ATTRIBUTES_WIDTH);

        if (snapshot.quirkIds == null || snapshot.quirkIds.isEmpty()) {
            renderAttributeBackground(guiGraphics, x, y, ATTRIBUTES_WIDTH, attributeRowCounter % 2 == 1);
            guiGraphics.drawString(font, Component.literal("• None").withStyle(ChatFormatting.GRAY), x, y, 0xFFFFFF, true);
            y += LINE_HEIGHT;
            attributeRowCounter++;
        } else {
            for (String quirkId : snapshot.quirkIds) {
                String key = "personality.magic_realms.quirk." + quirkId;
                Component quirkName = Component.translatable(key);
                // If the translation is missing, Component.translatable returns the key itself; fall back to a humanized id.
                String displayed = quirkName.getString();
                if (displayed.equals(key)) {
                    displayed = capitalizeFirst(quirkId.replace('_', ' '));
                }
                String displayText = truncateText("• " + displayed, ATTRIBUTES_WIDTH - 10);
                renderAttributeBackground(guiGraphics, x, y, ATTRIBUTES_WIDTH, attributeRowCounter % 2 == 1);
                guiGraphics.drawString(font, Component.literal(displayText).withStyle(ChatFormatting.WHITE), x, y, 0xFFFFFF, true);
                y += LINE_HEIGHT;
                attributeRowCounter++;
            }
        }

        // Faction
        y = renderSectionSeparator(guiGraphics, x, y, ATTRIBUTES_WIDTH);
        y = renderSectionHeader(guiGraphics, "Faction", x, y, ChatFormatting.YELLOW);
        y = renderSectionSeparator(guiGraphics, x, y, ATTRIBUTES_WIDTH);

        GodsReputationData.GodFaction faction = snapshot.faction != null
                ? snapshot.faction
                : GodsReputationData.GodFaction.NEUTRAL;
        Component factionName = Component.translatable(faction.getTranslationKey());
        String factionText = truncateText("• " + factionName.getString(), ATTRIBUTES_WIDTH - 10);
        int factionColor = switch (faction) {
            case PRESERVATIONISTS -> 0xFFAA00;
            case ERADICATORS -> 0xFF5555;
            case NEUTRAL -> 0xFFFFFF;
        };
        renderAttributeBackground(guiGraphics, x, y, ATTRIBUTES_WIDTH, attributeRowCounter % 2 == 1);
        guiGraphics.drawString(font, Component.literal(factionText), x, y, factionColor, true);
        y += LINE_HEIGHT;
        attributeRowCounter++;

        // Bond
        y = renderSectionSeparator(guiGraphics, x, y, ATTRIBUTES_WIDTH);
        y = renderSectionHeader(guiGraphics, "Bond", x, y, ChatFormatting.LIGHT_PURPLE);
        y = renderSectionSeparator(guiGraphics, x, y, ATTRIBUTES_WIDTH);

        MercenaryRelationData.RelationTier bondTier = MercenaryRelationData.RelationTier.fromScore(snapshot.relationScore);
        Component bondTierName = Component.translatable(bondTier.getTranslationKey());
        String sign = snapshot.relationScore > 0 ? "+" : "";
        String bondText = truncateText("• " + bondTierName.getString() + " (" + sign + snapshot.relationScore + ")", ATTRIBUTES_WIDTH - 10);
        int bondColor = snapshot.relationScore >= 20 ? POSITIVE_COLOR : (snapshot.relationScore <= -15 ? NEGATIVE_COLOR : VALUE_COLOR);
        renderAttributeBackground(guiGraphics, x, y, ATTRIBUTES_WIDTH, attributeRowCounter % 2 == 1);
        guiGraphics.drawString(font, Component.literal(bondText), x, y, bondColor, true);
        y += LINE_HEIGHT;
        attributeRowCounter++;

        return y;
    }

    private int renderAttributeWithTruncation(GuiGraphics guiGraphics, String name, CompoundTag attributes,
                                              String attributeKey, double defaultValue, String format,
                                              int x, int y, ChatFormatting color) {
        return renderAttributeWithTruncation(guiGraphics, name, attributes, attributeKey, defaultValue, format, x, y, color, false, 0.0);
    }

    private int renderAttributeWithTruncation(GuiGraphics guiGraphics, String name, CompoundTag attributes,
                                              String attributeKey, double defaultValue, String format,
                                              int x, int y, int color) {
        return renderAttributeWithTruncation(guiGraphics, name, attributes, attributeKey, defaultValue, format, x, y, color, false, 0.0);
    }

    private int renderAttributeWithTruncation(GuiGraphics guiGraphics, String name, CompoundTag attributes,
                                              String attributeKey, double defaultValue, String format,
                                              int x, int y, ChatFormatting color, boolean isPercentage) {
        return renderAttributeWithTruncation(guiGraphics, name, attributes, attributeKey, defaultValue, format, x, y, color, isPercentage, 0.0);
    }

    private int renderAttributeWithTruncation(GuiGraphics guiGraphics, String name, CompoundTag attributes,
                                              String attributeKey, double defaultValue, String format,
                                              int x, int y, int color, boolean isPercentage) {
        return renderAttributeWithTruncation(guiGraphics, name, attributes, attributeKey, defaultValue, format, x, y, color, isPercentage, 0.0);
    }

    private int renderAttributeWithTruncation(GuiGraphics guiGraphics, String name, CompoundTag attributes,
                                              String attributeKey, double defaultValue, String format,
                                              int x, int y, ChatFormatting color, boolean isPercentage, double baseOffset) {
        double value = attributes.contains(attributeKey) ? attributes.getDouble(attributeKey) : defaultValue;

        if (isPercentage) {
            if (baseOffset > 0) {
                value = (value - baseOffset) * 100.0;
            } else {
                value = value * 100.0;
            }
        }

        String formattedValue = String.format(format, value);

        int totalAvailableWidth = ATTRIBUTES_WIDTH - 4;
        int maxLabelWidth = LABEL_WIDTH;
        int maxValueWidth = totalAvailableWidth - VALUE_X_OFFSET;

        String displayName = truncateText(name, maxLabelWidth);
        String displayValue = truncateText(formattedValue, maxValueWidth);

        renderAttributeBackground(guiGraphics, x, y, ATTRIBUTES_WIDTH, attributeRowCounter % 2 == 1);

        Component labelComponent = Component.literal(displayName + ":").withStyle(ChatFormatting.WHITE);
        guiGraphics.drawString(font, labelComponent, x, y, LABEL_COLOR, true);

        int valueColor = getValueColor(value, isPercentage, attributeKey);
        Component valueComponent = Component.literal(displayValue).withStyle(color);
        guiGraphics.drawString(font, valueComponent, x + VALUE_X_OFFSET, y, valueColor, true);

        attributeRowCounter++;
        return y + LINE_HEIGHT;
    }

    private int renderAttributeWithTruncation(GuiGraphics guiGraphics, String name, CompoundTag attributes,
                                              String attributeKey, double defaultValue, String format,
                                              int x, int y, int color, boolean isPercentage, double baseOffset) {
        double value = attributes.contains(attributeKey) ? attributes.getDouble(attributeKey) : defaultValue;

        if (isPercentage) {
            if (baseOffset > 0) {
                value = (value - baseOffset) * 100.0;
            } else {
                value = value * 100.0;
            }
        }

        String formattedValue = String.format(format, value);

        int totalAvailableWidth = ATTRIBUTES_WIDTH - 4;
        int maxLabelWidth = LABEL_WIDTH;
        int maxValueWidth = totalAvailableWidth - VALUE_X_OFFSET;

        String displayName = truncateText(name, maxLabelWidth);
        String displayValue = truncateText(formattedValue, maxValueWidth);

        renderAttributeBackground(guiGraphics, x, y, ATTRIBUTES_WIDTH, attributeRowCounter % 2 == 1);

        Component labelComponent = Component.literal(displayName + ":").withStyle(ChatFormatting.WHITE);
        guiGraphics.drawString(font, labelComponent, x, y, LABEL_COLOR, true);

        int valueColor = getValueColor(value, isPercentage, attributeKey);
        Component valueComponent = Component.literal(displayValue).withColor(color);
        guiGraphics.drawString(font, valueComponent, x + VALUE_X_OFFSET, y, valueColor, true);

        attributeRowCounter++;
        return y + LINE_HEIGHT;
    }

    private String truncateText(String text, int maxWidth) {
        if (text == null || text.isEmpty()) return text;

        if (font.width(text) <= maxWidth) {
            return text;
        }

        String truncated = text;
        String ellipsis = "...";
        int ellipsisWidth = font.width(ellipsis);

        while (font.width(truncated) + ellipsisWidth > maxWidth && truncated.length() > 1) {
            truncated = truncated.substring(0, truncated.length() - 1);
        }

        return truncated + ellipsis;
    }

    private String capitalizeFirst(String str) {
        if (str == null || str.isEmpty()) return str;
        return str.substring(0, 1).toUpperCase() + str.substring(1);
    }

    private String extractSchoolName(String schoolId) {
        try {
            String[] parts = schoolId.split(":");
            if (parts.length > 1) {
                return parts[1];
            }
            return schoolId;
        } catch (Exception e) {
            return schoolId;
        }
    }

    public static void clearVirtualEntityCache() {
        virtualEntityCache.clear();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}