package net.ofatech.supernaturalbloodlines.core.hud;

/**
 * When the HUD takes other mods' keys (R354): while our client is installed, on the title screen and in every world and server, so the Controls screen
 * never lists them. A key is given back only by the two switches the player has ({@code hud_enabled} and {@code hide_covered_keys}), by the HUD part being
 * off, or by the jar being gone. Pure.
 */
public final class CoverPolicy {
    private CoverPolicy() {
    }

    public static boolean cover(boolean hudEnabled, boolean hideCoveredKeys) {
        return hudEnabled && hideCoveredKeys;
    }
}
