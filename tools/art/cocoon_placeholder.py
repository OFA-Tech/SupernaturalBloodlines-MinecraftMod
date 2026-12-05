"""Draws the placeholder Cocoon block texture (textures/block/cocoon.png): wound silk, pale with darker threads.

Run from the repository root: python tools/art/cocoon_placeholder.py. Placeholder art for the owner's approval; standard library only.
"""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from _png import write_png  # noqa: E402

OUT = Path("src/main/resources/assets/supernaturalbloodlines/textures/block/cocoon.png")
SILK = (232, 228, 214, 255)
THREAD = (196, 190, 170, 255)
SHADE = (170, 164, 146, 255)


def pixel(x, y):
    if (x + y) % 5 == 0:
        return THREAD
    if (x * 3 + y * 2) % 11 == 0:
        return SHADE
    return SILK


write_png(OUT, 16, 16, pixel)
