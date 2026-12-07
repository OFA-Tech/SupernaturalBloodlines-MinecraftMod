package net.ofatech.supernaturalbloodlines.core.raceform;

/**
 * When a creature copy's attack clip is started: a swing that comes while the clip still plays does not restart it (that is a stutter, and the clip keeps its
 * own clock), it is remembered once and plays the moment the clip ends, so holding the button while breaking a block loops the clip without a gap.
 */
public final class SwingGate {
    private boolean pending;

    /** @return true when the clip is to be started now; call it every frame */
    public boolean step(boolean newSwing, boolean clipPlaying) {
        if (clipPlaying) {
            pending |= newSwing;
            return false;
        }
        boolean start = newSwing || pending;
        pending = false;
        return start;
    }
}
