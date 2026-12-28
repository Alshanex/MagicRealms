package net.alshanex.magic_realms.entity.marcus;

import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.capabilities.magic.MagicManager;
import io.redspace.ironsspellbooks.damage.ISSDamageTypes;
import io.redspace.ironsspellbooks.entity.mobs.abstract_spell_casting_mob.AbstractSpellCastingMob;
import io.redspace.ironsspellbooks.entity.mobs.frozen_humanoid.FrozenHumanoid;
import io.redspace.ironsspellbooks.particle.BlastwaveParticleOptions;
import io.redspace.ironsspellbooks.registries.ItemRegistry;
import io.redspace.ironsspellbooks.registries.MobEffectRegistry;
import io.redspace.ironsspellbooks.registries.SoundRegistry;
import io.redspace.ironsspellbooks.util.ParticleHelper;
import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.entity.chimera.ChimeraEntity;
import net.alshanex.magic_realms.entity.humans.AbstractMercenaryEntity;
import net.alshanex.magic_realms.registry.MRDataComponentRegistry;
import net.alshanex.magic_realms.registry.MREntityRegistry;
import net.alshanex.magic_realms.registry.MRItems;
import net.alshanex.magic_realms.registry.MRSpellRegistry;
import net.alshanex.magic_realms.world.dimension.MRDimensions;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.pixeldreamstudios.rpgdialogue.murmur.MurmurManager;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import javax.annotation.Nullable;
import java.util.List;
import io.redspace.ironsspellbooks.api.util.CameraShakeData;
import io.redspace.ironsspellbooks.api.util.CameraShakeManager;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.alshanex.magic_realms.Config;
import net.alshanex.magic_realms.entity.humans.AbstractMercenaryEntity;
import net.alshanex.magic_realms.events.ServerEvents;
import net.alshanex.magic_realms.spells.MRBossSpellHelper;
import net.alshanex.magic_realms.util.ModTags;
import net.alshanex.magic_realms.world.dimension.MarcusSanctuarySavedData;
import net.alshanex.magic_realms.world.dimension.MRDimensions;
import net.minecraft.core.Holder;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;

public class MarcusEntity extends AbstractSpellCastingMob implements Enemy {
    private static final EntityDataAccessor<Integer> DATA_PHASE =
            SynchedEntityData.defineId(MarcusEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_TRANSITIONING =
            SynchedEntityData.defineId(MarcusEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_STUNNED =
            SynchedEntityData.defineId(MarcusEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_FRENZY =
            SynchedEntityData.defineId(MarcusEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DATA_ICE_COAT =
            SynchedEntityData.defineId(MarcusEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_DYING =
            SynchedEntityData.defineId(MarcusEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_INTRO_STATE =
            SynchedEntityData.defineId(MarcusEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<CompoundTag> DATA_SCATTERED_PARTS =
            SynchedEntityData.defineId(MarcusEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<Integer> DATA_DEATH_TICKS =
            SynchedEntityData.defineId(MarcusEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> DATA_BOSS_BAR_ID =
            SynchedEntityData.defineId(MarcusEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Float> DATA_SHIELD_BAR =
            SynchedEntityData.defineId(MarcusEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_BLIZZARD =
            SynchedEntityData.defineId(MarcusEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_SUMMONING_BLIZZARD =
            SynchedEntityData.defineId(MarcusEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_THICK_BLIZZARD =
            SynchedEntityData.defineId(MarcusEntity.class, EntityDataSerializers.BOOLEAN);

    public static final int INTRO_SITTING = 0;
    public static final int INTRO_PREPARING = 1;
    public static final int INTRO_SLAM = 2;
    public static final int INTRO_ACTIVE = 3;

    private static final ResourceLocation PHASE_2_BLOOD_MOD = ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "marcus_p2_blood");
    private static final ResourceLocation PHASE_3_BLOOD_MOD = ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "marcus_p3_blood");
    private static final ResourceLocation PHASE_3_SPEED_MOD = ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "marcus_p3_speed");
    private static final ResourceLocation PHASE_3_CAST_MOD = ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "marcus_p3_cast");
    private static final ResourceLocation BLIZZARD_SPEED_MOD = ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "marcus_blizzard_speed");
    private static final ResourceLocation CONFIG_MOD_ID = ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "config");

    private static final int TRANSITION_TICKS = 60;
    private static final int BLIZZARD_SUMMON_TICKS = 45;
    private static final int CLONE_SUMMON_COOLDOWN_TICKS = 200; // 10 seconds
    private static final int CLONE_SWAP_INTERVAL_TICKS = 80; // 4 seconds
    private static final int FRENZY_DURATION_TICKS = 300; // 15 seconds
    private static final int STUN_DURATION_TICKS = 200; // 10 seconds
    private static final int DEATH_DURATION_TICKS = 600; // 30 seconds (waits for final murmur + vanish)

    private final AnimatableInstanceCache marcusCache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossEvent = new ServerBossEvent(
            Component.translatable("entity.magic_realms.marcus"),
            BossEvent.BossBarColor.BLUE,
            BossEvent.BossBarOverlay.NOTCHED_10
    );

    private int transitionTimer = 0;
    private int phaseMurmurWaitTicks = 0;
    private float lockedPhaseYaw = 0.0f;
    private int pendingPhaseAfterTransition = 1;
    private int frenzyTimer = 0;
    private int stunTimer = 0;
    private int customDeathTicks = 0;
    private int introTimer = 0;
    private boolean hasSpokenIntro = false;
    private boolean blizzardTriggeredInPhase1 = false;
    private int blizzardSummonTimer = 0;
    private int cloneSummonCooldown = 0;
    private int cloneSwapCooldown = 0;
    private int thickBlizzardTimer = 0;
    private int thickBlizzardCooldown = 80;
    private boolean castDrumBanged = false;
    private boolean killedByTupilaq = false;
    private DamageSource pendingDeathSource = null;
    private LivingEntity lastAttackerEntity = null;
    private int lastAttackerTicks = 0;
    private final List<ResourceLocation> scatteredPartPool = new ArrayList<>();
    private final List<Vec3> scatteredPartPositions = new ArrayList<>();
    private final Map<UUID, Float> recentThreatByUuid = new HashMap<>();

    public MarcusEntity(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 250;
        if (!level.isClientSide) {
            this.entityData.set(DATA_BOSS_BAR_ID, this.bossEvent.getId().toString());
        }
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (!this.level().isClientSide) {
            applyConfigModifiers();
        }
    }

    private void applyConfigModifiers() {
        double extraHealth = Config.marcusAdditionalHealth;
        if (extraHealth != 0.0) {
            var healthAttr = this.getAttribute(Attributes.MAX_HEALTH);
            if (healthAttr != null && !healthAttr.hasModifier(CONFIG_MOD_ID)) {
                boolean wasFullHealth = this.getHealth() >= this.getMaxHealth() - 0.1f;
                healthAttr.addPermanentModifier(new AttributeModifier(CONFIG_MOD_ID, extraHealth, AttributeModifier.Operation.ADD_VALUE));
                if (wasFullHealth) {
                    this.setHealth(this.getMaxHealth());
                }
            }
        }

        double extraPower = Config.marcusAdditionalSpellPower;
        if (extraPower != 0.0) {
            var iceAttr = this.getAttribute(AttributeRegistry.ICE_SPELL_POWER);
            if (iceAttr != null && !iceAttr.hasModifier(CONFIG_MOD_ID)) {
                iceAttr.addPermanentModifier(new AttributeModifier(CONFIG_MOD_ID, extraPower, AttributeModifier.Operation.ADD_VALUE));
            }
            var bloodAttr = this.getAttribute(AttributeRegistry.BLOOD_SPELL_POWER);
            if (bloodAttr != null && !bloodAttr.hasModifier(CONFIG_MOD_ID)) {
                bloodAttr.addPermanentModifier(new AttributeModifier(CONFIG_MOD_ID, extraPower, AttributeModifier.Operation.ADD_VALUE));
            }
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return AbstractSpellCastingMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 1000.0)
                .add(Attributes.ATTACK_DAMAGE, 10.0)
                .add(Attributes.ARMOR, 8.0)
                .add(Attributes.ARMOR_TOUGHNESS, 4.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.75)
                .add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.FOLLOW_RANGE, 48.0)
                .add(AttributeRegistry.MAX_MANA, 2000.0)
                .add(AttributeRegistry.ICE_SPELL_POWER, 1.2)
                .add(AttributeRegistry.BLOOD_SPELL_POWER, 1.0)
                .add(AttributeRegistry.ICE_MAGIC_RESIST, 0.50)
                .add(AttributeRegistry.BLOOD_MAGIC_RESIST, 0.50);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_PHASE, 1);
        builder.define(DATA_TRANSITIONING, false);
        builder.define(DATA_STUNNED, false);
        builder.define(DATA_FRENZY, false);
        builder.define(DATA_ICE_COAT, 0.70f);
        builder.define(DATA_DYING, false);
        builder.define(DATA_INTRO_STATE, INTRO_ACTIVE);
        builder.define(DATA_SCATTERED_PARTS, new CompoundTag());
        builder.define(DATA_DEATH_TICKS, 0);
        builder.define(DATA_BOSS_BAR_ID, "");
        builder.define(DATA_SHIELD_BAR, 0.0f);
        builder.define(DATA_BLIZZARD, false);
        builder.define(DATA_SUMMONING_BLIZZARD, false);
        builder.define(DATA_THICK_BLIZZARD, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MarcusCloneSeparationGoal(this, 1.15));
        this.goalSelector.addGoal(2, new MarcusCombatGoal(this));
        this.goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.9));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new MarcusTargetGoal(this));
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        return InteractionResult.FAIL;
    }

    // Phase & State Getters/Setters

    public int getPhase() { return this.entityData.get(DATA_PHASE); }
    public void setPhase(int phase) { this.entityData.set(DATA_PHASE, phase); }
    public boolean isTransitioning() { return this.entityData.get(DATA_TRANSITIONING); }
    public boolean isStunned() { return this.entityData.get(DATA_STUNNED); }
    public boolean isPhase3Frenzy() { return getPhase() == 3 && this.entityData.get(DATA_FRENZY); }
    public boolean isDying() { return this.entityData.get(DATA_DYING); }
    public float getIceCoat() { return this.entityData.get(DATA_ICE_COAT); }
    public boolean isBlizzardActive() { return this.entityData.get(DATA_BLIZZARD); }
    public boolean isSummoningBlizzard() { return this.entityData.get(DATA_SUMMONING_BLIZZARD); }
    public boolean isThickBlizzard() { return this.entityData.get(DATA_THICK_BLIZZARD); }
    public int getCloneSummonCooldown() { return this.cloneSummonCooldown; }

    public LivingEntity getLastAttackerEntity() {
        return (this.lastAttackerEntity != null && this.lastAttackerEntity.isAlive() && this.lastAttackerTicks > 0)
                ? this.lastAttackerEntity : null;
    }

    public float getDeathFadeAlpha(float partialTicks) {
        if (!isDying()) return 1.0f;
        float progress = (this.entityData.get(DATA_DEATH_TICKS) + partialTicks) / (float) DEATH_DURATION_TICKS;
        return Mth.clamp(1.0f - progress, 0.0f, 1.0f);
    }
    public int getIntroState() { return this.entityData.get(DATA_INTRO_STATE); }
    public void setIntroState(int state) {
        this.entityData.set(DATA_INTRO_STATE, state);
        this.bossEvent.setVisible(state == INTRO_ACTIVE);
    }

    @Override
    public boolean isAlliedTo(Entity other) {
        if (other instanceof MarcusIceCloneEntity clone && this.getUUID().equals(clone.getMasterUUID())) {
            return true;
        }
        if (other instanceof ChimeraEntity chimera && this.getUUID().equals(chimera.getMasterUUID().orElse(null))) {
            return !chimera.hasBetrayedMaster() && !this.isStunned();
        }
        return super.isAlliedTo(other);
    }

    @Override
    public boolean isPickable() {
        return getIntroState() == INTRO_ACTIVE && super.isPickable();
    }

    @Override
    public boolean isPushable() {
        return getIntroState() == INTRO_ACTIVE && !isTransitioning() && !isSummoningBlizzard() && !isStunned() && super.isPushable();
    }

    @Override
    public boolean canFreeze() {
        return false;
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        if (effect.is(MobEffectRegistry.CHILLED)) {
            return false;
        }
        return super.canBeAffected(effect);
    }

    @Override
    public boolean isInvulnerable() {
        return getIntroState() != INTRO_ACTIVE || isSummoningBlizzard() || super.isInvulnerable();
    }

    @Override
    protected boolean isImmobile() {
        return getIntroState() != INTRO_ACTIVE || isTransitioning() || isSummoningBlizzard() || isStunned() || isDying() || super.isImmobile();
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    // Tick & Boss AI

    @Override
    public void tick() {
        super.tick();
        if (this.getTicksFrozen() > 0) {
            this.setTicksFrozen(0);
        }
        if (level().isClientSide) return;

        if (this.lastAttackerTicks > 0) {
            this.lastAttackerTicks--;
            if (this.lastAttackerTicks == 0) {
                this.lastAttackerEntity = null;
            }
        }
        if (this.tickCount % 20 == 0 && !this.recentThreatByUuid.isEmpty()) {
            var it = this.recentThreatByUuid.entrySet().iterator();
            while (it.hasNext()) {
                var e = it.next();
                float decayed = e.getValue() * 0.85f - 0.5f;
                if (decayed <= 0.1f) it.remove();
                else e.setValue(decayed);
            }
        }
        int intro = getIntroState();
        if (level() instanceof ServerLevel sl && sl.dimension().equals(MRDimensions.MARCUS_SANCTUARY)) {
            if (intro != INTRO_SITTING || getPhase() > 1 || getHealth() < getMaxHealth()) {
                MarcusSanctuarySavedData.get(sl).setArenaDirty(true);
            }
        }
        if (intro != INTRO_ACTIVE) {
            this.getNavigation().stop();
            this.setTarget(null);
            cancelCast();
            this.bossEvent.setVisible(false);
            if (intro == INTRO_SITTING) {
                this.setYRot(0.0f);
                this.setYHeadRot(0.0f);
                this.yBodyRot = 0.0f;
                Player nearest = level().getNearestPlayer(this, 5.0);
                if (nearest != null && !nearest.isSpectator()) {
                    setIntroState(INTRO_PREPARING);
                    this.introTimer = 166;
                    this.hasSpokenIntro = true;
                    MurmurManager.speak(this, Component.translatable("murmur.magic_realms.marcus.phase_1_intro"), MurmurManager.EARSHOT);
                }
            } else if (intro == INTRO_PREPARING) {
                introTimer--;
                if (introTimer == 11) {
                    triggerIntroPushbackSlam();
                }
                if (introTimer <= 0) {
                    setIntroState(INTRO_ACTIVE);
                    this.setPos(0.5, 65.0, -13.5);
                }
            }
            return;
        }

        if (isDying()) {
            this.getNavigation().stop();
            cancelCast();
            return;
        }

        if (isCasting() && !isTransitioning() && !isSummoningBlizzard()) {
            var magicData = getMagicData();
            int total = Math.max(10, magicData.getCastDuration());
            int elapsed = total - magicData.getCastDurationRemaining();
            if (!castDrumBanged && elapsed >= Math.round(total * 0.46f)) {
                castDrumBanged = true;
                ServerEvents.playDrumBeatSound(level(), getX(), getY(), getZ(), SoundSource.HOSTILE);
            }
        } else {
            castDrumBanged = false;
        }

        if (phaseMurmurWaitTicks > 0) {
            this.getNavigation().stop();
            this.setTarget(null);
            cancelCast();
            this.setYRot(lockedPhaseYaw);
            this.setYHeadRot(lockedPhaseYaw);
            this.yBodyRot = lockedPhaseYaw;
            this.yRotO = lockedPhaseYaw;
            this.yHeadRotO = lockedPhaseYaw;
            this.yBodyRotO = lockedPhaseYaw;
            phaseMurmurWaitTicks--;
            if (phaseMurmurWaitTicks == 0) {
                this.transitionTimer = TRANSITION_TICKS;
                this.entityData.set(DATA_TRANSITIONING, true);
                level().playSound(null, getX(), getY(), getZ(), SoundRegistry.BLOOD_EXPLOSION.get(), SoundSource.HOSTILE, 2.0f, 0.7f);
            }
            return;
        }

        if (isSummoningBlizzard()) {
            this.getNavigation().stop();
            cancelCast();
            this.setYRot(lockedPhaseYaw);
            this.setYHeadRot(lockedPhaseYaw);
            this.yBodyRot = lockedPhaseYaw;
            this.yRotO = lockedPhaseYaw;
            this.yHeadRotO = lockedPhaseYaw;
            this.yBodyRotO = lockedPhaseYaw;
            blizzardSummonTimer--;
            if (blizzardSummonTimer == 15) {
                startPhase1Blizzard();
            }
            if (blizzardSummonTimer <= 0) {
                this.entityData.set(DATA_SUMMONING_BLIZZARD, false);
            }
            return;
        }

        if (isTransitioning()) {
            this.getNavigation().stop();
            cancelCast();
            this.setYRot(lockedPhaseYaw);
            this.setYHeadRot(lockedPhaseYaw);
            this.yBodyRot = lockedPhaseYaw;
            this.yRotO = lockedPhaseYaw;
            this.yHeadRotO = lockedPhaseYaw;
            this.yBodyRotO = lockedPhaseYaw;
            transitionTimer--;
            if (this.tickCount % 4 == 0 && level() instanceof ServerLevel sl) {
                MagicManager.spawnParticles(sl, ParticleHelper.BLOOD, getX(), getY() + 1.2, getZ(), 12, 0.6, 0.8, 0.6, 0.12, false);
            }
            if (transitionTimer <= 0) {
                finishTransition();
            }
        } else if (isPhase3Frenzy()) {
            this.setHealth(1.0f);
            frenzyTimer--;
            if (this.tickCount % 5 == 0 && level() instanceof ServerLevel sl) {
                MagicManager.spawnParticles(sl, ParticleHelper.BLOOD, getX(), getY() + 1.0, getZ(), 8, 0.5, 0.6, 0.5, 0.08, false);
            }
            if (frenzyTimer <= 0) {
                enterStunnedState();
            }
        } else if (isStunned()) {
            this.getNavigation().stop();
            this.setTarget(null);
            cancelCast();
            this.setHealth(1.0f);
            stunTimer--;
            if (stunTimer <= 0) {
                resumePhase3Frenzy();
            }
        }
    }

    @Override
    public void customServerAiStep() {
        super.customServerAiStep();

        if (!hasSpokenIntro && getTarget() instanceof Player) {
            hasSpokenIntro = true;
            MurmurManager.speak(this, Component.translatable("murmur.magic_realms.marcus.phase_1_intro"), MurmurManager.EARSHOT);
        }

        if (getIntroState() == INTRO_ACTIVE && !isTransitioning() && phaseMurmurWaitTicks == 0 && getPhase() == 1) {
            tickPhase1FreezeAura();
            tickPhase1Blizzard();
        } else if (isBlizzardActive()) {
            stopPhase1Blizzard();
        }
        if (getIntroState() == INTRO_ACTIVE && getPhase() == 2 && !isTransitioning()) {
            tryCreateMixedTupilaqFromParts();
            if (this.tickCount % 15 == 0) {
                commandPhase2Tupilaqs();
            }
        }
        if (this.tickCount % 10 == 0 && !scatteredPartPositions.isEmpty() && level() instanceof ServerLevel sl) {
            for (Vec3 p : scatteredPartPositions) {
                MagicManager.spawnParticles(sl, ParticleHelper.BLOOD, p.x, p.y + 0.25, p.z, 4, 0.25, 0.1, 0.25, 0.02, false);
            }
        }

        // Update boss bar (overlay rendered on client via DATA_SHIELD_BAR, no text suffix)
        this.bossEvent.setVisible(getIntroState() == INTRO_ACTIVE && !isDying());
        int phase = getPhase();
        this.bossEvent.setProgress(phase == 3 ? 1.0f : getHealth() / getMaxHealth());
        this.bossEvent.setName(Component.translatable("entity.magic_realms.marcus"));
        boolean invulnerable = isTransitioning() || isSummoningBlizzard() || phaseMurmurWaitTicks > 0 || isPhase3Frenzy() || isStunned() || phase == 3;
        if (invulnerable) {
            this.bossEvent.setColor(BossEvent.BossBarColor.WHITE);
            this.entityData.set(DATA_SHIELD_BAR, -1.0f);
        } else if (phase == 1) {
            this.bossEvent.setColor(BossEvent.BossBarColor.BLUE);
            this.entityData.set(DATA_SHIELD_BAR, getIceCoat());
        } else {
            this.bossEvent.setColor(BossEvent.BossBarColor.RED);
            this.entityData.set(DATA_SHIELD_BAR, Math.min(0.95f, countAliveTupilaqs() * 0.20f));
        }
    }

    public String getBossBarIdString() {
        return this.entityData.get(DATA_BOSS_BAR_ID);
    }

    public float getShieldBarValue() {
        return this.entityData.get(DATA_SHIELD_BAR);
    }

    public boolean isPhase3OrTransitioningTo3() {
        return getPhase() == 3
                || ((isTransitioning() || phaseMurmurWaitTicks > 0) && pendingPhaseAfterTransition == 3);
    }

    private void tickPhase1FreezeAura() {
        if (this.tickCount % 10 != 0) return;
        double auraRadius = 8.0;
        List<LivingEntity> nearby = level().getEntitiesOfClass(LivingEntity.class,
                getBoundingBox().inflate(auraRadius),
                e -> e != this && e.isAlive() && !(e instanceof ChimeraEntity) && !(e instanceof FrozenHumanoid)
                        && !(e instanceof AbstractMercenaryEntity merc && merc.isImmortal())
                        && !this.isAlliedTo(e));

        for (LivingEntity target : nearby) {
            double dist = this.distanceTo(target);
            if (dist > auraRadius) continue;
            double factor = 1.0 - (dist / auraRadius);
            double mult = MRBossSpellHelper.getFreezeBuildMultiplier(target);
            int freezeAdd = Math.max(1, (int) Math.round((15 + 45 * factor) * mult));
            target.setTicksFrozen(Math.min(target.getTicksRequiredToFreeze() + 120, target.getTicksFrozen() + freezeAdd));
            if (MRBossSpellHelper.isWarmFromFire(target)) {
                target.setTicksFrozen(Math.max(0, target.getTicksFrozen() - 25));
            }
            target.addEffect(new MobEffectInstance(MobEffectRegistry.CHILLED, (int) Math.max(15, Math.round(35 * mult)), dist < 3.5 ? 1 : 0));
            clearFreezeBlockedEffects(target);

            if (!(target instanceof Player) && dist <= 3.5 && target.isFullyFrozen()) {
                FrozenHumanoid statue = new FrozenHumanoid(level(), target);
                statue.setPos(target.getX(), target.getY(), target.getZ());
                statue.setYRot(target.getYRot());
                statue.setSummoner(this);
                statue.setDeathTimer(200);
                level().addFreshEntity(statue);
                target.discard();
                level().playSound(null, statue.getX(), statue.getY(), statue.getZ(),
                        SoundEvents.GLASS_PLACE, SoundSource.HOSTILE, 1.0f, 0.8f);
            }
        }
    }

    public static void clearFreezeBlockedEffects(LivingEntity target) {
        if (target == null || target.level().isClientSide) return;
        List<Holder<MobEffect>> toRemove = new ArrayList<>();
        for (MobEffectInstance inst : target.getActiveEffects()) {
            if (inst.getEffect().is(ModTags.MARCUS_FREEZE_CLEARS)) {
                toRemove.add(inst.getEffect());
            }
        }
        for (var effect : toRemove) {
            target.removeEffect(effect);
        }
    }

    private void triggerBlizzardSummon() {
        this.blizzardTriggeredInPhase1 = true;
        this.lockedPhaseYaw = this.getYRot();
        this.blizzardSummonTimer = BLIZZARD_SUMMON_TICKS;
        this.entityData.set(DATA_SUMMONING_BLIZZARD, true);
        cancelCast();
        this.getNavigation().stop();
    }

    private void tickPhase1Blizzard() {
        if (!blizzardTriggeredInPhase1 && getHealth() <= getMaxHealth() * 0.5f) {
            triggerBlizzardSummon();
            return;
        }
        if (!isBlizzardActive()) return;

        if (this.cloneSummonCooldown > 0) {
            this.cloneSummonCooldown--;
        }
        if (this.thickBlizzardTimer > 0) {
            this.thickBlizzardTimer--;
            if (this.thickBlizzardTimer == 70) {
                this.cloneSummonCooldown = 0;
                summonIceClone();
            } else if (this.thickBlizzardTimer == 30) {
                trySwapWithIceClone();
            }
            if (this.thickBlizzardTimer == 0) {
                this.entityData.set(DATA_THICK_BLIZZARD, false);
                this.thickBlizzardCooldown = 220;
            }
        } else if (this.thickBlizzardCooldown > 0) {
            this.thickBlizzardCooldown--;
            if (this.thickBlizzardCooldown == 0) {
                this.entityData.set(DATA_THICK_BLIZZARD, true);
                this.thickBlizzardTimer = 100; // 5 seconds of thick whiteout fog
            }
        }
        if (this.cloneSwapCooldown > 0) {
            this.cloneSwapCooldown--;
        } else {
            trySwapWithIceClone();
        }

        if (level() instanceof ServerLevel sl && this.tickCount % 2 == 0) {
            for (int i = 0; i < 18; i++) {
                double rx = getX() + (this.random.nextDouble() - 0.5) * 34.0;
                double ry = getY() + 0.5 + this.random.nextDouble() * 8.0;
                double rz = getZ() + (this.random.nextDouble() - 0.5) * 34.0;
                sl.sendParticles(ParticleTypes.SNOWFLAKE, rx, ry, rz, 1, 0.4, -0.1, 0.25, 0.08);
            }
        }

        if (this.tickCount % 10 == 0) {
            // Blizzard recovers Marcus's Phase 1 Ice Coat DR over time
            float current = getIceCoat();
            if (current < 0.70f) {
                this.entityData.set(DATA_ICE_COAT, Math.min(0.70f, current + 0.015f));
            }
            // Slow players in the battlefield
            for (Player player : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(48.0))) {
                if (!player.isSpectator()) {
                    player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1, false, true, true));
                }
            }
        }
    }

    private void startPhase1Blizzard() {
        this.entityData.set(DATA_BLIZZARD, true);
        var speed = getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null && !speed.hasModifier(BLIZZARD_SPEED_MOD)) {
            speed.addTransientModifier(new AttributeModifier(BLIZZARD_SPEED_MOD, 0.11, AttributeModifier.Operation.ADD_VALUE));
        }
        ServerEvents.playDrumBeatSound(level(), getX(), getY(), getZ(), SoundSource.HOSTILE);
        level().playSound(null, getX(), getY(), getZ(), SoundRegistry.ICE_CAST.get(), SoundSource.HOSTILE, 2.2f, 0.65f);
        if (level() instanceof ServerLevel sl) {
            CameraShakeManager.addCameraShake(
                    new CameraShakeData(level(), 25, this.position(), 40.0f));
            MagicManager.spawnParticles(sl, ParticleHelper.SNOWFLAKE, getX(), getY() + 1.5, getZ(), 90, 6.0, 2.5, 6.0, 0.25, false);
        }
    }

    private void stopPhase1Blizzard() {
        this.entityData.set(DATA_SUMMONING_BLIZZARD, false);
        this.entityData.set(DATA_THICK_BLIZZARD, false);
        this.blizzardSummonTimer = 0;
        this.cloneSummonCooldown = 0;
        this.cloneSwapCooldown = 0;
        this.thickBlizzardTimer = 0;
        this.thickBlizzardCooldown = 80;
        discardIceClones();
        if (!isBlizzardActive()) return;
        this.entityData.set(DATA_BLIZZARD, false);
        var speed = getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(BLIZZARD_SPEED_MOD);
        }
        for (Player player : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(64.0))) {
            player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        }
    }

    public int countAliveIceClones() {
        int count = 0;
        for (MarcusIceCloneEntity clone : level().getEntitiesOfClass(MarcusIceCloneEntity.class, getBoundingBox().inflate(64.0))) {
            if (clone.isAlive() && this.getUUID().equals(clone.getMasterUUID())) {
                count++;
            }
        }
        return count;
    }

    public boolean summonIceClone() {
        if (level().isClientSide || !isBlizzardActive() || !isThickBlizzard() || cloneSummonCooldown > 0 || countAliveIceClones() >= 2) {
            return false;
        }
        double oldX = getX();
        double oldZ = getZ();

        List<Player> players = level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(48.0),
                p -> p.isAlive() && !p.isSpectator());
        List<MarcusIceCloneEntity> existingClones = level().getEntitiesOfClass(MarcusIceCloneEntity.class, getBoundingBox().inflate(64.0),
                c -> c.isAlive() && this.getUUID().equals(c.getMasterUUID()));

        // Pick a dash destination outside players' thick-fog visual range (>= 6.0 blocks) and >= 5.0 blocks from clones
        double bestX = Math.max(-13.0, Math.min(13.0, -oldX));
        double bestZ = Math.max(-14.0, Math.min(16.0, -oldZ));
        double bestScore = -1.0;

        for (int attempt = 0; attempt < 28; attempt++) {
            double cx = -13.0 + this.random.nextDouble() * 26.0;
            double cz = -14.0 + this.random.nextDouble() * 30.0;

            double dxOld = cx - oldX;
            double dzOld = cz - oldZ;
            double distOld = Math.sqrt(dxOld * dxOld + dzOld * dzOld);
            if (distOld < 5.0) continue;

            boolean farFromClones = true;
            for (MarcusIceCloneEntity c : existingClones) {
                double dx = cx - c.getX();
                double dz = cz - c.getZ();
                if (dx * dx + dz * dz < 25.0) {
                    farFromClones = false;
                    break;
                }
            }
            if (!farFromClones) continue;

            double minPlayerDist = Double.MAX_VALUE;
            for (Player p : players) {
                double dx = cx - p.getX();
                double dz = cz - p.getZ();
                minPlayerDist = Math.min(minPlayerDist, Math.sqrt(dx * dx + dz * dz));
            }
            if (minPlayerDist >= 6.0) {
                bestX = cx;
                bestZ = cz;
                break;
            }
            if (minPlayerDist > bestScore) {
                bestScore = minPlayerDist;
                bestX = cx;
                bestZ = cz;
            }
        }

        // Always dash to the new spot in the mist and leave the clone behind seamlessly
        this.teleportTo(bestX, 65.0, bestZ);

        MarcusIceCloneEntity clone = new MarcusIceCloneEntity(MREntityRegistry.MARCUS_ICE_CLONE.get(), level());
        var maxHpAttr = clone.getAttribute(Attributes.MAX_HEALTH);
        if (maxHpAttr != null) {
            maxHpAttr.setBaseValue(Math.max(20.0, this.getMaxHealth() * 0.25));
            clone.setHealth(clone.getMaxHealth());
        }
        var cloneIceAttr = clone.getAttribute(AttributeRegistry.ICE_SPELL_POWER);
        if (cloneIceAttr != null) {
            cloneIceAttr.setBaseValue(this.getAttributeValue(AttributeRegistry.ICE_SPELL_POWER));
        }
        clone.setPos(oldX, 65.0, oldZ);
        clone.setYRot(this.getYRot());
        clone.setYHeadRot(this.getYHeadRot());
        clone.setYBodyRot(this.yBodyRot);
        clone.setMasterUUID(this.getUUID());
        clone.setTarget(this.getTarget());
        level().addFreshEntity(clone);

        if (level() instanceof ServerLevel sl) {
            MagicManager.spawnParticles(sl, ParticleHelper.SNOWFLAKE, oldX, 66.0, oldZ, 12, 0.5, 0.7, 0.5, 0.05, false);
            MagicManager.spawnParticles(sl, ParticleHelper.SNOWFLAKE, bestX, 66.0, bestZ, 12, 0.5, 0.7, 0.5, 0.05, false);
            confuseNearbyMercenaries(sl);
        }
        this.cloneSummonCooldown = CLONE_SUMMON_COOLDOWN_TICKS;
        this.cloneSwapCooldown = CLONE_SWAP_INTERVAL_TICKS;
        return true;
    }

    private void trySwapWithIceClone() {
        if (!(level() instanceof ServerLevel sl) || !isBlizzardActive() || !isThickBlizzard()) return;
        List<Player> players = sl.getEntitiesOfClass(Player.class, getBoundingBox().inflate(48.0),
                p -> p.isAlive() && !p.isSpectator());
        if (!isOutsidePlayerVision(getX(), getZ(), players, 6.0)) return;

        List<MarcusIceCloneEntity> eligibleClones = sl.getEntitiesOfClass(MarcusIceCloneEntity.class, getBoundingBox().inflate(64.0),
                c -> c.isAlive() && this.getUUID().equals(c.getMasterUUID())
                        && isOutsidePlayerVision(c.getX(), c.getZ(), players, 6.0));
        if (eligibleClones.isEmpty()) return;

        MarcusIceCloneEntity clone = eligibleClones.get(this.random.nextInt(eligibleClones.size()));
        double mx = getX(), my = getY(), mz = getZ();
        float mYaw = getYRot(), mHead = getYHeadRot(), mBody = yBodyRot;
        double cx = Math.max(-14.0, Math.min(14.0, clone.getX()));
        double cy = Math.max(64.0, clone.getY());
        double cz = Math.max(-15.0, Math.min(17.0, clone.getZ()));
        float cYaw = clone.getYRot(), cHead = clone.getYHeadRot(), cBody = clone.yBodyRot;

        this.teleportTo(cx, cy, cz);
        this.setYRot(cYaw);
        this.setYHeadRot(cHead);
        this.setYBodyRot(cBody);
        clone.teleportTo(mx, my, mz);
        clone.setYRot(mYaw);
        clone.setYHeadRot(mHead);
        clone.setYBodyRot(mBody);

        MagicManager.spawnParticles(sl, ParticleHelper.SNOWFLAKE, mx, my + 1.0, mz, 10, 0.5, 0.7, 0.5, 0.05, false);
        MagicManager.spawnParticles(sl, ParticleHelper.SNOWFLAKE, cx, cy + 1.0, cz, 10, 0.5, 0.7, 0.5, 0.05, false);

        confuseNearbyMercenaries(sl);
        this.cloneSwapCooldown = CLONE_SWAP_INTERVAL_TICKS;
    }

    private static boolean isOutsidePlayerVision(double x, double z, List<Player> players, double minDist) {
        double minDistSq = minDist * minDist;
        for (Player p : players) {
            double dx = x - p.getX();
            double dz = z - p.getZ();
            if (dx * dx + dz * dz < minDistSq) {
                return false;
            }
        }
        return true;
    }

    private void confuseNearbyMercenaries(ServerLevel sl) {
        List<MarcusIceCloneEntity> clones = sl.getEntitiesOfClass(MarcusIceCloneEntity.class, getBoundingBox().inflate(64.0),
                c -> c.isAlive() && this.getUUID().equals(c.getMasterUUID()));
        if (clones.isEmpty()) return;

        for (AbstractMercenaryEntity merc : sl.getEntitiesOfClass(AbstractMercenaryEntity.class, getBoundingBox().inflate(48.0),
                m -> m.isAlive() && !m.isStunned())) {
            LivingEntity curTarget = merc.getTarget();
            if (curTarget == this || curTarget instanceof MarcusIceCloneEntity) {
                if (this.random.nextFloat() < 0.70f) {
                    merc.setTarget(clones.get(this.random.nextInt(clones.size())));
                } else {
                    merc.setTarget(this);
                }
            }
        }
    }

    private void discardIceClones() {
        for (MarcusIceCloneEntity clone : level().getEntitiesOfClass(MarcusIceCloneEntity.class, getBoundingBox().inflate(64.0))) {
            if (this.getUUID().equals(clone.getMasterUUID())) {
                clone.discard();
            }
        }
    }

    @Override
    public void castComplete() {
        if (!level().isClientSide && !castDrumBanged) {
            ServerEvents.playDrumBeatSound(level(), getX(), getY(), getZ(), SoundSource.HOSTILE);
        }
        castDrumBanged = false;
        super.castComplete();
    }

    // Damage & Phase Transitions

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide) return super.hurt(source, amount);
        if (getIntroState() != INTRO_ACTIVE || isTransitioning() || isSummoningBlizzard() || phaseMurmurWaitTicks > 0 || isPhase3Frenzy() || isDying()) {
            return false;
        }
        if (source.is(DamageTypeTags.IS_FREEZING)) {
            return false;
        }
        if (source.getEntity() instanceof LivingEntity attacker && attacker != this
                && !(attacker instanceof ChimeraEntity c && this.getUUID().equals(c.getMasterUUID().orElse(null)) && !c.hasBetrayedMaster())) {
            this.lastAttackerEntity = attacker;
            this.lastAttackerTicks = 200;
            this.recentThreatByUuid.merge(attacker.getUUID(), Math.min(40.0f, amount), Float::sum);
        }
        if (source.getEntity() instanceof ChimeraEntity chimera && this.getUUID().equals(chimera.getMasterUUID().orElse(null))
                && !chimera.hasBetrayedMaster() && !isStunned() && !(getHealth() / getMaxHealth() < 0.10f && getPhase() != 3)) {
            return false;
        }
        if (isStunned()) {
            if (!killedByTupilaq) {
                return false; // Only an awakened Tupilaq's strike can finish Marcus in stunned state
            }
            return super.hurt(source, amount);
        }

        int phase = getPhase();
        float effectiveAmount = amount;

        if (phase == 1) {
            float iceCoat = getIceCoat();
            if (source.is(DamageTypeTags.IS_FIRE) || source.is(ISSDamageTypes.FIRE_MAGIC)) {
                this.entityData.set(DATA_ICE_COAT, Math.max(0.0f, iceCoat - 0.10f));
            }
            effectiveAmount *= (1.0f - iceCoat);

            if (!blizzardTriggeredInPhase1 && getHealth() - effectiveAmount <= getMaxHealth() * 0.50f) {
                this.setHealth(getMaxHealth() * 0.50f);
                triggerBlizzardSummon();
                return true;
            }

            if (getHealth() - effectiveAmount <= getMaxHealth() * 0.25f) {
                this.setHealth(getMaxHealth() * 0.25f);
                startPhaseTransition(2);
                return true;
            }
        } else if (phase == 2) {
            int aliveTupilaqs = countAliveTupilaqs();
            float dr = Math.min(0.95f, aliveTupilaqs * 0.20f);
            effectiveAmount *= (1.0f - dr);

            if (getHealth() - effectiveAmount <= getMaxHealth() * 0.01f) {
                this.setHealth(Math.max(1.0f, getMaxHealth() * 0.01f));
                startPhaseTransition(3);
                return true;
            }
        }

        return super.hurt(source, effectiveAmount);
    }

    public void killByTupilaq(ChimeraEntity tupilaq) {
        if (level().isClientSide || !isAlive()) return;
        this.killedByTupilaq = true;
        try {
            this.setHealth(1.0f);
            super.hurt(tupilaq.damageSources().mobAttack(tupilaq), 1000.0f);
        } finally {
            this.killedByTupilaq = false;
        }
    }

    private void startPhaseTransition(int nextPhase) {
        if (this.phaseMurmurWaitTicks > 0 || isTransitioning()) return;
        stopPhase1Blizzard();
        this.pendingPhaseAfterTransition = nextPhase;
        this.lockedPhaseYaw = this.getYRot();
        this.phaseMurmurWaitTicks = 140; // 7s wait for phase murmur to finish before transition animation
        cancelCast();
        this.getNavigation().stop();
        String key = nextPhase == 2 ? "murmur.magic_realms.marcus.phase_2_intro" : "murmur.magic_realms.marcus.phase_3_intro";
        MurmurManager.speak(this, Component.translatable(key), MurmurManager.EARSHOT);
        if (nextPhase == 3) {
            for (ChimeraEntity tupilaq : getOwnedTupilaqs()) {
                if (!tupilaq.isDowned() && !tupilaq.isScattering()) {
                    tupilaq.forceDowned();
                }
            }
        }
    }

    private void finishTransition() {
        this.entityData.set(DATA_TRANSITIONING, false);
        int nextPhase = this.pendingPhaseAfterTransition;
        setPhase(nextPhase);

        if (nextPhase == 2) {
            this.entityData.set(DATA_ICE_COAT, 0.0f);
            this.setHealth(this.getMaxHealth());
            triggerBloodShockwave();
            spawnTupilaqs(4);
            addPhase2Modifiers();
        } else if (nextPhase == 3) {
            for (ChimeraEntity tupilaq : getOwnedTupilaqs()) {
                if (!tupilaq.isDowned() && !tupilaq.isScattering()) {
                    tupilaq.forceDowned();
                }
            }
            this.setHealth(1.0f);
            this.frenzyTimer = FRENZY_DURATION_TICKS;
            this.entityData.set(DATA_FRENZY, true);
            triggerBloodShockwave();
            addPhase3Modifiers();
        }
    }

    private void enterStunnedState() {
        this.entityData.set(DATA_FRENZY, false);
        this.entityData.set(DATA_STUNNED, true);
        this.stunTimer = STUN_DURATION_TICKS;
        this.setHealth(1.0f);
        cancelCast();
    }

    private void resumePhase3Frenzy() {
        this.entityData.set(DATA_STUNNED, false);
        this.entityData.set(DATA_FRENZY, true);
        this.frenzyTimer = FRENZY_DURATION_TICKS;
        this.setHealth(1.0f);
        for (ChimeraEntity tupilaq : getOwnedTupilaqs()) {
            if (!tupilaq.isDowned() && !tupilaq.isScattering()) {
                tupilaq.setBetrayedMaster(false);
                tupilaq.forceDowned();
            }
        }
        triggerBloodShockwave();
    }

    public void resetToPhaseOne() {
        if (level().isClientSide) return;
        stopPhase1Blizzard();
        this.blizzardTriggeredInPhase1 = false;
        this.entityData.set(DATA_FRENZY, false);
        this.entityData.set(DATA_STUNNED, false);
        this.entityData.set(DATA_TRANSITIONING, false);
        this.entityData.set(DATA_ICE_COAT, 0.70f);
        setPhase(1);
        this.setHealth(this.getMaxHealth());
        removePhaseModifiers();
        for (ChimeraEntity tupilaq : getOwnedTupilaqs()) {
            tupilaq.discard();
        }
    }

    private void triggerBloodShockwave() {
        if (!(level() instanceof ServerLevel sl)) return;
        CameraShakeManager.addCameraShake(
                new CameraShakeData(level(), 30, this.position(), 40.0f));
        MagicManager.spawnParticles(sl, new BlastwaveParticleOptions(SchoolRegistry.BLOOD.get().getTargetingColor(), 8.0f),
                getX(), getY() + 0.25, getZ(), 1, 0, 0, 0, 0, true);
        MagicManager.spawnParticles(sl, ParticleHelper.BLOOD, getX(), getY() + 1.0, getZ(), 80, 2.5, 0.8, 2.5, 0.3, false);
        level().playSound(null, getX(), getY(), getZ(), SoundRegistry.BLOOD_EXPLOSION.get(), SoundSource.HOSTILE, 2.0f, 0.6f);

        for (LivingEntity target : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(7.5),
                e -> e != this && !(e instanceof ChimeraEntity))) {
            target.hurt(this.damageSources().magic(), 10.0f);
            Vec3 push = target.position().subtract(this.position()).multiply(1, 0, 1);
            if (push.lengthSqr() < 0.001) push = new Vec3(0, 0, 1);
            push = push.normalize().scale(1.8);
            target.push(push.x, 0.6, push.z);
            target.hurtMarked = true;
        }
    }

    private Vec3 findClearSpawnPos(double preferredRadius, int slotIndex, int slotCount) {
        List<Vec3> occupied = new ArrayList<>();
        occupied.add(this.position());
        for (ChimeraEntity c : getOwnedTupilaqs()) {
            occupied.add(c.position());
        }
        for (MarcusIceCloneEntity clone : level().getEntitiesOfClass(MarcusIceCloneEntity.class, getBoundingBox().inflate(64.0))) {
            if (clone.isAlive()) {
                occupied.add(clone.position());
            }
        }

        double baseAngle = slotCount > 0 ? (Math.PI * 2.0 * slotIndex) / slotCount : this.random.nextDouble() * Math.PI * 2.0;
        Vec3 bestPos = new Vec3(
                Math.max(-11.0, Math.min(11.0, getX() + Math.cos(baseAngle) * preferredRadius)),
                65.0,
                Math.max(-12.0, Math.min(14.0, getZ() + Math.sin(baseAngle) * preferredRadius))
        );
        double bestMinDistSq = -1.0;

        double[] radii = new double[]{preferredRadius, preferredRadius + 2.5, preferredRadius + 5.0, 2.5};
        for (double r : radii) {
            for (int step = 0; step < 16; step++) {
                double angle = baseAngle + (Math.PI * 2.0 * step) / 16.0;
                double cx = Math.max(-11.0, Math.min(11.0, getX() + Math.cos(angle) * r));
                double cz = Math.max(-12.0, Math.min(14.0, getZ() + Math.sin(angle) * r));
                double minDistSq = Double.MAX_VALUE;
                for (Vec3 occ : occupied) {
                    double dx = cx - occ.x;
                    double dz = cz - occ.z;
                    double dSq = dx * dx + dz * dz;
                    if (dSq < minDistSq) {
                        minDistSq = dSq;
                    }
                }
                if (minDistSq >= 5.0) { // >= ~2.24 blocks from any existing entity
                    return new Vec3(cx, 65.0, cz);
                }
                if (minDistSq > bestMinDistSq) {
                    bestMinDistSq = minDistSq;
                    bestPos = new Vec3(cx, 65.0, cz);
                }
            }
        }
        return bestPos;
    }

    private void spawnTupilaqs(int count) {
        if (!(level() instanceof ServerLevel sl)) return;
        CameraShakeManager.addCameraShake(
                new CameraShakeData(level(), 28, this.position(), 40.0f));
        for (int i = 0; i < count; i++) {
            Vec3 pos = findClearSpawnPos(4.5, i, count);

            ChimeraEntity tupilaq = new ChimeraEntity(MREntityRegistry.CHIMERA_ENTITY.get(), level());
            tupilaq.setPos(pos.x, pos.y, pos.z);
            tupilaq.setMasterUUID(this.getUUID());
            tupilaq.setAssembly(ChimeraEntity.createRandomTupilaqAssembly(this.random, sl.registryAccess()));
            tupilaq.triggerSpawnAnimation();
            tupilaq.setHealth(tupilaq.getMaxHealth());
            level().addFreshEntity(tupilaq);
        }
    }

    private void addPhase2Modifiers() {
        var blood = getAttribute(AttributeRegistry.BLOOD_SPELL_POWER);
        if (blood != null && !blood.hasModifier(PHASE_2_BLOOD_MOD)) {
            blood.addTransientModifier(new AttributeModifier(PHASE_2_BLOOD_MOD, 0.50, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    private void addPhase3Modifiers() {
        var blood = getAttribute(AttributeRegistry.BLOOD_SPELL_POWER);
        if (blood != null && !blood.hasModifier(PHASE_3_BLOOD_MOD)) {
            blood.addTransientModifier(new AttributeModifier(PHASE_3_BLOOD_MOD, 0.75, AttributeModifier.Operation.ADD_VALUE));
        }
        var speed = getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null && !speed.hasModifier(PHASE_3_SPEED_MOD)) {
            speed.addTransientModifier(new AttributeModifier(PHASE_3_SPEED_MOD, 0.08, AttributeModifier.Operation.ADD_VALUE));
        }
        var cast = getAttribute(AttributeRegistry.CAST_TIME_REDUCTION);
        if (cast != null && !cast.hasModifier(PHASE_3_CAST_MOD)) {
            cast.addTransientModifier(new AttributeModifier(PHASE_3_CAST_MOD, 0.35, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    private void removePhaseModifiers() {
        var blood = getAttribute(AttributeRegistry.BLOOD_SPELL_POWER);
        if (blood != null) {
            blood.removeModifier(PHASE_2_BLOOD_MOD);
            blood.removeModifier(PHASE_3_BLOOD_MOD);
        }
        var speed = getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.removeModifier(PHASE_3_SPEED_MOD);
        var cast = getAttribute(AttributeRegistry.CAST_TIME_REDUCTION);
        if (cast != null) cast.removeModifier(PHASE_3_CAST_MOD);
    }

    public float getRecentThreatFrom(UUID uuid) {
        return uuid == null ? 0.0f : this.recentThreatByUuid.getOrDefault(uuid, 0.0f);
    }

    private void commandPhase2Tupilaqs() {
        List<ChimeraEntity> activePack = new ArrayList<>();
        for (ChimeraEntity c : getOwnedTupilaqs()) {
            if (c.isAlive() && !c.isDowned() && !c.isScattering() && !c.hasBetrayedMaster()) {
                activePack.add(c);
            }
        }
        if (activePack.isEmpty()) return;

        List<LivingEntity> screenTargets = new ArrayList<>();
        List<Player> players = new ArrayList<>();

        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(24.0))) {
            if (!e.isAlive() || e == this || e instanceof MarcusIceCloneEntity) continue;
            if (e instanceof ChimeraEntity c && this.getUUID().equals(c.getMasterUUID().orElse(null)) && !c.hasBetrayedMaster()) continue;
            if (e instanceof AbstractMercenaryEntity merc && merc.isStunned()) continue;
            if (e instanceof Player p) {
                if (!p.isCreative() && !p.isSpectator()) {
                    players.add(p);
                }
            } else if (this.distanceToSqr(e) <= 14.0 * 14.0) {
                screenTargets.add(e);
            }
        }

        screenTargets.sort(Comparator.comparingDouble(this::distanceToSqr));
        players.sort(Comparator.comparingDouble(this::distanceToSqr));

        LivingEntity primaryThreat = getTarget() != null && getTarget().isAlive()
                ? getTarget()
                : (!players.isEmpty() ? players.get(0) : null);

        // Reserve at least 1 Tupilaq to pressure the primary threat if present;
        // assign the rest to intercept swarming summons/mercenaries near Marcus.
        int interceptors = screenTargets.isEmpty() ? 0
                : (primaryThreat != null ? Math.max(1, activePack.size() - 1) : activePack.size());

        for (int i = 0; i < activePack.size(); i++) {
            ChimeraEntity tupilaq = activePack.get(i);
            LivingEntity cur = tupilaq.getTarget();
            if (cur instanceof AbstractMercenaryEntity merc && merc.isStunned()) {
                tupilaq.setTarget(null);
            }
            if (i < interceptors) {
                LivingEntity screen = screenTargets.get(i % screenTargets.size());
                tupilaq.setTarget(screen);
            } else if (primaryThreat != null) {
                tupilaq.setTarget(primaryThreat);
            }
        }
    }

    public List<ChimeraEntity> getOwnedTupilaqs() {
        return level().getEntitiesOfClass(ChimeraEntity.class, getBoundingBox().inflate(64),
                c -> this.getUUID().equals(c.getMasterUUID().orElse(null)));
    }

    public int countAliveTupilaqs() {
        int count = 0;
        for (ChimeraEntity c : getOwnedTupilaqs()) {
            if (c.isAlive() && !c.isDowned() && !c.isScattering()) {
                count++;
            }
        }
        return count;
    }

    public boolean hasDownedTupilaqs() {
        for (ChimeraEntity c : getOwnedTupilaqs()) {
            if (c.isAlive() && c.isDowned()) {
                return true;
            }
        }
        return false;
    }

    // Death & Drops

    @Override
    public void die(DamageSource damageSource) {
        if (!level().isClientSide && isStunned() && !killedByTupilaq && !damageSource.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            this.setHealth(1.0f);
            this.dead = false;
            return;
        }
        if (!level().isClientSide && !isDying() && getPhase() < 3) {
            int nextPhase = getPhase() + 1;
            this.setHealth(Math.max(1.0f, getMaxHealth() * (nextPhase == 2 ? 0.25f : 0.01f)));
            this.dead = false;
            startPhaseTransition(nextPhase);
            return;
        }
        if (!level().isClientSide && !isDying()) {
            stopPhase1Blizzard();
            this.entityData.set(DATA_DYING, true);
            this.entityData.set(DATA_STUNNED, false);
            this.entityData.set(DATA_FRENZY, false);
            this.entityData.set(DATA_TRANSITIONING, false);
            this.customDeathTicks = 0;
            this.pendingDeathSource = damageSource;
            this.bossEvent.removeAllPlayers();
            MurmurManager.speak(this, Component.translatable("murmur.magic_realms.marcus.defeat_1"), MurmurManager.EARSHOT);
            for (ChimeraEntity tupilaq : getOwnedTupilaqs()) {
                tupilaq.discard();
            }
        }
        super.die(damageSource);
    }

    @Override
    protected void dropAllDeathLoot(ServerLevel level, DamageSource damageSource) {
        if (this.customDeathTicks < DEATH_DURATION_TICKS) {
            return;
        }
        super.dropAllDeathLoot(level, damageSource);
    }

    @Override
    protected void tickDeath() {
        this.customDeathTicks++;
        if (!level().isClientSide) {
            this.entityData.set(DATA_DEATH_TICKS, this.customDeathTicks);
        }
        this.deathTime = 0;
        this.hurtTime = 0;
        if (!level().isClientSide && level() instanceof ServerLevel sl) {
            if (this.customDeathTicks == 135) {
                MurmurManager.speak(this, Component.translatable("murmur.magic_realms.marcus.defeat_2"), MurmurManager.EARSHOT);
            } else if (this.customDeathTicks == 270) {
                MurmurManager.speak(this, Component.translatable("murmur.magic_realms.marcus.defeat_3"), MurmurManager.EARSHOT);
            } else if (this.customDeathTicks == 405) {
                MurmurManager.speak(this, Component.translatable("murmur.magic_realms.marcus.defeat_4"), MurmurManager.EARSHOT);
            }
            if (this.customDeathTicks >= 560) {
                MagicManager.spawnParticles(sl, ParticleHelper.BLOOD, getX(), getY() + 0.9, getZ(), 10, 0.45, 0.7, 0.45, 0.08, false);
                MagicManager.spawnParticles(sl, ParticleHelper.SNOWFLAKE, getX(), getY() + 0.9, getZ(), 10, 0.45, 0.7, 0.45, 0.08, false);
            } else if (this.customDeathTicks % 6 == 0) {
                MagicManager.spawnParticles(sl, ParticleHelper.SNOWFLAKE, getX(), getY() + 0.8, getZ(), 6, 0.4, 0.4, 0.4, 0.03, false);
                MagicManager.spawnParticles(sl, ParticleHelper.BLOOD, getX(), getY() + 0.6, getZ(), 5, 0.35, 0.3, 0.35, 0.02, false);
            }
            if (this.customDeathTicks >= DEATH_DURATION_TICKS) {
                DamageSource src = this.pendingDeathSource != null ? this.pendingDeathSource : this.damageSources().generic();
                super.dropAllDeathLoot(sl, src);
                shatterIceThrone(sl);
                MagicManager.spawnParticles(sl, ParticleHelper.SNOWFLAKE, getX(), getY() + 1.0, getZ(), 50, 0.7, 0.8, 0.7, 0.12, false);
                MagicManager.spawnParticles(sl, ParticleHelper.BLOOD, getX(), getY() + 1.0, getZ(), 35, 0.6, 0.6, 0.6, 0.12, false);
                this.level().broadcastEntityEvent(this, (byte) 60);
                this.remove(Entity.RemovalReason.KILLED);
            }
        }
    }

    private static void shatterIceThrone(ServerLevel sl) {
        if (!sl.dimension().equals(MRDimensions.MARCUS_SANCTUARY)) return;
        BlockPos[] throneBlocks = {
                new BlockPos(0, 65, -18),
                new BlockPos(-1, 65, -18),
                new BlockPos(1, 65, -18),
                new BlockPos(-1, 66, -18),
                new BlockPos(1, 66, -18),
                new BlockPos(-1, 66, -19),
                new BlockPos(0, 66, -19),
                new BlockPos(1, 66, -19),
                new BlockPos(0, 67, -19),
                new BlockPos(0, 68, -19)
        };
        boolean shatteredAny = false;
        for (BlockPos pos : throneBlocks) {
            var state = sl.getBlockState(pos);
            if (!state.isAir() && !state.is(Blocks.IRON_TRAPDOOR)) {
                sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state),
                        pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                        18, 0.35, 0.35, 0.35, 0.18);
                sl.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                shatteredAny = true;
            }
        }
        if (shatteredAny) {
            sl.playSound(null, 0.5, 65.5, -18.0, SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 1.8f, 0.75f);
            sl.playSound(null, 0.5, 65.5, -18.0, SoundRegistry.ICE_CAST.get(), SoundSource.HOSTILE, 1.4f, 1.0f);
            MagicManager.spawnParticles(sl, new BlastwaveParticleOptions(SchoolRegistry.ICE.get().getTargetingColor(), 4.5f),
                    0.5, 65.25, -17.5, 1, 0, 0, 0, 0, true);
            MagicManager.spawnParticles(sl, ParticleHelper.SNOWFLAKE,
                    0.5, 66.0, -18.0, 40, 1.2, 0.9, 1.0, 0.14, false);
        }
    }

    @Override
    public void travel(Vec3 travelVector) {
        super.travel(travelVector);
        if (this.onGround()) {
            BlockPos below = this.getBlockPosBelowThatAffectsMyMovement();
            if (this.level().getBlockState(below).getFriction(this.level(), below, this) > 0.65f) {
                Vec3 dm = this.getDeltaMovement();
                this.setDeltaMovement(dm.x * 0.78, dm.y, dm.z * 0.78);
            }
        }
    }

    public static ItemStack createMarcusTombFlower(int count) {
        ItemStack stack = new ItemStack(Items.BLUE_ORCHID, count);
        stack.set(MRDataComponentRegistry.MARCUS_TOMB_FLOWER.get(), true);
        stack.set(DataComponents.ITEM_NAME, Component.translatable("item.magic_realms.marcus_tomb_flower").withStyle(ChatFormatting.AQUA));
        stack.set(DataComponents.LORE, new ItemLore(List.of(
                Component.translatable("item.magic_realms.marcus_tomb_flower.lore").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC)
        )));
        stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        return stack;
    }

    public static boolean isMarcusTombFlower(ItemStack stack) {
        return stack.is(Items.BLUE_ORCHID) && Boolean.TRUE.equals(stack.get(MRDataComponentRegistry.MARCUS_TOMB_FLOWER.get()));
    }

    // Boss Bar

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossEvent.removePlayer(player);
    }

    // NBT Persistence

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("MarcusPhase", getPhase());
        tag.putBoolean("MarcusTransitioning", isTransitioning());
        tag.putBoolean("MarcusStunned", isStunned());
        tag.putBoolean("MarcusFrenzy", isPhase3Frenzy());
        tag.putFloat("MarcusIceCoat", getIceCoat());
        tag.putInt("MarcusTransitionTimer", transitionTimer);
        tag.putInt("MarcusPhaseMurmurWaitTicks", phaseMurmurWaitTicks);
        tag.putFloat("MarcusLockedPhaseYaw", lockedPhaseYaw);
        tag.putInt("MarcusPendingPhase", pendingPhaseAfterTransition);
        tag.putInt("MarcusFrenzyTimer", frenzyTimer);
        tag.putInt("MarcusStunTimer", stunTimer);
        tag.putBoolean("MarcusDying", isDying());
        tag.putInt("MarcusDeathTicks", customDeathTicks);
        tag.putInt("MarcusIntroState", getIntroState());
        tag.putInt("MarcusIntroTimer", introTimer);
        tag.putBoolean("MarcusSpokenIntro", hasSpokenIntro);
        tag.putBoolean("MarcusBlizzardTriggered", blizzardTriggeredInPhase1);
        tag.putBoolean("MarcusBlizzardActive", isBlizzardActive());
        tag.putBoolean("MarcusSummoningBlizzard", isSummoningBlizzard());
        tag.putInt("MarcusBlizzardSummonTimer", blizzardSummonTimer);
        tag.putBoolean("MarcusThickBlizzard", isThickBlizzard());
        tag.putInt("MarcusThickBlizzardTimer", thickBlizzardTimer);
        tag.putInt("MarcusThickBlizzardCooldown", thickBlizzardCooldown);
        ListTag partsTag = new ListTag();
        for (ResourceLocation id : scatteredPartPool) {
            partsTag.add(StringTag.valueOf(id.toString()));
        }
        tag.put("MarcusScatteredParts", partsTag);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("MarcusPhase")) {
            int phase = tag.getInt("MarcusPhase");
            setPhase(phase);
        }
        this.entityData.set(DATA_TRANSITIONING, tag.getBoolean("MarcusTransitioning"));
        this.entityData.set(DATA_STUNNED, tag.getBoolean("MarcusStunned"));
        this.entityData.set(DATA_FRENZY, tag.getBoolean("MarcusFrenzy"));
        if (tag.contains("MarcusIceCoat")) this.entityData.set(DATA_ICE_COAT, tag.getFloat("MarcusIceCoat"));
        if (tag.contains("MarcusIntroState")) setIntroState(tag.getInt("MarcusIntroState"));
        this.transitionTimer = tag.getInt("MarcusTransitionTimer");
        this.phaseMurmurWaitTicks = tag.getInt("MarcusPhaseMurmurWaitTicks");
        if (tag.contains("MarcusLockedPhaseYaw")) this.lockedPhaseYaw = tag.getFloat("MarcusLockedPhaseYaw");
        this.pendingPhaseAfterTransition = tag.getInt("MarcusPendingPhase");
        this.frenzyTimer = tag.getInt("MarcusFrenzyTimer");
        this.stunTimer = tag.getInt("MarcusStunTimer");
        boolean dying = tag.getBoolean("MarcusDying");
        this.entityData.set(DATA_DYING, dying);
        this.customDeathTicks = tag.getInt("MarcusDeathTicks");
        this.entityData.set(DATA_DEATH_TICKS, this.customDeathTicks);
        this.introTimer = tag.getInt("MarcusIntroTimer");
        this.hasSpokenIntro = tag.getBoolean("MarcusSpokenIntro");
        this.blizzardTriggeredInPhase1 = tag.getBoolean("MarcusBlizzardTriggered");
        this.entityData.set(DATA_SUMMONING_BLIZZARD, tag.getBoolean("MarcusSummoningBlizzard"));
        this.blizzardSummonTimer = tag.getInt("MarcusBlizzardSummonTimer");
        this.entityData.set(DATA_THICK_BLIZZARD, tag.getBoolean("MarcusThickBlizzard"));
        this.thickBlizzardTimer = tag.getInt("MarcusThickBlizzardTimer");
        if (tag.contains("MarcusThickBlizzardCooldown")) this.thickBlizzardCooldown = tag.getInt("MarcusThickBlizzardCooldown");
        if (tag.getBoolean("MarcusBlizzardActive") && getPhase() == 1) {
            startPhase1Blizzard();
        } else {
            stopPhase1Blizzard();
        }
        this.scatteredPartPool.clear();
        if (tag.contains("MarcusScatteredParts", Tag.TAG_LIST)) {
            ListTag partsTag = tag.getList("MarcusScatteredParts", Tag.TAG_STRING);
            for (int i = 0; i < partsTag.size(); i++) {
                ResourceLocation id = ResourceLocation.tryParse(partsTag.getString(i));
                if (id != null) scatteredPartPool.add(id);
            }
        }
    }

    private void triggerIntroPushbackSlam() {
        if (!(level() instanceof ServerLevel sl)) return;
        ServerEvents.playDrumBeatSound(level(), getX(), getY(), getZ(), SoundSource.HOSTILE);
        CameraShakeManager.addCameraShake(
                new CameraShakeData(level(), 30, this.position(), 40.0f));
        MagicManager.spawnParticles(sl, new BlastwaveParticleOptions(SchoolRegistry.ICE.get().getTargetingColor(), 6.0f),
                getX(), getY() + 0.25, getZ(), 1, 0, 0, 0, 0, true);
        MagicManager.spawnParticles(sl, ParticleHelper.SNOWFLAKE, getX(), getY() + 1.0, getZ(), 60, 2.0, 0.6, 2.0, 0.25, false);
        level().playSound(null, getX(), getY(), getZ(), SoundRegistry.ICE_CAST.get(), SoundSource.HOSTILE, 2.0f, 0.7f);
        for (LivingEntity target : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(5.5),
                e -> e != this && !(e instanceof ChimeraEntity))) {
            Vec3 push = target.position().subtract(this.position()).multiply(1, 0, 1);
            if (push.lengthSqr() < 0.001) push = new Vec3(0, 0, 1);
            push = push.normalize().scale(2.4);
            target.push(push.x, 0.65, push.z);
            target.hurtMarked = true;
        }
    }

    public CompoundTag getScatteredPartsTag() {
        return this.entityData.get(DATA_SCATTERED_PARTS);
    }

    private void syncScatteredPartsToClients() {
        CompoundTag root = new CompoundTag();
        ListTag list = new ListTag();
        int count = Math.min(this.scatteredPartPool.size(), this.scatteredPartPositions.size());
        for (int i = 0; i < count; i++) {
            CompoundTag entry = new CompoundTag();
            Vec3 p = this.scatteredPartPositions.get(i);
            entry.putDouble("x", p.x);
            entry.putDouble("y", p.y);
            entry.putDouble("z", p.z);
            entry.putString("id", this.scatteredPartPool.get(i).toString());
            list.add(entry);
        }
        root.put("Parts", list);
        this.entityData.set(DATA_SCATTERED_PARTS, root);
    }

    public void recordScatteredPart(Vec3 pos, ResourceLocation entityId) {
        if (!level().isClientSide && entityId != null) {
            this.scatteredPartPool.add(entityId);
            this.scatteredPartPositions.add(pos != null ? pos : this.position());
            syncScatteredPartsToClients();
        }
    }

    public void tryCreateMixedTupilaqFromParts() {
        if (!(level() instanceof ServerLevel sl)) return;
        boolean changed = false;
        while (countAliveTupilaqs() < 5) {
            List<ResourceLocation> distinct = this.scatteredPartPool.stream().distinct().toList();
            if (distinct.size() < 2) break;

            ResourceLocation first = distinct.get(0);
            ResourceLocation second = distinct.get(1);
            int idx1 = this.scatteredPartPool.indexOf(first);
            if (idx1 >= 0) {
                this.scatteredPartPool.remove(idx1);
                if (idx1 < this.scatteredPartPositions.size()) this.scatteredPartPositions.remove(idx1);
            }
            int idx2 = this.scatteredPartPool.indexOf(second);
            if (idx2 >= 0) {
                this.scatteredPartPool.remove(idx2);
                if (idx2 < this.scatteredPartPositions.size()) this.scatteredPartPositions.remove(idx2);
            }

            ChimeraEntity tupilaq = new ChimeraEntity(MREntityRegistry.CHIMERA_ENTITY.get(), level());
            Vec3 pos = findClearSpawnPos(4.0, 0, 0);
            tupilaq.setPos(pos.x, pos.y, pos.z);
            tupilaq.setMasterUUID(this.getUUID());
            tupilaq.setAssembly(ChimeraEntity.createMixedAssemblyFromPool(distinct, this.random));
            tupilaq.triggerSpawnAnimation();
            tupilaq.setHealth(tupilaq.getMaxHealth());
            level().addFreshEntity(tupilaq);
            MagicManager.spawnParticles(sl, ParticleHelper.BLOOD, tupilaq.getX(), tupilaq.getY() + 1.0, tupilaq.getZ(), 45, 0.6, 0.6, 0.6, 0.15, false);
            changed = true;
        }
        if (changed) {
            syncScatteredPartsToClients();
        }
    }

    // GeckoLib Animations

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "marcus_main", 4, this::mainPredicate));
    }

    private PlayState mainPredicate(AnimationState<MarcusEntity> state) {
        if (this.lastAttackerTicks > 0) {
            this.lastAttackerTicks--;
            if (this.lastAttackerTicks == 0) {
                this.lastAttackerEntity = null;
            }
        }
        if (this.tickCount % 20 == 0 && !this.recentThreatByUuid.isEmpty()) {
            var it = this.recentThreatByUuid.entrySet().iterator();
            while (it.hasNext()) {
                var e = it.next();
                float decayed = e.getValue() * 0.85f - 0.5f;
                if (decayed <= 0.1f) it.remove();
                else e.setValue(decayed);
            }
        }
        int intro = getIntroState();
        if (intro == INTRO_SITTING) {
            state.getController().setAnimationSpeed(1.0);
            state.getController().setAnimation(RawAnimation.begin().thenLoop("animation.inuit_mage.throne_sit"));
            return PlayState.CONTINUE;
        }
        if (intro == INTRO_PREPARING) {
            state.getController().setAnimationSpeed(1.0);
            state.getController().setAnimation(RawAnimation.begin().thenPlay("animation.inuit_mage.intro_sequence"));
            return PlayState.CONTINUE;
        }
        if (isDying()) {
            state.getController().setAnimationSpeed(1.0);
            state.getController().setAnimation(RawAnimation.begin().thenPlayAndHold("animation.inuit_mage.death"));
            return PlayState.CONTINUE;
        }
        if (isTransitioning()) {
            state.getController().setAnimationSpeed(1.0);
            state.getController().setAnimation(RawAnimation.begin().thenPlay("animation.inuit_mage.phase_transition"));
            return PlayState.CONTINUE;
        }
        if (isStunned()) {
            state.getController().setAnimationSpeed(1.0);
            state.getController().setAnimation(RawAnimation.begin().thenLoop("animation.inuit_mage.stunned"));
            return PlayState.CONTINUE;
        }
        if (isSummoningBlizzard()) {
            state.getController().setAnimationSpeed(67.0 / BLIZZARD_SUMMON_TICKS);
            state.getController().setAnimation(RawAnimation.begin().thenPlay("golpe_tambor"));
            return PlayState.CONTINUE;
        }
        if (isCasting()) {
            int castDuration = Math.max(10, getMagicData().getCastDuration());
            double speed = 67.0 / castDuration;
            state.getController().setAnimationSpeed(speed);
            state.getController().setAnimation(RawAnimation.begin().thenPlay("golpe_tambor"));
            return PlayState.CONTINUE;
        }
        state.getController().setAnimationSpeed(1.0);
        boolean moving = state.isMoving()
                || getDeltaMovement().horizontalDistanceSqr() > 0.0004
                || this.walkAnimation.speed() > 0.05f;
        if (moving) {
            state.getController().setAnimation(RawAnimation.begin().thenLoop("animation.inuit_mage.walk"));
            return PlayState.CONTINUE;
        }
        state.getController().setAnimation(RawAnimation.begin().thenLoop("animation.inuit_mage.idle"));
        return PlayState.CONTINUE;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.marcusCache;
    }
}
