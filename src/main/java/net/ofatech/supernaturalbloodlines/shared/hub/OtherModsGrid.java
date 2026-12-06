package net.ofatech.supernaturalbloodlines.shared.hub;

/** The badges of the Other mods page in a grid, each a tile (the colour icon over the menu's name): how many fit a row, and where one stands. Pure. */
public final class OtherModsGrid {
    /** One tile: the plate of the icon, then two lines of text under it. */
    public static final int CELL_W = 64;
    public static final int CELL_H = 52;
    /** The size of the badge art, drawn one pixel to one pixel. */
    public static final int ICON = 24;
    /** The ring the theme draws round the art. */
    public static final int PLATE = ICON + 4;

    private OtherModsGrid() {
    }

    /** The tiles in a row of {@code width} pixels: at least one, so a narrow page still shows them (one per row). */
    public static int columns(int width) {
        return Math.max(1, width / CELL_W);
    }

    /** The tile of the {@code index}th badge, in a row of {@code width}, from {@code (x, y)}. */
    public static Rect cell(int x, int y, int width, int index) {
        int cols = columns(width);
        return new Rect(x + (index % cols) * CELL_W, y + (index / cols) * CELL_H, CELL_W - 4, CELL_H - 2);
    }

    /** The art of a tile: centred along its top, inside the ring. */
    public static Rect icon(Rect cell) {
        return new Rect(cell.x() + (cell.w() - ICON) / 2, cell.y() + (PLATE - ICON) / 2, ICON, ICON);
    }

    /** The height of all the badges. */
    public static int height(int width, int count) {
        return count <= 0 ? 0 : ((count - 1) / columns(width) + 1) * CELL_H;
    }
}
