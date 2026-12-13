"""A quick picture of a race-form piece or body from its exported geometry JSON and texture, drawn the way Minecraft builds its cubes (box UV, y down), so a
shape can be judged without starting the game. Not the game's renderer: no lighting beyond a little face shading, translucency blended roughly.

  py tools/art/geo_preview_pieces.py out.png NAME [NAME ...] [--tint RRGGBB] [--k 10]

NAME is a piece (geo/pieces) or a body (geo/models); a piece is drawn on a grey stand-in player. Views: front, side, back three-quarter, back, top.
"""
import json
import math
import sys
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "src/main/resources/assets/supernaturalbloodlines"
PARTS = {"head": (0, 0, 0), "body": (0, 0, 0), "right_arm": (-5, 2, 0), "left_arm": (5, 2, 0), "right_leg": (-1.9, 12, 0), "left_leg": (1.9, 12, 0), "root": (0, 0, 0)}
PLAYER = [((-4, -8, -4), (8, 8, 8), (150, 158, 176)), ((-4, 0, -2), (8, 12, 4), (110, 118, 140)), ((-8, 0, -2), (4, 12, 4), (100, 108, 130)),
          ((4, 0, -2), (4, 12, 4), (100, 108, 130)), ((-3.9, 12, -2), (4, 12, 4), (90, 98, 120)), ((-0.1, 12, -2), (4, 12, 4), (90, 98, 120))]
VIEWS = [("front", 0), ("side", 90), ("back 3/4", 145), ("back", 180), ("top", None)]


def rot(v, r):
    x, y, z = v
    rx, ry, rz = r
    # ModelPart: rotationZYX(z, y, x), so x is applied first
    c, s = math.cos(rx), math.sin(rx)
    y, z = y * c - z * s, y * s + z * c
    c, s = math.cos(ry), math.sin(ry)
    x, z = x * c + z * s, -x * s + z * c
    c, s = math.cos(rz), math.sin(rz)
    x, y = x * c - y * s, x * s + y * c
    return (x, y, z)


def faces_of(origin, size, uv, inflate=0.0, mirror=False):
    """The six faces of a box-UV cube as (4 vertices, u1, v1, u2, v2), as net.minecraft.client.model.geom.ModelPart.Cube makes them."""
    dx, dy, dz = size
    u, v = uv
    x0, y0, z0 = origin[0] - inflate, origin[1] - inflate, origin[2] - inflate
    x1, y1, z1 = origin[0] + dx + inflate, origin[1] + dy + inflate, origin[2] + dz + inflate
    if mirror:
        x0, x1 = x1, x0
    p = [(x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0), (x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1)]
    ddx, ddy, ddz = math.floor(dx), math.floor(dy), math.floor(dz)
    j, k, l, m, n, o = u, u + ddz, u + ddz + ddx, u + ddz + ddx + ddx, u + ddz + ddx + ddz, u + ddz + ddx + ddz + ddx
    pp, q, r = v, v + ddz, v + ddz + ddy
    out = [([p[5], p[4], p[0], p[1]], k, pp, l, q, 0.55), ([p[2], p[3], p[7], p[6]], l, q, m, pp, 1.0),
           ([p[0], p[4], p[7], p[3]], j, q, k, r, 0.8), ([p[1], p[0], p[3], p[2]], k, q, l, r, 0.92),
           ([p[5], p[1], p[2], p[6]], l, q, n, r, 0.8), ([p[4], p[5], p[6], p[7]], n, q, o, r, 0.72)]
    if mirror:
        out = [(f, u2, v1, u1, v2, sh) for f, u1, v1, u2, v2, sh in out]
    return out


def collect(geo, tex, tint, quads, kind):
    for mount in geo["mounts"]:
        base = PARTS.get(mount["attach"], (0, 0, 0))

        def walk(b, frame):
            # frame: list of (pivot, rotation) from the outside in
            pv = b["pivot"]
            here = frame + [(tuple(pv), tuple(b.get("rotation", (0, 0, 0))))]
            for c in b.get("cubes", []):
                for verts, u1, v1, u2, v2, shade in faces_of(c["origin"], c["size"], c["uv"], c.get("inflate", 0.0), c.get("mirror", False)):
                    world = []
                    for vtx in verts:
                        w = vtx
                        for pivot, r in reversed(here):
                            w = rot(w, r)
                            w = (w[0] + pivot[0], w[1] + pivot[1], w[2] + pivot[2])
                        world.append((w[0] + base[0], w[1] + base[1], w[2] + base[2]))
                    quads.append((world, u1, v1, u2, v2, shade, tex, tint))
            for kid in b.get("children", []):
                walk(kid, here)

        for b in mount["bones"]:
            walk(b, [])


def texel_quads(quad):
    world, u1, v1, u2, v2, shade, tex, tint = quad
    V0, V1, V2, V3 = world
    nu, nv = abs(int(round(u2 - u1))), abs(int(round(v2 - v1)))
    lerp = lambda a, b, t: tuple(a[i] + (b[i] - a[i]) * t for i in range(3))
    at = lambda s, t: lerp(lerp(V1, V0, s), lerp(V2, V3, s), t)
    su, sv = (1 if u2 >= u1 else -1), (1 if v2 >= v1 else -1)
    for i in range(nu):
        for j in range(nv):
            tx = int(u1) + i * su - (1 if su < 0 else 0)
            ty = int(v1) + j * sv - (1 if sv < 0 else 0)
            if tex is None:
                col = tint + (255,)
            else:
                if not (0 <= tx < tex.width and 0 <= ty < tex.height):
                    continue
                r, g, b, a = tex.getpixel((tx, ty))
                if a == 0:
                    continue
                col = (r * tint[0] // 255, g * tint[1] // 255, b * tint[2] // 255, a)
            col = (int(col[0] * shade), int(col[1] * shade), int(col[2] * shade), col[3])
            s0, s1, t0, t1 = i / nu, (i + 1) / nu, j / nv, (j + 1) / nv
            yield [at(s0, t0), at(s1, t0), at(s1, t1), at(s0, t1)], col


def render(quads, yaw, k, size):
    img = Image.new("RGBA", size, (154, 164, 184, 255))
    draw = ImageDraw.Draw(img)
    cx, cy = size[0] / 2, size[1] * 0.62
    polys = []
    for q in quads:
        for pts, col in texel_quads(q):
            if yaw is None:  # from above, the front at the bottom
                sp = [(cx + p[0] * k, size[1] / 2 - p[2] * k) for p in pts]
                depth = sum(p[1] for p in pts) / 4
            else:
                a = math.radians(yaw)
                rp = [(p[0] * math.cos(a) - p[2] * math.sin(a), p[1], p[0] * math.sin(a) + p[2] * math.cos(a)) for p in pts]
                sp = [(cx + p[0] * k, cy + (p[1] - 12) * k) for p in rp]
                depth = sum(p[2] for p in rp) / 4
            polys.append((-depth, sp, col))
    polys.sort(key=lambda t: t[0])
    for _, sp, col in polys:
        if col[3] >= 250:
            draw.polygon(sp, fill=col[:3])
        else:
            mx, my = int(sum(p[0] for p in sp) / 4), int(sum(p[1] for p in sp) / 4)
            if 0 <= mx < size[0] and 0 <= my < size[1]:
                under = img.getpixel((mx, my))
                a = col[3] / 255
                draw.polygon(sp, fill=tuple(int(col[i] * a + under[i] * (1 - a)) for i in range(3)))
    return img


def main():
    args = sys.argv[1:]
    out = Path(args.pop(0))
    tint, k = None, 10
    names = []
    while args:
        a = args.pop(0)
        if a == "--tint":
            tint = args.pop(0)
        elif a == "--k":
            k = float(args.pop(0))
        else:
            names.append(a)
    quads = []
    piece = False
    for name in names:
        kind = "pieces" if (ASSETS / "race_forms/geo/pieces" / (name + ".json")).exists() else "models"
        piece = piece or kind == "pieces"
        geo = json.loads((ASSETS / "race_forms/geo" / kind / (name + ".json")).read_text(encoding="utf-8"))
        tex = Image.open(ASSETS / "textures/entity/race_forms" / kind / (name + ".png")).convert("RGBA")
        t = int(tint or geo.get("tint", "#ffffff").lstrip("#"), 16)
        collect(geo, tex, ((t >> 16) & 255, (t >> 8) & 255, t & 255), quads, kind)
    if piece:
        legs = not any(n.endswith(("_lower", "_trail", "_trail_coil", "_trails", "_trails_spray")) for n in names)
        for o, s, col in PLAYER if legs else PLAYER[:4]:
            for verts, u1, v1, u2, v2, shade in faces_of(o, s, (0, 0)):
                quads.append((verts, 0, 0, 1, 1, shade, None, col))
    size = (int(k * 34), int(k * 46))
    sheet = Image.new("RGBA", (size[0] * len(VIEWS), size[1]), (0, 0, 0, 255))
    for i, (label, yaw) in enumerate(VIEWS):
        view = render(quads, yaw, k, size)
        ImageDraw.Draw(view).text((4, 4), label, fill=(20, 20, 30))
        sheet.paste(view, (i * size[0], 0))
    out.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(out)
    print(out)


if __name__ == "__main__":
    main()
