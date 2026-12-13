package com.arco.stattrack;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import java.io.IOException;
import net.minecraft.server.permissions.Permissions;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.fabricmc.fabric.api.permission.v1.PermissionContextOwner;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.resources.Identifier;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;

import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

import com.arco.stattrack.util.setLore;
import com.arco.stattrack.util.statTrackLore;

public class ItemLore implements ModInitializer {
    public static final String MOD_ID = "itemLore";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static final String STATTRACK_LIMIT_OBJECTIVE = "stattrack_active";

    private static Objective getOrCreateStatTrackObjective(MinecraftServer server) {
        Scoreboard scoreboard = server.getScoreboard();
        Objective obj = scoreboard.getObjective(STATTRACK_LIMIT_OBJECTIVE);
        if (obj != null) return obj;

        // In your mappings this overload expects 6 args
        return scoreboard.addObjective(
                STATTRACK_LIMIT_OBJECTIVE,
                ObjectiveCriteria.DUMMY,
                Component.literal("StatTrack Active"),
                ObjectiveCriteria.RenderType.INTEGER,
                false,
                null
        );
    }

    private static int getActiveStatTrackCount(MinecraftServer server, net.minecraft.server.level.ServerPlayer player) {
        Objective obj = getOrCreateStatTrackObjective(server);

        // 1.21+ expects a ScoreHolder, not a String name
        return server.getScoreboard()
                .getOrCreatePlayerScore(player, obj)
                .get();
    }

    private static void setActiveStatTrackCount(MinecraftServer server, net.minecraft.server.level.ServerPlayer player, int value) {
        Objective obj = getOrCreateStatTrackObjective(server);
        int clamped = Math.max(0, value);

        server.getScoreboard()
                .getOrCreatePlayerScore(player, obj)
                .set(clamped);
    }

    private static CompletableFuture<Suggestions> suggestTrackedStats(CommandSourceStack source, SuggestionsBuilder builder) {
        var player = source.getPlayer();
        if (player == null) return builder.buildFuture();
        ItemStack held = player.getMainHandItem();
        return SharedSuggestionProvider.suggest(
                List.of(
                        "player_kills",
                        "mob_kills",
                        "blocks_mined",
                        "damage_absorbed",
                        "blocks_flown",
                        "arrows_fired",
                        "logs_stripped",
                        "treasure_catches",
                        "distance_traveled",
                        "jumps",
                        "damage_blocked",
                        "most_killed",
                        "most_killed_player"
                ).stream().filter(stat -> statTrackLore.supportsItem(stat, held)),
                builder
        );
    }

    @SuppressWarnings({"null"})
    @Override
    public void onInitialize() {

        StatTrackConfig.load();
        LOGGER.info(MOD_ID + " Initialized");

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(
                    Commands.literal("stattrack")
                            .executes(ItemLore::showHeldStat)
                            .then(Commands.literal("limit").executes(ItemLore::showLimit))
                            .then(Commands.literal("config")
                                    .requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                                    .then(Commands.literal("limit")
                                            .executes(context -> reportDefaultLimit(context.getSource()))
                                            .then(Commands.literal("unlimited")
                                                    .executes(context -> setDefaultLimit(context.getSource(), -1)))
                                            .then(Commands.argument("number", IntegerArgumentType.integer(0))
                                                    .executes(context -> setDefaultLimit(context.getSource(),
                                                            IntegerArgumentType.getInteger(context, "number"))))))
                            .then(Commands.literal("add")
                                    .requires(source -> ((PermissionContextOwner) (Object) source).checkPermission(Identifier.fromNamespaceAndPath("stattrack", "command.add"), PermissionLevel.OWNERS))
                                    .then(Commands.argument("stat", StringArgumentType.word())
                                            .suggests((context, builder) -> suggestTrackedStats(context.getSource(), builder))
                                            .executes(context -> handleStatTrackAdd(
                                                    context,
                                                    StringArgumentType.getString(context, "stat")
                                            ))))
                            .then(Commands.literal("remove")
                                    .requires(source -> ((PermissionContextOwner) (Object) source).checkPermission(Identifier.fromNamespaceAndPath("stattrack", "command.remove"), PermissionLevel.OWNERS))
                                    .executes(ItemLore::handleStatTrackRemove))
            );
        });
    }

    private static int showLimit(CommandContext<CommandSourceStack> context)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        var source = context.getSource();
        var player = source.getPlayerOrException();
        int active = getActiveStatTrackCount(source.getServer(), player);
        int limit = statTrackLore.getMaxTracksForPlayer(player);
        source.sendSuccess(() -> Component.literal(limit < 0
                ? active + " tracked items (unlimited)" : active + " / " + limit + " tracked items"), false);
        return 1;
    }

    private static int reportDefaultLimit(CommandSourceStack source) {
        int limit = StatTrackConfig.defaultLimit();
        source.sendSuccess(() -> Component.literal("Default StatTrack limit: "
                + (limit < 0 ? "unlimited" : Integer.toString(limit))), false);
        return 1;
    }

    private static int setDefaultLimit(CommandSourceStack source, int limit) {
        try {
            StatTrackConfig.save(limit);
        } catch (IOException e) {
            LOGGER.warn("Could not save the StatTrack limit", e);
            source.sendFailure(Component.literal("Could not save the StatTrack limit."));
            return 0;
        }
        return reportDefaultLimit(source);
    }

    private static int showHeldStat(CommandContext<CommandSourceStack> context)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        var source = context.getSource();
        ItemStack stack = source.getPlayerOrException().getMainHandItem();
        if (stack.isEmpty()) {
            source.sendFailure(Component.literal("Hold an item to view its StatTrack."));
            return 0;
        }
        if (statTrackLore.getSelectedTrackedStat(stack) == null) {
            source.sendFailure(Component.literal("This item has no StatTrack."));
            return 0;
        }
        source.sendSuccess(() -> stack.getHoverName().copy()
                .append(": ").append(statTrackLore.selectedStatSummary(stack)), false);
        return 1;
    }

    private static int handleStatTrackAdd(CommandContext<CommandSourceStack> context, String stat) {
        var player = context.getSource().getPlayer();
        if (player == null) {
            context.getSource().sendFailure(Component.literal("Only players can use this command."));
            return 0;
        }

        ItemStack stack = player.getMainHandItem();
        if (stack.isEmpty()) {
            context.getSource().sendFailure(Component.literal("You must be holding an item."));
            return 0;
        }

        if (stack.getCount() > 1) {
            context.getSource().sendFailure(Component.literal("You must be holding a single item."));
            return 0;
        }

        String displayStat = "distance_walked".equals(stat) ? "distance_traveled" : stat;
        if ("distance_traveled".equals(stat)) stat = "distance_walked";

        if (!statTrackLore.isSupportedTrackedStat(stat)) {
            context.getSource().sendFailure(Component.literal("Unknown stat: " + stat));
            return 0;
        }

        if (!statTrackLore.supportsItem(stat, stack)) {
            context.getSource().sendFailure(Component.literal("To track " + displayStat.replace('_', ' ') + ", hold " + statTrackLore.requiredItem(stat) + "."));
            return 0;
        }

        // NEW: If someone else already owns this StatTrack, block changes
        boolean itemHasOwner = statTrackLore.hasTrackedBy(stack);
        if (itemHasOwner && !statTrackLore.isTrackedBy(stack, player)) {
            context.getSource().sendFailure(Component.literal("This item is already StatTracked by another player."));
            return 0;
        }

        boolean alreadyActiveOnThisItem =
                statTrackLore.isTrackedBy(stack, player) && statTrackLore.hasActiveSelection(stack);

        if (!alreadyActiveOnThisItem) {
            int max = statTrackLore.getMaxTracksForPlayer(player);
            int cur = getActiveStatTrackCount(context.getSource().getServer(), player);

            if (max >= 0 && cur >= max) {
                context.getSource().sendFailure(Component.literal("You have reached your StatTrack limit (" + max + ")."));
                return 0;
            }
        }

        setLore.applyNewLore(player, stack);
        statTrackLore.setTrackedBy(stack, player);
        statTrackLore.setSelectedTrackedStat(stack, stat);
        statTrackLore.refreshLore(stack);

        if (!alreadyActiveOnThisItem) {
            MinecraftServer server = context.getSource().getServer();
            int cur = getActiveStatTrackCount(server, player);
            setActiveStatTrackCount(server, player, cur + 1);
        }

        context.getSource().sendSuccess(
                () -> Component.literal("StatTrack applied: " + displayStat).withStyle(ChatFormatting.GREEN),
                false
        );
        return 1;
    }

    private static int handleStatTrackRemove(CommandContext<CommandSourceStack> context) {
        var player = context.getSource().getPlayer();
        if (player == null) {
            context.getSource().sendFailure(Component.literal("Only players can use this command."));
            return 0;
        }

        ItemStack stack = player.getMainHandItem();
        if (stack.isEmpty()) {
            context.getSource().sendFailure(Component.literal("You must be holding an item."));
            return 0;
        }

        boolean wasActiveOnThisItem = statTrackLore.hasActiveSelection(stack);

        if (wasActiveOnThisItem && !statTrackLore.isTrackedBy(stack, player)) {
            context.getSource().sendFailure(Component.literal("You are not the tracked-by player for this item."));
            return 0;
        }

        statTrackLore.removeStatTrackAndAllLore(stack, true);

        if (wasActiveOnThisItem) {
            MinecraftServer server = context.getSource().getServer();
            int cur = getActiveStatTrackCount(server, player);
            setActiveStatTrackCount(server, player, cur - 1);
        }

        context.getSource().sendSuccess(
                () -> Component.literal("StatTrack removed from this item.").withStyle(ChatFormatting.GREEN),
                false
        );
        return 1;
    }
}
