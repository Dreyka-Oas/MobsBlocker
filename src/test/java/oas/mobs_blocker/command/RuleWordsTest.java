package oas.mobs_blocker.command;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import oas.mobs_blocker.SpawnKind;
import org.junit.jupiter.api.Test;

/** Typed words against the rules written in the README, on random lists. */
class RuleWordsTest {
    private static final List<String> POOL = List.of("all", "none", "natural", "spawner", "egg", "command",
        "!natural", "!spawner", "!egg", "!command", "", "All", "!all", "!none", "zombie", "!!egg");

    @Test
    void nothingKnownChangesNothing() {
        assertEquals(Optional.empty(), RuleWords.merge(Set.of(), List.of()));
        assertEquals(Optional.empty(), RuleWords.merge(Set.of(SpawnKind.EGG), List.of("", "Egg", "!all", "zombie")));
    }

    @Test
    void randomWordsFollowTheReadme() {
        long seed = System.nanoTime();
        System.out.println("RuleWordsTest seed " + seed);
        Random random = new Random(seed);
        for (int round = 0; round < 500; round++) {
            Set<SpawnKind> current = EnumSet.noneOf(SpawnKind.class);
            for (SpawnKind kind : SpawnKind.values()) {
                if (random.nextBoolean()) {
                    current.add(kind);
                }
            }
            List<String> typed = new ArrayList<>();
            for (int i = random.nextInt(random.nextInt(20) == 0 ? 500 : 5); i > 0; i--) {
                typed.add(POOL.get(random.nextInt(POOL.size())));
            }
            assertEquals(expected(current, typed), RuleWords.merge(current, typed), seed + " " + current + " " + typed);
        }
    }

    private static Optional<Set<SpawnKind>> expected(Set<SpawnKind> current, List<String> typed) {
        List<String> known = typed.stream().filter(word -> POOL.indexOf(word) >= 0 && POOL.indexOf(word) < 10).toList();
        if (known.isEmpty()) {
            return Optional.empty();
        }
        if (known.contains("none")) {
            return Optional.of(Set.of());
        }
        boolean replaces = current.size() == 4 || known.stream().anyMatch(word -> word.equals("all") || word.startsWith("!"));
        Set<SpawnKind> result = EnumSet.noneOf(SpawnKind.class);
        for (SpawnKind kind : SpawnKind.values()) {
            boolean everything = known.stream().anyMatch(word -> word.equals("all") || word.startsWith("!"));
            boolean asked = everything || known.contains(kind.rule());
            if (asked && !known.contains("!" + kind.rule())) {
                result.add(kind);
            }
        }
        if (!replaces) {
            result.addAll(current);
        }
        return Optional.of(result);
    }
}
