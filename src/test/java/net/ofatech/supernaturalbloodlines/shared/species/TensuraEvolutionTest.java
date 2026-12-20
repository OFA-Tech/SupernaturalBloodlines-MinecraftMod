package net.ofatech.supernaturalbloodlines.shared.species;

import net.minecraft.network.chat.Component;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TensuraEvolutionTest {

    @Test
    void recordCopiesRequirementsDefensively() {
        TensuraEvolution evo = new TensuraEvolution(Component.literal("Dragonewt"), 0.62f, List.of(new TensuraEvolution.RequirementLine(Component.literal("Requires 40000.0 EP"), 0.28f)));
        assertThrows(UnsupportedOperationException.class, () -> evo.requirements().add(new TensuraEvolution.RequirementLine(Component.literal("extra"), 0f)));
    }

    @Test
    void onlyTheTrackedEvolutionIsKeptAndNothingTrackedIsOneRow() {
        TensuraEvolution a = new TensuraEvolution(Component.literal("Dragonewt"), 0.5f, List.of());
        TensuraEvolution b = new TensuraEvolution(Component.literal("Wyvern"), 0.2f, List.of());
        TensuraEvolution unread = new TensuraEvolution(TensuraEvolution.key("unread.harvest"), TensuraEvolution.UNREAD, List.of());
        java.util.Map<String, TensuraEvolution> byId = new java.util.LinkedHashMap<>();
        byId.put("tensura:dragonewt", a);
        byId.put("tensura:wyvern", b);
        List<TensuraEvolution> all = List.of(a, b, unread);
        assertEquals(all, TensuraEvolution.trackedOnly(null, byId, all), "tracking not read: every target, as before");
        assertEquals(List.of(b), TensuraEvolution.trackedOnly(java.util.Optional.of("tensura:wyvern"), byId, all));
        List<TensuraEvolution> none = TensuraEvolution.trackedOnly(java.util.Optional.empty(), byId, all);
        assertEquals(1, none.size());
        assertTrue(none.get(0).isUntracked() && !none.get(0).readable() && none.get(0).requirements().isEmpty());
        List<TensuraEvolution> read = List.of(a, b);
        assertEquals(none, TensuraEvolution.trackedOnly(java.util.Optional.of("tensura:gone"), byId, read), "a track that is no longer a target counts as none");
        assertEquals(all, TensuraEvolution.trackedOnly(java.util.Optional.of("tensura:gone"), byId, all), "the track may be the unread target: every row");
        assertFalse(a.isUntracked());
    }

    @Test
    void aRaceWithNothingToEvolveIntoGetsNoRowAndOnlyUnreadTargetsStillSayNothingTracked() {
        assertEquals(List.of(), TensuraEvolution.trackedOnly(java.util.Optional.empty(), java.util.Map.of(), List.of()));
        TensuraEvolution unread = new TensuraEvolution(TensuraEvolution.key("unread.next"), TensuraEvolution.UNREAD, List.of());
        List<TensuraEvolution> none = TensuraEvolution.trackedOnly(java.util.Optional.empty(), java.util.Map.of(), List.of(unread));
        assertTrue(none.size() == 1 && none.get(0).isUntracked(), "nothing tracked is read: the untracked line, as with readable targets");
        assertEquals(List.of(unread), TensuraEvolution.trackedOnly(java.util.Optional.of("tensura:x"), java.util.Map.of(), List.of(unread)), "the track may be the unread target");
    }

    @Test
    void overallIsWeightTimesCappedProgressOverOneHundredAsTensuraCountsIt() {
        // TensuraRace.getEvolutionProgress: min(100, sum(weight * min(1, progress))); the weights are shares summing to 100
        assertEquals(0.28f, TensuraEvolution.overall(List.of(100f), List.of(0.28f)), 1e-6f);
        assertEquals(1f, TensuraEvolution.overall(List.of(100f), List.of(3.5f)), 1e-6f, "a requirement over its target counts as done, no more");
        assertEquals(0.65f, TensuraEvolution.overall(List.of(50f, 50f), List.of(1f, 0.3f)), 1e-6f);
        assertEquals(0f, TensuraEvolution.overall(List.of(), List.of()), 1e-6f);
    }

    @Test
    void longListsAreCutToTheWireCapsWithAMoreRow() {
        List<TensuraEvolution.RequirementLine> reqs = new java.util.ArrayList<>();
        for (int i = 0; i < 20; i++) {
            reqs.add(new TensuraEvolution.RequirementLine(Component.literal("r" + i), 0.5f));
        }
        TensuraEvolution one = new TensuraEvolution(Component.literal("t"), 0.5f, reqs);
        assertEquals(TensuraEvolution.MAX_REQUIREMENTS, one.requirements().size());
        assertEquals("r14", one.requirements().get(14).text().getString());
        assertEquals(TensuraEvolution.key("more", 5), one.requirements().get(15).text(), "20 lines: 15 kept and +5 more");
        List<TensuraEvolution> rows = new java.util.ArrayList<>();
        for (int i = 0; i < 12; i++) {
            rows.add(new TensuraEvolution(Component.literal("t" + i), 0.1f, List.of()));
        }
        List<TensuraEvolution> capped = TensuraEvolution.cap(rows);
        assertEquals(TensuraEvolution.MAX_TARGETS, capped.size());
        assertTrue(capped.get(7).isMore());
        assertEquals(TensuraEvolution.key("more", 5), capped.get(7).targetName(), "12 targets: 7 kept and +5 more");
        assertEquals("tensura.more", TensuraEvolution.labelKey(capped.get(7)));
        assertEquals(rows.subList(0, 3), TensuraEvolution.cap(rows.subList(0, 3)), "a short list is untouched");
    }

    @Test
    void anUnreadRowTakesTheCouldNotReadLabel() {
        assertEquals("tensura_unread", TensuraEvolution.labelKey(new TensuraEvolution(TensuraEvolution.key("unread.harvest"), TensuraEvolution.UNREAD, List.of())));
        assertEquals("tensura_row", TensuraEvolution.labelKey(new TensuraEvolution(Component.literal("Dragonewt"), 0.6f, List.of())));
    }

    @Test
    void rawDoublesReadAsNumbers() {
        assertEquals("Reach Existence Points of 800,000:", TensuraEvolution.prettyNumbers("Reach Existence Points of 800000.0:"));
        assertEquals("Requires 40,000 EP", TensuraEvolution.prettyNumbers("Requires 40000.0 EP"));
        assertEquals("Consume 10 of [Dragon Essence]", TensuraEvolution.prettyNumbers("Consume 10 of [Dragon Essence]"));
        assertEquals("1234.5 stays", TensuraEvolution.prettyNumbers("1234.5 stays"), "a real fraction is not rounded");
        assertEquals("1,200,000", TensuraEvolution.prettyNumbers("1200000"));
    }

    @Test
    void whatCouldNotBeReadIsMarkedNotGuessed() {
        TensuraEvolution unread = new TensuraEvolution(Component.literal("next evolutions"), TensuraEvolution.UNREAD, List.of());
        assertFalse(unread.readable());
        assertFalse(new TensuraEvolution.RequirementLine(Component.literal("requirements"), TensuraEvolution.UNREAD).readable());
        assertTrue(new TensuraEvolution.RequirementLine(Component.literal("Requires 40000.0 EP"), 0f).readable());
    }
}
