package net.ofatech.supernaturalbloodlines.parts.enchantedtensura.gametest;

import io.github.manasmods.manascore.race.api.RaceAPI;
import io.github.manasmods.tensura.storage.TensuraStorages;
import java.util.List;
import net.favouriteless.enchanted.common.enchanted.circle_magic.RiteType;
import net.favouriteless.enchanted.common.init.EData;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.core.raceform.FamilyTable;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.core.raceform.FormRules.Switch;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.PartBlocks;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.rite.FormRiteFactory;
import net.ofatech.supernaturalbloodlines.parts.raceforms.FamilyTables;
import net.ofatech.supernaturalbloodlines.parts.raceforms.FormService;
import net.ofatech.supernaturalbloodlines.shared.supernatural.TaskSignals;

/** The Cocoon and Carved Body rites: the cocoon is set on the circle and opens the form at the end of a whole night; the carved body needs a log. */
@PrefixGameTestTemplate(false)
public final class CocoonGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    /** The slime stands for an insect and a plant (the real ones are Mysticism's and Horizons'). */
    private static final String TABLE = "{\"families\":{\"i\":{\"look\":\"pieces\",\"route\":{\"kind\":\"rite\",\"rite\":\"cocoon\"}}},\"races\":{\"tensura:slime\":\"i\"}}";
    private static final String PLANT = "{\"families\":{\"p\":{\"look\":\"pieces\",\"route\":{\"kind\":\"rite\",\"rite\":\"carved_body\"}}},\"races\":{\"tensura:slime\":\"p\"}}";

    private CocoonGameTests() {
    }

    private static boolean on() {
        return EnabledParts.isEnabled("raceForms");
    }

    private static BlockPos centre(GameTestHelper helper) {
        return helper.absolutePos(new BlockPos(1, 0, 1));
    }

    private static RecordingPlayer slime(GameTestHelper helper, double magicule) {
        ServerLevel level = helper.getLevel();
        RecordingPlayer p = RecordingPlayer.create(helper);
        p.setPos(Vec3.atBottomCenterOf(centre(helper)).add(0, 1, 0));
        level.addNewPlayer(p);
        RaceAPI.getRaceFrom(p).setRace(ResourceLocation.parse("tensura:slime"), false);
        FormService.refresh(p);
        TaskSignals.fire(p, "settle", 0);
        TensuraStorages.getExistenceFrom(p).setMagicule(magicule);
        return p;
    }

    private static void cast(GameTestHelper helper, String rite, RecordingPlayer caster) {
        RiteType type = helper.getLevel().registryAccess().registryOrThrow(EData.RITE_TYPES_REGISTRY).get(ResourceLocation.fromNamespaceAndPath(NS, "rite_of_" + rite));
        helper.assertTrue(type != null, "rite_of_" + rite + " is not loaded");
        type.create(helper.getLevel(), centre(helper), caster.getUUID(), List.of()).start();
    }

    private static void clear(GameTestHelper helper, RecordingPlayer p) {
        helper.getLevel().removePlayerImmediately(p, Entity.RemovalReason.DISCARDED);
        helper.getLevel().setBlockAndUpdate(centre(helper).above(), Blocks.AIR.defaultBlockState());
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void cocoonRitePlacesTheBlockAndOpensNothingYet(GameTestHelper helper) {
        if (!on()) {
            helper.succeed();
            return;
        }
        FamilyTable saved = FamilyTables.current();
        FamilyTables.set(FamilyTable.parse(List.of(new FamilyTable.Source("test", TABLE)), "{}"));
        RecordingPlayer p = slime(helper, 100_000);
        try {
            cast(helper, "cocoon", p);
            helper.assertTrue(helper.getLevel().getBlockState(centre(helper).above()).is(PartBlocks.COCOON.get()), "no cocoon on the circle");
            helper.assertTrue(FormService.state(p).humanUnlocked().isEmpty(), "the rite opened the form before the night");
            helper.assertTrue(TensuraStorages.getExistenceFrom(p).getMagicule() == 100_000 - 20_000, "the rite took " + (100_000 - TensuraStorages.getExistenceFrom(p).getMagicule()));
        } finally {
            clear(helper, p);
            FamilyTables.set(saved);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aBlockedCircleRefusesTheCocoonAndTakesNothing(GameTestHelper helper) {
        if (!on()) {
            helper.succeed();
            return;
        }
        FamilyTable saved = FamilyTables.current();
        FamilyTables.set(FamilyTable.parse(List.of(new FamilyTable.Source("test", TABLE)), "{}"));
        RecordingPlayer p = slime(helper, 100_000);
        try {
            helper.getLevel().setBlockAndUpdate(centre(helper).above(), Blocks.STONE.defaultBlockState());
            cast(helper, "cocoon", p);
            helper.assertTrue(p.refusedOnBothChannels(FormRiteFactory.NO_ROOM), "no room was not said: " + p.heard());
            helper.assertTrue(TensuraStorages.getExistenceFrom(p).getMagicule() == 100_000, "a refused cocoon took magicules");
        } finally {
            clear(helper, p);
            FamilyTables.set(saved);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void sleepingThroughTheNightUnlocksCocoonAndBeingWokenEarlyDoesNot(GameTestHelper helper) {
        if (!on()) {
            helper.succeed();
            return;
        }
        FamilyTable saved = FamilyTables.current();
        FamilyTables.set(FamilyTable.parse(List.of(new FamilyTable.Source("test", TABLE)), "{}"));
        RecordingPlayer p = slime(helper, 100_000);
        try {
            cast(helper, "cocoon", p);
            BlockPos cocoon = centre(helper).above();
            p.setSleepingPos(cocoon);
            NeoForge.EVENT_BUS.post(new PlayerWakeUpEvent(p, true, true));
            helper.assertTrue(FormService.state(p).humanUnlocked().isEmpty(), "being woken early opened the form");
            helper.assertTrue(helper.getLevel().getBlockState(cocoon).is(PartBlocks.COCOON.get()), "being woken early spent the cocoon");
            NeoForge.EVENT_BUS.post(new PlayerWakeUpEvent(p, false, true));
            helper.assertTrue(FormService.state(p).humanUnlocked().contains("rite:cocoon"), "a whole night did not open the form");
            helper.assertTrue(!helper.getLevel().getBlockState(cocoon).is(PartBlocks.COCOON.get()), "the cocoon was not spent");
            helper.assertTrue(FormService.switchTo(p, Form.HUMAN) == Switch.OK, "the opened form cannot be taken");
        } finally {
            clear(helper, p);
            FamilyTables.set(saved);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aNonInsectWakingInACocoonOpensNothing(GameTestHelper helper) {
        if (!on()) {
            helper.succeed();
            return;
        }
        RecordingPlayer p = slime(helper, 0);
        try {
            BlockPos cocoon = centre(helper).above();
            helper.getLevel().setBlockAndUpdate(cocoon, PartBlocks.COCOON.get().defaultBlockState());
            p.setSleepingPos(cocoon);
            NeoForge.EVENT_BUS.post(new PlayerWakeUpEvent(p, false, true));
            helper.assertTrue(FormService.state(p).humanUnlocked().isEmpty(), "a slime opened an insect's form");
            helper.assertTrue(helper.getLevel().getBlockState(cocoon).is(PartBlocks.COCOON.get()), "the cocoon was spent on a slime");
        } finally {
            clear(helper, p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void carvedBodyRiteNeedsALogAndTiesToIt(GameTestHelper helper) {
        if (!on()) {
            helper.succeed();
            return;
        }
        FamilyTable saved = FamilyTables.current();
        FamilyTables.set(FamilyTable.parse(List.of(new FamilyTable.Source("test", PLANT)), "{}"));
        RecordingPlayer p = slime(helper, 100_000);
        try {
            cast(helper, "carved_body", p);
            helper.assertTrue(p.refusedOnBothChannels(FormRiteFactory.NO_LOG), "no log was not said: " + p.heard());
            helper.assertTrue(FormService.state(p).humanUnlocked().isEmpty() && TensuraStorages.getExistenceFrom(p).getMagicule() == 100_000, "a refused rite changed something");
            BlockPos log = helper.absolutePos(new BlockPos(3, 1, 1));
            helper.getLevel().setBlockAndUpdate(log, Blocks.OAK_LOG.defaultBlockState());
            cast(helper, "carved_body", p);
            helper.assertTrue(FormService.state(p).humanUnlocked().contains("rite:carved_body") && FormService.state(p).anchor().isPresent(), "the rite did not tie the body");
            helper.getLevel().setBlockAndUpdate(log, Blocks.AIR.defaultBlockState());
        } finally {
            clear(helper, p);
            FamilyTables.set(saved);
        }
        helper.succeed();
    }
}
