package net.ofatech.supernaturalbloodlines.core.skillmap;

import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SkillMapRedirectRulesTest {
    @Test
    void vampirismsSkillScreenIsRedirectedWhetherItIsTheClassOrItsParent() {
        assertTrue(SkillMapRedirectRules.isSkillsScreen(List.of("de.teamlapen.vampirism.client.gui.screens.skills.SkillsScreen", "net.minecraft.client.gui.screens.Screen")));
        assertTrue(SkillMapRedirectRules.isSkillsScreen(List.of("some.Subclass", "de.teamlapen.vampirism.client.gui.screens.skills.SkillsScreen")));
    }

    @Test
    void otherScreensAreLeftAlone() {
        assertFalse(SkillMapRedirectRules.isSkillsScreen(List.of("de.teamlapen.vampirism.client.gui.screens.VampirePlayerAppearanceScreen")));
        assertFalse(SkillMapRedirectRules.isSkillsScreen(List.of("de.teamlapen.vampirism.client.gui.screens.skills.SkillNodeScreen")));
        assertFalse(SkillMapRedirectRules.isSkillsScreen(List.of("de.teamlapen.werewolves.client.gui.WerewolfPlayerAppearanceScreen")));
        assertFalse(SkillMapRedirectRules.isSkillsScreen(List.of()));
        assertFalse(SkillMapRedirectRules.isSkillsScreen(null));
    }

    @Test
    void ourOwnMapIsNeverRedirected() {
        assertFalse(SkillMapRedirectRules.isSkillsScreen(List.of("net.ofatech.supernaturalbloodlines.parts.supernatural.client.skillmap.SkillMapScreen", "net.minecraft.client.gui.screens.Screen")));
    }
}
