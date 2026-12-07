package net.ofatech.supernaturalbloodlines.parts.evolutionrites.gametest;

import static net.ofatech.supernaturalbloodlines.parts.evolutionrites.gametest.EvoTestSupport.atNight;
import static net.ofatech.supernaturalbloodlines.parts.evolutionrites.gametest.EvoTestSupport.onTheCircle;
import static net.ofatech.supernaturalbloodlines.parts.evolutionrites.gametest.EvoTestSupport.performer;
import static net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.gametest.RiteTestSupport.clearDropped;
import static net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.gametest.RiteTestSupport.dropped;
import static net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.gametest.RiteTestSupport.remove;
import static net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.gametest.RiteTestSupport.start;

import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.compat.silver.SilverTestTag;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.gametest.RecordingPlayer;
import net.ofatech.supernaturalbloodlines.parts.evolutionrites.mastery.MasteryChoice;
import net.ofatech.supernaturalbloodlines.parts.evolutionrites.rite.MasteryRiteFactory;

/**
 * Owner rule (2026-12-07): the Mastery rite counts its offering by the item ids its file names, so an item of that item's tag (rite_item_tags) must count as the
 * kind. The stand-ins are a name tag and a saddle that no tag names; they count only while a test puts them in the tags of the nether star and the netherite ingot.
 */
@PrefixGameTestTemplate(false)
public final class MasteryTagGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final double EP = 5_000_000;

    private MasteryTagGameTests() {
    }

    private static List<ItemStack> offering() {
        return List.of(new ItemStack(Items.NAME_TAG, 5), new ItemStack(Items.SADDLE, 5));
    }

    private static void work(GameTestHelper helper, RecordingPlayer caster) {
        atNight(helper, true, () -> start(helper, "mastery_unique", caster, offering()));
    }

    private static void clean(GameTestHelper helper, RecordingPlayer... ps) {
        clearDropped(helper);
        EvoTestSupport.clearLying(helper);
        for (RecordingPlayer p : ps) {
            MasteryChoice.clear(p);
            MasteryChoice.setLast(p, -1);
            remove(helper, p);
            BloodlineAccess.set(p, BloodlineState.NONE);
        }
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void anItemOfTheKindsTagFillsTheOfferingAndAnItemOutsideItDoesNot(GameTestHelper helper) {
        if (EvoTestSupport.skipped(helper, "mastery_unique")) {
            return;
        }
        RecordingPlayer caster = performer(helper, Species.WITCH);
        RecordingPlayer target = onTheCircle(helper, true, EP);
        try {
            MasteryChoice.clear(target); // nothing chosen: refused for that, but only after the offering was taken and counted
            clearDropped(helper);
            EvoTestSupport.clearLying(helper);

            work(helper, caster);
            helper.assertTrue(caster.heard().equals(MasteryRiteFactory.SHORT_OFFERING), "items no tag names filled the offering: the performer heard " + caster.heard());
            clearDropped(helper);

            TagKey<Item> stars = Tags.Items.NETHER_STARS;
            TagKey<Item> ingots = Tags.Items.INGOTS_NETHERITE;
            try (SilverTestTag a = SilverTestTag.add(stars, Items.NAME_TAG); SilverTestTag b = SilverTestTag.add(ingots, Items.SADDLE)) {
                work(helper, caster);
                helper.assertTrue(target.received("supernaturalbloodlines.refusal.mastery.no_choice"),
                        "the offering of tag items was not counted: the target heard " + target.heard() + ", the performer " + caster.heard());
                helper.assertTrue(dropped(helper, "minecraft:name_tag") == 5 && dropped(helper, "minecraft:saddle") == 5,
                        "a refusal did not give the tag items back: " + dropped(helper, "minecraft:name_tag") + " and " + dropped(helper, "minecraft:saddle"));
            }
        } finally {
            clean(helper, caster, target);
        }
        helper.succeed();
    }
}
