package net.ofatech.supernaturalbloodlines.core.appearance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.core.raceform.FormView;
import org.junit.jupiter.api.Test;

/** When a player is drawn as something other than their own skin: what SkinRestorer's /skin guard reads on the server and the client draw reads, the same. */
class SkinShownTest {
    private static final String NEWT = "tensura:true_dragonewt";

    private static LookChoices body(String piece) {
        return LookChoices.EMPTY.with(Form.HUMAN, Slot.BODY, ShowLooks.choice(piece));
    }

    @Test
    void aTrueDragonewtDrawnDraconicIsNotOnItsOwnSkinAndOneHumanoidOrPlainIs() {
        assertTrue(SkinShown.replaced(NEWT, FormView.NONE, body("dnewt_draconic"), false), "the draconic body counted as the player's skin");
        assertEquals(Optional.of("dnewt_draconic"), SkinShown.oneFormBody(NEWT, body("dnewt_draconic").of(Form.HUMAN)));
        assertFalse(SkinShown.replaced(NEWT, FormView.NONE, body("dnewt_humanoid"), false), "the humanoid look (the player's own skin) was refused");
        assertFalse(SkinShown.replaced(NEWT, FormView.NONE, LookChoices.EMPTY, false), "no Body choice was refused");
        // the race's reset look is the draconic body (show_looks.json): a True Dragonewt who never picked is drawn draconic
        assertTrue(SkinShown.replaced(NEWT, FormView.NONE, ShowLooks.reset(LookChoices.EMPTY, NEWT, Form.HUMAN), false), "the reset look counted as the player's skin");
        // a race whose show lists no such body is never drawn as it, whatever is saved
        assertFalse(SkinShown.replaced("tensura:human", FormView.NONE, body("dnewt_draconic"), false));
    }

    @Test
    void aTrueFormOrABeastFormIsNeverTheSkinAndAHumanFormIs() {
        assertTrue(SkinShown.replaced("tensura:divine_dragon", new FormView("dragon", Form.TRUE, Optional.empty()), LookChoices.EMPTY, false));
        assertFalse(SkinShown.replaced("tensura:divine_dragon", new FormView("dragon", Form.HUMAN, Optional.empty()), LookChoices.EMPTY, false));
        assertTrue(SkinShown.replaced("tensura:human", FormView.NONE, LookChoices.EMPTY, true), "Werewolves' beast form counted as the skin");
        assertFalse(SkinShown.replaced("tensura:human", FormView.NONE, LookChoices.EMPTY, false));
    }

    /**
     * The client draws a one-form body only when its model loaded ({@code ModelBodies::has}) and only for a player with no family look in the human form; the server
     * cannot ask either. They agree when every one-form body ships its model, and no race offering one has a family with a human form of its own.
     */
    @Test
    void theServerAndTheDrawAgreeOnEveryOneFormBody() throws Exception {
        for (String body : ShowLooks.ONE_FORM.keySet()) {
            assertTrue(SkinShownTest.class.getResource("/assets/supernaturalbloodlines/race_forms/geo/models/" + body + ".json") != null,
                    body + " has no model: the draw would skip it and the server would still refuse /skin");
        }
        Map<String, Boolean> unchanged = new HashMap<>();
        Map<String, String> familyOf = new HashMap<>();
        Path dir = Path.of(SkinShownTest.class.getResource("/data/supernaturalbloodlines/race_forms").toURI());
        try (var files = Files.list(dir)) {
            for (Path f : files.filter(p -> p.toString().endsWith(".json")).toList()) {
                JsonObject o;
                try (var in = new InputStreamReader(Files.newInputStream(f), StandardCharsets.UTF_8)) {
                    o = JsonParser.parseReader(in).getAsJsonObject();
                }
                if (o.has("families")) {
                    o.getAsJsonObject("families").entrySet().forEach(e -> {
                        JsonObject fam = e.getValue().getAsJsonObject();
                        unchanged.put(e.getKey(), fam.has("human") && fam.get("human").isJsonPrimitive() && "unchanged".equals(fam.get("human").getAsString()));
                        if (fam.has("races") && fam.get("races").isJsonArray()) {
                            fam.getAsJsonArray("races").forEach(r -> familyOf.put(r.getAsString(), e.getKey()));
                        }
                    });
                }
                if (o.has("races") && o.get("races").isJsonObject()) {
                    o.getAsJsonObject("races").entrySet().forEach(e -> familyOf.put(e.getKey(), e.getValue().getAsString()));
                }
            }
        }
        assertFalse(familyOf.isEmpty(), "no race_forms data read");
        familyOf.forEach((race, family) -> {
            if (ShowLooks.hasOneFormBody(race)) {
                assertTrue(unchanged.getOrDefault(family, false), race + " offers a one-form body but its family " + family + " has a human form of its own");
            }
        });
        assertEquals("evolved", familyOf.get(NEWT));
    }
}
