package net.ofatech.supernaturalbloodlines.parts.species.gametest;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.hunter.PhoenixRules;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.gametest.RecordingPlayer;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesConfig;
import net.ofatech.supernaturalbloodlines.parts.species.phoenix.PhoenixRegistries;

import static net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.gametest.RiteTestSupport.*;

/** The two hunter rites (R827, R828): who forges the sword, who takes the lives, and that a refusal gives everything back. Needs Vampirism and Enchanted. */
@PrefixGameTestTemplate(false)
public final class PhoenixRiteGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private PhoenixRiteGameTests() {}

    private static List<ItemStack> forgeItems() {
        return List.of(new ItemStack(PhoenixRegistries.PHOENIX_STONE.get()), new ItemStack(Items.IRON_INGOT, 3), new ItemStack(Items.BLAZE_ROD),
                new ItemStack(Items.BLAZE_POWDER, 4));
    }

    private static List<ItemStack> livesItems() {
        return List.of(new ItemStack(PhoenixRegistries.PHOENIX_SOUL.get(), 8), new ItemStack(Items.TOTEM_OF_UNDYING),
                new ItemStack(item("supernaturalbloodlines:vervain_tea")));
    }

    private static RecordingPlayer hunter(GameTestHelper helper, int level) {
        RecordingPlayer p = RecordingPlayer.create(helper);
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(VReference.HUNTER_FACTION, level), "could not make a hunter");
        return p;
    }

    private static int swordsAbove(GameTestHelper helper) {
        int n = 0;
        for (ItemEntity i : helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(centre(helper)).inflate(2))) {
            if (i.getItem().is(PhoenixRegistries.PHOENIX_SWORD.get())) {
                n += i.getItem().getCount();
            }
        }
        return n;
    }

    private static void end(GameTestHelper helper, RecordingPlayer p) {
        remove(helper, p);
        VampirismAPI.factionPlayerHandler(p).leaveFaction(false);
        p.setData(PhoenixRegistries.EIGHT_LIVES, 0);
        SpeciesConfig.overridePhoenixSword(null);
        SpeciesConfig.overrideEightLives(null);
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHunterForgesThePhoenixSword(GameTestHelper helper) {
        helper.assertTrue(type(helper, "rite_of_the_phoenix_sword") != null && type(helper, "rite_of_the_phoenix_sword").getPower() == 25000, "the rite is missing or has the wrong power");
        helper.assertTrue(type(helper, "rite_of_the_phoenix_sword").getItems().size() == 4, "the rite has the wrong ingredients");
        RecordingPlayer p = hunter(helper, 1);
        place(helper, p);
        try {
            start(helper, "rite_of_the_phoenix_sword", p, forgeItems());
            helper.assertTrue(swordsAbove(helper) == 1, "swords above the circle: " + swordsAbove(helper));
            helper.assertTrue(dropped(helper, "minecraft:blaze_rod") == 0, "a good rite gave an ingredient back");
        } finally {
            clearDropped(helper);
            end(helper, p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aNonHunterCannotForgeItAndGetsTheIngredientsBack(GameTestHelper helper) {
        RecordingPlayer p = RecordingPlayer.create(helper);
        place(helper, p);
        try {
            start(helper, "rite_of_the_phoenix_sword", p, forgeItems());
            helper.assertTrue(swordsAbove(helper) == 0, "a sword was forged by a non-hunter");
            helper.assertTrue(p.receivedOnActionBar(PhoenixRules.NOT_HUNTER), "the caster was not told only a hunter can");
            helper.assertTrue(dropped(helper, "minecraft:blaze_rod") == 1, "the ingredients were not given back");
        } finally {
            clearDropped(helper);
            end(helper, p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theSwitchOffRefusesTheForge(GameTestHelper helper) {
        RecordingPlayer p = hunter(helper, 1);
        place(helper, p);
        SpeciesConfig.overridePhoenixSword(false);
        try {
            start(helper, "rite_of_the_phoenix_sword", p, forgeItems());
            helper.assertTrue(swordsAbove(helper) == 0, "a sword was forged with the switch off");
            helper.assertTrue(p.receivedOnActionBar(PhoenixRules.SWITCHED_OFF), "the caster was not told it is switched off");
        } finally {
            clearDropped(helper);
            end(helper, p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aLevelFiveHunterTakesEightLives(GameTestHelper helper) {
        // the rite's data file loads only with the artifacts part (its Vervain Tea)
        if (net.ofatech.supernaturalbloodlines.gametest.PartGate.skipUnlessOn(helper, "artifacts")) {
            return;
        }
        helper.assertTrue(type(helper, "rite_of_eight_lives") != null && type(helper, "rite_of_eight_lives").getPower() == 40000, "the rite is missing or has the wrong power");
        RecordingPlayer p = hunter(helper, 5);
        place(helper, p);
        try {
            start(helper, "rite_of_eight_lives", p, livesItems());
            helper.assertTrue(PhoenixRegistries.lives(p) == 8, "lives after the rite: " + PhoenixRegistries.lives(p));
            clearDropped(helper);
            start(helper, "rite_of_eight_lives", p, livesItems());
            helper.assertTrue(p.receivedOnActionBar(PhoenixRules.ALREADY), "a second set of lives was not refused");
            helper.assertTrue(dropped(helper, "minecraft:totem_of_undying") == 1, "the second rite did not give the ingredients back");
        } finally {
            clearDropped(helper);
            end(helper, p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aLowHunterAndANonHunterAreRefusedEightLives(GameTestHelper helper) {
        if (net.ofatech.supernaturalbloodlines.gametest.PartGate.skipUnlessOn(helper, "artifacts")) {
            return;
        }
        RecordingPlayer low = hunter(helper, 4);
        place(helper, low);
        try {
            start(helper, "rite_of_eight_lives", low, livesItems());
            helper.assertTrue(PhoenixRegistries.lives(low) == 0, "a level 4 hunter got lives");
            helper.assertTrue(low.receivedOnActionBar(PhoenixRules.TOO_LOW), "the hunter was not told the level");
            helper.assertTrue(dropped(helper, "minecraft:totem_of_undying") == 1, "the ingredients were not given back");
        } finally {
            clearDropped(helper);
            end(helper, low);
        }
        RecordingPlayer plain = RecordingPlayer.create(helper);
        place(helper, plain);
        try {
            start(helper, "rite_of_eight_lives", plain, livesItems());
            helper.assertTrue(PhoenixRegistries.lives(plain) == 0, "a non-hunter got lives");
        } finally {
            clearDropped(helper);
            end(helper, plain);
        }
        helper.succeed();
    }
}
