package net.ofatech.supernaturalbloodlines.parts.supernatural.client.skillmap;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.skillmap.LockReason;
import net.ofatech.supernaturalbloodlines.core.skillmap.MapEdge;
import net.ofatech.supernaturalbloodlines.core.skillmap.MapNode;
import net.ofatech.supernaturalbloodlines.core.skillmap.MapTransform;
import net.ofatech.supernaturalbloodlines.core.skillmap.NodeKind;
import net.ofatech.supernaturalbloodlines.core.skillmap.NodeState;
import net.ofatech.supernaturalbloodlines.core.skillmap.NodeStatus;
import net.ofatech.supernaturalbloodlines.core.skillmap.Point;
import net.ofatech.supernaturalbloodlines.core.skillmap.Region;
import net.ofatech.supernaturalbloodlines.core.skillmap.RegionAccess;

/**
 * Draws the canvas: region plates, paths (lit between owned skills), nodes (frame by kind, tint by state, glow when owned, pulse when available) and, close up,
 * names. Placeholder art ({@code textures/gui/skillmap}), tinted at draw time so real art replaces the files without code. Off-screen nodes are skipped.
 */
final class MapCanvas {
    private static final String TEX = "textures/gui/skillmap/";
    private static final ResourceLocation ROUND = tex("node_round");
    private static final ResourceLocation SQUARE = tex("node_square");
    private static final ResourceLocation DIAMOND = tex("node_diamond");
    private static final ResourceLocation PLATE = tex("plate");
    private static final ResourceLocation MEDALLION = tex("medallion");
    private static final ResourceLocation GATE = tex("gate");
    private static final ResourceLocation OR = tex("or");
    /** Vampire crimson, Hunter bronze, Werewolf moonlit blue, Supernatural violet (spec 15). */
    private static final Map<Region, Integer> TINT = new EnumMap<>(Map.of(Region.VAMPIRE, 0xC03048, Region.HUNTER, 0xB87333, Region.WEREWOLF, 0x5B7FD6,
            Region.SUPERNATURAL, 0x8A5CD0));
    private static final int NODE_PX = 36;

    private MapCanvas() {
    }

    private static ResourceLocation tex(String name) {
        return ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, TEX + name + ".png");
    }

    static int tint(Region r) {
        return TINT.get(r);
    }

    private static void color(GuiGraphics g, int rgb, float a) {
        g.setColor(((rgb >> 16) & 255) / 255f, ((rgb >> 8) & 255) / 255f, (rgb & 255) / 255f, a);
    }

    private static void blit(GuiGraphics g, ResourceLocation t, double cx, double cy, double size) {
        g.blit(t, (int) Math.round(cx - size / 2), (int) Math.round(cy - size / 2), (int) Math.round(size), (int) Math.round(size), 0, 0, 64, 64, 64, 64);
    }

    static void draw(GuiGraphics g, Font font, SkillMapScreen s, int mouseX, int mouseY) {
        var built = s.built();
        MapTransform tf = s.transform();
        int top = SkillMapScreen.HEADER_H;
        g.pose().pushPose();
        g.pose().translate(0, top, 0);
        long time = net.minecraft.Util.getMillis();
        float pulse = 0.55f + 0.45f * (float) Math.sin(time / 400.0);

        plates(g, font, s, tf);
        double z = tf.zoom();
        color(g, 0xFFFFFF, 0.5f);
        blit(g, MEDALLION, tf.toScreenX(0), tf.toScreenY(0), 150 * z);
        g.setColor(1f, 1f, 1f, 1f);

        // paths first, one pass
        int w = Math.max(1, (int) Math.round(2 * z));
        for (MapEdge e : built.graph().edges()) {
            Point a = built.graph().position(e.from());
            Point b = built.graph().position(e.to());
            if (!tf.visible(a.x(), a.y(), 4) && !tf.visible(b.x(), b.y(), 4)) {
                continue;
            }
            NodeStatus from = built.status().get(e.from());
            NodeStatus to = built.status().get(e.to());
            MapNode child = nodeById(s, e.to());
            int rgb = tint(child == null ? Region.SUPERNATURAL : child.region());
            int argb;
            if (to != null && to.state() == NodeState.PREVIEW) {
                argb = 0x40808080;
            } else if (from != null && to != null && from.state() == NodeState.OWNED && to.state() == NodeState.OWNED) {
                argb = 0xFF000000 | rgb;
            } else if (from != null && from.state() == NodeState.OWNED && to != null && to.state() == NodeState.AVAILABLE) {
                argb = 0xA0000000 | rgb;
            } else {
                argb = 0x70303040;
            }
            elbow(g, tf.toScreenX(a.x()), tf.toScreenY(a.y()), tf.toScreenX(b.x()), tf.toScreenY(b.y()), w, argb);
        }

        MapNode hovered = null;
        for (MapNode n : built.graph().nodes()) {
            Point p = built.graph().position(n.id());
            if (!tf.visible(p.x(), p.y(), 1.5)) {
                continue;
            }
            double cx = tf.toScreenX(p.x()), cy = tf.toScreenY(p.y());
            double size = NODE_PX * z;
            NodeStatus st = s.statusOf(n);
            boolean dim = !s.matches(n);
            int rgb = tint(n.region());
            ResourceLocation frame = n.kind() == NodeKind.ACTION ? DIAMOND : n.kind() == NodeKind.ATTRIBUTE ? SQUARE : ROUND;
            switch (st.state()) {
                case OWNED -> {
                    color(g, rgb, 0.45f);
                    blit(g, frame, cx, cy, size * 1.45);
                    color(g, rgb, 1f);
                }
                case AVAILABLE -> color(g, 0xE8C55A, pulse * (dim ? 0.3f : 1f));
                case PREVIEW -> color(g, 0x707078, 0.5f);
                default -> color(g, 0x30303A, 1f);
            }
            if (st.state() == NodeState.AVAILABLE) {
                blit(g, frame, cx, cy, size * 1.12);
                color(g, 0x1A1A24, 1f);
                blit(g, frame, cx, cy, size * 0.86);
                color(g, 0xE8C55A, 1f);
                blit(g, frame, cx, cy, size * 0.6);
            } else if (st.state() == NodeState.OWNED) {
                blit(g, frame, cx, cy, size);
            } else {
                blit(g, frame, cx, cy, size);
            }
            if (n.id().equals(s.selected())) {
                color(g, 0xFFFFFF, 1f);
                blit(g, frame, cx, cy, size * 1.25);
            }
            if (dim) {
                color(g, 0x000000, 0.55f);
                blit(g, frame, cx, cy, size);
            }
            g.setColor(1f, 1f, 1f, 1f);
            if (z >= 0.55) {
                String glyph = n.title().isEmpty() ? "?" : n.title().substring(0, 1);
                g.drawString(font, glyph, (int) Math.round(cx - font.width(glyph) / 2.0), (int) Math.round(cy - 4), st.state() == NodeState.LOCKED ? 0xFF707078 : 0xFFFFFFFF, false);
            }
            if (z >= 0.9) {
                String label = trim(font, n.title(), (int) (56 * z));
                g.drawString(font, label, (int) Math.round(cx - font.width(label) / 2.0), (int) Math.round(cy + size / 2 + 2), dim ? 0xFF505058 : 0xFFC8C8D0, false);
            }
            if (n.exclusive() != null && z >= 0.6) {
                color(g, 0xFFFFFF, 0.8f);
                blit(g, OR, cx + size * 0.62, cy - size * 0.55, 10 * z + 4);
                g.setColor(1f, 1f, 1f, 1f);
            }
            if (st.reason() == LockReason.LORD_LEVEL && n.parents().isEmpty() && n.lord()) {
                color(g, tint(n.region()), 0.9f);
                blit(g, GATE, cx, cy - size * 0.9, 20 * z + 8);
                g.setColor(1f, 1f, 1f, 1f);
            }
            if (Math.abs(mouseX - cx) <= size / 2 && Math.abs(mouseY - SkillMapScreen.HEADER_H - cy) <= size / 2 && mouseX < s.canvasW()) {
                hovered = n;
            }
        }
        g.pose().popPose();
        if (hovered != null) {
            g.renderComponentTooltip(font, List.of(Component.literal(hovered.title()),
                    Component.translatable(SkillMapScreen.KEY + "source." + hovered.source().name().toLowerCase(java.util.Locale.ROOT)).withStyle(net.minecraft.ChatFormatting.GRAY)), mouseX, mouseY);
        }
    }

    private static MapNode nodeById(SkillMapScreen s, String id) {
        for (MapNode n : s.built().graph().nodes()) {
            if (n.id().equals(id)) {
                return n;
            }
        }
        return null;
    }

    private static String trim(Font font, String text, int max) {
        if (font.width(text) <= max) {
            return text;
        }
        String t = text;
        while (t.length() > 1 && font.width(t + "..") > max) {
            t = t.substring(0, t.length() - 1);
        }
        return t + "..";
    }

    /** A right-angle path: along the longer axis, across, along again. */
    private static void elbow(GuiGraphics g, double x1, double y1, double x2, double y2, int w, int argb) {
        int a = (int) Math.round(x1), b = (int) Math.round(y1), c = (int) Math.round(x2), d = (int) Math.round(y2);
        int h = w / 2;
        if (Math.abs(c - a) >= Math.abs(d - b)) {
            int mx = (a + c) / 2;
            g.fill(Math.min(a, mx), b - h, Math.max(a, mx) + w, b - h + w, argb);
            g.fill(mx - h, Math.min(b, d), mx - h + w, Math.max(b, d) + w, argb);
            g.fill(Math.min(mx, c), d - h, Math.max(mx, c) + w, d - h + w, argb);
        } else {
            int my = (b + d) / 2;
            g.fill(a - h, Math.min(b, my), a - h + w, Math.max(b, my) + w, argb);
            g.fill(Math.min(a, c), my - h, Math.max(a, c) + w, my - h + w, argb);
            g.fill(c - h, Math.min(my, d), c - h + w, Math.max(my, d) + w, argb);
        }
    }

    private static void plates(GuiGraphics g, Font font, SkillMapScreen s, MapTransform tf) {
        var built = s.built();
        Map<Region, double[]> box = new EnumMap<>(Region.class);
        for (MapNode n : built.graph().nodes()) {
            Point p = built.graph().position(n.id());
            double[] b = box.computeIfAbsent(n.region(), r -> new double[] {p.x(), p.y(), p.x(), p.y()});
            b[0] = Math.min(b[0], p.x());
            b[1] = Math.min(b[1], p.y());
            b[2] = Math.max(b[2], p.x());
            b[3] = Math.max(b[3], p.y());
        }
        for (Map.Entry<Region, double[]> e : box.entrySet()) {
            double[] b = e.getValue();
            double x1 = tf.toScreenX(b[0] - 1.4), y1 = tf.toScreenY(b[1] - 1.4), x2 = tf.toScreenX(b[2] + 1.4), y2 = tf.toScreenY(b[3] + 1.4);
            boolean preview = built.access().get(e.getKey()) == RegionAccess.Access.PREVIEW;
            color(g, preview ? 0x707078 : tint(e.getKey()), preview ? 0.10f : 0.16f);
            g.blit(PLATE, (int) x1, (int) y1, (int) (x2 - x1), (int) (y2 - y1), 0, 0, 64, 64, 64, 64);
            g.setColor(1f, 1f, 1f, 1f);
            if (tf.zoom() >= 0.3) {
                Component title = Component.translatable(SkillMapScreen.KEY + "region." + e.getKey().name().toLowerCase(java.util.Locale.ROOT));
                g.drawString(font, preview ? Component.translatable(SkillMapScreen.KEY + "preview_title", title) : title, (int) x1 + 6, (int) y1 + 5,
                        0xFF000000 | (preview ? 0x909098 : tint(e.getKey())), false);
            }
        }
    }
}
