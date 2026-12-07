package net.ofatech.supernaturalbloodlines.core.skillmap;

/**
 * The canvas camera: pan in pixels, zoom 0.25 to 2.0 around the cursor, world coordinates in node slots (56 px at zoom 1). With no pan the origin is the middle of
 * the view. Pure.
 */
public final class MapTransform {
    public static final double SLOT = 56;
    public static final double MIN_ZOOM = 0.25;
    public static final double MAX_ZOOM = 2.0;

    private int w;
    private int h;
    private double zoom = 1.0;
    private double panX;
    private double panY;

    public MapTransform(int viewW, int viewH) {
        this.w = viewW;
        this.h = viewH;
    }

    public double zoom() {
        return zoom;
    }

    public double panX() {
        return panX;
    }

    public double panY() {
        return panY;
    }

    /** Puts a remembered camera back (the zoom is clamped). */
    public void restore(double zoom, double panX, double panY) {
        this.zoom = Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, zoom));
        this.panX = panX;
        this.panY = panY;
    }

    /** Keeps the world point at the middle of the view there. */
    public void resize(int viewW, int viewH) {
        w = viewW;
        h = viewH;
    }

    public void panBy(double dxPx, double dyPx) {
        panX += dxPx;
        panY += dyPx;
    }

    /** One wheel notch is a factor of 1.15. */
    public void zoomAt(double mx, double my, double wheelDelta) {
        double wx = toWorldX(mx), wy = toWorldY(my);
        zoom = Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, zoom * Math.pow(1.15, wheelDelta)));
        panX = mx - w / 2.0 - wx * SLOT * zoom;
        panY = my - h / 2.0 - wy * SLOT * zoom;
    }

    public void centerOn(double slotX, double slotY) {
        panX = -slotX * SLOT * zoom;
        panY = -slotY * SLOT * zoom;
    }

    public double toScreenX(double slotX) {
        return w / 2.0 + panX + slotX * SLOT * zoom;
    }

    public double toScreenY(double slotY) {
        return h / 2.0 + panY + slotY * SLOT * zoom;
    }

    public double toWorldX(double px) {
        return (px - w / 2.0 - panX) / (SLOT * zoom);
    }

    public double toWorldY(double py) {
        return (py - h / 2.0 - panY) / (SLOT * zoom);
    }

    public boolean visible(double slotX, double slotY, double marginSlots) {
        double m = marginSlots * SLOT * zoom;
        double x = toScreenX(slotX), y = toScreenY(slotY);
        return x >= -m && x <= w + m && y >= -m && y <= h + m;
    }
}
