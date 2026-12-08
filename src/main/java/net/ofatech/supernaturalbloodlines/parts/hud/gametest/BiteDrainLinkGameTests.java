package net.ofatech.supernaturalbloodlines.parts.hud.gametest;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.event.BloodDrinkEvent;
import dev.architectury.event.EventResult;
import io.github.manasmods.manascore.network.api.util.Changeable;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.manascore.skill.api.SkillEvents;
import io.github.manasmods.tensura.damage.TensuraDamageTypes;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.artifacts.ArtifactItems;
import net.ofatech.supernaturalbloodlines.parts.hud.HudConfig;
import net.ofatech.supernaturalbloodlines.parts.hud.bite.BiteDrainLink;
import net.ofatech.supernaturalbloodlines.parts.hud.bite.BiteService;
import net.ofatech.supernaturalbloodlines.parts.hud.tensura.WheelActivation;
import net.ofatech.supernaturalbloodlines.shared.tensura.SkillOwners;

/**
 * R870: a vampire-like player with Tensura's Drain skill bites when they Drain, and Drains when their bite works (ours or Vampirism's own suck-blood), once each way
 * and once per feed. Needs Vampirism and Tensura. The vampire cases are here; the hybrid ones (venom, thirst, the gene kill) are in {@link BiteDrainLinkHybridGameTests}.
 */
@PrefixGameTestTemplate(false)
public final class BiteDrainLinkGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final java.util.Map<java.util.UUID, AtomicInteger> BITES = new java.util.concurrent.ConcurrentHashMap<>();

    static {
        BiteService.afterBite((p, action, target) -> BITES.computeIfAbsent(p.getUUID(), k -> new AtomicInteger()).incrementAndGet());
    }

    private BiteDrainLinkGameTests() {
    }

    /** The bites that worked for this player (many GameTests run at once in one batch, so nothing is counted across players). */
    static int bites(ServerPlayer p) {
        AtomicInteger n = BITES.get(p.getUUID());
        return n == null ? 0 : n.get();
    }

    static void resetBites(ServerPlayer p) {
        BITES.remove(p.getUUID());
    }

    /** Counts one player's Drain activations and the sips of their feeds while open. */
    static final class Count implements AutoCloseable {
        private java.util.UUID who;
        final AtomicInteger drains = new AtomicInteger();
        final AtomicInteger sips = new AtomicInteger();
        private final SkillEvents.SkillActivationEvent l = (skill, entity, key, mode) -> {
            if (entity.getUUID().equals(who) && skill.get() != null && BiteDrainLink.DRAIN.equals(skill.get().getSkillId())) {
                drains.incrementAndGet();
            }
            return EventResult.pass();
        };
        private final java.util.function.Consumer<BloodDrinkEvent.PlayerDrinkBloodEvent> sip = e -> {
            if (e.getVampire().getRepresentingEntity().getUUID().equals(who)) {
                sips.incrementAndGet();
            }
        };

        Count(ServerPlayer p) {
            who = p.getUUID();
            SkillEvents.ACTIVATE_SKILL.register(l);
            NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, BloodDrinkEvent.PlayerDrinkBloodEvent.class, sip);
        }

        @Override
        public void close() {
            SkillEvents.ACTIVATE_SKILL.unregister(l);
            NeoForge.EVENT_BUS.unregister(sip);
        }
    }

    static void giveDrain(GameTestHelper helper, ServerPlayer p) {
        helper.assertTrue(SkillOwners.grant(p, SkillAPI.getSkillRegistry().get(BiteDrainLink.DRAIN)), "could not give the player Drain");
    }

    static void faceEast(ServerPlayer p) {
        p.setYRot(-90f);
        p.setYHeadRot(-90f);
        p.setXRot(0f);
    }

    static boolean hasDrain(ServerPlayer p) {
        return SkillAPI.getSkillsFrom(p).getSkill(BiteDrainLink.DRAIN).isPresent();
    }

    /** What Tensura's key does: ManasCore's press of Drain, then its release (Drain acts on the press; the scope lets a skill in no slot through). */
    static boolean useDrain(ServerPlayer p) {
        ManasSkillInstance drain = SkillAPI.getSkillsFrom(p).getSkill(BiteDrainLink.DRAIN).orElseThrow();
        var storage = SkillAPI.getSkillsFrom(p);
        return WheelActivation.scope(p.getUUID(), drain.getSkill(), 0, () -> {
            boolean started = storage.startHoldSkill(drain, 0, 0);
            if (started) {
                storage.handleSkillRelease(drain, 0, 0, false);
            }
            return started;
        });
    }

    static int blood(ServerPlayer p) {
        return VampirismAPI.vampirePlayer(p).getBloodStats().getBloodLevel();
    }

    static ServerPlayer vampire(GameTestHelper helper, boolean drain) {
        ServerPlayer p = BiteGameTests.vampire(helper);
        if (drain) {
            giveDrain(helper, p);
        } else {
            SkillAPI.getSkillsFrom(p).forgetSkill(BiteDrainLink.DRAIN); // the species layer gives a plain vampire Drain with Tensura (R200)
        }
        faceEast(p);
        helper.assertTrue(VampirismAPI.vampirePlayer(p).useBlood(15, true), "could not empty the vampire's blood");
        BiteDrainLink.reset(p);
        resetBites(p);
        return p;
    }

    static void feed(ServerPlayer p, int ticks) {
        for (int i = 0; i < ticks; i++) {
            Feeding.tick(p);
        }
    }

    /** Vampirism's own suck-blood: the key its own client sends, which is the feeding start the Bite key also calls. */
    static void vampirismSuck(ServerPlayer p, Entity target) throws ReflectiveOperationException {
        Object vp = VampirismAPI.vampirePlayer(p);
        vp.getClass().getMethod("biteEntity", int.class).invoke(vp, target.getId());
    }

    /** Drain's press as ManasCore reports it, then the {@code blood_drain} hit it deals: the part of Drain the link listens to, usable on any victim (even a player). */
    static void fireDrainHit(GameTestHelper helper, ServerPlayer p, LivingEntity victim) {
        ManasSkillInstance inst = SkillAPI.getSkillsFrom(p).getSkill(BiteDrainLink.DRAIN).orElseThrow();
        // inside the scope Tensura lets a skill in no slot through, as in useDrain; else an earlier listener of the event answers first and ours never hears of it
        WheelActivation.scope(p.getUUID(), inst.getSkill(), 0, () -> SkillEvents.ACTIVATE_SKILL.invoker().activateSkill(Changeable.of(inst), p, 0, 0));
        helper.assertTrue(victim.hurt(TensuraDamageTypes.getEntityDamageSource(helper.getLevel(), TensuraDamageTypes.BLOOD_DRAIN, p), 2f), "the drain hit did not land");
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aBiteAlsoDrainsOnceNotPerSip(GameTestHelper helper) {
        ServerPlayer p = vampire(helper, true);
        PathfinderMob v = BiteGameTests.villager(helper, 2.5);
        try (Count c = new Count(p)) {
            BiteService.Result r = BiteService.press(p, v.getId());
            helper.assertTrue(r.ok(), "the bite was refused: " + r.refusal());
            feed(p, 120);
            BiteService.release(p);
            helper.assertTrue(c.sips.get() >= 2, "the feed had " + c.sips.get() + " sips, so the test cannot tell once per feed from once per sip");
            helper.assertTrue(c.drains.get() == 1, "Drain was pressed " + c.drains.get() + " times in a feed of " + c.sips.get() + " sips");
        }
        helper.assertTrue(v.getMaxHealth() - v.getHealth() >= 6f, "Drain's hit did not land: the villager took " + (v.getMaxHealth() - v.getHealth()));
        helper.assertTrue(bites(p) == 1, "the bite ran " + bites(p) + " times (a loop)");
        v.discard();
        helper.succeed();
    }

    /** Vampirism's own key: no part of our Bite is called, only its feeding starts, and Drain follows. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void vampirismsOwnSuckBloodDrainsOncePerFeed(GameTestHelper helper) throws ReflectiveOperationException {
        ServerPlayer p = vampire(helper, true);
        PathfinderMob v = BiteGameTests.villager(helper, 2.5);
        int mine = blood(p);
        try (Count c = new Count(p)) {
            vampirismSuck(p, v);
            feed(p, 120);
            BiteService.release(p);
            helper.assertTrue(c.sips.get() >= 2, "the feed had " + c.sips.get() + " sips");
            helper.assertTrue(c.drains.get() == 1, "Drain was pressed " + c.drains.get() + " times in a feed of " + c.sips.get() + " sips");
        }
        helper.assertTrue(bites(p) == 0, "our bite ran for Vampirism's own key");
        helper.assertTrue(blood(p) > mine, "Vampirism's feeding gave no blood");
        helper.assertTrue(v.getHealth() < v.getMaxHealth(), "Drain's hit did not land");
        v.discard();
        helper.succeed();
    }

    /** A second feed on the same victim, after the first ended and the window ran out, is a new feed: one more Drain. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aNewFeedDrainsAgain(GameTestHelper helper) throws ReflectiveOperationException {
        ServerPlayer p = vampire(helper, true);
        PathfinderMob v = BiteGameTests.villager(helper, 2.5);
        try (Count c = new Count(p)) {
            vampirismSuck(p, v);
            feed(p, 60);
            BiteService.release(p);
            helper.assertTrue(c.drains.get() == 1, "the first feed drained " + c.drains.get() + " times");
            BiteDrainLink.reset(p); // the window running out
            vampirismSuck(p, v);
            feed(p, 60);
            BiteService.release(p);
            helper.assertTrue(c.drains.get() == 2, "two feeds drained " + c.drains.get() + " times");
        }
        v.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void drainAlsoBitesOnceThroughVampirismsFeeding(GameTestHelper helper) {
        ServerPlayer p = vampire(helper, true);
        PathfinderMob v = BiteGameTests.villager(helper, 2.5);
        int mine = blood(p);
        int theirs = BiteGameTests.blood(v);
        try (Count c = new Count(p)) {
            helper.assertTrue(useDrain(p), "Drain was refused");
            helper.assertTrue(bites(p) == 1, "the bite ran " + bites(p) + " times");
            helper.assertTrue(BiteService.cooldownLeft(p) > 0, "Drain did not start the bite");
            feed(p, 120);
            BiteService.release(p);
            helper.assertTrue(c.sips.get() >= 2, "the feed had " + c.sips.get() + " sips");
            helper.assertTrue(c.drains.get() == 1, "Drain was pressed " + c.drains.get() + " times (a loop)");
        }
        helper.assertTrue(blood(p) > mine, "Vampirism's blood bar stayed " + mine);
        helper.assertTrue(BiteGameTests.blood(v) < theirs, "the villager's blood stayed " + theirs);
        helper.assertTrue(bites(p) == 1, "the bite ran " + bites(p) + " times at the end");
        v.discard();
        helper.succeed();
    }

    /** The feeding that Drain started has no key to hold: it ends by itself. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aFeedThatDrainStartedEndsByItself(GameTestHelper helper) {
        ServerPlayer p = vampire(helper, true);
        PathfinderMob v = BiteGameTests.villager(helper, 2.5);
        helper.assertTrue(useDrain(p), "Drain was refused");
        helper.assertTrue(net.ofatech.supernaturalbloodlines.parts.hud.action.ActionService.heldId(p, net.ofatech.supernaturalbloodlines.core.hud.Loadout.BITE),
                "setup: the bite is not held");
        // a FakePlayer gets no player tick from the server: the test runs the link's own tick once the time has passed
        helper.runAfterDelay(BiteDrainLink.DRINK_TICKS + 2, () -> {
            BiteDrainLink.tick(p);
            helper.assertTrue(!net.ofatech.supernaturalbloodlines.parts.hud.action.ActionService.heldId(p, net.ofatech.supernaturalbloodlines.core.hud.Loadout.BITE),
                    "the bite is still held after its time");
            v.discard();
            helper.succeed();
        });
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aVampireWithoutDrainIsUnchanged(GameTestHelper helper) throws ReflectiveOperationException {
        ServerPlayer p = vampire(helper, false);
        PathfinderMob v = BiteGameTests.villager(helper, 2.5);
        try (Count c = new Count(p)) {
            helper.assertTrue(BiteService.press(p, v.getId()).ok(), "the bite was refused");
            feed(p, 60);
            BiteService.release(p);
            helper.assertTrue(c.sips.get() >= 1, "the feed gave no sip");
            helper.assertTrue(c.drains.get() == 0, "Drain was pressed for a player who has none");
        }
        helper.assertTrue(!hasDrain(p), "the player was given Drain");
        helper.assertTrue(v.getHealth() == v.getMaxHealth(), "the villager was hurt by a Drain that was never used");
        // a blood_drain hit that Drain's activation did not mark bites nothing, and one from a player who does not own Drain neither
        ServerPlayer q = vampire(helper, false);
        PathfinderMob w = BiteGameTests.villager(helper, 2.5);
        w.hurt(TensuraDamageTypes.getEntityDamageSource(helper.getLevel(), TensuraDamageTypes.BLOOD_DRAIN, q), 2f);
        helper.assertTrue(bites(q) == 0 && BiteService.cooldownLeft(q) == 0, "a blood_drain hit bit through the link");
        v.discard();
        w.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void withTheSwitchOffTheTwoAreApart(GameTestHelper helper) throws ReflectiveOperationException {
        ServerPlayer p = vampire(helper, true);
        PathfinderMob v = BiteGameTests.villager(helper, 2.5);
        ServerPlayer q = vampire(helper, true);
        PathfinderMob w = BiteGameTests.villager(helper, 2.5);
        HudConfig.BITE_DRAIN_LINK.set(false);
        try (Count cp = new Count(p); Count cq = new Count(q)) {
            vampirismSuck(p, v);
            feed(p, 60);
            BiteService.release(p);
            helper.assertTrue(cp.sips.get() >= 1 && cp.drains.get() == 0, "a feed used Drain with the switch off (" + cp.drains.get() + ")");
            helper.assertTrue(useDrain(q), "Drain was refused");
            helper.assertTrue(cq.drains.get() == 1, "Drain ran " + cq.drains.get() + " times");
            helper.assertTrue(bites(q) == 0 && BiteService.cooldownLeft(q) == 0, "Drain bit with the switch off");
        } finally {
            HudConfig.BITE_DRAIN_LINK.set(true);
        }
        v.discard();
        w.discard();
        helper.succeed();
    }

    /** A desiccated vampire cannot bite (R33): Drain still hurts, and the link does not get round the refusal. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aDesiccatedVampireDrainsButDoesNotBite(GameTestHelper helper) {
        if (net.ofatech.supernaturalbloodlines.gametest.PartGate.skipUnlessOn(helper, "artifacts")) {
            return;
        }
        ServerPlayer p = vampire(helper, true);
        PathfinderMob v = BiteGameTests.villager(helper, 2.5);
        p.addEffect(new MobEffectInstance(ArtifactItems.DESICCATED, 600));
        int mine = blood(p);
        int theirs = BiteGameTests.blood(v);
        helper.assertTrue(useDrain(p), "Drain was refused");
        helper.assertTrue(v.getHealth() < v.getMaxHealth(), "Drain's hit did not land");
        helper.assertTrue(BiteService.cooldownLeft(p) == 0, "a desiccated vampire bit through Drain");
        feed(p, 20);
        helper.assertTrue(blood(p) == mine && BiteGameTests.blood(v) == theirs, "blood moved: " + mine + " -> " + blood(p) + ", villager " + theirs + " -> " + BiteGameTests.blood(v));
        v.discard();
        helper.succeed();
    }

    /** A vervain victim keeps vampire blood out (R94), whoever starts the bite: through Drain too. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aVervainVictimGivesNothingToADrainBite(GameTestHelper helper) {
        if (net.ofatech.supernaturalbloodlines.gametest.PartGate.skipUnlessOn(helper, "artifacts")) {
            return;
        }
        ServerPlayer p = vampire(helper, true);
        ServerPlayer victim = TestPlayers.createDuelist(helper); // a human player: Vampirism bites a vampire player not at all, a human by their food
        BiteGameTests.place(helper, victim, 2.5);
        faceEast(victim); // Vampirism bites a player only from behind: the victim looks away from the biter
        helper.getLevel().addNewPlayer(victim);
        victim.addEffect(new MobEffectInstance(ArtifactItems.VERVAIN_EFFECT, 1200));
        boolean pvp = helper.getLevel().getServer().isPvpAllowed();
        try {
            helper.getLevel().getServer().setPvpAllowed(true);
            int mine = blood(p);
            int theirs = victim.getFoodData().getFoodLevel();
            fireDrainHit(helper, p, victim);
            helper.assertTrue(bites(p) == 1, "Drain did not start the bite on the player: " + bites(p));
            feed(p, 20);
            BiteService.release(p);
            helper.assertTrue(blood(p) == mine, "a vervain victim fed the biter: " + mine + " -> " + blood(p));
            helper.assertTrue(victim.getFoodData().getFoodLevel() == theirs, "a vervain victim was drained: " + theirs + " -> " + victim.getFoodData().getFoodLevel());
        } finally {
            helper.getLevel().getServer().setPvpAllowed(pvp);
            helper.getLevel().removePlayerImmediately(victim, Entity.RemovalReason.DISCARDED);
        }
        helper.succeed();
    }
}
