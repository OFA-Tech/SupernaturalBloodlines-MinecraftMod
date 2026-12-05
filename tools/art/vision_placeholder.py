"""Draws the placeholder Vision icon (an open eye with a red slit pupil under a crescent lid) at the four paths of give_blood.png.

Run from the repository root with `py tools/art/vision_placeholder.py`. It is placeholder art: the owner approves the real one from a contact sheet
(.superpowers/sdd/2026-12-04-plan-23/report.md lists it).
"""
from pathlib import Path

from PIL import Image

ASSETS = Path("src/main/resources/assets/supernaturalbloodlines/textures/gui")
TARGETS = {
    "hud/vision.png": 16,
    "sprites/icons/16/vision.png": 16,
    "sprites/icons/32/vision.png": 32,
    "sprites/icons/hud/vision.png": 16,
}

# 16x16 pixel map: . clear, k outline, w white of the eye, r iris, p pupil, l lid
ART = [
    "................",
    "................",
    "....llllllll....",
    "..lllkkkkkklll..",
    ".llkkwwwwwwkkll.",
    ".lkwwwwrrwwwwkl.",
    "kkwwwwrrrrwwwwkk",
    "kwwwwwrrpprwwwwk",
    "kwwwwwrrpprwwwwk",
    "kkwwwwrrrrwwwwkk",
    ".lkwwwwrrwwwwkl.",
    ".llkkwwwwwwkkll.",
    "..lllkkkkkklll..",
    "....llllllll....",
    "................",
    "................",
]
OUTLINE_DARK = (42, 74, 90, 255)
OUTLINE_LIGHT = (230, 220, 200, 255)
COLOURS = {
    "w": (236, 232, 224, 255),
    "r": (192, 24, 48, 255),
    "p": (40, 8, 16, 255),
    "l": (120, 96, 150, 255),
}


def draw(size: int, outline) -> Image.Image:
    base = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(ART):
        for x, cell in enumerate(row):
            if cell == "k":
                base.putpixel((x, y), outline)
            elif cell in COLOURS:
                base.putpixel((x, y), COLOURS[cell])
    return base if size == 16 else base.resize((size, size), Image.NEAREST)


for rel, size in TARGETS.items():
    target = ASSETS / rel
    target.parent.mkdir(parents=True, exist_ok=True)
    draw(size, OUTLINE_LIGHT if "icons/hud/" in rel else OUTLINE_DARK).save(target)
    print("wrote", target, size)
