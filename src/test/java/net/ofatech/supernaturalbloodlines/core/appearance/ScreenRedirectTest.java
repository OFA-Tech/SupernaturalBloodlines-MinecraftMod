package net.ofatech.supernaturalbloodlines.core.appearance;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Optional;
import net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs.Kind;
import net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs.Tab;
import org.junit.jupiter.api.Test;

class ScreenRedirectTest {
    private static final String VAMPIRE = "de.teamlapen.vampirism.client.gui.screens.VampirePlayerAppearanceScreen";
    private static final String WEREWOLF = "de.teamlapen.werewolves.client.gui.WerewolfPlayerAppearanceScreen";

    @Test
    void theTwoPlayerAppearanceScreensGoToTheirOwnStudioTab() {
        assertEquals(Optional.of(new Tab(Kind.VAMPIRE, "")), ScreenRedirect.tabFor(VAMPIRE, false));
        assertEquals(Optional.of(new Tab(Kind.WEREWOLF, "")), ScreenRedirect.tabFor(WEREWOLF, false));
        assertEquals(VAMPIRE, ScreenRedirect.VAMPIRE_SCREEN);
        assertEquals(WEREWOLF, ScreenRedirect.WEREWOLF_SCREEN);
    }

    @Test
    void minionScreensAndEverythingElseAreLeftAlone() {
        for (String other : List.of("de.teamlapen.vampirism.client.gui.screens.VampireMinionAppearanceScreen", "de.teamlapen.vampirism.client.gui.screens.HunterMinionAppearanceScreen",
                "de.teamlapen.vampirism.client.gui.screens.AppearanceScreen", "net.minecraft.client.gui.screens.TitleScreen", "", "VampirePlayerAppearanceScreen")) {
            assertEquals(Optional.empty(), ScreenRedirect.tabFor(other, false), other);
        }
        assertEquals(Optional.empty(), ScreenRedirect.tabFor(null, false));
    }

    @Test
    void theStudiosOwnOpenLetsTheModsScreenThrough() {
        assertEquals(Optional.empty(), ScreenRedirect.tabFor(WEREWOLF, true), "or the Studio's Open Werewolves' screen button would loop");
        assertEquals(Optional.empty(), ScreenRedirect.tabFor(VAMPIRE, true));
    }

    @Test
    void aScreenThatExtendsOneOfThemIsRedirectedToo() {
        // the first class of the chain (the screen's own, then its parents) that is one of the two decides
        assertEquals(Optional.of(new Tab(Kind.VAMPIRE, "")), ScreenRedirect.tabForChain(List.of("com.example.FancyAppearance", VAMPIRE, "de.teamlapen.vampirism.client.gui.screens.AppearanceScreen", "net.minecraft.client.gui.screens.Screen"), false));
        assertEquals(Optional.empty(), ScreenRedirect.tabForChain(List.of("de.teamlapen.vampirism.client.gui.screens.VampireMinionAppearanceScreen", "de.teamlapen.vampirism.client.gui.screens.AppearanceScreen"), false));
        assertEquals(Optional.empty(), ScreenRedirect.tabForChain(List.of(VAMPIRE), true));
        assertEquals(Optional.empty(), ScreenRedirect.tabForChain(List.of(), false));
    }
}
