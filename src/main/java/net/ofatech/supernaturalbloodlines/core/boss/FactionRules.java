package net.ofatech.supernaturalbloodlines.core.boss;

/** Which side each boss is on and who fights whom (R530). Pure: the entities that carry it are in the bosses part. */
public final class FactionRules {
    /** ORIGINAL: the NPC Originals (the vampire bosses); VAMPIRE: any other vampire; HYBRID: Klaus; WEREWOLF: the wolf bosses, packs and wolf mobs. */
    public enum Side { VAMPIRE, ORIGINAL, HYBRID, WEREWOLF }

    /** A boss never takes a blow from another creature of a side below this part of its health: the fights go on, nobody dies of them (R530). */
    public static final float SPARED_FRACTION = 0.5F;

    private FactionRules() {
    }

    public static Side of(BossId boss) {
        return switch (boss) {
            case MIKAEL, ELIJAH, REBEKAH, KOL, FINN -> Side.ORIGINAL;
            case KLAUS -> Side.HYBRID;
            case DEUCALION, PETER_HALE, BEAST_OF_GEVAUDAN -> Side.WEREWOLF;
        };
    }

    /**
     * Werewolves and every vampire side are foes; Klaus and a lesser vampire are foes (a hybrid takes no orders from the line he is
     * not of); the Originals are one family and do not fight each other, Klaus or the lesser vampires. Same side: never.
     */
    public static boolean foes(Side a, Side b) {
        if (a == null || b == null || a == b) {
            return false;
        }
        if (a == Side.WEREWOLF || b == Side.WEREWOLF) {
            return true;
        }
        return a == Side.HYBRID && b == Side.VAMPIRE || a == Side.VAMPIRE && b == Side.HYBRID;
    }

    /** The blow a boss takes from another side's creature, cut so that it leaves {@link #SPARED_FRACTION} of the maximum health. */
    public static float capBlow(float amount, float health, float maxHealth) {
        return Math.max(0.0F, Math.min(amount, health - maxHealth * SPARED_FRACTION));
    }
}
