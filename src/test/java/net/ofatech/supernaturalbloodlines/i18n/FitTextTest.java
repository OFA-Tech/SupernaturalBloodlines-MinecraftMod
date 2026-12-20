package net.ofatech.supernaturalbloodlines.i18n;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.function.ToIntFunction;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.LabelFit;
import org.junit.jupiter.api.Test;

/** Review Focus 5: a long Portuguese word with no space in a narrow tile ends in an ellipsis inside its box, through the shared fit helper {@link LabelFit}. */
class FitTextTest {
    private static final ToIntFunction<String> SIX_PX = s -> s.length() * 6;

    @Test
    void longWordGetsEllipsis() {
        String word = "transformaçõeseternas";
        assertEquals(21, word.length());
        String fit = LabelFit.cut(word, 40, SIX_PX);
        assertTrue(fit.endsWith("\u2026"), fit);
        assertTrue(SIX_PX.applyAsInt(fit) <= 40, fit + " is " + SIX_PX.applyAsInt(fit) + " px");
        assertTrue(LabelFit.isCut(LabelFit.wrap(word, 40, 2, SIX_PX)), "a cut label is marked so its caller shows the full-text tooltip");
    }

    @Test
    void shortTextUnchanged() {
        assertEquals("Lua", LabelFit.cut("Lua", 40, SIX_PX));
    }
}
