package net.alshanex.magic_realms.util;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.alshanex.magic_realms.data.GodsReputationData;
import net.alshanex.magic_realms.util.reputation.GodsReputationManager;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public class ReputationCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("mr_reputation")
                .then(Commands.literal("get")
                        .executes(ctx -> showReputation(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player())
                                .requires(src -> src.hasPermission(2))
                                .executes(ctx -> showReputation(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
                .then(Commands.literal("set")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("value", IntegerArgumentType.integer(
                                        GodsReputationData.MIN_REPUTATION, GodsReputationData.MAX_REPUTATION))
                                        .executes(ctx -> {
                                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                            int val = IntegerArgumentType.getInteger(ctx, "value");
                                            GodsReputationManager.setReputation(target, val);
                                            ctx.getSource().sendSuccess(() -> Component.literal("Set ")
                                                    .append(target.getDisplayName())
                                                    .append("'s Gods Reputation to " + val), true);
                                            return 1;
                                        }))))
                .then(Commands.literal("add")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("delta", IntegerArgumentType.integer(-200, 200))
                                        .executes(ctx -> {
                                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                            int delta = IntegerArgumentType.getInteger(ctx, "delta");
                                            GodsReputationManager.shiftReputation(target, delta, null);
                                            int after = GodsReputationManager.getReputation(target);
                                            ctx.getSource().sendSuccess(() -> Component.literal("Shifted ")
                                                    .append(target.getDisplayName())
                                                    .append("'s Gods Reputation to " + after), true);
                                            return 1;
                                        }))))
        );
    }

    private static int showReputation(CommandSourceStack source, ServerPlayer target) {
        int rep = GodsReputationManager.getReputation(target);
        GodsReputationData.ReputationTier tier = GodsReputationManager.getTier(target);
        ChatFormatting color = switch (tier.getFaction()) {
            case PRESERVATIONISTS -> ChatFormatting.GOLD;
            case ERADICATORS -> ChatFormatting.DARK_RED;
            case NEUTRAL -> ChatFormatting.GRAY;
        };
        Component tierComp = Component.translatable(tier.getTranslationKey()).withStyle(color);
        source.sendSuccess(() -> Component.translatable("command.magic_realms.reputation.status",
                target.getDisplayName(), rep, tierComp), false);
        return 1;
    }
}
