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

    public static List<String> defaults(String race, Form form) {
        return DATA.race(race).map(r -> r.of(form).set()).orElse(List.of());
    }

    public static LookChoices reset(LookChoices saved, String race, Form form) {
        LookChoices out = saved.reset(form);
        ShowData.Defaults d = DATA.race(race).map(r -> r.of(form)).orElse(ShowData.Defaults.NONE);
        if (!d.set().isEmpty() && !d.clear().isEmpty()) {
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

    public static SlotChoice choice(String piece) {
        return new SlotChoice(Optional.of(List.of(piece)), -1, 0, 0, 100, false);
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
        return part(choices, Slot.SCALES).equals("spot_rows");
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

    /** The ramp of an eye cube in a style: {inner, outer}. */
    private static int[][] eyeRamps(String style) {
        return switch (style) {
            case "ember_slit" -> new int[][] {COAL, EMBER};
            case "ember_iris_dark" -> new int[][] {EMBER, COAL};
            case "ember_white_iris" -> new int[][] {IVORY, EMBER};
            case "ember_white" -> new int[][] {WHITE_HOT, WHITE_HOT};
            default -> new int[][] {EMBER, EMBER};
        };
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
            case 0xe6f7ff, 0xb1cee1, 0x86a8c7, 0x5978a1 -> plate;
            case 0x97cfea, 0x67a9d6, 0x467bb2, 0x2c5088 -> sail;
            default -> -1;
        };
        if (target < 0) {
            return pixel;
        }
        int lift = switch (rgb) {
            case 0x485c80, 0xe6f7ff, 0x97cfea -> 36;
            case 0x293955, 0xb1cee1, 0x67a9d6 -> 16;
            case 0x10162a, 0x5978a1, 0x2c5088 -> -30;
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
