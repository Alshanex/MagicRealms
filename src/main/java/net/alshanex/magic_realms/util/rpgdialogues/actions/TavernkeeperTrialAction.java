package net.alshanex.magic_realms.util.rpgdialogues.actions;

import com.mojang.serialization.MapCodec;
import net.alshanex.magic_realms.entity.tavernkeep.TavernKeeperEntity;
import net.alshanex.magic_realms.world.dimension.TavernTrialEvents;
import net.minecraft.server.level.ServerPlayer;
import net.pixeldreamstudios.rpgdialogue.dialogue.DialogueAction;
import net.pixeldreamstudios.rpgdialogue.dialogue.DialogueContext;

public record TavernkeeperTrialAction() implements DialogueAction {
    public static final MapCodec<TavernkeeperTrialAction> CODEC = MapCodec.unit(new TavernkeeperTrialAction());

    @Override
    public MapCodec<? extends DialogueAction> codec() {
        return CODEC;
    }

    @Override
    public void run(DialogueContext context) {
        if (context.speaker() instanceof TavernKeeperEntity && context.player() instanceof ServerPlayer serverPlayer) {
            TavernTrialEvents.startTrial(serverPlayer);
        }
    }
}
