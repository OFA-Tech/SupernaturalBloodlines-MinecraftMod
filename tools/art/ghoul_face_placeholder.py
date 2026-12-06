"""The Ghoul's face marks, placeholders: masks in the skin's own 64x64 layout, drawn over the player's head like wolf_eyes_face.py (no model).

kakugan.png    the four eye pixels of the head's front face (y 12): black, and a red iris on the inner pixel of each eye. Painted over the skin,
               then drawn once more additively (tinted by the look), so the irises glow and the black does not.
ghoul_veins.png  faint dark-crimson veins on the pixels round the outside of the eyes, painted over the skin.
"""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
from _png import write_png  # noqa: E402

EYE_ROW = 12
BLACK = (0, 0, 0, 255)
IRIS = (0xE0, 0x10, 0x10, 255)
KAKUGAN = {(9, EYE_ROW): BLACK, (10, EYE_ROW): IRIS, (13, EYE_ROW): IRIS, (14, EYE_ROW): BLACK}

VEIN = (40, 6, 16, 170)
LEFT_VEINS = [(9, 11), (8, 12), (9, 13), (8, 14)]
VEINS = {p: VEIN for p in LEFT_VEINS + [(23 - x, y) for x, y in LEFT_VEINS]}


def painter(marks):
    return lambda x, y: marks.get((x, y), (0, 0, 0, 0))


if __name__ == "__main__":
    out = Path(__file__).resolve().parents[2] / "src/main/resources/assets/supernaturalbloodlines/textures/entity/race_forms/pieces"
    write_png(out / "kakugan.png", 64, 64, painter(KAKUGAN))
    write_png(out / "ghoul_veins.png", 64, 64, painter(VEINS))
