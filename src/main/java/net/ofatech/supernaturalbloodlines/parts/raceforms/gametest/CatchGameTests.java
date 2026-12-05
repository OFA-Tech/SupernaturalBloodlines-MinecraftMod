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
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.raceforms.FamilyTables;
import net.ofatech.supernaturalbloodlines.parts.raceforms.FormService;
import net.ofatech.supernaturalbloodlines.parts.raceforms.catches.FeastCatch;
import net.ofatech.supernaturalbloodlines.parts.raceforms.catches.MoonBoundCatch;

/** The catches: the full moon takes the wolf back (to the tick), an orc's human form is hungrier, a giant keeps its race and loses only its size. */
@PrefixGameTestTemplate(false)
public final class CatchGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    /** The slime stands for a wolf (the real wolves are Mysticism's): a Moon-Bound family. */
    private static final String MOON_BOUND = "{\"families\":{\"w\":{\"look\":\"creature\",\"route\":{\"kind\":\"rite\",\"rite\":\"moon_bound\"}}},\"races\":{\"tensura:slime\":\"w\"}}";

    private CatchGameTests() {
    }

    private static FamilyTable moonTable() {
        FamilyTable saved = FamilyTables.current();
        FamilyTables.set(FamilyTable.parse(List.of(new FamilyTable.Source("test", MOON_BOUND)), "{}"));
        return saved;
    }

    private static ServerPlayer wolf(GameTestHelper helper, boolean human) {
        ServerPlayer p = TestPlayers.create(helper);
        RaceAPI.getRaceFrom(p).setRace(ResourceLocation.parse("tensura:slime"), false);
        FormService.refresh(p);
        FormService.unlock(p, "rite:moon_bound");
        if (human) {
            helper.assertTrue(FormService.switchTo(p, Form.HUMAN) == Switch.OK, "setup: the switch was refused");
        }
        return p;
    }

    private static long daySet(GameTestHelper helper, long time) {
        long before = helper.getLevel().getDayTime();
        helper.getLevel().setDayTime(time);
        return before;
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void fullMoonDuskForcesWolfBack(GameTestHelper helper) {
        FamilyTable saved = moonTable();
        long day = daySet(helper, 12787);
        try {
            ServerPlayer p = wolf(helper, false);
            // day 0 is a full moon in vanilla; the player is a wolf in true form with the form open
            helper.assertTrue(FormService.switchTo(p, Form.HUMAN) == Switch.MOON, "the moon did not lock the human form at 12787");
            daySet(helper, 6000);
            helper.assertTrue(FormService.switchTo(p, Form.HUMAN) == Switch.OK, "setup: could not take the human form by day");
            daySet(helper, 12787);
            MoonBoundCatch.tick(p);
            helper.assertTrue(FormService.view(p).form() == Form.TRUE && FormService.state(p).current() == Form.TRUE, "the wolf kept its human form under the moon");
        } finally {
            helper.getLevel().setDayTime(day);
            FamilyTables.set(saved);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void beforeDuskIsFreeAndDawnReleases(GameTestHelper helper) {
        FamilyTable saved = moonTable();
        long day = daySet(helper, 12786);
        try {
            ServerPlayer p = wolf(helper, false);
            helper.assertTrue(!MoonBoundCatch.locked(helper.getLevel()), "12786 is already locked");
            daySet(helper, 23216);
            helper.assertTrue(!MoonBoundCatch.locked(helper.getLevel()), "23216 is still locked");
            daySet(helper, 23215);
            helper.assertTrue(MoonBoundCatch.locked(helper.getLevel()), "23215 is not locked");
            daySet(helper, 12786);
            helper.assertTrue(FormService.switchTo(p, Form.HUMAN) == Switch.OK, "a wolf could not take the human form before dusk");
        } finally {
            helper.getLevel().setDayTime(day);
            FamilyTables.set(saved);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void forcedReturnDoesNotStartTheCooldown(GameTestHelper helper) {
        FamilyTable saved = moonTable();
        long day = daySet(helper, 6000);
        try {
            ServerPlayer p = wolf(helper, true);
            long switchedAt = p.level().getGameTime() - 1000;
            p.setData(net.ofatech.supernaturalbloodlines.shared.raceform.RaceFormSaved.STATE, FormService.state(p).withCurrent(Form.HUMAN, switchedAt));
            daySet(helper, 12900);
            MoonBoundCatch.tick(p);
            helper.assertTrue(FormService.state(p).switchedAt() == switchedAt, "a forced return restarted the clock");
            helper.assertTrue(FormService.state(p).current() == Form.TRUE, "the moon did not return the wolf");
            daySet(helper, 6000);
            helper.assertTrue(FormService.switchTo(p, Form.HUMAN) == Switch.OK, "a wolf returned by the moon had to wait out a cooldown by day");
        } finally {
            helper.getLevel().setDayTime(day);
            FamilyTables.set(saved);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aNonWolfIsNotBoundToTheMoon(GameTestHelper helper) {
        long day = daySet(helper, 12900);
        try {
            ServerPlayer p = TestPlayers.create(helper);
            RaceAPI.getRaceFrom(p).setRace(ResourceLocation.parse("tensura:slime"), false);
            FormService.refresh(p);
            helper.assertTrue(!MoonBoundCatch.lockedFor(p), "a slime is bound to the moon");
        } finally {
            helper.getLevel().setDayTime(day);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void feastDrainsFasterOnlyInHumanForm(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        RaceAPI.getRaceFrom(p).setRace(ResourceLocation.parse("tensura:orc"), false);
        FormService.refresh(p);
        FormService.unlock(p, "rite:feast");
        p.getFoodData().setExhaustion(0);
        FeastCatch.tick(p);
        p.causeFoodExhaustion(1.0f);
        FeastCatch.tick(p);
        helper.assertTrue(Math.abs(p.getFoodData().getExhaustionLevel() - 1.0f) < 1e-4, "an orc in true form tires at " + p.getFoodData().getExhaustionLevel() + " for 1.0");
        helper.assertTrue(FormService.switchTo(p, Form.HUMAN) == Switch.OK, "setup: the switch was refused");
        p.getFoodData().setExhaustion(0);
        FeastCatch.tick(p);
        p.causeFoodExhaustion(1.0f);
        FeastCatch.tick(p);
        helper.assertTrue(Math.abs(p.getFoodData().getExhaustionLevel() - 1.5f) < 1e-4, "an orc in human form tires at " + p.getFoodData().getExhaustionLevel() + " for 1.5");
        FeastCatch.tick(p);
        helper.assertTrue(Math.abs(p.getFoodData().getExhaustionLevel() - 1.5f) < 1e-4, "the extra share was counted twice");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void shrinkKeepsRaceAndRemovesScale(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        RaceAPI.getRaceFrom(p).setRace(ResourceLocation.parse("tensura:giant"), false);
        FormService.refresh(p);
        FormService.unlock(p, "rite:shrink");
        helper.assertTrue(FormService.switchTo(p, Form.HUMAN) == Switch.OK, "setup: the switch was refused");
        helper.assertTrue(Math.abs(p.getScale() - 1.0f) < 1e-3, "the shrunk giant's scale is " + p.getScale());
        helper.assertTrue(RaceAPI.getRaceFrom(p).getRace().orElseThrow().getRaceId().toString().equals("tensura:giant"), "Shrink changed the race");
        helper.succeed();
    }
}
