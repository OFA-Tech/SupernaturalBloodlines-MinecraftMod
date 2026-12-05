package net.ofatech.supernaturalbloodlines.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.parts.raceforms.net.FormNet;

/** What exists exactly while the raceForms part is on. Runs in every matrix run, so the part-off sets prove the off side. */
@GameTestHolder(SupernaturalBloodlines.MODID)
@PrefixGameTestTemplate(false)
public final class RaceFormPartOffGameTests {
    private RaceFormPartOffGameTests() {
    }

    @GameTest(template = "empty")
    public static void theFormChannelExistsExactlyWhileThePartIsOn(GameTestHelper helper) {
        boolean on = EnabledParts.isEnabled("raceForms");
        helper.assertTrue(FormNet.registered() == on, "the part is " + (on ? "on" : "off") + " and the form channel is " + (FormNet.registered() ? "registered" : "not registered"));
        helper.succeed();
    }
}
