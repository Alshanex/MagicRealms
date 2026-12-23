package net.alshanex.magic_realms.entity.tavernkeep;

import io.redspace.ironsspellbooks.entity.mobs.IAnimatedAttacker;
import io.redspace.ironsspellbooks.entity.mobs.abstract_spell_casting_mob.AbstractSpellCastingMob;
import io.redspace.ironsspellbooks.entity.spells.sunbeam.SunbeamEntity;
import io.redspace.ironsspellbooks.registries.SoundRegistry;
import net.alshanex.magic_realms.registry.MREntityRegistry;
import net.alshanex.magic_realms.world.dimension.TavernTrialEvents;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Static, invulnerable Tavernkeeper arbiter used exclusively inside the Trial of Light dimension.
 * Remains anchored at the center of the player's 50x50 arena, continuously aims at the challenger,
 * and fires scaling Sunbeam volleys across the 5x5 floor sections for 2 minutes.
 */
public class TrialTavernKeeperEntity extends AbstractSpellCastingMob implements IAnimatedAttacker {
    public static final int TRIAL_DURATION_TICKS = 2400; // 2 minutes
    private static final int CENTER_SECTION = 12; // gx = 2, gz = 2

    private final ServerBossEvent bossEvent = new ServerBossEvent(
            Component.translatable("bossbar.magic_realms.tavernkeeper_trial", "02:00"),
            BossEvent.BossBarColor.YELLOW,
            BossEvent.BossBarOverlay.PROGRESS
    );

    @Nullable
    private UUID challengerUuid;
    private int arenaCenterX = 0;
    private int elapsedTicks = 0;
    private int volleyCooldown = 25;
    private int telegraphTicks = 0;
    private int restoreTicks = 0;
    private final List<Integer> telegraphedSections = new ArrayList<>();
    private final List<Integer> impactSections = new ArrayList<>();
    private boolean finished = false;
    private RawAnimation currentAnimation = null;

    private final AnimationController<TrialTavernKeeperEntity> animController =
            new AnimationController<>(this, "trial_keeper_anim", 0, this::predicate);

    public TrialTavernKeeperEntity(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 0;
    }

    public TrialTavernKeeperEntity(Level level, UUID challengerUuid, int arenaCenterX) {
        this(MREntityRegistry.TRIAL_TAVERNKEEP.get(), level);
        this.challengerUuid = challengerUuid;
        this.arenaCenterX = arenaCenterX;
    }

    public static AttributeSupplier.Builder prepareAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 100.0)
                .add(Attributes.MOVEMENT_SPEED, 0.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void registerGoals() {
        // Intentionally empty: stays static at the center and aims manually at the challenger.
    }

    @Nullable
    public UUID getChallengerUuid() {
        return challengerUuid;
    }

    public int getArenaCenterX() {
        return arenaCenterX;
    }

    public float getTrialProgress() {
        return Mth.clamp((float) elapsedTicks / TRIAL_DURATION_TICKS, 0.0f, 1.0f);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("entity.magic_realms.tavernkeep.name");
    }

    @Override
    public boolean isCustomNameVisible() {
        return true;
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
    public void tick() {
        super.tick();
        if (this.level().isClientSide || finished) return;
        if (!(this.level() instanceof ServerLevel sl)) return;

        // Keep anchored on the center dais
        this.setDeltaMovement(Vec3.ZERO);
        if (Math.abs(getX() - (arenaCenterX + 0.5)) > 0.1 || Math.abs(getZ() - 0.5) > 0.1 || Math.abs(getY() - 65.0) > 0.2) {
            this.setPos(arenaCenterX + 0.5, 65.0, 0.5);
        }

        if (challengerUuid == null) {
            discard();
            return;
        }

        ServerPlayer player = sl.getServer().getPlayerList().getPlayer(challengerUuid);
        if (player == null || player.level() != sl || !player.isAlive()) {
            cleanupBossBar();
            discard();
            return;
        }

        // Ensure bossbar is attached to the challenger
        if (!bossEvent.getPlayers().contains(player)) {
            bossEvent.addPlayer(player);
        }

        // Aim continuously at the challenger
        this.lookAt(EntityAnchorArgument.Anchor.EYES, player.getEyePosition());
        this.setYBodyRot(this.getYHeadRot());

        elapsedTicks++;
        int remainingTicks = Math.max(0, TRIAL_DURATION_TICKS - elapsedTicks);
        int totalSec = (remainingTicks + 19) / 20;
        String timerStr = String.format("%02d:%02d", totalSec / 60, totalSec % 60);
        bossEvent.setProgress(Mth.clamp((float) remainingTicks / TRIAL_DURATION_TICKS, 0.0f, 1.0f));
        bossEvent.setName(Component.translatable("bossbar.magic_realms.tavernkeeper_trial", timerStr));

        if (elapsedTicks >= TRIAL_DURATION_TICKS) {
            finished = true;
            restoreSectionFloors(sl, impactSections);
            restoreSectionFloors(sl, telegraphedSections);
            cleanupBossBar();
            TavernTrialEvents.completeTrial(player, this);
            return;
        }

        if (restoreTicks > 0) {
            restoreTicks--;
            // Check exact section bounds (including 1-block gold borders) at the exact Sunbeam impact tick
            if (restoreTicks == 2 && isPlayerInSections(player, impactSections)) {
                finished = true;
                restoreSectionFloors(sl, impactSections);
                impactSections.clear();
                cleanupBossBar();
                TavernTrialEvents.failTrial(player);
                return;
            }
            if (restoreTicks == 0) {
                restoreSectionFloors(sl, impactSections);
                impactSections.clear();
            }
            return;
        }

        if (telegraphTicks > 0) {
            telegraphTicks--;
            if (telegraphTicks % 4 == 0) {
                spawnTelegraphParticles(sl, telegraphedSections);
            }
            if (telegraphTicks == 0) {
                spawnSunbeams(sl, telegraphedSections);
                impactSections.clear();
                impactSections.addAll(telegraphedSections);
                telegraphedSections.clear();
                restoreTicks = SunbeamEntity.WARMUP_TIME + 2;
                float progress = Mth.clamp((float) elapsedTicks / TRIAL_DURATION_TICKS, 0.0f, 1.0f);
                volleyCooldown = Math.round(Mth.lerp(progress, 24.0f, 8.0f));
            }
            return;
        }

        if (--volleyCooldown <= 0) {
            float progress = Mth.clamp((float) elapsedTicks / TRIAL_DURATION_TICKS, 0.0f, 1.0f);
            int beamCount = Math.round(Mth.lerp(progress, 3.0f, 10.0f));
            int telegraphDuration = Math.round(Mth.lerp(progress, 24.0f, 16.0f));
            beginTelegraph(sl, player, beamCount, telegraphDuration);
        }
    }

    private void beginTelegraph(ServerLevel sl, ServerPlayer player, int beamCount, int telegraphDuration) {
        int playerGx = Mth.clamp((int) Math.floor((player.getX() - (arenaCenterX - 25.0)) / 10.0), 0, 4);
        int playerGz = Mth.clamp((int) Math.floor((player.getZ() + 25.0) / 10.0), 0, 4);
        int playerSection = playerGz * 5 + playerGx;

        List<Integer> sections = new ArrayList<>(24);
        for (int i = 0; i < 25; i++) {
            if (i != playerSection && i != CENTER_SECTION) {
                sections.add(i);
            }
        }
        Collections.shuffle(sections);

        telegraphedSections.clear();
        if (playerSection != CENTER_SECTION && this.random.nextFloat() < 0.65f) {
            telegraphedSections.add(playerSection);
        }
        for (int sec : sections) {
            if (telegraphedSections.size() >= beamCount) break;
            telegraphedSections.add(sec);
        }

        highlightSectionFloors(sl, telegraphedSections);
        spawnTelegraphParticles(sl, telegraphedSections);
        this.telegraphTicks = telegraphDuration;

        sl.playSound(null, getX(), getY(), getZ(), SoundRegistry.SUNBEAM_WINDUP.get(), SoundSource.HOSTILE, 2.0f, 1.0f);
    }

    private void spawnSunbeams(ServerLevel sl, List<Integer> chosen) {
        for (int sec : chosen) {
            int gx = sec % 5;
            int gz = sec / 5;
            double sx = arenaCenterX - 25.0 + gx * 10.0 + 5.0;
            double sz = -25.0 + gz * 10.0 + 5.0;

            SunbeamEntity sunbeam = new SunbeamEntity(sl);
            sunbeam.setOwner(this);
            sunbeam.moveTo(sx, 64.0, sz);
            sunbeam.setRadius(6.0f);
            sunbeam.setDamage(6.0f);
            sl.addFreshEntity(sunbeam);
        }
        serverTriggerAnimation("instant_projectile");
    }

    private boolean isPlayerInSections(ServerPlayer player, List<Integer> sections) {
        double minX = arenaCenterX - 25.0;
        double minZ = -25.0;
        double px = player.getX();
        double pz = player.getZ();
        for (int sec : sections) {
            int gx = sec % 5;
            int gz = sec / 5;
            double sx0 = minX + gx * 10.0;
            double sz0 = minZ + gz * 10.0;
            // Include all 4 surrounding 1-block gold borders and corner froglights around each 10x10 section
            if (px >= sx0 - 0.3 && px <= sx0 + 11.3 && pz >= sz0 - 0.3 && pz <= sz0 + 11.3) {
                return true;
            }
        }
        return false;
    }

    private void highlightSectionFloors(ServerLevel sl, List<Integer> sections) {
        int minX = arenaCenterX - 25;
        int maxX = arenaCenterX + 24;
        int minZ = -25;
        int maxZ = 24;
        for (int sec : sections) {
            int gx = sec % 5;
            int gz = sec / 5;
            int sx0 = minX + gx * 10;
            int sz0 = minZ + gz * 10;
            for (int dx = 1; dx <= 9; dx++) {
                for (int dz = 1; dz <= 9; dz++) {
                    int wx = sx0 + dx;
                    int wz = sz0 + dz;
                    if (wx == maxX || wz == maxZ) continue;
                    sl.setBlock(new BlockPos(wx, 63, wz), Blocks.SHROOMLIGHT.defaultBlockState(), 2);
                }
            }
        }
    }

    private void restoreSectionFloors(ServerLevel sl, List<Integer> sections) {
        int minX = arenaCenterX - 25;
        int maxX = arenaCenterX + 24;
        int minZ = -25;
        int maxZ = 24;
        for (int sec : sections) {
            int gx = sec % 5;
            int gz = sec / 5;
            int sx0 = minX + gx * 10;
            int sz0 = minZ + gz * 10;
            for (int dx = 1; dx <= 9; dx++) {
                for (int dz = 1; dz <= 9; dz++) {
                    int wx = sx0 + dx;
                    int wz = sz0 + dz;
                    if (wx == maxX || wz == maxZ) continue;
                    BlockState state = ((wx + wz) & 1) == 0
                            ? Blocks.SMOOTH_QUARTZ.defaultBlockState()
                            : Blocks.QUARTZ_BRICKS.defaultBlockState();
                    sl.setBlock(new BlockPos(wx, 63, wz), state, 2);
                }
            }
        }
    }

    private void spawnTelegraphParticles(ServerLevel sl, List<Integer> sections) {
        int minX = arenaCenterX - 25;
        int minZ = -25;
        for (int sec : sections) {
            int gx = sec % 5;
            int gz = sec / 5;
            double cx = minX + gx * 10 + 5.0;
            double cz = minZ + gz * 10 + 5.0;
            sl.sendParticles(ParticleTypes.END_ROD, cx, 64.4, cz, 12, 3.2, 0.3, 3.2, 0.02);
        }
    }

    public void cleanupBossBar() {
        bossEvent.removeAllPlayers();
    }

    @Override
    public void onRemovedFromLevel() {
        cleanupBossBar();
        super.onRemovedFromLevel();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (challengerUuid != null) {
            tag.putUUID("Challenger", challengerUuid);
        }
        tag.putInt("ArenaCenterX", arenaCenterX);
        tag.putInt("ElapsedTicks", elapsedTicks);
        tag.putInt("VolleyCooldown", volleyCooldown);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Challenger")) {
            this.challengerUuid = tag.getUUID("Challenger");
        }
        this.arenaCenterX = tag.getInt("ArenaCenterX");
        this.elapsedTicks = tag.getInt("ElapsedTicks");
        this.volleyCooldown = tag.getInt("VolleyCooldown");
    }

    @Override
    public void playAnimation(String animationId) {
        try {
            currentAnimation = RawAnimation.begin().thenPlay(animationId);
        } catch (Exception ignored) {
        }
    }

    private PlayState predicate(AnimationState<TrialTavernKeeperEntity> event) {
        var controller = event.getController();
        if (currentAnimation != null) {
            controller.forceAnimationReset();
            controller.setAnimation(currentAnimation);
            currentAnimation = null;
            return PlayState.CONTINUE;
        }
        return PlayState.CONTINUE;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllerRegistrar) {
        controllerRegistrar.add(animController);
        super.registerControllers(controllerRegistrar);
    }
}
