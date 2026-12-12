package net.ofatech.supernaturalbloodlines.parts.raceforms.gametest;

import io.github.manasmods.manascore.race.api.RaceAPI;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.core.raceform.FormRoute;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.raceforms.FormService;
import net.ofatech.supernaturalbloodlines.parts.raceforms.WolfHumanForm;

/** Werewolves' human wolf form needs our Human Form for a race that is not human-like; a human-like race always has it. */
@PrefixGameTestTemplate(false)
public final class WolfHumanFormGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private WolfHumanFormGameTests() {
    }

    private static void setRace(ServerPlayer p, String id) {
        RaceAPI.getRaceFrom(p).setRace(ResourceLocation.parse(id), false);
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aLizardmanNeedsTheHumanFormForTheWerewolfHumanForm(GameTestHelper helper) {
        if (!EnabledParts.isEnabled("raceForms")) {
            helper.succeed();
            return;
        }
        ServerPlayer p = TestPlayers.create(helper);
        setRace(p, "tensura:lizardman");
        var family = FormService.familyOf(p);
        helper.assertTrue(family.isPresent() && family.get().family().route() instanceof FormRoute.Rite, "the lizardman has no rite route: " + family);
        helper.assertTrue(!WolfHumanForm.allowed(p), "a Lizardman without the Human Form was allowed Werewolves' human form");
        FormService.unlock(p, ((FormRoute.Rite) family.get().family().route()).routeId());
        helper.assertTrue(WolfHumanForm.allowed(p), "a Lizardman with the Human Form open was refused");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHumanLikeRaceIsAlwaysAllowed(GameTestHelper helper) {
        if (!EnabledParts.isEnabled("raceForms")) {
            helper.succeed();
            return;
        }
        ServerPlayer p = TestPlayers.create(helper);
        setRace(p, "tensura:human");
        helper.assertTrue(WolfHumanForm.allowed(p), "a human was refused Werewolves' human form");
        helper.succeed();
    }
}
