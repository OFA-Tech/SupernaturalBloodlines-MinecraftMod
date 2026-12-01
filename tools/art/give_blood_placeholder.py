"""Draws the placeholder "Force-feed my blood" icon (a red drop over an open hand) at the four paths of bottle_blood.png.

Run from the repository root with `py tools/art/give_blood_placeholder.py`. It is placeholder art: the owner approves the real one from a contact sheet
(.superpowers/sdd/2026-12-01-unified-blood/owner-follow-ups.md).
"""
from pathlib import Path

from PIL import Image

ASSETS = Path("src/main/resources/assets/supernaturalbloodlines/textures/gui")
TARGETS = {
    "hud/give_blood.png": 16,
    "sprites/icons/16/give_blood.png": 16,
    "sprites/icons/32/give_blood.png": 32,
    "sprites/icons/hud/give_blood.png": 16,
}

# 16x16 pixel map: . clear, k outline, d drop, h highlight on the drop, s hand
ART = [
    "................",
    ".......kk.......",
    "......kddk......",
    ".....kddddk.....",
    ".....kdhddk.....",
    ".....kddddk.....",
    "......kddk......",
    ".......kk.......",
    "...kkkkkkkkkk...",
    "..kssssssssssk..",
    ".ksssssssssssssk",
    ".ksssssssssssssk",
    ".ksssssssssssssk",
    "..kssssssssssk..",
    "...kssssssssk...",
    "....kkkkkkkk....",
]
# the outline is dark on the kit's 16 and 32 px icons and light on the HUD twin (the slots are dark): tests/HudContrastTest checks it
OUTLINE_DARK = (42, 74, 90, 255)
OUTLINE_LIGHT = (230, 220, 200, 255)
COLOURS = {
    "d": (192, 24, 48, 255),
    "h": (255, 106, 96, 255),
    "s": (214, 170, 140, 255),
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
