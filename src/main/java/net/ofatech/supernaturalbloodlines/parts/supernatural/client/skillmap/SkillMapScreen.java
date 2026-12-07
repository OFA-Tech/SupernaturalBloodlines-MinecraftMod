package net.ofatech.supernaturalbloodlines.parts.supernatural.client.skillmap;

import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.ofatech.supernaturalbloodlines.core.skillmap.MapNode;
import net.ofatech.supernaturalbloodlines.core.skillmap.MapTransform;
import net.ofatech.supernaturalbloodlines.core.skillmap.NodeState;
import net.ofatech.supernaturalbloodlines.core.skillmap.PointKind;
import net.ofatech.supernaturalbloodlines.core.skillmap.Point;
import net.ofatech.supernaturalbloodlines.core.skillmap.Region;
import net.ofatech.supernaturalbloodlines.core.skillmap.RegionAccess;
import net.ofatech.supernaturalbloodlines.core.skillmap.ViewPort;
import net.ofatech.supernaturalbloodlines.shared.hub.HubHooks;
import net.ofatech.supernaturalbloodlines.shared.hub.HubTheme;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.ReduceMotion;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.client.UiKit;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/**
 * The skill map as a full screen (R532), reached from the hub's Skills page ("Full screen") and from Vampirism's own key and badge when the hub cannot be used. It is the
 * hub's embedded map ({@link MapView}, one renderer for both) with room around it: a header with the credits of each kind of point (with their icons), a tab per region
 * that jumps to it, and a search box; a footer with the keys; and a side panel like the Infinity Stones tree's (big icon in a ring, name, state, kind, source mod,
 * description, "Costs N points · You have M", what it needs, and a big Unlock button). Esc or Back returns to the screen it came from. Adapted from Infinity Stones
 * (StoneTreeScreen), used with the co-founder's permission.
 */
public final class SkillMapScreen extends Screen {
    private static final Logger LOG = LogUtils.getLogger();
    static final String KEY = "supernaturalbloodlines.skillmap.";
    static final int PANEL_W = 176;
    static final int HEADER_H = 34;
    static final int FOOTER_H = 20;
    private static final int PAN_STEP = 40;

    private record Hit(int x, int y, int w, int h, Runnable run, boolean enabled) {
        boolean contains(double mx, double my) {
            return mx >= x && my >= y && mx < x + w && my < y + h;
        }
    }

    private final Screen parent;
    @Nullable
    private final Region focus;
    private final MapModel model = MapModel.shared();
    private MapView view;
    private EditBox search;
    private final List<Hit> hits = new ArrayList<>();
    private int lastMx;
    private int lastMy;

    public SkillMapScreen(@Nullable Screen parent, @Nullable Region focus) {
        super(Component.translatable(KEY + "title"));
        this.parent = parent;
        this.focus = focus;
    }

    /** The map exists for every player: with neither mod it is the Supernatural region alone. */
    public static boolean available() {
        return true;
    }

    /** Whether the map can be built for this player now (the redirect asks before it takes a screen over). */
    boolean works() {
        try {
            return model.refresh(true);
        } catch (RuntimeException | LinkageError ex) {
            LOG.warn("Skill map: could not read the player's skills", ex);
            return false;
        }
    }

    private Palette palette() {
        HubTheme t = HubHooks.currentTheme(null).orElse(null);
        return t == null ? Palette.SPACE : Palette.forKit(t.kit());
    }

    private ViewPort canvas() {
        return new ViewPort(0, HEADER_H, width - PANEL_W, height - HEADER_H - FOOTER_H);
    }

    @Override
    protected void init() {
        model.refresh(true);
        view = new MapView(model, palette());
        view.layout(canvas(), focus);
        search = new EditBox(font, width - PANEL_W - 128, 11, 120, 14, Component.translatable(KEY + "search"));
        search.setBordered(false);
        search.setHint(Component.translatable(KEY + "search"));
        search.setValue(model.query());
        search.setResponder(model::query);
        addRenderableWidget(search);
    }

    @Override
    public void resize(Minecraft mc, int w, int h) {
        super.resize(mc, w, h);
    }

    @Override
    public void tick() {
        super.tick();
        model.refresh(false);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    // ------------------------------------------------------------------ drawing

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // the map is the background: the widgets (the search box) are drawn over it by Screen.render
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        hits.clear();
        lastMx = mouseX;
        lastMy = mouseY;
        Palette pal = view.palette();
        g.fill(0, 0, width, height, pal.bg());
        if (model.built() == null) {
            g.drawCenteredString(font, Component.translatable(KEY + "unavailable"), width / 2, height / 2, pal.muted());
            return;
        }
        model.refresh(false);
        view.layout(canvas(), focus);
        view.draw(g, font, mouseX, mouseY);
        header(g, pal, mouseX, mouseY);
        footer(g, pal);
        panel(g, pal, mouseX, mouseY);
        super.render(g, mouseX, mouseY, partialTick);
    }

    private void header(GuiGraphics g, Palette pal, int mx, int my) {
        g.fill(0, 0, width - PANEL_W, HEADER_H, Gfx.argb(0xE8, 0x07080E, 1f));
        g.fill(0, HEADER_H - 1, width - PANEL_W, HEADER_H, 0xFF000000 | pal.panelEdge());
        g.drawString(font, title.copy().withStyle(net.minecraft.ChatFormatting.BOLD), 8, 5, 0xFF000000 | pal.ink(), true);
        // the credits: an icon and a count for each kind of point the player has
        int x = MapView.credits(g, font, model, pal, 8, 19, width - PANEL_W - 16, mx, my);
        // a tab per region: jumps to it
        int tx = Math.max(x + 8, 200);
        tx = Math.min(tx, Math.max(8, width - PANEL_W - 128 - 8 - 4 * 70));
        for (Region r : Region.values()) {
            RegionAccess.Access a = model.accessOf(r);
            if (a == RegionAccess.Access.ABSENT) {
                continue;
            }
            String name = Component.translatable(KEY + "region." + r.name().toLowerCase(Locale.ROOT)).getString();
            int w = font.width(name) + 22;
            boolean hot = mx >= tx && mx < tx + w && my >= 4 && my < 24;
            int tint = a == RegionAccess.Access.PREVIEW ? 0x8A90A0 : Palette.tint(r);
            if (hot) {
                g.fill(tx, 4, tx + w, 24, Gfx.argb(0x30, tint, 1f));
            }
            g.fill(tx, 23, tx + w, 24, Gfx.argb(a == RegionAccess.Access.PREVIEW ? 0x60 : 0xE0, tint, 1f));
            UiKit.icon(g, MapView.creditIcon(PointKind.valueOf(r.name())), tx + 3, 7, 12, a == RegionAccess.Access.PREVIEW ? 0x70FFFFFF : 0xFFFFFFFF);
            g.drawString(font, name, tx + 18, 10, a == RegionAccess.Access.PREVIEW ? 0xFF8A90A0 : 0xFF000000 | pal.ink(), false);
            Region target = r;
            hits.add(new Hit(tx, 4, w, 20, () -> view.fitRegion(target), true));
            tx += w + 4;
        }
        // the search box, drawn as a recessed field under the widget
        g.fill(search.getX() - 3, 6, search.getX() + search.getWidth() + 3, 26, Gfx.argb(0xFF, 0x000000, 1f));
        g.renderOutline(search.getX() - 3, 6, search.getWidth() + 6, 20, 0xFF000000 | pal.panelEdge());
    }

    private void footer(GuiGraphics g, Palette pal) {
        int y = height - FOOTER_H;
        g.fill(0, y, width - PANEL_W, height, Gfx.argb(0xD0, 0x07080E, 1f));
        Component hint = Component.translatable(KEY + "hint");
        g.drawString(font, hint, 8, y + 6, 0xFF000000 | pal.muted(), false);
        String back = Component.translatable(KEY + "back").getString();
        int bw = font.width(back) + 16;
        int bx = width - PANEL_W - bw - 6;
        button(g, pal, bx, y + 2, bw, 16, back, true, false, 0);
        hits.add(new Hit(bx, y + 2, bw, 16, this::onClose, true));
        String home = Component.translatable(KEY + "my_region").getString();
        int hw = font.width(home) + 16;
        button(g, pal, bx - hw - 4, y + 2, hw, 16, home, true, false, 0);
        hits.add(new Hit(bx - hw - 4, y + 2, hw, 16, () -> view.fitHome(), true));
    }

    private void button(GuiGraphics g, Palette pal, int x, int y, int w, int h, String label, boolean enabled, boolean big, int pulse) {
        int mx = lastMx, my = lastMy;
        boolean hot = enabled && mx >= x && mx < x + w && my >= y && my < y + h;
        int face = enabled ? (big ? (hot ? Gfx.lighten(pal.accent(), 0.15f) : Gfx.darken(pal.accent(), 0.7f)) : (hot ? 0x2A3040 : 0x161A24)) : 0x22232C;
        if (big && enabled) {
            Gfx.additive(true);
            g.fill(x - 2, y - 2, x + w + 2, y + h + 2, Gfx.argb(0x30 + pulse, pal.accent(), 1f));
            Gfx.additive(false);
        }
        g.fill(x, y, x + w, y + h, 0xFF000000 | face);
        g.renderOutline(x, y, w, h, 0xFF000000 | (enabled ? (big ? pal.accent() : pal.panelEdge()) : 0x3A3E4C));
        int color = enabled ? (big ? 0xFFFFFFFF : 0xFF000000 | pal.ink()) : 0xFF7A7E8C;
        g.drawString(font, label, x + (w - font.width(label)) / 2, y + (h - 8) / 2 + (big ? 0 : 0), color, false);
    }

    private void panel(GuiGraphics g, Palette pal, int mx, int my) {
        int x0 = width - PANEL_W;
        g.fill(x0, 0, width, height, pal.panel());
        g.fill(x0, 0, x0 + 1, height, 0xFF000000 | pal.panelEdge());
        MapNode n = model.selectedNode();
        int tx = x0 + 10, tw = PANEL_W - 20;
        if (n == null) {
            int y = 14;
            for (FormattedCharSequence l : font.split(Component.translatable(KEY + "panel.hint"), tw)) {
                g.drawString(font, l, tx, y, 0xFF000000 | pal.muted(), false);
                y += 10;
            }
            return;
        }
        NodeInfo info = NodeInfo.of(model, n);
        int rgb = Palette.tint(n.region());
        int cx = x0 + PANEL_W / 2, cy = 40;
        boolean owned = info.status().state() == NodeState.OWNED;
        if (owned) {
            Gfx.additive(true);
            Gfx.disc(g, cx, cy, 31, Gfx.argb(0x30, rgb, 1f));
            Gfx.additive(false);
        }
        Gfx.disc(g, cx, cy, 24, Gfx.argb(0xFF, owned ? Gfx.darken(rgb, 0.45f) : 0x10121A, 1f));
        Gfx.ring(g, cx, cy, 22, 24.5f, Gfx.argb(0xFF, info.status().state() == NodeState.LOCKED || info.status().state() == NodeState.PREVIEW ? pal.ringIdle() : Gfx.lighten(rgb, 0.3f), 1f));
        NodeIcons.draw(g, n, cx, cy, 32, info.status().state() == NodeState.PREVIEW ? 0.35f : info.status().state() == NodeState.LOCKED ? 0.55f : 1f);
        int y = 72;
        for (FormattedCharSequence l : font.split(Component.literal(n.title()).withStyle(net.minecraft.ChatFormatting.BOLD), tw)) {
            g.drawString(font, l, cx - font.width(l) / 2, y, 0xFFFFFFFF, true);
            y += 10;
        }
        int roleColor = switch (info.stateRole()) {
            case NodeInfo.GOOD -> pal.good();
            case NodeInfo.ACCENT -> pal.accent();
            case NodeInfo.BAD -> pal.bad();
            default -> pal.muted();
        };
        g.drawCenteredString(font, info.state(), cx, y + 1, 0xFF000000 | roleColor);
        y += 12;
        g.drawCenteredString(font, info.kind().copy().append(" \u00b7 ").append(info.source()), cx, y, 0xFF000000 | (rgb & 0xFFFFFF));
        y += 12;
        g.fill(tx, y, tx + tw, y + 1, Gfx.argb(0x60, rgb, 1f));
        y += 6;
        int bottom = height - 74;
        Component desc = info.description().isEmpty() ? Component.translatable(KEY + "panel.no_description") : Component.literal(info.description());
        for (FormattedCharSequence l : font.split(desc, tw)) {
            if (y > bottom - 40) {
                break;
            }
            g.drawString(font, l, tx, y, 0xFF000000 | pal.ink(), false);
            y += 10;
        }
        y += 4;
        List<Component> extra = new ArrayList<>(info.needs());
        extra.addAll(info.notes());
        for (Component c : extra) {
            for (FormattedCharSequence l : font.split(c, tw)) {
                if (y > bottom) {
                    break;
                }
                g.drawString(font, l, tx, y, 0xFF000000 | pal.muted(), false);
                y += 10;
            }
        }
        // the cost, the credits it is paid from, and the big button
        if (info.cost() != null && info.status().state() != NodeState.PREVIEW) {
            int cy2 = height - 62;
            for (FormattedCharSequence l : font.split(info.cost(), tw)) {
                g.drawString(font, l, tx, cy2, 0xFF000000 | (info.affordable() ? pal.good() : pal.bad()), false);
                cy2 += 10;
            }
        }
        if (info.status().state() != NodeState.OWNED) {
            int by = height - 36;
            float pulse = ReduceMotion.on() ? 0.5f : 0.5f + 0.5f * Mth.sin(System.currentTimeMillis() / 300f);
            button(g, pal, tx, by, tw, 22, info.unlockLabel().getString().toUpperCase(Locale.ROOT), info.unlockEnabled(), true, (int) (0x30 * pulse));
            hits.add(new Hit(tx, by, tw, 22, model::unlockSelected, info.unlockEnabled()));
        }
        String resetFaction = model.built().resetFactionId();
        if (resetFaction != null && info.live() && n.region() != Region.SUPERNATURAL && resetFaction.equals(factionOf(n.region()))) {
            Component lbl = Component.translatable(KEY + "reset", Component.translatable(KEY + "region." + n.region().name().toLowerCase(Locale.ROOT)));
            button(g, pal, tx, height - 12, tw, 11, lbl.getString(), true, false, 0);
            hits.add(new Hit(tx, height - 12, tw, 11, this::resetSelectedFaction, true));
        }
    }

    @Nullable
    private static String factionOf(Region r) {
        return switch (r) {
            case VAMPIRE -> "vampirism:vampire";
            case HUNTER -> "vampirism:hunter";
            case WEREWOLF -> "werewolves:werewolf";
            case SUPERNATURAL -> null;
        };
    }

    private void resetSelectedFaction() {
        try {
            net.ofatech.supernaturalbloodlines.parts.hud.client.vampirism.VampirismScreens.resetSkills();
        } catch (RuntimeException | LinkageError e) {
            LOG.warn("Could not send Vampirism's reset", e);
        }
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) {
            return true;
        }
        if (button == 0) {
            for (Hit h : hits) {
                if (h.enabled() && h.contains(mx, my)) {
                    h.run().run();
                    return true;
                }
            }
        }
        return view.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (view.mouseReleased(mx, my, button)) {
            return true;
        }
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (view.mouseDragged(mx, my, dx, dy, button)) {
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (view.mouseScrolled(mx, my, sy)) {
            return true;
        }
        return super.mouseScrolled(mx, my, sx, sy);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (search.isFocused()) {
            if (key == 257 || key == 335) { // enter: jump to the first match
                var built = model.built();
                built.graph().nodes().stream().filter(model::matches).findFirst().ifPresent(n -> {
                    Point pt = built.graph().position(n.id());
                    view.transform().centerOn(pt.x(), pt.y());
                    model.select(n.id());
                });
                return true;
            }
            return super.keyPressed(key, scan, mods);
        }
        if (view.keyPressed(key)) {
            return true;
        }
        MapTransform tf = view.transform();
        switch (key) {
            case 263, 65 -> tf.panBy(PAN_STEP, 0);   // left, A
            case 262, 68 -> tf.panBy(-PAN_STEP, 0);  // right, D
            case 265, 87 -> tf.panBy(0, PAN_STEP);   // up, W
            case 264, 83 -> tf.panBy(0, -PAN_STEP);  // down, S
            case 257, 335 -> model.unlockSelected(); // enter
            default -> {
                return super.keyPressed(key, scan, mods);
            }
        }
        return true;
    }
}
