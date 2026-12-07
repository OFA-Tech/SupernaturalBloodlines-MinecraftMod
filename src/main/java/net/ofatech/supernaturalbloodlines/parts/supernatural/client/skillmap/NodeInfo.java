package net.ofatech.supernaturalbloodlines.parts.supernatural.client.skillmap;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.ofatech.supernaturalbloodlines.core.skillmap.MapNode;
import net.ofatech.supernaturalbloodlines.core.skillmap.NodeKind;
import net.ofatech.supernaturalbloodlines.core.skillmap.NodeState;
import net.ofatech.supernaturalbloodlines.core.skillmap.NodeStatus;
import net.ofatech.supernaturalbloodlines.core.skillmap.PanelText;
import net.ofatech.supernaturalbloodlines.core.skillmap.Region;
import net.ofatech.supernaturalbloodlines.core.skillmap.RegionAccess;
import net.ofatech.supernaturalbloodlines.core.supernatural.VampireSideRules;
import org.jetbrains.annotations.Nullable;

/**
 * What the panel says about the chosen node, as text lines the three places that show it lay out their own way: the full screen's side panel, the Grimoire's left page
 * and the Blood Moon's and Tensura's info panel ({@code Detail}). One reading of the model, so they never disagree (R532): name, state, kind (Passive, Action,
 * Attribute), source mod, description, "Costs N <kind> points · You have M", what it needs (the skills before it, the either-or partner), and what unlocking does.
 */
public record NodeInfo(MapNode node, NodeStatus status, boolean live, boolean canUnlock, Component state, int stateRole, Component kind, Component source, String description,
                @Nullable Component cost, boolean affordable, List<Component> needs, List<Component> notes) {
    /** The state's colour role: 0 muted, 1 good, 2 accent, 3 bad. */
    public static final int MUTED = 0, GOOD = 1, ACCENT = 2, BAD = 3;
    private static final String KEY = SkillMapScreen.KEY;

    static NodeInfo of(MapModel m, MapNode n) {
        NodeStatus st = m.statusOf(n);
        boolean live = m.accessOf(n.region()) == RegionAccess.Access.LIVE;
        String regionName = n.region().name().toLowerCase(Locale.ROOT);
        Component state;
        int role;
        if (st.state() == NodeState.PREVIEW) {
            state = Component.translatable(KEY + "state.preview");
            role = MUTED;
        } else if (st.state() == NodeState.OWNED) {
            state = Component.translatable(KEY + "state.owned_name");
            role = GOOD;
        } else if (st.state() == NodeState.AVAILABLE) {
            state = Component.translatable(KEY + "state.available_name");
            role = ACCENT;
        } else {
            state = Component.translatable(KEY + "state.locked_name");
            role = MUTED;
        }
        Component kind = Component.translatable(KEY + "node_kind." + (n.kind() == NodeKind.ACTION ? "action" : n.kind() == NodeKind.ATTRIBUTE ? "attribute" : "passive"));
        Component source = Component.translatable(KEY + "source." + n.source().name().toLowerCase(Locale.ROOT));
        int have = m.built().credits().getOrDefault(n.pointKind(), 0);
        boolean affordable = have >= n.cost();
        Component cost = null;
        List<Component> needs = new ArrayList<>();
        List<Component> notes = new ArrayList<>();
        if (st.state() == NodeState.PREVIEW) {
            notes.add(Component.translatable(KEY + "needs." + regionName).withStyle(ChatFormatting.GOLD));
        } else {
            Component kindName = Component.translatable(KEY + "kind." + n.pointKind().name().toLowerCase(Locale.ROOT));
            if (st.state() != NodeState.OWNED) {
                cost = Component.translatable(KEY + "panel.cost", n.cost(), kindName, have);
            }
            if (st.state() == NodeState.LOCKED && st.reason() != null) {
                needs.add(Component.translatable(KEY + "lock." + st.reason().name().toLowerCase(Locale.ROOT)));
            }
            List<String> parents = new ArrayList<>();
            for (String p : n.parents()) {
                m.built().graph().nodes().stream().filter(x -> x.id().equals(p)).findFirst().ifPresent(x -> parents.add(x.title()));
            }
            if (!parents.isEmpty() && st.state() != NodeState.OWNED) {
                needs.add(Component.translatable(KEY + "panel.requires", String.join(" / ", parents)));
            }
            if (n.exclusive() != null) {
                List<String> others = new ArrayList<>();
                for (MapNode x : m.built().graph().nodes()) {
                    if (n.exclusive().equals(x.exclusive()) && !x.id().equals(n.id())) {
                        others.add(x.title());
                    }
                }
                if (!others.isEmpty()) {
                    needs.add(Component.translatable(KEY + "panel.either_or", String.join(" / ", others)));
                }
            }
            if (n.actionId() != null && n.region() == Region.VAMPIRE && !"vampirism:vampire".equals(m.built().resetFactionId())) {
                String why = VampireSideRules.exclusionReason(n.actionId());
                notes.add(why != null ? Component.translatable(KEY + "panel.action_excluded", why) : Component.translatable(KEY + "panel.action_wheel"));
            } else if (n.actionId() != null && st.state() == NodeState.OWNED) {
                notes.add(Component.translatable(KEY + "panel.action_wheel"));
            }
        }
        boolean can = live && st.state() == NodeState.AVAILABLE;
        return new NodeInfo(n, st, live, can, state, role, kind, source, n.description(), cost, affordable, needs, notes);
    }

    /** "Passive · Supernatural": short on purpose, the kind of point is in the cost line. */
    public Component kindLine() {
        return Component.literal(PanelText.kindLine(kind.getString(), source.getString()));
    }

    /** The label of the unlock button: Unlock, or why it cannot be pressed. */
    public Component unlockLabel() {
        if (status.state() == NodeState.OWNED) {
            return Component.translatable(KEY + "state.owned_name");
        }
        if (status.state() == NodeState.PREVIEW) {
            return Component.translatable(KEY + "unlock_preview");
        }
        if (status.state() == NodeState.LOCKED) {
            return Component.translatable(KEY + "unlock_locked");
        }
        return Component.translatable(KEY + "unlock");
    }

    /** True when the button is lit: the owner's own rules (Vampirism's, Werewolves', ours) say the node can be bought now; the server checks again. */
    public boolean unlockEnabled() {
        return canUnlock;
    }
}
