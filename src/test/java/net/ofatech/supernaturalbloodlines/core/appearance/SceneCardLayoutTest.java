package net.ofatech.supernaturalbloodlines.core.appearance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import net.ofatech.supernaturalbloodlines.core.appearance.PreviewPlacement.Box;
import org.junit.jupiter.api.Test;

class SceneCardLayoutTest {
    @Test
    void fitFillsTheTighterSideOfTheSlot() {
        // 1.8 tall player in a 100x120 slot: height-bound with headroom, 120*0.8/(1.8*1.2) = 44
        assertEquals(new SceneCardLayout.Fit(44, 0f), SceneCardLayout.fit(100, 120, 0.6f, 1.8f, 1.8f));
        // a 1.4 wide, 0.9 tall beast in a 60x120 slot: width-bound, 60*0.8/1.4 = 34
        assertEquals(34, SceneCardLayout.fit(60, 120, 1.4f, 0.9f, 1.8f).scale());
    }

    @Test
    void wholePlayerFitsANarrowCard() {
        // the race card's slot is narrow and tall (owner 2026-12-11: arms and horns were cut): arms span 0.55 of the height, so 1.8 tall is drawn 0.99 wide
        SceneCardLayout.Fit f = SceneCardLayout.fit(90, 300, 0.6f, 1.8f, 1.8f);
        assertEquals(72, f.scale());
        assertTrue(f.scale() * 1.8f * 0.55f <= 90 && f.scale() * 1.8f * 1.2f <= 300);
    }

    @Test
    void fitCentresTheShownBoxNotTheDrawnPlayer() {
        // the entity handed over is 1.8 tall (centre 0.9); a 0.6 tall model must be centred at 0.3, i.e. offset -0.6
        assertEquals(-0.6f, SceneCardLayout.fit(100, 100, 0.5f, 0.6f, 1.8f).yOffset(), 1e-6f);
        assertEquals(0.8f, SceneCardLayout.fit(100, 100, 0.5f, 3.4f, 1.8f).yOffset(), 1e-6f);
    }

    @Test
    void fitSurvivesDegenerateBoxes() {
        SceneCardLayout.Fit f = SceneCardLayout.fit(0, 0, 0f, 0f, 1.8f);
        assertEquals(4, f.scale());
    }

    @Test
    void panelOfTheOpenCardMatchesTheCarouselMath() {
        // 640x360: card w = min(640*0.34, 360*0.52) = 187.2, h = 303.264; x0 = 320 - 93.6, y0 = 180 - 151.632
        Box panel = SceneCardLayout.modelPanel(640, 360, 0f, 5).orElseThrow();
        float w = 187.2f;
        float pad = w * 0.055f;
        assertEquals((int) (320 - w / 2 + pad), panel.x());
        assertEquals((int) (180 - w * 1.62f / 2 + pad + 14), panel.y());
        assertEquals((int) (w * 0.4f), panel.w(), 1);
        assertTrue(panel.h() > 150, "the panel is tall: " + panel);
    }

    @Test
    void thePanelFollowsTheCardWhileItSlides() {
        Box rest = SceneCardLayout.modelPanel(640, 360, 2f, 5).orElseThrow();
        Box sliding = SceneCardLayout.modelPanel(640, 360, 2.25f, 5).orElseThrow();
        assertTrue(sliding.x() < rest.x(), "position past the card moves it left");
        assertEquals(rest.y(), sliding.y());
    }

    @Test
    void noOpenCardBetweenTwoRaces() {
        assertEquals(Optional.empty(), SceneCardLayout.modelPanel(640, 360, 1.5f, 5));
        assertEquals(Optional.empty(), SceneCardLayout.modelPanel(640, 360, 0f, 0));
    }

    @Test
    void focusedIndexIsTheNearestRaceAndStaysInTheList() {
        assertEquals(2, SceneCardLayout.focused(2.2f, 5));
        assertEquals(3, SceneCardLayout.focused(2.8f, 5));
        assertEquals(0, SceneCardLayout.focused(-0.3f, 5));
        assertEquals(4, SceneCardLayout.focused(4.4f, 5));
        assertEquals(-1, SceneCardLayout.focused(1.5f, 0));
    }

    @Test
    void oneShotTakesThePanelTwoShotsShareIt() {
        Box panel = new Box(100, 50, 70, 240);
        assertEquals(List.of(panel), SceneCardLayout.split(panel, 1));
        List<Box> two = SceneCardLayout.split(panel, 2);
        assertEquals(2, two.size());
        Box main = two.get(0);
        Box small = two.get(1);
        assertTrue(main.h() > small.h(), "the true form is the big one");
        assertTrue(main.y() + main.h() <= small.y(), "they do not overlap");
        assertTrue(small.y() + small.h() <= panel.y() + panel.h() && main.y() >= panel.y());
        assertEquals(List.of(), SceneCardLayout.split(panel, 0));
    }

    @Test
    void thePanelStaysOnScreenAtEveryWindowAndScale() {
        int[][] windows = {{854, 480}, {1920, 1080}, {1280, 720}, {2560, 1440}};
        for (int[] win : windows) {
            for (int scale = 1; scale <= 4; scale++) {
                int sw = (int) Math.ceil(win[0] / (double) scale);
                int sh = (int) Math.ceil(win[1] / (double) scale);
                Box p = SceneCardLayout.modelPanel(sw, sh, 3f, 7).orElseThrow();
                assertTrue(p.x() >= 0 && p.y() >= 0 && p.x() + p.w() <= sw && p.y() + p.h() <= sh, "off screen at " + sw + "x" + sh + ": " + p);
            }
        }
    }
}
