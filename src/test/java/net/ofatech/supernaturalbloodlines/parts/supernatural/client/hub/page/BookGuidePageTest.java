package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BookGuidePageTest {
    @Test
    void contentsRowsTileAndKeepTheirHighlightRuleAndRingOffTheirNeighbours() {
        int font = 9; // a line of text: 8 px glyphs and a descender
        for (int y = 40; y < 40 + 5 * BookGuidePage.ROW; y += BookGuidePage.ROW) {
            var band = BookGuidePage.row(0, y, 100);
            var next = BookGuidePage.row(0, y + BookGuidePage.ROW, 100);
            assertEquals(band.bottom(), next.y(), "the highlight of one row ends where the next begins");
            assertTrue(band.y() < y && y + font <= band.bottom(), "the row's own text is inside its band");
            int rule = BookGuidePage.ruleY(y);
            assertTrue(rule >= band.y() && rule + 1 <= y, "the group rule is inside the band, above its text");
            assertTrue(rule >= y - BookGuidePage.ROW + font, "and below the text of the row above");
            var ring = BookGuidePage.ring(band);
            int out = net.ofatech.supernaturalbloodlines.shared.hub.kit.client.UiKit.FOCUS_OUT;
            assertTrue(ring.y() - out >= band.y() && ring.bottom() + out <= next.y(), "the focus ring stays in its row");
            assertTrue(ring.h() > 0, "and still has a box to frame");
        }
    }

    @Test
    void aChapterWithALinkEndsBelowItsTextSoItsScrollingKnowsHowLongItIs() {
        for (int end : new int[] {0, 100, 383, 1294}) {
            assertEquals(end + 18, BookGuidePage.afterLink(end));
        }
    }

    @Test
    void aSkillsDescriptionKeyIsItsIdInLowerCaseUnderSkillDescAndTheRoarHasOne() throws Exception {
        assertEquals("supernaturalbloodlines.hub.skill_desc.s-wol-11", PageKit.skillDescKey("S-WOL-11"));
        assertEquals("supernaturalbloodlines.hub.skill_desc.s-vam-3", PageKit.skillDescKey("s-vam-3"));
        try (var in = new java.io.InputStreamReader(BookGuidePageTest.class.getResourceAsStream("/assets/supernaturalbloodlines/lang/en_us.json"), java.nio.charset.StandardCharsets.UTF_8)) {
            var lang = com.google.gson.JsonParser.parseReader(in).getAsJsonObject();
            assertTrue(lang.has(PageKit.skillDescKey("S-WOL-11")), "the Roar has no description on the Skills page");
        }
    }

    @Test
    void onlyTheOpenChapterSaysSoAndNoRowRepeatsAPageNumber() throws Exception {
        // (row, open chapter, whether the row says it is the one being read)
        int[][] table = {{0, 0, 1}, {2, 2, 1}, {5, 5, 1}, {0, 1, 0}, {1, 0, 0}, {3, 2, 0}, {2, 3, 0}, {4, 0, 0}, {0, 4, 0}};
        for (int[] c : table) {
            assertEquals(c[2] == 1, BookGuidePage.marksOpen(c[0], c[1]), "row " + c[0] + " with chapter " + c[1] + " open");
        }
        try (var in = new java.io.InputStreamReader(BookGuidePageTest.class.getResourceAsStream("/assets/supernaturalbloodlines/lang/en_us.json"), java.nio.charset.StandardCharsets.UTF_8)) {
            var lang = com.google.gson.JsonParser.parseReader(in).getAsJsonObject();
            assertTrue(lang.has("supernaturalbloodlines.hub.book.guide.reading"));
            assertTrue(!lang.has("supernaturalbloodlines.hub.book.guide.page"), "the same page number on every row is gone");
        }
    }

    @Test
    void theContentsNumbersItsChaptersInRoman() {
        assertEquals("I", BookGuidePage.roman(1));
        assertEquals("IV", BookGuidePage.roman(4));
        assertEquals("VIII", BookGuidePage.roman(8));
        assertEquals("IX", BookGuidePage.roman(9));
        assertEquals("X", BookGuidePage.roman(10));
        assertEquals("XII", BookGuidePage.roman(12));
        assertEquals("XLIX", BookGuidePage.roman(49));
    }

    @Test
    void romanLower() {
        assertEquals("iv", GuideCodex.roman(4, true));
        assertEquals("IV", GuideCodex.roman(4, false));
    }
}
