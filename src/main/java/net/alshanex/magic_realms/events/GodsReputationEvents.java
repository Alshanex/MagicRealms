package net.alshanex.magic_realms.events;

import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.entity.chimera.ChimeraEntity;
import net.alshanex.magic_realms.entity.humans.AbstractMercenaryEntity;
import net.alshanex.magic_realms.entity.humans.HostileRandomHumanEntity;
import net.alshanex.magic_realms.entity.marcus.MarcusEntity;
import net.alshanex.magic_realms.entity.marcus.MarcusIceCloneEntity;
import net.alshanex.magic_realms.data.GodsReputationData;
import net.alshanex.magic_realms.entity.tavernkeep.TavernKeeperEntity;
import net.alshanex.magic_realms.util.reputation.GodsReputationManager;
import net.alshanex.magic_realms.util.reputation.RaidManagerHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingConversionEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.List;

/**
 * Handles player actions that shift two-faction Gods Reputation (Preservationists vs. Eradicators)
 * and villager reactions to the player's standing.
 */
@EventBusSubscriber(modid = MagicRealms.MODID, bus = EventBusSubscriber.Bus.GAME)
public class GodsReputationEvents {

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel serverLevel)) return;

        // Killing Marcus Thorpan gives no reputation on any side (tombs substory grants Preservationist rep instead).
        if (victim instanceof MarcusEntity) {
            return;
        }

        // Capture trade offers of villagers killed during an active raid for Eradicator spoils.
        if (victim instanceof Villager deadVillager) {
            Raid activeRaid = serverLevel.getRaidAt(deadVillager.blockPosition());
            if (activeRaid != null && !activeRaid.isStopped()) {
                RaidManagerHelper.recordVillagerLoot(activeRaid, deadVillager);
            }
        }

        Entity attacker = event.getSource().getEntity();
        ServerPlayer killer = null;
        boolean directPlayerKill = false;
        if (attacker instanceof ServerPlayer sp) {
            killer = sp;
            directPlayerKill = true;
        } else if (attacker instanceof AbstractMercenaryEntity merc && merc.getSummoner() instanceof ServerPlayer sp) {
            killer = sp;
        }

        if (killer == null) return;

        // Actions against humanity (only penalize direct player kills or non-hostile human kills)
        if (directPlayerKill) {
            if (victim instanceof TavernKeeperEntity) {
                GodsReputationManager.shiftReputation(killer, -25, null);
                return;
            }
            if (victim instanceof Villager) {
                GodsReputationManager.shiftReputation(killer, -8, null);
                return;
            }
            if (victim instanceof WanderingTrader) {
                GodsReputationManager.shiftReputation(killer, -6, null);
                return;
            }
            if (victim instanceof IronGolem) {
                GodsReputationManager.shiftReputation(killer, -5, null);
                return;
            }
            if (victim instanceof AbstractMercenaryEntity && !(victim instanceof HostileRandomHumanEntity)) {
                GodsReputationManager.shiftReputation(killer, -12, null);
                return;
            }
        }

        // Actions preserving humanity
        if (victim instanceof WitherBoss || victim instanceof EnderDragon) {
            GodsReputationManager.shiftReputation(killer, 15, null);
        } else if (victim instanceof Raider) {
            GodsReputationManager.shiftReputation(killer, 3, null);
        } else if (victim instanceof HostileRandomHumanEntity bandit) {
            if (bandit.getSummonerUUID() == null) {
                GodsReputationManager.shiftReputation(killer, bandit.isInRaid() ? 3 : 2, null);
            }
        } else if (victim instanceof Monster
                && !(victim instanceof Warden)
                && !(victim instanceof MarcusIceCloneEntity)
                && !(victim instanceof ChimeraEntity)) {
            if (victim.getMaxHealth() >= 40.0f) {
                GodsReputationManager.shiftReputation(killer, 2, null);
            } else {
                GodsReputationManager.recordRegularMonsterKill(killer);
            }
        }
    }

    @SubscribeEvent
    public static void onZombieVillagerCured(LivingConversionEvent.Post event) {
        if (!(event.getEntity() instanceof ZombieVillager) || !(event.getOutcome() instanceof Villager villager)) {
            return;
        }
        if (!(villager.level() instanceof ServerLevel serverLevel)) return;

        ServerPlayer nearest = serverLevel.getNearestPlayer(villager, 16.0) instanceof ServerPlayer sp ? sp : null;
        if (nearest != null) {
            GodsReputationManager.shiftReputation(nearest, 8, null);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onVillagerInteract(PlayerInteractEvent.EntityInteract event) {
        if (handleVillagerInteract(event.getTarget(), event.getEntity(), event.getHand() == InteractionHand.MAIN_HAND)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onVillagerInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (handleVillagerInteract(event.getTarget(), event.getEntity(), event.getHand() == InteractionHand.MAIN_HAND)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
        }
    }

    private static boolean handleVillagerInteract(Entity target, Player player, boolean mainHand) {
        if (!(target instanceof AbstractVillager villager)) return false;

        int rep = GodsReputationManager.getReputation(player);
        if (rep <= -20) {
            if (player instanceof ServerPlayer serverPlayer && mainHand) {
                villager.playSound(SoundEvents.VILLAGER_NO, 1.0f, 0.9f);
                if (villager instanceof Villager v) {
                    v.getGossips().add(serverPlayer.getUUID(), GossipType.MINOR_NEGATIVE, 20);
                }
                serverPlayer.connection.send(new ClientboundSetActionBarTextPacket(
                        Component.translatable("message.magic_realms.reputation.villager_refuse").withStyle(ChatFormatting.RED)
                ));

                // Nearby Iron Golems defend humanity against an Eradicator Champion.
                if (rep <= -60 && !serverPlayer.isCreative() && !serverPlayer.isSpectator()) {
                    AABB box = villager.getBoundingBox().inflate(24.0);
                    List<IronGolem> golems = villager.level().getEntitiesOfClass(IronGolem.class, box);
                    for (IronGolem golem : golems) {
                        if (golem.getTarget() == null) {
                            golem.setTarget(serverPlayer);
                        }
                    }
                }
            }
            return true;
        }

        if (rep >= 60 && player instanceof ServerPlayer serverPlayer && mainHand && villager instanceof Villager v) {
            v.getGossips().add(serverPlayer.getUUID(), GossipType.MINOR_POSITIVE, 20);
        }
        return false;
    }

    @SubscribeEvent
    public static void onLivingChangeTarget(LivingChangeTargetEvent event) {
        if (!(event.getEntity() instanceof Mob mob)) return;
        LivingEntity newTarget = event.getNewAboutToBeSetTarget();

        if (mob instanceof Raider && newTarget instanceof HostileRandomHumanEntity bandit && bandit.isInRaid()) {
            if (mob.getLastHurtByMob() != bandit) {
                event.setCanceled(true);
            }
            return;
        }

        if (!(newTarget instanceof Player player)) return;

        boolean isEradicatorAlly = mob instanceof Raider
                || mob instanceof Vex
                || (mob instanceof HostileRandomHumanEntity bandit && bandit.isContractable());
        if (!isEradicatorAlly) return;

        if (GodsReputationManager.getReputation(player) <= -20 && mob.getLastHurtByMob() != player) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onHeroOfTheVillageEffect(MobEffectEvent.Applicable event) {
        if (event.getEffectInstance().getEffect().equals(MobEffects.HERO_OF_THE_VILLAGE)
                && event.getEntity() instanceof Player player
                && GodsReputationManager.getFaction(player) == GodsReputationData.GodFaction.ERADICATORS) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        }
    }

    @SubscribeEvent
    public static void onOminousBannerUse(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();
        if (!stack.is(Items.WHITE_BANNER)) return;
        if (!GodsReputationManager.isEnemyOfHumanity(player)) return;

        ItemStack ominousBanner = Raid.getLeaderBannerInstance(player.registryAccess().lookupOrThrow(Registries.BANNER_PATTERN));
        if (!ItemStack.isSameItemSameComponents(stack, ominousBanner)) return;

        if (player.getCooldowns().isOnCooldown(stack.getItem())) return;

        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.addEffect(new MobEffectInstance(MobEffects.BAD_OMEN, 12000, 0, false, true, true));
            serverPlayer.level().playSound(null, serverPlayer.getX(), serverPlayer.getY(), serverPlayer.getZ(),
                    SoundEvents.EVOKER_CELEBRATE, SoundSource.PLAYERS, 1.4f, 0.85f);
            serverPlayer.level().playSound(null, serverPlayer.getX(), serverPlayer.getY(), serverPlayer.getZ(),
                    SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(2).value(), SoundSource.PLAYERS, 2.0f, 0.8f);
            serverPlayer.getCooldowns().addCooldown(stack.getItem(), 200);
        }
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }
}
