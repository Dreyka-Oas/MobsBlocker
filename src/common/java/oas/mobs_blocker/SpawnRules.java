package oas.mobs_blocker;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/**
 * The rules, frozen. A change builds a new object, so chunk generation threads read it without any lock while the server
 * thread edits the settings.
 */
public final class SpawnRules {
    public static final String GLOBAL_KEY = "global_settings";
    public static final String PRESET_PREFIX = "preset:";
    public static final List<String> ALL_RULES = List.of(
        "all", "spawner", "!spawner", "egg", "!egg", "command", "!command", "natural", "!natural"
    );
    /** Typed in a command for an exception: stored as an empty list, as the older versions read it. */
    public static final String NO_RULE = "none";
    public static final List<String> PRESETS = List.of("monsters", "creatures", "ambient", "water", "misc");
    public static final SpawnRules NONE = new SpawnRules(Map.of());

    private final Map<String, Integer> masks = new ConcurrentHashMap<>();
    /** The answer for each entity type already met: spawning asks thousands of times for the same few types. */
    private final Map<EntityType<?>, Integer> answers = new ConcurrentHashMap<>();

    public SpawnRules(Map<String, Set<String>> rules) {
        rules.forEach((key, names) -> masks.put(key, mask(names)));
    }

    /** True when a mob of this type may not arrive this way. */
    public boolean blocks(EntityType<?> type, SpawnKind kind) {
        return !masks.isEmpty() && (answer(type) & kind.bit()) != 0;
    }

    /** True when this type may not exist at all. */
    public boolean blocksAll(EntityType<?> type) {
        return !masks.isEmpty() && answer(type) == SpawnKind.ALL;
    }

    private int answer(EntityType<?> type) {
        return answers.computeIfAbsent(type, this::resolve);
    }

    /** The rule of the entity itself wins over the one of its group, which wins over the global one. */
    private int resolve(EntityType<?> type) {
        Integer own = masks.get(BuiltInRegistries.ENTITY_TYPE.getKey(type).toString());
        if (own != null) {
            return own;
        }
        Integer group = masks.get(PRESET_PREFIX + presetOf(type.getCategory()));
        return group != null ? group : masks.getOrDefault(GLOBAL_KEY, 0);
    }

    private static String presetOf(MobCategory category) {
        return switch (category.getName()) {
            case "monster" -> "monsters";
            case "creature" -> "creatures";
            case "ambient" -> "ambient";
            case "water_creature", "underground_water_creature" -> "water";
            case "misc" -> "misc";
            default -> "";
        };
    }

    /** "all" blocks every kind, "!x" every kind but x, anything else adds up. */
    public static int mask(Collection<String> rules) {
        if (rules.contains("all")) {
            return SpawnKind.ALL;
        }
        int mask = 0;
        for (String rule : rules) {
            for (SpawnKind kind : SpawnKind.values()) {
                if (rule.equals("!" + kind.rule())) {
                    return SpawnKind.ALL & ~kind.bit();
                }
                if (rule.equals(kind.rule())) {
                    mask |= kind.bit();
                }
            }
        }
        return mask;
    }

    /** The shortest way to write a mask. */
    public static Set<String> names(int mask) {
        if (mask == SpawnKind.ALL) {
            return Set.of("all");
        }
        Set<String> names = new LinkedHashSet<>();
        for (SpawnKind kind : SpawnKind.values()) {
            if ((mask & kind.bit()) != 0) {
                names.add(kind.rule());
            }
        }
        return names;
    }

    /** What a list of rules becomes once more rules are typed: "all" and "!x" stand alone, the others add up. */
    public static Set<String> merge(Set<String> current, Collection<String> typed) {
        if (typed.contains(NO_RULE)) {
            return Set.of();
        }
        Set<String> rules = new LinkedHashSet<>(current);
        if (typed.size() > 1 && typed.stream().anyMatch(rule -> rule.startsWith("!"))) {
            rules.clear();
        }
        for (String rule : typed) {
            if (!ALL_RULES.contains(rule)) {
                continue;
            }
            if (rule.equals("all") || rule.startsWith("!")) {
                return new LinkedHashSet<>(List.of(rule));
            }
            rules.removeIf(known -> known.equals("all") || known.startsWith("!"));
            rules.add(rule);
        }
        return rules;
    }
}
