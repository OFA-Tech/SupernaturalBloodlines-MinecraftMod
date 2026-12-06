"""Draws the placeholder general Groups icon (three figures, a taller one in front) at the two sprite paths of the Group tab for someone with no group.

Run from the repository root with `py tools/art/groups_placeholder.py`. It is placeholder art: the owner approves the real one from a contact sheet.
The pack's paw stays the icon of a wolf; clan, coven and brotherhood keep theirs.
"""
from pathlib import Path

from PIL import Image

ASSETS = Path("src/main/resources/assets/supernaturalbloodlines/textures/gui/sprites/icons")
TARGETS = {"16/groups.png": 16, "32/groups.png": 32}

OUTLINE = (30, 26, 34, 255)
HEAD = (196, 204, 216, 255)
FRONT = (96, 128, 176, 255)
SIDE = (110, 118, 136, 255)
SHADE = (68, 84, 120, 255)


def head(cx, cy):
    """A 5x5 head with the corners cut."""
    return {(cx + dx, cy + dy) for dx in range(-2, 3) for dy in range(-2, 3) if dx * dx + dy * dy <= 5}


def body(x0, x1, y0, y1):
    """Shoulders: a block with its top corners cut."""
    return {(x, y) for x in range(x0, x1 + 1) for y in range(y0, y1 + 1) if not (y == y0 and x in (x0, x1))}


def figure(img, cx, head_y, x0, x1, body_y, colour, shade):
    shape = head(cx, head_y) | body(x0, x1, body_y, 14)
    edge = {(x + dx, y + dy) for x, y in shape for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))} - shape
    for x, y in edge:
        if 0 <= x < 16 and 0 <= y < 16:
            img.putpixel((x, y), OUTLINE)
    for x, y in shape:
        if 0 <= x < 16 and 0 <= y < 16:
            img.putpixel((x, y), colour if (x, y) in body(x0, x1, body_y, 14) else HEAD)
    for x in range(x0, x1 + 1):
        if 0 <= x < 16:
            img.putpixel((x, 14), shade)


def art():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    figure(img, 2, 7, 0, 4, 10, SIDE, SHADE)
    figure(img, 13, 7, 11, 15, 10, SIDE, SHADE)
    figure(img, 8, 4, 4, 11, 8, FRONT, SHADE)
    return img


for rel, size in TARGETS.items():
    target = ASSETS / rel
    target.parent.mkdir(parents=True, exist_ok=True)
    base = art()
    (base if size == 16 else base.resize((size, size), Image.NEAREST)).save(target)
    print("wrote", target, size)
