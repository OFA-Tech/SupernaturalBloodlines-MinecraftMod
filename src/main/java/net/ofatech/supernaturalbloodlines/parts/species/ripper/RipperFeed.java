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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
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
    /** Sips (or HUD presses) on one victim this close together are one bite: Vampirism sips every few ticks while the key is held. */
    public static final int BITE_GAP_TICKS = 100;

    private static final Set<BloodDrinkEvent.PlayerDrinkBloodEvent> NOTED = Collections.newSetFromMap(new IdentityHashMap<>());
    /** The bite each biter has on a victim now: who, the last game time a sip or press touched it, and whether it was a Ripper feed. Server thread only; one entry per biter. */
    private record Bite(UUID victim, long last, boolean ripper) {
    }

    private static final Map<UUID, Bite> BITES = new HashMap<>();
    /** The game time each biter's Remorse starts: when the Strength of the feed ends. Server thread only. */
    private static final Map<ServerPlayer, Long> REMORSE_AT = new HashMap<>();
    private static volatile Long pinnedNow;

    private RipperFeed() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, RipperFeed::note);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, RipperFeed::act);
        // an entry is made and used within one bite; a bite cancelled in between must not leave one behind
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            NOTED.clear();
            dueRemorse(e.getServer().overworld().getGameTime());
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            BITES.remove(e.getEntity().getUUID());
            if (e.getEntity() instanceof ServerPlayer p) {
                remorseNow(p);
            }
        });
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
     * One bite on {@code victim}: updates the gene's state and, for a Ripper feed, drains the victim, gives Strength and Remorse and tells the biter.
     * Returns the blood the biter gets: more than {@code amount} for a full feed, 0 for a player at the PvP-off floor, else {@code amount}. If the victim
     * cannot be hurt (a claim, invulnerability) nothing at all changes.
     */
    public static int bite(ServerPlayer biter, LivingEntity victim, int amount) {
        if (!SpeciesConfig.ripperEnabled()) {
            return amount;
        }
        RipperState before = BloodlineAccess.get(biter).ripper();
        long now = pinnedNow != null ? pinnedNow : biter.level().getGameTime();
        Bite held = heldBite(biter, victim, now);
        if (held != null) {
            // a later sip of the bite already decided (panel round 1, #1); a player brought down to the PvP-off floor by a Ripper bite gives nothing more
            boolean floorReached = held.ripper() && victim instanceof Player && !biter.server.isPvpAllowed()
                    && RipperRules.floorDamage(victim.getHealth(), victim.getMaxHealth(), SpeciesConfig.forceFeedHealthLimit()) <= 0;
            return floorReached ? 0 : amount;
        }
        RipperRules.FeedKind kind = RipperRules.classify(TurningHandler.isHumanLikeBlood(victim), victim instanceof Player,
                VampirismAPI.factionRegistry().getFaction(victim) == VReference.VAMPIRE_FACTION);
        RipperRules.FeedResult result = RipperRules.onFeed(before, kind, now);
        if (!result.ripperFeed()) {
            store(biter, result.state());
            if (kind != RipperRules.FeedKind.NEITHER) {
                BITES.put(biter.getUUID(), new Bite(victim.getUUID(), now, false));
            }
            return amount;
        }
        boolean isPlayer = victim instanceof Player;
        boolean pvp = biter.server.isPvpAllowed();
        boolean floored = isPlayer && !pvp;
        float damage = floored
                ? RipperRules.floorDamage(victim.getHealth(), victim.getMaxHealth(), SpeciesConfig.forceFeedHealthLimit())
                : RipperRules.LETHAL;
        if (floored && damage <= 0) {
            return 0; // a player already at the floor gives nothing, and a bite that gives nothing is no feed
        }
        // claim and duel mods answer to the attack event; the blow is the biter's own unless a player is only brought down to the floor
        if (!CommonHooks.onPlayerAttackTarget(biter, victim)
                || !victim.hurt(floored ? victim.damageSources().magic() : biter.damageSources().playerAttack(biter), damage)) {
            return amount;
        }
        store(biter, result.state());
        BITES.put(biter.getUUID(), new Bite(victim.getUUID(), now, true));
        // no particles (a bystander must not read the gene off them), but the icon stays for the Ripper (D1)
        biter.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, RipperRules.STRENGTH_TICKS, 0, false, false, true));
        // Remorse starts when the feed ends (owner decision #21): Weakness I would cancel the Strength if they began together
        REMORSE_AT.put(biter, biter.level().getGameTime() + RipperRules.STRENGTH_TICKS);
        if (result.woke()) {
            biter.sendSystemMessage(Component.translatable(AWAKE));
        }
        biter.displayClientMessage(Component.translatable(REMORSE), true);
        biter.sendSystemMessage(Component.translatable(REMORSE)); // chat too: the action bar line is gone in two seconds (panel round 1, #8)
        return Math.max(amount, RipperRules.FULL_FEED);
    }

    /** True (and the bite is kept alive) when this is a later sip, or a later HUD press, of the bite this biter already has on this victim. */
    @Nullable
    private static Bite heldBite(ServerPlayer biter, LivingEntity victim, long now) {
        Bite b = BITES.get(biter.getUUID());
        if (b != null && b.victim().equals(victim.getUUID()) && now >= b.last() && now - b.last() <= BITE_GAP_TICKS) {
            BITES.put(biter.getUUID(), new Bite(b.victim(), now, b.ripper()));
            return b;
        }
        return null;
    }

    /** Remorse: Weakness I and Slowness I for 60 s. Also what a logout does with a Remorse still waiting, so leaving does not buy it off. */
    public static void remorseNow(ServerPlayer p) {
        if (REMORSE_AT.remove(p) != null) {
            p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, RipperRules.REMORSE_TICKS, 0, false, false, true));
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, RipperRules.REMORSE_TICKS, 0, false, false, true));
        }
    }

    private static void dueRemorse(long gameTime) {
        if (REMORSE_AT.isEmpty()) {
            return;
        }
        for (Map.Entry<ServerPlayer, Long> e : new java.util.ArrayList<>(REMORSE_AT.entrySet())) {
            ServerPlayer p = e.getKey();
            if (p.isRemoved() || !p.isAlive()) {
                REMORSE_AT.remove(p); // a death ends it
            } else if (gameTime >= e.getValue()) {
                remorseNow(p);
            }
        }
    }

    private static void store(ServerPlayer p, RipperState next) {
        if (!next.equals(BloodlineAccess.get(p).ripper())) {
            BloodlineAccess.set(p, BloodlineAccess.get(p).toBuilder().ripper(next).build());
        }
    }
}
