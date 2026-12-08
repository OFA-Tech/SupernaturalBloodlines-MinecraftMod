package net.ofatech.supernaturalbloodlines.compat.backpacks;

import static net.ofatech.supernaturalbloodlines.compat.backpacks.BackpackKit.backpack;
import static net.ofatech.supernaturalbloodlines.compat.backpacks.BackpackKit.inside;
import static net.ofatech.supernaturalbloodlines.compat.backpacks.BackpackKit.item;
import static net.ofatech.supernaturalbloodlines.compat.backpacks.BackpackKit.tickUpgrades;
import static net.ofatech.supernaturalbloodlines.compat.backpacks.BackpackKit.upgraded;
import static net.ofatech.supernaturalbloodlines.compat.backpacks.BackpackKit.wear;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.gametest.PartGate;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.artifacts.ArtifactItems;
import net.ofatech.supernaturalbloodlines.parts.artifacts.touch.Touch;

/** R660 and R662 where Werewolves is loaded: the wolfsbane pouch in a backpack, and what the feeding upgrade does for a hybrid (hunger is blood). */
@PrefixGameTestTemplate(false)
public final class BackpacksWerewolfGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private BackpacksWerewolfGameTests() {
    }

    private static ServerPlayer hybrid(GameTestHelper helper, int blood) {
        ServerPlayer p = TestPlayers.createDuelist(helper);
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().species(Species.HYBRID).turnedAt(1).thirst(blood).build());
        p.getFoodData().setFoodLevel(blood);
        return p;
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void aWolfsbanePouchInABackpackWeakensAHybridAndAVervainPouchToo(GameTestHelper helper) {
        // the pouches are the artifacts part's, and a hybrid is the species part's
        if (PartGate.skipUnlessOn(helper, "artifacts", "species")) {
            return;
        }
        ServerPlayer p = hybrid(helper, 10);
        wear(p, backpack(new ItemStack(item("supernaturalbloodlines:sealed_wolfsbane_pouch"))));
        Touch.scan(p);
        helper.assertTrue(p.hasEffect(MobEffects.WEAKNESS), "a wolfsbane pouch inside a worn backpack did not weaken a hybrid");
        p.removeAllEffects();
        wear(p, backpack(new ItemStack(ArtifactItems.VERVAIN_POUCH.get())));
        Touch.scan(p);
        helper.assertTrue(p.hasEffect(MobEffects.WEAKNESS), "a vervain pouch inside a worn backpack did not weaken a hybrid (a hybrid is a vampire kind, R553)");
        ServerPlayer human = TestPlayers.createDuelist(helper);
        wear(human, backpack(new ItemStack(item("supernaturalbloodlines:sealed_wolfsbane_pouch"))));
        Touch.scan(human);
        helper.assertTrue(!human.hasEffect(MobEffects.WEAKNESS), "a human felt the pouch in a backpack");
        helper.succeed();
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void aFeedingUpgradeDoesNotEatCookedFoodForAHybrid(GameTestHelper helper) {
        if (PartGate.skipUnlessOn(helper, "species")) {
            return;
        }
        ServerPlayer p = hybrid(helper, 10);
        ItemStack bp = upgraded(backpack(new ItemStack(Items.COOKED_BEEF, 8)), item("sophisticatedbackpacks:feeding_upgrade"));
        wear(p, bp);
        tickUpgrades(p, bp);
        helper.assertTrue(inside(bp, Items.COOKED_BEEF) == 8, "the feeding upgrade ate cooked food for a hybrid: " + inside(bp, Items.COOKED_BEEF) + " left of 8");
        helper.assertTrue(BloodlineAccess.get(p).thirst() == 10, "the blood moved: " + BloodlineAccess.get(p).thirst());
        helper.succeed();
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void aFeedingUpgradeFeedsAHybridRawMeatAndItFillsBlood(GameTestHelper helper) {
        if (PartGate.skipUnlessOn(helper, "species")) {
            return;
        }
        ServerPlayer p = hybrid(helper, 10);
        ItemStack bp = upgraded(backpack(new ItemStack(Items.COOKED_BEEF, 8), new ItemStack(Items.BEEF, 8)), item("sophisticatedbackpacks:feeding_upgrade"));
        wear(p, bp);
        tickUpgrades(p, bp);
        helper.assertTrue(inside(bp, Items.BEEF) == 7 && inside(bp, Items.COOKED_BEEF) == 8, "the upgrade did not eat exactly one raw beef: raw " + inside(bp, Items.BEEF)
                + ", cooked " + inside(bp, Items.COOKED_BEEF));
        helper.assertTrue(BloodlineAccess.get(p).thirst() == 11, "raw meat from the feeding upgrade did not fill blood: " + BloodlineAccess.get(p).thirst());
        helper.succeed();
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void aFeedingUpgradeStillFeedsAPlainWerewolfFood(GameTestHelper helper) {
        // control: the species rule is the hybrid's alone; a human (here, a player of no species) gets cooked food from the same backpack
        ServerPlayer p = TestPlayers.createDuelist(helper);
        p.getFoodData().setFoodLevel(10);
        ItemStack bp = upgraded(backpack(new ItemStack(Items.COOKED_BEEF, 8)), item("sophisticatedbackpacks:feeding_upgrade"));
        wear(p, bp);
        tickUpgrades(p, bp);
        helper.assertTrue(inside(bp, Items.COOKED_BEEF) < 8, "control: the feeding upgrade did not feed a player of no species");
        helper.succeed();
    }
}
