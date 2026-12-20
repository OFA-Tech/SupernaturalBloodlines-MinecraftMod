package net.ofatech.supernaturalbloodlines.i18n;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.ofatech.supernaturalbloodlines.SourceTree;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.NumberText;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** Panel round 2 (tester): the rowan tag and recipe, NumberText.sent edges. */
class PanelRound2Test {
    private final Supplier<String> before = NumberText.language;

    @AfterEach
    void restore() {
        NumberText.language = before;
    }

    @Test
    void mountainAshLogsTagIsOptionalAndTheDustRecipeUsesIt() {
        JsonObject tag = JsonParser.parseString(SourceTree.read("src/main/resources/data/supernaturalbloodlines/tags/item/mountain_ash_logs.json")).getAsJsonObject();
        List<String> ids = new ArrayList<>();
        tag.getAsJsonArray("values").forEach(e -> {
            assertTrue(!e.getAsJsonObject().get("required").getAsBoolean(), "an optional entry must not be required: " + e);
            ids.add(e.getAsJsonObject().get("id").getAsString());
        });
        assertEquals(List.of("supernaturalbloodlines:mountain_ash_log", "#enchanted:rowan_logs"), ids);
        JsonObject recipe = JsonParser.parseString(SourceTree.read("src/main/resources/data/supernaturalbloodlines/recipe/mountain_ash_dust.json")).getAsJsonObject();
        assertEquals("supernaturalbloodlines:mountain_ash_logs", recipe.getAsJsonObject("ingredient").get("tag").getAsString());
        assertEquals("minecraft:stonecutting", recipe.get("type").getAsString());
    }

    @Test
    void sentKeepsPlacesAndSignAndFollowsTheLanguage() {
        NumberText.language = () -> "pt_br";
        assertEquals("-4,8", NumberText.sent("-4.8"));
        assertEquals("12,34", NumberText.sent("12.34"));
        assertEquals("1.234,5", NumberText.sent("1234.5"));
        assertEquals("100", NumberText.sent("100"));
        assertEquals("", NumberText.sent(""));
        NumberText.language = () -> null;
        assertEquals("1,234.5", NumberText.sent("1234.5"));
    }
}
