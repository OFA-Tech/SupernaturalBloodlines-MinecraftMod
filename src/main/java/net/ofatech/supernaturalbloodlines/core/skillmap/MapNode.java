package net.ofatech.supernaturalbloodlines.core.skillmap;

import java.util.List;
import org.jetbrains.annotations.Nullable;

/**
 * One skill on the map. Pure: no game classes. {@code id} is a foreign skill's resource id or our catalogue id; {@code parents} are the ids of the skills that must
 * be owned first (any one of them, as Vampirism checks the parent node); {@code exclusive} names the either-or group (the other skills of the same node);
 * {@code actionId} is the id of the action an ACTION skill gives (null for the rest).
 */
public record MapNode(String id, Source source, Region region, PointKind pointKind, int cost, List<String> parents, @Nullable String exclusive, NodeKind kind,
                      boolean lord, String title, String description, @Nullable String actionId) {
    public enum Source { VAMPIRISM, WEREWOLVES, SUPERNATURAL }

    public MapNode {
        parents = List.copyOf(parents);
    }
}
