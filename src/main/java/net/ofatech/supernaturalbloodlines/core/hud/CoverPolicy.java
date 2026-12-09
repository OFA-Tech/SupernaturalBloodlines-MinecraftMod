package net.ofatech.supernaturalbloodlines.core.hud;

/**
 * When the HUD takes other mods' keys (R354): while our client is installed, on the title screen and in every world and server, so the Controls screen
 * never lists them. Turning off either switch stops covering; the player can then rebind the visible keys.
 */
public final class CoverPolicy {
    private CoverPolicy() {
    }

    public static boolean cover(boolean hudEnabled, boolean hideCoveredKeys) {
        return hudEnabled && hideCoveredKeys;
    }
}
