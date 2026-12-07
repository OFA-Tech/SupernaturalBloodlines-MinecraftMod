package net.ofatech.supernaturalbloodlines.core.raceform;

/**
 * How a piece worn on an arm is fitted to slim (Alex) arms: the pieces are made for a wide arm (4 pixels), so on a slim one (3 pixels) the mount is squeezed
 * across the arm and shifted so its outer edge stays on the arm's outer edge and its inner edge on the arm's inner edge. A wide arm, or any other part, is left alone.
 *
 * @param scaleX the factor across the arm; {@code shiftX} the move in pixels, applied before the scale
 */
public record ArmFit(float scaleX, float shiftX) {
    private static final ArmFit NONE = new ArmFit(1f, 0f);

    public static int armWidth(boolean slim) {
        return slim ? 3 : 4;
    }

    public static ArmFit of(boolean slim, String attach) {
        if (!slim) {
            return NONE;
        }
        return switch (attach) {
            case "right_arm" -> new ArmFit(0.75f, 0.25f);
            case "left_arm" -> new ArmFit(0.75f, -0.25f);
            default -> NONE;
        };
    }
}
