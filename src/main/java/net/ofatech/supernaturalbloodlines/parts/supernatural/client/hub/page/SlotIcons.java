package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.ofatech.supernaturalbloodlines.core.appearance.Slot;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.client.KitDraw;

/**
 * The gallery's slot tabs as 12 x 12 pixel icons of ours, in three greys (outline, body, highlight) that take the theme's tint (the outline darker, the highlight lighter): a chunky dark outline round a lit
 * shape, as Cobblemon's menu icons are drawn. {@code #} outline, {@code o} body, {@code +} highlight, anything else clear.
 */
final class SlotIcons {
    static final int SIZE = 12;
    private static final Map<Slot, String[]> ICONS = new EnumMap<>(Slot.class);

    static {
        put(Slot.BODY, "....####....", "...#++oo#...", "...#+ooo#...", "....#oo#....", "..########..", ".#+oooooo#..", "#+#oooooo#o#", "#o#oooooo#o#", "###oooooo###", "...#oo#oo#..", "...#oo#oo#..", "...###.###..");
        put(Slot.HAIR, "...######...", "..#++++oo#..", ".#++oooooo#.", "#+oooooooo#.", "#+o#####oo#.", "#o#.....#o#.", "#o#.....#o#.", "#o#.....#o#.", "#o#.....#oo#", "#o#......#o#", "##........##", "............");
        put(Slot.HORNS, "#..........#", "#+#......#o#", ".#+#....#o#.", ".#+o#..#oo#.", "..#oo##oo#..", "..#oooooo#..", "...#oooo#...", "..#oooooo#..", "..#oooooo#..", "..#oooooo#..", "...######...", "............");
        put(Slot.HEAD, "............", "#...#..#...#", "##.#+##o#.##", "#+##+oo+##o#", "#++oooooooo#", "#+oooooooo##", "############", "#oo#oooo#oo#", "############", "............", "............", "............");
        put(Slot.EARS, "#..........#", "##........##", "#+#......#o#", "#+o#....#oo#", "#+o#....#oo#", ".#oo####oo#.", ".#oooooooo#.", ".#oo#oo#oo#.", ".#oooooooo#.", "..#oooooo#..", "...######...", "............");
        put(Slot.EYES, "............", "............", "...######...", "..#++oooo#..", ".#+o####oo#.", "#+o#++oo#oo#", "#oo#o##o#oo#", ".#oo####oo#.", "..#oooooo#..", "...######...", "............", "............");
        put(Slot.MOUTH, "............", "............", "............", "############", "#+oooooooo+#", "##o#o##o#o##", "#.#.#..#.#.#", "##o#o##o#o##", "#oooooooooo#", "############", "............", "............");
        put(Slot.SKIN, "....####....", "..##+oo+##..", ".#+o#oo#oo#.", ".#o#oooo#o#.", "#+#oo##oo#o#", "#o#o#oo#o#o#", "#o#o#oo#o#o#", "#+#oo##oo#o#", ".#o#oooo#o#.", ".#oo#oo#oo#.", "..##oooo##..", "....####....");
        put(Slot.WINGS, "............", "#####..#####", "#++oo##oo++#", "#+oooooooo+#", ".#oo#oo#oo#.", ".#o#.##.#o#.", ".#o#....#o#.", "..#o#..#o#..", "..#o#..#o#..", "...##..##...", "............", "............");
        put(Slot.TAIL, "........###.", ".......#++o#", ".......#+o#.", "......#oo#..", ".....#oo#...", "....#oo#....", "...#oo#.....", "..#oo#......", ".#o+o#......", "#oo#oo#.....", "#o#..##.....", "###.........");
        put(Slot.AURA, ".....##.....", "..#..++..#..", "...#.oo.#...", "##..#++#..##", "#+o#+oo+#o+#", ".##+oooo+##.", ".##+oooo+##.", "#+o#+oo+#o+#", "##..#++#..##", "...#.oo.#...", "..#..++..#..", ".....##.....");
        put(Slot.LOWER, ".##########.", ".#++oooooo#.", ".#+oooooo##.", ".#oooooo##..", "..#oooo##...", "..#ooo##....", "...#oo#.....", "...#ooo#....", "....#ooo#...", ".....#oo#...", "......#o#...", ".......##...");
        put(Slot.MARKS, "....####....", "..##+oo+##..", ".#++#oo#oo#.", ".#+#oooo#o#.", "#+#o#oo#o#o#", "#o#oo##oo#o#", "#o#oo##oo#o#", "#o#o#oo#o#o#", ".#o#oooo#o#.", ".#oo#oo#oo#.", "..##oooo##..", "....####....");
        put(Slot.CLAWS, "............", "#...#...#...", "##..##..##..", "#+#.#+#.#+#.", "#+o##+o##+o#", ".#oo#oo#oo#.", ".#oooooooo#.", ".#oooooooo#.", ".#oooooooo#.", "..#oooooo#..", "...######...", "............");
        put(Slot.SPINES, "............", "...#...#....", "..#+#.#+#...", "..#o##+o#.#.", ".#oo#oo#o#+#", ".#oo#oo#oo#.", "#ooooooooo#.", "############", "#oooooooooo#", "############", "............", "............");
        put(Slot.SCALES, "............", "..###..###..", ".#++o##++o#.", "#+oooo#oooo#", "#oo###oo###.", ".##++o##++o#", "#+oooo#oooo#", "#oo###oo###.", ".##oo##oo##.", "...##..##...", "............", "............");
        put(Slot.UNDERSIDE, "............", "....####....", "..##oooo##..", ".#oooooooo#.", "#oo######oo#", "#o#++++++#o#", "#o########o#", "#o#++++++#o#", "#oo######oo#", ".#oooooooo#.", "..########..", "............");
        put(Slot.MEMBRANE, "#...........", "##..........", "#+#.........", "#+o##.......", "#+o#o##.....", "#oo#oo#o##..", "#oo#oo#oo+#.", "#oo#oo#ooo#.", "#oo#oo#oo#..", "#oo#oo###...", "#o####......", "##..........");
    }

    private static void put(Slot slot, String... rows) {
        ICONS.put(slot, rows);
    }

    private SlotIcons() {
    }

    /** The rows of a slot's icon, top first; every slot has one. */
    static List<String> rows(Slot slot) {
        return List.of(ICONS.getOrDefault(slot, ICONS.get(Slot.BODY)));
    }

    /** The slot's icon at {@code x, y}, one pixel per GUI pixel, its three greys times {@code tint} (whose alpha is kept). */
    static void draw(GuiGraphics g, Slot slot, int x, int y, int tint) {
        int alpha = tint >>> 24 == 0 ? 0xFF000000 : tint & 0xFF000000;
        int outline = alpha | shade(tint, 50);
        int body = alpha | (tint & 0xFFFFFF);
        int light = alpha | lighten(tint, 45);
        List<String> rows = rows(slot);
        KitDraw.batch(g, () -> {
            for (int r = 0; r < rows.size(); r++) {
                String row = rows.get(r);
                for (int c = 0; c < row.length(); c++) {
                    int colour = switch (row.charAt(c)) {
                        case '#' -> outline;
                        case 'o' -> body;
                        case '+' -> light;
                        default -> 0;
                    };
                    if (colour != 0) {
                        g.fill(x + c, y + r, x + c + 1, y + r + 1, colour);
                    }
                }
            }
        });
    }

    /** {@code rgb} moved {@code percent} of the way to white: the highlight reads on a dark ink and on a light one. */
    static int lighten(int rgb, int percent) {
        int out = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            int ch = rgb >> shift & 0xFF;
            out |= (ch + (255 - ch) * percent / 100) << shift;
        }
        return out;
    }

    /** {@code rgb} at {@code percent} of its brightness. */
    static int shade(int rgb, int percent) {
        int out = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            out |= ((rgb >> shift & 0xFF) * percent / 100) << shift;
        }
        return out;
    }
}
