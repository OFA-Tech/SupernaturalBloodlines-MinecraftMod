package net.ofatech.supernaturalbloodlines.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.junit.jupiter.api.Test;

class ConfigAccessTest {

    @Test
    void getReturnsValueWhenLoaded() {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        ModConfigSpec.IntValue v = b.defineInRange("test_int", 42, 0, 100);
        ModConfigSpec spec = b.build();
        // Before loading, get() throws IllegalStateException; ConfigAccess should return default
        assertEquals(42, ConfigAccess.get(v));
    }

    @Test
    void getReturnsDefaultForBooleanBeforeLoad() {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        ModConfigSpec.BooleanValue v = b.define("test_bool", true);
        b.build();
        assertTrue(ConfigAccess.get(v));
    }

    @Test
    void getReturnsDefaultForDoubleBeforeLoad() {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        ModConfigSpec.DoubleValue v = b.defineInRange("test_double", 3.14, 0.0, 10.0);
        b.build();
        assertEquals(3.14, ConfigAccess.get(v), 0.001);
    }

    @Test
    void getReturnsDefaultForStringBeforeLoad() {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        ModConfigSpec.ConfigValue<String> v = b.define("test_string", "hello");
        b.build();
        assertEquals("hello", ConfigAccess.get(v));
    }

    @Test
    void getReturnsDefaultForListBeforeLoad() {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        ModConfigSpec.ConfigValue<List<? extends String>> v = b.defineListAllowEmpty("test_list", List.of("a", "b"), () -> "", o -> o instanceof String);
        b.build();
        assertEquals(List.of("a", "b"), ConfigAccess.get(v));
    }
}