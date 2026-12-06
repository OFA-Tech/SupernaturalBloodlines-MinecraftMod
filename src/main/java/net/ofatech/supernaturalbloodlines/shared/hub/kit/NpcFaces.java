package net.ofatech.supernaturalbloodlines.shared.hub.kit;

import java.util.Map;
import java.util.Optional;

/**
 * Which boss portrait ({@code textures/gui/boss/<name>.png}) stands for a person the hub draws when that person is one of our NPC Originals (R492): the same picture the
 * boss bar shows, instead of a default player skin. The raw name is {@code npc:<id>}, as the server sends it; anyone else (a player, a creature, "?") has none and keeps
 * the player face. Klaus is drawn in his human form. Pure: no Minecraft classes.
 */
public final class NpcFaces {
    private static final String PREFIX = "npc:";
    private static final Map<String, String> TEXTURES = Map.of(
            "mikael", "mikael",
            "finn", "finn",
            "elijah", "elijah",
            "kol", "kol",
            "rebekah", "rebekah",
            "klaus", "klaus_human");

    private NpcFaces() {
    }

    /** The portrait's file name under {@code textures/gui/boss/} (no extension) for {@code raw}, when it names an NPC Original who has one. */
    public static Optional<String> textureOf(String raw) {
        if (raw == null || !raw.startsWith(PREFIX)) {
            return Optional.empty();
        }
        return Optional.ofNullable(TEXTURES.get(raw.substring(PREFIX.length())));
    }

    /** Every texture a name can resolve to (a test checks each is in the jar). */
    public static java.util.Collection<String> textures() {
        return TEXTURES.values();
    }
}
