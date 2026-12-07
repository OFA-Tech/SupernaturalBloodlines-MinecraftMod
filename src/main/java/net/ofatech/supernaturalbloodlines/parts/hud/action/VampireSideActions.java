package net.ofatech.supernaturalbloodlines.parts.hud.action;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.entity.player.IFactionPlayer;
import de.teamlapen.vampirism.api.entity.player.actions.IAction;
import de.teamlapen.vampirism.api.entity.player.actions.IActionHandler;
import de.teamlapen.vampirism.api.entity.player.vampire.IVampirePlayer;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.ofatech.supernaturalbloodlines.core.skillmap.ShowLocks;
import net.ofatech.supernaturalbloodlines.core.supernatural.VampireSideRules;
import net.ofatech.supernaturalbloodlines.shared.supernatural.PlayerRaces;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * R524: the Vampirism actions a hybrid type (hybrid, Original hybrid, tribrid: Werewolves faction) unlocked on its {@code VampirePlayer} (R520-R523), made usable.
 * Vampirism's action key, its toggle packet and its tick serve the current faction only, and {@code VampirePlayer.onUpdate} runs {@code updateActions()} only for a
 * vampire level above 0, so for a hybrid the handler is never ticked: this class ticks it (cooldowns and durations), ends the lasting actions on death, logout and
 * when the player stops being a hybrid type, and says which handler serves an action ({@link FactionActions#serving}). Which actions: {@link VampireSideRules#actionUsable}.
 * Linked to Vampirism: reached only after {@code ModList.isLoaded("vampirism")}.
 */
public final class VampireSideActions {
    private static final Logger LOG = LoggerFactory.getLogger(VampireSideActions.class);
    private static final int CLEAN_EVERY_TICKS = 20;
    private static volatile Method updateMethod;
    private static boolean installed;

    private VampireSideActions() {
    }

    /** Hooks the tick, the death and the logout. Call once, only with Vampirism loaded. */
    public static void install() {
        if (installed) {
            return;
        }
        installed = true;
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer sp) {
                tick(sp);
            }
        });
        // receiveCanceled: a hybrid's death is caught by the dying state (R741), and the action ends all the same
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.NORMAL, true, LivingDeathEvent.class, e -> {
            if (e.getEntity() instanceof ServerPlayer sp && eligible(sp)) {
                handler(sp).deactivateAllActions();
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer sp) {
                end(sp);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer sp) {
                end(sp);
            }
        });
    }

    /** A hybrid type outside the vampire faction (R520). */
    public static boolean eligible(Player p) {
        return VampireSideRules.eligible(PlayerRaces.of(p).get(0), VampirismAPI.factionPlayerHandler(p).getCurrentFaction() == VReference.VAMPIRE_FACTION);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static IActionHandler handler(Player p) {
        return (IActionHandler) VampirismAPI.vampirePlayer(p).getActionHandler();
    }

    /** The player's VampirePlayer when it serves this action for a hybrid type: a usable vampire action of an eligible player (R524). */
    static Optional<? extends IFactionPlayer<?>> player(Player p, IAction<?> action) {
        ResourceLocation id = FactionActions.idOf(action);
        if (id == null || !action.matchesFaction(VReference.VAMPIRE_FACTION) || action.getFaction().isEmpty() || !VampireSideRules.actionUsable(id.toString()) || !eligible(p)) {
            return Optional.empty();
        }
        return Optional.of(VampirismAPI.vampirePlayer(p));
    }

    /** The unlocked, usable vampire actions of a hybrid type, in Vampirism's own order. */
    static List<ResourceLocation> unlockedIds(Player p) {
        if (!eligible(p)) {
            return List.of();
        }
        IVampirePlayer vampire = VampirismAPI.vampirePlayer(p);
        List<ResourceLocation> ids = new java.util.ArrayList<>();
        for (Object a : vampire.getActionHandler().getUnlockedActions()) {
            IAction<?> action = (IAction<?>) a;
            ResourceLocation id = FactionActions.idOf(action);
            if (id != null && VampireSideRules.actionUsable(id.toString()) && !ShowLocks.actionLocked(id.toString()) && action.showInSelectAction(p)) {
                ids.add(id);
            }
        }
        return ids;
    }

    /** Ticks the handler Vampirism does not tick (cooldowns, durations, each lasting action's own update), and ends what a player has no right to any more. */
    public static void tick(ServerPlayer p) {
        if (eligible(p)) {
            IActionHandler handler = handler(p);
            if (!handler.getUnlockedActions().isEmpty()) {
                update(handler);
            }
        } else if (p.tickCount % CLEAN_EVERY_TICKS == 0 && VampirismAPI.factionPlayerHandler(p).getCurrentFaction() != VReference.VAMPIRE_FACTION) {
            end(p);
        }
    }

    /** Ends every lasting action of the VampirePlayer handler of a player who is not a vampire (nothing to do when none runs). */
    private static void end(ServerPlayer p) {
        if (VampirismAPI.factionPlayerHandler(p).getCurrentFaction() == VReference.VAMPIRE_FACTION) {
            return;
        }
        IActionHandler handler = handler(p);
        for (String id : List.of("regen", "vampire_rage", "vampire_invisibility", "sunscreen", "half_invulnerable", "disguise_vampire", "jump_boost", "bat")) {
            if (handler.isActionActive(ResourceLocation.fromNamespaceAndPath("vampirism", id))) {
                handler.deactivateAllActions();
                return;
            }
        }
    }

    /** {@code ActionHandler.updateActions()} is on Vampirism's class, not in its API jar: reached by name, a failure is one warning and no ticking. */
    private static void update(IActionHandler handler) {
        try {
            Method m = updateMethod;
            if (m == null) {
                m = handler.getClass().getMethod("updateActions");
                updateMethod = m;
            }
            m.invoke(handler);
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOG.warn("Could not tick the vampire actions of a hybrid: {}", e.toString());
        }
    }
}
