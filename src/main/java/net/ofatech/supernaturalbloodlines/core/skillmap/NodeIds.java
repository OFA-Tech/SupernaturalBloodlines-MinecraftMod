package net.ofatech.supernaturalbloodlines.core.skillmap;

import java.util.Locale;

/**
 * Foreign nodes are named {@code <skill id>#<region>}, because one skill can sit in the trees of two regions (Werewolves' lord tree reuses three Vampirism lord skills)
 * and a node id must be unique on the map. Our own ids ({@code S-VAM-4}) are used as they are. Pure.
 */
public final class NodeIds {
    private NodeIds() {
    }

    public static String foreign(String skillId, Region region) {
        return skillId + "#" + region.name().toLowerCase(Locale.ROOT);
    }

    /** The mod's own skill id of a node id: the part before the region mark (the whole id for one of ours). */
    public static String skillOf(String nodeId) {
        int i = nodeId.indexOf('#');
        return i < 0 ? nodeId : nodeId.substring(0, i);
    }

    /** The region named by a foreign node id, or null for one of ours or a malformed one. */
    public static Region regionOf(String nodeId) {
        int i = nodeId.indexOf('#');
        if (i < 0) {
            return null;
        }
        try {
            return Region.valueOf(nodeId.substring(i + 1).toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** The same shape with every skill renamed to its foreign node id in this region. */
    public static ShapeNode qualify(ShapeNode n, Region region) {
        return new ShapeNode(n.id(), n.skills().stream().map(s -> foreign(s, region)).toList(), n.children().stream().map(c -> qualify(c, region)).toList());
    }
}

