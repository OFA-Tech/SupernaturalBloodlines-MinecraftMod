package net.ofatech.supernaturalbloodlines.core.raceform;

import java.util.Locale;

/**
 * Where the item a creature form holds goes when the creature has no hand to put it in (looks.json {@code held}). The anchor says what the spot is measured
 * from: {@code HAND} is the creature's hand bone (the spot's numbers are then only the fallback, as a {@code BODY} spot, when it has none), {@code HEAD} is the
 * front of its head bone (a mouth or a beak; the numbers are blocks from there, z forward), {@code BODY} is the creature's body (x and z in units of its
 * width, y in units of its height, z forward). The item is at most {@link #MAX_SHARE} of the creature's height.
 */
public final class HeldSpots {
    public enum Anchor {
        HAND, HEAD, BODY;

        public static Anchor parse(String text) {
            try {
                return valueOf(text.toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("not a held spot anchor: " + text);
            }
        }
    }

    /** A sword in a hand is about this long, in blocks; a spot's scale is a share of it. */
    public static final float ITEM_BLOCKS = 1.0f;
    public static final float MAX_SHARE = 0.6f;
    /** Smaller than this and the item cannot be seen. */
    public static final float MIN_SCALE = 0.12f;

    private HeldSpots() {
    }

    /** The scale an item is drawn at: the spot's, but never longer than {@link #MAX_SHARE} of a creature {@code creatureHeight} blocks high. */
    public static float itemScale(float spotScale, float creatureHeight) {
        float cap = MAX_SHARE * creatureHeight / ITEM_BLOCKS;
        return Math.max(MIN_SCALE, Math.min(spotScale, cap));
    }
}
