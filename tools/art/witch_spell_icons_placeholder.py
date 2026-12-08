"""Draws the placeholder art of the witch spells (R780): the four 9x9 bar orbs (mana and siphon, full and empty) and the 16 px twins of the thirteen spell icons.

Run from the repository root with `py tools/art/witch_spell_icons_placeholder.py`. The 32 px spell icons are shaded in Blockbench (tools/art/blockbench/spells/*.bbmodel,
exported by the render script in the same folder); where those exist this script only makes what is missing. Placeholder art: the owner approves the real one
from a contact sheet.
"""
from pathlib import Path

from PIL import Image

ASSETS = Path("src/main/resources/assets/supernaturalbloodlines/textures/gui")
OUTLINE_DARK = (42, 74, 90, 255)
OUTLINE_LIGHT = (230, 220, 200, 255)
WHITE = (255, 255, 255, 255)

# key -> (disc colour, 7x7 symbol)
ICONS = {
    "incendia": ((200, 72, 24, 255), ["...#...", "..##...", ".###.#.", ".#####.", "#######", ".#####.", "..###.."]),
    "motus": ((90, 130, 200, 255), ["#......", ".##....", "..###..", "...####", "..###..", ".##....", "#......"]),
    "scutum": ((120, 120, 150, 255), ["#######", "#######", "#######", ".#####.", "..###..", "...#...", "......."]),
    "healing": ((70, 170, 90, 255), ["..###..", "..###..", "#######", "#######", "#######", "..###..", "..###.."]),
    "ah_sha_lana": ((120, 40, 130, 255), ["#.....#", ".#...#.", "..#.#..", "...#...", "..#.#..", ".#...#.", "#.....#"]),
    "phasmatos_somnus": ((60, 60, 140, 255), ["#####..", "...#...", "..#....", ".#.....", "#####..", "...###.", "....#.."]),
    "fluctus_inpulsa": ((110, 190, 210, 255), ["#.....#", ".#.#.#.", "..###..", "#######", "..###..", ".#.#.#.", "#.....#"]),
    "bulla": ((120, 200, 230, 255), [".#####.", "#.....#", "#.....#", "#.....#", "#.....#", "#.....#", ".#####."]),
    "stone_cannon": ((130, 110, 90, 255), ["..###..", ".#####.", "#######", "#######", "#######", ".#####.", "..###.."]),
    "quagmire": ((100, 80, 50, 255), ["......." , ".#.#.#.", "#######", ".#####.", "#######", ".#####.", "......."]),
    "deep_mist": ((150, 160, 170, 255), [".##.##.", "#######", "#######", ".#####.", "#######", "#######", ".##.##."]),
    "lightning": ((230, 200, 40, 255), ["...###.", "..###..", ".###...", "#######", "...###.", "..##...", ".#....."]),
    "vados": ((220, 90, 30, 255), ["#..#..#", ".#.#.#.", "..###..", "#######", "..###..", ".#.#.#.", "#..#..#"]),
    # the second set (R878 to R882): placeholders until the owner approves the art; the Tribum disc reuses the dome of Bulla
    "phasmatos_tribum": ((110, 120, 220, 255), [".#####.", "#.....#", "#.###.#", "#.#.#.#", "#.###.#", "#.....#", ".#####."]),
    "pain_infliction": ((170, 30, 60, 255), ["#.....#", ".#.#.#.", "..###..", "#######", "..###..", ".#.#.#.", "#.....#"]),
    "ostende_mihi": ((90, 170, 160, 255), ["..###..", ".#...#.", "#.###.#", "#.#.#.#", "#.###.#", ".#...#.", "..###.."]),
    "revelio_lunaris": ((200, 190, 140, 255), ["..###..", ".##....", "##.....", "##.....", "##.....", ".##....", "..###.."]),
    "desiccation": ((120, 100, 90, 255), ["#######", ".#...#.", "..#.#..", "...#...", "..#.#..", ".#...#.", "#######"]),
    "link_magic": ((150, 90, 190, 255), [".##.##.", "#..#..#", "#..#..#", ".#####.", "#..#..#", "#..#..#", ".##.##."]),
}

TARGETS = {
    "hud/{}.png": 16,
    "sprites/icons/16/{}.png": 16,
    "sprites/icons/32/{}.png": 32,
    "sprites/icons/hud/{}.png": 16,
}

ORB = ["..#####..", ".#######.", "#########", "#########", "#########", "#########", "#########", ".#######.", "..#####.."]
ORBS = {
    "mana_full": (30, 100, 230, 255), "mana_empty": (20, 30, 60, 255),
    "siphon_full": (150, 40, 200, 255), "siphon_empty": (40, 20, 60, 255),
}


def disc(color, symbol, outline) -> Image.Image:
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            d2 = (x - 7.5) ** 2 + (y - 7.5) ** 2
            if d2 <= 7.2 ** 2:
                img.putpixel((x, y), outline if d2 > 6.0 ** 2 else color)
    for y, row in enumerate(symbol):
        for x, cell in enumerate(row):
            if cell == "#":
                img.putpixel((x + 4, y + 4), WHITE)
    return img


def write(pattern, name, size, color, symbol):
    target = ASSETS / pattern.format(name)
    # a shaded 32 px icon from Blockbench is never overwritten
    if size == 32 and target.exists():
        return
    target.parent.mkdir(parents=True, exist_ok=True)
    img = disc(color, symbol, OUTLINE_LIGHT if "icons/hud/" in pattern else OUTLINE_DARK)
    (img if size == 16 else img.resize((size, size), Image.NEAREST)).save(target)
    print("wrote", target)


for i, (key, (color, symbol)) in enumerate(ICONS.items(), start=1):
    for pattern, size in TARGETS.items():
        write(pattern, "spell_" + key, size, color, symbol)
    # the skill node's own two kit sizes (the skill map and the hub), the same picture; the ancient spell and Link magic have no node
    for pattern in ("sprites/icons/16/{}.png", "sprites/icons/32/{}.png") if i <= 17 else ():
        write(pattern, "s-spl-%d" % i, 16 if "/16/" in pattern else 32, color, symbol)

for name, color in ORBS.items():
    img = Image.new("RGBA", (9, 9), (0, 0, 0, 0))
    for y, row in enumerate(ORB):
        for x, cell in enumerate(row):
            if cell == "#":
                shade = 1.25 if (x + y) < 6 and "full" in name else (0.8 if (x + y) > 11 else 1.0)
                img.putpixel((x, y), tuple(min(255, int(c * shade)) for c in color[:3]) + (255,))
    path = ASSETS / "hud" / (name + ".png")
    img.save(path)
    print("wrote", path)
