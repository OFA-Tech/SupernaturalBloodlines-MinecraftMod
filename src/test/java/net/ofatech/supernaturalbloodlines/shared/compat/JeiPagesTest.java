package net.ofatech.supernaturalbloodlines.shared.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import net.ofatech.supernaturalbloodlines.SourceTree;
import org.junit.jupiter.api.Test;

class JeiPagesTest {
    private static final JsonObject LANG = JsonParser.parseString(SourceTree.read("src/main/resources/assets/supernaturalbloodlines/lang/en_us.json")).getAsJsonObject();

    @Test
    void everyPageHasItsTextAndItsItemsAreNamedInTheLang() {
        for (JeiPages.Page page : JeiPages.PAGES) {
            assertTrue(LANG.has(page.key()), "no text for the page " + page.key());
            assertFalse(page.items().isEmpty());
            for (String path : page.items()) {
                assertTrue(LANG.has("item.supernaturalbloodlines." + path) || LANG.has("block.supernaturalbloodlines." + path), "no such item or block: " + path);
            }
        }
    }

    @Test
    void noItemHasTwoPages() {
        Set<String> seen = new HashSet<>();
        for (JeiPages.Page page : JeiPages.PAGES) {
            for (String path : page.items()) {
                assertTrue(seen.add(path), path + " has two pages");
            }
        }
    }

    /**
     * A page we write may say what the item does; it may not name what is hidden: whose blood, the genes, the lines, the Originals, a sealed rite. A page
     * that shows an item's own tooltip says nothing the tooltip does not.
     */
    @Test
    void noPageNamesAHiddenThing() {
        Pattern secret = Pattern.compile("\\b(ripper|sire|sires|sired|original|originals|doppelg\\w+|hybrid|hybrids|lineage|gene|genes|sealed|alpha|mimic\\w*)\\b", Pattern.CASE_INSENSITIVE);
        for (JeiPages.Page page : JeiPages.PAGES.stream().filter(p -> p.key().startsWith("jei.")).toList()) {
            String text = LANG.get(page.key()).getAsString();
            assertFalse(secret.matcher(text).find(), page.key() + " names a hidden thing: " + text);
        }
    }

    @Test
    void anItemNoTabListsIsHiddenAndAListedOneIsNot() {
        assertEquals(Set.of("klaus_blood", "hybrid_blood"), JeiPages.hiddenItems(List.of("vampire_blood", "klaus_blood", "hybrid_blood", "sun_ring"), Set.of("vampire_blood", "sun_ring")));
        assertTrue(JeiPages.hiddenItems(List.of("sun_ring"), Set.of("sun_ring")).isEmpty());
    }

    @Test
    void aSealedRiteIsHiddenAnOpenOrLearnedOneIsNot() {
        Set<String> gated = Set.of("rite_of_the_cure", "alpha_trial");
        Set<String> learned = Set.of("alpha_trial");
        assertEquals(Set.of("rite_of_the_cure"), JeiPages.hiddenRites(List.of("rite_of_the_cure", "alpha_trial", "purification"), gated::contains, learned::contains));
        assertTrue(JeiPages.hiddenRites(List.of("purification"), gated::contains, rite -> false).isEmpty(), "an open rite is never hidden");
        assertEquals(Set.of("rite_of_the_cure", "alpha_trial"), JeiPages.hiddenRites(List.of("rite_of_the_cure", "alpha_trial"), gated::contains, rite -> false),
                "before the advancements arrive nothing gated is shown");
    }
}
