package net.ofatech.supernaturalbloodlines.parts.supernatural.showaccurate;

import de.teamlapen.vampirism.api.VampirismRegistries;
import de.teamlapen.vampirism.api.entity.player.skills.ISkill;
import de.teamlapen.vampirism.api.entity.player.skills.ISkillHandler;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.ofatech.supernaturalbloodlines.core.skillmap.NodeIds;
import net.ofatech.supernaturalbloodlines.core.skillmap.ParentSkip;
import net.ofatech.supernaturalbloodlines.core.skillmap.ShapeNode;
import net.ofatech.supernaturalbloodlines.core.skillmap.ShowLocks;
import net.ofatech.supernaturalbloodlines.parts.supernatural.skillmap.ForeignShapes;

/**
 * R561-R562: what {@code show_accurate_skills} does to a purchase, shared by the server's unlock routes and the map's states so they cannot disagree. The mod's own handler
 * still answers first ({@code canSkillBeEnabled}); this only turns a {@code PARENT_NOT_ENABLED} into the answer the mod would give if every locked ancestor were owned
 * ({@link ParentSkip}). Linked to Vampirism: reached only after {@code isLoaded("vampirism")}.
 */
public final class ShowAccurateSkills {
    private ShowAccurateSkills() {
    }

    /** The nodes from a tree root down to the node holding this skill, over the trees the handler has unlocked; empty when it is in none or a shape cannot be read. */
    public static List<ShapeNode> pathOf(Level level, ISkillHandler<?> handler, String skillId) {
        for (var tree : handler.unlockedSkillTrees()) {
            ShapeNode root = ForeignShapes.read(level, tree);
            if (root != null) {
                List<ShapeNode> path = ParentSkip.pathTo(root, skillId);
                if (!path.isEmpty()) {
                    return path;
                }
            }
        }
        return List.of();
    }

    /**
     * The result name to use for {@code skill}: the mod's {@code result}, except that with the setting on a missing parent that is only locked skills does not count.
     *
     * @param path the nodes from the root to the skill's node (as {@link #pathOf} gives them; a node id of the map is fine), read only when it matters
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static String adjust(ISkillHandler handler, ISkill skill, String result, Supplier<List<ShapeNode>> path) {
        if (!ShowLocks.on() || !"PARENT_NOT_ENABLED".equals(result)) {
            return result;
        }
        List<ShapeNode> p = path.get();
        if (p.isEmpty()) {
            return result;
        }
        List<List<String>> ancestors = new ArrayList<>();
        for (int i = p.size() - 2; i >= 0; i--) {
            ancestors.add(ids(p.get(i)));
        }
        ResourceLocation self = VampirismRegistries.SKILL.get().getKey(skill);
        return ParentSkip.adjust(result, ancestors, id -> owned(handler, id), ShowLocks::skillLocked, ids(p.get(p.size() - 1)), self == null ? "" : self.toString(),
                handler.getLeftSkillPoints(), skill.getSkillPointCost());
    }

    private static List<String> ids(ShapeNode n) {
        return n.skills().stream().map(NodeIds::skillOf).toList();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static boolean owned(ISkillHandler handler, String id) {
        ISkill s = VampirismRegistries.SKILL.get().getOptional(ResourceLocation.parse(id)).orElse(null);
        return s != null && handler.isSkillEnabled(s);
    }
}
