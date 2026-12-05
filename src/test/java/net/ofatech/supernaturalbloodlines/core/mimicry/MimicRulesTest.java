package net.ofatech.supernaturalbloodlines.core.mimicry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicRules.Assume;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicRules.Facts;
import net.ofatech.supernaturalbloodlines.core.raceform.Dims;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.core.raceform.PassAsHuman;
import org.junit.jupiter.api.Test;

class MimicRulesTest {
    private static MimicKey key(String text) {
        return MimicKey.parse(text).orElseThrow();
    }

    private static Facts facts(boolean on, boolean skill, boolean listed, long now, long mistEndedAt) {
        return new Facts(on, skill, listed, false, now, mistEndedAt, 400);
    }

    @Test
    void anotherFormCannotBeTakenWhileTheMistIsUp() {
        assertEquals(Assume.MIST_UP, MimicRules.canAssume(new Facts(true, true, true, true, 1000, 0, 400)));
        assertEquals(Assume.UNKNOWN, MimicRules.canAssume(new Facts(true, true, false, true, 1000, 0, 400)), "an unknown form is the first thing said");
    }

    @Test
    void okWhenListedAndCool() {
        assertEquals(Assume.OK, MimicRules.canAssume(facts(true, true, true, 1000, 0)));
    }

    @Test
    void refusalsComeInOrder() {
        assertEquals(Assume.OFF, MimicRules.canAssume(facts(false, false, false, 1000, 999)));
        assertEquals(Assume.NO_SKILL, MimicRules.canAssume(facts(true, false, false, 1000, 999)));
        assertEquals(Assume.UNKNOWN, MimicRules.canAssume(facts(true, true, false, 1000, 999)));
        assertEquals(Assume.COOLDOWN, MimicRules.canAssume(facts(true, true, true, 1000, 999)));
    }

    @Test
    void cooldownIsExactToTheTick() {
        assertEquals(Assume.COOLDOWN, MimicRules.canAssume(facts(true, true, true, 499, 100)));
        assertEquals(Assume.OK, MimicRules.canAssume(facts(true, true, true, 500, 100)));
        assertEquals(1, MimicRules.ticksLeft(499, 100, 400));
        assertEquals(0, MimicRules.ticksLeft(500, 100, 400));
        assertEquals(0, MimicRules.ticksLeft(10, 0, 400), "never dissolved: nothing to wait for");
    }

    @Test
    void soakTakesTheShieldFirst() {
        MimicRules.Soak small = MimicRules.soak(10, 4);
        assertEquals(4, small.absorbed(), 1e-9);
        assertEquals(6, small.shieldLeft(), 1e-9);
        assertEquals(0, small.remaining(), 1e-9);
        MimicRules.Soak big = MimicRules.soak(10, 15);
        assertEquals(10, big.absorbed(), 1e-9);
        assertEquals(0, big.shieldLeft(), 1e-9);
        assertEquals(5, big.remaining(), 1e-9);
        MimicRules.Soak none = MimicRules.soak(0, 3);
        assertEquals(3, none.remaining(), 1e-9);
    }

    @Test
    void returningWithTheMistUpStartsTheCooldown() {
        MimicState s = new MimicState(Optional.of(key("minecraft:cow")), Optional.of(key("minecraft:cow")), 5, 50);
        MimicState after = MimicRules.afterReturn(s, 900);
        assertTrue(after.current().isEmpty());
        assertEquals(0, after.shield(), 1e-9);
        assertEquals(900, after.mistEndedAt());
        assertEquals(key("minecraft:cow"), after.last().orElseThrow());
    }

    @Test
    void returningWithTheMistGoneKeepsTheOldCooldown() {
        MimicState s = new MimicState(Optional.of(key("minecraft:cow")), Optional.of(key("minecraft:cow")), 0, 50);
        assertEquals(50, MimicRules.afterReturn(s, 900).mistEndedAt());
    }

    @Test
    void assumingSetsTheShieldAndRemembersTheForm() {
        MimicState s = MimicRules.afterAssume(MimicState.NONE.withShield(0, 70), key("minecraft:bat"), 10.0);
        assertEquals(key("minecraft:bat"), s.current().orElseThrow());
        assertEquals(key("minecraft:bat"), s.last().orElseThrow());
        assertEquals(10.0, s.shield(), 1e-9);
        assertEquals(70, s.mistEndedAt(), "assuming does not move the clock");
    }

    @Test
    void breakingTheShieldKeepsTheForm() {
        MimicState s = new MimicState(Optional.of(key("minecraft:cow")), Optional.of(key("minecraft:cow")), 3, 0);
        MimicState broken = MimicRules.afterShieldGone(s, 777);
        assertEquals(key("minecraft:cow"), broken.current().orElseThrow());
        assertEquals(0, broken.shield(), 1e-9);
        assertEquals(777, broken.mistEndedAt());
    }

    @Test
    void searchMatchesNameAndVariantCaseInsensitively() {
        List<MimicKey> all = List.of(key("minecraft:villager#profession=minecraft:smith"), key("minecraft:villager"), key("minecraft:zombie"));
        assertEquals(List.of(all.get(0)), MimicSearch.filter(all, "SMITH", k -> "Villager"));
        assertEquals(List.of(all.get(0), all.get(1)), MimicSearch.filter(all, "villager", k -> k.type().getPath()));
        assertEquals(List.of(all.get(0)), MimicSearch.filter(all, "villager smith", k -> k.type().getPath()));
        assertEquals(all, MimicSearch.filter(all, "  ", k -> "x"));
        assertTrue(MimicSearch.filter(all, "creeper", k -> "x").isEmpty());
    }

    @Test
    void smallAndHeavyTraits() {
        assertEquals(List.of(new MimicTraits.Trait("light", "minecraft:generic.safe_fall_distance", 3.0)), MimicTraits.of(new Dims(0.5f, 0.9f, 0.45f)));
        assertEquals(List.of(new MimicTraits.Trait("heavy", "minecraft:generic.knockback_resistance", 0.3)), MimicTraits.of(new Dims(1.4f, 2.0f, 1.7f)));
        assertEquals(List.of(new MimicTraits.Trait("heavy", "minecraft:generic.knockback_resistance", 0.3)), MimicTraits.of(new Dims(0.9f, 2.5f, 2.2f)));
        assertTrue(MimicTraits.of(new Dims(0.6f, 1.8f, 1.62f)).isEmpty());
    }

    @Test
    void boxClampsEverything() {
        assertEquals(new Dims(0.25f, 0.25f, 0.1f), FormBox.of(0.01f, 0.01f, 0.1f, false));
        Dims big = FormBox.of(9f, 9f, 8f, false);
        assertEquals(3.0f, big.width());
        assertEquals(4.0f, big.height());
        assertTrue(big.eye() < big.height() && big.eye() > 0);
        assertEquals(new Dims(0.3f, 0.45f, 0.3f), FormBox.of(0.6f, 0.9f, 0.6f, true), "a baby is half the size, the eye inside the box");
        Dims eyeAbove = FormBox.of(0.6f, 1.0f, 5f, false);
        assertTrue(eyeAbove.eye() < 1.0f);
    }

    @Test
    void variantsComposeSortedAndMakeTheCopysTag() {
        assertEquals("", MimicVariants.compose(Optional.empty(), false));
        assertEquals("baby=1", MimicVariants.compose(Optional.empty(), true));
        assertEquals("baby=1,profession=minecraft:smith", MimicVariants.compose(Optional.of("minecraft:smith"), true));
        var tag = MimicVariants.tag("baby=1,profession=minecraft:smith");
        assertEquals("minecraft:smith", tag.getCompound("VillagerData").getString("profession"));
        assertTrue(tag.getBoolean("IsBaby"));
        assertTrue(tag.getInt("Age") < 0);
        assertTrue(MimicVariants.tag("").isEmpty());
        assertTrue(MimicVariants.tag("nonsense").isEmpty());
        assertTrue(MimicVariants.isBaby("baby=1,profession=minecraft:smith"));
        assertFalse(MimicVariants.isBaby("profession=minecraft:smith"));
        assertEquals("smith", MimicVariants.professionPath("profession=minecraft:smith").orElseThrow());
    }

    @Test
    void mimicOverridesRaceAndForm() {
        MimicView villager = new MimicView(Optional.of(key("minecraft:villager")), Optional.empty(), true);
        MimicView zombie = new MimicView(Optional.of(key("minecraft:zombie")), Optional.empty(), false);
        assertTrue(PassAsHuman.looksHuman(false, Form.TRUE, villager));
        assertFalse(PassAsHuman.looksHuman(true, Form.HUMAN, zombie));
        assertTrue(PassAsHuman.looksHuman(true, Form.TRUE, MimicView.NONE));
        assertFalse(PassAsHuman.looksHuman(false, Form.TRUE, MimicView.NONE));
        assertTrue(PassAsHuman.looksHuman(false, Form.HUMAN, MimicView.NONE));
    }
}
