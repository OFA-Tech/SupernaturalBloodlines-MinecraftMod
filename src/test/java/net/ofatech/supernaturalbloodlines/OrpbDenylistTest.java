package net.ofatech.supernaturalbloodlines;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * Olaf's Relatively Placed Blocks lets any block of a small enough shape share a space; a crop has no collision box, so it would. Our crops and
 * Enchanted's garlic are looked up by position (the garlic poll, the Harvest rite, the farmland check), so they stay out of it through the mod's
 * own denylist tag. The tag sits in our jar, so it must load when that mod is absent: every entry optional, nothing replaced.
 */
class OrpbDenylistTest {
    private static final String TAG = "src/main/resources/data/relativeblocks/tags/block/relative_placement_denied.json";

    private static Set<String> classesExtendingCrop() {
        Set<String> out = new HashSet<>();
        Pattern extendsCrop = Pattern.compile("class\\s+(\\w+)\\s+extends\\s+CropBlock\\b");
        for (String file : SourceTree.javaFiles("main")) {
            Matcher m = extendsCrop.matcher(SourceTree.read(file));
            while (m.find()) {
                out.add(m.group(1));
            }
        }
        return out;
    }

    private static Set<String> registeredWith(Set<String> classes) {
        Set<String> ids = new HashSet<>();
        Pattern register = Pattern.compile("BLOCKS\\.register\\(\\s*\"(\\w+)\"\\s*,\\s*\\(\\)\\s*->\\s*new\\s+(\\w+)\\(");
        for (String file : SourceTree.javaFiles("main")) {
            Matcher m = register.matcher(SourceTree.read(file));
            while (m.find()) {
                if (classes.contains(m.group(2))) {
                    ids.add("supernaturalbloodlines:" + m.group(1));
                }
            }
        }
        return ids;
    }

    @Test
    void everyCropWeRegisterIsDenied() {
        Set<String> crops = registeredWith(classesExtendingCrop());
        assertEquals(Set.of("supernaturalbloodlines:vervain", "supernaturalbloodlines:yellow_wolfsbane", "supernaturalbloodlines:northern_blue_wolfsbane"),
                crops, "the scan found a different set of crops: update the tag and this list together");
        JsonObject tag = JsonParser.parseString(SourceTree.read(TAG)).getAsJsonObject();
        Set<String> listed = new HashSet<>();
        for (JsonElement value : tag.getAsJsonArray("values")) {
            listed.add(value.getAsJsonObject().get("id").getAsString());
        }
        assertTrue(listed.containsAll(crops), "a crop of ours is missing from the denylist: " + crops + " vs " + listed);
        assertTrue(listed.contains("enchanted:garlic"), "Enchanted's garlic is polled by position and must stay out");
    }

    @Test
    void theTagLoadsWithoutTheOtherMod() {
        JsonObject tag = JsonParser.parseString(SourceTree.read(TAG)).getAsJsonObject();
        assertFalse(tag.has("replace") && tag.get("replace").getAsBoolean(), "replacing would drop the mod's own entries");
        for (JsonElement value : tag.getAsJsonArray("values")) {
            assertTrue(value.isJsonObject() && !value.getAsJsonObject().get("required").getAsBoolean(), "an entry that is not optional: " + value);
        }
    }
}
