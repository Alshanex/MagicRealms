package net.alshanex.magic_realms.util.rpgdialogues.actions;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.alshanex.magic_realms.entity.humans.AbstractMercenaryEntity;
import net.alshanex.magic_realms.util.humans.mercenaries.personality_management.MercenaryRelationManager;
import net.minecraft.server.level.ServerPlayer;
import net.pixeldreamstudios.rpgdialogue.dialogue.DialogueAction;
import net.pixeldreamstudios.rpgdialogue.dialogue.DialogueContext;

/**
 * RPGDialogue action for personality-driven social interactions with mercenaries.
 */
public record MercenaryInteractAction(String interactionType) implements DialogueAction {
    public static final MapCodec<MercenaryInteractAction> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    Codec.STRING.fieldOf("interaction_type").forGetter(MercenaryInteractAction::interactionType)
            ).apply(instance, MercenaryInteractAction::new));

    @Override
    public MapCodec<? extends DialogueAction> codec() {
        return CODEC;
    }

    @Override
    public void run(DialogueContext context) {
        if (context.speaker() instanceof AbstractMercenaryEntity merc && context.player() instanceof ServerPlayer player) {
            MercenaryRelationManager.performDialogueInteraction(merc, player, interactionType);
        }
    }
}
