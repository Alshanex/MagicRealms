package net.alshanex.magic_realms.util.reputation;

import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Mixin-implemented extension on {@link net.minecraft.world.entity.raid.Raid} for tracking
 * raid-joined bandits, captured villager trade loot, and Eradicator participants.
 */
public interface IRaidExtension {
    Set<UUID> magic_realms$getRaidBandits();
    List<ItemStack> magic_realms$getCapturedVillagerLoot();
    Set<UUID> magic_realms$getEradicatorParticipants();
    boolean magic_realms$isRewardsGranted();
    void magic_realms$setRewardsGranted(boolean granted);
    void magic_realms$addTotalHealth(float extraHealth);
    ServerBossEvent magic_realms$getEradicatorRaidEvent();
    ServerBossEvent magic_realms$getVanillaRaidEvent();
    int magic_realms$getInitialVillagers();
    void magic_realms$setInitialVillagers(int count);
}
