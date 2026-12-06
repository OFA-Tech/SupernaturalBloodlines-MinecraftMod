package net.ofatech.supernaturalbloodlines.parts.hud.client.tensura;

import io.github.manasmods.tensura.util.client.ScreenHelper;

/** Tensura's own screens, opened the way its own code opens them. Loaded only after {@code isLoaded("tensura")} (see {@code OtherModsOpeners#install}). */
public final class TensuraScreens {
    private TensuraScreens() {
    }

    /** The status menu: what Tensura's main-menu key opens ({@code ScreenHelper.openScreen(STATUS_MENU)}). */
    public static void openStatus() {
        ScreenHelper.openScreen(ScreenHelper.STATUS_MENU);
    }
}
