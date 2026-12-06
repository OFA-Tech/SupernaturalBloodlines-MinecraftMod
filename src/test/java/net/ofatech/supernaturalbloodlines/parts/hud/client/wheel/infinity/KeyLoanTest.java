package net.ofatech.supernaturalbloodlines.parts.hud.client.wheel.infinity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.junit.jupiter.api.Test;

class KeyLoanTest {
    private static final InputConstants.Key G = InputConstants.Type.KEYSYM.getOrCreate(71);
    private static final InputConstants.Key H = InputConstants.Type.KEYSYM.getOrCreate(72);

    @Test
    void theLentKeyIsReadWhileLentAndTheOwnOneComesBack() {
        KeyMapping theirs = new KeyMapping("test.infinity.wheel", InputConstants.UNKNOWN.getValue(), "test.category");
        KeyLoan loan = new KeyLoan();
        loan.lend(theirs, G);
        assertEquals(G, theirs.getKey());
        assertTrue(loan.lent());
        loan.giveBack();
        assertEquals(InputConstants.UNKNOWN, theirs.getKey(), "unbound again, as the cover left it");
        assertFalse(loan.lent());
    }

    @Test
    void lendingAgainBeforeGivingBackDoesNotKeepTheLentKeyAsTheOriginal() {
        KeyMapping theirs = new KeyMapping("test.infinity.wheel2", H.getValue(), "test.category");
        KeyLoan loan = new KeyLoan();
        loan.lend(theirs, G);
        loan.lend(theirs, G);
        loan.giveBack();
        assertEquals(H, theirs.getKey());
    }

    @Test
    void givingBackWithNothingLentChangesNothing() {
        KeyMapping theirs = new KeyMapping("test.infinity.wheel3", H.getValue(), "test.category");
        new KeyLoan().giveBack();
        assertEquals(H, theirs.getKey());
    }
}
