"""Tiny 16x16 pixel canvas used by icons.py and models3d.py."""
import json
import sys
from pathlib import Path

from PIL import Image

RAMPS = Path(__file__).resolve().parents[2] / "src/main/resources/assets/supernaturalbloodlines/item_ramps.json"


def encoded_keys():
    """Texture keys (item/<id>, item/3d/<id>) shipped grey-encoded by tools/art/item_ramps.py: a generator writes colour, so it must not overwrite them."""
    if not RAMPS.exists():
        return set()
    return {k for names in json.loads(RAMPS.read_text())["textures"] for k in names.split()}


def guard(key):
    """
    True when `key` may be written. Without --force a generator writes nothing new: a grey-encoded texture is skipped (--force writes colour; then run
    tools/art/item_ramps.py on it), and so is one that does not ship (a retired item, such as the old Original's and Hybrid's Blood, whose drawings stay).
    """
    if "--force" in sys.argv:
        return True
    if key in encoded_keys():
        print(f"skip {key}: grey-encoded (item_ramps.json); --force writes colour, then run tools/art/item_ramps.py on it")
        return False
    if not (RAMPS.parent / "textures" / f"{key}.png").exists():
        print(f"skip {key}: not shipped; --force draws it")
        return False
    return True


def hexc(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


class Canvas:
    def __init__(self, n=16):
        self.n = n
        self.p = {}

    def d(self, x, y, c):
        if 0 <= x < self.n and 0 <= y < self.n:
            self.p[(x, y)] = c

    def r(self, x0, y0, x1, y1, c):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                self.d(x, y, c)

    def pts(self, c, *xy):
        for x, y in xy:
            self.d(x, y, c)

    def line(self, x0, y0, x1, y1, c):
        dx, dy = abs(x1 - x0), -abs(y1 - y0)
        sx, sy = (1 if x0 < x1 else -1), (1 if y0 < y1 else -1)
        e = dx + dy
        while True:
            self.d(x0, y0, c)
            if x0 == x1 and y0 == y1:
                break
            e2 = 2 * e
            if e2 >= dy:
                e += dy
                x0 += sx
            if e2 <= dx:
                e += dx
                y0 += sy

    def ell(self, cx, cy, rx, ry, c, hole=None):
        for y in range(self.n):
            for x in range(self.n):
                v = ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2
                if v <= 1 and (hole is None or ((x - cx) / hole[0]) ** 2 + ((y - cy) / hole[1]) ** 2 > 1):
                    self.d(x, y, c)

    def outline(self, c, diag=False):
        add = []
        for (x, y) in self.p:
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)) + (((1, 1), (-1, 1), (1, -1), (-1, -1)) if diag else ()):
                q = (x + dx, y + dy)
                if q not in self.p and 0 <= q[0] < self.n and 0 <= q[1] < self.n:
                    add.append(q)
        for q in add:
            self.p[q] = c

    def img(self):
        im = Image.new("RGBA", (self.n, self.n), (0, 0, 0, 0))
        for (x, y), c in self.p.items():
            im.putpixel((x, y), hexc(c))
        return im
