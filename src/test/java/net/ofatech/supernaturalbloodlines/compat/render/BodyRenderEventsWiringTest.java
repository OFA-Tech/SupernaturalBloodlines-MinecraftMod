package net.ofatech.supernaturalbloodlines.compat.render;

import static org.junit.jupiter.api.Assertions.assertTrue;

import net.ofatech.supernaturalbloodlines.SourceTree;
import org.junit.jupiter.api.Test;

/**
 * The wiring the render events do is in the order the pose needs it: the paddles are read before the body is drawn, the seat is taken before the draw and put
 * back after, and the gauntlet is drawn on the copy's arm after the draw (so the arm is posed) and only for a copy that has one. A reordering that breaks the
 * pose fails here rather than in game.
 */
class BodyRenderEventsWiringTest {
    private static final String EVENTS = "src/main/java/net/ofatech/supernaturalbloodlines/parts/raceforms/client/body/BodyRenderEvents.java";

    @Test
    void thePaddlesAreReadBeforeTheBodyIsDrawn() {
        String src = SourceTree.read(EVENTS);
        int read = src.indexOf("BoatPaddles.read(");
        int draw = src.indexOf("getEntityRenderDispatcher().render(copy");
        assertTrue(read > 0, "the boat paddles are read in onRender");
        assertTrue(read < draw, "the paddles are read before the copy is drawn");
    }

    @Test
    void theSeatIsTakenBeforeTheDrawAndPutBackAfter() {
        String src = SourceTree.read(EVENTS);
        int take = src.indexOf("BoatSeatPose.take(");
        int draw = src.indexOf("getEntityRenderDispatcher().render(copy");
        int restore = src.indexOf("BoatSeatPose.restore(");
        assertTrue(take > 0, "the seat is taken in onRender");
        assertTrue(take < draw, "the seat is taken before the copy is drawn");
        assertTrue(restore > draw, "the seat is put back after the copy is drawn");
    }

    @Test
    void theGauntletIsDrawnOnTheCopyAfterTheDraw() {
        String src = SourceTree.read(EVENTS);
        int draw = src.indexOf("getEntityRenderDispatcher().render(copy");
        int gauntlet = src.indexOf("GauntletOnBody.draw(");
        assertTrue(gauntlet > 0, "the gauntlet is drawn on the copy in onRender");
        assertTrue(gauntlet > draw, "the gauntlet is drawn after the copy, so its arm part is posed");
    }
}