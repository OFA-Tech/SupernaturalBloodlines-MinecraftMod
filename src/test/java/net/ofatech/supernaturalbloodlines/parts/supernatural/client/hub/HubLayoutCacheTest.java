package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub;

import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.util.List;
import net.ofatech.supernaturalbloodlines.shared.hub.HubPage;
import net.ofatech.supernaturalbloodlines.shared.hub.HubTheme;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.theme.GrimoireTheme;
import org.junit.jupiter.api.Test;

/**
 * Regression test for Task 3.1 (Plan 24 Phase 3): HubScreen caches the layout and keys it on the screen size and the page and launcher counts. Each of
 * those inputs must change the layout itself (not only give a new object), or a cache keyed on it would be needless, and one missing from the key would show
 * a stale layout.
 */
class HubLayoutCacheTest {

    private static final HubTheme THEME = new GrimoireTheme();
    private static final List<HubPage> VISIBLE = List.of(HubPage.HOME, HubPage.SKILLS, HubPage.PATH);

    @Test
    void widthChangesTheFrame() {
        assertNotEquals(THEME.layout(1920, 1080, VISIBLE, 2).frame(), THEME.layout(1280, 1080, VISIBLE, 2).frame(), "the width changed nothing");
    }

    @Test
    void heightChangesTheFrame() {
        assertNotEquals(THEME.layout(1920, 1080, VISIBLE, 2).frame(), THEME.layout(1920, 720, VISIBLE, 2).frame(), "the height changed nothing");
    }

    @Test
    void visibleCountChangesTheTabs() {
        assertNotEquals(THEME.layout(1920, 1080, VISIBLE, 2).tabs().size(), THEME.layout(1920, 1080, List.of(HubPage.HOME, HubPage.SKILLS), 2).tabs().size(),
                "one page fewer kept the tab count");
    }

    @Test
    void launcherCountChangesTheSeals() {
        assertNotEquals(THEME.layout(1920, 1080, VISIBLE, 2).seals().size(), THEME.layout(1920, 1080, VISIBLE, 3).seals().size(), "one launcher more kept the seal count");
    }
}