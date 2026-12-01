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
    void aStepFromANonFiniteDoubleKeepsItRefusedAsTheServerWould() {
        AdminPage page = new AdminPage();
        AdminRows.Row row = new AdminRows.Row("core:d", SettingKind.DOUBLE, new SettingValue.Dbl(0.5), new SettingValue.Dbl(0), true, 0, 1, List.of(), false, false);
        for (String text : List.of("NaN", "Infinity", "1e400")) {
            page.accept(row.id(), row.kind(), text);
            page.step(row, 1);
            assertEquals(text, page.draft(row.id()), "the non-finite text was replaced by a step");
            assertTrue(page.refused(row.id()));
            assertEquals("supernaturalbloodlines.admin.refused.type", page.why(row.id()));
        }
    }

    @Test
    void aStepFromAnOutOfRangeNumberKeepsTheDraftAndSaysRange() {
        AdminPage page = new AdminPage();
        AdminRows.Row row = new AdminRows.Row("core:x", SettingKind.INT, new SettingValue.Int(10), new SettingValue.Int(0), true, 0, 100, List.of(), false, false);
        page.accept(row.id(), row.kind(), "5000");
        page.step(row, 1);
        assertEquals("5000", page.draft(row.id()), "5000 was clamped silently");
        assertTrue(page.refused(row.id()));
        assertEquals("supernaturalbloodlines.admin.refused.range", page.why(row.id()));
        page.edit(row);
        page.charTyped('7', 0);
        page.step(row, -1);
        assertEquals("50007", page.draft(row.id()), "the refused step did not keep the typed text");
        assertTrue(page.charTyped('1', 0), "the edit did not stay open after a refused step");
        // the draft is only written by a step or Apply: a second refused step shows the text typed after the first one is kept
        page.step(row, -1);
        assertEquals("500071", page.draft(row.id()), "the text typed after the refused step was dropped");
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
        assertEquals("10x", page.draft(row.id()), "no step was taken: the typed text is kept");
        assertTrue(page.refused(row.id()), "the typed text is marked refused");
        assertTrue(page.charTyped('9', 0), "the edit stays open with the typed text");
    }

    @Test
    void aStepOnAnEmptyBoxStepsFromTheSavedValue() {
        AdminPage page = new AdminPage();
        AdminRows.Row row = new AdminRows.Row("core:x", SettingKind.INT, new SettingValue.Int(10), new SettingValue.Int(0), true, 0, 100, List.of(), false, false);
        page.accept(row.id(), row.kind(), "  ");
        page.step(row, 1);
        assertEquals("11", page.draft(row.id()), "+ on an empty box did not step from the saved 10");
        assertFalse(page.refused(row.id()), "an empty box was refused");
    }

    @Test
    void aStepOnAnEmptyBoxStartsFromTheSavedValueClampedToTheRange() {
        AdminPage page = new AdminPage();
        AdminRows.Row row = new AdminRows.Row("core:x", SettingKind.INT, new SettingValue.Int(500), new SettingValue.Int(0), true, 0, 100, List.of(), false, false);
        page.accept(row.id(), row.kind(), "");
        page.step(row, -1);
        assertEquals("99", page.draft(row.id()), "- on an empty box with a saved 500 (max 100) did not step from 100");
        assertFalse(page.refused(row.id()), "an empty box was refused for its out-of-range saved value");
    }

    @Test
    void aWholeNumberTooLongForALongIsOutOfRange() {
        AdminPage page = new AdminPage();
        AdminRows.Row row = new AdminRows.Row("core:x", SettingKind.INT, new SettingValue.Int(10), new SettingValue.Int(0), true, 0, 100, List.of(), false, false);
        assertTrue(page.accept(row.id(), row.kind(), "99999999999999999999").isEmpty());
        assertEquals("supernaturalbloodlines.admin.refused.range", page.why(row.id()), "Apply called an overflowing whole number the wrong kind of value");
        page.step(row, 1);
        assertEquals("99999999999999999999", page.draft(row.id()));
        assertEquals("supernaturalbloodlines.admin.refused.range", page.why(row.id()), "an overflowing whole number was called the wrong kind of value");
    }

    /** Opens the box of {@code row} (it starts with the saved value), clears it and types {@code text}. */
    private static void type(AdminPage page, AdminRows.Row row, String text) {
        page.edit(row);
        for (int i = 0; i < 8; i++) {
            page.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_BACKSPACE, 0);
        }
        for (char c : text.toCharArray()) {
            page.charTyped(c, 0);
        }
    }

    private static AdminRows.Row hundred() {
        return new AdminRows.Row("core:x", SettingKind.INT, new SettingValue.Int(10), new SettingValue.Int(0), true, 0, 100, List.of(), false, false);
    }

    @Test
    void aRefusedStepWhileTypingKeepsTheTextAfterTheEditEnds() {
        AdminPage page = new AdminPage();
        AdminRows.Row row = hundred();
        type(page, row, "5000");
        page.step(row, 1);
        page.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE, 0);
        assertEquals("5000", page.draft(row.id()), "after Esc the box shows the saved value next to a warning about 5000");
        assertTrue(page.refused(row.id()));
    }

    @Test
    void applyOnAnEmptyBoxSaysTypeANumberFirst() throws Exception {
        AdminPage page = new AdminPage();
        assertTrue(page.accept("core:x", SettingKind.INT, "  ").isEmpty());
        assertEquals("supernaturalbloodlines.admin.refused.empty", page.why("core:x"));
        try (var in = new java.io.InputStreamReader(AdminCommitTest.class.getResourceAsStream("/assets/supernaturalbloodlines/lang/en_us.json"), java.nio.charset.StandardCharsets.UTF_8)) {
            assertTrue(com.google.gson.JsonParser.parseReader(in).getAsJsonObject().has("supernaturalbloodlines.admin.refused.empty"), "no en_us text for the empty refusal");
        }
    }

    @Test
    void aStepFromAnInRangeNumberClearsAnEarlierRefusedStep() {
        AdminPage page = new AdminPage();
        AdminRows.Row row = hundred();
        type(page, row, "500");
        page.step(row, 1);
        assertTrue(page.refused(row.id()), "setup: 500 was not refused");
        page.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_BACKSPACE, 0);
        page.step(row, 1);
        assertEquals("51", page.draft(row.id()));
        assertFalse(page.refused(row.id()), "the in-range step left the box refused");
        assertNull(page.why(row.id()), "the in-range step left the old reason");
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
