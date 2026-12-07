package net.ofatech.supernaturalbloodlines.core.blood;

import net.ofatech.supernaturalbloodlines.core.bloodline.NpcOriginal;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import org.jetbrains.annotations.Nullable;

/** What a bottle of vampire blood was taken from. It is sealed on the bottle (R210) and never shown: no tooltip, no label, no message names a kind. */
public enum BloodKind {
    COMMON_VAMPIRE, ORIGINAL, HYBRID, ORIGINAL_HYBRID, TRIBRID, HERETIC;

    /** Every species that is not one of the five kinds below (none, a witch, an Augustine...) gives common vampire blood. */
    public static BloodKind of(Species s) {
        return switch (s) {
            case ORIGINAL -> ORIGINAL;
            case HYBRID -> HYBRID;
            case ORIGINAL_HYBRID -> ORIGINAL_HYBRID;
            case TRIBRID -> TRIBRID;
            case HERETIC -> HERETIC;
            default -> COMMON_VAMPIRE;
        };
    }

    /** Klaus is an Original hybrid; the other NPC Originals are Originals: the kind of every bottle of their blood. */
    public static BloodKind ofNpc(NpcOriginal npc) {
        return npc == NpcOriginal.KLAUS ? ORIGINAL_HYBRID : ORIGINAL;
    }

    /** From the {@code Species} name a bottle stores; a bottle that stored none, or a name nobody knows, counts as common vampire blood. */
    public static BloodKind parse(@Nullable String speciesName) {
        if (speciesName == null || speciesName.isEmpty()) {
            return COMMON_VAMPIRE;
        }
        try {
            return of(Species.valueOf(speciesName));
        } catch (IllegalArgumentException unknown) {
            return COMMON_VAMPIRE;
        }
    }

    /** The {@code Species} name stored on a bottle: {@code NONE} for a common vampire. */
    public String speciesName() {
        return this == COMMON_VAMPIRE ? Species.NONE.name() : name();
    }

    /** Only an Original's blood names the drinker's pending sire. */
    public boolean namesSire() {
        return this == ORIGINAL || this == ORIGINAL_HYBRID;
    }

    /** Whose blood names the sire of the hybrid transition: an Original's, and a tribrid's (their line). Only the transition uses it; a tribrid never names a sire to a human. */
    public boolean namesTransitionSire() {
        return namesSire() || this == TRIBRID;
    }

    /** A hybrid kind's blood cures werewolf venom, whatever else it does (R366): the hybrid types of {@link Species#hybridType()}. */
    public boolean curesVenom() {
        return Species.valueOf(speciesName()).hybridType();
    }
}
