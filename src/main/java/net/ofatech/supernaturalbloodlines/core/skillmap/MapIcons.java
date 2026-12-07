package net.ofatech.supernaturalbloodlines.core.skillmap;

import java.util.ArrayList;
import java.util.List;
import org.jetbrains.annotations.Nullable;

/**
 * Where the picture of a node comes from (R530): the mod's own icon for its own skills, never a blank disc. Pure: the screen asks which files to try and draws the first
 * that exists; only when none does, the "unknown" rune, logged once.
 * <ul>
 *   <li>Vampirism and Werewolves resolve a skill's icon the way Vampirism's own skill screen does ({@code SkillNodeScreen.getSkillIconLocation}): an action skill
 *       shows its action's picture, {@code <ns>:textures/actions/<action>.png}; any other skill {@code <ns>:textures/skills/<skill>.png}.</li>
 *   <li>Our skills use the hub's own skill pictures (the {@code S-*} sprites the Skills page already drew).</li>
 * </ul>
 */
public final class MapIcons {
    /** A texture of a mod, or one of our own skills' sprites ({@code path} is then the skill id). */
    public record Ref(boolean ours, String namespace, String path) {
        public String id() {
            return ours ? "ours:" + path : namespace + ":" + path;
        }
    }

    private MapIcons() {
    }

    /** The files to try, best first. A foreign skill without an action tries its skill picture only; with one, the action's first, then the skill's. */
    public static List<Ref> candidates(MapNode.Source source, String skillId, @Nullable String actionId) {
        List<Ref> out = new ArrayList<>(2);
        if (source == MapNode.Source.SUPERNATURAL) {
            out.add(new Ref(true, "", skillId));
            return out;
        }
        if (actionId != null && actionId.indexOf(':') > 0) {
            out.add(new Ref(false, ns(actionId), "textures/actions/" + path(actionId) + ".png"));
        }
        out.add(new Ref(false, ns(skillId), "textures/skills/" + path(skillId) + ".png"));
        return out;
    }

    /** The first candidate that {@code exists}, or null when none does (the caller draws the unknown rune). */
    @Nullable
    public static Ref resolve(MapNode.Source source, String skillId, @Nullable String actionId, java.util.function.Predicate<Ref> exists) {
        for (Ref r : candidates(source, skillId, actionId)) {
            if (exists.test(r)) {
                return r;
            }
        }
        return null;
    }

    private static String ns(String id) {
        int i = id.indexOf(':');
        return i < 0 ? "minecraft" : id.substring(0, i);
    }

    private static String path(String id) {
        return id.substring(id.indexOf(':') + 1);
    }
}
