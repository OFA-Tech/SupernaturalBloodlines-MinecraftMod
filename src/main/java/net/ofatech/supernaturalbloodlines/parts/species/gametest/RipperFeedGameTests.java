package net.ofatech.supernaturalbloodlines.parts.species.gametest;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.entity.player.vampire.IDrinkBloodContext;
import de.teamlapen.vampirism.api.event.BloodDrinkEvent;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.FeedWindow;
import net.ofatech.supernaturalbloodlines.core.bloodline.RipperRules;
import net.ofatech.supernaturalbloodlines.core.bloodline.RipperState;
import net.ofatech.supernaturalbloodlines.gametest.ServerCycle;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.gametest.RecordingPlayer;
import net.ofatech.supernaturalbloodlines.parts.species.ripper.RipperFeed;
import net.ofatech.supernaturalbloodlines.shared.supernatural.SharedFeed;

/** The Ripper feed (R391-R393): waking, the full drain, Strength and Remorse, the animal diet. */
@PrefixGameTestTemplate(false)
public final class RipperFeedGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final String AWAKE_LINE = "supernaturalbloodlines.ripper.awake";
    private static final String REMORSE_LINE = "supernaturalbloodlines.ripper.remorse";
    private static final RipperState ASLEEP = new RipperState(true, true, false, false, 0);
    private static final RipperState AWAKE = new RipperState(true, true, true, true, 0);

    private RipperFeedGameTests() {
    }

    private static RecordingPlayer carrier(GameTestHelper helper, RipperState state) {
        RecordingPlayer p = RecordingPlayer.create(helper);
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(VReference.VAMPIRE_FACTION, 1), "could not make a vampire");
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().ripper(state).build());
        return p;
    }

    private static Villager villager(GameTestHelper helper) {
        return helper.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(2, 1, 2));
    }

    private static IDrinkBloodContext from(LivingEntity source) {
        return new IDrinkBloodContext() {
            @Override
            public Optional<LivingEntity> getEntity() {
                return Optional.ofNullable(source);
            }

            @Override
            public Optional<ItemStack> getStack() {
                return Optional.empty();
            }

            @Override
            public Optional<BlockState> getBlockState() {
                return Optional.empty();
            }

            @Override
            public Optional<BlockPos> getBlockPos() {
                return Optional.empty();
            }
        };
    }

    /** What Vampirism posts when {@code biter} feeds; returns the event, so the amount the biter ends up with can be read. */
    private static BloodDrinkEvent.PlayerDrinkBloodEvent feed(ServerPlayer biter, LivingEntity victim, int amount) {
        var event = new BloodDrinkEvent.PlayerDrinkBloodEvent(VampirismAPI.vampirePlayer(biter), amount, 0.5f, false, from(victim));
        NeoForge.EVENT_BUS.post(event);
        return event;
    }

    private static RipperState ripper(ServerPlayer p) {
        return BloodlineAccess.get(p).ripper();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theFirstHumanFeedWakesAndDrainsTheVictimWhole(GameTestHelper helper) {
        RecordingPlayer biter = carrier(helper, ASLEEP);
        Villager v = villager(helper);
        var e = feed(biter, v, 2);
        helper.assertTrue(ripper(biter).awake() && ripper(biter).known(), "the first human feed did not wake it: " + ripper(biter));
        helper.assertTrue(v.isDeadOrDying(), "the villager was not drained whole");
        helper.assertTrue(e.getAmount() >= RipperRules.FULL_FEED, "the feed gave " + e.getAmount());
        MobEffectInstance strength = biter.getEffect(MobEffects.DAMAGE_BOOST);
        helper.assertTrue(strength != null && strength.getAmplifier() == 0 && strength.getDuration() <= RipperRules.STRENGTH_TICKS, "no Strength I for 10 s: " + strength);
        helper.assertTrue(!strength.isVisible(), "Strength shows particles, so a bystander can read the gene (D1)");
        // Remorse starts when the feed ends (panel round 1, #11): Strength I (+3) would be cancelled by Weakness I (-4) if they started together
        helper.assertTrue(biter.getEffect(MobEffects.WEAKNESS) == null && biter.getEffect(MobEffects.MOVEMENT_SLOWDOWN) == null, "Remorse started with the feed");
        // the wake line comes with the feed; "Remorse." comes with the Remorse, ten seconds later (panel round 2, #4)
        helper.assertTrue(biter.received(AWAKE_LINE) && !biter.received(REMORSE_LINE), "the biter was told Remorse with the feed: " + biter.heard());
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS, timeoutTicks = 400)
    public static void remorseComesWhenTheStrengthEndsAndHidesItsParticles(GameTestHelper helper) {
        RecordingPlayer biter = carrier(helper, AWAKE);
        feed(biter, villager(helper), 2);
        helper.runAfterDelay(RipperRules.STRENGTH_TICKS - 20, () -> {
            helper.assertTrue(biter.getEffect(MobEffects.WEAKNESS) == null, "Remorse came before the Strength was over");
        });
        helper.runAfterDelay(RipperRules.STRENGTH_TICKS + 10, () -> {
            MobEffectInstance weak = biter.getEffect(MobEffects.WEAKNESS);
            MobEffectInstance slow = biter.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
            helper.assertTrue(weak != null && weak.getAmplifier() == 0 && weak.getDuration() > RipperRules.REMORSE_TICKS - 40 && weak.getDuration() <= RipperRules.REMORSE_TICKS,
                    "no Weakness I for 60 s after the Strength: " + weak);
            helper.assertTrue(slow != null && slow.getAmplifier() == 0 && slow.getDuration() > RipperRules.REMORSE_TICKS - 40 && slow.getDuration() <= RipperRules.REMORSE_TICKS,
                    "no Slowness I for 60 s after the Strength: " + slow);
            helper.assertTrue(!weak.isVisible() && !slow.isVisible(), "Remorse shows particles (D1)");
            helper.assertTrue(biter.countOnActionBar(REMORSE_LINE) == 1 && biter.countInChat(REMORSE_LINE) == 1, "the Remorse line did not come with the Remorse: " + biter.heard());
            helper.succeed();
        });
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aRipperWhoLogsOutInTheTenSecondsStillGetsRemorse(GameTestHelper helper) {
        RecordingPlayer biter = carrier(helper, AWAKE);
        feed(biter, villager(helper), 2);
        helper.assertTrue(biter.getEffect(MobEffects.WEAKNESS) == null, "setup: Remorse came at once");
        // the real event, so removing the logout listener fails this (panel round 2, #11)
        NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent(biter));
        helper.assertTrue(biter.getEffect(MobEffects.WEAKNESS) != null && biter.getEffect(MobEffects.MOVEMENT_SLOWDOWN) != null, "no Remorse after leaving");
        // the connection is closing: the line waits for the next login (panel round 3, #5)
        helper.assertTrue(!biter.received(REMORSE_LINE), "the Remorse line was sent into a closing connection: " + biter.heard());
        NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent(biter));
        helper.assertTrue(biter.countInChat(REMORSE_LINE) == 1 && biter.countOnActionBar(REMORSE_LINE) == 1, "the logout Remorse was not announced at the next login: " + biter.heard());
        NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent(biter));
        helper.assertTrue(biter.countInChat(REMORSE_LINE) == 1, "the owed Remorse line came again at a second login: " + biter.heard());
        helper.succeed();
    }

    /**
     * A stopped server forgets every waiting Remorse: a single-player world opened next in the same JVM gets nothing. The real ServerStoppedEvent is
     * posted, so removing the listener fails this. A clean stop logs the players out first, so this is the defensive clear (a Remorse still waiting at the
     * stop). The first biter is the positive control: a feed queues a Remorse, which leaving gives at once, so a feed that queued nothing fails here and
     * not as a silent pass of the checks on the second biter.
     */
    @GameTest(template = "empty", templateNamespace = NS, timeoutTicks = 400, batch = ServerCycle.BATCH)
    public static void aStoppedServerForgetsTheWaitingRemorse(GameTestHelper helper) {
        RecordingPlayer control = carrier(helper, AWAKE);
        feed(control, villager(helper), 2);
        NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent(control));
        helper.assertTrue(control.getEffect(MobEffects.WEAKNESS) != null, "setup: the feed queued no Remorse");
        RecordingPlayer biter = carrier(helper, AWAKE);
        feed(biter, villager(helper), 2);
        ServerCycle.stopAndStart(helper.getLevel().getServer());
        helper.runAfterDelay(RipperRules.STRENGTH_TICKS + 10, () -> {
            helper.assertTrue(biter.getEffect(MobEffects.WEAKNESS) == null && !biter.received(REMORSE_LINE), "a Remorse queued before the stop still came: " + biter.heard());
            helper.succeed();
        });
    }

    /**
     * The owed line is saved with the player, so a restart between logout and login does not lose it. The logout is posted by hand, standing in for
     * PlayerList.remove; only the stop is real.
     */
    @GameTest(template = "empty", templateNamespace = NS, batch = ServerCycle.BATCH)
    public static void theOwedRemorseLineSurvivesARestart(GameTestHelper helper) {
        RecordingPlayer biter = carrier(helper, AWAKE);
        feed(biter, villager(helper), 2);
        NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent(biter));
        ServerCycle.stopAndStart(helper.getLevel().getServer());
        net.minecraft.nbt.CompoundTag nbt = new net.minecraft.nbt.CompoundTag();
        biter.saveWithoutId(nbt);
        RecordingPlayer back = RecordingPlayer.create(helper);
        back.load(nbt);
        NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent(back));
        helper.assertTrue(back.countInChat(REMORSE_LINE) == 1 && back.countOnActionBar(REMORSE_LINE) == 1, "the owed line was lost with the restart: " + back.heard());
        NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent(back));
        helper.assertTrue(back.countInChat(REMORSE_LINE) == 1, "the owed line came again at a second login: " + back.heard());
        helper.succeed();
    }

    /** A death a later listener saves (a ring, another mod) is no death: the Remorse still comes (panel round 3, #3). */
    @GameTest(template = "empty", templateNamespace = NS, timeoutTicks = 400)
    public static void aDeathSavedByALaterListenerKeepsTheRemorse(GameTestHelper helper) {
        RecordingPlayer biter = carrier(helper, AWAKE);
        feed(biter, villager(helper), 2);
        java.util.function.Consumer<net.neoforged.neoforge.event.entity.living.LivingDeathEvent> save = d -> {
            if (d.getEntity() == biter) {
                d.setCanceled(true);
            }
        };
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOW, false, net.neoforged.neoforge.event.entity.living.LivingDeathEvent.class, save);
        try {
            NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.living.LivingDeathEvent(biter, biter.damageSources().generic()));
        } finally {
            NeoForge.EVENT_BUS.unregister(save);
        }
        helper.runAfterDelay(RipperRules.STRENGTH_TICKS + 10, () -> {
            helper.assertTrue(biter.getEffect(MobEffects.WEAKNESS) != null && biter.getEffect(MobEffects.MOVEMENT_SLOWDOWN) != null,
                    "a death that was saved still dropped the Remorse");
            helper.succeed();
        });
    }

    /** While the player is in no level (the End credits) the Remorse waits; it is not lost with the object it was queued on (panel round 3, #4). */
    @GameTest(template = "empty", templateNamespace = NS, timeoutTicks = 400)
    public static void aRemorseDueWhileThePlayerIsInNoLevelWaitsForThem(GameTestHelper helper) {
        RecordingPlayer old = carrier(helper, AWAKE);
        feed(old, villager(helper), 2);
        old.setRemoved(net.minecraft.world.entity.Entity.RemovalReason.CHANGED_DIMENSION);
        var fresh = new net.neoforged.neoforge.common.util.FakePlayer(helper.getLevel(), new com.mojang.authlib.GameProfile(old.getUUID(), "back-" + old.getUUID().toString().substring(0, 8)));
        VampirismAPI.factionPlayerHandler(fresh).setFactionAndLevel(VReference.VAMPIRE_FACTION, 1);
        helper.runAfterDelay(RipperRules.STRENGTH_TICKS + 10, () -> {
            helper.assertTrue(old.getEffect(MobEffects.WEAKNESS) == null, "the Remorse went to the removed object");
            helper.getLevel().addNewPlayer(fresh);
        });
        helper.runAfterDelay(RipperRules.STRENGTH_TICKS + 20, () -> {
            try {
                helper.assertTrue(fresh.getEffect(MobEffects.WEAKNESS) != null && fresh.getEffect(MobEffects.MOVEMENT_SLOWDOWN) != null,
                        "the Remorse due while the player was in no level was lost");
            } finally {
                helper.getLevel().removePlayerImmediately(fresh, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
            }
            helper.succeed();
        });
    }

    /** A death ends a Remorse still waiting (panel round 2, #12): the respawned player is not punished for the dead one's feed. */
    @GameTest(template = "empty", templateNamespace = NS, timeoutTicks = 400)
    public static void aDeathCancelsTheWaitingRemorse(GameTestHelper helper) {
        RecordingPlayer biter = carrier(helper, AWAKE);
        feed(biter, villager(helper), 2);
        NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.living.LivingDeathEvent(biter, biter.damageSources().generic()));
        helper.runAfterDelay(RipperRules.STRENGTH_TICKS + 10, () -> {
            helper.assertTrue(biter.getEffect(MobEffects.WEAKNESS) == null && biter.getEffect(MobEffects.MOVEMENT_SLOWDOWN) == null && !biter.received(REMORSE_LINE),
                    "a death did not cancel the Remorse: " + biter.heard());
            helper.succeed();
        });
    }

    /** The player object is replaced (respawn after the End, a new connection): the Remorse follows the player, not the object (panel round 2, #5). */
    @GameTest(template = "empty", templateNamespace = NS, timeoutTicks = 400)
    public static void theRemorseFollowsThePlayerWhenTheirObjectIsReplaced(GameTestHelper helper) {
        RecordingPlayer old = carrier(helper, AWAKE);
        feed(old, villager(helper), 2);
        var fresh = new net.neoforged.neoforge.common.util.FakePlayer(helper.getLevel(), new com.mojang.authlib.GameProfile(old.getUUID(), "swap-" + old.getUUID().toString().substring(0, 8)));
        VampirismAPI.factionPlayerHandler(fresh).setFactionAndLevel(VReference.VAMPIRE_FACTION, 1);
        helper.getLevel().addNewPlayer(fresh);
        old.setRemoved(net.minecraft.world.entity.Entity.RemovalReason.CHANGED_DIMENSION);
        helper.runAfterDelay(RipperRules.STRENGTH_TICKS + 10, () -> {
            try {
                helper.assertTrue(fresh.getEffect(MobEffects.WEAKNESS) != null && fresh.getEffect(MobEffects.MOVEMENT_SLOWDOWN) != null,
                        "the Remorse was lost with the old player object");
            } finally {
                helper.getLevel().removePlayerImmediately(fresh, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
            }
            helper.succeed();
        });
    }

    /** The same pair within the window is one bite, whatever happened in between and exactly at the edge (panel round 2, #1, #13). */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void theBiteWindowIsPerPairAndInclusiveAtItsEdge(GameTestHelper helper) {
        RecordingPlayer biter = carrier(helper, AWAKE.withAnimalSince(100_000));
        Villager a = villager(helper);
        Villager b = villager(helper);
        long t0 = 100_000 + RipperRules.DIET_TICKS;
        try {
            RipperFeed.pinNow(t0);
            feed(biter, a, 2); // suppressed: ordinary, and the clock is reset
            helper.assertTrue(a.isAlive() && ripper(biter).animalSince() == 0, "setup: the first bite was not suppressed");
            RipperFeed.pinNow(t0 + 20);
            feed(biter, b, 2); // another victim: a new bite, now a Ripper feed
            helper.assertTrue(b.isDeadOrDying(), "setup: the bite on another victim was not a Ripper feed");
            RipperFeed.pinNow(t0 + 40);
            feed(biter, a, 2); // back to A inside A's window: still A's first decision
            helper.assertTrue(a.isAlive(), "A, B, A inside the window killed A: the bite of A was forgotten when B was bitten");
            RipperFeed.pinNow(t0 + FeedWindow.CHAIN_TICKS);
            feed(biter, a, 2); // exactly the window after A's first touch at t0 + 40 is not needed: sips renew it; this is 60 after the last
            helper.assertTrue(a.isAlive(), "a sip 60 ticks after the last one ended the bite");
            RipperFeed.pinNow(t0 + FeedWindow.CHAIN_TICKS + FeedWindow.CHAIN_TICKS);
            feed(biter, a, 2); // exactly CHAIN_TICKS after the last sip: still the same bite
            helper.assertTrue(a.isAlive(), "a sip exactly CHAIN_TICKS after the last one was a new bite");
            RipperFeed.pinNow(t0 + 2 * FeedWindow.CHAIN_TICKS + FeedWindow.CHAIN_TICKS + 1);
            feed(biter, a, 2); // one tick over: a new bite
            helper.assertTrue(a.isDeadOrDying(), "a sip CHAIN_TICKS + 1 after the last one was still the old bite");
        } finally {
            RipperFeed.pinNow(null);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aSecondHumanFeedIsAlsoARipperFeedAndWakesNothingAgain(GameTestHelper helper) {
        RecordingPlayer biter = carrier(helper, AWAKE);
        Villager v = villager(helper);
        var e = feed(biter, v, 2);
        helper.assertTrue(v.isDeadOrDying() && e.getAmount() >= RipperRules.FULL_FEED, "an awake Ripper's human feed was not a full drain");
        helper.assertTrue(!biter.received(AWAKE_LINE), "the waking line came again");
        helper.assertTrue(ripper(biter).equals(AWAKE), "the state changed: " + ripper(biter));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void animalFeedsNeverWakeAndStartTheClockOnlyWhenAwake(GameTestHelper helper) {
        RecordingPlayer asleep = carrier(helper, ASLEEP);
        RecordingPlayer awake = carrier(helper, AWAKE);
        var cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(2, 1, 2));
        var e1 = feed(asleep, cow, 2);
        helper.assertTrue(ripper(asleep).equals(ASLEEP) && cow.isAlive() && e1.getAmount() == 2, "an animal feed changed something while asleep");
        var e2 = feed(awake, cow, 2);
        helper.assertTrue(ripper(awake).animalSince() > 0 && cow.isAlive() && e2.getAmount() == 2, "an animal feed did not start the clock only: " + ripper(awake));
        long started = ripper(awake).animalSince();
        RipperFeed.pinNow(started + 500);
        try {
            feed(awake, cow, 2);
        } finally {
            RipperFeed.pinNow(null);
        }
        helper.assertTrue(ripper(awake).animalSince() == started, "a second animal feed moved the clock");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void threeAnimalDaysSuppressAndAHumanFeedResets(GameTestHelper helper) {
        RecordingPlayer biter = carrier(helper, AWAKE.withAnimalSince(100_000));
        Villager first = villager(helper);
        RipperFeed.pinNow(100_000 + RipperRules.DIET_TICKS);
        try {
            var e = feed(biter, first, 2);
            helper.assertTrue(first.isAlive() && e.getAmount() == 2 && biter.getEffect(MobEffects.WEAKNESS) == null, "a suppressed feed was still a Ripper feed");
            helper.assertTrue(ripper(biter).animalSince() == 0, "the human feed did not reset the clock: " + ripper(biter));
            Villager second = villager(helper);
            feed(biter, second, 2);
            helper.assertTrue(second.isDeadOrDying(), "the feed after the reset was not a Ripper feed");
        } finally {
            RipperFeed.pinNow(null);
        }
        RecordingPlayer early = carrier(helper, AWAKE.withAnimalSince(100_000));
        Villager v = villager(helper);
        RipperFeed.pinNow(100_000 + RipperRules.DIET_TICKS - 1);
        try {
            feed(early, v, 2);
            helper.assertTrue(v.isDeadOrDying(), "one tick before the three days it was already suppressed");
        } finally {
            RipperFeed.pinNow(null);
        }
        helper.succeed();
    }

    /**
     * Vampirism fires the drink event once per sip while a bite is held: a held bite on one victim is ONE feed for the Ripper (panel round 1, #1).
     * Before the fix the suppressed Ripper's first sip reset the clock and the second sip killed the victim.
     */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHeldBiteIsOneFeedWhateverTheNumberOfSips(GameTestHelper helper) {
        RecordingPlayer biter = carrier(helper, AWAKE.withAnimalSince(100_000));
        Villager v = villager(helper);
        RipperFeed.pinNow(100_000 + RipperRules.DIET_TICKS);
        try {
            var first = feed(biter, v, 2);
            var second = feed(biter, v, 2);
            var third = feed(biter, v, 2);
            helper.assertTrue(v.isAlive() && first.getAmount() == 2 && second.getAmount() == 2 && third.getAmount() == 2,
                    "a later sip of a suppressed bite was a Ripper feed: alive " + v.isAlive() + ", amounts " + first.getAmount() + "/" + second.getAmount() + "/" + third.getAmount());
            helper.assertTrue(!biter.hasEffect(MobEffects.DAMAGE_BOOST) && biter.countInChat(REMORSE_LINE) == 0, "a suppressed bite gave Strength or Remorse");
            helper.assertTrue(ripper(biter).animalSince() == 0, "the bite did not reset the clock: " + ripper(biter));
            // a bite that begins after the gap is a new one: the clock is 0 now, so it is a Ripper feed
            RipperFeed.pinNow(100_000 + RipperRules.DIET_TICKS + FeedWindow.CHAIN_TICKS + 1);
            feed(biter, v, 2);
            helper.assertTrue(v.isDeadOrDying(), "a later, separate bite was not a Ripper feed");
        } finally {
            RipperFeed.pinNow(null);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aRipperBiteDrainsOnceAndItsLaterSipsAreOrdinary(GameTestHelper helper) {
        RecordingPlayer biter = carrier(helper, ASLEEP);
        Villager v = villager(helper);
        var first = feed(biter, v, 2);
        var second = feed(biter, v, 2);
        helper.assertTrue(first.getAmount() >= RipperRules.FULL_FEED && second.getAmount() == 2, "the second sip was a second full feed: " + second.getAmount());
        helper.assertTrue(biter.count(AWAKE_LINE) == 1 && biter.countInChat(REMORSE_LINE) == 0 && biter.countOnActionBar(REMORSE_LINE) == 0,
                "the biter was told twice, or told Remorse with the feed: " + biter.heard());
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aBiteOnAnotherVictimIsANewBite(GameTestHelper helper) {
        RecordingPlayer biter = carrier(helper, AWAKE.withAnimalSince(100_000));
        Villager a = villager(helper);
        Villager b = villager(helper);
        RipperFeed.pinNow(100_000 + RipperRules.DIET_TICKS);
        try {
            feed(biter, a, 2);
            helper.assertTrue(a.isAlive(), "the suppressed bite killed");
            feed(biter, b, 2);
            helper.assertTrue(b.isDeadOrDying(), "a bite on another victim, with the clock reset, was not a Ripper feed");
        } finally {
            RipperFeed.pinNow(null);
        }
        helper.succeed();
    }

    /** The HUD's hybrid bite has no sips but a press every 20 ticks: a press on the same victim within the gap is the same bite. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void twoHudPressesOnOneVictimAreOneFeed(GameTestHelper helper) {
        RecordingPlayer biter = carrier(helper, AWAKE.withAnimalSince(100_000));
        Villager v = villager(helper);
        RipperFeed.pinNow(100_000 + RipperRules.DIET_TICKS);
        try {
            net.ofatech.supernaturalbloodlines.shared.supernatural.RipperFeedHook.bite(biter, v);
            net.ofatech.supernaturalbloodlines.shared.supernatural.RipperFeedHook.bite(biter, v);
            helper.assertTrue(v.isAlive() && !biter.hasEffect(MobEffects.WEAKNESS), "the second press of a suppressed bite was a Ripper feed");
        } finally {
            RipperFeed.pinNow(null);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theClockSurvivesASaveAndReload(GameTestHelper helper) {
        ServerPlayer saved = TestPlayers.create(helper);
        RipperState held = new RipperState(true, true, true, true, 4242);
        BloodlineAccess.set(saved, BloodlineState.NONE.toBuilder().ripper(held).build());
        net.minecraft.nbt.CompoundTag nbt = new net.minecraft.nbt.CompoundTag();
        saved.saveWithoutId(nbt);
        ServerPlayer loaded = TestPlayers.create(helper);
        loaded.load(nbt);
        helper.assertTrue(ripper(loaded).equals(held), "the Ripper state was not saved: " + ripper(loaded));
        helper.assertTrue(RipperRules.suppressed(ripper(loaded), 4242 + RipperRules.DIET_TICKS), "the reloaded clock does not suppress");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void withPvpOffAPlayerIsLeftAtTheFloorAndNeverKilled(GameTestHelper helper) {
        RecordingPlayer biter = carrier(helper, ASLEEP);
        ServerPlayer victim = TestPlayers.createPvpAware(helper);
        TestPlayers.withPvp(helper.getLevel(), false, () -> {
            float floor = (float) (net.ofatech.supernaturalbloodlines.parts.species.SpeciesConfig.forceFeedHealthLimit() * victim.getMaxHealth());
            var e = feed(biter, victim, 2);
            helper.assertTrue(victim.isAlive() && Math.abs(victim.getHealth() - floor) < 0.01f, "the victim was not left at the floor: " + victim.getHealth() + " of " + floor);
            helper.assertTrue(e.getAmount() >= RipperRules.FULL_FEED && ripper(biter).awake(), "the feed on a player did not wake it: " + ripper(biter));
            RipperState before = ripper(biter);
            var again = feed(biter, victim, 2);
            helper.assertTrue(again.getAmount() == 0 && ripper(biter).equals(before) && victim.getHealth() >= floor - 0.01f, "a player at the floor still gave blood");
        });
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aPlayerAtTheFloorDoesNotWakeANewRipperWithPvpOff(GameTestHelper helper) {
        RecordingPlayer biter = carrier(helper, ASLEEP);
        ServerPlayer victim = TestPlayers.createPvpAware(helper);
        victim.setHealth(2f);
        TestPlayers.withPvp(helper.getLevel(), false, () -> {
            var e = feed(biter, victim, 2);
            helper.assertTrue(e.getAmount() == 0 && ripper(biter).equals(ASLEEP) && victim.getHealth() == 2f, "a bite that gave nothing woke the gene or hurt: " + ripper(biter));
        });
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void withPvpOnAPlayerIsDrainedWhole(GameTestHelper helper) {
        RecordingPlayer biter = carrier(helper, AWAKE);
        ServerPlayer victim = TestPlayers.createPvpAware(helper);
        TestPlayers.withPvp(helper.getLevel(), true, () -> {
            feed(biter, victim, 2);
            helper.assertTrue(victim.isDeadOrDying(), "the player was not drained whole with PvP on: " + victim.getHealth());
        });
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aBiteSomethingEmptiedOrProtectedIsNoFeed(GameTestHelper helper) {
        RecordingPlayer biter = carrier(helper, ASLEEP);
        Villager v = villager(helper);
        var emptied = feed(biter, v, 0);
        helper.assertTrue(emptied.getAmount() == 0 && v.isAlive() && ripper(biter).equals(ASLEEP), "a bite that gave nothing was a feed");
        v.setInvulnerable(true);
        var invulnerable = feed(biter, v, 2);
        helper.assertTrue(invulnerable.getAmount() == 2 && v.isAlive() && ripper(biter).equals(ASLEEP) && biter.getEffect(MobEffects.WEAKNESS) == null,
                "an invulnerable victim woke it or gave Remorse: " + ripper(biter));
        v.setInvulnerable(false);
        java.util.function.Consumer<AttackEntityEvent> claim = a -> a.setCanceled(true);
        NeoForge.EVENT_BUS.addListener(AttackEntityEvent.class, claim);
        try {
            var claimed = feed(biter, v, 2);
            helper.assertTrue(claimed.getAmount() == 2 && v.isAlive() && ripper(biter).equals(ASLEEP), "a claimed victim was drained");
        } finally {
            NeoForge.EVENT_BUS.unregister(claim);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS, batch = "ripper_pinned_ghoul_bite")
    public static void theBiteThatCompletesAGhoulsTurningDoesNotWake(GameTestHelper helper) {
        RecordingPlayer ghoul = RecordingPlayer.create(helper);
        Villager first = villager(helper);
        RipperGameTests.pinnedUntilDelay(helper, 0.0, 3, () -> {
            helper.assertTrue(VampirismAPI.factionPlayerHandler(ghoul).setFactionAndLevel(VReference.VAMPIRE_FACTION, 1), "could not make a vampire");
            BloodlineAccess.set(ghoul, BloodlineState.NONE.toBuilder().ghoul(true).turningTicksLeft(1000).build());
            var e = feed(ghoul, first, 2);
            helper.assertTrue(!BloodlineAccess.get(ghoul).ghoul(), "the bite did not complete the turning");
            helper.assertTrue(first.isAlive() && e.getAmount() == 2 && !ripper(ghoul).awake(), "the completing bite was a Ripper feed: " + ripper(ghoul));
        }, () -> {
            helper.assertTrue(ripper(ghoul).gene() && !ripper(ghoul).awake(), "after the turning: " + ripper(ghoul));
            Villager second = villager(helper);
            feed(ghoul, second, 2);
            helper.assertTrue(ripper(ghoul).awake() && second.isDeadOrDying(), "the next human feed did not wake it: " + ripper(ghoul));
        });
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aBottleAndTheWrongVictimsAndAShareAreNoFeed(GameTestHelper helper) {
        RecordingPlayer biter = carrier(helper, ASLEEP);
        var bottle = feed(biter, null, 2);
        helper.assertTrue(bottle.getAmount() == 2 && ripper(biter).equals(ASLEEP), "a drink with no victim was a feed");
        ServerPlayer vampireVictim = RipperGameTests.vampire(helper);
        var vampire = feed(biter, vampireVictim, 2);
        // another rule (R20f) empties a vampire's bite on a vampire: the Ripper rule only has to leave the amount and itself alone
        helper.assertTrue(vampire.getAmount() <= 2 && ripper(biter).equals(ASLEEP) && vampireVictim.isAlive(),
                "a vampire victim was a feed: amount " + vampire.getAmount() + ", state " + ripper(biter) + ", alive " + vampireVictim.isAlive());
        // a Vampirism vampire mob is a vampire, not an animal: an awake Ripper's clock must not start on it (panel round 1, #17)
        net.minecraft.world.entity.Mob mob = (net.minecraft.world.entity.Mob) net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
                .get(net.minecraft.resources.ResourceLocation.parse("vampirism:vampire")).create(helper.getLevel());
        mob.setNoAi(true);
        mob.moveTo(helper.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 2, 2.5)));
        helper.getLevel().addFreshEntity(mob);
        RecordingPlayer awake = carrier(helper, AWAKE);
        var mobFeed = feed(awake, mob, 2);
        helper.assertTrue(ripper(awake).equals(AWAKE) && mobFeed.getAmount() <= 2 && mob.isAlive(),
                "a vampire mob was fed on like an animal or a human: " + ripper(awake) + ", amount " + mobFeed.getAmount());
        mob.discard();
        Villager v = villager(helper);
        int[] amount = new int[1];
        SharedFeed.run(() -> amount[0] = feed(biter, v, 2).getAmount());
        helper.assertTrue(amount[0] == 2 && v.isAlive() && ripper(biter).equals(ASLEEP), "a clan's share was a feed");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aFeedWhileTheSettingIsOffIsAnOrdinaryFeedAndTheGeneIsKept(GameTestHelper helper) {
        RecordingPlayer biter = carrier(helper, AWAKE);
        Villager v = villager(helper);
        net.ofatech.supernaturalbloodlines.parts.species.SpeciesConfig.overrideRipperEnabled(false);
        try {
            var e = feed(biter, v, 2);
            helper.assertTrue(e.getAmount() == 2 && v.isAlive() && ripper(biter).equals(AWAKE), "the setting off still changed a feed");
        } finally {
            net.ofatech.supernaturalbloodlines.parts.species.SpeciesConfig.overrideRipperEnabled(null);
        }
        feed(biter, v, 2);
        helper.assertTrue(v.isDeadOrDying(), "the gene was lost while the setting was off");
        helper.succeed();
    }
}
