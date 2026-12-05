package net.ofatech.supernaturalbloodlines.parts.enchantedtensura.gametest;

import io.github.manasmods.manascore.race.api.RaceAPI;
import io.github.manasmods.tensura.storage.TensuraStorages;
import io.github.manasmods.tensura.storage.ep.IExistence;
import java.util.List;
import net.favouriteless.enchanted.common.enchanted.circle_magic.RiteType;
import net.favouriteless.enchanted.common.enchanted.circle_magic.rites.Rite;
import net.favouriteless.enchanted.common.init.EData;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.core.raceform.FamilyTable;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.rite.FormRiteFactory;
import net.ofatech.supernaturalbloodlines.parts.raceforms.FamilyTables;
import net.ofatech.supernaturalbloodlines.parts.raceforms.FormService;
import net.ofatech.supernaturalbloodlines.shared.supernatural.TaskSignals;

/** The family rites: each opens the form of the family it serves, refuses the others with a reason, and takes magicule only on success. */
@PrefixGameTestTemplate(false)
public final class FormRiteGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private FormRiteGameTests() {
    }

    private static boolean on() {
        return EnabledParts.isEnabled("raceForms");
    }

    private static BlockPos centre(GameTestHelper helper) {
        return helper.absolutePos(new BlockPos(1, 1, 1));
    }

    private static RecordingPlayer caster(GameTestHelper helper, String race, double magicule) {
        ServerLevel level = helper.getLevel();
        RecordingPlayer p = RecordingPlayer.create(helper);
        p.setPos(Vec3.atBottomCenterOf(centre(helper)).add(0, 1, 0));
        level.addNewPlayer(p);
        RaceAPI.getRaceFrom(p).setRace(ResourceLocation.parse(race), false);
        FormService.refresh(p);
        TaskSignals.fire(p, "settle", 0);
        IExistence ex = TensuraStorages.getExistenceFrom(p);
        ex.setMagicule(magicule);
        helper.assertTrue(ex.getMagicule() == magicule, "could not give the caster " + magicule + " magicules: " + ex.getMagicule());
        return p;
    }

    private static void release(GameTestHelper helper, RecordingPlayer p) {
        helper.getLevel().removePlayerImmediately(p, Entity.RemovalReason.DISCARDED);
    }

    private static void cast(GameTestHelper helper, String rite, RecordingPlayer caster) {
        RiteType type = helper.getLevel().registryAccess().registryOrThrow(EData.RITE_TYPES_REGISTRY).get(ResourceLocation.fromNamespaceAndPath(NS, "rite_of_" + rite));
        helper.assertTrue(type != null, "rite_of_" + rite + " is not loaded");
        Rite r = type.create(helper.getLevel(), centre(helper), caster.getUUID(), List.of());
        r.start();
    }

    private static double magicule(RecordingPlayer p) {
        return TensuraStorages.getExistenceFrom(p).getMagicule();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void riteUnlocksTheFamilysForm(GameTestHelper helper) {
        if (!on()) {
            helper.succeed();
            return;
        }
        RecordingPlayer p = caster(helper, "tensura:slime", 50_000);
        try {
            cast(helper, "shed_skin", p);
            helper.assertTrue(FormService.state(p).humanUnlocked().contains("rite:shed_skin"), "the rite did not open the form: " + FormService.state(p).humanUnlocked());
            helper.assertTrue(FormService.switchTo(p, Form.HUMAN) == net.ofatech.supernaturalbloodlines.core.raceform.FormRules.Switch.OK, "the opened form cannot be taken");
        } finally {
            release(helper, p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void wrongFamilyIsRefusedAndNothingIsTaken(GameTestHelper helper) {
        if (!on()) {
            helper.succeed();
            return;
        }
        RecordingPlayer p = caster(helper, "tensura:orc", 100_000);
        try {
            cast(helper, "shed_skin", p);
            helper.assertTrue(p.refusedOnBothChannels(FormRiteFactory.WRONG_FAMILY), "the wrong family was not told why: " + p.heard());
            helper.assertTrue(FormService.state(p).humanUnlocked().isEmpty(), "a wrong rite opened a form: " + FormService.state(p).humanUnlocked());
            helper.assertTrue(magicule(p) == 100_000, "a refused rite took magicules: " + magicule(p));
        } finally {
            release(helper, p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void epIsTakenOnlyOnSuccess(GameTestHelper helper) {
        if (!on()) {
            helper.succeed();
            return;
        }
        RecordingPlayer p = caster(helper, "tensura:orc", 50_000);
        try {
            cast(helper, "feast", p);
            helper.assertTrue(magicule(p) == 50_000 - 15_000, "Feast should take 15000, left " + magicule(p));
        } finally {
            release(helper, p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void shortEpRefuses(GameTestHelper helper) {
        if (!on()) {
            helper.succeed();
            return;
        }
        RecordingPlayer p = caster(helper, "tensura:orc", 14_999);
        try {
            cast(helper, "feast", p);
            helper.assertTrue(p.refusedOnBothChannels(FormRiteFactory.SHORT_EP), "a short caster was not told: " + p.heard());
            helper.assertTrue(magicule(p) == 14_999 && FormService.state(p).humanUnlocked().isEmpty(), "a short caster paid or unlocked");
        } finally {
            release(helper, p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void namingFamilyMayCastSecondShapeAtDoubleCost(GameTestHelper helper) {
        if (!on()) {
            helper.succeed();
            return;
        }
        RecordingPlayer p = caster(helper, "tensura:goblin", 200_000);
        try {
            cast(helper, "feast", p);
            helper.assertTrue(p.refusedOnBothChannels(FormRiteFactory.NAMING), "a goblin casting Feast was not told it evolves: " + p.heard());
            cast(helper, "second_shape", p);
            helper.assertTrue(magicule(p) == 200_000 - 2 * 30_000, "the slow rite should cost double (60000), left " + magicule(p));
            helper.assertTrue(FormService.state(p).humanUnlocked().contains("rite:second_shape"), "the slow rite opened nothing");
        } finally {
            release(helper, p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void saintTierPaysDouble(GameTestHelper helper) {
        if (!on()) {
            helper.succeed();
            return;
        }
        FamilyTable saved = FamilyTables.current();
        FamilyTables.set(FamilyTable.parse(List.of(new FamilyTable.Source("test",
                "{\"families\":{\"o\":{\"look\":\"creature\",\"route\":{\"kind\":\"rite\",\"rite\":\"feast\"}}},\"races\":{\"tensura:orc\":{\"family\":\"o\",\"tier\":2}}}")), "{}"));
        RecordingPlayer p = caster(helper, "tensura:orc", 100_000);
        try {
            cast(helper, "feast", p);
            helper.assertTrue(magicule(p) == 100_000 - 30_000, "a saint should pay 30000, left " + magicule(p));
        } finally {
            release(helper, p);
            FamilyTables.set(saved);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void alreadyOpenRefuses(GameTestHelper helper) {
        if (!on()) {
            helper.succeed();
            return;
        }
        RecordingPlayer p = caster(helper, "tensura:orc", 100_000);
        try {
            cast(helper, "feast", p);
            double after = magicule(p);
            cast(helper, "feast", p);
            helper.assertTrue(p.refusedOnBothChannels(FormRiteFactory.ALREADY_OPEN), "a second cast was not refused: " + p.heard());
            helper.assertTrue(magicule(p) == after, "a second cast took magicules");
        } finally {
            release(helper, p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void anUnchangedRaceIsToldItHasNoForm(GameTestHelper helper) {
        if (!on()) {
            helper.succeed();
            return;
        }
        RecordingPlayer p = caster(helper, "tensura:elf", 100_000);
        try {
            cast(helper, "second_shape", p);
            helper.assertTrue(p.refusedOnBothChannels(FormRiteFactory.NO_FORM), "an elf was not told it has no form: " + p.heard());
            helper.assertTrue(magicule(p) == 100_000, "an elf paid");
        } finally {
            release(helper, p);
        }
        helper.succeed();
    }
}
