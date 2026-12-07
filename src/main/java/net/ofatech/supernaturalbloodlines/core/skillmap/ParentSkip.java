package net.ofatech.supernaturalbloodlines.core.skillmap;

import java.util.List;
import java.util.function.Predicate;

/**
 * R562: with {@code show_accurate_skills} on, a node does not wait for a locked parent. Vampirism and Werewolves answer {@code PARENT_NOT_ENABLED} when the parent node
 * is not owned; this takes that answer back when every skill of every missing ancestor node is locked (a locked node can never be owned, so it would strand the whole branch)
 * and answers what the mod would have answered with the parent in place: points, then the either-or partner. Any other answer of the mod is kept. Pure.
 */
public final class ParentSkip {
    private ParentSkip() {
    }

    /** The nodes from the root of {@code root} down to the node that holds {@code skillId}, root first; empty when no node holds it. */
    public static List<ShapeNode> pathTo(ShapeNode root, String skillId) {
        if (root.skills().contains(skillId)) {
            return List.of(root);
        }
        for (ShapeNode c : root.children()) {
            List<ShapeNode> below = pathTo(c, skillId);
            if (!below.isEmpty()) {
                java.util.ArrayList<ShapeNode> out = new java.util.ArrayList<>();
                out.add(root);
                out.addAll(below);
                return List.copyOf(out);
            }
        }
        return List.of();
    }

    /**
     * @param result    the mod's {@code ISkillHandler.Result} name
     * @param ancestors the skills of each ancestor node, nearest parent first, up to the root
     * @param node      the skills of the node of the skill being bought (it holds {@code self})
     * @return the result name to use
     */
    public static String adjust(String result, List<List<String>> ancestors, Predicate<String> owned, Predicate<String> locked, List<String> node, String self, int left,
                                int cost) {
        if (!"PARENT_NOT_ENABLED".equals(result) || ancestors.isEmpty()) {
            return result;
        }
        for (List<String> level : ancestors) {
            if (level.stream().anyMatch(owned)) {
                break;
            }
            if (level.isEmpty() || !level.stream().allMatch(locked)) {
                return result;
            }
        }
        if (left < cost) {
            return "NO_POINTS";
        }
        if (node.stream().anyMatch(s -> !s.equals(self) && owned.test(s))) {
            return "OTHER_NODE_SKILL";
        }
        return "OK";
    }
}
