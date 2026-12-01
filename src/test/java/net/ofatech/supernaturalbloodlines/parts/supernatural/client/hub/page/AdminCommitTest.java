package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.ofatech.supernaturalbloodlines.shared.admin.SettingKind;
import net.ofatech.supernaturalbloodlines.shared.admin.SettingValue;
import org.junit.jupiter.api.Test;

class AdminCommitTest {
    @Test
    void aTypeRefusalKeepsWhatWasTyped() {
        AdminPage page = new AdminPage();
        assertTrue(page.accept("core:x", SettingKind.INT, "twelve").isEmpty());
        assertEquals("twelve", page.draft("core:x"), "the box shows the typed text next to the refusal");
    }

    @Test
    void aNumberThatParsesIsSentAndKept() {
        AdminPage page = new AdminPage();
        assertEquals(new SettingValue.Int(12), page.accept("core:x", SettingKind.INT, "12").orElseThrow());
        assertEquals("12", page.draft("core:x"));
    }
}
