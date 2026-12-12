package net.ofatech.supernaturalbloodlines.core.raceform;

/**
 * How far a piece worn on the head moves from where it was made (Steve's face) to sit on this skin: pixels, one pixel is a sixteenth of a block.
 *
 * @param eyeDy        rows the eyes sit below Steve's, for what is worn at the eyes
 * @param mouthDy      rows the mouth sits below Steve's, for tusks and mandibles
 * @param mouthHalfDx  pixels each tusk or mandible moves outward (a wider mouth) or inward
 * @param mouthDx      pixels the whole mouth piece moves sideways (the mouth sits left of the middle, or the player nudged it; positive is to the right of the face picture)
 * @param lift         pixels pieces on the top of the head are raised when the hat layer carries hair over the head
 */
public record FaceOffsets(float eyeDy, float mouthDy, float mouthHalfDx, float mouthDx, float lift) {
    public static final FaceOffsets NONE = new FaceOffsets(0f, 0f, 0f, 0f, 0f);
    private static final int STEVE_MOUTH_ROW = 6;
    private static final int STEVE_MOUTH_WIDTH = 2;
    private static final float HAT_HAIR_LIFT = 0.6f;

    public static FaceOffsets of(FaceMap map) {
        if (map == null) {
            return NONE;
        }
        float eyeDy = map.eyes().row() - FaceMap.STEVE.eyes().row();
        float mouthDy = map.mouth().row() - STEVE_MOUTH_ROW;
        float half = (map.mouth().x1() - map.mouth().x0() + 1 - STEVE_MOUTH_WIDTH) / 2f;
        float mouthDx = (map.mouth().x0() + map.mouth().x1() + 1) / 2f - 4f;
        return new FaceOffsets(eyeDy, mouthDy, half, mouthDx, map.hatHair() ? HAT_HAIR_LIFT : 0f);
    }
}
