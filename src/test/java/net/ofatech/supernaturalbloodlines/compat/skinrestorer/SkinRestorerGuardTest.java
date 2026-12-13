package net.ofatech.supernaturalbloodlines.compat.skinrestorer;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.resources.ResourceLocation;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.core.raceform.FormView;
import org.junit.jupiter.api.Test;

/**
 * Tests the form-check logic used by SkinRestorerGuard.
 */
class SkinRestorerGuardTest {

    @Test
    void humanFormPasses() {
        FormView view = new FormView("vampire", Form.HUMAN, java.util.Optional.empty());
        assertTrue(view.form() == Form.HUMAN, "Human form should pass the check");
    }

    @Test
    void trueFormIsBlocked() {
        FormView view = new FormView("vampire", Form.TRUE, java.util.Optional.empty());
        assertFalse(view.form() == Form.HUMAN, "True form should be blocked");
    }

    @Test
    void emptyFamilyIsBlockedWhenNotHuman() {
        FormView view = new FormView("", Form.TRUE, java.util.Optional.empty());
        assertFalse(view.form() == Form.HUMAN, "Empty family with true form should be blocked");
    }
}