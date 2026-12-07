package net.ofatech.supernaturalbloodlines.core.skillmap;

/**
 * The rectangle of the screen the map is drawn in and clipped to: the whole canvas of the full screen, or the right page of the book, or the content area of the
 * Blood Moon and Tensura. The map's camera works in the view's own pixels (0,0 at its top left); this converts and clips. Pure.
 */
public record ViewPort(int x, int y, int w, int h) {
    public int right() {
        return x + w;
    }

    public int bottom() {
        return y + h;
    }

    /** Whether a screen point is inside: what decides if a click or a wheel turn is the map's. */
    public boolean contains(double sx, double sy) {
        return sx >= x && sx < x + w && sy >= y && sy < y + h;
    }

    public double localX(double sx) {
        return sx - x;
    }

    public double localY(double sy) {
        return sy - y;
    }

    /** Whether a disc of {@code r} pixels at a screen point shows at all in the view: nothing outside is drawn, nothing half outside is hit. */
    public boolean shows(double sx, double sy, double r) {
        return sx + r >= x && sx - r <= x + w && sy + r >= y && sy - r <= y + h;
    }

    /** The same view with {@code top} pixels taken off its top (a tab row drawn over it). */
    public ViewPort below(int top) {
        return new ViewPort(x, y + top, w, Math.max(0, h - top));
    }
}
