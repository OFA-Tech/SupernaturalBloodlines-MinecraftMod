package net.ofatech.supernaturalbloodlines.core.blood;

import java.util.UUID;

/** Whose blood a bottle holds. Server-side only: it lives sealed on the stack (R210) and a client is never told any of it. */
public record BloodSource(UUID id, String name, boolean npc, BloodKind kind) {
    /** The id of a source that is no one (a bottle with no person behind it): the nil UUID. */
    public static final UUID NOBODY = new UUID(0L, 0L);

    /** Whether a person (a player or an NPC Original) is behind this blood. */
    public boolean hasPerson() {
        return !NOBODY.equals(id);
    }
}
