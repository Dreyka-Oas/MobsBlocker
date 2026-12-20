package oas.mobs_blocker.command;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import oas.mobs_blocker.MobsBlocker;
import oas.mobs_blocker.compat.PlayerLanguage;

/** Texts are translated on the server: players do not need the mod, so their game may not have the lang files. */
final class Messages {
    private static final Map<String, String> ENGLISH = read("en_us");
    private static final Map<String, String> FRENCH = read("fr_fr");

    private Messages() {
    }

    static String get(CommandSourceStack source, String key, Object... args) {
        boolean french = source.getEntity() instanceof ServerPlayer player && PlayerLanguage.of(player).startsWith("fr_");
        return String.format((french ? FRENCH : ENGLISH).get("cmd.spawnblocker." + key), args);
    }

    static Component text(CommandSourceStack source, String key, Object... args) {
        return Component.literal(get(source, key, args));
    }

    private static Map<String, String> read(String language) {
        String path = "/assets/" + MobsBlocker.MOD_ID + "/lang/" + language + ".json";
        try (InputStream in = Messages.class.getResourceAsStream(path);
             Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            return new Gson().fromJson(reader, new TypeToken<Map<String, String>>() {
            }.getType());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
