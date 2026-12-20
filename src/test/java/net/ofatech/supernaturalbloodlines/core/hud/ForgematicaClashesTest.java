package net.ofatech.supernaturalbloodlines.core.hud;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ForgematicaClashesTest {
    private static final Set<String> BOUND = Set.of("key.keyboard.m", "key.keyboard.s", "key.keyboard.left.control", "key.keyboard.left.alt",
            "key.mouse.middle", "key.keyboard.v");

    @Test
    void aKeyThatIsBoundClashesAloneOrInACombo() {
        assertTrue(ForgematicaClashes.turnOff("x", List.of("key.keyboard.v"), BOUND));
        assertTrue(ForgematicaClashes.turnOff("x", List.of("key.keyboard.m", "key.keyboard.page.up"), BOUND));
        assertTrue(ForgematicaClashes.turnOff("x", List.of("key.keyboard.left.control", "key.keyboard.left.alt", "key.keyboard.s"), BOUND));
        assertTrue(ForgematicaClashes.turnOff("x", List.of("key.keyboard.m", "key.mouse.3"), BOUND));
    }

    @Test
    void heldModifiersMouseButtonsAndFreeKeysDoNot() {
        assertFalse(ForgematicaClashes.turnOff("x", List.of("key.keyboard.left.control"), BOUND), "a modifier held with the tool");
        assertFalse(ForgematicaClashes.turnOff("x", List.of("key.mouse.middle"), BOUND), "a tool's mouse button");
        assertFalse(ForgematicaClashes.turnOff("x", List.of("key.keyboard.left.alt", "key.mouse.middle"), BOUND));
        assertFalse(ForgematicaClashes.turnOff("x", List.of("key.keyboard.i"), BOUND));
        assertFalse(ForgematicaClashes.turnOff("x", List.of(), BOUND), "unbound already");
    }

    @Test
    void theMainMenuIsAlwaysOffUnlessUnboundAlready() {
        assertTrue(ForgematicaClashes.turnOff(ForgematicaClashes.MAIN_MENU, List.of("key.keyboard.k"), Set.of()), "the hub badge is its only way in");
        assertFalse(ForgematicaClashes.turnOff(ForgematicaClashes.MAIN_MENU, List.of(), BOUND));
    }
}
