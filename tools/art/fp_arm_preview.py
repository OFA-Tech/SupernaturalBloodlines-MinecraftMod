"""Contact sheet of the first-person arm of GeckoLib creatures (FirstPersonGeoArm), drawn offline from the Tensura geo files, no game.

The arm chain is chosen by the same rules as ArmChain.java / HandBones.java (a Python copy: tools/art/fp_arm_preview.py --check compares it with the lists the Java
test pins) and placed like ShoulderPose.java (pivot on the shoulder, hanging down, scaled to 12 px within 0.35..2 when the arm is not 9..16 px long), then seen as
the vanilla first person sees an arm at rest (ItemInHandRenderer.renderPlayerArm, 70 degree fov). Per creature, left to right: the chain alone from the front with
the player's 4x12 arm beside it, and the first-person view. Textures are the creature's (box UV, nearest, approximate: a flipped face is possible).
A creature with no arm chain (direwolf, slime) gets a panel saying so: it keeps the coloured player arm.
Run: py tools/art/fp_arm_preview.py [out.png]    (default .superpowers/sdd/2026-12-06-fp-arm/fp_arm_contact_sheet.png)
Needs the Tensura jar of the test instance (TENSURA_JAR to override).
"""
import io
import json
import math
import os
import re
import sys
import zipfile
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]
SHOULDER = (ROOT / "src/main/java/net/ofatech/supernaturalbloodlines/core/raceform/ShoulderPose.java").read_text()
OUT = Path(sys.argv[1]) if len(sys.argv) > 1 and not sys.argv[1].startswith("--") else ROOT / ".superpowers/sdd/2026-12-06-fp-arm/fp_arm_contact_sheet.png"
JAR = os.environ.get("TENSURA_JAR", r"C:\Users\caiom\curseforge\minecraft\Instances\SupernaturalBloodlines\mods\tensura-neoforge-2.0.1.5.jar")


def const(name):
    return float(re.search(r"\b" + name + r"\s*=\s*([\d.]+)f", SHOULDER).group(1))


PLAYER_ARM, KEEP_MIN, KEEP_MAX, MIN_SCALE, MAX_SCALE = (const(n) for n in ("PLAYER_ARM", "KEEP_MIN", "KEEP_MAX", "MIN_SCALE", "MAX_SCALE"))
GEAR = ("armor", "armour", "saddle", "shield", "sword", "weapon", "cloth", "cape")


def normal(name):
    return re.sub(r"[^a-z]", "", name.lower())


def accepted(kind, side, initial):
    return {"item": [side + "item", "item" + side, side + "handitem", "handitem" + side],
            "hand": [side + "hand", "hand" + side, initial + "hand", "hand" + initial],
            "arm": [side + "arm", "arm" + side, side + "forearm", "forearm" + side, side + "lowerarm", "lowerarm" + side, initial + "arm", "arm" + initial]}[kind]


def pick_hand(names, left):
    side, initial = ("left", "l") if left else ("right", "r")
    for kind in ("item", "hand", "arm"):
        for n in names:
            if normal(n) in accepted(kind, side, initial):
                return n
    return None


def select(parents, left):
    """ArmChain.select: (root, set of bones) or None."""
    hand = pick_hand(list(parents), left)
    if hand is None:
        return None
    side, initial = ("left", "l") if left else ("right", "r")
    root, at, steps = None, hand, 0
    while at is not None:
        if steps > len(parents):
            return None
        if normal(at) in accepted("arm", side, initial):
            root = at
        at, steps = parents.get(at), steps + 1
    if root is None:
        return None
    children = {}
    for n, p in parents.items():
        if p is not None:
            children.setdefault(p, []).append(n)
    bones, seen, todo = [], set(), [root]
    while todo:
        b = todo.pop()
        if b in seen or any(g in b.lower() for g in GEAR):
            continue
        seen.add(b)
        bones.append(b)
        todo.extend(children.get(b, []))
    return root, set(bones)


def scale_for(length):
    if not length > 0 or length == math.inf or KEEP_MIN <= length <= KEEP_MAX:
        return 1.0
    return max(MIN_SCALE, min(MAX_SCALE, PLAYER_ARM / length))


def rot_matrix(r):
    x, y, z = (math.radians(a) for a in r)
    cx, sx, cy, sy, cz, sz = math.cos(x), math.sin(x), math.cos(y), math.sin(y), math.cos(z), math.sin(z)
    rx = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
    ry = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    rz = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])
    return rz @ ry @ rx


def cube_quads(cube, tex_size, transforms):
    """Quads (4 baked-frame points, 4 uvs in px, face tag) of a bedrock cube; transforms = [(pivot, rotation)] of the bone chain, innermost first."""
    ox, oy, oz = cube["origin"]
    w, h, d = cube["size"]
    inf = cube.get("inflate", 0)
    x0, y0, z0, x1, y1, z1 = ox - inf, oy - inf, oz - inf, ox + w + inf, oy + h + inf, oz + d + inf
    uv = cube.get("uv", [0, 0])
    if isinstance(uv, dict):
        regions = {f: (v["uv"][0], v["uv"][1], v.get("uv_size", [0, 0])[0], v.get("uv_size", [0, 0])[1]) for f, v in uv.items()}
    else:
        u, v = uv
        regions = {"up": (u + d, v, w, d), "down": (u + d + w, v, w, d), "east": (u, v + d, d, h), "north": (u + d, v + d, w, h),
                   "west": (u + d + w, v + d, d, h), "south": (u + d + w + d, v + d, w, h)}
    faces = {"north": [(x1, y1, z0), (x0, y1, z0), (x0, y0, z0), (x1, y0, z0)], "south": [(x0, y1, z1), (x1, y1, z1), (x1, y0, z1), (x0, y0, z1)],
             "east": [(x1, y1, z1), (x1, y1, z0), (x1, y0, z0), (x1, y0, z1)], "west": [(x0, y1, z0), (x0, y1, z1), (x0, y0, z1), (x0, y0, z0)],
             "up": [(x1, y1, z1), (x0, y1, z1), (x0, y1, z0), (x1, y1, z0)], "down": [(x1, y0, z0), (x0, y0, z0), (x0, y0, z1), (x1, y0, z1)]}
    if "rotation" in cube:
        transforms = [(cube.get("pivot", [0, 0, 0]), cube["rotation"])] + transforms
    out = []
    for face, pts in faces.items():
        if face not in regions:
            continue
        ru, rv, rw, rh = regions[face]
        uvs = [(ru, rv), (ru + rw, rv), (ru + rw, rv + rh), (ru, rv + rh)]
        world = []
        for p in pts:
            q = np.array(p, float)
            for pivot, rot in transforms:
                pv = np.array(pivot, float)
                q = rot_matrix(rot) @ (q - pv) + pv
            world.append((-q[0], q[1], q[2]))
        out.append((world, uvs, face))
    return out


def load(name):
    z = zipfile.ZipFile(JAR)
    geo = json.loads(z.read(f"assets/tensura/geo/entity/{name}.geo.json"))["minecraft:geometry"][0]
    return z, geo, {b["name"]: b for b in geo["bones"]}


def chain_geometry(bones, chain, size):
    """Quads of the chain's bones, with each bone's rest rotation and its parents' inside the chain."""
    root, names = chain
    quads = []

    def at(name, transforms):
        b = bones[name]
        mine = ([(b.get("pivot", [0, 0, 0]), b["rotation"])] if "rotation" in b else []) + transforms
        if name in names:
            for c in b.get("cubes", []):
                quads.extend(cube_quads(c, size, mine))
        for k, v in bones.items():
            if v.get("parent") == name and k in names:
                at(k, mine)

    at(root, [])
    return quads


def texture(z, path):
    return np.array(Image.open(io.BytesIO(z.read(path))).convert("RGBA"))


SHADE = {"up": 1.0, "down": 0.55, "north": 0.82, "south": 0.82, "east": 0.7, "west": 0.7}


def raster(quads, tex, tex_size, to_view, project, w, h, bg):
    img = np.zeros((h, w, 3), np.uint8)
    img[:] = bg
    zbuf = np.full((h, w), 1e9)
    th, tw = tex.shape[:2]
    for pts, uvs, face in quads:
        vs = [to_view(p) for p in pts]
        sp = [project(v) for v in vs]
        for tri in ((0, 1, 2), (0, 2, 3)):
            (x0, y0, z0), (x1, y1, z1), (x2, y2, z2) = [sp[i] for i in tri]
            den = (y1 - y2) * (x0 - x2) + (x2 - x1) * (y0 - y2)
            if abs(den) < 1e-9:
                continue
            xa, xb = max(0, int(min(x0, x1, x2))), min(w - 1, int(max(x0, x1, x2)) + 1)
            ya, yb = max(0, int(min(y0, y1, y2))), min(h - 1, int(max(y0, y1, y2)) + 1)
            if xa > xb or ya > yb:
                continue
            gx, gy = np.meshgrid(np.arange(xa, xb + 1) + 0.5, np.arange(ya, yb + 1) + 0.5)
            a = ((y1 - y2) * (gx - x2) + (x2 - x1) * (gy - y2)) / den
            b = ((y2 - y0) * (gx - x2) + (x0 - x2) * (gy - y2)) / den
            c = 1 - a - b
            inside = (a >= -1e-6) & (b >= -1e-6) & (c >= -1e-6)
            i0, i1, i2 = tri
            u = a * uvs[i0][0] + b * uvs[i1][0] + c * uvs[i2][0]
            v = a * uvs[i0][1] + b * uvs[i1][1] + c * uvs[i2][1]
            tx = np.clip((u * tw / tex_size[0]).astype(int), 0, tw - 1)
            ty = np.clip((v * th / tex_size[1]).astype(int), 0, th - 1)
            texel = tex[ty, tx]
            depth = a * z0 + b * z1 + c * z2
            sub = zbuf[ya:yb + 1, xa:xb + 1]
            win = inside & (depth < sub) & (texel[..., 3] > 8)
            sub[win] = depth[win]
            img[ya:yb + 1, xa:xb + 1][win] = (texel[..., :3][win] * SHADE[face]).astype(np.uint8)
    return Image.fromarray(img)


def first_person_matrix():
    def T(x, y, z):
        m = np.eye(4); m[:3, 3] = (x, y, z); return m

    def R(axis, deg):
        a = math.radians(deg); c, s = math.cos(a), math.sin(a); m = np.eye(4)
        if axis == "x": m[1, 1], m[1, 2], m[2, 1], m[2, 2] = c, -s, s, c
        if axis == "y": m[0, 0], m[0, 2], m[2, 0], m[2, 2] = c, s, -s, c
        if axis == "z": m[0, 0], m[0, 1], m[1, 0], m[1, 1] = c, -s, s, c
        return m

    # renderPlayerArm at rest (equip 1, swing 0), then the arm part at the shoulder of the classic arm
    return T(0.64, -0.6, -0.72) @ R("y", 45) @ T(-1, 3.6, 3.5) @ R("z", 120) @ R("x", 200) @ R("y", -135) @ T(5.6, 0, 0) @ T(-5 / 16, 2 / 16, 0)


FP = first_person_matrix()


def shoulder_frame(p, pivot, s):
    return (-s * (p[0] - pivot[0]), -s * (p[1] - pivot[1]), s * (p[2] - pivot[2]))


def fp_view(pivot, s):
    def to_view(p):
        q = shoulder_frame(p, pivot, s)
        wv = FP @ np.array([q[0] / 16, q[1] / 16, q[2] / 16, 1.0])
        return np.array([wv[0], -wv[1], -wv[2]])
    return to_view


def project_fp(w, h):
    f = 1.0 / math.tan(math.radians(35)) * (h / 2)
    return lambda v: (w / 2 + f * v[0] / v[2], h / 2 + f * v[1] / v[2], v[2])


def project_front(w, h, k, cx, cy):
    return lambda v: (w / 2 + (v[0] - cx) * k, h / 2 - (v[1] - cy) * k, -v[2])


def player_arm_quads(cx, k):
    x0, x1, y0, y1, z0, z1 = cx - 2, cx + 2, 0, 12, -2, 2
    skin = (196, 150, 120)
    quads = []
    for face, pts in {"north": [(x1, y1, z0), (x0, y1, z0), (x0, y0, z0), (x1, y0, z0)]}.items():
        quads.append((pts, [(0, 0), (1, 0), (1, 1), (0, 1)], face))
    return quads, skin


def creature_panel(z, name, tex_path, title, pw=420, ph=300):
    z, geo, bones = load(name)
    size = (geo["description"]["texture_width"], geo["description"]["texture_height"])
    parents = {n: b.get("parent") for n, b in bones.items()}
    tex = texture(z, tex_path)
    right = select(parents, False)
    canvas = Image.new("RGB", (pw * 2, ph + 54), (138, 146, 160))
    d = ImageDraw.Draw(canvas)
    d.text((8, 6), title, fill=(255, 255, 255))
    if right is None:
        d.text((8, 22), "no arm bone chain: keeps the coloured player-shaped arm (FirstPersonHand)", fill=(255, 255, 255))
        d.text((8, 36), f"bones: {', '.join(sorted(parents)[:10])}...", fill=(255, 255, 255))
        return canvas
    quads = chain_geometry(bones, right, size)
    ys = [p[1] for q in quads for p in q[0]]
    length = (max(ys) - min(ys)) if ys else 0
    s = scale_for(length)
    pivot = bones[right[0]].get("pivot", [0, 0, 0])
    pivot = (-pivot[0], pivot[1], pivot[2])
    d.text((8, 22), f"chain {sorted(right[1])}", fill=(255, 255, 255))
    d.text((8, 36), f"root {right[0]}   arm length {length:.1f} px   scale {s:.2f}", fill=(255, 255, 255))
    # panel 1: the chain alone from the front, with the player's 4 x 12 arm next to it, both hanging from the pivot, 7 px per px
    k = 7.0
    front = Image.new("RGB", (pw, ph), (138, 146, 160))
    fd = ImageDraw.Draw(front)
    view = raster(quads, tex, size, lambda p: np.array(p, float), project_front(pw, ph, k, pivot[0], pivot[1] - 6), pw, ph, (138, 146, 160))
    front.paste(view)
    px = pw / 2 + 60
    top = ph / 2 - (0 - 6) * 0 - 0
    fd.rectangle([px - 2 * k, ph / 2 - 6 * k * -1 - 12 * k - 0, px + 2 * k, ph / 2 - 6 * k * -1], outline=(255, 255, 255))
    fd.text((px - 30, 8), "player arm", fill=(255, 255, 255))
    canvas.paste(front, (0, 54))
    # panel 2: first person
    fp = raster(quads, tex, size, fp_view(pivot, s), project_fp(pw, ph), pw, ph, (110, 120, 135))
    canvas.paste(fp, (pw, 54))
    return canvas


def player_only(pw=420, ph=300):
    return None


CREATURES = [
    ("lizardman", "assets/tensura/textures/entity/lizardman/lizardman_green.png", "tensura:lizardman (real arm)"),
    ("orc", "assets/tensura/textures/entity/orc/orc_baked.png", "tensura:orc (real arm; lower arm and hand bones)"),
    ("orc_lord", "assets/tensura/textures/entity/orc/orc_lord.png", "tensura:orc_lord (real arm, 34 px long: brought down to 12)"),
    ("war_gnome", "assets/tensura/textures/entity/war_gnome/war_gnome.png", "tensura:war_gnome (real arm; shield, sword and cloth left out)"),
    ("giant_bear", "assets/tensura/textures/entity/bear/giant_bear.png", "tensura:giant_bear (real arm)"),
    ("direwolf", "assets/tensura/textures/entity/direwolf/direwolf.png", "tensura:direwolf (fallback)"),
]


def check():
    """The Python selection agrees with the trees ArmChainTest pins."""
    lizard = {"All": None, "body": "All", "rightArm": "body", "MiscRA": "rightArm", "rightItem": "MiscRA", "rightArmArmor": "MiscRA"}
    assert select(lizard, False) == ("rightArm", {"rightArm", "MiscRA", "rightItem"}), select(lizard, False)
    orc = {"Chest": None, "RightArm": "Chest", "MiscRightArm": "RightArm", "RightArmLower": "MiscRightArm", "RightHand": "RightArmLower", "RightArmArmor": "MiscRightArm"}
    assert select(orc, False) == ("RightArm", {"RightArm", "MiscRightArm", "RightArmLower", "RightHand"}), select(orc, False)
    assert select({"body": None, "head": "body"}, False) is None
    print("python selection agrees with ArmChainTest")


def main():
    if "--check" in sys.argv:
        check()
        return
    check()
    z = zipfile.ZipFile(JAR)
    panels = [creature_panel(z, n, t, title) for n, t, title in CREATURES]
    w, h = panels[0].size
    sheet = Image.new("RGB", (w, h * len(panels)))
    for i, p in enumerate(panels):
        sheet.paste(p, (0, i * h))
    OUT.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(OUT)
    print(OUT, sheet.size)
    names = {}
    for f in zipfile.ZipFile(JAR).namelist():
        m = re.match(r"assets/tensura/geo/entity/([^/]+)\.geo\.json$", f)
        if m:
            _, geo, bones = load(m.group(1))
            parents = {n: b.get("parent") for n, b in bones.items()}
            names[m.group(1)] = (select(parents, False) is not None, select(parents, True) is not None)
    real = sorted(n for n, (r, l) in names.items() if r and l)
    one = sorted(n for n, (r, l) in names.items() if r != l)
    none = sorted(n for n, (r, l) in names.items() if not r and not l)
    (OUT.parent / "fp_arm_models.txt").write_text("real arm (both sides):\n" + "\n".join(real) + "\n\none side only:\n" + "\n".join(one) + "\n\nno chain (coloured arm):\n" + "\n".join(none) + "\n")
    print(len(real), "real,", len(one), "one side,", len(none), "fallback")


if __name__ == "__main__":
    main()
