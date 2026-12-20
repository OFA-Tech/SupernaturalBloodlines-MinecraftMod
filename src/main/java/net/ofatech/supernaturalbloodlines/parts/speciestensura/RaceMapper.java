package net.ofatech.supernaturalbloodlines.parts.speciestensura;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.entity.factions.IFactionPlayerHandler;
import de.teamlapen.vampirism.api.entity.factions.IPlayableFaction;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.ReentrancyGuard;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineEvent;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.PackEvent;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.race.MapRules;
import net.ofatech.supernaturalbloodlines.core.race.MapRules.Do;
import net.ofatech.supernaturalbloodlines.core.race.MapRules.Holds;
import net.ofatech.supernaturalbloodlines.core.race.RaceKindTable;
import net.ofatech.supernaturalbloodlines.core.race.RaceKindTable.Kind;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesContext;
import net.ofatech.supernaturalbloodlines.parts.species.pack.GeneHandler;
import net.ofatech.supernaturalbloodlines.parts.vampirismtensura.FactionRaceRules;

/**
 * What a Tensura race pick gives (R347 to R351). Called a tick after the pick, once the race is known to have stuck ({@link RaceSettled}); a race
 * given in the reincarnation menu or by Tensura's race command reaches it, never an evolution or one of our own race writes.
 */
public final class RaceMapper {
    private static final String GUARD = "race_kind";
    private static final String KEY = "supernaturalbloodlines.race_map.";
    private static final Map<String, Integer> DEFAULT_FLOORS = Map.of(
            "ascension:fledgling_bloodfiend", 1,
            "ascension:kindred_bloodfiend", 4,
            "ascension:blood_noble", 7,
            "ascension:elder_bloodfiend", 10,
            "ascension:progenitor_bloodfiend", -1);

    private RaceMapper() {}

    /** Maps the kind of {@code raceId} onto the player. A race with no kind, a switch that is off or a player the rules leave alone: nothing, and no message. */
    public static void applyPick(ServerPlayer p, String raceId) {
        map(p, raceId, null);
    }

    /** What the player was when they picked: read in the SET_RACE event, before another rule (a bloodless race cannot be a hunter) changes it. */
    public static Holds heldNow(ServerPlayer p) {
        return holds(p);
    }

    /** As {@link #applyPick}; true when the rules asked for a change (it may still have been refused, and the player was told). */
    public static boolean map(ServerPlayer p, String raceId) {
        return map(p, raceId, null);
    }

    /** As above; a hunter at the moment of the pick stays unmapped even when the pick itself made them leave the hunters. */
    public static boolean map(ServerPlayer p, String raceId, @org.jetbrains.annotations.Nullable Holds atPick) {
        if (p.level().isClientSide) {
            return false;
        }
        Kind kind = RaceKindTable.kindOf(raceId).orElse(null);
        if (kind == null) {
            return false;
        }
        BloodlineState state = BloodlineAccess.get(p);
        boolean ours = !ReentrancyGuard.run(p.getUUID(), GUARD, () -> { });
        MapRules.Facts facts = new MapRules.Facts(kind, RaceMapperConfig.switches(raceId), atPick == Holds.HUNTER ? Holds.HUNTER : holds(p), speciesBlocks(state.species()), state.ghoul(), ours);
        Do what = MapRules.decide(facts);
        if (what == Do.NONE) {
            return false;
        }
        ReentrancyGuard.run(p.getUUID(), GUARD, () -> run(p, raceId, what));
        return true;
    }

    private static void run(ServerPlayer p, String raceId, Do what) {
        switch (what) {
            case MAKE_GHOUL -> makeGhoul(p, raceId);
            case MAKE_WEREWOLF -> makeWerewolf(p, raceId);
            case JOIN_OR_RAISE_VAMPIRE -> joinOrRaiseVampire(p, raceId);
            case NONE -> { }
        }
    }

    private static Holds holds(ServerPlayer p) {
        IPlayableFaction<?> f = VampirismAPI.factionPlayerHandler(p).getCurrentFaction();
        if (f == null) {
            return Holds.NOTHING;
        }
        if (f == VReference.VAMPIRE_FACTION) {
            return Holds.VAMPIRE;
        }
        if (f == VReference.HUNTER_FACTION) {
            return Holds.HUNTER;
        }
        return FactionRaceRules.WEREWOLF_FACTION_ID.equals(f.getID()) ? Holds.WEREWOLF : Holds.OTHER;
    }

    /** A witch or a siphoner may still take a wolf pick (R350); any other species is something already. */
    private static boolean speciesBlocks(Species s) {
        return s != Species.NONE && s != Species.WITCH && s != Species.SIPHONER;
    }

    /** A Ghoul in transition, as a finished Sanguinare leaves one: the Ghoul flag and the vampire faction at level 1. No blood, no Sanguinare effect. */
    private static void makeGhoul(ServerPlayer p, String raceId) {
        if (BloodlineAccess.get(p).species() != Species.NONE) {
            return;
        }
        BloodlineState before = BloodlineAccess.get(p);
        BloodlineAccess.applyEvent(p, BloodlineEvent.SANGUINARE_FINISHED, SpeciesContext.of(p, null));
        IFactionPlayerHandler handler = VampirismAPI.factionPlayerHandler(p);
        boolean joined = BloodlineAccess.get(p).ghoul() && handler.canJoin(VReference.VAMPIRE_FACTION)
                && handler.setFactionAndLevel(VReference.VAMPIRE_FACTION, 1);
        if (!joined || handler.getCurrentFaction() != VReference.VAMPIRE_FACTION) {
            BloodlineAccess.restore(p, before);
            SupernaturalBloodlines.LOGGER.warn("race_mapper: {} could not become a Ghoul by picking {}", p.getGameProfile().getName(), raceId);
            p.sendSystemMessage(Component.translatable(KEY + "refused", raceName(raceId)));
            return;
        }
        p.sendSystemMessage(Component.translatable(KEY + "ghoul", raceName(raceId)));
    }

    /** A werewolf by pick is an Omega, born, with no rank above and no spark; R103 still refuses undead, daemon and no-blood races. */
    private static void makeWerewolf(ServerPlayer p, String raceId) {
        if (!ModList.get().isLoaded("werewolves")) {
            p.sendSystemMessage(Component.translatable(KEY + "no_werewolves", raceName(raceId)));
            return;
        }
        String refusal = GeneHandler.awakenHuman(p, PackEvent.RITE_OF_LINEAGE_AWAKEN);
        p.sendSystemMessage(refusal == null
                ? Component.translatable(KEY + "werewolf", raceName(raceId))
                : Component.translatable(KEY + "refused", raceName(raceId)));
    }

    /** The vampire faction at the floor of the Bloodfiend race: joined at the floor, or raised to it; a level is never lowered. */
    private static void joinOrRaiseVampire(ServerPlayer p, String raceId) {
        IFactionPlayerHandler handler = VampirismAPI.factionPlayerHandler(p);
        boolean member = handler.getCurrentFaction() == VReference.VAMPIRE_FACTION;
        if (!member && !handler.canJoin(VReference.VAMPIRE_FACTION)) {
            p.sendSystemMessage(Component.translatable(KEY + "refused", raceName(raceId)));
            return;
        }
        int current = member ? handler.getCurrentLevel() : 0;
        int level = MapRules.levelAfter(current, parseFloors().getOrDefault(raceId, 1), VReference.VAMPIRE_FACTION.getHighestReachableLevel());
        if (member && level <= current) {
            return;
        }
        if (handler.setFactionAndLevel(VReference.VAMPIRE_FACTION, level)) {
            p.sendSystemMessage(Component.translatable(KEY + "vampire", raceName(raceId), level));
        } else {
            p.sendSystemMessage(Component.translatable(KEY + "refused", raceName(raceId)));
        }
    }

    private static Component raceName(String raceId) {
        String path = raceId.substring(raceId.indexOf(':') + 1);
        return Component.translatableWithFallback(raceId.substring(0, Math.max(0, raceId.indexOf(':'))) + ".race." + path, path.replace('_', ' ')); // Tensura's own key for the race
    }

    private static Map<String, Integer> parseFloors() {
        Map<String, Integer> out = new HashMap<>(DEFAULT_FLOORS);
        for (String entry : RaceMapperConfig.bloodfiendLevelFloors()) {
            int eq = entry.indexOf('=');
            if (eq <= 0) {
                continue;
            }
            String race = entry.substring(0, eq).trim();
            try {
                out.put(race, Integer.parseInt(entry.substring(eq + 1).trim()));
            } catch (NumberFormatException ignored) {
                SupernaturalBloodlines.LOGGER.warn("race_mapper: invalid bloodfiend_level_floors entry '{}'", entry);
            }
        }
        return out;
    }
}
