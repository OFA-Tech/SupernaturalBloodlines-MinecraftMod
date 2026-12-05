package net.ofatech.supernaturalbloodlines.core.group;

import java.util.Optional;

/** Which lead contest a `group challenge` starts or answers when a group holds several types. Pure. */
public final class ChallengeRoute {
    public enum Route { PACK_DUEL, GAME_OF_KINGS, REGENT_CALL, WRONG_TYPE }

    private ChallengeRoute() {
    }

    /** The unnamed form is the clan's Game of Kings; a pack's duel and a coven's call both need a name. */
    public static Route unnamed(GroupTypeSet set) {
        return set.has(GroupType.CLAN) ? Route.GAME_OF_KINGS : Route.WRONG_TYPE;
    }

    /** A named Elder who is not the leader is the coven's call; otherwise the duel when there is a pack, else the call when there is a coven. */
    public static Route named(GroupTypeSet set, boolean nomineeIsLeader, boolean nomineeIsElder) {
        if (nomineeIsElder && !nomineeIsLeader && set.has(GroupType.COVEN)) {
            return Route.REGENT_CALL;
        }
        if (set.has(GroupType.PACK)) {
            return Route.PACK_DUEL;
        }
        return set.has(GroupType.COVEN) ? Route.REGENT_CALL : Route.WRONG_TYPE;
    }

    /** Accept and decline answer the older open request. */
    public static Optional<Route> acceptOrder(Optional<Long> duelOpenedAt, Optional<Long> contestOpenedAt) {
        if (duelOpenedAt.isPresent() && contestOpenedAt.isPresent()) {
            return Optional.of(duelOpenedAt.get() <= contestOpenedAt.get() ? Route.PACK_DUEL : Route.GAME_OF_KINGS);
        }
        if (duelOpenedAt.isPresent()) {
            return Optional.of(Route.PACK_DUEL);
        }
        return contestOpenedAt.isPresent() ? Optional.of(Route.GAME_OF_KINGS) : Optional.empty();
    }
}
