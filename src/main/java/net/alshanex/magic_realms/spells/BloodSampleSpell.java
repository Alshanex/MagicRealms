package net.alshanex.magic_realms.spells;

import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.capabilities.magic.MagicManager;
import io.redspace.ironsspellbooks.damage.DamageSources;
import io.redspace.ironsspellbooks.registries.SoundRegistry;
import io.redspace.ironsspellbooks.util.ParticleHelper;
import net.alshanex.magic_realms.MagicRealms;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

public class BloodSampleSpell extends AbstractSpell {
    private final ResourceLocation spellId = ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "blood_sample");

    private final DefaultConfig defaultConfig = new DefaultConfig()
            .setMinRarity(SpellRarity.RARE)
            .setSchoolResource(SchoolRegistry.BLOOD_RESOURCE)
            .setMaxLevel(5)
            .setCooldownSeconds(14)
            .build();

    public BloodSampleSpell() {
        this.manaCostPerLevel = 8;
        this.baseSpellPower = 6;
        this.spellPowerPerLevel = 1;
        this.castTime = 20;
        this.baseManaCost = 30;
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(
                Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getSpellPower(spellLevel, caster), 2))
        );
    }

    @Override public CastType getCastType() { return CastType.LONG; }
    @Override public DefaultConfig getDefaultConfig() { return defaultConfig; }
    @Override public ResourceLocation getSpellResource() { return spellId; }
    @Override public Optional<SoundEvent> getCastFinishSound() { return Optional.of(SoundRegistry.BLOOD_CAST.get()); }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData) {
        return Utils.preCastTargetHelper(level, entity, playerMagicData, this, 20, .2f, false);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        LivingEntity target = MRBossSpellHelper.getTargetedEntity(level, playerMagicData);
        if (target != null && !level.isClientSide) {
            DamageSources.applyDamage(target, getSpellPower(spellLevel, entity), getDamageSource(entity));

            // Steal one beneficial effect from the target
            List<MobEffectInstance> beneficial = target.getActiveEffects().stream()
                    .filter(e -> e.getEffect().value().isBeneficial())
                    .toList();
            if (!beneficial.isEmpty()) {
                MobEffectInstance stolen = beneficial.get(entity.getRandom().nextInt(beneficial.size()));
                target.removeEffect(stolen.getEffect());
                entity.addEffect(new MobEffectInstance(
                        stolen.getEffect(),
                        Math.min(stolen.getDuration(), 300),
                        stolen.getAmplifier()
                ));
            }

            // Blood siphon particle trail from target to caster
            Vec3 from = target.getEyePosition();
            Vec3 to = entity.getEyePosition();
            for (int i = 0; i <= 10; i++) {
                double t = i / 10.0;
                Vec3 p = from.lerp(to, t);
                MagicManager.spawnParticles(level, ParticleHelper.BLOOD, p.x, p.y, p.z, 2, 0.05, 0.05, 0.05, 0.02, false);
            }
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override public boolean allowCrafting() { return false; }
    @Override public boolean allowLooting() { return false; }
}
