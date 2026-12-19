package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import net.ofatech.supernaturalbloodlines.core.appearance.ShowLooks;
import net.ofatech.supernaturalbloodlines.core.appearance.Slot;

/**
 * How a variant tile frames the player: the turn, which height of the body is centred (a fraction of the body's height from the feet) and how much of the body's height the
 * tile shows. Head slots show the head in three-quarter view, wings, tail and lower body the whole body from behind in three-quarter view, skin and aura the whole body.
 */
public record ThumbFraming(float yaw, float focus, float span) {
    public static final ThumbFraming HEAD = new ThumbFraming(-25f, 0.88f, 0.5f);
    /** The face alone, nearly from the front, so that a pair of eyes a pixel high is several pixels of the tile. */
    public static final ThumbFraming FACE = new ThumbFraming(-10f, 0.9f, 0.3f);
    /** The human form's head, close and turned, so that three pairs of ears and the eyes under them look different: the ears are the point of the tile. */
    public static final ThumbFraming EARS = new ThumbFraming(-50f, 0.9f, 0.3f);
    /** The face from the front, a little closer and lower than the eyes' frame, so what runs down from the eyes fills the tile. */
    public static final ThumbFraming MARKS_FRAME = new ThumbFraming(-8f, .87f, .23f);
    /** The hands, a little to the side and low: where the claws are. */
    public static final ThumbFraming CLAWS_FRAME = new ThumbFraming(-35f, .40f, .55f);
    /** A head with a tall horn on it, the whole horn in the frame. */
    public static final ThumbFraming TALL_HORN = new ThumbFraming(-25f, .97f, .66f);
    public static final ThumbFraming BACK = new ThumbFraming(150f, 0.5f, 1.05f);
    public static final ThumbFraming BODY = new ThumbFraming(-15f, 0.5f, 1.1f);
    /** A whole body of ours, small and low (a slime is under a block): all of it in the tile, from a little to the side. */
    public static final ThumbFraming BODY_SLOT = new ThumbFraming(-30f, 0.42f, 1.9f);

    /** A wolf's head (eyes and glow tiles): a wolf's head sits lower than a person's under the height of its body, and the human form's is the face. */
    public static ThumbFraming wolfHead(String form) {
        return switch (form) {
            case "BEAST" -> new ThumbFraming(-12f, 0.88f, 0.42f);
            case "SURVIVALIST" -> new ThumbFraming(-12f, 0.8f, 0.6f);
            default -> FACE;
        };
    }

    public static ThumbFraming of(Slot slot, String piece) {
        if (!ShowLooks.show("insects").contains(piece)) {
            return of(slot);
        }
        return switch (slot) {
            case MARKS -> new ThumbFraming(-8f, .61f, .55f); // on the thorax, not the face
            case EARS -> new ThumbFraming(-25f, 1.13f, .80f);
            case TAIL -> new ThumbFraming(98f, .42f, .89f);
            case WINGS -> new ThumbFraming(150f, .62f, 1.36f);
            default -> of(slot);
        };
    }

    public static ThumbFraming of(Slot slot) {
        return switch (slot.base()) {
            case HAIR, HORNS, HEAD, EARS -> HEAD;
            case EYES, MOUTH -> FACE;
            case MARKS -> MARKS_FRAME;
            case CLAWS -> CLAWS_FRAME;
            case WINGS, TAIL, LOWER, SPINES, MEMBRANE -> BACK;
            case SKIN, AURA, SCALES, UNDERSIDE -> BODY;
            case BODY -> BODY_SLOT;
            case WOLF_EARS, WOLF_CLAWS, WOLF_MOUTH, WOLF_HEAD, WOLF_MARKS -> throw new IllegalStateException("base() is never a wolf slot");
        };
    }

    /** Pixels a block, so that {@code span} of a body {@code bodyHeight} blocks tall fills a tile {@code tileHeight} pixels tall. */
    public int scale(int tileHeight, float bodyHeight) {
        return Math.max(4, (int) (tileHeight / (span * Math.max(0.5f, bodyHeight))));
    }

    /** The y of the feet that puts the focus at {@code centreY}. */
    public int footY(int centreY, int scale, float bodyHeight) {
        return centreY + Math.round(focus * Math.max(0.5f, bodyHeight) * scale);
    }
}
