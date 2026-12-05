package net.ofatech.supernaturalbloodlines.parts.raceforms.client.look;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/**
 * What each family looks like on the client: a creature to copy, pieces to wear, and where a held item is drawn on a copy. Read from
 * {@code assets/supernaturalbloodlines/race_forms/looks.json} on every resource reload; an entry that does not parse is skipped, a family with no entry
 * is not drawn at all. The server never sends a look, only the family id.
 */
public final class LookAssets extends SimplePreparableReloadListener<Map<String, LookAssets.LookSpec>> {
    public static final ResourceLocation FILE = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "race_forms/looks.json");

    public record HeldSpot(float x, float y, float z, float rot) {
    }

    /** @param raceCreature a creature for single races of the family, by race id */
    public record LookSpec(Optional<ResourceLocation> creature, List<String> pieces, Optional<HeldSpot> held, Map<String, ResourceLocation> raceCreature) {
        /** The creature to copy for this race: its own, else the family's. */
        public Optional<ResourceLocation> creatureFor(String raceId) {
            ResourceLocation own = raceCreature.get(raceId);
            return own != null ? Optional.of(own) : creature;
        }
    }

    private static volatile Map<String, LookSpec> current = Map.of();

    public static Optional<LookSpec> of(String familyId) {
        return Optional.ofNullable(current.get(familyId));
    }

    /** The pure parse: a family with a bad entry is left out, not thrown for. */
    public static Map<String, LookSpec> parse(String json) {
        Map<String, LookSpec> out = new LinkedHashMap<>();
        JsonObject root;
        try {
            root = JsonParser.parseString(json).getAsJsonObject();
        } catch (RuntimeException e) {
            return out;
        }
        for (Map.Entry<String, JsonElement> e : root.entrySet()) {
            try {
                out.put(e.getKey(), spec(e.getValue().getAsJsonObject()));
            } catch (RuntimeException ex) {
                SupernaturalBloodlines.LOGGER.warn("Race forms: look of {} skipped ({})", e.getKey(), ex.getMessage());
            }
        }
        return out;
    }

    private static LookSpec spec(JsonObject o) {
        Optional<ResourceLocation> creature = o.has("creature") ? Optional.of(location(o.get("creature").getAsString())) : Optional.empty();
        List<String> pieces = new ArrayList<>();
        if (o.has("pieces")) {
            o.getAsJsonArray("pieces").forEach(p -> pieces.add(p.getAsString()));
        }
        Optional<HeldSpot> held = Optional.empty();
        if (o.has("held")) {
            JsonObject h = o.getAsJsonObject("held");
            held = Optional.of(new HeldSpot(h.get("x").getAsFloat(), h.get("y").getAsFloat(), h.get("z").getAsFloat(), h.get("rot").getAsFloat()));
        }
        Map<String, ResourceLocation> races = new LinkedHashMap<>();
        if (o.has("races")) {
            o.getAsJsonObject("races").entrySet().forEach(r -> races.put(r.getKey(), location(r.getValue().getAsString())));
        }
        return new LookSpec(creature, List.copyOf(pieces), held, Map.copyOf(races));
    }

    private static ResourceLocation location(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl == null) {
            throw new IllegalArgumentException("not a resource location: " + id);
        }
        return rl;
    }

    @Override
    protected Map<String, LookSpec> prepare(ResourceManager manager, ProfilerFiller profiler) {
        try (Reader reader = manager.getResourceOrThrow(FILE).openAsReader()) {
            return parse(readAll(reader));
        } catch (IOException | RuntimeException e) {
            SupernaturalBloodlines.LOGGER.warn("Race forms: looks.json could not be read ({})", e.getMessage());
            return Map.of();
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
    protected void apply(Map<String, LookSpec> looks, ResourceManager manager, ProfilerFiller profiler) {
        current = Map.copyOf(looks);
    }
}
