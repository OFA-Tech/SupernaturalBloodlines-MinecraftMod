package net.ofatech.supernaturalbloodlines.raceforms;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import net.ofatech.supernaturalbloodlines.core.raceform.Dims;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.core.raceform.FormDims;
import org.junit.jupiter.api.Test;

/** The hitbox rule of a form: the human form is a player's own box for every family, the true form is the family's shape. */
class FormDimsTest {
    private static final Dims WOLF = new Dims(0.8f, 0.9f, 0.75f);

    @Test
    void thePlayerBoxIsTheVanillaStandingBox() {
        assertEquals(new Dims(0.6f, 1.8f, 1.62f), FormDims.PLAYER);
    }

    @Test
    void humanFormIsAPlayersBoxWhateverTheFamilyShape() {
        assertEquals(Optional.of(FormDims.PLAYER), FormDims.of(Form.HUMAN, Optional.of(WOLF)));
    }

    @Test
    void humanFormIsAPlayersBoxEvenForAFamilyWithNoShapeOfItsOwn() {
        assertEquals(Optional.of(FormDims.PLAYER), FormDims.of(Form.HUMAN, Optional.empty()));
    }

    @Test
    void trueFormKeepsTheFamilyShapeOrNone() {
        assertEquals(Optional.of(WOLF), FormDims.of(Form.TRUE, Optional.of(WOLF)));
        assertTrue(FormDims.of(Form.TRUE, Optional.empty()).isEmpty());
    }
}
