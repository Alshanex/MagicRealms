package net.alshanex.magic_realms.util.rpgdialogues.actions;

import com.mojang.serialization.MapCodec;
import net.alshanex.magic_realms.entity.humans.AbstractMercenaryEntity;
import net.alshanex.magic_realms.network.OpenMercenaryGiftPacket;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.pixeldreamstudios.rpgdialogue.dialogue.DialogueAction;
import net.pixeldreamstudios.rpgdialogue.dialogue.DialogueContext;

/**
 * RPGDialogue action that opens the mercenary gift selection screen for the speaking mercenary.
 */
public record MercenaryOpenGiftAction() implements DialogueAction {
    public static final MapCodec<MercenaryOpenGiftAction> CODEC = MapCodec.unit(MercenaryOpenGiftAction::new);

    @Override
    public MapCodec<? extends DialogueAction> codec() {
        return CODEC;
    }

    @Override
    public void run(DialogueContext context) {
        if (context.speaker() instanceof AbstractMercenaryEntity merc && context.player() instanceof ServerPlayer player) {
            PacketDistributor.sendToPlayer(player, new OpenMercenaryGiftPacket(merc.getUUID(), merc.getId(), merc.getDisplayName().getString()));
        }
    }
}
