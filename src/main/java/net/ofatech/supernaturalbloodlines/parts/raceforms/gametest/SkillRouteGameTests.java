package net.ofatech.supernaturalbloodlines.parts.raceforms.gametest;

import io.github.manasmods.manascore.race.api.RaceAPI;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.raceform.FamilyTable;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.core.raceform.FormRules.Switch;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.raceforms.FamilyTables;
import net.ofatech.supernaturalbloodlines.parts.raceforms.FormService;
import net.ofatech.supernaturalbloodlines.parts.raceforms.routes.SkillRoutes;
import net.ofatech.supernaturalbloodlines.shared.tensura.SkillOwners;

/** The skill routes: the human form is open exactly while the family's skill is held. */
@PrefixGameTestTemplate(false)
public final class SkillRouteGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final String SKILL = "tensura:beast_transformation";
    /** A slime made a skill-route family, because no Tensura-only race has one. */
    private static final String SKILL_TABLE = "{\"families\":{\"kit\":{\"look\":\"pieces\",\"route\":{\"kind\":\"skill\",\"skill\":\"" + SKILL + "\"}},"
            + "\"evo\":{\"look\":\"pieces\",\"route\":{\"kind\":\"evolution\",\"races\":[\"tensura:hobgoblin\"]}}},"
            + "\"races\":{\"tensura:slime\":\"kit\",\"tensura:goblin\":\"evo\"}}";

    private SkillRouteGameTests() {
    }

    private static FamilyTable withSkillTable() {
        FamilyTable saved = FamilyTables.current();
        FamilyTables.set(FamilyTable.parse(List.of(new FamilyTable.Source("test", SKILL_TABLE)), "{}"));
        return saved;
    }

    private static ServerPlayer playerOf(GameTestHelper helper, String race) {
        ServerPlayer p = TestPlayers.create(helper);
        RaceAPI.getRaceFrom(p).setRace(ResourceLocation.parse(race), false);
        FormService.refresh(p);
        return p;
    }

    private static void grant(GameTestHelper helper, ServerPlayer p) {
        var skill = SkillAPI.getSkillRegistry().get(ResourceLocation.parse(SKILL));
        helper.assertTrue(skill != null && SkillOwners.grant(p, skill), SKILL + " could not be granted");
    }

    private static void forget(ServerPlayer p) {
        var skills = SkillAPI.getSkillsFrom(p);
        skills.getSkill(ResourceLocation.parse(SKILL)).ifPresent(skills::forgetSkill);
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void ownedSkillOpensTheHumanForm(GameTestHelper helper) {
        FamilyTable saved = withSkillTable();
        try {
            ServerPlayer p = playerOf(helper, "tensura:slime");
            grant(helper, p);
            helper.assertTrue(SkillRoutes.owned(p).contains(SKILL), "the held skill is not seen: " + SkillRoutes.owned(p));
            helper.assertTrue(FormService.switchTo(p, Form.HUMAN) == Switch.OK, "the skill did not open the human form");
        } finally {
            FamilyTables.set(saved);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void forgettingTheSkillForcesTrue(GameTestHelper helper) {
        FamilyTable saved = withSkillTable();
        try {
            ServerPlayer p = playerOf(helper, "tensura:slime");
            grant(helper, p);
            FormService.switchTo(p, Form.HUMAN);
            helper.assertTrue(FormService.view(p).form() == Form.HUMAN, "setup: not in human form");
            forget(p);
            FormService.refresh(p);
            helper.assertTrue(FormService.view(p).form() == Form.TRUE && FormService.state(p).current() == Form.TRUE, "the human form outlived the skill: " + FormService.view(p));
        } finally {
            FamilyTables.set(saved);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void noSkillIsLocked(GameTestHelper helper) {
        FamilyTable saved = withSkillTable();
        try {
            ServerPlayer p = playerOf(helper, "tensura:slime");
            helper.assertTrue(FormService.switchTo(p, Form.HUMAN) == Switch.LOCKED, "a player with no skill can switch");
        } finally {
            FamilyTables.set(saved);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void evolutionFamilyHasNoSwitch(GameTestHelper helper) {
        FamilyTable saved = withSkillTable();
        try {
            ServerPlayer p = playerOf(helper, "tensura:goblin");
            helper.assertTrue(FormService.switchTo(p, Form.HUMAN) == Switch.NO_FORM, "an evolution family can switch");
        } finally {
            FamilyTables.set(saved);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void skillRouteNeverNamesAnAddonThatIsAbsent(GameTestHelper helper) {
        boolean kumodesu = ModList.get().isLoaded("tensura_kumodesu");
        boolean named = FamilyTables.current().skillIds().contains("tensura_kumodesu:humanification");
        helper.assertTrue(kumodesu == named, "Kumodesu is " + (kumodesu ? "loaded" : "absent") + " and its skill is " + (named ? "named" : "not named"));
        ServerPlayer p = TestPlayers.create(helper);
        helper.assertTrue(!SkillRoutes.owned(p).contains("tensura_kumodesu:humanification"), "a player holds a skill of an absent mod");
        helper.succeed();
    }
}
