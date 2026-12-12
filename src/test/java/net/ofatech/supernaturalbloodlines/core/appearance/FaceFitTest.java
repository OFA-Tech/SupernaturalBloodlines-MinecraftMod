package net.ofatech.supernaturalbloodlines.core.appearance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.List;
import net.ofatech.supernaturalbloodlines.core.raceform.FaceMap;
import org.junit.jupiter.api.Test;

class FaceFitTest {
    private static final FaceMap STEVE = FaceMap.STEVE;

    @Test
    void autoIsTheDefaultAndChangesNothing() {
        assertTrue(FaceFit.AUTO.isAuto());
        assertEquals(STEVE, STEVE.fitted(FaceFit.AUTO));
    }

    @Test
    void numbersAreCleanedToSmallInts() {
        FaceFit f = new FaceFit(99, -99, 7, 50, -50, 9, -9, 40).sanitized();
        assertEquals(new FaceFit(3, -3, 2, 3, -3, 3, -3, 3), f);
        assertEquals(new FaceFit(0, 0, 0, 0, 0, 0, 0, 0), new FaceFit(0, 0, -4, 0, 0, 0, 0, 0).sanitized(), "a negative width is auto");
        assertFalse(f.isAuto());
    }

    @Test
    void theEyeRowMovesBothEyesAndKeepsWhichPixelIsWhich() {
        FaceMap m = STEVE.fitted(new FaceFit(1, 0, 0, 0, 0, 0, 0, 0));
        assertEquals(5, m.eyes().row());
        assertEquals(1, m.eyes().leftX());
        assertEquals(1, m.eyes().leftSclera());
        assertEquals(2, m.eyes().leftIris());
        assertEquals(1, STEVE.fitted(new FaceFit(-3, 0, 0, 0, 0, 0, 0, 0)).eyes().row(), "three rows up from row 4");
        assertEquals(7, STEVE.fitted(new FaceFit(3, 0, 0, 0, 0, 0, 0, 0)).eyes().row());
    }

    /** A face with one-pixel dark eyes on row 4, built here because the test faces of the raceform package are not visible. */
    private static FaceMap onePixelEyes() {
        int skin = 0xFFC69679;
        int hair = 0xFF3C281E;
        int dark = 0xFF1E1E1E;
        int[] face = new int[64];
        for (int i = 0; i < 64; i++) {
            face[i] = i < 16 ? hair : skin;
        }
        face[4 * 8 + 2] = dark;
        face[4 * 8 + 5] = dark;
        return FaceMap.of(face, null);
    }

    @Test
    void theGapMovesTheEyesApartOrTogetherAndStopsAtTheEdge() {
        FaceMap apart = STEVE.fitted(new FaceFit(0, 1, 0, 0, 0, 0, 0, 0));
        assertEquals(0, apart.eyes().leftX());
        assertEquals(6, apart.eyes().rightX());
        assertEquals(1, apart.eyes().leftIris(), "the iris moves with its eye");
        assertEquals(6, apart.eyes().rightIris());
        FaceMap together = STEVE.fitted(new FaceFit(0, -1, 0, 0, 0, 0, 0, 0));
        assertEquals(2, together.eyes().leftX());
        assertEquals(4, together.eyes().rightX());
        FaceMap edge = STEVE.fitted(new FaceFit(0, 3, 0, 0, 0, 0, 0, 0));
        assertEquals(0, edge.eyes().leftX());
        assertEquals(6, edge.eyes().rightX());
        assertEquals(1, edge.eyes().leftIris(), "an eye pushed against the edge is not torn in two");
        FaceMap closed = STEVE.fitted(new FaceFit(0, -3, 0, 0, 0, 0, 0, 0));
        assertTrue(closed.eyes().leftX() + 1 < closed.eyes().rightX(), "the eyes never run into each other");
    }

    @Test
    void eachEyeMovesOnItsOwn() {
        FaceMap m = STEVE.fitted(new FaceFit(0, 0, 0, 1, -1, 0, 0, 0));
        assertEquals(2, m.eyes().leftX());
        assertEquals(4, m.eyes().rightX());
        assertEquals(3, m.eyes().leftIris());
        assertEquals(4, m.eyes().rightIris());
        assertEquals(5, m.eyes().rightSclera());
    }

    @Test
    void theWidthIsForcedToOneOrTwoPixels() {
        FaceMap one = STEVE.fitted(new FaceFit(0, 0, 1, 0, 0, 0, 0, 0));
        assertEquals(1, one.eyes().width());
        assertEquals(-1, one.eyes().leftSclera());
        assertEquals(-1, one.eyes().rightSclera());
        assertEquals(2, one.eyes().leftIris(), "the iris stays on the inner pixel");
        assertEquals(5, one.eyes().rightIris());
        assertEquals(1, onePixelEyes().eyes().width());
        FaceMap wide = onePixelEyes().fitted(new FaceFit(0, 0, 2, 0, 0, 0, 0, 0));
        assertEquals(2, wide.eyes().width());
        assertEquals(1, wide.eyes().leftSclera());
        assertEquals(2, wide.eyes().leftIris());
        assertEquals(5, wide.eyes().rightIris());
        assertEquals(6, wide.eyes().rightSclera());
    }

    @Test
    void theMouthAndTheHairLineMoveAndStayOnTheFace() {
        FaceMap m = STEVE.fitted(new FaceFit(0, 0, 0, 0, 0, 1, 2, 2));
        assertEquals(7, m.mouth().row());
        assertEquals(5, m.mouth().x0());
        assertEquals(6, m.mouth().x1());
        assertEquals(1, m.hairLine(), "the fallback map has no hair: -1 + 2");
        FaceMap far = STEVE.fitted(new FaceFit(0, 0, 0, 0, 0, 3, 3, -3));
        assertEquals(7, far.mouth().row());
        assertEquals(7, far.mouth().x1(), "the mouth ends at the edge of the face, not past it");
        assertEquals(6, far.mouth().x0());
        assertEquals(-1, far.hairLine());
    }

    @Test
    void aFitRoundTripsThroughTheStreamAndTheCodec() {
        FaceFit f = new FaceFit(1, -2, 2, 3, -3, 1, -1, 2);
        ByteBuf buf = Unpooled.buffer();
        FaceFit.STREAM.encode(buf, f);
        assertEquals(11, buf.readableBytes(), "small ints only: eleven bytes");
        assertEquals(f, FaceFit.STREAM.decode(buf));
        assertEquals(f, FaceFit.CODEC.parse(JsonOps.INSTANCE, FaceFit.CODEC.encodeStart(JsonOps.INSTANCE, f).getOrThrow()).getOrThrow());
    }

    @Test
    void whatTheNetworkBringsIsCleaned() {
        ByteBuf buf = Unpooled.buffer();
        for (int i = 0; i < FaceFit.COUNT; i++) {
            buf.writeByte(100);
        }
        assertEquals(new FaceFit(3, 3, 2, 3, 3, 3, 3, 3, 2, 3, 2), FaceFit.STREAM.decode(buf));
        assertEquals(FaceFit.AUTO, FaceFit.CODEC.parse(JsonOps.INSTANCE, JsonOps.INSTANCE.createList(List.<Integer>of().stream().map(JsonOps.INSTANCE::createInt))).getOrThrow(),
                "a short list is auto, mended");
    }

    @Test
    void aFitSavedWithEightNumbersReadsWithAnAutomaticEyeHeight() {
        var old = JsonOps.INSTANCE.createList(List.of(1, -1, 2, 3, -3, 1, -2, 2).stream().map(JsonOps.INSTANCE::createInt));
        assertEquals(new FaceFit(1, -1, 2, 3, -3, 1, -2, 2, 0), FaceFit.CODEC.parse(JsonOps.INSTANCE, old).getOrThrow());
    }

    @Test
    void aFitSavedWithNineNumbersReadsWithAnAutomaticIris() {
        var old = JsonOps.INSTANCE.createList(List.of(1, -1, 2, 3, -3, 1, -2, 2, 1).stream().map(JsonOps.INSTANCE::createInt));
        FaceFit read = FaceFit.CODEC.parse(JsonOps.INSTANCE, old).getOrThrow();
        assertEquals(new FaceFit(1, -1, 2, 3, -3, 1, -2, 2, 1, 0, 0), read);
        assertEquals(0, read.irisSide());
        assertEquals(0, read.irisWidth());
        assertEquals(read, new FaceFit(1, -1, 2, 3, -3, 1, -2, 2, 1), "the nine-number constructor is the same fit");
    }

    @Test
    void theIrisSideIsAutoInnerOuterOrCentreAndTheIrisWidthAutoOneOrTwo() {
        assertEquals(3, new FaceFit(0, 0, 0, 0, 0, 0, 0, 0, 0, 9, 0).sanitized().irisSide());
        assertEquals(0, new FaceFit(0, 0, 0, 0, 0, 0, 0, 0, 0, -2, 0).sanitized().irisSide());
        assertEquals(2, new FaceFit(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 9).sanitized().irisWidth());
        assertEquals(FaceFit.IRIS_OUTER, FaceFit.AUTO.with(FaceFit.IRIS_SIDE, 2).value(FaceFit.IRIS_SIDE));
        assertEquals(1, FaceFit.AUTO.with(FaceFit.IRIS_WIDTH, 1).value(FaceFit.IRIS_WIDTH));
        assertFalse(FaceFit.AUTO.with(FaceFit.IRIS_SIDE, 1).isAuto());
    }

    @Test
    void theEyeHeightIsOneOrTwoRowsOrAutomatic() {
        assertEquals(2, new FaceFit(0, 0, 0, 0, 0, 0, 0, 0, 9).sanitized().eyeHeight());
        assertEquals(0, new FaceFit(0, 0, 0, 0, 0, 0, 0, 0, -1).sanitized().eyeHeight());
        assertEquals(2, FaceFit.AUTO.with(FaceFit.HEIGHT, 2).value(FaceFit.HEIGHT));
        assertFalse(FaceFit.AUTO.with(FaceFit.HEIGHT, 1).isAuto());
        assertEquals(1, STEVE.eyes().height());
        assertEquals(2, STEVE.fitted(FaceFit.AUTO.with(FaceFit.HEIGHT, 2)).eyes().height());
        assertEquals(1, STEVE.fitted(FaceFit.AUTO.with(FaceFit.HEIGHT, 1)).eyes().height());
        assertEquals(6, STEVE.fitted(new FaceFit(3, 0, 0, 0, 0, 0, 0, 0, 2)).eyes().row(), "two rows tall do not run off the bottom of the face");
    }
}
