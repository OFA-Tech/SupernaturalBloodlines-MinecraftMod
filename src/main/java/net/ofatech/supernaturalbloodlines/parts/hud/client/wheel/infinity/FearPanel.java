package net.ofatech.supernaturalbloodlines.parts.hud.client.wheel.infinity;

import java.lang.reflect.Method;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import org.jetbrains.annotations.Nullable;

/**
 * Infinity Stones' Fear Dimension panel (new in 1.1.x), by reflection and read only: his {@code FearClient.available()} says whether the player can use it (the Mind stone's
 * secret tier) and {@code FearClient.open()} is what his unbound panel key does. A version without those (1.1.0 and older) has no panel: quietly no entry. Client only.
 */
public final class FearPanel {
    private static final String CLIENT = "com.infinitystones.tensura.skill.ability.extra.fear.client.FearClient";

    @Nullable
    private static Boolean probed;
    @Nullable
    private static Method available;
    @Nullable
    private static Method open;

    private FearPanel() {
    }

    private static synchronized boolean probe() {
        if (probed == null) {
            probed = false;
            if (ModList.get().isLoaded(InfinityCompat.MOD)) {
                try {
                    Class<?> c = Class.forName(CLIENT);
                    available = c.getMethod("available");
                    open = c.getMethod("open");
                    probed = available.getReturnType() == boolean.class;
                } catch (ClassNotFoundException | NoSuchMethodException older) {
                    // an Infinity without the panel: nothing to show
                } catch (RuntimeException | LinkageError e) {
                    SupernaturalBloodlines.LOGGER.warn("Infinity's Fear Dimension panel is not as we read it, it stays off our wheel: {}", e.toString());
                }
            }
        }
        return probed;
    }

    /** His mod has the panel (1.1.2 and later), whether or not the player may use it yet. */
    public static boolean present() {
        return probe();
    }

    /** Whether his rule lets the player use the panel now. */
    public static boolean usable() {
        if (!probe()) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(available.invoke(null));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return false;
        }
    }

    /** What his key does: the request that opens the panel. False when it could not be called. */
    public static boolean open() {
        if (!usable()) {
            return false;
        }
        try {
            open.invoke(null);
            return true;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            SupernaturalBloodlines.LOGGER.warn("Infinity's Fear Dimension panel could not be opened: {}", e.toString());
            return false;
        }
    }
}
