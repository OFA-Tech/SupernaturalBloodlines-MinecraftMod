package net.ofatech.supernaturalbloodlines.shared.raceform;

import java.util.function.BiPredicate;
import net.minecraft.server.level.ServerPlayer;

/**
 * "Does this player look human right now": the one answer every perception site asks (what a human NPC does when it sees someone). Biology keeps
 * asking the race: taking a species, being turned, whose blood a bite takes and who belongs to a group are not about looks. Without the race
 * forms part the answer is the race's own, so nothing changes. Vanilla types only.
 */
public final class LooksHuman {
    private static final BiPredicate<ServerPlayer, Boolean> BY_RACE = (p, raceHumanLike) -> raceHumanLike;
    private static volatile BiPredicate<ServerPlayer, Boolean> source = BY_RACE;

    private LooksHuman() {
    }

    /** @param raceHumanLike what the race alone says */
    public static boolean of(ServerPlayer p, boolean raceHumanLike) {
        return source.test(p, raceHumanLike);
    }

    public static void install(BiPredicate<ServerPlayer, Boolean> predicate) {
        source = predicate == null ? BY_RACE : predicate;
    }
}
