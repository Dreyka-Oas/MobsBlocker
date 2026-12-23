package oas.mobs_blocker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** No work each tick and no packet of its own: the sources never name either. */
class SilenceTest {
    private static final Pattern FORBIDDEN = Pattern.compile("TickEvent|TickEvents|\\bsendTo|sendPacket|CustomPacketPayload|PayloadRegistr|PacketDistributor|SimpleChannel|Networking");

    @Test
    void noTickHandlerAndNoPacket() throws IOException {
        Path root = Path.of("").toAbsolutePath();
        while (!Files.isDirectory(root.resolve("src/common"))) {
            root = root.getParent();
        }
        try (Stream<Path> files = Files.walk(root.resolve("src"))) {
            List<Path> sources = files.filter(file -> file.toString().endsWith(".java") && !file.toString().contains("/test/")).toList();
            assertFalse(sources.isEmpty());
            assertEquals(List.of(), sources.stream().filter(file -> {
                try {
                    return FORBIDDEN.matcher(Files.readString(file)).find();
                } catch (IOException e) {
                    throw new java.io.UncheckedIOException(e);
                }
            }).toList());
        }
    }
}
