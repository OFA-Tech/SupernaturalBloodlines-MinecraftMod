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
        ShowLooks.ONE_FORM.values().forEach(b -> b.parts().forEach((slot, pieces) -> pieces.forEach(p -> m.put(p, slot))));
        ShowData.get().pieces().forEach((name, piece) -> m.put(name, piece.slot()));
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
        var show = ShowData.get().pieces().get(piece);
        Slot drake = SLOT_OF.get(piece);
        for (ShowData.OneFormBody b : ShowLooks.ONE_FORM.values()) {
            if (drake != null && b.parts().getOrDefault(drake, List.of()).contains(piece) && b.swatches().containsKey(drake)) {
                // a one-form body's colour slot: its own presets first (the Dragonewt's scale colours), then the slot's colours
                return java.util.stream.Stream.concat(b.swatches().get(drake).stream(), PALETTE.stream()).distinct().toList();
            }
        }
        if (show == null && drake != null && drake.colourOnly() && ShowLooks.DRAKE.getOrDefault(drake, List.of()).contains(piece)) {
            // the drake's colour slots: the canon palette of the reference art first, then the slot's colours
            return java.util.stream.Stream.concat(ShowData.get().drakeSwatches(drake).stream(), PALETTE.stream()).distinct().toList();
        }
        return show == null || show.palette().isEmpty() ? PALETTE : show.palette();
    }

    /** The pieces of a slot, in {@link PieceNames#ALL} order. */
    public static List<String> pieces(Slot slot) {
        if (slot == Slot.BODY) {
            return java.util.stream.Stream.of(PieceNames.BODY_NAMES.stream(), ShowLooks.DRAKE.get(slot).stream(),
                    ShowLooks.ONE_FORM.values().stream().flatMap(b -> b.parts().getOrDefault(slot, List.of()).stream())).flatMap(s -> s).distinct().toList();
        }
        if (slot == Slot.HAIR) {
            return PieceNames.HAIR_NAMES;
        }
        return java.util.stream.Stream.of(PieceNames.ALL.stream().filter(p -> SLOT_OF.get(p) == slot), ShowLooks.DRAKE.getOrDefault(slot, List.of()).stream(),
                ShowLooks.ONE_FORM.values().stream().flatMap(b -> b.parts().getOrDefault(slot, List.of()).stream())).flatMap(s -> s).distinct().toList();
    }

    /** The slot palette colour a Hair choice stands for, or empty for any other piece name. */
    public static Optional<Integer> hairColour(String piece) {
        int i = PieceNames.HAIR_NAMES.indexOf(piece);
        return i < 0 ? Optional.empty() : Optional.of(PALETTE.get(i));
    }
}
