package net.ofatech.supernaturalbloodlines.core.bloodline;

/** The Ripper gene's rules (R390-R393, R396). Pure: no Minecraft classes. */
public final class RipperRules {
    /** Three game days of animal feeds only keep the gene down (R393). */
    public static final long DIET_TICKS = 72000;
    public static final int STRENGTH_TICKS = 200;
    public static final int REMORSE_TICKS = 1200;
    /** The blood a Ripper feed gives at least: Vampirism's blood bar is 20. */
    public static final int FULL_FEED = 20;

    public enum FeedKind { HUMAN, ANIMAL, NEITHER }

    /** @param ripperFeed this feed drains the victim whole and gives the gift and the remorse; @param woke it is the one that woke the gene */
    public record FeedResult(RipperState state, boolean ripperFeed, boolean woke) {
    }

    private RipperRules() {
    }

    /** Who may carry it (R390): never an Original, never a Ghoul or someone in the turning. A plain vampire and an Augustine must be in the vampire faction. */
    public static boolean canCarry(Species species, boolean vampireFaction, boolean ghoul, boolean inTurning) {
        if (ghoul || inTurning) {
            return false;
        }
        return switch (species) {
            case NONE, AUGUSTINE -> vampireFaction;
            case HERETIC, HYBRID, TRIBRID -> true;
            default -> false;
        };
    }

    /** The roll must be strictly below the chance; a Ripper sire never lowers it (the two settings are independent, so the base may be the higher). */
    public static boolean passesRoll(double roll, boolean sireIsRipper, double baseChance, double sireChance) {
        return roll < (sireIsRipper ? Math.max(baseChance, sireChance) : baseChance);
    }

    /** A human-like victim is human; otherwise a player or a vampire is neither (no effect at all), and any other creature is an animal. */
    public static FeedKind classify(boolean humanLike, boolean isPlayer, boolean isVampire) {
        if (humanLike) {
            return FeedKind.HUMAN;
        }
        return isPlayer || isVampire ? FeedKind.NEITHER : FeedKind.ANIMAL;
    }

    public static boolean suppressed(RipperState r, long now) {
        return r.awake() && r.animalSince() > 0 && now - r.animalSince() >= DIET_TICKS;
    }

    public static FeedResult onFeed(RipperState r, FeedKind kind, long now) {
        if (!r.gene() || kind == FeedKind.NEITHER) {
            return new FeedResult(r, false, false);
        }
        if (kind == FeedKind.ANIMAL) {
            RipperState next = r.awake() && r.animalSince() == 0 ? r.withAnimalSince(Math.max(1, now)) : r;
            return new FeedResult(next, false, false);
        }
        if (!r.awake()) {
            return new FeedResult(r.withAwake(true).withKnown(true).withAnimalSince(0), true, true);
        }
        return new FeedResult(r.withAnimalSince(0), !suppressed(r, now), false);
    }

    /** The damage a Ripper feed does: everything, but a player with PvP off is brought down to {@code floorFraction} of their health and no lower. */
    public static float drainDamage(boolean victimIsPlayer, boolean pvp, float health, float maxHealth, double floorFraction) {
        if (victimIsPlayer && !pvp) {
            return (float) Math.max(0.0, health - floorFraction * maxHealth);
        }
        return health;
    }

    /** No longer a carrier (a cure, the faction left): asleep again, the gene and what they know stay (R396). */
    public static RipperState leftCarrier(RipperState r) {
        return r.withAwake(false).withAnimalSince(0);
    }
}
