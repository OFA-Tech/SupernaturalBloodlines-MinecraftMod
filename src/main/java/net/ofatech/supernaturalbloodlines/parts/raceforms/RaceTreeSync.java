package net.ofatech.supernaturalbloodlines.parts.raceforms;

import io.github.manasmods.manascore.race.api.RaceAPI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.ofatech.supernaturalbloodlines.core.race.RaceGraphEpoch;
import net.ofatech.supernaturalbloodlines.core.raceform.FamilyTable;
import net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved;
import net.ofatech.supernaturalbloodlines.shared.tensura.RaceLine;

/** Tells the player's client the whole evolution tree of their race (each race with its family), which the gallery reads the pieces to offer from. */
public final class RaceTreeSync {
    private record Cache(long epoch, FamilyTable table, Map<String, List<String>> trees) {
    }

    private static volatile Cache cache = new Cache(-1, FamilyTable.EMPTY, new ConcurrentHashMap<>());

    private RaceTreeSync() {
    }

    /** The tree of a race as {@code race|family} entries, kept until the race graph or the family table changes. */
    public static List<String> entries(String raceId) {
        Cache c = cache;
        FamilyTable table = FamilyTables.current();
        if (c.epoch() != RaceGraphEpoch.get() || c.table() != table) {
            c = new Cache(RaceGraphEpoch.get(), table, new ConcurrentHashMap<>());
            cache = c;
        }
        return c.trees().computeIfAbsent(raceId, id -> {
            List<String> out = new ArrayList<>();
            for (String race : RaceLine.tree(id)) {
                out.add(race + "|" + table.resolve(race).map(r -> r.family().id()).orElse(""));
            }
            return List.copyOf(out);
        });
    }

    public static void sync(ServerPlayer p) {
        List<String> now;
        try {
            now = RaceAPI.getRaceFrom(p).getRace().map(r -> entries(r.getRaceId().toString())).orElse(List.of());
        } catch (RuntimeException e) {
            now = List.of();
        }
        if (!now.equals(p.getData(AppearanceSaved.TREE))) {
            p.setData(AppearanceSaved.TREE, now);
        }
    }
}
