package net.ofatech.supernaturalbloodlines.core.copied;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CopiedRulesTest {
    @Test
    void catalogueHasTenKindsAndNineTraits() {
        assertEquals(10, Catalogue.KINDS.size());
        assertEquals(9, Catalogue.TRAITS.size());
        assertEquals(Set.of("web_shot", "venom_sting", "acid_touch"), Set.copyOf(Catalogue.KINDS.stream().filter(Catalogue::isAimed).toList()));
        assertEquals(List.of("flame_aura"), Catalogue.KINDS.stream().filter(Catalogue::isToggle).toList());
    }

    @Test
    void viewAndStateRoundTrip() {
        CopiedView v = new CopiedView(List.of("flap", "leap"), List.of("no_fall"));
        assertEquals(v, CopiedView.CODEC.parse(JsonOps.INSTANCE, CopiedView.CODEC.encodeStart(JsonOps.INSTANCE, v).getOrThrow()).getOrThrow());
        assertTrue(v.has("flap") && !v.has("blink") && v.hasTrait("no_fall"));
        CopiedState s = new CopiedState(Map.of("flap", 40L), Set.of("minecraft:zombie|analysed"), 2);
        assertEquals(s, CopiedState.CODEC.parse(JsonOps.INSTANCE, CopiedState.CODEC.encodeStart(JsonOps.INSTANCE, s).getOrThrow()).getOrThrow());
    }

    @Test
    void readyAtTheDeadlineTick() {
        CopiedState s = CopiedState.NONE.withReady("flap", 100);
        assertFalse(s.ready("flap", 99));
        assertTrue(s.ready("flap", 100));
        assertTrue(s.ready("leap", 0));
    }

    @Test
    void theTriedSetStopsAtTheCap() {
        CopiedState s = CopiedState.NONE.withTried("a", 1);
        assertEquals(1, s.tried().size());
        assertSame(s, s.withTried("b", 1));
        assertEquals(s, s.withTried("a", 1));
        assertEquals(1, s.withCopied().copied());
    }

    private static AbilityRules.Facts facts(boolean on, boolean held, boolean ready, boolean rate, double have, double cost) {
        return new AbilityRules.Facts(on, held, ready, rate, have, cost);
    }

    @Test
    void refusalsComeInOrder() {
        assertEquals(AbilityRules.Use.OFF, AbilityRules.canUse(facts(false, false, false, false, 0, 9)));
        assertEquals(AbilityRules.Use.NO_FORM, AbilityRules.canUse(facts(true, false, false, false, 0, 9)));
        assertEquals(AbilityRules.Use.COOLDOWN, AbilityRules.canUse(facts(true, true, false, false, 0, 9)));
        assertEquals(AbilityRules.Use.RATE, AbilityRules.canUse(facts(true, true, true, false, 0, 9)));
        assertEquals(AbilityRules.Use.NO_MAGICULE, AbilityRules.canUse(facts(true, true, true, true, 8.9, 9)));
        assertEquals(AbilityRules.Use.OK, AbilityRules.canUse(facts(true, true, true, true, 9, 9)));
    }

    @Test
    void scalingNeverGoesBelowOneTick() {
        assertEquals(600.0, AbilityRules.cost(400, 1.5));
        assertEquals(30, AbilityRules.cooldown(60, 0.5));
        assertEquals(1, AbilityRules.cooldown(1, 0.1));
    }

    private static CopyRules.Facts copy(boolean on, boolean gate, boolean tried, int copied, int max, boolean cand, double roll, double chance, double have) {
        return new CopyRules.Facts(on, gate, tried, copied, max, cand, roll, chance, have, 5000);
    }

    @Test
    void copyDecisionOrder() {
        assertEquals(CopyRules.Copy.OFF, CopyRules.decide(copy(false, false, true, 9, 1, false, 1, 0, 0)));
        assertEquals(CopyRules.Copy.NO_GATE, CopyRules.decide(copy(true, false, true, 9, 1, false, 1, 0, 0)));
        assertEquals(CopyRules.Copy.TRIED, CopyRules.decide(copy(true, true, true, 9, 1, false, 1, 0, 0)));
        assertEquals(CopyRules.Copy.CAP, CopyRules.decide(copy(true, true, false, 5, 5, false, 1, 0, 0)));
        assertEquals(CopyRules.Copy.NO_CANDIDATE, CopyRules.decide(copy(true, true, false, 0, 5, false, 0, 1, 99999)));
        assertEquals(CopyRules.Copy.FAILED, CopyRules.decide(copy(true, true, false, 0, 5, true, 0.1, 0.1, 99999)));
        assertEquals(CopyRules.Copy.NO_MAGICULE, CopyRules.decide(copy(true, true, false, 0, 5, true, 0.09, 0.1, 4999)));
        assertEquals(CopyRules.Copy.OK, CopyRules.decide(copy(true, true, false, 0, 5, true, 0.09, 0.1, 5000)));
    }

    @Test
    void onlyAllowedSkillTypesAreCandidates() {
        assertTrue(CopyRules.allowed("resistance", false, false, false));
        assertTrue(CopyRules.allowed("common", false, false, false));
        assertFalse(CopyRules.allowed("extra", false, false, false));
        assertFalse(CopyRules.allowed("unique", false, false, false));
        assertFalse(CopyRules.allowed("ultimate", false, false, false));
        assertTrue(CopyRules.allowed("extra", true, false, false));
        assertTrue(CopyRules.allowed("unique", false, true, false));
        assertTrue(CopyRules.allowed("ultimate", false, false, true));
        assertFalse(CopyRules.allowed("intrinsic", true, true, true));
        assertFalse(CopyRules.allowed("something_new", true, true, true));
    }

    @Test
    void sunburnNeedsDaylightOpenSkyDryAndNoHelmet() {
        assertTrue(TraitRules.burnsInSun(true, true, false, false));
        assertFalse(TraitRules.burnsInSun(false, true, false, false));
        assertFalse(TraitRules.burnsInSun(true, false, false, false));
        assertFalse(TraitRules.burnsInSun(true, true, true, false));
        assertFalse(TraitRules.burnsInSun(true, true, false, true));
    }

    @Test
    void heuristicsAreOnlyTheThreeFacts() {
        assertEquals(List.of(), Heuristics.traits(false, false, false));
        assertEquals(List.of("fire_immune"), Heuristics.traits(true, false, false));
        assertEquals(List.of("water_breathing", "swimmer"), Heuristics.traits(false, true, false));
        assertEquals(List.of("no_fall"), Heuristics.traits(false, false, true));
    }
}
