package net.alshanex.magic_realms.entity.tavernkeep;

import net.alshanex.magic_realms.registry.MREntityRegistry;
import net.alshanex.magic_realms.world.dimension.TavernTrialEvents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/**
 * Invulnerable bunny that chases the challenger during the Tavernkeeper's Trial of Light.
 * Unaffected by sunbeams, scales its speed with trial progress while remaining outrunnable by sprinting,
 * and fails the trial if it catches the player.
 */
public class TrialBunnyEntity extends Rabbit {
    private static final double BASE_SPEED = 0.33;
    private static final double MAX_SPEED = 0.40;

    @Nullable
    private UUID challengerUuid;
    private int arenaCenterX = 0;

    public TrialBunnyEntity(EntityType<? extends Rabbit> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 0;
        this.setVariant(Variant.EVIL);
    }

    public TrialBunnyEntity(Level level, UUID challengerUuid, int arenaCenterX) {
        this(MREntityRegistry.TRIAL_BUNNY.get(), level);
        this.challengerUuid = challengerUuid;
        this.arenaCenterX = arenaCenterX;
    }

    public static AttributeSupplier.Builder prepareAttributes() {
        return Rabbit.createAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, BASE_SPEED)
                .add(Attributes.ATTACK_DAMAGE, 1.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 64.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 16.0F));
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public boolean canFreeze() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effectInstance) {
        return false;
    }

    @Override
    public boolean isPickable() {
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
    public boolean skipAttackInteraction(Entity entity) {
        return true;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        return InteractionResult.FAIL;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (!this.level().isClientSide && target instanceof ServerPlayer player && player.getUUID().equals(challengerUuid)) {
            TavernTrialEvents.failTrial(player);
            return true;
        }
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide || !(this.level() instanceof ServerLevel sl)) return;

        if (challengerUuid == null) {
            discard();
            return;
        }

        ServerPlayer player = sl.getServer().getPlayerList().getPlayer(challengerUuid);
        if (player == null || player.level() != sl || !player.isAlive()) {
            discard();
            return;
        }

        List<TrialTavernKeeperEntity> keepers = sl.getEntitiesOfClass(TrialTavernKeeperEntity.class,
                new AABB(arenaCenterX - 32, 60, -32, arenaCenterX + 32, 72, 32),
                k -> k.isAlive() && challengerUuid.equals(k.getChallengerUuid()));
        if (keepers.isEmpty()) {
            discard();
            return;
        }

        float progress = keepers.get(0).getTrialProgress();
        double scaledSpeed = Mth.lerp(progress, BASE_SPEED, MAX_SPEED);
        var speedAttr = this.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speedAttr != null) {
            speedAttr.setBaseValue(scaledSpeed);
        }

        if (this.getTarget() != player) {
            this.setTarget(player);
        }

        // Direct straight-line chase so the bunny cuts through the center Tavernkeeper zone
        // instead of pathing around the player-only barrier walls.
        this.getNavigation().stop();
        this.getLookControl().setLookAt(player, 30.0F, 30.0F);

        double cMinX = arenaCenterX - 6.5;
        double cMaxX = arenaCenterX + 7.5;
        double cMinZ = -6.5;
        double cMaxZ = 7.5;
        boolean inCenterZone = getX() >= cMinX && getX() <= cMaxX && getZ() >= cMinZ && getZ() <= cMaxZ;

        boolean onDais = Math.abs(getX() - (arenaCenterX + 0.5)) <= 1.8 && Math.abs(getZ() - 0.5) <= 1.8;
        double groundY = onDais ? 65.0 : 64.0;
        if (getY() < groundY) {
            setPos(getX(), groundY, getZ());
        }

        if (inCenterZone) {
            this.noPhysics = true;
            double dx = player.getX() - getX();
            double dz = player.getZ() - getZ();
            double dist = Math.sqrt(dx * dx + dz * dz);
            double stepSpeed = scaledSpeed * 0.65;
            double vx = dist > 0.01 ? (dx / dist) * stepSpeed : 0.0;
            double vz = dist > 0.01 ? (dz / dist) * stepSpeed : 0.0;

            double vy = Math.max(-0.25, getDeltaMovement().y - 0.08);
            if (getY() <= groundY + 0.05) {
                setPos(getX(), groundY, getZ());
                vy = 0.26; // Small hop arc while crossing the center zone
            }
            setDeltaMovement(vx, vy, vz);
            if (dist > 0.01) {
                float yaw = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0f;
                setYRot(yaw);
                yBodyRot = yaw;
                yHeadRot = yaw;
            }
        } else {
            if (this.noPhysics && getY() < 64.05) {
                setPos(getX(), 64.05, getZ());
            }
            this.noPhysics = false;
            this.getMoveControl().setWantedPosition(player.getX(), 64.0, player.getZ(), 1.0);
        }

        if (this.distanceToSqr(player) <= 1.25 * 1.25) {
            TavernTrialEvents.failTrial(player);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (challengerUuid != null) {
            tag.putUUID("Challenger", challengerUuid);
        }
        tag.putInt("ArenaCenterX", arenaCenterX);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.challengerUuid = tag.hasUUID("Challenger") ? tag.getUUID("Challenger") : null;
        this.arenaCenterX = tag.getInt("ArenaCenterX");
        this.setVariant(Variant.EVIL);
    }
}
