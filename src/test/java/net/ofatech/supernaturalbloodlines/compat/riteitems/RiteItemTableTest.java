package net.ofatech.supernaturalbloodlines.compat.riteitems;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

class RiteItemTableTest {
    private static ResourceLocation id(String s) {
        return ResourceLocation.parse(s);
    }

    private static RiteItemTable table(String... jsons) {
        List<RiteItemTable.Source> sources = new java.util.ArrayList<>();
        for (int i = 0; i < jsons.length; i++) {
            sources.add(new RiteItemTable.Source("file" + i, jsons[i]));
        }
        return RiteItemTable.parse(sources);
    }

    @Test
    void anEntryNamesTheTagThatFillsAnItem() {
        RiteItemTable t = table("{\"items\": {\"minecraft:amethyst_shard\": \"c:gems/amethyst\"}}");
        assertEquals(List.of(id("c:gems/amethyst")), t.tagsOf(id("minecraft:amethyst_shard")));
        assertEquals(1, t.size());
        assertTrue(t.problems().isEmpty(), t.problems().toString());
    }

    @Test
    void aValueMayBeAListOfTags() {
        RiteItemTable t = table("{\"items\": {\"werewolves:wolfsbane\": [\"a:one\", \"a:two\"]}}");
        assertEquals(List.of(id("a:one"), id("a:two")), t.tagsOf(id("werewolves:wolfsbane")));
    }

    @Test
    void theTableIsOneWay() {
        RiteItemTable t = table("{\"items\": {\"minecraft:gold_ingot\": \"c:ingots/gold\"}}");
        assertTrue(t.tagsOf(id("othermod:gold_bar")).isEmpty(), "a tag member got an entry of its own");
        assertFalse(t.accepts(id("othermod:gold_bar"), false, tag -> true), "a tag member's slot was filled by the named item");
    }

    @Test
    void filesMergeTheTagsOfOneItemWithoutRepeats() {
        RiteItemTable t = table("{\"items\": {\"minecraft:bone\": \"c:bones\"}}", "{\"items\": {\"minecraft:bone\": [\"c:bones\", \"b:more_bones\"]}}");
        assertEquals(List.of(id("c:bones"), id("b:more_bones")), t.tagsOf(id("minecraft:bone")));
    }

    @Test
    void aBadLineIsReportedAndTheRestOfTheFileStillLoads() {
        RiteItemTable t = table("{\"items\": {\"Not An Id\": \"c:bones\", \"minecraft:bone\": \"c:bones\", \"minecraft:stick\": 5, \"minecraft:string\": \"#c:strings\","
                + " \"minecraft:feather\": \"c:feathers\"}}");
        assertEquals(Set.of(id("minecraft:bone"), id("minecraft:feather")), t.items());
        assertEquals(3, t.problems().size(), t.problems().toString());
    }

    @Test
    void aFileThatIsNotAnObjectWithItemsIsAProblemNotACrash() {
        RiteItemTable t = table("[1, 2]", "{\"nothing\": {}}", "{ broken", "{\"items\": [1]}");
        assertEquals(0, t.size());
        assertEquals(4, t.problems().size(), t.problems().toString());
    }

    @Test
    void anItemFilledByATagMemberWhenItHasNoComponents() {
        RiteItemTable t = table("{\"items\": {\"minecraft:diamond\": \"c:gems/diamond\"}}");
        Predicate<ResourceLocation> inDiamonds = tag -> tag.equals(id("c:gems/diamond"));
        assertTrue(t.accepts(id("minecraft:diamond"), false, inDiamonds));
        assertFalse(t.accepts(id("minecraft:diamond"), false, tag -> false), "an item outside the tag was accepted");
        assertFalse(t.accepts(id("minecraft:diamond"), true, inDiamonds), "a requirement with components must stay exact");
        assertFalse(t.accepts(id("minecraft:emerald"), false, inDiamonds), "an item with no entry was accepted");
    }

    @Test
    void aMasteryKindIsTheNeededIdTheStackFillsOrItsOwnId() {
        RiteItemTable t = table("{\"items\": {\"minecraft:diamond_block\": \"c:storage_blocks/diamond\", \"minecraft:netherite_ingot\": \"c:ingots/netherite\"}}");
        Set<String> need = Set.of("minecraft:diamond_block", "minecraft:echo_shard");
        Predicate<ResourceLocation> diamondBlocks = tag -> tag.equals(id("c:storage_blocks/diamond"));
        assertEquals("minecraft:diamond_block", t.kindOf("othermod:diamond_cube", diamondBlocks, need));
        assertEquals("minecraft:diamond_block", t.kindOf("minecraft:diamond_block", tag -> false, need));
        assertEquals("minecraft:echo_shard", t.kindOf("minecraft:echo_shard", tag -> false, need));
        assertEquals("othermod:other", t.kindOf("othermod:other", tag -> false, need), "an item that fills nothing keeps its own id");
        assertEquals("othermod:diamond_cube", t.kindOf("othermod:diamond_cube", diamondBlocks, Set.of("minecraft:echo_shard")),
                "a tag member of a kind the rite does not name is not that kind");
    }
}
