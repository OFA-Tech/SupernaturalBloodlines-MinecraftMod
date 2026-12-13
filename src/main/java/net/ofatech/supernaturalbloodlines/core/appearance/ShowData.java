package net.ofatech.supernaturalbloodlines.core.appearance;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;

/**
 * The show races as data ({@code assets/supernaturalbloodlines/race_forms/show_looks.json}): which pieces each show race's tree is offered, what a new player or a Reset
 * starts from, the slot and draw flags of each piece, the bodies of ours a family can wear and the dragon's slot lists. A race or a character is added by adding lines to
 * that file (a new piece still needs its art and a name). Read once from the class path, so it is the same on the server, the client and in tests. Pure.
 */
public final class ShowData {
    public static final String RESOURCE = "/assets/supernaturalbloodlines/race_forms/show_looks.json";

    /** What a piece is: its slot, whether it is a mask on the face, sits on the top of the head, is drawn in the human form too, and the colours of its swatch row (empty: the slot's). */
    /** {@code starred}: a feature the gallery stars and sorts first without it being a race's default (owner 2026-12-12); never in a race's defaults. */
    public record Piece(Slot slot, boolean face, boolean onTop, boolean catches, boolean glow, List<Integer> palette, int tint, boolean starred) {
        /** A grey piece is drawn through this colour (0xrrggbb) unless the player picks another; -1 for a piece painted in its own colours. */
        public boolean tinted() {
            return tint >= 0;
        }
    }

    /** The choices a race starts from in one form: the pieces set, and the slots emptied first (pieces of the old look that are not canon). */
    public record Defaults(List<String> set, List<Slot> clear) {
        public static final Defaults NONE = new Defaults(List.of(), List.of());
    }

    /** {@code tints}: the race's own colour (0xrrggbb) of a shared grey piece, used unless the player picks a colour (an alpha's brown ears, a void siphon's purple wings).
     * Read only on the family-less human-form draw (the apex races); a race with a family takes its colours from looks.json. */
    public record Race(String show, Map<Form, Defaults> defaults, Map<String, Integer> tints) {
        public Defaults of(Form form) {
            return defaults.getOrDefault(form, Defaults.NONE);
        }
    }

    /** The bodies of ours a family's true form can wear; {@code offerWithFamily}: every race of the family is offered them, otherwise only a tree that reaches a show race that lists them. */
    public record Bodies(List<String> names, boolean offerWithFamily) {
    }

    private final Set<String> dragons;
    private final Map<Slot, List<String>> drake;
    private final Map<String, Bodies> bodies;
    private final Map<String, Piece> pieces;
    private final Map<String, List<String>> shows;
    private final Map<String, Race> races;
    private final Map<String, Map<Slot, String>> labels;

    private ShowData(Set<String> dragons, Map<Slot, List<String>> drake, Map<String, Bodies> bodies, Map<String, Piece> pieces, Map<String, List<String>> shows, Map<String, Race> races,
                     Map<String, Map<Slot, String>> labels) {
        this.dragons = dragons;
        this.drake = drake;
        this.bodies = bodies;
        this.pieces = pieces;
        this.shows = shows;
        this.races = races;
        this.labels = labels;
    }

    private static volatile ShowData loaded;

    /** The data of the mod's own file. */
    public static ShowData get() {
        ShowData d = loaded;
        if (d == null) {
            try (InputStream in = ShowData.class.getResourceAsStream(RESOURCE)) {
                if (in == null) {
                    throw new IllegalStateException("missing " + RESOURCE);
                }
                d = parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
            loaded = d;
        }
        return d;
    }

    public static ShowData parse(String text) {
        JsonObject root = JsonParser.parseString(text).getAsJsonObject();
        Set<String> dragons = new java.util.LinkedHashSet<>(strings(root.getAsJsonArray("dragons")));
        Map<Slot, List<String>> drake = new EnumMap<>(Slot.class);
        root.getAsJsonObject("drake").entrySet().forEach(e -> drake.put(Slot.valueOf(e.getKey()), strings(e.getValue().getAsJsonArray())));
        Map<String, Bodies> bodies = new LinkedHashMap<>();
        root.getAsJsonObject("bodies").entrySet().forEach(e -> {
            JsonObject o = e.getValue().getAsJsonObject();
            bodies.put(e.getKey(), new Bodies(strings(o.getAsJsonArray("names")), "family".equals(o.get("offer").getAsString())));
        });
        Map<String, Piece> pieces = new LinkedHashMap<>();
        root.getAsJsonObject("pieces").entrySet().forEach(e -> {
            JsonObject o = e.getValue().getAsJsonObject();
            List<Integer> palette = new ArrayList<>();
            if (o.has("palette")) {
                o.getAsJsonArray("palette").forEach(c -> palette.add(c.getAsInt()));
            }
            pieces.put(e.getKey(), new Piece(Slot.valueOf(o.get("slot").getAsString()), flag(o, "face"), flag(o, "onTop"), flag(o, "catch"), flag(o, "glow"), List.copyOf(palette), o.has("tint") ? Integer.parseInt(o.get("tint").getAsString().replace("#", ""), 16) : -1, flag(o, "starred")));
        });
        Map<String, List<String>> shows = new LinkedHashMap<>();
        root.getAsJsonObject("shows").entrySet().forEach(e -> shows.put(e.getKey(), strings(e.getValue().getAsJsonArray())));
        Map<String, Race> races = new LinkedHashMap<>();
        root.getAsJsonObject("races").entrySet().forEach(e -> {
            JsonObject o = e.getValue().getAsJsonObject();
            String show = o.get("show").getAsString();
            if (!shows.containsKey(show)) {
                throw new IllegalArgumentException(e.getKey() + " names the unknown show " + show);
            }
            Map<Form, Defaults> defaults = new EnumMap<>(Form.class);
            if (o.has("defaults")) {
                o.getAsJsonObject("defaults").entrySet().forEach(f -> {
                    JsonObject d = f.getValue().getAsJsonObject();
                    List<Slot> clear = new ArrayList<>();
                    if (d.has("clear")) {
                        d.getAsJsonArray("clear").forEach(s -> clear.add(Slot.valueOf(s.getAsString())));
                    }
                    List<String> set = strings(d.getAsJsonArray("set"));
                    set.stream().filter(p -> pieces.containsKey(p) && pieces.get(p).starred()).findFirst().ifPresent(p -> {
                        throw new IllegalArgumentException(e.getKey() + " has the starred piece " + p + " as a default");
                    });
                    defaults.put(Form.valueOf(f.getKey()), new Defaults(set, List.copyOf(clear)));
                });
            }
            Map<String, Integer> tints = new LinkedHashMap<>();
            if (o.has("tints")) {
                o.getAsJsonObject("tints").entrySet().forEach(t -> tints.put(t.getKey(), Integer.parseInt(t.getValue().getAsString().replace("#", ""), 16)));
            }
            races.put(e.getKey(), new Race(show, Collections.unmodifiableMap(defaults), Collections.unmodifiableMap(tints)));
        });
        // a show's own names for slots, by show: the lang key suffix (studio.gallery.slot.<name>) a slot is called by on that show's races; optional
        Map<String, Map<Slot, String>> labels = new LinkedHashMap<>();
        if (root.has("labels")) {
            root.getAsJsonObject("labels").entrySet().forEach(e -> {
                if (!shows.containsKey(e.getKey())) {
                    throw new IllegalArgumentException("labels name the unknown show " + e.getKey());
                }
                Map<Slot, String> one = new EnumMap<>(Slot.class);
                e.getValue().getAsJsonObject().entrySet().forEach(l -> one.put(Slot.valueOf(l.getKey()), l.getValue().getAsString()));
                labels.put(e.getKey(), Collections.unmodifiableMap(one));
            });
        }
        return new ShowData(Set.copyOf(dragons), Collections.unmodifiableMap(drake), Collections.unmodifiableMap(bodies), Collections.unmodifiableMap(pieces),
                Collections.unmodifiableMap(shows), Collections.unmodifiableMap(races), Collections.unmodifiableMap(labels));
    }

    private static boolean flag(JsonObject o, String key) {
        return o.has(key) && o.get(key).getAsBoolean();
    }

    private static List<String> strings(JsonArray a) {
        List<String> out = new ArrayList<>();
        for (JsonElement e : a) {
            out.add(e.getAsString());
        }
        return List.copyOf(out);
    }

    public boolean dragon(String race) {
        return dragons.contains(race);
    }

    public Map<Slot, List<String>> drake() {
        return drake;
    }

    public Map<String, Bodies> bodies() {
        return bodies;
    }

    /** Every piece the data names, in file order. */
    public Map<String, Piece> pieces() {
        return pieces;
    }

    public List<String> show(String id) {
        return shows.getOrDefault(id, List.of());
    }

    public Map<String, List<String>> shows() {
        return shows;
    }

    public Map<String, Race> races() {
        return races;
    }

    /** A show's own slot names (lang key suffixes), none for a show that keeps the usual ones. */
    public Map<Slot, String> labels(String show) {
        return labels.getOrDefault(show, Map.of());
    }

    public java.util.Optional<Race> race(String id) {
        return java.util.Optional.ofNullable(races.get(id));
    }
}
