package net.alshanex.magic_realms.spells;

import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.capabilities.magic.MagicManager;
import io.redspace.ironsspellbooks.registries.SoundRegistry;
import io.redspace.ironsspellbooks.util.ParticleHelper;
import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.entity.chimera.ChimeraEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;

public class BloodTransfusionSpell extends AbstractSpell {
    private final ResourceLocation spellId = ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "blood_transfusion");

    private final DefaultConfig defaultConfig = new DefaultConfig()
            .setMinRarity(SpellRarity.EPIC)
            .setSchoolResource(SchoolRegistry.BLOOD_RESOURCE)
            .setMaxLevel(3)
            .setCooldownSeconds(20)
            .build();

    public BloodTransfusionSpell() {
        this.manaCostPerLevel = 10;
        this.baseSpellPower = 10;
        this.spellPowerPerLevel = 2;
        this.castTime = 25;
        this.baseManaCost = 40;
    }

    @Override public CastType getCastType() { return CastType.LONG; }
    @Override public DefaultConfig getDefaultConfig() { return defaultConfig; }
    @Override public ResourceLocation getSpellResource() { return spellId; }
    @Override public Optional<SoundEvent> getCastFinishSound() { return Optional.of(SoundRegistry.HEARTSTOP_CAST.get()); }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData) {
        if (entity.getHealth() <= entity.getMaxHealth() * 0.20f) return false;
        List<ChimeraEntity> alive = getAliveTupilaqs(level, entity);
        long activeCount = alive.stream().filter(ChimeraEntity::isBloodTransfusionActive).count();
        if (activeCount >= 2) return false;
        return alive.stream().anyMatch(c -> !c.isBloodTransfusionActive());
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        List<ChimeraEntity> alive = getAliveTupilaqs(level, entity);
        long activeCount = alive.stream().filter(ChimeraEntity::isBloodTransfusionActive).count();
        int remainingSlots = (int) Math.max(0, 2 - activeCount);
        if (remainingSlots > 0 && !alive.isEmpty() && entity.getHealth() > entity.getMaxHealth() * 0.20f) {
            float cost = entity.getMaxHealth() * 0.10f;
            entity.setHealth(Math.max(1.0f, entity.getHealth() - cost));
            int buffed = 0;
            for (ChimeraEntity tupilaq : alive) {
                if (tupilaq.isBloodTransfusionActive()) continue;
                tupilaq.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 140, 2));
                tupilaq.setBloodTransfusionInvulnerableTicks(100);
                MagicManager.spawnParticles(level, ParticleHelper.BLOOD, tupilaq.getX(), tupilaq.getY() + 1.0, tupilaq.getZ(), 25, 0.4, 0.5, 0.4, 0.1, false);
                buffed++;
                if (buffed >= remainingSlots) break;
            }
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    private List<ChimeraEntity> getAliveTupilaqs(Level level, LivingEntity caster) {
        return level.getEntitiesOfClass(ChimeraEntity.class, caster.getBoundingBox().inflate(48),
                c -> c.isAlive() && !c.isDowned() && !c.isScattering() && caster.getUUID().equals(c.getMasterUUID().orElse(null)));
    }

    @Override public boolean allowCrafting() { return false; }
    @Override public boolean allowLooting() { return false; }
}
