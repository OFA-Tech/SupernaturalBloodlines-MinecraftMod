package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.ofatech.supernaturalbloodlines.core.appearance.Slot;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.client.KitDraw;

/**
 * The gallery's slot tabs as 12 x 12 pixel icons of ours, in three greys (outline, body, highlight) and an accent that take the slot's own colour (owner 2026-12-13: ivory
 * horns, red wings, an eye with a blue iris, brown hair): a chunky dark outline round a lit shape, as Cobblemon's menu icons are drawn. A locked slot takes a faded grey
 * instead. {@code #} outline, {@code o} body, {@code +} highlight, {@code *} accent, anything else clear.
 */
final class SlotIcons {
    static final int SIZE = 12;
    private static final Map<Slot, String[]> ICONS = new EnumMap<>(Slot.class);
    /** Each slot's colour (0xrrggbb) and, for the {@code *} pixels, its accent. */
    private static final Map<Slot, int[]> COLOURS = new EnumMap<>(Slot.class);
    private static final int LOCKED = 0x66A0A0A0;

    static {
        colour(Slot.BODY, 0xD8A07A, 0x5A7FB8);
        colour(Slot.HAIR, 0x8A5A32, 0x8A5A32);
        colour(Slot.HORNS, 0xE8DCC0, 0xE8DCC0);
        colour(Slot.HEAD, 0xE0B040, 0xD8323C);
        colour(Slot.EARS, 0xE0A090, 0xE0A090);
        colour(Slot.EYES, 0xF2F0EA, 0x3A8FD8);
        colour(Slot.MOUTH, 0xC8505A, 0xF4F0E4);
        colour(Slot.SKIN, 0x7FA86A, 0x7FA86A);
        colour(Slot.WINGS, 0xB03A3A, 0xB03A3A);
        colour(Slot.TAIL, 0xD07A3A, 0xF4EEE4);
        colour(Slot.AURA, 0x9A6AE0, 0x9A6AE0);
        colour(Slot.LOWER, 0x4A9A8A, 0x4A9A8A);
        colour(Slot.MARKS, 0xD04060, 0xD04060);
        colour(Slot.CLAWS, 0xC8C8D0, 0xC8C8D0);
        colour(Slot.SPINES, 0x7A9AB8, 0x7A9AB8);
        colour(Slot.SCALES, 0x4A7FC0, 0x4A7FC0);
        colour(Slot.UNDERSIDE, 0xD8E4EC, 0xD8E4EC);
        colour(Slot.MEMBRANE, 0x67A9D6, 0x67A9D6);
    }

    private static void colour(Slot slot, int rgb, int accent) {
        COLOURS.put(slot, new int[] {rgb, accent});
    }

    static {
        put(Slot.BODY, "....####....", "...#++oo#...", "...#+ooo#...", "....#oo#....", "..########..", ".#+******#..", "#+#******#o#", "#o#******#o#", "###******###", "...#oo#oo#..", "...#oo#oo#..", "...###.###..");
        put(Slot.HAIR, "...######...", "..#++++oo#..", ".#++oooooo#.", "#+oooooooo#.", "#+o#####oo#.", "#o#.....#o#.", "#o#.....#o#.", "#o#.....#o#.", "#o#.....#oo#", "#o#......#o#", "##........##", "............");
        put(Slot.HORNS, "#..........#", "#+#......#o#", ".#+#....#o#.", ".#+o#..#oo#.", "..#oo##oo#..", "..#oooooo#..", "...#oooo#...", "..#oooooo#..", "..#oooooo#..", "..#oooooo#..", "...######...", "............");
        put(Slot.HEAD, "............", "#...#..#...#", "##.#+##o#.##", "#+##+oo+##o#", "#++oooooooo#", "#+oooooooo##", "############", "#*o#o**o#o*#", "############", "............", "............", "............");
        put(Slot.EARS, "#..........#", "##........##", "#+#......#o#", "#+o#....#oo#", "#+o#....#oo#", ".#oo####oo#.", ".#oooooooo#.", ".#oo#oo#oo#.", ".#oooooooo#.", "..#oooooo#..", "...######...", "............");
        put(Slot.EYES, "............", "............", "...######...", "..#++oooo#..", ".#+o####oo#.", "#+o#+***#oo#", "#oo#*##*#oo#", ".#oo####oo#.", "..#oooooo#..", "...######...", "............", "............");
        put(Slot.MOUTH, "............", "............", "............", "############", "#+oooooooo+#", "##*#*##*#*##", "#.#.#..#.#.#", "##*#*##*#*##", "#oooooooooo#", "############", "............", "............");
        put(Slot.SKIN, "....####....", "..##+oo+##..", ".#+o#oo#oo#.", ".#o#oooo#o#.", "#+#oo##oo#o#", "#o#o#oo#o#o#", "#o#o#oo#o#o#", "#+#oo##oo#o#", ".#o#oooo#o#.", ".#oo#oo#oo#.", "..##oooo##..", "....####....");
        put(Slot.WINGS, "............", "#####..#####", "#++oo##oo++#", "#+oooooooo+#", ".#oo#oo#oo#.", ".#o#.##.#o#.", ".#o#....#o#.", "..#o#..#o#..", "..#o#..#o#..", "...##..##...", "............", "............");
        put(Slot.TAIL, "........###.", ".......#+**#", ".......#**#.", "......#oo#..", ".....#oo#...", "....#oo#....", "...#oo#.....", "..#oo#......", ".#o+o#......", "#oo#oo#.....", "#o#..##.....", "###.........");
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
        return List.of(ICONS.getOrDefault(slot.base(), ICONS.get(Slot.BODY)));
    }

    /** The slot's own colour (0xrrggbb), the body of its icon. */
    static int colour(Slot slot) {
        return COLOURS.get(slot.base())[0];
    }

    /** The colour of the slot's {@code *} pixels (an eye's iris, a crown's gems). */
    static int accent(Slot slot) {
        return COLOURS.get(slot.base())[1];
    }

    /**
     * The four ARGB colours the icon is drawn in: outline, body, highlight and accent, the greys of the ramp times the slot's colour; a locked slot's are the same greys
     * of a faded grey, with no colour.
     */
    static int[] palette(Slot slot, boolean locked) {
        int tint = locked ? LOCKED & 0xFFFFFF : colour(slot);
        int alpha = locked ? LOCKED & 0xFF000000 : 0xFF000000;
        int accent = locked ? tint : accent(slot);
        return new int[] {alpha | shade(tint, 30), alpha | tint, alpha | lighten(tint, 45), alpha | (accent == tint ? lighten(tint, 20) : accent)};
    }

    /** The slot's icon at {@code x, y}, one pixel per GUI pixel, in its colours ({@link #palette}). */
    static void draw(GuiGraphics g, Slot slot, int x, int y, boolean locked) {
        int[] p = palette(slot, locked);
        List<String> rows = rows(slot);
        KitDraw.batch(g, () -> {
            for (int r = 0; r < rows.size(); r++) {
                String row = rows.get(r);
                for (int c = 0; c < row.length(); c++) {
                    int colour = switch (row.charAt(c)) {
                        case '#' -> p[0];
                        case 'o' -> p[1];
                        case '+' -> p[2];
                        case '*' -> p[3];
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
