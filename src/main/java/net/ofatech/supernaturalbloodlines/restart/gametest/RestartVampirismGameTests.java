package net.ofatech.supernaturalbloodlines.restart.gametest;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.VampirismRegistries;
import de.teamlapen.vampirism.api.entity.player.skills.ISkill;
import de.teamlapen.vampirism.api.entity.player.skills.ISkillHandler;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.restart.Scope;
import net.ofatech.supernaturalbloodlines.core.restart.Sealed;
import net.ofatech.supernaturalbloodlines.core.restart.SealedAccess;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.restart.Restart;

/** The Vampirism side of the restart: the faction and level to none, the earned skills disabled and sealed, and back for free at the recorded level. */
@PrefixGameTestTemplate(false)
public final class RestartVampirismGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final ResourceLocation SUNSCREEN = ResourceLocation.parse("vampirism:sunscreen");

    private RestartVampirismGameTests() {
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static ISkill skill(ResourceLocation id) {
        return VampirismRegistries.SKILL.get().getOptional(id).orElseThrow();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static ISkillHandler handler(ServerPlayer p) {
        return VampirismAPI.factionPlayerHandler(p).getCurrentFactionPlayer().orElseThrow().getSkillHandler();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static ServerPlayer vampireWithSkill(GameTestHelper helper, int level) {
        ServerPlayer p = TestPlayers.create(helper);
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(VReference.VAMPIRE_FACTION, level), "could not become a vampire");
        handler(p).enableSkill(skill(SUNSCREEN), true);
        helper.assertTrue(handler(p).isSkillEnabled(skill(SUNSCREEN)), "setup: the skill is not enabled");
        return p;
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aVampireRestartLeavesTheFactionAndSealsTheEarnedSkills(GameTestHelper helper) {
        ServerPlayer p = vampireWithSkill(helper, 14);
        Restart.run(p, Scope.VAMPIRISM);
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).getCurrentFaction() == null && VampirismAPI.factionPlayerHandler(p).getCurrentLevel() == 0, "the faction was kept");
        Sealed s = SealedAccess.get(p).powers().stream().filter(x -> x.id().equals(SUNSCREEN.toString())).findFirst().orElse(null);
        helper.assertTrue(s != null && s.system().equals(Sealed.FACTION) && s.level() == 14 && s.faction().equals("vampirism:vampire"), "the skill was not sealed with its faction and level: " + SealedAccess.get(p));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void aSealedSkillComesBackFreeAtTheRecordedLevelAndNotBefore(GameTestHelper helper) {
        ServerPlayer p = vampireWithSkill(helper, 14);
        Restart.run(p, Scope.VAMPIRISM);
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(VReference.VAMPIRE_FACTION, 5), "could not rejoin");
        helper.assertTrue(Restart.check(p) == 0 && !handler(p).isSkillEnabled(skill(SUNSCREEN)), "it came back at level 5, below the recorded 14");
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(VReference.VAMPIRE_FACTION, 14), "could not level up");
        helper.assertTrue(Restart.check(p) == 1, "it did not come back at the recorded level");
        helper.assertTrue(handler(p).isSkillEnabled(skill(SUNSCREEN)) && SealedAccess.get(p).isEmpty(), "not re-enabled, or still listed: " + SealedAccess.get(p));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aSealedSkillIsDrawnLockedOnTheMapAndCannotBeBought(GameTestHelper helper) {
        ServerPlayer p = vampireWithSkill(helper, 14);
        Restart.run(p, Scope.VAMPIRISM);
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(VReference.VAMPIRE_FACTION, 5), "could not rejoin");
        var node = net.ofatech.supernaturalbloodlines.core.skillmap.NodeIds.foreign(SUNSCREEN.toString(), net.ofatech.supernaturalbloodlines.core.skillmap.Region.VAMPIRE);
        var shown = net.ofatech.supernaturalbloodlines.parts.supernatural.client.skillmap.vampirism.ForeignSource.read(p).status().get(node);
        helper.assertTrue(net.ofatech.supernaturalbloodlines.core.skillmap.NodeStatus.SEALED.equals(shown), "the map does not draw it sealed: " + shown);
        var bought = net.ofatech.supernaturalbloodlines.parts.supernatural.skill.ModSkillService.unlockAny(p, SUNSCREEN.toString());
        helper.assertTrue(!bought.ok() && "sealed".equals(bought.reason()), "a sealed skill was bought or refused for another reason: " + bought.reason());
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void anotherFactionDoesNotBringItBack(GameTestHelper helper) {
        ServerPlayer p = vampireWithSkill(helper, 14);
        Restart.run(p, Scope.VAMPIRISM);
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(VReference.HUNTER_FACTION, 14), "could not become a hunter");
        helper.assertTrue(Restart.check(p) == 0 && SealedAccess.get(p).has(Sealed.FACTION, SUNSCREEN.toString()), "a hunter got a vampire skill back");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theSupernaturalRestartSendsOurSpeciesBackToHuman(GameTestHelper helper) {
        if (!EnabledParts.isEnabled("species")) {
            helper.succeed();
            return;
        }
        ServerPlayer p = TestPlayers.create(helper);
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().species(Species.WITCH).build());
        Restart.run(p, Scope.SUPERNATURAL);
        helper.assertTrue(BloodlineAccess.get(p).species() == Species.NONE, "the species was kept: " + BloodlineAccess.get(p).species());
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void restartAllOnAFakePlayerIsConsistentTwice(GameTestHelper helper) {
        ServerPlayer p = vampireWithSkill(helper, 14);
        BloodlineAccess.set(p, BloodlineAccess.get(p));
        Restart.run(p, Scope.ALL);
        Restart.run(p, Scope.ALL);
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).getCurrentFaction() == null, "the faction was kept");
        helper.assertTrue(SealedAccess.get(p).powers().stream().filter(x -> x.id().equals(SUNSCREEN.toString())).count() == 1, "sealed twice or lost: " + SealedAccess.get(p));
        helper.assertTrue(!EnabledParts.isEnabled("species") || BloodlineAccess.get(p).species() == Species.NONE, "the species was kept");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theRestartCommandOffersOnlyTheScopesOfTheLoadedMods(GameTestHelper helper) {
        ServerPlayer p = vampireWithSkill(helper, 14);
        var out = new RestartKit.Capture();
        helper.assertTrue(RestartKit.run(p, 2, out, "edit @s restart vampirism") == 1 && VampirismAPI.factionPlayerHandler(p).getCurrentFaction() == null, "the vampirism scope did not run: " + out.text());
        if (!net.neoforged.fml.ModList.get().isLoaded("tensura")) {
            var no = new RestartKit.Capture();
            helper.assertTrue(RestartKit.run(p, 2, no, "edit @s restart tensura") == 0 && no.text().contains("SYNTAX"), "the tensura scope is offered without Tensura: " + no.text());
        }
        helper.succeed();
    }
}
