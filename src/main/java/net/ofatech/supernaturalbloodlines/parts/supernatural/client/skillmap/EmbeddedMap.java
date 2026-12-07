package net.ofatech.supernaturalbloodlines.parts.supernatural.client.skillmap;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.ofatech.supernaturalbloodlines.core.skillmap.ViewPort;
import net.ofatech.supernaturalbloodlines.shared.hub.Rect;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.Detail;

/**
 * The skill map inside a page of the hub (R532): the Grimoire's right page, the Blood Moon's and Tensura's content area. It is the full screen's own {@link MapView}
 * (one renderer) clipped to the rectangle the page gives it, painted in the colours of the current theme's kit, with the same shared {@link MapModel}. The page draws
 * it, forwards the mouse and keys to it, and asks it for the chosen node's text ({@link #info}) or its {@link Detail}. "Full screen" opens {@link SkillMapScreen}
 * over the hub; Esc there comes back.
 */
public final class EmbeddedMap {
    private static final String KEY = SkillMapScreen.KEY;
    private final MapModel model = MapModel.shared();
    private MapView view;
    private List<MapView.TabHit> tabHits = List.of();

    /** Whether the map can be drawn now (the player is in a world and their skills could be read). */
    public boolean ready() {
        return model.refresh(false);
    }

    /** Draws the map clipped to {@code area}, in the palette of the theme kit {@code kit}, with a strip of the player's credits along its top. */
    public void draw(GuiGraphics g, Font font, Rect area, int mouseX, int mouseY, String kit) {
        if (!ready() || area.w() < 20 || area.h() < 20) {
            return;
        }
        Palette pal = Palette.forKit(kit);
        if (view == null) {
            view = new MapView(model, pal);
        }
        view.palette(pal);
        ViewPort vp = new ViewPort(area.x(), area.y(), area.w(), area.h());
        view.layout(vp, null);
        view.draw(g, font, mouseX, mouseY);
        g.fill(vp.x(), vp.y(), vp.right(), vp.y() + 13, Gfx.argb(0xC0, 0x000000, 1f));
        g.enableScissor(vp.x(), vp.y(), vp.right(), vp.y() + 13);
        tabHits = MapView.tabs(g, font, model, pal, vp.x() + 2, vp.y(), 13, vp.w() - 4, mouseX, mouseY);
        g.disableScissor();
        g.renderOutline(vp.x(), vp.y(), vp.w(), vp.h(), 0xFF000000 | pal.panelEdge());
    }

    public boolean mouseClicked(double mx, double my, int button) {
        if (view != null && button == 0) {
            for (MapView.TabHit h : tabHits) {
                if (h.contains(mx, my)) {
                    view.fitRegion(h.region());
                    return true;
                }
            }
        }
        return view != null && view.mouseClicked(mx, my, button);
    }

    public boolean mouseReleased(double mx, double my, int button) {
        return view != null && view.mouseReleased(mx, my, button);
    }

    public boolean mouseDragged(double mx, double my, double dx, double dy, int button) {
        return view != null && view.mouseDragged(mx, my, dx, dy, button);
    }

    public boolean mouseScrolled(double mx, double my, double dy) {
        return view != null && view.mouseScrolled(mx, my, dy);
    }

    /** R recentres on the player's own region; + and - zoom. Home is the hub's own key (it goes to the Home page), so it is not the map's here. */
    public boolean keyPressed(int key) {
        return key != 268 && view != null && view.keyPressed(key);
    }

    /** The chosen node's text, or empty when none is chosen. */
    public Optional<NodeInfo> info() {
        var n = model.selectedNode();
        return n == null || model.built() == null ? Optional.empty() : Optional.of(NodeInfo.of(model, n));
    }

    public void unlock() {
        model.unlockSelected();
    }

    public String credits() {
        return model.creditsLine();
    }

    /** The full-screen map over the hub; Esc or Back there returns to it. */
    public static void openFullScreen() {
        Minecraft mc = Minecraft.getInstance();
        if (SkillMapScreen.available()) {
            mc.tell(() -> mc.setScreen(new SkillMapScreen(mc.screen, null)));
        }
    }

    /**
     * What the Blood Moon's bar and Tensura's info pane say about the chosen node: its name, kind and source, state, description, what it needs, the cost, and the
     * actions Unlock (the primary one) and Full screen; with nothing chosen, a hint and Full screen.
     */
    public Detail detail() {
        Component full = Component.translatable(KEY + "full_screen");
        Optional<NodeInfo> info = info();
        if (info.isEmpty()) {
            return Detail.of(Component.translatable(KEY + "title")).body(Component.translatable("supernaturalbloodlines.hub.skills.map_pick")).action("skillmap:full", full, false, true,
                    EmbeddedMap::openFullScreen).build();
        }
        NodeInfo i = info.get();
        Detail.Builder b = Detail.of(Component.literal(i.node().title())).kicker(i.kindLine())
                .subtitle(i.state().copy().withStyle(switch (i.stateRole()) {
                    case NodeInfo.GOOD -> ChatFormatting.GREEN;
                    case NodeInfo.ACCENT -> ChatFormatting.YELLOW;
                    default -> ChatFormatting.GRAY;
                }));
        List<Component> body = new ArrayList<>();
        body.add(i.description().isEmpty() ? Component.translatable(KEY + "panel.no_description") : Component.literal(i.description()));
        body.addAll(i.needs());
        if (i.cost() != null) {
            body.add(i.cost());
        }
        body.addAll(i.notes());
        body.forEach(b::body);
        if (i.cost() != null) {
            b.field(Component.translatable(KEY + "cost_label"), i.cost());
        }
        b.action("skillmap:unlock", i.unlockLabel(), true, i.unlockEnabled(), this::unlock);
        b.action("skillmap:full", full, false, true, EmbeddedMap::openFullScreen);
        return b.build();
    }
}
