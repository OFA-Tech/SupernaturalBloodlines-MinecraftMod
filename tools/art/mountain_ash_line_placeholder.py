"""Draws the placeholder mountain ash art: the line block textures (textures/block/mountain_ash_dot.png, mountain_ash_line.png, and
mountain_ash_coat.png for wall and ceiling faces) and the dust item (textures/item/mountain_ash_dust.png). Mountain ash is a dark
grey-black powder (Teen Wolf, The Vampire Diaries): three dark greys with a few lighter specks and a rare cool sheen.

Run from the repository root: python tools/art/mountain_ash_line_placeholder.py [--force]. Placeholder art for the owner's approval; standard library only.
"""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from _png import write_png  # noqa: E402

ASSETS = Path("src/main/resources/assets/supernaturalbloodlines/textures")
OUT = ASSETS / "block"
CLEAR = (0, 0, 0, 0)
DEEP = (26, 26, 31, 255)
ASH = (44, 44, 50, 255)
SOFT = (62, 62, 70, 255)
SPECK = (92, 93, 104, 255)
SHEEN = (138, 144, 160, 255)


def grain(x, y):
    """A fixed pseudo-random pick, so the same pixel is always the same colour: mostly ash and deep, some soft, rare specks and sheen."""
    n = (x * 7 + y * 13 + x * y * 3) % 23
    if n == 0:
        return SHEEN
    if n in (1, 2):
        return SPECK
    if n < 8:
        return SOFT
    if n > 16:
        return DEEP
    return ASH


def dot(x, y):
    """A round blob in the middle, 6 pixels across, as wide as the straight segment."""
    dx, dy = x - 7.5, y - 7.5
    return grain(x, y) if dx * dx + dy * dy <= 10.5 else CLEAR


def line(x, y):
    """A band 6 pixels wide, running the whole height, with a ragged edge."""
    ragged = (y * 5 + 3) % 7 == 0
    return grain(x, y) if 5 <= x <= 10 and not (ragged and x in (5, 10)) else CLEAR


def coat(x, y):
    """A tileable dusting on a wall or ceiling: about 6 pixels in 10 are ash, and the edges are as dense as the middle."""
    n = (x * 5 + y * 11 + (x ^ y) * 3) % 10
    return grain(x, y) if n < 6 else CLEAR


ITEM = [
    "................",
    "................",
    "................",
    "................",
    ".........a......",
    "......a.aba.....",
    ".....abaaa......",
    "......abba......",
    ".....abbbca.....",
    "....abbbcdca....",
    "...abbdcccdda...",
    "..abbcccceddda..",
    ".abbcccdeddddda.",
    "abbcccddddddddda",
    ".aaaabaaaaabaaa.",
    ".....a.....a....",
]
ITEM_COLOURS = {"a": (30, 31, 36, 255), "b": (58, 58, 66, 255), "c": (40, 40, 47, 255), "d": (24, 24, 30, 255), "e": SPECK}
ITEM_SHEEN = {(7, 7), (6, 9), (3, 12), (11, 11)}


def item(x, y):
    """The old pile, still a heap of dark powder, with a few grains that catch the light."""
    ch = ITEM[y][x]
    if ch == ".":
        return CLEAR
    return SHEEN if (x, y) in ITEM_SHEEN else ITEM_COLOURS[ch]


write_png(OUT / "mountain_ash_dot.png", 16, 16, dot)
write_png(OUT / "mountain_ash_line.png", 16, 16, line)
write_png(OUT / "mountain_ash_coat.png", 16, 16, coat)
# The item ships grey-encoded (item_ramps.json): writing colour over it needs --force, then `py tools/art/item_ramps.py <the png>` to encode it again.
RAMPS = Path("src/main/resources/assets/supernaturalbloodlines/item_ramps.json")
if "--force" in sys.argv or "item/mountain_ash_dust" not in RAMPS.read_text():
    write_png(ASSETS / "item" / "mountain_ash_dust.png", 16, 16, item)
else:
    print("skip textures/item/mountain_ash_dust.png: grey-encoded; --force writes colour, then run tools/art/item_ramps.py on it")
