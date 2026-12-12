package net.ofatech.supernaturalbloodlines.core.appearance;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.ofatech.supernaturalbloodlines.core.raceform.PieceNames;

/** Which slot each piece belongs to: every piece in {@link PieceNames#ALL} has exactly one. Pure. */
public final class SlotCatalog {
    /** The most pieces one slot choice can hold. */
    public static final int MAX_PIECES = 4;

    /** The colours a player can pick for a slot (0xrrggbb). */
    public static final List<Integer> PALETTE = List.of(0xD8B25A, 0xEDE3C8, 0x2B2B33, 0x8E1B22, 0x3A6FA8, 0x3F8A5C, 0xB9C2CC, 0x6A3FA0);

    private static final Map<String, Slot> SLOT_OF = build();

    private SlotCatalog() {
    }

    private static Map<String, Slot> build() {
        Map<String, Slot> m = new HashMap<>();
        ShowLooks.DRAKE.forEach((slot, pieces) -> pieces.forEach(p -> m.put(p, slot)));
        put(m, Slot.MARKS, "storm_lines", "storm_short", "storm_wide");
        put(m, Slot.EYES, "gold_rim", "gold_bright");
        put(m, Slot.HORNS, ShowLooks.OGRE_HORNS.toArray(String[]::new));
        put(m, Slot.MARKS, "tear_lines", "tear_short", "tear_long");
        put(m, Slot.EYES, "crimson_eyes", "violet_eyes", "rose_eyes", "azure_eyes", "milim_eyes_blue", "milim_eyes_slit", "milim_eyes_pale");
        put(m, Slot.HORNS, "milim_horn_facet", "milim_horn_spire", "milim_horn_blade");
        put(m, Slot.WINGS, "milim_wing_violet_bat", "milim_wing_violet_arch", "milim_wing_violet_fold");
        put(m, Slot.HORNS, "horns_small", "horns_large", "horns_curved", "horn_single");
        put(m, Slot.HEAD, "crown", "halo", "leaf_crown", "skull_mask", "void_head");
        put(m, Slot.EARS, "beast_ears", "fox_ears", "ears_pointed", "antennae", "gill_fins");
        put(m, Slot.EYES, "wolf_eyes", "kakugan", "gold_eyes", "extra_eyes", "eye_stalk");
        put(m, Slot.MOUTH, "tusks", "mandibles", "tentacles_face");
        put(m, Slot.SKIN, "ghoul_veins", "fur_overlay", "scale_overlay", "bone_overlay", "chitin_overlay", "stone_overlay", "bark", "oni_skin", "metal_overlay", "doll_joints");
        put(m, Slot.WINGS, "wings_feathered", "wings_leather", "wings_insect");
        put(m, Slot.TAIL, "tail_fox", "tails_fox_three", "tails_fox_six", "tails_fox_nine", "tail_lizard", "tail_wolf", "tail_monkey", "tail_scorpion");
        put(m, Slot.AURA, "flame_aura", "crystal_shards");
        put(m, Slot.LOWER, "ghost_lower", "serpent_lower", "spider_lower");
        put(m, Slot.BODY, PieceNames.BODY_NAMES.toArray(new String[0]));
        put(m, Slot.HAIR, PieceNames.HAIR_NAMES.toArray(new String[0]));
        return Map.copyOf(m);
    }

    private static void put(Map<String, Slot> m, Slot slot, String... pieces) {
        for (String p : pieces) {
            m.put(p, slot);
        }
    }

    public static Optional<Slot> slotOf(String piece) {
        return Optional.ofNullable(SLOT_OF.get(piece));
    }

    public static List<Integer> palette(String piece) {
        return ShowLooks.OGRE_HORNS.contains(piece) ? List.of(0x201d30, 0xf7f8ff) : PALETTE;
    }

    /** The pieces of a slot, in {@link PieceNames#ALL} order. */
    public static List<String> pieces(Slot slot) {
        if (slot == Slot.BODY) {
            return java.util.stream.Stream.concat(PieceNames.BODY_NAMES.stream(), ShowLooks.DRAKE.get(slot).stream()).toList();
        }
        if (slot == Slot.HAIR) {
            return PieceNames.HAIR_NAMES;
        }
        return java.util.stream.Stream.concat(PieceNames.ALL.stream().filter(p -> SLOT_OF.get(p) == slot), ShowLooks.DRAKE.getOrDefault(slot, List.of()).stream()).toList();
    }

    /** The slot palette colour a Hair choice stands for, or empty for any other piece name. */
    public static Optional<Integer> hairColour(String piece) {
        int i = PieceNames.HAIR_NAMES.indexOf(piece);
        return i < 0 ? Optional.empty() : Optional.of(PALETTE.get(i));
    }
}
