package net.ofatech.supernaturalbloodlines.core.copied;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

class AbilityTableTest {
    private static ResourceLocation id(String s) {
        return ResourceLocation.parse(s);
    }

    private static AbilityTable of(String... jsons) {
        List<AbilityTable.Source> sources = new java.util.ArrayList<>();
        for (int i = 0; i < jsons.length; i++) {
            sources.add(new AbilityTable.Source("file" + i, jsons[i]));
        }
        return AbilityTable.parse(sources);
    }

    private static final String BLAZE = "{\"entries\":{\"minecraft:blaze\":{\"traits\":[\"fire_immune\"],"
            + "\"abilities\":[{\"kind\":\"fire_bolt\",\"cost\":400,\"cooldown\":60,\"power\":1.0}]}}}";

    @Test
    void parsesAnEntry() {
        MobEntry e = of(BLAZE).entry(id("minecraft:blaze")).orElseThrow();
        assertEquals(List.of("fire_immune"), e.traits());
        assertEquals(List.of(new AbilityDef("fire_bolt", 400, 60, 1.0)), e.abilities());
        assertTrue(of(BLAZE).problems().isEmpty());
        assertTrue(of(BLAZE).entry(id("minecraft:cow")).isEmpty());
    }

    @Test
    void laterFileOverridesEarlier() {
        String later = "{\"entries\":{\"minecraft:blaze\":{\"traits\":[],\"abilities\":[]}}}";
        MobEntry e = of(BLAZE, later).entry(id("minecraft:blaze")).orElseThrow();
        assertTrue(e.traits().isEmpty() && e.abilities().isEmpty());
    }

    @Test
    void badEntriesAreDroppedAndCapped() {
        String json = "{\"entries\":{"
                + "\"minecraft:a\":{\"traits\":[\"fire_immune\",\"nonsense\"],\"abilities\":[{\"kind\":\"nope\"},{\"kind\":\"flap\"}]},"
                + "\"minecraft:b\":{\"abilities\":[{\"kind\":\"flap\"},{\"kind\":\"leap\"},{\"kind\":\"blink\"}]},"
                + "\"minecraft:c\":{\"traits\":[\"fire_immune\",\"no_fall\",\"swimmer\",\"step_up\",\"swift\"]},"
                + "\"minecraft:d\":{\"abilities\":[{\"kind\":\"flap\",\"cost\":-5,\"cooldown\":1,\"power\":500}]},"
                + "\"minecraft:e\":{\"abilities\":[{\"kind\":\"flap\",\"cost\":1},{\"kind\":\"flap\",\"cost\":2}]},"
                + "\"Not A Type\":{\"traits\":[\"swift\"]}}}";
        AbilityTable t = of(json);
        MobEntry a = t.entry(id("minecraft:a")).orElseThrow();
        assertEquals(List.of("fire_immune"), a.traits());
        assertEquals(1, a.abilities().size());
        assertEquals("flap", a.abilities().get(0).kind());
        assertEquals(2, t.entry(id("minecraft:b")).orElseThrow().abilities().size());
        assertEquals(4, t.entry(id("minecraft:c")).orElseThrow().traits().size());
        AbilityDef d = t.entry(id("minecraft:d")).orElseThrow().abilities().get(0);
        assertEquals(new AbilityDef("flap", 0, 20, 100.0), d);
        assertEquals(1, t.entry(id("minecraft:e")).orElseThrow().abilities().size());
        assertEquals(1, t.entry(id("minecraft:e")).orElseThrow().abilities().get(0).cost());
        assertFalse(t.problems().isEmpty());
    }

    @Test
    void aBrokenSourceLeavesTheOthersLoaded() {
        AbilityTable t = of("{ not json", BLAZE, "[1,2]", "{\"entries\":5}");
        assertTrue(t.entry(id("minecraft:blaze")).isPresent());
        assertEquals(1, t.size());
        assertFalse(t.problems().isEmpty());
    }
}
