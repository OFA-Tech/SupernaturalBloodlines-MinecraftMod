package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubPageView;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubScreen;
import net.ofatech.supernaturalbloodlines.shared.hub.Rect;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.client.UiKit;

/** The Grimoire's Guide. */
public final class BookGuidePage implements HubPageView {
    private final GuidePage plain = new GuidePage();

    static boolean marksOpen(int row, int open) {
        return row == open;
    }

    /** Where the chapter ends once the link to the Bloodline page is drawn under it: always lower than where its text ended. */
    static int afterLink(int textEnd) {
        return textEnd + 6 + 12;
    }

    /** A row: the text 9 px tall from its y, with 3 px of air above it (where a group's rule goes) and 2 under it. Rows tile, so nothing of one is drawn over the next. */
    static final int ROW = 14;
    static final int ROW_ABOVE = 3;

    /** The band of the row whose text stands at {@code y}: its highlight, its target and its focus ring, all inside it. */
    static Rect row(int x, int y, int w) {
        return new Rect(x - 1, y - ROW_ABOVE, w + 2, ROW);
    }

    /** The box given to the focus ring of a row: the band less the ring's reach, so the ring stays inside the row and never crosses its neighbours. */
    static Rect ring(Rect band) {
        int out = UiKit.FOCUS_OUT;
        return new Rect(band.x() + out, band.y() + out, band.w() - 2 * out, band.h() - 2 * out);
    }

    /** The y of the rule over a row that starts a group: the band's top pixel, clear of the text under it and of the row above. */
    static int ruleY(int y) {
        return y - ROW_ABOVE;
    }

    static String roman(int n) {
        int[] v = {10, 9, 5, 4, 1};
        String[] s = {"X", "IX", "V", "IV", "I"};
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < v.length; i++) {
            while (n >= v[i]) {
                out.append(s[i]);
                n -= v[i];
            }
        }
        return out.toString();
    }

    @Override
    public void render(HubScreen.Frame f) {
        plain.render(f);
    }

    @Override
    public boolean keyPressed(int key, int modifiers) {
        return GuideCodex.keyPressed(key, modifiers);
    }

    @Override
    public boolean typing() {
        return GuideCodex.typing();
    }

    @Override
    public boolean charTyped(char c, int modifiers) {
        return GuideCodex.charTyped(c);
    }
}