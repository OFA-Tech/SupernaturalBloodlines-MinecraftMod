package net.ofatech.supernaturalbloodlines.core.hud;

import java.util.List;
import java.util.OptionalInt;

/**
 * Where the hub's tab in Tensura's menu goes (R729): one step below the lowest Tensura tab, moved down past any other widget in the same column (an addon's
 * mixin adds its own buttons to Tensura's main screen), and absent when no such place fits on the screen. Pure.
 */
public final class TabSlot {
    private static final int GAP = 2;

    private TabSlot() {
    }

    public record Box(int x, int y, int w, int h) {
        public boolean overlaps(int ox, int oy, int ow, int oh) {
            return x < ox + ow && x + w > ox && y < oy + oh && y + h > oy;
        }
    }

    public static OptionalInt nextY(int x, int tabW, int tabH, int step, int lowestTabY, List<Box> others, int screenHeight) {
        int y = lowestTabY + step;
        for (int pass = 0; pass <= others.size(); pass++) {
            final int at = y;
            Box hit = others.stream().filter(b -> b.overlaps(x, at, tabW, tabH)).max(java.util.Comparator.comparingInt(Box::y)).orElse(null);
            if (hit == null) {
                return y + tabH <= screenHeight ? OptionalInt.of(y) : OptionalInt.empty();
            }
            y = hit.y() + hit.h() + GAP;
        }
        return OptionalInt.empty();
    }
}
