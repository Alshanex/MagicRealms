package net.alshanex.magic_realms.registry;

import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.block.ChairBlockEntity;
import net.alshanex.magic_realms.block.GeoDecorBlockEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class MRBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, MagicRealms.MODID);

    public static final Supplier<BlockEntityType<ChairBlockEntity>> CHAIR = BLOCK_ENTITIES.register("chair",
            () -> BlockEntityType.Builder.of(ChairBlockEntity::new, MRBlocks.WOODEN_CHAIR.get()).build(null));

    public static final Supplier<BlockEntityType<GeoDecorBlockEntity>> ICE_PEDESTAL = BLOCK_ENTITIES.register("ice_pedestal",
            () -> BlockEntityType.Builder.of(
                    (pos, state) -> new GeoDecorBlockEntity(MRBlockEntities.ICE_PEDESTAL.get(), pos, state),
                    MRBlocks.ICE_PEDESTAL.get()).build(null));

    public static final Supplier<BlockEntityType<GeoDecorBlockEntity>> BLOOD_ALTAR = BLOCK_ENTITIES.register("blood_altar",
            () -> BlockEntityType.Builder.of(
                    (pos, state) -> new GeoDecorBlockEntity(MRBlockEntities.BLOOD_ALTAR.get(), pos, state),
                    MRBlocks.BLOOD_ALTAR.get()).build(null));

    public static final Supplier<BlockEntityType<GeoDecorBlockEntity>> ICE_TOMB = BLOCK_ENTITIES.register("ice_tomb",
            () -> BlockEntityType.Builder.of(
                    (pos, state) -> new GeoDecorBlockEntity(MRBlockEntities.ICE_TOMB.get(), pos, state),
                    MRBlocks.ICE_TOMB.get()).build(null));

    public static final Supplier<BlockEntityType<GeoDecorBlockEntity>> ICE_TOMB_WITH_HAT = BLOCK_ENTITIES.register("ice_tomb_with_hat",
            () -> BlockEntityType.Builder.of(
                    (pos, state) -> new GeoDecorBlockEntity(MRBlockEntities.ICE_TOMB_WITH_HAT.get(), pos, state),
                    MRBlocks.ICE_TOMB_WITH_HAT.get()).build(null));

    public static void register(IEventBus eventBus) {
        BLOCK_ENTITIES.register(eventBus);
    }
}