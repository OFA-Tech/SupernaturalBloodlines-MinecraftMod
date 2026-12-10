package net.ofatech.supernaturalbloodlines.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import net.ofatech.supernaturalbloodlines.SourceTree;
import org.junit.jupiter.api.Test;

/** Our four creative tabs: their ids and names, the icon rule, and that no part fills a vanilla tab with an item of ours. */
class SbTabsTest {
    private static final JsonObject LANG = JsonParser.parseString(SourceTree.read("src/main/resources/assets/supernaturalbloodlines/lang/en_us.json")).getAsJsonObject();

    @Test
    void theTabsComeInTheOrderOfTheirIds() {
        assertEquals(List.of("weapons", "relics", "blood_and_cures", "herbs_and_blocks"), SbTabs.IDS);
        assertEquals(SbTabs.IDS, SbTabs.ALL.stream().map(k -> k.location().getPath()).toList());
        assertTrue(SbTabs.ALL.stream().allMatch(k -> k.location().getNamespace().equals("supernaturalbloodlines")));
    }

    @Test
    void everyTabHasItsName() {
        List<String> names = new ArrayList<>();
        for (String id : SbTabs.IDS) {
            String key = "itemGroup.supernaturalbloodlines." + id;
            assertTrue(LANG.has(key), key + " is missing from en_us.json");
            names.add(LANG.get(key).getAsString());
        }
        assertEquals(List.of("SB: Weapons", "SB: Relics", "SB: Blood & Cures", "SB: Herbs & Blocks"), names);
    }

    @Test
    void theIconIsTheTabsOwnItemWhenItIsThere() {
        assertEquals("stake", SbTabs.pick(Optional.of("stake"), () -> Optional.of("first"), () -> "fallback"));
    }

    @Test
    void theIconIsTheFirstItemOfTheTabWhenTheIconItemIsAbsent() {
        assertEquals("first", SbTabs.pick(Optional.empty(), () -> Optional.of("first"), () -> "fallback"));
    }

    @Test
    void theIconIsTheFallbackWhenTheTabHasNoItem() {
        assertEquals("fallback", SbTabs.pick(Optional.empty(), Optional::empty, () -> "fallback"));
    }

    /** A vanilla tab key in a listener would put an item of ours back in a vanilla tab. The JEI plugin and the tests only read tabs. */
    @Test
    void noPartFillsAVanillaTab() {
        Pattern vanillaKey = Pattern.compile("getTabKey\\(\\)\\s*==\\s*(?:[\\w.]*\\.)?CreativeModeTabs\\.");
        List<String> bad = new ArrayList<>();
        for (String file : SourceTree.javaFiles("main")) {
            if (vanillaKey.matcher(SourceTree.read(file)).find()) {
                bad.add(file);
            }
        }
        assertEquals(List.of(), bad, "a creative-tab listener names a vanilla tab; use SbTabs");
    }

    /** Every part keeps its own listener, so a part that is off adds nothing. */
    @Test
    void theTenListenersAreStillThere() {
        List<String> with = new ArrayList<>();
        for (String file : SourceTree.javaFiles("main")) {
            String text = SourceTree.read(file);
            if (text.contains("BuildCreativeModeTabContentsEvent e") && text.contains("SbTabs.")) {
                with.add(file.substring(file.lastIndexOf('/') + 1));
            }
        }
        assertEquals(10, with.size(), with.toString()); // the tenth: Book of Dragons' Dragon Blood
    }
}
