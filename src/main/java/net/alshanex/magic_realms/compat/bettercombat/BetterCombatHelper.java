package net.alshanex.magic_realms.compat.bettercombat;

import io.redspace.ironsspellbooks.entity.mobs.goals.melee.AttackAnimationData;
import io.redspace.ironsspellbooks.entity.mobs.goals.melee.AttackKeyframe;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.alshanex.magic_realms.entity.humans.AbstractMercenaryEntity;
import net.bettercombat.BetterCombatMod;
import net.bettercombat.api.WeaponAttributes;
import net.bettercombat.logic.PlayerAttackHelper;
import net.bettercombat.logic.WeaponRegistry;
import net.bettercombat.utils.SoundHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

/**
 * Bridges Better Combat's {@link WeaponRegistry} and {@link WeaponAttributes} to mercenary melee goals,
 * using native GeckoLib animations in {@code magic_realms:animations/better_combat.animation.json}.
 */
public final class BetterCombatHelper {
    private static final Map<AbstractMercenaryEntity, WeaponAttributes.Attack> LAST_ATTACK = new WeakHashMap<>();

    private record GeoAttackMapping(String animName, int lengthTicks, int hitFrame) {}

    private static final Map<String, GeoAttackMapping> EXACT_ANIM_MAP = Map.ofEntries(
            Map.entry("bettercombat:one_handed_slash_horizontal_right", new GeoAttackMapping("bc_one_handed_slash_horizontal_right", 10, 4)),
            Map.entry("bettercombat:one_handed_slash_horizontal_left", new GeoAttackMapping("bc_one_handed_slash_horizontal_left", 10, 4)),
            Map.entry("bettercombat:one_handed_swipe_horizontal_right", new GeoAttackMapping("bc_one_handed_swipe_horizontal_right", 10, 4)),
            Map.entry("bettercombat:one_handed_slash_switch_blade_right", new GeoAttackMapping("bc_one_handed_slash_switch_blade_right", 10, 4)),
            Map.entry("bettercombat:one_handed_slash_switch_blade_left", new GeoAttackMapping("bc_one_handed_slash_switch_blade_left", 10, 4)),
            Map.entry("bettercombat:one_handed_slam", new GeoAttackMapping("bc_one_handed_slam", 11, 4)),
            Map.entry("bettercombat:one_handed_slam_instant", new GeoAttackMapping("bc_one_handed_slam_instant", 9, 4)),
            Map.entry("bettercombat:one_handed_uppercut_right", new GeoAttackMapping("bc_one_handed_uppercut_right", 9, 4)),
            Map.entry("bettercombat:one_handed_stab", new GeoAttackMapping("bc_one_handed_stab", 9, 4)),
            Map.entry("bettercombat:one_handed_stab_mounted", new GeoAttackMapping("bc_one_handed_stab_mounted", 9, 4)),
            Map.entry("bettercombat:one_handed_punch", new GeoAttackMapping("bc_one_handed_punch", 8, 4)),
            Map.entry("bettercombat:two_handed_slash_horizontal_right", new GeoAttackMapping("bc_two_handed_slash_horizontal_right", 11, 4)),
            Map.entry("bettercombat:two_handed_slash_horizontal_left", new GeoAttackMapping("bc_two_handed_slash_horizontal_left", 11, 4)),
            Map.entry("bettercombat:two_handed_slash_vertical_right", new GeoAttackMapping("bc_two_handed_slash_vertical_right", 11, 4)),
            Map.entry("bettercombat:two_handed_slash_vertical_left", new GeoAttackMapping("bc_two_handed_slash_vertical_left", 11, 4)),
            Map.entry("bettercombat:two_handed_slam", new GeoAttackMapping("bc_two_handed_slam", 11, 4)),
            Map.entry("bettercombat:two_handed_slam_heavy", new GeoAttackMapping("bc_two_handed_slam_heavy", 13, 5)),
            Map.entry("bettercombat:two_handed_stab_right", new GeoAttackMapping("bc_two_handed_stab_right", 10, 4)),
            Map.entry("bettercombat:two_handed_stab_left", new GeoAttackMapping("bc_two_handed_stab_left", 10, 4)),
            Map.entry("bettercombat:two_handed_spin", new GeoAttackMapping("bc_two_handed_spin", 13, 6)),
            Map.entry("bettercombat:dual_handed_slash_cross", new GeoAttackMapping("bc_dual_handed_slash_cross", 10, 4)),
            Map.entry("bettercombat:dual_handed_slash_uncross", new GeoAttackMapping("bc_dual_handed_slash_uncross", 10, 4)),
            Map.entry("bettercombat:dual_handed_stab", new GeoAttackMapping("bc_dual_handed_stab", 9, 4))
    );

    private BetterCombatHelper() {}

    public static boolean isTwoHanded(ItemStack stack) {
        if (stack.isEmpty()) return false;
        WeaponAttributes attrs = WeaponRegistry.getAttributes(stack);
        return attrs != null && attrs.isTwoHanded();
    }

    public static boolean isOneHandedWeapon(ItemStack stack) {
        if (stack.isEmpty()) return false;
        WeaponAttributes attrs = WeaponRegistry.getAttributes(stack);
        return attrs != null && !attrs.isTwoHanded();
    }

    public static boolean isDualWielding(AbstractMercenaryEntity merc) {
        if (merc == null) return false;
        WeaponAttributes mainAttrs = WeaponRegistry.getAttributes(merc.getMainHandItem());
        WeaponAttributes offAttrs = WeaponRegistry.getAttributes(merc.getOffhandItem());
        return PlayerAttackHelper.isDualWielding(mainAttrs, offAttrs);
    }

    public static String getTwoHandedPose(ItemStack stack) {
        if (stack.isEmpty()) return "";
        WeaponAttributes attrs = WeaponRegistry.getAttributes(stack);
        return attrs != null && attrs.pose() != null ? attrs.pose() : "";
    }

    public static float getAttackRange(AbstractMercenaryEntity merc, float fallback) {
        WeaponAttributes attrs = WeaponRegistry.getAttributes(merc.getMainHandItem());
        if (attrs != null && attrs.attackRange() > 0) {
            return (float) attrs.attackRange();
        }
        return fallback;
    }

    public static int getWeaponAttackTicks(ItemStack mainhand) {
        if (mainhand.isEmpty()) return 14;
        double base = 4.0;
        double add = 0.0;
        double mulBase = 0.0;
        double mulTotal = 1.0;

        var modifiers = mainhand.getAttributeModifiers();
        for (var entry : modifiers.modifiers()) {
            if (entry.slot().test(EquipmentSlot.MAINHAND)
                    && entry.attribute().is(Attributes.ATTACK_SPEED)) {
                AttributeModifier mod = entry.modifier();
                switch (mod.operation()) {
                    case ADD_VALUE -> add += mod.amount();
                    case ADD_MULTIPLIED_BASE -> mulBase += mod.amount();
                    case ADD_MULTIPLIED_TOTAL -> mulTotal *= (1.0 + mod.amount());
                }
            }
        }
        double attackSpeed = Math.max(0.2, (base + add) * (1.0 + mulBase) * mulTotal);
        int cap = BetterCombatMod.config != null ? BetterCombatMod.config.attack_interval_cap : 2;
        return Math.max((int) Math.round(20.0 / attackSpeed), cap);
    }

    @Nullable
    public static AttackAnimationData getNextAttack(AbstractMercenaryEntity merc, int[] comboCounter) {
        ItemStack mainhand = merc.getMainHandItem();
        if (mainhand.isEmpty()) return null;

        boolean dualWielding = isDualWielding(merc);
        boolean isOffHand = dualWielding && (Math.floorMod(comboCounter[0], 2) == 1);
        ItemStack activeStack = isOffHand ? merc.getOffhandItem() : mainhand;

        WeaponAttributes attrs = WeaponRegistry.getAttributes(activeStack);
        if (attrs == null || attrs.attacks() == null || attrs.attacks().length == 0) {
            return null;
        }

        WeaponAttributes mainAttrs = WeaponRegistry.getAttributes(mainhand);
        WeaponAttributes offAttrs = WeaponRegistry.getAttributes(merc.getOffhandItem());
        boolean sameCategory = dualWielding && mainAttrs != null && offAttrs != null
                && mainAttrs.category() != null && mainAttrs.category().equals(offAttrs.category());
        boolean sameItem = dualWielding && ItemStack.isSameItem(mainhand, merc.getOffhandItem());
        boolean hasOffhandItem = !merc.getOffhandItem().isEmpty();
        boolean hasOffhandShield = merc.getOffhandItem().getItem() instanceof ShieldItem;
        boolean mounted = merc.isPassenger();

        List<WeaponAttributes.Attack> valid = new ArrayList<>(attrs.attacks().length);
        List<WeaponAttributes.Attack> allNonNull = new ArrayList<>(attrs.attacks().length);
        for (WeaponAttributes.Attack a : attrs.attacks()) {
            if (a == null) continue;
            allNonNull.add(a);
            if (matchesConditions(a.conditions(), dualWielding, isOffHand, sameCategory, sameItem,
                    hasOffhandItem, hasOffhandShield, mounted)) {
                valid.add(a);
            }
        }
        if (valid.isEmpty()) valid = allNonNull;
        if (valid.isEmpty()) return null;

        int handCombo = dualWielding ? Math.floorDiv(comboCounter[0], 2) : comboCounter[0];
        int idx = Math.floorMod(handCombo, valid.size());
        comboCounter[0] = comboCounter[0] + 1;
        WeaponAttributes.Attack attack = valid.get(idx);
        LAST_ATTACK.put(merc, attack);

        int weaponTicks = getWeaponAttackTicks(activeStack);
        return toAttackData(attack, comboCounter[0] - 1, weaponTicks, dualWielding);
    }

    private static boolean matchesConditions(
            @Nullable WeaponAttributes.Condition[] conditions,
            boolean dualWielding, boolean isOffHand, boolean sameCategory, boolean sameItem,
            boolean hasOffhandItem, boolean hasOffhandShield, boolean mounted) {
        if (conditions == null || conditions.length == 0) return true;
        for (WeaponAttributes.Condition c : conditions) {
            if (c == null) continue;
            boolean ok = switch (c) {
                case NOT_DUAL_WIELDING -> !dualWielding;
                case DUAL_WIELDING_ANY -> dualWielding;
                case DUAL_WIELDING_SAME -> dualWielding && sameItem;
                case DUAL_WIELDING_SAME_CATEGORY -> dualWielding && sameCategory;
                case NO_OFFHAND_ITEM -> !hasOffhandItem;
                case OFF_HAND_SHIELD -> hasOffhandShield;
                case MAIN_HAND_ONLY -> !isOffHand;
                case OFF_HAND_ONLY -> isOffHand;
                case MOUNTED -> mounted;
                case NOT_MOUNTED -> !mounted;
            };
            if (!ok) return false;
        }
        return true;
    }

    private static AttackAnimationData toAttackData(WeaponAttributes.Attack attack, int comboIdx,
                                                    int weaponTicks, boolean dualWielding) {
        String rawAnim = attack.animation() != null ? attack.animation().toLowerCase(Locale.ROOT) : "";
        GeoAttackMapping mapping = EXACT_ANIM_MAP.get(rawAnim);
        if (mapping == null) {
            mapping = fallbackMapping(rawAnim, comboIdx);
        }
        if (dualWielding && !mapping.animName().startsWith("bc_dual_handed_")) {
            if (mapping.animName().contains("stab")) {
                mapping = new GeoAttackMapping("bc_dual_handed_stab", 9, 4);
            } else if (comboIdx % 2 == 1) {
                mapping = new GeoAttackMapping("bc_dual_handed_slash_uncross", 10, 4);
            } else {
                mapping = new GeoAttackMapping("bc_dual_handed_slash_cross", 10, 4);
            }
        }

        int effectiveLength = Math.max(6, weaponTicks);
        float animSpeed = Math.clamp(mapping.lengthTicks() / (float) effectiveLength, 0.25f, 2.0f);
        int visualHitElapsed = Math.round(mapping.hitFrame() / animSpeed);
        int hitFrame = Math.clamp(effectiveLength - visualHitElapsed, 1, effectiveLength - 1);
        String encodedAnim = String.format(Locale.ROOT, "bc_s|%.2f|%s", animSpeed, mapping.animName());

        Int2ObjectOpenHashMap<AttackKeyframe> keyframes = new Int2ObjectOpenHashMap<>();
        keyframes.put(hitFrame, new AttackKeyframe(hitFrame, new Vec3(0.0, 0.0, 0.15)));

        Optional<Float> areaThreshold = attack.angle() > 0
                ? Optional.of(0.0f)
                : Optional.empty();

        float rangeMult = attack.rangeMultiplier() > 0 ? attack.rangeMultiplier() : 1.0f;
        return new AttackAnimationData(encodedAnim, effectiveLength, true, areaThreshold, keyframes, rangeMult);
    }

    private static GeoAttackMapping fallbackMapping(String bcAnim, int comboIdx) {
        if (bcAnim.contains("dual")) {
            if (bcAnim.contains("stab")) return new GeoAttackMapping("bc_dual_handed_stab", 9, 4);
            if (bcAnim.contains("uncross")) return new GeoAttackMapping("bc_dual_handed_slash_uncross", 10, 4);
            return new GeoAttackMapping("bc_dual_handed_slash_cross", 10, 4);
        }
        if (bcAnim.contains("two_handed")) {
            if (bcAnim.contains("spin")) return new GeoAttackMapping("bc_two_handed_spin", 13, 6);
            if (bcAnim.contains("stab")) return new GeoAttackMapping(comboIdx % 2 == 1 ? "bc_two_handed_stab_left" : "bc_two_handed_stab_right", 10, 4);
            if (bcAnim.contains("slam")) return new GeoAttackMapping(bcAnim.contains("heavy") ? "bc_two_handed_slam_heavy" : "bc_two_handed_slam", 11, 4);
            if (bcAnim.contains("vertical")) return new GeoAttackMapping(bcAnim.contains("left") ? "bc_two_handed_slash_vertical_left" : "bc_two_handed_slash_vertical_right", 11, 4);
            return new GeoAttackMapping(bcAnim.contains("left") || comboIdx % 2 == 1 ? "bc_two_handed_slash_horizontal_left" : "bc_two_handed_slash_horizontal_right", 11, 4);
        }
        if (bcAnim.contains("stab") || bcAnim.contains("thrust")) return new GeoAttackMapping("bc_one_handed_stab", 9, 4);
        if (bcAnim.contains("slam")) return new GeoAttackMapping("bc_one_handed_slam", 11, 4);
        if (bcAnim.contains("punch")) return new GeoAttackMapping("bc_one_handed_punch", 8, 4);
        if (bcAnim.contains("uppercut")) return new GeoAttackMapping("bc_one_handed_uppercut_right", 9, 4);
        if (bcAnim.contains("left") || comboIdx % 2 == 1) return new GeoAttackMapping("bc_one_handed_slash_horizontal_left", 10, 4);
        return new GeoAttackMapping("bc_one_handed_slash_horizontal_right", 10, 4);
    }

    public static boolean playSwingSound(AbstractMercenaryEntity merc) {
        WeaponAttributes.Attack attack = LAST_ATTACK.get(merc);
        if (attack != null && attack.swingSound() != null && merc.level() instanceof ServerLevel serverLevel) {
            SoundHelper.playSound(serverLevel, merc, attack.swingSound());
            return true;
        }
        return false;
    }

    public static boolean playImpactSound(AbstractMercenaryEntity merc) {
        WeaponAttributes.Attack attack = LAST_ATTACK.get(merc);
        if (attack != null && attack.impactSound() != null && merc.level() instanceof ServerLevel serverLevel) {
            SoundHelper.playSound(serverLevel, merc, attack.impactSound());
            return true;
        }
        return false;
    }
}
