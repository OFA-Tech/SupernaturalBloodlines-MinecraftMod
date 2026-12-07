package net.ofatech.supernaturalbloodlines.parts.supernatural.client.skillmap;

import java.util.EnumMap;
import java.util.Map;
import net.ofatech.supernaturalbloodlines.core.skillmap.Region;

/**
 * The colours the map is drawn in: one palette per theme (the full screen and the hub's embedded map take the same one from the current theme), so the one renderer
 * looks at home in the Grimoire (a dark inset plate inside the page), the Blood Moon and the Tensura status window. Region tints are the same in all: Vampire crimson,
 * Werewolf amber, Hunter steel blue, Supernatural violet (R532).
 */
record Palette(int bg, int bgEdge, int grid, int star, int ink, int muted, int accent, int good, int bad, int panel, int panelEdge, int ringIdle, int lineIdle, int nebula) {
    private static final Map<Region, Integer> TINT = new EnumMap<>(Map.of(Region.VAMPIRE, 0xD6405A, Region.WEREWOLF, 0xE0A64A, Region.HUNTER, 0x5C8FC8, Region.SUPERNATURAL, 0x9A6CE0));

    static int tint(Region r) {
        return TINT.get(r);
    }

    /** The Grimoire: warm ink-black under a gold line, like a plate let into parchment. */
    static final Palette GRIMOIRE = new Palette(0xFF15100C, 0xFF8A6A3A, 0x1A8A6A3A, 0xFFE8D8B0, 0xFFEFE3C6, 0xFFB5A27C, 0xFFE0B65A, 0xFF8FD08A, 0xFFE07A6A, 0xF0140E0A, 0xFF5A4426, 0xFF4A4034, 0xFF6A5C48,
            0x9A6A3A);
    static final Palette BLOOD_MOON = new Palette(0xFF10050A, 0xFF5A1C28, 0x16E2493F, 0xFFFFE6E0, 0xFFF0E0E0, 0xFFC9A0A8, 0xFFFFD36B, 0xFF7FE0A0, 0xFFFF7A7A, 0xF0140810, 0xFF4A1C26, 0xFF50303A,
            0xFF6A4650, 0xE2493F);
    static final Palette TENSURA = new Palette(0xFF07131F, 0xFF2A5370, 0x163FD0D6, 0xFFDDF0FF, 0xFFE6F3FB, 0xFF8FB2C4, 0xFFE8B33A, 0xFF5EE08A, 0xFFE07A7A, 0xF00D2035, 0xFF2A5370, 0xFF2E4A60,
            0xFF4A6A80, 0x3FD0D6);
    /** The full screen when the theme is not one of those: the Infinity Stones tree's own deep space with gold. */
    static final Palette SPACE = new Palette(0xFF05060B, 0xFF303040, 0x180088AA, 0xFFDDE6FF, 0xFFE8EAF4, 0xFF8A90A0, 0xFFE8C55A, 0xFF7FE08A, 0xFFE07A7A, 0xF0090A12, 0xFF303040, 0xFF3A3E4C, 0xFF50566A,
            0x4060C0);

    /** By the theme's kit name ({@code HubTheme.kit()}). */
    static Palette forKit(String kit) {
        return switch (kit == null ? "" : kit) {
            case "bloodmoon" -> BLOOD_MOON;
            case "tensura" -> TENSURA;
            case "grimoire" -> GRIMOIRE;
            default -> SPACE;
        };
    }
}
