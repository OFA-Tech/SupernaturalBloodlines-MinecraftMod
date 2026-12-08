package net.ofatech.supernaturalbloodlines.parts.supernatural.gametest;

import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Genes;
import net.ofatech.supernaturalbloodlines.core.bloodline.MagicGenes;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.supernatural.net.HubSnapshotPayload;

/**
 * R873, R874: the owner's Genes page lists the witch family and traits from the first login (read from the owner's synced state, so the hub snapshot and the protocol are
 * unchanged), and nobody else ever learns them. No other mod needed.
 */
@PrefixGameTestTemplate(false)
public final class WitchLineHubGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private WitchLineHubGameTests() {
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theOwnerSeesTheLineAtOnceAndNobodyElseSeesAnything(GameTestHelper helper) {
        ServerPlayer owner = TestPlayers.create(helper);
        ServerPlayer other = TestPlayers.create(helper);
        try {
            BloodlineAccess.set(owner, BloodlineState.NONE.toBuilder()
                    .magic(new MagicGenes(false, false, false, true).withLine(Genes.FAMILY_MIKAELSON, Set.of(Genes.TRAIT_FIRST_BORN))).build());
            BloodlineAccess.set(other, BloodlineState.NONE.toBuilder().magic(new MagicGenes(false, false, false, true)).build());
            BloodlineState view = BloodlineAccess.clientView(BloodlineAccess.get(owner), true);
            helper.assertTrue(Genes.ofClient(view, Genes.FAMILY_MIKAELSON) == Genes.Knowledge.TRUE && Genes.ofClient(view, Genes.TRAIT_FIRST_BORN) == Genes.Knowledge.TRUE,
                    "the owner's own line is not in what is sent: " + view.magic() + " " + view.revealedGenes());
            helper.assertTrue(Genes.ofClient(view, Genes.FAMILY_BENNETT) == Genes.Knowledge.FALSE && Genes.ofClient(view, Genes.TRAIT_NECROMANCER) == Genes.Knowledge.FALSE,
                    "what is not carried is not a No");
            helper.assertTrue(Genes.ofClient(view, Genes.WITCH) == Genes.Knowledge.UNKNOWN, "an undiscovered older gene was sent next to the line");
            helper.assertTrue(!view.magic().rolled() && !view.magic().lineRolled(), "the roll flags reached the client");
            BloodlineState unrolled = BloodlineAccess.clientView(BloodlineAccess.get(other), true);
            for (String g : Genes.WITCH_LINE) {
                helper.assertTrue(Genes.ofClient(unrolled, g) == Genes.Knowledge.UNKNOWN, "a line that was never rolled shows " + g);
            }
            BloodlineState seenByOthers = BloodlineAccess.clientView(BloodlineAccess.get(owner), false);
            helper.assertTrue(seenByOthers.magic().equals(MagicGenes.NONE) && seenByOthers.revealedGenes().isEmpty(), "another player's view carries the family: " + seenByOthers.magic());
            HubSnapshotPayload snap = HubSnapshotPayload.of(owner);
            helper.assertTrue(snap.genes().keySet().equals(Set.copyOf(Genes.ALL)), "the hub snapshot's gene map changed shape: " + snap.genes().keySet());
        } finally {
            BloodlineAccess.set(owner, BloodlineState.NONE);
            BloodlineAccess.set(other, BloodlineState.NONE);
        }
        helper.succeed();
    }
}
