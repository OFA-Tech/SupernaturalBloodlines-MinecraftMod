package net.ofatech.supernaturalbloodlines.parts.supernatural.gametest;

import io.netty.buffer.Unpooled;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.gametest.RecordingPlayer;
import net.ofatech.supernaturalbloodlines.parts.supernatural.net.UnlockModSkillPayload;
import net.ofatech.supernaturalbloodlines.parts.supernatural.skill.ModSkillService;

/**
 * Required-mods sweep: the UnlockModSkillPayload handler is registered whenever the supernatural part is on, so on a server without Vampirism (a Tensura-only
 * one) a modified client can still send it. The handler's path refuses with {@code no_vampirism} and touches no Vampirism class. Registered only without Vampirism.
 */
@PrefixGameTestTemplate(false)
public final class ModSkillNoVampirismGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private ModSkillNoVampirismGameTests() {
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void anUnlockPayloadWithoutVampirismIsRefusedWithNoVampirism(GameTestHelper helper) {
        // the payload as it arrives: through its own codec, then what LadderNet's handler does with it
        var buf = Unpooled.buffer();
        UnlockModSkillPayload.STREAM_CODEC.encode(buf, new UnlockModSkillPayload("werewolves:free_will"));
        UnlockModSkillPayload payload = UnlockModSkillPayload.STREAM_CODEC.decode(buf);
        RecordingPlayer p = RecordingPlayer.create(helper);
        ModSkillService.Outcome out = ModSkillService.unlock(p, payload.skillId());
        helper.assertTrue("no_vampirism".equals(out.reason()), "the refusal: " + out.reason());
        helper.assertTrue(p.received("supernaturalbloodlines.supernatural.modskill.refuse.no_vampirism"), "the player was not told: " + p.heard());
        helper.succeed();
    }
}
