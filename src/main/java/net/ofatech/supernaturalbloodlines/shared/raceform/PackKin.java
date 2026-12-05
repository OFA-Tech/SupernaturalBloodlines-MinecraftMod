package net.ofatech.supernaturalbloodlines.shared.raceform;

import java.util.function.Predicate;
import net.minecraft.server.level.ServerPlayer;

/**
 * Whether a player counts as werewolf kin for a pack: a Moon-Bound wolf in human form, who has no werewolf form of their own to be told by. The pack
 * rules ask this next to the werewolf fact they already read; the race forms part installs the answer, and without it (or without Werewolves) it is
 * always no. Vanilla types only.
 */
public final class PackKin {
    private static volatile Predicate<ServerPlayer> source = p -> false;

    private PackKin() {
    }

    public static boolean werewolfLike(ServerPlayer p) {
        return source.test(p);
    }

    public static void install(Predicate<ServerPlayer> predicate) {
        source = predicate == null ? p -> false : predicate;
    }
}
