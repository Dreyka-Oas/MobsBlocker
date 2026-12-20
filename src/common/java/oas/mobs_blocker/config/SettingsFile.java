package oas.mobs_blocker.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileTime;
import java.util.Map;
import oas.mobs_blocker.MobsBlocker;
import oas.mobs_blocker.Platform;

/** config/oas/mobs_blocker.json: read at start, when edited by hand and on /spawnblocker reload. Server thread only. */
public final class SettingsFile {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final int TICKS_PER_SECOND = 20;

    /** Read by chunk generation threads too. */
    private static volatile Settings current = Settings.DEFAULT;
    private static FileTime readAt;
    private static int ticks;

    private SettingsFile() {
    }

    public static Settings current() {
        return current;
    }

    public static Path path() {
        return Platform.configDir().resolve("oas").resolve(MobsBlocker.MOD_ID + ".json");
    }

    public static void load() {
        Path path = path();
        if (!Files.exists(path)) {
            save(Settings.DEFAULT.withRules(OldFiles.read(Platform.configDir())));
            return;
        }
        try {
            FileTime modified = Files.getLastModifiedTime(path);
            JsonObject json = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
            current = Settings.DEFAULT.with(json);
            readAt = modified;
        } catch (IOException e) {
            MobsBlocker.LOGGER.error("Cannot read {}, the settings in use stay", path, e);
        } catch (RuntimeException e) {
            // Not JSON, or a value of the wrong type: keep the text aside so that a typo never loses someone's rules.
            MobsBlocker.LOGGER.error("{} is broken, kept as {}.broken and written again with the defaults: {}", path, path.getFileName(), e.toString());
            setAside(path);
            save(Settings.DEFAULT);
        }
    }

    public static void save(Settings settings) {
        current = settings;
        Path path = path();
        Path part = path.resolveSibling(path.getFileName() + ".part");
        try {
            Files.createDirectories(path.getParent());
            // Written beside then moved: a crash in the middle cannot leave half a file.
            Files.writeString(part, GSON.toJson(settings.toJson()) + "\n");
            Files.move(part, path, StandardCopyOption.REPLACE_EXISTING);
            readAt = Files.getLastModifiedTime(path);
        } catch (IOException e) {
            MobsBlocker.LOGGER.error("Cannot write {}", path, e);
        }
    }

    public static void clearRules() {
        save(current.withRules(Map.of()));
    }

    /** Called at each server tick: a file edited by hand applies by itself. */
    public static void tick() {
        int seconds = current.fileCheckSeconds();
        if (seconds == 0 || ++ticks < seconds * TICKS_PER_SECOND) {
            return;
        }
        ticks = 0;
        try {
            if (!Files.getLastModifiedTime(path()).equals(readAt)) {
                load();
            }
        } catch (IOException e) {
            // Deleted while running: the settings in use stay until /spawnblocker reload or a change writes it again.
        }
    }

    private static void setAside(Path path) {
        try {
            Files.move(path, path.resolveSibling(path.getFileName() + ".broken"), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            MobsBlocker.LOGGER.error("Cannot keep a copy of {}", path, e);
        }
    }
}
