package net.ofatech.supernaturalbloodlines.raceforms;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import net.ofatech.supernaturalbloodlines.core.appearance.Slot;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotCatalog;
import org.junit.jupiter.api.Test;

/** One slot never shows two tiles with the same name: a Dragonewt's Horns once had two "Curved horns". */
class PieceNamesTest {
    @Test
    void noTwoPiecesOfOneSlotShareADisplayName() throws Exception {
        JsonObject lang;
        try (var in = PieceNamesTest.class.getResourceAsStream("/assets/supernaturalbloodlines/lang/en_us.json")) {
            lang = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
        for (Slot slot : Slot.values()) {
            Map<String, String> seen = new HashMap<>();
            for (String piece : SlotCatalog.pieces(slot)) {
                var name = lang.get("supernaturalbloodlines.raceform.piece." + piece);
                if (name == null) {
                    continue;
                }
                String other = seen.put(name.getAsString(), piece);
                assertTrue(other == null, slot + ": " + piece + " and " + other + " are both called \"" + name.getAsString() + "\"");
            }
        }
    }

    /** HiddenPieces syncs names with a 32-character string cap: a longer piece name would fail to sync. */
    @Test
    void everyPieceNameFitsTheSyncStringCap() {
        for (String name : net.ofatech.supernaturalbloodlines.core.raceform.PieceNames.ALL) {
            assertTrue(name.length() <= 32, name + " is " + name.length() + " characters");
        }
    }}
