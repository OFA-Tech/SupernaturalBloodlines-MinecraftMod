"""The batch 4D face masks at Steve's fit (the face is x 8..15, y 8..15 of a skin; Steve's eyes: row 4, columns 1-2 and 5-6; mouth: row 6, columns 3-4). The game paints
the real masks at each skin's own fit (FaceMask in core/raceform); these are the textures the piece list needs, the same shapes at Steve's positions."""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
from _png import write_png  # noqa: E402

def rgba(argb):
    return ((argb >> 16) & 255, (argb >> 8) & 255, argb & 255, (argb >> 24) & 255)

BONE, SHADE, HOLLOW = 0xFFE8DFC8, 0xFFB7AB92, 0xFF1B1618
BOX = (1, 2, 5, 6)
IRIS = (2, 5)
SCLERA = (1, 6)
MASKS = {}

def put(m, x, y, argb):
    if 0 <= x <= 7 and 0 <= y <= 7:
        m[(x, y)] = argb

def sockets(extra):
    m = {}
    for x in BOX:
        for y in (3, 4):
            put(m, x, y, HOLLOW)
    if extra == "light":
        for x in IRIS:
            put(m, x, 4, 0xFF7FE8FF)
    if extra == "flame":
        put(m, 2, 4, 0xFF3A9CE0); put(m, 2, 3, 0xFFB5F0FF)
        put(m, 5, 3, 0xFF3A9CE0); put(m, 5, 4, 0xFFB5F0FF)
    return m

MASKS["skeleton_sockets"] = sockets(None)
MASKS["wight_lights"] = sockets("light")
MASKS["adalmann_flames"] = sockets("flame")

def teeth(kind):
    m = {}
    for x in range(1, 7):
        i = x - 1
        if kind == "single":
            put(m, x, 6, SHADE if i % 3 == 1 else BONE)
        elif kind == "double":
            put(m, x, 6, SHADE if i % 3 == 1 else BONE)
            put(m, x, 7, SHADE if (i + 1) % 3 == 1 else BONE)
        elif 2 <= x <= 5:
            put(m, x, 6, BONE); put(m, x, 7, HOLLOW)
    return m

MASKS["skeleton_teeth"] = teeth("single")
MASKS["skeleton_teeth_double"] = teeth("double")
MASKS["skeleton_teeth_gap"] = teeth("gap")

def nose(kind):
    m = {}
    if kind == "split":
        put(m, 2, 5, HOLLOW); put(m, 5, 5, HOLLOW); put(m, 3, 4, SHADE); put(m, 4, 4, SHADE)
        return m
    put(m, 3, 5, HOLLOW); put(m, 4, 5, HOLLOW); put(m, 3, 4, BONE); put(m, 4, 4, BONE)
    if kind == "cracks":
        for cx, cy in ((0, 3), (0, 4), (1, 5), (0, 6)):
            put(m, cx, cy, 0xFF6E6455); put(m, 7 - cx, cy, 0xFF6E6455)
    return m

MASKS["skeleton_nose"] = nose("open")
MASKS["skeleton_nose_split"] = nose("split")
MASKS["skeleton_cracks"] = nose("cracks")

def strokes(length):
    m = {}
    for x in BOX:
        put(m, x, 5, 0xFF5A4048)
    forehead = max(3, length)
    for i in range(1, forehead + 1):
        if 4 - i > -1:
            put(m, 3, 4 - i, 0xFF6A5058 if i == forehead else 0xFF2C2430)
    gap = 1 if 5 + 2 + length - 1 <= 7 else 0
    for x, out in ((1, -1), (6, 1)):
        for i in range(1, length + 1):
            put(m, x + (out if i >= 2 else 0), 5 + i + gap, 0xFF6A5058 if i == length else 0xFF2C2430)
    return m
MASKS["dagruel_strokes"] = strokes(3)
MASKS["dagruel_strokes_short"] = strokes(2)
MASKS["dagruel_strokes_bold"] = strokes(4)

def treyni_eyes(iris):
    m = {}
    for x in SCLERA:
        put(m, x, 4, 0xFFF1F4F2)
    for x in IRIS:
        put(m, x, 4, iris)
    return m

MASKS["treyni_eyes"] = treyni_eyes(0xFF8FCFE6)
MASKS["treyni_eyes_teal"] = treyni_eyes(0xFF66C2B0)
MASKS["treyni_eyes_deep"] = treyni_eyes(0xFF4F9FC0)

def leaves(rows, broad):
    m = {}
    for x, out in ((1, -1), (6, 1)):
        for i in range(rows):
            put(m, x + (out if i == rows - 1 else 0), 5 + i, 0xFF86C26A if i == rows - 1 else 0xFF4F9A4A)
            if broad and i == 0:
                put(m, x - out, 5, 0xFF4F9A4A)
    return m

MASKS["treyni_leaf"] = leaves(2, False)
MASKS["treyni_leaf_long"] = leaves(3, False)
MASKS["treyni_leaf_broad"] = leaves(2, True)

if __name__ == "__main__":
    root = Path(__file__).resolve().parents[2]
    out = root / "src/main/resources/assets/supernaturalbloodlines/textures/entity/race_forms/pieces"
    for name, cells in MASKS.items():
        write_png(out / (name + ".png"), 64, 64, lambda x, y, c=cells: rgba(c[(x - 8, y - 8)]) if (x - 8, y - 8) in c else (0, 0, 0, 0))
    print(len(MASKS), "masks")
