package net.ofatech.supernaturalbloodlines.parts.supernatural.client.skillmap;

import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;
import net.ofatech.supernaturalbloodlines.SourceTree;
import net.ofatech.supernaturalbloodlines.core.skillmap.Connector;
import net.ofatech.supernaturalbloodlines.core.skillmap.ForeignData;
import net.ofatech.supernaturalbloodlines.core.skillmap.Forks;
import net.ofatech.supernaturalbloodlines.core.skillmap.MapBuilder;
import net.ofatech.supernaturalbloodlines.core.skillmap.MapEdge;
import net.ofatech.supernaturalbloodlines.core.skillmap.MapIcons;
import net.ofatech.supernaturalbloodlines.core.skillmap.MapNode;
import net.ofatech.supernaturalbloodlines.core.skillmap.MapTransform;
import net.ofatech.supernaturalbloodlines.core.skillmap.NodeIds;
import net.ofatech.supernaturalbloodlines.core.skillmap.NodeKind;
import net.ofatech.supernaturalbloodlines.core.skillmap.NodeLook;
import net.ofatech.supernaturalbloodlines.core.skillmap.NodeState;
import net.ofatech.supernaturalbloodlines.core.skillmap.NodeStatus;
import net.ofatech.supernaturalbloodlines.core.skillmap.OursData;
import net.ofatech.supernaturalbloodlines.core.skillmap.OursLayout;
import net.ofatech.supernaturalbloodlines.core.skillmap.Point;
import net.ofatech.supernaturalbloodlines.core.skillmap.PointKind;
import net.ofatech.supernaturalbloodlines.core.skillmap.Region;
import net.ofatech.supernaturalbloodlines.core.skillmap.ShapeNode;
import net.ofatech.supernaturalbloodlines.core.skillmap.ViewPort;
import org.junit.jupiter.api.Test;

/**
 * Not a check: an offline mock of the new screen (the same layout, links, forks, looks and fit maths as the game, with the real icon files from the Vampirism and
 * Werewolves jars and our own sprites), drawn with Java2D instead of Minecraft's renderer, so a lead can look at it without a client. Runs only when
 * {@code SKILLMAP_PREVIEW_DIR} is set: {@code SKILLMAP_PREVIEW_DIR=.superpowers/sdd/2026-12-07-skill-map-look ./gradlew test --tests '*SkillMapPreviewTest'}.
 * The text is Java's font, not Minecraft's, and the player's face is a stand-in; everything else is what the game draws.
 */
class SkillMapPreviewTest {
    private static final String MODS = System.getenv().getOrDefault("SKILLMAP_MODS", "C:\\Users\\caiom\\curseforge\\minecraft\\Instances\\SupernaturalBloodlines\\mods");
    private final Map<String, BufferedImage> iconCache = new HashMap<>();
    private final Map<String, String> lang = new HashMap<>();
    private int fallbacks;

    // ------------------------------------------------------------------ scene

    private static JsonObject json(String rel) throws IOException {
        return JsonParser.parseString(Files.readString(SourceTree.root().resolve(rel))).getAsJsonObject();
    }

    private static String pretty(String id) {
        String p = id.substring(id.indexOf(':') + 1).replace('_', ' ');
        return Character.toUpperCase(p.charAt(0)) + p.substring(1);
    }

    private void loadLang() throws IOException {
        for (String jar : new String[] {"Vampirism-1.21-1.10.13.jar", "Werewolves-1.21-2.0.3.4.jar"}) {
            Path p = Path.of(MODS, jar);
            if (!Files.exists(p)) {
                continue;
            }
            try (ZipFile z = new ZipFile(p.toFile())) {
                for (String ns : new String[] {"vampirism", "werewolves"}) {
                    var e = z.getEntry("assets/" + ns + "/lang/en_us.json");
                    if (e != null) {
                        try (InputStream in = z.getInputStream(e)) {
                            JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject().entrySet().forEach(en -> lang.put(en.getKey(), en.getValue().getAsString()));
                        }
                    }
                }
            }
        }
    }

    private String title(String skill) {
        String ns = skill.substring(0, skill.indexOf(':')), path = skill.substring(skill.indexOf(':') + 1);
        return lang.getOrDefault("skill." + ns + "." + path, lang.getOrDefault("skill." + ns + "." + path.replace('/', '.'), pretty(skill)));
    }

    private static final String[] STATE_OF_DEPTH = {"o", "o", "o", "a"};

    private void walk(ShapeNode n, ShapeNode parent, int depth, Region region, boolean lord, JsonObject actions, List<MapNode> nodes, Map<String, NodeStatus> status, boolean live) {
        for (String nodeId : n.skills()) {
            String skill = NodeIds.skillOf(nodeId);
            String action = actions.has(skill) ? actions.get(skill).getAsString() : null;
            nodes.add(new MapNode(nodeId, region == Region.WEREWOLF ? MapNode.Source.WEREWOLVES : MapNode.Source.VAMPIRISM, region, PointKind.valueOf(region.name()), 1,
                    parent == null ? List.of() : parent.skills(), n.skills().size() > 1 ? n.id() + "#" + region.name().toLowerCase(Locale.ROOT) : null,
                    action != null ? NodeKind.ACTION : NodeKind.PASSIVE, lord, title(skill), "", action));
            if (live) {
                status.put(nodeId, lord ? NodeStatus.locked(net.ofatech.supernaturalbloodlines.core.skillmap.LockReason.LORD_LEVEL)
                        : depth <= 2 ? NodeStatus.OWNED : depth == 3 ? NodeStatus.AVAILABLE : NodeStatus.locked(net.ofatech.supernaturalbloodlines.core.skillmap.LockReason.PARENT));
            }
        }
        for (ShapeNode c : n.children()) {
            walk(c, n, depth + 1, region, lord, actions, nodes, status, live);
        }
    }

    private MapBuilder.Built scene(String race, String ownRegionName) throws IOException {
        JsonObject actions = JsonParser.parseReader(new InputStreamReader(SkillMapPreviewTest.class.getResourceAsStream("/skillmap/foreign_actions.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        Region own = Region.valueOf(ownRegionName);
        List<MapNode> nodes = new ArrayList<>();
        Map<String, NodeStatus> status = new LinkedHashMap<>();
        Map<Region, ShapeNode> level = new EnumMap<>(Region.class), lord = new EnumMap<>(Region.class);
        String[][] trees = {{"vampire", "VAMPIRE"}, {"hunter", "HUNTER"}, {"werewolf", "WEREWOLF"}};
        for (String[] t : trees) {
            Region r = Region.valueOf(t[1]);
            boolean live = r == own;
            ShapeNode lv = NodeIds.qualify(net.ofatech.supernaturalbloodlines.core.skillmap.FixturesAccess.shape(t[0] + "_level"), r);
            ShapeNode lo = NodeIds.qualify(net.ofatech.supernaturalbloodlines.core.skillmap.FixturesAccess.shape(t[0] + "_lord"), r);
            level.put(r, lv);
            lord.put(r, lo);
            walk(lv, null, 0, r, false, actions, nodes, status, live);
            walk(lo, null, 0, r, true, actions, nodes, status, live);
        }
        // our own skills: the tree of the race, its first rungs owned, the next one buyable
        JsonObject tree = json("src/main/resources/data/supernaturalbloodlines/supernatural/tree/" + race + ".json");
        List<MapNode> ours = new ArrayList<>();
        List<OursLayout.Entry> layout = new ArrayList<>();
        Map<String, NodeStatus> oursStatus = new LinkedHashMap<>();
        int i = 0;
        for (var el : tree.getAsJsonArray("skills")) {
            JsonObject e = el.getAsJsonObject();
            String id = e.get("skill").getAsString();
            int rung = e.get("rung").getAsInt();
            JsonObject spec = json("src/main/resources/data/supernaturalbloodlines/supernatural/skill/" + id.toLowerCase(Locale.ROOT) + ".json");
            ours.add(new MapNode(id, MapNode.Source.SUPERNATURAL, Region.SUPERNATURAL, PointKind.SUPERNATURAL, spec.get("cost").getAsInt(),
                    e.has("after") ? List.of(e.get("after").getAsString()) : List.of(), null, NodeKind.PASSIVE, false, spec.get("name").getAsString(), "", null));
            layout.add(new OursLayout.Entry(id, rung, 0));
            oursStatus.put(id, rung <= 2 ? NodeStatus.OWNED : rung == 3 ? NodeStatus.AVAILABLE : NodeStatus.locked(net.ofatech.supernaturalbloodlines.core.skillmap.LockReason.PARENT));
            i++;
        }
        Map<PointKind, Integer> credits = new EnumMap<>(PointKind.class);
        credits.put(PointKind.valueOf(ownRegionName), 6);
        ForeignData foreign = new ForeignData(nodes, level, lord, status, credits, java.util.Set.of(Region.SUPERNATURAL, own), "vampirism:" + ownRegionName.toLowerCase(Locale.ROOT), null);
        return MapBuilder.build(new OursData(ours, layout, oursStatus, 3), foreign, true, true, true);
    }

    // ------------------------------------------------------------------ icons

    private BufferedImage icon(MapNode n) throws IOException {
        return iconCache.computeIfAbsent(n.id(), k -> {
            try {
                String skill = NodeIds.skillOf(n.id());
                if (n.source() == MapNode.Source.SUPERNATURAL) {
                    Path p = SourceTree.root().resolve("src/main/resources/assets/supernaturalbloodlines/textures/gui/sprites/icons/32/" + skill.toLowerCase(Locale.ROOT) + ".png");
                    if (Files.exists(p)) {
                        return ImageIO.read(p.toFile());
                    }
                    fallbacks++;
                    return unknown();
                }
                for (MapIcons.Ref r : MapIcons.candidates(n.source(), skill, n.actionId())) {
                    for (String jar : new String[] {"Vampirism-1.21-1.10.13.jar", "Werewolves-1.21-2.0.3.4.jar"}) {
                        Path p = Path.of(MODS, jar);
                        if (!Files.exists(p)) {
                            continue;
                        }
                        try (ZipFile z = new ZipFile(p.toFile())) {
                            var e = z.getEntry("assets/" + r.namespace() + "/" + r.path());
                            if (e != null) {
                                try (InputStream in = z.getInputStream(e)) {
                                    return ImageIO.read(in);
                                }
                            }
                        }
                    }
                }
                fallbacks++;
                return unknown();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        });
    }

    private BufferedImage unknown() throws IOException {
        return ImageIO.read(SourceTree.root().resolve("src/main/resources/assets/supernaturalbloodlines/textures/gui/sprites/icons/32/unknown.png").toFile());
    }

    // ------------------------------------------------------------------ painting

    private static Color c(int rgb, double a) {
        return new Color((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, (int) Math.max(0, Math.min(255, a * 255)));
    }

    private static int darken(int col, double f) {
        return ((int) (((col >> 16) & 255) * f) << 16) | ((int) (((col >> 8) & 255) * f) << 8) | (int) ((col & 255) * f);
    }

    private static int lighten(int col, double f) {
        int r = (col >> 16) & 255, g = (col >> 8) & 255, b = col & 255;
        return ((int) (r + (255 - r) * f) << 16) | ((int) (g + (255 - g) * f) << 8) | (int) (b + (255 - b) * f);
    }

    private void disc(Graphics2D g, double x, double y, double r, Color col) {
        g.setColor(col);
        g.fill(new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r));
    }

    private void ring(Graphics2D g, double x, double y, double rIn, double rOut, Color col) {
        g.setColor(col);
        g.setStroke(new BasicStroke((float) Math.max(0.5, rOut - rIn)));
        double r = (rIn + rOut) / 2;
        g.draw(new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r));
    }

    private void glow(Graphics2D g, double x, double y, double r, int rgb, double a) {
        for (int k = 8; k >= 1; k--) {
            disc(g, x, y, r * k / 8, c(rgb, a * 0.03));
        }
    }

    /** Draws the map into the rectangle (in GUI pixels, the graphics already scaled) with the real layout. */
    private void drawMap(Graphics2D g, ViewPort vp, MapBuilder.Built built, Palette pal, String selected, Region home, boolean strip) throws IOException {
        MapTransform tf = new MapTransform(vp.w(), vp.h());
        double[] box = built.graph().bounds(n -> n.region() == home);
        double[] ring = built.graph().bounds(n -> n.region() == Region.SUPERNATURAL);
        if (home != Region.SUPERNATURAL) {
            box = new double[] {Math.min(box[0], ring[0]), Math.min(box[1], ring[1]), Math.max(box[2], ring[2]), Math.max(box[3], ring[3])};
        }
        tf.fit(box, 22, 1.1);
        var oldClip = g.getClip();
        g.setClip(vp.x(), vp.y(), vp.w(), vp.h());
        g.setColor(c(pal.bg() & 0xFFFFFF, 1));
        g.fillRect(vp.x(), vp.y(), vp.w(), vp.h());
        double z = tf.zoom();
        double grid = 48 * z;
        double ox = vp.x() + tf.toScreenX(0), oy = vp.y() + tf.toScreenY(0);
        g.setColor(c(pal.nebula(), 0.07));
        for (double x = ox - Math.ceil((ox - vp.x()) / grid) * grid; x < vp.right(); x += grid) {
            g.fill(new java.awt.geom.Rectangle2D.Double(x, vp.y(), 1, vp.h()));
        }
        for (double y = oy - Math.ceil((oy - vp.y()) / grid) * grid; y < vp.bottom(); y += grid) {
            g.fill(new java.awt.geom.Rectangle2D.Double(vp.x(), y, vp.w(), 1));
        }
        Random rnd = new Random(7);
        for (int s = 0; s < 140; s++) {
            g.setColor(c(pal.star() & 0xFFFFFF, 0.35 + rnd.nextDouble() * 0.4));
            g.fillRect(vp.x() + (int) (rnd.nextDouble() * vp.w()), vp.y() + (int) (rnd.nextDouble() * vp.h()), rnd.nextInt(3) == 0 ? 2 : 1, rnd.nextInt(3) == 0 ? 2 : 1);
        }
        // region glows: no plates
        Map<Region, double[]> acc = new EnumMap<>(Region.class);
        for (MapNode n : built.graph().nodes()) {
            Point p = built.graph().position(n.id());
            double[] b = acc.computeIfAbsent(n.region(), r -> new double[3]);
            b[0] += p.x();
            b[1] += p.y();
            b[2]++;
        }
        for (var e : acc.entrySet()) {
            double cx = e.getValue()[0] / e.getValue()[2], cy = e.getValue()[1] / e.getValue()[2], spread = 0;
            for (MapNode n : built.graph().nodes()) {
                if (n.region() == e.getKey()) {
                    Point p = built.graph().position(n.id());
                    spread = Math.max(spread, Math.hypot(p.x() - cx, p.y() - cy));
                }
            }
            boolean preview = built.access().get(e.getKey()) == net.ofatech.supernaturalbloodlines.core.skillmap.RegionAccess.Access.PREVIEW;
            glow(g, vp.x() + tf.toScreenX(cx), vp.y() + tf.toScreenY(cy), (spread + 2.2) * MapTransform.SLOT * z, preview ? 0x707890 : Palette.tint(e.getKey()), preview ? 0.5 : 0.9);
        }
        ring(g, vp.x() + tf.toScreenX(0), vp.y() + tf.toScreenY(0), OursLayout.FIRST_RING * MapTransform.SLOT * z - 0.6, OursLayout.FIRST_RING * MapTransform.SLOT * z + 0.6,
                c(Palette.tint(Region.SUPERNATURAL), 0.15));
        double nodeR = Math.max(Math.min(5.5, MapTransform.SLOT * z * 0.45), 17 * z);
        Map<String, MapNode> byId = new HashMap<>();
        built.graph().nodes().forEach(n -> byId.put(n.id(), n));
        for (MapEdge e : built.graph().edges()) {
            Point a = built.graph().position(e.from()), b = built.graph().position(e.to());
            double[] s = Connector.between(vp.x() + tf.toScreenX(a.x()), vp.y() + tf.toScreenY(a.y()), vp.x() + tf.toScreenX(b.x()), vp.y() + tf.toScreenY(b.y()), nodeR * 0.95, nodeR * 0.95);
            NodeStatus f = built.status().get(e.from()), t = built.status().get(e.to());
            var look = Connector.look(f == null ? NodeState.LOCKED : f.state(), t == null ? NodeState.LOCKED : t.state());
            int rgb = Palette.tint(byId.get(e.to()).region());
            switch (look) {
                case LIT -> {
                    g.setStroke(new BasicStroke((float) Math.max(5, 8 * z)));
                    g.setColor(c(rgb, 0.19));
                    g.draw(new Line2D.Double(s[0], s[1], s[2], s[3]));
                    g.setStroke(new BasicStroke((float) Math.max(1.5, 2.2 * z)));
                    g.setColor(c(pal.accent() & 0xFFFFFF, 0.94));
                    g.draw(new Line2D.Double(s[0], s[1], s[2], s[3]));
                }
                case NEXT -> {
                    g.setStroke(new BasicStroke((float) Math.max(1.2, 1.6 * z), BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[] {6, 5}, 0));
                    g.setColor(c(pal.accent() & 0xFFFFFF, 0.7));
                    g.draw(new Line2D.Double(s[0], s[1], s[2], s[3]));
                }
                case GHOST -> {
                    g.setStroke(new BasicStroke((float) Math.max(1, 1.4 * z)));
                    g.setColor(c(pal.lineIdle() & 0xFFFFFF, 0.13));
                    g.draw(new Line2D.Double(s[0], s[1], s[2], s[3]));
                }
                default -> {
                    g.setStroke(new BasicStroke((float) Math.max(1, 1.4 * z)));
                    g.setColor(c(pal.lineIdle() & 0xFFFFFF, 0.55));
                    g.draw(new Line2D.Double(s[0], s[1], s[2], s[3]));
                }
            }
        }
        for (Forks.Fork f : Forks.of(built.graph().nodes(), built.graph())) {
            double x = vp.x() + tf.toScreenX(f.x()), y = vp.y() + tf.toScreenY(f.y()), r = Math.max(3, 6 * z + 2);
            disc(g, x, y, r + 1, c(pal.bg() & 0xFFFFFF, 1));
            ring(g, x, y, r - 0.8, r, c(pal.accent() & 0xFFFFFF, 0.88));
            if (z >= 0.5) {
                g.setFont(new Font("SansSerif", Font.PLAIN, 6));
                g.drawString("or", (float) (x - 3), (float) (y + 2));
            }
        }
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        for (MapNode n : built.graph().nodes()) {
            Point p = built.graph().position(n.id());
            double x = vp.x() + tf.toScreenX(p.x()), y = vp.y() + tf.toScreenY(p.y());
            NodeStatus st = built.status().get(n.id());
            NodeLook look = NodeLook.of(st.state(), false);
            int rgb = Palette.tint(n.region());
            double rr = nodeR * (n.id().equals(selected) ? 1.06 : 1);
            if (look.glow()) {
                glow(g, x, y, rr * 1.7, rgb, 0.5);
            }
            switch (st.state()) {
                case OWNED -> {
                    disc(g, x, y, rr, c(darken(rgb, 0.4), 1));
                    ring(g, x, y, rr - 2 * z - 0.5, rr + 0.5, c(lighten(rgb, 0.3), 1));
                }
                case AVAILABLE -> {
                    disc(g, x, y, rr, c(0x0C0E16, 0.94));
                    ring(g, x, y, rr - 1.6 * z - 0.4, rr + 0.5, c(pal.accent() & 0xFFFFFF, 0.85));
                    g.setStroke(new BasicStroke((float) Math.max(1, 1.4 * z), BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[] {4, 5}, 0));
                    g.setColor(c(pal.accent() & 0xFFFFFF, 0.55));
                    double hr = rr + 3.5 * z + 1;
                    g.draw(new Ellipse2D.Double(x - hr, y - hr, 2 * hr, 2 * hr));
                }
                case PREVIEW -> {
                    disc(g, x, y, rr, c(0x2A3040, 0.88));
                    ring(g, x, y, rr - 1, rr, c(pal.ringIdle() & 0xFFFFFF, 0.44));
                }
                default -> {
                    disc(g, x, y, rr, c(0x0A0A10, 0.91));
                    ring(g, x, y, rr - 1.2 * z - 0.3, rr, c(pal.ringIdle() & 0xFFFFFF, 0.63));
                }
            }
            if (n.id().equals(selected)) {
                ring(g, x, y, rr + 4 * z + 1, rr + 5.2 * z + 1.5, c(0xFFFFFF, 1));
            }
            int size = Math.max(8, (int) Math.round(rr * 1.3));
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, look.iconAlpha()));
            g.drawImage(icon(n), (int) Math.round(x - size / 2.0), (int) Math.round(y - size / 2.0), size, size, null);
            g.setComposite(AlphaComposite.SrcOver);
            if (look.plus()) {
                disc(g, x + rr * 0.72, y - rr * 0.72, Math.max(3, 4.2 * z), c(lighten(pal.accent() & 0xFFFFFF, 0.1), 1));
            }
            if (look.lock()) {
                double lr = Math.max(3.5, 5 * z);
                disc(g, x + rr * 0.72, y + rr * 0.72, lr, c(0x101018, 0.94));
                g.setColor(c(0xE0E0E8, 0.7));
                g.fillRect((int) (x + rr * 0.72 - lr * 0.4), (int) (y + rr * 0.72 - lr * 0.1), (int) Math.max(2, lr * 0.8), (int) Math.max(2, lr * 0.6));
            }
        }
        // the portrait: a small framed face at the middle
        double px = vp.x() + tf.toScreenX(0), py = vp.y() + tf.toScreenY(0), pr = Math.max(6, OursLayout.PORTRAIT_R * MapTransform.SLOT * z);
        glow(g, px, py, pr * 2.1, Palette.tint(Region.SUPERNATURAL), 0.6);
        disc(g, px, py, pr, c(0x0C0E16, 1));
        ring(g, px, py, pr - 1.6, pr, c(lighten(Palette.tint(Region.SUPERNATURAL), 0.3), 1));
        int face = Math.max(6, (int) Math.round(pr * 1.25));
        g.setColor(new Color(0xC69C6D));
        g.fillRect((int) (px - face / 2.0), (int) (py - face / 2.0), face, face);
        g.setColor(new Color(0x4B3621));
        g.fillRect((int) (px - face / 2.0), (int) (py - face / 2.0), face, Math.max(2, face / 4));
        g.setColor(new Color(0x2B2B66));
        g.fillRect((int) (px - face * 0.3), (int) (py - face * 0.02), Math.max(1, face / 5), Math.max(1, face / 6));
        g.fillRect((int) (px + face * 0.1), (int) (py - face * 0.02), Math.max(1, face / 5), Math.max(1, face / 6));
        g.setFont(new Font("SansSerif", Font.BOLD, (int) Math.max(8, Math.min(12, z * 22))));
        for (Region r : new Region[] {Region.VAMPIRE, Region.WEREWOLF, Region.HUNTER}) {
            Point at = built.graph().labelPoint(r, 1.3);
            if (at == null) {
                continue;
            }
            boolean preview = built.access().get(r) == net.ofatech.supernaturalbloodlines.core.skillmap.RegionAccess.Access.PREVIEW;
            String name = r.name().charAt(0) + r.name().substring(1).toLowerCase(Locale.ROOT) + (preview ? " (preview)" : "");
            g.setColor(preview ? c(0xA0A8B8, 0.56) : c(Palette.tint(r), 0.88));
            g.drawString(name, (float) (vp.x() + tf.toScreenX(at.x()) - g.getFontMetrics().stringWidth(name) / 2.0), (float) (vp.y() + tf.toScreenY(at.y()) + 3));
        }        if (strip) {
            g.setColor(c(0, 0.75));
            g.fillRect(vp.x(), vp.y(), vp.w(), 13);
            tabs(g, built, pal, vp.x() + 2, vp.y(), 13, vp.w() - 4);
        }
        g.setClip(oldClip);
        g.setColor(c(pal.panelEdge() & 0xFFFFFF, 1));
        g.setStroke(new BasicStroke(1));
        g.drawRect(vp.x(), vp.y(), vp.w() - 1, vp.h() - 1);
    }

    /** The header's region tabs, laid out by the game's own pure rules ({@code RegionTabs}); only the font (Java's) and the sprites' scaling differ. */
    private void tabs(Graphics2D g, MapBuilder.Built built, Palette pal, int x, int y, int h, int maxW) throws IOException {
        g.setFont(new Font("SansSerif", Font.PLAIN, 8));
        var fm = g.getFontMetrics();
        var tabs = net.ofatech.supernaturalbloodlines.core.skillmap.RegionTabs.build(built.credits(), built.access(), r -> r.name().charAt(0) + r.name().substring(1).toLowerCase(Locale.ROOT));
        int icon = h >= 18 ? 12 : 9;
        var layout = net.ofatech.supernaturalbloodlines.core.skillmap.RegionTabs.layout(tabs, maxW, 4, icon + 8, fm::stringWidth);
        boolean names = layout.mode() == net.ofatech.supernaturalbloodlines.core.skillmap.CreditsLayout.Mode.NAMES;
        for (int i = 0; i < tabs.size(); i++) {
            var t = tabs.get(i);
            int w = layout.widths().get(i);
            int tint = t.preview() ? 0x8A90A0 : Palette.tint(t.region());
            g.setColor(c(tint, t.preview() ? 0.38 : 0.88));
            g.fillRect(x, y + h - 1, w, 1);
            String sprite = switch (t.region()) {
                case VAMPIRE -> "species_vampire";
                case HUNTER -> "species_hunter";
                case WEREWOLF -> "species_werewolf";
                case SUPERNATURAL -> "spark";
            };
            BufferedImage ic = ImageIO.read(SourceTree.root().resolve("src/main/resources/assets/supernaturalbloodlines/textures/gui/sprites/icons/16/" + sprite + ".png").toFile());
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, t.preview() ? 0.44f : 1f));
            g.drawImage(ic, x + 3, y + (h - icon) / 2 - 1, icon, icon, null);
            g.setComposite(AlphaComposite.SrcOver);
            g.setColor(t.preview() ? c(0x8A90A0, 1) : c(pal.ink() & 0xFFFFFF, 1));
            g.drawString(names ? t.named() : t.compact(), x + icon + 6, y + h / 2 + 3);
            x += w + 4;
        }
    }

    private static Graphics2D canvas(BufferedImage img, int scale) {
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.scale(scale, scale);
        return g;
    }

    private void text(Graphics2D g, String s, int x, int y, int rgb, int size, boolean bold) {
        g.setFont(new Font("SansSerif", bold ? Font.BOLD : Font.PLAIN, size));
        g.setColor(c(rgb & 0xFFFFFF, 1));
        g.drawString(s, x, y);
    }

    private void panelText(Graphics2D g, int x, int y, int w, Palette pal, MapNode n, int tint) {
        text(g, n.title(), x, y, pal == Palette.GRIMOIRE ? 0x3A2A18 : pal.ink(), 10, true);
        text(g, "AVAILABLE", x, y + 12, pal == Palette.GRIMOIRE ? 0x9A6A10 : pal.accent(), 8, false);
        text(g, (n.kind() == NodeKind.ACTION ? "Action" : "Passive") + " \u00b7 " + (n.source() == MapNode.Source.WEREWOLVES ? "Werewolves" : n.source() == MapNode.Source.VAMPIRISM ? "Vampirism" : "Supernatural"), x, y + 23, tint, 8, false);
        text(g, "Costs 1 " + (n.region() == Region.SUPERNATURAL ? "Supernatural" : n.region().name().charAt(0) + n.region().name().substring(1).toLowerCase(Locale.ROOT)) + " points \u00b7 You have 6", x, y + 38, pal == Palette.GRIMOIRE ? 0x2A6A2A : pal.good(), 7, false);
    }

    // ------------------------------------------------------------------ the pictures

    @Test
    void preview() throws IOException {
        String dir = System.getenv("SKILLMAP_PREVIEW_DIR");
        assumeTrue(dir != null && !dir.isBlank(), "SKILLMAP_PREVIEW_DIR is not set");
        assumeTrue(Files.exists(Path.of(MODS)), "the mods folder is not there");
        Path out = SourceTree.root().resolve(dir);
        Files.createDirectories(out);
        loadLang();
        MapBuilder.Built built = scene("vampire", "VAMPIRE");
        MapNode pick = built.graph().nodes().stream().filter(n -> built.status().get(n.id()).state() == NodeState.AVAILABLE && n.region() == Region.VAMPIRE).findFirst().orElseThrow();
        String selected = pick.id();

        // the full screen, 2x
        int W = 480, H = 290;
        BufferedImage full = new BufferedImage(W * 2, H * 2, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = canvas(full, 2);
        Palette pal = Palette.GRIMOIRE;
        drawMap(g, new ViewPort(0, 34, W - 176, H - 34 - 20), built, Palette.SPACE, selected, Region.VAMPIRE, false);
        g.setColor(c(0x07080E, 0.9));
        g.fillRect(0, 0, W - 176, 34);
        text(g, "Skill map", 8, 20, 0xE8EAF4, 10, true);
        tabs(g, built, Palette.SPACE, 70, 7, 20, W - 176 - 128 - 16 - 70);
        g.setColor(c(0x090A12, 0.94));
        g.fillRect(W - 176, 0, 176, H);
        g.setColor(c(0x303040, 1));
        g.fillRect(W - 176, 0, 1, H);
        double cx = W - 88;
        int cy = net.ofatech.supernaturalbloodlines.core.skillmap.PanelText.ICON_CENTER_Y;
        disc(g, cx, cy, 24, c(0x10121A, 1));
        ring(g, cx, cy, 22, 24.5, c(lighten(Palette.tint(Region.VAMPIRE), 0.3), 1));
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(icon(pick), (int) cx - 16, cy - 16, 32, 32, null);
        panelText(g, W - 166, cy + 32, 156, Palette.SPACE, pick, Palette.tint(Region.VAMPIRE));
        g.setColor(c(0xE8C55A, 1));
        g.fillRect(W - 166, H - 40, 156, 22);
        text(g, "UNLOCK", W - 106, H - 25, 0xFFFFFF, 9, true);
        g.dispose();
        ImageIO.write(full, "png", out.resolve("preview.png").toFile());

        // the same header on a wide screen (names fit): 900 GUI px, only the header strip
        BufferedImage wide = new BufferedImage(724 * 2, 34 * 2, BufferedImage.TYPE_INT_ARGB);
        g = canvas(wide, 2);
        g.setColor(c(0x07080E, 1));
        g.fillRect(0, 0, 724, 34);
        text(g, "Skill map", 8, 20, 0xE8EAF4, 10, true);
        tabs(g, built, Palette.SPACE, 70, 7, 20, 900 - 176 - 128 - 16 - 70);
        g.dispose();
        ImageIO.write(wide, "png", out.resolve("header-wide.png").toFile());

        // the Grimoire: an open book, parchment left page with the details, the map in the right page
        BufferedImage book = new BufferedImage(496 * 2, 300 * 2, BufferedImage.TYPE_INT_ARGB);
        g = canvas(book, 2);
        g.setColor(c(0x1A1008, 1));
        g.fillRect(0, 0, 496, 300);
        g.setColor(c(0x5A2A1A, 1));
        g.fillRoundRect(6, 6, 452, 288, 8, 8);
        g.setColor(c(0xE6D5AE, 1));
        g.fillRect(12, 12, 222, 276);
        g.fillRect(242, 12, 216, 276);
        text(g, "Skills", 20, 34, 0x3A2A18, 14, true);
        text(g, "Chapter: Vampire", 20, 46, 0x7A6648, 8, false);
        text(g, "Skill map", 20, 62, 0x8A1C20, 8, false);
        g.setColor(c(0x8A1C20, 1));
        g.fillRect(20, 64, 36, 1);
        text(g, "Slots", 66, 62, 0x7A6648, 8, false);
        text(g, "Mastery", 96, 62, 0x7A6648, 8, false);
        panelText(g, 20, 86, 200, Palette.GRIMOIRE, pick, Palette.tint(Region.VAMPIRE));
        text(g, "Needs: Vampire Fledgling", 20, 140, 0x7A6648, 8, false);
        g.setColor(c(0x8A1C20, 1));
        g.fillRoundRect(20, 154, 200, 16, 4, 4);
        text(g, "Unlock", 106, 165, 0xFFFFFF, 8, true);
        g.setColor(c(0xD8C49A, 1));
        g.fillRoundRect(20, 174, 200, 16, 4, 4);
        g.setColor(c(0x8A6A3A, 1));
        g.drawRoundRect(20, 174, 200, 16, 4, 4);
        text(g, "Full screen", 98, 185, 0x3A2A18, 8, false);        drawMap(g, new ViewPort(249, 25, 202, 240), built, Palette.GRIMOIRE, selected, Region.VAMPIRE, true);
        g.dispose();
        ImageIO.write(book, "png", out.resolve("embedded-grimoire.png").toFile());

        // the Blood Moon: the map across the content area under the pills, details in the floating bar
        BufferedImage moon = new BufferedImage(480 * 2, 290 * 2, BufferedImage.TYPE_INT_ARGB);
        g = canvas(moon, 2);
        g.setPaint(new java.awt.GradientPaint(0, 0, new Color(0x2A0B14), 0, 290, new Color(0x07040A)));
        g.fillRect(0, 0, 480, 290);
        for (int i = 0; i < 8; i++) {
            disc(g, 17, 46 + i * 28, 11, c(i == 3 ? 0xE2493F : 0x2A0B12, 1));
            ring(g, 17, 46 + i * 28, 10, 11, c(0x6A2A36, 1));
        }
        text(g, "Skills", 46, 22, 0xF0E0E0, 14, true);
        text(g, "Vampire", 46, 33, 0xC9A0A8, 8, false);
        String[] tabs = {"Skill map", "Slots", "Mastery"};
        int px = 150;
        for (int i = 0; i < 3; i++) {
            g.setColor(c(i == 0 ? 0xFFD36B : 0x2A0B12, 1));
            g.fillRoundRect(px, 40, 56, 14, 7, 7);
            text(g, tabs[i], px + 8, 50, i == 0 ? 0x1A0A10 : 0xF0E0E0, 8, false);
            px += 60;
        }
        drawMap(g, new ViewPort(44, 58, 424, 170), built, Palette.BLOOD_MOON, selected, Region.VAMPIRE, true);
        g.setColor(c(0x140810, 0.95));
        g.fillRoundRect(52, 238, 408, 38, 6, 6);
        text(g, pick.title(), 62, 252, 0xFFF1EA, 9, true);
        text(g, "Passive \u00b7 Vampirism \u00b7 AVAILABLE \u00b7 Costs 1 Vampire points \u00b7 You have 6", 62, 266, 0xC9A0A8, 7, false);
        g.setColor(c(0xFFD36B, 1));
        g.fillRoundRect(340, 246, 50, 18, 6, 6);
        g.fillRoundRect(396, 246, 56, 18, 6, 6);
        text(g, "Unlock", 352, 258, 0x1A0A10, 8, true);
        text(g, "Full screen", 402, 258, 0x1A0A10, 8, false);
        g.dispose();
        ImageIO.write(moon, "png", out.resolve("embedded-bloodmoon.png").toFile());

        // Tensura's status window: the map in the stage, the info pane on the right
        BufferedImage ten = new BufferedImage(480 * 2, 290 * 2, BufferedImage.TYPE_INT_ARGB);
        g = canvas(ten, 2);
        g.setColor(c(0x0D2035, 1));
        g.fillRect(0, 0, 480, 290);
        text(g, "\u300a Status \u00b7 Skills \u300b", 12, 15, 0x3FD0D6, 11, true);
        for (int i = 0; i < 9; i++) {
            g.setColor(c(i == 3 ? 0x17374E : 0x12293F, 1));
            g.fillRect(8, 26 + i * 20, 70, 17);
            text(g, new String[] {"Home", "Path", "Quests", "Skills", "Bloodline", "Group", "Guide", "Settings", "Loadout"}[i], 14, 38 + i * 20, 0xE6F3FB, 8, false);
        }
        String[] tabs2 = {"Skill map", "Slots", "Mastery"};
        px = 130;
        for (int i = 0; i < 3; i++) {
            g.setColor(c(i == 0 ? 0x3FD0D6 : 0x12293F, 1));
            g.fillRoundRect(px, 24, 56, 14, 4, 4);
            text(g, tabs2[i], px + 8, 34, i == 0 ? 0x07131F : 0xE6F3FB, 8, false);
            px += 60;
        }
        drawMap(g, new ViewPort(84, 42, 232, 236), built, Palette.TENSURA, selected, Region.VAMPIRE, true);
        g.setColor(c(0x12293F, 1));
        g.fillRect(322, 24, 150, 256);
        g.setColor(c(0x2A5370, 1));
        g.drawRect(322, 24, 150, 256);
        text(g, "INFO", 330, 36, 0x3FD0D6, 8, true);
        disc(g, 397, 66, 18, c(0x10121A, 1));
        ring(g, 397, 66, 16, 18.5, c(lighten(Palette.tint(Region.VAMPIRE), 0.3), 1));
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(icon(pick), 383, 52, 28, 28, null);
        panelText(g, 330, 102, 136, Palette.TENSURA, pick, Palette.tint(Region.VAMPIRE));
        g.setColor(c(0xE8B33A, 1));
        g.fillRect(330, 232, 134, 18);
        text(g, "Unlock", 376, 244, 0x07131F, 8, true);
        g.setColor(c(0x2A5370, 1));
        g.fillRect(330, 254, 134, 18);
        text(g, "Full screen", 372, 266, 0xE6F3FB, 8, false);
        g.dispose();
        ImageIO.write(ten, "png", out.resolve("embedded-tensura.png").toFile());
        System.out.println("skill map preview: " + built.graph().nodes().size() + " nodes, " + fallbacks + " without their own picture, written to " + out);
    }
}
