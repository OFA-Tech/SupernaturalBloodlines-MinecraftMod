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
    CLAWS(null),
    SPINES(null),
    SCALES(null),
    UNDERSIDE(null),
    MEMBRANE(null),
    // Werewolves' human form, picked on the Werewolves tab and drawn only in that form: kept apart from the race's own slots so neither changes the other
    WOLF_EARS(EquipmentSlot.HEAD),
    WOLF_CLAWS(null),
    WOLF_MOUTH(EquipmentSlot.HEAD),
    WOLF_HEAD(EquipmentSlot.HEAD),
    WOLF_MARKS(EquipmentSlot.HEAD);

    /** A slot of Werewolves' human form (the Werewolves tab), not of the race. */
    public boolean wolf() {
        return ordinal() >= WOLF_EARS.ordinal();
    }

    /** The race slot a wolf slot stands in for (where its pieces sit and how its tiles are framed); a race slot is its own. */
    public Slot base() {
        return switch (this) {
            case WOLF_EARS -> EARS;
            case WOLF_CLAWS -> CLAWS;
            case WOLF_MOUTH -> MOUTH;
            case WOLF_HEAD -> HEAD;
            case WOLF_MARKS -> MARKS;
            default -> this;
        };
    }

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
