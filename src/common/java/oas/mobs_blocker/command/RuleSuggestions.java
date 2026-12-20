package oas.mobs_blocker.command;

import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import oas.mobs_blocker.SpawnRules;

final class RuleSuggestions {
    private RuleSuggestions() {
    }

    /** Names holding what is typed, anywhere: "zom" finds minecraft:zombie. */
    static CompletableFuture<Suggestions> names(Stream<String> names, SuggestionsBuilder builder) {
        String typed = builder.getRemaining().toLowerCase(Locale.ROOT);
        names.filter(name -> name.contains(typed)).forEach(builder::suggest);
        return builder.buildFuture();
    }

    /** A list of rules, word by word: "all", "none" and "!x" stand alone, so they are offered as first word only. */
    static CompletableFuture<Suggestions> suggest(SuggestionsBuilder builder) {
        String input = builder.getRemaining().toLowerCase(Locale.ROOT);
        int start = input.lastIndexOf(' ') + 1;
        String before = input.substring(0, start);
        String word = input.substring(start);
        List<String> typed = before.isBlank() ? List.of() : Arrays.asList(before.trim().split("\\s+"));
        if (typed.stream().anyMatch(RuleSuggestions::standsAlone)) {
            return builder.buildFuture();
        }
        for (String rule : SpawnRules.ALL_RULES) {
            offer(builder, before, word, typed, rule);
        }
        offer(builder, before, word, typed, SpawnRules.NO_RULE);
        return builder.buildFuture();
    }

    private static void offer(SuggestionsBuilder builder, String before, String word, List<String> typed, String rule) {
        if (rule.startsWith(word) && !typed.contains(rule) && (typed.isEmpty() || !standsAlone(rule))) {
            builder.suggest(before + rule);
        }
    }

    private static boolean standsAlone(String rule) {
        return rule.equals("all") || rule.equals(SpawnRules.NO_RULE) || rule.startsWith("!");
    }
}
