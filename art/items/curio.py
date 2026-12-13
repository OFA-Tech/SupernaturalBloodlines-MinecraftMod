"""Worn-ring models for a Curios ring renderer (assets only, see RING_RENDER.md).

A ring reads as small jewellery at the hand: a 1 px tall silver band at the very bottom of the arm that wraps the outer
face and half of the front and back faces (open on the inside of the arm, against the body), plus a stone of at most
2x2 px on the outer face (the back of the hand), raised 0.5 px, with one highlight pixel.

Models are authored y-up in 0..16 units, 1 unit = 1 player pixel, ring centre at (8, 8, 8), for the RIGHT arm.
Arm centre is (8, ., 8): outer face x = 8 - hx. Variants: `<ring>.json` (classic right), `_left`, `_slim`, `_slim_left`
in models/curio/. Palette textures: textures/item/3d/curio_<ring>.png; Blockbench spec (classic right): spec3d/curio_<ring>.json.
"""
import json
from pathlib import Path

from PIL import Image

import models3d as m3
from draw import guard, hexc

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "src/main/resources/assets/supernaturalbloodlines"
CURIO = ASSETS / "models/curio"
NS = "supernaturalbloodlines:item/3d/"

SILVER = {"side": "#aab3c4", "u": "#d4dae4", "d": "#6a7388"}
HZ = 2.0                 # arm half depth (the 0.25 sleeve layer sits inside the band)
T0, T1 = 0.3, 0.7        # band inner/outer offset from the arm skin
Y0, Y1 = 7.5, 8.5        # 1 px tall; local y 9..10 = the lowest pixel of the arm
RAISE = 0.5              # stone height over the band


def stone_box(m, ox, base, top, bottom):
    """2 (z) x 1.2 (y) stone on the outer face; returns its outer plane x."""
    m.box(ox - RAISE, 7.5, 7.0, ox, 8.7, 9.0, {"side": base, "u": top, "d": bottom, "w": base})
    return ox - RAISE


def stone_sun(m, ox):
    x = stone_box(m, ox, "#1f3a9a", "#3d5fc0", "#152a78")
    m.box(x - 0.03, 7.9, 7.1, x, 8.4, 7.6, "#c6d6f6")      # highlight
    m.box(x - 0.03, 7.6, 8.3, x, 8.0, 8.8, "#e8c850")      # gold pyrite fleck


def stone_moon(m, ox):
    x = stone_box(m, ox, "#16264a", "#2a4580", "#0c1530")
    m.box(x - 0.03, 8.0, 7.9, x, 8.3, 8.9, "#6fa6dc")      # kyanite streak
    m.box(x - 0.03, 7.7, 7.3, x, 8.0, 8.1, "#3f6fb0")
    m.box(x - 0.03, 8.1, 7.1, x, 8.4, 7.6, "#e8f4ff")      # highlight


def stone_onyx(m, ox):
    x = stone_box(m, ox, "#0e0e14", "#2a2a38", "#0e0e14")
    m.box(x - 0.03, 7.9, 7.1, x, 8.4, 7.6, "#8a8aa0")      # highlight


def stone_vervain(m, ox):
    x = stone_box(m, ox, "#2f6a2a", "#4f9a44", "#1e4a1c")
    m.box(x - 0.03, 7.9, 7.6, x, 8.4, 8.4, "#b48ad8")      # a lilac vervain bud under the glass
    m.box(x - 0.03, 8.2, 7.1, x, 8.5, 7.5, "#e4f4dc")      # highlight


def stone_signet(m, ox):
    """The Gilbert signet: a flat black face, wider than a stone, with a silver eagle crest standing on it (untinted)."""
    x = ox - 0.45                                            # as far out as a stone (RingPose.MODEL_STONE_OUT with the crest)
    m.box(x, 7.5, 6.5, ox, 8.7, 9.5, {"side": "#0e0e14", "u": "#16161e", "d": "#0e0e14", "w": "#0e0e14"})
    crest = "#e8ecf2"
    m.box(x - 0.05, 8.15, 7.0, x, 8.35, 9.0, crest)        # spread wings
    m.box(x - 0.05, 8.35, 7.0, x, 8.55, 7.25, crest)       # wing tips raised
    m.box(x - 0.05, 8.35, 8.75, x, 8.55, 9.0, crest)
    m.box(x - 0.05, 7.65, 7.85, x, 8.35, 8.15, "#b9c0cc")  # body and tail
    m.box(x - 0.05, 8.35, 7.85, x, 8.6, 8.15, crest)       # head


RINGS = {"sun_ring": stone_sun, "moon_ring": stone_moon, "vervain_ring": stone_vervain, "resurrection_ring": stone_signet}

# Bracelets (plan task 6): a 1 px band all round the arm one pixel above the ring's end face, a stone set on the outer face. Drawn 1:1 in arm
# pixels with the model's (8, 8, 8) at the band's centre (RingDraw.drawBracelet), so the band hugs the arm like the sleeve layer, just outside it.
STONE = {  # side, top, under, highlight, fleck
    "sun": ("#1f3a9a", "#3d5fc0", "#152a78", "#c6d6f6", "#e8c850"),
    "moon": ("#10141f", "#1c2238", "#07090f", "#e8f4ff", "#4a6aa8"),   # black kyanite (the Moon Ring keeps its own stone_moon)
    "vervain": ("#2f6a2a", "#4f9a44", "#1e4a1c", "#e4f4dc", "#b48ad8"),
    "vervain_locket": ("#9a1020", "#c8283a", "#5c0810", "#ffd0d4", "#e85060"),
}
BRACELETS = {"sun_bracelet": "sun", "moon_bracelet": "moon", "vervain_bracelet": "vervain"}
NECKLACES = {"sun_necklace": "sun", "moon_necklace": "moon", "vervain_necklace": "vervain_locket"}
B0, B1 = 0.27, 0.47      # band inner/outer offset from the arm skin (just outside the 0.25 sleeve layer)


def build_bracelet(piece, slim=False):
    side, top, under, hi, fleck = STONE[BRACELETS[piece]]
    m = m3.M("curio_" + piece, preset={})
    hx, hz = (1.5 if slim else 2.0), 2.0
    ox0, ox1, ix0, ix1 = 8 - hx - B1, 8 - hx - B0, 8 + hx + B0, 8 + hx + B1
    zf0, zf1, zb0, zb1 = 8 - hz - B1, 8 - hz - B0, 8 + hz + B0, 8 + hz + B1
    m.box(ox0, Y0, zf0, ox1, Y1, zb1, SILVER)                  # outer face and its corners
    m.box(ix0, Y0, zf0, ix1, Y1, zb1, SILVER)                  # inner face, against the body
    m.box(ox1, Y0, zf0, ix0, Y1, zf1, SILVER)                  # front
    m.box(ox1, Y0, zb0, ix0, Y1, zb1, SILVER)                  # back
    for z in (zf1 + 1.0, zb0 - 1.0):                           # link joints read on the outer face
        m.box(ox0 - 0.02, Y0, z - 0.2, ox0, Y1, z + 0.2, {"all": "#6a7388"})
    sx = ox0 - 0.3
    m.box(sx, 7.3, 7.2, ox0, 8.7, 8.8, SILVER)                 # the setting
    m.box(sx - 0.4, 7.5, 7.4, sx, 8.5, 8.6, {"side": side, "u": top, "d": under, "w": side})
    m.box(sx - 0.43, 8.0, 7.5, sx - 0.4, 8.35, 7.85, hi)
    m.box(sx - 0.43, 7.6, 8.15, sx - 0.4, 7.9, 8.5, fleck)
    return m


def build_necklace(piece):
    """On the body, 1:1 in body pixels: (8, 16, 8) is the top centre of the body (the neck), +z is the chest (RingDraw.drawNecklace)."""
    side, top, under, hi, fleck = STONE[NECKLACES[piece]]
    m = m3.M("curio_" + piece, preset={})
    zc0, zc1 = 10.3, 10.6                                      # the chain lies just outside the jacket layer
    steps = 8
    for i in range(steps):                                     # the V from both shoulders down to the bail, links in two shades
        y = 16 - (i + 1) * 0.5
        dx = 2.6 - i * 0.3
        link = {"all": "#aab3c4", "n": "#aab3c4", "s": "#d4dae4", "u": "#d4dae4", "d": "#6a7388"} if i % 2 == 0 else {"all": "#6a7388"}
        m.box(8 - dx - 0.25, y, zc0, 8 - dx + 0.25, y + 0.5, zc1, link)
        m.box(8 + dx - 0.25, y, zc0, 8 + dx + 0.25, y + 0.5, zc1, link)
    for x in (8 - 2.6, 8 + 2.6):                               # over the shoulders to the back of the neck
        m.box(x - 0.2, 16.0, 6.0, x + 0.2, 16.3, zc1, {"all": "#6a7388", "u": "#aab3c4"})
    m.box(8 - 2.8, 15.6, 5.7, 8 + 2.8, 16.0, 6.0, {"all": "#6a7388", "s": "#aab3c4"})
    m.box(7.7, 11.9, zc0, 8.3, 12.5, zc1 + 0.1, SILVER)        # bail
    case = {"side": "#aab3c4", "u": "#d4dae4", "d": "#6a7388", "n": "#6a7388", "s": "#aab3c4"}
    if NECKLACES[piece] == "vervain_locket":
        # Elena's locket: a closed oval case, raised silver filigree on its face, a small red gem at the centre
        m.box(7.0, 8.7, zc0, 9.0, 11.9, 10.95, case)
        m.box(6.6, 9.2, zc0 + 0.02, 9.4, 11.4, 10.93, case)
        lit = {"all": "#d4dae4", "d": "#aab3c4"}
        for x0, y0, x1, y1 in ((7.0, 11.2, 7.6, 11.5), (8.4, 11.2, 9.0, 11.5), (6.7, 10.6, 7.0, 11.1), (9.0, 10.6, 9.3, 11.1),   # top scrolls
                               (7.0, 9.1, 7.6, 9.4), (8.4, 9.1, 9.0, 9.4), (6.7, 9.5, 7.0, 10.0), (9.0, 9.5, 9.3, 10.0),     # bottom scrolls
                               (7.85, 11.55, 8.15, 11.8), (7.85, 8.8, 8.15, 9.05)):                                          # beads
            m.box(x0, y0, 10.95, x1, y1, 11.02, lit)
        m.box(7.5, 9.95, 10.95, 8.5, 10.85, 11.02, lit)                                       # the gem's setting
        m.box(7.7, 10.1, 11.02, 8.3, 10.7, 11.12, {"all": side, "s": top, "d": under})        # the small red gem
        m.box(7.75, 10.45, 11.12, 7.95, 10.65, 11.14, hi)
        return m
    m.disc(8, 10.6, 1.3, zc0, 10.95, {**case, "s": "#d4dae4"})                                # the locket case
    m.disc(8, 10.6, 0.8, 10.95, 11.1, {"all": side, "s": top, "d": under})                    # its stone
    m.box(7.5, 10.9, 11.1, 7.8, 11.2, 11.13, hi)
    m.box(8.2, 10.1, 11.1, 8.45, 10.35, 11.13, fleck)
    return m


def build(ring, slim=False):
    m = m3.M("curio_" + ring, preset={})
    hx = 1.5 if slim else 2.0
    ox0, ox1 = 8 - hx - T1, 8 - hx - T0
    m.box(ox0, Y0, 8 - HZ - T1, ox1, Y1, 8 + HZ + T1, SILVER)                      # outer face + corners
    m.box(ox1, Y0, 8 - HZ - T1, 8.0, Y1, 8 - HZ - T0, SILVER)                      # front, to the arm centre
    m.box(ox1, Y0, 8 + HZ + T0, 8.0, Y1, 8 + HZ + T1, SILVER)                      # back, to the arm centre
    RINGS[ring](m, ox0)
    return m


def to_model(m, left=False):
    def face(idx):
        px, py = idx % 16, idx // 16
        return {"uv": [px + 0.2, py + 0.2, px + 0.8, py + 0.8], "texture": "#0"}
    els = []
    for c in m.cubes:
        f, t = [round(v, 4) for v in c["f"]], [round(v, 4) for v in c["t"]]
        faces = dict(c["c"])
        if left:
            f[0], t[0] = round(16 - c["t"][0], 4), round(16 - c["f"][0], 4)
            faces["east"], faces["west"] = faces["west"], faces["east"]
        els.append({"name": c["n"], "from": f, "to": t,
                    "faces": {k: face(v) for k, v in faces.items() if v is not None}})
    tex = NS + m.name
    return {"textures": {"0": tex, "particle": tex}, "elements": els}


METALS = ("silver", "iron", "gold", "netherite")


def metal_child(name, texture):
    """The model `name` with its palette texture swapped for one metal's sprite (decoded by ItemRampsSource)."""
    return {"parent": "supernaturalbloodlines:curio/" + name, "textures": {"0": texture, "particle": texture}}


def write_all():
    CURIO.mkdir(parents=True, exist_ok=True)
    for ring in RINGS:
        for slim in (False, True):
            m = build(ring, slim)
            for left in (False, True):
                name = ring + ("_slim" if slim else "") + ("_left" if left else "")
                (CURIO / f"{name}.json").write_text(json.dumps(to_model(m, left), indent=2) + "\n")
            if not slim:
                im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
                for h, i in m.pal.items():
                    im.putpixel((i % 16, i // 16), hexc(h))
                if guard(f"item/3d/{m.name}"):
                    im.save(m3.TEX3D / f"{m.name}.png")
                (m3.SPEC / f"{m.name}.json").write_text(json.dumps(m.spec(), indent=1))
    print(len(RINGS) * 4, "curio models")


if __name__ == "__main__":
    write_all()
