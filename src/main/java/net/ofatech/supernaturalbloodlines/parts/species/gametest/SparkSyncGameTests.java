package net.ofatech.supernaturalbloodlines.parts.species.gametest;

import java.util.function.ToIntFunction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.RipperState;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;

/**
 * A change that only touches hidden state sends nothing (panel round 1, #2), but a True Alpha's own spark count lives outside the state (the server counts
 * it live): when the own view has moved since the player was last sent it, the next change, hidden or not, still carries it (panel round 2, #9; round 3, #1).
 */
@PrefixGameTestTemplate(false)
public final class SparkSyncGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private SparkSyncGameTests() {
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHiddenOnlyChangeStillCarriesASparkCountThatMoved(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        int[] sparks = {1};
        int[] sent = new int[1];
        ToIntFunction<ServerPlayer> previous = BloodlineAccess.useOwnSparks(player -> sparks[0]);
        BloodlineAccess.overrideSendSpy((to, payload) -> {
            if (to == p) {
                sent[0]++;
            }
        });
        try {
            BloodlineState base = BloodlineState.NONE.toBuilder().ripper(new RipperState(true, true, true, false, 0)).build();
            BloodlineAccess.set(p, base);
            sent[0] = 0;
            BloodlineAccess.set(p, base.toBuilder().ripper(base.ripper().withKnown(true)).build());
            helper.assertTrue(sent[0] == 0, "a hidden-only change with the same spark count was sent");
            sparks[0] = 3; // a form switch or a config change: nobody called sendTo
            BloodlineAccess.set(p, BloodlineAccess.get(p).toBuilder().ripper(BloodlineAccess.get(p).ripper().withAnimalSince(9)).build());
            helper.assertTrue(sent[0] == 1, "a hidden-only change did not carry the spark count that moved: " + sent[0]);
            BloodlineAccess.set(p, BloodlineAccess.get(p).toBuilder().ripper(BloodlineAccess.get(p).ripper().withAnimalSince(10)).build());
            helper.assertTrue(sent[0] == 1, "the moved spark count was sent twice");
        } finally {
            BloodlineAccess.overrideSendSpy(null);
            BloodlineAccess.useOwnSparks(previous); // exactly what production had: null when the Werewolves layer is off
            BloodlineAccess.set(p, BloodlineState.NONE);
        }
        helper.succeed();
    }

    /** A view sent by syncToSelf counts as sent: the next hidden-only change does not send it again (panel round 4, #5). */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aViewSentBySyncToSelfIsNotSentAgain(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        int[] sparks = {1};
        int[] sent = new int[1];
        ToIntFunction<ServerPlayer> previous = BloodlineAccess.useOwnSparks(player -> sparks[0]);
        BloodlineAccess.overrideSendSpy((to, payload) -> {
            if (to == p) {
                sent[0]++;
            }
        });
        try {
            BloodlineState base = BloodlineState.NONE.toBuilder().ripper(new RipperState(true, true, true, false, 0)).build();
            BloodlineAccess.set(p, base);
            sparks[0] = 3;
            BloodlineAccess.syncToSelf(p); // the moved count goes out here
            sent[0] = 0;
            BloodlineAccess.set(p, base.toBuilder().ripper(base.ripper().withKnown(true)).build());
            helper.assertTrue(sent[0] == 0, "a hidden-only change sent again a view syncToSelf had already sent: " + sent[0]);
        } finally {
            BloodlineAccess.overrideSendSpy(null);
            BloodlineAccess.useOwnSparks(previous);
            BloodlineAccess.set(p, BloodlineState.NONE);
            BloodlineAccess.forgetSent(p.getUUID());
        }
        helper.succeed();
    }
}
