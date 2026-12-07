package net.ofatech.supernaturalbloodlines.core.group.clan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Owner rule (2026-12-07): a Charter's cost line may name a tag ({@code #c:storage_blocks/gold}), so another mod's block of gold pays. */
class CharterCostTagTest {
    @Test
    void aLineMayNameATagWithACount() {
        CharterCost.Entry entry = CharterCost.parseLine("#c:storage_blocks/gold=2").orElseThrow();
        assertEquals(new CharterCost.Entry("#c:storage_blocks/gold", 2), entry);
        assertTrue(entry.isTag());
        assertEquals("c:storage_blocks/gold", entry.id());
    }

    @Test
    void anItemLineIsNotATag() {
        CharterCost.Entry entry = CharterCost.parseLine("minecraft:gold_ingot").orElseThrow();
        assertFalse(entry.isTag());
        assertEquals("minecraft:gold_ingot", entry.id());
    }

    @Test
    void theDefaultTakesTheGoldTagAndNotOneBlock() {
        assertEquals(List.of("minecraft:writable_book", "#c:storage_blocks/gold"), CharterCost.DEFAULT);
        assertEquals(2, CharterCost.defaults().size());
    }

    @Test
    void aTagLineIsKeptWithoutAnItemLookupAndAnOddOneIsWarnedAbout() {
        List<String> warned = new ArrayList<>();
        List<CharterCost.Entry> out = CharterCost.parse(List.of("#c:ingots/gold=3", "#", "##c:x", "minecraft:nope"), id -> !id.equals("minecraft:nope"), warned::add);
        assertEquals(List.of(new CharterCost.Entry("#c:ingots/gold", 3)), out);
        assertEquals(3, warned.size(), warned.toString());
    }
}
