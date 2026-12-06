package net.ofatech.supernaturalbloodlines.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.ofatech.supernaturalbloodlines.compat.burnt.BurntAshRules;
import net.ofatech.supernaturalbloodlines.compat.burnt.BurntAshRules.Ash;
import net.ofatech.supernaturalbloodlines.compat.burnt.BurntAshRules.Verdict;
import org.junit.jupiter.api.Test;

/** Which of our blocks leaves which ash when Burnt takes it, and when the ash is due. */
class BurntAshRulesTest {
    private static ResourceLocation ours(String path) {
        return ResourceLocation.fromNamespaceAndPath("supernaturalbloodlines", path);
    }

    private static ResourceLocation burnt(String path) {
        return ResourceLocation.fromNamespaceAndPath("burnt", path);
    }

    @Test
    void aWhiteOakLogLeavesOneWhiteOakAsh() {
        assertEquals(Optional.of(new Ash(ours("white_oak_ash"), 1)), BurntAshRules.ash(ours("white_oak_log"), 0, 0, 0.99));
    }

    @Test
    void whiteOakPlanksLeaveAshOneTimeInFour() {
        assertEquals(Optional.of(new Ash(ours("white_oak_ash"), 1)), BurntAshRules.ash(ours("white_oak_planks"), 0, 0, 0.1));
        assertEquals(Optional.empty(), BurntAshRules.ash(ours("white_oak_planks"), 0, 0, 0.25), "a log makes four planks and smelts to one ash");
        assertEquals(Optional.empty(), BurntAshRules.ash(ours("white_oak_planks"), 0, 0, 0.9));
    }

    @Test
    void aRipeWolfsbaneCropLeavesItsOwnAsh() {
        assertEquals(Optional.of(new Ash(ours("yellow_wolfsbane_ash"), 1)), BurntAshRules.ash(ours("yellow_wolfsbane"), 7, 7, 0.5));
        assertEquals(Optional.of(new Ash(ours("northern_blue_wolfsbane_ash"), 1)), BurntAshRules.ash(ours("northern_blue_wolfsbane"), 7, 7, 0.5));
    }

    @Test
    void aSeedlingHasNoPlantToMakeAshOf() {
        assertEquals(Optional.empty(), BurntAshRules.ash(ours("yellow_wolfsbane"), 6, 7, 0.0));
        assertEquals(Optional.empty(), BurntAshRules.ash(ours("northern_blue_wolfsbane"), 0, 7, 0.0));
    }

    @Test
    void vervainAndEverythingElseLeaveNothing() {
        assertEquals(Optional.empty(), BurntAshRules.ash(ours("vervain"), 7, 7, 0.0), "the mod has no vervain ash item");
        assertEquals(Optional.empty(), BurntAshRules.ash(ours("mountain_ash_log"), 0, 0, 0.0));
        assertEquals(Optional.empty(), BurntAshRules.ash(ResourceLocation.withDefaultNamespace("oak_log"), 0, 0, 0.0));
        assertEquals(Optional.empty(), BurntAshRules.ash(ResourceLocation.fromNamespaceAndPath("enchanted", "white_oak_log"), 0, 0, 0.0), "the namespace counts");
    }

    @Test
    void onlyBurntsOwnBlocksCountAsBurntTakingTheBlock() {
        assertTrue(BurntAshRules.isBurnt(burnt("smoldering_log")));
        assertTrue(BurntAshRules.isBurnt(ResourceLocation.fromNamespaceAndPath("burnt_additions", "tar")));
        assertFalse(BurntAshRules.isBurnt(ResourceLocation.withDefaultNamespace("fire")));
        assertFalse(BurntAshRules.isBurnt(ResourceLocation.withDefaultNamespace("air")), "a player breaking the block is not Burnt burning it");
        assertFalse(BurntAshRules.isBurnt(ours("burnt_log")), "the namespace counts, not the path");
    }

    @Test
    void theBurnIsOverWhenTheBlockIsABurntOneOrGone() {
        long now = 100;
        assertEquals(Verdict.DONE, BurntAshRules.judge(burnt("burnt_log"), false, 0, now));
        assertEquals(Verdict.DONE, BurntAshRules.judge(burnt("burnt_planks"), false, 0, now));
        assertEquals(Verdict.DONE, BurntAshRules.judge(burnt("burnt_crops"), false, 0, now));
        assertEquals(Verdict.DONE, BurntAshRules.judge(burnt("stripped_burnt_log"), false, 0, now));
        assertEquals(Verdict.DONE, BurntAshRules.judge(burnt("tall_grass_burnt"), false, 0, now));
        assertEquals(Verdict.DONE, BurntAshRules.judge(ResourceLocation.withDefaultNamespace("air"), true, 0, now), "burned away");
    }

    @Test
    void whileBurntStillBurnsItTheAshWaits() {
        long now = 100;
        for (String stage : new String[] {"smoldering_log", "smoldering_planks", "blazing_log", "ember_log", "smoldering_crops", "wood_fire", "tall_flames"}) {
            assertEquals(Verdict.WAIT, BurntAshRules.judge(burnt(stage), false, 0, now), stage);
        }
        assertEquals(Verdict.WAIT, BurntAshRules.judge(ResourceLocation.withDefaultNamespace("fire"), false, 0, now));
    }

    @Test
    void aBlockSomeoneElsePutThereOrAnOldEntryIsForgotten() {
        assertEquals(Verdict.FORGET, BurntAshRules.judge(ResourceLocation.withDefaultNamespace("dirt"), false, 0, 100), "someone built there");
        assertEquals(Verdict.FORGET, BurntAshRules.judge(burnt("smoldering_log"), false, 0, BurntAshRules.MAX_WAIT_TICKS + 1), "a burn that never ends");
        assertEquals(Verdict.FORGET, BurntAshRules.judge(ResourceLocation.withDefaultNamespace("air"), true, 0, BurntAshRules.MAX_WAIT_TICKS + 1));
    }
}
