package net.ofatech.supernaturalbloodlines.core.raceform;

import java.util.Optional;

/** The hitbox a form gives. Pure. */
public final class FormDims {
    /** A player's own standing box, what vanilla gives every player: 0.6 wide, 1.8 high, eyes at 1.62. */
    public static final Dims PLAYER = new Dims(0.6f, 1.8f, 1.62f);

    private FormDims() {
    }

    /** The human form is a player's own box whatever the family's shape or the race's size; the true form is the family's shape, if it has one. */
    public static Optional<Dims> of(Form form, Optional<Dims> familyShape) {
        return form == Form.HUMAN ? Optional.of(PLAYER) : familyShape;
    }
}
