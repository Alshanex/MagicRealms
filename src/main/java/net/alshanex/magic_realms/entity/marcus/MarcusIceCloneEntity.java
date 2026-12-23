package net.alshanex.magic_realms.entity.marcus;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.capabilities.magic.MagicManager;
import io.redspace.ironsspellbooks.entity.mobs.abstract_spell_casting_mob.AbstractSpellCastingMob;
import io.redspace.ironsspellbooks.entity.mobs.goals.WizardAttackGoal;
import io.redspace.ironsspellbooks.particle.BlastwaveParticleOptions;
import io.redspace.ironsspellbooks.registries.MobEffectRegistry;
import io.redspace.ironsspellbooks.registries.SoundRegistry;
import io.redspace.ironsspellbooks.util.ParticleHelper;
import net.alshanex.magic_realms.entity.chimera.ChimeraEntity;
import net.alshanex.magic_realms.registry.MRSpellRegistry;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;

/**
 * Decoy ice clone summoned by Marcus during the Phase 1 Blizzard.
 * Casts Phase 1 spells with Marcus's ice spell power, has no passive freeze aura,
 * and shatters into damaging ice shards when hit.
 */
public class MarcusIceCloneEntity extends AbstractSpellCastingMob implements Enemy {
    private final AnimatableInstanceCache cloneCache = GeckoLibUtil.createInstanceCache(this);
    private UUID masterUUID;
    private boolean shattering = false;
    private boolean hasShattered = false;

    public MarcusIceCloneEntity(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 0;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return AbstractSpellCastingMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.ARMOR, 0.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5)
                .add(Attributes.MOVEMENT_SPEED, 0.36)
                .add(Attributes.FOLLOW_RANGE, 48.0)
                .add(AttributeRegistry.MAX_MANA, 2000.0)
                .add(AttributeRegistry.ICE_SPELL_POWER, 1.2);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MarcusCloneSeparationGoal(this, 1.15));
        WizardAttackGoal attackGoal = new WizardAttackGoal(this, 1.2f, 25, 45);
        attackGoal.setSpellQuality(0.35f, 0.55f);
        attackGoal.setSpells(
                List.of(MRSpellRegistry.ICE_SPIKE.get(), MRSpellRegistry.ICE_SNAKE.get(), MRSpellRegistry.GLACIER_BREAKDOWN.get()),
                List.of(MRSpellRegistry.SPIKE_BARRAGE.get()),
                List.of(),
                List.of()
        );
        this.goalSelector.addGoal(2, attackGoal);
        this.goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.9));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    public void setMasterUUID(@Nullable UUID uuid) {
        this.masterUUID = uuid;
    }

    @Nullable
    public UUID getMasterUUID() {
        return this.masterUUID;
    }

    public boolean isShattering() {
        return this.shattering;
    }

    @Override
    public boolean isAlliedTo(Entity other) {
        if (other instanceof MarcusEntity || other instanceof MarcusIceCloneEntity) {
            return true;
        }
        if (other instanceof ChimeraEntity chimera && this.masterUUID != null && this.masterUUID.equals(chimera.getMasterUUID().orElse(null))) {
            return !chimera.hasBetrayedMaster();
        }
        return super.isAlliedTo(other);
    }

    @Override
    protected Component getTypeName() {
        return Component.translatable("entity.magic_realms.marcus");
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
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

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;

        // If Marcus is gone or no longer in Blizzard, shatter harmlessly and vanish
        if (this.masterUUID != null && level() instanceof ServerLevel sl) {
            var master = sl.getEntity(this.masterUUID);
            if (!(master instanceof MarcusEntity marcus) || !marcus.isAlive() || !marcus.isBlizzardActive()) {
                MagicManager.spawnParticles(sl, ParticleHelper.SNOWFLAKE, getX(), getY() + 1.0, getZ(), 20, 0.4, 0.6, 0.4, 0.08, false);
                this.discard();
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide) return super.hurt(source, amount);
        if (hasShattered || amount < 1.0f) return false;
        if (source.getEntity() instanceof MarcusEntity || source.getEntity() instanceof MarcusIceCloneEntity) {
            return false;
        }
        boolean wasHurt = super.hurt(source, amount);
        if (wasHurt && this.isDeadOrDying()) {
            shatterIntoIceShards();
        }
        return wasHurt;
    }

    @Override
    public void die(DamageSource damageSource) {
        if (!level().isClientSide && !hasShattered) {
            shatterIntoIceShards();
            return;
        }
        super.die(damageSource);
    }

    private void shatterIntoIceShards() {
        if (hasShattered || !(level() instanceof ServerLevel sl)) return;
        hasShattered = true;
        cancelCast();

        float spellPower = 1.2f;
        if (this.masterUUID != null && sl.getEntity(this.masterUUID) instanceof MarcusEntity marcus) {
            spellPower = (float) marcus.getAttributeValue(AttributeRegistry.ICE_SPELL_POWER);
        }
        float shatterDamage = 6.0f * spellPower;

        level().playSound(null, getX(), getY(), getZ(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 1.5f, 0.8f);
        level().playSound(null, getX(), getY(), getZ(), SoundRegistry.ICE_CAST.get(), SoundSource.HOSTILE, 1.2f, 1.1f);

        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()),
                getX(), getY() + 1.0, getZ(), 45, 0.45, 0.65, 0.45, 0.25);
        MagicManager.spawnParticles(sl, new BlastwaveParticleOptions(SchoolRegistry.ICE.get().getTargetingColor(), 4.5f),
                getX(), getY() + 0.25, getZ(), 1, 0, 0, 0, 0, true);
        MagicManager.spawnParticles(sl, ParticleHelper.SNOWFLAKE, getX(), getY() + 1.0, getZ(), 35, 0.8, 0.8, 0.8, 0.18, false);

        this.shattering = true;
        try {
            double radius = 4.5;
            for (LivingEntity target : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(radius),
                    e -> e != this && e.isAlive() && !this.isAlliedTo(e))) {
                target.hurt(this.damageSources().mobAttack(this), shatterDamage);
                target.setTicksFrozen(Math.min(target.getTicksRequiredToFreeze() + 100, target.getTicksFrozen() + 100));
                target.addEffect(new MobEffectInstance(MobEffectRegistry.CHILLED, 60, 0));
            }
        } finally {
            this.shattering = false;
        }

        this.discard();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (masterUUID != null) {
            tag.putUUID("MasterUUID", masterUUID);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("MasterUUID")) {
            this.masterUUID = tag.getUUID("MasterUUID");
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "marcus_clone_main", 4, this::mainPredicate));
    }

    private PlayState mainPredicate(AnimationState<MarcusIceCloneEntity> state) {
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
        return this.cloneCache;
    }
}
