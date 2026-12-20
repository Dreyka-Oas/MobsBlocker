package oas.mobs_blocker.net;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.server.level.ServerPlayer;
import oas.mobs_blocker.MobsBlocker;
import oas.mobs_blocker.Platform;
import oas.mobs_blocker.compat.Names;
import oas.mobs_blocker.config.Settings;
import oas.mobs_blocker.config.SettingsFile;

/**
 * What the screen and the server tell each other, as the JSON of the settings file: the server sends all of it, the screen
 * answers with the one value that changed. The server alone decides and writes.
 */
public final class SettingsSync {
    public static final int MAX_LENGTH = 262144;
    /** Beside the settings in a message of the server: show the screen, rather than only refresh the one open. */
    public static final String OPEN = "open";

    private SettingsSync() {
    }

    /** False when the player's game does not have the mod. */
    public static boolean open(ServerPlayer player) {
        if (!Platform.hasMod(player)) {
            return false;
        }
        send(player, true);
        return true;
    }

    /** Runs on the server thread. */
    public static void change(ServerPlayer player, String change) {
        Settings settings = SettingsFile.current();
        if (Names.hasLevel(player.createCommandSourceStack(), settings.commandPermissionLevel())) {
            try {
                SettingsFile.save(settings.with(JsonParser.parseString(change).getAsJsonObject()));
            } catch (RuntimeException e) {
                MobsBlocker.LOGGER.warn("Settings sent by {} refused: {}", player.getScoreboardName(), e.toString());
            }
        }
        send(player, false);
    }

    private static void send(ServerPlayer player, boolean open) {
        JsonObject json = SettingsFile.current().toJson();
        json.addProperty(OPEN, open);
        Platform.sendSettings(player, json.toString());
    }
}
