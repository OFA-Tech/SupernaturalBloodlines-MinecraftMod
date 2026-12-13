package net.ofatech.supernaturalbloodlines.core.appearance;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Pieces that differ only in colour (owner 2026-12-13: tiles are types, the palette is colour), from {@code race_forms/colour_groups.json}, which ColourGroupsTest keeps
 * equal to what the art says. The gallery shows one tile per group, and each member is a swatch of that type's palette: a member's id stays what is saved, so every old
 * look draws the same. Pure.
 */
public final class ColourGroups {
    public static final String RESOURCE = "/assets/supernaturalbloodlines/race_forms/colour_groups.json";

    /** One type: its members (the first is the type), and each member's swatch, its iris (or only) colour and its sclera colour (0xrrggbb; -1 none). */
    public record Group(List<String> members, List<Integer> iris, List<Integer> sclera) {
        /** Whether the members differ in their sclera too: the palette then has a second row. */
        public boolean twoRows() {
            return sclera.stream().distinct().count() > 1;
        }
    }

    private static final List<Group> GROUPS = load();
    private static final Map<String, Group> OF = index();

    private ColourGroups() {
    }

    private static List<Group> load() {
        try (InputStream in = ColourGroups.class.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                return List.of();
            }
            JsonObject root = JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
            List<Group> out = new ArrayList<>();
            for (JsonElement e : root.getAsJsonArray("groups")) {
                JsonObject o = e.getAsJsonObject();
                out.add(new Group(o.getAsJsonArray("members").asList().stream().map(JsonElement::getAsString).toList(),
                        o.getAsJsonArray("iris").asList().stream().map(JsonElement::getAsInt).toList(), o.getAsJsonArray("sclera").asList().stream().map(JsonElement::getAsInt).toList()));
            }
            return List.copyOf(out);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Map<String, Group> index() {
        Map<String, Group> m = new HashMap<>();
        GROUPS.forEach(g -> g.members().forEach(p -> m.put(p, g)));
        return Map.copyOf(m);
    }

    public static List<Group> all() {
        return GROUPS;
    }

    /** The type a piece is a colour of; empty for a piece that is a type of its own. */
    public static Optional<Group> of(String piece) {
        return Optional.ofNullable(OF.get(piece));
    }

    /**
     * One tile per type, where its first offered member sits: the member the player wears or the race gives ({@code prefer}, in order) when it is offered, else the first
     * offered one. Pieces with no group pass through.
     */
    public static List<String> collapse(List<String> offered, Collection<String> prefer) {
        List<String> out = new ArrayList<>();
        Set<Group> done = new HashSet<>();
        for (String p : offered) {
            Group g = OF.get(p);
            if (g == null) {
                out.add(p);
            } else if (done.add(g)) {
                out.add(prefer.stream().filter(g.members()::contains).filter(offered::contains).findFirst().orElse(p));
            }
        }
        return out;
    }

    /**
     * The member a swatch picks: the one with this iris and this sclera ({@code -2}: any), else the first with this iris, else with this sclera; only {@code offered}
     * members, empty when none matches.
     */
    public static String pick(Group g, int iris, int sclera, Collection<String> offered) {
        String byIris = "";
        String byBoth = "";
        String bySclera = "";
        for (int i = 0; i < g.members().size(); i++) {
            String m = g.members().get(i);
            if (!offered.contains(m)) {
                continue;
            }
            boolean irisOk = iris == -2 || g.iris().get(i) == iris;
            boolean scleraOk = sclera == -2 || g.sclera().get(i) == sclera;
            if (irisOk && scleraOk && byBoth.isEmpty()) {
                byBoth = m;
            }
            if (iris != -2 && g.iris().get(i) == iris && byIris.isEmpty()) {
                byIris = m;
            }
            if (sclera != -2 && g.sclera().get(i) == sclera && bySclera.isEmpty()) {
                bySclera = m;
            }
        }
        return !byBoth.isEmpty() ? byBoth : !byIris.isEmpty() ? byIris : bySclera;
    }
}
