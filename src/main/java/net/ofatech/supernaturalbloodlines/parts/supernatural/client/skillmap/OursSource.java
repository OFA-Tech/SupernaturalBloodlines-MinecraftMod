package net.ofatech.supernaturalbloodlines.parts.supernatural.client.skillmap;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.ofatech.supernaturalbloodlines.core.skillmap.LockReason;
import net.ofatech.supernaturalbloodlines.core.skillmap.MapNode;
import net.ofatech.supernaturalbloodlines.core.skillmap.NodeKind;
import net.ofatech.supernaturalbloodlines.core.skillmap.NodeState;
import net.ofatech.supernaturalbloodlines.core.skillmap.NodeStatus;
import net.ofatech.supernaturalbloodlines.core.skillmap.OursData;
import net.ofatech.supernaturalbloodlines.core.skillmap.OursLayout;
import net.ofatech.supernaturalbloodlines.core.skillmap.PointKind;
import net.ofatech.supernaturalbloodlines.core.skillmap.Region;
import net.ofatech.supernaturalbloodlines.core.supernatural.SkillRules;
import net.ofatech.supernaturalbloodlines.core.supernatural.SkillSpec;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubSkills;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubView;
import net.ofatech.supernaturalbloodlines.shared.supernatural.VampirismSkillAccess;

/**
 * Our own skills for the map: the rows of the hub's old Skills page ({@link HubSkills}, the server's own rules), as nodes. Only the trees of the player's public
 * races are listed (a hidden gene has no tree), so what the map shows of us is what {@code HubView} already holds.
 */
public final class OursSource {
    private static final String HUB = "supernaturalbloodlines.hub.";

    private OursSource() {
    }

    public static OursData read(Player p, HubView v) {
        List<HubSkills.Row> rows = HubSkills.rows(v.skills(), v.state(), v.races(), spec -> VampirismSkillAccess.covers(p, spec));
        List<MapNode> nodes = new ArrayList<>();
        List<OursLayout.Entry> layout = new ArrayList<>();
        Map<String, NodeStatus> status = new LinkedHashMap<>();
        for (HubSkills.Row row : rows) {
            String after = row.entry() != null ? row.entry().after() : null;
            nodes.add(new MapNode(row.id(), MapNode.Source.SUPERNATURAL, Region.SUPERNATURAL, PointKind.SUPERNATURAL, row.cost(), after == null ? List.of() : List.of(after), null,
                    kind(v, row.id()), false, title(row), description(row.id()), null));
            int block = row.race() == null ? v.races().size() : Math.max(0, v.races().indexOf(row.race()));
            layout.add(new OursLayout.Entry(row.id(), row.entry() == null ? 0 : row.entry().rung(), block));
            // a restart sealed it (R596): drawn locked, "Sealed: earn it again"
            status.put(row.id(), row.state() != HubSkills.State.OWNED && net.ofatech.supernaturalbloodlines.core.restart.SealedAccess.sealed(p,
                    net.ofatech.supernaturalbloodlines.core.restart.Sealed.HUB_SKILL, row.id()) ? NodeStatus.SEALED : status(row.state(), row.why()));
        }
        return new OursData(nodes, layout, status, v.state().sp());
    }

    static NodeKind kind(HubView v, String id) {
        return v.skills().skill(id).map(OursSource::kind).orElse(NodeKind.PASSIVE);
    }

    static NodeKind kind(SkillSpec spec) {
        return spec.kinds().contains(SkillSpec.Kind.ATTR) ? NodeKind.ATTRIBUTE : NodeKind.PASSIVE;
    }

    /** The state the map draws for one of our rows (pure; the tests call it). */
    public static NodeStatus status(HubSkills.State s, SkillRules.Refusal why) {
        return switch (s) {
            case OWNED -> NodeStatus.OWNED;
            case COVERED -> new NodeStatus(NodeState.OWNED, LockReason.COVERED);
            case BUYABLE -> NodeStatus.AVAILABLE;
            case DORMANT -> NodeStatus.locked(LockReason.NOT_YOUR_KIND);
            case LOCKED -> NodeStatus.locked(why == null ? LockReason.PARENT : switch (why) {
                case RUNG -> LockReason.RUNG;
                case QUEST -> LockReason.QUEST;
                case SP -> LockReason.POINTS;
                case GHOUL_FROZEN -> LockReason.GHOUL_FROZEN;
                case COVERED -> LockReason.COVERED;
                default -> LockReason.PARENT;
            });
        };
    }

    private static String title(HubSkills.Row row) {
        return net.ofatech.supernaturalbloodlines.shared.i18n.DataText.of("skill", row.id(), "name", row.name()).getString();
    }

    private static String description(String id) {
        String key = HUB + "skill_desc." + id.toLowerCase(java.util.Locale.ROOT);
        return I18n.exists(key) ? I18n.get(key) : "";
    }
}
