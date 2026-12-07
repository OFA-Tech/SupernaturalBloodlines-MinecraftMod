package net.ofatech.supernaturalbloodlines.core.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.hud.BloodSpotRule.Blood;
import net.ofatech.supernaturalbloodlines.core.hud.BloodSpotRule.Show;
import org.junit.jupiter.api.Test;

class BloodSpotRuleTest {
    @Test
    void aVampireWithTensuraSeesBloodWhereTheFoodIs() {
        assertEquals(Show.BLOOD_IN_FOOD_SPOT, BloodSpotRule.decide(true, true, true, Blood.VAMPIRE, true));
    }

    @Test
    void withoutTensuraVampirismsOwnBarStays() {
        assertEquals(Show.VAMPIRISM_BAR, BloodSpotRule.decide(false, true, true, Blood.VAMPIRE, true));
    }

    @Test
    void aNonVampireKeepsTensurasFoodAndHasNoBloodBar() {
        Show s = BloodSpotRule.decide(true, true, true, Blood.NONE, true);
        assertEquals(Show.TENSURA_FOOD, s);
        assertFalse(s.hidesVampirismBar());
        assertFalse(s.hidesTensuraFood());
        assertFalse(s.hidesVanillaFood());
    }

    @Test
    void theSettingOffRestoresBothOriginals() {
        Show s = BloodSpotRule.decide(true, true, false, Blood.VAMPIRE, true);
        assertEquals(Show.VAMPIRISM_BAR, s);
        assertFalse(s.hidesTensuraFood());
        assertFalse(s.hidesVampirismBar());
    }

    @Test
    void nothingIsHiddenUntilTheRendererIsReady() {
        // the private hooks of Tensura could not be reached: the player must still see a blood value and a food value (Vampirism's bar draws in survival and adventure only, not in creative or spectator: checked in a real client)
        Show s = BloodSpotRule.decide(true, true, true, Blood.VAMPIRE, false);
        assertEquals(Show.VAMPIRISM_BAR, s);
        assertFalse(s.hidesVampirismBar());
        assertFalse(s.hidesTensuraFood());
    }

    @Test
    void withoutVampirismThereIsNoBloodAndTensuraKeepsItsFood() {
        assertEquals(Show.TENSURA_FOOD, BloodSpotRule.decide(true, false, true, Blood.VAMPIRE, true));
        assertEquals(Show.VAMPIRISM_BAR, BloodSpotRule.decide(false, false, true, Blood.NONE, true));
    }

    @Test
    void onlyTheBloodInFoodSpotHidesAnything() {
        assertTrue(Show.BLOOD_IN_FOOD_SPOT.hidesVampirismBar());
        assertTrue(Show.BLOOD_IN_FOOD_SPOT.hidesTensuraFood());
        assertFalse(Show.BLOOD_IN_FOOD_SPOT.hidesVanillaFood());
        assertFalse(Show.VAMPIRISM_BAR.hidesVampirismBar());
        assertFalse(Show.TENSURA_FOOD.hidesTensuraFood());
    }

    @Test
    void aHybridWithTensuraSeesItsBloodInTensurasFoodSpot() {
        assertEquals(Show.BLOOD_IN_FOOD_SPOT, BloodSpotRule.decide(true, true, true, Blood.HYBRID, true));
    }

    @Test
    void aHybridWithTensuraKeepsBothOriginalsWhenTheSettingIsOffOrTheRendererIsNotReady() {
        for (Show s : new Show[] {BloodSpotRule.decide(true, true, false, Blood.HYBRID, true), BloodSpotRule.decide(true, true, true, Blood.HYBRID, false)}) {
            assertFalse(s.hidesTensuraFood());
            assertFalse(s.hidesVanillaFood());
        }
    }

    @Test
    void aHybridWithoutTensuraGetsBloodDropsInPlaceOfVanillasFoodBar() {
        Show s = BloodSpotRule.decide(false, true, true, Blood.HYBRID, true);
        assertEquals(Show.BLOOD_IN_FOOD_BAR, s);
        assertTrue(s.hidesVanillaFood());
        assertFalse(s.hidesVampirismBar());
        assertFalse(s.hidesTensuraFood());
    }

    @Test
    void theVanillaBarIsReplacedEvenWhenTheTensuraSettingIsOff() {
        // the setting is about Tensura's food number; without Tensura there is no number to keep
        assertEquals(Show.BLOOD_IN_FOOD_BAR, BloodSpotRule.decide(false, true, false, Blood.HYBRID, false));
    }

    @Test
    void aHybridWithoutVampirismSeesNoBlood() {
        // hybrids only exist with Vampirism and Werewolves; a saved hybrid species without Vampirism keeps the food
        assertEquals(Show.VAMPIRISM_BAR, BloodSpotRule.decide(false, false, true, Blood.HYBRID, true));
        assertEquals(Show.TENSURA_FOOD, BloodSpotRule.decide(true, false, true, Blood.HYBRID, true));
    }

    @Test
    void theBloodSourceOfEachSpecies() {
        for (Species s : Species.values()) {
            boolean hybrid = s == Species.HYBRID || s == Species.ORIGINAL_HYBRID || s == Species.TRIBRID;
            assertEquals(hybrid ? Blood.HYBRID : Blood.NONE, BloodSpotRule.sourceOf(s, false, true), s.name());
            assertEquals(hybrid ? Blood.HYBRID : Blood.VAMPIRE, BloodSpotRule.sourceOf(s, true, true), s.name() + " as a Vampirism vampire");
        }
    }

    @Test
    void aSavedHybridWithoutWerewolvesHasNoBloodBar() {
        assertEquals(Blood.NONE, BloodSpotRule.sourceOf(Species.TRIBRID, false, false));
        assertEquals(Blood.VAMPIRE, BloodSpotRule.sourceOf(Species.TRIBRID, true, false));
    }

    @Test
    void aPlainWerewolfAndAHumanKeepTheirDrumsticks() {
        assertEquals(Blood.NONE, BloodSpotRule.sourceOf(Species.NONE, false, true));
        assertEquals(Blood.NONE, BloodSpotRule.sourceOf(Species.WITCH, false, true));
        assertEquals(Show.TENSURA_FOOD, BloodSpotRule.decide(true, true, true, Blood.NONE, true));
    }

    @Test
    void drops() {
        assertEquals(0, BloodSpotRule.fullDrops(0));
        assertEquals(0, BloodSpotRule.fullDrops(1));
        assertEquals(1, BloodSpotRule.fullDrops(2));
        assertEquals(9, BloodSpotRule.fullDrops(19));
        assertEquals(10, BloodSpotRule.fullDrops(20));
        assertEquals(10, BloodSpotRule.fullDrops(99));
        assertEquals(0, BloodSpotRule.fullDrops(-4));
        assertTrue(BloodSpotRule.halfDrop(1) && !BloodSpotRule.halfDrop(2) && !BloodSpotRule.halfDrop(0) && BloodSpotRule.halfDrop(19));
    }
}
