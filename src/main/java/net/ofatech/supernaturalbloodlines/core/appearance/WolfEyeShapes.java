package net.ofatech.supernaturalbloodlines.core.appearance;

/**
 * Werewolves has nine eye types, which are three shapes in three colours (gold, red, blue). The colour now comes from the rank, so what a player chooses is the shape:
 * small (one pixel an eye), wide (two) and large (four). The stored number stays one of Werewolves' nine; each shape is stored as its gold type. Pure.
 */
public final class WolfEyeShapes {
    public static final int SMALL = 0;
    public static final int WIDE = 1;
    public static final int LARGE = 2;
    public static final int COUNT = 3;

    /** The shape of each of Werewolves' nine eye types (their textures: 0 1 6 one pixel, 4 5 8 two, 2 3 7 four). */
    private static final int[] SHAPE_OF = {SMALL, SMALL, LARGE, LARGE, WIDE, WIDE, SMALL, LARGE, WIDE};
    /** The gold eye type of each shape. */
    private static final int[] TYPE_OF = {0, 4, 2};

    private WolfEyeShapes() {
    }

    public static int shape(int eyeType) {
        return eyeType < 0 || eyeType >= SHAPE_OF.length ? SMALL : SHAPE_OF[eyeType];
    }

    /** The eye type stored when this shape is chosen. */
    public static int typeOf(int shape) {
        return TYPE_OF[Math.max(0, Math.min(COUNT - 1, shape))];
    }
}
