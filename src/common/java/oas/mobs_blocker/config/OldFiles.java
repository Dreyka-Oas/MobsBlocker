package oas.mobs_blocker.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import oas.mobs_blocker.MobsBlocker;
import oas.mobs_blocker.SpawnRules;

/**
 * The files of the versions before 1.3.0, copied once into the new one so that a server keeps its rules: spawnblocker.json
 * (a list of entity ids in 1.1.0, rules per entity in 1.2.0) and oas_work/mobs.oas (one entity id per line in 1.0.x).
 * They are only read, never changed.
 */
final class OldFiles {
    private OldFiles() {
    }

    static Map<String, Set<String>> read(Path configDir) {
        Map<String, Set<String>> rules = new TreeMap<>();
        Path json = configDir.resolve("spawnblocker.json");
        Path list = configDir.resolve("oas_work").resolve("mobs.oas");
        try {
            if (Files.exists(json)) {
                readJson(JsonParser.parseString(Files.readString(json)), rules);
            }
            if (Files.exists(list)) {
                Files.readAllLines(list).stream().map(String::trim).filter(id -> !id.isEmpty()).forEach(id -> rules.put(id, Set.of("all")));
            }
        } catch (IOException | RuntimeException e) {
            MobsBlocker.LOGGER.error("Cannot read the rules of an older version in {}", configDir, e);
        }
        if (!rules.isEmpty()) {
            MobsBlocker.LOGGER.info("{} rules taken from the files of an older version", rules.size());
        }
        return rules;
    }

    private static void readJson(JsonElement root, Map<String, Set<String>> rules) {
        if (root.isJsonArray()) {
            root.getAsJsonArray().forEach(id -> rules.put(id.getAsString(), Set.of("all")));
            return;
        }
        root.getAsJsonObject().entrySet().forEach(entry -> {
            Set<String> names = new LinkedHashSet<>();
            entry.getValue().getAsJsonArray().forEach(name -> names.add(name.getAsString()));
            names.retainAll(SpawnRules.ALL_RULES);
            rules.put(entry.getKey(), names);
        });
    }
}
