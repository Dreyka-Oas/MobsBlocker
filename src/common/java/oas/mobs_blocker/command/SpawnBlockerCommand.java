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
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import oas.mobs_blocker.SpawnRules;
import oas.mobs_blocker.compat.CommandParts;
import oas.mobs_blocker.compat.Names;
import oas.mobs_blocker.config.Settings;
import oas.mobs_blocker.config.SettingsFile;
import oas.mobs_blocker.net.SettingsSync;

public final class SpawnBlockerCommand {
    private static final String MOB = "mob_id";
    private static final String CATEGORY = "category";
    private static final String RULES = "rules";

    private SpawnBlockerCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("spawnblocker")
            .requires(CommandParts.level(() -> SettingsFile.current().commandPermissionLevel()))
            .then(Commands.literal("add").then(mob(true).then(rules(context -> Names.entityId(context, MOB)))))
            .then(Commands.literal("preset").then(category().then(rules(SpawnBlockerCommand::presetKey))))
            .then(Commands.literal("global").then(rules(context -> SpawnRules.GLOBAL_KEY)))
            .then(Commands.literal("remove")
                .then(mob(false).executes(context -> remove(context, Names.entityId(context, MOB))))
                .then(Commands.literal("preset").then(category().executes(context -> remove(context, presetKey(context)))))
                .then(Commands.literal("global").executes(context -> remove(context, SpawnRules.GLOBAL_KEY))))
            .then(simple("list", SpawnBlockerCommand::list))
            .then(simple("config", SpawnBlockerCommand::openScreen))
            .then(simple("reload", source -> {
                SettingsFile.load();
                source.sendSuccess(() -> Messages.text(source, "reloaded"), true);
                return 1;
            }))
            .then(simple("reset", source -> {
                SettingsFile.clearRules();
                source.sendSuccess(() -> Messages.text(source, "reset"), true);
                return 1;
            })));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> simple(String name, Function<CommandSourceStack, Integer> action) {
        return Commands.literal(name).executes(context -> action.apply(context.getSource()));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, ?> mob(boolean anyEntity) {
        return Commands.argument(MOB, Names.entityIdArgument()).suggests(CommandParts.suggestions(builder -> anyEntity
            ? RuleSuggestions.names(BuiltInRegistries.ENTITY_TYPE.keySet().stream().map(Object::toString), builder)
            : RuleSuggestions.names(SettingsFile.current().rules().keySet().stream().filter(SpawnBlockerCommand::isEntity), builder)));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> category() {
        return Commands.argument(CATEGORY, CommandParts.word())
            .suggests(CommandParts.suggestions(builder -> RuleSuggestions.names(SpawnRules.PRESETS.stream(), builder)));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> rules(Function<CommandContext<CommandSourceStack>, String> key) {
        return Commands.argument(RULES, CommandParts.greedyString())
            .suggests(CommandParts.suggestions(RuleSuggestions::suggest))
            .executes(context -> update(context.getSource(), key.apply(context), StringArgumentType.getString(context, RULES)));
    }

    private static String presetKey(CommandContext<CommandSourceStack> context) {
        return SpawnRules.PRESET_PREFIX + StringArgumentType.getString(context, CATEGORY);
    }

    private static boolean isEntity(String key) {
        return !key.startsWith(SpawnRules.PRESET_PREFIX) && !key.equals(SpawnRules.GLOBAL_KEY);
    }

    private static int update(CommandSourceStack source, String key, String text) {
        List<String> typed = Arrays.asList(text.trim().toLowerCase(Locale.ROOT).split("\\s+"));
        if (key.startsWith(SpawnRules.PRESET_PREFIX) && !SpawnRules.PRESETS.contains(key.substring(SpawnRules.PRESET_PREFIX.length()))) {
            source.sendFailure(Messages.text(source, "unknown_group", String.join(", ", SpawnRules.PRESETS)));
            return 0;
        }
        if (typed.stream().noneMatch(rule -> rule.equals(SpawnRules.NO_RULE) || SpawnRules.ALL_RULES.contains(rule))) {
            source.sendFailure(Messages.text(source, "unknown_rule", String.join(", ", SpawnRules.ALL_RULES)));
            return 0;
        }
        Settings settings = SettingsFile.current();
        Set<String> rules = SpawnRules.merge(settings.rules().getOrDefault(key, Set.of()), typed);
        Map<String, Set<String>> all = new TreeMap<>(settings.rules());
        all.put(key, rules);
        SettingsFile.save(settings.withRules(all));
        source.sendSuccess(() -> Messages.text(source, "updated", displayName(source, key), display(rules)), false);
        return 1;
    }

    private static int remove(CommandContext<CommandSourceStack> context, String key) {
        CommandSourceStack source = context.getSource();
        Settings settings = SettingsFile.current();
        String name = key.replace(SpawnRules.PRESET_PREFIX, "");
        Map<String, Set<String>> all = new TreeMap<>(settings.rules());
        if (all.remove(key) == null) {
            source.sendFailure(Messages.text(source, "nothing_to_remove", name));
            return 0;
        }
        SettingsFile.save(settings.withRules(all));
        source.sendSuccess(() -> Messages.text(source, "removed", name), false);
        return 1;
    }

    private static int list(CommandSourceStack source) {
        Settings settings = SettingsFile.current();
        if (!settings.enabled()) {
            source.sendSuccess(() -> Messages.text(source, "list.disabled"), false);
        }
        Map<String, Set<String>> rules = settings.rules();
        if (rules.isEmpty()) {
            source.sendSuccess(() -> Messages.text(source, "list.empty"), false);
            return 1;
        }
        source.sendSuccess(() -> Messages.text(source, "list.title"), false);
        if (rules.containsKey(SpawnRules.GLOBAL_KEY)) {
            source.sendSuccess(() -> Messages.text(source, "list.global", display(rules.get(SpawnRules.GLOBAL_KEY))), false);
        }
        rules.forEach((key, names) -> {
            if (key.startsWith(SpawnRules.PRESET_PREFIX)) {
                String category = key.substring(SpawnRules.PRESET_PREFIX.length()).toUpperCase(Locale.ROOT);
                source.sendSuccess(() -> Messages.text(source, "list.preset", category, display(names)), false);
            }
        });
        rules.forEach((key, names) -> {
            if (isEntity(key)) {
                source.sendSuccess(() -> Component.literal("§7- §f" + key + " §b" + display(names)), false);
            }
        });
        return 1;
    }

    private static int openScreen(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Messages.text(source, "config.console", SettingsFile.path()));
            return 0;
        }
        if (!SettingsSync.open(player)) {
            source.sendFailure(Messages.text(source, "config.no_mod", "config/oas/" + SettingsFile.path().getFileName()));
            return 0;
        }
        return 1;
    }

    private static String display(Set<String> rules) {
        return rules.isEmpty() ? "[" + SpawnRules.NO_RULE + "]" : rules.toString();
    }

    private static String displayName(CommandSourceStack source, String key) {
        if (key.equals(SpawnRules.GLOBAL_KEY)) {
            return Messages.get(source, "name.global");
        }
        if (key.startsWith(SpawnRules.PRESET_PREFIX)) {
            return Messages.get(source, "name.preset", key.substring(SpawnRules.PRESET_PREFIX.length()));
        }
        return "§f" + key;
    }
}
