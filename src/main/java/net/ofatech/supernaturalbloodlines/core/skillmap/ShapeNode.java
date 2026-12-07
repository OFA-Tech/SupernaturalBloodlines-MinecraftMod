package net.ofatech.supernaturalbloodlines.core.skillmap;

import java.util.List;

/** One node of a Vampirism or Werewolves skill tree shape: its skills (two means either-or) and its child nodes. Pure. */
public record ShapeNode(String id, List<String> skills, List<ShapeNode> children) {
    public ShapeNode {
        skills = List.copyOf(skills);
        children = List.copyOf(children);
    }
}
