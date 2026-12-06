package net.ofatech.supernaturalbloodlines.parts.species;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** R363: the one item says its name and nothing else; the three old names, the tooltip lines and the kind-telling refusal are gone from the text. */
class VampireBloodTextTest {
    private static final Path ROOT = projectRoot();

    /** The tests run in build/minecraft-junit: the project is the first parent that has the sources. */
    private static Path projectRoot() {
        Path p = Path.of("").toAbsolutePath();
        while (p != null && !Files.exists(p.resolve("src/main/resources/assets/supernaturalbloodlines/lang/en_us.json"))) {
            p = p.getParent();
        }
        return p;
    }

    private static JsonObject lang() throws IOException {
        return JsonParser.parseString(Files.readString(ROOT.resolve("src/main/resources/assets/supernaturalbloodlines/lang/en_us.json"))).getAsJsonObject();
    }

    @Test
    void theItemIsCalledVampireBloodAndTheOldBottlesHaveNoName() throws IOException {
        JsonObject lang = lang();
        assertEquals("Vampire Blood", lang.get("item.supernaturalbloodlines.vampire_blood").getAsString());
        assertFalse(lang.has("item.supernaturalbloodlines.original_blood"));
        assertFalse(lang.has("item.supernaturalbloodlines.original_blood.tooltip"));
        // the two legacy items (Klaus's Blood, the first release's Hybrid's Blood) do not tell what they are before they are touched
        assertEquals("Vampire Blood", lang.get("item.supernaturalbloodlines.klaus_blood").getAsString());
        assertEquals("Vampire Blood", lang.get("item.supernaturalbloodlines.hybrid_blood").getAsString());
    }

    @Test
    void theEffectOnTheHudDoesNotNameTheKind() throws IOException {
        JsonObject lang = lang();
        String name = lang.get("effect.supernaturalbloodlines.original_blood").getAsString();
        String desc = lang.get("effect.supernaturalbloodlines.original_blood.description").getAsString();
        assertFalse(name.contains("Original") || desc.contains("Original") || name.contains("ybrid") || desc.contains("ybrid"), name + " / " + desc);
        assertEquals("Vampire Blood in You", name);
    }

    @Test
    void theBloodRiteBookPagesDoNotHeaderTheOldBottleNames() throws IOException {
        Path entries = ROOT.resolve("src/main/resources/assets/supernaturalbloodlines/modopedia/books/art_of_witchcraft/en_us/entries/supernaturalbloodlines/rites");
        for (String f : new String[] {"original_blood.json", "hybrid_blood.json"}) {
            String text = Files.readString(entries.resolve(f));
            assertFalse(text.contains("\"header\": \"Original's Blood\"") || text.contains("\"header\": \"Hybrid's Blood\""), f);
        }
    }

    @Test
    void noBloodBottleTooltipLineIsLeft() throws IOException {
        for (String key : lang().keySet()) {
            assertFalse(key.startsWith("tooltip.supernaturalbloodlines.blood."), key);
        }
        assertFalse(Files.exists(ROOT.resolve("src/main/java/net/ofatech/supernaturalbloodlines/parts/species/item/BloodTooltip.java")));
    }

    @Test
    void theRefusalForAWerewolfNoLongerNamesTheKind() throws IOException {
        JsonObject lang = lang();
        assertFalse(lang.has("supernaturalbloodlines.hybrid.blood_refused"));
        assertTrue(lang.has("supernaturalbloodlines.bottle.refused") && lang.has("supernaturalbloodlines.bottle.no_effect") && lang.has("supernaturalbloodlines.blood.dead_line"));
    }

    @Test
    void noRiteNamesAnOldBloodItemAndTheHybridLocatorIsGone() throws IOException {
        Path rites = ROOT.resolve("src/main/resources/data/supernaturalbloodlines/enchanted/circle_magic/rite");
        try (var files = Files.list(rites)) {
            for (Path f : files.toList()) {
                JsonObject rite = JsonParser.parseString(Files.readString(f)).getAsJsonObject();
                // every rite file has items: an unguarded read cannot silently skip one (the factory type of the two blood rites is named the same, and is not an item)
                assertTrue(rite.has("items"), f.getFileName() + " has no items");
                for (var item : rite.getAsJsonArray("items")) {
                    String id = item.getAsJsonObject().get("id").getAsString();
                    assertFalse(id.equals("supernaturalbloodlines:original_blood") || id.equals("supernaturalbloodlines:hybrid_blood"), f.getFileName() + " still names an old blood item");
                }
            }
        }
        assertFalse(Files.exists(rites.resolve("rite_of_the_locator_hybrid_blood.json")), "the second Locator rite (same ingredients now) is still there");
        assertTrue(Files.readString(rites.resolve("rite_of_the_moon.json")).contains("\"supernaturalbloodlines:vampire_blood\""), "the Rite of the Moon does not take Vampire Blood");
        assertTrue(Files.readString(rites.resolve("rite_of_the_locator_original_blood.json")).contains("\"supernaturalbloodlines:vampire_blood\""), "the Locator does not take Vampire Blood");
    }

    @Test
    void theLocatorRiteIsOneRiteCalledBlood() throws IOException {
        JsonObject lang = lang();
        assertEquals("Rite of the Locator: Blood", lang.get("rite.supernaturalbloodlines.rite_of_the_locator_original_blood").getAsString());
        assertFalse(lang.has("rite.supernaturalbloodlines.rite_of_the_locator_hybrid_blood"));
        for (String k : lang.keySet()) {
            assertFalse(k.contains("rite_of_the_locator_hybrid_blood"), k);
        }
        assertTrue(lang.get("supernaturalbloodlines.hub.rites.desc.rite_of_the_locator_original_blood.1").getAsString().contains("Vampire Blood"));
        assertTrue(lang.get("supernaturalbloodlines.hub.rites.desc.original_blood.1").getAsString().contains("Vampire Blood"));
        assertTrue(lang.get("supernaturalbloodlines.hub.rites.desc.hybrid_blood.1").getAsString().contains("Vampire Blood"));
    }

    @Test
    void theModelsAndTexturesAreTheOnesOfTheNewItem() throws IOException {
        Path assets = ROOT.resolve("src/main/resources/assets/supernaturalbloodlines");
        for (String f : new String[] {"models/item/vampire_blood.json", "models/item/vampire_blood_3d.json", "textures/item/vampire_blood.png", "textures/item/3d/vampire_blood.png"}) {
            assertTrue(Files.exists(assets.resolve(f)), f);
        }
        // hybrid_blood is a hidden legacy item (D3) with a model that reuses the new item's art
        assertTrue(Files.readString(assets.resolve("models/item/hybrid_blood.json")).contains("supernaturalbloodlines:item/vampire_blood"));
        for (String f : new String[] {"models/item/original_blood.json", "textures/item/original_blood.png", "textures/item/hybrid_blood.png"}) {
            assertFalse(Files.exists(assets.resolve(f)), f);
        }
    }
}
