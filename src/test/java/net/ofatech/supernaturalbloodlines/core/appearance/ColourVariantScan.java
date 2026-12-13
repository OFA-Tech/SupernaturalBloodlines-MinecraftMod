package net.ofatech.supernaturalbloodlines.core.appearance;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.imageio.ImageIO;
import net.ofatech.supernaturalbloodlines.core.raceform.FaceMap;
import net.ofatech.supernaturalbloodlines.core.raceform.FaceMask;
import net.ofatech.supernaturalbloodlines.core.raceform.PartRamps;
import net.ofatech.supernaturalbloodlines.core.raceform.PieceNames;

/**
 * Finds the colour-only variants of every slot from the art itself (the design note 2026-12-13-gallery-types-colours-design.md): two pieces are one type when they have
 * the same non-colour flags, the same geometry (or face-mask layout) and the same opaque pixels, and every pixel colour of one is a function of the head's pixel colour
 * (the head's colours split its pixels at least as finely). Each piece joins the first head, in slot order, that refines it.
 */
final class ColourVariantScan {
    private static final String ASSETS = "/assets/supernaturalbloodlines/";

    /** The faces the face masks are painted on: Steve's, two rows tall, an iris that fills a two-pixel eye, one-pixel eyes, a sclera on the inside, eyes high on the face. */
    private static final List<FaceMap> FACES = List.of(FaceMap.STEVE,
            face(new FaceMap.Eyes(true, 3, 1, 5, 2, 1, 2, 5, 6, 2)),
            face(new FaceMap.Eyes(true, 4, 1, 5, 2, -1, 1, 5, -1, 1)),
            face(new FaceMap.Eyes(true, 4, 1, 5, 1, -1, 1, 5, -1, 1)),
            face(new FaceMap.Eyes(true, 4, 1, 5, 2, 2, 1, 5, 6, 1)),
            face(new FaceMap.Eyes(true, 2, 1, 5, 2, 1, 2, 5, 6, 1)),
            face(new FaceMap.Eyes(true, 1, 0, 6, 2, 0, 1, 6, 7, 2)));

    /** A piece as the scan sees it: what is not colour ({@code shape}) and its pixels in order ({@code pixels}, ARGB). */
    record Art(String shape, int[] pixels) {
    }

    private ColourVariantScan() {
    }

    private static FaceMap face(FaceMap.Eyes eyes) {
        return new FaceMap(eyes, new FaceMap.Mouth(true, 6, 3, 4), Optional.empty(), 1, 0xFFC69679, false, false, 0L);
    }

    /** Every slot's groups: head, then its colour variants (the head first), in slot order; a piece with no variant is a group of one. */
    static Map<Slot, List<List<String>>> groups() {
        Map<Slot, List<List<String>>> out = new LinkedHashMap<>();
        for (Slot slot : Slot.values()) {
            out.put(slot, groups(sources(slot)));
        }
        return out;
    }

    /** The lists a slot's choices come from, each scanned on its own: the slot's shared pieces, the drake's and each one-form body's parts are separate rigs. */
    static List<List<String>> sources(Slot slot) {
        List<List<String>> out = new ArrayList<>();
        List<String> drake = ShowLooks.DRAKE.getOrDefault(slot, List.of());
        List<String> oneForm = ShowLooks.ONE_FORM.values().stream().flatMap(b -> b.parts().getOrDefault(slot, List.of()).stream()).toList();
        out.add(SlotCatalog.pieces(slot).stream().filter(p -> !drake.contains(p) && !oneForm.contains(p)).toList());
        if (!drake.isEmpty()) {
            out.add(drake);
        }
        ShowLooks.ONE_FORM.values().forEach(b -> {
            if (!b.parts().getOrDefault(slot, List.of()).isEmpty()) {
                out.add(b.parts().get(slot));
            }
        });
        return out;
    }

    static List<List<String>> groups(List<List<String>> sources) {
        List<List<String>> out = new ArrayList<>();
        for (List<String> source : sources) {
            out.addAll(group(source));
        }
        return out;
    }

    static List<List<String>> group(List<String> pieces) {
        Map<String, Art> arts = new LinkedHashMap<>();
        for (String p : pieces) {
            arts.put(p, art(p));
        }
        // heads first: the finest split of pixels, in slot order among equals
        List<String> byFineness = new ArrayList<>(pieces);
        byFineness.sort((a, b) -> Integer.compare(classes(arts.get(b).pixels()), classes(arts.get(a).pixels())));
        Map<String, List<String>> heads = new LinkedHashMap<>();
        Map<String, String> headOf = new HashMap<>();
        for (String p : byFineness) {
            String head = heads.keySet().stream().filter(h -> refines(arts.get(h), arts.get(p))).findFirst().orElse(null);
            if (head == null) {
                heads.put(p, new ArrayList<>(List.of(p)));
                headOf.put(p, p);
            } else {
                heads.get(head).add(p);
                headOf.put(p, head);
            }
        }
        // back in slot order: a group sits where its first piece does, its pieces in slot order
        List<List<String>> out = new ArrayList<>();
        java.util.Set<String> done = new java.util.HashSet<>();
        for (String p : pieces) {
            String head = headOf.get(p);
            if (done.add(head)) {
                List<String> members = new ArrayList<>(heads.get(head));
                members.sort(java.util.Comparator.comparingInt(pieces::indexOf));
                out.add(List.copyOf(members));
            }
        }
        return out;
    }

    /**
     * The swatch of a choice: {iris, sclera} (0xrrggbb, -1 for none). A face eye: the colour of Steve's iris pixel and of his sclera pixel (a slit eye's ring, a ringed eye's
     * outer colour); an eye painted on a body: the inner and the outer cube's second shade; a hair colour: its colour; anything else: its most common colour and no sclera.
     */
    static int[] swatch(String piece) {
        Optional<Integer> hair = SlotCatalog.hairColour(piece);
        if (hair.isPresent()) {
            return new int[] {hair.get(), -1};
        }
        if (bodyEyes(piece)) {
            int[] px = drakeEyes(piece).pixels();
            return new int[] {px[1] & 0xFFFFFF, px[5] & 0xFFFFFF};
        }
        int tint = tintOf(piece);
        if (PieceNames.FACE.contains(piece)) {
            int[] mask = FaceMask.paint(piece, FaceMap.STEVE, false);
            FaceMap.Eyes e = FaceMap.STEVE.eyes();
            int iris = mask[(8 + e.row()) * 64 + 8 + e.leftIris()];
            int sclera = mask[(8 + e.row()) * 64 + 8 + e.leftSclera()];
            if (iris >>> 24 != 0 || sclera >>> 24 != 0) {
                return new int[] {iris >>> 24 == 0 ? -1 : times(iris, tint), sclera >>> 24 == 0 ? -1 : times(sclera, tint)};
            }
        }
        Map<Integer, Integer> count = new HashMap<>();
        for (int p : art(piece).pixels()) {
            if (p >>> 24 != 0) {
                count.merge(p & 0xFFFFFF, 1, Integer::sum);
            }
        }
        int common = count.entrySet().stream().max(Map.Entry.<Integer, Integer>comparingByValue().thenComparing(Map.Entry.comparingByKey())).map(Map.Entry::getKey).orElse(-1);
        return new int[] {common < 0 ? -1 : times(common, tint), -1};
    }

    /** The colour a grey piece is drawn through (its show tint, else its geometry's), white for a piece in its own colours. */
    private static int tintOf(String piece) {
        var show = ShowData.get().pieces().get(piece);
        if (show != null && show.tinted()) {
            return show.tint();
        }
        String geo = text(ASSETS + "race_forms/geo/pieces/" + piece + ".json");
        if (geo != null) {
            JsonObject g = JsonParser.parseString(geo).getAsJsonObject();
            if (g.has("tint")) {
                return Integer.parseInt(g.get("tint").getAsString().replace("#", ""), 16);
            }
        }
        return 0xFFFFFF;
    }

    /** {@code argb}'s colour times {@code tint}, channel by channel (what a tinted draw does). */
    private static int times(int argb, int tint) {
        int out = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            out |= ((argb >> shift & 0xFF) * (tint >> shift & 0xFF) / 255) << shift;
        }
        return out;
    }

    private static int classes(int[] pixels) {
        return (int) java.util.Arrays.stream(pixels).distinct().count();
    }

    /** Whether {@code b} is {@code a} with its colours changed: same shape, same opaque pixels, and each of a's colours always becomes the same one colour of b. */
    static boolean refines(Art a, Art b) {
        if (!a.shape().equals(b.shape()) || a.pixels().length != b.pixels().length) {
            return false;
        }
        Map<Integer, Integer> f = new HashMap<>();
        Map<Integer, Integer> back = new HashMap<>();
        for (int i = 0; i < a.pixels().length; i++) {
            int pa = a.pixels()[i];
            int pb = b.pixels()[i];
            if ((pa >>> 24) != (pb >>> 24)) {
                return false;
            }
            if (pa >>> 24 == 0) {
                continue;
            }
            Integer seen = f.putIfAbsent(pa, pb);
            Integer seenBack = back.putIfAbsent(pb, pa);
            if (seen != null && seen != pb || seenBack != null && seenBack != pa) {
                return false;
            }
        }
        return true;
    }

    /** The art of one choice: a face mask, a geometry piece, a body, a hair colour, or a part painted on a body. */
    static Art art(String piece) {
        var show = ShowData.get().pieces().get(piece);
        String flags = show == null ? "" : "|" + show.slot() + show.face() + show.onTop() + show.catches() + show.glow();
        Optional<Integer> hair = SlotCatalog.hairColour(piece);
        if (hair.isPresent()) {
            return new Art("hair", new int[] {0xFF000000 | hair.get()});
        }
        if (bodyEyes(piece)) {
            return drakeEyes(piece);
        }
        if (ShowLooks.DRAKE.get(Slot.SCALES).contains(piece)) {
            return drakeScales(piece);
        }
        if (PieceNames.DRAKE.contains(piece) || PieceNames.ONE_FORM_PARTS.contains(piece)) {
            // a drake or one-form part: its own bones, or a colour slot of the body (no art of its own to compare)
            return new Art("part:" + piece, new int[0]);
        }
        if (PieceNames.FACE.contains(piece)) {
            List<Integer> px = new ArrayList<>();
            for (FaceMap m : FACES) {
                for (int v : FaceMask.paint(piece, m, false)) {
                    px.add(v);
                }
            }
            return new Art("face" + flags + PieceNames.FACE_GLOW.contains(piece), px.stream().mapToInt(Integer::intValue).toArray());
        }
        boolean body = PieceNames.MODELS.contains(piece);
        String geo = text(ASSETS + "race_forms/geo/" + (body ? "models/" : "pieces/") + piece + ".json");
        if (geo == null) {
            return new Art("none:" + piece, new int[0]);
        }
        JsonObject g = JsonParser.parseString(geo).getAsJsonObject();
        g.remove("tint");
        String dir = body ? "models/" : "pieces/";
        BufferedImage tex = image(ASSETS + "textures/entity/race_forms/" + dir + piece + ".png");
        BufferedImage accent = body ? image(ASSETS + "textures/entity/race_forms/accents/" + piece + ".png") : null;
        List<Integer> px = new ArrayList<>();
        // the texels each cube shows (its box-UV area), cube by cube, so two layouts of one painting compare equal
        List<int[]> cubes = new ArrayList<>();
        g.remove("texture");
        collectCubes(g, cubes);
        for (BufferedImage img : new BufferedImage[] {tex, accent}) {
            if (img == null) {
                continue;
            }
            for (int[] c : cubes) {
                for (int y = c[1]; y < c[1] + c[3]; y++) {
                    for (int x = c[0]; x < c[0] + c[2]; x++) {
                        px.add(x < img.getWidth() && y < img.getHeight() ? texel(img, x, y, piece) : 0);
                    }
                }
            }
        }
        return new Art((body ? "body" : "geo") + flags + "|" + canonical(g) + "|" + (tex != null) + (accent != null) + "|" + PieceNames.GLOW_PASS.contains(piece),
                px.stream().mapToInt(Integer::intValue).toArray());
    }

    /** Each cube's box-UV area ({u, v, width, height} in texels), in file order; the uv is removed from the json so only the shape is compared. */
    private static void collectCubes(JsonElement e, List<int[]> out) {
        if (e.isJsonArray()) {
            e.getAsJsonArray().forEach(c -> collectCubes(c, out));
        } else if (e.isJsonObject()) {
            JsonObject o = e.getAsJsonObject();
            if (o.has("size") && o.has("uv") && o.get("uv").isJsonArray()) {
                var s = o.getAsJsonArray("size");
                var uv = o.getAsJsonArray("uv");
                int w = (int) Math.ceil(s.get(0).getAsFloat());
                int h = (int) Math.ceil(s.get(1).getAsFloat());
                int d = (int) Math.ceil(s.get(2).getAsFloat());
                out.add(new int[] {uv.get(0).getAsInt(), uv.get(1).getAsInt(), 2 * d + 2 * w, d + h});
                o.remove("uv");
            }
            o.entrySet().forEach(en -> collectCubes(en.getValue(), out));
        }
    }

    private static int texel(BufferedImage img, int x, int y, String piece) {
        int p = img.getRGB(x, y);
        if (p >>> 24 == 0) {
            return 0;
        }
        return PartRamps.has(piece) ? PartRamps.tint(piece, p) : p;
    }

    private static BufferedImage image(String path) {
        try (InputStream in = ColourVariantScan.class.getResourceAsStream(path)) {
            return in == null ? null : ImageIO.read(in);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** The drake's and the one-form bodies' eye styles, painted on the body by {@code ShowLooks.paint}. */
    static boolean bodyEyes(String piece) {
        return ShowLooks.DRAKE.get(Slot.EYES).contains(piece) || ShowLooks.ONE_FORM.values().stream().anyMatch(b -> b.parts().getOrDefault(Slot.EYES, List.of()).contains(piece));
    }

    /** An eye style as the body draws it: the four shades of the inner and the outer eye cube. */
    private static Art drakeEyes(String style) {
        int[] markers = {0xfe01a1, 0xfe02a2, 0xfe03a3, 0xfe04a4, 0xfe11b1, 0xfe12b2, 0xfe13b3, 0xfe14b4};
        int[] out = new int[markers.length];
        for (int i = 0; i < markers.length; i++) {
            out[i] = ShowLooks.paint(0xFF000000 | markers[i], -1, -1, -1, style, "veldora_blue");
        }
        return new Art("body-eyes:" + (ShowLooks.DRAKE.get(Slot.EYES).contains(style) ? "drake" : "one-form"), out);
    }

    /** A Scales choice of the drake as drawn: every texel of the drake painted with that choice and the colours it starts with (a preset's own, else the texture's). */
    private static Art drakeScales(String part) {
        String drake = ShowLooks.DRAKE.get(Slot.BODY).getFirst();
        BufferedImage img = image(ASSETS + "textures/entity/race_forms/models/" + drake + ".png");
        int preset = ShowLooks.DRAKE_PRESETS.indexOf(part);
        int scales = preset < 0 ? -1 : ShowData.get().drakeSwatches(Slot.SCALES).get(preset);
        int plate = preset < 0 ? -1 : ShowData.get().drakeSwatches(Slot.UNDERSIDE).get(preset);
        int sail = preset < 0 ? -1 : ShowData.get().drakeSwatches(Slot.MEMBRANE).get(preset);
        int[] out = new int[img.getWidth() * img.getHeight()];
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                int p = img.getRGB(x, y);
                out[y * img.getWidth() + x] = p >>> 24 == 0 ? 0 : ShowLooks.paint(PartRamps.has(drake) ? PartRamps.tint(drake, p) : p, scales, plate, sail, "ember_full", part);
            }
        }
        return new Art("drake-scales", out);
    }

    private static String canonical(JsonElement e) {
        return e.toString();
    }

    private static String text(String path) {
        try (InputStream in = ColourVariantScan.class.getResourceAsStream(path)) {
            return in == null ? null : new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

}
