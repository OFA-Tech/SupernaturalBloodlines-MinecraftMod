package net.ofatech.supernaturalbloodlines.parts.speciestensura.gametest;

import io.github.manasmods.manascore.race.api.RaceAPI;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.raceforms.FormService;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesEligibility;
import net.ofatech.supernaturalbloodlines.parts.species.turning.TurningHandler;

/** Looks are not biology: a slime in human form passes for human with the villagers' people, but its body, its blood and its species are still a slime's. */
@PrefixGameTestTemplate(false)
public final class RaceFormBiologyGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private RaceFormBiologyGameTests() {
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void biologyStaysOnTheRace(GameTestHelper helper) {
        if (!EnabledParts.isEnabled("raceForms")) {
            helper.succeed();
            return;
        }
        ServerPlayer p = TestPlayers.create(helper);
        RaceAPI.getRaceFrom(p).setRace(ResourceLocation.parse("tensura:slime"), false);
        FormService.refresh(p);
        FormService.unlock(p, "rite:shed_skin");
        helper.assertTrue(FormService.switchTo(p, Form.HUMAN) == net.ofatech.supernaturalbloodlines.core.raceform.FormRules.Switch.OK, "setup: the switch was refused");
        helper.assertTrue(!SpeciesEligibility.isHumanLike(p), "a slime in human form may take a species");
        helper.assertTrue(!TurningHandler.isHumanLikeBlood(p), "a slime in human form has human blood");
        helper.succeed();
    }
}
