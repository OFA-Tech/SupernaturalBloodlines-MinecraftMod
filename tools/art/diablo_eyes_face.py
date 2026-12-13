"""Steve-layout fallbacks for FaceMask. Run part_ramps.py after export."""
from pathlib import Path
from _png import write_png

out = Path(__file__).resolve().parents[2] / "src/main/resources/assets/supernaturalbloodlines/textures/entity/race_forms/pieces"
for style in ("eyes", "slit", "glow"):
    gold = (255, 204, 84, 255)
    cells = {}
    for x in (9, 10, 13, 14):
        iris = x in (10, 13)
        if style == "slit":
            cells[x, 12] = (64, 18, 42, 255) if iris else gold
        else:
            cells[x, 12] = gold if iris else (183, 25, 50, 255)
        if style == "glow":
            cells[x, 11] = (240, 35, 48, 176)
            cells[8, 12] = cells[15, 12] = (145, 17, 39, 204)
    write_png(out / f"diablo_{style}.png", 64, 64, lambda x, y: cells.get((x, y), (0, 0, 0, 0)))
