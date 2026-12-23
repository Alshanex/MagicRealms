package net.alshanex.magic_realms.registry;

import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.entity.BloodArrowEntity;
import net.alshanex.magic_realms.entity.SeatEntity;
import net.alshanex.magic_realms.entity.chimera.ChimeraEntity;
import net.alshanex.magic_realms.entity.creeper.MagicCreeperEntity;
import net.alshanex.magic_realms.entity.enderman.WizardEndermanEntity;
import net.alshanex.magic_realms.entity.humans.exclusive.ace.AceEntity;
import net.alshanex.magic_realms.entity.humans.exclusive.aliana.AlianaEntity;
import net.alshanex.magic_realms.entity.humans.exclusive.alshanex.AlshanexEntity;
import net.alshanex.magic_realms.entity.humans.exclusive.amadeus.AmadeusEntity;
import net.alshanex.magic_realms.entity.humans.exclusive.catas.CatasEntity;
import net.alshanex.magic_realms.entity.humans.exclusive.gojo_mojo.GojoMojoEntity;
import net.alshanex.magic_realms.entity.humans.exclusive.jara.JaraEntity;
import net.alshanex.magic_realms.entity.humans.exclusive.lilac.LilacEntity;
import net.alshanex.magic_realms.entity.flying_arrow.FloatingArrowEntity;
import net.alshanex.magic_realms.entity.humans.RandomHumanEntity;
import net.alshanex.magic_realms.entity.humans.HostileRandomHumanEntity;
import net.alshanex.magic_realms.entity.slime.MagicSlimeEntity;
import net.alshanex.magic_realms.entity.slime.SummonedMagicSlimeEntity;
import net.alshanex.magic_realms.entity.marcus.MarcusEntity;
import net.alshanex.magic_realms.entity.marcus.MarcusIceCloneEntity;
import net.alshanex.magic_realms.entity.spells.BloodIceBlockProjectile;
import net.alshanex.magic_realms.entity.spells.BloodIceSpikeEntity;
import net.alshanex.magic_realms.entity.spells.HomingIceSpikeRunnerEntity;
import net.alshanex.magic_realms.entity.tavernkeep.TavernKeeperEntity;
import net.alshanex.magic_realms.entity.tavernkeep.TrialBunnyEntity;
import net.alshanex.magic_realms.entity.tavernkeep.TrialTavernKeeperEntity;
import net.alshanex.magic_realms.entity.tim.TimEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class MREntityRegistry {
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, MagicRealms.MODID);

    public static void register(IEventBus eventBus) {
        ENTITIES.register(eventBus);
    }

    public static final DeferredHolder<EntityType<?>, EntityType<RandomHumanEntity>> HUMAN =
            ENTITIES.register("mercenary", () -> EntityType.Builder.<RandomHumanEntity>of(RandomHumanEntity::new, MobCategory.MONSTER)
                    .sized(.6f, 1.8f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "mercenary").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<HostileRandomHumanEntity>> HOSTILE_HUMAN =
            ENTITIES.register("bandit", () -> EntityType.Builder.<HostileRandomHumanEntity>of(HostileRandomHumanEntity::new, MobCategory.MONSTER)
                    .sized(.6f, 1.8f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "bandit").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<TavernKeeperEntity>> TAVERNKEEP =
            ENTITIES.register("tavernkeep", () -> EntityType.Builder.<TavernKeeperEntity>of(TavernKeeperEntity::new, MobCategory.MONSTER)
                    .sized(.6f, 1.8f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "tavernkeep").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<TrialTavernKeeperEntity>> TRIAL_TAVERNKEEP =
            ENTITIES.register("trial_tavernkeep", () -> EntityType.Builder.<TrialTavernKeeperEntity>of(TrialTavernKeeperEntity::new, MobCategory.MONSTER)
                    .sized(.6f, 1.8f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "trial_tavernkeep").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<TrialBunnyEntity>> TRIAL_BUNNY =
            ENTITIES.register("trial_bunny", () -> EntityType.Builder.<TrialBunnyEntity>of(TrialBunnyEntity::new, MobCategory.MONSTER)
                    .sized(0.4f, 0.5f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "trial_bunny").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<AlshanexEntity>> ALSHANEX =
            ENTITIES.register("alshanex_mercenary", () -> EntityType.Builder.<AlshanexEntity>of(AlshanexEntity::new, MobCategory.MONSTER)
                    .sized(.6f, 1.8f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "alshanex_mercenary").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<AlianaEntity>> ALIANA =
            ENTITIES.register("aliana_mercenary", () -> EntityType.Builder.<AlianaEntity>of(AlianaEntity::new, MobCategory.MONSTER)
                    .sized(.6f, 1.8f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "aliana_mercenary").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<CatasEntity>> CATAS =
            ENTITIES.register("catas_mercenary", () -> EntityType.Builder.<CatasEntity>of(CatasEntity::new, MobCategory.MONSTER)
                    .sized(.6f, 1.8f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "catas_mercenary").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<AmadeusEntity>> AMADEUS =
            ENTITIES.register("amadeus_mercenary", () -> EntityType.Builder.<AmadeusEntity>of(AmadeusEntity::new, MobCategory.MONSTER)
                    .sized(.6f, 1.8f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "amadeus_mercenary").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<AceEntity>> ACE =
            ENTITIES.register("eden_mercenary", () -> EntityType.Builder.<AceEntity>of(AceEntity::new, MobCategory.MONSTER)
                    .sized(.6f, 1.8f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "eden_mercenary").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<LilacEntity>> LILAC =
            ENTITIES.register("lilac_mercenary", () -> EntityType.Builder.<LilacEntity>of(LilacEntity::new, MobCategory.MONSTER)
                    .sized(.6f, 1.8f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "lilac_mercenary").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<JaraEntity>> JARA =
            ENTITIES.register("jara_mercenary", () -> EntityType.Builder.<JaraEntity>of(JaraEntity::new, MobCategory.MONSTER)
                    .sized(.6f, 1.8f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "jara_mercenary").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<GojoMojoEntity>> GOJO_MOJO =
            ENTITIES.register("gojo_mojo_mercenary", () -> EntityType.Builder.<GojoMojoEntity>of(GojoMojoEntity::new, MobCategory.MONSTER)
                    .sized(.6f, 1.8f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "gojo_mojo_mercenary").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<MagicSlimeEntity>> MAGIC_SLIME =
            ENTITIES.register("chuchu", () -> EntityType.Builder.<MagicSlimeEntity>of(MagicSlimeEntity::new, MobCategory.MONSTER)
                    .sized(0.52F, 0.52F)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "chuchu").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<SummonedMagicSlimeEntity>> SUMMONED_MAGIC_SLIME =
            ENTITIES.register("summoned_chuchu", () -> EntityType.Builder.<SummonedMagicSlimeEntity>of(SummonedMagicSlimeEntity::new, MobCategory.MONSTER)
                    .sized(0.52F, 0.52F)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "summoned_chuchu").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<SeatEntity>> SEAT =
            ENTITIES.register("seat", () -> EntityType.Builder.<SeatEntity>of(SeatEntity::new, MobCategory.MISC)
                    .sized(0.001F, 0.001F)
                    .clientTrackingRange(10)
                    .updateInterval(20)
                    .build(ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "seat").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<MagicCreeperEntity>> MAGIC_CREEPER =
            ENTITIES.register("fizzle", () -> EntityType.Builder.<MagicCreeperEntity>of(MagicCreeperEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.7F)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "fizzle").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<TimEntity>> TIM =
            ENTITIES.register("tim", () -> EntityType.Builder.<TimEntity>of(TimEntity::new, MobCategory.MONSTER)
                    .sized(.6f, 1.8f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "tim").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<WizardEndermanEntity>> WIZARD_ENDERMAN =
            ENTITIES.register("endermage", () -> EntityType.Builder.of(WizardEndermanEntity::new, MobCategory.MONSTER)
                    .sized(.6f, 1.8f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "endermage").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<FloatingArrowEntity>> FLOATING_ARROW =
            ENTITIES.register("floating_arrow", () -> EntityType.Builder.<FloatingArrowEntity>of(FloatingArrowEntity::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f)
                    .clientTrackingRange(8)
                    .updateInterval(1) // sync every tick
                    .noSummon() // can't be /summon-ed, must be spawned via the item
                    .build(ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "floating_arrow").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<BloodArrowEntity>> BLOOD_ARROW =
            ENTITIES.register("blood_arrow", () -> EntityType.Builder.<BloodArrowEntity>of(BloodArrowEntity::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f)
                    .clientTrackingRange(4)
                    .updateInterval(20)
                    .build(ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "blood_arrow").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<ChimeraEntity>> CHIMERA_ENTITY =
            ENTITIES.register("chimera", () ->
                    EntityType.Builder.<ChimeraEntity>of(ChimeraEntity::new, MobCategory.MONSTER)
                            .sized(ChimeraEntity.BASE_WIDTH, ChimeraEntity.BASE_HEIGHT)
                            .clientTrackingRange(10)
                            .build(ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "chimera").toString())
            );

    public static final DeferredHolder<EntityType<?>, EntityType<HomingIceSpikeRunnerEntity>> HOMING_ICE_SPIKE_RUNNER =
            ENTITIES.register("homing_ice_spike_runner", () ->
                    EntityType.Builder.<HomingIceSpikeRunnerEntity>of(HomingIceSpikeRunnerEntity::new, MobCategory.MISC)
                            .sized(0.1f, 0.1f)
                            .clientTrackingRange(64)
                            .updateInterval(1)
                            .fireImmune()
                            .build(ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "homing_ice_spike_runner").toString())
            );

    public static final DeferredHolder<EntityType<?>, EntityType<BloodIceSpikeEntity>> BLOOD_ICE_SPIKE =
            ENTITIES.register("blood_ice_spike", () ->
                    EntityType.Builder.<BloodIceSpikeEntity>of(BloodIceSpikeEntity::new, MobCategory.MISC)
                            .sized(1.0f, 1.0f)
                            .clientTrackingRange(64)
                            .build(ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "blood_ice_spike").toString())
            );

    public static final DeferredHolder<EntityType<?>, EntityType<BloodIceBlockProjectile>> BLOOD_ICE_BLOCK =
            ENTITIES.register("blood_ice_block", () ->
                    EntityType.Builder.<BloodIceBlockProjectile>of(BloodIceBlockProjectile::new, MobCategory.MISC)
                            .sized(1.2f, 1.2f)
                            .clientTrackingRange(64)
                            .build(ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "blood_ice_block").toString())
            );

    public static final DeferredHolder<EntityType<?>, EntityType<MarcusEntity>> MARCUS =
            ENTITIES.register("marcus", () ->
                    EntityType.Builder.<MarcusEntity>of(MarcusEntity::new, MobCategory.MONSTER)
                            .sized(0.8f, 2.2f)
                            .clientTrackingRange(64)
                            .fireImmune()
                            .build(ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "marcus").toString())
            );

    public static final DeferredHolder<EntityType<?>, EntityType<MarcusIceCloneEntity>> MARCUS_ICE_CLONE =
            ENTITIES.register("marcus_ice_clone", () ->
                    EntityType.Builder.<MarcusIceCloneEntity>of(MarcusIceCloneEntity::new, MobCategory.MONSTER)
                            .sized(0.8f, 2.2f)
                            .clientTrackingRange(64)
                            .build(ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "marcus_ice_clone").toString())
            );
}
