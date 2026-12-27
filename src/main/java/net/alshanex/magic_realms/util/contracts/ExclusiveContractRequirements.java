package net.alshanex.magic_realms.util.contracts;

import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import io.redspace.ironsspellbooks.api.spells.SpellData;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.alshanex.magic_realms.data.ContractedMercenariesSavedData;
import net.alshanex.magic_realms.data.ContractedMercenaryEntry;
import net.alshanex.magic_realms.data.ExclusiveMercenarySavedData;
import net.alshanex.magic_realms.data.GodsReputationData;
import net.alshanex.magic_realms.data.PlayerExclusiveProgress;
import net.alshanex.magic_realms.entity.humans.AbstractMercenaryEntity;
import net.alshanex.magic_realms.entity.humans.RandomHumanEntity;
import net.alshanex.magic_realms.entity.humans.exclusive.ace.AceEntity;
import net.alshanex.magic_realms.entity.humans.exclusive.aliana.AlianaEntity;
import net.alshanex.magic_realms.entity.humans.exclusive.alshanex.AlshanexEntity;
import net.alshanex.magic_realms.entity.humans.exclusive.jara.JaraEntity;
import net.alshanex.magic_realms.registry.MRDataAttachments;
import net.alshanex.magic_realms.util.humans.profiles.MercenaryProfile;
import net.alshanex.magic_realms.util.reputation.GodsReputationManager;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.UUID;

/**
 * Defines per-character unlock requirements and faction alignment for exclusive mercenaries.
 */
public final class ExclusiveContractRequirements {

    private ExclusiveContractRequirements() {}

    public static boolean isPreservationistExclusive(Entity entity) {
        return entity instanceof AlshanexEntity || entity instanceof AlianaEntity;
    }

    public static boolean isEradicatorExclusive(Entity entity) {
        return entity instanceof AceEntity || entity instanceof JaraEntity;
    }

    public static boolean areOpposedExclusives(Entity a, Entity b) {
        return (isPreservationistExclusive(a) && isEradicatorExclusive(b))
                || (isEradicatorExclusive(a) && isPreservationistExclusive(b));
    }

    @Nullable
    public static Component checkRequirement(Player player, AbstractMercenaryEntity merc) {
        if (!merc.isExclusiveMercenary()) {
            return null;
        }

        // Prevent contracting exclusive mercenaries from opposing god factions simultaneously.
        if (player.level() instanceof ServerLevel serverLevel && (isPreservationistExclusive(merc) || isEradicatorExclusive(merc))) {
            String opposedName = findActiveOpposedContractName(serverLevel, player, merc);
            if (opposedName != null) {
                String key = isEradicatorExclusive(merc)
                        ? "message.magic_realms.exclusive.lock.opposed_faction.eradicators"
                        : "message.magic_realms.exclusive.lock.opposed_faction.preservationists";
                return Component.translatable(key, opposedName);
            }
        }

        if (player.getAbilities().instabuild) {
            return null;
        }

        if (merc instanceof RandomHumanEntity rh) {
            MercenaryProfile profile = rh.getProfile();
            if (profile != null && profile.unlockRequirement().isPresent()) {
                return checkProfileRequirement(player, profile.unlockRequirement().get());
            }
        }

        String path = BuiltInRegistries.ENTITY_TYPE.getKey(merc.getType()).getPath();
        int rep = GodsReputationManager.getReputation(player);
        PlayerExclusiveProgress progress = player.getData(MRDataAttachments.EXCLUSIVE_PROGRESS);

        return switch (path) {
            case "eden_mercenary" -> rep <= -60
                    ? null
                    : Component.translatable("message.magic_realms.exclusive.lock.eden");
            case "alshanex_mercenary" -> rep >= 60
                    ? null
                    : Component.translatable("message.magic_realms.exclusive.lock.alshanex");
            case "amadeus_mercenary" -> hasMaxStarfall(player)
                    ? null
                    : Component.translatable("message.magic_realms.exclusive.lock.amadeus");
            case "aliana_mercenary" -> rep >= 15
                    ? null
                    : Component.translatable("message.magic_realms.exclusive.lock.aliana");
            case "lilac_mercenary" -> progress.getMushroomStewsConsumed() >= 10
                    ? null
                    : Component.translatable("message.magic_realms.exclusive.lock.lilac");
            case "jara_mercenary" -> rep <= -15
                    ? null
                    : Component.translatable("message.magic_realms.exclusive.lock.jara");
            case "catas_mercenary" -> progress.getPumpkinPiesConsumed() >= 10
                    ? null
                    : Component.translatable("message.magic_realms.exclusive.lock.catas");
            case "gojo_mojo_mercenary" -> progress.hasKilledBossWithMace()
                    ? null
                    : Component.translatable("message.magic_realms.exclusive.lock.gojo_mojo");
            default -> null;
        };
    }

    @Nullable
    private static Component checkProfileRequirement(Player player, MercenaryProfile.UnlockRequirement req) {
        int rep = GodsReputationManager.getReputation(player);
        PlayerExclusiveProgress progress = player.getData(MRDataAttachments.EXCLUSIVE_PROGRESS);

        if (req.minReputation().isPresent()) {
            int minRep = req.minReputation().get();
            GodsReputationData.GodFaction targetFaction = req.faction().orElse(GodsReputationData.GodFaction.PRESERVATIONISTS);
            boolean met = switch (targetFaction) {
                case PRESERVATIONISTS -> rep >= minRep;
                case ERADICATORS -> -rep >= minRep;
                case NEUTRAL -> GodsReputationManager.getFaction(player) == GodsReputationData.GodFaction.NEUTRAL;
            };
            if (!met) {
                return lockComponent(req, "message.magic_realms.exclusive.lock.reputation_min",
                        minRep, Component.translatable(targetFaction.getTranslationKey()));
            }
        } else if (req.faction().isPresent()) {
            GodsReputationData.GodFaction targetFaction = req.faction().get();
            if (GodsReputationManager.getFaction(player) != targetFaction) {
                return lockComponent(req, "message.magic_realms.exclusive.lock.faction",
                        Component.translatable(targetFaction.getTranslationKey()));
            }
        }
        if (req.minFoodEaten().isPresent()) {
            MercenaryProfile.FoodRequirement foodReq = req.minFoodEaten().get();
            if (progress.getFoodEatenCount(foodReq.item()) < foodReq.count()) {
                var item = BuiltInRegistries.ITEM.getOptional(foodReq.item()).orElse(null);
                Component itemName = item != null ? item.getDescription() : Component.literal(foodReq.item().toString());
                return lockComponent(req, "message.magic_realms.exclusive.lock.food_eaten", foodReq.count(), itemName);
            }
        }
        if (req.requiresBossKillWithItem().isPresent()) {
            ResourceLocation weaponId = req.requiresBossKillWithItem().get();
            if (!progress.hasKilledBossWithItem(weaponId)) {
                var item = BuiltInRegistries.ITEM.getOptional(weaponId).orElse(null);
                Component itemName = item != null ? item.getDescription() : Component.literal(weaponId.toString());
                return lockComponent(req, "message.magic_realms.exclusive.lock.boss_kill_item", itemName);
            }
        }
        if (req.requiredMaxSpell().isPresent()) {
            AbstractSpell requiredSpell = SpellRegistry.getSpell(req.requiredMaxSpell().get());
            if (requiredSpell != null && !hasSpellAtMaxLevel(player, requiredSpell)) {
                return lockComponent(req, "message.magic_realms.exclusive.lock.max_spell", requiredSpell.getDisplayName(player));
            }
        }
        return null;
    }

    private static Component lockComponent(MercenaryProfile.UnlockRequirement req, String fallbackKey, Object... args) {
        if (req.lockMessage().isPresent() && !req.lockMessage().get().isEmpty()) {
            return Component.translatable(req.lockMessage().get(), args);
        }
        return Component.translatable(fallbackKey, args);
    }

    private static boolean hasSpellAtMaxLevel(Player player, AbstractSpell spell) {
        int maxLevel = spell.getMaxLevel();
        ItemStack spellbook = Utils.getPlayerSpellbookStack(player);
        if (containsSpellAtLevel(spellbook, spell, maxLevel)) return true;
        for (ItemStack stack : player.getInventory().items) {
            if (containsSpellAtLevel(stack, spell, maxLevel)) return true;
        }
        for (ItemStack stack : player.getInventory().offhand) {
            if (containsSpellAtLevel(stack, spell, maxLevel)) return true;
        }
        for (ItemStack stack : player.getInventory().armor) {
            if (containsSpellAtLevel(stack, spell, maxLevel)) return true;
        }
        return false;
    }

    @Nullable
    private static String findActiveOpposedContractName(ServerLevel level, Player player, AbstractMercenaryEntity candidate) {
        boolean candidatePres = isPreservationistExclusive(candidate);
        Map<EntityType<?>, UUID> exclusives = ExclusiveMercenarySavedData.get(level).asEntityTypeMap();
        for (Map.Entry<EntityType<?>, UUID> entry : exclusives.entrySet()) {
            String path = BuiltInRegistries.ENTITY_TYPE.getKey(entry.getKey()).getPath();
            boolean entryPres = "alshanex_mercenary".equals(path) || "aliana_mercenary".equals(path);
            boolean entryErad = "eden_mercenary".equals(path) || "jara_mercenary".equals(path);
            if ((candidatePres && entryErad) || (!candidatePres && entryPres)) {
                UUID exclusiveUuid = entry.getValue();
                for (ServerLevel dim : level.getServer().getAllLevels()) {
                    ContractedMercenaryEntry contracted = ContractedMercenariesSavedData.get(dim)
                            .getEntry(player.getUUID(), exclusiveUuid);
                    if (contracted != null && !contracted.isExpired(dim.getGameTime())) {
                        return contracted.name();
                    }
                }
            }
        }
        return null;
    }

    private static boolean hasMaxStarfall(Player player) {
        AbstractSpell starfall = SpellRegistry.STARFALL_SPELL.get();
        int maxLevel = starfall.getMaxLevel();

        ItemStack spellbook = Utils.getPlayerSpellbookStack(player);
        if (containsSpellAtLevel(spellbook, starfall, maxLevel)) {
            return true;
        }

        for (ItemStack stack : player.getInventory().items) {
            if (containsSpellAtLevel(stack, starfall, maxLevel)) return true;
        }
        for (ItemStack stack : player.getInventory().offhand) {
            if (containsSpellAtLevel(stack, starfall, maxLevel)) return true;
        }
        for (ItemStack stack : player.getInventory().armor) {
            if (containsSpellAtLevel(stack, starfall, maxLevel)) return true;
        }
        return false;
    }

    private static boolean containsSpellAtLevel(ItemStack stack, AbstractSpell spell, int minLevel) {
        if (stack.isEmpty() || !ISpellContainer.isSpellContainer(stack)) {
            return false;
        }
        ISpellContainer container = ISpellContainer.get(stack);
        for (var slot : container.getAllSpells()) {
            if (slot != null) {
                SpellData data = slot.spellData();
                if (data != SpellData.EMPTY && data.getSpell().equals(spell) && data.getLevel() >= minLevel) {
                    return true;
                }
            }
        }
        return false;
    }
}
