package net.ofatech.supernaturalbloodlines.core.raceform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.ofatech.supernaturalbloodlines.core.appearance.ShowLooks;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.pieces.GeometryModels;
import org.junit.jupiter.api.Test;

/** The box of each body of ours as drawn (#1815): its span and height inside, at most a fifth bigger, the eyes inside. */
class DrawnDimsTest {
    private static final float TOLERANCE = 1.2f;

    @Test
    void everyBodysBoxHoldsWhatIsDrawnAndIsNotMuchBigger() {
        for (String name : PieceNames.MODELS) {
            Geometry g = GeometryModels.load("models", name);
            float[] b = g.bounds();
            float k = g.scale() / 16f;
            float span = (b[1] - b[0]) * k, length = (b[5] - b[4]) * k, top = (24f - b[2]) * k;
            Dims d = DrawnDims.of(g, 1f);
            assertTrue(d.width() >= span - 1e-4f, name + ": " + d + " is narrower than its span " + span);
            // the head and tail may reach past the box front and back (#1831): the length only bounds it from above
            assertTrue(d.width() <= TOLERANCE * Math.max(span, length), name + ": " + d + " is wider than " + span + " x " + length);
            assertEquals(top, d.height(), 1e-4f, name + " height");
            assertTrue(d.eye() > 0f && d.eye() <= d.height(), name + ": eyes " + d.eye());
        }
    }

    @Test
    void aBodyAtTheRacesScaleGrowsWithIt() {
        Geometry g = GeometryModels.load("models", "dragon");
        Dims one = DrawnDims.of(g, 1f), big = DrawnDims.of(g, 1.3f);
        assertEquals(one.width() * 1.3f, big.width(), 1e-4f);
        assertEquals(one.height() * 1.3f, big.height(), 1e-4f);
        assertEquals(one.eye() * 1.3f, big.eye(), 1e-4f);
    }

    /** The rule gives the drake's ruled box (#1831): its wingspan, the top of its wings, its eyes. */
    @Test
    void theRuleGivesTheDrakesBox() {
        Dims d = DrawnDims.of(GeometryModels.load("models", "storm_drake"), 1f);
        assertEquals(ShowLooks.DRAKE_DIMS.width(), d.width(), 0.1f);
        assertEquals(ShowLooks.DRAKE_DIMS.height(), d.height(), 0.1f);
        assertEquals(ShowLooks.DRAKE_DIMS.eye(), d.eye(), 0.1f);
    }

    /** A wolf is long: its box is its body's length without head, neck and tail, not its narrow shoulders and not nose to tail tip. */
    @Test
    void aLongBodyIsAsWideAsItsTrunkIsLong() {
        Dims d = DrawnDims.of(GeometryModels.load("models", "wolf_fang_black"), 1f);
        assertTrue(d.width() > 1.2f && d.width() < 1.5f, "a wolf's box is " + d);
    }

    @Test
    void aSlimeBodyIsASmallBox() {
        for (String name : PieceNames.BODY_VARIANTS.get("slime")) {
            Dims d = DrawnDims.of(GeometryModels.load("models", name), 1f);
            assertTrue(d.width() < 0.4f && d.height() < 0.3f, name + " is " + d);
        }
    }
}
