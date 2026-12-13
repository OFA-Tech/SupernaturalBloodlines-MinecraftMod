"""Souka's eyes: masks in the skin's own 64x64 layout (the face is x 8..15, y 8..15). The game paints the real eyes at the fitted eyes (FaceMask, souka_eyes*); these
are the Steve-fit versions the game lists as the pieces' textures. Steve's eyes are on row 12: sclera at x 9 and 14, iris at x 10 and 13."""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
from _png import write_png  # noqa: E402

WHITE = (0xF7, 0xF2, 0xEC, 255)
GREEN = (0x3F, 0xAE, 0x4C, 255)
GOLD = (0xB6, 0xD0, 0x3A, 255)
SLIT = (0x14, 0x2A, 0x16, 255)
SHAPES = {
    "souka_eyes": {(9, 12): WHITE, (14, 12): WHITE, (10, 12): GREEN, (13, 12): GREEN},
    "souka_eyes_gold": {(9, 12): WHITE, (14, 12): WHITE, (10, 12): GOLD, (13, 12): GOLD},
    "souka_eyes_slit": {(9, 12): GREEN, (14, 12): GREEN, (10, 12): SLIT, (13, 12): SLIT},
}

if __name__ == "__main__":
    root = Path(__file__).resolve().parents[2]
    out = root / "src/main/resources/assets/supernaturalbloodlines/textures/entity/race_forms/pieces"
    for name, cells in SHAPES.items():
        write_png(out / (name + ".png"), 64, 64, lambda x, y, c=cells: c.get((x, y), (0, 0, 0, 0)))
