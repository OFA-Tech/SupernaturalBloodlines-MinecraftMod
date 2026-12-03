package net.ofatech.supernaturalbloodlines.parts.species;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.electronwill.nightconfig.core.UnmodifiableConfig;
import java.util.HashMap;
import java.util.Map;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.junit.jupiter.api.Test;

/** The three Ripper settings are in the species file with the owner's defaults (#19, #25): on, 5% and 50%. */
class RipperConfigTest {
    private static void leaves(UnmodifiableConfig config, Map<String, ModConfigSpec.ConfigValue<?>> out) {
        for (Object v : config.valueMap().values()) {
            if (v instanceof ModConfigSpec.ConfigValue<?> cv) {
                out.put(String.join(".", cv.getPath()), cv);
            } else if (v instanceof UnmodifiableConfig inner) {
                leaves(inner, out);
            }
        }
    }

    @Test
    void theKeysExistWithTheOwnersDefaults() {
        Map<String, ModConfigSpec.ConfigValue<?>> keys = new HashMap<>();
        leaves(SpeciesConfig.SPEC.getValues(), keys);
        assertTrue(keys.containsKey("species.ripper_enabled") && keys.containsKey("species.ripper_base_chance") && keys.containsKey("species.ripper_sire_chance"),
                "missing: " + keys.keySet().stream().filter(k -> k.contains("ripper")).toList());
        assertEquals(Boolean.TRUE, keys.get("species.ripper_enabled").getDefault());
        assertEquals(0.05, (Double) keys.get("species.ripper_base_chance").getDefault(), 1e-9);
        assertEquals(0.50, (Double) keys.get("species.ripper_sire_chance").getDefault(), 1e-9);
    }

    /** The chance pins live with the other Ripper pins in SpeciesConfig (panel round 3, #8). */
    @Test
    void theChancesArePinnedInSpeciesConfig() {
        SpeciesConfig.overrideRipperBaseChance(0.25);
        SpeciesConfig.overrideRipperSireChance(0.75);
        try {
            assertEquals(0.25, SpeciesConfig.ripperBaseChance(), 1e-9);
            assertEquals(0.75, SpeciesConfig.ripperSireChance(), 1e-9);
        } finally {
            SpeciesConfig.overrideRipperBaseChance(null);
            SpeciesConfig.overrideRipperSireChance(null);
        }
    }
}
