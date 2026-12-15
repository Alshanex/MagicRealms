package net.alshanex.magic_realms.item;

import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import io.redspace.ironsspellbooks.api.spells.IPresetSpellContainer;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import io.redspace.ironsspellbooks.item.armor.ExtendedArmorItem;
import io.redspace.ironsspellbooks.item.weapons.AttributeContainer;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.model.DefaultedItemGeoModel;
import software.bernie.geckolib.renderer.GeoArmorRenderer;
import software.bernie.geckolib.renderer.GeoItemRenderer;
import net.alshanex.magic_realms.MagicRealms;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import io.redspace.ironsspellbooks.item.armor.ExtendedArmorItem;
import io.redspace.ironsspellbooks.item.weapons.AttributeContainer;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.model.DefaultedItemGeoModel;
import software.bernie.geckolib.renderer.GeoArmorRenderer;
import software.bernie.geckolib.renderer.GeoItemRenderer;

import java.util.function.Consumer;

public class IlisiitsoqArmorItem extends ExtendedArmorItem implements IPresetSpellContainer {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "textures/entity/marcus.png");
    private static final ResourceLocation ANIM = ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "animations/empty.animation.json");

    public IlisiitsoqArmorItem(Type type) {
        super(
                MRArmorMaterials.ILISIITSOQ,
                type,
                new Properties().durability(type.getDurability(37)).rarity(Rarity.EPIC),
                new AttributeContainer(AttributeRegistry.MAX_MANA, 100, AttributeModifier.Operation.ADD_VALUE),
                new AttributeContainer(AttributeRegistry.ICE_SPELL_POWER, 0.08, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                new AttributeContainer(AttributeRegistry.BLOOD_SPELL_POWER, 0.08, AttributeModifier.Operation.ADD_MULTIPLIED_BASE)
        );
    }

    @Override
    public void initializeSpellContainer(ItemStack itemStack) {
        if (this.type == Type.CHESTPLATE && !ISpellContainer.isSpellContainer(itemStack)) {
            var spellContainer = ISpellContainer.create(1, true, true).mutableCopy();
            ISpellContainer.set(itemStack, spellContainer.toImmutable());
        }
    }

    @Override
    public GeoArmorRenderer<?> supplyRenderer() {
        ResourceLocation armorModel = ResourceLocation.fromNamespaceAndPath(
                MagicRealms.MODID, "geo/ilisiitsoq_" + this.type.getName() + ".geo.json");
        var geoModel = new DefaultedItemGeoModel<IlisiitsoqArmorItem>(
                ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "ilisiitsoq_" + this.type.getName())) {
            @Override
            public ResourceLocation getModelResource(IlisiitsoqArmorItem animatable) {
                return armorModel;
            }

            @Override
            public ResourceLocation getTextureResource(IlisiitsoqArmorItem animatable) {
                return TEXTURE;
            }

            @Override
            public ResourceLocation getAnimationResource(IlisiitsoqArmorItem animatable) {
                return ANIM;
            }
        };
        if (this.type == Type.BOOTS) {
            return new GeoArmorRenderer<>(geoModel) {
                @Override
                public software.bernie.geckolib.cache.object.GeoBone getLeftBootBone(software.bernie.geckolib.model.GeoModel<IlisiitsoqArmorItem> model) {
                    return model.getBone("armorLeftLeg").orElse(super.getLeftBootBone(model));
                }

                @Override
                public software.bernie.geckolib.cache.object.GeoBone getRightBootBone(software.bernie.geckolib.model.GeoModel<IlisiitsoqArmorItem> model) {
                    return model.getBone("armorRightLeg").orElse(super.getRightBootBone(model));
                }
            };
        }
        return new GeoArmorRenderer<>(geoModel);
    }

    @Override
    public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
        ResourceLocation itemModel = ResourceLocation.fromNamespaceAndPath(
                MagicRealms.MODID, "geo/ilisiitsoq_" + this.type.getName() + "_item.geo.json");

        consumer.accept(new GeoRenderProvider() {
            private GeoArmorRenderer<?> armorRenderer;
            private GeoItemRenderer<IlisiitsoqArmorItem> itemRenderer;

            @Override
            public <T extends LivingEntity> HumanoidModel<?> getGeoArmorRenderer(T livingEntity, ItemStack itemStack, EquipmentSlot equipmentSlot, HumanoidModel<T> original) {
                if (this.armorRenderer == null) {
                    this.armorRenderer = supplyRenderer();
                }
                return this.armorRenderer;
            }

            @Override
            public BlockEntityWithoutLevelRenderer getGeoItemRenderer() {
                if (this.itemRenderer == null) {
                    this.itemRenderer = new GeoItemRenderer<>(new DefaultedItemGeoModel<>(
                            ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "ilisiitsoq_" + IlisiitsoqArmorItem.this.type.getName())) {
                        @Override
                        public ResourceLocation getModelResource(IlisiitsoqArmorItem animatable) {
                            return itemModel;
                        }

                        @Override
                        public ResourceLocation getTextureResource(IlisiitsoqArmorItem animatable) {
                            return TEXTURE;
                        }

                        @Override
                        public ResourceLocation getAnimationResource(IlisiitsoqArmorItem animatable) {
                            return ANIM;
                        }
                    });
                }
                return this.itemRenderer;
            }
        });
    }
}
