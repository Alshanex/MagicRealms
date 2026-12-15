package net.alshanex.magic_realms.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Shared GeckoLib block entity for static decorative blocks (pedestals, tombs, etc.).
 * Also supports holding a MarcusSpellbookItem when used as the central altar lectern.
 */
public class GeoDecorBlockEntity extends BlockEntity implements GeoBlockEntity {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private ItemStack storedSpellbook = ItemStack.EMPTY;
    private boolean hasStoryBook = false;

    public GeoDecorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public ItemStack getStoredSpellbook() {
        return storedSpellbook;
    }

    public void setStoredSpellbook(ItemStack stack) {
        this.storedSpellbook = stack == null ? ItemStack.EMPTY : stack;
        setChanged();
        if (this.level != null && !this.level.isClientSide) {
            this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public boolean hasStoryBook() {
        return hasStoryBook;
    }

    public void setHasStoryBook(boolean hasStoryBook) {
        this.hasStoryBook = hasStoryBook;
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("HasSpellbook", !storedSpellbook.isEmpty());
        if (!storedSpellbook.isEmpty()) {
            tag.put("StoredSpellbook", storedSpellbook.save(registries));
        }
        tag.putBoolean("HasStoryBook", hasStoryBook);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.getBoolean("HasSpellbook") && tag.contains("StoredSpellbook")) {
            this.storedSpellbook = ItemStack.parseOptional(registries, tag.getCompound("StoredSpellbook"));
        } else {
            this.storedSpellbook = ItemStack.EMPTY;
        }
        this.hasStoryBook = tag.getBoolean("HasStoryBook");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        saveAdditional(tag, registries);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
