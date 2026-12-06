package net.ofatech.supernaturalbloodlines.parts.raceforms.gametest;

import io.github.manasmods.manascore.race.api.RaceAPI;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.raceform.FamilyTable;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.core.raceform.FormRules.Switch;
import net.ofatech.supernaturalbloodlines.core.raceform.FormView;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.raceforms.FamilyTables;
import net.ofatech.supernaturalbloodlines.parts.raceforms.FormService;
import net.ofatech.supernaturalbloodlines.parts.raceforms.RaceFormsConfig;
import net.ofatech.supernaturalbloodlines.shared.raceform.RaceFormSaved;

/** The server form service: the cooldown to the tick, the locks, a race change, an unknown race and the off switch. */
@PrefixGameTestTemplate(false)
public final class FormServiceGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private FormServiceGameTests() {
    }

    private static ServerPlayer playerOf(GameTestHelper helper, String race) {
        ServerPlayer p = TestPlayers.create(helper);
        RaceAPI.getRaceFrom(p).setRace(ResourceLocation.parse(race), false);
        FormService.refresh(p);
        return p;
    }

    private static void setSwitchedAt(ServerPlayer p, long at) {
        p.setData(RaceFormSaved.STATE, FormService.state(p).withCurrent(FormService.state(p).current(), at));
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void unknownRaceChangesNothing(GameTestHelper helper) {
        FamilyTable saved = FamilyTables.current();
        FamilyTables.set(FamilyTable.EMPTY);
        try {
            ServerPlayer p = playerOf(helper, "tensura:slime");
            helper.assertTrue(FormService.view(p).equals(FormView.NONE), "a race with no row has a view: " + FormService.view(p));
            helper.assertTrue(FormService.switchTo(p, Form.HUMAN) == Switch.NO_FORM, "a race with no row can switch");
            helper.assertTrue(FormService.state(p).current() == Form.TRUE, "its state changed");
        } finally {
            FamilyTables.set(saved);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void anUnchangedFamilyHasNoFormAndNoView(GameTestHelper helper) {
        ServerPlayer p = playerOf(helper, "tensura:elf");
        helper.assertTrue(FormService.view(p).equals(FormView.NONE), "an elf has a view: " + FormService.view(p));
        helper.assertTrue(FormService.switchTo(p, Form.HUMAN) == Switch.NO_FORM, "an elf can switch");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void switchHonoursTheCooldown(GameTestHelper helper) {
        ServerPlayer p = playerOf(helper, "tensura:slime");
        long now = p.level().getGameTime();
        helper.assertTrue(FormService.unlock(p, "rite:shed_skin"), "the rite did not unlock");
        helper.assertTrue(FormService.switchTo(p, Form.HUMAN) == Switch.OK, "the first switch was refused");
        helper.assertTrue(FormService.view(p).form() == Form.HUMAN, "the view did not follow");
        setSwitchedAt(p, now - 599);
        helper.assertTrue(FormService.switchTo(p, Form.TRUE) == Switch.COOLDOWN, "599 ticks after a switch is not still cooling down");
        setSwitchedAt(p, now - 600);
        helper.assertTrue(FormService.switchTo(p, Form.TRUE) == Switch.OK, "600 ticks after a switch is still cooling down");
        helper.assertTrue(FormService.state(p).switchedAt() == now, "the cooldown did not restart: " + FormService.state(p).switchedAt());
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void lockedFormIsRefused(GameTestHelper helper) {
        ServerPlayer p = playerOf(helper, "tensura:slime");
        helper.assertTrue(FormService.switchTo(p, Form.HUMAN) == Switch.LOCKED, "a slime with no rite can take the human form");
        helper.assertTrue(FormService.view(p).form() == Form.TRUE, "the refusal changed the view");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void forceTrueDoesNotStartTheCooldown(GameTestHelper helper) {
        ServerPlayer p = playerOf(helper, "tensura:slime");
        FormService.unlock(p, "rite:shed_skin");
        FormService.switchTo(p, Form.HUMAN);
        long old = p.level().getGameTime() - 1000;
        setSwitchedAt(p, old);
        FormService.forceTrue(p, "test");
        helper.assertTrue(FormService.state(p).current() == Form.TRUE && FormService.state(p).switchedAt() == old, "a forced return restarted the clock: " + FormService.state(p));
        helper.assertTrue(FormService.switchTo(p, Form.HUMAN) == Switch.OK, "the player was made to wait after a forced return");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aRaceChangeDropsStaleUnlocks(GameTestHelper helper) {
        ServerPlayer p = playerOf(helper, "tensura:orc");
        helper.assertTrue(FormService.unlock(p, "rite:feast"), "an orc could not open the Feast form");
        FormService.switchTo(p, Form.HUMAN);
        helper.assertTrue(FormService.view(p).form() == Form.HUMAN, "setup: the orc is not in human form");
        RaceAPI.getRaceFrom(p).setRace(ResourceLocation.parse("tensura:goblin"), false);
        FormService.refresh(p);
        helper.assertTrue(FormService.state(p).humanUnlocked().isEmpty(), "a goblin kept an orc's rite: " + FormService.state(p).humanUnlocked());
        helper.assertTrue(FormService.view(p).form() == Form.TRUE && FormService.view(p).family().equals("goblin"), "the goblin is stuck in " + FormService.view(p));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void unlockingARouteTheFamilyLacksIsRefused(GameTestHelper helper) {
        ServerPlayer p = playerOf(helper, "tensura:goblin");
        helper.assertTrue(!FormService.unlock(p, "rite:feast"), "a goblin opened the orc's form");
        helper.assertTrue(FormService.state(p).humanUnlocked().isEmpty(), "the unlock stayed: " + FormService.state(p).humanUnlocked());
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void loginKeepsTheForm(GameTestHelper helper) {
        ServerPlayer p = playerOf(helper, "tensura:slime");
        FormService.unlock(p, "rite:shed_skin");
        FormService.switchTo(p, Form.HUMAN);
        FormService.refresh(p);
        FormService.refresh(p);
        helper.assertTrue(FormService.view(p).form() == Form.HUMAN && FormService.state(p).humanUnlocked().contains("rite:shed_skin"), "a refresh lost the form: " + FormService.view(p));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void viewCarriesTheFamilyAndDims(GameTestHelper helper) {
        ServerPlayer p = playerOf(helper, "tensura:slime");
        FormView v = FormService.view(p);
        helper.assertTrue(v.family().equals("slime") && v.form() == Form.TRUE && v.dims().isPresent(), "the slime's view is " + v);
        FormService.unlock(p, "rite:shed_skin");
        FormService.switchTo(p, Form.HUMAN);
        helper.assertTrue(FormService.view(p).dims().equals(java.util.Optional.of(net.ofatech.supernaturalbloodlines.core.raceform.FormDims.PLAYER)), "the human form is not a player's box: " + FormService.view(p));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void offSettingRefuses(GameTestHelper helper) {
        ServerPlayer p = playerOf(helper, "tensura:slime");
        FormService.unlock(p, "rite:shed_skin");
        RaceFormsConfig.override("enabled", false);
        try {
            helper.assertTrue(FormService.switchTo(p, Form.HUMAN) == Switch.OFF, "the off switch did not refuse");
            FormService.refresh(p);
            helper.assertTrue(FormService.view(p).equals(FormView.NONE), "the off switch left a view: " + FormService.view(p));
        } finally {
            RaceFormsConfig.override("enabled", null);
        }
        FormService.refresh(p);
        helper.assertTrue(FormService.view(p).family().equals("slime"), "the form did not return with the switch: " + FormService.view(p));
        helper.assertTrue(FormService.state(p).humanUnlocked().contains("rite:shed_skin"), "the unlock was lost while off");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aDeathKeepsTheFormAndTheViewFollowsTheRace(GameTestHelper helper) {
        ServerPlayer old = playerOf(helper, "tensura:orc");
        FormService.unlock(old, "rite:feast");
        FormService.switchTo(old, Form.HUMAN);
        ServerPlayer reborn = TestPlayers.create(helper);
        RaceAPI.getRaceFrom(reborn).setRace(ResourceLocation.parse("tensura:orc"), false);
        reborn.restoreFrom(old, false);
        helper.assertTrue(FormService.state(reborn).current() == Form.HUMAN && FormService.state(reborn).humanUnlocked().contains("rite:feast"), "a death lost the form: " + FormService.state(reborn));
        helper.assertTrue(FormService.view(reborn).form() == Form.HUMAN && FormService.view(reborn).family().equals("orc"), "the reborn view is " + FormService.view(reborn));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void everyKnownRaceOfTheTensuraFileHasAViewOrNone(GameTestHelper helper) {
        List<String> bad = new java.util.ArrayList<>();
        for (String race : List.of("tensura:slime", "tensura:goblin", "tensura:orc", "tensura:lizardman", "tensura:ogre", "tensura:human")) {
            try {
                playerOf(helper, race);
            } catch (RuntimeException e) {
                bad.add(race + ": " + e);
            }
        }
        helper.assertTrue(bad.isEmpty(), "refresh threw: " + bad);
        helper.succeed();
    }
}
