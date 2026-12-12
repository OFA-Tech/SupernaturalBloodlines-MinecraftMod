package net.ofatech.supernaturalbloodlines.core.raceform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.ofatech.supernaturalbloodlines.core.raceform.FamilyTable.Source;
import org.junit.jupiter.api.Test;

class FamilyTableTest {
    private static final String NO_FALLBACK = "{\"patterns\":[]}";

    private static final String TENSURA = """
            {"families":{"goblin":{"look":"creature","route":{"kind":"evolution","races":["tensura:hobgoblin"]},"slow":{"rite":"second_shape"}}},
             "races":{"tensura:goblin":"goblin","tensura:saint_goblin":{"family":"goblin","tier":2,"creature":"tensura:goblin"}}}""";

    private static FamilyTable of(String... json) {
        return FamilyTable.parse(java.util.Arrays.stream(json).map(j -> new Source("s", j)).toList(), NO_FALLBACK);
    }

    @Test
    void parsesFamiliesAndRaces() {
        var t = of(TENSURA);
        var r = t.resolve("tensura:goblin").orElseThrow();
        assertEquals("goblin", r.family().id());
        assertEquals(1, r.tier());
        assertFalse(r.fromFallback());
        assertEquals(Look.CREATURE, r.family().look());
        assertEquals(new FormRoute.Evolution(List.of("tensura:hobgoblin")), r.family().route());
        var saint = t.resolve("tensura:saint_goblin").orElseThrow();
        assertEquals(2, saint.tier());
        assertEquals("tensura:goblin", saint.creature().orElseThrow());
        assertTrue(t.problems().isEmpty(), t.problems().toString());
    }

    @Test
    void unknownRaceResolvesToEmpty() {
        assertTrue(of(TENSURA).resolve("nosuch:thing").isEmpty());
    }

    @Test
    void laterSourceOverridesEarlier() {
        String a = "{\"families\":{\"a\":{\"look\":\"pieces\"},\"b\":{\"look\":\"pieces\"}},\"races\":{\"x:r\":\"a\"}}";
        String b = "{\"races\":{\"x:r\":\"b\"}}";
        var t = of(a, b);
        assertEquals("b", t.resolve("x:r").orElseThrow().family().id());
        assertEquals(1, t.problems().stream().filter(p -> p.contains("overrides")).count(), t.problems().toString());
    }

    @Test
    void fallbackAppliesOnlyWithoutARow() {
        String src = "{\"families\":{\"wolf\":{\"look\":\"creature\"},\"other\":{\"look\":\"pieces\"}},\"races\":{\"mysticism:pet_wolf\":\"other\"}}";
        String fb = "{\"patterns\":[{\"regex\":\"mysticism:.*wolf.*\",\"family\":\"wolf\"}]}";
        var t = FamilyTable.parse(List.of(new Source("s", src)), fb);
        var guessed = t.resolve("mysticism:star_wolf").orElseThrow();
        assertEquals("wolf", guessed.family().id());
        assertTrue(guessed.fromFallback());
        var row = t.resolve("mysticism:pet_wolf").orElseThrow();
        assertEquals("other", row.family().id());
        assertFalse(row.fromFallback());
    }

    @Test
    void fallbackGuessesTierFromId() {
        String src = "{\"families\":{\"wolf\":{\"look\":\"creature\"}}}";
        String fb = "{\"patterns\":[{\"regex\":\".*wolf.*\",\"family\":\"wolf\"}]}";
        var t = FamilyTable.parse(List.of(new Source("s", src)), fb);
        assertEquals(3, t.resolve("x:divine_wolf").orElseThrow().tier());
        assertEquals(3, t.resolve("x:deity_wolf").orElseThrow().tier());
        assertEquals(2, t.resolve("x:saint_wolf").orElseThrow().tier());
        assertEquals(1, t.resolve("x:wolf").orElseThrow().tier());
    }

    @Test
    void unchangedFamilyHasNoRoute() {
        var t = of("{\"families\":{\"human\":{\"look\":\"none\",\"human\":\"unchanged\",\"route\":{\"kind\":\"rite\",\"rite\":\"feast\"}}},\"races\":{\"tensura:human\":\"human\"}}");
        var f = t.resolve("tensura:human").orElseThrow().family();
        assertTrue(f.unchanged());
        assertInstanceOf(FormRoute.None.class, f.route());
    }

    @Test
    void badRouteIsDroppedAndReported() {
        var t = of("{\"families\":{\"x\":{\"look\":\"pieces\",\"route\":{\"kind\":\"teleport\"}}},\"races\":{\"a:b\":\"x\"}}");
        assertInstanceOf(FormRoute.None.class, t.resolve("a:b").orElseThrow().family().route());
        assertEquals(1, t.problems().size(), t.problems().toString());
    }

    @Test
    void slowRiteIsParsed() {
        var f = of(TENSURA).resolve("tensura:goblin").orElseThrow().family();
        assertEquals(new FormRoute.Rite("second_shape"), f.slow().orElseThrow());
    }

    @Test
    void routesAndDimsAndFlagsParse() {
        var t = of("{\"families\":{\"s\":{\"look\":\"addon\",\"renders_itself\":true,\"dims\":{\"width\":0.6,\"height\":0.8,\"eye\":0.7},\"route\":{\"kind\":\"skill\",\"skill\":\"tensura_kumodesu:humanification\"}},"
                + "\"d\":{\"look\":\"creature\",\"route\":{\"kind\":\"possession\"}}},\"races\":{\"k:s\":\"s\",\"k:d\":\"d\"}}");
        var s = t.resolve("k:s").orElseThrow().family();
        assertTrue(s.rendersItself());
        assertEquals(new Dims(0.6f, 0.8f, 0.7f), s.dims().orElseThrow());
        assertEquals(new FormRoute.Skill("tensura_kumodesu:humanification"), s.route());
        assertEquals(new FormRoute.Possession(), t.resolve("k:d").orElseThrow().family().route());
    }

    @Test
    void emptyTableResolvesNothing() {
        assertTrue(FamilyTable.EMPTY.resolve("tensura:slime").isEmpty());
        assertTrue(FamilyTable.EMPTY.problems().isEmpty());
    }

    @Test
    void aSourceThatDoesNotParseIsSkippedAndReported() {
        var t = of("{not json", TENSURA);
        assertTrue(t.resolve("tensura:goblin").isPresent());
        assertEquals(1, t.problems().size(), t.problems().toString());
    }

    @Test
    void perRaceDimsOverrideTakesPriorityOverFamilyDims() {
        String src = "{\"families\":{\"dragon\":{\"look\":\"creature\",\"dims\":{\"width\":2.2,\"height\":2.0,\"eye\":1.6}}},"
                + "\"races\":{\"x:divine_dragon\":{\"family\":\"dragon\",\"dims\":{\"width\":2.8,\"height\":2.6,\"eye\":2.2}},\"x:other_dragon\":\"dragon\"}}";
        var t = of(src);
        var divine = t.resolve("x:divine_dragon").orElseThrow();
        assertEquals(new Dims(2.8f, 2.6f, 2.2f), divine.raceDims().orElseThrow(), "per-race dims override");
        assertEquals(new Dims(2.2f, 2.0f, 1.6f), divine.family().dims().orElseThrow(), "family dims unchanged");
        var other = t.resolve("x:other_dragon").orElseThrow();
        assertTrue(other.raceDims().isEmpty(), "no per-race dims for plain string row");
        assertEquals(new Dims(2.2f, 2.0f, 1.6f), other.family().dims().orElseThrow());
    }
}
