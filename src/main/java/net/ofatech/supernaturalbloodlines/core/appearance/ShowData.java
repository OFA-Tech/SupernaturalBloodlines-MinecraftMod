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

    /**
     * What a piece is: its slot, whether it is a mask on the face, sits on the top of the head, is drawn in the human form too, glows, the colours of its swatch row
     * (empty: the slot's), whether it is painted in several real colours (no swatch row then: a tint would multiply over all of them), and whether it is a show
     * character's own feature ({@code starred}: starred and sorted first in the gallery, never a race's default; owner 2026-12-12).
     */
    public record Piece(Slot slot, boolean face, boolean onTop, boolean catches, boolean glow, List<Integer> palette, boolean painted, boolean starred) {
    }

    /** The choices a race starts from in one form: the pieces set, and the slots emptied first (pieces of the old look that are not canon). */
    public record Defaults(List<String> set, List<Slot> clear) {
        public static final Defaults NONE = new Defaults(List.of(), List.of());
    }

    public record Race(String show, Map<Form, Defaults> defaults) {
        public Defaults of(Form form) {
            return defaults.getOrDefault(form, Defaults.NONE);
        }
    }

    /**
     * A body of ours worn on the one form of a race with no forms (a Dragonewt's draconic body), picked in that form's Body slot: the choices of its own parts by slot (the
     * first is the canon one) and the colours each colour slot offers first. Its texture is painted like the drake's ({@code ShowLooks.paint}).
     */
    public record OneFormBody(Map<Slot, List<String>> parts, Map<Slot, List<Integer>> swatches) {
    }

    /** The bodies of ours a family's true form can wear; {@code offerWithFamily}: every race of the family is offered them, otherwise only a tree that reaches a show race that lists them. */
    public record Bodies(List<String> names, boolean offerWithFamily, List<String> starred) {
    }

    private final Set<String> dragons;
    private final Map<Slot, List<String>> drake;
    private final Map<String, Bodies> bodies;
    private final Map<String, Piece> pieces;
    private final Map<String, List<String>> shows;
    private final Map<String, Race> races;
    private final Map<Slot, List<Integer>> drakeSwatches;
    private final Map<String, OneFormBody> oneFormBodies;

    private ShowData(Set<String> dragons, Map<Slot, List<String>> drake, Map<String, Bodies> bodies, Map<String, Piece> pieces, Map<String, List<String>> shows, Map<String, Race> races,
            Map<Slot, List<Integer>> drakeSwatches, Map<String, OneFormBody> oneFormBodies) {
        this.drakeSwatches = drakeSwatches;
        this.oneFormBodies = oneFormBodies;
        this.dragons = dragons;
        this.drake = drake;
        this.bodies = bodies;
        this.pieces = pieces;
        this.shows = shows;
        this.races = races;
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
        Map<Slot, List<Integer>> swatches = new EnumMap<>(Slot.class);
        if (root.has("drakeSwatches")) {
            root.getAsJsonObject("drakeSwatches").entrySet().stream().filter(e -> !e.getKey().startsWith("_")).forEach(e -> {
                List<Integer> colours = new ArrayList<>();
                e.getValue().getAsJsonArray().forEach(c -> colours.add(c.getAsInt()));
                swatches.put(Slot.valueOf(e.getKey()), List.copyOf(colours));
            });
        }
        Map<String, Bodies> bodies = new LinkedHashMap<>();
        root.getAsJsonObject("bodies").entrySet().forEach(e -> {
            JsonObject o = e.getValue().getAsJsonObject();
            bodies.put(e.getKey(), new Bodies(strings(o.getAsJsonArray("names")), "family".equals(o.get("offer").getAsString()),
                    o.has("starred") ? strings(o.getAsJsonArray("starred")) : List.of()));
        });
        Map<String, OneFormBody> oneForm = new LinkedHashMap<>();
        if (root.has("oneFormBodies")) {
            root.getAsJsonObject("oneFormBodies").entrySet().stream().filter(e -> !e.getKey().startsWith("_")).forEach(e -> {
                JsonObject o = e.getValue().getAsJsonObject();
                Map<Slot, List<String>> parts = new EnumMap<>(Slot.class);
                o.getAsJsonObject("parts").entrySet().forEach(p -> parts.put(Slot.valueOf(p.getKey()), strings(p.getValue().getAsJsonArray())));
                Map<Slot, List<Integer>> sw = new EnumMap<>(Slot.class);
                if (o.has("swatches")) {
                    o.getAsJsonObject("swatches").entrySet().forEach(p -> {
                        List<Integer> colours = new ArrayList<>();
                        p.getValue().getAsJsonArray().forEach(c -> colours.add(c.getAsInt()));
                        sw.put(Slot.valueOf(p.getKey()), List.copyOf(colours));
                    });
                }
                oneForm.put(e.getKey(), new OneFormBody(Collections.unmodifiableMap(parts), Collections.unmodifiableMap(sw)));
            });
        }
        Map<String, Piece> pieces = new LinkedHashMap<>();
        root.getAsJsonObject("pieces").entrySet().forEach(e -> {
            JsonObject o = e.getValue().getAsJsonObject();
            List<Integer> palette = new ArrayList<>();
            if (o.has("palette")) {
                o.getAsJsonArray("palette").forEach(c -> palette.add(c.getAsInt()));
            }
            pieces.put(e.getKey(), new Piece(Slot.valueOf(o.get("slot").getAsString()), flag(o, "face"), flag(o, "onTop"), flag(o, "catch"), flag(o, "glow"), List.copyOf(palette), flag(o, "painted"),
                    flag(o, "starred")));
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
                    for (String piece : set) {
                        if (pieces.containsKey(piece) && pieces.get(piece).starred() || bodies.values().stream().anyMatch(b -> b.starred().contains(piece))) {
                            // owner 2026-12-12: a character's own feature is an option, never a race's default; a default uses only what the whole race shares in canon
                            throw new IllegalArgumentException(e.getKey() + " starts with " + piece + ", a character's own feature");
                        }
                    }
                    defaults.put(Form.valueOf(f.getKey()), new Defaults(set, List.copyOf(clear)));
                });
            }
            races.put(e.getKey(), new Race(show, Collections.unmodifiableMap(defaults)));
        });
        return new ShowData(Set.copyOf(dragons), Collections.unmodifiableMap(drake), Collections.unmodifiableMap(bodies), Collections.unmodifiableMap(pieces),
                Collections.unmodifiableMap(shows), Collections.unmodifiableMap(races), Collections.unmodifiableMap(swatches),
                Collections.unmodifiableMap(oneForm));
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

    /** The bodies worn on the one form of a race with no forms, with their parts. */
    public Map<String, OneFormBody> oneFormBodies() {
        return oneFormBodies;
    }

    /** The colours a drake colour slot offers first in its swatch row (a canon palette), before the slot's own. */
    public List<Integer> drakeSwatches(Slot slot) {
        return drakeSwatches.getOrDefault(slot, List.of());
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

    public java.util.Optional<Race> race(String id) {
        return java.util.Optional.ofNullable(races.get(id));
    }
}
