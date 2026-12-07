package net.ofatech.supernaturalbloodlines.core.skillmap;

import java.util.List;

/**
 * Which screen the skill map takes over: Vampirism's skill screen, one class for every faction (Werewolves has no skill screen of its own and uses it). Decided by
 * class name so no class of either mod is loaded. Pure.
 */
public final class SkillMapRedirectRules {
    public static final String SKILLS_SCREEN = "de.teamlapen.vampirism.client.gui.screens.skills.SkillsScreen";

    private SkillMapRedirectRules() {
    }

    /** @param classChain a screen's class name followed by its parents' */
    public static boolean isSkillsScreen(List<String> classChain) {
        return classChain != null && classChain.contains(SKILLS_SCREEN);
    }
}
