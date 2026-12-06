"""The wolf's eyes: a mask in the skin's own 64x64 layout, drawn over the player's head (no model, so it can only sit on the face).

The head's front face is x 8..15, y 8..15. A player's eyes are on its fifth row, at columns 1-2 and 5-6; the mask lights those pixels (the game tints it
yellow and adds it to what is there), with a faint glow on the rows above and below.
"""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
from _png import write_png  # noqa: E402

FACE_X, FACE_Y = 8, 8
EYE_ROW = FACE_Y + 4
EYE_COLUMNS = {FACE_X + 1: 0xC8, FACE_X + 2: 0xFF, FACE_X + 5: 0xFF, FACE_X + 6: 0xC8}
GLOW = 0x30


def pixel(x, y):
    if x in EYE_COLUMNS and y == EYE_ROW:
        v = EYE_COLUMNS[x]
        return (v, v, v, 255)
    if x in EYE_COLUMNS and y in (EYE_ROW - 1, EYE_ROW + 1):
        return (GLOW, GLOW, GLOW, 255)
    return (0, 0, 0, 0)


if __name__ == "__main__":
    root = Path(__file__).resolve().parents[2]
    write_png(root / "src/main/resources/assets/supernaturalbloodlines/textures/entity/race_forms/pieces/wolf_eyes.png", 64, 64, pixel)
