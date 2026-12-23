package oas.mobs_blocker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** English and French hold the same keys, with the same number of arguments. */
class LangTest {
    private static JsonObject lang(String name) throws IOException {
        try (InputStream in = LangTest.class.getResourceAsStream("/assets/mobs_blocker/lang/" + name + ".json")) {
            return JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private static long arguments(String text) {
        return Pattern.compile("%(\\d\\$)?s").matcher(text).results().count();
    }

    @Test
    void bothLanguagesMatch() throws IOException {
        JsonObject english = lang("en_us");
        JsonObject french = lang("fr_fr");
        assertEquals(english.keySet(), french.keySet());
        for (String key : english.keySet()) {
            assertFalse(english.get(key).getAsString().isBlank(), key);
            assertFalse(french.get(key).getAsString().isBlank(), key);
            assertEquals(arguments(english.get(key).getAsString()), arguments(french.get(key).getAsString()), key);
        }
    }
}
