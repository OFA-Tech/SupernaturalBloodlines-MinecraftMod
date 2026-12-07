package net.ofatech.supernaturalbloodlines.parts.supernatural.client.skillmap;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.ofatech.supernaturalbloodlines.core.skillmap.Connector;
import net.ofatech.supernaturalbloodlines.core.skillmap.CreditsLayout;
import net.ofatech.supernaturalbloodlines.core.skillmap.PointKind;
import net.ofatech.supernaturalbloodlines.core.skillmap.RegionTabs;
import net.ofatech.supernaturalbloodlines.core.skillmap.Forks;
import net.ofatech.supernaturalbloodlines.core.skillmap.LockReason;
import net.ofatech.supernaturalbloodlines.core.skillmap.MapBuilder;
import net.ofatech.supernaturalbloodlines.core.skillmap.MapEdge;
import net.ofatech.supernaturalbloodlines.core.skillmap.MapNode;
import net.ofatech.supernaturalbloodlines.core.skillmap.MapTransform;
import net.ofatech.supernaturalbloodlines.core.skillmap.NodeLook;
import net.ofatech.supernaturalbloodlines.core.skillmap.NodeState;
import net.ofatech.supernaturalbloodlines.core.skillmap.NodeStatus;
import net.ofatech.supernaturalbloodlines.core.skillmap.OursLayout;
import net.ofatech.supernaturalbloodlines.core.skillmap.Point;
import net.ofatech.supernaturalbloodlines.core.skillmap.Region;
import net.ofatech.supernaturalbloodlines.core.skillmap.RegionAccess;
import net.ofatech.supernaturalbloodlines.core.skillmap.ViewPort;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.ReduceMotion;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.client.UiKit;
import org.jetbrains.annotations.Nullable;

/**
 * The one renderer of the skill map (R532), used by the full screen and by the hub's Skills page (the Grimoire's right page, the Blood Moon's and Tensura's content
 * area): a view rectangle to clip to, a palette from the current theme, the shared {@link MapModel}. Drawn like the Infinity Stones tree: a dark starry backdrop with a
 * faint grid and soft tinted glows where the regions are, round discs holding each skill's real picture, straight links, a small framed portrait of the player at the
 * middle of our ring. Drag to move, wheel to zoom (eased), click to choose. Adapted from Infinity Stones (StoneTreeScreen), used with the co-founder's permission.
 */
final class MapView {
    private static final double NODE_R = 17;
    private static final double FIT_MARGIN = 22;
    private static final int TAB_GAP = 4;
    private static final double[][] STARS = stars();

    private final MapModel model;
    private Palette pal;
    private ViewPort vp = new ViewPort(0, 0, 100, 100);
    @Nullable
    private MapTransform tf;
    private boolean needFit = true;
    @Nullable
    private Region focus;
    private boolean dragging;
    private double dragged;
    private double wheel;
    private double wheelX;
    private double wheelY;
    @Nullable
    private MapNode hovered;
    /** Whether the player's own face and the tooltip are drawn: off for the quiet development screenshots. */
    boolean tooltips = true;

    MapView(MapModel model, Palette pal) {
        this.model = model;
        this.pal = pal;
    }

    Palette palette() {
        return pal;
    }

    void palette(Palette p) {
        pal = p;
    }

    private static double[][] stars() {
        RandomSource r = RandomSource.create(7);
        double[][] s = new double[140][4];
        for (double[] v : s) {
            v[0] = r.nextFloat();
            v[1] = r.nextFloat();
            v[2] = 0.4 + r.nextFloat() * 1.1;
            v[3] = r.nextFloat() * 6.28;
        }
        return s;
    }

    ViewPort viewPort() {
        return vp;
    }

    MapTransform transform() {
        return tf;
    }

    @Nullable
    MapNode hovered() {
        return hovered;
    }

    // ------------------------------------------------------------------ layout and camera

    /** Gives the view its rectangle; the camera is fitted on the first call and kept (centred) when the size changes. */
    void layout(ViewPort next, @Nullable Region focusRegion) {
        boolean sizeChanged = tf == null || next.w() != vp.w() || next.h() != vp.h();
        vp = next;
        if (tf == null) {
            tf = new MapTransform(vp.w(), vp.h());
            focus = focusRegion;
            needFit = true;
        } else if (sizeChanged) {
            tf.resize(vp.w(), vp.h());
        }
        if (needFit && model.built() != null) {
            fitHome();
            needFit = false;
        }
    }

    /** The whole of the player's own region in the view, or Supernatural when they have none (R and the "My region" button). */
    void fitHome() {
        fitRegion(model.homeRegion(focus));
    }

    /** Frames one region: its nodes, and for Supernatural our ring round the portrait. */
    void fitRegion(Region r) {
        if (tf == null || model.built() == null) {
            return;
        }
        double[] box = model.built().graph().bounds(n -> n.region() == r);
        if (box == null) {
            box = new double[] {-OursLayout.FIRST_RING, -OursLayout.FIRST_RING, OursLayout.FIRST_RING, OursLayout.FIRST_RING};
        }
        if (r != Region.SUPERNATURAL) {
            // an arm and the ring it grows from, so the player sees where it starts
            double[] ring = model.built().graph().bounds(n -> n.region() == Region.SUPERNATURAL);
            if (ring != null) {
                box = new double[] {Math.min(box[0], ring[0]), Math.min(box[1], ring[1]), Math.max(box[2], ring[2]), Math.max(box[3], ring[3])};
            }
        }
        tf.fit(box, FIT_MARGIN, 1.1);
        wheel = 0;
    }

    // ------------------------------------------------------------------ input (screen coordinates)

    boolean mouseClicked(double mx, double my, int button) {
        if (button != 0 || !vp.contains(mx, my)) {
            return false;
        }
        dragging = true;
        dragged = 0;
        return true;
    }

    boolean mouseDragged(double mx, double my, double dx, double dy, int button) {
        if (!dragging || button != 0 || tf == null) {
            return false;
        }
        tf.panBy(dx, dy);
        dragged += Math.abs(dx) + Math.abs(dy);
        return true;
    }

    boolean mouseReleased(double mx, double my, int button) {
        if (!dragging || button != 0) {
            return false;
        }
        dragging = false;
        if (dragged < 4 && vp.contains(mx, my) && tf != null && model.built() != null) {
            var hit = model.built().graph().at(tf.toWorldX(vp.localX(mx)), tf.toWorldY(vp.localY(my)), 0.55);
            model.select(hit.map(MapNode::id).orElse(null));
        }
        return true;
    }

    boolean mouseScrolled(double mx, double my, double dy) {
        if (!vp.contains(mx, my) || tf == null) {
            return false;
        }
        if (ReduceMotion.on()) {
            tf.zoomAt(vp.localX(mx), vp.localY(my), dy);
        } else {
            wheel += dy;
            wheelX = vp.localX(mx);
            wheelY = vp.localY(my);
        }
        return true;
    }

    /** R and Home recentre; + and - zoom. True when the key was the map's. */
    boolean keyPressed(int key) {
        if (tf == null) {
            return false;
        }
        switch (key) {
            case 82, 268 -> fitHome();                                  // R, Home
            case 61, 334 -> tf.zoomAt(vp.w() / 2.0, vp.h() / 2.0, 1);   // =, keypad +
            case 45, 333 -> tf.zoomAt(vp.w() / 2.0, vp.h() / 2.0, -1);  // -, keypad -
            default -> {
                return false;
            }
        }
        return true;
    }

    private void easeWheel() {
        if (Math.abs(wheel) < 0.01 || tf == null) {
            wheel = 0;
            return;
        }
        double step = wheel * 0.3;
        wheel -= step;
        tf.zoomAt(wheelX, wheelY, step);
    }

    // ------------------------------------------------------------------ drawing

    /** A disc is 17 px across a 56 px slot at full zoom; zoomed out it keeps a floor (never more than 45% of a slot, so neighbours do not touch) so the pictures stay readable. */
    static float nodeRadius(float zoom) {
        return Math.max(Math.min(5.5f, (float) (MapTransform.SLOT * zoom * 0.45)), (float) NODE_R * zoom);
    }

    private float sx(double wx) {
        return (float) (vp.x() + tf.toScreenX(wx));
    }

    private float sy(double wy) {
        return (float) (vp.y() + tf.toScreenY(wy));
    }

    void draw(GuiGraphics g, Font font, int mouseX, int mouseY) {
        if (tf == null || model.built() == null) {
            return;
        }
        easeWheel();
        var built = model.built();
        long time = System.currentTimeMillis();
        boolean still = ReduceMotion.on();
        float zoom = (float) tf.zoom();
        g.enableScissor(vp.x(), vp.y(), vp.right(), vp.bottom());
        backdrop(g, built, time, still);
        regionGlows(g, built, zoom);
        orbit(g, zoom);
        links(g, built, zoom, time, still);
        forks(g, font, built, zoom);
        hovered = null;
        float nodeR = nodeRadius(zoom);
        for (MapNode n : built.graph().nodes()) {
            Point p = built.graph().position(n.id());
            float x = sx(p.x()), y = sy(p.y());
            if (!vp.shows(x, y, nodeR * 2.2)) {
                continue;
            }
            boolean hov = vp.contains(mouseX, mouseY) && (mouseX - x) * (mouseX - x) + (mouseY - y) * (mouseY - y) <= nodeR * nodeR * 1.4;
            if (hov) {
                hovered = n;
            }
            node(g, font, n, x, y, nodeR, zoom, hov, time, still);
        }
        portrait(g, zoom, time, still);
        labels(g, font, built, zoom);
        g.disableScissor();
        if (tooltips && hovered != null && vp.contains(mouseX, mouseY)) {
            NodeStatus st = model.statusOf(hovered);
            List<Component> tip = new ArrayList<>();
            tip.add(Component.literal(hovered.title()));
            tip.add(NodeInfo.of(model, hovered).state().copy().withStyle(st.state() == NodeState.OWNED ? ChatFormatting.GREEN : st.state() == NodeState.AVAILABLE ? ChatFormatting.YELLOW : ChatFormatting.GRAY));
            if (st.reason() == LockReason.SHOW_LOCKED) {
                tip.add(Component.translatable(SkillMapScreen.KEY + "lock.show_locked").withStyle(ChatFormatting.GOLD));
            }
            if (st.reason() == LockReason.SEALED) {
                tip.add(Component.translatable("supernaturalbloodlines.restart.sealed").withStyle(ChatFormatting.GOLD));
            }
            g.renderComponentTooltip(font, tip, mouseX, mouseY);
        }
    }

    /** Deep space: the palette's colour, a soft nebula in the regions' tints, a faint grid that follows the pan, twinkling stars. */
    private void backdrop(GuiGraphics g, MapBuilder.Built built, long time, boolean still) {
        g.fill(vp.x(), vp.y(), vp.right(), vp.bottom(), pal.bg());
        double grid = 48 * tf.zoom();
        if (grid >= 10) {
            double ox = vp.x() + tf.toScreenX(0), oy = vp.y() + tf.toScreenY(0);
            for (double x = ox - Math.ceil((ox - vp.x()) / grid) * grid; x < vp.right(); x += grid) {
                g.fill((int) x, vp.y(), (int) x + 1, vp.bottom(), pal.grid());
            }
            for (double y = oy - Math.ceil((oy - vp.y()) / grid) * grid; y < vp.bottom(); y += grid) {
                g.fill(vp.x(), (int) y, vp.right(), (int) y + 1, pal.grid());
            }
        }
        for (double[] s : STARS) {
            float tw = still ? 0.8f : 0.55f + 0.45f * Mth.sin(time / 600f + (float) s[3]);
            int a = Mth.clamp((int) (170 * tw), 0, 255);
            int px = vp.x() + (int) (s[0] * vp.w()), py = vp.y() + (int) (s[1] * vp.h());
            int size = s[2] > 1.2 ? 2 : 1;
            g.fill(px, py, px + size, py + size, (a << 24) | (pal.star() & 0xFFFFFF));
        }
    }

    /** No plates: each region is a soft tinted glow behind its nodes (grey when it is only a preview). */
    private void regionGlows(GuiGraphics g, MapBuilder.Built built, float zoom) {
        Map<Region, double[]> box = new EnumMap<>(Region.class);
        for (MapNode n : built.graph().nodes()) {
            Point p = built.graph().position(n.id());
            double[] b = box.computeIfAbsent(n.region(), r -> new double[] {0, 0, 0});
            b[0] += p.x();
            b[1] += p.y();
            b[2]++;
        }
        Gfx.additive(true);
        for (Map.Entry<Region, double[]> e : box.entrySet()) {
            double[] b = e.getValue();
            double cx = b[0] / b[2], cy = b[1] / b[2];
            double spread = 0;
            for (MapNode n : built.graph().nodes()) {
                if (n.region() == e.getKey()) {
                    Point p = built.graph().position(n.id());
                    spread = Math.max(spread, Math.hypot(p.x() - cx, p.y() - cy));
                }
            }
            boolean preview = built.access().get(e.getKey()) == RegionAccess.Access.PREVIEW;
            int rgb = preview ? 0x707890 : Palette.tint(e.getKey());
            float radius = (float) ((spread + 2.2) * MapTransform.SLOT * zoom);
            for (int k = 8; k >= 1; k--) {
                Gfx.disc(g, sx(cx), sy(cy), radius * k / 8f, Gfx.argb(preview ? 0x03 : 0x05, rgb, 1f));
            }
        }
        Gfx.additive(false);
    }

    /** A faint circle where our ring sits, so the skills round the portrait read as an orbit. */
    private void orbit(GuiGraphics g, float zoom) {
        float r = (float) (OursLayout.FIRST_RING * MapTransform.SLOT * zoom);
        Gfx.ring(g, sx(0), sy(0), r - 0.6f, r + 0.6f, Gfx.argb(0x26, Palette.tint(Region.SUPERNATURAL), 1f));
    }

    private void links(GuiGraphics g, MapBuilder.Built built, float zoom, long time, boolean still) {
        Map<String, MapNode> byId = new java.util.HashMap<>();
        built.graph().nodes().forEach(n -> byId.put(n.id(), n));
        float nodeR = nodeRadius(zoom);
        for (MapEdge e : built.graph().edges()) {
            Point a = built.graph().position(e.from()), b = built.graph().position(e.to());
            float x0 = sx(a.x()), y0 = sy(a.y()), x1 = sx(b.x()), y1 = sy(b.y());
            if (!vp.shows(x0, y0, 6) && !vp.shows(x1, y1, 6) && !crosses(x0, y0, x1, y1)) {
                continue;
            }
            NodeStatus from = built.status().get(e.from());
            NodeStatus to = built.status().get(e.to());
            MapNode child = byId.get(e.to());
            int rgb = Palette.tint(child == null ? Region.SUPERNATURAL : child.region());
            double[] s = Connector.between(x0, y0, x1, y1, nodeR * 0.95, nodeR * 0.95);
            float w = Math.max(1f, 1.4f * zoom);
            switch (Connector.look(from == null ? NodeState.LOCKED : from.state(), to == null ? NodeState.LOCKED : to.state())) {
                case LIT -> {
                    Gfx.additive(true);
                    Gfx.line(g, (float) s[0], (float) s[1], (float) s[2], (float) s[3], w * 4f, Gfx.argb(0x30, rgb, 1f));
                    Gfx.additive(false);
                    Gfx.line(g, (float) s[0], (float) s[1], (float) s[2], (float) s[3], Math.max(1.5f, 2.2f * zoom), Gfx.argb(0xF0, pal.accent(), 1f));
                }
                case NEXT -> {
                    float pulse = still ? 0.8f : 0.5f + 0.5f * Mth.sin(time / 300f);
                    Gfx.dashed(g, (float) s[0], (float) s[1], (float) s[2], (float) s[3], Math.max(1.2f, 1.6f * zoom), Gfx.argb((int) (0x70 + 0x50 * pulse), pal.accent(), 1f), still ? 0 : time);
                }
                case GHOST -> Gfx.line(g, (float) s[0], (float) s[1], (float) s[2], (float) s[3], w, Gfx.argb(0x22, pal.lineIdle(), 1f));
                default -> Gfx.line(g, (float) s[0], (float) s[1], (float) s[2], (float) s[3], w, Gfx.argb(0x90, pal.lineIdle(), 1f));
            }
        }
    }

    /** Whether the segment may cross the view though neither end is in it (a long link over a zoomed-in view). */
    private boolean crosses(float x0, float y0, float x1, float y1) {
        return Math.max(x0, x1) >= vp.x() && Math.min(x0, x1) <= vp.right() && Math.max(y0, y1) >= vp.y() && Math.min(y0, y1) <= vp.bottom();
    }

    /** Two discs of an either-or pair: a small "or" mark between them, in place of a diamond. */
    private void forks(GuiGraphics g, Font font, MapBuilder.Built built, float zoom) {
        for (Forks.Fork f : Forks.of(built.graph().nodes(), built.graph())) {
            float x = sx(f.x()), y = sy(f.y());
            if (!vp.shows(x, y, 14)) {
                continue;
            }
            float r = Math.max(3f, 6f * zoom + 2);
            Gfx.disc(g, x, y, r + 1, Gfx.argb(0xFF, pal.bg(), 1f));
            Gfx.ring(g, x, y, r - 0.8f, r, Gfx.argb(0xE0, pal.accent(), 1f));
            if (zoom >= 0.5f) {
                String or = Component.translatable(SkillMapScreen.KEY + "or").getString();
                g.drawString(font, or, Math.round(x - font.width(or) / 2f), Math.round(y - 4), 0xFF000000 | (pal.accent() & 0xFFFFFF), false);
            }
        }
    }

    private void node(GuiGraphics g, Font font, MapNode n, float x, float y, float r, float zoom, boolean hov, long time, boolean still) {
        NodeStatus st = model.statusOf(n);
        boolean sel = n.id().equals(model.selected());
        boolean dim = !model.matches(n);
        NodeLook look = NodeLook.of(st.state(), dim);
        if (st.reason() == LockReason.SHOW_LOCKED || st.reason() == LockReason.SEALED) {
            look = look.withLock();
        }
        int rgb = Palette.tint(n.region());
        float grow = (hov ? 1.1f : 1f) * (sel ? 1.06f : 1f);
        float rr = r * grow;
        float pulse = still ? 0.8f : 0.5f + 0.5f * Mth.sin(time / 260f);
        if (hov) {
            Gfx.additive(true);
            Gfx.disc(g, x, y, rr * 2.0f, Gfx.argb(0x16, rgb, 1f));
            Gfx.additive(false);
        }
        if (look.glow()) {
            Gfx.additive(true);
            Gfx.disc(g, x, y, rr * 1.7f, Gfx.argb(0x22, rgb, 1f));
            Gfx.additive(false);
        }
        switch (st.state()) {
            case OWNED -> {
                Gfx.disc(g, x, y, rr, Gfx.argb(0xFF, Gfx.darken(rgb, 0.4f), dim ? 0.5f : 1f));
                Gfx.ring(g, x, y, rr - 2 * zoom - 0.5f, rr + 0.5f, Gfx.argb(0xFF, Gfx.lighten(rgb, 0.3f), dim ? 0.5f : 1f));
            }
            case AVAILABLE -> {
                Gfx.disc(g, x, y, rr, Gfx.argb(0xF0, 0x0C0E16, 1f));
                Gfx.ring(g, x, y, rr - 1.6f * zoom - 0.4f, rr + 0.5f, Gfx.argb((int) (0x90 + 0x60 * pulse), pal.accent(), dim ? 0.4f : 1f));
                if (look.halo()) {
                    float spin = still ? 0 : (time % 6000) / 6000f * Mth.TWO_PI;
                    for (int d = 0; d < 8; d++) {
                        Gfx.arc(g, x, y, rr + 3 * zoom + 1, rr + 4.5f * zoom + 1.6f, spin + d * Mth.TWO_PI / 8, spin + d * Mth.TWO_PI / 8 + 0.35f, Gfx.argb((int) (0x60 + 0x60 * pulse), pal.accent(), 1f));
                    }
                }
            }
            case PREVIEW -> {
                Gfx.disc(g, x, y, rr, Gfx.argb(0xE0, 0x2A3040, 1f));
                Gfx.ring(g, x, y, rr - 1f, rr, Gfx.argb(0x70, pal.ringIdle(), 1f));
            }
            default -> {
                Gfx.disc(g, x, y, rr, Gfx.argb(0xE8, 0x0A0A10, dim ? 0.5f : 1f));
                Gfx.ring(g, x, y, rr - 1.2f * zoom - 0.3f, rr, Gfx.argb(0xA0, pal.ringIdle(), 1f));
            }
        }
        if (sel) {
            Gfx.ring(g, x, y, rr + 4 * zoom + 1, rr + 5.2f * zoom + 1.5f, Gfx.argb(0xFF, 0xFFFFFF, 1f));
        }
        int icon = Math.max(8, Math.round(rr * 1.3f));
        NodeIcons.draw(g, n, x, y, icon, look.iconAlpha());
        if (look.plus()) {
            Gfx.disc(g, x + rr * 0.72f, y - rr * 0.72f, Math.max(3f, 4.2f * zoom), Gfx.argb(0xFF, Gfx.lighten(pal.accent(), 0.1f), 1f));
            if (zoom >= 0.45f) {
                g.drawCenteredString(font, "+", Math.round(x + rr * 0.72f), Math.round(y - rr * 0.72f - 4), 0xFF1A1208);
            }
        }
        if (look.lock()) {
            Gfx.disc(g, x + rr * 0.78f, y + rr * 0.78f, Math.max(3f, 4f * zoom), Gfx.argb(0xF0, 0x101018, 1f));
            int ls = Math.max(6, Math.round(Math.max(3f, 4f * zoom) * 1.7f));
            UiKit.icon(g, "lock", Math.round(x + rr * 0.78f - ls / 2f), Math.round(y + rr * 0.78f - ls / 2f), ls, 0xB0FFFFFF);
        }
        if (zoom >= 0.9f) {
            String label = trim(font, n.title(), (int) (58 * zoom));
            int c = st.state() == NodeState.PREVIEW ? pal.muted() & 0x80FFFFFF | 0x80000000 : dim ? 0x60000000 | (pal.muted() & 0xFFFFFF) : 0xFF000000 | (pal.ink() & 0xFFFFFF);
            g.drawString(font, label, Math.round(x - font.width(label) / 2f), Math.round(y + rr + 3), c, false);
        }
    }

    /** The player's face in a small frame at the middle of our ring: never more than a coin, never a white blob. */
    private void portrait(GuiGraphics g, float zoom, long time, boolean still) {
        var mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        float x = sx(0), y = sy(0);
        float r = Math.max(6f, (float) (OursLayout.PORTRAIT_R * MapTransform.SLOT * zoom));
        int rgb = Palette.tint(Region.SUPERNATURAL);
        Gfx.additive(true);
        Gfx.disc(g, x, y, r * 2.1f, Gfx.argb(0x1C, rgb, 1f));
        Gfx.additive(false);
        Gfx.disc(g, x, y, r, Gfx.argb(0xFF, 0x0C0E16, 1f));
        Gfx.ring(g, x, y, r - 1.6f, r, Gfx.argb(0xFF, Gfx.lighten(rgb, 0.3f), 1f));
        int face = Math.max(6, Math.round(r * 1.25f));
        PlayerFaceRenderer.draw(g, mc.player.getSkin(), Math.round(x - face / 2f), Math.round(y - face / 2f), face);
    }

    /** The region names, past the outer end of each arm (never on a disc), in the region's tint (dimmer, marked as a preview, when it is only one). */
    private void labels(GuiGraphics g, Font font, MapBuilder.Built built, float zoom) {
        for (Region r : new Region[] {Region.VAMPIRE, Region.WEREWOLF, Region.HUNTER}) {
            Point at = built.graph().labelPoint(r, 1.3);
            if (at == null) {
                continue;
            }
            float x = sx(at.x()), y = sy(at.y());
            boolean preview = built.access().get(r) == RegionAccess.Access.PREVIEW;
            Component name = Component.translatable(SkillMapScreen.KEY + "region." + r.name().toLowerCase(Locale.ROOT)).withStyle(ChatFormatting.BOLD);
            Component text = preview ? Component.translatable(SkillMapScreen.KEY + "preview_title", name) : name;
            float scale = Math.max(1f, Math.min(1.5f, zoom * 2f));
            int w = Math.round(font.width(text) * scale);
            if (!vp.shows(x, y, w)) {
                continue;
            }
            int c = Gfx.argb(preview ? 0x90 : 0xE0, preview ? 0xA0A8B8 : Palette.tint(r), 1f);
            g.pose().pushPose();
            g.pose().translate(x - w / 2f, y - 4 * scale, 0);
            g.pose().scale(scale, scale, 1f);
            g.drawString(font, text, 0, 0, c, false);
            g.pose().popPose();
        }
    }
    /** A drawn region tab: where it is on the screen and where a click on it goes. */
    record TabHit(int x, int y, int w, int h, Region region) {
        boolean contains(double mx, double my) {
            return mx >= x && my >= y && mx < x + w && my < y + h;
        }
    }

    /**
     * The header's region tabs from ({@code x}, {@code y}), {@code h} high: each region's icon, its name when the whole row fits {@code maxW} (otherwise icon and number
     * only), and the player's credits of that region's kind of point, so the credits are the buttons. A region the player has no points of draws greyed with no number.
     * Underlined in the region's colour; hovering shows "Vampire points: 0 · click to go to the Vampire tree". Returns where each tab is, for the click.
     */
    static java.util.List<TabHit> tabs(GuiGraphics g, Font font, MapModel model, Palette pal, int x, int y, int h, int maxW, int mouseX, int mouseY) {
        java.util.List<TabHit> hits = new java.util.ArrayList<>();
        if (model.built() == null) {
            return hits;
        }
        var tabs = RegionTabs.build(model.built().credits(), model.built().access(), MapView::regionName);
        int icon = h >= 18 ? 12 : 9;
        var layout = RegionTabs.layout(tabs, maxW, TAB_GAP, icon + 8, font::width);
        boolean withNames = layout.mode() == CreditsLayout.Mode.NAMES;
        Component tip = null;
        for (int i = 0; i < tabs.size(); i++) {
            RegionTabs.Tab t = tabs.get(i);
            int w = layout.widths().get(i);
            boolean hot = mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
            int tint = t.preview() ? 0x8A90A0 : Palette.tint(t.region());
            if (hot) {
                g.fill(x, y, x + w, y + h, Gfx.argb(0x30, tint, 1f));
            }
            g.fill(x, y + h - 1, x + w, y + h, Gfx.argb(t.preview() ? 0x60 : 0xE0, tint, 1f));
            UiKit.icon(g, creditIcon(PointKind.valueOf(t.region().name())), x + 3, y + (h - icon) / 2 - 1, icon, t.preview() ? 0x70FFFFFF : 0xFFFFFFFF);
            g.drawString(font, withNames ? t.named() : t.compact(), x + icon + 6, y + (h - 9) / 2, t.preview() ? 0xFF8A90A0 : 0xFF000000 | (pal.ink() & 0xFFFFFF), false);
            hits.add(new TabHit(x, y, w, h, t.region()));
            if (hot) {
                String name = regionName(t.region());
                tip = t.credit() == null ? Component.translatable(SkillMapScreen.KEY + "tab_tip_preview", name)
                        : Component.translatable(SkillMapScreen.KEY + "credit_tip", name, String.valueOf(t.credit()));
            }
            x += w + TAB_GAP;
        }
        if (tip != null) {
            g.renderTooltip(font, tip, mouseX, mouseY);
        }
        return hits;
    }

    private static String regionName(Region r) {
        return Component.translatable(SkillMapScreen.KEY + "region." + r.name().toLowerCase(Locale.ROOT)).getString();
    }
    static String creditIcon(net.ofatech.supernaturalbloodlines.core.skillmap.PointKind k) {
        return switch (k) {
            case VAMPIRE -> "species_vampire";
            case HUNTER -> "species_hunter";
            case WEREWOLF -> "species_werewolf";
            case SUPERNATURAL -> "spark";
        };
    }

    static String trim(Font font, String text, int max) {
        if (font.width(text) <= max) {
            return text;
        }
        String t = text;
        while (t.length() > 1 && font.width(t + "..") > max) {
            t = t.substring(0, t.length() - 1);
        }
        return t + "..";
    }
}
