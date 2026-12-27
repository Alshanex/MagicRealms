package net.alshanex.magic_realms.events;

import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.data.PersonalityData;
import net.alshanex.magic_realms.entity.humans.AbstractMercenaryEntity;
import net.alshanex.magic_realms.registry.MRDataAttachments;
import net.alshanex.magic_realms.util.humans.mercenaries.personality_management.MercenaryRelationManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.NameTagItem;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Updates per-mercenary relations when players harm a mercenary or fight alongside contracted mercenaries.
 */
@EventBusSubscriber(modid = MagicRealms.MODID, bus = EventBusSubscriber.Bus.GAME)
public class MercenaryRelationEvents {

    @SubscribeEvent
    public static void onMercenaryNameTag(PlayerInteractEvent.EntityInteract event) {
        if (event.getTarget() instanceof AbstractMercenaryEntity
                && event.getItemStack().getItem() instanceof NameTagItem) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
        }
    }

    @SubscribeEvent
    public static void onMercenaryHurtByPlayer(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof AbstractMercenaryEntity merc)) return;
        if (!merc.isContractable()) return;
        if (merc.level().isClientSide()) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        if (event.getNewDamage() <= 0.0f) return;

        PersonalityData p = merc.getData(MRDataAttachments.PERSONALITY);
        String archetype = p != null ? p.getArchetypeId() : null;
        int penalty = ("hotheaded".equals(archetype) || "arrogant".equals(archetype)) ? -8
                : ("loyal".equals(archetype) ? -2 : -5);

        MercenaryRelationManager.shiftRelation(merc, player, penalty, true);
    }

    @SubscribeEvent
    public static void onMercenaryAssistKill(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide() || !(victim instanceof Monster)) return;
        if (victim.getMaxHealth() < 30.0f) return;

        if (event.getSource().getEntity() instanceof AbstractMercenaryEntity merc
                && merc.getSummoner() instanceof ServerPlayer contractor) {
            if (contractor.distanceToSqr(merc) <= 400.0) {
                MercenaryRelationManager.shiftRelation(merc, contractor, 1, false);
            }
        }
    }
}
