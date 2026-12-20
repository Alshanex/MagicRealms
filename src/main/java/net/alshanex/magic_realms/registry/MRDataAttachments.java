package net.alshanex.magic_realms.registry;

import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.data.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

public class MRDataAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, MagicRealms.MODID);

    public static final Supplier<AttachmentType<ContractData>> CONTRACT_DATA = ATTACHMENT_TYPES.register(
            "contract_data", () -> AttachmentType.builder(() -> new ContractData()).serialize(new ContractData.Serializer()).build()
    );

    public static final Supplier<AttachmentType<ChairSittingData>> CHAIR_SITTING = ATTACHMENT_TYPES.register(
            "chair_sitting",
            () -> AttachmentType.builder(ChairSittingData::new)
                    .serialize(ChairSittingData.CODEC)
                    .build()
    );

    public static final Supplier<AttachmentType<PatrolData>> PATROL = ATTACHMENT_TYPES.register(
            "patrol",
            () -> AttachmentType.builder(PatrolData::new)
                    .serialize(PatrolData.CODEC)
                    .build()
    );

    public static final Supplier<AttachmentType<FearData>> FEAR = ATTACHMENT_TYPES.register(
            "fear",
            () -> AttachmentType.builder(FearData::new)
                    .serialize(new FearData.Serializer())
                    .build()
    );

    public static final Supplier<AttachmentType<MercenaryIdentity>> IDENTITY = ATTACHMENT_TYPES.register(
            "identity",
            () -> AttachmentType.builder(MercenaryIdentity::new)
                    .serialize(new MercenaryIdentity.Serializer())
                    .build()
    );

    public static final Supplier<AttachmentType<PersonalityData>> PERSONALITY = ATTACHMENT_TYPES.register(
            "personality",
            () -> AttachmentType.builder(PersonalityData::new)
                    .serialize(new PersonalityData.Serializer())
                    .sync(PersonalityData.STREAM_CODEC)
                    .build()
    );

    public static final Supplier<AttachmentType<AssignedFixedPersonalitiesData>> ASSIGNED_FIXED_PERSONALITIES =
            ATTACHMENT_TYPES.register(
                    "assigned_fixed_personalities",
                    () -> AttachmentType.builder(AssignedFixedPersonalitiesData::new)
                            .serialize(new AssignedFixedPersonalitiesData.Serializer())
                            .build()
            );

    public static final Supplier<AttachmentType<FloatingArrowData>> FLOATING_ARROW =
            ATTACHMENT_TYPES.register(
                    "floating_arrow",
                    () -> AttachmentType.builder(FloatingArrowData::new)
                            .build()
            );

    public static final Supplier<AttachmentType<TitleProgressData>> TITLE_PROGRESS = ATTACHMENT_TYPES.register(
            "title_progress",
            () -> AttachmentType.builder(TitleProgressData::new)
                    .serialize(new TitleProgressData.Serializer())
                    .sync(TitleProgressData.STREAM_CODEC)
                    .build()
    );

    public static final Supplier<AttachmentType<PlayerLoreProgress>> PLAYER_LORE =
            ATTACHMENT_TYPES.register("player_lore", () -> AttachmentType.builder(() -> PlayerLoreProgress.EMPTY)
                    .serialize(PlayerLoreProgress.CODEC)
                    .copyOnDeath()
                    .sync(PlayerLoreProgress.STREAM_CODEC)
                    .build());

    public static final Supplier<AttachmentType<UnlockedChimeraParts>> UNLOCKED_CHIMERA_PARTS =
            ATTACHMENT_TYPES.register("unlocked_chimera_parts", () -> AttachmentType.builder(() -> UnlockedChimeraParts.EMPTY)
                    .serialize(UnlockedChimeraParts.CODEC)
                    .copyOnDeath()
                    .sync(UnlockedChimeraParts.STREAM_CODEC)
                    .build());

    public static final Supplier<AttachmentType<GodsReputationData>> GODS_REPUTATION =
            ATTACHMENT_TYPES.register("gods_reputation", () -> AttachmentType.builder(GodsReputationData::new)
                    .serialize(GodsReputationData.CODEC)
                    .copyOnDeath()
                    .sync(GodsReputationData.STREAM_CODEC)
                    .build());

    public static final Supplier<AttachmentType<MercenaryRelationData>> MERCENARY_RELATION =
            ATTACHMENT_TYPES.register("mercenary_relation", () -> AttachmentType.builder(MercenaryRelationData::new)
                    .serialize(new MercenaryRelationData.Serializer())
                    .sync(MercenaryRelationData.STREAM_CODEC)
                    .build());

    public static final Supplier<AttachmentType<PlayerExclusiveProgress>> EXCLUSIVE_PROGRESS =
            ATTACHMENT_TYPES.register("exclusive_progress", () -> AttachmentType.builder(PlayerExclusiveProgress::new)
                    .serialize(PlayerExclusiveProgress.CODEC)
                    .copyOnDeath()
                    .sync(PlayerExclusiveProgress.STREAM_CODEC)
                    .build());

    public static void register(IEventBus eventBus) {
        ATTACHMENT_TYPES.register(eventBus);
    }
}
