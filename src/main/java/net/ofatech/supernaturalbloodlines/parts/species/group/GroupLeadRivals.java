package net.ofatech.supernaturalbloodlines.parts.species.group;

import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import net.ofatech.supernaturalbloodlines.core.group.coven.VoteKind;
import net.ofatech.supernaturalbloodlines.parts.species.pack.PackIndex;

/**
 * A group of several types can have more than one lead contest open (a duel, a Game of Kings, a call for a new Regent). The first to move the lead wins;
 * when the lead moves, every other one ends with no winner and no cooldown. The Game of Kings and the duel end themselves when the lead moves;
 * this closes the Regent call.
 */
public final class GroupLeadRivals {
    private static boolean registered;

    private GroupLeadRivals() {
    }

    public static synchronized void register() {
        if (registered) {
            return;
        }
        registered = true;
        PackIndex.onLeadershipMoved((old, next) -> {
            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            if (server != null) {
                cancelRegentCall(server, next);
            }
        });
    }

    /** Ends an open call for a new Regent of the group the new leader now leads, with no cooldown written. */
    public static void cancelRegentCall(MinecraftServer server, UUID leader) {
        GroupIndex groups = GroupIndex.get(server.overworld());
        groups.existingGroupOf(leader).ifPresent(group -> groups.openVotes(group).stream().filter(v -> v.kind == VoteKind.REGENT).toList().forEach(groups::cancelVote));
    }
}
