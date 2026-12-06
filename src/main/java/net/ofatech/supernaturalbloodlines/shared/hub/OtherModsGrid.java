package net.ofatech.supernaturalbloodlines.shared.hub;

/** The badges of the Other mods page in a grid: how many fit a row, and where one stands. Pure. */
public final class OtherModsGrid {
    /** One badge cell: the round badge and the menu's name beside it. */
    public static final int CELL_W = 92;
    public static final int CELL_H = 24;
    public static final int BADGE = 20;

    private OtherModsGrid() {
    }

    /** The badges in a row of {@code width} pixels: at least one, so a narrow page still shows them (one per row). */
    public static int columns(int width) {
        return Math.max(1, width / CELL_W);
    }

    /** The cell of the {@code index}th badge of a group, in a row of {@code width}, from {@code (x, y)}. */
    public static Rect cell(int x, int y, int width, int index) {
        int cols = columns(width);
        return new Rect(x + (index % cols) * CELL_W, y + (index / cols) * CELL_H, CELL_W - 4, CELL_H - 2);
    }

    /** The height of a group's badges. */
    public static int height(int width, int count) {
        return count <= 0 ? 0 : ((count - 1) / columns(width) + 1) * CELL_H;
    }
}
