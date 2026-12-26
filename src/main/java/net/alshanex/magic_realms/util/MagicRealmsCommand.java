package net.alshanex.magic_realms.util;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.alshanex.magic_realms.data.GodsReputationData;
import net.alshanex.magic_realms.data.UnlockedChimeraParts;
import net.alshanex.magic_realms.entity.humans.RandomHumanEntity;
import net.alshanex.magic_realms.registry.ChimeraPartRegistry;
import net.alshanex.magic_realms.registry.MRDataAttachments;
import net.alshanex.magic_realms.registry.MRItems;
import net.alshanex.magic_realms.registry.MRRegistries;
import net.alshanex.magic_realms.story.BossStory;
import net.alshanex.magic_realms.story.ChapterUnlocker;
import net.alshanex.magic_realms.util.humans.profiles.MercenaryProfile;
import net.alshanex.magic_realms.util.humans.profiles.MercenaryProfileCatalogHolder;
import net.alshanex.magic_realms.util.reputation.GodsReputationManager;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * Unified {@code /magicrealms} command tree:
 * <ul>
 *     <li>{@code /magicrealms reputation get [player]}</li>
 *     <li>{@code /magicrealms reputation set <player> <value>}</li>
 *     <li>{@code /magicrealms reputation add <player> <delta>}</li>
 *     <li>{@code /magicrealms lostpages unlock <story> <chapter> [force]}</li>
 *     <li>{@code /magicrealms lostpages unlockall <story> [force]}</li>
 *     <li>{@code /magicrealms lostpages givebook}</li>
 *     <li>{@code /magicrealms tupilaq unlockall [player]}</li>
 * </ul>
 */
public class MagicRealmsCommand {

    private static final SuggestionProvider<CommandSourceStack> PROFILE_ID_SUGGESTIONS =
            (ctx, builder) -> suggestProfileIds(builder);

    private static final SuggestionProvider<CommandSourceStack> STORY_SUGGESTIONS = (context, builder) ->
            SharedSuggestionProvider.suggestResource(
                    MRRegistries.BOSS_STORIES.entrySet().stream()
                            .map(entry -> entry.getKey().location()),
                    builder
            );

    private static final SuggestionProvider<CommandSourceStack> CHAPTER_SUGGESTIONS = (context, builder) -> {
        try {
            BossStory story = MRRegistries.BOSS_STORIES.get(ResourceLocationArgument.getId(context, "story"));
            if (story != null) {
                for (int i = 0; i < story.totalChapters(); i++) {
                    builder.suggest(i);
                }
            }
        } catch (Exception ignored) {
        }
        return builder.buildFuture();
    };

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("magicrealms")
                .then(Commands.literal("reputation")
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
                                                })))))
                .then(Commands.literal("lostpages")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.literal("unlock")
                                .then(Commands.argument("story", ResourceLocationArgument.id())
                                        .suggests(STORY_SUGGESTIONS)
                                        .then(Commands.argument("chapter", IntegerArgumentType.integer(0))
                                                .suggests(CHAPTER_SUGGESTIONS)
                                                .executes(context -> unlockPage(context.getSource(),
                                                        ResourceLocationArgument.getId(context, "story"),
                                                        IntegerArgumentType.getInteger(context, "chapter"),
                                                        false))
                                                .then(Commands.argument("force", BoolArgumentType.bool())
                                                        .executes(context -> unlockPage(context.getSource(),
                                                                ResourceLocationArgument.getId(context, "story"),
                                                                IntegerArgumentType.getInteger(context, "chapter"),
                                                                BoolArgumentType.getBool(context, "force")))))))
                        .then(Commands.literal("unlockall")
                                .then(Commands.argument("story", ResourceLocationArgument.id())
                                        .suggests(STORY_SUGGESTIONS)
                                        .executes(context -> unlockAllPages(context.getSource(),
                                                ResourceLocationArgument.getId(context, "story"), false))
                                        .then(Commands.argument("force", BoolArgumentType.bool())
                                                .executes(context -> unlockAllPages(context.getSource(),
                                                        ResourceLocationArgument.getId(context, "story"),
                                                        BoolArgumentType.getBool(context, "force"))))))
                        .then(Commands.literal("givebook")
                                .executes(context -> giveBook(context.getSource()))))
                .then(Commands.literal("tupilaq")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.literal("unlockall")
                                .executes(ctx -> unlockAllTupilaqParts(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(ctx -> unlockAllTupilaqParts(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"))))))
                .then(Commands.literal("mercenary")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.literal("summon")
                                .then(Commands.argument("profile_id", StringArgumentType.string())
                                        .suggests(PROFILE_ID_SUGGESTIONS)
                                        .executes(MagicRealmsCommand::summonMercenaryAtSelf)
                                        .then(Commands.argument("position", Vec3Argument.vec3())
                                                .executes(MagicRealmsCommand::summonMercenaryAtPosition))))
                        .then(Commands.literal("list")
                                .executes(MagicRealmsCommand::listMercenaryProfiles)))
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

    private static int unlockAllTupilaqParts(CommandSourceStack source, ServerPlayer target) {
        ChimeraPartRegistry registry = ChimeraPartRegistry.getInstance();
        if (registry == null) {
            source.sendFailure(Component.literal("Tupilaq part registry is not loaded."));
            return 0;
        }
        Set<ResourceLocation> allParts = registry.getRegisteredEntities();
        if (allParts.isEmpty()) {
            source.sendFailure(Component.literal("No Tupilaq parts are registered."));
            return 0;
        }

        UnlockedChimeraParts current = target.getData(MRDataAttachments.UNLOCKED_CHIMERA_PARTS);
        int added = 0;
        for (ResourceLocation entityId : allParts) {
            if (!current.hasEntity(entityId)) {
                current = current.withEntity(entityId);
                added++;
            }
        }
        target.setData(MRDataAttachments.UNLOCKED_CHIMERA_PARTS, current);

        int finalAdded = added;
        int total = allParts.size();
        source.sendSuccess(() -> Component.literal("Unlocked " + finalAdded + " new Tupilaq part(s) for ")
                .append(target.getDisplayName())
                .append(" (" + total + " total available)."), true);
        return 1;
    }

    private static CompletableFuture<Suggestions> suggestProfileIds(SuggestionsBuilder builder) {
        for (MercenaryProfile p : MercenaryProfileCatalogHolder.server().all()) {
            builder.suggest("\"" + p.id() + "\"");
        }
        return builder.buildFuture();
    }

    private static int summonMercenaryAtSelf(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        return doSummonMercenary(context, source.getPosition());
    }

    private static int summonMercenaryAtPosition(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Vec3 pos = Vec3Argument.getVec3(context, "position");
        return doSummonMercenary(context, pos);
    }

    private static int doSummonMercenary(CommandContext<CommandSourceStack> context, Vec3 pos) {
        CommandSourceStack source = context.getSource();
        String profileId = StringArgumentType.getString(context, "profile_id");

        MercenaryProfile profile = MercenaryProfileCatalogHolder.server().byId(profileId);
        if (profile == null) {
            source.sendFailure(Component.literal("Unknown mercenary profile: " + profileId)
                    .withStyle(ChatFormatting.RED));
            return 0;
        }

        if (!(source.getLevel() instanceof ServerLevel level)) {
            source.sendFailure(Component.literal("Cannot summon outside a server level"));
            return 0;
        }

        try {
            RandomHumanEntity entity = new RandomHumanEntity(level, profileId);
            entity.setPos(pos.x, pos.y, pos.z);
            entity.finalizeSpawn(level, level.getCurrentDifficultyAt(entity.blockPosition()),
                    MobSpawnType.COMMAND, null);
            level.addFreshEntity(entity);

            source.sendSuccess(() -> Component.literal(
                            String.format("Summoned mercenary '%s' at %.1f, %.1f, %.1f",
                                    profileId, pos.x, pos.y, pos.z))
                    .withStyle(ChatFormatting.GREEN), true);
            return 1;
        } catch (Exception e) {
            source.sendFailure(Component.literal("Failed to summon mercenary: " + e.getMessage())
                    .withStyle(ChatFormatting.RED));
            return 0;
        }
    }

    private static int listMercenaryProfiles(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        var catalog = MercenaryProfileCatalogHolder.server();
        if (catalog.isEmpty()) {
            source.sendSuccess(() -> Component.literal("No mercenary profiles loaded.")
                    .withStyle(ChatFormatting.YELLOW), false);
            return 0;
        }
        source.sendSuccess(() -> Component.literal(
                        String.format("Loaded mercenary profiles (%d):", catalog.size()))
                .withStyle(ChatFormatting.AQUA), false);
        for (MercenaryProfile p : catalog.all()) {
            source.sendSuccess(() -> Component.literal("  - " + p.id() +
                            (p.isMiniBoss() ? " [miniboss]" : ""))
                    .withStyle(ChatFormatting.GRAY), false);
        }
        return catalog.size();
    }

    private static int unlockPage(CommandSourceStack source, ResourceLocation storyId, int chapter, boolean force) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("Command must be run by a player"));
            return 0;
        }

        BossStory story = resolveStory(source, storyId);
        if (story == null) return 0;

        if (!story.isValidChapter(chapter)) {
            source.sendFailure(Component.literal("Invalid chapter " + chapter + " for " + story.bossEntity()
                    + " (has " + story.totalChapters() + " chapters, 0-indexed)"));
            return 0;
        }

        ChapterUnlocker.Result result = grant(player, storyId, chapter, force);

        if (!result.isUnlocked()) {
            source.sendFailure(Component.literal("Could not unlock chapter " + chapter + ": " + reason(result)));
            return 0;
        }

        source.sendSuccess(() -> Component.literal("Unlocked chapter " + chapter
                + " of '" + story.bossEntity() + "' for " + player.getName().getString()), true);
        return 1;
    }

    private static int unlockAllPages(CommandSourceStack source, ResourceLocation storyId, boolean force) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("Command must be run by a player"));
            return 0;
        }

        BossStory story = resolveStory(source, storyId);
        if (story == null) return 0;

        int unlocked = 0;
        int skipped = 0;
        ChapterUnlocker.Result lastFailure = null;

        for (int i = 0; i < story.totalChapters(); i++) {
            ChapterUnlocker.Result result = grant(player, storyId, i, force);

            if (result.isUnlocked()) {
                unlocked++;
            } else {
                skipped++;
                if (result != ChapterUnlocker.Result.ALREADY_OWNED) lastFailure = result;
            }
        }

        if (unlocked == 0 && lastFailure != null) {
            source.sendFailure(Component.literal("Unlocked nothing for '" + story.bossEntity()
                    + "': " + reason(lastFailure)));
            return 0;
        }

        int finalUnlocked = unlocked;
        int finalSkipped = skipped;
        source.sendSuccess(() -> Component.literal("Unlocked " + finalUnlocked + " chapter(s) of '"
                + story.bossEntity() + "' for " + player.getName().getString()
                + (finalSkipped > 0 ? " (" + finalSkipped + " skipped)" : "")), true);
        return finalUnlocked;
    }

    private static int giveBook(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("Command must be run by a player"));
            return 0;
        }

        ItemStack bookStack = new ItemStack(MRItems.LOST_PAGES_BOOK.get());
        if (!player.getInventory().add(bookStack)) {
            player.drop(bookStack, false);
        }

        source.sendSuccess(() -> Component.literal("Gave Lost Pages Book to " + player.getName().getString()), true);
        return 1;
    }

    private static ChapterUnlocker.Result grant(ServerPlayer player, ResourceLocation storyId,
                                                int chapter, boolean force) {
        return force
                ? ChapterUnlocker.grantUnchecked(player, storyId, chapter, null, SoundEvents.BOOK_PAGE_TURN)
                : ChapterUnlocker.tryUnlock(player, storyId, chapter, null, SoundEvents.BOOK_PAGE_TURN);
    }

    @Nullable
    private static BossStory resolveStory(CommandSourceStack source, ResourceLocation storyId) {
        BossStory story = MRRegistries.BOSS_STORIES.get(storyId);
        if (story == null) {
            source.sendFailure(Component.literal("Unknown story: " + storyId));
        }
        return story;
    }

    private static String reason(ChapterUnlocker.Result result) {
        return switch (result) {
            case UNLOCKED -> "unlocked";
            case ALREADY_OWNED -> "already unlocked";
            case MISSING_PREREQUISITES -> "prerequisites not met (pass true to force)";
            case BOOK_SEALED -> "the book is sealed - world lore IV not found (pass true to force)";
            case INVALID_CHAPTER -> "invalid story or chapter index";
        };
    }
}
