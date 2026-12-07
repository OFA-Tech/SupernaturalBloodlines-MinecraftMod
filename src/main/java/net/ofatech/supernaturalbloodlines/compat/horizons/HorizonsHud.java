package net.ofatech.supernaturalbloodlines.compat.horizons;

import java.lang.reflect.Method;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/**
 * Tensura Horizons (reached by name through reflection, behind {@code isLoaded("tensurahorizons")}). Horizons lets a player drag Tensura's HUD panels
 * ({@code HudLayout.custom(Panel.HUNGER)}) and re-routes {@code OverlayHandler.isLeftSide} and {@code isDefaultRendering} for them, so a panel the player moved is no
 * longer at the place {@code OverlayHandler.transform} gives. Our blood in Tensura's food spot is drawn at that default place: when the player moved the hunger panel
 * the food number stays where Horizons put it and our drop is not drawn (the originals stay). Client only; render thread.
 */
public final class HorizonsHud {
    private static Method custom;
    private static Object hunger;
    private static boolean tried;

    private HorizonsHud() {
    }

    /** The decision: true when the spot we draw at is the real food spot. {@code hungerCustom} is null when it could not be read. */
    static boolean foodSpotFree(boolean horizonsLoaded, Boolean hungerCustom) {
        return !horizonsLoaded || Boolean.FALSE.equals(hungerCustom);
    }

    public static boolean foodSpotFree() {
        boolean loaded = ModList.get().isLoaded("tensurahorizons");
        return foodSpotFree(loaded, loaded ? hungerCustom() : null);
    }

    private static Boolean hungerCustom() {
        if (!tried) {
            tried = true;
            try {
                Class<?> layout = Class.forName("com.scyvix.tensurahorizons.client.HudLayout");
                Class<?> panel = Class.forName("com.scyvix.tensurahorizons.client.HudLayout$Panel");
                hunger = Enum.valueOf(panel.asSubclass(Enum.class), "HUNGER");
                custom = layout.getMethod("custom", panel);
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                custom = null;
                SupernaturalBloodlines.LOGGER.warn("Horizons HUD compat: not available ({}); the blood stays in Vampirism's bar when Tensura Horizons is installed", e.toString());
            }
        }
        if (custom == null) {
            return null;
        }
        try {
            return (Boolean) custom.invoke(null, hunger);
        } catch (ReflectiveOperationException | RuntimeException e) {
            custom = null;
            return null;
        }
    }
}
