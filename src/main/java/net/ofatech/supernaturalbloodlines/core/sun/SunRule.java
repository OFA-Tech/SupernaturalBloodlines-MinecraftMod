package net.ofatech.supernaturalbloodlines.core.sun;

/** Where the sun burns (R702). Pure, so a unit test can reach it without Minecraft. */
public final class SunRule {
    private SunRule() {
    }

    /**
     * Is there a sun up that burns a vampire: a real sky ({@code hasSkyLight}), a day that is on (or a dimension on the {@code sun_always} list, which has no
     * day cycle but a sun), and a dimension not on the {@code no_sun_damage} list. The safe list wins when both name a dimension.
     */
    public static boolean up(boolean isDay, boolean hasSkyLight, boolean noSunDamage, boolean sunAlways) {
        if (!hasSkyLight || noSunDamage) {
            return false;
        }
        return isDay || sunAlways;
    }
}
