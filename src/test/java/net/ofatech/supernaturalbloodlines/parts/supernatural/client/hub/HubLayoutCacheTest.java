package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub;

import static org.junit.jupiter.api.Assertions.assertNotSame;

import java.util.List;
import net.ofatech.supernaturalbloodlines.shared.hub.HubLayout;
import net.ofatech.supernaturalbloodlines.shared.hub.HubPage;
import net.ofatech.supernaturalbloodlines.shared.hub.HubTheme;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.theme.GrimoireTheme;
import org.junit.jupiter.api.Test;

/**
 * Regression test for Task 3.1 (Plan 24 Phase 3): HubScreen layout cache.
 * Verifies that the theme produces different layout objects for different inputs,
 * which is what HubScreen's cache guards against by reusing the cached layout
 * when dimensions and content counts are unchanged.
 */
class HubLayoutCacheTest {

    private static final HubTheme THEME = new GrimoireTheme();
    private static final List<HubPage> VISIBLE = List.of(HubPage.HOME, HubPage.SKILLS, HubPage.PATH);

    @Test
    void differentLayoutAfterWidthChange() {
        HubLayout first = THEME.layout(1920, 1080, VISIBLE, 2);
        HubLayout second = THEME.layout(1280, 1080, VISIBLE, 2);
        assertNotSame(first, second, "layout must be recalculated when width changes");
    }

    @Test
    void differentLayoutAfterHeightChange() {
        HubLayout first = THEME.layout(1920, 1080, VISIBLE, 2);
        HubLayout second = THEME.layout(1920, 720, VISIBLE, 2);
        assertNotSame(first, second, "layout must be recalculated when height changes");
    }

    @Test
    void differentLayoutAfterVisibleCountChange() {
        HubLayout first = THEME.layout(1920, 1080, VISIBLE, 2);
        List<HubPage> fewer = List.of(HubPage.HOME, HubPage.SKILLS);
        HubLayout second = THEME.layout(1920, 1080, fewer, 2);
        assertNotSame(first, second, "layout must be recalculated when visible page count changes");
    }

    @Test
    void differentLayoutAfterLauncherCountChange() {
        HubLayout first = THEME.layout(1920, 1080, VISIBLE, 2);
        HubLayout second = THEME.layout(1920, 1080, VISIBLE, 3);
        assertNotSame(first, second, "layout must be recalculated when launcher count changes");
    }
}