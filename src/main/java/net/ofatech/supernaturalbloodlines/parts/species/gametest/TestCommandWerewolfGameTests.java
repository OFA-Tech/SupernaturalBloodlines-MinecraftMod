package net.ofatech.supernaturalbloodlines.parts.species.gametest;

import de.teamlapen.vampirism.api.VampirismAPI;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.NpcOriginal;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.bloodline.WolfState;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.werewolves.WerewolfFaction;

/** {@code /supernaturalbloodlines edit} for what needs Werewolves: the werewolf species, the hybrid transition, the rank and the spark. Registered only when Werewolves is loaded. */
@PrefixGameTestTemplate(false)
public final class TestCommandWerewolfGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private TestCommandWerewolfGameTests() {
    }

    private static int op(ServerPlayer p, SirelineCommandGameTests.Capture out, String command) {
        return TestCommandGameTests.op(p, out, command);
    }

    private static boolean werewolf(ServerPlayer p) {
        return VampirismAPI.factionPlayerHandler(p).getCurrentFaction() == WerewolfFaction.faction();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theHybridTypesAreMadeThroughTheTransitionAndTheRites(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createMortal(helper);
        var out = new SirelineCommandGameTests.Capture();
        try {
            helper.assertTrue(op(p, out, "species werewolf") == 1 && werewolf(p) && BloodlineAccess.get(p).species() == Species.NONE, "werewolf: " + out.text());
            helper.assertTrue(op(p, out, "species hybrid") == 1 && BloodlineAccess.get(p).species() == Species.HYBRID && werewolf(p)
                    && !BloodlineAccess.get(p).inTransition(), "hybrid: " + out.text());
            helper.assertTrue(op(p, out, "species tribrid") == 1 && BloodlineAccess.get(p).species() == Species.TRIBRID && werewolf(p), "tribrid: " + out.text());
            helper.assertTrue(op(p, out, "species original_hybrid") == 1 && BloodlineAccess.get(p).species() == Species.ORIGINAL_HYBRID && werewolf(p),
                    "original hybrid: " + out.text());
            helper.assertTrue(op(p, out, "species human") == 1 && VampirismAPI.factionPlayerHandler(p).getCurrentFaction() == null
                    && BloodlineAccess.get(p).species() == Species.NONE && BloodlineAccess.get(p).wolf().rank() == WolfState.Rank.NONE, "human again: " + out.text());
        } finally {
            TestCommandGameTests.reset(p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theTransitionStartsCompletesAndFails(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createMortal(helper);
        ServerPlayer doomed = TestPlayers.createMortal(helper);
        var out = new SirelineCommandGameTests.Capture();
        try {
            helper.assertTrue(op(p, new SirelineCommandGameTests.Capture(), "transition start") == 0, "a human started the transition");
            helper.assertTrue(op(p, out, "species werewolf") == 1 && op(p, out, "transition start klaus") == 1, out.text());
            BloodlineState s = BloodlineAccess.get(p);
            helper.assertTrue(s.inTransition() && NpcOriginal.KLAUS.uuid().equals(s.pendingSire()), "the transition did not start with Klaus's blood: " + s);
            helper.assertTrue(op(p, out, "transition time 99") == 1 && BloodlineAccess.get(p).transitionTicksLeft() == 99, "transition time");
            helper.assertTrue(op(p, out, "transition complete") == 1 && BloodlineAccess.get(p).species() == Species.HYBRID && !BloodlineAccess.get(p).inTransition(),
                    "transition complete: " + out.text());

            helper.assertTrue(op(doomed, out, "species werewolf") == 1 && op(doomed, out, "transition start") == 1 && BloodlineAccess.get(doomed).inTransition(), out.text());
            helper.assertTrue(op(doomed, out, "transition fail") == 1 && !BloodlineAccess.get(doomed).inTransition() && doomed.isDeadOrDying(), "transition fail: " + out.text());
        } finally {
            TestCommandGameTests.reset(p);
            TestCommandGameTests.reset(doomed);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theRankAndTheSparkAreSet(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createMortal(helper);
        var out = new SirelineCommandGameTests.Capture();
        try {
            helper.assertTrue(op(p, out, "species werewolf") == 1, out.text());
            helper.assertTrue(op(p, out, "rank alpha") == 1 && BloodlineAccess.get(p).wolf().rank() == WolfState.Rank.ALPHA, "rank alpha: " + out.text());
            helper.assertTrue(op(p, out, "rank omega") == 1 && BloodlineAccess.get(p).wolf().rank() == WolfState.Rank.OMEGA, "rank omega");
            helper.assertTrue(op(p, out, "rank beta") == 1 && BloodlineAccess.get(p).wolf().rank() == WolfState.Rank.BETA, "rank beta");
            helper.assertTrue(op(p, out, "rank none") == 1 && BloodlineAccess.get(p).wolf().rank() == WolfState.Rank.NONE, "rank none");
            helper.assertTrue(op(p, new SirelineCommandGameTests.Capture(), "spark take") == 0, "a spark was taken from someone with none");
            helper.assertTrue(op(p, out, "spark give") == 1 && BloodlineAccess.get(p).wolf().rank() == WolfState.Rank.ALPHA, "spark give makes an Alpha");
            helper.assertTrue(op(p, out, "spark give") == 1 && BloodlineAccess.get(p).wolf().sparks() == 2, "a second spark: " + BloodlineAccess.get(p).wolf());
            helper.assertTrue(op(p, out, "spark take") == 1 && BloodlineAccess.get(p).wolf().sparks() == 1, "spark take");
            helper.assertTrue(op(p, out, "spark take") == 1 && BloodlineAccess.get(p).wolf().rank() == WolfState.Rank.BETA, "the last spark taken makes a Beta");
        } finally {
            TestCommandGameTests.reset(p);
        }
        helper.succeed();
    }
}
