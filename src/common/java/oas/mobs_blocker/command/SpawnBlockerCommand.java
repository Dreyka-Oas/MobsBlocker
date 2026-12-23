package oas.mobs_blocker.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import oas.mobs_blocker.MobsBlocker;
import oas.mobs_blocker.SpawnKind;
import oas.mobs_blocker.compat.CommandParts;
import oas.mobs_blocker.compat.Names;
import oas.mobs_blocker.config.BlockerOptions;

public final class SpawnBlockerCommand {
    private static final String MOB = "mob_id";
    private static final String CATEGORY = "category";
    private static final String RULES = "rules";

    private SpawnBlockerCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("spawnblocker")
            .requires(CommandParts.level(() -> BlockerOptions.COMMAND_PERMISSION_LEVEL.get()))
            .then(Commands.literal("add").then(mob(true).then(rules(context -> Names.entityId(context, MOB)))))
            .then(Commands.literal("preset").then(category().then(rules(SpawnBlockerCommand::presetKey))))
            .then(Commands.literal("global").then(rules(context -> BlockerOptions.GLOBAL)))
            .then(Commands.literal("remove")
                .then(mob(false).executes(context -> remove(context, Names.entityId(context, MOB))))
                .then(Commands.literal("preset").then(category().executes(context -> remove(context, presetKey(context)))))
                .then(Commands.literal("global").executes(context -> remove(context, BlockerOptions.GLOBAL))))
            .then(simple("list", SpawnBlockerCommand::list))
            .then(simple("config", source -> {
                source.sendSuccess(() -> Messages.text(source, "config", "/oas " + MobsBlocker.MOD_ID), false);
                return 1;
            }))
            .then(simple("reload", source -> {
                source.sendSuccess(() -> Messages.text(source, "reloaded"), false);
                return 1;
            }))
            .then(simple("reset", source -> save(source, Map.of(), Messages.text(source, "reset")))));
        SummonReply.register(dispatcher);
    }

    private static LiteralArgumentBuilder<CommandSourceStack> simple(String name, Function<CommandSourceStack, Integer> action) {
        return Commands.literal(name).executes(context -> action.apply(context.getSource()));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, ?> mob(boolean anyEntity) {
        return Commands.argument(MOB, Names.entityIdArgument()).suggests(CommandParts.suggestions(builder -> anyEntity
            ? RuleSuggestions.names(BuiltInRegistries.ENTITY_TYPE.keySet().stream().map(Object::toString), builder)
            : RuleSuggestions.names(BlockerOptions.RULES.get().keySet().stream().filter(SpawnBlockerCommand::isEntity), builder)));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> category() {
        return Commands.argument(CATEGORY, CommandParts.word())
            .suggests(CommandParts.suggestions(builder -> RuleSuggestions.names(BlockerOptions.GROUPS.stream(), builder)));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> rules(Function<CommandContext<CommandSourceStack>, String> key) {
        return Commands.argument(RULES, CommandParts.greedyString())
            .suggests(CommandParts.suggestions(RuleSuggestions::suggest))
            .executes(context -> update(context.getSource(), key.apply(context), StringArgumentType.getString(context, RULES)));
    }

    private static String presetKey(CommandContext<CommandSourceStack> context) {
        return BlockerOptions.GROUP_PREFIX + StringArgumentType.getString(context, CATEGORY);
    }

    private static boolean isEntity(String key) {
        return !key.startsWith(BlockerOptions.GROUP_PREFIX) && !key.equals(BlockerOptions.GLOBAL);
    }

    private static int update(CommandSourceStack source, String key, String text) {
        if (key.startsWith(BlockerOptions.GROUP_PREFIX) && !BlockerOptions.GROUPS.contains(shortName(key))) {
            source.sendFailure(Messages.text(source, "unknown_group", String.join(", ", BlockerOptions.GROUPS)));
            return 0;
        }
        Map<String, Set<SpawnKind>> all = new TreeMap<>(BlockerOptions.RULES.get());
        List<String> typed = Arrays.asList(text.trim().toLowerCase(Locale.ROOT).split("\\s+"));
        Optional<Set<SpawnKind>> kinds = RuleWords.merge(all.getOrDefault(key, Set.of()), typed);
        if (kinds.isEmpty()) {
            source.sendFailure(Messages.text(source, "unknown_rule", String.join(", ", RuleWords.ALL)));
            return 0;
        }
        all.put(key, kinds.get());
        return save(source, all, Messages.text(source, "updated", displayName(source, key), RuleWords.display(kinds.get())));
    }

    private static int remove(CommandContext<CommandSourceStack> context, String key) {
        CommandSourceStack source = context.getSource();
        Map<String, Set<SpawnKind>> all = new TreeMap<>(BlockerOptions.RULES.get());
        if (all.remove(key) == null) {
            source.sendFailure(Messages.text(source, "nothing_to_remove", shortName(key)));
            return 0;
        }
        return save(source, all, Messages.text(source, "removed", shortName(key)));
    }

    private static int save(CommandSourceStack source, Map<String, Set<SpawnKind>> rules, Component done) {
        if (!BlockerOptions.OPTIONS.set(BlockerOptions.RULES, rules)) {
            source.sendFailure(Messages.text(source, "not_saved"));
            return 0;
        }
        source.sendSuccess(() -> done, false);
        return 1;
    }

    private static int list(CommandSourceStack source) {
        if (!BlockerOptions.ENABLED.get()) {
            source.sendSuccess(() -> Messages.text(source, "list.disabled"), false);
        }
        Map<String, Set<SpawnKind>> rules = BlockerOptions.RULES.get();
        if (rules.isEmpty()) {
            source.sendSuccess(() -> Messages.text(source, "list.empty"), false);
            return 1;
        }
        source.sendSuccess(() -> Messages.text(source, "list.title"), false);
        if (rules.containsKey(BlockerOptions.GLOBAL)) {
            source.sendSuccess(() -> Messages.text(source, "list.global", RuleWords.display(rules.get(BlockerOptions.GLOBAL))), false);
        }
        rules.forEach((key, kinds) -> {
            if (key.startsWith(BlockerOptions.GROUP_PREFIX)) {
                String group = shortName(key).toUpperCase(Locale.ROOT);
                source.sendSuccess(() -> Messages.text(source, "list.preset", group, RuleWords.display(kinds)), false);
            }
        });
        rules.forEach((key, kinds) -> {
            if (isEntity(key)) {
                source.sendSuccess(() -> Component.literal("§7- §f" + key + " §b" + RuleWords.display(kinds)), false);
            }
        });
        return 1;
    }

    private static String shortName(String key) {
        return key.replace(BlockerOptions.GROUP_PREFIX, "");
    }

    private static String displayName(CommandSourceStack source, String key) {
        if (key.equals(BlockerOptions.GLOBAL)) {
            return Messages.get(source, "name.global");
        }
        if (key.startsWith(BlockerOptions.GROUP_PREFIX)) {
            return Messages.get(source, "name.preset", shortName(key));
        }
        return "§f" + key;
    }
}
