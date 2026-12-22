package net.alshanex.magic_realms.mixin;

import net.alshanex.magic_realms.util.reputation.IRaidExtension;
import net.alshanex.magic_realms.util.reputation.RaidManagerHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Mixin(Raid.class)
public class RaidMixin implements IRaidExtension {

    @Shadow @Final private ServerLevel level;
    @Shadow @Final private ServerBossEvent raidEvent;
    @Shadow private float totalHealth;
    @Shadow private int groupsSpawned;

    @Unique private Set<UUID> magic_realms$raidBandits;
    @Unique private List<ItemStack> magic_realms$capturedLoot;
    @Unique private Set<UUID> magic_realms$eradicatorParticipants;
    @Unique private boolean magic_realms$rewardsGranted = false;
    @Unique private int magic_realms$initialVillagers = 0;
    @Unique private ServerBossEvent magic_realms$eradicatorRaidEvent;

    @Override
    public Set<UUID> magic_realms$getRaidBandits() {
        if (magic_realms$raidBandits == null) {
            magic_realms$raidBandits = new HashSet<>();
        }
        return magic_realms$raidBandits;
    }

    @Override
    public List<ItemStack> magic_realms$getCapturedVillagerLoot() {
        if (magic_realms$capturedLoot == null) {
            magic_realms$capturedLoot = new ArrayList<>();
        }
        return magic_realms$capturedLoot;
    }

    @Override
    public Set<UUID> magic_realms$getEradicatorParticipants() {
        if (magic_realms$eradicatorParticipants == null) {
            magic_realms$eradicatorParticipants = new HashSet<>();
        }
        return magic_realms$eradicatorParticipants;
    }

    @Override
    public boolean magic_realms$isRewardsGranted() {
        return magic_realms$rewardsGranted;
    }

    @Override
    public void magic_realms$setRewardsGranted(boolean granted) {
        magic_realms$rewardsGranted = granted;
    }

    @Override
    public void magic_realms$addTotalHealth(float extraHealth) {
        this.totalHealth += extraHealth;
    }

    @Override
    public ServerBossEvent magic_realms$getEradicatorRaidEvent() {
        if (magic_realms$eradicatorRaidEvent == null) {
            magic_realms$eradicatorRaidEvent = new ServerBossEvent(
                    Component.translatable("message.magic_realms.raid.eradicator_bar", 0),
                    BossEvent.BossBarColor.RED,
                    BossEvent.BossBarOverlay.PROGRESS
            );
        }
        return magic_realms$eradicatorRaidEvent;
    }

    @Override
    public ServerBossEvent magic_realms$getVanillaRaidEvent() {
        return this.raidEvent;
    }

    @Override
    public int magic_realms$getInitialVillagers() {
        return magic_realms$initialVillagers;
    }

    @Override
    public void magic_realms$setInitialVillagers(int count) {
        magic_realms$initialVillagers = count;
    }

    @Inject(method = "spawnGroup", at = @At("TAIL"))
    private void magic_realms$onSpawnGroup(BlockPos pos, CallbackInfo ci) {
        RaidManagerHelper.onWaveSpawn((Raid) (Object) this, this.level, pos, this.groupsSpawned);
    }

    @Inject(method = "getTotalRaidersAlive", at = @At("RETURN"), cancellable = true)
    private void magic_realms$onGetTotalRaidersAlive(CallbackInfoReturnable<Integer> cir) {
        int extra = RaidManagerHelper.countAliveBandits((Raid) (Object) this, this.level);
        if (extra > 0) {
            cir.setReturnValue(cir.getReturnValue() + extra);
        }
    }

    @Inject(method = "getHealthOfLivingRaiders", at = @At("RETURN"), cancellable = true)
    private void magic_realms$onGetHealthOfLivingRaiders(CallbackInfoReturnable<Float> cir) {
        float extra = RaidManagerHelper.sumAliveBanditHealth((Raid) (Object) this, this.level);
        if (extra > 0.0f) {
            cir.setReturnValue(cir.getReturnValue() + extra);
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void magic_realms$onTick(CallbackInfo ci) {
        RaidManagerHelper.onRaidTick((Raid) (Object) this, this.level);
    }

    @Inject(method = "updatePlayers", at = @At("TAIL"))
    private void magic_realms$onUpdatePlayers(CallbackInfo ci) {
        RaidManagerHelper.syncBossBarPlayers((Raid) (Object) this, this.level);
    }

    @Inject(method = "stop", at = @At("TAIL"))
    private void magic_realms$onStop(CallbackInfo ci) {
        magic_realms$getEradicatorRaidEvent().removeAllPlayers();
    }

    @Inject(method = "save", at = @At("RETURN"))
    private void magic_realms$onSave(CompoundTag compound, CallbackInfoReturnable<CompoundTag> cir) {
        ListTag banditList = new ListTag();
        for (UUID id : magic_realms$getRaidBandits()) {
            banditList.add(NbtUtils.createUUID(id));
        }
        compound.put("MagicRealmsRaidBandits", banditList);

        ListTag lootList = new ListTag();
        for (ItemStack stack : magic_realms$getCapturedVillagerLoot()) {
            if (!stack.isEmpty()) {
                ItemStack.CODEC.encodeStart(this.level.registryAccess().createSerializationContext(NbtOps.INSTANCE), stack)
                        .result().ifPresent(lootList::add);
            }
        }
        compound.put("MagicRealmsRaidLoot", lootList);
        compound.putBoolean("MagicRealmsRewardsGranted", magic_realms$rewardsGranted);
        compound.putInt("MagicRealmsInitialVillagers", magic_realms$initialVillagers);
    }

    @Inject(method = "<init>(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/nbt/CompoundTag;)V", at = @At("TAIL"))
    private void magic_realms$onLoad(ServerLevel level, CompoundTag compound, CallbackInfo ci) {
        if (compound.contains("MagicRealmsRaidBandits", Tag.TAG_LIST)) {
            ListTag banditList = compound.getList("MagicRealmsRaidBandits", Tag.TAG_INT_ARRAY);
            for (int i = 0; i < banditList.size(); i++) {
                magic_realms$getRaidBandits().add(UUIDUtil.uuidFromIntArray(banditList.getIntArray(i)));
            }
        }
        if (compound.contains("MagicRealmsRaidLoot", Tag.TAG_LIST)) {
            ListTag lootList = compound.getList("MagicRealmsRaidLoot", Tag.TAG_COMPOUND);
            for (int i = 0; i < lootList.size(); i++) {
                ItemStack.CODEC.parse(level.registryAccess().createSerializationContext(NbtOps.INSTANCE), lootList.getCompound(i))
                        .result().ifPresent(magic_realms$getCapturedVillagerLoot()::add);
            }
        }
        magic_realms$rewardsGranted = compound.getBoolean("MagicRealmsRewardsGranted");
        magic_realms$initialVillagers = compound.getInt("MagicRealmsInitialVillagers");
    }
}
