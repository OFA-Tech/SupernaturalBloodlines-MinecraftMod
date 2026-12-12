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
            Slot.EYES, List.of("ember_full", "ember_slit", "ember_iris_dark", "ember_iris_white", "ember_white_iris", "ember_iris"),
            Slot.SCALES, List.of("midnight"), Slot.UNDERSIDE, List.of("ice_plate"), Slot.MEMBRANE, List.of("blue_sail"));
    private static final List<String> HUMAN = List.of("gold_eyes", "gold_rim", "gold_bright", "storm_lines", "storm_short", "storm_wide");

    private ShowLooks() {
    }

    public static boolean dragon(String race) {
        return DRAGONS.contains(race);
    }

    public static List<String> pieces(String race) {
        return dragon(race) ? HUMAN : List.of();
    }

    public static List<String> defaults(String race, Form form) {
        if (dragon(race)) {
            return form == Form.TRUE ? DRAKE.values().stream().map(List::getFirst).toList() : List.of("gold_eyes", "storm_lines");
        }
        return List.of();
    }

    public static LookChoices reset(LookChoices saved, String race, Form form) {
        LookChoices out = saved.reset(form);
        for (String piece : defaults(race, form)) {
            out = out.with(form, SlotCatalog.slotOf(piece).orElseThrow(), choice(piece));
        }
        return out;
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
