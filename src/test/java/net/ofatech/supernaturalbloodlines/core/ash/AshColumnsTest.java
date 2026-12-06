package net.ofatech.supernaturalbloodlines.core.ash;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.ofatech.supernaturalbloodlines.core.ash.AshColumns.Status;
import org.junit.jupiter.api.Test;

class AshColumnsTest {
    /** A square ring of floor cells with its corners at (x0,z0) and (x1,z1), laid at height {@code y}. */
    private static void square(AshColumns ash, int x0, int z0, int x1, int z1, int y) {
        for (int x = x0; x <= x1; x++) {
            ash.add(x, y, z0);
            ash.add(x, y, z1);
        }
        for (int z = z0; z <= z1; z++) {
            ash.add(x0, y, z);
            ash.add(x1, y, z);
        }
    }

    @Test
    void aClosedSquareHoldsItsInsideAndNothingElse() {
        AshColumns ash = new AshColumns();
        square(ash, 0, 0, 6, 6, 64);
        assertEquals(Status.INSIDE, ash.status(3, 3));
        assertEquals(Status.INSIDE, ash.status(1, 5));
        assertEquals(Status.OUTSIDE, ash.status(-1, 3));
        assertEquals(Status.OUTSIDE, ash.status(7, 7));
        assertEquals(Status.ON_LINE, ash.status(0, 3));
    }

    @Test
    void theColumnIsTheSameAtEveryHeight() {
        AshColumns ash = new AshColumns();
        square(ash, 0, 0, 4, 4, 64);
        assertTrue(ash.insideAnyRing(2, 2));
        assertFalse(ash.insideAnyRing(9, 2));
    }

    @Test
    void oneMissingPieceOpensTheRing() {
        AshColumns ash = new AshColumns();
        square(ash, 0, 0, 6, 6, 64);
        assertEquals(Status.INSIDE, ash.status(3, 3));
        ash.remove(6, 64, 3);
        assertEquals(Status.OUTSIDE, ash.status(3, 3));
        ash.add(6, 64, 3);
        assertEquals(Status.INSIDE, ash.status(3, 3));
    }

    @Test
    void aRingJoinedOnlyAtItsCornersIsClosed() {
        AshColumns ash = new AshColumns();
        // a diamond: only diagonal neighbours touch, which still closes (4-neighbour flood fill)
        ash.add(3, 0, 0);
        ash.add(2, 0, 1);
        ash.add(4, 0, 1);
        ash.add(1, 0, 2);
        ash.add(5, 0, 2);
        ash.add(2, 0, 3);
        ash.add(4, 0, 3);
        ash.add(3, 0, 4);
        assertEquals(Status.INSIDE, ash.status(3, 2));
        assertEquals(Status.OUTSIDE, ash.status(0, 0));
    }

    @Test
    void piecesOnWallsAndCeilingsCountAsMuchAsFloorPieces() {
        AshColumns ash = new AshColumns();
        // the same square, but three sides are coats on a wall one block up and one on a ceiling two up
        for (int x = 0; x <= 6; x++) {
            ash.add(x, 64, 0);
            ash.add(x, 66, 6);
        }
        for (int z = 1; z <= 5; z++) {
            ash.add(0, 65, z);
            ash.add(6, 64, z);
        }
        assertEquals(Status.INSIDE, ash.status(3, 3));
    }

    @Test
    void aRingTooBigToBeOneIsOpenGround() {
        AshColumns ash = new AshColumns();
        square(ash, 0, 0, AshColumns.MAX_SPAN + 5, AshColumns.MAX_SPAN + 5, 64);
        assertEquals(Status.OUTSIDE, ash.status(10, 10));
        AshColumns fits = new AshColumns();
        square(fits, 0, 0, AshColumns.MAX_SPAN + 1, AshColumns.MAX_SPAN + 1, 64);
        assertEquals(Status.INSIDE, fits.status(10, 10));
    }

    @Test
    void anOpenLineEnclosesNothing() {
        AshColumns ash = new AshColumns();
        for (int x = 0; x < 10; x++) {
            ash.add(x, 64, 0);
        }
        assertEquals(Status.OUTSIDE, ash.status(5, 1));
        assertEquals(Status.OUTSIDE, ash.status(5, -1));
        assertTrue(ash.anyNear(0, 0, 1));
    }

    @Test
    void nothingIsNearInAnEmptyLevelAndAfterTheLastPieceIsGone() {
        AshColumns ash = new AshColumns();
        assertTrue(ash.isEmpty());
        assertFalse(ash.anyNear(0, 0, 3));
        ash.add(40, 70, 40);
        assertFalse(ash.isEmpty());
        assertTrue(ash.anyNear(2, 2, 1));
        assertFalse(ash.anyNear(10, 10, 1));
        ash.remove(40, 70, 40);
        assertTrue(ash.isEmpty());
        assertFalse(ash.anyNear(2, 2, 1));
    }

    @Test
    void aTwoPieceCellIsRemovedOnlyWhenBothAreGone() {
        AshColumns ash = new AshColumns();
        ash.add(1, 64, 1);
        ash.add(1, 65, 1);
        ash.remove(1, 64, 1);
        assertEquals(Status.ON_LINE, ash.status(1, 1));
        assertTrue(ash.hasCell(1, 65, 1));
        ash.remove(1, 65, 1);
        assertEquals(Status.OUTSIDE, ash.status(1, 1));
    }

    @Test
    void theLineIsTallForAnEntityAboveIt() {
        AshColumns ash = new AshColumns();
        ash.add(5, 64, 5);
        assertTrue(ash.lineAround(5, 5, 64.0, AshColumns.OPEN_HEIGHT));
        assertTrue(ash.lineAround(5, 5, 66.5, AshColumns.OPEN_HEIGHT));
        assertFalse(ash.lineAround(5, 5, 64.0 + AshColumns.OPEN_HEIGHT + 2, AshColumns.OPEN_HEIGHT));
        assertFalse(ash.lineAround(6, 5, 64.0, AshColumns.OPEN_HEIGHT));
    }

    @Test
    void twoRingsAreTwoRegionsAndOpenGroundIsNeitherOfThem() {
        AshColumns ash = new AshColumns();
        square(ash, 0, 0, 4, 4, 64);
        square(ash, 10, 0, 14, 4, 64);
        int a = ash.region(2, 2);
        int b = ash.region(12, 2);
        assertTrue(a > 0 && b > 0 && a != b, a + " " + b);
        assertEquals(a, ash.region(3, 3));
        assertEquals(AshColumns.OPEN_REGION, ash.region(7, 2));
        assertEquals(AshColumns.ON_LINE_REGION, ash.region(0, 0));
    }

    @Test
    void aRingPieceReachesTheWholeHeightAndAnOpenLineOnlyAJump() {
        AshColumns ash = new AshColumns();
        square(ash, 0, 0, 4, 4, 64);
        assertEquals(AshColumns.RING_HEIGHT, ash.reach(0, 2));
        assertEquals(AshColumns.RING_HEIGHT, ash.reach(4, 4));
        ash.add(20, 64, 20);
        ash.add(21, 64, 20);
        assertEquals(AshColumns.OPEN_HEIGHT, ash.reach(20, 20));
        ash.remove(4, 64, 2);
        assertEquals(AshColumns.OPEN_HEIGHT, ash.reach(0, 2));
    }

    @Test
    void theVersionMovesOnlyWhenACellDoes() {
        AshColumns ash = new AshColumns();
        int v = ash.version();
        ash.add(1, 64, 1);
        assertTrue(ash.version() != v);
        v = ash.version();
        ash.add(1, 64, 1);
        ash.region(5, 5);
        assertEquals(v, ash.version());
        ash.remove(1, 64, 1);
        assertTrue(ash.version() != v);
    }

    @Test
    void addingTwiceIsTheSameAsOnce() {
        AshColumns ash = new AshColumns();
        ash.add(1, 64, 1);
        ash.add(1, 64, 1);
        ash.remove(1, 64, 1);
        assertTrue(ash.isEmpty());
    }
}
