package net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.rite;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.entity.factions.IFactionPlayerHandler;
import de.teamlapen.vampirism.api.entity.factions.IPlayableFaction;
import de.teamlapen.vampirism.api.event.PlayerFactionEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.bloodline.BaseFaction;
import net.ofatech.supernaturalbloodlines.core.bloodline.Outcome;
import net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.werewolves.WerewolfFaction;

/**
 * What the faction rites do with the Vampirism and Werewolves factions, apart from the rite itself: read a player's base faction, ask whether a join is
 * allowed and run the faction side of an Outcome. {@link FactionRiteFactory} implements an Enchanted interface, so code that runs without Enchanted (the species
 * part) reaches these here and never loads the factory.
 */
public final class FactionHelpers {
    private static final ResourceLocation WEREWOLF_ID = ResourceLocation.parse("werewolves:werewolf");

    private FactionHelpers() {
    }
    public static BaseFaction baseFaction(IFactionPlayerHandler h) {
        IPlayableFaction<?> f = h.getCurrentFaction();
        if (f == null) {
            return BaseFaction.NONE;
        }
        if (f == VReference.VAMPIRE_FACTION) {
            return BaseFaction.VAMPIRE;
        }
        if (f == VReference.HUNTER_FACTION) {
            return BaseFaction.HUNTER;
        }
        return WEREWOLF_ID.equals(f.getID()) ? BaseFaction.WEREWOLF : BaseFaction.NONE;
    }

    /**
     * Vampirism's {@code canJoin} only says yes to a player without a faction, but the join comes after the leave, so
     * ask the way it does (the CanJoinFaction event) as if the target had already left.
     */
    public static boolean joinAllowed(IFactionPlayerHandler h, IPlayableFaction<?> faction, boolean leaves) {
        if (!leaves && h.getCurrentFaction() == faction) {
            return true; // only a level change
        }
        PlayerFactionEvent.CanJoinFaction event = new PlayerFactionEvent.CanJoinFaction(h, null, faction);
        NeoForge.EVENT_BUS.post(event);
        return event.getBehavior() != PlayerFactionEvent.CanJoinFaction.Behavior.DENY;
    }

    /** The default {@link FactionRiteHooks.OutcomeRunner}: only the faction actions. */
    public static void runFactionActions(ServerPlayer target, Outcome out) {
        IFactionPlayerHandler h = VampirismAPI.factionPlayerHandler(target);
        for (Outcome.Action a : out.actions()) {
            if (a == Outcome.Action.LEAVE_FACTION) {
                h.leaveFaction(false);
                if (h.getCurrentFaction() != null) {
                    SupernaturalBloodlines.LOGGER.warn("faction_rite: {} could not leave faction {}", target.getGameProfile().getName(), h.getCurrentFaction().getID());
                }
            } else if (a == Outcome.Action.KILL_PLAYER) {
                SupernaturalBloodlines.LOGGER.debug("faction_rite ignores outcome action {}", a);
            }
        }
        for (Outcome.Action a : out.actions()) {
            if (a == Outcome.Action.JOIN_VAMPIRE) {
                int level = h.getCurrentFaction() == VReference.VAMPIRE_FACTION ? Math.max(1, h.getCurrentLevel()) : 1;
                if (!h.setFactionAndLevel(VReference.VAMPIRE_FACTION, level)) {
                    SupernaturalBloodlines.LOGGER.warn("faction_rite: {} could not join the vampires", target.getGameProfile().getName());
                }
            } else if (a == Outcome.Action.JOIN_WEREWOLF && ModList.get().isLoaded("werewolves")
                    && !WerewolfFaction.join(target)) {
                SupernaturalBloodlines.LOGGER.warn("faction_rite: {} could not join the werewolves", target.getGameProfile().getName());
            }
        }
    }
}
