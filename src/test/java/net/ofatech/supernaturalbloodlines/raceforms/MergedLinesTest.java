package net.ofatech.supernaturalbloodlines.raceforms;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import net.ofatech.supernaturalbloodlines.SourceTree;
import net.ofatech.supernaturalbloodlines.core.appearance.FormChoices;
import net.ofatech.supernaturalbloodlines.core.appearance.RaceChange;
import net.ofatech.supernaturalbloodlines.core.appearance.Slot;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotCatalog;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotOffer;
import net.ofatech.supernaturalbloodlines.core.racemerge.MergeTable;
import net.ofatech.supernaturalbloodlines.core.raceform.EvolutionLine;
import net.ofatech.supernaturalbloodlines.core.raceform.FamilyTable;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets;
import org.junit.jupiter.api.Test;

/**
 * Owner rules 2026-12-13 and 2026-12-14: every race at or below a merge group, on any path and with the merged races' own trees, is offered every piece of every race
 * of that line; a race above the group keeps its own tree. A line is each merged race's ancestors up to a first stage and every branch below it; never an ancestor's
 * other branches.
 * Read from the real merge files, looks.json, show_looks.json and the family files, over the audit's race graph (fixtures/race_evolutions.json).
 */
class MergedLinesTest {
    private static final Map<String, List<String>> GRAPH = graph();
    private static final MergeTable TABLE = MergeTable.load(MergedLinesTest::read, mod -> true).onlyExisting(GRAPH::containsKey);
    private static final Function<String, List<String>> NEXT = race -> TABLE.evolutions(race, GRAPH.getOrDefault(race, List.of()));
    /** The start pool of the audit's instance (config/tensura/reincarnation_config.toml, docs/superpowers/specs/2026-12-07-race-merge-audit.md), less the merge's removed starts. */
    private static final Set<String> STARTS = Set.of("tensura:beastfolk", "tensura:harpy", "tensura:ogre", "tensura:goblin", "tensura:giant", "tensura:orc", "tensura:lizardman",
            "tensura:merfolk", "tensura:elf", "tensura:human", "tensura:dwarf", "tensura:slime", "tensura:ghoul", "tensura:wight", "tensura:lesser_daemon", "mysticism:insect",
            "mysticism:forgotten", "mysticism:lesser_elemental", "mysticism:lesser_angel", "mysticism:phantom", "mysticism:dragonoid", "mysticism:sculk_worm", "mysticism:direwolf",
            "mysticism:attuned_wyrm", "mysticism:restricted_human", "tensura_kumodesu:small_lesser_taratect", "stextras:kobold", "stextras:mystic_fox", "stextras:wispfolk",
            "traddon:shardling");
    private static final List<EvolutionLine.Line> LINES = EvolutionLine.mergedLines(GRAPH.keySet(), NEXT, TABLE.mergeGroups(),
            r -> STARTS.contains(r) && !TABLE.startRemoved().containsKey(r));

    private static Map<String, List<String>> graph() {
        try {
            var races = JsonParser.parseString(Files.readString(SourceTree.root().resolve("src/test/resources/fixtures/race_evolutions.json"), StandardCharsets.UTF_8))
                    .getAsJsonObject().getAsJsonObject("races");
            Map<String, List<String>> out = new LinkedHashMap<>();
            races.entrySet().forEach(e -> {
                List<String> next = new ArrayList<>();
                e.getValue().getAsJsonArray().forEach(x -> next.add(x.getAsString()));
                out.put(e.getKey(), List.copyOf(next));
            });
            return out;
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Optional<String> read(String name) {
        try {
            return Optional.of(Files.readString(SourceTree.root().resolve("src/main/resources/data/supernaturalbloodlines/race_merge/" + name), StandardCharsets.UTF_8));
        } catch (java.io.IOException e) {
            return Optional.empty();
        }
    }

    /** What the gallery offers a tree, read as the server reads it (RaceTreeSync.pieces): each race in its family, and the show pieces. */
    private static List<String> offered(List<String> races, FamilyTable table, LookAssets.Looks looks) {
        List<String> entries = races.stream().map(r -> r + "|" + table.resolve(r).map(x -> x.family().id()).orElse("")).toList();
        return SlotOffer.treePieces(entries, (r, f) -> LookAssets.piecesOf(looks, r, f), List.of());
    }

    private static List<String> tree(String race) {
        return EvolutionLine.tree(race, NEXT, TABLE.merged(), LINES);
    }

    @Test
    void everyRaceOfAMergedLineIsOfferedEveryPieceOfThatLine() throws Exception {
        FamilyTable table = CosmeticsDataTest.table();
        LookAssets.Looks looks = CosmeticsDataTest.looks();
        assertEquals(TABLE.mergeGroups().size(), LINES.size());
        assertTrue(LINES.size() >= 16, "every merge group has a line: " + LINES.size());
        for (int i = 0; i < LINES.size(); i++) {
            Set<String> line = LINES.get(i).all();
            assertTrue(LINES.get(i).below().containsAll(TABLE.mergeGroups().get(i)), "a line holds its own merge: " + TABLE.mergeGroups().get(i));
            List<String> union = offered(List.copyOf(line), table, looks);
            // every race at or below the group; one above it keeps its own tree (owner 2026-12-14)
            for (String race : LINES.get(i).below()) {
                List<String> own = offered(tree(race), table, looks);
                List<String> missing = union.stream().filter(p -> !own.contains(p)).toList();
                assertTrue(missing.isEmpty(), race + " (line of " + TABLE.mergeGroups().get(i) + ") is not offered " + missing);
                // the drake's colour slots only recolour the drake body: they open in the drake's own gallery, never from a shared line
                List<Slot> open = SlotOffer.openTabs(own, FormChoices.EMPTY);
                assertTrue(open.stream().noneMatch(List.of(Slot.SCALES, Slot.UNDERSIDE, Slot.MEMBRANE, Slot.SPINES)::contains), race + " opens a drake colour slot: " + open);
            }
        }
    }

    @Test
    void aTrueDragonewtIsOfferedMilimsPiecesAndItsSlotsOpen() throws Exception {
        List<String> tree = tree("tensura:true_dragonewt");
        assertTrue(tree.containsAll(List.of("tensura:lizardman", "tensura:dragonewt", "mysticism:dragonoid", "mysticism:true_dragonoid")), "the line above and beside it: " + tree);
        List<String> pieces = offered(tree, CosmeticsDataTest.table(), CosmeticsDataTest.looks());
        assertTrue(pieces.containsAll(List.of("milim_claws", "milim_tail", "milim_horn_facet", "souka_horns")), "Milim's and Gabiru's pieces: " + pieces);
        List<Slot> open = SlotOffer.openTabs(pieces, FormChoices.EMPTY);
        assertTrue(open.contains(Slot.CLAWS) && open.contains(Slot.HORNS) && open.contains(Slot.TAIL), "open: " + open);
        // and the other way: Milim's line is offered Gabiru's
        assertTrue(offered(tree("mysticism:true_dragonoid"), CosmeticsDataTest.table(), CosmeticsDataTest.looks()).contains("gabiru_horns"));
    }

    @Test
    void aLizardmanIsOfferedTheWingsOfItsLine() throws Exception {
        List<String> pieces = offered(tree("tensura:lizardman"), CosmeticsDataTest.table(), CosmeticsDataTest.looks());
        List<String> wings = pieces.stream().filter(p -> SlotCatalog.slotOf(p).orElse(null) == Slot.WINGS).toList();
        assertTrue(!wings.isEmpty() && pieces.contains("milim_claws"), "a Lizardman is offered its line's wings and Milim's claws: " + pieces);
    }

    /** Wight evolves into Human (Tensura's WightRace), but Human is a first stage: no line climbs past it, so the undead line never reaches a Human or a vampire. */
    @Test
    void unrelatedLinesThatShareOnlyAnAncestorDoNotSharePieces() throws Exception {
        var table = CosmeticsDataTest.table();
        var looks = CosmeticsDataTest.looks();
        List<String> undead = List.of("skeleton_sockets", "skeleton_ribs", "wight_lights", "adalmann_flames", "skull_mask", "void_head");
        for (String race : List.of("tensura:human", "mysticism:bound_enlightenment", "tensura:vampire", "tensura:ghoul", "tensura:divine_vampire", "ascension:kindred_bloodfiend")) {
            List<String> tree = tree(race);
            assertTrue(!tree.contains("tensura:wight") && !tree.contains("ascension:lich") && !tree.contains("ascension:dullahan"), race + " reaches the undead line: " + tree);
            List<String> pieces = offered(tree, table, looks);
            assertTrue(undead.stream().noneMatch(pieces::contains), race + " is offered undead pieces: " + pieces);
        }
        // the bloodfiend line (A4) climbs to Human but never down Human's other branches (a vampire still meets them on Human's own merged line, A13, which holds Human's whole tree)
        Set<String> a4 = LINES.stream().map(EvolutionLine.Line::all).filter(l -> l.contains("ascension:fledgling_bloodfiend")).findFirst().orElseThrow();
        assertTrue(a4.contains("tensura:human") && !a4.contains("tensura:enlightened_human"), "the bloodfiend line: " + a4);
        // and the other way: a Wight keeps every branch below it (Human and the vampire line included) and nothing of the lines it is not on
        assertTrue(tree("tensura:wight").contains("tensura:human") && LINES.stream().noneMatch(l -> l.all().contains("tensura:wight")));
    }

    /** The race-change reset reads the same tree: leaving the line resets the look, moving along the merged line does not. */
    @Test
    void aRaceChangeResetsOnlyOutsideTheCorrectedLine() {
        for (String[] change : List.of(new String[] {"tensura:human", "tensura:wight_king"}, new String[] {"tensura:vampire", "ascension:lich"},
                new String[] {"ascension:kindred_bloodfiend", "ascension:death_knight"}, new String[] {"tensura:human", "tensura:wight"})) {
            assertTrue(RaceChange.wipes(change[0], change[1], tree(change[0])), change[0] + " -> " + change[1] + " must reset");
        }
        for (String[] change : List.of(new String[] {"tensura:true_dragonewt", "mysticism:true_dragonoid"}, new String[] {"tensura:lizardman", "tensura:dragonewt"},
                new String[] {"tensura:vampire", "ascension:blood_noble"}, new String[] {"tensura:human", "tensura:vampire"})) {
            assertTrue(!RaceChange.wipes(change[0], change[1], tree(change[0])), change[0] + " -> " + change[1] + " stays in the line");
        }
    }

    /** Owner 2026-12-14: a merge group's pieces go down its line only. A plain Human (above the bloodfiend group) is not offered the ghoul's; a ghoul and a vampire are. */
    @Test
    void aMergeGroupsPiecesGoOnlyDownItsLine() throws Exception {
        var table = CosmeticsDataTest.table();
        var looks = CosmeticsDataTest.looks();
        List<String> ghoulOnly = List.of("ghoul_veins", "kakugan");
        List<String> human = offered(tree("tensura:human"), table, looks);
        assertTrue(ghoulOnly.stream().noneMatch(human::contains), "a plain Human is offered the ghoul's pieces: " + human);
        assertTrue(offered(tree("tensura:ghoul"), table, looks).containsAll(ghoulOnly), "a ghoul lost its own pieces");
        List<String> vampire = offered(tree("tensura:vampire"), table, looks);
        assertTrue(vampire.containsAll(ghoulOnly), "a vampire (in the bloodfiend group) lost the ghoul's pieces: " + vampire);
        // a vampire stays below Human's own merged line (Restricted Human), so it keeps the Saint's halo and Hinata's eyes
        assertTrue(vampire.contains("halo") && vampire.contains("hinata_eyes"), "a vampire lost the Saint's or Hinata's pieces: " + vampire);
    }

    @Test
    void aRaceOnNoMergedLineKeepsItsOwnTree() {
        assertEquals(EvolutionLine.tree("tensura:elf", NEXT, TABLE.merged()), tree("tensura:elf"));
    }
}
