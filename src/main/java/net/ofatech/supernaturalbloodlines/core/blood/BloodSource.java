package net.ofatech.supernaturalbloodlines.core.blood;

import java.util.UUID;

/** Whose blood a bottle holds. Server-side only: it lives sealed on the stack (R210) and a client is never told any of it. */
public record BloodSource(UUID id, String name, boolean npc, BloodKind kind) {
}
