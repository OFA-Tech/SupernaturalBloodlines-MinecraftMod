package net.ofatech.supernaturalbloodlines.core.bloodline;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.DoubleSupplier;

/**
 * The hidden genes of the show's magic and blood (R510): Witch, Siphoner and Vampire lineage. Rolled together, once, so
 * {@code rolled} is one flag. Witch and Siphoner never sit together. They are a bonus path, never a lock: anyone eligible can
 * still become a witch or a siphoner through the Rite of Ancestral Calling without a gene. Pure rules, no game classes.
 * <p>
 * The witch line (R873, R874) rides along: one witch family (or none) and any of four rare traits, rolled once more at the first login after
 * they existed ({@code lineRolled}). They are genes of their own and never change who is a witch; they only act on a witch kind.
 *
 * @param witch      the player carries the Witch gene
 * @param siphoner   the player carries the Siphoner gene (never with {@code witch})
 * @param lineage    the player descends from an Original line and carries the Vampire lineage gene (R512)
 * @param rolled     the roll was made, once, ever (also set by the admin command and the migration)
 * @param family     one of {@link Genes#FAMILIES}, or "" for none
 * @param traits     any of {@link Genes#TRAITS}
 * @param lineRolled the family and trait roll was made, once, ever (also set by the admin command)
 */
public record MagicGenes(boolean witch, boolean siphoner, boolean lineage, boolean rolled, String family, Set<String> traits, boolean lineRolled) {
    public static final MagicGenes NONE = new MagicGenes(false, false, false, false);

    public static final Codec<MagicGenes> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.BOOL.lenientOptionalFieldOf("witch", false).forGetter(MagicGenes::witch),
            Codec.BOOL.lenientOptionalFieldOf("siphoner", false).forGetter(MagicGenes::siphoner),
            Codec.BOOL.lenientOptionalFieldOf("lineage", false).forGetter(MagicGenes::lineage),
            Codec.BOOL.lenientOptionalFieldOf("rolled", false).forGetter(MagicGenes::rolled),
            Codec.STRING.lenientOptionalFieldOf("family", "").forGetter(MagicGenes::family),
            Codec.STRING.listOf().lenientOptionalFieldOf("traits", List.of()).forGetter(m -> sorted(m.traits())),
            Codec.BOOL.lenientOptionalFieldOf("line_rolled", false).forGetter(MagicGenes::lineRolled)
    ).apply(i, (w, s, l, r, f, t, lr) -> new MagicGenes(w, s, l, r, f, new HashSet<>(t), lr)));

    public MagicGenes {
        siphoner = siphoner && !witch;
        family = family != null && Genes.FAMILIES.contains(family) ? family : "";
        Set<String> kept = new HashSet<>();
        if (traits != null) {
            for (String t : traits) {
                if (Genes.TRAITS.contains(t)) {
                    kept.add(t);
                }
            }
        }
        traits = Set.copyOf(kept);
    }

    /** The genes of before the witch line: no family, no trait, the line not rolled. */
    public MagicGenes(boolean witch, boolean siphoner, boolean lineage, boolean rolled) {
        this(witch, siphoner, lineage, rolled, "", Set.of(), false);
    }

    private static List<String> sorted(Set<String> set) {
        List<String> out = new ArrayList<>(set);
        Collections.sort(out);
        return out;
    }

    /** Setting the Witch gene clears the Siphoner gene: the two never sit together. */
    public MagicGenes withWitch(boolean v) {
        return new MagicGenes(v, siphoner && !v, lineage, rolled, family, traits, lineRolled);
    }

    public MagicGenes withSiphoner(boolean v) {
        return new MagicGenes(witch && !v, v, lineage, rolled, family, traits, lineRolled);
    }

    public MagicGenes withLineage(boolean v) {
        return new MagicGenes(witch, siphoner, v, rolled, family, traits, lineRolled);
    }

    public MagicGenes withRolled(boolean v) {
        return new MagicGenes(witch, siphoner, lineage, v, family, traits, lineRolled);
    }

    /** The witch line set, and counted as rolled. */
    public MagicGenes withLine(String newFamily, Set<String> newTraits) {
        return new MagicGenes(witch, siphoner, lineage, rolled, newFamily, newTraits, true);
    }

    /** Carries the gene {@code gene}: one of the six genes of the magic kind, a family or a trait; false for any other id. */
    public boolean has(String gene) {
        return switch (gene) {
            case Genes.WITCH -> witch;
            case Genes.SIPHONER -> siphoner;
            case Genes.VAMPIRE_LINEAGE -> lineage;
            default -> Genes.FAMILIES.contains(gene) ? family.equals(gene) : traits.contains(gene);
        };
    }

    /** {@code gene} set to {@code value}; the exclusion of Witch and Siphoner holds, and one family at a time. Any other id changes nothing. */
    public MagicGenes with(String gene, boolean value) {
        if (Genes.FAMILIES.contains(gene)) {
            return new MagicGenes(witch, siphoner, lineage, rolled, value ? gene : family.equals(gene) ? "" : family, traits, lineRolled);
        }
        if (Genes.TRAITS.contains(gene)) {
            Set<String> next = new HashSet<>(traits);
            if (value) {
                next.add(gene);
            } else {
                next.remove(gene);
            }
            return new MagicGenes(witch, siphoner, lineage, rolled, family, next, lineRolled);
        }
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

    /** The family roll: one value in [0, 1) walks the families in {@link Genes#FAMILIES} order, each taking a band as wide as its chance; past the last band, none (""). */
    public static String rollFamily(double roll, Map<String, Double> chances) {
        double edge = 0;
        for (String f : Genes.FAMILIES) {
            edge += Math.max(0, chances.getOrDefault(f, 0.0));
            if (roll < edge) {
                return f;
            }
        }
        return "";
    }

    /**
     * Parker: one more roll for the Siphoner gene, for a Parker with neither the Witch nor the Siphoner gene, at the Siphoner gene's own chance
     * (so Parkers roll it about twice as often). Anyone else is left as they are.
     */
    public MagicGenes parkerBonus(double roll, double siphonerChance) {
        return family.equals(Genes.FAMILY_PARKER) && !witch && !siphoner && roll < siphonerChance ? withSiphoner(true) : this;
    }

    /** The trait rolls: each trait in {@link Genes#TRAITS} order draws its own value from {@code rolls}, so any number can meet. */
    public static Set<String> rollTraits(DoubleSupplier rolls, Map<String, Double> chances) {
        Set<String> out = new HashSet<>();
        for (String t : Genes.TRAITS) {
            if (rolls.getAsDouble() < Math.max(0, chances.getOrDefault(t, 0.0))) {
                out.add(t);
            }
        }
        return Set.copyOf(out);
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
        MagicGenes made = new MagicGenes(witch, siphoner, s.species() == Species.TRIBRID, true, s.magic().family(), s.magic().traits(), s.magic().lineRolled());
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
