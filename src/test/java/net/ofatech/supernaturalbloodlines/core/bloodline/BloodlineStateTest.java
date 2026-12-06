package net.ofatech.supernaturalbloodlines.core.bloodline;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class BloodlineStateTest {
    private static BloodlineState decode(String json) {
        return BloodlineState.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).getOrThrow();
    }

    @Test
    void roundTripsThroughCodec() {
        WolfState wolf = new WolfState(WolfState.Lineage.BITTEN, WolfState.Rank.BETA, true, true, true,
                UUID.fromString("00000000-0000-0000-0000-0000000000c3"), 777L, 12, true, Set.of("a", "b"));
        BloodlineState s = new BloodlineState(Species.TRIBRID, true, UUID.fromString("00000000-0000-0000-0000-0000000000a1"),
                true, true, 123L, UUID.fromString("00000000-0000-0000-0000-0000000000b2"), 50, 999L, 7, "x:y",
                4, true, 888L, true, wolf, Set.of("tensura:drain", "tensura:charm"),
                UUID.fromString("00000000-0000-0000-0000-0000000000a1"), true, 5000L, 12000, true, true,
                Set.of(Genes.WEREWOLF, Genes.DOPPELGANGER), UUID.fromString("00000000-0000-0000-0000-0000000000d4"),
                new RipperState(true, true, true, true, 777L), new MagicGenes(true, false, true, true));

        JsonElement json = BloodlineState.CODEC.encodeStart(JsonOps.INSTANCE, s).getOrThrow();
        assertEquals(s, BloodlineState.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
    }

    @Test
    void aSaveFromBeforeTheMagicGenesLoadsWithNoneRolled() {
        assertEquals(MagicGenes.NONE, decode("{\"species\":\"WITCH\"}").magic());
        assertFalse(decode("{\"species\":\"WITCH\"}").magic().rolled(), "an old witch is migrated at login, so it must read as not rolled");
    }

    @Test
    void knownLineRoundTripsAndOldSavesLoad() {
        UUID u = UUID.fromString("00000000-0000-0000-0000-0000000000d4");
        BloodlineState s = BloodlineState.NONE.toBuilder().knownLine(u).build();
        JsonElement json = BloodlineState.CODEC.encodeStart(JsonOps.INSTANCE, s).getOrThrow();
        assertEquals(u, BloodlineState.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow().knownLine());
        assertNull(decode("{\"species\":\"ORIGINAL\"}").knownLine());
    }

    @Test
    void noneRoundTrips() {
        JsonElement json = BloodlineState.CODEC.encodeStart(JsonOps.INSTANCE, BloodlineState.NONE).getOrThrow();
        assertEquals(BloodlineState.NONE, BloodlineState.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
    }

    @Test
    void anAugustineRoundTripsAndOneRolledBackToABuildWithoutThemLoadsAsNone() {
        BloodlineState s = BloodlineState.NONE.toBuilder().species(Species.AUGUSTINE).sire(java.util.UUID.fromString("00000000-0000-0000-0000-0000000000a1")).build();
        JsonElement json = BloodlineState.CODEC.encodeStart(JsonOps.INSTANCE, s).getOrThrow();
        assertEquals(s, BloodlineState.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
        assertEquals(Species.AUGUSTINE, decode("{\"species\":\"AUGUSTINE\"}").species());
        // an older build knows no AUGUSTINE: its lenient codec reads an unknown species as NONE (see the next test)
        assertEquals(Species.NONE, decode("{\"species\":\"AUGUSTINE_FROM_THE_FUTURE\"}").species());
    }

    @Test
    void unknownSpeciesDecodesToNone() {
        assertEquals(Species.NONE, decode("{\"species\":\"DRAGON\"}").species());
    }

    @Test
    void unknownWolfEnumsDecodeToNone() {
        WolfState w = decode("{\"wolf\":{\"lineage\":\"MOONCHILD\",\"rank\":\"EMPEROR\"}}").wolf();
        assertEquals(WolfState.Lineage.NONE, w.lineage());
        assertEquals(WolfState.Rank.NONE, w.rank());
    }

    @Test
    void missingFieldsDecodeToDefaults() {
        assertEquals(BloodlineState.NONE, decode("{}"));
        assertEquals(20, decode("{\"species\":\"HYBRID\"}").thirst());
        assertEquals(WolfState.NONE, decode("{\"species\":\"HYBRID\"}").wolf());
    }

    @Test
    void malformedFieldFallsBackToItsDefaultInsteadOfFailing() {
        BloodlineState s = decode("{\"species\":\"HYBRID\",\"sire\":\"not-a-uuid\",\"thirst\":\"lots\","
                + "\"mark_kills\":7,\"wolf\":{\"rank\":\"BETA\",\"pack_alpha\":42,\"defender_kills\":\"x\"}}");
        assertEquals(Species.HYBRID, s.species());
        assertNull(s.sire());
        assertEquals(20, s.thirst());
        assertEquals(7, s.markKills());
        assertEquals(WolfState.Rank.BETA, s.wolf().rank());
        assertNull(s.wolf().packAlpha());
        assertEquals(0, s.wolf().defenderKills());
    }

    @Test
    void thirstIsClampedToZeroToTwenty() {
        assertEquals(20, BloodlineState.NONE.toBuilder().thirst(99).build().thirst());
        assertEquals(0, BloodlineState.NONE.toBuilder().thirst(-5).build().thirst());
        assertEquals(20, decode("{\"thirst\":500}").thirst());
    }

    @Test
    void speciesChangeStampsTurnedAt() {
        Outcome o = BloodlineRules.apply(BloodlineState.NONE, BloodlineEvent.RITE_OF_IMMORTALITY,
                BloodlineContext.defaults().withGameTime(500));
        assertEquals(500, o.state().turnedAt());
    }

    @Test
    void geneFieldsRoundTripAndOldSavesGetNoGenes() {
        BloodlineState s = BloodlineState.NONE.toBuilder().doppelgangerGene(true).doppelgangerRolled(true)
                .revealedGenes(Set.of(Genes.DOPPELGANGER)).build();
        JsonElement json = BloodlineState.CODEC.encodeStart(JsonOps.INSTANCE, s).getOrThrow();
        BloodlineState back = BloodlineState.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
        assertEquals(s, back);
        assertTrue(back.doppelgangerGene() && back.doppelgangerRolled());
        assertEquals(Set.of(Genes.DOPPELGANGER), back.revealedGenes());

        BloodlineState old = decode("{\"species\":\"WITCH\",\"wolf\":{\"gene_rolled\":true,\"latent_gene\":true},\"ghoul\":true}");
        assertFalse(old.doppelgangerGene());
        assertFalse(old.doppelgangerRolled(), "an old save must roll the gene on its next login");
        assertTrue(old.revealedGenes().isEmpty());
        assertTrue(old.wolf().latentGene());
    }

    @Test
    void turningFieldsRoundTripAndOldSavesGetDefaults() {
        BloodlineState s = BloodlineState.NONE.toBuilder().ghoul(true).vampireBloodUntil(9000L).turningTicksLeft(1234).build();
        JsonElement json = BloodlineState.CODEC.encodeStart(JsonOps.INSTANCE, s).getOrThrow();
        BloodlineState back = BloodlineState.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
        assertEquals(s, back);
        assertTrue(back.ghoul());
        assertTrue(back.inTurning());
        // a save from before plan 11 has none of the keys
        BloodlineState old = decode("{\"species\":\"HYBRID\"}");
        assertFalse(old.ghoul());
        assertFalse(old.inTurning());
        assertEquals(0, old.vampireBloodUntil());
        // junk falls back, and negatives are clamped
        BloodlineState junk = decode("{\"ghoul\":\"yes\",\"vampire_blood_until\":\"x\",\"turning_ticks_left\":-5}");
        assertFalse(junk.ghoul());
        assertEquals(0, junk.vampireBloodUntil());
        assertEquals(0, junk.turningTicksLeft());
    }

    private static final UUID SIRE_A = UUID.fromString("00000000-0000-0000-0000-0000000000a1");
    private static final UUID SIRE_B = UUID.fromString("00000000-0000-0000-0000-0000000000b2");

    @Test
    void severedSireOnlyCountsWhileItIsTheSire() {
        BloodlineState severed = BloodlineState.NONE.toBuilder().sire(SIRE_A).severedSire(SIRE_A).build();
        assertTrue(severed.bondBroken());
        assertNull(severed.boundSire());
        assertEquals(SIRE_A, severed.sire());

        BloodlineState bound = BloodlineState.NONE.toBuilder().sire(SIRE_A).build();
        assertFalse(bound.bondBroken());
        assertEquals(SIRE_A, bound.boundSire());

        // a new sire, or none, ends it; the same sire coming back after none is a fresh bond
        assertFalse(severed.toBuilder().sire(SIRE_B).build().bondBroken());
        BloodlineState cleared = severed.toBuilder().sire(null).build();
        assertFalse(cleared.bondBroken());
        assertFalse(cleared.toBuilder().sire(SIRE_A).build().bondBroken());
        // a flag with no sire is dropped
        assertFalse(BloodlineState.NONE.toBuilder().severedSire(SIRE_A).build().bondBroken());
    }

    @Test
    void severedSireRoundTrips() {
        BloodlineState severed = BloodlineState.NONE.toBuilder().sire(SIRE_A).severedSire(SIRE_A).build();
        JsonElement json = BloodlineState.CODEC.encodeStart(JsonOps.INSTANCE, severed).getOrThrow();
        assertEquals(severed, BloodlineState.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
        assertTrue(BloodlineState.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow().bondBroken());
    }
}
