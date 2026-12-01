package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.ofatech.supernaturalbloodlines.shared.admin.AdminRows;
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

    @Test
    void aStepAfterATypeRefusalKeepsTheTextAndTheRefusal() {
        AdminPage page = new AdminPage();
        AdminRows.Row row = new AdminRows.Row("core:x", SettingKind.INT, new SettingValue.Int(10), new SettingValue.Int(0), true, 0, 100, List.of(), false, false);
        page.accept(row.id(), row.kind(), "abc");
        page.step(row, 1);
        assertEquals("abc", page.draft(row.id()), "the refused text was replaced by a step");
        assertTrue(page.refused(row.id()), "the refusal was cleared silently");
        assertEquals("supernaturalbloodlines.admin.refused.type", page.why(row.id()));
    }

    @Test
    void aStepFromAParseableDraftClearsAnEarlierRefusal() {
        AdminPage page = new AdminPage();
        AdminRows.Row row = new AdminRows.Row("core:x", SettingKind.INT, new SettingValue.Int(10), new SettingValue.Int(0), true, 0, 100, List.of(), false, false);
        page.accept(row.id(), row.kind(), "abc");
        page.accept(row.id(), row.kind(), "20");
        page.step(row, 1);
        assertEquals("21", page.draft(row.id()));
        assertFalse(page.refused(row.id()));
    }

    @Test
    void aStepFromANonFiniteDoubleStartsFromTheSavedValue() {
        AdminPage page = new AdminPage();
        AdminRows.Row row = new AdminRows.Row("core:d", SettingKind.DOUBLE, new SettingValue.Dbl(0.5), new SettingValue.Dbl(0), true, 0, 1, List.of(), false, false);
        page.accept(row.id(), row.kind(), "NaN");
        page.step(row, 1);
        assertEquals("0.55", page.draft(row.id()), "+ on a saved 0.5 gives 0.55, not NaN");
        page.accept(row.id(), row.kind(), "Infinity");
        page.step(row, -1);
        assertEquals("0.45", page.draft(row.id()));
    }

    @Test
    void aStepWhileTypingStepsTheTypedTextAndEndsTheEdit() {
        AdminPage page = new AdminPage();
        AdminRows.Row row = new AdminRows.Row("core:x", SettingKind.INT, new SettingValue.Int(10), new SettingValue.Int(0), true, 0, 1000, List.of(), false, false);
        page.edit(row);
        page.charTyped('5', 0);
        page.step(row, 1);
        assertEquals("106", page.draft(row.id()), "+ while the box shows 105 gives 106, not 11 from the old draft");
        assertFalse(page.charTyped('9', 0), "the edit ended, so the box shows the stepped value");
    }

    @Test
    void aStepOnUnparseableTypedTextKeepsTheEditAndMarksItRefused() {
        AdminPage page = new AdminPage();
        AdminRows.Row row = new AdminRows.Row("core:x", SettingKind.INT, new SettingValue.Int(10), new SettingValue.Int(0), true, 0, 1000, List.of(), false, false);
        page.edit(row);
        page.charTyped('x', 0);
        page.step(row, 1);
        assertNull(page.draft(row.id()), "no step was taken");
        assertTrue(page.refused(row.id()), "the typed text is marked refused");
        assertTrue(page.charTyped('9', 0), "the edit stays open with the typed text");
    }

    @Test
    void anAcceptedValueClearsAnEarlierTypeRefusal() {
        AdminPage page = new AdminPage();
        page.accept("core:x", SettingKind.INT, "twelve");
        assertTrue(page.refused("core:x"));
        page.accept("core:x", SettingKind.INT, "12");
        assertFalse(page.refused("core:x"), "the box is no longer marked refused");
        assertNull(page.why("core:x"), "the type refusal text is gone");
    }
}
