package net.ofatech.supernaturalbloodlines.core.skillmap;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What the Vampirism/Werewolves side hands the map (client reads, spec 6): the nodes, the tree shapes by region (node ids already qualified, {@link NodeIds}), the
 * state of each node for this player, the credits of the live regions, the live regions, and the faction whose reset button the map may offer (null for none).
 */
public record ForeignData(List<MapNode> nodes, Map<Region, ShapeNode> level, Map<Region, ShapeNode> lord, Map<String, NodeStatus> status,
                          Map<PointKind, Integer> credits, Set<Region> live, String resetFactionId, String problem) {
}
