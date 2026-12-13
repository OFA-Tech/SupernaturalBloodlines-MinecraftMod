package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.theme;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.ofatech.supernaturalbloodlines.shared.hub.HubLayout;
import net.ofatech.supernaturalbloodlines.shared.hub.HubPage;
import net.ofatech.supernaturalbloodlines.shared.hub.NavGroups;
import net.ofatech.supernaturalbloodlines.shared.hub.Rect;

/**
 * The Blood Moon's geometry for a screen of {@code width x height} GUI pixels: a round icon rail down the left (a label flag shows beside the
 * chosen one when there is room), the page title top left, the points and the look button and the close
 * mark top right, a stage in the middle for the moon, a card column on the right ({@link #RIGHT}) that Path and Pack use, two full height cards
 * ({@link HubLayout#MAIN} and {@link HubLayout#SIDE}) for the list pages, and a floating detail bar along the bottom ({@link Chrome#detail}).
 * Pure.
 */
public final class BloodMoonLayout {
    public static final String MOON = "moon";
    public static final String RIGHT = "right";
    /** The card column on the left of the stage, as wide as {@link #RIGHT}, down to the foot of the screen: the Appearance gallery's list (it has no floating bar). */
    public static final String LEFT = "left";
    /** {@link #RIGHT} down to the foot of the screen: the Appearance gallery's tiles, which keep their Apply row in the card instead of the floating bar. */
    public static final String RIGHT_TALL = "rightTall";
    public static final String FULL = "full";
    public static final String HEAD = "head";
    static final int RAIL = 22;
    static final int EDGE = 6;
    static final int TOP = 40;
    static final int GAP = 6;
    static final int BAR_H = 38;
    /** Below this many GUI pixels a rail button's label flag would sit on the content, so it is left out. */
    static final int FLAG_MIN_WIDTH = 560;

    /** The most the moon or its glow may measure from the middle: a 4K window at GUI scale 1 would otherwise bake a picture of thousands of pixels square. */
    public static final int MAX_MOON_RADIUS = 400;

    /** The glow behind the stage: as wide as the stage allows, never more than {@link #MAX_MOON_RADIUS}. */
    public static int glowRadius(Rect stage) {
        return Math.min(MAX_MOON_RADIUS, Math.min(stage.w() / 2, stage.h() * 3 / 4));
    }

    /** The moon disc in {@code area}: what fits less a margin, at least 12, never more than {@link #MAX_MOON_RADIUS}. */
    public static int moonRadius(Rect area) {
        return Math.min(MAX_MOON_RADIUS, Math.max(12, Math.min(area.w(), area.h()) / 2 - 8));
    }

    private BloodMoonLayout() {
    }

    /** The pixels of one gap unit between nav groups; a divider line is drawn in the middle of it. */
    static final int GROUP_GAP = 5;

    public static HubLayout of(int width, int height, int tabs) {
        return of(width, height, NavGroups.noGaps(tabs), List.of());
    }

    public static HubLayout of(int width, int height, List<HubPage> pages) {
        return of(width, height, NavGroups.gaps(pages), NavGroups.headings(pages));
    }

    private static HubLayout of(int width, int height, int[] gaps, List<NavGroups.Heading> headings) {
        int tabs = gaps.length;
        Rect screen = new Rect(0, 0, width, height);
        int step = Math.min(28, tabs <= 1 ? 28 : (height - TOP - EDGE - RAIL - NavGroups.total(gaps) * GROUP_GAP) / (tabs - 1));
        List<Rect> rail = new ArrayList<>();
        int size = Math.max(14, Math.min(RAIL, step - 1)); // ten buttons on the smallest GUI shrink a little instead of overlapping
        int shift = 0;
        for (int i = 0; i < tabs; i++) {
            shift += gaps[i] * GROUP_GAP;
            rail.add(new Rect(EDGE, TOP + i * step + shift, size, size));
        }
        List<Rect> dividers = new ArrayList<>();
        for (NavGroups.Heading h : headings) {
            Rect below = rail.get(h.tab());
            // the divider sits in the gap above the first button of its group
            dividers.add(new Rect(below.x() + 3, below.y() - (gaps[h.tab()] * GROUP_GAP + 2) / 2 - 1, Math.max(4, below.w() - 6), 1));
        }
        Rect close = new Rect(width - EDGE - 14, EDGE + 4, 14, 14);
        Rect themeButton = new Rect(close.x() - 6 - RAIL, EDGE, RAIL, RAIL);
        Rect counters = new Rect(themeButton.x() - 8 - 118, EDGE + 7, 118, 10);
        int left = EDGE + RAIL + 12 + (width >= FLAG_MIN_WIDTH ? 40 : 0); // wide screens leave room for the label flag of the chosen button
        int right = width - EDGE - RAIL - 12;
        Rect head = new Rect(left, EDGE, Math.max(60, counters.x() - left - 8), 30);
        Rect bar = new Rect(left + 8, height - EDGE - BAR_H, right - left - 16, BAR_H);
        int stageTop = EDGE + 30;
        Rect stage = new Rect(left, stageTop, right - left, bar.y() - GAP - stageTop);
        int colW = Math.min(176, (right - left) * 36 / 100);
        Rect col = new Rect(right - colW, stageTop + 2, colW, stage.h() - 2);
        Rect leftCol = new Rect(left, stageTop + 2, colW, height - EDGE - stageTop - 2);
        Rect rightTall = new Rect(right - colW, stageTop + 2, colW, height - EDGE - stageTop - 2);
        int half = (right - left - GAP) / 2;
        int fullTop = stageTop + 2;
        int fullH = height - EDGE - fullTop;
        Rect main = new Rect(left, fullTop, half, fullH).inset(5);
        Rect side = new Rect(left + half + GAP, fullTop, right - left - half - GAP, fullH).inset(5);
        return new HubLayout(screen, Map.of(MOON, stage, FULL, new Rect(left, fullTop, right - left, bar.y() - GAP - fullTop), RIGHT, col.inset(5), RIGHT_TALL, rightTall.inset(5), LEFT, leftCol.inset(5), HEAD, head, HubLayout.MAIN, main, HubLayout.SIDE, side), rail,
                new HubLayout.Chrome(themeButton, close, stage, counters, bar), dividers);
    }

    /**
     * How many pixels of a card (a region grown by 5) run under the floating bar at the bottom: the card ends {@link #GAP} above the bar, and a page whose
     * list would run down there keeps that much out of its content.
     */
    public static int cardCut(Rect region, Rect bar) {
        // a bar beside the region (Tensura's pane) or above it is not under it
        if (bar == null || bar.y() <= region.y() || bar.x() >= region.right() || bar.right() <= region.x()) {
            return 0;
        }
        return Math.max(0, region.bottom() + 5 - (bar.y() - GAP));
    }

    /** The card behind a content region. */
    static Rect card(Rect region) {
        return region.inset(-5);
    }
}
