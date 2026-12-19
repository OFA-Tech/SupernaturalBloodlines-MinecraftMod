package net.ofatech.supernaturalbloodlines.compat.bloodaddons;

import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.werewolves.api.WReference;
import io.github.manasmods.tensura.storage.TensuraStorages;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;

/**
 * Pack food audit, owner 2026-12-19: Tensura's no-food lock gives a hybrid type no free blood; werewolf-likes eat Tensura's evolution bloods, the pack's raw
 * shellfish and lionfish (raw) and cooked fish and legs (normal). Every item is eaten through the start-eating step. Registered with Werewolves and Tensura and
 * the species part; ids of mods not in the set are skipped.
 */
@PrefixGameTestTemplate(false)
public final class PackFoodGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final TagKey<Item> RAW = TagKey.create(Registries.ITEM, ResourceLocation.parse("werewolves:raw_food"));
    private static final List<TagKey<Item>> NEVER_COOKED = List.of(RAW, TagKey.create(Registries.ITEM, ResourceLocation.parse("c:rawmeats")),
            TagKey.create(Registries.ITEM, ResourceLocation.parse("werewolves:raw_fish")),
            TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(NS, "raw_meats")),
            TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(NS, "livers")));

    private PackFoodGameTests() {
    }

    private static boolean loaded(String id) {
        return ModList.get().isLoaded(ResourceLocation.parse(id).getNamespace());
    }

    private static ItemStack item(String id) {
        ItemStack s = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
        if (s.isEmpty()) {
            throw new IllegalStateException("Missing item " + id);
        }
        return s;
    }

    /** Eats as a player does; false when the start-eating step refused it. */
    private static boolean eat(ServerPlayer p, ItemStack food) {
        p.setItemInHand(InteractionHand.MAIN_HAND, food);
        if (EventHooks.onItemUseStart(p, food, InteractionHand.MAIN_HAND, food.getUseDuration(p)) < 0) {
            return false;
        }
        ItemStack copy = food.copy();
        EventHooks.onItemUseFinish(p, copy, 0, food.finishUsingItem(p.level(), p));
        return true;
    }

    private static ServerPlayer werewolf(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(WReference.WEREWOLF_FACTION, 1), "could not make a werewolf");
        p.getFoodData().setFoodLevel(0);
        p.getFoodData().setSaturation(0f);
        return p;
    }

    private static int nutrition(ServerPlayer p, String id) {
        var food = item(id).getFoodProperties(p);
        return food == null ? -1 : (int) (food.nutrition() * p.getAttributeValue(de.teamlapen.werewolves.core.ModAttributes.FOOD_GAIN));
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHybridTypeOnATensuraNoFoodFormGetsNoFreeBlood(GameTestHelper helper) {
        for (Species s : new Species[] {Species.HYBRID, Species.TRIBRID}) {
            ServerPlayer p = TestPlayers.createDuelist(helper);
            BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().species(s).turnedAt(1).thirst(5).build());
            var tick = new net.neoforged.neoforge.event.tick.PlayerTickEvent.Post(p);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(tick); // the mirror writes the food bar from the blood first
            helper.assertTrue(p.getFoodData().getFoodLevel() == 5, "control: the mirror did not set " + s + "'s food bar to its blood");
            TensuraStorages.getExistenceFrom(p).setSpiritualForm(true);
            for (int i = 0; i < 40; i++) {
                p.causeFoodExhaustion(4.0F); // Tensura's lock raises the food level to 18 here
                helper.assertTrue(i > 0 || p.getFoodData().getFoodLevel() == 18, "control: Tensura's food lock did not raise the food bar: " + p.getFoodData().getFoodLevel());
                net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.tick.PlayerTickEvent.Post(p));
            }
            int thirst = BloodlineAccess.get(p).thirst();
            helper.assertTrue(thirst <= 5, s + " in spiritual form got blood from Tensura's food lock: thirst " + thirst);
            helper.assertTrue(p.getFoodData().getFoodLevel() == thirst, s + "'s food bar " + p.getFoodData().getFoodLevel() + " does not mirror its blood " + thirst);
            TensuraStorages.getExistenceFrom(p).setSpiritualForm(false);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aWerewolfEatsTensurasEvolutionBloodsAndKeepsTheirEffects(GameTestHelper helper) {
        for (String id : List.of("tensura:zane_blood", "tensura:royal_blood")) {
            ServerPlayer p = werewolf(helper);
            // Werewolves' eat hook: food outside werewolf_food gets "taste not right" and is zeroed; these are 0/0 blood, kept as normal food
            helper.assertTrue(item(id).is(de.teamlapen.werewolves.core.ModTags.Items.WEREWOLF_FOOD) && item(id).getFoodProperties(p) != null,
                    id + " is not food Werewolves lets a werewolf eat");
            helper.assertTrue(eat(p, item(id)), "a werewolf was refused " + id);
            helper.assertTrue(!item(id).is(RAW), id + " counts as raw");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aWerewolfEatsThePacksRawShellfishAndLionfishAsRaw(GameTestHelper helper) {
        int eaten = 0;
        for (String id : List.of("seadwellers:mussel", "seadwellers:salmon_roe", "cataclysm:lionfish")) {
            if (!loaded(id)) {
                continue;
            }
            ServerPlayer p = werewolf(helper);
            helper.assertTrue(item(id).is(RAW), id + " is not raw food for Werewolves");
            int normal = nutrition(p, id);
            helper.assertTrue(eat(p, item(id)), "a werewolf was refused " + id);
            helper.assertTrue(p.getFoodData().getFoodLevel() == Math.min(20, 2 * normal), id + " fed " + p.getFoodData().getFoodLevel() + ", raw is twice " + normal);
            eaten++;
        }
        helper.assertTrue(eaten > 0 || !loaded("seadwellers:x") && !loaded("cataclysm:x"), "no raw shellfish was loaded");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aWerewolfEatsCookedFishAndTensurasCookedLegsAtNormalValue(GameTestHelper helper) {
        for (String id : List.of("tensura:cooked_giant_ant_leg", "tensura:cooked_knight_spider_leg", "tensura:cooked_megalodon_meat", "born_in_chaos_v1:smoked_fish",
                "seadwellers:boiled_crab")) {
            if (!loaded(id)) {
                continue;
            }
            for (TagKey<Item> tag : NEVER_COOKED) {
                helper.assertTrue(!item(id).is(tag), id + " is cooked but in " + tag.location());
            }
            ServerPlayer p = werewolf(helper);
            int normal = nutrition(p, id);
            helper.assertTrue(eat(p, item(id)), "a werewolf was refused " + id);
            helper.assertTrue(p.getFoodData().getFoodLevel() == Math.min(20, normal), id + " fed " + p.getFoodData().getFoodLevel() + ", normal is " + normal);
        }
        helper.succeed();
    }
}
