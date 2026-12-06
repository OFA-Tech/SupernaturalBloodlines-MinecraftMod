package net.ofatech.supernaturalbloodlines.core.appearance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import net.ofatech.supernaturalbloodlines.core.appearance.PreviewPlacement.Box;
import org.junit.jupiter.api.Test;

class PreviewPlacementTest {
    private static boolean overlaps(Box a, Box b) {
        return a.x() < b.x() + b.w() && b.x() < a.x() + a.w() && a.y() < b.y() + b.h() && b.y() < a.y() + a.h();
    }

    @Test
    void usesTheRightWhenItFits() {
        Box box = PreviewPlacement.place(854, 480, 100, 40, 200, 200, 110, 120).orElseThrow();
        assertEquals(100 + 200 + PreviewPlacement.GAP, box.x());
        assertEquals(40, box.y());
    }

    @Test
    void fallsBackToLeftThenBelow() {
        Box left = PreviewPlacement.place(320, 240, 130, 20, 190, 200, 110, 100).orElseThrow();
        assertEquals(130 - PreviewPlacement.GAP - 110, left.x());
        Box below = PreviewPlacement.place(320, 400, 20, 20, 280, 180, 150, 100).orElseThrow();
        assertTrue(below.y() >= 20 + 180);
    }

    @Test
    void drawsNothingWhenThereIsNoRoom() {
        assertEquals(Optional.empty(), PreviewPlacement.place(200, 150, 5, 5, 190, 140, 110, 100));
    }

    @Test
    void neverOverlaps() {
        int[][] guiScreens = {{176, 166}, {200, 180}, {227, 200}, {256, 190}, {300, 200}};
        int[][] windows = {{854, 480}, {1920, 1080}, {1280, 720}, {640, 360}, {2560, 1440}};
        int checked = 0;
        for (int[] w : windows) {
            for (int scale = 1; scale <= 4; scale++) {
                int sw = (int) Math.ceil(w[0] / (double) scale);
                int sh = (int) Math.ceil(w[1] / (double) scale);
                for (int[] img : guiScreens) {
                    int left = (sw - img[0]) / 2;
                    int top = (sh - img[1]) / 2;
                    Optional<Box> box = PreviewPlacement.place(sw, sh, left, top, img[0], img[1], 120, 110);
                    if (box.isPresent()) {
                        Box b = box.get();
                        checked++;
                        assertTrue(!overlaps(b, new Box(left, top, img[0], img[1])), "overlaps at " + sw + "x" + sh + " image " + img[0] + "x" + img[1] + " box " + b);
                        assertTrue(b.x() >= 0 && b.y() >= 0 && b.x() + b.w() <= sw && b.y() + b.h() <= sh, "off screen: " + b);
                    }
                }
            }
        }
        assertTrue(checked > 20, "the sweep placed almost nothing: " + checked);
    }
}
