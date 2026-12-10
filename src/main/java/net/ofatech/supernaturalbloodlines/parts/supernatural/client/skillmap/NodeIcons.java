package net.ofatech.supernaturalbloodlines.parts.supernatural.client.skillmap;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;
import java.io.InputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.ofatech.supernaturalbloodlines.core.skillmap.MapIcons;
import net.ofatech.supernaturalbloodlines.core.skillmap.MapNode;
import net.ofatech.supernaturalbloodlines.core.skillmap.NodeIds;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.client.KitDraw;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/**
 * The picture of a node (R532): Vampirism's and Werewolves' skills show the mod's own skill or action icon ({@link MapIcons}, the way Vampirism's own screen finds it),
 * ours show the hub's skill sprite. A skill whose picture does not exist draws the "unknown" rune (never a blank disc) and is logged once.
 */
final class NodeIcons {
    private static final Logger LOG = LogUtils.getLogger();
    private record Tex(ResourceLocation id, int w, int h) {
    }

    private static final Tex NONE = new Tex(ResourceLocation.withDefaultNamespace("missing"), 0, 0);
    private static final Map<String, Tex> CACHE = new HashMap<>();
    private static final Set<String> LOGGED = new HashSet<>();

    private NodeIcons() {
    }

    @Nullable
    private static Tex texture(MapNode n) {
        Tex t = CACHE.computeIfAbsent(n.id(), id -> find(n));
        return t == NONE ? null : t;
    }

    private static Tex find(MapNode n) {
        var mgr = Minecraft.getInstance().getResourceManager();
        String skill = NodeIds.skillOf(n.id());
        MapIcons.Ref ref = MapIcons.resolve(n.source(), skill, n.actionId(), r -> r.ours() || mgr.getResource(ResourceLocation.fromNamespaceAndPath(r.namespace(), r.path())).isPresent());
        if (ref == null || ref.ours()) {
            if (ref == null && LOGGED.add(n.id())) {
                LOG.warn("Skill map: {} has no picture, drawing the unknown rune", skill);
            }
            return NONE;
        }
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(ref.namespace(), ref.path());
        try (InputStream in = mgr.getResource(id).orElseThrow().open(); NativeImage img = NativeImage.read(in)) {
            return new Tex(id, img.getWidth(), img.getHeight());
        } catch (Exception e) {
            if (LOGGED.add(n.id())) {
                LOG.warn("Skill map: the picture of {} could not be read, drawing the unknown rune", skill, e);
            }
            return NONE;
        }
    }

    /** One log line at the first build: how many nodes would draw the unknown rune. */
    static void report(List<MapNode> nodes) {
        int missing = 0;
        for (MapNode n : nodes) {
            if (n.source() != MapNode.Source.SUPERNATURAL && texture(n) == null) {
                missing++;
            }
        }
        LOG.info("Skill map: {} nodes, {} of the other mods' skills without a picture of their own", nodes.size(), missing);
    }

    /** Draws the node's picture in a square of {@code size} pixels centred on ({@code cx}, {@code cy}), at {@code alpha}. */
    static void draw(GuiGraphics g, MapNode n, float cx, float cy, int size, float alpha) {
        int x = Math.round(cx - size / 2f), y = Math.round(cy - size / 2f);
        int a = Math.max(1, Math.min(255, Math.round(alpha * 255))) << 24 | 0xFFFFFF;
        Tex t = n.source() == MapNode.Source.SUPERNATURAL ? null : texture(n);
        if (t == null) {
            // ours, or a skill with no picture: the hub's own sprite for the skill id, which is the unknown rune for an id it does not know
            KitDraw.skillIcon(g, NodeIds.skillOf(n.id()), x, y, size, a);
            return;
        }
        RenderSystem.enableBlend();
        g.setColor(1f, 1f, 1f, alpha);
        g.blit(t.id(), x, y, size, size, 0f, 0f, t.w(), t.h(), t.w(), t.h());
        g.setColor(1f, 1f, 1f, 1f);
        RenderSystem.disableBlend();
    }
}
