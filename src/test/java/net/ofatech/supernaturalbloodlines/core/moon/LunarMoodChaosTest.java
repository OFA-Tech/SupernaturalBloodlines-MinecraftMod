package net.ofatech.supernaturalbloodlines.core.moon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.zip.ZipFile;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/**
 * R703, lead's pick: the Chaos Moon (an Enhanced Celestials event of the pack's Chaos Moon, ids {@code enhancedcelestials:chaos_moon} and {@code
 * enhancedcelestials:super_chaos_moon}) is not a full moon and not a mood. Rites, the forced shift and the sleep rule keep reading the real phase.
 */
class LunarMoodChaosTest {
    private static final String JAR = "C:\\Users\\caiom\\curseforge\\minecraft\\Instances\\OFA - Holy Packs (Client)\\mods\\ChaosMoon-1.21.1-NeoForge-1.0.2.jar";

    @Test
    void theChaosMoonsAreNoMood() {
        assertEquals(LunarMood.NONE, LunarMood.ofEvent("enhancedcelestials", "chaos_moon"));
        assertEquals(LunarMood.NONE, LunarMood.ofEvent("enhancedcelestials", "super_chaos_moon"));
        assertTrue(LunarMood.ofEvent("enhancedcelestials", "super_chaos_moon").isNone());
    }

    @Test
    void aChaosNightOnAnotherPhaseIsNoFullMoonNight() {
        for (int phase = 1; phase <= 7; phase++) {
            assertFalse(MoonRule.nightFor(true, false, phase, 14000, false), "phase " + phase);
        }
    }

    @Test
    void thePlainChaosMoonCanFallOnAPhaseThatIsNotFull() throws IOException {
        Path jar = Path.of(System.getProperty("chaosmoon.jar", JAR));
        Assumptions.assumeTrue(Files.isRegularFile(jar), "no Chaos Moon jar here");
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            assertTrue(phases(zip, "chaos_moon").stream().anyMatch(p -> p != 0), "chaos_moon is only on a full moon now: decide again (R703)");
            assertEquals(Set.of(0), phases(zip, "super_chaos_moon"), "the super Chaos Moon is on the full moon, which the real phase already says");
        }
    }

    private static Set<Integer> phases(ZipFile zip, String event) throws IOException {
        try (InputStreamReader in = new InputStreamReader(zip.getInputStream(zip.getEntry("data/enhancedcelestials/enhancedcelestials/lunar/event/" + event + ".json")), StandardCharsets.UTF_8)) {
            JsonObject chances = JsonParser.parseReader(in).getAsJsonObject().getAsJsonObject("dimension_chances").getAsJsonObject("minecraft:overworld");
            Set<Integer> valid = new HashSet<>();
            for (JsonElement e : chances.getAsJsonArray("valid_moon_phases")) {
                valid.add(e.getAsInt());
            }
            return valid;
        }
    }
}
