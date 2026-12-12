"""Milim's cheek streak: a mask in the skin's own 64x64 layout (the face is x 8..15, y 8..15). The game paints the real streak at the fitted eyes (FaceMask, milim_streak);
this file is the Steve-fit version the game lists as the piece's texture: a thin black line down from the lower eyelid under the outer pixel of each eye."""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
from _png import write_png  # noqa: E402

INK = (0x17, 0x15, 0x1C, 255)
# Steve's eyes: row 12, the image-left eye's outer pixel at x 9, the image-right one's at x 14
SHAPES = {
    "milim_streak": [(9, 13), (9, 14), (14, 13), (14, 14)],
    "milim_streak_long": [(9, 13), (9, 14), (8, 15), (14, 13), (14, 14), (15, 15)],
    "milim_streak_inner": [(10, 13), (10, 14), (13, 13), (13, 14)],
}

if __name__ == "__main__":
    root = Path(__file__).resolve().parents[2]
    out = root / "src/main/resources/assets/supernaturalbloodlines/textures/entity/race_forms/pieces"
    for name, cells in SHAPES.items():
        lit = set(cells)
        write_png(out / (name + ".png"), 64, 64, lambda x, y, s=lit: INK if (x, y) in s else (0, 0, 0, 0))
