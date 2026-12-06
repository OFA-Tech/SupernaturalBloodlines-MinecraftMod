package net.ofatech.supernaturalbloodlines.core.bloodline;

import net.ofatech.supernaturalbloodlines.core.bloodline.Genes.Knowledge;
import org.junit.jupiter.api.Test;

import static net.ofatech.supernaturalbloodlines.core.bloodline.Genes.DOPPELGANGER;
import static net.ofatech.supernaturalbloodlines.core.bloodline.Genes.RIPPER;
import static net.ofatech.supernaturalbloodlines.core.bloodline.Genes.WEREWOLF;
import static org.junit.jupiter.api.Assertions.*;

class GeneViewTest {
    private static BloodlineState carrier() {
        return BloodlineState.NONE.toBuilder()
                .wolf(WolfState.NONE.toBuilder().geneRolled(true).latentGene(true).build())
                .doppelgangerGene(true).doppelgangerRolled(true).build();
    }

    @Test
    void knownLineNeverReachesAClient() {
        BloodlineState s = BloodlineState.NONE.toBuilder().knownLine(java.util.UUID.randomUUID()).build();
        assertNull(net.ofatech.supernaturalbloodlines.core.BloodlineAccess.clientView(s, true).knownLine());
        assertNull(net.ofatech.supernaturalbloodlines.core.BloodlineAccess.clientView(s, false).knownLine());
    }

    /** Only the one bit a client may know (the gene, and only once discovered) is in what is sent: never the roll, the wake or the diet clock. */
    @Test
    void onlyADiscoveredRipperGeneReachesTheSubjectAndNeverAnythingElseOfIt() {
        BloodlineState s = BloodlineState.NONE.toBuilder().ripper(new RipperState(true, true, true, true, 99L)).build();
        assertEquals(RipperState.NONE, net.ofatech.supernaturalbloodlines.core.BloodlineAccess.clientView(s, true, false).ripper(), "undiscovered: nothing");
        assertEquals(RipperState.NONE.withGene(true), net.ofatech.supernaturalbloodlines.core.BloodlineAccess.clientView(Genes.reveal(s, RIPPER), true, false).ripper());
        assertEquals(RipperState.NONE.withGene(true), net.ofatech.supernaturalbloodlines.core.BloodlineAccess.clientView(s, true, true).ripper(), "always: the own value");
        for (boolean always : new boolean[]{false, true}) {
            assertEquals(RipperState.NONE, net.ofatech.supernaturalbloodlines.core.BloodlineAccess.clientView(Genes.revealAll(s), false, always).ripper(),
                    "another player's, always=" + always);
        }
    }

    @Test
    void theListedGenesAreTheSixOfTheGenesPageInOrder() {
        assertEquals(java.util.List.of(WEREWOLF, DOPPELGANGER, RIPPER, Genes.WITCH, Genes.SIPHONER, Genes.VAMPIRE_LINEAGE), Genes.ALL);
        assertEquals(java.util.List.of(WEREWOLF, Genes.WITCH, Genes.SIPHONER, Genes.VAMPIRE_LINEAGE), Genes.GIFTABLE, "the doppelgänger and the Ripper are not giftable");
    }

    @Test
    void theMagicGenesAreUnknownUntilDiscoveredThenYesOrNoAndNeverReachAnyoneElse() {
        BloodlineState witch = BloodlineState.NONE.toBuilder().magic(new MagicGenes(true, false, true, true)).build();
        for (String g : Genes.MAGIC) {
            assertEquals(Knowledge.UNKNOWN, Genes.ofClient(Genes.forClient(witch, true, false), g), g + " undiscovered");
            assertEquals(Knowledge.UNKNOWN, Genes.ofClient(Genes.forClient(Genes.revealAll(witch), false, true), g), g + " of another player");
        }
        BloodlineState view = Genes.forClient(Genes.reveal(witch, Genes.WITCH), true, false);
        assertEquals(Knowledge.TRUE, Genes.ofClient(view, Genes.WITCH));
        assertEquals(Knowledge.UNKNOWN, Genes.ofClient(view, Genes.VAMPIRE_LINEAGE), "an undiscovered gene next to a discovered one");
        assertFalse(view.magic().lineage(), "the undiscovered value must not be in what is sent");
        assertFalse(view.magic().rolled(), "the roll never leaves the server");
        assertEquals(Knowledge.FALSE, Genes.ofClient(Genes.forClient(Genes.reveal(witch, Genes.SIPHONER), true, false), Genes.SIPHONER));
        assertEquals(Knowledge.TRUE, Genes.ofClient(Genes.forClient(witch, true, true), Genes.VAMPIRE_LINEAGE), "always: the own value");
        assertEquals(MagicGenes.NONE, Genes.forClient(Genes.revealAll(witch), false, true).magic(), "nothing of it reaches another player");
    }

    @Test
    void theMagicGenesAreRolledOnlyOnceTheyWereRolled() {
        assertFalse(Genes.rolled(BloodlineState.NONE).contains(Genes.WITCH));
        assertEquals(Genes.MAGIC, Genes.rolled(BloodlineState.NONE.toBuilder().magic(MagicGenes.NONE.withRolled(true)).build()));
    }

    @Test
    void theRipperIsUnknownUntilDiscoveredThenYesOrNo() {
        BloodlineState gene = BloodlineState.NONE.toBuilder().ripper(new RipperState(true, true, false, false, 0)).build();
        BloodlineState none = BloodlineState.NONE.toBuilder().ripper(new RipperState(false, true, false, false, 0)).build();
        assertEquals(Knowledge.UNKNOWN, Genes.ofClient(Genes.forClient(gene, true, false), RIPPER));
        assertEquals(Knowledge.UNKNOWN, Genes.ofClient(Genes.forClient(none, true, false), RIPPER));
        assertEquals(Knowledge.TRUE, Genes.ofClient(Genes.forClient(Genes.reveal(gene, RIPPER), true, false), RIPPER));
        assertEquals(Knowledge.FALSE, Genes.ofClient(Genes.forClient(Genes.reveal(none, RIPPER), true, false), RIPPER));
        assertEquals(Knowledge.TRUE, Genes.ofClient(Genes.forClient(gene, true, true), RIPPER), "always: the own value");
        assertEquals(Knowledge.FALSE, Genes.ofClient(Genes.forClient(none, true, true), RIPPER));
        assertEquals(Knowledge.UNKNOWN, Genes.ofClient(Genes.forClient(Genes.reveal(gene, RIPPER), false, true), RIPPER), "nobody else's");
    }

    @Test
    void theRipperIsRolledOnlyOnceItWasRolled() {
        assertEquals(java.util.List.of(RIPPER), Genes.rolled(BloodlineState.NONE.toBuilder().ripper(RipperState.NONE.withRolled(true)).build()));
        assertFalse(Genes.rolled(BloodlineState.NONE).contains(RIPPER));
        assertTrue(Genes.has(BloodlineState.NONE.toBuilder().ripper(RipperState.NONE.withGene(true)).build(), RIPPER));
    }

    @Test
    void aChangeOnlyInTheRipperLeavesEveryViewEqual() {
        BloodlineState a = BloodlineState.NONE.toBuilder().ripper(new RipperState(true, true, true, false, 0)).build();
        BloodlineState b = a.toBuilder().ripper(new RipperState(true, true, false, true, 777)).build();
        assertNotEquals(a, b);
        for (boolean subject : new boolean[]{false, true}) {
            assertEquals(net.ofatech.supernaturalbloodlines.core.BloodlineAccess.clientView(a, subject, false),
                    net.ofatech.supernaturalbloodlines.core.BloodlineAccess.clientView(b, subject, false), "subject=" + subject);
        }
        assertNotEquals(net.ofatech.supernaturalbloodlines.core.BloodlineAccess.clientView(a, false, false),
                net.ofatech.supernaturalbloodlines.core.BloodlineAccess.clientView(a.toBuilder().species(Species.WITCH).build(), false, false),
                "control: a visible change must differ");
    }

    @Test
    void undiscoveredGenesAreUnknownAndCarryNoValue() {
        BloodlineState view = Genes.forClient(carrier(), true, false);
        assertEquals(Knowledge.UNKNOWN, Genes.ofClient(view, WEREWOLF));
        assertEquals(Knowledge.UNKNOWN, Genes.ofClient(view, DOPPELGANGER));
        assertFalse(view.wolf().latentGene());
        assertFalse(view.doppelgangerGene());
        assertTrue(view.revealedGenes().isEmpty());
    }

    @Test
    void aRevealedGeneShowsItsValueAndTheOtherStaysUnknown() {
        BloodlineState view = Genes.forClient(Genes.reveal(carrier(), DOPPELGANGER), true, false);
        assertEquals(Knowledge.TRUE, Genes.ofClient(view, DOPPELGANGER));
        assertEquals(Knowledge.UNKNOWN, Genes.ofClient(view, WEREWOLF));
        assertFalse(view.wolf().latentGene(), "the werewolf value leaked");
    }

    @Test
    void aRevealedGeneTheSubjectLacksIsFalseNotUnknown() {
        BloodlineState view = Genes.forClient(Genes.revealAll(BloodlineState.NONE), true, false);
        assertEquals(Knowledge.FALSE, Genes.ofClient(view, WEREWOLF));
        assertEquals(Knowledge.FALSE, Genes.ofClient(view, DOPPELGANGER));
    }

    @Test
    void alwaysVisibilityShowsEveryGeneOfTheSubject() {
        BloodlineState view = Genes.forClient(carrier(), true, true);
        assertEquals(Knowledge.TRUE, Genes.ofClient(view, WEREWOLF));
        assertEquals(Knowledge.TRUE, Genes.ofClient(view, DOPPELGANGER));
        assertEquals(Knowledge.FALSE, Genes.ofClient(Genes.forClient(BloodlineState.NONE, true, true), WEREWOLF));
    }

    @Test
    void otherPlayersNeverSeeGenesNotEvenWhenRevealedOrAlways() {
        BloodlineState revealed = Genes.revealAll(carrier());
        for (boolean always : new boolean[]{false, true}) {
            BloodlineState view = Genes.forClient(revealed, false, always);
            assertEquals(Knowledge.UNKNOWN, Genes.ofClient(view, WEREWOLF));
            assertEquals(Knowledge.UNKNOWN, Genes.ofClient(view, DOPPELGANGER));
            assertFalse(view.wolf().latentGene());
            assertFalse(view.doppelgangerGene());
        }
    }

    @Test
    void theRolledFlagsNeverReachTheClient() {
        BloodlineState view = Genes.forClient(Genes.revealAll(carrier()), true, true);
        assertFalse(view.doppelgangerRolled());
        assertFalse(view.wolf().geneRolled());
    }

    @Test
    void revealAddsOnlyRealGenesAndKeepsTheSameStateWhenNothingIsNew() {
        BloodlineState once = Genes.reveal(BloodlineState.NONE, WEREWOLF, "dragon");
        assertEquals(java.util.Set.of(WEREWOLF), once.revealedGenes());
        assertSame(once, Genes.reveal(once, WEREWOLF));
        assertEquals(java.util.Set.copyOf(Genes.ALL), Genes.revealAll(once).revealedGenes());
    }

    @Test
    void serverKnowledgeMatchesWhatTheClientReadsBack() {
        for (boolean wolf : new boolean[]{false, true}) {
            for (boolean doppel : new boolean[]{false, true}) {
                for (boolean always : new boolean[]{false, true}) {
                    BloodlineState s = BloodlineState.NONE.toBuilder()
                            .wolf(WolfState.NONE.toBuilder().latentGene(wolf).build()).doppelgangerGene(doppel).build();
                    for (BloodlineState base : new BloodlineState[]{s, Genes.reveal(s, WEREWOLF), Genes.revealAll(s)}) {
                        BloodlineState view = Genes.forClient(base, true, always);
                        for (String g : Genes.ALL) {
                            assertEquals(Genes.knowledge(base, g, always), Genes.ofClient(view, g), g);
                        }
                    }
                }
            }
        }
    }

    @Test
    void migrationDiscoversAnAlreadyAwakenedWerewolfGeneOnly() {
        WolfState gene = WolfState.NONE.toBuilder().geneRolled(true).latentGene(true).build();
        BloodlineState born = BloodlineState.NONE.toBuilder().wolf(gene.toBuilder().lineage(WolfState.Lineage.BORN).build()).build();
        BloodlineState bound = BloodlineState.NONE.toBuilder().wolf(gene).hybridCurseBound(true).build();
        BloodlineState latent = BloodlineState.NONE.toBuilder().wolf(gene).build();
        BloodlineState bitten = BloodlineState.NONE.toBuilder().wolf(WolfState.NONE.toBuilder().lineage(WolfState.Lineage.BITTEN).build()).build();
        assertEquals(java.util.Set.of(WEREWOLF), Genes.migrateDiscovered(born).revealedGenes());
        assertEquals(java.util.Set.of(WEREWOLF), Genes.migrateDiscovered(bound).revealedGenes());
        assertSame(latent, Genes.migrateDiscovered(latent), "a gene that never awakened stays secret");
        assertSame(bitten, Genes.migrateDiscovered(bitten), "a bitten werewolf has no gene to discover");
    }

    @Test
    void onlyRolledGenesCount() {
        assertTrue(Genes.rolled(BloodlineState.NONE).isEmpty());
        assertEquals(java.util.List.of(WEREWOLF), Genes.rolled(BloodlineState.NONE.toBuilder()
                .wolf(WolfState.NONE.toBuilder().geneRolled(true).build()).build()));
        assertEquals(java.util.List.of(DOPPELGANGER), Genes.rolled(BloodlineState.NONE.toBuilder().doppelgangerRolled(true).build()));
        assertEquals(java.util.List.of(WEREWOLF, DOPPELGANGER), Genes.rolled(carrier()));
        assertEquals(java.util.List.of(WEREWOLF, DOPPELGANGER, RIPPER), Genes.rolled(carrier().toBuilder().ripper(RipperState.NONE.withRolled(true)).build()));
    }

    @Test
    void anUnknownGeneIdIsUnknown() {
        assertEquals(Knowledge.UNKNOWN, Genes.knowledge(carrier(), "dragon", true));
    }
}
