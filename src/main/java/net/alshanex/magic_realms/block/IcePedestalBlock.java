package net.alshanex.magic_realms.block;

import com.mojang.serialization.MapCodec;
import net.alshanex.magic_realms.recipe.BloodAltarRecipe;
import net.alshanex.magic_realms.registry.MRBlockEntities;
import net.alshanex.magic_realms.registry.MRBlocks;
import net.alshanex.magic_realms.registry.MRRecipeRegistry;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

public class IcePedestalBlock extends BaseEntityBlock {
    public static final MapCodec<IcePedestalBlock> CODEC = simpleCodec(IcePedestalBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(0, 0, 0, 16, 3, 16),
            Block.box(4, 3, 4, 12, 10, 12),
            Block.box(0, 12, 0, 16, 16, 16)
    );

    public IcePedestalBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                            Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (!state.is(MRBlocks.BLOOD_ALTAR.get())) {
            return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
        }
        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }
        if (level.getBlockEntity(pos) instanceof GeoDecorBlockEntity pedestal) {
            if (!pedestal.getRitualItem().isEmpty()) {
                if (!pedestal.isRitualActive()) {
                    ItemStack result = pedestal.getRitualItem().copy();
                    pedestal.setRitualItem(ItemStack.EMPTY);
                    if (!player.getInventory().add(result)) {
                        player.drop(result, false);
                    }
                    level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.8f, 1.1f);
                }
                return ItemInteractionResult.SUCCESS;
            }
            var match = level.getRecipeManager().getRecipeFor(
                    MRRecipeRegistry.BLOOD_ALTAR_TYPE.get(),
                    new SingleRecipeInput(stack),
                    level
            );
            if (match.isPresent()) {
                BloodAltarRecipe recipe = match.get().value();
                int useCount = recipe.convertFullStack() ? stack.getCount() : 1;
                ItemStack inputStack = stack.copyWithCount(useCount);
                ItemStack baseResult = recipe.getResultItem(level.registryAccess());
                ItemStack outputStack = baseResult.copyWithCount(baseResult.getCount() * useCount);
                if (!player.getAbilities().instabuild) {
                    stack.shrink(useCount);
                }
                pedestal.startRitual(inputStack, outputStack);
                level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.9f, 0.85f);
                return ItemInteractionResult.SUCCESS;
            }
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && state.is(MRBlocks.BLOOD_ALTAR.get())
                && level.getBlockEntity(pos) instanceof GeoDecorBlockEntity pedestal
                && !pedestal.getRitualItem().isEmpty()) {
            Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, pedestal.getRitualItem());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        BlockEntityType<GeoDecorBlockEntity> type = state.is(MRBlocks.BLOOD_ALTAR.get())
                ? MRBlockEntities.BLOOD_ALTAR.get()
                : MRBlockEntities.ICE_PEDESTAL.get();
        return new GeoDecorBlockEntity(type, pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        BlockEntityType<GeoDecorBlockEntity> expected = state.is(MRBlocks.BLOOD_ALTAR.get())
                ? MRBlockEntities.BLOOD_ALTAR.get()
                : MRBlockEntities.ICE_PEDESTAL.get();
        return createTickerHelper(type, expected, GeoDecorBlockEntity::serverTick);
    }
}
