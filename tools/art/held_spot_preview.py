"""Contact sheet of where the held item goes (docs/superpowers/specs/2026-12-07-held-item-spots.md): schematic, no game.

Each creature is its model's cubes (the mod jars' geo files, or our own bodies) in two views, the item a bar as long as its scale: from the side (front to the
right) and from behind, the third-person view of the owner's screenshot. The spot is the one of looks.json for the race; the placement is the rule of
HeldItemSpot / CopyHandsGeo / ModelBodies (the front of the head bone, or a fraction of the body, then yaw, grip, scale), written out again here for a picture,
so it shows the data and the rule and is not the renderer. The off-hand item is drawn when the spot does not hide it (a ghost bar on the other side).
Run: py tools/art/held_spot_preview.py [out.png]    (default .superpowers/sdd/2026-12-07-held-item-spots/held_spots_contact_sheet.png)
"""
import json
import math
import sys
import zipfile
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[2]
MODS = Path(r"C:\Users\caiom\curseforge\minecraft\Instances\SupernaturalBloodlines\mods")
LOOKS = json.loads((ROOT / "src/main/resources/assets/supernaturalbloodlines/race_forms/looks.json").read_text(encoding="utf-8"))
OUT = Path(sys.argv[1]) if len(sys.argv) > 1 else ROOT / ".superpowers/sdd/2026-12-07-held-item-spots/held_spots_contact_sheet.png"
K = 150          # screen px per block (set per creature in main: its larger side is about 380 px)
PAD = 40

# (label, family, race, source)
CASES = [
    ("slime", "slime", "tensura:slime", ("tensura", "slime")),
    ("direwolf", "wolf", "tensurahorizons:fang_wolf", ("tensura", "direwolf")),
    ("black spider", "spider", "tensura:black_spider", ("tensura", "black_spider")),
    ("phoenix", "phoenix", "tensurahorizons:phoenix", ("model", "phoenix")),
    ("wisp", "spirit", "stextras:wispfolk", ("model", "wisp")),
    ("lizardman", "lizardman", "tensura:lizardman", ("tensura", "lizardman")),
]


def spot_of(family, race):
    f = LOOKS[family]
    e = f.get("races", {}).get(race)
    if isinstance(e, dict) and "held" in e:
        return e["held"]
    return f["held"]


def cubes_geo(jar, name):
    z = zipfile.ZipFile(next(MODS.glob(jar + "-neoforge-*.jar")))
    d = json.loads(z.read("assets/%s/geo/entity/%s.geo.json" % (jar, name)))
    bones = d["minecraft:geometry"][0]["bones"]
    out = {}
    for b in bones:
        out[b["name"]] = {"parent": b.get("parent"), "pivot": b.get("pivot", [0, 0, 0]),
                          "cubes": [(c["origin"], c["size"]) for c in b.get("cubes", [])]}
    return out


def cubes_model(name):
    d = json.loads((ROOT / ("src/main/resources/assets/supernaturalbloodlines/race_forms/geo/models/%s.json" % name)).read_text(encoding="utf-8"))
    out = {}

    def walk(b, parent, py):
        y = py + b["pivot"][1]
        cs = []
        for c in b.get("cubes", []):
            o, s = c["origin"], c["size"]
            cs.append(([o[0], 24 - (y + o[1]) - s[1], o[2]], s))   # y up, ground at 0
        out[b["name"]] = {"parent": parent, "pivot": b["pivot"], "cubes": cs}
        for ch in b.get("children", []):
            walk(ch, b["name"], y)

    for m in d["mounts"]:
        for b in m["bones"]:
            walk(b, None, 0)
    return out


def descend(bones, name):
    out = [name]
    for n, b in bones.items():
        if b["parent"] == name and "armor" not in n.lower():
            out += descend(bones, n)
    return out


def box(bones, names):
    xs, ys, zs = [], [], []
    for n in names:
        for o, s in bones[n]["cubes"]:
            if min(s) <= 0.1:   # a flat plane (a decal) is no part of the box, as in CopyHandsGeo
                continue
            xs += [o[0], o[0] + s[0]]
            ys += [o[1], o[1] + s[1]]
            zs += [o[2], o[2] + s[2]]
    return (min(xs), max(xs), min(ys), max(ys), min(zs), max(zs)) if xs else None


def norm(n):
    return "".join(c for c in n.lower() if c.isalpha())


def pick(bones, accepted):
    for acc in accepted:
        for n in bones:
            if norm(n) in acc:
                return n
    return None


def extent(bones, model):
    b = box(bones, list(bones))
    ground = 0.0 if model else b[2]
    return b, ground, (b[1] - b[0]) / 16.0, (b[3] - ground) / 16.0


def spot_point(bones, spot, model):
    """(hilt point in px: x right, y up, z back; scale; where it is held)"""
    b, ground, width, height = extent(bones, model)
    scale = min(spot["scale"], 0.6 * height)
    anchor = spot["anchor"]
    if anchor == "hand":
        bone = pick(bones, [["rightitem", "itemright", "righthanditem", "handitemright"], ["righthand", "handright", "rhand", "handr"],
                            ["rightarm", "armright", "rarm", "armr"]])
        if bone:
            return tuple(bones[bone]["pivot"]), scale, "hand bone " + bone
        anchor = "body"
    if anchor == "head":
        head = pick(bones, [["head"], ["rotatinghead", "rotatedhead"], ["jaw"], ["mouth"], ["neck"]])
        hb = box(bones, descend(bones, head)) if head else None
        if hb:
            return ((hb[0] + hb[1]) / 2 + 16 * spot["x"], hb[2] + 0.3 * (hb[3] - hb[2]) + 16 * spot["y"], hb[4] - 16 * spot["z"]), scale, "head bone " + head
        spot = dict(spot, x=0.0, y=0.55, z=0.5)
    return (16 * spot["x"] * width, ground + 16 * spot["y"] * height, -16 * spot["z"] * width), scale, "body"


def item_bar(point, spot, scale, in_hand):
    """the item from its hilt to its tip: the blade runs along the front turned by yaw, the hilt slid back by the grip"""
    length = 16.0 * scale
    ang = math.radians(0 if in_hand else spot["yaw"])
    dx, dz = -math.sin(ang), -math.cos(ang)
    grip = 0 if in_hand else spot["grip"] * length
    tail = (point[0] - dx * grip, point[1], point[2] - dz * grip)
    return tail, (tail[0] + dx * length, tail[1], tail[2] + dz * length)

def draw_view(d, bones, ox, oy, side, ground, bars):
    def pt(x, y, z):
        return ox + (-z if side else x) / 16.0 * K, oy - (y - ground) / 16.0 * K

    for b in bones.values():
        for o, s in b["cubes"]:
            x0, x1, y0, y1, z0, z1 = o[0], o[0] + s[0], o[1], o[1] + s[1], o[2], o[2] + s[2]
            (a, b2), (c, d2) = pt(x0, y1, z0), pt(x1, y0, z1)
            d.rectangle([min(a, c), min(b2, d2), max(a, c), max(b2, d2)], fill=(150, 168, 140), outline=(70, 84, 66))
    for tail, tip, col in bars:
        p0, p1 = pt(*tail), pt(*tip)
        d.line([p0, p1], fill=col, width=7)
        d.ellipse([p0[0] - 6, p0[1] - 6, p0[0] + 6, p0[1] + 6], fill=(150, 60, 30))


def main():
    global K
    font = ImageFont.load_default(size=16)
    sheets = []
    for label, family, race, (src, name) in CASES:
        spot = spot_of(family, race)
        model = src == "model"
        bones = cubes_model(name) if model else cubes_geo(src, name)
        point, scale, where = spot_point(bones, spot, model)
        tail, tip = item_bar(point, spot, scale, where.startswith("hand"))
        bars = [(tail, tip, (230, 190, 40))]
        if spot.get("off") != "hide":
            mirror = lambda p: (-p[0], p[1], p[2])
            bars.append((mirror(tail), mirror(tip), (130, 130, 130)))
        b, ground, w, h = extent(bones, model)
        K = 380 / max(w, h, 0.5)
        W = int(max(w, h, 0.5) * K) + 2 * PAD
        H = int(max(h, 0.5) * K) + 2 * PAD + 50
        img = Image.new("RGB", (2 * W, H), (28, 30, 36))
        d = ImageDraw.Draw(img)
        for i, side in enumerate((True, False)):
            centre = (b[4] + b[5]) / 2 if side else (b[0] + b[1]) / 2
            cx = i * W + W / 2 - (-centre if side else centre) / 16.0 * K
            draw_view(d, bones, cx, H - PAD, side, ground, bars)
        d.text((10, 6), "%s: %s, yaw %s, scale %s (%s), off hand %s" % (label, spot["anchor"], spot["yaw"], round(scale, 2), where, spot.get("off")), fill=(235, 235, 235), font=font)
        d.text((10, 28), "left: from the side, front to the right     right: from behind (third person)     grey bar: off-hand item", fill=(160, 160, 170), font=font)
        sheets.append(img)
    cols = 2
    cw, ch = max(s.width for s in sheets), max(s.height for s in sheets)
    rows = (len(sheets) + cols - 1) // cols
    sheet = Image.new("RGB", (cols * cw, rows * ch), (28, 30, 36))
    for i, s in enumerate(sheets):
        sheet.paste(s, ((i % cols) * cw, (i // cols) * ch))
    OUT.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(OUT)
    print("written", OUT, sheet.size)


if __name__ == "__main__":
    main()