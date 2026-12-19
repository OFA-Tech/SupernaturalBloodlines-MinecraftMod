package net.ofatech.supernaturalbloodlines.compat;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.resources.ResourceLocation;
import net.ofatech.supernaturalbloodlines.compat.smouldered.BlackFlameChar;
import org.junit.jupiter.api.Test;

/** Smouldered with Tensura's black fire: the black flame hit is not counted on top of the burn, and its cinders are dark. */
class BlackFlameCharTest {
    private static final ResourceLocation BLACK = ResourceLocation.fromNamespaceAndPath("tensura", "black_flame");
    private static final ResourceLocation IN_FIRE = ResourceLocation.withDefaultNamespace("in_fire");

    @Test
    void aBlackFlameHitOnABurningEntityAddsNoCharOfItsOwn() {
        assertFalse(BlackFlameChar.countsAsHit(BLACK, true), "the burn already chars the entity every tick; the hit would double it");
    }

    @Test
    void aBlackFlameHitWithNoBurnStillChars() {
        assertTrue(BlackFlameChar.countsAsHit(BLACK, false));
    }

    @Test
    void otherFireHitsAreSmoulderedsOwn() {
        assertTrue(BlackFlameChar.countsAsHit(IN_FIRE, true));
        assertTrue(BlackFlameChar.countsAsHit(null, true));
    }

    @Test
    void blackCindersAreDarkAndNeverOrange() {
        for (float t = 0; t <= 1.0F; t += 0.1F) {
            float[] c = BlackFlameChar.cinder(1.0F, t);
            assertTrue(c[0] <= 0.35F && c[1] <= 0.35F && c[2] <= 0.4F, "a black cinder is too bright at " + t);
            assertTrue(c[0] - c[2] <= 0.05F, "a black cinder leans orange at " + t);
        }
    }
}
