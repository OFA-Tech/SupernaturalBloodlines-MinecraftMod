package net.ofatech.supernaturalbloodlines.parts.raceforms.client.look;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.raceform.HeldSpots;
import net.ofatech.supernaturalbloodlines.core.raceform.HeldSpots.Anchor;
import net.ofatech.supernaturalbloodlines.core.raceform.Tint;

/**
 * What each family and race looks like on the client, read from {@code assets/supernaturalbloodlines/race_forms/looks.json} on every resource reload; an entry
 * that does not parse is skipped, a family with no entry is not drawn at all. The server never sends a look, only the family id.
 *
 * <p>A family entry gives the look of every race in it; its {@code races} map overrides single races (a string is a creature; an object may carry
 * {@code creature}, {@code model}, {@code variant}, {@code tint}, {@code scale}, {@code grey}, {@code pieces}, {@code plain}, {@code hide}, {@code held}). A race that names a creature
 * or a body drops the family's, {@code plain} drops both; everything it does not name it inherits. {@code worn} maps a race id to the pieces it always wears
 * (races of a family that already looks human). A piece is {@code "name"} or {@code "name:#rrggbb"}.
 */
public final class LookAssets extends SimplePreparableReloadListener<LookAssets.Looks> {
    public static final ResourceLocation FILE = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "race_forms/looks.json");

    /**
     * Where a creature with no hand holds what the player holds ({@link HeldSpots}). {@code yaw} turns the item across the body (90: a stick in a mouth),
     * {@code rot} tips it, {@code scale} is its size (1 = as in a hand), {@code grip} slides it back along its own length so it is held by its middle.
     */
    public record HeldSpot(Anchor anchor, float x, float y, float z, float yaw, float rot, float scale, float grip, boolean hideOff) {
    }

    /** @param tint 0xrrggbb, or {@link Tint#NONE} for the piece's own colour */
    public record PieceRef(String name, int tint) {
    }

    /**
     * @param creatures candidates for the creature to copy; the first that exists is used
     * @param model one of our own bodies
     * @param variant NBT loaded into the creature copy (its colour or type)
     * @param tint multiplies the colours of the creature or the body
     * @param grey 0 to 1: how far the player's own skin is drawn toward grey (the tint then darkens it), for a look that is {@code plain}
     * @param choiceTints colours for explicit gallery choices, including the legacy pieces, never drawn on their own
     * @param plain the player's own body, whatever the family drew
     * @param hide bones of a body left out
     */
    public record RaceLook(List<ResourceLocation> creatures, Optional<String> model, CompoundTag variant, int tint, float scale, float grey, List<PieceRef> pieces,
                           List<PieceRef> choiceTints, boolean plain, Set<String> hide, Optional<HeldSpot> held) {
        /** The shape before {@code choiceTints}: its choices are coloured by the pieces alone. */
        public RaceLook(List<ResourceLocation> creatures, Optional<String> model, CompoundTag variant, int tint, float scale, float grey, List<PieceRef> pieces,
                        boolean plain, Set<String> hide, Optional<HeldSpot> held) {
            this(creatures, model, variant, tint, scale, grey, pieces, pieces, plain, hide, held);
        }

        /** The true form is a human body with pieces (no creature, no model): its Human Form may wear any of them (owner 2026-12-09). */
        public boolean humanBodied() {
            return creatures.isEmpty() && model.isEmpty();
        }

        /** This look for a body of ours picked in the gallery: the body keeps its own default tint, the race's is for the creature copy the body stands in for. */
        public RaceLook onChosenBody() {
            return tint == Tint.NONE ? this : new RaceLook(creatures, model, variant, Tint.NONE, scale, grey, pieces, choiceTints, plain, hide, held);
        }

        public Optional<ResourceLocation> pick(Predicate<ResourceLocation> exists) {
            return creatures.stream().filter(exists).findFirst();
        }

        /** Every creature named, for the checks. */
        public Set<ResourceLocation> allCreatures() {
            return new LinkedHashSet<>(creatures);
        }
    }

    public record LookSpec(RaceLook family, Map<String, RaceLook> races) {
        /** The look of this race: its own entry on top of the family's. */
        public RaceLook of(String raceId) {
            RaceLook own = races.get(raceId);
            return own != null ? own : family;
        }
    }

    public record Looks(Map<String, LookSpec> families, Map<String, List<PieceRef>> worn) {
        static final Looks EMPTY = new Looks(Map.of(), Map.of());
    }

    private static volatile Looks current = Looks.EMPTY;

    public static Optional<LookSpec> of(String familyId) {
        return Optional.ofNullable(current.families().get(familyId));
    }

    /** The pieces a race always wears; empty for most. */
    public static List<PieceRef> worn(String raceId) {
        return current.worn().getOrDefault(raceId, List.of());
    }

    /** Every piece one race wears, from the looks: its family's look (its own entry on top) when it has a family, any entry that names it in another family, and its worn marks. */
    public static List<String> piecesOf(String raceId, String familyId) {
        return piecesOf(current, raceId, familyId);
    }

    public static List<String> piecesOf(Looks looks, String raceId, String familyId) {
        Set<String> out = new LinkedHashSet<>();
        LookSpec family = looks.families().get(familyId);
        if (family != null) {
            family.of(raceId).pieces().forEach(p -> out.add(p.name()));
        }
        looks.families().values().forEach(spec -> {
            RaceLook own = spec.races().get(raceId);
            if (own != null) {
                own.pieces().forEach(p -> out.add(p.name()));
            }
        });
        looks.worn().getOrDefault(raceId, List.of()).forEach(p -> out.add(p.name()));
        return List.copyOf(out);
    }

    /** The pure parse: an entry that is bad is left out, not thrown for. */
    public static Looks parse(String json) {
        JsonObject root;
        try {
            root = JsonParser.parseString(json).getAsJsonObject();
        } catch (RuntimeException e) {
            return Looks.EMPTY;
        }
        Map<String, LookSpec> families = new LinkedHashMap<>();
        Map<String, List<PieceRef>> worn = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> e : root.entrySet()) {
            try {
                if (e.getKey().equals("worn")) {
                    for (Map.Entry<String, JsonElement> w : e.getValue().getAsJsonObject().entrySet()) {
                        try {
                            worn.put(w.getKey(), pieces(w.getValue()));
                        } catch (RuntimeException ex) {
                            SupernaturalBloodlines.LOGGER.warn("Race forms: worn pieces of {} skipped ({})", w.getKey(), ex.getMessage());
                        }
                    }
                } else {
                    families.put(e.getKey(), family(e.getValue().getAsJsonObject()));
                }
            } catch (RuntimeException ex) {
                SupernaturalBloodlines.LOGGER.warn("Race forms: look of {} skipped ({})", e.getKey(), ex.getMessage());
            }
        }
        return new Looks(Map.copyOf(families), Map.copyOf(worn));
    }

    private static final RaceLook BLANK = new RaceLook(List.of(), Optional.empty(), new CompoundTag(), Tint.NONE, 1.0f, 0f, List.of(), List.of(), false, Set.of(), Optional.empty());

    private static LookSpec family(JsonObject o) {
        RaceLook base = merge(BLANK, o);
        Map<String, RaceLook> races = new LinkedHashMap<>();
        if (o.has("races")) {
            for (Map.Entry<String, JsonElement> r : o.getAsJsonObject("races").entrySet()) {
                try {
                    JsonElement v = r.getValue();
                    JsonObject entry = new JsonObject();
                    if (v.isJsonPrimitive()) {
                        entry.addProperty("creature", v.getAsString());
                    } else {
                        entry = v.getAsJsonObject();
                    }
                    races.put(r.getKey(), merge(base, entry));
                } catch (RuntimeException ex) {
                    SupernaturalBloodlines.LOGGER.warn("Race forms: look of race {} skipped ({})", r.getKey(), ex.getMessage());
                }
            }
        }
        return new LookSpec(base, Map.copyOf(races));
    }

    private static RaceLook merge(RaceLook base, JsonObject o) {
        List<ResourceLocation> creatures = base.creatures();
        Optional<String> model = base.model();
        boolean plain = base.plain();
        if (o.has("creature")) {
            creatures = creatures(o.get("creature"));
            model = Optional.empty();
            plain = false;
        }
        if (o.has("model")) {
            model = Optional.of(o.get("model").getAsString());
            creatures = List.of();
            plain = false;
        }
        if (o.has("plain") && o.get("plain").getAsBoolean()) {
            creatures = List.of();
            model = Optional.empty();
            plain = true;
        }
        List<PieceRef> pieces = o.has("pieces") ? pieces(o.get("pieces")) : base.pieces();
        List<PieceRef> choiceTints = o.has("choiceTints")
                ? java.util.stream.Stream.concat(pieces(o.get("choiceTints")).stream(), pieces.stream()).toList()
                : o.has("pieces") ? pieces : base.choiceTints();
        CompoundTag variant = o.has("variant") ? variant(o.getAsJsonObject("variant")) : base.variant();
        int tint = o.has("tint") ? Tint.parse(o.get("tint").getAsString()) : base.tint();
        float scale = o.has("scale") ? o.get("scale").getAsFloat() : base.scale();
        float grey = o.has("grey") ? Math.max(0f, Math.min(1f, o.get("grey").getAsFloat())) : base.grey();
        Set<String> hide = base.hide();
        if (o.has("hide")) {
            Set<String> h = new LinkedHashSet<>();
            o.getAsJsonArray("hide").forEach(b -> h.add(b.getAsString()));
            hide = Set.copyOf(h);
        }
        Optional<HeldSpot> held = base.held();
        if (o.has("held")) {
            held = Optional.of(heldSpot(o.getAsJsonObject("held")));
        }
        return new RaceLook(List.copyOf(creatures), model, variant, tint, scale, grey, pieces, choiceTints, plain, hide, held);
    }

    private static HeldSpot heldSpot(JsonObject h) {
        return new HeldSpot(h.has("anchor") ? Anchor.parse(h.get("anchor").getAsString()) : Anchor.BODY, num(h, "x", 0f), num(h, "y", 0f), num(h, "z", 0f), num(h, "yaw", 0f),
                num(h, "rot", 0f), num(h, "scale", 1f), num(h, "grip", 0f), h.has("off") && "hide".equals(h.get("off").getAsString()));
    }

    private static float num(JsonObject o, String key, float fallback) {
        return o.has(key) ? o.get(key).getAsFloat() : fallback;
    }

    private static List<ResourceLocation> creatures(JsonElement e) {
        List<ResourceLocation> out = new ArrayList<>();
        if (e.isJsonArray()) {
            e.getAsJsonArray().forEach(c -> out.add(location(c.getAsString())));
        } else {
            out.add(location(e.getAsString()));
        }
        return out;
    }

    private static List<PieceRef> pieces(JsonElement e) {
        List<PieceRef> out = new ArrayList<>();
        for (JsonElement p : e.getAsJsonArray()) {
            String text = p.getAsString();
            int colon = text.indexOf(':');
            out.add(colon < 0 ? new PieceRef(text, Tint.NONE) : new PieceRef(text.substring(0, colon), Tint.parse(text.substring(colon + 1))));
        }
        return List.copyOf(out);
    }

    private static CompoundTag variant(JsonObject o) {
        CompoundTag tag = new CompoundTag();
        for (Map.Entry<String, JsonElement> e : o.entrySet()) {
            JsonPrimitive p = e.getValue().getAsJsonPrimitive();
            if (p.isBoolean()) {
                tag.putBoolean(e.getKey(), p.getAsBoolean());
            } else if (p.isNumber()) {
                String s = p.getAsString();
                if (s.contains(".")) {
                    tag.putDouble(e.getKey(), p.getAsDouble());
                } else {
                    tag.putInt(e.getKey(), p.getAsInt());
                }
            } else {
                tag.putString(e.getKey(), p.getAsString());
            }
        }
        return tag;
    }

    private static ResourceLocation location(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl == null) {
            throw new IllegalArgumentException("not a resource location: " + id);
        }
        return rl;
    }

    @Override
    protected Looks prepare(ResourceManager manager, ProfilerFiller profiler) {
        try (Reader reader = manager.getResourceOrThrow(FILE).openAsReader()) {
            return parse(readAll(reader));
        } catch (IOException | RuntimeException e) {
            SupernaturalBloodlines.LOGGER.warn("Race forms: looks.json could not be read ({})", e.getMessage());
            return Looks.EMPTY;
        }
    }

    private static String readAll(Reader reader) throws IOException {
        StringBuilder sb = new StringBuilder();
        char[] buf = new char[4096];
        int n;
        while ((n = reader.read(buf)) > 0) {
            sb.append(buf, 0, n);
        }
        return sb.toString();
    }

    @Override
    protected void apply(Looks looks, ResourceManager manager, ProfilerFiller profiler) {
        current = looks;
    }
}
