package net.alshanex.magic_realms.item;

import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import io.redspace.ironsspellbooks.item.weapons.StaffItem;
import net.alshanex.magic_realms.MagicRealms;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.model.DefaultedItemGeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.function.Consumer;

public class MarcusDrumItem extends StaffItem implements GeoItem {
    private static final ResourceLocation MODEL = ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "geo/marcus_drum.geo.json");
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "textures/entity/marcus.png");
    private static final ResourceLocation ANIM = ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "animations/empty.animation.json");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public MarcusDrumItem() {
        super(new Properties()
                .stacksTo(1)
                .rarity(Rarity.EPIC)
                .attributes(createAttributes())
        );
    }

    private static ItemAttributeModifiers createAttributes() {
        return ItemAttributeModifiers.builder()
                .add(
                        AttributeRegistry.ICE_SPELL_POWER,
                        new AttributeModifier(ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "marcus_drum_ice_power"), 0.20, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                        EquipmentSlotGroup.MAINHAND
                )
                .add(
                        AttributeRegistry.BLOOD_SPELL_POWER,
                        new AttributeModifier(ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "marcus_drum_blood_power"), 0.20, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                        EquipmentSlotGroup.MAINHAND
                )
                .add(
                        AttributeRegistry.MAX_MANA,
                        new AttributeModifier(ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "marcus_drum_mana"), 150.0, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND
                )
                .add(
                        AttributeRegistry.CAST_TIME_REDUCTION,
                        new AttributeModifier(ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "marcus_drum_cast_time"), 0.15, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                        EquipmentSlotGroup.MAINHAND
                )
                .build();
    }

    @Override
    public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
        consumer.accept(new GeoRenderProvider() {
            private GeoItemRenderer<MarcusDrumItem> renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getGeoItemRenderer() {
                if (this.renderer == null) {
                    this.renderer = new GeoItemRenderer<>(new DefaultedItemGeoModel<>(
                            ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "marcus_drum")) {
                        @Override
                        public ResourceLocation getModelResource(MarcusDrumItem animatable) {
                            return MODEL;
                        }

                        @Override
                        public ResourceLocation getTextureResource(MarcusDrumItem animatable) {
                            return TEXTURE;
                        }

                        @Override
                        public ResourceLocation getAnimationResource(MarcusDrumItem animatable) {
                            return ANIM;
                        }
                    });
                }
                return this.renderer;
            }
        });
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
