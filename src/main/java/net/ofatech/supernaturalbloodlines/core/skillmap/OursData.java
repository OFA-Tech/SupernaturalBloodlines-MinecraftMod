package net.ofatech.supernaturalbloodlines.core.skillmap;

import java.util.List;
import java.util.Map;

/** Our own skills for the map: the nodes, where each sits in its tree (rung and tree block), the state of each, and the player's SP. */
public record OursData(List<MapNode> nodes, List<OursLayout.Entry> layout, Map<String, NodeStatus> status, int sp) {
}
