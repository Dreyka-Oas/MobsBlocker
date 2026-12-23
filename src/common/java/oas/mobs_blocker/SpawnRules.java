package oas.mobs_blocker;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import oas.mobs_blocker.config.BlockerOptions;

/**
 * The answers to the rules in use. A change of the rules builds a new object, so chunk generation threads read it without
 * any lock while the server thread edits the settings.
 */
public final class SpawnRules {
    private static volatile SpawnRules current = new SpawnRules(Map.of());

    private final Map<String, Set<SpawnKind>> rules;
    /** The answer for each entity type already met: spawning asks thousands of times for the same few types. */
    private final Map<EntityType<?>, Set<SpawnKind>> answers = new ConcurrentHashMap<>();

    SpawnRules(Map<String, Set<SpawnKind>> rules) {
        this.rules = rules;
    }

    public static SpawnRules current() {
        Map<String, Set<SpawnKind>> latest = BlockerOptions.RULES.get();
        SpawnRules known = current;
        if (known.rules != latest) {
            known = new SpawnRules(latest);
            current = known;
        }
        return known;
    }

    /** True when a mob of this type may not arrive this way. */
    public boolean blocks(EntityType<?> type, SpawnKind kind) {
        return !rules.isEmpty() && answer(type).contains(kind);
    }

    /** True when this type may not exist at all. */
    public boolean blocksAll(EntityType<?> type) {
        return !rules.isEmpty() && answer(type).size() == SpawnKind.values().length;
    }

    public boolean names(EntityType<?> type) {
        return rules.containsKey(idOf(type));
    }

    private Set<SpawnKind> answer(EntityType<?> type) {
        return answers.computeIfAbsent(type, this::resolve);
    }

    /** The rule of the entity itself wins over the one of its group, which wins over the global one. */
    private Set<SpawnKind> resolve(EntityType<?> type) {
        Set<SpawnKind> own = rules.get(idOf(type));
        if (own != null) {
            return own;
        }
        Set<SpawnKind> group = rules.get(groupOf(type));
        return group != null ? group : rules.getOrDefault(BlockerOptions.GLOBAL, Set.of());
    }

    public static String idOf(EntityType<?> type) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
    }

    /** The key of the rule a type follows when it has none of its own. */
    public static String groupOf(EntityType<?> type) {
        MobCategory category = type.getCategory();
        return switch (category.getName()) {
            case "monster" -> BlockerOptions.GROUP_PREFIX + "monsters";
            case "creature" -> BlockerOptions.GROUP_PREFIX + "creatures";
            case "ambient" -> BlockerOptions.GROUP_PREFIX + "ambient";
            case "water_creature", "underground_water_creature" -> BlockerOptions.GROUP_PREFIX + "water";
            case "misc" -> BlockerOptions.GROUP_PREFIX + "misc";
            default -> BlockerOptions.GLOBAL;
        };
    }
}
