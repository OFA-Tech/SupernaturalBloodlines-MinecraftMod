package net.ofatech.supernaturalbloodlines.parts.supernatural.client.skillmap;

import java.util.Locale;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.ofatech.supernaturalbloodlines.core.skillmap.MapNode;
import net.ofatech.supernaturalbloodlines.core.skillmap.NodeState;
import net.ofatech.supernaturalbloodlines.core.skillmap.NodeStatus;
import net.ofatech.supernaturalbloodlines.core.skillmap.Region;
import net.ofatech.supernaturalbloodlines.core.skillmap.RegionAccess;
import net.ofatech.supernaturalbloodlines.core.supernatural.VampireSideRules;

/** The panel on the right: the chosen node's name, source, price against the credits, what it does, why it is locked, and the Unlock and Reset buttons. */
final class SidePanel {
    private static final String KEY = SkillMapScreen.KEY;

    private SidePanel() {
    }

    private static String faction(Region r) {
        return switch (r) {
            case VAMPIRE -> "vampirism:vampire";
            case HUNTER -> "vampirism:hunter";
            case WEREWOLF -> "werewolves:werewolf";
            case SUPERNATURAL -> null;
        };
    }

    static void draw(GuiGraphics g, Font font, SkillMapScreen s, Button unlock, Button reset) {
        int x = s.canvasW();
        int w = SkillMapScreen.PANEL_W;
        g.fill(x, 0, x + w, s.height, 0xF0101018);
        g.fill(x, 0, x + 1, s.height, 0xFF303040);
        unlock.visible = false;
        reset.visible = false;
        int tx = x + 8, tw = w - 16;
        int y = 10;
        MapNode n = s.selectedNode();
        if (n == null) {
            y = text(g, font, Component.translatable(KEY + "panel.hint"), tx, y, tw, 0xFFA0A0B0);
            return;
        }
        NodeStatus st = s.statusOf(n);
        RegionAccess.Access access = s.built().access().get(n.region());
        y = text(g, font, Component.literal(n.title()).withStyle(net.minecraft.ChatFormatting.BOLD), tx, y, tw, 0xFF000000 | MapCanvas.tint(n.region())) + 2;
        y = text(g, font, Component.translatable(KEY + "source." + n.source().name().toLowerCase(Locale.ROOT)), tx, y, tw, 0xFF9090A0) + 4;
        y = text(g, font, n.description().isEmpty() ? Component.translatable(KEY + "panel.no_description") : Component.literal(n.description()), tx, y, tw, 0xFFD0D0D8) + 6;
        if (st.state() == NodeState.PREVIEW) {
            text(g, font, Component.translatable(KEY + "needs." + n.region().name().toLowerCase(Locale.ROOT)), tx, y, tw, 0xFFE0A050);
            return;
        }
        int have = s.built().credits().getOrDefault(n.pointKind(), 0);
        Component kind = Component.translatable(KEY + "kind." + n.pointKind().name().toLowerCase(Locale.ROOT));
        if (st.state() != NodeState.OWNED) {
            y = text(g, font, Component.translatable(KEY + "panel.cost", n.cost(), kind, have), tx, y, tw, have >= n.cost() ? 0xFF60D070 : 0xFFE06060) + 4;
        }
        if (st.state() == NodeState.OWNED) {
            y = text(g, font, Component.translatable(KEY + "state.owned"), tx, y, tw, 0xFF60D070) + 2;
        } else if (st.state() == NodeState.AVAILABLE) {
            y = text(g, font, Component.translatable(KEY + "state.available"), tx, y, tw, 0xFFE8C55A) + 2;
        } else if (st.reason() != null) {
            y = text(g, font, Component.translatable(KEY + "lock." + st.reason().name().toLowerCase(Locale.ROOT)), tx, y, tw, 0xFFB0B0B8) + 2;
        }
        if (n.actionId() != null && n.region() == Region.VAMPIRE && !"vampirism:vampire".equals(s.built().resetFactionId())) {
            String why = VampireSideRules.exclusionReason(n.actionId());
            y = text(g, font, why != null ? Component.translatable(KEY + "panel.action_excluded", why)
                    : Component.translatable(KEY + "panel.action_wheel"), tx, y + 2, tw, why != null ? 0xFFE0A050 : 0xFF9090A0);
        } else if (n.actionId() != null && st.state() == NodeState.OWNED) {
            y = text(g, font, Component.translatable(KEY + "panel.action_wheel"), tx, y + 2, tw, 0xFF9090A0);
        }
        y += 6;
        if (access == RegionAccess.Access.LIVE && s.unlockable(n)) {
            unlock.visible = true;
            unlock.setY(y);
            y += 24;
        }
        String own = faction(n.region());
        if (access == RegionAccess.Access.LIVE && own != null) {
            if (own.equals(s.built().resetFactionId())) {
                reset.setMessage(Component.translatable(KEY + "reset", Component.translatable(KEY + "region." + n.region().name().toLowerCase(Locale.ROOT))));
                reset.visible = true;
                reset.setY(y);
            } else if (n.region() == Region.VAMPIRE) {
                text(g, font, Component.translatable(KEY + "panel.vampire_side_reset"), tx, y, tw, 0xFF9090A0);
            }
        }
    }

    private static int text(GuiGraphics g, Font font, Component c, int x, int y, int w, int color) {
        for (var line : font.split(c, w)) {
            g.drawString(font, line, x, y, color, false);
            y += 10;
        }
        return y;
    }
}
