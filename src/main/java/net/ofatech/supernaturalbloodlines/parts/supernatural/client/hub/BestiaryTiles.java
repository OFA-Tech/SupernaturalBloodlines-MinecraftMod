package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub;

/** The Bestiary grid's arithmetic (design doc 8.3): tiles to a row and the row pitch, so no more than {@link #MAX_SHOWN} whole tiles are ever in view. Pure. */
public final class BestiaryTiles {
    /** Each tile draws a live model: more at once costs too much. */
    public static final int MAX_SHOWN = 12;
    /** The silhouette's tint (0.08, 0.06, 0.14) as a colour, and the frames and status chips (each checked by the theme contrast tests). */
    public static final int SILHOUETTE = 0xFF140F24;
    public static final int BOSS_FRAME = 0xFFD8323A;
    public static final int CREATURE_FRAME = 0xFF8A8A8A;
    public static final int CYAN_FRAME = 0xFF3FD0D6;
    public static final int CHIP_TEXT = 0xFFFFFFFF;
    public static final int CHIP_UNKNOWN = 0xFF555555;
    public static final int CHIP_SEEN = 0xFF2E5C8A;
    public static final int CHIP_DEFEATED = 0xFF2E6B3A;

    private BestiaryTiles() {
    }

    public static int perRow(int w, int tile, int gap) {
        return Math.min(MAX_SHOWN, Math.max(1, (w + gap) / (tile + gap)));
    }

    /**
     * The pitch of the rows in a clip {@code clipH} tall: {@code base} or more, so that at most {@code MAX_SHOWN / perRow} whole rows of tiles
     * ({@code pitch - gap} tall) fit at any scroll.
     */
    public static int pitch(int clipH, int perRow, int base, int gap) {
        int rows = Math.max(1, MAX_SHOWN / perRow);
        return Math.max(base, (clipH + gap) / (rows + 1) + 1);
    }

    /** The most whole rows of tiles any scroll shows in a clip {@code clipH} tall. */
    public static int wholeRows(int clipH, int pitch, int gap) {
        return Math.max(0, (clipH + gap) / pitch);
    }
}
