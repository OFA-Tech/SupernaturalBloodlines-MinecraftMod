package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.ofatech.supernaturalbloodlines.SourceTree;
import org.junit.jupiter.api.Test;

/** The page is two pages of the book: the text on the left, the badges on the right. The client classes are not on the test classpath, so this reads the source. */
class OtherModsPageSourceTest {
    private static final String PAGE = "src/main/java/net/ofatech/supernaturalbloodlines/parts/supernatural/client/hub/page/OtherModsPage.java";

    private static String method(String src, String name) {
        int at = src.indexOf("private static void " + name + "(");
        assertTrue(at > 0, name + " is gone");
        int next = src.indexOf("\n    private static", at + 10);
        return src.substring(at, next < 0 ? src.length() : next);
    }

    @Test
    void theDescriptionIsOnTheLeftPageAndHoldsNoBadge() {
        String left = method(SourceTree.read(PAGE), "describe");
        assertTrue(left.contains("HubLayout.MAIN"), "the description is not drawn in the left page");
        assertFalse(left.contains("HubLayout.SIDE"), "the description reaches into the right page");
        assertFalse(left.contains("OtherModsGrid.cell") || left.contains("f.target("), "a badge is on the left page");
    }

    @Test
    void theBadgesAreOnTheRightPageAndTheTextIsNot() {
        String right = method(SourceTree.read(PAGE), "badges");
        assertTrue(right.contains("HubLayout.SIDE"), "the badges are not drawn in the right page");
        assertFalse(right.contains("HubLayout.MAIN"), "the badges reach into the left page");
        assertTrue(right.contains("OtherModsGrid.cell"), "the badges are not placed by the grid");
        assertFalse(right.contains("PageKit.wrapped"), "running text is on the right page");
    }

    @Test
    void aBadgeKeepsItsTooltipItsFocusAndItsGreyedReason() {
        String src = SourceTree.read(PAGE);
        String badge = method(src, "badge");
        assertTrue(badge.contains("f.target(id, cell, tip,"), "the badge is not a target (tooltip, keyboard focus, narration)");
        assertTrue(badge.contains("b.why()"), "a greyed badge does not say why");
        assertTrue(badge.contains("b.enabled() ? () -> OtherMods.open"), "a greyed badge can open");
        assertTrue(badge.contains("KitDraw.focusRing"), "the focus ring is gone");
        assertFalse(src.contains(".letter()"), "a badge is a letter on a circle again");
    }
}
