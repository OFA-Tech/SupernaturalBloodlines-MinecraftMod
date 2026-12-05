package net.ofatech.supernaturalbloodlines.core.moon;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.ofatech.supernaturalbloodlines.SourceTree;
import org.junit.jupiter.api.Test;

/** One night window (R358): the Night Watch rite's own time gate is the window {@link MoonRule#isNight} answers, not a second one. */
class NightWindowDataTest {
    @Test
    void nightWatchTimeIsTheMoonRulesWindow() {
        JsonObject rite = JsonParser.parseString(SourceTree.read(
                "src/main/resources/data/supernaturalbloodlines/enchanted/circle_magic/rite/night_watch.json")).getAsJsonObject();
        var time = rite.getAsJsonArray("time");
        assertEquals(MoonRule.NIGHT_START + 1, time.get(0).getAsLong(), "first tick of the window");
        assertEquals(MoonRule.NIGHT_END - 1, time.get(1).getAsLong(), "last tick of the window");
    }
}
