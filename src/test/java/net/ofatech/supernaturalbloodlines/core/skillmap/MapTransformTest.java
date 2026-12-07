package net.ofatech.supernaturalbloodlines.core.skillmap;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MapTransformTest {
    @Test
    void zoomClampsAtBothEnds() {
        MapTransform t = new MapTransform(400, 300);
        for (int i = 0; i < 100; i++) {
            t.zoomAt(200, 150, 1);
        }
        assertEquals(2.0, t.zoom(), 1e-9);
        for (int i = 0; i < 200; i++) {
            t.zoomAt(200, 150, -1);
        }
        assertEquals(MapTransform.MIN_ZOOM, t.zoom(), 1e-9);
    }

    @Test
    void theWorldPointUnderTheCursorStaysThere() {
        MapTransform t = new MapTransform(400, 300);
        t.panBy(30, -20);
        double wx = t.toWorldX(123), wy = t.toWorldY(77);
        t.zoomAt(123, 77, 3);
        assertEquals(wx, t.toWorldX(123), 1e-9);
        assertEquals(wy, t.toWorldY(77), 1e-9);
    }

    @Test
    void worldAndScreenRoundTrip() {
        MapTransform t = new MapTransform(640, 480);
        t.zoomAt(10, 10, 2);
        t.panBy(5, 9);
        assertEquals(3.5, t.toWorldX(t.toScreenX(3.5)), 1e-9);
        assertEquals(-8.25, t.toWorldY(t.toScreenY(-8.25)), 1e-9);
    }

    @Test
    void centerOnPutsThePointInTheMiddleOfTheView() {
        MapTransform t = new MapTransform(400, 300);
        t.centerOn(12, -7);
        assertEquals(200, t.toScreenX(12), 1e-9);
        assertEquals(150, t.toScreenY(-7), 1e-9);
    }

    @Test
    void visibleCullsOutsideTheView() {
        MapTransform t = new MapTransform(400, 300);
        assertTrue(t.visible(0, 0, 0));
        assertFalse(t.visible(1000, 0, 1));
        assertTrue(t.visible(200 / 56.0 + 0.5, 0, 1));
    }

    @Test
    void aRememberedCameraComesBack() {
        MapTransform a = new MapTransform(400, 300);
        a.zoomAt(50, 60, 4);
        a.panBy(17, -3);
        MapTransform b = new MapTransform(400, 300);
        b.restore(a.zoom(), a.panX(), a.panY());
        assertEquals(a.toScreenX(2.5), b.toScreenX(2.5), 1e-9);
        b.restore(99, 0, 0);
        assertEquals(2.0, b.zoom(), 1e-9);
    }

    @Test
    void aResizeKeepsTheCentre() {
        MapTransform t = new MapTransform(400, 300);
        t.centerOn(5, 5);
        t.resize(800, 600);
        assertEquals(400, t.toScreenX(5), 1e-9);
    }
}
