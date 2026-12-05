package net.ofatech.supernaturalbloodlines.parts.mimicry.gametest;

import io.github.manasmods.manascore.network.api.util.Changeable;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import java.util.Optional;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicBook;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicKey;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicState;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.mimicry.MimicService;
import net.ofatech.supernaturalbloodlines.parts.mimicry.MimicryConfig;
import net.ofatech.supernaturalbloodlines.parts.mimicry.PredatorKey;
import net.ofatech.supernaturalbloodlines.shared.mimicry.MimicSaved;
import net.ofatech.supernaturalbloodlines.shared.tensura.SkillOwners;

/** The key: Predator's mode 3 and Gluttony's mode 2 toggle the form, every other press is left to Tensura. */
@PrefixGameTestTemplate(false)
public final class PredatorKeyGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private PredatorKeyGameTests() {
    }

    private static MimicKey key(String text) {
        return MimicKey.parse(text).orElseThrow();
    }

    private static ServerPlayer holder(GameTestHelper helper, String skillId) {
        ServerPlayer p = TestPlayers.create(helper);
        var skill = SkillAPI.getSkillRegistry().get(ResourceLocation.parse(skillId));
        helper.assertTrue(skill != null && SkillOwners.grant(p, skill), skillId + " could not be granted");
        p.setData(MimicSaved.BOOK, MimicBook.NONE.withAbsorbed(key("minecraft:zombie"), 9).withAnalysed(key("minecraft:zombie"), 9));
        return p;
    }

    private static MimicState state(ServerPlayer p) {
        return p.getData(MimicSaved.STATE);
    }

    private static void remember(ServerPlayer p) {
        p.setData(MimicSaved.STATE, new MimicState(Optional.empty(), Optional.of(key("minecraft:zombie")), 0.0, 0L));
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void predatorModeThreeTakesTheLastForm(GameTestHelper helper) {
        ServerPlayer p = holder(helper, "tensura:predator");
        remember(p);
        helper.assertTrue(PredatorKey.handle(p, "tensura:predator", 3), "the press was not answered");
        helper.assertTrue(state(p).current().equals(Optional.of(key("minecraft:zombie"))), "the last form was not taken: " + state(p));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void predatorModeThreeReturnsWhileMimicking(GameTestHelper helper) {
        ServerPlayer p = holder(helper, "tensura:predator");
        remember(p);
        PredatorKey.handle(p, "tensura:predator", 3);
        helper.assertTrue(PredatorKey.handle(p, "tensura:predator", 3), "the second press was not answered");
        helper.assertTrue(state(p).current().isEmpty(), "the form was not ended: " + state(p));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void withNoLastFormThePressOpensThePanel(GameTestHelper helper) {
        ServerPlayer p = holder(helper, "tensura:predator");
        helper.assertTrue(MimicService.press(p) == MimicService.Press.OPEN, "a press with nothing to toggle did not ask for the panel");
        helper.assertTrue(PredatorKey.handle(p, "tensura:predator", 3) && state(p).current().isEmpty(), "the press took a form that is not there");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void gluttonyModeTwoDoesTheSame(GameTestHelper helper) {
        ServerPlayer p = holder(helper, "tensura:gluttony");
        remember(p);
        helper.assertTrue(PredatorKey.handle(p, "tensura:gluttony", 2), "Gluttony's press was not answered");
        helper.assertTrue(state(p).current().isPresent(), "Gluttony's press took no form");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void everyOtherPressIsLeftToTensura(GameTestHelper helper) {
        ServerPlayer p = holder(helper, "tensura:predator");
        remember(p);
        helper.assertTrue(!PredatorKey.handle(p, "tensura:predator", 0), "predation was taken");
        helper.assertTrue(!PredatorKey.handle(p, "tensura:predator", 1), "analysis was taken");
        helper.assertTrue(!PredatorKey.handle(p, "tensura:predator", 2), "stomach was taken");
        helper.assertTrue(!PredatorKey.handle(p, "tensura:predator", 4), "isolation was taken");
        helper.assertTrue(!PredatorKey.handle(p, "tensura:gluttony", 3), "isolation of Gluttony was taken");
        helper.assertTrue(!PredatorKey.handle(p, "tensura:great_sage", 3), "another skill's mode 3 was taken");
        helper.assertTrue(state(p).current().isEmpty(), "a press that is not ours took a form");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aPressDuringTheCooldownIsAnsweredAndRefused(GameTestHelper helper) {
        ServerPlayer p = holder(helper, "tensura:predator");
        p.setData(MimicSaved.STATE, new MimicState(Optional.empty(), Optional.of(key("minecraft:zombie")), 0.0, p.level().getGameTime()));
        helper.assertTrue(PredatorKey.handle(p, "tensura:predator", 3), "the stub's line would show: the press was not answered");
        helper.assertTrue(state(p).current().isEmpty(), "a form was taken during the cooldown");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theActivationEventIsCancelledForOurModesOnly(GameTestHelper helper) {
        ServerPlayer p = holder(helper, "tensura:predator");
        remember(p);
        var instance = SkillAPI.getSkillsFrom(p).getSkill(ResourceLocation.parse("tensura:predator")).orElseThrow();
        helper.assertTrue(!PredatorKey.onActivate(Changeable.of(instance), p, 0, 0).isFalse(), "predation was cancelled");
        helper.assertTrue(state(p).current().isEmpty(), "predation took a form");
        helper.assertTrue(PredatorKey.onActivate(Changeable.of(instance), p, 0, 3).isFalse(), "the press was not cancelled, so the stub would run");
        helper.assertTrue(state(p).current().isPresent(), "the press took no form");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void withTheSettingOffTensuraKeepsItsOwnLine(GameTestHelper helper) {
        ServerPlayer p = holder(helper, "tensura:predator");
        remember(p);
        MimicryConfig.override("enabled", false);
        try {
            helper.assertTrue(!PredatorKey.handle(p, "tensura:predator", 3), "the press was taken with the setting off");
            helper.assertTrue(state(p).current().isEmpty(), "a form was taken with the setting off");
        } finally {
            MimicryConfig.override("enabled", null);
        }
        helper.succeed();
    }
}
