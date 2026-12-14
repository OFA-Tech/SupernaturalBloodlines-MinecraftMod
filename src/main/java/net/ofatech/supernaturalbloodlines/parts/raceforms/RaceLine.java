package net.ofatech.supernaturalbloodlines.parts.raceforms;

import io.github.manasmods.manascore.race.api.ManasRace;
import io.github.manasmods.manascore.race.api.ManasRaceInstance;
import io.github.manasmods.manascore.race.api.RaceAPI;
import io.github.manasmods.tensura.race.TensuraRace;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.ofatech.supernaturalbloodlines.core.race.MergedRaces;
import net.ofatech.supernaturalbloodlines.core.raceform.EvolutionLine;

/** Reads what a race can become from Tensura's race classes (with our race merge's redirects), and the whole tree of a race. Needs Tensura (the race forms part does). The speciestensura part reads the same lists for its own purpose and keeps its own copy. */
public final class RaceLine {
    private RaceLine() {
    }

    /**
     * Every race a race can become: the next evolutions as the evolution screen lists them (our race merge redirects them), the default one, and the awakening and
     * harvest-festival ones Tensura reads from its own race classes. Read with no entity; a race whose list needs one throws and is skipped by the caller.
     */
    public static List<String> evolutions(String id) {
        ManasRace race = RaceAPI.getRaceRegistry().get(ResourceLocation.parse(id));
        if (race == null) {
            return List.of();
        }
        ManasRaceInstance inst = race.createDefaultInstance();
        Set<ManasRace> out = new LinkedHashSet<>(inst.getNextEvolutions((LivingEntity) null));
        out.add(inst.getDefaultEvolution((LivingEntity) null));
        if (race instanceof TensuraRace t) {
            out.add(t.getAwakeningEvolution(inst, null));
            out.add(t.getHarvestFestivalEvolution(inst, null));
        }
        List<String> ids = new ArrayList<>();
        for (ManasRace next : out) {
            ResourceLocation nid = next == null ? null : RaceAPI.getRaceRegistry().getId(next);
            if (nid != null && !nid.toString().equals(id)) {
                ids.add(nid.toString());
            }
        }
        return ids;
    }

    /**
     * The race itself, every race on every branch below it, the races merged into it or into a race above it, and the whole merged line it is at or below (owner rules
     * 2026-12-13 and 2026-12-14). The gallery
     * offers from it and a race change outside it resets the look (RaceChangeReset).
     */
    public static List<String> tree(String raceId) {
        return EvolutionLine.tree(raceId, RaceLine::evolutions, MergedRaces.merged(), lines());
    }

    private record Lines(long epoch, List<Set<String>> groups, Set<String> starts, List<EvolutionLine.Line> lines) {
    }

    private static volatile Lines lines = new Lines(-1, List.of(), Set.of(), List.of());

    /** The merged lines, read once per race graph, merge table and start pool: every race's evolutions are asked for to find the stages above each merge. */
    private static List<EvolutionLine.Line> lines() {
        Lines l = lines;
        List<Set<String>> groups = MergedRaces.groups();
        Set<String> starts = groups.isEmpty() ? Set.of() : firstStages();
        long epoch = net.ofatech.supernaturalbloodlines.core.race.RaceGraphEpoch.get();
        if (l.epoch() != epoch || !l.groups().equals(groups) || !l.starts().equals(starts)) {
            List<String> all = groups.isEmpty() ? List.of() : RaceAPI.getRaceRegistry().getIds().stream().map(ResourceLocation::toString).toList();
            l = new Lines(epoch, groups, starts, groups.isEmpty() ? List.of() : EvolutionLine.mergedLines(all, RaceLine::evolutions, groups, starts::contains));
            lines = l;
        }
        return l.lines();
    }

    /**
     * The races a line's walk up stops at: Tensura's start and reincarnation pools (not the mastered ones, which start mid-line), less the starts our race merge takes
     * out. Human is one, so Wight (which Tensura lets evolve into Human) never joins a Human's line.
     */
    private static Set<String> firstStages() {
        try {
            var races = io.github.manasmods.manascore.config.ConfigRegistry.getConfig(io.github.manasmods.tensura.config.ReincarnationConfig.class).Races;
            Set<String> out = new java.util.HashSet<>();
            for (List<String> pool : List.of(races.startingRaces, races.randomRaces, races.reincarnationRaces, races.reincarnationRandomRaces)) {
                if (pool != null) {
                    out.addAll(pool);
                }
            }
            out.removeAll(MergedRaces.startRemoved());
            out.remove(null);
            return Set.copyOf(out);
        } catch (RuntimeException e) {
            return Set.of();
        }
    }
}
