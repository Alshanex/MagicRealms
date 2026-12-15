package net.alshanex.magic_realms.util;

import io.redspace.ironsspellbooks.api.util.Utils;
import net.alshanex.magic_realms.data.ChimeraBlueprint;
import net.alshanex.magic_realms.entity.chimera.ChimeraEntity;
import net.alshanex.magic_realms.item.MarcusSpellbookItem;
import net.alshanex.magic_realms.registry.ChimeraPartRegistry;
import net.alshanex.magic_realms.registry.MRDataComponentRegistry;
import net.alshanex.magic_realms.screens.ChimeraAssemblyScreen;
import net.alshanex.magic_realms.screens.ContractedMercenariesScreen;
import net.alshanex.magic_realms.screens.LoreArtifactScreen;
import net.alshanex.magic_realms.screens.LostPagesBookScreen;
import net.alshanex.magic_realms.util.chimera.ChimeraAssembly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class MRClientUtils {

    public static void handleSyncPacket(int entityId, CompoundTag assemblyData) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            Entity entity = mc.level.getEntity(entityId);
            if (entity instanceof ChimeraEntity chimera) {
                ChimeraAssembly assembly = ChimeraAssembly.fromNbt(assemblyData);
                chimera.setAssembly(assembly);
            }
        }
    }

    public static void handlePrtRegistrySyncPacket(CompoundTag registryData){
        ChimeraPartRegistry registry = ChimeraPartRegistry.getOrCreateClientInstance();
        registry.applyFromNetwork(registryData);
    }

    public static void openAssemblyScreen() {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null) return;

        ItemStack mainHand = player.getMainHandItem();
        ItemStack offHand = player.getOffhandItem();
        ItemStack spellbookSlot = Utils.getPlayerSpellbookStack(player);
        ItemStack catalystStack = null;
        int slotType = 0;

        if (mainHand.getItem() instanceof MarcusSpellbookItem) {
            catalystStack = mainHand;
            slotType = 0;
        } else if (offHand.getItem() instanceof MarcusSpellbookItem) {
            catalystStack = offHand;
            slotType = 1;
        } else if (spellbookSlot != null && spellbookSlot.getItem() instanceof MarcusSpellbookItem) {
            catalystStack = spellbookSlot;
            slotType = 2;
        }

        if (catalystStack != null) {
            ChimeraBlueprint existing = catalystStack.get(MRDataComponentRegistry.CHIMERA_BLUEPRINT.get());
            mc.setScreen(new ChimeraAssemblyScreen(catalystStack, slotType, existing));
        }
    }

    public static void openBookScreen(ItemStack bookStack) {
        Minecraft.getInstance().setScreen(new LostPagesBookScreen(bookStack));
    }

    public static void openLoreArtifactScreen(Component loreText, Component loreTitle) {
        Minecraft.getInstance().setScreen(new LoreArtifactScreen(loreText, loreTitle));
    }

    public static void playLoreSound(SoundEvent soundEvent) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(soundEvent, 1.0F, 1.5F));
    }

    public static void openContractedMercenariesScreen() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) return;
        mc.setScreen(new ContractedMercenariesScreen());
    }
}
