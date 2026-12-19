package net.ofatech.supernaturalbloodlines.core.appearance;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;

/**
 * New defaults are explicit choices. Empty choices, including pre-gallery saves, still mean the old looks.json look. Which races are show races, what their trees are
 * offered and what they start from is data ({@link ShowData}); this class is the rules on top of it.
 */
public final class ShowLooks {
    private static final ShowData DATA = ShowData.get();

    /** The dragon's slot lists: the body, then each slot's variants, the first of each being the canon look. */
    public static final Map<Slot, List<String>> DRAKE = DATA.drake();

    /** The bodies of ours worn on the one form of a race with no forms (the Dragonewt's draconic body), with their parts. */
    public static final Map<String, ShowData.OneFormBody> ONE_FORM = DATA.oneFormBodies();

    /** The one-form body this race is drawn as: the first chosen one its own show lists. Read from the race and the synced look only, so every client draws the same. */
    public static Optional<String> oneFormBody(String race, java.util.Collection<String> chosenBodies) {
        List<String> own = pieces(race);
        return chosenBodies.stream().filter(ONE_FORM::containsKey).filter(own::contains).findFirst();
    }

    /** Whether this race's one form has a Body slot: its show lists a one-form body. */
    public static boolean hasOneFormBody(String race) {
        return pieces(race).stream().anyMatch(ONE_FORM::containsKey);
    }

    /** A one-form body's choices in a slot, the canon first; empty for a slot it has none in. */
    public static List<String> oneFormParts(String body, Slot slot) {
        ShowData.OneFormBody b = ONE_FORM.get(body);
        return b == null ? List.of() : b.parts().getOrDefault(slot, List.of());
    }

    /** The part of a one-form body drawn for a slot: the chosen one if it is one of the body's, else the canon first. */
    public static String oneFormPart(String body, FormChoices choices, Slot slot) {
        List<String> options = oneFormParts(body, slot);
        return choices.of(slot).pieces().orElse(List.of()).stream().filter(options::contains).findFirst().orElse(options.isEmpty() ? "" : options.getFirst());
    }

    /** Whether a bone of a one-form body is drawn: a bone of a part variant (its name, or its name then "_") only when that variant is the chosen part. */
    public static boolean oneFormVisible(String body, String bone, FormChoices choices) {
        ShowData.OneFormBody b = ONE_FORM.get(body);
        if (b == null) {
            return true;
        }
        for (Map.Entry<Slot, List<String>> e : b.parts().entrySet()) {
            if (e.getKey() == Slot.BODY || e.getKey() == Slot.EYES || e.getKey().colourOnly()) {
                continue;
            }
            for (String variant : e.getValue()) {
                if (bone.equals(variant) || bone.startsWith(variant + "_")) {
                    return oneFormPart(body, choices, e.getKey()).equals(variant);
                }
            }
        }
        return true;
    }

    /** The pieces of one show (a character's set), in file order. */
    public static List<String> show(String id) {
        return DATA.show(id);
    }

    /** The pieces of one show that sit in this slot, in file order. */
    public static List<String> show(String id, Slot slot) {
        return DATA.show(id).stream().filter(p -> SlotCatalog.slotOf(p).filter(slot::equals).isPresent()).toList();
    }

    private ShowLooks() {
    }

    public static boolean dragon(String race) {
        return DATA.dragon(race);
    }

    /** Whether the race is one of the four true dragons, or a tree that reaches one (the drake body is in its pieces): the whole-tree rule for the drake. */
    public static boolean dragonTree(String race, java.util.Collection<String> treePieces) {
        return dragon(race) || treePieces.contains("storm_drake");
    }

    /** The drake is drawn only for the dragon family: a saved Body choice of it on any other race (a modified client, a choice that outlived a race change) draws that race's own look. */
    public static boolean drakeFamily(String family) {
        return "dragon".equals(family);
    }

    /**
     * Whether a body of ours is offered to a race's tree: the whole family when it wears all its bodies (the slimes), else only a tree that reaches a show race that lists it
     * (Ranga's wolves). {@code entries} are the tree's {@code race|family}; none means just the race.
     */
    public static boolean bodyReached(String family, String race, java.util.Collection<String> entries, String body) {
        if (ONE_FORM.values().stream().anyMatch(b -> b.parts().get(Slot.BODY).contains(body))) {
            // a body of a race with no forms is worn on its one form, and only by a race whose own show lists it (the draw has the same rule)
            return pieces(race).contains(body);
        }
        if (DRAKE.get(Slot.BODY).contains(body) && !drakeFamily(family)) {
            // the drake is drawn only for the dragon family: a Lizardman whose tree reaches Divine Dragon is not let save one
            return false;
        }
        if (net.ofatech.supernaturalbloodlines.core.raceform.PieceNames.BODY_FAMILIES_OFFERED.contains(family)) {
            return net.ofatech.supernaturalbloodlines.core.raceform.PieceNames.BODY_VARIANTS.getOrDefault(family, List.of()).contains(body);
        }
        return SlotOffer.treePieces(entries.isEmpty() ? List.of(race + "|" + family) : entries, (r, f) -> List.of(), List.of()).contains(body);
    }

    /**
     * The body of ours a player is drawn as, from what every client has of them (their family and the synced body choices): the first chosen body their family has. The offer
     * and the server gate use {@link #bodyReached}; the draw needs no tree, because the server only saves a body the tree reaches.
     */
    public static java.util.Optional<String> drawnBody(String family, java.util.Collection<String> chosenBodies) {
        List<String> own = net.ofatech.supernaturalbloodlines.core.raceform.PieceNames.BODY_VARIANTS.getOrDefault(family, List.of());
        return chosenBodies.stream().filter(own::contains).findFirst();
    }

    /** What this race's tree is offered from the shows: the pieces of its show, none for a race that is no show race. */
    public static List<String> pieces(String race) {
        return DATA.race(race).map(r -> DATA.show(r.show())).orElse(List.of());
    }

    /** The race's own colours of shared grey pieces ({@code tints} in the data), none for a race that gives none. */
    public static Map<String, Integer> tints(String race) {
        return DATA.race(race).map(ShowData.Race::tints).orElse(Map.of());
    }

    /** The race's piece of a slot: its default there (empty: none). A show character's own features are {@link #starred} options, never this. */
    public static String star(String race, Form form, Slot slot) {
        return defaults(race, form).stream().filter(n -> SlotCatalog.slotOf(n).filter(slot::equals).isPresent()).findFirst().map(NaturalEyes::tile).orElse("");
    }

    /** Whether the piece is a show character's own feature: starred in the gallery and sorted first, never a race's default (owner 2026-12-12). */
    public static boolean starred(String piece) {
        var p = DATA.pieces().get(piece);
        return p != null && p.starred() || DATA.bodies().values().stream().anyMatch(b -> b.starred().contains(piece));
    }

    /**
     * With no default in the slot ({@code star} empty): the first piece the race's show offers there (the character's own look), starred in the gallery; empty otherwise,
     * and never a generic option (a piece flagged {@code option}), so a slot of only options has no star and no "Race look" claim.
     */
    public static String showStar(String race, Slot slot, String star, java.util.Collection<String> offered) {
        if (slot == null || !star.isEmpty()) {
            return "";
        }
        return pieces(race).stream().filter(n -> SlotCatalog.slotOf(n).orElse(null) == slot && offered.contains(n))
                .filter(n -> DATA.pieces().get(n) == null || !DATA.pieces().get(n).option()).findFirst().orElse("");
    }

    /** The tiles with the starred pieces moved to the front, each group in its own order. */
    public static List<SlotLooks.Tile> starredFirst(List<SlotLooks.Tile> tiles) {
        return starredFirst(tiles, ShowLooks::starred);
    }

    /** The same with the gallery's own test of a starred piece (it also stars a show's first piece in a slot with no default). */
    public static List<SlotLooks.Tile> starredFirst(List<SlotLooks.Tile> tiles, java.util.function.Predicate<String> starred) {
        java.util.function.Predicate<SlotLooks.Tile> star = t -> t.kind() == SlotLooks.Kind.PIECE && starred.test(t.piece());
        return java.util.stream.Stream.concat(tiles.stream().filter(star), tiles.stream().filter(star.negate())).toList();
    }

    /** The lang key suffix a slot is named by for this race: its show's own label ({@code labels} in the data) when it gives one, else the slot's key. */
    public static String slotLabel(String race, Slot slot) {
        return DATA.race(race).map(r -> DATA.labels(r.show()).get(slot)).orElse(slot.key());
    }

    public static List<String> defaults(String race, Form form) {
        return DATA.race(race).map(r -> r.of(form).set()).orElse(List.of());
    }

    /** Old Dragonewts have no body selector. Only an explicit first pick opts them into the two sets of parts. */
    public static LookChoices pickBody(LookChoices saved, String race, SlotChoice choice) {
        if (hasOneFormBody(race) && saved.of(Form.HUMAN).of(Slot.BODY).isDefault()
                && choice.pieces().orElse(List.of()).stream().anyMatch(pieces(race)::contains)) {
            var start = reset(LookChoices.EMPTY, race, Form.HUMAN);
            for (Form form : Form.values()) {
                for (var entry : start.of(form).slots().entrySet()) {
                    saved = saved.with(form, entry.getKey(), entry.getValue());
                }
            }
        }
        return saved.with(Form.HUMAN, Slot.BODY, choice);
    }

    /** Whether "Reset to race default" leaves the slot empty: the race's defaults clear it and set no piece of their own there. */
    public static boolean resetsToNone(String race, Form form, Slot slot) {
        var d = DATA.race(race).map(r -> r.of(form)).orElse(ShowData.Defaults.NONE);
        return d.clear().contains(slot) && d.set().stream().noneMatch(n -> SlotCatalog.slotOf(n).orElse(null) == slot);
    }

    public static LookChoices reset(LookChoices saved, String race, Form form) {
        LookChoices out = saved.reset(form);
        // the Werewolves tab's picks are not the race's look: a reset to the race's own keeps them
        for (var kept : saved.of(form).slots().entrySet()) {
            if (kept.getKey().wolf()) {
                out = out.with(form, kept.getKey(), kept.getValue());
            }
        }
        // The Body selector lives on the only available tab. Keep the draconic rig's parts in the otherwise unused true-form bank.
        if (form == Form.HUMAN && hasOneFormBody(race)) {
            out = reset(out, race, Form.TRUE);
        }
        ShowData.Defaults d = DATA.race(race).map(r -> r.of(form)).orElse(ShowData.Defaults.NONE);
        // a race may only clear (a Human Saint starts without the old look's halo: canon has no ring over a saint)
        if (!d.clear().isEmpty()) {
            out = without(out, form, d.clear().toArray(Slot[]::new));
        }
        for (String piece : d.set()) {
            out = out.with(form, SlotCatalog.slotOf(piece).orElseThrow(), choice(piece));
        }
        return out;
    }
    private static LookChoices without(LookChoices choices, Form form, Slot... slots) {
        for (Slot slot : slots) {
            choices = choices.with(form, slot, new SlotChoice(Optional.of(List.of()), -1, 0, 0, 100, false));
        }
        return choices;
    }

    /** The choice of one piece; an old eye type is Natural in its colours (#1925). */
    public static SlotChoice choice(String piece) {
        return NaturalEyes.migrate(new SlotChoice(Optional.of(List.of(piece)), -1, 0, 0, 100, false));
    }

    public static String part(FormChoices choices, Slot slot) {
        List<String> options = DRAKE.get(slot);
        var chosen = choices.of(slot).pieces();
        if (slot == Slot.SPINES && chosen.filter(List::isEmpty).isPresent()) {
            return "";
        }
        return chosen.orElse(List.of()).stream().filter(options::contains).findFirst().orElse(options.getFirst());
    }

    public static boolean visible(String bone, FormChoices choices) {
        if (bone.startsWith("wing_")) {
            return bone.startsWith(part(choices, Slot.WINGS) + "_");
        }
        for (Slot slot : List.of(Slot.HORNS, Slot.TAIL, Slot.SPINES, Slot.EYES)) {
            // a variant may be several bones that follow different parents (the tall spines on the head, the neck and the back): its name, then "_"
            for (String variant : DRAKE.get(slot)) {
                if (bone.equals(variant) || bone.startsWith(variant + "_")) {
                    return part(choices, slot).equals(variant);
                }
            }
        }
        return true;
    }

    /** The bone of the drake's eyes: one bone, painted in the colours of the chosen style ({@link #paint}). */
    public static final String EYES_BONE = "eyes";

    /** Whether the drake wears the rows of pale spots (the reference art's pattern) rather than plain scales. */
    public static boolean spots(FormChoices choices) {
        return !part(choices, Slot.SCALES).equals("midnight");
    }

    /** The Scales choices that are colour presets, in the order of the first swatches of each drake colour row: the owner's reference look, then the teal true dragon. */
    public static final List<String> DRAKE_PRESETS = List.of("veldora_blue", "teal_true");

    public static int drakeTint(FormChoices choices, Slot slot) {
        int tint = choices.of(slot).tint();
        int preset = DRAKE_PRESETS.indexOf(part(choices, Slot.SCALES));
        return tint < 0 && preset >= 0 ? DATA.drakeSwatches(slot).get(preset) : tint;
    }

    /**
     * The true-form box of a body drawn as the drake (owner ruling 2026-12-12: what you see is what you hit): its wingspan, the top of its great wings and the height
     * of its eyes, in blocks at a scale of 1. ShowLooksTest checks it against the drawn geometry.
     */
    public static final net.ofatech.supernaturalbloodlines.core.raceform.Dims DRAKE_DIMS = new net.ofatech.supernaturalbloodlines.core.raceform.Dims(2.8f, 2.6f, 2.03f);

    /** Whether a true form with these choices is drawn as the drake: the dragon family with a drake body picked. Old looks with no Body choice keep the family's own look and box. */
    public static boolean drawsDrake(String family, FormChoices trueForm) {
        return drakeFamily(family) && SlotOffer.chosenIn(trueForm, Slot.BODY).stream().anyMatch(DRAKE.get(Slot.BODY)::contains);
    }

    /** The two marker shades the spots are painted in (light, then the darker lower edge of each spot). */
    private static final int SPOT_LIGHT = 0xdfe7f1;
    private static final int SPOT_DARK = 0xb4c3d6;
    /** The marker ramps of the inner and the outer cube of each eye, light to dark. */
    private static final int[] EYE_IN = {0xfe01a1, 0xfe02a2, 0xfe03a3, 0xfe04a4};
    private static final int[] EYE_OUT = {0xfe11b1, 0xfe12b2, 0xfe13b3, 0xfe14b4};
    private static final int[] EMBER = {0xff641e, 0xff932c, 0xff5218, 0xf33312};
    private static final int[] COAL = {0x364665, 0x222c44, 0x12192c, 0x0a1020};
    private static final int[] IVORY = {0xfffaeb, 0xeaddbd, 0xbfae94, 0x877971};
    /** White-hot: a white core with a pale gold edge, as in the manga panel's glowing eye. */
    private static final int[] WHITE_HOT = {0xffffff, 0xfffbea, 0xfff1c4, 0xffdc8e};
    private static final int[] PUPIL = {0x2a2418, 0x1c1810, 0x14110b, 0x0c0a06};
    private static final int[] YELLOW_GREEN = {0xe8f27a, 0xc6dc4a, 0xa6c032, 0x7e9420};
    private static final int[] GREEN = {0x9ee07a, 0x6cc44c, 0x4ea236, 0x347a24};
    private static final int[] AMBER = {0xffd27a, 0xf0a83c, 0xcc8424, 0x9a5e14};

    /** The ramp of an eye cube in a style: {inner, outer}. */
    private static int[][] eyeRamps(String style) {
        int at = style.indexOf('#');
        if (at >= 0) {
            // a Custom iris and sclera (owner 2026-12-13), written by customEyes: the inner cube is the iris, the outer the sclera, each a ramp made from the colour
            int[][] own = eyeRamps(style.substring(0, at));
            String[] parts = style.substring(at + 1).split("#", -1);
            int iris = parts.length > 0 && !parts[0].isEmpty() ? Integer.parseInt(parts[0], 16) : -1;
            int sclera = parts.length > 1 && !parts[1].isEmpty() ? Integer.parseInt(parts[1], 16) : -1;
            return new int[][] {iris < 0 ? own[0] : ramp(iris), sclera < 0 ? own[1] : ramp(sclera)};
        }
        return switch (style) {
            case "ember_slit" -> new int[][] {COAL, EMBER};
            case "ember_iris_dark" -> new int[][] {EMBER, COAL};
            case "ember_white_iris" -> new int[][] {IVORY, EMBER};
            case "ember_white" -> new int[][] {WHITE_HOT, WHITE_HOT};
            // the Dragonewt's draconic eyes: yellow-green (Gabiru) with a slit or whole, green or amber (his followers)
            case "dnewt_slit" -> new int[][] {PUPIL, YELLOW_GREEN};
            case "dnewt_full" -> new int[][] {YELLOW_GREEN, YELLOW_GREEN};
            case "dnewt_green" -> new int[][] {PUPIL, GREEN};
            case "dnewt_amber" -> new int[][] {PUPIL, AMBER};
            default -> new int[][] {EMBER, EMBER};
        };
    }

    /** Four shades of a colour, lightest first, as the eye ramps are. */
    static int[] ramp(int rgb) {
        int[] out = new int[4];
        float[] f = {1.12f, 1f, 0.82f, 0.62f};
        for (int i = 0; i < 4; i++) {
            int r = Math.min(255, Math.round((rgb >> 16 & 0xFF) * f[i]));
            int g = Math.min(255, Math.round((rgb >> 8 & 0xFF) * f[i]));
            int b = Math.min(255, Math.round((rgb & 0xFF) * f[i]));
            out[i] = r << 16 | g << 8 | b;
        }
        return out;
    }

    /** The eye style a body of ours draws with the Eyes slot's Custom iris and sclera ({@code style#iris#sclera}, hex, empty for the style's own); the style alone without. */
    public static String customEyes(String style, SlotChoice eyes) {
        boolean iris = SlotChoice.isCustom(eyes.tint());
        boolean sclera = SlotChoice.isCustom(eyes.sclera());
        if (style.isEmpty() || !iris && !sclera) {
            return style;
        }
        return style + "#" + (iris ? Integer.toHexString(eyes.tint() & 0xFFFFFF) : "") + "#" + (sclera ? Integer.toHexString(eyes.sclera() & 0xFFFFFF) : "");
    }

    private static int indexOf(int[] ramp, int rgb) {
        for (int i = 0; i < ramp.length; i++) {
            if (ramp[i] == rgb) {
                return i;
            }
        }
        return -1;
    }

    /**
     * A pixel of the drake's texture as drawn: the eye cubes in the colours of the eye style, the spots pale or painted as the scales under them, then the three painted
     * ramps recoloured ({@link #paint(int, int, int, int)}).
     */
    public static int paint(int pixel, int scales, int plate, int sail, String eyes, boolean spots) {
        return paint(pixel, scales, plate, sail, eyes, spots ? "spot_rows" : "midnight");
    }

    /** The drake's own marker ramps, light to dark: white spikes, black leg and forearm armour, the black head, its blue speckle, and the wing veins. */
    private static final int[] SPIKE = {0xffffff, 0xdfe9f6, 0xb3c3da, 0x7787a3};
    private static final int[] ARMOUR = {0x33435f, 0x202a41, 0x111829, 0x091020};
    private static final int[] HEAD = {0x34445f, 0x212b43, 0x11182b, 0x0a0f1f};
    private static final int[] SPECK = {0x6aaad5, 0x4a7db1};
    private static final int[] VEIN = {0xc8e9fb, 0xa9d6f0};
    private static final int[] MIDNIGHT = {0x485c80, 0x293955, 0x19243b, 0x10162a};
    private static final int[] SAIL = {0x97cfea, 0x67a9d6, 0x467bb2, 0x2c5088};

    /**
     * As {@link #paint(int, int, int, int, String, boolean)}, for the Scales choice {@code scalesPart}: the reference look (Storm blue) wears black armour and a black
     * blue-speckled head; Black steel and Teal wear them in the scale colour; Black steel's spikes are dark as in canon, the others' white. The veins are the membrane's.
     */
    public static int paint(int pixel, int scales, int plate, int sail, String eyes, String scalesPart) {
        boolean storm = scalesPart.equals("veldora_blue");
        boolean steel = scalesPart.equals("midnight") || scalesPart.equals("spot_rows");
        int rgb = pixel & 0xffffff;
        int at;
        if ((at = indexOf(SPIKE, rgb)) >= 0) {
            return steel ? pixel & 0xff000000 | COAL[at] : pixel;
        }
        if ((at = indexOf(ARMOUR, rgb)) >= 0 || (at = indexOf(HEAD, rgb)) >= 0) {
            return storm ? pixel & 0xff000000 | COAL[at] : paint(pixel & 0xff000000 | MIDNIGHT[at], scales, plate, sail);
        }
        if ((at = indexOf(SPECK, rgb)) >= 0) {
            return storm ? paint(pixel & 0xff000000 | SAIL[at + 1], scales, plate, sail) : paint(pixel & 0xff000000 | MIDNIGHT[at + 1], scales, plate, sail);
        }
        if ((at = indexOf(VEIN, rgb)) >= 0) {
            return paint(pixel & 0xff000000 | SAIL[at + 1], scales, plate, sail);
        }
        return paintEyesAndSpots(pixel, scales, plate, sail, eyes, !scalesPart.equals("midnight"));
    }

    /** The glow layer of the drake's wing veins, drawn full-bright and added on top: a vein pixel in the membrane's light shade, everything else nothing. */
    public static int veinGlow(int pixel, int sail) {
        int at = indexOf(VEIN, pixel & 0xffffff);
        if (at < 0 || pixel >>> 24 == 0) {
            return 0;
        }
        int lit = paint(0xff000000 | SAIL[0], -1, -1, sail);
        int keep = at == 0 ? 70 : 45;
        int out = 0xff000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            out |= ((lit >> shift & 255) * keep / 100) << shift;
        }
        return out;
    }

    private static int paintEyesAndSpots(int pixel, int scales, int plate, int sail, String eyes, boolean spots) {
        int rgb = pixel & 0xffffff;
        int at = indexOf(EYE_IN, rgb);
        if (at >= 0) {
            return pixel & 0xff000000 | eyeRamps(eyes)[0][at];
        }
        at = indexOf(EYE_OUT, rgb);
        if (at >= 0) {
            return pixel & 0xff000000 | eyeRamps(eyes)[1][at];
        }
        if (rgb == SPOT_LIGHT || rgb == SPOT_DARK) {
            if (spots) {
                return pixel;
            }
            pixel = pixel & 0xff000000 | (rgb == SPOT_LIGHT ? 0x293955 : 0x19243b);
        }
        return paint(pixel, scales, plate, sail);
    }

    public static int base(Slot slot) {
        return switch (slot) {
            case SCALES -> 0x19243b;
            case UNDERSIDE -> 0x86a8c7;
            case MEMBRANE -> 0x467bb2;
            default -> throw new IllegalArgumentException(slot.key());
        };
    }

    /** Only the three painted ramps change. Ivory, ribs, teeth, eyes and alpha stay intact. */
    public static int paint(int pixel, int scales, int plate, int sail) {
        int rgb = pixel & 0xffffff;
        int target = switch (rgb) {
            case 0x485c80, 0x293955, 0x19243b, 0x10162a -> scales;
            // the Dragonewt's draconic body: its purple scales and its wing membrane both follow the Scales colour (the followers' wings match their scales)
            case 0x9a7cc4, 0x7556a3, 0x553a80, 0x36235a, 0xb593e0, 0x8f6cc0, 0x6b4c9c, 0x4a3172 -> scales;
            case 0xe6f7ff, 0xb1cee1, 0x86a8c7, 0x5978a1 -> plate;
            case 0x97cfea, 0x67a9d6, 0x467bb2, 0x2c5088 -> sail;
            default -> -1;
        };
        if (target < 0) {
            return pixel;
        }
        int lift = switch (rgb) {
            case 0x485c80, 0xe6f7ff, 0x97cfea, 0x9a7cc4 -> 36;
            case 0x293955, 0xb1cee1, 0x67a9d6, 0x7556a3 -> 16;
            case 0x10162a, 0x5978a1, 0x2c5088, 0x36235a -> -30;
            case 0xb593e0 -> 52;
            case 0x8f6cc0 -> 30;
            case 0x6b4c9c -> 12;
            case 0x4a3172 -> -18;
            default -> 0;
        };
        int out = pixel & 0xff000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            int channel = target >> shift & 255;
            out |= (channel + (lift > 0 ? 255 - channel : channel) * lift / 100) << shift;
        }
        return out;
    }
}
