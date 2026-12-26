package net.alshanex.magic_realms.util.humans.profiles;

import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.SchoolType;
import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.entity.humans.RandomHumanEntity;
import net.alshanex.magic_realms.util.ModTags;
import net.alshanex.magic_realms.util.humans.mercenaries.SpellListGenerator;
import net.alshanex.magic_realms.util.humans.titles.TitleCatalogHolder;
import net.alshanex.magic_realms.util.humans.titles.TitleManager;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;

import java.util.*;

/**
 * Centralized helpers that apply a {@link MercenaryProfile} to a {@link RandomHumanEntity}.
 */
public final class MercenaryProfileApplier {

    private static final String BOOST_ID_PREFIX = "mercenary_profile";

    private MercenaryProfileApplier() {}

    public static MercenaryProfile resolve(String profileId, boolean isClientSide) {
        if (profileId == null || profileId.isEmpty()) return null;
        return MercenaryProfileCatalogHolder.get(isClientSide).byId(profileId);
    }

    public static void applyAppearance(RandomHumanEntity entity, MercenaryProfile profile) {
        if (profile == null) return;

        profile.gender().ifPresent(entity::setGender);
        profile.combatClass().ifPresent(entity::setCombatClass);
        profile.overrideName().ifPresent(name -> {
            if (!name.isEmpty()) entity.setEntityName(name);
        });
    }

    public static void applyClassSpecifics(RandomHumanEntity entity, MercenaryProfile profile, RandomSource random) {
        if (profile == null) return;

        profile.hasShield().ifPresent(entity::setHasShield);
        profile.isArcher().ifPresent(entity::setIsArcher);

        List<SchoolType> schools = resolveMagicSchools(profile);
        if (!schools.isEmpty()) {
            entity.setMagicSchools(schools);
        }
    }

    public static void applyEquipment(RandomHumanEntity entity, MercenaryProfile profile) {
        if (profile == null) return;

        Map<EquipmentSlot, ItemStack> equipment = profile.resolveEquipment();
        for (Map.Entry<EquipmentSlot, ItemStack> e : equipment.entrySet()) {
            entity.setItemSlot(e.getKey(), e.getValue().copy());
        }
    }

    public static List<AbstractSpell> resolveSpells(RandomHumanEntity entity, MercenaryProfile profile,
                                                    RandomSource random) {
        if (profile == null) return null;

        if (!profile.explicitSpells().isEmpty()) {
            List<AbstractSpell> spells = new ArrayList<>();
            for (ResourceLocation id : profile.explicitSpells()) {
                AbstractSpell s = SpellRegistry.getSpell(id);
                if (s != null) spells.add(s);
                else MagicRealms.LOGGER.warn("Mercenary profile {} references unknown spell {}", profile.id(), id);
            }
            return spells;
        }

        if (profile.spellsTag().isPresent()) {
            TagKey<AbstractSpell> tag = profile.spellsTag().get();
            List<AbstractSpell> tagSpells = SpellListGenerator.getSpellsFromTag(tag);
            if (tagSpells.isEmpty()) return new ArrayList<>();

            int pickCount = profile.spellsTagPickCount().orElse(tagSpells.size());
            if (pickCount >= tagSpells.size()) {
                return new ArrayList<>(tagSpells);
            }
            List<AbstractSpell> shuffled = new ArrayList<>(tagSpells);
            Collections.shuffle(shuffled, new Random(random.nextLong()));
            return new ArrayList<>(shuffled.subList(0, pickCount));
        }

        return null;
    }

    public static void applyPostInit(RandomHumanEntity entity, MercenaryProfile profile) {
        if (profile == null) return;

        profile.entityScale().ifPresent(scale -> {
            AttributeInstance scaleAttr = entity.getAttribute(Attributes.SCALE);
            if (scaleAttr != null) {
                ResourceLocation modId = ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID,
                        BOOST_ID_PREFIX + "/scale/" + sanitizeId(profile.id()));
                AttributeModifier existing = scaleAttr.getModifier(modId);
                if (existing != null) scaleAttr.removeModifier(existing);
                scaleAttr.addPermanentModifier(new AttributeModifier(
                        modId, scale - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
        });

        for (int i = 0; i < profile.attributeBoosts().size(); i++) {
            MercenaryProfile.AttributeBoost boost = profile.attributeBoosts().get(i);
            applyBoost(entity, profile, i, boost);
        }

        applyTitles(entity, profile);

        if (profile.immortal()) {
            entity.setImmortal(true);
        }

        entity.heal(entity.getMaxHealth());
    }

    public static void applyTitles(RandomHumanEntity entity, MercenaryProfile profile) {
        if (profile == null || !profile.hasTitles()) return;
        if (entity.level().isClientSide()) return;

        var catalog = TitleCatalogHolder.server();
        List<ResourceLocation> valid = new ArrayList<>(profile.titles().size());

        for (ResourceLocation titleId : profile.titles()) {
            if (catalog.contains(titleId)) {
                valid.add(titleId);
            } else {
                MagicRealms.LOGGER.warn("Mercenary profile {} references unknown title {}", profile.id(), titleId);
            }
        }

        if (valid.isEmpty()) return;

        TitleManager.grantSilently(entity, valid);

        profile.displayedTitle().ifPresent(displayId -> {
            if (valid.contains(displayId)) {
                TitleManager.setDisplayedTitle(entity, displayId);
            } else {
                MagicRealms.LOGGER.warn("Mercenary profile {} sets displayed_title {} which is not in its titles list",
                        profile.id(), displayId);
            }
        });
    }

    private static List<SchoolType> resolveMagicSchools(MercenaryProfile profile) {
        if (!profile.magicSchools().isEmpty()) {
            List<SchoolType> result = new ArrayList<>();
            for (ResourceLocation id : profile.magicSchools()) {
                SchoolType school = SchoolRegistry.REGISTRY.get(id);
                if (school != null) result.add(school);
                else MagicRealms.LOGGER.warn("Mercenary profile {} references unknown school {}", profile.id(), id);
            }
            return result;
        }

        if (profile.magicSchoolsTag().isPresent()) {
            TagKey<SchoolType> tag = profile.magicSchoolsTag().get();
            return SchoolRegistry.REGISTRY.stream()
                    .filter(s -> ModTags.isSchoolInTag(s, tag))
                    .toList();
        }

        return List.of();
    }

    private static void applyBoost(RandomHumanEntity entity, MercenaryProfile profile, int index,
                                   MercenaryProfile.AttributeBoost boost) {
        Holder<Attribute> attrHolder = BuiltInRegistries.ATTRIBUTE.getHolder(boost.attribute()).orElse(null);
        if (attrHolder == null) {
            MagicRealms.LOGGER.warn("Mercenary profile {} references unknown attribute {} (boost #{} skipped)",
                    profile.id(), boost.attribute(), index);
            return;
        }

        AttributeInstance instance = entity.getAttribute(attrHolder);
        if (instance == null) {
            MagicRealms.LOGGER.debug("Mercenary profile {} boost #{} targets attribute {} not present on entity",
                    profile.id(), index, boost.attribute());
            return;
        }

        ResourceLocation modifierId = ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID,
                BOOST_ID_PREFIX + "/" + sanitizeId(profile.id()) + "/" + index);

        AttributeModifier existing = instance.getModifier(modifierId);
        if (existing != null) instance.removeModifier(existing);

        instance.addPermanentModifier(new AttributeModifier(
                modifierId, boost.modifier().amount(), boost.modifier().operation()));
    }

    private static String sanitizeId(String id) {
        if (id == null || id.isEmpty()) return "unknown";
        return id.toLowerCase(Locale.ROOT).replace(':', '_').replace('/', '_');
    }
}
