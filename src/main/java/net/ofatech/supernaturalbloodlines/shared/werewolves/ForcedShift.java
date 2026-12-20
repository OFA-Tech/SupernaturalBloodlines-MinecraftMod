package net.ofatech.supernaturalbloodlines.shared.werewolves;

import net.ofatech.supernaturalbloodlines.shared.supernatural.LadderQuery;
import net.ofatech.supernaturalbloodlines.shared.supernatural.TaskSignals;

import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.VampirismRegistries;
import de.teamlapen.vampirism.api.entity.player.skills.ISkill;
import de.teamlapen.vampirism.api.event.ActionEvent;
import net.minecraft.resources.ResourceLocation;
import de.teamlapen.werewolves.api.entities.werewolf.WerewolfForm;
import de.teamlapen.werewolves.entities.player.werewolf.actions.WerewolfFormAction;
import de.teamlapen.vampirism.api.entity.factions.IFaction;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.ofatech.supernaturalbloodlines.core.hud.MoonClock;
import net.ofatech.supernaturalbloodlines.core.moon.MoonRule;
import net.ofatech.supernaturalbloodlines.shared.hud.MoonWarning;
import java.util.function.Predicate;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.WolfState;

/**
 * Spots and cancels the forced full-moon shift for players with {@link MoonControl} (no mixin). Werewolves forces the
 * shift from its player tick through {@code ActionHandler.toggleAction}, which fires the cancellable
 * {@code ActionEvent.ActionActivatedEvent}; a voluntary shift arrives from a network packet, outside any player tick.
 * So a form action activated while this player is being ticked is the forced one. Links Werewolves: call
 * {@link #register} only behind {@code ModList.isLoaded("werewolves")}. Every part that grants control calls it; only
 * the first call registers the listeners (a later {@link #register} still turns the at-will rule on).
 */
public final class ForcedShift {
    // PlayerTickEvent also fires on the client thread of a singleplayer game, hence the thread-local
    private static final ThreadLocal<Player> TICKING = new ThreadLocal<>();
    private static final ResourceLocation FREE_WILL = ResourceLocation.parse("werewolves:free_will");
    public static final String BOUND_MESSAGE = "supernaturalbloodlines.hybrid_curse.bound";
    public static final String NO_CONTROL_MESSAGE = "supernaturalbloodlines.moon_control.none";
    public static final String HELD_MESSAGE = "supernaturalbloodlines.moon_control.held";
    public static final String SPARED_MESSAGE = "supernaturalbloodlines.moon_control.spared";
    private static final ResourceLocation WEREWOLF_ID = ResourceLocation.parse("werewolves:werewolf");
    // the day (day time / 24000) each player was last credited, or told they were spared: once a night each
    private static final Map<UUID, Long> HELD_ON = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> SPARED_ON = new ConcurrentHashMap<>();
    // reasons to allow a form action without moon control (the Alpha Roar lets the pack shift)
    private static final List<Predicate<ServerPlayer>> PERMITS = new CopyOnWriteArrayList<>();
    // reasons to cancel every form action, forced or not (the lunar eclipse, Shocked), each with the message it shows
    private record FormBlock(Predicate<ServerPlayer> blocked, String message) {
    }

    private static final List<FormBlock> BLOCKS = new CopyOnWriteArrayList<>();
    // reasons to cancel only the forced shift (a Super Blue Moon)
    private static final List<Predicate<ServerPlayer>> SPARES = new CopyOnWriteArrayList<>();
    private static boolean registered;
    // R96 (at-will shifts only with control) is the rule of the parts that grant control; a gate registered only to spare the forced shift leaves it off
    private static volatile boolean atWillRule;

    private ForcedShift() {
    }

    /** A condition under which the full moon does not force the shift (the player may still shift at will). Does not register the gate: a part that grants control does. */
    public static void addForcedSpare(Predicate<ServerPlayer> spared) {
        SPARES.add(spared);
    }

    /** A condition that cancels every Werewolves form action of the player (the roar's permit does not lift it). */
    public static void addFormBlock(Predicate<ServerPlayer> blocked, String messageKey) {
        BLOCKS.add(new FormBlock(blocked, messageKey));
    }

    /** A temporary exemption from the form gate: while it holds, the player may shift at will. */
    public static void addFormPermit(Predicate<ServerPlayer> permitted) {
        PERMITS.add(permitted);
    }

    public static synchronized void register() {
        atWillRule = true;
        registerGate();
    }

    /** The gate without the at-will rule: for a part that only spares the forced shift (the celestials part), whatever else is on. */
    public static synchronized void registerSparesOnly() {
        registerGate();
    }

    private static void registerGate() {
        if (registered) {
            return;
        }
        registered = true;
        // Werewolves' own Free Will skill is the full-moon control it sells: without this the moon gate (R96) cancelled the shift of its owners
        MoonControl.addSource(ForcedShift::hasFreeWill);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (PlayerTickEvent.Pre e) -> enterTick(e.getEntity()));
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (PlayerTickEvent.Post e) -> {
            leaveTick(e.getEntity());
            if (e.getEntity() instanceof ServerPlayer sp && sp.tickCount % 20 == 0) {
                watch(sp);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            HELD_ON.remove(e.getEntity().getUUID());
            SPARED_ON.remove(e.getEntity().getUUID());
        });
        MoonWarning.setSource(ForcedShift::tonight);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, ForcedShift::onActionActivated);
        // last, and not for a cancelled shift: the full moon forced the wolf into a form and it happened
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (ActionEvent.ActionActivatedEvent e) -> {
            if (isForced(e) && e.getFactionPlayer().asEntity() instanceof Player p) {
                TaskSignals.fire(p, "forced_shift_survived", 1);
            }
        });
    }

    /** Whether the player has Werewolves' {@code free_will} skill (a werewolf only; checked by id, so a missing skill is simply false). */
    public static boolean hasFreeWill(ServerPlayer p) {
        var skill = VampirismRegistries.SKILL.get().get(FREE_WILL);
        return skill != null && VampirismAPI.factionPlayerHandler(p).getCurrentFactionPlayer()
                .map(fp -> fp.getSkillHandler().isSkillEnabled((ISkill<?>) skill)).orElse(false);
    }

    public static void enterTick(Player p) {
        TICKING.set(p);
    }

    public static void leaveTick(Player p) {
        if (TICKING.get() == p) {
            TICKING.remove();
        }
    }

    /** True for a form action Werewolves activates from this player's own tick: the full-moon shift. */
    public static boolean isForced(ActionEvent.ActionActivatedEvent e) {
        Player p = e.getFactionPlayer().asEntity();
        return e.getAction() instanceof WerewolfFormAction && p == TICKING.get() && !p.level().isClientSide;
    }

    private static void onActionActivated(ActionEvent.ActionActivatedEvent e) {
        if (!(e.getFactionPlayer().asEntity() instanceof ServerPlayer p)) {
            return;
        }
        // R24: a bound hybrid has no forms at all, forced or not, until the Rite of the Moon
        if (e.getAction() instanceof WerewolfFormAction && BloodlineAccess.get(p).hybridCurseBound()) {
            e.setCanceled(true);
            if (!isForced(e)) { // the forced shift retries every second: no message spam
                p.displayClientMessage(Component.translatable(BOUND_MESSAGE), true);
            }
            return;
        }
        if (e.getAction() instanceof WerewolfFormAction) {
            for (FormBlock block : BLOCKS) {
                if (block.blocked().test(p)) {
                    e.setCanceled(true);
                    if (!isForced(e)) {
                        p.displayClientMessage(Component.translatable(block.message()), true);
                    }
                    return;
                }
            }
        }
        if (isForced(e)) {
            if (MoonControl.of(p) != MoonControl.Control.NONE) {
                e.setCanceled(true);
                if (MoonControl.earned(p) != MoonControl.Control.NONE) {
                    creditHeld(p);
                }
            } else if (halvedAndSpared(p)) {
                e.setCanceled(true);
                onceTonight(SPARED_ON, p, SPARED_MESSAGE);
            } else if (moonCalmSpares(p) || SPARES.stream().anyMatch(s -> s.test(p))) {
                e.setCanceled(true);
            }
        } else if (atWillRule && e.getAction() instanceof WerewolfFormAction form && MoonControl.moonBound() && !allowedAtWill(p, form)) {
            // R96: without control a werewolf shifts only when the full moon forces it
            e.setCanceled(true);
            p.displayClientMessage(Component.translatable(NO_CONTROL_MESSAGE), true);
        }
    }

    /** Whether {@code p} may toggle this form action on by choice: HALF allows human and survivalist, FULL the beasts too. */
    private static boolean allowedAtWill(ServerPlayer p, WerewolfFormAction action) {
        if (PERMITS.stream().anyMatch(permit -> permit.test(p))) {
            return true;
        }
        WerewolfForm form = action.getForm();
        return switch (MoonControl.of(p)) {
            case NONE -> false;
            case HALF -> form == WerewolfForm.HUMAN || form == WerewolfForm.SURVIVALIST;
            case FULL -> true;
        };
    }

    /** S-WOL-2 Moon Calm: the forced shift comes {@code shift_chance_factor} (0.75) as often, so that share of the nights is spared on top of the rest. */
    public static boolean moonCalmSpares(ServerPlayer p) {
        double spared = 1 - LadderQuery.value(p, "S-WOL-2", "shift_chance_factor", 1.0);
        return spared > 0 && MoonControl.sparedOn(p.getUUID(), p.level().getDayTime() / 24000L, spared);
    }

    /** What tonight's full moon does to {@code p}, by the same checks the gate makes (the day's coins are thrown per day, so it is known before the night). */
    public static MoonClock.State tonight(ServerPlayer p) {
        IFaction<?> faction = VampirismAPI.factionPlayerHandler(p).getCurrentFaction();
        if (faction == null || !WEREWOLF_ID.equals(faction.getID())) {
            return MoonClock.State.NONE;
        }
        boolean blocked = BloodlineAccess.get(p).hybridCurseBound() || BLOCKS.stream().anyMatch(b -> b.blocked().test(p));
        boolean spared = halvedAndSpared(p) || moonCalmSpares(p) || SPARES.stream().anyMatch(s -> s.test(p));
        return MoonClock.state(true, !WolfForms.any(p), blocked, MoonControl.of(p) != MoonControl.Control.NONE, spared);
    }

    /**
     * Once a second on the server: Werewolves never forces the owner of {@code free_will}, so no event comes to cancel. On a full-moon night that free will
     * holds the moon back, and it is credited like the other earned control.
     */
    public static void watch(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        if (!MoonRule.isFullMoonNight(level.dimensionType().hasFixedTime(), level.getMoonPhase(), level.getDayTime())) {
            return;
        }
        if (hasFreeWill(p) && tonight(p) == MoonClock.State.CONTROLLED) {
            creditHeld(p);
        }
    }

    private static void creditHeld(ServerPlayer p) {
        if (onceTonight(HELD_ON, p, HELD_MESSAGE)) {
            TaskSignals.fire(p, "forced_shift_survived", 1);
        }
    }

    /** Shows the message the first time tonight; false when it was already shown. */
    private static boolean onceTonight(Map<UUID, Long> shown, ServerPlayer p, String message) {
        long day = p.level().getDayTime() / 24000L;
        Long before = shown.put(p.getUUID(), day);
        if (before != null && before == day) {
            return false;
        }
        p.displayClientMessage(Component.translatable(message), true);
        return true;
    }

    /**
     * R90 and R94: a born wolf, or a wolf with an anchor near, is spared the forced shift on half of the nights. The two
     * reasons do not stack (one coin per night), and a born wolf with an anchor has control anyway.
     */
    private static boolean halvedAndSpared(ServerPlayer p) {
        boolean born = BloodlineAccess.get(p).wolf().lineage() == WolfState.Lineage.BORN;
        return (born || MoonControl.forcedShiftHalved(p)) && MoonControl.bornSparedOn(p.getUUID(), p.level().getDayTime() / 24000L);
    }
}
