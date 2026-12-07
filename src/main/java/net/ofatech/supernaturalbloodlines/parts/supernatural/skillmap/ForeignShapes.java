package net.ofatech.supernaturalbloodlines.parts.supernatural.skillmap;

import com.mojang.logging.LogUtils;
import de.teamlapen.vampirism.api.entity.factions.ISkillNode;
import de.teamlapen.vampirism.api.entity.factions.ISkillTree;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.world.level.Level;
import net.ofatech.supernaturalbloodlines.core.skillmap.ShapeNode;
import org.slf4j.Logger;

/**
 * The shape (parent and children) of a Vampirism skill tree. It is not in the API jar: it is read through {@code ISkillTreeData.getData(level).root(tree)} and the
 * node configuration's {@code node()} and {@code children()} by name. Any failure is one warning and an empty answer, and the map falls back to a flat list for
 * that tree (spec 3.2). The skill map reads it on the client and the show-accurate rules (R562) on the server. Linked to Vampirism: reached only after {@code isLoaded("vampirism")}.
 */
public final class ForeignShapes {
    private static final Logger LOG = LogUtils.getLogger();
    /** For tests: makes every read fail like a changed Vampirism would. */
    public static volatile boolean failForTest;
    private static boolean warned;

    private ForeignShapes() {
    }

    /** The tree's shape, or null when it cannot be read. */
    public static ShapeNode read(Level level, Holder<ISkillTree> tree) {
        try {
            if (failForTest) {
                throw new ReflectiveOperationException("failForTest");
            }
            Class<?> data = Class.forName("de.teamlapen.vampirism.data.ISkillTreeData");
            Object d = data.getMethod("getData", Level.class).invoke(null, level);
            Object root = data.getMethod("root", Holder.class).invoke(d, tree);
            return node(root);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            if (!warned) {
                warned = true;
                LOG.warn("Could not read Vampirism's skill tree shape; the skill map lists those skills without paths: {}", e.toString());
            }
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    private static ShapeNode node(Object cfg) throws ReflectiveOperationException {
        Method nodeM = cfg.getClass().getMethod("node");
        Method childrenM = cfg.getClass().getMethod("children");
        Holder<ISkillNode> holder = (Holder<ISkillNode>) nodeM.invoke(cfg);
        List<String> skills = new ArrayList<>();
        for (Holder<? extends de.teamlapen.vampirism.api.entity.player.skills.ISkill<?>> s : holder.value().skills()) {
            skills.add(s.unwrapKey().orElseThrow().location().toString());
        }
        List<ShapeNode> kids = new ArrayList<>();
        for (Object c : (List<Object>) childrenM.invoke(cfg)) {
            kids.add(node(c));
        }
        return new ShapeNode(holder.unwrapKey().orElseThrow().location().toString(), skills, kids);
    }
}
