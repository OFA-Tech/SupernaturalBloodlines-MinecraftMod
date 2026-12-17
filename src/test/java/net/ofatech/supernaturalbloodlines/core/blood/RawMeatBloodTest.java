package net.ofatech.supernaturalbloodlines.core.blood;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class RawMeatBloodTest {
    @Test
    void liverIsTheBestRawMeat() {
        assertEquals(3, RawMeatBlood.drops("werewolves:liver"));
        for (String meat : RawMeatBlood.RAW_MEATS) {
            assertTrue(RawMeatBlood.drops("werewolves:liver") > RawMeatBlood.drops(meat), meat);
        }
    }

    @Test
    void everyRawMeatGivesOne() {
        for (String id : List.of("minecraft:beef", "minecraft:porkchop", "minecraft:mutton", "minecraft:chicken", "minecraft:rabbit")) {
            assertEquals(1, RawMeatBlood.drops(id), id);
        }
    }

    @Test
    void cookedMeatFishRottenFleshAndOtherFoodGiveNone() {
        for (String id : List.of("minecraft:cooked_beef", "minecraft:cooked_porkchop", "minecraft:cooked_mutton", "minecraft:cooked_chicken", "minecraft:cooked_rabbit",
                "minecraft:cod", "minecraft:salmon", "minecraft:tropical_fish", "minecraft:rotten_flesh", "minecraft:bread", "minecraft:apple", "")) {
            assertEquals(0, RawMeatBlood.drops(id), id);
        }
    }

    /** R705: a raw meat of another mod that says so in {@code #c:foods/raw_meat} (Twilight Forest venison, Alex's Caves, Deep Aether, Tensura) counts like a vanilla one. */
    @Test
    void aTaggedRawMeatOfAnotherModGivesOne() {
        assertEquals(RawMeatBlood.RAW_MEAT, RawMeatBlood.drops("twilightforest:raw_venison", true));
        assertEquals(RawMeatBlood.RAW_MEAT, RawMeatBlood.drops("alexsmobs:moose_ribs", true));
    }

    @Test
    void theTagDoesNotBeatTheLiverNorMakeUntaggedFoodMeat() {
        assertEquals(RawMeatBlood.LIVER, RawMeatBlood.drops("werewolves:liver", true));
        assertEquals(0, RawMeatBlood.drops("twilightforest:cooked_venison", false));
        assertEquals(0, RawMeatBlood.drops("minecraft:cod", false));
    }

    /** Owner rule (2026-12-07): a liver of another mod ({@code #supernaturalbloodlines:livers}) is the best raw meat too, and a liver that is also tagged raw meat is still a liver. */
    @Test
    void aTaggedLiverOfAnotherModGivesThree() {
        assertEquals(RawMeatBlood.LIVER, RawMeatBlood.drops("othermod:wolf_liver", false, true));
        assertEquals(RawMeatBlood.LIVER, RawMeatBlood.drops("othermod:wolf_liver", true, true));
        assertEquals(RawMeatBlood.RAW_MEAT, RawMeatBlood.drops("othermod:venison", true, false));
        assertEquals(0, RawMeatBlood.drops("othermod:apple", false, false));
    }

    @Test
    void theOneArgumentFormStillReadsOnlyOurTable() {
        assertEquals(0, RawMeatBlood.drops("twilightforest:raw_venison"));
        assertEquals(1, RawMeatBlood.drops("minecraft:beef"));
    }

    /** Owner 2026-12-17: Vampirism's hearts give what they give a vampire (vampire food 20 and 10 in Vampirism 1.10.13, same 0-20 scale), not a liver's 3. */
    @Test
    void heartsGiveTheVampireAmount() {
        assertEquals(20, RawMeatBlood.drops("vampirism:human_heart", true, false));
        assertEquals(10, RawMeatBlood.drops("vampirism:weak_human_heart", true, false));
        assertEquals(20, net.ofatech.supernaturalbloodlines.shared.supernatural.HybridFeed.MAX_THIRST, "the hybrid bar changed scale: convert the heart share");
    }

    @Test
    void aSingleRawMeatNeverFillsMoreThanABottleDoes() {
        // a bottle gives 5 (BloodThirst.GAIN); the owner wants a raw bite to be small and short
        assertTrue(RawMeatBlood.drops("werewolves:liver") < 5);
    }
}
