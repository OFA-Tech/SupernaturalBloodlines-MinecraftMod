package net.ofatech.supernaturalbloodlines.core.appearance;

import java.util.Optional;

/**
 * Where the race preview goes beside Tensura's race screen so that it never covers the screen's own rectangle: the free strip on its right, else on its left,
 * else under it, else above it, else nowhere (nothing is drawn). Pure; coordinates are scaled GUI pixels.
 */
public final class PreviewPlacement {
    public static final int GAP = 4;

    public record Box(int x, int y, int w, int h) {
    }

    private PreviewPlacement() {
    }

    /**
     * @param left the screen's left edge, {@code top} its top, {@code imageW}/{@code imageH} its size; {@code w}/{@code h} the size wanted for the preview
     */
    public static Optional<Box> place(int screenW, int screenH, int left, int top, int imageW, int imageH, int w, int h) {
        int y = Math.max(0, Math.min(top, screenH - h));
        int right = left + imageW + GAP;
        if (right + w <= screenW && y + h <= screenH) {
            return Optional.of(new Box(right, y, w, h));
        }
        int leftX = left - GAP - w;
        if (leftX >= 0 && y + h <= screenH) {
            return Optional.of(new Box(leftX, y, w, h));
        }
        int x = Math.max(0, Math.min(left + (imageW - w) / 2, screenW - w));
        int below = top + imageH + GAP;
        if (below + h <= screenH && w <= screenW) {
            return Optional.of(new Box(x, below, w, h));
        }
        int above = top - GAP - h;
        if (above >= 0 && w <= screenW) {
            return Optional.of(new Box(x, above, w, h));
        }
        return Optional.empty();
    }
}
