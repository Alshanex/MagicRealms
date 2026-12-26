package net.alshanex.magic_realms.util.rpgdialogues.values;

import com.mojang.serialization.MapCodec;
import net.minecraft.network.chat.Component;
import net.pixeldreamstudios.rpgdialogue.dialogue.DialogueContext;
import net.pixeldreamstudios.rpgdialogue.dialogue.DialogueValue;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Dynamic RPG Dialogue value that resolves to the pending contract rejection message for the player.
 */
public record ContractRejectionValue() implements DialogueValue {
    public static final ContractRejectionValue INSTANCE = new ContractRejectionValue();
    public static final MapCodec<ContractRejectionValue> CODEC = MapCodec.unit(INSTANCE);

    private static final Map<UUID, Component> PENDING_MESSAGES = new ConcurrentHashMap<>();

    public static void setPendingMessage(UUID playerUuid, Component message) {
        if (playerUuid != null && message != null) {
            PENDING_MESSAGES.put(playerUuid, message);
        }
    }

    @Override
    public MapCodec<? extends DialogueValue> codec() {
        return CODEC;
    }

    @Override
    public Component resolve(DialogueContext dialogueContext) {
        if (dialogueContext.player() != null) {
            Component msg = PENDING_MESSAGES.remove(dialogueContext.player().getUUID());
            if (msg != null) {
                return msg;
            }
        }
        return Component.translatable("message.magic_realms.reputation.mercenary_refuse_contract");
    }
}
