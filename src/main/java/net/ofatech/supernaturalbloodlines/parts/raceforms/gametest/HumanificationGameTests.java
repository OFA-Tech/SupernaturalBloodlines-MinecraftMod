package net.ofatech.supernaturalbloodlines.parts.raceforms.gametest;

import io.github.manasmods.manascore.race.api.RaceAPI;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.core.raceform.FormRules.Switch;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.raceforms.FormService;
import net.ofatech.supernaturalbloodlines.parts.raceforms.routes.HumanificationHook;
import net.ofatech.supernaturalbloodlines.shared.tensura.SkillOwners;

/** Kumodesu's Humanification: owning it opens the taratects' human form; a press only says where the switch is. The ownership test needs Kumodesu. */
@PrefixGameTestTemplate(false)
public final class HumanificationGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private HumanificationGameTests() {
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void humanificationPressTellsWhereTheSwitchIs(GameTestHelper helper) {
        var p = TestPlayers.createTalkingDuelist(helper);
        HumanificationHook.press(p);
        helper.assertTrue(p.received(HumanificationHook.KEY), "the press said nothing");
        helper.assertTrue(FormService.state(p).current() == Form.TRUE, "the press changed the form");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theListenerExistsExactlyWhileKumodesuIsLoaded(GameTestHelper helper) {
        boolean loaded = ModList.get().isLoaded("tensura_kumodesu");
        helper.assertTrue(HumanificationHook.registered() == loaded, "Kumodesu is " + (loaded ? "loaded" : "absent") + " and the hook is " + (HumanificationHook.registered() ? "on" : "off"));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void humanificationOwnershipUnlocksSpiderHuman(GameTestHelper helper) {
        if (!ModList.get().isLoaded("tensura_kumodesu")) {
            helper.succeed();
            return;
        }
        ServerPlayer p = TestPlayers.create(helper);
        RaceAPI.getRaceFrom(p).setRace(ResourceLocation.parse("tensura_kumodesu:arachne"), false);
        FormService.refresh(p);
        helper.assertTrue(FormService.switchTo(p, Form.HUMAN) == Switch.LOCKED, "an arachne without Humanification can switch");
        var skill = SkillAPI.getSkillRegistry().get(ResourceLocation.parse(HumanificationHook.SKILL_ID));
        helper.assertTrue(skill != null && SkillOwners.grant(p, skill), "Humanification could not be granted");
        helper.assertTrue(FormService.switchTo(p, Form.HUMAN) == Switch.OK, "owning Humanification did not open the human form");
        helper.succeed();
    }
}
