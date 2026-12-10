package net.ofatech.supernaturalbloodlines.parts.hud.gametest;

import static net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.gametest.RiteTestSupport.place;
import static net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.gametest.RiteTestSupport.remove;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.npc.Villager;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.bloodline.WolfState;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.gametest.RecordingPlayer;
import net.ofatech.supernaturalbloodlines.parts.hud.bite.BiteDrainLink;
import net.ofatech.supernaturalbloodlines.parts.hud.bite.BiteService;

/**
 * R870 for the hybrid kinds: a Drain on a target runs the whole bite (the venom, the thirst, the gene kill), exactly once, and a hybrid's bite runs Drain once. Needs
 * Vampirism, Werewolves, Tensura and the species part.
 */
@PrefixGameTestTemplate(false)
public final class BiteDrainLinkHybridGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final WolfState GENE = WolfState.NONE.toBuilder().geneRolled(true).latentGene(true).build();

    private BiteDrainLinkHybridGameTests() {
    }

    private static ServerPlayer hybrid(GameTestHelper helper, Species species, int thirst) {
        ServerPlayer p = BiteHybridGameTests.hybrid(helper, species, thirst);
        BiteDrainLinkGameTests.giveDrain(helper, p);
        BiteDrainLinkGameTests.faceEast(p);
        BiteDrainLink.reset(p);
        BiteDrainLinkGameTests.resetBites(p);
        return p;
    }

    private static void clean(ServerPlayer p) {
        BloodlineAccess.set(p, BloodlineState.NONE);
    }

    /** Drain on a villager is the hybrid's feed once: +5 thirst, not +10, and the villager loses 2 blood. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void drainFillsAHybridsThirstByExactlyOneBite(GameTestHelper helper) {
        for (Species s : new Species[] {Species.HYBRID, Species.ORIGINAL_HYBRID, Species.TRIBRID}) {
            ServerPlayer p = hybrid(helper, s, 0);
            PathfinderMob v = BiteGameTests.villager(helper, 2.5);
            int blood = BiteGameTests.blood(v);
            try (BiteDrainLinkGameTests.Count c = new BiteDrainLinkGameTests.Count(p)) {
                helper.assertTrue(BiteDrainLinkGameTests.useDrain(p), s + ": Drain was refused");
                helper.assertTrue(c.drains.get() == 1, s + ": Drain was pressed " + c.drains.get() + " times (a loop)");
            }
            helper.assertTrue(BiteDrainLinkGameTests.bites(p) == 1, s + ": the bite ran " + BiteDrainLinkGameTests.bites(p) + " times");
            helper.assertTrue(BloodlineAccess.get(p).thirst() == 5, s + ": thirst " + BloodlineAccess.get(p).thirst());
            helper.assertTrue(blood - BiteGameTests.blood(v) == 2, s + ": the villager lost " + (blood - BiteGameTests.blood(v)) + " blood");
            v.discard();
            clean(p);
        }
        helper.succeed();
    }

    /** The other way: the hybrid's own Bite presses Drain once, and Drain's hit does not feed a second time. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHybridsBiteDrainsOnceAndFeedsOnce(GameTestHelper helper) {
        ServerPlayer p = hybrid(helper, Species.HYBRID, 0);
        PathfinderMob v = BiteGameTests.villager(helper, 2.5);
        try (BiteDrainLinkGameTests.Count c = new BiteDrainLinkGameTests.Count(p)) {
            BiteService.Result r = BiteService.press(p, v.getId());
            helper.assertTrue(r.ok(), "the feed was refused: " + r.refusal());
            helper.assertTrue(c.drains.get() == 1, "Drain was pressed " + c.drains.get() + " times");
        }
        helper.assertTrue(BiteDrainLinkGameTests.bites(p) == 1, "the bite ran " + BiteDrainLinkGameTests.bites(p) + " times (a loop)");
        helper.assertTrue(BloodlineAccess.get(p).thirst() == 5, "thirst " + BloodlineAccess.get(p).thirst());
        // owner 2026-12-10: the sip takes blood, not health, as Vampirism's does; only Drain hits
        helper.assertTrue(Math.abs(v.getMaxHealth() - v.getHealth() - 6f) < 0.01f, "the villager took " + (v.getMaxHealth() - v.getHealth()) + ", not Drain's 6");
        v.discard();
        clean(p);
        helper.succeed();
    }

    /** R42: a hybrid's bite poisons a vampire. Through Drain it must too, with the vampire's blood taken by the bite and the thirst filled once. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHybridsDrainPoisonsAVampire(GameTestHelper helper) {
        ServerPlayer p = hybrid(helper, Species.HYBRID, 0);
        ServerPlayer vampire = TestPlayers.createDuelist(helper);
        helper.assertTrue(VampirismAPI.factionPlayerHandler(vampire).setFactionAndLevel(VReference.VAMPIRE_FACTION, 1), "could not make a vampire");
        BiteGameTests.place(helper, vampire, 2.5);
        helper.getLevel().addNewPlayer(vampire);
        boolean pvp = helper.getLevel().getServer().isPvpAllowed();
        helper.getLevel().getServer().setPvpAllowed(true);
        try {
            int blood = BiteDrainLinkGameTests.blood(vampire);
            BiteDrainLinkGameTests.fireDrainHit(helper, p, vampire);
            helper.assertTrue(BiteDrainLinkGameTests.bites(p) == 1, "the bite ran " + BiteDrainLinkGameTests.bites(p) + " times");
            helper.assertTrue(vampire.hasEffect(BuiltInRegistries.MOB_EFFECT.getHolder(ResourceLocation.parse(NS + ":hybrid_venom")).orElseThrow()),
                    "the vampire was not poisoned (R42)");
            helper.assertTrue(blood - BiteDrainLinkGameTests.blood(vampire) == 2, "the vampire's blood: " + blood + " -> " + BiteDrainLinkGameTests.blood(vampire));
            helper.assertTrue(BloodlineAccess.get(p).thirst() == 5, "thirst " + BloodlineAccess.get(p).thirst());
        } finally {
            helper.getLevel().getServer().setPvpAllowed(pvp);
            helper.getLevel().removePlayerImmediately(vampire, Entity.RemovalReason.DISCARDED);
            clean(p);
        }
        helper.succeed();
    }

    /** A claim or PvP mod that refuses the attack refuses the bite behind Drain too: nothing is fed. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aClaimRefusesTheHybridBiteBehindDrain(GameTestHelper helper) throws Exception {
        ServerPlayer p = hybrid(helper, Species.HYBRID, 0);
        PathfinderMob v = BiteGameTests.villager(helper, 2.5);
        int blood = BiteGameTests.blood(v);
        try (AutoCloseable claim = BiteGameTests.cancelAttacks()) {
            helper.assertTrue(BiteDrainLinkGameTests.useDrain(p), "Drain was refused");
        }
        helper.assertTrue(BiteDrainLinkGameTests.bites(p) == 0 && BloodlineAccess.get(p).thirst() == 0 && BiteGameTests.blood(v) == blood
                && BiteService.cooldownLeft(p) == 0, "a protected victim was bitten through Drain");
        v.discard();
        clean(p);
        helper.succeed();
    }

    /** R24: a vampire with the werewolf gene who drinks a villager dry by Drain awakens as a bound hybrid, as with the Bite key. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aDrainDrinkKillAwakensTheGene(GameTestHelper helper) {
        RecordingPlayer p = RecordingPlayer.create(helper);
        place(helper, p);
        VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(VReference.VAMPIRE_FACTION, 1);
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().wolf(GENE).build());
        BiteDrainLinkGameTests.giveDrain(helper, p);
        BiteDrainLinkGameTests.faceEast(p);
        BiteDrainLink.reset(p);
        try {
            Villager v = helper.spawn(EntityType.VILLAGER, new BlockPos(1, 1, 1));
            v.setPos(p.getX() + 1.5, p.getY(), p.getZ());
            VampirismAPI.getExtendedCreatureVampirism(v).orElseThrow().setBlood(1);
            helper.assertTrue(BiteDrainLinkGameTests.useDrain(p), "Drain was refused");
            for (int i = 0; i < 120 && !v.isDeadOrDying(); i++) {
                Feeding.tick(p);
            }
            helper.assertTrue(v.isDeadOrDying(), "the villager was not drunk dry");
            BloodlineState s = BloodlineAccess.get(p);
            helper.assertTrue(s.species() == Species.HYBRID && s.hybridCurseBound(), "species " + s.species() + ", bound " + s.hybridCurseBound());
            helper.assertTrue(p.received("supernaturalbloodlines.gene.awakened_as_hybrid"), "no chat line, heard " + p.heard());
        } finally {
            remove(helper, p);
            BloodlineAccess.set(p, BloodlineState.NONE);
        }
        helper.succeed();
    }
}
