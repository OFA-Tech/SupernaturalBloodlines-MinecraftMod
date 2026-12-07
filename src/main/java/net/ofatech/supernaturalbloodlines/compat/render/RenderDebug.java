package net.ofatech.supernaturalbloodlines.compat.render;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/**
 * One debug flag for what only a real client can show about the player-renderer mods (EMF, ETF, Not Enough Animations, Player Animator, WATUT, Skin Layers 3D):
 * start the game with {@code -Dsupernaturalbloodlines.debugRender=true} and each creature copy and each first-person arm path logs one line (once per key).
 * Client only.
 */
public final class RenderDebug {
    public static final String PROPERTY = "supernaturalbloodlines.debugRender";
    private static final List<String> STACK = List.of("entity_model_features", "entity_texture_features", "notenoughanimations", "playeranimator", "watut",
            "skinlayers3d", "subtle_effects");
    private static final boolean ON = Boolean.getBoolean(PROPERTY);
    private static final Set<String> SEEN = new HashSet<>();

    private RenderDebug() {
    }

    public static boolean on() {
        return ON;
    }

    /** The stack mods among {@code loaded}, in the stack's order. */
    public static List<String> stackMods(Predicate<String> loaded) {
        return STACK.stream().filter(loaded).toList();
    }

    /** Logs {@code line} once per {@code key} when the flag is on. Render thread only. */
    public static void once(String key, java.util.function.Supplier<String> line) {
        if (ON && SEEN.add(key)) {
            SupernaturalBloodlines.LOGGER.info("[debugRender] {} (stack mods: {})", line.get(), stackMods(ModList.get()::isLoaded));
        }
    }
}
