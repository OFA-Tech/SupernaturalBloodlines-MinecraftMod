package net.ofatech.supernaturalbloodlines.parts.evolutionrites.probe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;

/** Plan 19a Task 7: the addon's own on/off switch read through a fake class; a missing class, a missing field and a false switch. */
class UniqueRoadProbeTest {
    /** Stands in for an addon's config class. */
    public static final class FakeConfig {
        public static Supplier<Boolean> ON = () -> true;
        public static Supplier<Boolean> OFF = () -> false;
        public static Supplier<Boolean> UNLOADED = () -> {
            throw new IllegalStateException("config not loaded");
        };
        public static boolean PLAIN = true;
    }

    private static final String FAKE = FakeConfig.class.getName();

    private static UniqueRoadProbe probe(String field) {
        return UniqueRoadProbe.parse(UniqueRoadProbe.PREFIX + FAKE + "#" + field).orElseThrow();
    }

    @Test
    void theSwitchIsReadLive() {
        assertTrue(probe("ON").missingHook().isEmpty());
        assertTrue(probe("ON").roadOpen());
        assertTrue(probe("OFF").missingHook().isEmpty());
        assertFalse(probe("OFF").roadOpen(), "a false switch keeps the road shut");
    }

    @Test
    void anUnloadedConfigWithNoDefaultCountsAsOpen() {
        assertTrue(probe("UNLOADED").roadOpen());
    }

    @Test
    void aMissingClassOrFieldIsNamedAndShut() {
        UniqueRoadProbe noClass = UniqueRoadProbe.parse(UniqueRoadProbe.PREFIX + "com.example.NoSuchConfig#ON").orElseThrow();
        assertEquals(Optional.of("com.example.NoSuchConfig"), noClass.missingHook());
        assertFalse(noClass.roadOpen());
        assertTrue(probe("NOPE").missingHook().orElseThrow().endsWith("#NOPE"));
        assertFalse(probe("NOPE").roadOpen());
    }

    @Test
    void aFieldThatIsNotAConfigValueIsAMissingHook() {
        assertTrue(probe("PLAIN").missingHook().orElseThrow().contains("not a config value"));
        assertFalse(probe("PLAIN").roadOpen());
    }

    @Test
    void parseNeedsTheClassAndTheField() {
        assertTrue(UniqueRoadProbe.parse("other:" + FAKE + "#ON").isEmpty());
        assertTrue(UniqueRoadProbe.parse(UniqueRoadProbe.PREFIX + FAKE).isEmpty());
        assertTrue(UniqueRoadProbe.parse(UniqueRoadProbe.PREFIX + "#ON").isEmpty());
        assertTrue(UniqueRoadProbe.parse(UniqueRoadProbe.PREFIX + FAKE + "#").isEmpty());
    }
}
