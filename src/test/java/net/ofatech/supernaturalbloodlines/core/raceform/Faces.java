package net.ofatech.supernaturalbloodlines.core.raceform;

/** Synthetic 8x8 faces for the tests: eight strings of eight characters, one colour each ('x' is transparent, for a hat layer). */
final class Faces {
    static final int SKIN = 0xFFC69679;

    private Faces() {
    }

    static int colour(char c) {
        return switch (c) {
            case '.' -> SKIN;
            case 'p' -> 0xFFCE9682; // blush: a few steps off the skin
            case 'H' -> 0xFF3C281E; // hair
            case 'h' -> 0xFF50372A; // brow
            case 'w' -> 0xFFEBEBEB; // sclera
            case 'b' -> 0xFF3246A0; // iris
            case 'k' -> 0xFF0A0A0A; // black
            case 'd' -> 0xFF0F0F0F; // dark eye
            case 'm' -> 0xFF8C5A46; // mouth
            case 'f' -> 0xFFAA7D64; // faint mouth
            case 'x' -> 0x00000000;
            default -> throw new IllegalArgumentException("colour " + c);
        };
    }

    static int[] of(String... rows) {
        if (rows.length != 8) {
            throw new IllegalArgumentException("a face has eight rows");
        }
        int[] out = new int[64];
        for (int y = 0; y < 8; y++) {
            if (rows[y].length() != 8) {
                throw new IllegalArgumentException("row " + y + " is not eight wide: " + rows[y]);
            }
            for (int x = 0; x < 8; x++) {
                out[y * 8 + x] = colour(rows[y].charAt(x));
            }
        }
        return out;
    }

    static final int[] NO_OVERLAY = of("xxxxxxxx", "xxxxxxxx", "xxxxxxxx", "xxxxxxxx", "xxxxxxxx", "xxxxxxxx", "xxxxxxxx", "xxxxxxxx");

    static final int[] STEVE = of(
            "HHHHHHHH",
            "HHHHHHHH",
            "H......H",
            "........",
            ".wb..bw.",
            "........",
            "...mm...",
            "........");

    /** The owner's style: a parted fringe over the forehead and eyes a row lower. */
    static final int[] FRINGE_LOW_EYES = of(
            "HHHHHHHH",
            "HHHHHHHH",
            "HHHHHHHH",
            "HHH..HHH",
            "........",
            ".wb..bw.",
            "........",
            "...mm...");
}
