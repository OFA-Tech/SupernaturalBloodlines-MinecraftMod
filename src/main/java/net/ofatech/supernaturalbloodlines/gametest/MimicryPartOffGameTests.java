package net.ofatech.supernaturalbloodlines.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.parts.mimicry.PredatorKey;
import net.ofatech.supernaturalbloodlines.parts.mimicry.net.MimicNet;

/** What exists exactly while the mimicry part is on. Runs in every matrix run, so the part-off sets prove the off side. */
@GameTestHolder(SupernaturalBloodlines.MODID)
@PrefixGameTestTemplate(false)
public final class MimicryPartOffGameTests {
    private MimicryPartOffGameTests() {
    }

    @GameTest(template = "empty")
    public static void theChannelAndTheKeyListenerExistExactlyWhileThePartIsOn(GameTestHelper helper) {
        boolean on = EnabledParts.isEnabled("mimicry");
        helper.assertTrue(MimicNet.registered() == on, "the part is " + (on ? "on" : "off") + " and the channel is " + (MimicNet.registered() ? "registered" : "not registered"));
        helper.assertTrue(PredatorKey.registered() == on, "the part is " + (on ? "on" : "off") + " and the key listener is " + (PredatorKey.registered() ? "registered" : "not registered"));
        helper.succeed();
    }
}
