package net.ofatech.supernaturalbloodlines.parts.species.ripper;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.event.BloodDrinkEvent;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.FeedWindow;
import net.ofatech.supernaturalbloodlines.core.bloodline.Genes;
import net.ofatech.supernaturalbloodlines.core.bloodline.RipperRules;
import net.ofatech.supernaturalbloodlines.core.bloodline.RipperState;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesConfig;
import net.ofatech.supernaturalbloodlines.parts.species.turning.TurningHandler;
import net.ofatech.supernaturalbloodlines.shared.supernatural.SharedFeed;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.VisibleForTesting;

/**
 * What a feed does to a Ripper (R391-R393). Vampirism's bite event is noted at HIGH for a biter who is a carrier with the gene at that moment (so the
 * bite that completes a Ghoul's turning, whose biter is not a carrier yet, is never a Ripper feed), and acted on at LOW, only while the bite still gives
 * something: whatever emptied it before (vervain, the Ash Dagger) wins. A drunk bottle has no victim and a clan's share is not a feed.
 */
public final class RipperFeed {
    public static final String AWAKE = "supernaturalbloodlines.ripper.awake";
    public static final String REMORSE = "supernaturalbloodlines.ripper.remorse";
    private static final Set<BloodDrinkEvent.PlayerDrinkBloodEvent> NOTED = Collections.newSetFromMap(new IdentityHashMap<>());
    /** One bite is a (biter, victim) pair, as for Keen Fangs and the Augustine: A, B, A inside the window keeps A's first decision. */
    private record Pair(UUID biter, UUID victim) {
    }

    /** What the first sip of a bite decided, and the last game time a sip or press touched it. Server thread only. */
    private record Bite(long last, boolean ripper) {
    }

    private static final Map<Pair, Bite> BITES = new HashMap<>();

    /** A Remorse waiting for its time: when the Strength of the feed ends, and the player object last seen (a fallback when no level has the player). */
    private record Pending(long at, ServerPlayer last) {
    }

    /**
     * By player id, not by object: a respawn or a new connection replaces the object. Server thread only.
     * shortcut: memory only. A clean stop logs players out first, so their Remorse is given at logout and the owed line saved; only a crash or a kill loses a
     * Remorse still waiting (the 10 s, or a player in the End credits). Save it with the player if that matters.
     */
    private static final Map<UUID, Pending> REMORSE_AT = new HashMap<>();
    /**
     * Persistent-data flag of a player given a Remorse as they left: the line is told at their next login, a restart in between or not. Written at logout
     * and read at login, with no respawn between, so the player's root data is the right place.
     */
    private static final String OWES_LINE = SupernaturalBloodlines.MODID + ":ripper_owes_remorse_line";
    private static volatile Long pinnedNow;

    private RipperFeed() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, RipperFeed::note);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, RipperFeed::act);
        // an entry is made and used within one bite; a bite cancelled in between must not leave one behind
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            NOTED.clear();
            dueRemorse(e.getServer(), e.getServer().overworld().getGameTime());
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            UUID id = e.getEntity().getUUID();
            BITES.keySet().removeIf(k -> k.biter().equals(id));
            if (e.getEntity() instanceof ServerPlayer p) {
                remorseOnLogout(p);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p && p.getPersistentData().getBoolean(OWES_LINE)) {
                p.getPersistentData().remove(OWES_LINE);
                announce(p);
            }
        });
        // a single-player JVM outlives its server: a world opened next must not inherit this one's bites or Remorse
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> serverStopped());
        // a death ends a Remorse still waiting: the respawned player is not punished for the dead one's feed. LOWEST and not on a cancelled event, as
        // TurningHandler's real death: a death something saves (a ring, another mod) is no death
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, LivingDeathEvent.class, e -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                REMORSE_AT.remove(p.getUUID());
            }
        });
    }

    /**
     * Forgets every bite and waiting Remorse (the server stopped). A clean stop logs the players out first, so their Remorse was already given; this is the
     * defensive clear for the next world of a single-player JVM.
     */
    private static void serverStopped() {
        NOTED.clear();
        BITES.clear();
        REMORSE_AT.clear();
    }

    /** For tests: pins the game time the diet is measured in; null clears it. */
    @VisibleForTesting
    public static void pinNow(@Nullable Long now) {
        pinnedNow = now;
    }

    /** The one question: does a feed by this player count for a Ripper? Setting on, the gene, and a carrier right now (a Ghoul in the turning is not). */
    private static boolean counts(ServerPlayer p) {
        return SpeciesConfig.ripperEnabled() && BloodlineAccess.get(p).ripper().gene() && RipperLifecycle.isCarrier(p);
    }

    private static void note(BloodDrinkEvent.PlayerDrinkBloodEvent e) {
        if (e.getVampire().getRepresentingEntity() instanceof ServerPlayer p && counts(p)) {
            NOTED.add(e);
        }
    }

    /** The HUD's hybrid bite does not go through Vampirism's event; {@link RipperFeedHook} calls this (the amount is the hybrid's own, not blood). */
    public static void hudBite(ServerPlayer p, LivingEntity victim) {
        if (counts(p)) {
            bite(p, victim, 0);
        }
    }

    private static void act(BloodDrinkEvent.PlayerDrinkBloodEvent e) {
        if (!NOTED.remove(e) || SharedFeed.active() || e.getAmount() <= 0) {
            return;
        }
        LivingEntity victim = e.getBloodSource().getEntity().orElse(null);
        if (victim != null && victim != e.getVampire().getRepresentingEntity() && e.getVampire().getRepresentingEntity() instanceof ServerPlayer p) {
            e.setAmount(bite(p, victim, e.getAmount()));
        }
    }

    /**
     * One bite on {@code victim}: updates the gene's state and, for a Ripper feed, drains the victim, gives Strength, queues the Remorse and tells the biter.
     * Returns the blood the biter gets: more than {@code amount} for a full feed, 0 for a player at the PvP-off floor, else {@code amount}. If the victim
     * cannot be hurt (a claim, invulnerability) nothing at all changes.
     */
    private static int bite(ServerPlayer biter, LivingEntity victim, int amount) {
        long now = pinnedNow != null ? pinnedNow : biter.level().getGameTime();
        Pair pair = new Pair(biter.getUUID(), victim.getUUID());
        Bite held = heldBite(pair, now);
        if (held != null) {
            // a later sip of the bite already decided; a player brought down to the PvP-off floor by a Ripper bite gives nothing more
            return held.ripper() && atFloor(biter, victim) ? 0 : amount;
        }
        RipperState before = BloodlineAccess.get(biter).ripper();
        RipperRules.FeedKind kind = RipperRules.classify(TurningHandler.isHumanLikeBlood(victim), victim instanceof Player,
                VampirismAPI.factionRegistry().getFaction(victim) == VReference.VAMPIRE_FACTION);
        RipperRules.FeedResult result = RipperRules.onFeed(before, kind, now);
        if (!result.ripperFeed()) {
            store(biter, result.state());
            if (kind != RipperRules.FeedKind.NEITHER) {
                BITES.put(pair, new Bite(now, false));
            }
            return amount;
        }
        boolean floored = atPvpOffFloor(biter, victim);
        if (floored && atFloor(biter, victim)) {
            return 0; // a player already at the floor gives nothing, and a bite that gives nothing is no feed
        }
        float damage = floored
                ? RipperRules.floorDamage(victim.getHealth(), victim.getMaxHealth(), SpeciesConfig.forceFeedHealthLimit())
                : RipperRules.LETHAL;
        // claim and duel mods answer to the attack event; the blow is the biter's own unless a player is only brought down to the floor
        if (!CommonHooks.onPlayerAttackTarget(biter, victim)
                || !victim.hurt(floored ? victim.damageSources().magic() : biter.damageSources().playerAttack(biter), damage)) {
            return amount;
        }
        store(biter, result.state());
        if (result.woke()) {
            BloodlineAccess.reveal(biter, Genes.RIPPER);
        }
        BITES.put(pair, new Bite(now, true));
        // no particles, but the icon stays for the Ripper. Slowness later still shows in the trackers' movement speed, so this hides the gene from a
        // glance, not from a modified client that reads attributes; the sense warning is the only thing the hunters are meant to cause.
        biter.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, RipperRules.STRENGTH_TICKS, 0, false, false, true));
        // Remorse starts when the feed ends: Weakness I would cancel the Strength if they began together
        REMORSE_AT.put(biter.getUUID(), new Pending(biter.level().getGameTime() + RipperRules.STRENGTH_TICKS, biter));
        if (result.woke()) {
            biter.sendSystemMessage(Component.translatable(AWAKE));
        }
        return Math.max(amount, RipperRules.FULL_FEED);
    }

    /** A player victim while PvP is off: a Ripper bite only brings them down to the floor, never kills. */
    private static boolean atPvpOffFloor(ServerPlayer biter, LivingEntity victim) {
        return victim instanceof Player && !biter.server.isPvpAllowed();
    }

    /** The one PvP-off floor check: a player victim, PvP off, and no health left above {@code force_feed_health_limit}. */
    private static boolean atFloor(ServerPlayer biter, LivingEntity victim) {
        return atPvpOffFloor(biter, victim)
                && RipperRules.floorDamage(victim.getHealth(), victim.getMaxHealth(), SpeciesConfig.forceFeedHealthLimit()) <= 0;
    }

    /**
     * The bite this biter already has on this victim, renewed, or null when this sip starts a new bite. Sips (or HUD presses) inside {@link FeedWindow} are one
     * bite: Vampirism sips every ~21 ticks while the key is held.
     */
    @Nullable
    private static Bite heldBite(Pair pair, long now) {
        BITES.values().removeIf(b -> FeedWindow.over(b.last(), now));
        Bite b = BITES.get(pair);
        if (b != null && now >= b.last()) {
            BITES.put(pair, new Bite(now, b.ripper()));
            return b;
        }
        return null;
    }

    /**
     * The tick path: a due Remorse goes to the player in whichever level has them (the object may have been replaced), with its line. A player in no level
     * (the End credits) keeps the entry, so a later tick tries again.
     */
    private static void remorseDue(MinecraftServer server, UUID id, Pending pending) {
        ServerPlayer p = pending.last().isRemoved() ? null : pending.last();
        for (ServerLevel level : server.getAllLevels()) {
            if (level.getPlayerByUUID(id) instanceof ServerPlayer found) {
                p = found;
                break;
            }
        }
        if (p == null) {
            return;
        }
        REMORSE_AT.remove(id);
        remorseEffects(p);
        announce(p);
    }

    /** The logout path: leaving does not buy the Remorse off. The effects at once; the connection is closing, so the line is owed until the next login. */
    private static void remorseOnLogout(ServerPlayer p) {
        if (REMORSE_AT.remove(p.getUUID()) != null) {
            remorseEffects(p);
            p.getPersistentData().putBoolean(OWES_LINE, true);
        }
    }

    /** Weakness I and Slowness I for 60 s, no particles. */
    private static void remorseEffects(ServerPlayer p) {
        p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, RipperRules.REMORSE_TICKS, 0, false, false, true));
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, RipperRules.REMORSE_TICKS, 0, false, false, true));
    }

    /** "Remorse." on the action bar and in chat; it comes with the Remorse, not with the feed. */
    private static void announce(ServerPlayer p) {
        p.displayClientMessage(Component.translatable(REMORSE), true);
        p.sendSystemMessage(Component.translatable(REMORSE)); // chat too: the action bar line is gone in two seconds
    }

    private static void dueRemorse(MinecraftServer server, long gameTime) {
        if (REMORSE_AT.isEmpty()) {
            return;
        }
        for (Map.Entry<UUID, Pending> e : new java.util.ArrayList<>(REMORSE_AT.entrySet())) {
            if (gameTime >= e.getValue().at()) {
                remorseDue(server, e.getKey(), e.getValue());
            }
        }
    }

    private static void store(ServerPlayer p, RipperState next) {
        if (!next.equals(BloodlineAccess.get(p).ripper())) {
            BloodlineAccess.set(p, BloodlineAccess.get(p).toBuilder().ripper(next).build());
        }
    }
}
