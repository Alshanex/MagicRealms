package net.alshanex.magic_realms.setup;

import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.network.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@EventBusSubscriber(bus = EventBusSubscriber.Bus.MOD, modid = MagicRealms.MODID)
public class PayloadHandler {
    @SubscribeEvent
    public static void register(final RegisterPayloadHandlersEvent event) {
        final PayloadRegistrar payloadRegistrar = event.registrar(MagicRealms.MODID).versioned("1.1").optional();

        payloadRegistrar.playToServer(UpdateEntityNamePacket.TYPE, UpdateEntityNamePacket.STREAM_CODEC, UpdateEntityNamePacket::handle);
        payloadRegistrar.playToServer(SyncPresetNamePacket.TYPE, SyncPresetNamePacket.STREAM_CODEC, SyncPresetNamePacket::handle);
        payloadRegistrar.playToServer(SwitchTabPacket.TYPE, SwitchTabPacket.STREAM_CODEC, SwitchTabPacket::handle);
        payloadRegistrar.playToServer(SwitchAttributesMenuPacket.TYPE, SwitchAttributesMenuPacket.STREAM_CODEC, SwitchAttributesMenuPacket::handle);
        payloadRegistrar.playToServer(SaveSkinPartsPacket.TYPE, SaveSkinPartsPacket.STREAM_CODEC, SaveSkinPartsPacket::handle);
        payloadRegistrar.playToServer(TogglePatrolModePacket.TYPE, TogglePatrolModePacket.STREAM_CODEC, TogglePatrolModePacket::handle);
        payloadRegistrar.playToServer(FloatingArrowModePacket.TYPE, FloatingArrowModePacket.STREAM_CODEC, FloatingArrowModePacket::handle);
        payloadRegistrar.playToServer(SetDisplayedTitlePacket.TYPE, SetDisplayedTitlePacket.STREAM_CODEC, SetDisplayedTitlePacket::handle);
        payloadRegistrar.playToServer(ToggleMercenarySpellPacket.TYPE, ToggleMercenarySpellPacket.STREAM_CODEC, ToggleMercenarySpellPacket::handle);
        payloadRegistrar.playToServer(EnterMarcusSanctuaryPacket.TYPE, EnterMarcusSanctuaryPacket.STREAM_CODEC, EnterMarcusSanctuaryPacket::handle);
        payloadRegistrar.playToServer(ExitMarcusSanctuaryPacket.TYPE, ExitMarcusSanctuaryPacket.STREAM_CODEC, ExitMarcusSanctuaryPacket::handle);
        payloadRegistrar.playToServer(SaveBlueprintPayload.TYPE, SaveBlueprintPayload.STREAM_CODEC, SaveBlueprintPayload::handle);
        payloadRegistrar.playToServer(TeleportMercenaryPacket.TYPE, TeleportMercenaryPacket.STREAM_CODEC, TeleportMercenaryPacket::handle);
        payloadRegistrar.playToServer(GiveMercenaryGiftPacket.TYPE, GiveMercenaryGiftPacket.STREAM_CODEC, GiveMercenaryGiftPacket::handle);
        payloadRegistrar.playToServer(ClaimRaidSpoilPacket.TYPE, ClaimRaidSpoilPacket.STREAM_CODEC, ClaimRaidSpoilPacket::handle);

        payloadRegistrar.playToClient(SyncSkinCatalogPacket.TYPE, SyncSkinCatalogPacket.STREAM_CODEC, SyncSkinCatalogPacket::handle);
        payloadRegistrar.playToClient(SyncHobbyCatalogPacket.TYPE, SyncHobbyCatalogPacket.STREAM_CODEC, SyncHobbyCatalogPacket::handle);
        payloadRegistrar.playToClient(OpenSkinCustomizerPacket.TYPE, OpenSkinCustomizerPacket.STREAM_CODEC, OpenSkinCustomizerPacket::handle);
        payloadRegistrar.playToClient(SyncFixedPersonalityCatalogPacket.TYPE, SyncFixedPersonalityCatalogPacket.STREAM_CODEC, SyncFixedPersonalityCatalogPacket::handle);
        payloadRegistrar.playToClient(SyncArchetypeCatalogPacket.TYPE, SyncArchetypeCatalogPacket.STREAM_CODEC, SyncArchetypeCatalogPacket::handle);
        payloadRegistrar.playToClient(SyncArchetypeInteractionCatalogPacket.TYPE, SyncArchetypeInteractionCatalogPacket.STREAM_CODEC, SyncArchetypeInteractionCatalogPacket::handle);
        payloadRegistrar.playToClient(SyncMercenaryProfileCatalogPacket.TYPE, SyncMercenaryProfileCatalogPacket.STREAM_CODEC, SyncMercenaryProfileCatalogPacket::handle);
        payloadRegistrar.playToClient(SyncMercenaryDrinkPacket.TYPE, SyncMercenaryDrinkPacket.STREAM_CODEC, SyncMercenaryDrinkPacket::handle);
        payloadRegistrar.playToClient(SyncTitleCatalogPacket.TYPE, SyncTitleCatalogPacket.STREAM_CODEC, SyncTitleCatalogPacket::handle);
        payloadRegistrar.playToClient(SyncChimeraAssemblyPayload.TYPE, SyncChimeraAssemblyPayload.STREAM_CODEC, SyncChimeraAssemblyPayload::handle);
        payloadRegistrar.playToClient(SyncPartRegistryPayload.TYPE, SyncPartRegistryPayload.STREAM_CODEC, SyncPartRegistryPayload::handle);
        payloadRegistrar.playToClient(SyncContractedMercenariesPacket.TYPE, SyncContractedMercenariesPacket.STREAM_CODEC, SyncContractedMercenariesPacket::handle);
        payloadRegistrar.playToClient(OpenMercenaryGiftPacket.TYPE, OpenMercenaryGiftPacket.STREAM_CODEC, OpenMercenaryGiftPacket::handle);
        payloadRegistrar.playToClient(OpenRaidSpoilsPacket.TYPE, OpenRaidSpoilsPacket.STREAM_CODEC, OpenRaidSpoilsPacket::handle);
    }
}
