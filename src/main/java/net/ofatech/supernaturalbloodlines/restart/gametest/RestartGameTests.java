package net.ofatech.supernaturalbloodlines.restart.gametest;

import java.util.Map;
import java.util.Set;
import net.minecraft.core.HolderLookup;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.restart.Scope;
import net.ofatech.supernaturalbloodlines.core.restart.Sealed;
import net.ofatech.supernaturalbloodlines.core.restart.SealedAccess;
import net.ofatech.supernaturalbloodlines.core.restart.SealedState;
import net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalAccess;
import net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalState;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.restart.Report;
import net.ofatech.supernaturalbloodlines.restart.Restart;
import net.ofatech.supernaturalbloodlines.restart.RestartQueue;

/** The restart without any other mod's class: the ladder, the sealed list, the commands and the queue. Registered wherever the restart is. */
@PrefixGameTestTemplate(false)
public final class RestartGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final String HUB_SKILL = "S-TEST-1";

    private RestartGameTests() {
    }

    private static ServerPlayer withLadder(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        SupernaturalAccess.set(p, SupernaturalState.NONE.toBuilder().schema(1).rungs(Map.of("human", 2, "vampire", 3)).raceSince(Map.of("human", 5L, "vampire", 6L)).sp(70).spEarned(90)
                .skills(Set.of(HUB_SKILL)).done(Set.of("L-X")).claimed(Set.of("L-X")).build());
        return p;
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theSupernaturalRestartResetsTheLadderAndSealsTheHubSkills(GameTestHelper helper) {
        ServerPlayer p = withLadder(helper);
        Report r = Restart.run(p, Scope.SUPERNATURAL);
        SupernaturalState s = SupernaturalAccess.get(p);
        // a human's own first rungs are earned again at once (the ladder re-reads the player on every change), so what is checked is what a restart took away
        helper.assertTrue(!s.rungs().containsKey("vampire") && !s.raceSince().containsKey("vampire") && s.sp() < 70 && s.spEarned() < 90 && s.skills().isEmpty()
                && !s.done().contains("L-X") && !s.claimed().contains("L-X"), "the ladder was not reset: " + s);
        helper.assertTrue(s.schema() == 1, "the schema was reset, the login migration would run again");
        helper.assertTrue(SealedAccess.get(p).has(Sealed.HUB_SKILL, HUB_SKILL), "the hub skill was not sealed: " + SealedAccess.get(p));
        helper.assertTrue(r.sealedCount() >= 1 && !r.resets().isEmpty(), "the report says nothing: " + r.resets());
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aSealedHubSkillIsUnusableAndComesBackWithItsRung(GameTestHelper helper) {
        ServerPlayer p = withLadder(helper);
        Restart.run(p, Scope.SUPERNATURAL);
        // a skill of rung 2 of the vampire ladder (the test id is in no tree, so the record is made by hand)
        SealedAccess.set(p, SealedState.NONE.with(new Sealed(Sealed.HUB_SKILL, HUB_SKILL, "vampire", 2, false, -1, 0, "")));
        helper.assertTrue(!SupernaturalAccess.get(p).skills().contains(HUB_SKILL), "a sealed skill is owned");
        helper.assertTrue(Restart.check(p) == 0 && SealedAccess.get(p).has(Sealed.HUB_SKILL, HUB_SKILL), "it came back before the rung was earned again");
        SupernaturalAccess.set(p, SupernaturalAccess.get(p).toBuilder().raceSince(Map.of("vampire", 9L)).rungs(Map.of("vampire", 1)).build());
        helper.assertTrue(Restart.check(p) == 0, "it came back one rung too early");
        SupernaturalAccess.set(p, SupernaturalAccess.get(p).toBuilder().raceSince(Map.of("vampire", 9L)).rungs(Map.of("vampire", 2)).build());
        helper.assertTrue(Restart.check(p) == 1, "the met requirement did not bring it back");
        helper.assertTrue(SupernaturalAccess.get(p).skills().contains(HUB_SKILL) && SealedAccess.get(p).isEmpty(), "still sealed or not owned: " + SealedAccess.get(p));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void restartingTwiceKeepsOneRecordAndAFreshPlayerSealsNothing(GameTestHelper helper) {
        ServerPlayer fresh = TestPlayers.create(helper);
        Restart.run(fresh, Scope.SUPERNATURAL);
        helper.assertTrue(SealedAccess.get(fresh).isEmpty(), "a fresh player had something sealed: " + SealedAccess.get(fresh));
        ServerPlayer p = withLadder(helper);
        Restart.run(p, Scope.SUPERNATURAL);
        Restart.run(p, Scope.SUPERNATURAL);
        helper.assertTrue(SealedAccess.get(p).powers().stream().filter(s -> s.id().equals(HUB_SKILL)).count() == 1, "a second restart sealed it twice: " + SealedAccess.get(p));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theSealedListSurvivesDeathAndTheSaveCodec(GameTestHelper helper) {
        ServerPlayer p = withLadder(helper);
        Restart.run(p, Scope.SUPERNATURAL);
        SealedState before = SealedAccess.get(p);
        CompoundTag nbt = new CompoundTag();
        p.saveWithoutId(nbt);
        ServerPlayer loaded = TestPlayers.create(helper);
        loaded.load(nbt);
        helper.assertTrue(SealedAccess.get(loaded).equals(before), "a save and a load lost the sealed list: " + SealedAccess.get(loaded));
        ServerPlayer reborn = TestPlayers.create(helper);
        reborn.restoreFrom(p, false); // a death: only what copyOnDeath keeps
        helper.assertTrue(SealedAccess.get(reborn).equals(before), "a death lost the sealed list: " + SealedAccess.get(reborn));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theStatusAndUnsealCommandsWorkAndAreForOperators(GameTestHelper helper) {
        ServerPlayer p = withLadder(helper);
        var out = new RestartKit.Capture();
        helper.assertTrue(RestartKit.run(p, 2, out, "edit @s restart supernatural") == 1, "the restart was refused: " + out.text());
        helper.assertTrue(SealedAccess.get(p).has(Sealed.HUB_SKILL, HUB_SKILL), "the command sealed nothing: " + out.text());
        helper.assertTrue(out.text().contains("supernaturalbloodlines.restart.summary"), "no summary: " + out.text());
        var status = new RestartKit.Capture();
        helper.assertTrue(RestartKit.run(p, 2, status, "edit @s restart status") == 1, status.text());
        helper.assertTrue(status.text().contains(HUB_SKILL) && status.text().contains("supernaturalbloodlines.restart.need.rung"), "status does not list the unlock condition: " + status.text());
        var none = new RestartKit.Capture();
        helper.assertTrue(RestartKit.run(p, 2, none, "edit @s restart unseal NOT-SEALED") == 0 && SealedAccess.get(p).has(Sealed.HUB_SKILL, HUB_SKILL), "an unknown id changed something: " + none.text());
        var back = new RestartKit.Capture();
        helper.assertTrue(RestartKit.run(p, 2, back, "edit @s restart unseal " + HUB_SKILL) == 1, back.text());
        helper.assertTrue(SupernaturalAccess.get(p).skills().contains(HUB_SKILL) && SealedAccess.get(p).isEmpty(), "the override did not bring it back");
        var refused = new RestartKit.Capture();
        helper.assertTrue(RestartKit.run(p, 1, refused, "edit @s restart supernatural") == 0, "a non-operator restarted a player: " + refused.text());
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void unsealAllBringsEverythingBack(GameTestHelper helper) {
        ServerPlayer p = withLadder(helper);
        Restart.run(p, Scope.SUPERNATURAL);
        helper.assertTrue(Restart.run(p, Scope.SUPERNATURAL) != null, "second run");
        var out = new RestartKit.Capture();
        helper.assertTrue(RestartKit.run(p, 2, out, "edit @s restart unseal") == 1, out.text());
        helper.assertTrue(SealedAccess.get(p).isEmpty() && SupernaturalAccess.get(p).skills().contains(HUB_SKILL), "not everything came back");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aRestartQueuedForAnOfflinePlayerIsAppliedOnceAtLogin(GameTestHelper helper) {
        ServerPlayer p = withLadder(helper);
        RestartQueue q = RestartQueue.get(helper.getLevel().getServer());
        q.add(p.getUUID(), Scope.SUPERNATURAL);
        helper.assertTrue(q.has(p.getUUID()), "not queued");
        helper.assertTrue(SupernaturalAccess.get(p).skills().contains(HUB_SKILL), "the queue acted before the login");
        helper.assertTrue(Restart.applyQueued(p), "the login found nothing queued");
        helper.assertTrue(SealedAccess.get(p).has(Sealed.HUB_SKILL, HUB_SKILL) && SupernaturalAccess.get(p).skills().isEmpty(), "the queued restart did not run at login");
        helper.assertTrue(!q.has(p.getUUID()) && !Restart.applyQueued(p), "the queued restart ran twice");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theQueueIsSavedAndKeepsTheWiderScope(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        RestartQueue q = RestartQueue.get(helper.getLevel().getServer());
        q.add(p.getUUID(), Scope.SUPERNATURAL);
        q.add(p.getUUID(), Scope.VAMPIRISM);
        HolderLookup.Provider registries = helper.getLevel().registryAccess();
        CompoundTag saved = q.save(new CompoundTag(), registries);
        RestartQueue loaded = RestartQueue.load(saved, registries);
        helper.assertTrue(loaded.has(p.getUUID()) && loaded.take(p.getUUID()).orElseThrow() == Scope.ALL, "the saved queue lost the entry or narrowed its scope: " + saved);
        q.take(p.getUUID());
        helper.succeed();
    }
}
