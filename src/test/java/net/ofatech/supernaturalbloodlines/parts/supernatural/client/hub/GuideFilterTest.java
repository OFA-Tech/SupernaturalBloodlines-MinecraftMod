package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class GuideFilterTest {
    @Test
    void chipsKeepOnlyWhatTheySay() {
        GuideFilter.State all = GuideFilter.State.ALL;
        assertTrue(GuideFilter.keep(all, "minecraft", false, false));
        assertTrue(GuideFilter.keep(all.found(GuideFilter.Found.FOUND), "minecraft", true, false));
        assertFalse(GuideFilter.keep(all.found(GuideFilter.Found.FOUND), "minecraft", false, false));
        assertTrue(GuideFilter.keep(all.found(GuideFilter.Found.UNKNOWN), "minecraft", false, false));
        assertFalse(GuideFilter.keep(all.mod("vampirism"), "minecraft", true, false));
        assertTrue(GuideFilter.keep(all.mod("vampirism"), "vampirism", true, false));
        assertTrue(GuideFilter.keep(all.kind(GuideFilter.Kind.BOSSES), "minecraft", true, true));
        assertFalse(GuideFilter.keep(all.kind(GuideFilter.Kind.BOSSES), "minecraft", true, false));
        assertFalse(GuideFilter.keep(all.kind(GuideFilter.Kind.CREATURES), "minecraft", true, true));
    }

    @Test
    void aNewFilterStartsAtTheFirstPageAndTheKeySaysSo() {
        GuideFilter.State on3 = GuideFilter.State.ALL.page(2);
        assertEquals(0, on3.found(GuideFilter.Found.FOUND).page());
        assertEquals(0, on3.sort(GuideFilter.Sort.AZ).page());
        assertFalse(on3.key().equals(GuideFilter.State.ALL.key()));
    }

    @Test
    void pagesCutTheListAndClamp() {
        List<Integer> lines = IntStream.range(0, GuideFilter.PAGE * 2 + 5).boxed().toList();
        assertEquals(3, GuideFilter.pages(lines.size()));
        assertEquals(1, GuideFilter.pages(0));
        assertEquals(GuideFilter.PAGE, GuideFilter.page(lines, 0).size());
        assertEquals(5, GuideFilter.page(lines, 2).size());
        assertEquals(GuideFilter.page(lines, 2), GuideFilter.page(lines, 9), "a page past the end shows the last");
        assertEquals(List.of("a", "b"), GuideFilter.mods(List.of("a", "a", "b", "a")));
    }
}
