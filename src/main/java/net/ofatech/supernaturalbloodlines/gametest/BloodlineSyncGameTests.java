package net.ofatech.supernaturalbloodlines.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.RipperState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;

/**
 * A client must not be able to tell from a packet that something it is never shown has changed (panel round 1, #2): {@code BloodlineAccess.set}
 * sends nothing when the state changed but the view of it did not, as the hidden Ripper state does. A state set again unchanged still sends, as before.
 */
@GameTestHolder(SupernaturalBloodlines.MODID)
@PrefixGameTestTemplate(false)
public final class BloodlineSyncGameTests {
    private BloodlineSyncGameTests() {
    }

    /** How many syncs {@code set} sends: the subject's own, and the one the trackers would get (no fake player tracks, so the spy sees the decision). */
    private static int[] sends(ServerPlayer p, BloodlineState next) {
        int[] n = new int[2];
        BloodlineAccess.overrideSendSpy((to, payload) -> {
            if (to == p) {
                n[0]++;
            }
        });
        BloodlineAccess.overrideOthersSpy((subject, payload) -> {
            if (subject == p) {
                n[1]++;
            }
        });
        try {
            BloodlineAccess.set(p, next);
        } finally {
            BloodlineAccess.overrideSendSpy(null);
            BloodlineAccess.overrideOthersSpy(null);
        }
        return n;
    }

    private static boolean none(int[] n) {
        return n[0] == 0 && n[1] == 0;
    }

    @GameTest(template = "empty")
    public static void aChangeOnlyTheRipperStateHasSendsNothing(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        BloodlineState base = BloodlineState.NONE.toBuilder().ripper(new RipperState(true, true, true, false, 0)).build();
        BloodlineAccess.set(p, base);
        helper.assertTrue(none(sends(p, base.toBuilder().ripper(base.ripper().withKnown(true)).build())), "the hunter-sense mark (known) was sent to the player or to trackers");
        helper.assertTrue(none(sends(p, BloodlineAccess.get(p).toBuilder().ripper(BloodlineAccess.get(p).ripper().withAnimalSince(500)).build())), "the animal clock was sent");
        helper.assertTrue(none(sends(p, BloodlineAccess.get(p).toBuilder().ripper(BloodlineAccess.get(p).ripper().withAwake(false)).build())), "going to sleep was sent");
        helper.assertTrue(BloodlineAccess.get(p).ripper().known() && BloodlineAccess.get(p).ripper().animalSince() == 500, "the state itself was not stored");
        BloodlineAccess.set(p, BloodlineState.NONE);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aVisibleChangeStillSendsOnceAndAStateSetAgainStillSends(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        BloodlineState witch = BloodlineState.NONE.toBuilder().species(Species.WITCH).build();
        int[] visible = sends(p, witch);
        helper.assertTrue(visible[0] == 1 && visible[1] == 1, "a visible change was not sent once to the player and to the trackers: " + visible[0] + "/" + visible[1]);
        int[] again = sends(p, witch);
        helper.assertTrue(again[0] == 1 && again[1] == 1, "a state set again unchanged no longer sends (a caller may rely on the resend)");
        int[] both = sends(p, witch.toBuilder().ripper(new RipperState(true, true, false, false, 0)).species(Species.NONE).build());
        helper.assertTrue(both[0] == 1 && both[1] == 1, "a visible change together with a hidden one was not sent");
        BloodlineAccess.set(p, BloodlineState.NONE);
        helper.succeed();
    }
}
