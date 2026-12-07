package net.ofatech.supernaturalbloodlines.parts.racemerge;

import io.github.manasmods.manascore.race.api.ManasRace;
import java.util.List;
import java.util.Map;
import net.ofatech.supernaturalbloodlines.core.racemerge.MergeTable;

/**
 * Takes the races that are not the first stage of their line out of what the reincarnation menu offers (R570). Called from {@code ReincarnationMenuMixin} at the end of
 * {@code getRacePool} and {@code getRandomRacePool}, after Ascension's and Horizons' own additions. Great Sage's carousel and Tensura's screen ask the menu for the same lists.
 */
public final class StartPool {
    private StartPool() {
    }

    public static List<ManasRace> filter(List<ManasRace> pool) {
        if (pool == null) {
            return null;
        }
        MergeTable table = RaceMergeData.table();
        Map<String, String> removed = table.startRemoved();
        if (removed.isEmpty() || pool.stream().noneMatch(r -> removed.containsKey(r.getRegistryName().toString()))) {
            return pool;
        }
        return pool.stream().filter(r -> !removed.containsKey(r.getRegistryName().toString())).toList();
    }
}
