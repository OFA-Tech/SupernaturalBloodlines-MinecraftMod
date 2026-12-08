package net.ofatech.supernaturalbloodlines.parts.hud.bite;

import de.teamlapen.vampirism.api.event.BloodDrinkEvent;
import dev.architectury.event.EventResult;
import io.github.manasmods.manascore.config.ConfigRegistry;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.manascore.skill.api.SkillEvents;
import io.github.manasmods.tensura.config.ability.skill.IntrinsicSkillConfig;
import io.github.manasmods.tensura.damage.TensuraDamageTypes;
import io.github.manasmods.tensura.util.ObjectSelectionHelper;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.ofatech.supernaturalbloodlines.core.hud.BiteAction;
import net.ofatech.supernaturalbloodlines.core.hud.Loadout;
import net.ofatech.supernaturalbloodlines.parts.hud.HudConfig;
import net.ofatech.supernaturalbloodlines.parts.hud.action.ActionService;
import net.ofatech.supernaturalbloodlines.parts.hud.net.HudNet;
import net.ofatech.supernaturalbloodlines.parts.hud.tensura.WheelActivation;

/**
 * Our Bite, Vampirism's own suck-blood and Tensura's Drain skill ({@code tensura:drain}) are one act for a vampire-like player who has Drain (R870). Linked to
 * Tensura and Vampirism: registered only when both are loaded; switch {@code bite_drain_link}. Nobody is given Drain here.
 * <ul>
 * <li><b>Vampirism's feeding to Drain</b>: the first sip of a feed ({@link BloodDrinkEvent.PlayerDrinkBloodEvent} naming a victim) presses Drain on that victim through
 * ManasCore's own press, so Drain's cooldown and checks are Tensura's. This covers Vampirism's own key and our HUD Bite key alike (the key starts Vampirism's feeding).
 * Drain only runs if it would pick that very target (crosshair, its own range).</li>
 * <li><b>Our hybrid feed to Drain</b>: a hybrid's Bite that worked presses Drain the same way.</li>
 * <li><b>Drain to Bite</b>: ManasCore's activation event marks the player for this tick, and the {@code tensura:blood_drain} hit that Drain deals in that tick starts
 * the Bite on the victim through {@link ActionService#triggerById}, the one entry the Bite key and the wheel use: Vampirism's own feeding for a vampire (its blood bar
 * fills its way), our feed for a hybrid. Cooldown, desiccation, claims, venom, turning, the Ripper and the gene kill all follow from it.</li>
 * </ul>
 * One window per biter and victim ({@link #WINDOW_TICKS}, renewed by every sip or hit inside it) holds all three: whichever side comes first fires the other once, and
 * nothing inside the window fires anything again, so a feed's many sips are one Drain and a Drain never starts a second Bite. Damage adds: Drain's hit (Tensura's
 * {@code drainAmount}) and the bite's. A Vampirism drink that Drain started is ended {@link #DRINK_TICKS} ticks later, since Drain has no key to hold.
 */
public final class BiteDrainLink {
    public static final ResourceLocation DRAIN = ResourceLocation.parse("tensura:drain");
    public static final int DRINK_TICKS = 40;
    public static final int WINDOW_TICKS = 40;

    private record Window(UUID victim, long until) {
    }

    /** The game time of the tick in which a player's Drain was activated. */
    private static final Map<UUID, Long> ACTIVATED = new ConcurrentHashMap<>();
    /** Players for whom one side is starting another right now. */
    private static final Set<UUID> LINKING = ConcurrentHashMap.newKeySet();
    /** The biter's current window: the victim it is about. */
    private static final Map<UUID, Window> WINDOWS = new ConcurrentHashMap<>();
    /** Game time at which a Vampirism drink that Drain started ends. */
    private static final Map<UUID, Long> DRINK_END = new ConcurrentHashMap<>();

    private BiteDrainLink() {
    }

    public static void register() {
        SkillEvents.ACTIVATE_SKILL.register((skill, entity, key, mode) -> {
            if (entity instanceof ServerPlayer p && skill.get() != null && DRAIN.equals(skill.get().getSkillId())) {
                ACTIVATED.put(p.getUUID(), p.serverLevel().getGameTime());
            }
            return EventResult.pass();
        });
        BiteService.afterBite(BiteDrainLink::onBite);
        NeoForge.EVENT_BUS.addListener(BiteDrainLink::onDamage);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, BloodDrinkEvent.PlayerDrinkBloodEvent.class, BiteDrainLink::onSip);
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (!DRINK_END.isEmpty() && e.getEntity() instanceof ServerPlayer p) {
                tick(p);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> forget(e.getEntity().getUUID()));
    }

    private static void forget(UUID id) {
        ACTIVATED.remove(id);
        LINKING.remove(id);
        WINDOWS.remove(id);
        DRINK_END.remove(id);
    }

    /** Test hook: forgets everything the link remembers about a player. */
    public static void reset(ServerPlayer p) {
        forget(p.getUUID());
    }

    /** Runs {@code body} (a drink of ours that is not a feed: Tensura's race ability) without the link reacting to it. */
    public static void quietly(ServerPlayer p, Runnable body) {
        boolean added = LINKING.add(p.getUUID());
        try {
            body.run();
        } finally {
            if (added) {
                LINKING.remove(p.getUUID());
            }
        }
    }

    /** Ends a Vampirism drink that Drain started once its time is up. */
    public static void tick(ServerPlayer p) {
        Long end = DRINK_END.get(p.getUUID());
        if (end != null && p.serverLevel().getGameTime() >= end) {
            DRINK_END.remove(p.getUUID());
            ActionService.triggerById(p, Loadout.BITE, -1, true);
        }
    }

    private static boolean viaBite(BiteAction a) {
        return a == BiteAction.VAMPIRISM_DRINK || a == BiteAction.HYBRID_FEED;
    }

    private static boolean ownsDrain(ServerPlayer p) {
        return SkillAPI.getSkillsFrom(p).getSkill(DRAIN).isPresent();
    }

    /** @return true when this pair had no window (a new one is open now); false when one was running (it is renewed). */
    private static boolean open(ServerPlayer p, LivingEntity victim) {
        long now = p.serverLevel().getGameTime();
        Window old = WINDOWS.get(p.getUUID());
        WINDOWS.put(p.getUUID(), new Window(victim.getUUID(), now + WINDOW_TICKS));
        return old == null || !old.victim().equals(victim.getUUID()) || old.until() < now;
    }

    /** Presses Drain on the victim, once, if the player owns it and it would pick that victim. */
    private static void pressDrain(ServerPlayer p, LivingEntity victim) {
        ManasSkillInstance drain = SkillAPI.getSkillsFrom(p).getSkill(DRAIN).orElse(null);
        double range = ConfigRegistry.getConfig(IntrinsicSkillConfig.class).Drain.range;
        if (drain == null || ObjectSelectionHelper.getTargetingEntity(p, range, false) != victim) {
            return;
        }
        LINKING.add(p.getUUID());
        try {
            victim.invulnerableTime = 0; // Drain's hit adds to the feed's own (2 and 6 are 8), not "the larger of the two" inside the hit's invulnerability
            var storage = SkillAPI.getSkillsFrom(p);
            WheelActivation.scope(p.getUUID(), drain.getSkill(), 0, () -> {
                if (storage.startHoldSkill(drain, 0, 0)) {
                    storage.handleSkillRelease(drain, 0, 0, false);
                }
                return null;
            });
        } finally {
            LINKING.remove(p.getUUID());
        }
    }

    /** Our hybrid feed to Drain. A Vampirism drink reaches Drain by its first sip instead. */
    private static void onBite(ServerPlayer p, BiteAction action, LivingEntity target) {
        if (!HudConfig.biteDrainLink() || action != BiteAction.HYBRID_FEED || LINKING.contains(p.getUUID()) || !target.isAlive() || !ownsDrain(p)) {
            return;
        }
        if (open(p, target)) {
            pressDrain(p, target);
        }
    }

    /** Vampirism's feeding to Drain: the first sip of a feed. */
    private static void onSip(BloodDrinkEvent.PlayerDrinkBloodEvent e) {
        if (!HudConfig.biteDrainLink() || !(e.getVampire().getRepresentingEntity() instanceof ServerPlayer p) || LINKING.contains(p.getUUID())) {
            return;
        }
        LivingEntity victim = e.getBloodSource().getEntity().orElse(null);
        if (victim == null || victim == p || !victim.isAlive() || !ownsDrain(p)) {
            return;
        }
        if (open(p, victim)) {
            pressDrain(p, victim);
        }
    }

    /** Drain to Bite. */
    private static void onDamage(LivingDamageEvent.Post e) {
        if (!e.getSource().is(TensuraDamageTypes.BLOOD_DRAIN) || !(e.getSource().getEntity() instanceof ServerPlayer p)) {
            return;
        }
        Long when = ACTIVATED.get(p.getUUID());
        if (when == null || when != p.serverLevel().getGameTime()) {
            return;
        }
        ACTIVATED.remove(p.getUUID()); // one bite per activation
        LivingEntity victim = e.getEntity();
        if (!HudConfig.biteDrainLink() || LINKING.contains(p.getUUID()) || !victim.isAlive() || !ownsDrain(p) || !viaBite(BiteService.actionFor(p))) {
            return;
        }
        if (!open(p, victim) || !HudNet.allowed(p)) {
            return; // a feed or a bite is already running on this victim: it started this Drain
        }
        LINKING.add(p.getUUID());
        try {
            boolean drink = BiteService.actionFor(p) == BiteAction.VAMPIRISM_DRINK;
            victim.invulnerableTime = 0; // the feed's own bleed must not be swallowed by Drain's hit a moment ago
            if (ActionService.triggerById(p, Loadout.BITE, victim.getId(), false) == null) {
                if (drink) {
                    DRINK_END.put(p.getUUID(), p.serverLevel().getGameTime() + DRINK_TICKS);
                } else {
                    ActionService.triggerById(p, Loadout.BITE, -1, true); // a hybrid feed holds nothing: clear the held mark at once
                }
            }
        } finally {
            LINKING.remove(p.getUUID());
        }
    }
}
