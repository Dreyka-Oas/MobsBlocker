package oas.mobs_blocker.command;

import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import oas.mobs_blocker.SpawnKind;
import oas.mobs_blocker.config.BlockerOptions;

/** The rules in use as the chat lists them, and the names it gives to their keys. */
final class RuleList {
    private RuleList() {
    }

    static int show(CommandSourceStack source) {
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

    static boolean isEntity(String key) {
        return !key.startsWith(BlockerOptions.GROUP_PREFIX) && !key.equals(BlockerOptions.GLOBAL);
    }

    static String shortName(String key) {
        return key.replace(BlockerOptions.GROUP_PREFIX, "");
    }

    static String displayName(CommandSourceStack source, String key) {
        if (key.equals(BlockerOptions.GLOBAL)) {
            return Messages.get(source, "name.global");
        }
        if (key.startsWith(BlockerOptions.GROUP_PREFIX)) {
            return Messages.get(source, "name.preset", shortName(key));
        }
        return "§f" + key;
    }
}
