"""Draws the placeholder art for the hunter's Phoenix items (R820 to R826): textures/item/phoenix_sword.png, phoenix_stone.png, phoenix_soul.png,
herb_paste.png and the effect icons textures/mob_effect/phoenix_scar.png (the X) and haunted.png (a pale wisp).

Run from the repository root: python tools/art/hunter_phoenix_placeholder.py. Placeholder art for the owner's approval; standard library only.
"""
import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from _png import write_png  # noqa: E402

ITEMS = Path("src/main/resources/assets/supernaturalbloodlines/textures/item")
EFFECTS = Path("src/main/resources/assets/supernaturalbloodlines/textures/mob_effect")
CLEAR = (0, 0, 0, 0)


def canvas(size):
    return [[CLEAR] * size for _ in range(size)]


def put(c, x, y, colour):
    if 0 <= y < len(c) and 0 <= x < len(c[0]):
        c[y][x] = colour


def save(path, c):
    write_png(path, len(c[0]), len(c), lambda x, y: c[y][x])


def sword():
    c = canvas(16)
    steel, edge, dark, gold, ember = (176, 184, 196, 255), (222, 228, 238, 255), (88, 94, 108, 255), (200, 160, 60, 255), (214, 52, 36, 255)
    for i in range(10):  # the blade climbs from the guard to the tip, two wide
        put(c, 5 + i, 10 - i, steel)
        put(c, 6 + i, 10 - i, edge)
        put(c, 5 + i, 11 - i, dark)
    for dx, dy in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)):  # the guard
        put(c, 4 + dx, 11 + dy, gold)
    put(c, 2, 13, gold)
    put(c, 3, 12, (120, 76, 44, 255))  # the grip
    put(c, 1, 14, ember)  # the stone in the pommel
    put(c, 2, 14, ember)
    put(c, 1, 15, (140, 24, 20, 255))
    put(c, 2, 15, (140, 24, 20, 255))
    for x, y in ((8, 7), (9, 6), (8, 6), (9, 7)):  # the X that is cut in the blade
        put(c, x, y, (140, 24, 20, 255))
    return c


def stone():
    c = canvas(16)
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            if d < 5.5:
                shade = int(255 - d * 18)
                put(c, x, y, (shade, int(40 + (5.5 - d) * 8), 36, 255))
    put(c, 6, 5, (255, 220, 190, 255))
    put(c, 5, 6, (255, 190, 150, 255))
    return c


def soul():
    c = canvas(16)
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, (y - 8) * 0.8)
            tail = y > 8 and abs(x - 7.5) < (16 - y) * 0.45
            if d < 4.2 or tail:
                alpha = 235 if d < 3 else 150
                put(c, x, y, (214, 224, 255, alpha))
    put(c, 6, 6, (40, 40, 80, 255))
    put(c, 9, 6, (40, 40, 80, 255))
    return c


def paste():
    c = canvas(16)
    pot, rim, herb = (150, 104, 60, 255), (196, 148, 96, 255), (84, 140, 56, 255)
    for y in range(8, 14):
        for x in range(4 + (y - 8) // 3, 12 - (y - 8) // 3):
            put(c, x, y, pot)
    for x in range(3, 13):
        put(c, x, 7, rim)
    for y in range(4, 7):
        for x in range(4, 12):
            if (x + y) % 5 != 0:
                put(c, x, y, herb)
    put(c, 7, 3, (120, 180, 80, 255))
    return c


def effect_x():
    c = canvas(18)
    red, deep = (200, 36, 36, 255), (110, 16, 16, 255)
    for i in range(12):
        for a, b in ((3 + i, 3 + i), (14 - i, 3 + i)):
            put(c, a, b, red)
            put(c, a + 1, b, deep)
    return c


def effect_haunted():
    c = canvas(18)
    for y in range(18):
        for x in range(18):
            d = math.hypot(x - 8.5, (y - 8) * 0.85)
            if d < 6.5 or (y > 8 and abs(x - 8.5) < (18 - y) * 0.4):
                put(c, x, y, (200, 205, 250, 210 if d < 4 else 130))
    for x, y in ((6, 6), (11, 6), (6, 7), (11, 7), (8, 11), (9, 11)):
        put(c, x, y, (50, 40, 90, 255))
    return c


if __name__ == "__main__":
    save(ITEMS / "phoenix_sword.png", sword())
    save(ITEMS / "phoenix_stone.png", stone())
    save(ITEMS / "phoenix_soul.png", soul())
    save(ITEMS / "herb_paste.png", paste())
    save(EFFECTS / "phoenix_scar.png", effect_x())
    save(EFFECTS / "haunted.png", effect_haunted())
