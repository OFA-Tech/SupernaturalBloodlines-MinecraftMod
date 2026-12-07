package net.ofatech.supernaturalbloodlines.compat;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Compat wave 3, I25 (R728): Just Enough Effects Descriptions shows an effect's text only when {@code effect.<namespace>.<id>.description} exists (the pack has JEED 2.3.6).
 * Every effect our code registers has one. (Just Enough Advancements and Better Advancements read the client's advancement tree, and the 118 advancements of ours that
 * the rite book reads have no display, so vanilla never sends them: nothing to hide. Just Enough Resources is not in the pack.)
 */
class EffectDescriptionsTest {
    private static final Pattern EFFECT = Pattern.compile("EFFECTS?\\.register\\(\\s*\"([a-z_0-9]+)\"");

    private static Path root() {
        Path base = Path.of("").toAbsolutePath();
        while (!Files.isDirectory(base.resolve("src/main/java"))) {
            base = base.getParent();
        }
        return base;
    }

    @Test
    void everyRegisteredEffectHasAJeedDescription() throws IOException {
        JsonObject lang = JsonParser.parseString(Files.readString(root().resolve("src/main/resources/assets/supernaturalbloodlines/lang/en_us.json"))).getAsJsonObject();
        List<String> effects = new ArrayList<>();
        try (Stream<Path> files = Files.walk(root().resolve("src/main/java"))) {
            for (Path f : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                Matcher m = EFFECT.matcher(Files.readString(f));
                while (m.find()) {
                    effects.add(m.group(1));
                }
            }
        }
        assertTrue(effects.size() >= 10, "the reader found too few effects: " + effects);
        List<String> missing = effects.stream().filter(id -> !lang.has("effect.supernaturalbloodlines." + id + ".description")).toList();
        assertTrue(missing.isEmpty(), "no JEED description for: " + missing);
    }
}
