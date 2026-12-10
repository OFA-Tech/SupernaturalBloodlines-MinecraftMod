package net.ofatech.supernaturalbloodlines.parts.hud.gametest;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.werewolves.api.WReference;
import de.teamlapen.werewolves.api.entities.werewolf.WerewolfForm;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.shared.supernatural.HybridFeed;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.RipperState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.hud.BiteAction;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.hud.bite.BiteService;

/** R110 row 3: a hybrid type in human form feeds its thirst through our own bite. Needs the species part and Werewolves. */
@PrefixGameTestTemplate(false)
public final class BiteHybridGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private BiteHybridGameTests() {
    }

    static ServerPlayer hybrid(GameTestHelper helper, Species species, int thirst) {
        ServerPlayer p = TestPlayers.createDuelist(helper);
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().species(species).thirst(thirst).build());
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(WReference.WEREWOLF_FACTION, 1), "could not make a werewolf");
        BiteGameTests.place(helper, p, 1.5);
        return p;
    }

    private static void clean(ServerPlayer p) {
        BloodlineAccess.set(p, BloodlineState.NONE);
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void hybridHumanFormFeedsThirst(GameTestHelper helper) {
        for (Species s : new Species[] {Species.HYBRID, Species.ORIGINAL_HYBRID, Species.TRIBRID}) {
            ServerPlayer p = hybrid(helper, s, 0);
            PathfinderMob v = BiteGameTests.villager(helper, 2.5);
            int blood = BiteGameTests.blood(v);
            helper.assertTrue(BiteService.actionFor(p) == BiteAction.HYBRID_FEED, s + " bites with " + BiteService.actionFor(p));
            BiteService.Result r = BiteService.press(p, v.getId());
            helper.assertTrue(r.ok(), s + ": the feed was refused: " + r.refusal());
            int lost = blood - BiteGameTests.blood(v);
            // owner 2026-12-10: a sip is Vampirism's: blood only, no hit (a hit's knockback pushed the victim away), and thirst for what was taken
            helper.assertTrue(lost > 0, s + ": the villager lost no blood");
            helper.assertTrue(BloodlineAccess.get(p).thirst() == HybridFeed.thirstFor(lost), s + ": thirst " + BloodlineAccess.get(p).thirst() + " for " + lost + " blood");
            helper.assertTrue(v.getHealth() == v.getMaxHealth() && v.getDeltaMovement().horizontalDistanceSqr() < 1e-6, s + ": the sip hit or pushed the villager");
            v.discard();
            clean(p);
        }
        helper.succeed();
    }

    /** Owner 2026-12-09: holding the key keeps drinking, a sip each SIP_TICKS like Vampirism's feeding; letting go stops it. */
    @GameTest(template = "empty", templateNamespace = NS, timeoutTicks = 200)
    public static void hybridHoldingTheKeyKeepsDrinkingUntilReleased(GameTestHelper helper) {
        ServerPlayer p = hybrid(helper, Species.HYBRID, 0);
        PathfinderMob v = BiteGameTests.villager(helper, 2.5);
        int blood = BiteGameTests.blood(v);
        helper.assertTrue(BiteService.press(p, v.getId()).ok() && BiteService.feeding(p), "the held feed did not start");
        int afterOne = BiteGameTests.blood(v);
        helper.assertTrue(afterOne < blood, "the first sip took nothing");
        BiteService.tickFeed(p);
        helper.assertTrue(BiteGameTests.blood(v) == afterOne, "a second sip came before SIP_TICKS");
        helper.runAfterDelay(BiteService.SIP_TICKS + 1, () -> {
            BiteService.tickFeed(p);
            int afterTwo = BiteGameTests.blood(v);
            helper.assertTrue(afterTwo < afterOne && BloodlineAccess.get(p).thirst() == HybridFeed.thirstFor(blood - afterOne) + HybridFeed.thirstFor(afterOne - afterTwo),
                    "no second sip while held: blood " + afterTwo + ", thirst " + BloodlineAccess.get(p).thirst());
            BiteService.release(p);
            helper.assertFalse(BiteService.feeding(p), "letting go did not stop the feed");
            helper.runAfterDelay(BiteService.SIP_TICKS + 1, () -> {
                BiteService.tickFeed(p);
                helper.assertTrue(BiteGameTests.blood(v) == afterTwo, "it kept drinking after the key was let go");
                v.discard();
                clean(p);
                helper.succeed();
            });
        });
    }

    /** Owner 2026-12-10: a hybrid's drink is Vampirism's blood pool: drinking a creature dry kills it as Vampirism's bite does, and poisonous blood poisons. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void hybridDrinkFollowsVampirismsCreatureBlood(GameTestHelper helper) {
        ServerPlayer p = hybrid(helper, Species.HYBRID, 0);
        PathfinderMob v = BiteGameTests.villager(helper, 2.5);
        var ext = VampirismAPI.getExtendedCreatureVampirism(v).orElseThrow();
        ext.setBlood(1);
        ext.setPoisonousBlood(true);
        helper.assertTrue(BiteService.press(p, v.getId()).ok(), "the feed was refused");
        helper.assertTrue(ext.getBlood() == 0, "Vampirism's pool still holds " + ext.getBlood());
        helper.assertFalse(v.isAlive(), "a creature drunk dry did not die of blood loss as with Vampirism's bite");
        helper.assertTrue(p.hasEffect(net.minecraft.world.effect.MobEffects.POISON), "poisonous blood did not poison the hybrid");
        BiteService.release(p);
        clean(p);
        helper.succeed();
    }

    /** The hybrid feed takes Vampirism blood from the victim like Vampirism's own feeding, so one creature cannot be farmed. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void hybridDrainedVictimGivesNothing(GameTestHelper helper) {
        ServerPlayer p = hybrid(helper, Species.HYBRID, 0);
        PathfinderMob v = BiteGameTests.villager(helper, 2.5);
        VampirismAPI.getExtendedCreatureVampirism(v).orElseThrow().setBlood(0);
        BiteService.Result r = BiteService.press(p, v.getId());
        helper.assertTrue(!r.ok() && r.refusal().endsWith("no_blood"), "a drained villager: " + r);
        helper.assertTrue(BloodlineAccess.get(p).thirst() == 0 && v.getHealth() == v.getMaxHealth(), "a drained victim gave something");
        VampirismAPI.getExtendedCreatureVampirism(v).orElseThrow().setBlood(1);
        helper.assertTrue(BiteService.press(p, v.getId()).ok() && BiteGameTests.blood(v) == 0, "the last blood was not taken: " + BiteGameTests.blood(v));
        // owner 2026-12-10: only what was taken feeds: 1 blood, not a full bite's 2
        helper.assertTrue(BloodlineAccess.get(p).thirst() == HybridFeed.thirstFor(1), "the last 1 blood gave thirst " + BloodlineAccess.get(p).thirst());
        v.discard();
        clean(p);
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void hybridRefusedByAClaim(GameTestHelper helper) throws Exception {
        ServerPlayer p = hybrid(helper, Species.HYBRID, 0);
        PathfinderMob v = BiteGameTests.villager(helper, 2.5);
        int blood = BiteGameTests.blood(v);
        try (AutoCloseable claim = BiteGameTests.cancelAttacks()) {
            BiteService.Result r = BiteService.press(p, v.getId());
            helper.assertTrue(!r.ok() && r.refusal().endsWith("cannot_bite_target"), "a protected victim: " + r);
        }
        helper.assertTrue(BloodlineAccess.get(p).thirst() == 0 && v.getHealth() == v.getMaxHealth() && BiteGameTests.blood(v) == blood
                && BiteService.cooldownLeft(p) == 0, "a refused feed changed something");
        v.discard();
        clean(p);
        helper.succeed();
    }

    /** The half form is transformed (R110 row 1), so a hybrid in it bites with Werewolves and is not fed. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void hybridHalfFormTakesRowOne(GameTestHelper helper) {
        ServerPlayer p = hybrid(helper, Species.HYBRID, 0);
        BiteWerewolfGameTests.switchForm(p, WerewolfForm.HUMAN);
        helper.assertTrue(BiteService.actionFor(p) == BiteAction.WEREWOLF_BITE, "a hybrid in the half form bites with " + BiteService.actionFor(p));
        BiteWerewolfGameTests.switchForm(p, WerewolfForm.NONE);
        clean(p);
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void hybridOutsideTheWerewolfFactionIsNotFed(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createDuelist(helper);
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().species(Species.HYBRID).build());
        BiteGameTests.place(helper, p, 1.5);
        helper.assertTrue(BiteService.actionFor(p) == BiteAction.NONE, "a hybrid with no faction bites with " + BiteService.actionFor(p));
        clean(p);
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void hybridHumanFormPoisonsVampire(GameTestHelper helper) {
        ServerPlayer p = hybrid(helper, Species.HYBRID, 0);
        // the only vampires with blood are players (a vampire mob has no entity_blood), so the victim joins the level as a player
        ServerPlayer vampire = TestPlayers.createDuelist(helper); // the only fake player that other players can hurt
        helper.assertTrue(VampirismAPI.factionPlayerHandler(vampire).setFactionAndLevel(VReference.VAMPIRE_FACTION, 1), "could not make a vampire");
        BiteGameTests.place(helper, vampire, 2.5);
        helper.getLevel().addNewPlayer(vampire);
        boolean pvp = helper.getLevel().getServer().isPvpAllowed();
        helper.getLevel().getServer().setPvpAllowed(true);
        try {
            int blood = VampirismAPI.vampirePlayer(vampire).getBloodStats().getBloodLevel();
            BiteService.Result r = BiteService.press(p, vampire.getId());
            helper.assertTrue(r.ok(), "the feed on a vampire was refused: " + r.refusal());
            helper.assertTrue(vampire.hasEffect(BuiltInRegistries.MOB_EFFECT.getHolder(ResourceLocation.parse(NS + ":hybrid_venom")).orElseThrow()),
                    "the vampire was not poisoned (R42)");
            helper.assertTrue(blood - VampirismAPI.vampirePlayer(vampire).getBloodStats().getBloodLevel() == 2, "the vampire's blood: " + blood + " -> "
                    + VampirismAPI.vampirePlayer(vampire).getBloodStats().getBloodLevel());
            helper.assertTrue(BloodlineAccess.get(p).thirst() == 5, "thirst " + BloodlineAccess.get(p).thirst());
        } finally {
            helper.getLevel().getServer().setPvpAllowed(pvp);
            helper.getLevel().removePlayerImmediately(vampire, Entity.RemovalReason.DISCARDED);
            clean(p);
        }
        helper.succeed();
    }

    /** A player who is not a vampire has no Vampirism blood to bite: like Vampirism's own bite, the feed takes their food level. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void hybridFeedOnAHumanPlayerTakesFood(GameTestHelper helper) {
        ServerPlayer p = hybrid(helper, Species.HYBRID, 0);
        ServerPlayer human = TestPlayers.createDuelist(helper);
        BiteGameTests.place(helper, human, 2.5);
        helper.getLevel().addNewPlayer(human);
        boolean pvp = helper.getLevel().getServer().isPvpAllowed();
        helper.getLevel().getServer().setPvpAllowed(true);
        try {
            int bloodStats = VampirismAPI.vampirePlayer(human).getBloodStats().getBloodLevel();
            int food = human.getFoodData().getFoodLevel();
            BiteService.Result r = BiteService.press(p, human.getId());
            helper.assertTrue(r.ok(), "the feed on a human player was refused: " + r.refusal());
            helper.assertTrue(food - human.getFoodData().getFoodLevel() == 2, "the human's food: " + food + " -> " + human.getFoodData().getFoodLevel());
            helper.assertTrue(VampirismAPI.vampirePlayer(human).getBloodStats().getBloodLevel() == bloodStats, "Vampirism blood stats were drained from a human");
            helper.assertTrue(BloodlineAccess.get(p).thirst() == 5, "thirst " + BloodlineAccess.get(p).thirst());
        } finally {
            helper.getLevel().getServer().setPvpAllowed(pvp);
            helper.getLevel().removePlayerImmediately(human, Entity.RemovalReason.DISCARDED);
            clean(p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void hybridFeedRefusedWhenFull(GameTestHelper helper) {
        ServerPlayer p = hybrid(helper, Species.HYBRID, 20);
        PathfinderMob v = BiteGameTests.villager(helper, 2.5);
        BiteService.Result r = BiteService.press(p, v.getId());
        helper.assertTrue(!r.ok() && r.refusal().endsWith("thirst_full"), "a full thirst: " + r);
        helper.assertTrue(v.getHealth() == v.getMaxHealth(), "a refused feed hurt the villager");
        v.discard();
        clean(p);
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void hybridFeedRefusesBloodless(GameTestHelper helper) {
        ServerPlayer p = hybrid(helper, Species.HYBRID, 0);
        PathfinderMob golem = (PathfinderMob) EntityType.IRON_GOLEM.create(helper.getLevel());
        golem.setNoAi(true);
        Vec3 at = helper.absoluteVec(new Vec3(2.5, 2, 1.5));
        golem.moveTo(at.x, at.y, at.z);
        helper.getLevel().addFreshEntity(golem);
        BiteService.Result r = BiteService.press(p, golem.getId());
        helper.assertTrue(!r.ok() && r.refusal().endsWith("no_blood"), "a golem: " + r);
        helper.assertTrue(BloodlineAccess.get(p).thirst() == 0 && golem.getHealth() == golem.getMaxHealth(), "a refused feed changed something");
        golem.discard();
        clean(p);
        helper.succeed();
    }

    /** R391: a hybrid who carries the Ripper gene is fed by the same bite, and the bite is a Ripper feed (it is not Vampirism's event, so the hook carries it). */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHybridsBiteOnAVillagerWakesTheRipperAndDrainsHim(GameTestHelper helper) {
        ServerPlayer p = hybrid(helper, Species.HYBRID, 0);
        BloodlineAccess.set(p, BloodlineAccess.get(p).toBuilder().ripper(new RipperState(true, true, false, false, 0)).build());
        PathfinderMob v = BiteGameTests.villager(helper, 2.5);
        BiteService.Result r = BiteService.press(p, v.getId());
        helper.assertTrue(r.ok(), "the feed was refused: " + r.refusal());
        helper.assertTrue(BloodlineAccess.get(p).thirst() == 5, "the thirst was not fed: " + BloodlineAccess.get(p).thirst());
        helper.assertTrue(v.isDeadOrDying(), "the villager was not drained whole");
        helper.assertTrue(BloodlineAccess.get(p).ripper().awake() && BloodlineAccess.get(p).revealedGenes().contains(net.ofatech.supernaturalbloodlines.core.bloodline.Genes.RIPPER), "the gene did not wake and show: " + BloodlineAccess.get(p).ripper());
        // Strength now, Remorse when it ends (the Weakness that began with the feed cancelled the Strength)
        helper.assertTrue(p.hasEffect(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST) && !p.hasEffect(net.minecraft.world.effect.MobEffects.WEAKNESS), "no Strength, or Remorse came with it");
        v.discard();
        clean(p);
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHybridsBiteOnACowOnlyStartsTheClockOfAnAwakeRipper(GameTestHelper helper) {
        ServerPlayer asleep = hybrid(helper, Species.HYBRID, 0);
        BloodlineAccess.set(asleep, BloodlineAccess.get(asleep).toBuilder().ripper(new RipperState(true, true, false, false, 0)).build());
        PathfinderMob cow = (PathfinderMob) EntityType.COW.create(helper.getLevel());
        cow.setNoAi(true);
        Vec3 at = helper.absoluteVec(new Vec3(2.5, 2, 1.5));
        cow.moveTo(at.x, at.y, at.z);
        helper.getLevel().addFreshEntity(cow);
        helper.assertTrue(BiteService.press(asleep, cow.getId()).ok(), "the feed on a cow was refused");
        helper.assertTrue(cow.isAlive() && !BloodlineAccess.get(asleep).ripper().awake(), "an animal woke the gene or died: " + BloodlineAccess.get(asleep).ripper());
        PathfinderMob second = (PathfinderMob) EntityType.COW.create(helper.getLevel());
        second.setNoAi(true);
        second.moveTo(at.x, at.y, at.z);
        helper.getLevel().addFreshEntity(second);
        ServerPlayer awake = hybrid(helper, Species.HYBRID, 0);
        BloodlineAccess.set(awake, BloodlineAccess.get(awake).toBuilder().ripper(new RipperState(true, true, true, true, 0)).build());
        helper.assertTrue(BiteService.press(awake, second.getId()).ok(), "the second feed on a cow was refused");
        helper.assertTrue(second.isAlive() && BloodlineAccess.get(awake).ripper().animalSince() > 0, "the animal clock did not start: " + BloodlineAccess.get(awake).ripper());
        cow.discard();
        second.discard();
        clean(asleep);
        clean(awake);
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void hybridFeedIsRateLimited(GameTestHelper helper) {
        ServerPlayer p = hybrid(helper, Species.HYBRID, 0);
        PathfinderMob v = BiteGameTests.villager(helper, 2.5);
        helper.assertTrue(BiteService.press(p, v.getId()).ok(), "the first feed was refused");
        BiteService.Result second = BiteService.press(p, v.getId());
        helper.assertTrue(!second.ok() && second.refusal().endsWith("cooldown") && BloodlineAccess.get(p).thirst() == 5, "a second feed in the same tick: " + second);
        v.discard();
        clean(p);
        helper.succeed();
    }
}
