package net.ofatech.supernaturalbloodlines.core.hud;

/**
 * Which key changes a Tensura skill's mode: the player's own binding of Tensura's "next ability mode" and "previous ability mode" keys (Left Alt out of the box),
 * not a hard-coded Alt. Tensura reads the same keys for its Alt + scroll preset change, so they are never covered. Pure: the client passes what it sees.
 */
public final class ModeKeyRule {
    /** What a mode key is bound to: nothing, an Alt key, or some other key or button. */
    public enum Bind { UNBOUND, ALT, OTHER }

    private ModeKeyRule() {
    }

    /**
     * Whether the next-mode key is held. An Alt bind counts either Alt key (the old hard-coded behaviour); another key counts only itself, so Alt stops changing
     * modes once the player moved the key; an unbound key falls back to Alt, so the mode can still be changed.
     */
    public static boolean next(Bind bind, boolean boundKeyDown, boolean altDown) {
        return switch (bind) {
            case UNBOUND, ALT -> altDown;
            case OTHER -> boundKeyDown;
        };
    }

    /** Whether the previous-mode key is held: only a key the player bound counts (Tensura ships it unbound; Alt + Shift is the other way back). */
    public static boolean previous(Bind bind, boolean boundKeyDown, boolean altDown) {
        return switch (bind) {
            case UNBOUND -> false;
            case ALT -> altDown;
            case OTHER -> boundKeyDown;
        };
    }

    /**
     * Whether a slot key fires with these modifiers held. Ctrl and Shift are other shortcuts' (Ctrl + Z) and are ignored, except while the mode key is held:
     * Alt + Shift + slot is the mode change back, and a mode key bound to Ctrl or Shift must still reach the slot keys.
     */
    public static boolean slotAllowed(boolean ctrl, boolean shift, boolean modeKeyHeld) {
        return modeKeyHeld || (!ctrl && !shift);
    }
}
