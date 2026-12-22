package net.alshanex.magic_realms.block;

import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.capabilities.magic.MagicManager;
import io.redspace.ironsspellbooks.particle.BlastwaveParticleOptions;
import io.redspace.ironsspellbooks.registries.SoundRegistry;
import io.redspace.ironsspellbooks.util.ParticleHelper;
import net.alshanex.magic_realms.registry.MRBlocks;
import net.alshanex.magic_realms.registry.MRItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;
import java.util.ArrayList;
import java.util.List;

/**
 * Shared GeckoLib block entity for static decorative blocks (pedestals, tombs, etc.).
 * Also supports holding a MarcusSpellbookItem when used as the central altar lectern.
 */
public class GeoDecorBlockEntity extends BlockEntity implements GeoBlockEntity {
    public static final int RITUAL_DURATION = 80;
    private static final DustParticleOptions BLOOD_DUST = new DustParticleOptions(new Vector3f(0.55f, 0.03f, 0.03f), 1.2f);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private ItemStack storedSpellbook = ItemStack.EMPTY;
    private boolean hasStoryBook = false;
    private ItemStack ritualItem = ItemStack.EMPTY;
    private ItemStack ritualResult = ItemStack.EMPTY;
    private int ritualTicks = 0;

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

    public ItemStack getRitualItem() {
        return ritualItem;
    }

    public void setRitualItem(ItemStack stack) {
        this.ritualItem = stack == null ? ItemStack.EMPTY : stack;
        setChanged();
        if (this.level != null && !this.level.isClientSide) {
            this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public int getRitualTicks() {
        return ritualTicks;
    }

    public boolean isRitualActive() {
        return ritualTicks > 0;
    }

    public void startRitual(ItemStack input, ItemStack result) {
        this.ritualItem = input;
        this.ritualResult = result;
        this.ritualTicks = RITUAL_DURATION;
        setChanged();
        if (this.level != null && !this.level.isClientSide) {
            this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public void startBloodPactRitual() {
        startRitual(new ItemStack(MRItems.CONTRACT_PERMANENT.get()), new ItemStack(MRItems.BLOOD_PACT.get()));
    }

    public void startBloodArrowRitual(int count) {
        startRitual(new ItemStack(Items.ARROW, count), new ItemStack(MRItems.BLOOD_ARROW.get(), count));
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, GeoDecorBlockEntity be) {
        if (be.ritualTicks <= 0 || !(level instanceof ServerLevel sl)) return;

        be.ritualTicks--;
        double tx = pos.getX() + 0.5;
        double ty = pos.getY() + 1.35;
        double tz = pos.getZ() + 0.5;

        if (be.ritualTicks % 2 == 0) {
            List<BlockPos> redIceBlocks = new ArrayList<>();
            for (BlockPos scan : BlockPos.betweenClosed(pos.offset(-10, -4, -10), pos.offset(10, 2, 10))) {
                if (sl.getBlockState(scan).is(MRBlocks.RED_ICE.get())) {
                    redIceBlocks.add(scan.immutable());
                }
            }
            if (!redIceBlocks.isEmpty()) {
                int streams = Math.min(8, redIceBlocks.size());
                for (int i = 0; i < streams; i++) {
                    BlockPos src = redIceBlocks.get(sl.random.nextInt(redIceBlocks.size()));
                    double sx = src.getX() + 0.5;
                    double sy = src.getY() + 1.05;
                    double sz = src.getZ() + 0.5;
                    for (int step = 0; step <= 4; step++) {
                        double t = (step + sl.random.nextDouble() * 0.2) / 4.0;
                        double px = sx + (tx - sx) * t;
                        double py = sy + (ty - sy) * t + Math.sin(t * Math.PI) * 0.9;
                        double pz = sz + (tz - sz) * t;
                        sl.sendParticles(BLOOD_DUST, px, py, pz, 1, 0.04, 0.04, 0.04, 0.01);
                    }
                }
            }
            MagicManager.spawnParticles(sl, ParticleHelper.BLOOD, tx, ty, tz, 4, 0.22, 0.22, 0.22, 0.03, false);
        }

        if (be.ritualTicks > 0 && be.ritualTicks % 20 == 0) {
            float pitch = 1.0f + (1.0f - (float) be.ritualTicks / RITUAL_DURATION) * 0.4f;
            sl.playSound(null, pos, SoundRegistry.HEARTSTOP_CAST.get(), SoundSource.BLOCKS, 0.8f, pitch);
        }

        if (be.ritualTicks == 0) {
            be.ritualItem = be.ritualResult.isEmpty()
                    ? new ItemStack(MRItems.BLOOD_PACT.get())
                    : be.ritualResult.copy();
            be.ritualResult = ItemStack.EMPTY;
            MagicManager.spawnParticles(sl, new BlastwaveParticleOptions(SchoolRegistry.BLOOD.get().getTargetingColor(), 3.5f),
                    tx, ty, tz, 1, 0, 0, 0, 0, true);
            MagicManager.spawnParticles(sl, ParticleHelper.BLOOD, tx, ty, tz, 45, 0.35, 0.35, 0.35, 0.14, false);
            sl.playSound(null, pos, SoundRegistry.BLOOD_EXPLOSION.get(), SoundSource.BLOCKS, 1.2f, 0.85f);
            sl.playSound(null, pos, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1.0f, 0.9f);
            be.setChanged();
            sl.sendBlockUpdated(pos, state, state, 3);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("HasSpellbook", !storedSpellbook.isEmpty());
        if (!storedSpellbook.isEmpty()) {
            tag.put("StoredSpellbook", storedSpellbook.save(registries));
        }
        tag.putBoolean("HasStoryBook", hasStoryBook);
        tag.putBoolean("HasRitualItem", !ritualItem.isEmpty());
        if (!ritualItem.isEmpty()) {
            tag.put("RitualItem", ritualItem.save(registries));
        }
        if (!ritualResult.isEmpty()) {
            tag.put("RitualResult", ritualResult.save(registries));
        }
        tag.putInt("RitualTicks", ritualTicks);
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
        if (tag.getBoolean("HasRitualItem") && tag.contains("RitualItem")) {
            this.ritualItem = ItemStack.parseOptional(registries, tag.getCompound("RitualItem"));
        } else {
            this.ritualItem = ItemStack.EMPTY;
        }
        if (tag.contains("RitualResult")) {
            this.ritualResult = ItemStack.parseOptional(registries, tag.getCompound("RitualResult"));
        } else {
            this.ritualResult = ItemStack.EMPTY;
        }
        this.ritualTicks = tag.getInt("RitualTicks");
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
