package net.ofatech.supernaturalbloodlines.parts.raceforms.gametest;

import io.github.manasmods.manascore.race.api.RaceAPI;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.core.raceform.FamilyTable;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.core.raceform.FormRules.Switch;
import net.ofatech.supernaturalbloodlines.core.raceform.FormState;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.raceforms.FamilyTables;
import net.ofatech.supernaturalbloodlines.parts.raceforms.FormService;
import net.ofatech.supernaturalbloodlines.parts.raceforms.catches.CarvedBodyCatch;
import net.ofatech.supernaturalbloodlines.shared.raceform.RaceFormSaved;

/** The Carved Body: tied to the nearest log, lost when the log goes, never lost to an unloaded chunk, never restored by a new log. */
@PrefixGameTestTemplate(false)
public final class CarvedBodyGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    /** The slime stands for a plant (the real ones are Horizons'): a Carved Body family. */
    private static final String CARVED = "{\"families\":{\"p\":{\"look\":\"pieces\",\"route\":{\"kind\":\"rite\",\"rite\":\"carved_body\"}}},\"races\":{\"tensura:slime\":\"p\"}}";

    private CarvedBodyGameTests() {
    }

    private static FamilyTable table() {
        FamilyTable saved = FamilyTables.current();
        FamilyTables.set(FamilyTable.parse(List.of(new FamilyTable.Source("test", CARVED)), "{}"));
        return saved;
    }

    private static ServerPlayer plant(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        RaceAPI.getRaceFrom(p).setRace(ResourceLocation.parse("tensura:slime"), false);
        FormService.refresh(p);
        return p;
    }

    private static BlockPos at(GameTestHelper helper, int x, int y, int z) {
        return helper.absolutePos(new BlockPos(x, y, z));
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void carvedBodyTiesToTheNearestLog(GameTestHelper helper) {
        FamilyTable saved = table();
        try {
            ServerLevel level = helper.getLevel();
            BlockPos centre = at(helper, 1, 1, 1);
            level.setBlockAndUpdate(at(helper, 1, 2, 4), Blocks.OAK_LOG.defaultBlockState());
            level.setBlockAndUpdate(at(helper, 3, 2, 1), Blocks.BIRCH_LOG.defaultBlockState());
            ServerPlayer p = plant(helper);
            helper.assertTrue(CarvedBodyCatch.tie(p, level, centre), "no log was found within six blocks");
            FormState.Anchor a = FormService.state(p).anchor().orElseThrow();
            helper.assertTrue(a.x() == at(helper, 3, 2, 1).getX() && a.y() == at(helper, 3, 2, 1).getY() && a.z() == at(helper, 3, 2, 1).getZ(), "tied to " + a + ", not the nearer log");
            level.setBlockAndUpdate(at(helper, 1, 2, 4), Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(at(helper, 3, 2, 1), Blocks.AIR.defaultBlockState());
        } finally {
            FamilyTables.set(saved);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void noLogMeansNoBody(GameTestHelper helper) {
        FamilyTable saved = table();
        try {
            ServerPlayer p = plant(helper);
            helper.assertTrue(!CarvedBodyCatch.tie(p, helper.getLevel(), at(helper, 1, 1, 1)), "a body was tied to nothing");
            helper.assertTrue(FormService.state(p).anchor().isEmpty(), "an anchor was written");
        } finally {
            FamilyTables.set(saved);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void choppingTheTreeLosesTheBodyAndANewLogDoesNotRestoreIt(GameTestHelper helper) {
        FamilyTable saved = table();
        try {
            ServerLevel level = helper.getLevel();
            BlockPos log = at(helper, 2, 2, 1);
            level.setBlockAndUpdate(log, Blocks.OAK_LOG.defaultBlockState());
            ServerPlayer p = plant(helper);
            FormService.unlock(p, CarvedBodyCatch.ROUTE);
            helper.assertTrue(CarvedBodyCatch.tie(p, level, at(helper, 1, 1, 1)), "setup: no tie");
            helper.assertTrue(FormService.switchTo(p, Form.HUMAN) == Switch.OK, "setup: the switch was refused");
            CarvedBodyCatch.check(p);
            helper.assertTrue(FormService.view(p).form() == Form.HUMAN, "a standing tree lost the body");
            level.setBlockAndUpdate(log, Blocks.AIR.defaultBlockState());
            CarvedBodyCatch.check(p);
            helper.assertTrue(FormService.view(p).form() == Form.TRUE && FormService.state(p).current() == Form.TRUE, "the body survived the tree");
            helper.assertTrue(!FormService.state(p).humanUnlocked().contains(CarvedBodyCatch.ROUTE) && FormService.state(p).anchor().isEmpty(), "the unlock or the anchor stayed");
            level.setBlockAndUpdate(log, Blocks.OAK_LOG.defaultBlockState());
            CarvedBodyCatch.check(p);
            helper.assertTrue(!FormService.state(p).humanUnlocked().contains(CarvedBodyCatch.ROUTE), "a new log restored the body");
            helper.assertTrue(FormService.switchTo(p, Form.HUMAN) == Switch.LOCKED, "the lost body can be taken again");
            level.setBlockAndUpdate(log, Blocks.AIR.defaultBlockState());
        } finally {
            FamilyTables.set(saved);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void anUnloadedChunkKeepsTheBody(GameTestHelper helper) {
        FamilyTable saved = table();
        try {
            ServerPlayer p = plant(helper);
            FormService.unlock(p, CarvedBodyCatch.ROUTE);
            FormService.switchTo(p, Form.HUMAN);
            p.setData(RaceFormSaved.STATE, FormService.state(p).withAnchor(Optional.of(new FormState.Anchor("minecraft:overworld", 20_000_000, 70, 20_000_000))));
            helper.assertTrue(!helper.getLevel().hasChunkAt(new BlockPos(20_000_000, 70, 20_000_000)), "setup: the chunk is loaded");
            CarvedBodyCatch.check(p);
            helper.assertTrue(FormService.view(p).form() == Form.HUMAN && FormService.state(p).humanUnlocked().contains(CarvedBodyCatch.ROUTE), "an unloaded chunk cost the body");
            helper.assertTrue(FormService.state(p).anchor().isPresent(), "the anchor was dropped with the chunk unloaded");
        } finally {
            FamilyTables.set(saved);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void anAnchorInAMissingDimensionKeepsTheBody(GameTestHelper helper) {
        FamilyTable saved = table();
        try {
            ServerPlayer p = plant(helper);
            FormService.unlock(p, CarvedBodyCatch.ROUTE);
            FormService.switchTo(p, Form.HUMAN);
            p.setData(RaceFormSaved.STATE, FormService.state(p).withAnchor(Optional.of(new FormState.Anchor("nosuch:dimension", 0, 70, 0))));
            CarvedBodyCatch.check(p);
            helper.assertTrue(FormService.view(p).form() == Form.HUMAN, "a missing dimension cost the body");
        } finally {
            FamilyTables.set(saved);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theCocoonBlockExistsExactlyWithTheRitesPart(GameTestHelper helper) {
        boolean part = EnabledParts.isEnabled("enchantedTensura");
        boolean there = net.minecraft.core.registries.BuiltInRegistries.BLOCK.containsKey(ResourceLocation.fromNamespaceAndPath(NS, "cocoon"));
        helper.assertTrue(there == part, "the part is " + (part ? "on" : "off") + " and the cocoon block is " + (there ? "registered" : "absent")
                + (ModList.get().isLoaded("enchanted") ? "" : " (no Enchanted)"));
        helper.succeed();
    }
}
