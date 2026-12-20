package net.alshanex.magic_realms.util.rpgdialogues.conditions;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.alshanex.magic_realms.util.reputation.GodsReputationManager;
import net.pixeldreamstudios.rpgdialogue.dialogue.DialogueCondition;
import net.pixeldreamstudios.rpgdialogue.dialogue.DialogueContext;

import java.util.Optional;

/**
 * RPGDialogue condition that checks whether the player's Gods Reputation falls within {@code [min, max]}.
 */
public record GodsReputationCondition(Optional<Integer> min, Optional<Integer> max) implements DialogueCondition {
    public static final MapCodec<GodsReputationCondition> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    Codec.INT.optionalFieldOf("min").forGetter(GodsReputationCondition::min),
                    Codec.INT.optionalFieldOf("max").forGetter(GodsReputationCondition::max)
            ).apply(instance, GodsReputationCondition::new));

    @Override
    public MapCodec<? extends DialogueCondition> codec() {
        return CODEC;
    }

    @Override
    public boolean test(DialogueContext context) {
        int rep = GodsReputationManager.getReputation(context.player());
        if (min.isPresent() && rep < min.get()) return false;
        if (max.isPresent() && rep > max.get()) return false;
        return true;
    }
}
