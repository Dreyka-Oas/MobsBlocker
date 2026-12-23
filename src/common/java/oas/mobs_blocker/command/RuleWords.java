package oas.mobs_blocker.command;

import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import oas.mobs_blocker.SpawnKind;
import oas.mobs_blocker.config.BlockerOptions;

/** The rules as they are typed and shown in chat. */
final class RuleWords {
    static final String EVERYTHING = "all";
    static final List<String> ALL = List.of(
        EVERYTHING, "spawner", "!spawner", "egg", "!egg", "command", "!command", "natural", "!natural"
    );
    /** An exception: nothing is blocked, whatever the group or the global rule says. */
    static final String NONE = "none";

    private RuleWords() {
    }

    /**
     * What a rule becomes once more words are typed: "none", "all" and "!x" replace it, the others add up. Words that are no
     * rule are skipped, empty when none is one.
     */
    static Optional<Set<SpawnKind>> merge(Set<SpawnKind> current, Collection<String> typed) {
        List<String> words = typed.stream().filter(word -> word.equals(NONE) || ALL.contains(word)).toList();
        if (words.isEmpty()) {
            return Optional.empty();
        }
        if (words.contains(NONE)) {
            return Optional.of(Set.of());
        }
        boolean replaces = words.stream().anyMatch(RuleWords::standsAlone) || current.size() == SpawnKind.values().length;
        Set<SpawnKind> merged = EnumSet.noneOf(SpawnKind.class);
        merged.addAll(BlockerOptions.RULES.flags(words).orElseThrow());
        if (!replaces) {
            merged.addAll(current);
        }
        return Optional.of(Collections.unmodifiableSet(merged));
    }

    static boolean standsAlone(String word) {
        return word.equals(EVERYTHING) || word.equals(NONE) || word.startsWith("!");
    }

    static String display(Set<SpawnKind> kinds) {
        if (kinds.isEmpty()) {
            return "[" + NONE + "]";
        }
        if (kinds.size() == SpawnKind.values().length) {
            return "[" + EVERYTHING + "]";
        }
        return Arrays.stream(SpawnKind.values()).filter(kinds::contains).map(SpawnKind::rule).collect(Collectors.joining(", ", "[", "]"));
    }
}
