package net.ofatech.supernaturalbloodlines.core.raceform;

import java.util.List;

/**
 * The rules for what a hidden creature copy is told about what its player does besides walking: a click, swimming, flying. The copy is never ticked, so
 * nothing starts its attack animation or sets its flight flag but the draw; these are the decisions, apart from the client calls that carry them out.
 */
public final class ActionMirror {
    /** What {@code FormActions} adds to {@code PoseMirror.FIELDS}: the swing starts the creature's own attack, the rest are read off the player each frame. */
    public static final List<String> FIELDS = List.of("swing", "swingingArm", "attackAnim", "swimAmount", "aggressive", "flying");

    private ActionMirror() {
    }

    /**
     * Sees a player's swing frame by frame and says when a new one has started. A swing the vanilla way is a counter that runs up from 0 and then stops;
     * holding the attack button (breaking a block) starts it over each time, so a counter that went back down is a new swing too.
     */
    public static final class SwingEdge {
        private boolean was;
        private int last;

        public boolean next(boolean swinging, int swingTime) {
            boolean fire = swinging && (!was || swingTime < last);
            was = swinging;
            last = swinging ? swingTime : 0;
            return fire;
        }
    }

    /** A mob whose attack stance reads "aggressive" shows it while its player strikes or uses an item. */
    public static boolean aggressive(boolean swinging, boolean usingItem) {
        return swinging || usingItem;
    }

    /** Wings and flight animations are for a player in the air who flies (creative flight) or glides; one on the ground, or only falling, walks. */
    public static boolean flying(boolean abilitiesFlying, boolean fallFlying, boolean onGround) {
        return (abilitiesFlying || fallFlying) && !onGround;
    }
}
