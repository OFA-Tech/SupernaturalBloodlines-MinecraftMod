"""Draws the placeholder art for the touch-weakness items (R552, R553): the Jar of Mountain Ash (a glass bottle with a cork, dark ash inside) and the two
sealed pouches (a tied leather bag with a green vervain sprig, or a purple wolfsbane flower): textures/item/mountain_ash_jar.png, sealed_vervain_pouch.png and
sealed_wolfsbane_pouch.png.

Run from the repository root: python tools/art/touch_items_placeholder.py. Placeholder art for the owner's approval; standard library only.
"""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from _png import write_png  # noqa: E402

OUT = Path("src/main/resources/assets/supernaturalbloodlines/textures/item")
CLEAR = (0, 0, 0, 0)

JAR = [
    "................",
    "......cccc......",
    "......cccc......",
    ".......gg.......",
    "......gGGg......",
    ".....gGGGGg.....",
    "....gGGGGGGg....",
    "....gGaaaaGg....",
    "....gGabaaGg....",
    "....gGaaaaGg....",
    "....gGaabaGg....",
    "....gGddddGg....",
    "....gGddddGg....",
    ".....gGGGGg.....",
    "......gggg......",
    "................",
]
JAR_COLOURS = {
    "c": (140, 100, 60, 255),
    "g": (140, 172, 196, 255),
    "G": (196, 220, 236, 150),
    "a": (62, 62, 70, 255),
    "b": (138, 144, 160, 255),
    "d": (26, 26, 31, 255),
}

POUCH = [
    "................",
    ".......tt.......",
    "......tttt......",
    ".....t.tt.t.....",
    "......oooo......",
    ".....oLLLLo.....",
    "....oLLLLLLo....",
    "...oLLLLmmLLLo..",
    "...oLLLLmmLLLo..",
    "...oLLLmmmmLLo..",
    "...oLLLLmmLLLo..",
    "...oLLLLLLLLLo..",
    "....oLLLLLLLo...",
    ".....oooooooo...",
    "................",
    "................",
]
LEATHER = {"o": (95, 65, 38, 255), "L": (150, 105, 60, 255), "t": (214, 194, 142, 255)}


def sprite(grid, colours):
    def draw(x, y):
        ch = grid[y][x]
        return CLEAR if ch == "." else colours[ch]

    return draw


def pouch(mark):
    return sprite(POUCH, {**LEATHER, "m": mark})


write_png(OUT / "mountain_ash_jar.png", 16, 16, sprite(JAR, JAR_COLOURS))
write_png(OUT / "sealed_vervain_pouch.png", 16, 16, pouch((92, 150, 60, 255)))
write_png(OUT / "sealed_wolfsbane_pouch.png", 16, 16, pouch((126, 74, 156, 255)))
