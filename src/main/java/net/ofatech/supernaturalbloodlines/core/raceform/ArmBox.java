package net.ofatech.supernaturalbloodlines.core.raceform;

/**
 * The box an arm's cubes fill, in 1/16 blocks of the frame the arm is drawn in. {@code yDown} is the frame of a vanilla model part (the arm hangs towards +y),
 * not set is a GeckoLib bone's (the arm hangs towards -y). Where a worn ring sits and how wide it is come from this, so the player's arm and any creature's
 * are one rule.
 */
public record ArmBox(float minX, float maxX, float minY, float maxY, float minZ, float maxZ, boolean yDown) {
    public float width() {
        return maxX - minX;
    }

    public float depth() {
        return maxZ - minZ;
    }

    public float cx() {
        return (minX + maxX) / 2f;
    }

    public float cz() {
        return (minZ + maxZ) / 2f;
    }

    /** The ring's height: 1.25 px in from the hand end (the middle of an arm stub shorter than 2.5 px). */
    public float anchorY() {
        float in = Math.min(1.25f, (maxY - minY) / 2f);
        return yDown ? maxY - in : minY + in;
    }

    /** The hand end itself (a held item's origin). */
    public float handY() {
        return yDown ? maxY : minY;
    }

    public ArmBox union(ArmBox other) {
        if (other == null) {
            return this;
        }
        return new ArmBox(Math.min(minX, other.minX), Math.max(maxX, other.maxX), Math.min(minY, other.minY), Math.max(maxY, other.maxY),
                Math.min(minZ, other.minZ), Math.max(maxZ, other.maxZ), yDown);
    }
}
