package net.ofatech.supernaturalbloodlines.parts.supernatural.gametest;

import java.util.Collection;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.shared.species.PrestigeQuests;

/** The hub's prestige section reads the real Slime Throne Extras: every member it uses resolves, and stextras' quests are loaded. Registered only with stextras. */
@PrefixGameTestTemplate(false)
public final class PrestigeQuestGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private PrestigeQuestGameTests() {}

    @GameTest(template = "empty", templateNamespace = NS)
    public static void everyStextrasMemberTheHubReadsResolvesAndItsQuestsAreLoaded(GameTestHelper helper) throws ReflectiveOperationException {
        helper.assertTrue(PrestigeQuests.resolve(), "a stextras class, method or field the hub reads is missing");
        helper.assertTrue(PrestigeQuests.available(), "stextras is loaded but the reader is not available");
        Class<?> reg = Class.forName("org.crypticdev.stextras.quest.registry.QuestRegistry");
        Class<?> cat = Class.forName("org.crypticdev.stextras.quest.definition.QuestCategory");
        Object daily = cat.getMethod("valueOf", String.class).invoke(null, "DAILY");
        Collection<?> quests = (Collection<?>) reg.getMethod("byCategory", cat).invoke(reg.getField("INSTANCE").get(null), daily);
        helper.assertTrue(!quests.isEmpty(), "stextras loaded no daily quests: the data the hub lists is gone");
        helper.assertTrue(PrestigeQuests.refreshType() != null, "stextras' open prestige screen packet type is missing");
        // on the server the client copies are empty: the reader answers, it does not throw
        helper.assertTrue(PrestigeQuests.read().isEmpty(), "read() on a server should be empty");
        helper.succeed();
    }
}
