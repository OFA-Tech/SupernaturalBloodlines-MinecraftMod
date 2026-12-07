package net.ofatech.supernaturalbloodlines.shared.compat;

import java.util.Optional;

/** What a ping shown by Ping Wheel is allowed to say: who made it and which entity it follows. Pure. */
public final class PingRule {
    public enum Action { KEEP, ANONYMISE, REMOVE }

    private PingRule() {
    }

    /**
     * @param author how the viewer sees the player who made the ping; empty when that is no player the client tracks
     * @param followed how the viewer sees the player the ping follows; empty when it follows no player
     */
    public static Action decide(Optional<SeenAs> author, Optional<SeenAs> followed) {
        if (followed.isPresent() && !followed.get().pingFollows()) {
            return Action.REMOVE;
        }
        if (author.isPresent() && !author.get().pingAuthorNamed()) {
            return Action.ANONYMISE;
        }
        return Action.KEEP;
    }
}
