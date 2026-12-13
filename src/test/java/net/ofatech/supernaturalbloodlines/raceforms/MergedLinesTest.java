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
import net.ofatech.supernaturalbloodlines.core.appearance.Slot;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotOffer;
import net.ofatech.supernaturalbloodlines.core.racemerge.MergeTable;
import net.ofatech.supernaturalbloodlines.core.raceform.EvolutionLine;
import net.ofatech.supernaturalbloodlines.core.raceform.FamilyTable;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets;
import org.junit.jupiter.api.Test;

/**
 * Owner rule 2026-12-13: every race of a merged evolution line, on any path and with the merged races' own trees, is offered every piece of every race of that line.
 * Read from the real merge files, looks.json, show_looks.json and the family files, over the audit's race graph (fixtures/race_evolutions.json).
 */
class MergedLinesTest {
    private static final Map<String, List<String>> GRAPH = graph();
    private static final MergeTable TABLE = MergeTable.load(MergedLinesTest::read, mod -> true).onlyExisting(GRAPH::containsKey);
    private static final Function<String, List<String>> NEXT = race -> TABLE.evolutions(race, GRAPH.getOrDefault(race, List.of()));
    private static final List<Set<String>> LINES = EvolutionLine.mergedLines(GRAPH.keySet(), NEXT, TABLE.mergeGroups());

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
            Set<String> line = LINES.get(i);
            assertTrue(line.containsAll(TABLE.mergeGroups().get(i)), "a line holds its own merge: " + TABLE.mergeGroups().get(i));
            List<String> union = offered(List.copyOf(line), table, looks);
            for (String race : line) {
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
    void aRaceOnNoMergedLineKeepsItsOwnTree() {
        assertEquals(EvolutionLine.tree("tensura:elf", NEXT, TABLE.merged()), tree("tensura:elf"));
    }
}
