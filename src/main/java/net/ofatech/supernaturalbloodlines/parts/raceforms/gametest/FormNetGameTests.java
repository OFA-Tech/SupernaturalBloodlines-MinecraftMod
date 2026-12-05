package net.ofatech.supernaturalbloodlines.parts.raceforms.gametest;

import io.github.manasmods.manascore.race.api.RaceAPI;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.raceforms.FormService;
import net.ofatech.supernaturalbloodlines.parts.raceforms.net.FormNet;
import net.ofatech.supernaturalbloodlines.shared.raceform.FormStatePayload;

/** The form channel: a request goes through the service, a bad one is refused, and the state a player is told is their own and says why. */
@PrefixGameTestTemplate(false)
public final class FormNetGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private FormNetGameTests() {
    }

    private static ServerPlayer playerOf(GameTestHelper helper, String race) {
        ServerPlayer p = TestPlayers.create(helper);
        RaceAPI.getRaceFrom(p).setRace(ResourceLocation.parse(race), false);
        FormService.refresh(p);
        return p;
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void switchRequestAppliesThroughTheService(GameTestHelper helper) {
        ServerPlayer p = playerOf(helper, "tensura:slime");
        helper.assertTrue(FormNet.handleSwitch(p, (byte) 1).equals("LOCKED"), "a locked request was not refused as LOCKED");
        FormService.unlock(p, "rite:shed_skin");
        helper.assertTrue(FormNet.handleSwitch(p, (byte) 1).equals("OK") && FormService.view(p).form() == Form.HUMAN, "the request did not switch the form");
        helper.assertTrue(FormNet.handleSwitch(p, (byte) 0).equals("COOLDOWN"), "the cooldown was skipped by the channel");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void switchRequestFromAPlayerWithoutFormsIsRefused(GameTestHelper helper) {
        ServerPlayer p = playerOf(helper, "tensura:elf");
        helper.assertTrue(FormNet.handleSwitch(p, (byte) 1).equals("NO_FORM"), "an elf's request was not refused as NO_FORM");
        helper.assertTrue(FormService.state(p).current() == Form.TRUE && FormService.view(p).form() == Form.TRUE, "the refusal changed the state");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void unknownFormByteIsRefused(GameTestHelper helper) {
        ServerPlayer p = playerOf(helper, "tensura:slime");
        FormService.unlock(p, "rite:shed_skin");
        for (byte bad : new byte[] {2, -1, 127}) {
            helper.assertTrue(FormNet.handleSwitch(p, bad).equals(FormNet.BAD_FORM), "form byte " + bad + " was not refused");
        }
        helper.assertTrue(FormService.view(p).form() == Form.TRUE, "a bad byte switched the form");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theStateTellsTheOwnerWhyAndHowLong(GameTestHelper helper) {
        ServerPlayer p = playerOf(helper, "tensura:slime");
        FormStatePayload locked = FormNet.payloadFor(p, null);
        helper.assertTrue(locked.hasForms() && locked.family().equals("slime") && locked.route().equals("rite:shed_skin") && !locked.humanAvailable()
                && locked.reason().equals("LOCKED") && locked.cooldownLeft() == 0, "the locked state reads " + locked);
        FormService.unlock(p, "rite:shed_skin");
        helper.assertTrue(FormNet.payloadFor(p, null).humanAvailable() && FormNet.payloadFor(p, null).reason().equals("OK"), "the open state reads " + FormNet.payloadFor(p, null));
        FormService.switchTo(p, Form.HUMAN);
        FormStatePayload after = FormNet.payloadFor(p, null);
        helper.assertTrue(after.current() == Form.HUMAN && after.cooldownLeft() > 0 && after.cooldownLeft() <= 600 && after.reason().equals("COOLDOWN"), "the state after a switch reads " + after);
        helper.assertTrue(FormNet.payloadFor(playerOf(helper, "tensura:elf"), null).equals(new FormStatePayload(false, "", Form.TRUE, false, "none", "", 0, "NO_FORM")), "an elf's state is not empty");
        helper.succeed();
    }
}
