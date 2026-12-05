"""Draws the placeholder textures of the race form pieces (textures/entity/race_forms/pieces/<piece>.png, 32x32): a flat colour with a little pattern.

Run from the repository root: python tools/art/race_form_pieces_placeholder.py. Placeholder art for the owner's approval (the names are
core/raceform/PieceNames); standard library only.
"""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from _png import write_png  # noqa: E402

OUT = Path("src/main/resources/assets/supernaturalbloodlines/textures/entity/race_forms/pieces")

# piece -> (base colour, pattern colour, pattern kind)
PIECES = {
    "horns_small": ((222, 212, 190), (170, 158, 130), "rings"),
    "horns_large": ((200, 190, 168), (140, 128, 104), "rings"),
    "wings_feathered": ((244, 244, 250), (200, 206, 224), "feathers"),
    "wings_leather": ((78, 56, 70), (46, 32, 44), "feathers"),
    "tail_fox": ((220, 120, 40), (250, 240, 230), "tip"),
    "tail_lizard": ((84, 140, 70), (56, 100, 48), "rings"),
    "tail_wolf": ((120, 120, 128), (84, 84, 92), "tip"),
    "fur_overlay": ((150, 112, 72), (112, 80, 48), "speckle"),
    "scale_overlay": ((70, 130, 110), (44, 96, 80), "scales"),
    "halo": ((255, 230, 120), (255, 250, 200), "speckle"),
    "eye_stalk": ((150, 70, 120), (230, 200, 90), "tip"),
    "wolf_eyes": ((255, 200, 40), (255, 240, 140), "speckle"),
    "tusks": ((236, 230, 214), (190, 182, 160), "rings"),
}


def make(base, mark, kind):
    def pixel(x, y):
        if kind == "rings" and y % 6 == 0:
            return mark + (255,)
        if kind == "feathers" and (x + 2 * y) % 8 < 2:
            return mark + (255,)
        if kind == "tip" and (x > 20 or y > 22):
            return mark + (255,)
        if kind == "speckle" and (x * 7 + y * 13) % 11 == 0:
            return mark + (255,)
        if kind == "scales" and ((x // 4 + y // 4) % 2 == 0) and (x % 4 == 0 or y % 4 == 0):
            return mark + (255,)
        return base + (255,)

    return pixel


for name, (base, mark, kind) in PIECES.items():
    write_png(OUT / f"{name}.png", 32, 32, make(base, mark, kind))
print(len(PIECES), "textures")
