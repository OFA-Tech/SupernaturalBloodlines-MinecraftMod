package net.ofatech.supernaturalbloodlines.parts.speciestensura.gametest;

import io.github.manasmods.manascore.race.api.RaceAPI;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.core.raceform.FamilyTable;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.raceforms.FamilyTables;
import net.ofatech.supernaturalbloodlines.parts.raceforms.FormService;
import net.ofatech.supernaturalbloodlines.parts.species.group.Groups;

/** Moon-Bound wolves in human form count as werewolf kin for packs, only with Werewolves, and a true form changes nothing. */
@PrefixGameTestTemplate(false)
public final class PackKinGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    /** A slime made a Moon-Bound family, because the real wolves are Mysticism's. */
    private static final String MOON_BOUND = "{\"families\":{\"w\":{\"look\":\"creature\",\"route\":{\"kind\":\"rite\",\"rite\":\"moon_bound\"}}},\"races\":{\"tensura:slime\":\"w\"}}";

    private PackKinGameTests() {
    }

    private static ServerPlayer wolf(GameTestHelper helper, boolean human) {
        ServerPlayer p = TestPlayers.create(helper);
        RaceAPI.getRaceFrom(p).setRace(ResourceLocation.parse("tensura:slime"), false);
        FormService.refresh(p);
        if (human) {
            FormService.unlock(p, "rite:moon_bound");
            helper.assertTrue(FormService.switchTo(p, Form.HUMAN) == net.ofatech.supernaturalbloodlines.core.raceform.FormRules.Switch.OK, "setup: the switch was refused");
        }
        return p;
    }

    private static boolean runnable(GameTestHelper helper) {
        if (!EnabledParts.isEnabled("raceForms")) {
            helper.succeed();
            return false;
        }
        return true;
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void moonBoundHumanFormCountsAsWerewolfLikeForPacksOnlyWithWerewolves(GameTestHelper helper) {
        if (!runnable(helper)) {
            return;
        }
        FamilyTable saved = FamilyTables.current();
        FamilyTables.set(FamilyTable.parse(List.of(new FamilyTable.Source("test", MOON_BOUND)), "{}"));
        // the shared world's clock moves between runs; a full moon night locks the human form and refuses the setup switch, so pin noon
        long day = helper.getLevel().getDayTime();
        helper.getLevel().setDayTime(6000);
        try {
            ServerPlayer p = wolf(helper, true);
            boolean werewolves = ModList.get().isLoaded("werewolves");
            helper.assertTrue(Groups.facts(p).werewolf() == werewolves, "the pack fact of a Moon-Bound human is " + Groups.facts(p).werewolf() + " with Werewolves " + (werewolves ? "loaded" : "absent"));
            helper.assertTrue(Groups.brotherFacts(p, false).werewolf() == werewolves, "the brotherhood fact of a Moon-Bound human is " + Groups.brotherFacts(p, false).werewolf());
        } finally {
            helper.getLevel().setDayTime(day);
            FamilyTables.set(saved);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void wolfInTrueFormDoesNotChangeAnything(GameTestHelper helper) {
        if (!runnable(helper)) {
            return;
        }
        FamilyTable saved = FamilyTables.current();
        FamilyTables.set(FamilyTable.parse(List.of(new FamilyTable.Source("test", MOON_BOUND)), "{}"));
        try {
            ServerPlayer p = wolf(helper, false);
            helper.assertTrue(!Groups.facts(p).werewolf(), "a Moon-Bound wolf in true form is werewolf kin by this rule");
        } finally {
            FamilyTables.set(saved);
        }
        helper.succeed();
    }
}
