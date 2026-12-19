package net.ofatech.supernaturalbloodlines.parts.artifacts.gametest;

import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.werewolves.api.WReference;
import de.teamlapen.werewolves.core.ModEffects;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.artifacts.werewolves.WolfsbaneStrains;
import net.ofatech.supernaturalbloodlines.parts.artifacts.werewolves.WolfsbaneStrains.Strain;

/**
 * Item 9 (owner 2026-12-19): our three strains count as any wolfsbane (the pouch, Werewolves' recipes, the rites through {@code wolfsbane/any}), sit in the
 * shared crop and seed tags, and bring Werewolves' own wolfsbane effect along with their own. Links Werewolves; registered with the other wolfsbane tests.
 */
@PrefixGameTestTemplate(false)
public final class AnyWolfsbaneGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final TagKey<Item> COMMON = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(NS, "wolfsbane/common"));

    private AnyWolfsbaneGameTests() {
    }

    private static List<Item> plants() {
        return List.of(WolfsbaneStrains.YELLOW_PLANT.get(), WolfsbaneStrains.NORTHERN_BLUE_PLANT.get(), WolfsbaneStrains.LICHEN.get());
    }

    private static ServerPlayer werewolf(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createMortal(helper);
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(WReference.WEREWOLF_FACTION, 1), "could not make a werewolf");
        return p;
    }

    private static ItemStack craft(GameTestHelper helper, int w, int h, ItemStack... grid) {
        var input = CraftingInput.of(w, h, List.of(grid));
        return helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .map(r -> r.value().assemble(input, helper.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void ourStrainsAreAnyWolfsbaneButNotTheCommonOneAndSitInTheSharedTags(GameTestHelper helper) {
        for (Item plant : plants()) {
            ItemStack s = new ItemStack(plant);
            helper.assertTrue(s.is(WolfsbaneStrains.ANY_TAG), plant + " is not any wolfsbane");
            helper.assertTrue(!s.is(COMMON), plant + " became the common strain");
            helper.assertTrue(WolfsbaneStrains.strainOfPlant(s) != Strain.COMMON, plant + " lost its own strain");
        }
        helper.assertTrue(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("werewolves:wolfsbane"))).is(WolfsbaneStrains.ANY_TAG), "Werewolves' flower is not any wolfsbane");
        for (Item seeds : List.of(WolfsbaneStrains.YELLOW_SEEDS.get(), WolfsbaneStrains.NORTHERN_BLUE_SEEDS.get())) {
            helper.assertTrue(new ItemStack(seeds).is(Tags.Items.SEEDS), seeds + " is not in c:seeds");
        }
        for (Item crop : List.of(WolfsbaneStrains.YELLOW_PLANT.get(), WolfsbaneStrains.NORTHERN_BLUE_PLANT.get())) {
            helper.assertTrue(new ItemStack(crop).is(Tags.Items.CROPS), crop + " is not in c:crops");
        }
        helper.assertTrue(WolfsbaneStrains.YELLOW_CROP.get().defaultBlockState().is(BlockTags.CROPS)
                && WolfsbaneStrains.NORTHERN_BLUE_CROP.get().defaultBlockState().is(BlockTags.CROPS), "our crop blocks are not in minecraft:crops");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void thePouchAndWerewolvesRecipesTakeEachOfOurStrains(GameTestHelper helper) {
        Item finder = BuiltInRegistries.ITEM.get(ResourceLocation.parse("werewolves:wolfsbane_finder"));
        Item silver = BuiltInRegistries.ITEM.get(ResourceLocation.parse("werewolves:silver_ingot"));
        for (Item plant : plants()) {
            ItemStack pouch = craft(helper, 2, 1, new ItemStack(Items.PAPER), new ItemStack(plant));
            helper.assertTrue(pouch.is(WolfsbaneStrains.WOLFSBANE_POUCH.get()), "paper and " + plant + " made " + pouch);
            ItemStack s = new ItemStack(silver);
            ItemStack made = craft(helper, 3, 3, s, s, s, s, new ItemStack(plant), s,
                    new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.REDSTONE), new ItemStack(Items.OAK_PLANKS));
            helper.assertTrue(made.is(finder), "the wolfsbane finder does not take " + plant + ": " + made);
        }
        // Werewolves' own recipe is untouched
        ItemStack s = new ItemStack(silver);
        helper.assertTrue(craft(helper, 3, 3, s, s, s, s, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("werewolves:wolfsbane"))), s,
                new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.REDSTONE), new ItemStack(Items.OAK_PLANKS)).is(finder), "Werewolves' own finder recipe broke");
        helper.succeed();
    }

    /** Item 1: Enchanted's grown crop gives Werewolves' effect to a werewolf walking through it, the common strain to a hybrid mob; a young crop and a human get nothing. */
    @GameTest(template = "tall", templateNamespace = NS)
    public static void enchantedsGrownWolfsbaneActsLikeWerewolvesFlower(GameTestHelper helper) {
        var block = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse("enchanted:wolfsbane")).orElse(null);
        if (!(block instanceof net.minecraft.world.level.block.CropBlock crop)) {
            helper.succeed(); // Enchanted is not in this set
            return;
        }
        helper.getLevel().getServer().getWorldData().setDifficulty(net.minecraft.world.Difficulty.NORMAL);
        BlockPos grown = new BlockPos(1, 2, 1);
        BlockPos young = new BlockPos(3, 2, 1);
        helper.setBlock(grown.below(), net.minecraft.world.level.block.Blocks.FARMLAND);
        helper.setBlock(young.below(), net.minecraft.world.level.block.Blocks.FARMLAND);
        helper.setBlock(grown, crop.getStateForAge(crop.getMaxAge()));
        helper.setBlock(young, crop.getStateForAge(0));
        java.util.function.BiConsumer<net.minecraft.world.entity.LivingEntity, BlockPos> walk = (who, at) -> {
            var abs = helper.absolutePos(at);
            who.setPos(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5);
            who.tickCount = 20;
            NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.tick.EntityTickEvent.Post(who));
        };
        ServerPlayer wolf = werewolf(helper);
        walk.accept(wolf, young);
        helper.assertTrue(!wolf.hasEffect(ModEffects.WOLFSBANE), "a young crop gave wolfsbane");
        walk.accept(wolf, grown);
        helper.assertTrue(wolf.hasEffect(ModEffects.WOLFSBANE), "the grown crop gave a werewolf no wolfsbane");
        ServerPlayer human = TestPlayers.createMortal(helper);
        walk.accept(human, grown);
        helper.assertTrue(!human.hasEffect(ModEffects.WOLFSBANE), "the grown crop gave a human wolfsbane");
        if (net.ofatech.supernaturalbloodlines.core.EnabledParts.isEnabled(net.ofatech.supernaturalbloodlines.core.Part.SPECIES.configKey())) {
            var hybrid = helper.spawnWithNoFreeWill(net.ofatech.supernaturalbloodlines.parts.species.npc.HybridMobs.HYBRID_MOB.get(), young);
            walk.accept(hybrid, grown);
            helper.assertTrue(hybrid.hasEffect(net.minecraft.world.effect.MobEffects.WEAKNESS) && hybrid.hasEffect(net.minecraft.world.effect.MobEffects.CONFUSION),
                    "the grown crop gave a hybrid no common wolfsbane: " + hybrid.getActiveEffects());
        }
        helper.succeed();
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void eachStrainAlsoGivesWerewolvesEffectByEatingAPotionOrACoatedHitAndItsAshCuresBoth(GameTestHelper helper) {
        for (Strain strain : new Strain[] {Strain.YELLOW, Strain.NORTHERN_BLUE, Strain.LICHEN}) {
            Item plant = plants().get(strain.ordinal() - 1);
            // eating
            ServerPlayer eater = werewolf(helper);
            ItemStack food = new ItemStack(plant);
            NeoForge.EVENT_BUS.post(new LivingEntityUseItemEvent.Finish(eater, food, 0, food));
            MobEffectInstance own = eater.getEffect(strain.effect());
            MobEffectInstance ww = eater.getEffect(ModEffects.WOLFSBANE);
            helper.assertTrue(own != null && ww != null && ww.getDuration() == own.getDuration(), strain + " eaten: own " + own + ", Werewolves' " + ww);
            // the ash cures both
            ItemStack ash = new ItemStack(strain.ash());
            eater.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ash);
            NeoForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickItem(eater, net.minecraft.world.InteractionHand.MAIN_HAND));
            NeoForge.EVENT_BUS.post(new LivingEntityUseItemEvent.Finish(eater, ash, 0, ash));
            helper.assertTrue(!eater.hasEffect(strain.effect()) && !eater.hasEffect(ModEffects.WOLFSBANE), strain + "'s ash left " + eater.getActiveEffects());
            // a potion
            ServerPlayer drinker = werewolf(helper);
            var potion = strain == Strain.YELLOW ? WolfsbaneStrains.YELLOW_POTION : strain == Strain.NORTHERN_BLUE ? WolfsbaneStrains.NORTHERN_BLUE_POTION : WolfsbaneStrains.LICHEN_POTION;
            new PotionContents(potion).forEachEffect(drinker::addEffect);
            helper.assertTrue(drinker.hasEffect(strain.effect()) && drinker.hasEffect(ModEffects.WOLFSBANE), strain + " potion: " + drinker.getActiveEffects());
            // a coated hit
            ServerPlayer hit = werewolf(helper);
            var anvil = new AnvilUpdateEvent(new ItemStack(Items.IRON_SWORD), new ItemStack(plant), "", 0, TestPlayers.create(helper));
            NeoForge.EVENT_BUS.post(anvil);
            Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 2, 1));
            zombie.setItemSlot(EquipmentSlot.MAINHAND, anvil.getOutput());
            hit.setPos(zombie.getX() + 0.5, zombie.getY(), zombie.getZ());
            zombie.doHurtTarget(hit);
            helper.assertTrue(hit.hasEffect(strain.effect()) && hit.hasEffect(ModEffects.WOLFSBANE), strain + " coated hit: " + hit.getActiveEffects());
            zombie.discard();
        }
        // a human eats ours and gets neither
        ServerPlayer human = TestPlayers.createMortal(helper);
        ItemStack food = new ItemStack(WolfsbaneStrains.YELLOW_PLANT.get());
        NeoForge.EVENT_BUS.post(new LivingEntityUseItemEvent.Finish(human, food, 0, food));
        helper.assertTrue(!human.hasEffect(ModEffects.WOLFSBANE) && !human.hasEffect(WolfsbaneStrains.YELLOW_EFFECT), "a human took wolfsbane");
        helper.succeed();
    }
}
