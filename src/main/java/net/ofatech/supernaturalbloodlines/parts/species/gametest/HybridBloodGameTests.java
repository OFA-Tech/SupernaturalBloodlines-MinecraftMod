package net.ofatech.supernaturalbloodlines.parts.species.gametest;

import de.teamlapen.vampirism.api.VReference;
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
import net.ofatech.supernaturalbloodlines.parts.species.hybrid.BloodThirst;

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
        p.getFoodData().setSaturation(0f); // no blood saturation unless a test gives it
        return p;
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void exhaustionSpendsBloodSaturationBeforeBlood(GameTestHelper helper) {
        ServerPlayer p = withThirst(helper, Species.HYBRID, 10);
        tick(p);
        BloodThirst.addThirst(p, 5, true);
        tick(p);
        helper.assertTrue(p.getFoodData().getSaturationLevel() > 0f, "a human bite gave no saturation");
        p.causeFoodExhaustion(4.5f);
        tick(p);
        assertOneValue(helper, p, 15, "the saturation paid, not the blood");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void humanBloodGivesMoreSaturationThanAnimal(GameTestHelper helper) {
        ServerPlayer human = withThirst(helper, Species.HYBRID, 5);
        ServerPlayer animal = withThirst(helper, Species.HYBRID, 5);
        tick(human);
        tick(animal);
        BloodThirst.addThirst(human, BloodThirst.GAIN, true);
        BloodThirst.addThirst(animal, BloodThirst.GAIN, false);
        helper.assertTrue(human.getFoodData().getSaturationLevel() > animal.getFoodData().getSaturationLevel(),
                "human " + human.getFoodData().getSaturationLevel() + " vs animal " + animal.getFoodData().getSaturationLevel());
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void anIdleHybridLosesNoBlood(GameTestHelper helper) {
        ServerPlayer p = withThirst(helper, Species.HYBRID, 12);
        for (int i = 0; i < 2400; i++) {
            BloodThirst.syncHunger(p);
        }
        assertOneValue(helper, p, 12, "no timer drain");
        helper.succeed();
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

    /** R705: a raw meat another mod tags {@code c:foods/raw_meat} fills one drop like a vanilla one. Tensura's monster meats are the tagged items on this test's classpath. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aTaggedRawMeatOfAnotherModFillsBloodToo(GameTestHelper helper) {
        net.minecraft.tags.TagKey<Item> raw = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, ResourceLocation.parse("c:foods/raw_meat"));
        java.util.List<Item> foreign = BuiltInRegistries.ITEM.getTag(raw).map(set -> set.stream().map(h -> h.value())
                .filter(i -> !BuiltInRegistries.ITEM.getKey(i).getNamespace().equals("minecraft")).toList()).orElse(java.util.List.of());
        if (foreign.isEmpty()) {
            helper.succeed();
            return;
        }
        for (Item meat : foreign) {
            ServerPlayer p = withThirst(helper, Species.HYBRID, 5);
            eat(p, meat);
            helper.assertTrue(BloodlineAccess.get(p).thirst() == 6, BuiltInRegistries.ITEM.getKey(meat) + " is a raw meat of another mod: thirst " + BloodlineAccess.get(p).thirst());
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

    private static void assertOneValue(GameTestHelper helper, ServerPlayer p, int expected, String what) {
        int thirst = BloodlineAccess.get(p).thirst();
        int food = p.getFoodData().getFoodLevel();
        helper.assertTrue(thirst == expected && food == expected, what + ": blood " + thirst + ", food " + food + ", expected " + expected);
    }

    /** What the game does in one tick of a player: vanilla's food tick, then our reading of it (the listener of {@code BloodThirst.register}). */
    private static void tick(ServerPlayer p) {
        p.getFoodData().tick(p);
        BloodThirst.syncHunger(p);
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHybridTypesHungerIsItsBlood(GameTestHelper helper) {
        for (Species s : HYBRIDS) {
            ServerPlayer p = withThirst(helper, s, 7);
            tick(p);
            assertOneValue(helper, p, 7, s + " at the first tick");
            p.getFoodData().setFoodLevel(20);
            p.getFoodData().setSaturation(5f);
            tick(p);
            assertOneValue(helper, p, 7, s + " after the food was filled from outside");
            helper.assertTrue(p.getFoodData().getSaturationLevel() == 0f, s + " keeps saturation " + p.getFoodData().getSaturationLevel());
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void anExistingHybridKeepsItsSavedBloodAsItsHunger(GameTestHelper helper) {
        ServerPlayer p = withThirst(helper, Species.HYBRID, 12);
        p.getFoodData().setFoodLevel(5);
        tick(p);
        assertOneValue(helper, p, 12, "a hybrid saved with blood 12 and food 5");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void exhaustionSpendsBlood(GameTestHelper helper) {
        for (Species s : HYBRIDS) {
            ServerPlayer p = withThirst(helper, s, 10);
            tick(p);
            p.causeFoodExhaustion(4.5f);
            tick(p);
            assertOneValue(helper, p, 9, s + " after 4.5 exhaustion");
            p.causeFoodExhaustion(0.2f * 20);
            tick(p);
            assertOneValue(helper, p, 8, s + " after twenty sprint jumps");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void rawMeatLiverAndABiteFillTheSameValue(GameTestHelper helper) {
        ServerPlayer p = withThirst(helper, Species.HYBRID, 5);
        tick(p);
        p.getFoodData().eat(3, 0.6f);
        eat(p, Items.BEEF);
        tick(p);
        assertOneValue(helper, p, 6, "raw beef (+1, its own 3 food is not added)");
        p.getFoodData().eat(3, 0.1f);
        eat(p, liver(helper));
        tick(p);
        assertOneValue(helper, p, 9, "liver (+3)");
        BloodThirst.addThirst(p, BloodThirst.GAIN);
        tick(p);
        assertOneValue(helper, p, 14, "a bite (+5)");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void cookedFoodFeedsNoBloodAndNoHunger(GameTestHelper helper) {
        ServerPlayer p = withThirst(helper, Species.TRIBRID, 5);
        tick(p);
        p.getFoodData().eat(8, 12.8f);
        eat(p, Items.COOKED_BEEF);
        tick(p);
        assertOneValue(helper, p, 5, "cooked beef");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void withoutBloodTheHybridStarvesAndWeakens(GameTestHelper helper) {
        ServerPlayer p = withThirst(helper, Species.HYBRID, 1);
        tick(p);
        p.causeFoodExhaustion(4.5f);
        tick(p);
        assertOneValue(helper, p, 0, "blood spent to the last point");
        BloodThirst.refreshEffects(p);
        helper.assertTrue(p.hasEffect(net.minecraft.world.effect.MobEffects.WEAKNESS), "no Weakness at empty blood");
        float before = p.getHealth();
        for (int i = 0; i < 100; i++) {
            tick(p);
        }
        helper.assertTrue(p.getHealth() < before || p.level().getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL, "empty blood did not hurt: " + p.getHealth() + " of " + before);
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void sprintFollowsTheBloodLikeFood(GameTestHelper helper) {
        ServerPlayer p = withThirst(helper, Species.HYBRID, 6);
        tick(p);
        helper.assertTrue(p.getFoodData().getFoodLevel() <= 6, "the food level lets sprint at blood 6");
        BloodThirst.addThirst(p, 1);
        tick(p);
        helper.assertTrue(p.getFoodData().getFoodLevel() > 6, "blood 7 still blocks sprint");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aPlainWerewolfAndAHumanKeepVanillaHunger(GameTestHelper helper) {
        ServerPlayer wolf = TestPlayers.createDuelist(helper);
        helper.assertTrue(VampirismAPI.factionPlayerHandler(wolf).setFactionAndLevel(WReference.WEREWOLF_FACTION, 1), "could not make a werewolf");
        ServerPlayer human = TestPlayers.createDuelist(helper);
        for (ServerPlayer p : new ServerPlayer[] {wolf, human}) {
            BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().thirst(5).build());
            p.getFoodData().setFoodLevel(14);
            tick(p);
            helper.assertTrue(p.getFoodData().getFoodLevel() == 14 && BloodlineAccess.get(p).thirst() == 5, "vanilla hunger moved: food " + p.getFoodData().getFoodLevel());
            p.causeFoodExhaustion(4.5f);
            p.getFoodData().setSaturation(0f);
            tick(p);
            helper.assertTrue(p.getFoodData().getFoodLevel() == 13 && BloodlineAccess.get(p).thirst() == 5, "vanilla hunger did not run on its own: food " + p.getFoodData().getFoodLevel());
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aVampiresFoodIsLeftToVampirism(GameTestHelper helper) {
        ServerPlayer vampire = TestPlayers.createDuelist(helper);
        helper.assertTrue(VampirismAPI.factionPlayerHandler(vampire).setFactionAndLevel(VReference.VAMPIRE_FACTION, 1), "could not make a vampire");
        vampire.getFoodData().setFoodLevel(7);
        BloodThirst.syncHunger(vampire);
        helper.assertTrue(vampire.getFoodData().getFoodLevel() == 7, "a vampire's food was changed: " + vampire.getFoodData().getFoodLevel());
        helper.succeed();
    }
}
