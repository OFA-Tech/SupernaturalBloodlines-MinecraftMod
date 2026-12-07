"""The Hybrid mob's glowing eyes (placeholder): a mask in the skin's own 64x64 layout, drawn over the head by an emissive layer.

The head's front face is x 8..15, y 8..15; a player's eyes sit on its fifth row, at columns 1-2 and 5-6. Gold in the eyes, a dim amber glow on the
rows above and below. Placeholder until the owner approves real art.
"""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
from _png import write_png  # noqa: E402

FACE_X, FACE_Y = 8, 8
EYE_ROW = FACE_Y + 4
EYE_COLUMNS = {FACE_X + 1: (255, 190, 30), FACE_X + 2: (255, 225, 90), FACE_X + 5: (255, 225, 90), FACE_X + 6: (255, 190, 30)}
GLOW = (90, 60, 8)


def pixel(x, y):
    if x in EYE_COLUMNS and y == EYE_ROW:
        r, g, b = EYE_COLUMNS[x]
        return (r, g, b, 255)
    if x in EYE_COLUMNS and y in (EYE_ROW - 1, EYE_ROW + 1):
        r, g, b = GLOW
        return (r, g, b, 255)
    return (0, 0, 0, 0)


if __name__ == "__main__":
    root = Path(__file__).resolve().parents[2]
    write_png(root / "src/main/resources/assets/supernaturalbloodlines/textures/entity/hybrid/hybrid_eyes.png", 64, 64, pixel)
