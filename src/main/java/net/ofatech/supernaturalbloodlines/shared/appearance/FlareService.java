package net.ofatech.supernaturalbloodlines.shared.appearance;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.ToIntFunction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.ofatech.supernaturalbloodlines.core.appearance.Flare;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;

/**
 * The supernatural flare on the server ({@link Flare}): what lights a vampire's, a werewolf's or a hybrid kind's eyes. One place takes every trigger: our action and wheel
 * dispatch (actions, pack powers, witch spells, the bite and each sip), Vampirism's and Werewolves' action event and Vampirism's feeding (registered by the HUD part
 * with Vampirism), and any hit dealt or taken; hunger is read here. Only a change is sent, to the player and those near who have the channel.
 */
public final class FlareService {
    private static final Map<UUID, Long> LAST = new ConcurrentHashMap<>();
    private static final Map<UUID, Boolean> SENT = new ConcurrentHashMap<>();
    /** How far away a player sees another's eyes: the tracking range of players. */
    private static final double SEEN = 128;

    /** A Vampirism vampire's blood level, -1 for anyone else; set by the HUD part when Vampirism is there. */
    public static volatile ToIntFunction<Player> vampireBlood = p -> -1;
    /** Whether a player is a Werewolves werewolf (the faction); set by the HUD part when Vampirism is there. */
    public static volatile java.util.function.Predicate<Player> werewolfFaction = p -> false;

    private FlareService() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer sp && sp.tickCount % 10 == 0) {
                update(sp);
            }
        });
        NeoForge.EVENT_BUS.addListener((LivingDamageEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer victim) {
                used(victim);
            }
            if (e.getSource().getEntity() instanceof ServerPlayer attacker) {
                used(attacker);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.StartTracking e) -> {
            if (e.getTarget() instanceof ServerPlayer seen && e.getEntity() instanceof ServerPlayer watcher && Boolean.TRUE.equals(SENT.get(seen.getUUID()))
                    && watcher.connection.hasChannel(AppearanceNet.FlareSync.TYPE)) {
                watcher.connection.send(new AppearanceNet.FlareSync(seen.getId(), true));
            }
        });
        // the client starts its flare set empty in a new world: forget what was sent, so the next update sends a flare still on to the player and those near
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> SENT.remove(e.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent e) -> SENT.remove(e.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            LAST.remove(e.getEntity().getUUID());
            SENT.remove(e.getEntity().getUUID());
        });
    }

    /** Whose eyes flare: a vampire, a hybrid kind, a werewolf-like, a pure witch (owner 2026-12-14; a witch has no blood bar, so only her powers and fights light them). */
    static boolean flares(ServerPlayer p) {
        return VampireLook.wearsFace(p) || werewolfFaction.test(p) || net.ofatech.supernaturalbloodlines.shared.raceform.PackKin.werewolfLike(p)
                || net.ofatech.supernaturalbloodlines.core.raceform.EyeLight.kind(false, false, false, BloodlineAccess.get(p).species()) == net.ofatech.supernaturalbloodlines.core.raceform.EyeLight.Kind.WITCH;
    }

    /** A supernatural action, a feed or a bite sip, a hit: the flare holds {@link Flare#HOLD_TICKS} from now. */
    public static void used(ServerPlayer p) {
        if (!flares(p)) {
            return;
        }
        LAST.put(p.getUUID(), p.serverLevel().getGameTime());
        update(p);
    }

    /** Dev shots only: hold the flare on (for as long as the shot takes) or clear it. */
    public static void devFlare(ServerPlayer p, boolean on) {
        if (on) {
            LAST.put(p.getUUID(), p.serverLevel().getGameTime() + 1_000_000L);
        } else {
            LAST.remove(p.getUUID());
        }
        update(p);
    }

    /** The blood bar hunger is read on: the hybrid blood bar of a hybrid kind, Vampirism's of a vampire; -1 for anyone else. */
    static int blood(ServerPlayer p) {
        return VampireLook.isHybrid(p) ? BloodlineAccess.get(p).thirst() : vampireBlood.applyAsInt(p);
    }

    public static boolean flaring(ServerPlayer p) {
        return flares(p) && Flare.on(p.serverLevel().getGameTime(), LAST.getOrDefault(p.getUUID(), Flare.NEVER), blood(p));
    }

    static void update(ServerPlayer p) {
        boolean on = flaring(p);
        Boolean was = SENT.put(p.getUUID(), on);
        if (was == null ? !on : was == on) {
            return;
        }
        AppearanceNet.FlareSync msg = new AppearanceNet.FlareSync(p.getId(), on);
        Set<ServerPlayer> to = new java.util.HashSet<>();
        to.add(p);
        p.serverLevel().players().stream().filter(o -> o.distanceToSqr(p) <= SEEN * SEEN).forEach(to::add);
        to.stream().filter(o -> o.connection.hasChannel(AppearanceNet.FlareSync.TYPE)).forEach(o -> o.connection.send(msg));
    }
}
