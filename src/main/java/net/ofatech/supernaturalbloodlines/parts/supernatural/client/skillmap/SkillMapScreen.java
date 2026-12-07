package net.ofatech.supernaturalbloodlines.parts.supernatural.client.skillmap;

import com.mojang.logging.LogUtils;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.network.PacketDistributor;
import net.ofatech.supernaturalbloodlines.core.skillmap.Credits;
import net.ofatech.supernaturalbloodlines.core.skillmap.ForeignData;
import net.ofatech.supernaturalbloodlines.core.skillmap.MapBuilder;
import net.ofatech.supernaturalbloodlines.core.skillmap.MapNode;
import net.ofatech.supernaturalbloodlines.core.skillmap.MapSearch;
import net.ofatech.supernaturalbloodlines.core.skillmap.MapTransform;
import net.ofatech.supernaturalbloodlines.core.skillmap.NodeState;
import net.ofatech.supernaturalbloodlines.core.skillmap.NodeStatus;
import net.ofatech.supernaturalbloodlines.core.skillmap.Point;
import net.ofatech.supernaturalbloodlines.core.skillmap.Region;
import net.ofatech.supernaturalbloodlines.core.skillmap.RegionAccess;
import net.ofatech.supernaturalbloodlines.parts.supernatural.SupernaturalConfig;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubView;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.skillmap.vampirism.ForeignSource;
import net.ofatech.supernaturalbloodlines.parts.supernatural.net.SkillMapUnlockPayload;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/**
 * The skill map (spec 6): one canvas you drag and zoom with every skill of the installed mods in regions, the player's credits of each kind on top, a search box,
 * and a panel for the chosen node with its price, its source, why it is locked and the Unlock button. All state is read from the player's own synced data; the
 * server decides every unlock ({@code SkillMapUnlockPayload}). Foreign nodes are read in {@code client.skillmap.vampirism} only after {@code isLoaded("vampirism")}.
 */
public final class SkillMapScreen extends Screen {
    private static final Logger LOG = LogUtils.getLogger();
    static final String KEY = "supernaturalbloodlines.skillmap.";
    static final int PANEL_W = 176;
    static final int HEADER_H = 28;
    private static final int REBUILD_TICKS = 10;
    private static final int PAN_STEP = 40;

    private static boolean haveCamera;
    private static double cameraZoom;
    private static double cameraPanX;
    private static double cameraPanY;
    @Nullable
    private static String lastSelected;
    private static boolean warned;

    private final Screen parent;
    @Nullable
    private final Region focus;
    private MapTransform tf;
    private MapBuilder.Built built;
    @Nullable
    private String selected;
    private EditBox search;
    private Button unlock;
    private Button reset;
    private boolean dragged;
    private int ticks;

    public SkillMapScreen(Screen parent, @Nullable Region focus) {
        super(Component.translatable(KEY + "title"));
        this.parent = parent;
        this.focus = focus;
    }

    /** The map exists for every player: with neither mod it is the Supernatural region alone. */
    public static boolean available() {
        return true;
    }

    MapBuilder.Built built() {
        return built;
    }

    @Nullable
    String selected() {
        return selected;
    }

    MapTransform transform() {
        return tf;
    }

    int canvasW() {
        return width - PANEL_W;
    }

    /** Whether the map can be built for this player now (the redirect asks before it takes a screen over). */
    boolean works() {
        try {
            rebuild();
        } catch (RuntimeException | LinkageError ex) {
            LOG.warn("Skill map: could not read the player's skills", ex);
            return false;
        }
        return built != null;
    }

    @Override
    protected void init() {
        tf = new MapTransform(canvasW(), height - HEADER_H);
        rebuild();
        if (haveCamera) {
            tf.restore(cameraZoom, cameraPanX, cameraPanY);
            selected = lastSelected;
        } else {
            goToMyRegion();
        }
        search = new EditBox(font, canvasW() - 124, 5, 118, 18, Component.translatable(KEY + "search"));
        search.setHint(Component.translatable(KEY + "search"));
        addRenderableWidget(search);
        addRenderableWidget(Button.builder(Component.translatable(KEY + "my_region"), b -> goToMyRegion()).bounds(canvasW() - 124 - 84, 5, 80, 18).build());
        unlock = addRenderableWidget(Button.builder(Component.translatable(KEY + "unlock"), b -> unlockSelected()).bounds(canvasW() + 8, 0, PANEL_W - 16, 18).build());
        reset = addRenderableWidget(Button.builder(Component.translatable(KEY + "reset"), b -> resetSelectedFaction()).bounds(canvasW() + 8, 0, PANEL_W - 16, 18).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose()).bounds(canvasW() + 8, height - 26, PANEL_W - 16, 18).build());
    }

    @Override
    public void resize(Minecraft mc, int w, int h) {
        remember();
        super.resize(mc, w, h);
    }

    private void remember() {
        if (tf != null) {
            haveCamera = true;
            cameraZoom = tf.zoom();
            cameraPanX = tf.panX();
            cameraPanY = tf.panY();
            lastSelected = selected;
        }
    }

    private void rebuild() {
        Minecraft mc = Minecraft.getInstance();
        Player p = mc.player;
        if (p == null) {
            return;
        }
        ForeignData foreign = null;
        if (ModList.get().isLoaded("vampirism")) {
            try {
                foreign = ForeignSource.read(p);
            } catch (RuntimeException | LinkageError e) {
                if (!warned) {
                    warned = true;
                    LOG.warn("The skill map could not read Vampirism's skills; it shows ours only", e);
                }
            }
        }
        built = MapBuilder.build(OursSource.read(p, HubView.of(p)), foreign, ModList.get().isLoaded("vampirism"), ModList.get().isLoaded("werewolves"),
                SupernaturalConfig.skillMapPreviews());
        if (built.problem() != null && !warned) {
            warned = true;
            LOG.warn("Skill map: {}", built.problem());
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (++ticks % REBUILD_TICKS == 0) {
            rebuild();
        }
    }

    /** The first live region of the player in the order: the one asked for, their faction's, Supernatural. */
    private void goToMyRegion() {
        Region target = Region.SUPERNATURAL;
        if (built != null) {
            Region own = ownRegion();
            if (focus != null && built.access().get(focus) == RegionAccess.Access.LIVE) {
                target = focus;
            } else if (own != null && built.access().get(own) == RegionAccess.Access.LIVE) {
                target = own;
            } else {
                for (Region r : new Region[] {Region.VAMPIRE, Region.WEREWOLF, Region.HUNTER}) {
                    if (built.access().get(r) == RegionAccess.Access.LIVE && r != Region.SUPERNATURAL) {
                        target = r;
                        break;
                    }
                }
            }
            double sx = 0, sy = 0;
            int n = 0;
            for (MapNode node : built.graph().nodes()) {
                if (node.region() == target) {
                    Point pt = built.graph().position(node.id());
                    sx += pt.x();
                    sy += pt.y();
                    n++;
                }
            }
            tf.centerOn(n == 0 ? 0 : sx / n, n == 0 ? 0 : sy / n);
        }
    }

    /** The region of the player's current faction (the faction whose reset the map offers), or null. */
    @Nullable
    private Region ownRegion() {
        String f = built == null ? null : built.resetFactionId();
        if (f == null) {
            return null;
        }
        return switch (f) {
            case "vampirism:vampire" -> Region.VAMPIRE;
            case "vampirism:hunter" -> Region.HUNTER;
            case "werewolves:werewolf" -> Region.WEREWOLF;
            default -> null;
        };
    }

    private void unlockSelected() {
        if (selected != null) {
            PacketDistributor.sendToServer(new SkillMapUnlockPayload(selected));
            ticks = REBUILD_TICKS - 2; // the server's answer arrives within a tick or two: look again soon
        }
    }

    private void resetSelectedFaction() {
        try {
            net.ofatech.supernaturalbloodlines.parts.hud.client.vampirism.VampirismScreens.resetSkills();
        } catch (RuntimeException | LinkageError e) {
            LOG.warn("Could not send Vampirism's reset", e);
        }
    }

    String creditsLine() {
        return Credits.line(built.credits(), k -> Component.translatable(KEY + "kind." + k.name().toLowerCase(java.util.Locale.ROOT)).getString());
    }

    @Nullable
    MapNode selectedNode() {
        if (selected == null || built == null) {
            return null;
        }
        return built.graph().nodes().stream().filter(n -> n.id().equals(selected)).findFirst().orElse(null);
    }

    boolean matches(MapNode n) {
        return MapSearch.matches(search == null ? "" : search.getValue(), n.title(), n.description(), n.source().name(), n.region().name());
    }

    /** The map is the background: Screen.render draws it first, then the widgets over it (the search box, the buttons). No blur. */
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, width, height, 0xFF0A0A10);
        if (built != null) {
            g.enableScissor(0, HEADER_H, canvasW(), height);
            MapCanvas.draw(g, font, this, mouseX, mouseY);
            g.disableScissor();
            SidePanel.draw(g, font, this, unlock, reset);
        }
        g.fill(0, 0, canvasW(), HEADER_H, 0xE0101018);
        g.drawString(font, built == null ? "" : creditsLine(), 8, 10, 0xFFFFFFFF, false);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) {
            return true;
        }
        dragged = false;
        return mx < canvasW() && my > HEADER_H;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (button == 0 && !dragged && mx < canvasW() && my > HEADER_H && built != null) {
            Optional<MapNode> hit = built.graph().at(tf.toWorldX(mx), tf.toWorldY(my - HEADER_H), 0.5);
            selected = hit.map(MapNode::id).orElse(selected);
            remember();
        }
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (button == 0 && mx < canvasW() && my > HEADER_H) {
            tf.panBy(dx, dy);
            dragged = true;
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (mx < canvasW() && my > HEADER_H) {
            tf.zoomAt(mx, my - HEADER_H, sy);
            remember();
            return true;
        }
        return super.mouseScrolled(mx, my, sx, sy);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (search.isFocused()) {
            if (key == 257 || key == 335) { // enter: jump to the first match
                built.graph().nodes().stream().filter(this::matches).findFirst().ifPresent(n -> {
                    Point pt = built.graph().position(n.id());
                    tf.centerOn(pt.x(), pt.y());
                    selected = n.id();
                });
                return true;
            }
            return super.keyPressed(key, scan, mods);
        }
        switch (key) {
            case 263, 65 -> tf.panBy(PAN_STEP, 0);   // left, A
            case 262, 68 -> tf.panBy(-PAN_STEP, 0);  // right, D
            case 265, 87 -> tf.panBy(0, PAN_STEP);   // up, W
            case 264, 83 -> tf.panBy(0, -PAN_STEP);  // down, S
            case 268 -> goToMyRegion();              // home
            default -> {
                return super.keyPressed(key, scan, mods);
            }
        }
        remember();
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        remember();
        minecraft.setScreen(parent);
        net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page.SkillsPage.mapClosed();
    }

    NodeStatus statusOf(MapNode n) {
        NodeStatus s = built.status().get(n.id());
        return s == null ? NodeStatus.locked(net.ofatech.supernaturalbloodlines.core.skillmap.LockReason.PARENT) : s;
    }

    boolean unlockable(MapNode n) {
        return statusOf(n).state() == NodeState.AVAILABLE;
    }
}
