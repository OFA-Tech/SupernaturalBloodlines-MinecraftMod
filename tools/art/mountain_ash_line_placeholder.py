"""Draws the placeholder mountain ash line block textures: the dot (textures/block/mountain_ash_dot.png), the straight segment
(mountain_ash_line.png) and the coat for wall and ceiling faces (mountain_ash_coat.png). Grey-white ash, drawn like redstone dust.

Run from the repository root: python tools/art/mountain_ash_line_placeholder.py. Placeholder art for the owner's approval; standard library only.
"""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from _png import write_png  # noqa: E402

OUT = Path("src/main/resources/assets/supernaturalbloodlines/textures/block")
CLEAR = (0, 0, 0, 0)
LIGHT = (236, 236, 230, 255)
ASH = (206, 206, 200, 255)
SHADE = (160, 160, 158, 255)


def grain(x, y):
    """A fixed pseudo-random pick between the three greys, so the same pixel is always the same grey."""
    n = (x * 7 + y * 13 + x * y * 3) % 11
    return LIGHT if n < 3 else SHADE if n > 8 else ASH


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


write_png(OUT / "mountain_ash_dot.png", 16, 16, dot)
write_png(OUT / "mountain_ash_line.png", 16, 16, line)
write_png(OUT / "mountain_ash_coat.png", 16, 16, coat)
