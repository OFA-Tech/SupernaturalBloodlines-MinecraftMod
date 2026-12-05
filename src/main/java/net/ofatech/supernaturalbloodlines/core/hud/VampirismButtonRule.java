package net.ofatech.supernaturalbloodlines.core.hud;

/**
 * When Vampirism's skill button on the inventory screen is hidden (R355): only while the hub can open the same menu, the player has not asked to keep it, and
 * the option could be reached. Anything else shows it again, so the menu always has a way in. Pure.
 */
public final class VampirismButtonRule {
    private VampirismButtonRule() {
    }

    public static boolean hide(boolean hubCanOpenTheMenu, boolean settingOn, boolean optionReachable) {
        return hubCanOpenTheMenu && settingOn && optionReachable;
    }
}
