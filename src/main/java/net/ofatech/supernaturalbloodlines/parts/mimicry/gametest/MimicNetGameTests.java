package net.ofatech.supernaturalbloodlines.parts.mimicry.gametest;

import io.github.manasmods.manascore.skill.api.SkillAPI;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicBook;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicKey;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicView;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.mimicry.net.MimicNet;
import net.ofatech.supernaturalbloodlines.shared.mimicry.MimicSaved;
import net.ofatech.supernaturalbloodlines.shared.mimicry.MimicStatePayload;
import net.ofatech.supernaturalbloodlines.shared.tensura.SkillOwners;

/** The channel: a request is judged by the service, the answer is the player's own state, and a player without the skill gets nothing. */
@PrefixGameTestTemplate(false)
public final class MimicNetGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private MimicNetGameTests() {
    }

    private static MimicKey key(String text) {
        return MimicKey.parse(text).orElseThrow();
    }

    private static ServerPlayer holder(GameTestHelper helper, boolean skill) {
        ServerPlayer p = TestPlayers.create(helper);
        if (skill) {
            var predator = SkillAPI.getSkillRegistry().get(ResourceLocation.parse("tensura:predator"));
            helper.assertTrue(predator != null && SkillOwners.grant(p, predator), "Predator could not be granted");
        }
        MimicBook b = MimicBook.NONE;
        for (String t : new String[] {"minecraft:zombie", "minecraft:bat"}) {
            b = b.withAbsorbed(key(t), 9).withAnalysed(key(t), 9);
        }
        p.setData(MimicSaved.BOOK, b);
        return p;
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aRequestAppliesThroughTheService(GameTestHelper helper) {
        ServerPlayer p = holder(helper, true);
        helper.assertTrue(MimicNet.handleRequest(p, "minecraft:zombie").equals("OK"), "the request was not accepted");
        helper.assertTrue(p.getData(MimicSaved.VIEW).form().equals(java.util.Optional.of(key("minecraft:zombie"))), "the view did not follow");
        helper.assertTrue(MimicNet.handleRequest(p, "").equals("RETURNED"), "an empty request did not return");
        helper.assertTrue(p.getData(MimicSaved.VIEW).equals(MimicView.NONE), "the view stayed");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aRequestFromAPlayerWithoutTheSkillIsRefused(GameTestHelper helper) {
        ServerPlayer p = holder(helper, false);
        helper.assertTrue(MimicNet.handleRequest(p, "minecraft:zombie").equals("NO_SKILL"), "a player with no skill was served");
        helper.assertTrue(p.getData(MimicSaved.VIEW).equals(MimicView.NONE), "the refusal changed the view");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aBadOrUnlistedFormIsRefused(GameTestHelper helper) {
        ServerPlayer p = holder(helper, true);
        helper.assertTrue(MimicNet.handleRequest(p, "this is not a form").equals(MimicNet.BAD_FORM), "garbage was served");
        helper.assertTrue(MimicNet.handleRequest(p, "minecraft:creeper").equals("UNKNOWN"), "a form that is not listed was served");
        helper.assertTrue(p.getData(MimicSaved.VIEW).equals(MimicView.NONE), "a refusal changed the view");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theStateTellsTheOwnerTheirForms(GameTestHelper helper) {
        ServerPlayer p = holder(helper, true);
        MimicNet.handleRequest(p, "minecraft:bat");
        MimicStatePayload s = MimicNet.payloadFor(p, false);
        helper.assertTrue(s.available() && s.forms().equals(java.util.List.of("minecraft:bat", "minecraft:zombie")), "the list is wrong: " + s);
        helper.assertTrue(s.current().equals(java.util.Optional.of("minecraft:bat")) && s.shield() == 10, "the form or the mist is wrong: " + s);
        helper.assertTrue(s.reason().equals("MIST_UP"), "a form with its mist up should say so: " + s.reason());
        MimicNet.handleRequest(p, "");
        MimicStatePayload after = MimicNet.payloadFor(p, false);
        helper.assertTrue(after.reason().equals("COOLDOWN") && after.cooldownLeft() > 0 && after.cooldownLeft() <= 400, "the cooldown is not told: " + after);
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aPlayerWithoutTheSkillIsToldNothing(GameTestHelper helper) {
        ServerPlayer p = holder(helper, false);
        MimicStatePayload s = MimicNet.payloadFor(p, false);
        helper.assertTrue(!s.available() && s.forms().isEmpty() && s.current().isEmpty(), "the state leaks the list: " + s);
        helper.succeed();
    }
}
