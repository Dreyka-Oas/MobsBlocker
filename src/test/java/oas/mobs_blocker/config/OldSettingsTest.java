package oas.mobs_blocker.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Settings files of every older version, taken over once and never over a newer one. */
class OldSettingsTest {
    @TempDir
    Path dir;

    private Path target(Path config) {
        return config.resolve("oas/mobs_blocker/mobs_blocker.json");
    }

    private void write(Path file, String text) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, text);
    }

    private JsonObject takeOver(Path config) throws IOException {
        OldSettings.takeOver(config);
        return JsonParser.parseString(Files.readString(target(config))).getAsJsonObject().getAsJsonObject("general");
    }

    private JsonObject json(String text) {
        return JsonParser.parseString(text).getAsJsonObject();
    }

    @Test
    void firstOasFileKeepsItsValues() throws IOException {
        write(dir.resolve("oas/mobs_blocker.json"), "{\"enabled\":false,\"remove_existing_mobs\":false,\"command_permission_level\":2,"
            + "\"rules\":{\"minecraft:pig\":[\"all\",\"egg\"],\"minecraft:husk\":[],\"preset:water\":[],\"global_settings\":[\"!egg\",\"oops\"]}}");
        assertEquals(json("{\"enabled\":false,\"removeExistingMobs\":false,\"commandPermissionLevel\":2,"
            + "\"rules\":{\"minecraft:pig\":[\"all\"],\"minecraft:husk\":[],\"global_settings\":[\"!egg\"]}}"), takeOver(dir));
    }

    @Test
    void listOf110BlocksEverything() throws IOException {
        write(dir.resolve("spawnblocker.json"), "[\"minecraft:creeper\"]");
        assertEquals(json("{\"rules\":{\"minecraft:creeper\":[\"all\"]}}"), takeOver(dir));
    }

    @Test
    void lines10xBlockEverything() throws IOException {
        write(dir.resolve("oas_work/mobs.oas"), "minecraft:pig\n\n  minecraft:cow  \n");
        assertEquals(json("{\"rules\":{\"minecraft:pig\":[\"all\"],\"minecraft:cow\":[\"all\"]}}"), takeOver(dir));
    }

    @Test
    void randomHugeListsAreKept() throws IOException {
        long seed = System.nanoTime();
        System.out.println("OldSettingsTest seed " + seed);
        Random random = new Random(seed);
        for (int round = 0; round < 200; round++) {
            Path config = dir.resolve("r" + round);
            Set<String> ids = new LinkedHashSet<>();
            for (int i = round == 0 ? 20000 : 1 + random.nextInt(30); i > 0; i--) {
                ids.add("mod" + random.nextInt(50) + ":mob_" + random.nextInt(1_000_000));
            }
            write(config.resolve("oas_work/mobs.oas"), String.join("\n", ids));
            assertEquals(ids, takeOver(config).getAsJsonObject("rules").keySet(), "seed " + seed);
        }
    }

    @Test
    void existingFileIsLeftAlone() throws IOException {
        write(target(dir), "{}");
        write(dir.resolve("spawnblocker.json"), "[\"minecraft:creeper\"]");
        OldSettings.takeOver(dir);
        assertEquals("{}", Files.readString(target(dir)));
    }

    @Test
    void emptyOrBrokenFilesMakeNothingAndDoNotThrow() throws IOException {
        int n = 0;
        for (String text : new String[] {"", "{", "null", "12", "[[1,2]]", "{\"minecraft:pig\":\"all\"}", "[]", "{}"}) {
            Path config = dir.resolve("b" + n++);
            write(config.resolve("spawnblocker.json"), text);
            OldSettings.takeOver(config);
            assertFalse(Files.exists(target(config)), text);
        }
    }
}
