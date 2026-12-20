package net.alshanex.magic_realms.util.rpgdialogues.values;

import com.mojang.serialization.MapCodec;
import net.alshanex.magic_realms.entity.humans.AbstractMercenaryEntity;
import net.alshanex.magic_realms.util.humans.mercenaries.personality_management.MercenaryRelationManager;
import net.minecraft.network.chat.Component;
import net.pixeldreamstudios.rpgdialogue.dialogue.DialogueContext;
import net.pixeldreamstudios.rpgdialogue.dialogue.DialogueValue;

/**
 * Resolves the latest personality-driven interaction response for the mercenary dialogue screen.
 */
public record MercenaryInteractResponseValue() implements DialogueValue {
    public static final MapCodec<MercenaryInteractResponseValue> CODEC = MapCodec.unit(new MercenaryInteractResponseValue());

    @Override
    public MapCodec<? extends DialogueValue> codec() {
        return CODEC;
    }

    @Override
    public Component resolve(DialogueContext context) {
        if (context.speaker() instanceof AbstractMercenaryEntity merc) {
            return MercenaryRelationManager.consumeDialogueResponse(merc, context.player());
        }
        return Component.empty();
    }
}
