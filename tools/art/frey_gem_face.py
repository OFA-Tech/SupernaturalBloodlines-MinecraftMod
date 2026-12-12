"""Frey's gem: a mask in the skin's own 64x64 layout (the face is x 8..15, y 8..15). The game paints the real gem at the fitted eyes (FaceMask.gem); this file is the
Steve-fit version the game lists as the piece's texture. 2 by 3 pixels (small 2 by 2, wide 4 by 2), lit from the top left."""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
from _png import write_png  # noqa: E402

HI, MAIN, DARK = (0xFF, 0x8C, 0x8C, 255), (0xD8, 0x20, 0x2E, 255), (0xA1, 0x12, 0x1F, 255)
MID = 3
SHAPES = {
    "frey_gem": [(0, 0, HI), (1, 0, MAIN), (0, 1, MAIN), (1, 1, MAIN), (0, 2, DARK), (1, 2, DARK)],
    "frey_gem_small": [(0, 1, HI), (1, 1, MAIN), (0, 2, MAIN), (1, 2, DARK)],
    "frey_gem_wide": [(-1, 1, HI), (0, 1, MAIN), (1, 1, MAIN), (2, 1, MAIN), (-1, 2, MAIN), (0, 2, MAIN), (1, 2, DARK), (2, 2, DARK)],
}

if __name__ == "__main__":
    root = Path(__file__).resolve().parents[2]
    out = root / "src/main/resources/assets/supernaturalbloodlines/textures/entity/race_forms/pieces"
    for name, cells in SHAPES.items():
        grid = {(8 + MID + dx, 8 + dy): rgba for dx, dy, rgba in cells}
        write_png(out / (name + ".png"), 64, 64, lambda x, y, g=grid: g.get((x, y), (0, 0, 0, 0)))
