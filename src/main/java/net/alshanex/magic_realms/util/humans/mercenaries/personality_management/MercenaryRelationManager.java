package net.alshanex.magic_realms.util.humans.mercenaries.personality_management;

import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.data.MercenaryRelationData;
import net.alshanex.magic_realms.data.PersonalityData;
import net.alshanex.magic_realms.entity.humans.AbstractMercenaryEntity;
import net.alshanex.magic_realms.registry.MRDataAttachments;
import net.alshanex.magic_realms.util.ModTags;
import net.alshanex.magic_realms.util.humans.combat.CombatClass;
import net.alshanex.magic_realms.util.reputation.GodsReputationManager;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.pixeldreamstudios.rpgdialogue.dialogue.DialogueManager;
import net.pixeldreamstudios.rpgdialogue.murmur.MurmurManager;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Manages per-mercenary player relations driven by each mercenary's {@link PersonalityData}
 * (archetype, hobby, and quirks), including gift preferences, dialogue interactions, and bond morale buffs.
 */
public final class MercenaryRelationManager {

    private static final long GIFT_COOLDOWN_TICKS = 20L * 180;
    private static final long SOCIAL_COOLDOWN_TICKS = 20L * 180;
    private static final Map<UUID, String> LAST_LINE_KEY = new HashMap<>();
    private static final Map<String, String> LAST_INTERACTION_TYPE = new HashMap<>();
    private static final Map<String, Component> PENDING_DIALOGUE_RESPONSES = new HashMap<>();
    private static final ResourceLocation INTERACT_RESPONSE_DIALOGUE =
            ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "mercenary_interact_response");
    private static final ResourceLocation BOND_SPELL_POWER_ID =
            ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "bond_spell_power");
    private static final ResourceLocation BOND_COOLDOWN_ID =
            ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "bond_cooldown_reduction");
    private static final ResourceLocation BOND_ATTACK_SPEED_ID =
            ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "bond_attack_speed");

    private enum GiftReaction {
        EXCLUSIVE_LOVED(18),
        LOVED(10),
        LIKED(5),
        NEUTRAL(2),
        DISLIKED(-6);

        final int delta;

        GiftReaction(int delta) {
            this.delta = delta;
        }
    }

    public static boolean isExclusiveSignatureGift(net.minecraft.world.entity.Entity merc, ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (merc instanceof net.alshanex.magic_realms.entity.humans.exclusive.catas.CatasEntity) {
            return stack.is(Items.PUMPKIN_PIE);
        }
        return false;
    }

    private MercenaryRelationManager() {}

    public static MercenaryRelationData getData(AbstractMercenaryEntity merc) {
        return merc.getData(MRDataAttachments.MERCENARY_RELATION);
    }

    public static int getRelation(AbstractMercenaryEntity merc, UUID playerId) {
        return getData(merc).getRelation(playerId);
    }

    public static MercenaryRelationData.RelationTier getTier(AbstractMercenaryEntity merc, UUID playerId) {
        return getData(merc).getTier(playerId);
    }

    public static int shiftRelation(AbstractMercenaryEntity merc, ServerPlayer player, int delta, boolean notify) {
        if (delta == 0) return 0;
        MercenaryRelationData data = getData(merc).copy();
        MercenaryRelationData.RelationTier oldTier = data.getTier(player.getUUID());
        int actual = data.shiftRelation(player.getUUID(), delta);
        MercenaryRelationData.RelationTier newTier = data.getTier(player.getUUID());
        merc.setData(MRDataAttachments.MERCENARY_RELATION, data);

        if (actual != 0 && notify && oldTier != newTier) {
            ChatFormatting color = newTier.ordinal() >= MercenaryRelationData.RelationTier.FRIENDLY.ordinal()
                    ? ChatFormatting.GREEN : ChatFormatting.RED;
            Component tierName = Component.translatable(newTier.getTranslationKey()).withStyle(color);
            player.sendSystemMessage(Component.translatable("message.magic_realms.relation.tier_changed",
                    merc.getDisplayName(), tierName));
        }
        return actual;
    }

    public static boolean isGiftCandidate(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (stack.has(DataComponents.FOOD)) return true;
        Item item = stack.getItem();
        return item == Items.BOOK || item == Items.WRITABLE_BOOK || item == Items.WRITTEN_BOOK
                || item == Items.ENCHANTED_BOOK || item == Items.PAPER
                || item == Items.EMERALD || item == Items.GOLD_INGOT || item == Items.GOLD_NUGGET || item == Items.DIAMOND
                || item == Items.AMETHYST_SHARD || item == Items.SPYGLASS || item == Items.GLOWSTONE_DUST
                || item == Items.ENDER_PEARL || item == Items.FISHING_ROD || item == Items.NAUTILUS_SHELL
                || item == Items.NOTE_BLOCK || item == Items.BELL || item == Items.TOTEM_OF_UNDYING
                || item == Items.HONEY_BOTTLE || item == Items.WHEAT || stack.is(ItemTags.CANDLES)
                || stack.has(DataComponents.JUKEBOX_PLAYABLE);
    }

    public static boolean tryGiveGift(AbstractMercenaryEntity merc, ServerPlayer player, ItemStack stack) {
        if (!isGiftCandidate(stack)) return false;

        long now = merc.level().getGameTime();
        MercenaryRelationData data = getData(merc);
        if ((now - data.getLastGiftTick(player.getUUID())) < GIFT_COOLDOWN_TICKS) {
            MurmurManager.speak(merc, Component.translatable("message.magic_realms.relation.gift_cooldown"), MurmurManager.EARSHOT);
            return true;
        }

        GiftReaction reaction = evaluateGift(merc, stack);
        MercenaryRelationData updated = data.copy();
        updated.setLastGiftTick(player.getUUID(), now);
        merc.setData(MRDataAttachments.MERCENARY_RELATION, updated);

        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }

        shiftRelation(merc, player, reaction.delta, true);

        if (merc.level() instanceof ServerLevel serverLevel) {
            var particle = reaction == GiftReaction.DISLIKED ? ParticleTypes.ANGRY_VILLAGER : ParticleTypes.HEART;
            serverLevel.sendParticles(particle, merc.getX(), merc.getY() + 1.6, merc.getZ(),
                    reaction == GiftReaction.EXCLUSIVE_LOVED ? 10 : 6, 0.35, 0.3, 0.35, 0.05);
        }
        if (reaction == GiftReaction.EXCLUSIVE_LOVED) {
            merc.playSound(SoundEvents.GENERIC_EAT, 1.0f, (merc.getRandom().nextFloat() - merc.getRandom().nextFloat()) * 0.2f + 1.0f);
            MurmurManager.speak(merc, Component.translatable("message.magic_realms.catas.pumpkin_pie.thanks"), MurmurManager.EARSHOT);
            return true;
        }
        if (merc instanceof net.alshanex.magic_realms.entity.humans.exclusive.jara.JaraEntity && stack.is(Items.CARROT)) {
            merc.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON, 100, 0));
        }
        merc.playSound(reaction == GiftReaction.DISLIKED ? SoundEvents.VILLAGER_NO : SoundEvents.VILLAGER_YES, 1.0f, 1.0f);

        String msgKey = switch (reaction) {
            case EXCLUSIVE_LOVED, LOVED -> pickVariant(merc, "message.magic_realms.relation.gift_loved", 3);
            case LIKED -> pickVariant(merc, "message.magic_realms.relation.gift_liked", 3);
            case NEUTRAL -> pickVariant(merc, "message.magic_realms.relation.gift_neutral", 3);
            case DISLIKED -> pickVariant(merc, "message.magic_realms.relation.gift_disliked", 3);
        };
        MurmurManager.speak(merc, Component.translatable(msgKey), MurmurManager.EARSHOT);
        return true;
    }

    private static GiftReaction evaluateGift(AbstractMercenaryEntity merc, ItemStack stack) {
        if (isExclusiveSignatureGift(merc, stack)) {
            return GiftReaction.EXCLUSIVE_LOVED;
        }
        Item item = stack.getItem();
        if (merc instanceof net.alshanex.magic_realms.entity.humans.exclusive.jara.JaraEntity && item == Items.CARROT) {
            return GiftReaction.DISLIKED;
        }
        if (item == Items.ROTTEN_FLESH || item == Items.SPIDER_EYE || item == Items.POISONOUS_POTATO || item == Items.PUFFERFISH) {
            return GiftReaction.DISLIKED;
        }

        PersonalityData p = merc.getData(MRDataAttachments.PERSONALITY);
        String archetype = p != null ? p.getArchetypeId() : null;
        String hobby = p != null ? p.getHobbyId() : null;
        Set<Quirk> quirks = p != null ? p.getQuirks() : Set.of();

        // Hobby & Quirk loved gifts
        if (("cooking".equals(hobby) || quirks.contains(Quirk.GLUTTON))
                && (item == Items.CAKE || item == Items.PUMPKIN_PIE || item == Items.GOLDEN_APPLE
                || item == Items.COOKED_BEEF || item == Items.COOKED_PORKCHOP || item == Items.RABBIT_STEW || item == Items.MUSHROOM_STEW)) {
            return GiftReaction.LOVED;
        }
        if ("fishing".equals(hobby)
                && (item == Items.COOKED_COD || item == Items.COOKED_SALMON || item == Items.COD || item == Items.SALMON
                || item == Items.TROPICAL_FISH || item == Items.FISHING_ROD || item == Items.NAUTILUS_SHELL)) {
            return GiftReaction.LOVED;
        }
        if (("gambling".equals(hobby) || "greedy".equals(archetype))
                && (item == Items.EMERALD || item == Items.GOLD_INGOT || item == Items.DIAMOND || item == Items.GOLD_NUGGET)) {
            return GiftReaction.LOVED;
        }
        if (("history".equals(hobby) || "scholarly".equals(archetype) || quirks.contains(Quirk.BOOKWORM))
                && (item == Items.BOOK || item == Items.WRITABLE_BOOK || item == Items.WRITTEN_BOOK
                || item == Items.ENCHANTED_BOOK || item == Items.AMETHYST_SHARD)) {
            return GiftReaction.LOVED;
        }
        if ("music".equals(hobby)
                && (stack.has(DataComponents.JUKEBOX_PLAYABLE) || item == Items.NOTE_BLOCK || item == Items.BELL)) {
            return GiftReaction.LOVED;
        }
        if ("stargazing".equals(hobby)
                && (item == Items.SPYGLASS || item == Items.AMETHYST_SHARD || item == Items.GLOWSTONE_DUST || item == Items.ENDER_PEARL)) {
            return GiftReaction.LOVED;
        }
        if ("pious".equals(archetype)
                && (item == Items.GOLDEN_APPLE || item == Items.TOTEM_OF_UNDYING || stack.is(ItemTags.CANDLES))) {
            return GiftReaction.LOVED;
        }
        if (quirks.contains(Quirk.ANIMAL_FRIEND)
                && (item == Items.APPLE || item == Items.CARROT || item == Items.HONEY_BOTTLE || item == Items.WHEAT)) {
            return GiftReaction.LOVED;
        }

        if (stack.has(DataComponents.FOOD)) {
            return GiftReaction.LIKED;
        }
        return GiftReaction.NEUTRAL;
    }

    public static void performDialogueInteraction(AbstractMercenaryEntity merc, ServerPlayer player, String interactionType) {
        PersonalityData p = merc.getData(MRDataAttachments.PERSONALITY);
        String archetype = p != null && p.getArchetypeId() != null ? p.getArchetypeId() : "stoic";
        String hobby = p != null && p.getHobbyId() != null ? p.getHobbyId() : "history";

        if ("check_bond".equals(interactionType)) {
            int score = getRelation(merc, player.getUUID());
            MercenaryRelationData.RelationTier tier = MercenaryRelationData.RelationTier.fromScore(score);
            Component tierName = Component.translatable(tier.getTranslationKey());
            Component reply = Component.translatable("message.magic_realms.relation.bond_status", tierName, score);

            if (("pious".equals(archetype) || "superstitious".equals(archetype) || "loyal".equals(archetype))
                    && GodsReputationManager.isDistrusted(player)) {
                reply = Component.literal("").append(reply).append("\n\n")
                        .append(Component.translatable("message.magic_realms.relation.pious_gods_warning")
                                .withStyle(ChatFormatting.GOLD));
            }
            openDialogueReply(merc, player, reply);
            return;
        }

        long now = merc.level().getGameTime();
        MercenaryRelationData data = getData(merc);
        if ((now - data.getLastSocialTick(player.getUUID())) < SOCIAL_COOLDOWN_TICKS) {
            String cooldownKey = pickVariant(merc, "message.magic_realms.relation.social_cooldown", 3);
            openDialogueReply(merc, player, Component.translatable(cooldownKey));
            return;
        }

        String pairKey = merc.getUUID() + ":" + player.getUUID();
        if (interactionType.equals(LAST_INTERACTION_TYPE.get(pairKey))) {
            String repeatKey = pickVariant(merc, "message.magic_realms.relation.repeat_topic", 3);
            openDialogueReply(merc, player, Component.translatable(repeatKey));
            return;
        }
        LAST_INTERACTION_TYPE.put(pairKey, interactionType);

        MercenaryRelationData updated = data.copy();
        updated.setLastSocialTick(player.getUUID(), now);
        merc.setData(MRDataAttachments.MERCENARY_RELATION, updated);

        int rel = getRelation(merc, player.getUUID());
        Set<Quirk> quirks = p != null ? p.getQuirks() : Set.of();
        int delta = 2;
        Component reply;

        switch (interactionType) {
            case "chat_hobby" -> {
                delta = ("jovial".equals(archetype) || "cheerful".equals(archetype)) ? 5 : 3;
                reply = Component.translatable(pickVariant(merc, "message.magic_realms.relation.hobby." + hobby, 3));
            }
            case "praise" -> {
                if ("arrogant".equals(archetype) || "cheerful".equals(archetype) || "cowardly".equals(archetype)) {
                    delta = 4;
                    reply = Component.translatable(pickVariant(merc, "message.magic_realms.relation.praise.loved", 3));
                } else if ("stoic".equals(archetype) || "grim".equals(archetype)) {
                    delta = 1;
                    reply = Component.translatable(pickVariant(merc, "message.magic_realms.relation.praise.stoic", 3));
                } else if ("greedy".equals(archetype)) {
                    delta = 2;
                    reply = Component.translatable(pickVariant(merc, "message.magic_realms.relation.praise.greedy", 3));
                } else if ("pious".equals(archetype)) {
                    delta = 3;
                    reply = Component.translatable(pickVariant(merc, "message.magic_realms.relation.praise.pious", 3));
                } else {
                    delta = 3;
                    reply = Component.translatable(pickVariant(merc, "message.magic_realms.relation.praise.normal", 3));
                }
            }
            case "spar_talk" -> {
                if ("hotheaded".equals(archetype) || "loyal".equals(archetype) || "arrogant".equals(archetype)) {
                    delta = 4;
                    reply = Component.translatable(pickVariant(merc, "message.magic_realms.relation.spar.loved", 3));
                } else if ("cowardly".equals(archetype)) {
                    delta = -3;
                    reply = Component.translatable(pickVariant(merc, "message.magic_realms.relation.spar.disliked", 3));
                } else if ("scholarly".equals(archetype)) {
                    delta = 3;
                    reply = Component.translatable(pickVariant(merc, "message.magic_realms.relation.spar.scholarly", 3));
                } else {
                    delta = 2;
                    reply = Component.translatable(pickVariant(merc, "message.magic_realms.relation.spar.normal", 3));
                }
            }
            case "check_mood" -> {
                delta = 2;
                reply = resolveMoodLine(merc, quirks, rel);
            }
            default -> {
                reply = Component.translatable(pickVariant(merc, "message.magic_realms.relation.praise.normal", 3));
            }
        }

        shiftRelation(merc, player, delta, true);
        openDialogueReply(merc, player, reply);
    }

    private static void openDialogueReply(AbstractMercenaryEntity merc, ServerPlayer player, Component reply) {
        PENDING_DIALOGUE_RESPONSES.put(merc.getUUID() + ":" + player.getUUID(), reply);
        DialogueManager.open(player, INTERACT_RESPONSE_DIALOGUE, merc);
    }

    public static Component consumeDialogueResponse(AbstractMercenaryEntity merc, Player player) {
        Component reply = PENDING_DIALOGUE_RESPONSES.remove(merc.getUUID() + ":" + player.getUUID());
        return reply != null ? reply : Component.empty();
    }

    private static Component resolveMoodLine(AbstractMercenaryEntity merc, Set<Quirk> quirks, int rel) {
        Level level = merc.level();
        BlockPos pos = merc.blockPosition();
        if (merc.getHealth() < merc.getMaxHealth() * 0.6f) {
            return Component.translatable(pickVariant(merc, "message.magic_realms.relation.mood.injured", 2));
        }
        if (quirks.contains(Quirk.HATES_RAIN) && level.isRainingAt(pos)) {
            return Component.translatable("message.magic_realms.relation.mood.hates_rain");
        }
        if (quirks.contains(Quirk.AFRAID_OF_THE_DARK) && level.getMaxLocalRawBrightness(pos) <= 4) {
            return Component.translatable("message.magic_realms.relation.mood.dark");
        }
        if (quirks.contains(Quirk.COLD_INTOLERANT) && level.getBiome(pos).is(ModTags.COLD_BIOMES)) {
            return Component.translatable("message.magic_realms.relation.mood.cold");
        }
        if (quirks.contains(Quirk.HEAT_INTOLERANT) && level.getBiome(pos).is(ModTags.HOT_BIOMES)) {
            return Component.translatable("message.magic_realms.relation.mood.heat");
        }
        if (rel >= 50) {
            return Component.translatable(pickVariant(merc, "message.magic_realms.relation.mood.trusted", 3));
        }
        if (rel <= -15) {
            return Component.translatable(pickVariant(merc, "message.magic_realms.relation.mood.wary", 2));
        }
        return Component.translatable(pickVariant(merc, "message.magic_realms.relation.mood.normal", 3));
    }

    private static String pickVariant(AbstractMercenaryEntity merc, String baseKey, int count) {
        if (count <= 1) return baseKey + ".0";
        String last = LAST_LINE_KEY.get(merc.getUUID());
        int start = merc.getRandom().nextInt(count);
        for (int i = 0; i < count; i++) {
            String candidate = baseKey + "." + ((start + i) % count);
            if (!candidate.equals(last)) {
                LAST_LINE_KEY.put(merc.getUUID(), candidate);
                return candidate;
            }
        }
        String fallback = baseKey + "." + start;
        LAST_LINE_KEY.put(merc.getUUID(), fallback);
        return fallback;
    }

    public static void tickRelationBuffs(AbstractMercenaryEntity merc) {
        if (merc.level().isClientSide() || merc.tickCount % 40 != 0) return;
        UUID summonerId = merc.getSummonerUUID();
        if (summonerId == null) {
            clearBondModifiers(merc);
            return;
        }

        Player contractor = merc.level().getPlayerByUUID(summonerId);
        if (contractor == null || contractor.distanceToSqr(merc) > 256.0) {
            clearBondModifiers(merc);
            return;
        }

        int rel = getRelation(merc, summonerId);
        if (rel >= 50) {
            merc.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 0, true, false));
        }

        if (rel >= 80) {
            CombatClass combatClass = merc.getCombatClass();
            String classPath = combatClass != null ? combatClass.id().getPath() : "warrior";
            if (combatClass != null && combatClass.usesMagicSchools()) {
                setTransientModifier(merc, AttributeRegistry.SPELL_POWER, BOND_SPELL_POWER_ID, 0.15);
                setTransientModifier(merc, AttributeRegistry.COOLDOWN_REDUCTION, BOND_COOLDOWN_ID, 0.15);
                removeTransientModifier(merc, Attributes.ATTACK_SPEED, BOND_ATTACK_SPEED_ID);
            } else if (merc.isArcher() || "gunslinger".equals(classPath)) {
                merc.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 0, true, false));
                setTransientModifier(merc, Attributes.ATTACK_SPEED, BOND_ATTACK_SPEED_ID, 0.15);
                removeTransientModifier(merc, AttributeRegistry.SPELL_POWER, BOND_SPELL_POWER_ID);
                removeTransientModifier(merc, AttributeRegistry.COOLDOWN_REDUCTION, BOND_COOLDOWN_ID);
            } else if ("rogue".equals(classPath)) {
                clearBondModifiers(merc);
                merc.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 0, true, false));
                merc.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 0, true, false));
            } else if (merc.hasShield()) {
                clearBondModifiers(merc);
                merc.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 60, 0, true, false));
                merc.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 0, true, false));
            } else {
                clearBondModifiers(merc);
                merc.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 0, true, false));
            }
        } else {
            clearBondModifiers(merc);
        }
    }

    private static void clearBondModifiers(AbstractMercenaryEntity merc) {
        removeTransientModifier(merc, AttributeRegistry.SPELL_POWER, BOND_SPELL_POWER_ID);
        removeTransientModifier(merc, AttributeRegistry.COOLDOWN_REDUCTION, BOND_COOLDOWN_ID);
        removeTransientModifier(merc, Attributes.ATTACK_SPEED, BOND_ATTACK_SPEED_ID);
    }

    private static void setTransientModifier(AbstractMercenaryEntity merc, Holder<Attribute> attr, ResourceLocation id, double amount) {
        AttributeInstance inst = merc.getAttribute(attr);
        if (inst != null && !inst.hasModifier(id)) {
            inst.addTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
    }

    private static void removeTransientModifier(AbstractMercenaryEntity merc, Holder<Attribute> attr, ResourceLocation id) {
        AttributeInstance inst = merc.getAttribute(attr);
        if (inst != null && inst.hasModifier(id)) {
            inst.removeModifier(id);
        }
    }
}
