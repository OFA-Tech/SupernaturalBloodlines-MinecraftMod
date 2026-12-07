"""Contact sheet of the worn ring, our existing models/curio/*.json, in their placement and scale from RingPose.java (placeholder-art check for the owner).

Nothing here is a second source of numbers: SCALE, Y, STONE_REACH, ARMOR_SHELL, MAX_SCALE, MODEL_SPAN are read out of RingPose.java and the cubes and
palette colours out of the shipped models and textures. A z-buffer projection of the cubes (no game), one panel each:
  row 1  third person, seen from outside the arm (right arm; the front of the player is to the right): wide arm, slim arm, chest armor on
  row 2  third person, a three-quarter view from the front and outside: wide, slim, chest armor
  row 3  first person (the pose of ItemInHandRenderer.renderPlayerArm at rest, 70 degree fov): wide, slim, and a creature hand 8 px thick
Run: py tools/art/ring_signet_preview.py [out.png] [ring]     (default .superpowers/sdd/2026-12-06-ring-signet/ring_signet_contact_sheet.png, sun_ring)
"""
import json
import math
import re
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "src/main/resources/assets/supernaturalbloodlines"
POSE = (ROOT / "src/main/java/net/ofatech/supernaturalbloodlines/parts/artifacts/RingPose.java").read_text()
OUT = Path(sys.argv[1]) if len(sys.argv) > 1 else ROOT / ".superpowers/sdd/2026-12-06-ring-signet/ring_signet_contact_sheet.png"
RING = sys.argv[2] if len(sys.argv) > 2 else "sun_ring"
K = 24                                   # screen px per model px (3 x the 8x asked for, the ring is under 3 px wide)


def const(name):
    return float(re.search(r"\b" + name + r"\s*=\s*([\d.]+)f", POSE).group(1))


SCALE, Y, REACH, SHELL = const("SCALE"), const("Y"), const("STONE_REACH"), const("ARMOR_SHELL")
MAX_SCALE, SPAN, STONE_OUT, SHARE = const("MAX_SCALE"), const("MODEL_SPAN"), const("MODEL_STONE_OUT"), const("MAX_FACE_SHARE")


def on_player(slim, armored):
    half = 1.5 if slim else 2.0
    return SCALE, half + REACH + (SHELL if armored else 0) - (half + STONE_OUT) * SCALE, -4 / 8


def on_creature(width, depth, armored):
    size = min(width, depth)
    s = min(SCALE * size / 4, MAX_SCALE, SHARE * size / SPAN)
    return s, width / 2 + REACH + (SHELL if armored else 0) - (2 + STONE_OUT) * s, -depth / 8


def face_dirs():
    return {"north": (0, 0, -1), "south": (0, 0, 1), "east": (1, 0, 0), "west": (-1, 0, 0), "up": (0, 1, 0), "down": (0, -1, 0)}


def ring_polys(slim, place, cx, cy, cz):
    """Quads of the shipped right-hand model in the arm frame (y down), placed as RingDraw.drawAt does it."""
    s, out, z = place
    name = f"curio/{RING}" + ("_slim" if slim else "")
    model = json.loads((ASSETS / f"models/{name}.json").read_text())
    tex = Image.open(ASSETS / f"textures/item/3d/curio_{RING}.png").convert("RGB")
    polys = []
    for el in model["elements"]:
        (x0, y0, z0), (x1, y1, z1) = el["from"], el["to"]
        for face, n in face_dirs().items():
            if face not in el["faces"]:
                continue
            u0, v0, u1, v1 = el["faces"][face]["uv"]
            col = tex.getpixel((int((u0 + u1) / 2), int((v0 + v1) / 2)))
            xs = x0 if n[0] < 0 else x1
            ys = y0 if n[1] < 0 else y1
            zs = z0 if n[2] < 0 else z1
            if n[0]:
                q = [(xs, y0, z0), (xs, y1, z0), (xs, y1, z1), (xs, y0, z1)]
            elif n[1]:
                q = [(x0, ys, z0), (x1, ys, z0), (x1, ys, z1), (x0, ys, z1)]
            else:
                q = [(x0, y0, zs), (x1, y0, zs), (x1, y1, zs), (x0, y1, zs)]
            pts = []
            for (mx, my, mz) in q:
                vx, vy, vz = (mx - 8) * s, (my - 8) * s, (mz - 8) * s
                pts.append((-out + vx + cx, -vy + cy, z - vz + cz))     # translate(-out, 0, z) . XP(180) . scale; centre of the arm cube at cx, cy
            polys.append((pts, (n[0], -n[1], -n[2]), col, True))
    return polys


def box_polys(x0, x1, y0, y1, z0, z1, col):
    polys = []
    for n, q in {(1, 0, 0): [(x1, y0, z0), (x1, y1, z0), (x1, y1, z1), (x1, y0, z1)], (-1, 0, 0): [(x0, y0, z0), (x0, y1, z0), (x0, y1, z1), (x0, y0, z1)],
                 (0, 1, 0): [(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)], (0, -1, 0): [(x0, y0, z0), (x1, y0, z0), (x1, y0, z1), (x0, y0, z1)],
                 (0, 0, 1): [(x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1)], (0, 0, -1): [(x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0)]}.items():
        polys.append((q, n, col, False))
    return polys


def arm_polys(width, depth, cx, armored, y0=-2.0, y1=10.0):
    hx, hz = width / 2, depth / 2
    polys = box_polys(cx - hx, cx + hx, y0, y1, -hz, hz, (196, 150, 120))
    polys += box_polys(cx - hx - 0.25, cx + hx + 0.25, y0 - 0.25, y1 + 0.25, -hz - 0.25, hz + 0.25, (172, 130, 104))
    if armored:
        polys += box_polys(cx - hx - SHELL, cx + hx + SHELL, y0 - SHELL, y1 + SHELL, -hz - SHELL, hz + SHELL, (120, 128, 148))
    return polys


def rot_y(v, deg):
    a = math.radians(deg)
    return np.array([v[0] * math.cos(a) + v[2] * math.sin(a), v[1], -v[0] * math.sin(a) + v[2] * math.cos(a)])


def ortho_view(yaw, pitch):
    """Arm frame -> (right, down, away) of a camera outside the right arm looking along +x (front of the player to the right), turned by yaw, tipped by pitch."""
    d, r, u = np.array([1.0, 0, 0]), np.array([0, 0, -1.0]), np.array([0, 1.0, 0])
    d, r, u = rot_y(d, yaw), rot_y(r, yaw), rot_y(u, yaw)
    a = math.radians(pitch)
    d, u = d * math.cos(a) + u * math.sin(a), u * math.cos(a) - d * math.sin(a)
    return lambda p: np.array([np.dot(r, p), np.dot(u, p), np.dot(d, p)]), lambda n: np.array([np.dot(r, n), np.dot(u, n), np.dot(d, n)]), False


def first_person_view():
    def T(x, y, z):
        m = np.eye(4); m[:3, 3] = (x, y, z); return m

    def R(axis, deg):
        a = math.radians(deg); c, s = math.cos(a), math.sin(a); m = np.eye(4)
        if axis == "x": m[1, 1], m[1, 2], m[2, 1], m[2, 2] = c, -s, s, c
        if axis == "y": m[0, 0], m[0, 2], m[2, 0], m[2, 2] = c, s, -s, c
        if axis == "z": m[0, 0], m[0, 1], m[1, 0], m[1, 1] = c, -s, s, c
        return m

    M = T(0.64, -0.6, -0.72) @ R("y", 45) @ T(-1, 3.6, 3.5) @ R("z", 120) @ R("x", 200) @ R("y", -135) @ T(5.6, 0, 0) @ T(-5 / 16, 2 / 16, 0)

    def pt(p):
        w = M @ np.array([p[0] / 16, p[1] / 16, p[2] / 16, 1.0])
        return np.array([w[0], -w[1], -w[2]])          # x right, y down, z away from the camera, in blocks

    def nm(n):
        w = M[:3, :3] @ np.array(n, dtype=float)
        return np.array([w[0], -w[1], -w[2]])

    return pt, nm, True


def shade(col, nv, k):
    light = np.array([-0.3, -0.45, -0.84])
    f = 0.62 + 0.38 * max(0.0, float(np.dot(nv, light) / np.linalg.norm(light)))
    f = 1 - (1 - f) * k
    return tuple(int(min(255, c * f)) for c in col)


def render(polys, view, centre, k_px, w, h):
    pt, nm, persp = view
    img = np.zeros((h, w, 3), np.uint8); img[:] = (138, 146, 160)
    zbuf = np.full((h, w), 1e9)
    f = 1.43
    ctr = pt(centre)

    def proj(v):
        if persp:
            sc = k_px * 16 * ctr[2] / f
            return w / 2 + f * (v[0] - ctr[0] * 0) / v[2] * sc - f * ctr[0] / ctr[2] * sc, h / 2 + f * v[1] / v[2] * sc - f * ctr[1] / ctr[2] * sc, v[2]
        return w / 2 + (v[0] - ctr[0]) * k_px, h / 2 + (v[1] - ctr[1]) * k_px, v[2]

    for pts, n, col, is_ring in polys:
        vs = [pt(np.array(p, dtype=float)) for p in pts]
        nv = nm(n)
        c = sum(vs) / 4
        if (np.dot(nv, c) if persp else nv[2]) >= 0:
            continue
        shaded = shade(col, nv, 0.6 if is_ring else 1.0)
        sp = [proj(v) for v in vs]
        for tri in ((0, 1, 2), (0, 2, 3)):
            (x0, y0, z0), (x1, y1, z1), (x2, y2, z2) = [sp[i] for i in tri]
            den = (y1 - y2) * (x0 - x2) + (x2 - x1) * (y0 - y2)
            if abs(den) < 1e-9:
                continue
            xmin, xmax = max(0, int(min(x0, x1, x2))), min(w - 1, int(max(x0, x1, x2)) + 1)
            ymin, ymax = max(0, int(min(y0, y1, y2))), min(h - 1, int(max(y0, y1, y2)) + 1)
            if xmin > xmax or ymin > ymax:
                continue
            gx, gy = np.meshgrid(np.arange(xmin, xmax + 1) + 0.5, np.arange(ymin, ymax + 1) + 0.5)
            a = ((y1 - y2) * (gx - x2) + (x2 - x1) * (gy - y2)) / den
            b = ((y2 - y0) * (gx - x2) + (x0 - x2) * (gy - y2)) / den
            cc = 1 - a - b
            inside = (a >= -1e-6) & (b >= -1e-6) & (cc >= -1e-6)
            depth = a * z0 + b * z1 + cc * z2 - (0.002 if is_ring else 0)
            sub = zbuf[ymin:ymax + 1, xmin:xmax + 1]
            win = inside & (depth < sub)
            sub[win] = depth[win]
            img[ymin:ymax + 1, xmin:xmax + 1][win] = shaded
    return Image.fromarray(img)


def panel(title, width, depth, slim, armored, view, creature=False):
    cx = -width / 2 + (-0.0)                       # the right arm cube: from -3..1 (classic) is centre -1, slim -0.5; a creature is drawn about 0
    cx = {False: -1.0, True: -0.5}[slim] if not creature else 0.0
    place = on_creature(width, depth, armored) if creature else on_player(slim, armored)
    polys = arm_polys(width, depth, cx, armored, y1=10.0 if not creature else 14.0)
    ring_y = (14.0 if creature else 10.0) - 1.25
    polys += ring_polys(slim, place, cx, ring_y, 0.0)
    fp = place[0] * SPAN
    stone = place[1] + (2 + STONE_OUT) * place[0] if creature else place[1] + ((1.5 if slim else 2.0) + STONE_OUT) * place[0]
    off = stone - width / 2 - (SHELL if armored else 0)
    k = K * (0.75 if creature else 1.0)
    pw, ph = int(12 * K), int(11 * K)
    im = render(polys, view, np.array([cx, ring_y - 0.8, 0.0]), k, pw, ph)
    canvas = Image.new("RGB", (pw, ph + 38), (138, 146, 160))
    canvas.paste(im, (0, 38))
    d = ImageDraw.Draw(canvas)
    d.text((8, 6), title, fill=(255, 255, 255))
    d.text((8, 20), f"scale {place[0]:.2f}  footprint {fp:.2f} px  stone {off:.2f} px off the {'shell' if armored else 'skin'}", fill=(255, 255, 255))
    return canvas


def main():
    side, quarter, fp = ortho_view(0, 12), ortho_view(-38, 12), first_person_view()
    cells = [panel("third person, outside, wide arm", 4, 4, False, False, side), panel("third person, outside, slim arm", 3, 4, True, False, side),
             panel("third person, outside, chest armor", 4, 4, False, True, side),
             panel("three-quarter, wide arm", 4, 4, False, False, quarter), panel("three-quarter, slim arm", 3, 4, True, False, quarter),
             panel("three-quarter, chest armor", 4, 4, False, True, quarter),
             panel("first person, wide arm", 4, 4, False, False, fp), panel("first person, slim arm", 3, 4, True, False, fp),
             panel("creature hand 8 px thick, outside", 8, 8, False, False, side, creature=True)]
    w, h = cells[0].size
    sheet = Image.new("RGB", (w * 3, h * 3))
    for i, c in enumerate(cells):
        sheet.paste(c, ((i % 3) * w, (i // 3) * h))
    OUT.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(OUT)
    print(OUT, sheet.size)


if __name__ == "__main__":
    main()
