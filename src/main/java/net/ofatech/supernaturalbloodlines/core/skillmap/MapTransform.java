package net.ofatech.supernaturalbloodlines.core.skillmap;

/**
 * The canvas camera: pan in pixels, zoom 0.12 to 2.0 around the cursor, world coordinates in node slots (56 px at zoom 1). With no pan the origin is the middle of
 * the view. Pure.
 */
public final class MapTransform {
    public static final double SLOT = 56;
    public static final double MIN_ZOOM = 0.12;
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

    /** The zoom at which a box of {@code slotsW x slotsH} slots with {@code marginPx} round it fills a view of {@code viewW x viewH} pixels, clamped to the zoom range. */
    public static double fitZoom(int viewW, int viewH, double slotsW, double slotsH, double marginPx) {
        double zw = (viewW - 2 * marginPx) / (Math.max(slotsW, 1) * SLOT);
        double zh = (viewH - 2 * marginPx) / (Math.max(slotsH, 1) * SLOT);
        return Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, Math.min(zw, zh)));
    }

    /**
     * Frames a box (min x, min y, max x, max y in slots, plus half a slot all round for the discs): the zoom that fits it in the view with {@code marginPx} to spare and
     * the pan that puts its middle in the middle of the view. {@code maxZoom} stops a lone node from being blown up.
     */
    public void fit(double[] box, double marginPx, double maxZoom) {
        double slotsW = box[2] - box[0] + 1;
        double slotsH = box[3] - box[1] + 1;
        zoom = Math.min(maxZoom, fitZoom(w, h, slotsW, slotsH, marginPx));
        centerOn((box[0] + box[2]) / 2, (box[1] + box[3]) / 2);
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
