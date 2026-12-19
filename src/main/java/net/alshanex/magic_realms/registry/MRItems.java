package net.alshanex.magic_realms.registry;

import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import io.redspace.ironsspellbooks.api.registry.SpellDataRegistryHolder;
import io.redspace.ironsspellbooks.item.UniqueSpellBook;
import io.redspace.ironsspellbooks.item.weapons.AttributeContainer;
import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.item.*;
import net.alshanex.magic_realms.item.GeoDecorBlockItem;
import net.alshanex.magic_realms.item.lore.LoreArtifactItem;
import net.alshanex.magic_realms.item.lore.LostPageItem;
import net.alshanex.magic_realms.item.lore.LostPagesBookItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Supplier;

public class MRItems {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, MagicRealms.MODID);

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }

    public static final DeferredHolder<Item, TemporaryContractItem> CONTRACT_TEMPORARY =
            ITEMS.register("contract_temporary", () -> new TemporaryContractItem(
                    new Item.Properties().stacksTo(64)
            ));

    public static final DeferredHolder<Item, PermanentContractItem> CONTRACT_PERMANENT =
            ITEMS.register("contract_permanent", () -> new PermanentContractItem(
                    new Item.Properties()
                            .stacksTo(1)
                            .fireResistant()
                            .rarity(net.minecraft.world.item.Rarity.EPIC)
            ));

    public static final DeferredHolder<Item, HellPass> HELL_PASS =
            ITEMS.register("hell_pass", HellPass::new);

    public static final DeferredHolder<Item, Item> BLOOD_PACT =
            ITEMS.register("blood_pact", () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static final DeferredHolder<Item, PermanentBloodPact> PERMANENT_BLOOD_PACT =
            ITEMS.register("permanent_blood_pact", PermanentBloodPact::new);

    public static final Supplier<Item> WOODEN_CHAIR = ITEMS.register("wisewood_chair", () ->
            new BlockItem(MRBlocks.WOODEN_CHAIR.get(), new Item.Properties()) {
                @Override
                public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
                    tooltipComponents.add(Component.translatable("tooltip.magic_realms.wisewood_chair")
                            .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
                    super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
                }
            });

    public static final Supplier<Item> WOODEN_CHAIR_SIMPLE = ITEMS.register("wisewood_chair_inert", () ->
            new BlockItem(MRBlocks.WOODEN_CHAIR_SIMPLE.get(), new Item.Properties()){
                @Override
                public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
                    tooltipComponents.add(Component.translatable("tooltip.magic_realms.wisewood_chair_inert")
                            .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
                    super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
                }
            });

    public static final DeferredHolder<Item, SkinCustomizerItem> SKIN_CUSTOMIZER =
            ITEMS.register("skin_customizer", () -> new SkinCustomizerItem(
                    new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    public static final DeferredHolder<Item, Item> SLEEPING_PASS =
            ITEMS.register("sleeping_pass", () -> new Item(new Item.Properties()
                    .stacksTo(16)
                    .rarity(Rarity.UNCOMMON)
            ));

    public static final DeferredHolder<Item, FloatingArrowItem> FLOATING_ARROW_WEAPON =
            ITEMS.register("floating_arrow_weapon", () -> new FloatingArrowItem(
                    new Item.Properties()
                            .stacksTo(1)
                            .rarity(Rarity.EPIC)
            ));

    public static final DeferredHolder<Item, Item> MAGE_ENDERMAN_SPAWN_EGG =
            ITEMS.register(
                    "mage_enderman_spawn_egg",
                    properties -> new DeferredSpawnEggItem(
                            MREntityRegistry.WIZARD_ENDERMAN,
                            0x5A5A62,
                            0xA8A8B0,
                            new Item.Properties().stacksTo(64)
                    )
            );

    public static final DeferredHolder<Item, Item> MAGIC_CREEPER_SPAWN_EGG =
            ITEMS.register(
                    "magic_creeper_spawn_egg",
                    properties -> new DeferredSpawnEggItem(
                            MREntityRegistry.MAGIC_CREEPER,
                            0x4F9E5A,
                            0xB84DFF,
                            new Item.Properties().stacksTo(64)
                    )
            );

    public static final DeferredHolder<Item, Item> MAGIC_SLIME_SPAWN_EGG =
            ITEMS.register(
                    "magic_slime_spawn_egg",
                    properties -> new DeferredSpawnEggItem(
                            MREntityRegistry.MAGIC_SLIME,
                            0x4CBE9B,
                            0x9B5CFF,
                            new Item.Properties().stacksTo(64)
                    )
            );

    public static final DeferredHolder<Item, Item> HUMAN_MERCENARY_SPAWN_EGG =
            ITEMS.register(
                    "human_mercenary_spawn_egg",
                    properties -> new DeferredSpawnEggItem(
                            MREntityRegistry.HUMAN,
                            0x7A5A42,
                            0xB0B0B0,
                            new Item.Properties().stacksTo(64)
                    )
            );

    public static final DeferredHolder<Item, Item> TAVERNKEEPER_SPAWN_EGG =
            ITEMS.register(
                    "tavernkeeper_spawn_egg",
                    properties -> new DeferredSpawnEggItem(
                            MREntityRegistry.TAVERNKEEP,
                            0x8B5A2B,
                            0xE6B85C,
                            new Item.Properties().stacksTo(64)
                    )
            );

    public static final DeferredHolder<Item, Item> BANDIT_SPAWN_EGG =
            ITEMS.register(
                    "bandit_spawn_egg",
                    properties -> new DeferredSpawnEggItem(
                            MREntityRegistry.HOSTILE_HUMAN,
                            0x303035,
                            0x7A3030,
                            new Item.Properties().stacksTo(64)
                    )
            );

    public static final DeferredHolder<Item, Item> ZOMBIE_MAGE_SPAWN_EGG =
            ITEMS.register(
                    "zombie_mage_spawn_egg",
                    properties -> new DeferredSpawnEggItem(
                            MREntityRegistry.TIM,
                            0x54785A,
                            0x8B4DCC,
                            new Item.Properties().stacksTo(64)
                    )
            );

    public static final DeferredHolder<Item, ChimeraCatalystItem> CHIMERA_CATALYST =
            ITEMS.register("chimera_catalyst", () ->
                    new ChimeraCatalystItem(new Item.Properties())
            );

    public static final DeferredHolder<Item, LostPagesBookItem> LOST_PAGES_BOOK =
            ITEMS.register("lost_pages_book", () ->
                    new LostPagesBookItem(new Item.Properties().stacksTo(1))
            );

    public static final DeferredHolder<Item, LostPageItem> LOST_PAGE =
            ITEMS.register("lost_page", () ->
                    new LostPageItem(new Item.Properties().stacksTo(16))
            );

    public static final DeferredHolder<Item, LoreArtifactItem> ANCIENT_TABLET = ITEMS.register("ancient_tablet",
            () -> new LoreArtifactItem(new Item.Properties(), LoreArtifactItem.ArtifactType.WORLD_TABLET));

    public static final DeferredHolder<Item, LoreArtifactItem> RESONANCE_CRYSTAL = ITEMS.register("resonance_crystal",
            () -> new LoreArtifactItem(new Item.Properties(), LoreArtifactItem.ArtifactType.ORDER_CRYSTAL));

    public static final DeferredHolder<Item, MercenaryHornItem> MERCENARY_HORN =
            ITEMS.register("mercenary_horn", () -> new MercenaryHornItem(
                    new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    public static final Supplier<Item> ICE_PEDESTAL = ITEMS.register("ice_pedestal", () ->
            new GeoDecorBlockItem(MRBlocks.ICE_PEDESTAL.get(), new Item.Properties(),
                    "geo/ice_pedestal.geo.json", "textures/block/ice_pedestal.png", null,
                    "tooltip.magic_realms.ice_pedestal", net.minecraft.ChatFormatting.AQUA));

    public static final Supplier<Item> BLOOD_ALTAR = ITEMS.register("blood_altar", () ->
            new GeoDecorBlockItem(MRBlocks.BLOOD_ALTAR.get(), new Item.Properties().rarity(Rarity.EPIC),
                    "geo/ice_pedestal.geo.json", "textures/block/blood_altar.png", null,
                    "tooltip.magic_realms.blood_altar", net.minecraft.ChatFormatting.RED));

    public static final Supplier<Item> ICE_TOMB = ITEMS.register("ice_tomb", () ->
            new GeoDecorBlockItem(MRBlocks.ICE_TOMB.get(), new Item.Properties(),
                    "geo/ice_tomb.geo.json", "textures/block/ice_tomb_skeleton.png", "skeleton"));

    public static final Supplier<Item> ICE_TOMB_WITH_HAT = ITEMS.register("ice_tomb_with_hat", () ->
            new GeoDecorBlockItem(MRBlocks.ICE_TOMB_WITH_HAT.get(), new Item.Properties(),
                    "geo/ice_tomb_with_hat.geo.json", "textures/block/ice_tomb_hat.png", "hat"));

    public static final Supplier<Item> RED_ICE = ITEMS.register("red_ice", () ->
            new BlockItem(MRBlocks.RED_ICE.get(), new Item.Properties()));

    public static final DeferredHolder<Item, MarcusDrumItem> MARCUS_DRUM =
            ITEMS.register("marcus_drum", MarcusDrumItem::new);

    public static final DeferredHolder<Item, IlisiitsoqArmorItem> ILISIITSOQ_HELMET =
            ITEMS.register("ilisiitsoq_helmet", () -> new IlisiitsoqArmorItem(ArmorItem.Type.HELMET));

    public static final DeferredHolder<Item, IlisiitsoqArmorItem> ILISIITSOQ_CHESTPLATE =
            ITEMS.register("ilisiitsoq_chestplate", () -> new IlisiitsoqArmorItem(ArmorItem.Type.CHESTPLATE));

    public static final DeferredHolder<Item, IlisiitsoqArmorItem> ILISIITSOQ_LEGGINGS =
            ITEMS.register("ilisiitsoq_leggings", () -> new IlisiitsoqArmorItem(ArmorItem.Type.LEGGINGS));

    public static final DeferredHolder<Item, IlisiitsoqArmorItem> ILISIITSOQ_BOOTS =
            ITEMS.register("ilisiitsoq_boots", () -> new IlisiitsoqArmorItem(ArmorItem.Type.BOOTS));

    public static final DeferredHolder<Item, Item> DEN_KEY =
            ITEMS.register("den_key", () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static final DeferredHolder<Item, Item> MARCUS_SPELLBOOK =
            ITEMS.register("marcus_spellbook", MarcusSpellbookItem::new);
}
