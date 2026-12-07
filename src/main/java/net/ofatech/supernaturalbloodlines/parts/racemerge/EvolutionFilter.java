package net.ofatech.supernaturalbloodlines.parts.racemerge;

import io.github.manasmods.manascore.race.api.ManasRace;
import io.github.manasmods.manascore.race.api.ManasRaceInstance;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.ofatech.supernaturalbloodlines.core.racemerge.MergeTable;
import net.ofatech.supernaturalbloodlines.core.racemerge.RedirectRules;

/**
 * The evolution list and the default evolution of a race after the merge (R572): merged races are replaced by their kept stage, the edges the table adds are there and
 * the ones it removes are not. Called from {@code EvolutionListMixin}, which wraps {@code ManasRaceInstance.getNextEvolutions} and {@code getDefaultEvolution}, so the
 * evolution screen, "set tracked" and the server's own check all see the same list. A race that is not in the registry is skipped, never thrown on.
 */
public final class EvolutionFilter {
    private EvolutionFilter() {
    }

    public static List<ManasRace> next(ManasRaceInstance self, List<ManasRace> original) {
        MergeTable table = RaceMergeData.table();
        if (table.isEmpty() || original == null) {
            return original;
        }
        String selfId = RaceMergeData.id(self);
        List<String> ids = original.stream().map(r -> r.getRegistryName().toString()).toList();
        List<String> after = table.evolutions(selfId, ids);
        if (after.equals(ids)) {
            return original;
        }
        List<ManasRace> out = new ArrayList<>();
        for (String id : after) {
            ManasRace race = RaceMergeData.race(id);
            if (race != null) {
                out.add(race);
            }
        }
        return out;
    }

    public static ManasRace defaultEvolution(ManasRaceInstance self, ManasRace original) {
        MergeTable table = RaceMergeData.table();
        if (table.isEmpty() || original == null) {
            return original;
        }
        RedirectRules.Decision d = RedirectRules.decide(table, Optional.of(RaceMergeData.id(self)), original.getRegistryName().toString(), true, false);
        return switch (d.kind()) {
            case LEAVE -> original;
            case REFUSE -> null;
            case TO -> Optional.ofNullable(RaceMergeData.race(d.target())).orElse(original);
        };
    }
}
