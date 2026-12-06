package net.ofatech.supernaturalbloodlines.core.bloodline;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * The three hidden genes of the show's magic and blood (R510): Witch, Siphoner and Vampire lineage. Rolled together, once, so
 * {@code rolled} is one flag. Witch and Siphoner never sit together. They are a bonus path, never a lock: anyone eligible can
 * still become a witch or a siphoner through the Rite of Ancestral Calling without a gene. Pure rules, no game classes.
 *
 * @param witch    the player carries the Witch gene
 * @param siphoner the player carries the Siphoner gene (never with {@code witch})
 * @param lineage  the player descends from an Original line and carries the Vampire lineage gene (R512)
 * @param rolled   the roll was made, once, ever (also set by the admin command and the migration)
 */
public record MagicGenes(boolean witch, boolean siphoner, boolean lineage, boolean rolled) {
    public static final MagicGenes NONE = new MagicGenes(false, false, false, false);

    public static final Codec<MagicGenes> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.BOOL.lenientOptionalFieldOf("witch", false).forGetter(MagicGenes::witch),
            Codec.BOOL.lenientOptionalFieldOf("siphoner", false).forGetter(MagicGenes::siphoner),
            Codec.BOOL.lenientOptionalFieldOf("lineage", false).forGetter(MagicGenes::lineage),
            Codec.BOOL.lenientOptionalFieldOf("rolled", false).forGetter(MagicGenes::rolled)
    ).apply(i, MagicGenes::new));

    public MagicGenes {
        siphoner = siphoner && !witch;
    }

    /** Setting the Witch gene clears the Siphoner gene: the two never sit together. */
    public MagicGenes withWitch(boolean v) {
        return new MagicGenes(v, siphoner && !v, lineage, rolled);
    }

    public MagicGenes withSiphoner(boolean v) {
        return new MagicGenes(witch && !v, v, lineage, rolled);
    }

    public MagicGenes withLineage(boolean v) {
        return new MagicGenes(witch, siphoner, v, rolled);
    }

    public MagicGenes withRolled(boolean v) {
        return new MagicGenes(witch, siphoner, lineage, v);
    }

    /** Carries the gene of {@code gene} ({@link Genes#WITCH}, {@link Genes#SIPHONER}, {@link Genes#VAMPIRE_LINEAGE}); false for any other id. */
    public boolean has(String gene) {
        return switch (gene) {
            case Genes.WITCH -> witch;
            case Genes.SIPHONER -> siphoner;
            case Genes.VAMPIRE_LINEAGE -> lineage;
            default -> false;
        };
    }

    /** {@code gene} set to {@code value}; the exclusion of Witch and Siphoner holds. Any other id changes nothing. */
    public MagicGenes with(String gene, boolean value) {
        return switch (gene) {
            case Genes.WITCH -> withWitch(value);
            case Genes.SIPHONER -> withSiphoner(value);
            case Genes.VAMPIRE_LINEAGE -> withLineage(value);
            default -> this;
        };
    }

    /**
     * The roll, once: one roll decides Witch, then Siphoner (so never both), a second decides the Vampire lineage. A roll must be
     * strictly below the chance to count, like the other genes.
     *
     * @param magicRoll   a value in [0, 1) for Witch and Siphoner
     * @param lineageRoll a value in [0, 1) for the Vampire lineage
     */
    public static MagicGenes roll(double magicRoll, double lineageRoll, double witchChance, double siphonerChance, double lineageChance) {
        boolean witch = magicRoll < witchChance;
        boolean siphoner = !witch && magicRoll < witchChance + siphonerChance;
        return new MagicGenes(witch, siphoner, lineageRoll < lineageChance, true);
    }

    /**
     * The migration for a player from before the genes: an existing witch, siphoner, heretic or tribrid gets the matching gene set and
     * known, and counts as rolled. A witch carries Witch, a tribrid Witch and Vampire lineage, a siphoner or a heretic Siphoner. Anyone
     * already rolled (or set by an admin) is left as they are, and so is anyone with none of those species (they are rolled).
     */
    public static BloodlineState migrate(BloodlineState s) {
        if (s.magic().rolled()) {
            return s;
        }
        boolean witch = s.species() == Species.WITCH || s.species() == Species.TRIBRID || s.witchLayer();
        boolean siphoner = !witch && (s.species() == Species.SIPHONER || s.species() == Species.HERETIC);
        if (!witch && !siphoner) {
            return s;
        }
        MagicGenes made = new MagicGenes(witch, siphoner, s.species() == Species.TRIBRID, true);
        BloodlineState set = s.toBuilder().magic(made).build();
        return Genes.reveal(set, witch ? (made.lineage() ? new String[] {Genes.WITCH, Genes.VAMPIRE_LINEAGE} : new String[] {Genes.WITCH})
                : new String[] {Genes.SIPHONER});
    }

    /**
     * The Rite of Ancestral Calling's table (R60, R511): a carrier of the Witch gene becomes a witch, a carrier of the Siphoner gene a siphoner,
     * for sure. With no magic gene it is the old roll, a siphoner when {@code roll} is below {@code siphonerChance}, else a witch.
     */
    public static BloodlineEvent calling(MagicGenes genes, double roll, double siphonerChance) {
        if (genes.witch()) {
            return BloodlineEvent.ANCESTRAL_CALLING_WITCH;
        }
        if (genes.siphoner()) {
            return BloodlineEvent.ANCESTRAL_CALLING_SIPHONER;
        }
        return roll < siphonerChance ? BloodlineEvent.ANCESTRAL_CALLING_SIPHONER : BloodlineEvent.ANCESTRAL_CALLING_WITCH;
    }
}
