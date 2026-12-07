"""Draws the placeholder icon of the Tensura race ability (Tensura gives race abilities no icon): a violet disc with a white figure and its aura,
at the four paths every action icon has (textures/gui/hud, sprites/icons/16, sprites/icons/32 and the light-outlined twin in sprites/icons/hud).

Run from the repository root with `py tools/art/race_ability_icon_placeholder.py`. Placeholder art for owner approval.
"""
from pathlib import Path

from PIL import Image

ASSETS = Path("src/main/resources/assets/supernaturalbloodlines/textures/gui")
OUTLINE_DARK = (42, 74, 90, 255)
OUTLINE_LIGHT = (230, 220, 200, 255)
WHITE = (255, 255, 255, 255)
GOLD = (255, 214, 102, 255)
DISC = (112, 64, 168, 255)

# '#' white figure, '+' gold aura spark
SYMBOL = ["+..#..+", "..###..", "+#####+", "..###..", "..#.#..", "+#...#+", "......."]

TARGETS = {
    "hud/{}.png": 16,
    "sprites/icons/16/{}.png": 16,
    "sprites/icons/32/{}.png": 32,
    "sprites/icons/hud/{}.png": 16,
}


def draw(outline) -> Image.Image:
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            d2 = (x - 7.5) ** 2 + (y - 7.5) ** 2
            if d2 <= 7.2 ** 2:
                img.putpixel((x, y), outline if d2 > 6.0 ** 2 else DISC)
    for y, row in enumerate(SYMBOL):
        for x, cell in enumerate(row):
            if cell in "#+":
                img.putpixel((x + 4, y + 5), WHITE if cell == "#" else GOLD)
    return img


for pattern, size in TARGETS.items():
    target = ASSETS / pattern.format("race_ability")
    target.parent.mkdir(parents=True, exist_ok=True)
    img = draw(OUTLINE_LIGHT if "icons/hud/" in pattern else OUTLINE_DARK)
    (img if size == 16 else img.resize((size, size), Image.NEAREST)).save(target)
    print("wrote", target)
