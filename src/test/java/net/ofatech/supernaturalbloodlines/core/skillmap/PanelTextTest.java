package net.ofatech.supernaturalbloodlines.core.skillmap;

import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PanelTextTest {
    private static int six(String s) {
        return 6 * s.length();
    }

    @Test
    void theOldSourceLineWrapsInsideTheWidth() {
        String old = "Passive \u00b7 Supernatural skill (bought with Supernatural points)";
        for (int w : new int[] {40, 80, 120, 156}) {
            List<String> lines = PanelText.lines(old, w, PanelTextTest::six);
            assertTrue(lines.size() > 1 || six(old) <= w, "wrapped at " + w);
            for (String l : lines) {
                assertTrue(six(l) <= w, "'" + l + "' is " + six(l) + " wide at " + w);
            }
        }
    }

    @Test
    void aWordWiderThanTheLineIsCutNotLeftToSpill() {
        List<String> lines = PanelText.lines("Supercalifragilisticexpialidocious end", 60, PanelTextTest::six);
        for (String l : lines) {
            assertTrue(six(l) <= 60, l);
        }
        assertTrue(lines.get(0).endsWith("\u2026"));
    }

    @Test
    void aShortLineStaysOneLineAndNothingIsLost() {
        assertEquals(List.of("Passive \u00b7 Supernatural"), PanelText.lines(PanelText.kindLine("Passive", "Supernatural"), 200, PanelTextTest::six));
        assertFalse(PanelText.lines("", 50, PanelTextTest::six).isEmpty());
    }

    @Test
    void theIconNeverStartsAboveThePanel() {
        // the glow round the big icon reaches GLOW above its centre; the centre sits at least that far down, plus a margin
        assertTrue(PanelText.ICON_CENTER_Y - PanelText.ICON_GLOW >= PanelText.ICON_PAD);
    }
}
