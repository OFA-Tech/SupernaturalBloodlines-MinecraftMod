package net.ofatech.supernaturalbloodlines.parts.artifacts.gametest;

import com.lukeolafp.relativeblocks.blocks.RelativePlacement;
import com.lukeolafp.relativeblocks.blocks.RelativePlacement.SizeClass;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/**
 * Which of our blocks Olaf's Relatively Placed Blocks lets share a space. Links that mod, so the artifacts part registers this class only when it is
 * loaded. Blocks of a part or mod that is off are not registered and are skipped; the first test of each group names the one that must be there.
 */
@PrefixGameTestTemplate(false)
public final class OrpbSharingGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private OrpbSharingGameTests() {
    }

    private static List<BlockState> present(String... ids) {
        List<BlockState> out = new ArrayList<>();
        for (String id : ids) {
            BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(id)).ifPresent(b -> {
                out.add(b.defaultBlockState());
                if (b instanceof CropBlock crop) {
                    out.add(crop.getStateForAge(crop.getMaxAge()));
                }
            });
        }
        return out;
    }

    private static String describe(BlockState s) {
        return s + " is " + RelativePlacement.classify(s);
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void ourCropsAndGarlicNeverShare(GameTestHelper helper) {
        helper.assertTrue(RelativePlacement.classify(Blocks.POPPY.defaultBlockState()) != SizeClass.INELIGIBLE, "control: a poppy must be able to share");
        List<BlockState> crops = present(NS + ":vervain", NS + ":yellow_wolfsbane", NS + ":northern_blue_wolfsbane", "enchanted:garlic");
        helper.assertTrue(crops.stream().anyMatch(s -> BuiltInRegistries.BLOCK.getKey(s.getBlock()).equals(ResourceLocation.parse(NS + ":vervain"))), "no vervain registered");
        for (BlockState s : crops) {
            helper.assertTrue(RelativePlacement.classify(s) == SizeClass.INELIGIBLE, "a crop would share a space: " + describe(s));
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void ritualBlocksStayOut(GameTestHelper helper) {
        List<BlockState> ritual = present(NS + ":mountain_ash_line", NS + ":mountain_ash_sapling", NS + ":cocoon", NS + ":blood_stone", NS + ":condensed_magicule",
                "enchanted:gold_chalk");
        helper.assertTrue(ritual.stream().anyMatch(s -> BuiltInRegistries.BLOCK.getKey(s.getBlock()).equals(ResourceLocation.parse(NS + ":mountain_ash_line"))),
                "no mountain ash line registered");
        for (BlockState s : ritual) {
            helper.assertTrue(RelativePlacement.classify(s) == SizeClass.INELIGIBLE, "a ritual or altar block would share a space: " + describe(s));
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void wolfLichenMayShare(GameTestHelper helper) {
        for (BlockState s : present(NS + ":wolf_lichen")) {
            helper.assertTrue(RelativePlacement.classify(s) != SizeClass.INELIGIBLE, "the lichen is kept out: " + describe(s));
        }
        helper.succeed();
    }
}
