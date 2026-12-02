package net.ofatech.supernaturalbloodlines.parts.species.ripper;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.event.BloodDrinkEvent;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.NeoForge;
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
    /** A lethal blow that armor cannot soften to nothing. */
    private static final float LETHAL = 1.0e6f;

    private static final Set<BloodDrinkEvent.PlayerDrinkBloodEvent> NOTED = Collections.newSetFromMap(new IdentityHashMap<>());
    private static volatile Long pinnedNow;

    private RipperFeed() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, RipperFeed::note);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, RipperFeed::act);
        // an entry is made and used within one bite; a bite cancelled in between must not leave one behind
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> NOTED.clear());
    }

    /** For tests: pins the game time the diet is measured in; null clears it. */
    @VisibleForTesting
    public static void pinNow(@Nullable Long now) {
        pinnedNow = now;
    }

    private static void note(BloodDrinkEvent.PlayerDrinkBloodEvent e) {
        if (SpeciesConfig.ripperEnabled() && e.getVampire().getRepresentingEntity() instanceof ServerPlayer p
                && BloodlineAccess.get(p).ripper().gene() && RipperLifecycle.isCarrier(p)) {
            NOTED.add(e);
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
        RipperRules.FeedKind kind = RipperRules.classify(TurningHandler.isHumanLikeBlood(victim), victim instanceof Player,
                VampirismAPI.factionRegistry().getFaction(victim) == VReference.VAMPIRE_FACTION);
        RipperRules.FeedResult result = RipperRules.onFeed(before, kind, now);
        if (!result.ripperFeed()) {
            store(biter, result.state());
            return amount;
        }
        boolean isPlayer = victim instanceof Player;
        boolean pvp = biter.server.isPvpAllowed();
        boolean floored = isPlayer && !pvp;
        float damage = floored
                ? RipperRules.drainDamage(true, false, victim.getHealth(), victim.getMaxHealth(), SpeciesConfig.forceFeedHealthLimit())
                : LETHAL;
        if (floored && damage <= 0) {
            return 0; // a player already at the floor gives nothing, and a bite that gives nothing is no feed
        }
        // claim and duel mods answer to the attack event; the blow is the biter's own unless a player is only brought down to the floor
        if (!CommonHooks.onPlayerAttackTarget(biter, victim)
                || !victim.hurt(floored ? victim.damageSources().magic() : biter.damageSources().playerAttack(biter), damage)) {
            return amount;
        }
        store(biter, result.state());
        biter.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, RipperRules.STRENGTH_TICKS, 0, false, true, true));
        biter.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, RipperRules.REMORSE_TICKS, 0, false, true, true));
        biter.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, RipperRules.REMORSE_TICKS, 0, false, true, true));
        if (result.woke()) {
            biter.sendSystemMessage(Component.translatable(AWAKE));
        }
        biter.displayClientMessage(Component.translatable(REMORSE), true);
        return Math.max(amount, RipperRules.FULL_FEED);
    }

    private static void store(ServerPlayer p, RipperState next) {
        if (!next.equals(BloodlineAccess.get(p).ripper())) {
            BloodlineAccess.set(p, BloodlineAccess.get(p).toBuilder().ripper(next).build());
        }
    }
}
