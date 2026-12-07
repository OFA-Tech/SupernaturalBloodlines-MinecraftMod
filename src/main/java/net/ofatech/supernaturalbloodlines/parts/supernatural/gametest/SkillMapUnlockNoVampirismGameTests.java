package net.ofatech.supernaturalbloodlines.parts.supernatural.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.skillmap.Region;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.gametest.RecordingPlayer;
import net.ofatech.supernaturalbloodlines.parts.supernatural.skillmap.SkillMapService;

/** The SkillMapUnlockPayload handler is registered whenever the supernatural part is on: without Vampirism a foreign node is refused and no Vampirism class is touched. */
@PrefixGameTestTemplate(false)
public final class SkillMapUnlockNoVampirismGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private SkillMapUnlockNoVampirismGameTests() {
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aForeignNodeWithoutVampirismIsRefusedWithNoMod(GameTestHelper helper) {
        RecordingPlayer p = RecordingPlayer.create(helper);
        helper.assertTrue("no_mod".equals(SkillMapService.unlock(p, "vampirism:regen#vampire")), "refusal");
        helper.assertTrue("no_mod".equals(SkillMapService.unlock(p, "werewolves:rage#werewolf")), "refusal for werewolves");
        helper.assertTrue(p.received("supernaturalbloodlines.skillmap.refuse.no_mod"), "the player was not told: " + p.heard());
        helper.assertTrue(SkillMapService.liveRegions(p).equals(java.util.Set.of(Region.SUPERNATURAL)), "live regions");
        helper.succeed();
    }
}
