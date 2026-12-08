package net.ofatech.supernaturalbloodlines.core.witch;

import java.util.Set;
import net.ofatech.supernaturalbloodlines.core.bloodline.Genes;
import net.ofatech.supernaturalbloodlines.core.bloodline.MagicGenes;

/**
 * R875, R876: what a witch family and a rare trait do. Every answer takes {@code witchKind} (Species.witchType) and is the plain number when it is false: a
 * family or a trait is dormant in anyone who is not a witch, siphoner, heretic or tribrid. No game classes.
 */
public final class WitchLine {
    public static final double FIRST_BORN_POOL = 1.5;
    public static final double MIKAELSON_POOL = 1.25;
    public static final double BENNETT_REFILL = 1.5;
    public static final double CLAIRE_REFILL = 1.1;
    public static final double CLAIRE_REFILL_AT_ALTAR = 1.75;
    public static final double PARKER_SIPHON = 1.25;
    /** A family's school: +15% power and -15% mana on its spells. */
    public static final double SCHOOL_POWER = 1.15;
    public static final double SCHOOL_COST = 0.85;
    public static final double POTENT_POWER = 1.15;

    private static final Set<String> BENNETT = Set.of("healing", "motus", "bulla", "phasmatos_tribum");
    private static final Set<String> MIKAELSON = Set.of("incendia", "ah_sha_lana", "lightning", "pain_infliction");
    private static final Set<String> LABONAIR = Set.of("fluctus_inpulsa", "vados");

    private WitchLine() {
    }

    private static boolean family(MagicGenes g, String id, boolean witchKind) {
        return witchKind && g.family().equals(id);
    }

    private static boolean trait(MagicGenes g, String id, boolean witchKind) {
        return witchKind && g.traits().contains(id);
    }

    /** The factor on the mana pool: Mikaelson and First-born. */
    public static double maxFactor(MagicGenes g, boolean witchKind) {
        double f = 1.0;
        if (family(g, Genes.FAMILY_MIKAELSON, witchKind)) {
            f *= MIKAELSON_POOL;
        }
        if (trait(g, Genes.TRAIT_FIRST_BORN, witchKind)) {
            f *= FIRST_BORN_POOL;
        }
        return f;
    }

    /** The factor on the refill: Bennett, and Claire (more beside an altar). */
    public static double regenFactor(MagicGenes g, boolean witchKind, boolean nearAltar) {
        if (family(g, Genes.FAMILY_BENNETT, witchKind)) {
            return BENNETT_REFILL;
        }
        if (family(g, Genes.FAMILY_CLAIRE, witchKind)) {
            return nearAltar ? CLAIRE_REFILL_AT_ALTAR : CLAIRE_REFILL;
        }
        return 1.0;
    }

    /** The pool: the base plus the best tier's bonus, times the family and trait factors. */
    public static double manaMax(double base, int tier, MagicGenes g, boolean witchKind) {
        return WitchMana.max(base, tier) * maxFactor(g, witchKind);
    }

    /** Mana a second, with the celestial factor on top (1 when nothing runs). */
    public static double regenPerSecond(double base, MagicGenes g, boolean witchKind, boolean nearAltar, double celestial) {
        return base * regenFactor(g, witchKind, nearAltar) * celestial;
    }

    private static boolean school(MagicGenes g, boolean witchKind, String key) {
        return family(g, Genes.FAMILY_BENNETT, witchKind) && BENNETT.contains(key)
                || family(g, Genes.FAMILY_MIKAELSON, witchKind) && MIKAELSON.contains(key)
                || family(g, Genes.FAMILY_LABONAIR, witchKind) && LABONAIR.contains(key);
    }

    /** The factor on a spell's power: its family's school, and Potent magic. */
    public static double spellPower(MagicGenes g, boolean witchKind, String key) {
        double f = school(g, witchKind, key) ? SCHOOL_POWER : 1.0;
        return trait(g, Genes.TRAIT_POTENT_MAGIC, witchKind) ? f * POTENT_POWER : f;
    }

    /** The factor on a spell's price: its family's school. */
    public static double spellCost(MagicGenes g, boolean witchKind, String key) {
        return school(g, witchKind, key) ? SCHOOL_COST : 1.0;
    }

    /** Parker: the factor on the power a siphoner takes in. */
    public static double siphonFactor(MagicGenes g, boolean witchKind) {
        return family(g, Genes.FAMILY_PARKER, witchKind) ? PARKER_SIPHON : 1.0;
    }

    /** Necromancer: the curses of our curses part do not take. */
    public static boolean curseImmune(MagicGenes g, boolean witchKind) {
        return trait(g, Genes.TRAIT_NECROMANCER, witchKind);
    }

    /** Ancient magic: the ancient spell, without the Saint tier. */
    public static boolean ancient(MagicGenes g, boolean witchKind) {
        return trait(g, Genes.TRAIT_ANCIENT_MAGIC, witchKind);
    }
}
