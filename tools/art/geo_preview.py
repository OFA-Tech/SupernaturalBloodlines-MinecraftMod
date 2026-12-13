"""Offline preview of one of our race-form bodies: the geometry JSON and texture as the game draws them (ModelPart's box UV, bone transforms, PartRamps colours).
Painter's algorithm over texel quads, flat light per face. Not the game renderer: use DevShots to confirm, this is for fast iteration from any angle.

  py tools/art/geo_preview.py <body> <out.png> [--views front,left,...] [--size 384] [--hide bone,bone] [--show prefix,prefix] [--tint scales,underside,membrane]

Views: front back left right top bottom d1 d2 d3 d4 (diagonals: front-left, front-right, back-right, back-left) or az:el in degrees.
--show keeps only the variant bones whose names start with these (the others of a variant slot are hidden), as the gallery's choices do.
"""
import json
import math
import sys
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "src/main/resources/assets/supernaturalbloodlines"
VIEWS = {"front": (0, 8), "back": (180, 8), "left": (90, 5), "right": (-90, 5), "top": (0, 89), "bottom": (0, -89),
         "d1": (45, 18), "d2": (-45, 18), "d3": (-135, 18), "d4": (135, 18)}
# the drake's variant bones, and the reference look's choices (ShowLooks defaults: swept horns, tall spines, great wings, spined tail)
DRAKE_VARIANTS = ["drake_swept", "drake_lyre", "drake_lance", "drake_jagged", "drake_ridge", "drake_saw", "drake_tall", "tail_spined", "tail_rising", "tail_low",
                  "wing_great", "wing_bat", "wing_falcon", "wing_mantle"]
DRAKE_DEFAULT = ["drake_swept", "drake_tall", "tail_spined", "wing_great"]
# the drake's three painted ramps (ShowLooks.paint): shade colours to (channel, lift percent)
PAINTED = {0x485c80: (0, 36), 0x293955: (0, 16), 0x19243b: (0, 0), 0x10162a: (0, -30), 0xe6f7ff: (1, 36), 0xb1cee1: (1, 16), 0x86a8c7: (1, 0), 0x5978a1: (1, -30),
           0x97cfea: (2, 36), 0x67a9d6: (2, 16), 0x467bb2: (2, 0), 0x2c5088: (2, -30)}


COAL = [0x364665, 0x222c44, 0x12192c, 0x0a1020]
MIDNIGHT = [0x485c80, 0x293955, 0x19243b, 0x10162a]
SAIL = [0x97cfea, 0x67a9d6, 0x467bb2, 0x2c5088]
ARMOUR = [0x33435f, 0x202a41, 0x111829, 0x091020]
HEAD = [0x34445f, 0x212b43, 0x11182b, 0x0a0f1f]
SPECK = [0x6aaad5, 0x4a7db1]
VEIN = [0xc8e9fb, 0xa9d6f0]


def channels(rgb, storm):
    """The drake's own channels as ShowLooks.paint maps them: the Storm blue preset (storm) or the others (black steel and teal: in the scale colour)."""
    for ramp, out in ((ARMOUR, COAL if storm else MIDNIGHT), (HEAD, COAL if storm else MIDNIGHT)):
        if rgb in ramp:
            return out[ramp.index(rgb)]
    if rgb in SPECK:
        return (SAIL if storm else MIDNIGHT)[SPECK.index(rgb) + 1]
    if rgb in VEIN:
        return SAIL[VEIN.index(rgb) + 1]
    return rgb


def paint(rgb, tints):
    if not tints or rgb not in PAINTED or tints[PAINTED[rgb][0]] < 0:
        return rgb
    target, lift = tints[PAINTED[rgb][0]], PAINTED[rgb][1]
    out = 0
    for shift in (0, 8, 16):
        ch = target >> shift & 255
        out |= (ch + (255 - ch if lift > 0 else ch) * lift // 100) << shift
    return out


EYE_MARKERS = {0xfe01a1: 0xff641e, 0xfe02a2: 0xff641e, 0xfe03a3: 0xff641e, 0xfe04a4: 0xff641e, 0xfe11b1: 0xb8321a, 0xfe12b2: 0xb8321a, 0xfe13b3: 0xb8321a, 0xfe14b4: 0xb8321a}


def ramps(name):
    data = json.loads((ASSETS / "race_forms/part_ramps.json").read_text())
    for names, parts in data.items():
        if name in names.split():
            out = {}
            for part, ramp in enumerate(parts):
                for shade, rgb in enumerate(ramp.split()):
                    out[252 - 48 * shade - part] = int(rgb, 16)
            return out
    return {}


def rot(m, rx, ry, rz):
    """m * Rz * Ry * Rx (ModelPart.translateAndRotate: rotationZYX)."""
    cx, sx, cy, sy, cz, sz = math.cos(rx), math.sin(rx), math.cos(ry), math.sin(ry), math.cos(rz), math.sin(rz)
    rxm = [[1, 0, 0], [0, cx, -sx], [0, sx, cx]]
    rym = [[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]]
    rzm = [[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]]
    return mul(mul(mul(m, rzm), rym), rxm)


def mul(a, b):
    return [[sum(a[i][k] * b[k][j] for k in range(3)) for j in range(3)] for i in range(3)]


def app(m, t, v):
    return [t[i] + sum(m[i][k] * v[k] for k in range(3)) for i in range(3)]


def quads(geo, tex, colours, visible, tints=None):
    W, H = tex.size
    px = tex.load()
    out = []

    def bone(b, m, t):
        p = b["pivot"]
        t2 = app(m, t, p)
        r = b.get("rotation", [0, 0, 0])
        m2 = rot(m, *r)
        if visible(b["name"]):
            for c in b.get("cubes", []):
                cube(c, m2, t2)
            for k in b.get("children", []):
                bone(k, m2, t2)

    def cube(c, m, t):
        (x0, y0, z0), (dx, dy, dz), (u, v) = c["origin"], c["size"], c["uv"]
        g = c.get("inflate", 0)
        x1, y1, z1 = x0 + dx + g, y0 + dy + g, z0 + dz + g
        x0, y0, z0 = x0 - g, y0 - g, z0 - g
        if c.get("mirror"):
            x0, x1 = x1, x0
        V = lambda x, y, z: (x, y, z)
        v7, v_, v1, v2 = V(x0, y0, z0), V(x1, y0, z0), V(x1, y1, z0), V(x0, y1, z0)
        v3, v4, v5, v6 = V(x0, y0, z1), V(x1, y0, z1), V(x1, y1, z1), V(x0, y1, z1)
        f4, f5, f6, f7 = u, u + dz, u + dz + dx, u + dz + dx + dx
        f8, f9 = u + dz + dx + dz, u + dz + dx + dz + dx
        f10, f11, f12 = v, v + dz, v + dz + dy
        for verts, u1, v1_, u2, v2_ in (((v4, v3, v7, v_), f5, f10, f6, f11), ((v1, v2, v6, v5), f6, f11, f7, f10), ((v7, v3, v6, v2), f4, f11, f5, f12),
                                        ((v_, v7, v2, v1), f5, f11, f6, f12), ((v4, v_, v1, v5), f6, f11, f8, f12), ((v3, v4, v5, v6), f8, f11, f9, f12)):
            # corners: 0 at (u2,v1), 1 at (u1,v1), 2 at (u1,v2), 3 at (u2,v2)
            P = [app(m, t, list(vv)) for vv in verts]
            nu, nv = max(1, math.ceil(abs(u2 - u1) - 1e-6)), max(1, math.ceil(abs(v2_ - v1_) - 1e-6))

            def at(s, w):  # s from u1 (0) to u2 (1), w from v1 (0) to v2 (1)
                a = [P[1][i] + (P[0][i] - P[1][i]) * s for i in range(3)]
                b = [P[2][i] + (P[3][i] - P[2][i]) * s for i in range(3)]
                return [a[i] + (b[i] - a[i]) * w for i in range(3)]
            e1 = [P[0][i] - P[1][i] for i in range(3)]
            e2 = [P[2][i] - P[1][i] for i in range(3)]
            n = [e1[1] * e2[2] - e1[2] * e2[1], e1[2] * e2[0] - e1[0] * e2[2], e1[0] * e2[1] - e1[1] * e2[0]]
            for i in range(nu):
                for j in range(nv):
                    tu = min(W - 1, max(0, int(u1 + (u2 - u1) * (i + .5) / nu)))
                    tv = min(H - 1, max(0, int(v1_ + (v2_ - v1_) * (j + .5) / nv)))
                    r, g, bb, a = px[tu, tv]
                    if a < 8:
                        continue
                    rgb = (r << 16) | (g << 8) | bb
                    if r == g == bb and r in colours:
                        rgb = colours[r]
                    vein = rgb in VEIN
                    k = (0.7 if VEIN.index(rgb) == 0 else 0.45) if vein else 0
                    rgb = paint(channels(EYE_MARKERS.get(rgb, rgb), bool(tints)), tints)
                    if vein:  # the glow layer: added on top, full-bright
                        glow = paint(SAIL[0], tints)
                        rgb = sum(min(255, ((rgb >> s) & 255) + int(((glow >> s) & 255) * k)) << s for s in (0, 8, 16)) | 0x1000000
                    s0, s1, w0, w1 = i / nu, (i + 1) / nu, j / nv, (j + 1) / nv
                    out.append(([at(s0, w0), at(s1, w0), at(s1, w1), at(s0, w1)], rgb, n))

    I = [[1, 0, 0], [0, 1, 0], [0, 0, 1]]
    for mount in geo["mounts"]:
        for b in mount["bones"]:
            bone(b, I, [0, 0, 0])
    return out


def render(qs, az, el, size, bg=(154, 164, 184)):
    # model space (y down, front -z) to world (y up, facing +z): x, 1.5 - y, -z (ModelBodies.bodyFrame at body yaw 0)
    W = lambda p: (p[0] / 16, 1.5 - p[1] / 16, -p[2] / 16)
    a, e = math.radians(az), math.radians(el)
    fwd = (-math.sin(a) * math.cos(e), -math.sin(e), -math.cos(a) * math.cos(e))  # camera looks along fwd; az 0 = from the front (+z)
    up0 = (0, 1, 0) if abs(el) < 80 else (0, 0, -1 if el > 0 else 1)
    right = norm(cross(fwd, up0))
    up = cross(right, fwd)
    pts = [W(p) for q in qs for p in q[0]]
    centre = [(max(p[i] for p in pts) + min(p[i] for p in pts)) / 2 for i in range(3)]
    proj = lambda p: (dot(sub(p, centre), right), dot(sub(p, centre), up), dot(sub(p, centre), fwd))
    flat = [[proj(W(p)) for p in q[0]] for q in qs]
    span = max(max(abs(c[0]) for f in flat for c in f), max(abs(c[1]) for f in flat for c in f)) * 2.1
    k = size / span
    img = Image.new("RGB", (size, size), bg)
    d = ImageDraw.Draw(img)
    L1, L2 = norm((0.2, 1.0, -0.7)), norm((-0.2, 1.0, 0.7))
    order = sorted(range(len(qs)), key=lambda i: -sum(c[2] for c in flat[i]))
    for i in order:
        f = flat[i]
        n = norm((qs[i][2][0], -qs[i][2][1], -qs[i][2][2]))
        light = 0.4 + 0.6 * min(1.0, max(abs(dot(n, L1)), abs(dot(n, L2))))
        rgb = qs[i][1]
        if rgb & 0x1000000:  # full-bright
            light = 1.0
        col = tuple(int(((rgb >> s) & 255) * light) for s in (16, 8, 0))
        d.polygon([(size / 2 + c[0] * k, size / 2 - c[1] * k) for c in f], fill=col)
    return img


def cross(a, b):
    return (a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])


def dot(a, b):
    return sum(x * y for x, y in zip(a, b))


def sub(a, b):
    return [x - y for x, y in zip(a, b)]


def norm(a):
    m = math.sqrt(dot(a, a)) or 1
    return tuple(x / m for x in a)


def main(argv):
    name, out = argv[0], argv[1]
    opts = dict(zip(argv[2::2], argv[3::2]))
    geo = json.loads((ASSETS / f"race_forms/geo/models/{name}.json").read_text())
    tex = Image.open(ASSETS / f"textures/entity/race_forms/models/{name}.png").convert("RGBA")
    show = opts.get("--show", ",".join(DRAKE_DEFAULT)).split(",")
    hide = set(opts.get("--hide", "").split(","))
    visible = lambda b: b not in hide and not any((b == v or b.startswith(v + "_")) and not any(b.startswith(s) for s in show) for v in DRAKE_VARIANTS)
    tints = [int(t, 16) for t in opts['--tint'].split(',')] if '--tint' in opts else None
    qs = quads(geo, tex, ramps(name), visible, tints)
    size = int(opts.get("--size", 384))
    views = opts.get("--views", "front,left,back,d1").split(",")
    sheet = Image.new("RGB", (size * len(views), size))
    for i, v in enumerate(views):
        az, el = VIEWS[v] if v in VIEWS else map(float, v.split(":"))
        sheet.paste(render(qs, az, el, size), (i * size, 0))
    sheet.save(out)


if __name__ == "__main__":
    main(sys.argv[1:])
