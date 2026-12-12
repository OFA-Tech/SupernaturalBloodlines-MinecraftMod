package net.ofatech.supernaturalbloodlines.core.appearance;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;

/** New defaults are explicit choices. Empty choices, including pre-gallery saves, still mean the old looks.json look. */
public final class ShowLooks {
    private static final Set<String> DRAGONS = Set.of("tensurahorizons:storm_dragon", "tensurahorizons:star_king_dragon",
            "tensurahorizons:scorch_dragon", "tensurahorizons:frost_dragon");

    public static final Map<Slot, List<String>> DRAKE = Map.of(
            Slot.BODY, List.of("storm_drake", "drake_broad", "drake_lean"),
            Slot.HORNS, List.of("drake_swept", "drake_lyre", "drake_lance"),
            Slot.WINGS, List.of("wing_bat", "wing_falcon", "wing_mantle"),
            Slot.TAIL, List.of("tail_spined", "tail_rising", "tail_low"),
            Slot.SPINES, List.of("drake_jagged", "drake_ridge", "drake_saw"),
            Slot.EYES, List.of("ember_full", "ember_slit", "ember_iris_dark", "ember_white_iris"),
            Slot.SCALES, List.of("midnight"), Slot.UNDERSIDE, List.of("ice_plate"), Slot.MEMBRANE, List.of("blue_sail"));
    private static final List<String> HUMAN = List.of("gold_eyes", "gold_rim", "gold_bright", "storm_lines", "storm_short", "storm_wide");
    /** What a true dragon of the show wears in the tree: the human form marks, and the drake body (its own slots follow from the body being offered). */
    private static final List<String> DRAGON_PIECES = java.util.stream.Stream.concat(HUMAN.stream(), java.util.stream.Stream.of("storm_drake")).toList();
    private static final Set<String> OGRES = Set.of("tensura:ogre", "tensura_kumodesu:ogre_shaman");
    private static final Set<String> ONI = Set.of("tensura:kijin", "tensura:death_oni", "tensura:divine_oni", "tensura:mystic_oni", "tensura:spirit_oni",
            "tensura:wicked_oni", "tensura:enlightened_ogre", "tensura_kumodesu:high_ogre", "tensura_kumodesu:ogre_general",
            "tensura_kumodesu:ogre_king", "tensura_kumodesu:wrath_oni");
    public static final List<String> OGRE_HORNS = List.of("ogre_pair", "ogre_single", "ogre_short", "oni_pair", "oni_single", "oni_short");
    private static final List<String> OGRE_PIECES = java.util.stream.Stream.concat(OGRE_HORNS.stream(),
            java.util.stream.Stream.of("crimson_eyes", "violet_eyes", "rose_eyes", "azure_eyes", "tear_lines", "tear_short", "tear_long")).toList();

    /**
     * Milim Nava: the two Dragonoid races of Mysticism. The Dragonewt and Lizardman lines reach her pieces only through the race merge (it puts Dragonoid into the
     * Dragonewt line and adds True Dragonoid as an evolution), so they come with the tree and go when the merge is off or Mysticism is absent.
     */
    private static final Set<String> MILIM_STARTERS = Set.of("mysticism:dragonoid", "mysticism:true_dragonoid");
    public static final List<String> MILIM_TRUE = List.of("milim_horn_facet", "milim_horn_spire", "milim_horn_blade", "milim_wing_violet_bat", "milim_wing_violet_arch", "milim_wing_violet_fold",
            "milim_eyes_slit", "milim_eyes_pale", "milim_eyes_blue");

    private ShowLooks() {
    }

    public static boolean dragon(String race) {
        return DRAGONS.contains(race);
    }

    /** Whether the race is one of the four true dragons, or a tree that reaches one (the drake body is in its pieces): the whole-tree rule for the drake. */
    public static boolean dragonTree(String race, java.util.Collection<String> treePieces) {
        return dragon(race) || treePieces.contains("storm_drake");
    }

    /** The drake is drawn only for the dragon family: a saved Body choice of it on any other race (a modified client, a choice that outlived a race change) draws that race's own look. */
    public static boolean drakeFamily(String family) {
        return "dragon".equals(family);
    }

    public static List<String> pieces(String race) {
        if (OGRES.contains(race) || ONI.contains(race)) {
            return OGRE_PIECES;
        }
        if (MILIM_STARTERS.contains(race)) {
            return MILIM_TRUE;
        }
        return dragon(race) ? DRAGON_PIECES : List.of();
    }

    public static List<String> defaults(String race, Form form) {
        if (OGRES.contains(race) && form == Form.TRUE) {
            return List.of("ogre_pair", "crimson_eyes", "tear_lines");
        }
        if (ONI.contains(race) && (race.startsWith("tensura_kumodesu:") ? form == Form.TRUE : form == Form.HUMAN)) {
            boolean wicked = race.endsWith(":wicked_oni") || race.endsWith(":wrath_oni") || race.endsWith(":ogre_king");
            return wicked ? List.of("oni_single", "violet_eyes") : List.of("oni_pair", "crimson_eyes", "tear_lines");
        }
        if (MILIM_STARTERS.contains(race)) {
            return form == Form.TRUE ? List.of("milim_horn_facet", "milim_wing_violet_bat", "milim_eyes_slit") : List.of("milim_eyes_blue");
        }
        if (dragon(race)) {
            return form == Form.TRUE ? DRAKE.values().stream().map(List::getFirst).toList() : List.of("gold_eyes", "storm_lines");
        }
        return List.of();
    }

    public static LookChoices reset(LookChoices saved, String race, Form form) {
        LookChoices out = saved.reset(form);
        List<String> defaults = defaults(race, form);
        if (ONI.contains(race) && !defaults.isEmpty()) {
            out = without(out, form, Slot.SKIN, Slot.AURA, Slot.HEAD);
        }
        if (MILIM_STARTERS.contains(race) && form == Form.TRUE) {
            out = without(out, form, Slot.TAIL, Slot.SKIN, Slot.AURA, Slot.HEAD);
        }
        for (String piece : defaults) {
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
            if (DRAKE.get(slot).contains(bone)) {
                return part(choices, slot).equals(bone);
            }
        }
        return true;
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
