package net.ofatech.supernaturalbloodlines.core.appearance;

import java.util.Locale;
import java.util.Optional;
import net.minecraft.world.entity.EquipmentSlot;

/** A place on the body where a look can have one choice. The order is the gallery's order. */
public enum Slot {
    BODY(null),
    HAIR(EquipmentSlot.HEAD),
    HORNS(EquipmentSlot.HEAD),
    HEAD(EquipmentSlot.HEAD),
    EARS(EquipmentSlot.HEAD),
    EYES(EquipmentSlot.HEAD),
    MOUTH(EquipmentSlot.HEAD),
    SKIN(EquipmentSlot.CHEST),
    WINGS(EquipmentSlot.CHEST),
    TAIL(EquipmentSlot.LEGS),
    AURA(null),
    LOWER(EquipmentSlot.LEGS),
    MARKS(EquipmentSlot.HEAD),
    CLAWS(EquipmentSlot.CHEST),
    SPINES(null),
    SCALES(null),
    UNDERSIDE(null),
    MEMBRANE(null);

    public boolean colourOnly() {
        return this == SCALES || this == UNDERSIDE || this == MEMBRANE;
    }

    private final EquipmentSlot armour;

    Slot(EquipmentSlot armour) {
        this.armour = armour;
    }

    /** The armour slot that can cover this slot, if any. */
    public Optional<EquipmentSlot> armour() {
        return Optional.ofNullable(armour);
    }

    /** The lowercase name used in saved data and on the wire. */
    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }
}
