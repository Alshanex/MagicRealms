package net.alshanex.magic_realms.registry;

import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.spells.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

import static io.redspace.ironsspellbooks.api.registry.SpellRegistry.SPELL_REGISTRY_KEY;

public class MRSpellRegistry {
    public static final DeferredRegister<AbstractSpell> SPELLS = DeferredRegister.create(SPELL_REGISTRY_KEY, MagicRealms.MODID);
    public static void register(IEventBus eventBus) {
        SPELLS.register(eventBus);
    }

    private static Supplier<AbstractSpell> registerSpell(AbstractSpell spell) {
        return SPELLS.register(spell.getSpellName(), () -> spell);
    }

    public static final Supplier<AbstractSpell> SLIME_RAIN = registerSpell(new SlimeRainSpell());
    public static final Supplier<AbstractSpell> ICE_SNAKE = registerSpell(new IceSnakeSpell());
    public static final Supplier<AbstractSpell> SPIKE_BARRAGE = registerSpell(new SpikeBarrageSpell());
    public static final Supplier<AbstractSpell> ICE_SPIKE = registerSpell(new IceSpikeSpell());
    public static final Supplier<AbstractSpell> GLACIER_BREAKDOWN = registerSpell(new GlacierBreakdownSpell());
    public static final Supplier<AbstractSpell> BLOODY_ICE_SPIKE = registerSpell(new BloodyIceSpikeSpell());
    public static final Supplier<AbstractSpell> BLOODY_GLACIER_BREAKDOWN = registerSpell(new BloodyGlacierBreakdownSpell());
    public static final Supplier<AbstractSpell> BLOODY_ICE_SERPENT = registerSpell(new BloodyIceSerpentSpell());
    public static final Supplier<AbstractSpell> BLOOD_TRANSFUSION = registerSpell(new BloodTransfusionSpell());
    public static final Supplier<AbstractSpell> AWAKENING = registerSpell(new AwakeningSpell());
    public static final Supplier<AbstractSpell> BLOOD_WAVE = registerSpell(new BloodWaveSpell());
    public static final Supplier<AbstractSpell> BLOOD_SAMPLE = registerSpell(new BloodSampleSpell());
    public static final Supplier<AbstractSpell> SUMMON_CHIMERA = registerSpell(new SummonChimeraSpell());
}
