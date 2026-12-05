package net.ofatech.supernaturalbloodlines.shared.hub;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class OtherModsTest {
    private static OtherMods.Opener opener(boolean works, AtomicInteger opened) {
        return new OtherMods.Opener() {
            public boolean works() {
                return works;
            }

            public void open() {
                opened.incrementAndGet();
            }
        };
    }

    @AfterEach
    void clear() {
        OtherMods.clear();
    }

    @Test
    void onlyAWorkingEntryHasAButton() {
        OtherMods.install(new OtherMods.Entry("a", "mod_a", "key.a", "label.a"), opener(true, new AtomicInteger()));
        OtherMods.install(new OtherMods.Entry("b", "mod_b", "key.b", "label.b"), opener(false, new AtomicInteger()));
        assertEquals(List.of("a"), OtherMods.installed().stream().map(OtherMods.Entry::id).toList());
        assertEquals(Set.of("key.a"), OtherMods.replacedKeys());
    }

    @Test
    void noModsInstalledMeansNoPage() {
        assertTrue(OtherMods.installed().isEmpty());
        assertTrue(OtherMods.replacedKeys().isEmpty());
    }

    @Test
    void aBlockedButtonCarriesItsReason() {
        OtherMods.Entry a = new OtherMods.Entry("a", "mod_a", "key.a", "label.a");
        OtherMods.Entry b = new OtherMods.Entry("b", "mod_b", "key.b", "label.b");
        List<OtherMods.Button> buttons = OtherMods.plan(List.of(a, b), Map.of("b", "why.b"));
        assertTrue(buttons.get(0).enabled());
        assertFalse(buttons.get(1).enabled());
        assertEquals("why.b", buttons.get(1).why());
    }

    @Test
    void openingRunsTheOpenerOnlyWhenItWorks() {
        AtomicInteger opened = new AtomicInteger();
        OtherMods.install(new OtherMods.Entry("a", "mod_a", "key.a", "label.a"), opener(true, opened));
        OtherMods.install(new OtherMods.Entry("b", "mod_b", "key.b", "label.b"), opener(false, opened));
        assertTrue(OtherMods.open("a"));
        assertFalse(OtherMods.open("b"));
        assertFalse(OtherMods.open("nothing"));
        assertEquals(1, opened.get());
    }
}
