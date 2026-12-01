package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import org.junit.jupiter.api.Test;

class AdminSectionGoneTest {
    @Test
    void theShownSectionThatGoesAwayIsNamedUntilItComesBack() {
        String gone = AdminPage.gone(null, "bosses", List.of("core", "debug"));
        assertEquals("bosses", gone);
        // the page now shows core; bosses is still off
        assertEquals("bosses", AdminPage.gone(gone, "core", List.of("core", "debug")));
        // bosses is back: the note clears
        assertNull(AdminPage.gone(gone, "core", List.of("core", "bosses", "debug")));
    }

    @Test
    void noSectionWentAwayNoNote() {
        assertNull(AdminPage.gone(null, "core", List.of("core", "debug")));
    }
}
