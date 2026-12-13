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

    private static volatile net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets.Looks looks;

    /**
     * Every piece the gallery offers a race, read the way the client's slot offer reads it: the pieces of each race of its whole tree in its family, the show pieces,
     * and the bodies of a family that offers them all. shortcut: looks.json is read from the mod jar, not through resource packs (a server has none); upgrade if packs
     * ever change which pieces a family wears.
     */
    public static List<String> pieces(String raceId) {
        if (looks == null) {
            try (var in = RaceTreeSync.class.getResourceAsStream("/assets/supernaturalbloodlines/race_forms/looks.json")) {
                looks = net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets.parse(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
            } catch (java.io.IOException | RuntimeException e) {
                net.ofatech.supernaturalbloodlines.SupernaturalBloodlines.LOGGER.warn("Race forms: looks.json could not be read on the server ({})", e.toString());
                return List.of();
            }
        }
        List<String> entries = entries(raceId);
        List<String> bodies = entries.stream().map(net.ofatech.supernaturalbloodlines.core.appearance.SlotOffer::familyOf)
                .filter(net.ofatech.supernaturalbloodlines.core.raceform.PieceNames.BODY_FAMILIES_OFFERED::contains)
                .flatMap(f -> net.ofatech.supernaturalbloodlines.core.raceform.PieceNames.BODY_VARIANTS.getOrDefault(f, List.of()).stream()).toList();
        var parsed = looks;
        return net.ofatech.supernaturalbloodlines.core.appearance.SlotOffer.treePieces(entries,
                (r, f) -> net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets.piecesOf(parsed, r, f), bodies);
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
