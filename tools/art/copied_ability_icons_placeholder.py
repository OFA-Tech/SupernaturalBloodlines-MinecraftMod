"""Draws the placeholder icons of the ten copied abilities: a coloured disc with a white 7x7 symbol, at the four paths every action icon has
(textures/gui/hud, sprites/icons/16, sprites/icons/32 and the light-outlined twin in sprites/icons/hud).

Run from the repository root with `py tools/art/copied_ability_icons_placeholder.py`. It is placeholder art: the owner approves the real one from a contact
sheet (.superpowers/sdd/2026-12-05-copied-abilities/report.md lists it).
"""
from pathlib import Path

from PIL import Image

ASSETS = Path("src/main/resources/assets/supernaturalbloodlines/textures/gui")
OUTLINE_DARK = (42, 74, 90, 255)
OUTLINE_LIGHT = (230, 220, 200, 255)
WHITE = (255, 255, 255, 255)

# kind -> (disc colour, 7x7 symbol)
ICONS = {
    "fire_bolt": ((200, 72, 24, 255), ["...#...", "..##...", ".###.#.", ".#####.", "#######", ".#####.", "..###.."]),
    "spit": ((92, 150, 60, 255), ["..###..", ".#####.", ".#####.", "..###..", "...#...", "..#.#..", "...#..."]),
    "web_shot": ((120, 120, 130, 255), ["#..#..#", ".#.#.#.", "..###..", "#######", "..###..", ".#.#.#.", "#..#..#"]),
    "venom_sting": ((110, 60, 150, 255), ["...#...", "...#...", "..###..", "..###..", "...#...", "...#...", "...#..."]),
    "acid_touch": ((130, 190, 40, 255), ["...#...", "..###..", ".#####.", ".#####.", ".#####.", "..###..", "......."]),
    "coercion": ((140, 30, 50, 255), ["#.....#", ".#...#.", "..#.#..", "...#...", "..#.#..", ".#...#.", "#.....#"]),
    "flap": ((70, 130, 190, 255), ["#.....#", "##...##", "###.###", ".#####.", "..###..", "...#...", "......."]),
    "leap": ((190, 150, 50, 255), ["....##.", "...###.", "..##...", ".##....", "##.....", "#......", "......."]),
    "blink": ((90, 40, 140, 255), ["...#...", "..###..", ".#.#.#.", "#.....#", ".#.#.#.", "..###..", "...#..."]),
    "flame_aura": ((220, 110, 30, 255), [".#.#.#.", "#.#.#.#", ".#####.", "#######", "#######", ".#####.", "..###.."]),
}

TARGETS = {
    "hud/{}.png": 16,
    "sprites/icons/16/{}.png": 16,
    "sprites/icons/32/{}.png": 32,
    "sprites/icons/hud/{}.png": 16,
}


def draw(disc, symbol, outline) -> Image.Image:
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            d2 = (x - 7.5) ** 2 + (y - 7.5) ** 2
            if d2 <= 7.2 ** 2:
                img.putpixel((x, y), outline if d2 > 6.0 ** 2 else disc)
    for y, row in enumerate(symbol):
        for x, cell in enumerate(row):
            if cell == "#":
                img.putpixel((x + 4, y + 4), WHITE)
    return img


for kind, (disc, symbol) in ICONS.items():
    name = "copied_" + kind
    for pattern, size in TARGETS.items():
        target = ASSETS / pattern.format(name)
        target.parent.mkdir(parents=True, exist_ok=True)
        img = draw(disc, symbol, OUTLINE_LIGHT if "icons/hud/" in pattern else OUTLINE_DARK)
        (img if size == 16 else img.resize((size, size), Image.NEAREST)).save(target)
        print("wrote", target)
