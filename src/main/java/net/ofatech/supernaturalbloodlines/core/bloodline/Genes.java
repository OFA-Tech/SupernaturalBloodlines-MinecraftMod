package net.ofatech.supernaturalbloodlines.core.bloodline;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The hidden genes (R10a, R10b, R474) and what a client may know of them. Pure rules, no game classes.
 * <p>
 * The server keeps the raw values ({@code wolf.latentGene}, {@code doppelgangerGene}, {@code ripper.gene}) and the discovered set
 * ({@code revealedGenes}). A client never gets an undiscovered value: {@link #forClient} fills the value fields and the set only
 * for the genes the client may know (discovered, or all of the subject's own under {@code gene_visibility=always}), and
 * {@link #ofClient} reads that back as {@link Knowledge}. Other players' genes are never sent.
 */
public final class Genes {
    public static final String WEREWOLF = "werewolf";
    public static final String DOPPELGANGER = "doppelganger";
    /** Dormant in a human, a werewolf, a witch or a hunter; wakes in a vampire-like who can carry it (R390). */
    public static final String RIPPER = "ripper";
    /** The show's witches: a carrier is a witch for sure at the Rite of Ancestral Calling (R511). Never with {@link #SIPHONER}. */
    public static final String WITCH = "witch";
    /** A carrier is a siphoner for sure at the Rite of Ancestral Calling (R511). */
    public static final String SIPHONER = "siphoner";
    /** Descended from an Original line, like Hope: with the Witch gene and the werewolf side, a death wakes the vampire side (R512). */
    public static final String VAMPIRE_LINEAGE = "vampire_lineage";
    /** The three that live in {@link MagicGenes}. */
    public static final List<String> MAGIC = List.of(WITCH, SIPHONER, VAMPIRE_LINEAGE);
    public static final List<String> ALL = List.of(WEREWOLF, DOPPELGANGER, RIPPER, WITCH, SIPHONER, VAMPIRE_LINEAGE);

    /** R873: a witch family, one at most. Dormant until the player is a witch kind. */
    public static final String FAMILY_BENNETT = "family_bennett";
    public static final String FAMILY_MIKAELSON = "family_mikaelson";
    public static final String FAMILY_PARKER = "family_parker";
    public static final String FAMILY_LABONAIR = "family_labonair";
    public static final String FAMILY_CLAIRE = "family_claire";
    public static final List<String> FAMILIES = List.of(FAMILY_BENNETT, FAMILY_MIKAELSON, FAMILY_PARKER, FAMILY_LABONAIR, FAMILY_CLAIRE);
    /** R874: the rare traits; any number of them. */
    public static final String TRAIT_FIRST_BORN = "trait_first_born";
    public static final String TRAIT_ANCIENT_MAGIC = "trait_ancient_magic";
    public static final String TRAIT_NECROMANCER = "trait_necromancer";
    public static final String TRAIT_POTENT_MAGIC = "trait_potent_magic";
    public static final List<String> TRAITS = List.of(TRAIT_FIRST_BORN, TRAIT_ANCIENT_MAGIC, TRAIT_NECROMANCER, TRAIT_POTENT_MAGIC);
    /** The family and trait ids: the owner always knows them (the owner's own page, from the first login), nobody else ever does. */
    public static final List<String> WITCH_LINE = java.util.stream.Stream.concat(FAMILIES.stream(), TRAITS.stream()).toList();
    /** Every id the owner's page can ask about: the six genes and the witch line. */
    public static final List<String> EVERY = java.util.stream.Stream.concat(ALL.stream(), WITCH_LINE.stream()).toList();
    /** The genes a gift rite may give (R513): the doppelgänger and the Ripper are lore-locked. */
    public static final List<String> GIFTABLE = List.of(WEREWOLF, WITCH, SIPHONER, VAMPIRE_LINEAGE);

    /** The config key of the chance of a family or trait: {@code witch_family_bennett_chance}, {@code witch_trait_first_born_chance}. */
    public static String chanceKey(String lineGene) {
        return (FAMILIES.contains(lineGene) ? "witch_family_" + lineGene.substring("family_".length()) : "witch_trait_" + lineGene.substring("trait_".length())) + "_chance";
    }

    /** What a client knows of one gene. */
    public enum Knowledge { UNKNOWN, TRUE, FALSE }

    private Genes() {
    }

    /** The raw value on a server state. */
    public static boolean has(BloodlineState s, String gene) {
        return switch (gene) {
            case WEREWOLF -> s.wolf().latentGene();
            case DOPPELGANGER -> s.doppelgangerGene();
            case RIPPER -> s.ripper().gene();
            case WITCH, SIPHONER, VAMPIRE_LINEAGE -> s.magic().has(gene);
            default -> WITCH_LINE.contains(gene) && s.magic().has(gene);
        };
    }

    /** {@code s} with these genes discovered; ids that are not genes are ignored, and the same state comes back when nothing is new. */
    public static BloodlineState reveal(BloodlineState s, String... genes) {
        Set<String> set = new HashSet<>(s.revealedGenes());
        for (String g : genes) {
            if (EVERY.contains(g)) {
                set.add(g);
            }
        }
        return set.equals(s.revealedGenes()) ? s : s.toBuilder().revealedGenes(set).build();
    }

    /**
     * Migration for a player from before the genes were discovered: one who already awakened the werewolf gene (a born werewolf,
     * or a hybrid still bound by it) knows they carry it.
     */
    public static BloodlineState migrateDiscovered(BloodlineState s) {
        boolean awakened = s.wolf().latentGene() && (s.wolf().lineage() == WolfState.Lineage.BORN || s.hybridCurseBound());
        return awakened ? reveal(s, WEREWOLF) : s;
    }

    /**
     * The genes this player has been rolled for. The werewolf gene is never rolled without Werewolves, and a gene that was never
     * rolled is not "no", it is not there: the Rite of Revelation neither reveals nor reports it.
     */
    public static List<String> rolled(BloodlineState s) {
        List<String> out = new java.util.ArrayList<>();
        if (s.wolf().geneRolled()) {
            out.add(WEREWOLF);
        }
        if (s.doppelgangerRolled()) {
            out.add(DOPPELGANGER);
        }
        if (s.ripper().rolled()) {
            out.add(RIPPER);
        }
        if (s.magic().rolled()) {
            out.addAll(MAGIC);
        }
        return out;
    }

    /** The Rite of Revelation: every gene, carried or not, becomes known. */
    public static BloodlineState revealAll(BloodlineState s) {
        return reveal(s, ALL.toArray(String[]::new));
    }

    /**
     * What the subject's client is told about {@code gene} given the stored state. The witch line (family and traits) is the owner's from
     * the first login, whatever {@code gene_visibility} says: once rolled, a carried one is Yes and the rest are No.
     */
    public static Knowledge knowledge(BloodlineState s, String gene, boolean always) {
        if (WITCH_LINE.contains(gene)) {
            return !s.magic().lineRolled() ? Knowledge.UNKNOWN : s.magic().has(gene) ? Knowledge.TRUE : Knowledge.FALSE;
        }
        if (!ALL.contains(gene) || !always && !s.revealedGenes().contains(gene)) {
            return Knowledge.UNKNOWN;
        }
        return has(s, gene) ? Knowledge.TRUE : Knowledge.FALSE;
    }

    /**
     * {@code s} as the client may see it: the gene fields are cleared, then filled again for the genes the subject's own client may
     * know. A viewer who is not the subject gets none. The Ripper's roll, wake and diet clock are never in it.
     */
    public static BloodlineState forClient(BloodlineState s, boolean viewerIsSubject, boolean always) {
        Knowledge wolf = viewerIsSubject ? knowledge(s, WEREWOLF, always) : Knowledge.UNKNOWN;
        Knowledge doppel = viewerIsSubject ? knowledge(s, DOPPELGANGER, always) : Knowledge.UNKNOWN;
        Knowledge ripper = viewerIsSubject ? knowledge(s, RIPPER, always) : Knowledge.UNKNOWN;
        Set<String> known = new HashSet<>();
        if (wolf != Knowledge.UNKNOWN) {
            known.add(WEREWOLF);
        }
        if (doppel != Knowledge.UNKNOWN) {
            known.add(DOPPELGANGER);
        }
        if (ripper != Knowledge.UNKNOWN) {
            known.add(RIPPER);
        }
        MagicGenes magic = MagicGenes.NONE;
        for (String g : MAGIC) {
            if (viewerIsSubject && knowledge(s, g, always) != Knowledge.UNKNOWN) {
                known.add(g);
                magic = magic.with(g, has(s, g));
            }
        }
        for (String g : WITCH_LINE) {
            if (viewerIsSubject && knowledge(s, g, always) != Knowledge.UNKNOWN) {
                known.add(g);
                magic = magic.with(g, has(s, g));
            }
        }
        return s.toBuilder().magic(magic)
                .wolf(s.wolf().toBuilder().latentGene(wolf == Knowledge.TRUE).geneRolled(false).build())
                .doppelgangerGene(doppel == Knowledge.TRUE).doppelgangerRolled(false)
                .ripper(RipperState.NONE.withGene(ripper == Knowledge.TRUE))
                .revealedGenes(known).build();
    }

    /** Client side: reads a state that went through {@link #forClient}. */
    public static Knowledge ofClient(BloodlineState view, String gene) {
        if (!view.revealedGenes().contains(gene)) {
            return Knowledge.UNKNOWN;
        }
        return has(view, gene) ? Knowledge.TRUE : Knowledge.FALSE;
    }
}
