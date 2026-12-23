package oas.mobs_blocker.config;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import oas.mobs_blocker.MobsBlocker;

/**
 * Takes over the files of the older versions the first time this one starts, so that a server keeps its rules:
 * oas/mobs_blocker.json (the first 1.3.0), else spawnblocker.json (a list of entity ids in 1.1.0, rules per entity in 1.2.0)
 * and oas_work/mobs.oas (one entity id per line in 1.0.x). They are only read: OasCore moves the first one to its backups.
 */
final class OldSettings {
    private static final String RULES = "rules";
    private static final String EVERYTHING = "all";
    private static final Map<String, String> SAME_VALUE = Map.of(
        "enabled", "enabled",
        "remove_existing_mobs", "removeExistingMobs",
        "command_permission_level", "commandPermissionLevel");
    private static final List<String> KNOWN = List.of(EVERYTHING, "natural", "!natural", "spawner", "!spawner", "egg", "!egg", "command", "!command");

    private OldSettings() {
    }

    static void takeOver(Path configDir) {
        Path oas = configDir.resolve("oas");
        Path target = oas.resolve(MobsBlocker.MOD_ID).resolve(MobsBlocker.MOD_ID + ".json");
        if (Files.exists(target)) {
            return;
        }
        try {
            JsonObject settings = read(configDir, oas.resolve(MobsBlocker.MOD_ID + ".json"));
            if (settings.size() == 0) {
                return;
            }
            JsonObject root = new JsonObject();
            root.add(BlockerOptions.CATEGORY, settings);
            Files.createDirectories(target.getParent());
            Files.writeString(target, new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(root) + "\n");
            MobsBlocker.LOGGER.info("Settings of an older version taken over into {}", target);
        } catch (IOException | RuntimeException e) {
            MobsBlocker.LOGGER.error("The settings of an older version in {} cannot be read, they are not used", configDir, e);
        }
    }

    private static JsonObject read(Path configDir, Path last) throws IOException {
        JsonObject settings = new JsonObject();
        if (Files.exists(last)) {
            JsonObject old = JsonParser.parseString(Files.readString(last)).getAsJsonObject();
            SAME_VALUE.forEach((before, now) -> {
                if (old.has(before)) {
                    settings.add(now, old.get(before));
                }
            });
            if (old.has(RULES)) {
                settings.add(RULES, rules(old.get(RULES)));
            }
            return settings;
        }
        JsonObject rules = new JsonObject();
        Path json = configDir.resolve("spawnblocker.json");
        if (Files.exists(json)) {
            rules = rules(JsonParser.parseString(Files.readString(json)));
        }
        Path list = configDir.resolve("oas_work").resolve("mobs.oas");
        if (Files.exists(list)) {
            for (String line : Files.readAllLines(list)) {
                if (!line.isBlank()) {
                    rules.add(line.trim(), everything());
                }
            }
        }
        if (rules.size() > 0) {
            settings.add(RULES, rules);
        }
        return settings;
    }

    private static JsonObject rules(JsonElement old) {
        JsonObject rules = new JsonObject();
        if (old.isJsonArray()) {
            old.getAsJsonArray().forEach(id -> rules.add(id.getAsString(), everything()));
            return rules;
        }
        old.getAsJsonObject().entrySet().forEach(entry -> {
            JsonArray kinds = kinds(entry.getValue().getAsJsonArray());
            boolean mob = !entry.getKey().equals(BlockerOptions.GLOBAL) && !entry.getKey().startsWith(BlockerOptions.GROUP_PREFIX);
            // An empty list was an exception for a mob, but meant no rule at all for a group.
            if (mob || kinds.size() > 0) {
                rules.add(entry.getKey(), kinds);
            }
        });
        return rules;
    }

    /** The words the older versions knew: "all" won over the rest, then the first "!x". The others were skipped. */
    private static JsonArray kinds(JsonArray old) {
        List<String> words = new ArrayList<>();
        old.forEach(word -> words.add(word.getAsString()));
        words.retainAll(KNOWN);
        JsonArray kinds = new JsonArray();
        if (words.contains(EVERYTHING)) {
            return everything();
        }
        words.stream().filter(word -> word.startsWith("!")).findFirst().ifPresentOrElse(kinds::add, () -> words.forEach(kinds::add));
        return kinds;
    }

    private static JsonArray everything() {
        JsonArray all = new JsonArray();
        all.add(EVERYTHING);
        return all;
    }
}
