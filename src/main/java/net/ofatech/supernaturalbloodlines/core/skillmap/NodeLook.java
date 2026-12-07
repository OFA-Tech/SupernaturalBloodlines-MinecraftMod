package net.ofatech.supernaturalbloodlines.core.skillmap;

/**
 * How a node of a given state is drawn (R532), like the Infinity Stones tree: owned is lit with a coloured ring and a glow; available has a gold ring, a dashed halo
 * and a "+"; locked is dim with a grey ring; a preview of another faction is very dim with a small lock. Pure, so the numbers are tested.
 */
public record NodeLook(float iconAlpha, boolean glow, boolean goldRing, boolean halo, boolean plus, boolean lock, boolean pulses) {
    /** The icon of a preview, as the owner asked: about 35%. */
    public static final float PREVIEW_ALPHA = 0.35f;
    public static final float LOCKED_ALPHA = 0.5f;

    /** R561: the same look with the small lock badge (a node the show-accurate setting locks). */
    public NodeLook withLock() {
        return new NodeLook(iconAlpha, glow, goldRing, halo, plus, true, pulses);
    }

    /** @param dim true when a search is on and this node does not match it */
    public static NodeLook of(NodeState state, boolean dim) {
        float fade = dim ? 0.35f : 1f;
        return switch (state) {
            case OWNED -> new NodeLook(1f * fade, !dim, false, false, false, false, false);
            case AVAILABLE -> new NodeLook(1f * fade, false, true, !dim, !dim, false, !dim);
            case PREVIEW -> new NodeLook(PREVIEW_ALPHA * fade, false, false, false, false, true, false);
            default -> new NodeLook(LOCKED_ALPHA * fade, false, false, false, false, false, false);
        };
    }
}
