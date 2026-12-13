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
    record Art(String shape, int[] pixels, double[] pose) {
        Art(String shape, int[] pixels) {
            this(shape, pixels, new double[0]);
        }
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
        if (slot.colourOnly()) {
            return out; // a colour slot of the drake: its choices are colours already
        }
        List<String> drake = ShowLooks.DRAKE.getOrDefault(slot, List.of());
        List<String> oneForm = ShowLooks.ONE_FORM.values().stream().flatMap(b -> b.parts().getOrDefault(slot, List.of()).stream()).toList();
        // the bodies come from a set (no fixed order): by name, so the types found never change from run to run
        out.add(SlotCatalog.pieces(slot).stream().filter(p -> !drake.contains(p) && !oneForm.contains(p)).sorted(slot == Slot.BODY ? java.util.Comparator.naturalOrder() : (a, b) -> 0).toList());
        if (!drake.isEmpty()) {
            out.add(drake);
        }
        ShowLooks.ONE_FORM.entrySet().stream().sorted(Map.Entry.comparingByKey()).map(Map.Entry::getValue).forEach(b -> {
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

    /** The most a pose may move (degrees of rotation, pixels of pivot and origin) and still be the same pose family: a raised or swept wing is a type of its own. */
    static final double POSE_FAMILY = 5;
    /** The share of texels opaque in one but not the other that two pieces may differ by. */
    static final double ALPHA_AGREE = 0.95;
    /** The share of texels that may break the colour map (a few touched-up texels, a pupil one shade darker). */
    static final double MISFIT = 0.06;
    /** The luminance-rank correlation two painted textures need: the same light and shade, in other colours. */
    static final double LUMA_RANK = 0.85;

    /**
     * Whether {@code b} is a colour of {@code a}'s type: the same shape and flags, the same alpha mask, the same colour layout (a flat mask: at most {@link #MISFIT} of its
     * texels off a palette swap; a painted texture: that, or its luminance in the same rank order) and another colour (a repattern in the same colours is a type of its own).
     */
    static boolean sameKind(Art a, Art b, int[] swatchA, int[] swatchB) {
        if (!a.shape().equals(b.shape()) || a.pixels().length != b.pixels().length || alphaAgree(a, b) < ALPHA_AGREE || java.util.Arrays.equals(swatchA, swatchB)) {
            return false;
        }
        boolean painted = a.shape().startsWith("geo") || a.shape().startsWith("body");
        return misfit(a, b) <= MISFIT || painted && lumaRank(a, b) >= LUMA_RANK;
    }

    /**
     * Types and their colours (the design note): each piece joins the first earlier type whose head it is a colour of ({@link #sameKind}, the pose aside), so the
     * colours of a texture are found once for all its poses; then each type splits into pose families ({@link #POSE_FAMILY}). In slot order.
     */
    static List<List<String>> group(List<String> pieces) {
        Map<String, Art> arts = new LinkedHashMap<>();
        Map<String, int[]> swatches = new HashMap<>();
        for (String p : pieces) {
            arts.put(p, art(p));
            swatches.put(p, swatch(p));
        }
        List<List<String>> textures = new ArrayList<>();
        for (String p : pieces) {
            List<String> home = textures.stream().filter(t -> sameKind(arts.get(t.getFirst()), arts.get(p), swatches.get(t.getFirst()), swatches.get(p))
                    && t.stream().noneMatch(m -> java.util.Arrays.equals(swatches.get(m), swatches.get(p)) && poseDelta(arts.get(m), arts.get(p)) <= POSE_FAMILY)).findFirst().orElse(null);
            if (home == null) {
                textures.add(new ArrayList<>(List.of(p)));
            } else {
                home.add(p);
            }
        }
        List<List<String>> out = new ArrayList<>();
        for (List<String> t : textures) {
            List<List<String>> families = new ArrayList<>();
            for (String p : t) {
                families.stream().filter(f -> poseDelta(arts.get(f.getFirst()), arts.get(p)) <= POSE_FAMILY).findFirst()
                        .ifPresentOrElse(f -> f.add(p), () -> families.add(new ArrayList<>(List.of(p))));
            }
            families.forEach(f -> out.add(List.copyOf(f)));
        }
        out.sort(java.util.Comparator.comparingInt(g -> pieces.indexOf(g.getFirst())));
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

    /** The largest difference between two poses (degrees of rotation, pixels of pivot and origin); infinite when they place different numbers of things. */
    static double poseDelta(Art a, Art b) {
        if (a.pose().length != b.pose().length) {
            return Double.POSITIVE_INFINITY;
        }
        double max = 0;
        for (int i = 0; i < a.pose().length; i++) {
            max = Math.max(max, Math.abs(a.pose()[i] - b.pose()[i]));
        }
        return max;
    }

    /** Of the texels opaque in either, the share opaque in both. */
    static double alphaAgree(Art a, Art b) {
        int either = 0;
        int both = 0;
        for (int i = 0; i < Math.min(a.pixels().length, b.pixels().length); i++) {
            boolean pa = a.pixels()[i] >>> 24 != 0;
            boolean pb = b.pixels()[i] >>> 24 != 0;
            either += pa || pb ? 1 : 0;
            both += pa && pb ? 1 : 0;
        }
        return a.pixels().length != b.pixels().length ? 0 : either == 0 ? 1 : (double) both / either;
    }

    /**
     * How far {@code b} is from a recolour of {@code a}: each colour of one is sent to the colour the other mostly has there, and this is the share of the texels opaque in
     * both that do not follow it, the worse of the two ways. 0: a palette swap; a few per cent: the same painting with a few texels touched up.
     */
    static double misfit(Art a, Art b) {
        return Math.max(oneWay(a.pixels(), b.pixels()), oneWay(b.pixels(), a.pixels()));
    }

    private static double oneWay(int[] a, int[] b) {
        Map<Integer, Map<Integer, Integer>> votes = new HashMap<>();
        int both = 0;
        for (int i = 0; i < Math.min(a.length, b.length); i++) {
            if (a[i] >>> 24 != 0 && b[i] >>> 24 != 0) {
                both++;
                votes.computeIfAbsent(a[i], k -> new HashMap<>()).merge(b[i], 1, Integer::sum);
            }
        }
        int bad = 0;
        for (Map<Integer, Integer> v : votes.values()) {
            bad += v.values().stream().mapToInt(Integer::intValue).sum() - java.util.Collections.max(v.values());
        }
        return both == 0 ? 0 : (double) bad / both;
    }

    /** Spearman's rank correlation of the luminance of the texels opaque in both: 1 when light and shade fall in the same order, whatever the colours. */
    static double lumaRank(Art a, Art b) {
        List<int[]> both = new ArrayList<>();
        for (int i = 0; i < Math.min(a.pixels().length, b.pixels().length); i++) {
            if (a.pixels()[i] >>> 24 != 0 && b.pixels()[i] >>> 24 != 0) {
                both.add(new int[] {luma(a.pixels()[i]), luma(b.pixels()[i])});
            }
        }
        if (both.size() < 2) {
            return 1;
        }
        double[] ra = ranks(both.stream().mapToInt(p -> p[0]).toArray());
        double[] rb = ranks(both.stream().mapToInt(p -> p[1]).toArray());
        double ma = java.util.Arrays.stream(ra).average().orElse(0);
        double mb = java.util.Arrays.stream(rb).average().orElse(0);
        double num = 0;
        double da = 0;
        double db = 0;
        for (int i = 0; i < ra.length; i++) {
            num += (ra[i] - ma) * (rb[i] - mb);
            da += (ra[i] - ma) * (ra[i] - ma);
            db += (rb[i] - mb) * (rb[i] - mb);
        }
        // a flat piece (one shade) against another flat one has the same layout
        return da == 0 || db == 0 ? (da == db ? 1 : 0) : num / Math.sqrt(da * db);
    }

    /** Average ranks (ties share their mean rank). */
    private static double[] ranks(int[] v) {
        Integer[] idx = new Integer[v.length];
        for (int i = 0; i < v.length; i++) {
            idx[i] = i;
        }
        java.util.Arrays.sort(idx, java.util.Comparator.comparingInt(i -> v[i]));
        double[] out = new double[v.length];
        for (int i = 0; i < v.length;) {
            int j = i;
            while (j + 1 < v.length && v[idx[j + 1]] == v[idx[i]]) {
                j++;
            }
            for (int k = i; k <= j; k++) {
                out[idx[k]] = (i + j) / 2.0;
            }
            i = j + 1;
        }
        return out;
    }

    static int luma(int argb) {
        return ((argb >> 16 & 0xFF) * 299 + (argb >> 8 & 0xFF) * 587 + (argb & 0xFF) * 114) / 1000;
    }

    /** Each opaque texel's luminance band, 0 (darkest) to 3, by its rank among the piece's own luminances; -1 for a clear one. */
    static int[] bands(int[] pixels) {
        int[] distinct = java.util.Arrays.stream(pixels).filter(p -> p >>> 24 != 0).map(ColourVariantScan::luma).distinct().sorted().toArray();
        int[] out = new int[pixels.length];
        for (int i = 0; i < pixels.length; i++) {
            if (pixels[i] >>> 24 == 0) {
                out[i] = -1;
                continue;
            }
            int rank = java.util.Arrays.binarySearch(distinct, luma(pixels[i]));
            out[i] = distinct.length < 2 ? 0 : Math.min(3, rank * 4 / distinct.length);
        }
        return out;
    }

    /** Of the texels opaque in both, the share in the same luminance band: the same light and shade painted in other colours. */
    static double bandAgree(Art a, Art b) {
        int[] ba = bands(a.pixels());
        int[] bb = bands(b.pixels());
        int both = 0;
        int same = 0;
        for (int i = 0; i < Math.min(ba.length, bb.length); i++) {
            if (ba[i] >= 0 && bb[i] >= 0) {
                both++;
                same += ba[i] == bb[i] ? 1 : 0;
            }
        }
        return both == 0 ? 1 : (double) same / both;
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
        // when a piece is drawn (catches: in the human form too) is the member's own, not its look: not compared
        String flags = "|" + (show != null && show.onTop()) + (show != null && show.glow());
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
            return new Art("face|" + (PieceNames.FACE_GLOW.contains(piece) || show != null && show.glow()), px.stream().mapToInt(Integer::intValue).toArray());
        }
        boolean body = PieceNames.MODELS.contains(piece);
        String geo = text(ASSETS + "race_forms/geo/" + (body ? "models/" : "pieces/") + piece + ".json");
        if (geo == null) {
            return new Art("none:" + piece, new int[0]);
        }
        JsonObject g = JsonParser.parseString(geo).getAsJsonObject();
        g.remove("tint");
        List<Double> pose = new ArrayList<>();
        String dir = body ? "models/" : "pieces/";
        BufferedImage tex = image(ASSETS + "textures/entity/race_forms/" + dir + piece + ".png");
        BufferedImage accent = body ? image(ASSETS + "textures/entity/race_forms/accents/" + piece + ".png") : null;
        List<Integer> px = new ArrayList<>();
        // the texels each cube shows (its box-UV area), cube by cube, so two layouts of one painting compare equal
        List<int[]> cubes = new ArrayList<>();
        g.remove("texture");
        collectCubes(g, cubes);
        collectPose(g, pose);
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
                px.stream().mapToInt(Integer::intValue).toArray(), pose.stream().mapToDouble(Double::doubleValue).toArray());
    }

    /** The numbers that place the cubes (every rotation, pivot and origin, in file order), taken out of the json: the pose, compared apart from the shape. */
    private static void collectPose(JsonElement e, List<Double> out) {
        if (e.isJsonArray()) {
            e.getAsJsonArray().forEach(c -> collectPose(c, out));
        } else if (e.isJsonObject()) {
            JsonObject o = e.getAsJsonObject();
            o.remove("name");
            for (String key : new String[] {"rotation", "pivot", "origin"}) {
                if (o.has(key) && o.get(key).isJsonArray()) {
                    o.getAsJsonArray(key).forEach(n -> out.add(key.equals("rotation") ? Math.toDegrees(n.getAsDouble()) : n.getAsDouble()));
                    o.remove(key);
                }
            }
            o.entrySet().forEach(en -> collectPose(en.getValue(), out));
        }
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
