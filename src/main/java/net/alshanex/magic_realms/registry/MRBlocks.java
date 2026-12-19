package net.alshanex.magic_realms.registry;

import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.block.ChairBlock;
import net.alshanex.magic_realms.block.ChairBlockSimple;
import net.alshanex.magic_realms.block.IcePedestalBlock;
import net.alshanex.magic_realms.block.IceTombBlock;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class MRBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(BuiltInRegistries.BLOCK, MagicRealms.MODID);

    // Chair block
    public static final Supplier<Block> WOODEN_CHAIR = BLOCKS.register("wisewood_chair", () ->
            new ChairBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.0F, 3.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .randomTicks() // Enable random ticks for spawning
            ));

    public static final Supplier<Block> WOODEN_CHAIR_SIMPLE = BLOCKS.register("wisewood_chair_inert", () ->
            new ChairBlockSimple(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.0F, 3.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
            ));

    public static final Supplier<Block> ICE_PEDESTAL = BLOCKS.register("ice_pedestal", () ->
            new IcePedestalBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.ICE)
                    .strength(-1.0F, 3600000.0F)
                    .sound(SoundType.GLASS)
                    .noLootTable()
                    .noOcclusion()
            ));

    public static final Supplier<Block> BLOOD_ALTAR = BLOCKS.register("blood_altar", () ->
            new IcePedestalBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_RED)
                    .strength(2.5F, 6.0F)
                    .sound(SoundType.STONE)
                    .noOcclusion()
            ));

    public static final Supplier<Block> ICE_TOMB = BLOCKS.register("ice_tomb", () ->
            new IceTombBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.ICE)
                    .friction(0.98F)
                    .strength(-1.0F, 3600000.0F)
                    .sound(SoundType.GLASS)
                    .noLootTable()
                    .noOcclusion(),
                    false
            ));

    public static final Supplier<Block> ICE_TOMB_WITH_HAT = BLOCKS.register("ice_tomb_with_hat", () ->
            new IceTombBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.ICE)
                    .friction(0.98F)
                    .strength(-1.0F, 3600000.0F)
                    .sound(SoundType.GLASS)
                    .noLootTable()
                    .noOcclusion(),
                    true
            ));

    public static final Supplier<Block> RED_ICE = BLOCKS.register("red_ice", () ->
            new HalfTransparentBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_RED)
                    .friction(0.98F)
                    .strength(0.5F)
                    .sound(SoundType.GLASS)
                    .noOcclusion()
            ));

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
    }
}
