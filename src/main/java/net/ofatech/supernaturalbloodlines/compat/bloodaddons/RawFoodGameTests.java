package net.ofatech.supernaturalbloodlines.compat.bloodaddons;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.werewolves.api.WReference;
import de.teamlapen.werewolves.core.ModAttributes;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;

/**
 * Owner 2026-12-17: pack raw meats and Create Vampirism's organs feed werewolf-likes as raw food and hybrid types as blood, and Vampirism's hearts give a hybrid
 * type what they give a vampire. Every item is really eaten (its own finishUsingItem, then the use-finish event as LivingEntity.completeUsingItem posts it).
 * Registered with Create Vampirism, Vampirism, Werewolves and Tensura (the pack-jar set).
 */
@PrefixGameTestTemplate(false)
public final class RawFoodGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final Species[] HYBRIDS = {Species.HYBRID, Species.ORIGINAL_HYBRID, Species.TRIBRID};
    private static final List<String> TENSURA_RAW = List.of("tensura:raw_armorsaurus_meat", "tensura:raw_blade_tiger_meat", "tensura:cattledeer_beef",
            "tensura:raw_giant_bat_meat", "tensura:raw_serpent_meat", "tensura:giant_ant_leg", "tensura:knight_spider_leg");
    private static final List<String> CREATE_ORGANS = List.of("liver", "animal_liver", "brain", "guts", "lungs", "stomach",
            "animal_brain", "animal_guts", "animal_lungs", "animal_stomach");
    private static final TagKey<Item> WEREWOLF_RAW = TagKey.create(Registries.ITEM, ResourceLocation.parse("werewolves:raw_food"));

    private RawFoodGameTests() {
    }

    private static ItemStack item(String id) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
        if (stack.isEmpty()) {
            throw new IllegalStateException("Missing item " + id);
        }
        return stack;
    }

    /**
     * Eats {@code food} as a player does: the start-eating event first (where Werewolves refuses food outside {@code werewolves:werewolf_food}), then
     * finishUsingItem and the use-finish event. False when the start was refused (nothing eaten).
     */
    private static boolean eat(ServerPlayer p, ItemStack food) {
        p.setItemInHand(InteractionHand.MAIN_HAND, food);
        if (EventHooks.onItemUseStart(p, food, InteractionHand.MAIN_HAND, food.getUseDuration(p)) < 0) {
            return false;
        }
        ItemStack copy = food.copy();
        EventHooks.onItemUseFinish(p, copy, 0, food.finishUsingItem(p.level(), p));
        return true;
    }

    private static void eatOrFail(GameTestHelper helper, ServerPlayer p, String id) {
        helper.assertTrue(eat(p, item(id)), "eating " + id + " was refused at its start");
    }

    /** The food level a werewolf at 0 food has after eating this. */
    private static int werewolfGain(GameTestHelper helper, String id) {
        ServerPlayer p = TestPlayers.create(helper);
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(WReference.WEREWOLF_FACTION, 1), "could not make a werewolf");
        p.getFoodData().setFoodLevel(0);
        p.getFoodData().setSaturation(0f);
        eatOrFail(helper, p, id);
        return p.getFoodData().getFoodLevel();
    }

    private static int scaled(GameTestHelper helper, String id) {
        ServerPlayer p = TestPlayers.create(helper);
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(WReference.WEREWOLF_FACTION, 1), "could not make a werewolf");
        FoodProperties food = item(id).getFoodProperties(p);
        helper.assertTrue(food != null, id + " is not edible");
        return (int) (food.nutrition() * p.getAttributeValue(ModAttributes.FOOD_GAIN));
    }

    private static ServerPlayer hybrid(GameTestHelper helper, Species s, int thirst) {
        ServerPlayer p = TestPlayers.createDuelist(helper);
        // a hybrid type is in the Werewolves faction, so Werewolves' own food check runs on what it eats, as in the game
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(WReference.WEREWOLF_FACTION, 1), "could not put the hybrid in the werewolf faction");
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().species(s).turnedAt(1).thirst(thirst).build());
        return p;
    }

    private static int hybridGain(GameTestHelper helper, Species s, int thirst, String id) {
        ServerPlayer p = hybrid(helper, s, thirst);
        eatOrFail(helper, p, id);
        return BloodlineAccess.get(p).thirst() - thirst;
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aWerewolfLikeGetsDoubleFoodFromTensuraRawMeatAndCreateOrgans(GameTestHelper helper) {
        for (String id : TENSURA_RAW) {
            int gain = werewolfGain(helper, id);
            helper.assertTrue(gain == Math.min(20, 2 * scaled(helper, id)) && gain > 0, id + " fed a werewolf " + gain + ", raw is twice " + scaled(helper, id));
        }
        for (String organ : CREATE_ORGANS) {
            String id = "create_vampirism:" + organ;
            int gain = werewolfGain(helper, id);
            helper.assertTrue(gain == Math.min(20, 2 * scaled(helper, id)) && gain > 0, id + " fed a werewolf " + gain + ", raw is twice " + scaled(helper, id));
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void cookedTensuraMeatIsNotRaw(GameTestHelper helper) {
        String cooked = "tensura:cooked_armorsaurus_meat";
        helper.assertTrue(!item(cooked).is(WEREWOLF_RAW), cooked + " counts as raw for Werewolves");
        int gain = werewolfGain(helper, cooked);
        helper.assertTrue(gain <= scaled(helper, cooked), cooked + " fed a werewolf " + gain + ", more than its normal " + scaled(helper, cooked));
        ServerPlayer h = hybrid(helper, Species.HYBRID, 5);
        // refused or eaten, cooked meat gives no blood
        eat(h, item(cooked));
        helper.assertTrue(BloodlineAccess.get(h).thirst() == 5, "cooked meat gave a hybrid blood");
        helper.succeed();
    }

    /** The other mods' raw meats in {@code #c:rawmeats}, then one raw fish of each mod: what a werewolf can be handed in the pack. */
    private static final List<String> OTHER_RAW = List.of("alexscaves:vesper_wing", "deep_aether:raw_quail", "born_in_chaos_v1:monster_flesh",
            "cataclysm:amethyst_crab_meat");
    private static final List<String> RAW_FISH = List.of("minecraft:cod", "tensura:raw_megalodon_meat", "alexscaves:radgill", "deep_aether:raw_aerglow_fish",
            "deeperdarker:angler_fish", "alexsmobs:cosmic_cod");

    /**
     * Owner 2026-12-17: every other mod's raw meat and raw fish feeds a werewolf as raw food. A werewolf really eats each one (refused at the start: a
     * failure); an id whose mod is not loaded is skipped, but the loaded ones must be at least vanilla's and Tensura's fish.
     */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aWerewolfEatsEveryLoadedModsRawMeatAndRawFishAsRaw(GameTestHelper helper) {
        int eaten = 0;
        for (String id : java.util.stream.Stream.concat(OTHER_RAW.stream(), RAW_FISH.stream()).toList()) {
            if (!net.neoforged.fml.ModList.get().isLoaded(ResourceLocation.parse(id).getNamespace()) && !id.startsWith("minecraft:")) {
                continue;
            }
            helper.assertTrue(item(id).is(WEREWOLF_RAW), id + " is not raw food for Werewolves");
            int gain = werewolfGain(helper, id);
            helper.assertTrue(gain == Math.min(20, 2 * scaled(helper, id)) && gain > 0, id + " fed a werewolf " + gain + ", raw is twice " + scaled(helper, id));
            eaten++;
        }
        helper.assertTrue(eaten >= 2, "only " + eaten + " raw foods were loaded to eat");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void createOrgansFillAHybridTypesBlood(GameTestHelper helper) {
        for (Species s : HYBRIDS) {
            for (String organ : CREATE_ORGANS) {
                int want = organ.endsWith("liver") ? 3 : 1;
                int gain = hybridGain(helper, s, 5, "create_vampirism:" + organ);
                helper.assertTrue(gain == want, s + " ate create_vampirism:" + organ + ": blood +" + gain + ", expected +" + want);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void armsLegsAndCutMeatStayInedible(GameTestHelper helper) {
        for (String id : List.of("arm", "leg", "cut_meat", "compressed_cut_meat", "processed_cut_meat", "bloody_mass")) {
            helper.assertTrue(item("create_vampirism:" + id).getFoodProperties(null) == null, "create_vampirism:" + id + " became food");
        }
        helper.succeed();
    }

    /** Owner 2026-12-17: a heart gives a hybrid type the blood it gives a vampire, capped at a full bar. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHeartGivesAHybridTypeWhatItGivesAVampire(GameTestHelper helper) {
        for (String heart : List.of("vampirism:human_heart", "vampirism:weak_human_heart")) {
            ServerPlayer vampire = TestPlayers.create(helper);
            helper.assertTrue(VampirismAPI.factionPlayerHandler(vampire).setFactionAndLevel(VReference.VAMPIRE_FACTION, 1), "could not make a vampire");
            var stats = VampirismAPI.vampirePlayer(vampire).getBloodStats();
            helper.assertTrue(VampirismAPI.vampirePlayer(vampire).useBlood(stats.getBloodLevel(), true) && stats.getBloodLevel() == 0, "could not empty the vampire");
            eatOrFail(helper, vampire, heart);
            int vampireGain = stats.getBloodLevel();
            helper.assertTrue(vampireGain > 0, "a vampire got no blood from " + heart);
            for (Species s : HYBRIDS) {
                int gain = hybridGain(helper, s, 0, heart);
                helper.assertTrue(gain == vampireGain, s + " got " + gain + " blood from " + heart + ", a vampire " + vampireGain);
            }
            helper.assertTrue(hybridGain(helper, Species.HYBRID, 15, heart) == 5, heart + " filled a hybrid past a full bar");
        }
        helper.succeed();
    }
}
