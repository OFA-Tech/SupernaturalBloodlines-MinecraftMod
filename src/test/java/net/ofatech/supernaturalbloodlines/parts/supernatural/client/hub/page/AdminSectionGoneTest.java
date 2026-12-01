package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class AdminSectionGoneTest {
    @Test
    void theShownSectionThatGoesAwayIsNamedUntilItComesBack() {
        List<String> gone = AdminPage.gone(List.of(), "bosses", List.of("core", "debug"));
        assertEquals(List.of("bosses"), gone);
        // the page now shows core; bosses is still off
        assertEquals(List.of("bosses"), AdminPage.gone(gone, "core", List.of("core", "debug")));
        // bosses is back: the note clears
        assertEquals(List.of(), AdminPage.gone(gone, "core", List.of("core", "bosses", "debug")));
    }

    @Test
    void noSectionWentAwayNoNote() {
        assertEquals(List.of(), AdminPage.gone(List.of(), "core", List.of("core", "debug")));
    }

    @Test
    void aSecondSectionGoingOffKeepsTheFirstNamedOldestFirst() {
        List<String> gone = AdminPage.gone(List.of(), "bosses", List.of("core", "debug"));
        // the page moved to core, then core goes off too while bosses is still off
        gone = AdminPage.gone(gone, "core", List.of("debug"));
        assertEquals(List.of("bosses", "core"), gone);
        // core comes back, bosses stays off: only bosses is named
        assertEquals(List.of("bosses"), AdminPage.gone(gone, "debug", List.of("core", "debug")));
        // bosses comes back, core stays off: only core is named
        assertEquals(List.of("core"), AdminPage.gone(gone, "debug", List.of("bosses", "debug")));
        // both back: the note clears
        assertEquals(List.of(), AdminPage.gone(gone, "debug", List.of("core", "bosses", "debug")));
    }

    @Test
    void aSectionStillOffIsNamedOnce() {
        assertEquals(List.of("bosses"), AdminPage.gone(List.of("bosses"), "bosses", List.of("debug")));
    }
}
