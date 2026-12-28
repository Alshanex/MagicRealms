package net.alshanex.magic_realms.entity.humans;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import io.redspace.ironsspellbooks.api.spells.SchoolType;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.compat.Curios;
import io.redspace.ironsspellbooks.item.SpellBook;
import io.redspace.ironsspellbooks.entity.mobs.IAnimatedAttacker;
import io.redspace.ironsspellbooks.entity.mobs.IMagicSummon;
import io.redspace.ironsspellbooks.entity.mobs.SupportMob;
import io.redspace.ironsspellbooks.entity.mobs.abstract_spell_casting_mob.AbstractSpellCastingMob;
import io.redspace.ironsspellbooks.entity.mobs.abstract_spell_casting_mob.NeutralWizard;
import io.redspace.ironsspellbooks.entity.mobs.goals.*;
import io.redspace.ironsspellbooks.entity.mobs.wizards.fire_boss.NotIdioticNavigation;
import io.redspace.ironsspellbooks.registries.SoundRegistry;
import io.redspace.ironsspellbooks.util.OwnerHelper;
import net.alshanex.magic_realms.Config;
import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.compat.bettercombat.BetterCombatCompat;
import net.alshanex.magic_realms.compat.bettercombat.BetterCombatHelper;
import net.alshanex.magic_realms.compat.familiars.FamiliarsCompat;
import net.alshanex.magic_realms.data.*;
import net.alshanex.magic_realms.entity.BloodArrowEntity;
import net.alshanex.magic_realms.entity.humans.exclusive.lilac.LilacEntity;
import net.alshanex.magic_realms.entity.tavernkeep.TavernKeeperEntity;
import net.alshanex.magic_realms.events.TavernInteractionHandler;
import net.alshanex.magic_realms.network.SyncMercenaryDrinkPacket;
import net.alshanex.magic_realms.registry.MRDataAttachments;
import net.alshanex.magic_realms.util.MRUtils;
import net.alshanex.magic_realms.util.ModTags;
import net.alshanex.magic_realms.util.contracts.ExclusiveContractRequirements;
import net.alshanex.magic_realms.util.humans.combat.ClassLoadout;
import net.alshanex.magic_realms.util.humans.combat.CombatClass;
import net.alshanex.magic_realms.util.humans.combat.CombatClasses;
import net.alshanex.magic_realms.util.humans.combat.MRCombatClasses;
import net.alshanex.magic_realms.util.humans.goals.HumanGoals;
import net.alshanex.magic_realms.util.humans.goals.MercenaryArchery;
import net.alshanex.magic_realms.util.humans.goals.MercenaryGoalManager;
import net.alshanex.magic_realms.util.humans.goals.battle_goals.*;
import net.alshanex.magic_realms.util.humans.mercenaries.*;
import net.alshanex.magic_realms.util.humans.mercenaries.personality_management.PersonalityInitializer;
import net.alshanex.magic_realms.util.humans.mercenaries.personality_management.Quirk;
import net.alshanex.magic_realms.util.humans.mercenaries.HumanStatsManager;
import net.alshanex.magic_realms.util.humans.titles.TitleManager;
import net.alshanex.magic_realms.world.dimension.MRDimensions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.npc.InventoryCarrier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.RawAnimation;

import javax.annotation.Nullable;
import java.util.*;
import java.util.function.Consumer;

public abstract class AbstractMercenaryEntity extends NeutralWizard implements IAnimatedAttacker, RangedAttackMob, InventoryCarrier, SupportMob {

    private static final EntityDataAccessor<Byte> DATA_FLAGS_ID =
            SynchedEntityData.defineId(AbstractMercenaryEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> GENDER =
            SynchedEntityData.defineId(AbstractMercenaryEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> COMBAT_CLASS_ID =
                        SynchedEntityData.defineId(AbstractMercenaryEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> ENTITY_NAME =
            SynchedEntityData.defineId(AbstractMercenaryEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> FACTION =
            SynchedEntityData.defineId(AbstractMercenaryEntity.class, EntityDataSerializers.STRING);

    // Bit flags packed into DATA_FLAGS_ID
    private static final byte FLAG_INITIALIZED = 1;
    private static final byte FLAG_HAS_SHIELD = 2;
    private static final byte FLAG_IS_ARCHER = 4;
    private static final byte FLAG_PATROL_MODE = 8;
    private static final byte FLAG_IS_IMMORTAL = 16;
    private static final byte FLAG_IS_STUNNED = 32;
    private static final byte FLAG_IS_SITTING = 64;
    private static final byte FLAG_IS_IN_MENU_STATE = -128;

    private int stunTimer = 0;
    private int sanctuaryStunCount = 0;

    private boolean fearGoalInitialized = false;

    public AbstractSpell lastCastingSpell = null;
    public boolean wasCasting = false;

    public int regenTimer = 0;

    public static final int INVENTORY_SIZE = 42;
    private final SimpleContainer inventory = new SimpleContainer(INVENTORY_SIZE);
    private List<AbstractSpell> spellbookSpells = new ArrayList<>();
    private ItemStack lastEquippedSpellbook = ItemStack.EMPTY;
    private final Set<String> disabledSpells = new HashSet<>();
    private final Multimap<Holder<Attribute>, ResourceLocation> appliedOffhandCurioModifiers = HashMultimap.create();

    private static final int SIT_COOLDOWN_TIME = 600; // 30 seconds

    protected LivingEntity cachedSummoner;
    protected UUID summonerUUID;

    @Nullable
    private UUID boundFamiliarUUID;
    @Nullable
    private ResourceLocation boundFamiliarType;

    private BattlefieldAnalysis battlefield;

    private final MercenaryArchery archery = new MercenaryArchery(this);

    private boolean isInsideTavern = false;


    // Animations

    private RawAnimation animationToPlay = null;
    private final AnimationController<AbstractMercenaryEntity> meleeController =
            new AnimationController<>(this, "keeper_animations", 0, this::predicate);
    private final AnimationController<AbstractMercenaryEntity> archerController =
            new AnimationController<>(this, "archer_animations", 0, this::predicateArcher);

    public AbstractMercenaryEntity(EntityType<? extends AbstractSpellCastingMob> entityType, Level level) {
        super(entityType, level);
        xpReward = 0;
        this.lookControl = createLookControl();
        this.moveControl = createMoveControl();
        this.setPathfindingMalus(PathType.TRAPDOOR, -1.0F);
        this.setPathfindingMalus(PathType.FENCE, -1.0F);
    }

    public AbstractMercenaryEntity(Level level, LivingEntity owner,
                                   EntityType<? extends AbstractSpellCastingMob> entityType) {
        this(entityType, level);
        setSummoner(owner);
    }


    // Abstract contract for subclasses

    protected abstract void initializeAppearance(RandomSource randomSource);
    protected abstract void handlePostSpawnInitialization();
    public abstract boolean isExclusiveMercenary();
    @Nullable
    public PersonalityInitializer.FixedPersonality getFixedPersonality() {
        return null;
    }


    // Control construction

    protected LookControl createLookControl() {
        return new LookControl(this) {
            @Override
            protected float rotateTowards(float pFrom, float pTo, float pMaxDelta) {
                return super.rotateTowards(pFrom, pTo, pMaxDelta * 2.5f);
            }
            @Override
            protected boolean resetXRotOnTick() { return getTarget() == null; }
        };
    }

    protected MoveControl createMoveControl() {
        return new MoveControl(this) {
            @Override
            protected float rotlerp(float pSourceAngle, float pTargetAngle, float pMaximumChange) {
                double d0 = this.wantedX - this.mob.getX();
                double d1 = this.wantedZ - this.mob.getZ();
                if (d0 * d0 + d1 * d1 < .5f) return pSourceAngle;
                return super.rotlerp(pSourceAngle, pTargetAngle, pMaximumChange * .25f);
            }
        };
    }


    // Attachment accessors

    public ChairSittingData getChairData() { return this.getData(MRDataAttachments.CHAIR_SITTING); }
    public PatrolData getPatrolData() { return this.getData(MRDataAttachments.PATROL); }
    public FearData getFearData() { return this.getData(MRDataAttachments.FEAR); }
    public MercenaryIdentity getIdentity() { return this.getData(MRDataAttachments.IDENTITY); }

    public MercenaryArchery getArchery() { return archery; }

    public RandomSource getDeterministicRandom() {
        long seed = this.getUUID().getMostSignificantBits() ^ this.getUUID().getLeastSignificantBits();
        return RandomSource.create(seed);
    }

    @Override public HumanoidArm getMainArm() { return HumanoidArm.RIGHT; }
    @Override public boolean isLeftHanded() { return false; }
    @Override public void setLeftHanded(boolean pLeftHanded) { super.setLeftHanded(false); }


    // Getters/setters

    public BattlefieldAnalysis getBattlefield() {
        if (battlefield == null) battlefield = new BattlefieldAnalysis(this);
        return battlefield;
    }

    public void setGender(Gender gender) { this.entityData.set(GENDER, gender.ordinal()); }
    public Gender getGender() { return Gender.values()[this.entityData.get(GENDER)]; }

    public GodsReputationData.GodFaction getFaction() {
        String raw = this.entityData.get(FACTION);
        for (GodsReputationData.GodFaction f : GodsReputationData.GodFaction.values()) {
            if (f.getId().equals(raw)) return f;
        }
        return GodsReputationData.GodFaction.NEUTRAL;
    }

    public void setFaction(GodsReputationData.GodFaction faction) {
        GodsReputationData.GodFaction f = faction == null ? GodsReputationData.GodFaction.NEUTRAL : faction;
        this.entityData.set(FACTION, f.getId());
        if (!this.level().isClientSide && !getEntityName().isEmpty()) {
            refreshDisplayName();
        }
    }

    public boolean isContractable() { return true; }
    public boolean isInRaid() { return false; }
    public boolean isInsideTavern() { return isInsideTavern; }

    public void setCombatClass(CombatClass cls) {
        this.entityData.set(COMBAT_CLASS_ID, cls.id().toString());
    }

    public void setCombatClass(ResourceLocation id) {
        setCombatClass(CombatClasses.getOrFallback(id));
    }

    public ResourceLocation getCombatClassId() {
        return ResourceLocation.tryParse(this.entityData.get(COMBAT_CLASS_ID));
    }

    public CombatClass getCombatClass() {
        return CombatClasses.getOrFallback(getCombatClassId());
    }

    public void setEntityName(String name) {
        this.entityData.set(ENTITY_NAME, name);
        updateCustomNameWithStars();
    }
    public String getEntityName() { return this.entityData.get(ENTITY_NAME); }

    // Patrol
    public Boolean isPatrolMode() { return getFlag(FLAG_PATROL_MODE); }
    public void setPatrolMode(Boolean patrolMode) {
        setFlag(FLAG_PATROL_MODE, patrolMode);
        if (patrolMode) setPatrolPosition(this.blockPosition());
    }
    public void setPatrolPosition(BlockPos position) { getPatrolData().setPatrolPosition(position); }
    public BlockPos getPatrolPosition() { return getPatrolData().getPatrolPosition(); }

    // Init / menu
    public void setInitialized(boolean initialized) { setFlag(FLAG_INITIALIZED, initialized); }
    public boolean isInitialized() { return getFlag(FLAG_INITIALIZED); }

    public boolean isInMenuState() { return getFlag(FLAG_IS_IN_MENU_STATE); }
    public void setMenuState(boolean inMenu) {
        setFlag(FLAG_IS_IN_MENU_STATE, inMenu);
        if (inMenu) {
            this.getNavigation().stop();
            this.setTarget(null);
        }
    }

    // Star level
    public int getStarLevel() { return getIdentity().getStarLevel(); }
    public void setStarLevel(int starLevel) { getIdentity().setStarLevel(starLevel); }
    protected void initializeStarLevel(RandomSource randomSource) {
        getIdentity().setStarLevel(getInitialStarLevel(randomSource));
    }
    protected int getInitialStarLevel(RandomSource randomSource) {
        double roll = randomSource.nextDouble();
        if (roll < 0.6) return 1;
        if (roll < 0.9) return 2;
        return 3;
    }

    // Shield / archer
    public boolean hasShield() { return getFlag(FLAG_HAS_SHIELD); }
    public void setHasShield(boolean hasShield) { setFlag(FLAG_HAS_SHIELD, hasShield); }
    public boolean isArcher() { return getFlag(FLAG_IS_ARCHER); }
    public void setIsArcher(boolean isArcher) { setFlag(FLAG_IS_ARCHER, isArcher); }
    public boolean isAssassin() { return !isArcher(); }
    public ClassLoadout loadout() { return ClassLoadout.of(this); }

    // Magic schools
    public List<SchoolType> getMagicSchools() { return getIdentity().getMagicSchools(); }
    public void setMagicSchools(List<SchoolType> schools) { getIdentity().setMagicSchools(schools); }
    public boolean hasSchool(SchoolType school) { return getIdentity().hasSchool(school); }

    // Persisted spells
    public List<AbstractSpell> getPersistedSpells() { return getIdentity().getPersistedSpells(); }
    public void setPersistedSpells(List<AbstractSpell> spells) { getIdentity().setPersistedSpells(spells); }
    public boolean areSpellsGenerated() { return getIdentity().areSpellsGenerated(); }
    public void setSpellsGenerated(boolean generated) { getIdentity().setSpellsGenerated(generated); }
    public boolean areGoalsInitialized() { return getIdentity().areGoalsInitialized(); }
    public void setGoalsInitialized(boolean initialized) { getIdentity().setGoalsInitialized(initialized); }

    // Spellbook spells
    public List<AbstractSpell> getSpellbookSpells() { return spellbookSpells; }

    // Contractor spell filter
    public Set<String> getDisabledSpells() {
        return Collections.unmodifiableSet(disabledSpells);
    }

    public boolean isSpellDisabled(AbstractSpell spell) {
        return spell != null && disabledSpells.contains(spell.getSpellName());
    }

    public void setSpellDisabled(String spellName, boolean disabled) {
        if (spellName == null || spellName.isEmpty()) return;
        boolean changed = disabled ? disabledSpells.add(spellName) : disabledSpells.remove(spellName);
        if (changed) {
            MercenaryGoalManager.reapplyWithPersistedSpells(this);
        }
    }

    public void clearDisabledSpells() {
        if (!disabledSpells.isEmpty()) {
            disabledSpells.clear();
            MercenaryGoalManager.reapplyWithPersistedSpells(this);
        }
    }


    // Chair sitting

    public boolean isSittingInChair() { return getFlag(FLAG_IS_SITTING); }
    public BlockPos getChairPosition() { return getChairData().getChairPosition(); }
    public int getSittingTime() { return getChairData().getSittingTime(); }
    public int getSitCooldown() { return getChairData().getSitCooldown(); }
    public void setSittingTime(int time) { getChairData().setSittingTime(time); }
    public void setSitCooldown(int cooldown) { getChairData().setSitCooldown(cooldown); }

    public void sitInChair(BlockPos chairPos) {
        setFlag(FLAG_IS_SITTING, true);
        ChairSittingData data = getChairData();
        data.setChairPosition(chairPos);
        data.setSittingTime(0);
        this.setPose(Pose.SITTING);
        this.getNavigation().stop();
        this.setTarget(null);
    }

    public void unsitFromChair() {
        if (!isSittingInChair()) return;
        setFlag(FLAG_IS_SITTING, false);
        ChairSittingData data = getChairData();
        data.reset();
        data.setSitCooldown(SIT_COOLDOWN_TIME);
        this.setPose(Pose.STANDING);
        this.moveTo(this.getX(), this.getY() + 0.7, this.getZ());
        notifyChairSittingGoalOfManualUnseat();
    }

    private void notifyChairSittingGoalOfManualUnseat() {
        this.goalSelector.getAvailableGoals().forEach(wrappedGoal -> {
            if (wrappedGoal.getGoal() instanceof HumanGoals.ChairSittingGoal chairGoal) {
                chairGoal.notifyManualUnseat();
            }
        });
    }

    public boolean canSitInChair() {
        return !isSittingInChair() && getSitCooldown() <= 0 && !isStunned();
    }


    // Immortality & stun

    public boolean isImmortal() { return getFlag(FLAG_IS_IMMORTAL); }
    public void setImmortal(boolean immortal) { setFlag(FLAG_IS_IMMORTAL, immortal); }

    public boolean isStunned() { return getFlag(FLAG_IS_STUNNED); }
    public void setStunned(boolean stunned) {
        setFlag(FLAG_IS_STUNNED, stunned);
        if (stunned) {
            int baseTicks = Config.immortalStunDuration * 20;
            if (this.level().dimension().equals(MRDimensions.MARCUS_SANCTUARY)) {
                this.stunTimer = (int) Math.round(baseTicks * Math.pow(1.5, this.sanctuaryStunCount));
                this.sanctuaryStunCount++;
            } else {
                this.sanctuaryStunCount = 0;
                this.stunTimer = baseTicks;
            }
            this.setPose(Pose.SITTING);
            this.setTarget(null);
            this.stopUsingItem();
            this.getNavigation().stop();
        } else {
            this.stunTimer = 0;
            this.setPose(Pose.STANDING);
        }
    }

    public int getStunTimer() { return stunTimer; }
    /** Called by the tick handler to count down each tick. */
    public void decrementStunTimer() { if (stunTimer > 0) stunTimer--; }

    public void resetSanctuaryStunCountIfOutside() {
        if (this.sanctuaryStunCount > 0 && !this.level().dimension().equals(MRDimensions.MARCUS_SANCTUARY)) {
            this.sanctuaryStunCount = 0;
        }
    }


    // Fear

    protected void initializeFearedEntity(RandomSource randomSource) {
        if (this.isExclusiveMercenary()) return;
        if (randomSource.nextFloat() >= 0.3f) return;

        List<EntityType<?>> fearableEntityTypes = BuiltInRegistries.ENTITY_TYPE.stream()
                .filter(entityType -> {
                    MobCategory category = entityType.getCategory();
                    return category == MobCategory.MONSTER
                            || category == MobCategory.CREATURE
                            || category == MobCategory.WATER_CREATURE
                            || category == MobCategory.UNDERGROUND_WATER_CREATURE
                            || category == MobCategory.AXOLOTLS;
                })
                .filter(entityType ->
                        entityType != EntityType.PLAYER
                                && entityType != EntityType.ITEM
                                && entityType != EntityType.EXPERIENCE_ORB
                                && entityType != EntityType.AREA_EFFECT_CLOUD)
                .toList();

        if (!fearableEntityTypes.isEmpty()) {
            EntityType<?> randomEntity = fearableEntityTypes.get(randomSource.nextInt(fearableEntityTypes.size()));
            setFearedEntity(randomEntity);
        }
    }

    public void setFearedEntity(EntityType<?> entityType) {
        getFearData().setFearedEntityType(entityType);
        if (this.level() != null && !this.level().isClientSide) initializeFearGoal();
    }

    public EntityType<?> getFearedEntity() { return getFearData().getFearedEntityType(); }

    public TagKey<EntityType<?>> getFearedEntityTag() {
        if (!this.isExclusiveMercenary()) return null;
        return getFearData().getFearedEntityTag();
    }

    public void setFearedEntityTag(@Nullable TagKey<EntityType<?>> entityTag) {
        if (!this.isExclusiveMercenary()) {
            MagicRealms.LOGGER.warn("Attempted to set entity tag fear on non-exclusive mercenary: {}", getEntityName());
            return;
        }
        getFearData().setFearedEntityTag(entityTag);
        if (this.level() != null && !this.level().isClientSide) initializeFearGoal();
    }

    public boolean hasFear() {
        FearData fd = getFearData();
        if (fd.getFearedEntityType() != null) return true;
        return this.isExclusiveMercenary() && fd.getFearedEntityTag() != null;
    }

    public boolean isAfraidOf(Entity entity) {
        EntityType<?> feared = getFearedEntity();
        if (feared != null && entity.getType() == feared) return true;
        if (this.isExclusiveMercenary()) {
            TagKey<EntityType<?>> fearedTag = getFearedEntityTag();
            if (fearedTag != null) return entity.getType().is(fearedTag);
        }
        return false;
    }

    private void initializeFearGoal() {
        boolean hasFear = (getFearedEntity() != null)
                || (this.isExclusiveMercenary() && getFearedEntityTag() != null);
        if (hasFear && !fearGoalInitialized) {
            this.goalSelector.removeAllGoals(goal -> goal instanceof HumanGoals.CustomFearGoal);
            this.goalSelector.addGoal(1, new HumanGoals.CustomFearGoal(this, 8.0f, 1.8, 2.0));
            fearGoalInitialized = true;
        }
    }


    // Spell / spellbook lifecycle

    public List<AbstractSpell> extractSpellsFromEquipment() {
        return MercenaryGoalManager.extractSpellsFromEquipment(this);
    }

    public void refreshSpellsAfterEquipmentChange() {
        MercenaryGoalManager.refreshAfterEquipmentChange(this);
    }

    public void reinitializeGoalsAfterLoad() {
        MercenaryGoalManager.reinitializeAfterLoad(this);
    }

    public void updateSpellbookSpells() {
        if (!getCombatClass().usesSpellbooks()) return;

        ItemStack currentOffhand = this.getOffhandItem();
        if (!ItemStack.isSameItemSameComponents(currentOffhand, lastEquippedSpellbook)) {
            List<AbstractSpell> newSpellbookSpells = extractSpellsFromSpellbook(currentOffhand);
            this.spellbookSpells = new ArrayList<>(newSpellbookSpells);
            getCombatClass().onEquipmentChanged(this);
            this.lastEquippedSpellbook = currentOffhand.copy();
        }
    }

    /**
     * Applies Curios attribute modifiers when equipped in the mercenary's offhand slot.
     */
    public void updateOffhandCurioAttributes() {
        if (this.level().isClientSide) return;

        for (Map.Entry<Holder<Attribute>, ResourceLocation> entry : appliedOffhandCurioModifiers.entries()) {
            AttributeInstance instance = this.getAttribute(entry.getKey());
            if (instance != null) {
                instance.removeModifier(entry.getValue());
            }
        }
        appliedOffhandCurioModifiers.clear();

        ItemStack offhand = this.getOffhandItem();
        if (offhand.isEmpty()) return;

        Set<String> slotIds = new LinkedHashSet<>(CuriosApi.getItemStackSlots(offhand, this.level()).keySet());
        if (offhand.getItem() instanceof SpellBook) {
            slotIds.add(Curios.SPELLBOOK_SLOT);
        }

        for (String slotId : slotIds) {
            SlotContext slotContext = new SlotContext(slotId, this, 0, false, true);
            ResourceLocation queryId = ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "offhand_curio_" + sanitizeModifierPath(slotId));
            Multimap<Holder<Attribute>, AttributeModifier> modifiers = CuriosApi.getAttributeModifiers(slotContext, queryId, offhand);
            for (Map.Entry<Holder<Attribute>, AttributeModifier> entry : modifiers.entries()) {
                AttributeInstance instance = this.getAttribute(entry.getKey());
                if (instance == null) continue;

                AttributeModifier mod = entry.getValue();
                String safePath = "offhand_curio/" + sanitizeModifierPath(slotId) + "/" + sanitizeModifierPath(mod.id().toString());
                ResourceLocation modId = ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, safePath);
                if (instance.getModifier(modId) != null) {
                    instance.removeModifier(modId);
                }
                instance.addTransientModifier(new AttributeModifier(modId, mod.amount(), mod.operation()));
                appliedOffhandCurioModifiers.put(entry.getKey(), modId);
            }
        }
    }

    private static String sanitizeModifierPath(String input) {
        return input.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9/._-]", "_");
    }

    public static List<AbstractSpell> extractSpellsFromSpellbook(ItemStack spellbook) {
        List<AbstractSpell> spells = new ArrayList<>();
        if (!MRUtils.isSpellbook(spellbook)) return spells;

        ISpellContainer container = ISpellContainer.get(spellbook);
        if (container != null && !container.isEmpty()) {
            container.getActiveSpells().forEach(spellSlot -> {
                AbstractSpell spell = spellSlot.spellData().getSpell();
                if (!ModTags.isSpellInTag(spell, ModTags.SPELL_BLACKLIST)
                        && ModTags.isSchoolInTag(spell.getSchoolType(), ModTags.SCHOOL_WHITELIST)) {
                    spells.add(spell);
                }
            });
        }
        return spells;
    }


    // Inventory

    @Override public SimpleContainer getInventory() { return inventory; }
    @Override public boolean canPickUpLoot() { return !isInMenuState(); }

    @Override
    protected void pickUpItem(ItemEntity itemEntity) {
        InventoryCarrier.pickUpItem(this, this, itemEntity);
        MRUtils.autoEquipBetterEquipment(this);
    }

    @Override
    public boolean wantsToPickUp(ItemStack stack) {
        if (isStunned()) return false;
        return !stack.isEmpty() && this.getInventory().canAddItem(stack);
    }

    public boolean hasItem(ItemStack itemStack, int count) {
        return this.getInventory().countItem(itemStack.getItem()) >= count;
    }

    public int getItemCount(ItemStack itemStack) {
        return this.getInventory().countItem(itemStack.getItem());
    }

    public void clearInventory() { this.getInventory().clearContent(); }

    @Override
    public void startDrinkingPotion() {
        super.startDrinkingPotion();

        if (this.level().isClientSide() || this instanceof LilacEntity) return;

        SimpleContainer inv = this.getInventory();
        List<ItemStack> foods = new ArrayList<>();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (!stack.isEmpty() && stack.has(DataComponents.FOOD)) {
                foods.add(stack);
            }
        }
        if (foods.isEmpty()) return;

        ItemStack chosen = foods.get(this.getRandom().nextInt(foods.size())).copy();
        PacketDistributor.sendToPlayersTrackingEntity(
                this, new SyncMercenaryDrinkPacket(this.getUUID(), chosen));
    }


    // Ranged attack

    @Override
    public void performRangedAttack(LivingEntity target, float distanceFactor) {
        archery.performRangedAttack(target, distanceFactor);
    }

    public boolean canPerformRangedAttack() { return archery.canPerformRangedAttack(); }
    public boolean isChargingArrow() { return archery.isChargingArrow(); }

    @Override
    public void startUsingItem(InteractionHand pHand) {
        super.startUsingItem(pHand);
    }


    // Name display

    @Deprecated
    public void updateCustomNameWithStars() {
        refreshDisplayName();
    }

    public void refreshDisplayName() {
        TitleManager.refreshDisplayName(this);
    }

    public void mutateTitleProgress(Consumer<TitleProgressData> mutator) {
        TitleProgressData data = this.getData(MRDataAttachments.TITLE_PROGRESS);
        mutator.accept(data);
        this.setData(MRDataAttachments.TITLE_PROGRESS, data);
    }

    // Interaction

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (level().isClientSide()) return InteractionResult.FAIL;
        if (player.level().isClientSide()) return InteractionResult.FAIL;

        InteractionResult result = MercenaryInteractionHandler.handleInteraction(this, player, hand);
        if (result != InteractionResult.PASS) return result;

        return super.mobInteract(player, hand);
    }

    // Exposed for the interaction handler.
    public void handleContractInteraction(Player player, ContractData contractData, ItemStack heldItem) {
        MercenaryInteractionHandler.handleContractInteraction(this, player, contractData, heldItem);
    }


    // Spawn initialization

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor pLevel, DifficultyInstance pDifficulty,
                                        MobSpawnType pReason, @Nullable SpawnGroupData pSpawnData) {
        RandomSource randomsource = Utils.random;

        if (!this.isInitialized()) {
            initializeStarLevel(randomsource);
            initializeAppearance(randomsource);
            initializePersonality(randomsource);
            initializeClassSpecifics(randomsource);
            initializeDefaultEquipment();
            initializeFearedEntity(randomsource);

            handlePostSpawnInitialization();

            HumanStatsManager.applyClassAttributes(this);

            this.setInitialized(true);

            refreshDisplayName();

            initializeClassSpells();

            initializeFearGoal();
            setGoalsInitialized(true);
        } else {
            if (areSpellsGenerated()) {
                MercenaryGoalManager.reapplyWithPersistedSpells(this);
                setGoalsInitialized(true);
            }
            initializeFearGoal();
        }

        if (!this.level().isClientSide) {
            PersonalityData personality = this.getData(MRDataAttachments.PERSONALITY);
            if (!personality.isInitialized()) {
                initializePersonality(Utils.random);
            }
        }

        return super.finalizeSpawn(pLevel, pDifficulty, pReason, pSpawnData);
    }

    protected void initializePersonality(RandomSource randomSource) {
        RandomSource deterministic = getDeterministicRandom();
        PersonalityInitializer.initializeFor(this, deterministic);
    }

    protected void initializeClassSpells() {
        if (!areSpellsGenerated()) {
            RandomSource randomSource = Utils.random;
            List<AbstractSpell> spells = generateSpellsForEntity(randomSource);
            setPersistedSpells(new ArrayList<>(spells));
            setSpellsGenerated(true);
            MercenaryGoalManager.applyForClass(this, spells);
        }
    }

    protected List<AbstractSpell> generateSpellsForEntity(RandomSource randomSource) {
        return SpellListGenerator.generateSpellsForEntity(this, randomSource);
    }

    protected void initializeClassSpecifics(RandomSource randomSource) {
        getCombatClass().initializeSpecifics(this, randomSource);
    }

    protected void initializeDefaultEquipment() {
        getCombatClass().applyStartingEquipment(this);
    }


    // Goal registration

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this) {
            @Override
            public boolean canUse() {
                PersonalityData personality = AbstractMercenaryEntity.this.getData(MRDataAttachments.PERSONALITY);
                if (personality != null && personality.getQuirks() != null && personality.getQuirks().contains(Quirk.CANT_SWIM)) {
                    return false;
                }
                return super.canUse();
            }
        });
        this.goalSelector.addGoal(2, new WizardRecoverGoal(this));
        this.goalSelector.addGoal(3, new HumanGoals.PatrolAroundPositionGoal(this, 0.8D, 10));
        this.goalSelector.addGoal(3, new HumanGoals.HumanFollowOwnerGoal(this, this::getSummoner, 1.3f, 15, 5, false, 25));
        this.goalSelector.addGoal(4, new HumanGoals.PickupMobDropsGoal(this));
        this.goalSelector.addGoal(9, new HumanGoals.ChairSittingGoal(this));
        this.goalSelector.addGoal(10, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(11, new LookAtPlayerGoal(this, Player.class, 8.0F));

        this.targetSelector.addGoal(1, new HumanGoals.SafeGenericOwnerHurtByTargetGoal(this, this::getSummoner));
        this.targetSelector.addGoal(2, new HumanGoals.SafeGenericOwnerHurtTargetGoal(this, this::getSummoner));
        this.targetSelector.addGoal(3, new HumanGoals.SafeGenericCopyOwnerTargetGoal(this, this::getSummoner));
        this.targetSelector.addGoal(4, new GenericHurtByTargetGoal(this, entity -> entity == getSummoner()).setAlertOthers());
        this.targetSelector.addGoal(5, new HumanGoals.SafeGenericProtectOwnerTargetGoal(this, this::getSummoner));
        this.targetSelector.addGoal(5, new HumanGoals.HumanHurtByTargetGoal(this));
        this.targetSelector.addGoal(6, new HumanGoals.AlliedHumanDefenseGoal(this));
        this.targetSelector.addGoal(1, new HumanGoals.NoFearTargetGoal(this));
        this.targetSelector.addGoal(7, new TacticalTargetSelectorGoal(this, getBattlefield()));
    }


    // Tick

    @Override
    public void tick() {
        super.tick();
        MercenaryTickHandler.tick(this);

        // Enforce empty offhand while holding a two-handed weapon
        if (!this.level().isClientSide() && BetterCombatCompat.isLoaded()
                && BetterCombatHelper.isTwoHanded(this.getMainHandItem())
                && !this.getOffhandItem().isEmpty()) {
            ItemStack offhand = this.getOffhandItem().copy();
            this.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            ItemStack leftover = this.getInventory().addItem(offhand);
            if (!leftover.isEmpty()) {
                this.spawnAtLocation(leftover);
            }
            this.updateOffhandCurioAttributes();
            this.refreshSpellsAfterEquipmentChange();
        }

        if (!this.level().isClientSide() && FamiliarsCompat.isLoaded()) {
            FamiliarsCompat.tickMercenary(this);
        }

        // Check safe-zone status once per second
        if (!this.level().isClientSide() && this.tickCount % 20 == 0) {
            this.isInsideTavern = TavernInteractionHandler.isPositionInTavern((ServerLevel) this.level(), this.blockPosition());

            // If they just entered the tavern, force them to drop aggro on friends/keepers
            if (this.isInsideTavern && this.getTarget() != null) {
                if (this.getTarget() instanceof AbstractMercenaryEntity || this.getTarget() instanceof TavernKeeperEntity) {
                    this.setTarget(null);
                }
            }
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (auxTargetSelector != null && tickCount % 4 == 0 && tickCount > 1) {
            auxTargetSelector.tick();
        }
    }

    // Contract utilities

    public void clearContract() {
        ContractData contractData = this.getData(MRDataAttachments.CONTRACT_DATA);
        contractData.clearContract(this.level());
        this.setSummoner(null);
        if (this.getTarget() != null) this.setTarget(null);
        this.setLastHurtByMob(null);
        if (this.isPatrolMode()) {
            this.setPatrolMode(false);
            this.setPatrolPosition(BlockPos.ZERO);
        }
        clearDisabledSpells();
    }

    public void clearCombatState() {
        if (this.getTarget() != null) this.setTarget(null);
        this.setLastHurtByMob(null);
        this.setLastHurtMob(null);
        this.getNavigation().stop();
        if (this.getMagicData() != null && this.getMagicData().isCasting()) {
            this.cancelCast();
        }
    }

    public boolean isInCombat() {
        LivingEntity target = this.getTarget();
        if (target != null) {
            if (target.isAlive() && target.level() == this.level()) {
                return true;
            }
            this.setTarget(null);
        }

        LivingEntity lastHurt = this.getLastHurtByMob();
        if (lastHurt != null) {
            if (lastHurt.isAlive() && lastHurt.level() == this.level()
                    && this.tickCount - this.getLastHurtByMobTimestamp() < 100) {
                return true;
            }
            if (lastHurt.level() != this.level()) {
                this.setLastHurtByMob(null);
            }
        }

        return this.getMagicData() != null && this.getMagicData().isCasting();
    }


    // State checks & damage handling

    @Override
    public boolean isImmobile() {
        if (isSittingInChair() || isStunned() || isInMenuState()) return true;
        return super.isImmobile();
    }

    @Override
    public Pose getPose() {
        if (isSittingInChair() || isStunned()) return Pose.SITTING;
        return super.getPose();
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        if (isSittingInChair() || this.isStunned()) return false;

        if (this.isInsideTavern) {
            if (target instanceof AbstractMercenaryEntity || target instanceof TavernKeeperEntity) {
                return false;
            }
        }

        PersonalityData personality = this.getData(MRDataAttachments.PERSONALITY);
        if (personality != null && personality.getQuirks() != null && personality.getQuirks().contains(Quirk.HATES_RAIN)) {
            // If contracted and currently standing in rain
            if (this.getSummoner() != null && this.level().isRainingAt(this.blockPosition())) {
                return false;
            }
        }

        return super.canAttack(target);
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (isSittingInChair() && target != null) unsitFromChair();
        if (this.isStunned() && target != null) return;
        super.setTarget(target);
    }

    @Override public boolean isPushable() { return !isSittingInChair() && super.isPushable(); }

    @Override
    public void travel(Vec3 travelVector) {
        if (isInMenuState() || isSittingInChair() || this.isStunned()) {
            super.travel(Vec3.ZERO);
            return;
        }
        super.travel(travelVector);
    }

    @Override
    public boolean shouldSheathSword() {
        if (this.renderingDualWield || (BetterCombatCompat.isLoaded()
                && (BetterCombatHelper.isTwoHanded(this.getMainHandItem())
                        || BetterCombatHelper.isDualWielding(this)))) {
            return false;
        }
        return true;
    }

    private transient boolean renderingDualWield = false;

    public void setRenderingDualWield(boolean renderingDualWield) {
        this.renderingDualWield = renderingDualWield;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        if (this.isInsideTavern && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && (source.getEntity() instanceof AbstractMercenaryEntity || source.getEntity() instanceof TavernKeeperEntity)) {
            return true;
        }

        if (isStunned() && (this.isExclusiveMercenary() || !(source.getDirectEntity() instanceof BloodArrowEntity))) return true;
        if (source.getEntity() != null && source.getEntity().is(this.getSummoner())) return true;
        if (source.getEntity() instanceof AbstractMercenaryEntity human
                && human.getSummoner() != null
                && human.getSummoner().is(this.getSummoner())) {
            return true;
        }
        return super.isInvulnerableTo(source);
    }

    @Override
    public boolean canBeAffected(MobEffectInstance pPotioneffect) {
        if (isStunned()) return false;
        if (TitleManager.isImmuneTo(this, pPotioneffect.getEffect())) {
            return false;
        }
        return super.canBeAffected(pPotioneffect);
    }

    @Override public boolean isPickable() { return super.isPickable(); }

    @Override
    public boolean canBeSeenAsEnemy() {
        if (isStunned()) return false;
        return super.canBeSeenAsEnemy();
    }

    @Override
    protected void dropEquipment() {
        if (this.getSummonerUUID() != null) {
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                this.setDropChance(slot, 1.0F);
            }
        }
        super.dropEquipment();
    }

    @Override
    public boolean hurt(DamageSource pSource, float pAmount) {
        if (isStunned()) {
            if (!this.isExclusiveMercenary() && pSource.getDirectEntity() instanceof BloodArrowEntity) {
                this.setImmortal(false);
                return super.hurt(pSource, pAmount);
            }
            return false;
        }

        if (isInMenuState()) forceCloseContractorMenu();
        if (isSittingInChair() && pAmount > 0) unsitFromChair();
        if (level().isClientSide) return false;

        boolean hasTwoHanded = BetterCombatCompat.isLoaded() && BetterCombatHelper.isTwoHanded(this.getMainHandItem());
        boolean isDualWielding = BetterCombatCompat.isLoaded() && BetterCombatHelper.isDualWielding(this);
        boolean hasShieldEquipped = this.getOffhandItem().getItem() instanceof ShieldItem;

        boolean canParry = this.isAggressive()
                && !isImmobile()
                && !isAnimating()
                && this.hasShield()
                && (hasShieldEquipped || hasTwoHanded || isDualWielding)
                && pSource.getEntity() != null
                && pSource.getSourcePosition() != null
                && pSource.getSourcePosition().subtract(this.position()).normalize().dot(this.getForward()) >= 0.35
                && !pSource.is(DamageTypeTags.BYPASSES_INVULNERABILITY);

        if (canParry && this.random.nextFloat() < 0.25) {
            serverTriggerAnimation(hasTwoHanded ? "bc_two_handed_parry" : "offhand_parry");
            this.playSound(SoundRegistry.FIRE_DAGGER_PARRY.get());
            return false;
        }

        // Process the actual damage
        boolean wasHurt = super.hurt(pSource, pAmount);

        // TAVERN BRAWL LOGIC! >:)
        if (wasHurt && this.isInsideTavern) {
            Entity attacker = pSource.getEntity();

            if (attacker instanceof LivingEntity livingAttacker && !(attacker instanceof AbstractMercenaryEntity) &&
                    !(attacker instanceof TavernKeeperEntity)) {

                // Create a 20-block search area around the attacked mercenary
                AABB alertBox = this.getBoundingBox().inflate(20.0D);

                // Sweep for all nearby mercenaries and make them aggressive
                List<AbstractMercenaryEntity> allies = this.level().getEntitiesOfClass(AbstractMercenaryEntity.class, alertBox);
                for (AbstractMercenaryEntity ally : allies) {
                    if (ally != this && ally.isAlive()) {
                        ally.setTarget(livingAttacker);
                    }
                }
            }
        }

        return wasHurt;
    }

    private void forceCloseContractorMenu() {
        if (!isInMenuState()) return;

        UUID contractorUUID = this.summonerUUID;
        if (contractorUUID != null && !level().isClientSide) {
            Player contractor = level().getPlayerByUUID(contractorUUID);
            if (contractor instanceof ServerPlayer serverPlayer) {
                serverPlayer.closeContainer();
            }
        }
        setMenuState(false);
    }


    // Death & add-to-level

    @Override
    public void die(DamageSource damageSource) {
        if (!level().isClientSide && !isImmortal()) {
            if (FamiliarsCompat.isLoaded()) {
                FamiliarsCompat.onMercenaryPermanentDeath(this);
            }
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                ItemStack itemStack = inventory.getItem(i);
                if (!itemStack.isEmpty()) {
                    ItemEntity itemEntity = new ItemEntity(level(),
                            getX(), getY() + 0.5, getZ(), itemStack);
                    itemEntity.setDefaultPickUpDelay();
                    level().addFreshEntity(itemEntity);
                }
            }
        }
        super.die(damageSource);
    }

    @Override
    public void onAddedToLevel() {
        if (!this.level().isClientSide) {
            if(this.isInitialized()){
                updateSpellbookSpells();
                refreshSpellsAfterEquipmentChange();
            }

            PersonalityData data = this.getData(MRDataAttachments.PERSONALITY);
            if (!data.isInitialized()){
                PersonalityInitializer.initializeFor(this, getDeterministicRandom());
            }
        }
        super.onAddedToLevel();
    }

    // SupportMob

    @Nullable private LivingEntity supportTarget;

    @Nullable
    @Override
    public LivingEntity getSupportTarget() { return supportTarget; }

    @Override
    public void setSupportTarget(LivingEntity target) { this.supportTarget = target; }

    // Auxiliary goal selector

    /**
     * Secondary selector for goals that must run outside the main goal/target selectors — currently only the support-target acquisition goal.
     * Created lazily, so classes that don't use it never allocate one and the tick below is skipped entirely.
     */
    @Nullable private GoalSelector auxTargetSelector;

    public GoalSelector getAuxTargetSelector() {
        if (auxTargetSelector == null) {
            auxTargetSelector = new GoalSelector(level().getProfilerSupplier());
        }
        return auxTargetSelector;
    }

    public void clearAuxGoals() {
        if (auxTargetSelector != null) auxTargetSelector.removeAllGoals(g -> true);
    }


    // Animation

    private float pendingAnimationSpeed = 1.0f;

    @Override
    public void playAnimation(String animationId) {
        float speed = 1.0f;
        String resolvedId = animationId;
        if (animationId != null && animationId.startsWith("bc_s|")) {
            String rest = animationId.substring(5);
            int pipe = rest.indexOf('|');
            if (pipe > 0) {
                try {
                    speed = Float.parseFloat(rest.substring(0, pipe));
                    resolvedId = rest.substring(pipe + 1);
                } catch (NumberFormatException ignored) {}
            }
        }
        try {
            pendingAnimationSpeed = speed;
            animationToPlay = RawAnimation.begin().thenPlay(resolvedId);
        } catch (Exception ignored) {
            MagicRealms.LOGGER.error("Entity {} Failed to play animation: {}", this, animationId);
        }
    }

    private PlayState predicate(AnimationState<AbstractMercenaryEntity> animationEvent) {
        var controller = animationEvent.getController();
        if (this.animationToPlay != null) {
            controller.setAnimationSpeed(this.pendingAnimationSpeed);
            controller.forceAnimationReset();
            controller.setAnimation(animationToPlay);
            animationToPlay = null;
            return PlayState.CONTINUE;
        }
        if (controller.getCurrentAnimation() != null && controller.hasAnimationFinished()) {
            return PlayState.STOP;
        }
        return PlayState.CONTINUE;
    }

    private PlayState predicateArcher(AnimationState<AbstractMercenaryEntity> animationEvent) {
        var controller = animationEvent.getController();

        if (archery.shouldPlayChargeAnimation() && archery.isChargingArrow()) {
            var currentAnim = controller.getCurrentAnimation();
            boolean needsNewAnimation = currentAnim == null
                    || !currentAnim.animation().name().equals("charge_arrow");
            if (needsNewAnimation) {
                controller.forceAnimationReset();
                controller.setAnimation(RawAnimation.begin().thenPlay("charge_arrow"));
            }
            return PlayState.CONTINUE;
        }

        if (this.animationToPlay != null) {
            controller.forceAnimationReset();
            controller.setAnimation(animationToPlay);
            animationToPlay = null;
            return PlayState.CONTINUE;
        }

        return PlayState.STOP;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllerRegistrar) {
        if (this.isArcher()) controllerRegistrar.add(archerController);
        else controllerRegistrar.add(meleeController);
        super.registerControllers(controllerRegistrar);
    }

    @Override
    public boolean isAnimating() {
        boolean meleeAnimating = meleeController.getAnimationState() == AnimationController.State.RUNNING
                && !meleeController.hasAnimationFinished();
        boolean archerAnimating = false;
        if (this.isArcher()) {
            archerAnimating = archerController.getAnimationState() == AnimationController.State.RUNNING
                    && !archerController.hasAnimationFinished();
        }
        return meleeAnimating || archerAnimating || super.isAnimating();
    }


    // Summoning

    @Nullable
    public UUID getBoundFamiliarUUID() {
        return boundFamiliarUUID;
    }

    public void setBoundFamiliarUUID(@Nullable UUID boundFamiliarUUID) {
        this.boundFamiliarUUID = boundFamiliarUUID;
    }

    @Nullable
    public ResourceLocation getBoundFamiliarType() {
        return boundFamiliarType;
    }

    public void setBoundFamiliarType(@Nullable ResourceLocation boundFamiliarType) {
        this.boundFamiliarType = boundFamiliarType;
    }

    public LivingEntity getSummoner() {
        return OwnerHelper.getAndCacheOwner(level(), cachedSummoner, summonerUUID);
    }

    @Nullable
    public UUID getSummonerUUID() {
        return this.summonerUUID;
    }

    public void setSummoner(@Nullable LivingEntity owner) {
        if (owner != null) {
            this.summonerUUID = owner.getUUID();
            this.cachedSummoner = owner;
        } else {
            this.summonerUUID = null;
            this.cachedSummoner = null;
        }
    }

    @Override
    public boolean isAlliedTo(Entity pEntity) {
        return super.isAlliedTo(pEntity) || isAlliedHelper(pEntity);
    }

    private boolean isAlliedHelper(Entity entity) {
        if (FamiliarsCompat.isLoaded() && FamiliarsCompat.isAlliedFamiliar(this, entity)) {
            return true;
        }
        var owner = getSummoner();
        if (owner == null) return false;
        if (entity.is(owner)) return true;

        if (entity instanceof IMagicSummon magicSummon) {
            var otherOwner = magicSummon.getSummoner();
            return otherOwner != null && (owner == otherOwner || otherOwner.isAlliedTo(otherOwner));
        } else if (entity instanceof AbstractMercenaryEntity humanEntity) {
            var otherOwner = humanEntity.getSummoner();
            return otherOwner != null && (owner == otherOwner || otherOwner.isAlliedTo(otherOwner));
        } else if (entity instanceof OwnableEntity tamableAnimal) {
            var otherOwner = tamableAnimal.getOwner();
            return otherOwner != null && (owner == otherOwner || otherOwner.isAlliedTo(otherOwner));
        }
        return false;
    }

    protected boolean isHostileHuman() { return false; }


    // Navigation

    @Override public boolean guardsBlocks() { return false; }
    @Override public boolean isHostileTowards(LivingEntity pTarget) {
        return super.isHostileTowards(pTarget);
    }
    @Override protected PathNavigation createNavigation(Level pLevel) { return new NotIdioticNavigation(this, pLevel); }

    public static AttributeSupplier.Builder prepareAttributes() {
        return LivingEntity.createLivingAttributes()
                .add(Attributes.ATTACK_DAMAGE, 3.0)
                .add(Attributes.ATTACK_KNOCKBACK, 0.0)
                .add(Attributes.MAX_HEALTH, 1.0)
                .add(Attributes.FOLLOW_RANGE, 24.0)
                .add(Attributes.ENTITY_INTERACTION_RANGE, 3)
                .add(Attributes.MOVEMENT_SPEED, .25)
                .add(Attributes.ARMOR, 0.0)
                .add(Attributes.ARMOR_TOUGHNESS, 0.0)
                .add(Attributes.ATTACK_SPEED, 4.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.0)
                .add(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE, 0.0)
                .add(Attributes.MAX_ABSORPTION, 0.0)
                .add(Attributes.SAFE_FALL_DISTANCE, 3.0)
                .add(Attributes.FALL_DAMAGE_MULTIPLIER, 1.0)
                .add(Attributes.BURNING_TIME, 1.0)
                .add(Attributes.OXYGEN_BONUS, 0.0)
                .add(Attributes.WATER_MOVEMENT_EFFICIENCY, 0.0)
                .add(Attributes.MOVEMENT_EFFICIENCY, 0.0)
                .add(Attributes.STEP_HEIGHT, 0.6)
                .add(Attributes.SCALE, 1.0)
                .add(Attributes.GRAVITY, 0.08);
    }

    @Override public boolean requiresCustomPersistence() { return true; }
    @Override public boolean removeWhenFarAway(double pDistanceToClosestPlayer) { return false; }


    // Data sync & NBT

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder pBuilder) {
        super.defineSynchedData(pBuilder);
        pBuilder.define(DATA_FLAGS_ID, (byte) 0);
        pBuilder.define(GENDER, 0);
        pBuilder.define(COMBAT_CLASS_ID, CombatClasses.FALLBACK.toString());
        pBuilder.define(ENTITY_NAME, "");
        pBuilder.define(FACTION, GodsReputationData.GodFaction.NEUTRAL.getId());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);

        // Flags byte
        compound.putBoolean("Initialized", isInitialized());
        compound.putBoolean("HasShield", hasShield());
        compound.putBoolean("IsArcher", isArcher());
        compound.putBoolean("PatrolMode", isPatrolMode());
        compound.putBoolean("IsImmortal", isImmortal());
        compound.putBoolean("IsStunned", isStunned());
        compound.putBoolean("IsSitting", isSittingInChair());
        compound.putBoolean("IsInMenuState", isInMenuState());

        // Synched entity data we still own
        compound.putInt("Gender", this.entityData.get(GENDER));
        ResourceLocation raw = getCombatClassId();
        compound.putString("CombatClassId", raw != null ? raw.toString() : CombatClasses.FALLBACK.toString());
        compound.putString("EntityName", this.entityData.get(ENTITY_NAME));
        compound.putString("Faction", this.entityData.get(FACTION));

        // Transient runtime fields we still persist
        compound.putInt("StunTimer", this.stunTimer);
        compound.putInt("SanctuaryStunCount", this.sanctuaryStunCount);

        // Owner / inventory / spellbook
        OwnerHelper.serializeOwner(compound, summonerUUID);
        this.writeInventoryToTag(compound, this.registryAccess());

        if (!spellbookSpells.isEmpty()) {
            ListTag spellbookSpellsTag = new ListTag();
            for (AbstractSpell spell : spellbookSpells) {
                spellbookSpellsTag.add(StringTag.valueOf(spell.getSpellResource().toString()));
            }
            compound.put("SpellbookSpells", spellbookSpellsTag);
        }
        if (!lastEquippedSpellbook.isEmpty()) {
            CompoundTag spellbookTag = new CompoundTag();
            lastEquippedSpellbook.save(this.registryAccess(), spellbookTag);
            compound.put("LastEquippedSpellbook", spellbookTag);
        }
        if (!disabledSpells.isEmpty()) {
            ListTag disabledSpellsTag = new ListTag();
            for (String spellName : disabledSpells) {
                disabledSpellsTag.add(StringTag.valueOf(spellName));
            }
            compound.put("DisabledSpells", disabledSpellsTag);
        }

        compound.putBoolean("RequiresCustomPersistence", true);
        if (boundFamiliarUUID != null) {
            compound.putUUID("BoundFamiliarUUID", boundFamiliarUUID);
        }
        if (boundFamiliarType != null) {
            compound.putString("BoundFamiliarType", boundFamiliarType.toString());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);

        // Flags byte
        byte flags = 0;
        if (compound.getBoolean("Initialized")) flags |= FLAG_INITIALIZED;
        if (compound.getBoolean("HasShield")) flags |= FLAG_HAS_SHIELD;
        if (compound.getBoolean("IsArcher")) flags |= FLAG_IS_ARCHER;
        if (compound.getBoolean("PatrolMode")) flags |= FLAG_PATROL_MODE;
        if (compound.getBoolean("IsImmortal")) flags |= FLAG_IS_IMMORTAL;
        if (compound.getBoolean("IsStunned")) flags |= FLAG_IS_STUNNED;
        if (compound.getBoolean("IsSitting")) flags |= FLAG_IS_SITTING;
        if (compound.getBoolean("IsInMenuState")) flags |= FLAG_IS_IN_MENU_STATE;
        this.entityData.set(DATA_FLAGS_ID, flags);

        if (compound.hasUUID("BoundFamiliarUUID")) {
            this.boundFamiliarUUID = compound.getUUID("BoundFamiliarUUID");
        } else {
            this.boundFamiliarUUID = null;
        }
        if (compound.contains("BoundFamiliarType")) {
            this.boundFamiliarType = ResourceLocation.tryParse(compound.getString("BoundFamiliarType"));
        } else {
            this.boundFamiliarType = null;
        }

        this.entityData.set(GENDER, compound.getInt("Gender"));
        if (compound.contains("CombatClassId")) {
            setCombatClass(ResourceLocation.tryParse(compound.getString("CombatClassId")));
        } else if (compound.contains("EntityClass")) {
            // legacy: could be the enum name string or an ordinal int
            CombatClass resolved = null;
            String legacyName = compound.getString("EntityClass");
            if (!legacyName.isEmpty()) {
                resolved = CombatClasses.resolve(legacyName);
            }
            if (resolved == null) {
                resolved = switch (compound.getInt("EntityClass")) {
                    case 0 -> CombatClasses.get(MRCombatClasses.MAGE);
                    case 1 -> CombatClasses.get(MRCombatClasses.ROGUE);
                    case 2 -> CombatClasses.get(MRCombatClasses.WARRIOR);
                    default -> null;
                };
            }
            setCombatClass(resolved != null ? resolved : CombatClasses.getOrFallback(null));
        }

        if (compound.contains("Faction")) {
            this.entityData.set(FACTION, compound.getString("Faction"));
        }
        String savedName = compound.getString("EntityName");
        this.entityData.set(ENTITY_NAME, savedName);
        if (!savedName.isEmpty()) updateCustomNameWithStars();

        this.stunTimer = compound.getInt("StunTimer");
        this.sanctuaryStunCount = compound.getInt("SanctuaryStunCount");

        disabledSpells.clear();
        if (compound.contains("DisabledSpells", 9)) {
            ListTag disabledSpellsTag = compound.getList("DisabledSpells", 8);
            for (int i = 0; i < disabledSpellsTag.size(); i++) {
                String spellName = disabledSpellsTag.getString(i);
                if (!spellName.isEmpty()) {
                    disabledSpells.add(spellName);
                }
            }
        }

        // Legacy NBT migration for pre-attachment saves
        MRUtils.migrateLegacyNbtIfNeeded(compound, getIdentity(), getChairData(), getPatrolData(), getFearData());

        this.summonerUUID = OwnerHelper.deserializeOwner(compound);

        initializeFearGoal();
    }


    // Flag byte helpers

    private boolean getFlag(byte flag) {
        return (this.entityData.get(DATA_FLAGS_ID) & flag) != 0;
    }

    private void setFlag(byte flag, boolean value) {
        byte currentFlags = this.entityData.get(DATA_FLAGS_ID);
        if (value) this.entityData.set(DATA_FLAGS_ID, (byte) (currentFlags | flag));
        else this.entityData.set(DATA_FLAGS_ID, (byte) (currentFlags & ~flag));
    }
}