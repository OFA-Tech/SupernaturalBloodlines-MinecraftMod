package net.ofatech.supernaturalbloodlines.core.bloodline;

public enum BloodlineEvent {
    RITE_OF_IMMORTALITY, DIED_WITH_ORIGINAL_BLOOD, DRANK_DOPPELGANGER_BLOOD, DRANK_OTHER_BLOOD, TRANSITION_TIMEOUT,
    UNSTABLE_DEATH, JOINED_VAMPIRE, RITE_OF_THE_MOON, RITE_OF_CLEANSING_BLOOD, RITE_OF_THE_SILVER_MOON,
    LEFT_BASE_FACTION, ANCESTRAL_CALLING_WITCH, ANCESTRAL_CALLING_SIPHONER, DIED, DRANK_THE_CURE,
    GENE_AWAKENED_AS_VAMPIRE, RITE_OF_THE_FIVE, KILLED_PREY, KILLED_BY_PREY, RITE_OF_LINEAGE_AWAKEN,
    CHOSEN_AS_POTENTIAL, KILLED_MARKED_HUNTER, HUNTER_CURSE_LIFTED, RITE_OF_SEVERANCE,
    SANGUINARE_FINISHED, DRANK_VAMPIRE_BLOOD, DIED_WITH_VAMPIRE_BLOOD, TURNING_FED, TURNING_FAILED,
    DRANK_THE_TRUE_CURE,
    /** The player chose Give up while standing in the dying state of the turning (plan 18b). */
    TURNING_GAVE_UP,
    /** The Rite of Augustine (R201) and Wes's syringe (R202) make a plain vampire an Augustine (R200). */
    RITE_OF_AUGUSTINE, AUGUSTINE_SYRINGE,
    /** A brother killed an innocent (plan 20d, R294): a Hunter of the Five loses a share of the mark. Never saved. */
    CODE_BROKEN,
    /** A Ghoul of the vampires took Tensura's evolution into the vampire line: the flag ends as a finished turning ends it, with no second join (R349). Never saved. */
    GHOUL_EVOLVED,
    /** A witch-werewolf who carries the Vampire lineage gene died: the vampire side wakes and they come back a tribrid, through the end of the R64 transition (R512). Never saved. */
    DIED_WITH_VAMPIRE_LINEAGE
}

