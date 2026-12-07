package net.ofatech.supernaturalbloodlines.parts.species.gametest;

import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.werewolves.api.WReference;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.hud.BloodSpotRule;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;

/**
 * R544 and R545: the blood a hybrid type's HUD shows is its thirst, and a raw meal adds a little of it. The HUD itself is client code; what it reads (the species
 * and the synced thirst) and the rule that picks the icon are checked here. Registered only when Werewolves is loaded. Bites and bottles filling the thirst are
 * {@code BiteHybridGameTests} and {@code BloodBottleWerewolfGameTests}.
 */
@PrefixGameTestTemplate(false)
public final class HybridBloodGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final Species[] HYBRIDS = {Species.HYBRID, Species.ORIGINAL_HYBRID, Species.TRIBRID};

    private HybridBloodGameTests() {
    }

    private static ServerPlayer withThirst(GameTestHelper helper, Species species, int thirst) {
        ServerPlayer p = TestPlayers.createDuelist(helper);
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().species(species).turnedAt(1).thirst(thirst).build());
        return p;
    }

    private static void eat(ServerPlayer p, Item item) {
        ItemStack stack = new ItemStack(item);
        NeoForge.EVENT_BUS.post(new LivingEntityUseItemEvent.Finish(p, stack, 0, stack.copy()));
    }

    private static Item liver(GameTestHelper helper) {
        Item liver = BuiltInRegistries.ITEM.get(ResourceLocation.parse("werewolves:liver"));
        helper.assertTrue(liver != Items.AIR, "werewolves:liver is not registered");
        return liver;
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHybridTypeShowsItsThirstAsBlood(GameTestHelper helper) {
        for (Species s : HYBRIDS) {
            ServerPlayer p = withThirst(helper, s, 7);
            helper.assertTrue(BloodSpotRule.sourceOf(BloodlineAccess.get(p).species(), false, true) == BloodSpotRule.Blood.HYBRID, s + " does not show blood");
            helper.assertTrue(BloodlineAccess.get(p).thirst() == 7, s + ": the HUD value is " + BloodlineAccess.get(p).thirst());
            helper.assertTrue(BloodSpotRule.fullDrops(7) == 3 && BloodSpotRule.halfDrop(7), "7 is three drops and a half");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aPlainWerewolfAndAHumanStillShowFood(GameTestHelper helper) {
        ServerPlayer wolf = TestPlayers.createDuelist(helper);
        helper.assertTrue(VampirismAPI.factionPlayerHandler(wolf).setFactionAndLevel(WReference.WEREWOLF_FACTION, 1), "could not make a werewolf");
        BloodlineAccess.set(wolf, BloodlineState.NONE.toBuilder().thirst(5).build());
        helper.assertTrue(BloodSpotRule.sourceOf(BloodlineAccess.get(wolf).species(), false, true) == BloodSpotRule.Blood.NONE, "a plain werewolf shows blood");
        eat(wolf, Items.BEEF);
        eat(wolf, liver(helper));
        helper.assertTrue(BloodlineAccess.get(wolf).thirst() == 5, "a plain werewolf's thirst moved to " + BloodlineAccess.get(wolf).thirst());
        ServerPlayer human = TestPlayers.createDuelist(helper);
        BloodlineAccess.set(human, BloodlineState.NONE.toBuilder().thirst(5).build());
        eat(human, Items.BEEF);
        helper.assertTrue(BloodSpotRule.sourceOf(BloodlineAccess.get(human).species(), false, true) == BloodSpotRule.Blood.NONE && BloodlineAccess.get(human).thirst() == 5, "a human got blood from meat");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void rawMeatFillsALittleAndLiverMore(GameTestHelper helper) {
        Item liver = liver(helper);
        for (Species s : HYBRIDS) {
            for (Item raw : new Item[] {Items.BEEF, Items.PORKCHOP, Items.MUTTON, Items.CHICKEN, Items.RABBIT}) {
                ServerPlayer p = withThirst(helper, s, 5);
                eat(p, raw);
                helper.assertTrue(BloodlineAccess.get(p).thirst() == 6, s + " ate " + raw + ": thirst " + BloodlineAccess.get(p).thirst());
            }
            ServerPlayer p = withThirst(helper, s, 5);
            eat(p, liver);
            helper.assertTrue(BloodlineAccess.get(p).thirst() == 8, s + " ate liver: thirst " + BloodlineAccess.get(p).thirst());
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void cookedMeatFishAndOtherFoodGiveNoBlood(GameTestHelper helper) {
        ServerPlayer p = withThirst(helper, Species.HYBRID, 5);
        for (Item food : new Item[] {Items.COOKED_BEEF, Items.COOKED_PORKCHOP, Items.COOKED_CHICKEN, Items.COD, Items.SALMON, Items.ROTTEN_FLESH, Items.BREAD, Items.APPLE}) {
            eat(p, food);
        }
        helper.assertTrue(BloodlineAccess.get(p).thirst() == 5, "food that is not raw meat gave blood: " + BloodlineAccess.get(p).thirst());
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void rawMeatNeverFillsPastTwenty(GameTestHelper helper) {
        ServerPlayer p = withThirst(helper, Species.TRIBRID, 19);
        eat(p, liver(helper));
        helper.assertTrue(BloodlineAccess.get(p).thirst() == 20, "thirst is " + BloodlineAccess.get(p).thirst());
        helper.succeed();
    }
}
