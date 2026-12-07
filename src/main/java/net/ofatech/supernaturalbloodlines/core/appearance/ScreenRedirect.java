package net.ofatech.supernaturalbloodlines.core.appearance;

import java.util.List;
import java.util.Optional;
import net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs.Kind;
import net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs.Tab;

/**
 * Which other mods' appearance screens the Appearance Studio takes over: Vampirism's and Werewolves' own player screens (opened from their keys and menus) open
 * the Studio on the matching tab instead. Their minions' screens are left alone. Decided by class name, so no class of either mod is loaded; the Studio's own
 * "Open Werewolves' screen" button is let through ({@code letThrough}), or it would open the Studio again. Pure.
 */
public final class ScreenRedirect {
    public static final String VAMPIRE_SCREEN = "de.teamlapen.vampirism.client.gui.screens.VampirePlayerAppearanceScreen";
    public static final String WEREWOLF_SCREEN = "de.teamlapen.werewolves.client.gui.WerewolfPlayerAppearanceScreen";

    private ScreenRedirect() {
    }

    /** The Studio tab to open instead of the screen of this class; empty to let the screen open. */
    public static Optional<Tab> tabFor(String screenClass, boolean letThrough) {
        if (letThrough || screenClass == null) {
            return Optional.empty();
        }
        return switch (screenClass) {
            case VAMPIRE_SCREEN -> Optional.of(new Tab(Kind.VAMPIRE, ""));
            case WEREWOLF_SCREEN -> Optional.of(new Tab(Kind.WEREWOLF, ""));
            default -> Optional.empty();
        };
    }

    /** The same for a screen given as its own class name followed by its parents': the first of them that is one of the two decides. */
    public static Optional<Tab> tabForChain(List<String> classNames, boolean letThrough) {
        for (String name : classNames) {
            Optional<Tab> tab = tabFor(name, letThrough);
            if (tab.isPresent()) {
                return tab;
            }
        }
        return Optional.empty();
    }
}
