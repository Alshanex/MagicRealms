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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;
import net.alshanex.magic_realms.entity.marcus.MarcusEntity;
import net.minecraft.server.level.ServerLevel;

public class AwakeningSpell extends AbstractSpell {
    private final ResourceLocation spellId = ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "awakening");

    private final DefaultConfig defaultConfig = new DefaultConfig()
            .setMinRarity(SpellRarity.RARE)
            .setSchoolResource(SchoolRegistry.BLOOD_RESOURCE)
            .setMaxLevel(3)
            .setCooldownSeconds(16)
            .build();

    public AwakeningSpell() {
        this.manaCostPerLevel = 8;
        this.baseSpellPower = 8;
        this.spellPowerPerLevel = 2;
        this.castTime = 25;
        this.baseManaCost = 35;
    }

    @Override public CastType getCastType() { return CastType.LONG; }
    @Override public DefaultConfig getDefaultConfig() { return defaultConfig; }
    @Override public ResourceLocation getSpellResource() { return spellId; }
    @Override public Optional<SoundEvent> getCastFinishSound() { return Optional.of(SoundRegistry.HEARTSTOP_CAST.get()); }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData) {
        if (entity.getHealth() <= entity.getMaxHealth() * 0.15f) return false;
        return !getDownedTupilaqs(level, entity).isEmpty();
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        List<ChimeraEntity> downed = getDownedTupilaqs(level, entity);
        if (!downed.isEmpty() && entity.getHealth() > entity.getMaxHealth() * 0.15f) {
            float cost = entity.getMaxHealth() * 0.05f;
            entity.setHealth(Math.max(1.0f, entity.getHealth() - cost));
            ChimeraEntity target = downed.get(entity.getRandom().nextInt(downed.size()));
            target.reassemble();
            MagicManager.spawnParticles(level, ParticleHelper.BLOOD, target.getX(), target.getY() + 0.5, target.getZ(), 35, 0.6, 0.4, 0.6, 0.12, false);
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    private List<ChimeraEntity> getDownedTupilaqs(Level level, LivingEntity caster) {
        return level.getEntitiesOfClass(ChimeraEntity.class, caster.getBoundingBox().inflate(48),
                c -> {
                    if (!c.isDowned()) return false;
                    if (c.getMasterUUID().isPresent() && level instanceof ServerLevel sl) {
                        var master = sl.getEntity(c.getMasterUUID().get());
                        if (master instanceof MarcusEntity marcus && marcus.isPhase3OrTransitioningTo3()) {
                            return false;
                        }
                    }
                    return true;
                });
    }

    @Override public boolean allowCrafting() { return false; }
    @Override public boolean allowLooting() { return false; }
}
