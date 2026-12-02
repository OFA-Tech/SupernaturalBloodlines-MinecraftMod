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

    private static int sends(ServerPlayer p, BloodlineState next) {
        int[] n = new int[1];
        BloodlineAccess.overrideSendSpy((to, payload) -> {
            if (to == p) {
                n[0]++;
            }
        });
        try {
            BloodlineAccess.set(p, next);
        } finally {
            BloodlineAccess.overrideSendSpy(null);
        }
        return n[0];
    }

    @GameTest(template = "empty")
    public static void aChangeOnlyTheRipperStateHasSendsNothing(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        BloodlineState base = BloodlineState.NONE.toBuilder().ripper(new RipperState(true, true, true, false, 0)).build();
        BloodlineAccess.set(p, base);
        helper.assertTrue(sends(p, base.toBuilder().ripper(base.ripper().withKnown(true)).build()) == 0, "the hunter-sense mark (known) was sent");
        helper.assertTrue(sends(p, BloodlineAccess.get(p).toBuilder().ripper(BloodlineAccess.get(p).ripper().withAnimalSince(500)).build()) == 0, "the animal clock was sent");
        helper.assertTrue(sends(p, BloodlineAccess.get(p).toBuilder().ripper(BloodlineAccess.get(p).ripper().withAwake(false)).build()) == 0, "going to sleep was sent");
        helper.assertTrue(BloodlineAccess.get(p).ripper().known() && BloodlineAccess.get(p).ripper().animalSince() == 500, "the state itself was not stored");
        BloodlineAccess.set(p, BloodlineState.NONE);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aVisibleChangeStillSendsOnceAndAStateSetAgainStillSends(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        BloodlineState witch = BloodlineState.NONE.toBuilder().species(Species.WITCH).build();
        helper.assertTrue(sends(p, witch) == 1, "a visible change was not sent once");
        helper.assertTrue(sends(p, witch) == 1, "a state set again unchanged no longer sends (a caller may rely on the resend)");
        helper.assertTrue(sends(p, witch.toBuilder().ripper(new RipperState(true, true, false, false, 0)).species(Species.NONE).build()) == 1,
                "a visible change together with a hidden one was not sent");
        BloodlineAccess.set(p, BloodlineState.NONE);
        helper.succeed();
    }
}
