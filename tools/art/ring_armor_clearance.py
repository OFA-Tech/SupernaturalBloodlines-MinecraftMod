"""Top-down contact sheet of the worn ring band against the arm and the chest armor shell (placeholder-art check for the owner).

Numbers mirror RingPose.java (BAND_GAP 0.3, ARMOR_CLEARANCE 1.15) and art/items/curio.py (band 0.3..0.7 off the skin, stone 2 px wide, raised 0.5).
Left of each pair: no armor, the band as modelled. Right: chest armor on, the model stretched across and front to back by RingPose.scaleX/scaleZ.
Run: py tools/art/ring_armor_clearance.py [out.png]   (default .superpowers/sdd/2026-12-06-worn-rings/ring_armor_clearance.png)
"""
import sys
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]
OUT = Path(sys.argv[1]) if len(sys.argv) > 1 else ROOT / ".superpowers/sdd/2026-12-06-worn-rings/ring_armor_clearance.png"
K = 44                      # screen px per model pixel
GAP, CLEAR, HZ = 0.3, 1.15, 2.0


def scales(hx, armored):
    return ((hx + CLEAR) / (hx + GAP), (HZ + CLEAR) / (HZ + GAP)) if armored else (1.0, 1.0)


def panel(hx, armored, title):
    w, h = 9 * K, 9 * K
    im = Image.new("RGB", (w, h + 26), (138, 146, 160))
    d = ImageDraw.Draw(im)
    cx, cy = w // 2 + K, h // 2 + 26

    def box(x0, z0, x1, z1, fill, outline=None):
        d.rectangle([cx + min(x0, x1) * K, cy + min(z0, z1) * K, cx + max(x0, x1) * K, cy + max(z0, z1) * K], fill=fill, outline=outline)

    if armored:
        box(-hx - 1, -HZ - 1, hx + 1, HZ + 1, (86, 96, 118), (60, 66, 84))    # chest armor shell: the arm cube grown by 1 px
    box(-hx, -HZ, hx, HZ, (196, 150, 120), (120, 90, 70))                    # the arm cube (skin)
    sx, sz = scales(hx, armored)
    silver, stone = (212, 218, 228), (31, 58, 154)
    xo0, xo1 = -(hx + 0.7) * sx, -(hx + 0.3) * sx                             # outer band face, outer to inner
    zf0, zf1 = -(HZ + 0.7) * sz, -(HZ + 0.3) * sz
    zb0, zb1 = (HZ + 0.3) * sz, (HZ + 0.7) * sz
    box(xo0, zf0, xo1, zb1, silver, (106, 115, 136))                          # outer face + corners
    box(xo1, zf0, 0, zf1, silver, (106, 115, 136))                            # front half
    box(xo1, zb0, 0, zb1, silver, (106, 115, 136))                            # back half
    box(xo0 - 0.5 * sx, -1, xo0, 1, stone, (21, 42, 120))                     # the stone, 2 px wide, raised 0.5
    gap = ((hx + 0.3) * sx) - hx
    d.text((8, 6), f"{title}  band {gap:.2f} px off the skin  scale x{sx:.2f} z{sz:.2f}", fill=(255, 255, 255))
    return im


def main():
    cells = [panel(2.0, False, "classic, no armor"), panel(2.0, True, "classic, chest armor"),
             panel(1.5, False, "slim, no armor"), panel(1.5, True, "slim, chest armor")]
    w, h = cells[0].size
    sheet = Image.new("RGB", (w * 2, h * 2))
    for i, c in enumerate(cells):
        sheet.paste(c, ((i % 2) * w, (i // 2) * h))
    OUT.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(OUT)
    print(OUT)


if __name__ == "__main__":
    main()
