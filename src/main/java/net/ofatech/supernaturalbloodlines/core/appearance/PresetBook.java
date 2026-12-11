package net.ofatech.supernaturalbloodlines.core.appearance;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The ten look slots of a player; an empty slot is {@link LookPreset#EMPTY}. A list of any other length is mended to ten (an old book of three gets seven empty slots). */
public record PresetBook(List<LookPreset> slots) {
    public static final int SLOTS = 10;
    public static final PresetBook EMPTY = new PresetBook(List.of());
    public static final Codec<PresetBook> CODEC = LookPreset.CODEC.listOf().xmap(PresetBook::new, PresetBook::slots);

    public PresetBook {
        List<LookPreset> fixed = new ArrayList<>(slots.subList(0, Math.min(SLOTS, slots.size())));
        fixed.addAll(Collections.nCopies(SLOTS - fixed.size(), LookPreset.EMPTY));
        slots = List.copyOf(fixed);
    }

    public boolean valid(int slot) {
        return slot >= 0 && slot < SLOTS;
    }

    public LookPreset slot(int slot) {
        return valid(slot) ? slots.get(slot) : LookPreset.EMPTY;
    }

    /** The book with this slot set; a slot out of range changes nothing. */
    public PresetBook with(int slot, LookPreset preset) {
        if (!valid(slot)) {
            return this;
        }
        List<LookPreset> copy = new ArrayList<>(slots);
        copy.set(slot, preset);
        return new PresetBook(copy);
    }
}
