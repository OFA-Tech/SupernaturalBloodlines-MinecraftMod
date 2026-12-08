package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Genes;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubScreen;
import net.ofatech.supernaturalbloodlines.parts.supernatural.net.HubSnapshotPayload;
import net.ofatech.supernaturalbloodlines.shared.hub.HubTheme;
import net.ofatech.supernaturalbloodlines.shared.hub.Rect;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.LabelFit;

/** The genes in stoppered vials, as the server lets this client know them (Unknown until discovered). Shared by the three Bloodline pages. */
public final class BloodlineGenes {
    /** The six vials stand in two rows of three. */
    public static final int PER_ROW = 3;
    private static final int ROW = 72;
    private static final int COMPACT_ROW = 29;
    /** The row under the vials that names the witch family and traits (R873, R874). */
    public static final int LINE_ROW = 11;
    public static final int HEIGHT = ROW * rows() + LINE_ROW;

    private BloodlineGenes() {
    }

    /**
     * The family and the traits the owner carries, read from the owner's own synced state (the line rides in the bloodline sync, not in the hub snapshot), or
     * null when the line was never rolled (an older save, or a client that was told nothing).
     */
    static Component lineText(BloodlineState view) {
        if (Genes.WITCH_LINE.stream().allMatch(g -> Genes.ofClient(view, g) == Genes.Knowledge.UNKNOWN)) {
            return null;
        }
        Component family = Genes.FAMILIES.stream().filter(g -> Genes.ofClient(view, g) == Genes.Knowledge.TRUE).findFirst()
                .map(g -> (Component) Component.translatable(LinePageSupport.KEY + "gene." + g)).orElse(Component.translatable(LinePageSupport.KEY + "witch_line.none"));
        List<Component> traits = Genes.TRAITS.stream().filter(g -> Genes.ofClient(view, g) == Genes.Knowledge.TRUE)
                .map(g -> (Component) Component.translatable(LinePageSupport.KEY + "gene." + g)).toList();
        Component text = Component.translatable(LinePageSupport.KEY + "witch_line", family);
        if (!traits.isEmpty()) {
            text = text.copy().append("; ").append(ComponentUtils.formatList(traits, Component.literal(", ")));
        }
        return text;
    }

    private static void lineRow(HubScreen.Frame f, Rect area, int y) {
        var player = net.minecraft.client.Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        BloodlineState view = BloodlineAccess.get(player);
        Component text = lineText(view);
        if (text == null) {
            return;
        }
        HubTheme t = f.theme();
        // the line only acts on a witch, siphoner, heretic or tribrid: the page says "dormant" until the owner is one
        boolean dormant = !view.species().witchType();
        Component shown = dormant ? text.copy().append(Component.translatable(LinePageSupport.KEY + "witch_line.dormant")) : text;
        f.g.drawString(f.font(), LabelFit.cut(shown.getString(), area.w(), f.font()::width), area.x(), y + 1, dormant ? t.muted() : t.ink(), false);
        List<Component> tip = new java.util.ArrayList<>();
        tip.add(shown);
        Genes.WITCH_LINE.stream().filter(g -> Genes.ofClient(view, g) == Genes.Knowledge.TRUE)
                .forEach(g -> tip.add(Component.translatable(LinePageSupport.KEY + "gene." + g + ".effect").withStyle(ChatFormatting.GRAY)));
        if (dormant) {
            tip.add(Component.translatable(LinePageSupport.KEY + "witch_line.dormant_hint").withStyle(ChatFormatting.GRAY));
        }
        f.target("gene:line", new Rect(area.x(), y, area.w(), LINE_ROW), tip, null);
    }

    private static int rows() {
        return (Genes.ALL.size() + PER_ROW - 1) / PER_ROW;
    }

    /** Draws one vial per gene across {@code area} from {@code y}, {@link #PER_ROW} to a row; returns the y under them. */
    public static int draw(HubScreen.Frame f, Rect area, int y0, HubSnapshotPayload snap) {
        HubTheme t = f.theme();
        int n = Genes.ALL.size();
        int step = area.w() / PER_ROW;
        for (int i = 0; i < n; i++) {
            int y = y0 + (i / PER_ROW) * ROW;
            String gene = Genes.ALL.get(i);
            Genes.Knowledge k = snap.genes().getOrDefault(gene, Genes.Knowledge.UNKNOWN);
            int vx = area.x() + step * (i % PER_ROW) + (step - 26) / 2;
            vial(f, vx, y, k, gene);
            Component name = Component.translatable(LinePageSupport.KEY + "gene." + gene);
            Component value = Component.translatable(LinePageSupport.KEY + "gene_value." + k.name().toLowerCase(Locale.ROOT));
            int mid = vx + 13;
            String shown = LabelFit.cut(name.getString().replace(" gene", ""), step, f.font()::width);
            f.g.drawString(f.font(), shown, mid - f.font().width(shown) / 2, y + 52, t.ink(), false);
            String v = LabelFit.cut(value.getString(), step, f.font()::width);
            f.g.drawString(f.font(), v, mid - f.font().width(v) / 2, y + 61, k == Genes.Knowledge.TRUE ? t.good() : t.muted(), false);
            f.target("gene:" + gene, new Rect(vx - 4, y, 34, HEIGHT), List.of(name.copy().append(": ").append(value),
                    Component.translatable(LinePageSupport.KEY + "gene_hint").withStyle(ChatFormatting.GRAY)), null);
        }
        lineRow(f, area, y0 + ROW * rows());
        return y0 + HEIGHT + 4;
    }

    /** The genes in two rows of three, each a small vial with its name and value beside it: for a page too short for the tall vials. */
    public static int drawCompact(HubScreen.Frame f, Rect area, int y0, HubSnapshotPayload snap) {
        HubTheme t = f.theme();
        int n = Genes.ALL.size();
        int step = area.w() / PER_ROW;
        for (int i = 0; i < n; i++) {
            int y = y0 + (i / PER_ROW) * COMPACT_ROW;
            String gene = Genes.ALL.get(i);
            Genes.Knowledge k = snap.genes().getOrDefault(gene, Genes.Knowledge.UNKNOWN);
            int vx = area.x() + step * (i % PER_ROW) + 2;
            f.g.fill(vx + 3, y, vx + 7, y + 3, 0xFF7A5238);
            f.g.fill(vx, y + 3, vx + 10, y + 26, t.ink());
            f.g.fill(vx + 1, y + 4, vx + 9, y + 25, t.paper());
            int level = k == Genes.Knowledge.TRUE ? 15 : k == Genes.Knowledge.FALSE ? 5 : 4;
            f.g.fill(vx + 1, y + 25 - level, vx + 9, y + 25, liquid(gene, k));
            Component name = Component.translatable(LinePageSupport.KEY + "gene." + gene);
            Component value = Component.translatable(LinePageSupport.KEY + "gene_value." + k.name().toLowerCase(Locale.ROOT));
            int tx = vx + 15;
            f.g.drawString(f.font(), LabelFit.cut(name.getString().replace(" gene", ""), step - 18, f.font()::width), tx, y + 4, t.ink(), false);
            f.g.drawString(f.font(), LabelFit.cut(value.getString(), step - 18, f.font()::width), tx, y + 14, k == Genes.Knowledge.TRUE ? t.good() : t.muted(), false);
            f.target("gene:" + gene, new Rect(vx - 2, y, step, 27), List.of(name.copy().append(": ").append(value),
                    Component.translatable(LinePageSupport.KEY + "gene_hint").withStyle(ChatFormatting.GRAY)), null);
        }
        lineRow(f, area, y0 + COMPACT_ROW * rows());
        return y0 + COMPACT_ROW * rows() + LINE_ROW;
    }

    /** Pale when not known to be carried; a placeholder colour per gene when it is (gold for the werewolf and the doppelgänger, dark red for the Ripper). */
    static int liquid(String gene, Genes.Knowledge k) {
        if (k != Genes.Knowledge.TRUE) {
            return 0xFFC8BBA0;
        }
        return switch (gene) {
            case Genes.RIPPER -> 0xFF9A2A2A;
            case Genes.WITCH -> 0xFF6A4AA8;
            case Genes.SIPHONER -> 0xFF3E8F7A;
            case Genes.VAMPIRE_LINEAGE -> 0xFF7A1F4A;
            default -> 0xFFB8903A;
        };
    }

    /** A stoppered vial: the cork, a glass body, and a liquid that is full and gold when known, low and pale when not. */
    private static void vial(HubScreen.Frame f, int x, int y, Genes.Knowledge k, String gene) {
        HubTheme t = f.theme();
        f.g.fill(x + 8, y, x + 18, y + 6, 0xFF7A5238);
        f.g.fill(x, y + 6, x + 26, y + 48, t.ink());
        f.g.fill(x + 1, y + 7, x + 25, y + 47, t.paper());
        int level = k == Genes.Knowledge.TRUE ? 34 : k == Genes.Knowledge.FALSE ? 10 : 8;
        f.g.fill(x + 1, y + 47 - level, x + 25, y + 47, liquid(gene, k));
        if (k == Genes.Knowledge.UNKNOWN) {
            f.g.drawString(f.font(), "?", x + 13 - f.font().width("?") / 2, y + 22, t.muted(), false);
        }
    }

    /** "1 of 2 known", for a field already labelled Genes. */
    public static Component count(HubSnapshotPayload snap) {
        long known = Genes.ALL.stream().filter(g -> snap.genes().getOrDefault(g, Genes.Knowledge.UNKNOWN) != Genes.Knowledge.UNKNOWN).count();
        return Component.translatable(LinePageSupport.KEY + "genes_count", known, Genes.ALL.size());
    }

    /** "Genes: 1 of 2 known": the one line a place with no room for vials says. */
    public static Component summary(HubSnapshotPayload snap) {
        long known = Genes.ALL.stream().filter(g -> snap.genes().getOrDefault(g, Genes.Knowledge.UNKNOWN) != Genes.Knowledge.UNKNOWN).count();
        return Component.translatable(LinePageSupport.KEY + "genes_known", known, Genes.ALL.size());
    }

    /** The genes as plain lines, for a place too narrow for vials. */
    public static List<Component> lines(HubSnapshotPayload snap) {
        return Genes.ALL.stream().map(g -> (Component) Component.translatable(LinePageSupport.KEY + "gene." + g).append(": ")
                .append(Component.translatable(LinePageSupport.KEY + "gene_value." + snap.genes().getOrDefault(g, Genes.Knowledge.UNKNOWN).name().toLowerCase(Locale.ROOT)))).toList();
    }
}
