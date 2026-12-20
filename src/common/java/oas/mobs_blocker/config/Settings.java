package oas.mobs_blocker.config;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import oas.mobs_blocker.SpawnRules;

/** Every setting of config/oas/mobs_blocker.json, never changed once built. */
public record Settings(
    boolean enabled, boolean removeExistingMobs, int commandPermissionLevel, int fileCheckSeconds,
    Map<String, Set<String>> rules, SpawnRules spawnRules
) {
    public static final String ENABLED = "enabled";
    public static final String REMOVE_EXISTING = "remove_existing_mobs";
    public static final String PERMISSION = "command_permission_level";
    public static final String FILE_CHECK = "file_check_seconds";
    public static final String RULES = "rules";
    public static final Settings DEFAULT = new Settings(true, true, 4, 1, Map.of());

    public Settings(boolean enabled, boolean removeExistingMobs, int permission, int fileCheck, Map<String, Set<String>> rules) {
        this(enabled, removeExistingMobs, permission, fileCheck, Collections.unmodifiableMap(new TreeMap<>(rules)), new SpawnRules(rules));
    }

    /**
     * These settings with the values of a JSON object laid over them: the whole file, or the one value a screen changed.
     * Rules: null removes the entry, an empty list keeps it as an exception, let in whatever its group or the global rule
     * says. Throws when a value has the wrong type.
     */
    public Settings with(JsonObject json) {
        Map<String, Set<String>> merged = new TreeMap<>(rules);
        if (json.has(RULES)) {
            for (Map.Entry<String, JsonElement> entry : json.getAsJsonObject(RULES).entrySet()) {
                if (entry.getValue().isJsonNull()) {
                    merged.remove(entry.getKey());
                    continue;
                }
                Set<String> names = new LinkedHashSet<>();
                entry.getValue().getAsJsonArray().forEach(name -> names.add(name.getAsString()));
                names.retainAll(SpawnRules.ALL_RULES);
                merged.put(entry.getKey(), names);
            }
        }
        return new Settings(
            json.has(ENABLED) ? json.get(ENABLED).getAsBoolean() : enabled,
            json.has(REMOVE_EXISTING) ? json.get(REMOVE_EXISTING).getAsBoolean() : removeExistingMobs,
            json.has(PERMISSION) ? clamp(json.get(PERMISSION).getAsInt(), 0, 4) : commandPermissionLevel,
            json.has(FILE_CHECK) ? clamp(json.get(FILE_CHECK).getAsInt(), 0, 3600) : fileCheckSeconds,
            merged
        );
    }

    public Settings withRules(Map<String, Set<String>> replaced) {
        return new Settings(enabled, removeExistingMobs, commandPermissionLevel, fileCheckSeconds, replaced);
    }

    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        json.addProperty(ENABLED, enabled);
        json.addProperty(REMOVE_EXISTING, removeExistingMobs);
        json.addProperty(PERMISSION, commandPermissionLevel);
        json.addProperty(FILE_CHECK, fileCheckSeconds);
        JsonObject all = new JsonObject();
        rules.forEach((key, names) -> {
            JsonArray array = new JsonArray();
            names.forEach(array::add);
            all.add(key, array);
        });
        json.add(RULES, all);
        return json;
    }

    private static int clamp(int value, int lowest, int highest) {
        return Math.max(lowest, Math.min(highest, value));
    }
}
