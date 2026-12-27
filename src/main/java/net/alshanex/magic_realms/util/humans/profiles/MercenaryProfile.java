package net.alshanex.magic_realms.util.humans.profiles;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.SchoolType;
import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.data.GodsReputationData;
import net.alshanex.magic_realms.util.humans.combat.CombatClass;
import net.alshanex.magic_realms.util.humans.combat.CombatClasses;
import net.alshanex.magic_realms.util.humans.mercenaries.Gender;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.*;

/**
 * Datapack-loaded mercenary profile. Each file at {@code data/<ns>/mercenaries/profiles/<name>.json}
 * becomes one of these, with its id taken from the file path (e.g. {@code "magic_realms:frost_warden"}).
 */
public record MercenaryProfile(
        String id,
        int weight,

        // Class & build
        Optional<ResourceLocation> combatClassId,
        Optional<Gender> gender,
        Optional<Boolean> hasShield,
        Optional<Boolean> isArcher,
        Optional<Integer> starLevel,

        // Faction & hostility
        Optional<GodsReputationData.GodFaction> faction,
        Optional<Integer> hostileThreshold,

        // Titles granted at spawn
        List<ResourceLocation> titles,
        Optional<ResourceLocation> displayedTitle,

        // Visuals
        Optional<Float> entityScale,
        Optional<String> overrideName,
        Optional<ResourceLocation> texture,

        // Magic schools (mage profiles)
        List<ResourceLocation> magicSchools,
        Optional<ResourceLocation> magicSchoolsTagId,

        // Spell selection
        List<ResourceLocation> explicitSpells,
        Optional<ResourceLocation> spellsTagId,
        Optional<Integer> spellsTagPickCount,

        // Equipment slots: keyed by slot name ("mainhand", "offhand", "head", "chest", "legs", "feet")
        Map<String, ResourceLocation> equipment,

        // Flat attribute modifiers applied at the end of init
        List<AttributeBoost> attributeBoosts,

        // Override loot table (resolved against Registries.LOOT_TABLE)
        Optional<ResourceLocation> lootTable,

        // Flags
        boolean isMiniBoss,
        boolean immortal,
        Optional<String> fixedPersonalityId,
        boolean inRandomPool,
        boolean contractable,
        boolean exclusive,
        Optional<UnlockRequirement> unlockRequirement
) {

    public static final MercenaryProfile EMPTY = new MercenaryProfile(
            "", 1,
            Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(),
            Optional.empty(), Optional.empty(),
            List.of(), Optional.empty(),
            Optional.empty(), Optional.empty(), Optional.empty(),
            List.of(), Optional.empty(),
            List.of(), Optional.empty(), Optional.empty(),
            Map.of(),
            List.of(),
            Optional.empty(),
            false, false, Optional.empty(), true, true,
            false, Optional.empty()
    );

    public record FoodRequirement(ResourceLocation item, int count) {
        public static final Codec<FoodRequirement> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceLocation.CODEC.fieldOf("item").forGetter(FoodRequirement::item),
                Codec.intRange(1, Integer.MAX_VALUE).optionalFieldOf("count", 1).forGetter(FoodRequirement::count)
        ).apply(instance, FoodRequirement::new));
    }

    public record UnlockRequirement(
            Optional<GodsReputationData.GodFaction> faction,
            Optional<Integer> minReputation,
            Optional<FoodRequirement> minFoodEaten,
            Optional<ResourceLocation> requiresBossKillWithItem,
            Optional<ResourceLocation> requiredMaxSpell,
            Optional<String> lockMessage
    ) {
        public static final Codec<UnlockRequirement> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                FACTION_CODEC.optionalFieldOf("faction").forGetter(UnlockRequirement::faction),
                Codec.intRange(0, 100).optionalFieldOf("min_reputation").forGetter(UnlockRequirement::minReputation),
                FoodRequirement.CODEC.optionalFieldOf("min_food_eaten").forGetter(UnlockRequirement::minFoodEaten),
                ResourceLocation.CODEC.optionalFieldOf("requires_boss_kill_with_item").forGetter(UnlockRequirement::requiresBossKillWithItem),
                ResourceLocation.CODEC.optionalFieldOf("required_max_spell").forGetter(UnlockRequirement::requiredMaxSpell),
                Codec.STRING.optionalFieldOf("lock_message").forGetter(UnlockRequirement::lockMessage)
        ).apply(instance, UnlockRequirement::new));
    }

    public record AttributeBoost(ResourceLocation attribute, AttributeModifier modifier) {
        public static final Codec<AttributeBoost> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceLocation.CODEC.fieldOf("attribute").forGetter(AttributeBoost::attribute),
                AttributeModifier.MAP_CODEC.forGetter(AttributeBoost::modifier)
        ).apply(instance, AttributeBoost::new));
    }

    private static final Codec<ResourceLocation> COMBAT_CLASS_ID_CODEC = Codec.STRING.comapFlatMap(
            s -> {
                String raw = s.trim().toLowerCase(Locale.ROOT);
                if (raw.isEmpty()) {
                    return DataResult.error(() -> "Empty entity_class");
                }
                ResourceLocation parsed = raw.indexOf(':') >= 0
                        ? ResourceLocation.tryParse(raw)
                        : ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, raw);
                return parsed == null
                        ? DataResult.error(() -> "Malformed entity_class: " + s)
                        : DataResult.success(parsed);
            },
            ResourceLocation::toString
    );

    private static final Codec<Gender> GENDER_CODEC = Codec.STRING.comapFlatMap(
            s -> {
                try {
                    return DataResult.success(Gender.valueOf(s.toUpperCase(Locale.ROOT)));
                } catch (IllegalArgumentException e) {
                    return DataResult.error(() -> "Unknown gender: " + s);
                }
            },
            Gender::getName
    );

    private static final Codec<GodsReputationData.GodFaction> FACTION_CODEC = Codec.STRING.comapFlatMap(
            s -> {
                String raw = s.trim().toLowerCase(Locale.ROOT);
                for (GodsReputationData.GodFaction f : GodsReputationData.GodFaction.values()) {
                    if (f.getId().equals(raw)) {
                        return DataResult.success(f);
                    }
                }
                return DataResult.error(() -> "Unknown faction: " + s + " (expected preservationists, eradicators, or neutral)");
            },
            GodsReputationData.GodFaction::getId
    );

    private record Half1(
            int weight,
            Optional<ResourceLocation> combatClassId,
            Optional<Gender> gender,
            Optional<Boolean> hasShield,
            Optional<Boolean> isArcher,
            Optional<Integer> starLevel,
            Optional<GodsReputationData.GodFaction> faction,
            Optional<Integer> hostileThreshold,
            List<ResourceLocation> titles,
            Optional<ResourceLocation> displayedTitle,
            Optional<Float> entityScale,
            Optional<String> overrideName,
            Optional<ResourceLocation> texture
    ) {}

    private record Half2(
            List<ResourceLocation> magicSchools,
            Optional<ResourceLocation> magicSchoolsTagId,
            List<ResourceLocation> explicitSpells,
            Optional<ResourceLocation> spellsTagId,
            Optional<Integer> spellsTagPickCount,
            Map<String, ResourceLocation> equipment,
            List<AttributeBoost> attributeBoosts,
            Optional<ResourceLocation> lootTable,
            boolean isMiniBoss,
            boolean immortal,
            Optional<String> fixedPersonalityId,
            boolean inRandomPool,
            boolean contractable,
            boolean exclusive,
            Optional<UnlockRequirement> unlockRequirement
    ) {}

    private static final MapCodec<Half1> HALF1_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.INT.optionalFieldOf("weight", 1).forGetter(Half1::weight),
            COMBAT_CLASS_ID_CODEC.optionalFieldOf("entity_class").forGetter(Half1::combatClassId),
            GENDER_CODEC.optionalFieldOf("gender").forGetter(Half1::gender),
            Codec.BOOL.optionalFieldOf("has_shield").forGetter(Half1::hasShield),
            Codec.BOOL.optionalFieldOf("is_archer").forGetter(Half1::isArcher),
            Codec.intRange(1, 3).optionalFieldOf("star_level").forGetter(Half1::starLevel),
            FACTION_CODEC.optionalFieldOf("faction").forGetter(Half1::faction),
            Codec.intRange(0, 100).optionalFieldOf("hostile_threshold").forGetter(Half1::hostileThreshold),
            ResourceLocation.CODEC.listOf().optionalFieldOf("titles", List.of()).forGetter(Half1::titles),
            ResourceLocation.CODEC.optionalFieldOf("displayed_title").forGetter(Half1::displayedTitle),
            Codec.FLOAT.optionalFieldOf("entity_scale").forGetter(Half1::entityScale),
            Codec.STRING.optionalFieldOf("override_name").forGetter(Half1::overrideName),
            ResourceLocation.CODEC.optionalFieldOf("texture").forGetter(Half1::texture)
    ).apply(instance, Half1::new));

    private static final MapCodec<Half2> HALF2_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ResourceLocation.CODEC.listOf().optionalFieldOf("magic_schools", List.of()).forGetter(Half2::magicSchools),
            ResourceLocation.CODEC.optionalFieldOf("magic_schools_tag").forGetter(Half2::magicSchoolsTagId),
            ResourceLocation.CODEC.listOf().optionalFieldOf("explicit_spells", List.of()).forGetter(Half2::explicitSpells),
            ResourceLocation.CODEC.optionalFieldOf("spells_tag").forGetter(Half2::spellsTagId),
            Codec.INT.optionalFieldOf("spells_tag_pick_count").forGetter(Half2::spellsTagPickCount),
            Codec.unboundedMap(Codec.STRING, ResourceLocation.CODEC)
                    .optionalFieldOf("equipment", Map.of()).forGetter(Half2::equipment),
            AttributeBoost.CODEC.listOf().optionalFieldOf("attribute_boosts", List.of()).forGetter(Half2::attributeBoosts),
            ResourceLocation.CODEC.optionalFieldOf("loot_table").forGetter(Half2::lootTable),
            Codec.BOOL.optionalFieldOf("is_mini_boss", false).forGetter(Half2::isMiniBoss),
            Codec.BOOL.optionalFieldOf("immortal", false).forGetter(Half2::immortal),
            Codec.STRING.optionalFieldOf("fixed_personality_id").forGetter(Half2::fixedPersonalityId),
            Codec.BOOL.optionalFieldOf("in_random_pool", true).forGetter(Half2::inRandomPool),
            Codec.BOOL.optionalFieldOf("contractable", true).forGetter(Half2::contractable),
            Codec.BOOL.optionalFieldOf("exclusive", false).forGetter(Half2::exclusive),
            UnlockRequirement.CODEC.optionalFieldOf("unlock_requirement").forGetter(Half2::unlockRequirement)
    ).apply(instance, Half2::new));

    public static final Codec<MercenaryProfile> BODY_CODEC = RecordCodecBuilder
            .<MercenaryProfile>create(instance -> instance.group(
                    HALF1_CODEC.forGetter(MercenaryProfile::splitHalf1),
                    HALF2_CODEC.forGetter(MercenaryProfile::splitHalf2)
            ).apply(instance, MercenaryProfile::assemble));

    private static MercenaryProfile assemble(Half1 h1, Half2 h2) {
        return new MercenaryProfile("",
                Math.max(1, h1.weight()),
                h1.combatClassId(), h1.gender(), h1.hasShield(), h1.isArcher(), h1.starLevel(),
                h1.faction(), h1.hostileThreshold(),
                h1.titles(), h1.displayedTitle(),
                h1.entityScale(), h1.overrideName(), h1.texture(),
                h2.magicSchools(), h2.magicSchoolsTagId(),
                h2.explicitSpells(), h2.spellsTagId(), h2.spellsTagPickCount(),
                h2.equipment(),
                h2.attributeBoosts(),
                h2.lootTable(),
                h2.isMiniBoss(), h2.immortal(), h2.fixedPersonalityId(), h2.inRandomPool(), h2.contractable(),
                h2.exclusive(), h2.unlockRequirement());
    }

    private Half1 splitHalf1() {
        return new Half1(weight,
                combatClassId, gender, hasShield, isArcher, starLevel,
                faction, hostileThreshold,
                titles, displayedTitle,
                entityScale, overrideName, texture);
    }

    private Half2 splitHalf2() {
        return new Half2(magicSchools, magicSchoolsTagId,
                explicitSpells, spellsTagId, spellsTagPickCount,
                equipment,
                attributeBoosts,
                lootTable,
                isMiniBoss, immortal, fixedPersonalityId, inRandomPool, contractable,
                exclusive, unlockRequirement);
    }

    public MercenaryProfile withId(String newId) {
        return new MercenaryProfile(newId, weight, combatClassId, gender, hasShield, isArcher, starLevel,
                faction, hostileThreshold,
                titles, displayedTitle,
                entityScale, overrideName, texture,
                magicSchools, magicSchoolsTagId,
                explicitSpells, spellsTagId, spellsTagPickCount,
                equipment,
                attributeBoosts,
                lootTable,
                isMiniBoss, immortal, fixedPersonalityId, inRandomPool, contractable,
                exclusive, unlockRequirement);
    }

    public Optional<CombatClass> combatClass() {
        if (combatClassId.isEmpty()) return Optional.empty();

        ResourceLocation classId = combatClassId.get();
        CombatClass resolved = CombatClasses.get(classId);
        if (resolved == null) {
            MagicRealms.LOGGER.warn(
                    "Mercenary profile '{}' references unknown combat class '{}'; falling back to a random class",
                    id, classId);
            return Optional.empty();
        }
        return Optional.of(resolved);
    }

    public boolean hasCombatClass() {
        return combatClassId.isPresent();
    }

    public boolean hasTitles() {
        return !titles.isEmpty();
    }

    public Optional<TagKey<SchoolType>> magicSchoolsTag() {
        return magicSchoolsTagId.map(loc -> TagKey.create(SchoolRegistry.SCHOOL_REGISTRY_KEY, loc));
    }

    public Optional<TagKey<AbstractSpell>> spellsTag() {
        return spellsTagId.map(loc -> TagKey.create(SpellRegistry.SPELL_REGISTRY_KEY, loc));
    }

    public Map<EquipmentSlot, ItemStack> resolveEquipment() {
        Map<EquipmentSlot, ItemStack> resolved = new EnumMap<>(EquipmentSlot.class);
        for (Map.Entry<String, ResourceLocation> e : equipment.entrySet()) {
            EquipmentSlot slot = parseSlot(e.getKey());
            if (slot == null) continue;
            Item item = BuiltInRegistries.ITEM.getOptional(e.getValue()).orElse(null);
            if (item == null || item == Items.AIR) continue;
            resolved.put(slot, new ItemStack(item));
        }
        return resolved;
    }

    private static EquipmentSlot parseSlot(String key) {
        if (key == null) return null;
        return switch (key.toLowerCase(Locale.ROOT)) {
            case "mainhand", "main_hand" -> EquipmentSlot.MAINHAND;
            case "offhand", "off_hand" -> EquipmentSlot.OFFHAND;
            case "head", "helmet" -> EquipmentSlot.HEAD;
            case "chest", "chestplate" -> EquipmentSlot.CHEST;
            case "legs", "leggings" -> EquipmentSlot.LEGS;
            case "feet", "boots" -> EquipmentSlot.FEET;
            default -> null;
        };
    }

    // Network serialization

    public static void writeToBuf(FriendlyByteBuf buf, MercenaryProfile p) {
        buf.writeUtf(p.id);
        buf.writeVarInt(p.weight);

        writeOptString(buf, p.combatClassId.map(ResourceLocation::toString));
        writeOptString(buf, p.gender.map(Gender::getName));
        writeOptBool(buf, p.hasShield);
        writeOptBool(buf, p.isArcher);
        writeOptInt(buf, p.starLevel);
        writeOptString(buf, p.faction.map(GodsReputationData.GodFaction::getId));
        writeOptInt(buf, p.hostileThreshold);

        buf.writeCollection(p.titles, FriendlyByteBuf::writeResourceLocation);
        writeOptResLoc(buf, p.displayedTitle);

        writeOptFloat(buf, p.entityScale);
        writeOptString(buf, p.overrideName);
        writeOptResLoc(buf, p.texture);

        buf.writeCollection(p.magicSchools, FriendlyByteBuf::writeResourceLocation);
        writeOptResLoc(buf, p.magicSchoolsTagId);

        buf.writeCollection(p.explicitSpells, FriendlyByteBuf::writeResourceLocation);
        writeOptResLoc(buf, p.spellsTagId);
        writeOptInt(buf, p.spellsTagPickCount);

        buf.writeMap(p.equipment, FriendlyByteBuf::writeUtf, FriendlyByteBuf::writeResourceLocation);

        buf.writeVarInt(p.attributeBoosts.size());
        for (AttributeBoost ab : p.attributeBoosts) {
            buf.writeResourceLocation(ab.attribute());
            buf.writeResourceLocation(ab.modifier().id());
            buf.writeDouble(ab.modifier().amount());
            buf.writeEnum(ab.modifier().operation());
        }

        writeOptResLoc(buf, p.lootTable);

        buf.writeBoolean(p.isMiniBoss);
        buf.writeBoolean(p.immortal);
        writeOptString(buf, p.fixedPersonalityId);
        buf.writeBoolean(p.inRandomPool);
        buf.writeBoolean(p.contractable);
        buf.writeBoolean(p.exclusive);
        buf.writeBoolean(p.unlockRequirement.isPresent());
        p.unlockRequirement.ifPresent(req -> {
            writeOptString(buf, req.faction().map(GodsReputationData.GodFaction::getId));
            writeOptInt(buf, req.minReputation());
            buf.writeBoolean(req.minFoodEaten().isPresent());
            req.minFoodEaten().ifPresent(food -> {
                buf.writeResourceLocation(food.item());
                buf.writeVarInt(food.count());
            });
            writeOptResLoc(buf, req.requiresBossKillWithItem());
            writeOptResLoc(buf, req.requiredMaxSpell());
            writeOptString(buf, req.lockMessage());
        });
    }

    public static MercenaryProfile readFromBuf(FriendlyByteBuf buf) {
        String id = buf.readUtf();
        int weight = buf.readVarInt();

        Optional<ResourceLocation> classId = readOptString(buf)
                .flatMap(s -> Optional.ofNullable(ResourceLocation.tryParse(s)));
        Optional<Gender> g = readOptString(buf).map(s -> Gender.valueOf(s.toUpperCase(Locale.ROOT)));
        Optional<Boolean> hs = readOptBool(buf);
        Optional<Boolean> ia = readOptBool(buf);
        Optional<Integer> sl = readOptInt(buf);
        Optional<GodsReputationData.GodFaction> faction = readOptString(buf).flatMap(raw -> {
            for (GodsReputationData.GodFaction f : GodsReputationData.GodFaction.values()) {
                if (f.getId().equals(raw)) return Optional.of(f);
            }
            return Optional.empty();
        });
        Optional<Integer> hostileThreshold = readOptInt(buf);

        List<ResourceLocation> titles = new ArrayList<>(buf.readList(FriendlyByteBuf::readResourceLocation));
        Optional<ResourceLocation> displayedTitle = readOptResLoc(buf);

        Optional<Float> scale = readOptFloat(buf);
        Optional<String> name = readOptString(buf);
        Optional<ResourceLocation> texture = readOptResLoc(buf);

        List<ResourceLocation> schools = new ArrayList<>(buf.readList(FriendlyByteBuf::readResourceLocation));
        Optional<ResourceLocation> schoolsTag = readOptResLoc(buf);

        List<ResourceLocation> spells = new ArrayList<>(buf.readList(FriendlyByteBuf::readResourceLocation));
        Optional<ResourceLocation> spellsTag = readOptResLoc(buf);
        Optional<Integer> spellsCount = readOptInt(buf);

        Map<String, ResourceLocation> equip = buf.readMap(FriendlyByteBuf::readUtf, FriendlyByteBuf::readResourceLocation);

        int boostCount = buf.readVarInt();
        List<AttributeBoost> boosts = new ArrayList<>(boostCount);
        for (int i = 0; i < boostCount; i++) {
            ResourceLocation attrId = buf.readResourceLocation();
            ResourceLocation modId = buf.readResourceLocation();
            double amount = buf.readDouble();
            AttributeModifier.Operation op = buf.readEnum(AttributeModifier.Operation.class);
            boosts.add(new AttributeBoost(attrId, new AttributeModifier(modId, amount, op)));
        }

        Optional<ResourceLocation> lootTable = readOptResLoc(buf);

        boolean miniBoss = buf.readBoolean();
        boolean immortal = buf.readBoolean();
        Optional<String> fpId = readOptString(buf);
        boolean inPool = buf.readBoolean();
        boolean contractable = buf.readBoolean();
        boolean exclusive = buf.readBoolean();
        Optional<UnlockRequirement> unlockReq = buf.readBoolean()
                ? Optional.of(new UnlockRequirement(
                        readOptString(buf).flatMap(raw -> {
                            for (GodsReputationData.GodFaction f : GodsReputationData.GodFaction.values()) {
                                if (f.getId().equals(raw)) return Optional.of(f);
                            }
                            return Optional.empty();
                        }),
                        readOptInt(buf),
                        buf.readBoolean() ? Optional.of(new FoodRequirement(buf.readResourceLocation(), buf.readVarInt())) : Optional.empty(),
                        readOptResLoc(buf),
                        readOptResLoc(buf),
                        readOptString(buf)))
                : Optional.empty();

        return new MercenaryProfile(id, weight, classId, g, hs, ia, sl,
                faction, hostileThreshold,
                titles, displayedTitle,
                scale, name, texture,
                schools, schoolsTag,
                spells, spellsTag, spellsCount,
                equip,
                boosts,
                lootTable,
                miniBoss, immortal, fpId, inPool, contractable,
                exclusive, unlockReq);
    }

    private static void writeOptString(FriendlyByteBuf buf, Optional<String> opt) {
        buf.writeBoolean(opt.isPresent());
        opt.ifPresent(buf::writeUtf);
    }

    private static Optional<String> readOptString(FriendlyByteBuf buf) {
        return buf.readBoolean() ? Optional.of(buf.readUtf()) : Optional.empty();
    }

    private static void writeOptInt(FriendlyByteBuf buf, Optional<Integer> opt) {
        buf.writeBoolean(opt.isPresent());
        opt.ifPresent(buf::writeVarInt);
    }

    private static Optional<Integer> readOptInt(FriendlyByteBuf buf) {
        return buf.readBoolean() ? Optional.of(buf.readVarInt()) : Optional.empty();
    }

    private static void writeOptFloat(FriendlyByteBuf buf, Optional<Float> opt) {
        buf.writeBoolean(opt.isPresent());
        opt.ifPresent(buf::writeFloat);
    }

    private static Optional<Float> readOptFloat(FriendlyByteBuf buf) {
        return buf.readBoolean() ? Optional.of(buf.readFloat()) : Optional.empty();
    }

    private static void writeOptBool(FriendlyByteBuf buf, Optional<Boolean> opt) {
        buf.writeBoolean(opt.isPresent());
        opt.ifPresent(buf::writeBoolean);
    }

    private static Optional<Boolean> readOptBool(FriendlyByteBuf buf) {
        return buf.readBoolean() ? Optional.of(buf.readBoolean()) : Optional.empty();
    }

    private static void writeOptResLoc(FriendlyByteBuf buf, Optional<ResourceLocation> opt) {
        buf.writeBoolean(opt.isPresent());
        opt.ifPresent(buf::writeResourceLocation);
    }

    private static Optional<ResourceLocation> readOptResLoc(FriendlyByteBuf buf) {
        return buf.readBoolean() ? Optional.of(buf.readResourceLocation()) : Optional.empty();
    }

    public Optional<ResourceKey<LootTable>> lootTableKey() {
        return lootTable.map(loc -> ResourceKey.create(Registries.LOOT_TABLE, loc));
    }
}
