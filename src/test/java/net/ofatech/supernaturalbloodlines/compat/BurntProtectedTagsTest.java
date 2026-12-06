package net.ofatech.supernaturalbloodlines.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.ofatech.supernaturalbloodlines.SourceTree;
import net.ofatech.supernaturalbloodlines.gating.GatingScan;
import org.junit.jupiter.api.Test;

/**
 * Burnt's fire must not burn the blocks our rites read: the Mountain Ash line, the Cocoon, Blood Stone, Condensed Magicule, and Enchanted's chalk and
 * altar. They go in the two tags Burnt's ignition asks first. The tags sit in our jar, so they must load without Burnt and without Enchanted: nothing
 * replaced, every entry optional.
 */
class BurntProtectedTagsTest {
    private static final String DIR = "src/main/resources/data/burnt/tags/block/";
    private static final List<String> TAGS = List.of("will_not_burn.json", "fire_resistant.json");

    /** The blocks of ours that stay out of the fire, with the file that registers each. */
    private static final List<String[]> OURS = List.of(
            new String[] {"mountain_ash_line", "parts/artifacts/MountainAsh.java"},
            new String[] {"cocoon", "parts/enchantedtensura/PartBlocks.java"},
            new String[] {"blood_stone", "parts/vampirismenchanted/PartBlocks.java"},
            new String[] {"condensed_magicule", "parts/enchantedtensura/PartBlocks.java"});

    private static JsonObject tag(String file) {
        return JsonParser.parseString(SourceTree.read(DIR + file)).getAsJsonObject();
    }

    private static Set<String> ids(JsonObject tag) {
        Set<String> out = new LinkedHashSet<>();
        for (JsonElement value : tag.getAsJsonArray("values")) {
            out.add(value.getAsJsonObject().get("id").getAsString());
        }
        return out;
    }

    /** Burnt's documented way in for another mod's blocks: its own "burns to" tags. Each of our burning blocks is there, and only those. */
    @Test
    void ourBurnableBlocksAreInBurntsBurnsToTags() {
        assertEquals(Set.of("supernaturalbloodlines:white_oak_log"), ids(tag("burns_to_smoldering_log.json")));
        assertEquals(Set.of("supernaturalbloodlines:white_oak_planks"), ids(tag("burns_to_smoldering_planks.json")));
        for (String file : List.of("burns_to_smoldering_log.json", "burns_to_smoldering_planks.json")) {
            assertFalse(tag(file).has("replace") && tag(file).get("replace").getAsBoolean(), file + " would replace Burnt's own entries");
            for (JsonElement value : tag(file).getAsJsonArray("values")) {
                assertTrue(!value.getAsJsonObject().get("required").getAsBoolean(), file + ": an entry that is not optional: " + value);
            }
        }
    }

    /** Burnt's crop code names four vanilla crops, so a crop of ours burns only through its destination map, in a pack added only with Burnt and the crops. */
    @Test
    void theWolfsbaneCropsBurnThroughABurnMappingInTheirOwnPack() {
        String pack = "src/main/resources/resourcepacks/burnt_wolfsbane/";
        JsonObject file = JsonParser.parseString(SourceTree.read(pack + "data/burnt/burn_mappings/supernaturalbloodlines_wolfsbane.json")).getAsJsonObject();
        Set<String> from = new LinkedHashSet<>();
        for (JsonElement m : file.getAsJsonArray("mappings")) {
            from.add(m.getAsJsonObject().get("from").getAsString());
            assertEquals("burnt:smoldering_wheat", m.getAsJsonObject().get("to").getAsString());
        }
        assertEquals(Set.of("supernaturalbloodlines:yellow_wolfsbane", "supernaturalbloodlines:northern_blue_wolfsbane"), from,
                "the crops that leave ash (BurntAshRules) are the crops Burnt may burn: vervain has no ash item, so it is not made to burn");
        assertTrue(SourceTree.read(pack + "pack.mcmeta").contains("pack_format"));
    }

    @Test
    void bothTagsHoldTheSameBlocks() {
        assertEquals(ids(tag(TAGS.get(0))), ids(tag(TAGS.get(1))));
    }

    @Test
    void everyRitualBlockOfOursIsInThem() {
        for (String file : TAGS) {
            Set<String> listed = ids(tag(file));
            for (String[] block : OURS) {
                assertTrue(listed.contains("supernaturalbloodlines:" + block[0]), file + " does not protect " + block[0]);
                assertTrue(SourceTree.read(GatingScan.ROOT + block[1]).matches("(?s).*register(?:SimpleBlock)?\\(\\s*\"" + block[0] + "\".*"),
                        block[1] + " no longer registers " + block[0] + ": fix the list and the tags together");
            }
            for (String chalk : List.of("ritual_chalk", "nether_chalk", "otherwhere_chalk", "golden_chalk", "altar")) {
                assertTrue(listed.contains("enchanted:" + chalk), file + " does not protect Enchanted's " + chalk);
            }
        }
    }

    @Test
    void theTagsLoadWithoutTheOtherMods() {
        for (String file : TAGS) {
            JsonObject tag = tag(file);
            assertFalse(tag.has("replace") && tag.get("replace").getAsBoolean(), file + " would replace Burnt's own entries");
            for (JsonElement value : tag.getAsJsonArray("values")) {
                assertTrue(value.isJsonObject() && !value.getAsJsonObject().get("required").getAsBoolean(), file + ": an entry that is not optional: " + value);
            }
        }
    }

    @Test
    void everyIdBelongsToUsOrToAModTheGatingTablesKnow() {
        for (String file : TAGS) {
            for (String id : ids(tag(file))) {
                String ns = id.substring(0, id.indexOf(':'));
                assertTrue(ns.equals("supernaturalbloodlines") || GatingScan.modOfNamespace(ns).isPresent(), file + ": " + id + " is of a namespace nothing gates");
            }
        }
    }
}
