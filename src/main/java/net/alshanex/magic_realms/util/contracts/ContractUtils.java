package net.alshanex.magic_realms.util.contracts;

import net.alshanex.magic_realms.Config;
import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.data.ContractData;
import net.alshanex.magic_realms.data.PersonalityData;
import net.alshanex.magic_realms.entity.humans.AbstractMercenaryEntity;
import net.alshanex.magic_realms.entity.humans.IExclusiveMercenary;
import net.alshanex.magic_realms.events.ContractedMercenaryTracker;
import net.alshanex.magic_realms.registry.MRDataAttachments;
import net.alshanex.magic_realms.screens.ContractHumanInfoMenu;
import net.alshanex.magic_realms.screens.ContractInventoryMenu;
import net.alshanex.magic_realms.util.humans.mercenaries.EntityClass;
import net.alshanex.magic_realms.util.humans.mercenaries.EntitySnapshot;
import net.alshanex.magic_realms.util.humans.mercenaries.chat.MercenarySpeechHelper;
import net.alshanex.magic_realms.util.humans.mercenaries.personality_management.MercenaryRelationManager;
import net.alshanex.magic_realms.util.reputation.GodsReputationManager;
import net.alshanex.magic_realms.util.rpgdialogues.values.ContractRejectionValue;
import net.pixeldreamstudios.rpgdialogue.murmur.MurmurManager;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.pixeldreamstudios.rpgdialogue.dialogue.DialogueManager;

import javax.annotation.Nullable;
import net.alshanex.magic_realms.data.GodsReputationData;
import net.alshanex.magic_realms.entity.humans.AbstractMercenaryEntity;

public class ContractUtils {
    public static void handlePermanentContractCreation(Player player,
                                                       AbstractMercenaryEntity humanEntity,
                                                       ContractData contractData,
                                                       ItemStack heldItem) {

        Level level = humanEntity.level();

        if (contractData.hasActiveContract(level) && !contractData.isContractor(player.getUUID(), level)) {
            if (player instanceof ServerPlayer serverPlayer) {
                DialogueManager.open(serverPlayer, ResourceLocation.fromNamespaceAndPath("magic_realms", "mercenary_already_contract"), humanEntity);
            }
            return;
        }

        if (contractData.isPermanent() && contractData.isContractor(player.getUUID(), level)) {
            if (player instanceof ServerPlayer serverPlayer) {
                DialogueManager.open(serverPlayer, ResourceLocation.fromNamespaceAndPath("magic_realms", "mercenary_already_permanent"), humanEntity);
            }
            return;
        }

        if(!player.getAbilities().instabuild){
            if (!contractData.hasMinimumContractTime(player.getUUID(), level)) {
                if (player instanceof ServerPlayer serverPlayer) {
                    DialogueManager.open(serverPlayer, ResourceLocation.fromNamespaceAndPath("magic_realms", "minutes_until_permanent"), humanEntity);
                }
                return;
            }
        }

        boolean isUpgrade = contractData.hasActiveContract(level) && contractData.isContractor(player.getUUID(), level);
        if (!canEstablishOrRenewContract(player, humanEntity)) return;
        if (!isUpgrade && refuseIfAtContractLimit(player)) return;

        boolean success = contractData.trySetPermanentContract(player.getUUID(), level, player.getAbilities().instabuild);

        if (!success) {
            if (player instanceof ServerPlayer serverPlayer) {
                MutableComponent message = Component.translatable("ui.magic_realms.contract_failed");
                message = message.withStyle(ChatFormatting.RED);
                serverPlayer.connection.send(new ClientboundSetActionBarTextPacket(message));
            }
            return;
        }

        if (!isUpgrade) {
            humanEntity.setSummoner(player);
        }

        humanEntity.refreshDisplayName();
        ContractedMercenaryTracker.refresh(humanEntity);

        if (player instanceof ServerPlayer serverPlayer) {
            DialogueManager.open(serverPlayer, ResourceLocation.fromNamespaceAndPath("magic_realms", "contract_already_permanent"), humanEntity);
        }

        if (!player.getAbilities().instabuild) {
            heldItem.shrink(1);
        }
    }

    public static void handleTemporaryContractCreation(Player player,
                                                       AbstractMercenaryEntity humanEntity,
                                                       ContractData contractData,
                                                       ItemStack heldItem) {

        Level level = humanEntity.level();

        // Someone else already holds this mercenary's contract.
        if (contractData.hasActiveContract(level) && !contractData.isContractor(player.getUUID(), level)) {
            if (player instanceof ServerPlayer serverPlayer) {
                DialogueManager.open(serverPlayer, ResourceLocation.fromNamespaceAndPath("magic_realms", "mercenary_already_contract"), humanEntity);
            }
            return;
        }

        // Already permanently bound to this player — a temporary contract would be a downgrade.
        if (contractData.isPermanent() && contractData.isContractor(player.getUUID(), level)) {
            if (player instanceof ServerPlayer serverPlayer) {
                DialogueManager.open(serverPlayer, ResourceLocation.fromNamespaceAndPath("magic_realms", "contract_already_permanent"), humanEntity);
            }
            return;
        }

        boolean isRenewal = contractData.isContractor(player.getUUID(), level);
        if (!canEstablishOrRenewContract(player, humanEntity)) return;
        if (!isRenewal && refuseIfAtContractLimit(player)) return;

        boolean success;
        if (isRenewal) {
            success = contractData.renewContract(player.getUUID(), level);
        } else {
            success = contractData.trySetTemporaryContract(player.getUUID(), level);
            if (success) {
                humanEntity.setSummoner(player);
            }
        }

        if (!success) {
            if (player instanceof ServerPlayer serverPlayer) {
                MutableComponent message = Component.translatable("ui.magic_realms.contract_failed")
                        .withStyle(ChatFormatting.RED);
                serverPlayer.connection.send(new ClientboundSetActionBarTextPacket(message));
            }
            return;
        }

        humanEntity.refreshDisplayName();
        ContractedMercenaryTracker.refresh(humanEntity);

        if (player instanceof ServerPlayer serverPlayer) {
            ResourceLocation dialogue = isRenewal
                    ? ResourceLocation.fromNamespaceAndPath("magic_realms", "contract_extended")
                    : ResourceLocation.fromNamespaceAndPath("magic_realms", "contract_established");

            DialogueManager.open(serverPlayer, dialogue, humanEntity);
        }

        if (!player.getAbilities().instabuild) {
            heldItem.shrink(1);
        }
    }

    /**
     * Handle a "bare hands" right-click (no contract item, no food, no hell pass) on a mercenary.
     *
     * <p>Behavior depends on whether the player is the active contractor:
     * <ul>
     *     <li>Not the contractor + no active contract: send introduction message.</li>
     *     <li>Not the contractor + someone else holds the contract: refuse politely.</li>
     *     <li>Is the contractor + plain right-click: pick a random speech line from the mercenary's pool.</li>
     *     <li>Is the contractor + shift held: open the contract menu.</li>
     * </ul>
     */
    private static boolean canEstablishOrRenewContract(Player player, AbstractMercenaryEntity humanEntity) {
        if (!humanEntity.isContractable() || humanEntity.isInRaid()) {
            return false;
        }

        GodsReputationData.GodFaction mercFaction = humanEntity.getFaction();
        GodsReputationData.GodFaction playerFaction = GodsReputationManager.getFaction(player);

        if (!ExclusiveContractRequirements.isEradicatorExclusive(humanEntity)
                && mercFaction != GodsReputationData.GodFaction.NEUTRAL) {
            if (playerFaction != GodsReputationData.GodFaction.NEUTRAL && playerFaction != mercFaction) {
                String key = mercFaction == GodsReputationData.GodFaction.ERADICATORS
                        ? "message.magic_realms.contract.reject.player_faction.eradicators"
                        : "message.magic_realms.contract.reject.player_faction.preservationists";
                openContractRejectionDialogue(player, humanEntity, Component.translatable(key));
                return false;
            }
            for (AbstractMercenaryEntity other : player.level().getEntitiesOfClass(
                    AbstractMercenaryEntity.class,
                    player.getBoundingBox().inflate(128.0),
                    m -> m.isAlive() && player.getUUID().equals(m.getSummonerUUID()))) {
                GodsReputationData.GodFaction otherFaction = other.getFaction();
                if (otherFaction != GodsReputationData.GodFaction.NEUTRAL && otherFaction != mercFaction) {
                    String key = mercFaction == GodsReputationData.GodFaction.ERADICATORS
                            ? "message.magic_realms.contract.reject.opposed_mercs.eradicators"
                            : "message.magic_realms.contract.reject.opposed_mercs.preservationists";
                    openContractRejectionDialogue(player, humanEntity, Component.translatable(key));
                    return false;
                }
            }
        } else if (!ExclusiveContractRequirements.isEradicatorExclusive(humanEntity)
                && GodsReputationManager.isEnemyOfHumanity(player)) {
            openContractRejectionDialogue(player, humanEntity,
                    Component.translatable("message.magic_realms.reputation.mercenary_refuse_contract"));
            return false;
        }
        PersonalityData personality = humanEntity.getData(MRDataAttachments.PERSONALITY);
        if (personality != null && "pious".equals(personality.getArchetypeId()) && GodsReputationManager.isDistrusted(player)) {
            openContractRejectionDialogue(player, humanEntity,
                    Component.translatable("message.magic_realms.reputation.pious_refuse_contract"));
            return false;
        }
        if (MercenaryRelationManager.getRelation(humanEntity, player.getUUID()) <= -50) {
            openContractRejectionDialogue(player, humanEntity,
                    Component.translatable("message.magic_realms.relation.refuse_contract"));
            return false;
        }
        Component exclusiveLock = ExclusiveContractRequirements.checkRequirement(player, humanEntity);
        if (exclusiveLock != null) {
            openContractRejectionDialogue(player, humanEntity, exclusiveLock);
            return false;
        }
        return true;
    }

    private static void openContractRejectionDialogue(Player player, AbstractMercenaryEntity humanEntity, Component msg) {
        if (player instanceof ServerPlayer serverPlayer) {
            ContractRejectionValue.setPendingMessage(serverPlayer.getUUID(), msg);
            DialogueManager.open(serverPlayer, ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "mercenary_contract_rejected"), humanEntity);
        }
    }

    public static void handleContractInteraction(Player player,
                                                 AbstractMercenaryEntity humanEntity,
                                                 ContractData contractData) {

        Level level = humanEntity.level();

        if (!contractData.isContractor(player.getUUID(), level)) {
            if (contractData.hasActiveContract(level)) {
                if (player instanceof ServerPlayer serverPlayer) {

                    DialogueManager.open(serverPlayer, ResourceLocation.fromNamespaceAndPath("magic_realms", "mercenary_already_contract"), humanEntity);
                }
            } else {
                if (player instanceof ServerPlayer serverPlayer) {
                    sendIntroductionMessage(serverPlayer, humanEntity);
                }
            }
            return;
        }

        // From here on the player IS the contractor.

        // Plain right-click: speech line.
        if (!player.isShiftKeyDown()) {
            if (player instanceof ServerPlayer serverPlayer) {
                MercenarySpeechHelper.trySpeak(humanEntity, serverPlayer);
            }
            return;
        }

        if (humanEntity.isRemoved() || !humanEntity.isAlive()) {
            MagicRealms.LOGGER.warn("Attempted to open menu for removed/dead entity: {}", humanEntity.getEntityName());
            if (player instanceof ServerPlayer serverPlayer) {
                MutableComponent message = Component.literal("Entity is no longer available");
                message = message.withStyle(ChatFormatting.RED);
                serverPlayer.connection.send(new ClientboundSetActionBarTextPacket(message));
            }
            return;
        }

        EntitySnapshot snapshot = EntitySnapshot.fromEntity(humanEntity);

        humanEntity.setMenuState(true);

        player.openMenu(new ContractMenuProvider(snapshot, humanEntity), buf -> {
            CompoundTag snapshotNbt = snapshot.serialize();
            buf.writeNbt(snapshotNbt);
            buf.writeUUID(humanEntity.getUUID());
            buf.writeBoolean(humanEntity.isPatrolMode());
        });
    }

    public static void openAttributesScreen(Player player, AbstractMercenaryEntity entity) {
        if (player.level().isClientSide()) return;

        EntitySnapshot snapshot = EntitySnapshot.fromEntity(entity);
        entity.setMenuState(true);

        player.openMenu(new ContractMenuProvider(snapshot, entity), buf -> {
            CompoundTag snapshotNbt = snapshot.serialize();
            buf.writeNbt(snapshotNbt);
            buf.writeUUID(entity.getUUID());
            buf.writeBoolean(entity.isPatrolMode());
        });
    }

    public static void openInventoryScreen(Player player, AbstractMercenaryEntity entity) {
        if (player.level().isClientSide()) return;

        EntitySnapshot snapshot = EntitySnapshot.fromEntity(entity);
        entity.setMenuState(true);

        player.openMenu(new ContractInventoryMenuProvider(snapshot, entity), buf -> {
            CompoundTag snapshotNbt = snapshot.serialize();
            buf.writeNbt(snapshotNbt);
            buf.writeUUID(entity.getUUID());
            buf.writeBoolean(entity.isPatrolMode());
        });
    }

    private static void sendIntroductionMessage(ServerPlayer serverPlayer,
                                                AbstractMercenaryEntity humanEntity) {

        boolean isExclusive = humanEntity instanceof IExclusiveMercenary;

        ResourceLocation dialogue = isExclusive
                ? ResourceLocation.fromNamespaceAndPath("magic_realms", "exclusive_introduction_dialogues")
                : ResourceLocation.fromNamespaceAndPath("magic_realms", "introduction_dialogues");

        DialogueManager.open(serverPlayer, dialogue, humanEntity);
    }

    private static boolean refuseIfAtContractLimit(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer)) return false;
        if (!ContractedMercenaryTracker.hasReachedContractLimit(serverPlayer)) return false;

        MutableComponent message = Component.translatable("ui.magic_realms.contract_limit_reached", Config.maxContractedMercenaries)
                .withStyle(ChatFormatting.RED);
        serverPlayer.connection.send(new ClientboundSetActionBarTextPacket(message));
        return true;
    }

    private static class ContractMenuProvider implements MenuProvider {
        private final EntitySnapshot snapshot;
        private final AbstractMercenaryEntity entity;
        private final EntityType<? extends AbstractMercenaryEntity> entityType;

        public ContractMenuProvider(EntitySnapshot snapshot, AbstractMercenaryEntity entity) {
            this.snapshot = snapshot;
            this.entity = entity;
            this.entityType = entity != null ?
                    (EntityType<? extends AbstractMercenaryEntity>) entity.getType() :
                    (snapshot != null ? snapshot.entityType : null);
        }

        @Override
        public Component getDisplayName() {
            String starDisplay = "★".repeat(entity != null ? entity.getStarLevel() :
                    (snapshot != null ? snapshot.starLevel : 1));
            MutableComponent title = Component.translatable("gui.magic_realms.human_info.title");
            String entityName = entity != null ? entity.getEntityName() :
                    (snapshot != null ? snapshot.entityName : "Unknown");
            MutableComponent entityInfo = Component.literal(starDisplay + " " + entityName);
            entityInfo = entityInfo.withStyle(ChatFormatting.AQUA);

            return Component.literal(title.getString() + " - " + entityInfo.getString());
        }

        @Nullable
        @Override
        public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
            return new ContractHumanInfoMenu(containerId, playerInventory, snapshot, entity, entityType);
        }
    }

    private static class ContractInventoryMenuProvider implements MenuProvider {
        private final EntitySnapshot snapshot;
        private final AbstractMercenaryEntity entity;

        public ContractInventoryMenuProvider(EntitySnapshot snapshot, AbstractMercenaryEntity entity) {
            this.snapshot = snapshot;
            this.entity = entity;
        }

        @Override
        public Component getDisplayName() {
            String starDisplay = "★".repeat(entity != null ? entity.getStarLevel() : 1);
            MutableComponent title = Component.translatable("gui.magic_realms.human_info.title");
            String entityName = entity != null ?
                    entity.getEntityName() :
                    (snapshot != null ? snapshot.entityName : "Unknown");
            MutableComponent entityInfo = Component.literal(starDisplay + " " + entityName);
            entityInfo = entityInfo.withStyle(ChatFormatting.AQUA);
            return Component.literal(title.getString() + " - " + entityInfo.getString());
        }

        @Nullable
        @Override
        public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
            return new ContractInventoryMenu(containerId, playerInventory, snapshot, entity);
        }
    }

    // Convenience method for opening contract screen with any entity type
    public static void openContractScreen(Player player, AbstractMercenaryEntity entity) {
        if (player.level().isClientSide()) return;

        EntitySnapshot snapshot = EntitySnapshot.fromEntity(entity);
        entity.setMenuState(true);

        player.openMenu(new ContractMenuProvider(snapshot, entity), buf -> {
            CompoundTag snapshotNbt = snapshot.serialize();
            buf.writeNbt(snapshotNbt);
            buf.writeUUID(entity.getUUID());
            buf.writeBoolean(entity.isPatrolMode());
        });
    }

    // Method for opening screen from snapshot only (useful for client-side or when entity unavailable)
    public static void openContractScreenFromSnapshot(Player player, EntitySnapshot snapshot) {
        if (player.level().isClientSide()) return;

        player.openMenu(new MenuProvider() {
            @Override
            public Component getDisplayName() {
                String starDisplay = "★".repeat(snapshot.starLevel);
                MutableComponent title = Component.translatable("gui.magic_realms.human_info.title");
                MutableComponent entityInfo = Component.literal(starDisplay + " " + snapshot.entityName);
                entityInfo = entityInfo.withStyle(ChatFormatting.AQUA);
                return Component.literal(title.getString() + " - " + entityInfo.getString());
            }

            @Nullable
            @Override
            public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
                return new ContractHumanInfoMenu(containerId, playerInventory, snapshot);
            }
        }, buf -> {
            CompoundTag snapshotNbt = snapshot.serialize();
            buf.writeNbt(snapshotNbt);
            buf.writeUUID(snapshot.entityUUID);
            // No live entity available here, so we default to follow-mode. This entry point isn't reached by the normal interaction flow.
            buf.writeBoolean(false);
        });
    }
}