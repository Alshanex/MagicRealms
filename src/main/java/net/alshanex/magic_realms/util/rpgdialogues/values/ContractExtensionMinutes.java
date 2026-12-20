package net.alshanex.magic_realms.util.rpgdialogues.values;

import com.mojang.serialization.MapCodec;
import net.alshanex.magic_realms.Config;
import net.minecraft.network.chat.Component;
import net.pixeldreamstudios.rpgdialogue.dialogue.DialogueContext;
import net.pixeldreamstudios.rpgdialogue.dialogue.DialogueValue;

public record ContractExtensionMinutes() implements DialogueValue {
    public static final MapCodec<ContractExtensionMinutes> CODEC = MapCodec.unit(new ContractExtensionMinutes());

    @Override
    public MapCodec<? extends DialogueValue> codec() {
        return CODEC;
    }

    @Override
    public Component resolve(DialogueContext dialogueContext) {
        return Component.literal(String.valueOf(Config.minutesPerContract));
    }
}
