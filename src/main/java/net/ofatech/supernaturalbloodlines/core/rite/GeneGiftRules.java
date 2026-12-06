package net.ofatech.supernaturalbloodlines.core.rite;

import net.ofatech.supernaturalbloodlines.core.blood.BloodKind;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Genes;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import org.jetbrains.annotations.Nullable;

/**
 * The rites that give a gene (R513): Kindred Magic (Witch), the Drained Vessel (Siphoner), the Moonblood (werewolf) and the Old Blood
 * (Vampire lineage). Who may cast, what the subject may not already hold, and what a gift changes. The doppelgänger and the Ripper are
 * lore-locked: no rite gives them. Pure.
 */
public final class GeneGiftRules {
    /** The subject already carries the gene: nothing is given, and the rite has no effect. */
    public static final String ALREADY = "supernaturalbloodlines.refusal.gene_already";
    /** The Witch and Siphoner genes never sit together. */
    public static final String EXCLUDED = "supernaturalbloodlines.refusal.gene_excluded";
    public static final String WRONG_CASTER = "supernaturalbloodlines.refusal.gene_wrong_caster";
    public static final String NO_BLOOD = "supernaturalbloodlines.refusal.gene_no_blood";
    /** The Old Blood's subject is an Original or an Original hybrid: the root of a line cannot descend from one (R515). */
    public static final String ORIGINAL_ROOT = "supernaturalbloodlines.refusal.gene_original_line";
    /** The bottle is not an Original's. It names nothing of what the bottle is (R210, R368). */
    public static final String NOT_OLD_ENOUGH = "supernaturalbloodlines.refusal.blood_not_old_enough";

    private GeneGiftRules() {
    }

    public static boolean giftable(String gene) {
        return Genes.GIFTABLE.contains(gene);
    }

    /** The refusal key of a gift of {@code gene} to {@code subject}, or null when it goes ahead. */
    @Nullable
    public static String refusal(String gene, BloodlineState subject) {
        if (!giftable(gene)) {
            return WRONG_CASTER;
        }
        if (Genes.VAMPIRE_LINEAGE.equals(gene) && (subject.species() == Species.ORIGINAL || subject.species() == Species.ORIGINAL_HYBRID)) {
            return ORIGINAL_ROOT;
        }
        if (Genes.has(subject, gene)) {
            return ALREADY;
        }
        if (Genes.WITCH.equals(gene) && subject.magic().siphoner() || Genes.SIPHONER.equals(gene) && subject.magic().witch()) {
            return EXCLUDED;
        }
        return null;
    }

    /**
     * Whether a caster of this species may work the rite of {@code gene}: Kindred Magic a witch or a tribrid, the Drained Vessel any witch type
     * (witch, siphoner, heretic, tribrid), the Moonblood a werewolf, the Old Blood any witch type like the Drained Vessel (lead's pick: these are spells).
     */
    public static boolean casterMay(String gene, Species species, boolean werewolf) {
        boolean witch = species == Species.WITCH || species == Species.TRIBRID;
        return switch (gene) {
            case Genes.WITCH -> witch;
            case Genes.SIPHONER, Genes.VAMPIRE_LINEAGE -> witch || species == Species.SIPHONER || species == Species.HERETIC;
            case Genes.WEREWOLF -> werewolf;
            default -> false;
        };
    }

    /** Whether a bottle of this kind is old enough for the Old Blood: an Original's, or an Original hybrid's (Klaus's). */
    public static boolean oldEnough(BloodKind kind) {
        return kind == BloodKind.ORIGINAL || kind == BloodKind.ORIGINAL_HYBRID;
    }

    /** {@code subject} with the gene given and discovered: the one place a gift changes anything. Another gene id changes nothing. */
    public static BloodlineState give(String gene, BloodlineState subject) {
        if (!giftable(gene)) {
            return subject;
        }
        BloodlineState set = Genes.WEREWOLF.equals(gene)
                ? subject.toBuilder().wolf(subject.wolf().toBuilder().geneRolled(true).latentGene(true).build()).build()
                : subject.toBuilder().magic(subject.magic().with(gene, true).withRolled(true)).build();
        return Genes.reveal(set, gene);
    }
}
