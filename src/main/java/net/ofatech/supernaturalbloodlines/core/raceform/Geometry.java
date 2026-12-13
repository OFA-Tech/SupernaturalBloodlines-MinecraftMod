package net.ofatech.supernaturalbloodlines.core.raceform;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * The shape of a piece or a body, read from the JSON that tools/art/blockbench/export_geometry.js writes from a Blockbench project. Bones are in the
 * convention of a Java entity model (y down, pivots relative to the parent's), so they go straight into a {@code LayerDefinition}. A piece has a mount on
 * the part of the player it is worn on ({@code head}, {@code body}, an arm or a leg); a body has one mount, {@code root}. A body may carry a {@code scale} it is drawn at
 * (a small creature modelled in fine pixels, as the slimes are). Pure: Gson only.
 */
public record Geometry(int texWidth, int texHeight, int tint, boolean glow, float scale, Optional<Accent> accent, List<Mount> mounts) {
    public static final Set<String> ATTACHES = Set.of("head", "body", "right_arm", "left_arm", "right_leg", "left_leg", "root");

    /** A second grey texture of a body (accents/<name>.png, the same uv layout) drawn again over it at this tint, full bright when {@code glow}: its eyes, flames, notes. */
    public record Accent(int tint, boolean glow) {
    }

    public record Vec(float x, float y, float z) {
    }

    public record Cube(Vec origin, Vec size, float u, float v, float inflate, boolean mirror) {
    }

    public record Bone(String name, Vec pivot, Vec rotation, List<Cube> cubes, List<Bone> children) {
    }

    public record Mount(String attach, List<Bone> bones) {
    }

    /** Every bone name, in file order; they are unique across the whole file. */
    public List<String> boneNames() {
        List<String> out = new ArrayList<>();
        for (Mount m : mounts) {
            collect(m.bones(), out);
        }
        return out;
    }

    /** How high the body stands in blocks as drawn (its scale included): from the ground (y 24 of a Java entity model) to the top of its highest cube. */
    public float heightBlocks() {
        float top = 24f;
        for (Mount m : mounts) {
            top = Math.min(top, topOf(m.bones(), 0f));
        }
        return (24f - top) / 16f * scale;
    }

    private static float topOf(List<Bone> bones, float parentY) {
        float top = 24f;
        for (Bone b : bones) {
            float y = parentY + b.pivot().y();
            for (Cube c : b.cubes()) {
                top = Math.min(top, y + c.origin().y());
            }
            top = Math.min(top, topOf(b.children(), y));
        }
        return top;
    }

    private static void collect(List<Bone> bones, List<String> out) {
        for (Bone b : bones) {
            out.add(b.name());
            collect(b.children(), out);
        }
    }

    /** @throws IllegalArgumentException with the reason, for a file that is not valid */
    public static Geometry parse(String json) {
        try {
            return read(JsonParser.parseString(json).getAsJsonObject());
        } catch (IllegalStateException | ClassCastException | NullPointerException | IndexOutOfBoundsException | com.google.gson.JsonParseException e) {
            throw new IllegalArgumentException("geometry does not parse: " + e, e);
        }
    }

    private static Geometry read(JsonObject o) {
        JsonArray tex = o.getAsJsonArray("texture");
        int w = tex.get(0).getAsInt();
        int h = tex.get(1).getAsInt();
        if (w <= 0 || h <= 0) {
            throw new IllegalArgumentException("texture size " + w + "x" + h);
        }
        int tint = 0xffffff;
        if (o.has("tint")) {
            tint = Integer.parseInt(o.get("tint").getAsString().replace("#", ""), 16) & 0xffffff;
        }
        List<Mount> mounts = new ArrayList<>();
        Set<String> names = new HashSet<>();
        for (JsonElement m : o.getAsJsonArray("mounts")) {
            JsonObject mo = m.getAsJsonObject();
            String attach = mo.get("attach").getAsString();
            if (!ATTACHES.contains(attach)) {
                throw new IllegalArgumentException("unknown attach " + attach);
            }
            mounts.add(new Mount(attach, bones(mo.getAsJsonArray("bones"), w, h, names)));
        }
        if (mounts.isEmpty()) {
            throw new IllegalArgumentException("no mounts");
        }
        float scale = o.has("scale") ? o.get("scale").getAsFloat() : 1f;
        if (!(scale > 0f && scale <= 4f)) {
            throw new IllegalArgumentException("scale " + scale);
        }
        Optional<Accent> accent = Optional.empty();
        if (o.has("accent")) {
            JsonObject a = o.getAsJsonObject("accent");
            accent = Optional.of(new Accent(Integer.parseInt(a.get("tint").getAsString().replace("#", ""), 16) & 0xffffff, !a.has("glow") || a.get("glow").getAsBoolean()));
        }
        return new Geometry(w, h, tint, o.has("glow") && o.get("glow").getAsBoolean(), scale, accent, List.copyOf(mounts));
    }

    private static List<Bone> bones(JsonArray array, int w, int h, Set<String> names) {
        List<Bone> out = new ArrayList<>();
        for (JsonElement e : array) {
            JsonObject b = e.getAsJsonObject();
            String name = b.get("name").getAsString();
            if (!names.add(name)) {
                throw new IllegalArgumentException("two bones are called " + name);
            }
            List<Cube> cubes = new ArrayList<>();
            if (b.has("cubes")) {
                for (JsonElement c : b.getAsJsonArray("cubes")) {
                    cubes.add(cube(name, c.getAsJsonObject(), w, h));
                }
            }
            List<Bone> children = b.has("children") ? bones(b.getAsJsonArray("children"), w, h, names) : List.of();
            Vec rotation = b.has("rotation") ? vec(b.getAsJsonArray("rotation")) : new Vec(0, 0, 0);
            out.add(new Bone(name, vec(b.getAsJsonArray("pivot")), rotation, List.copyOf(cubes), children));
        }
        return List.copyOf(out);
    }

    private static Cube cube(String bone, JsonObject c, int w, int h) {
        Vec size = vec(c.getAsJsonArray("size"));
        JsonArray uv = c.getAsJsonArray("uv");
        float u = uv.get(0).getAsFloat();
        float v = uv.get(1).getAsFloat();
        if (size.x() < 0 || size.y() < 0 || size.z() < 0) {
            throw new IllegalArgumentException(bone + ": a cube with a negative size");
        }
        // the box unwrap of a cube: 2 depths and 2 widths across, a depth and a height down
        int across = (int) Math.ceil(2 * size.z() + 2 * size.x());
        int down = (int) Math.ceil(size.z() + size.y());
        if (u < 0 || v < 0 || u + across > w || v + down > h) {
            throw new IllegalArgumentException(bone + ": a cube's faces leave the " + w + "x" + h + " texture (uv " + u + "," + v + " needs " + across + "x" + down + ")");
        }
        return new Cube(vec(c.getAsJsonArray("origin")), size, u, v, c.has("inflate") ? c.get("inflate").getAsFloat() : 0f, c.has("mirror") && c.get("mirror").getAsBoolean());
    }

    private static Vec vec(JsonArray a) {
        if (a.size() != 3) {
            throw new IllegalArgumentException("a vector needs three numbers");
        }
        return new Vec(a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat());
    }
}
