package net.ofatech.supernaturalbloodlines.parts.raceforms;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;

/** A look's variant tag on a creature copy. */
public final class LookVariant {
    private LookVariant() {
    }

    /**
     * Merges {@code variant} over the copy's own saved data, then loads it. Loading the variant alone resets every field it does not name: Tensura's slime reads a
     * missing {@code Size} as 0 and draws at size 0, so a God, Demon or Greater Slime was invisible (owner 2026-12-14).
     */
    public static void apply(LivingEntity copy, CompoundTag variant) {
        if (variant.isEmpty()) {
            return;
        }
        CompoundTag full = copy.saveWithoutId(new CompoundTag());
        full.merge(variant);
        copy.load(full);
    }
}
