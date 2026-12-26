package net.alshanex.magic_realms.registry;

import com.mojang.serialization.MapCodec;
import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.worldgen.AddMercenarySpawnsModifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public class MRBiomeModifiers {

    public static final DeferredRegister<MapCodec<? extends BiomeModifier>> BIOME_MODIFIER_SERIALIZERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.BIOME_MODIFIER_SERIALIZERS, MagicRealms.MODID);

    public static final DeferredHolder<MapCodec<? extends BiomeModifier>, MapCodec<AddMercenarySpawnsModifier>>
            ADD_MERCENARY_SPAWNS = BIOME_MODIFIER_SERIALIZERS.register(
            "add_mercenary_spawns", () -> AddMercenarySpawnsModifier.CODEC);

    public static void register(IEventBus modEventBus) {
        BIOME_MODIFIER_SERIALIZERS.register(modEventBus);
    }
}
