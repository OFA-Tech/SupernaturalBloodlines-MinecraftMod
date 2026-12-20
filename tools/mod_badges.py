"""Draws the Other mods page badges: one 24 x 24 colour medallion per menu (placeholder art of ours).

Called by tools/gen_icons.py, which writes src/main/resources/assets/supernaturalbloodlines/textures/gui/other_mods/<id>.png and ids.txt.
The ids are the ids of the entries in OtherModsOpeners and HubClient; a unit test checks each has its file. Pixel art on a 24 px grid, drawn
1:1 at the hub's GUI scale. Standard library only.
"""
import math

SIZE = 24


def mix(a, b, t):
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3))


def rgb(h):
    return ((h >> 16) & 255, (h >> 8) & 255, h & 255)


class Layer:
    def __init__(self):
        self.p = [[None] * SIZE for _ in range(SIZE)]

    def put(self, x, y, c):
        if 0 <= x < SIZE and 0 <= y < SIZE:
            self.p[y][x] = c

    def disc(self, cx, cy, r, c):
        for y in range(SIZE):
            for x in range(SIZE):
                if (x + .5 - cx) ** 2 + (y + .5 - cy) ** 2 <= r * r:
                    self.put(x, y, c)

    def ring(self, cx, cy, r, t, c):
        for y in range(SIZE):
            for x in range(SIZE):
                if r - t < math.hypot(x + .5 - cx, y + .5 - cy) <= r:
                    self.put(x, y, c)

    def rect(self, x0, y0, x1, y1, c):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                self.put(x, y, c)

    def poly(self, pts, c):
        for y in range(SIZE):
            for x in range(SIZE):
                px, py = x + .5, y + .5
                inside = False
                j = len(pts) - 1
                for i in range(len(pts)):
                    xi, yi = pts[i]
                    xj, yj = pts[j]
                    if (yi > py) != (yj > py) and px < (xj - xi) * (py - yi) / (yj - yi) + xi:
                        inside = not inside
                    j = i
                if inside:
                    self.put(x, y, c)

    def line(self, x0, y0, x1, y1, c, thick=1):
        n = int(max(abs(x1 - x0), abs(y1 - y0)) * 2) + 1
        for i in range(n + 1):
            x = x0 + (x1 - x0) * i / n
            y = y0 + (y1 - y0) * i / n
            for dx in range(thick):
                for dy in range(thick):
                    self.put(int(math.floor(x)) + dx, int(math.floor(y)) + dy, c)

    def plain(self):
        self.outlined = False
        return self

    def mask(self):
        return {(x, y) for y in range(SIZE) for x in range(SIZE) if self.p[y][x] is not None}


def medallion(fill):
    """A round plate: a darker rim, a lighter top and a darker bottom, a one pixel highlight arc."""
    f = rgb(fill)
    rim = mix(f, (0, 0, 0), .55)
    lay = Layer()
    for y in range(SIZE):
        for x in range(SIZE):
            d = math.hypot(x + .5 - 12, y + .5 - 12)
            if d > 11.45:
                continue
            if d > 10.6:
                lay.put(x, y, rim)
                continue
            t = (y + .5) / SIZE
            c = mix(f, (255, 255, 255), .22 * (1 - t)) if t < .5 else mix(f, (0, 0, 0), .28 * (t - .5) * 2)
            if d > 9.4 and x + y < 17:
                c = mix(c, (255, 255, 255), .3)
            lay.put(x, y, c)
    return lay, rim


def compose(fill, glyphs):
    """The plate, then the glyph layers each with a one pixel outline of the plate's rim colour (none for a layer marked plain)."""
    base, rim = medallion(fill)
    inside = base.mask()
    for g in glyphs:
        m = g.mask()
        for (x, y) in (m if getattr(g, "outlined", True) else ()):
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                n = (x + dx, y + dy)
                if n not in m and n in inside:
                    base.put(n[0], n[1], rim)
        for (x, y) in m:
            base.put(x, y, g.p[y][x])
    return base


WHITE = (255, 255, 255)


def enchanted_book():
    g = Layer()
    page, edge, ink, gold = rgb(0xc9f5cf), rgb(0x3f9a5a), rgb(0x59b878), rgb(0xffe27a)
    g.poly([(4.5, 8), (11.3, 9.6), (11.3, 18.4), (4.5, 16.8)], page)
    g.poly([(12.7, 9.6), (19.5, 8), (19.5, 16.8), (12.7, 18.4)], page)
    g.rect(11, 9, 12, 18, edge)
    for i in range(3):
        y = 11 + 2 * i
        g.line(6, y - .3 + i * .2, 10, y + .9 + i * .2, ink)
        g.line(14, y + .9 + i * .2, 18, y - .3 + i * .2, ink)
    s = Layer()
    s.poly([(18, 2), (19, 4.4), (21.4, 5.4), (19, 6.4), (18, 8.8), (17, 6.4), (14.6, 5.4), (17, 4.4)], gold)
    return compose(0x6b3fc0, [g, s])


def tensura_status():
    g = Layer()
    frame, glass, bar = rgb(0x17537f), rgb(0xe3f6ff), rgb(0x2f8fd0)
    g.rect(4, 5, 19, 18, frame)
    g.rect(5, 8, 18, 17, glass)
    g.rect(6, 6, 9, 6, glass)
    g.rect(16, 6, 17, 6, glass)
    s = Layer()
    s.disc(9.2, 14.2, 3.5, rgb(0x4fb3e8))
    s.rect(5, 14, 13, 16, rgb(0x4fb3e8))
    s.rect(6, 16, 12, 16, rgb(0x2f8fd0))
    s.put(8, 13, rgb(0x0e2f4a))
    s.put(11, 13, rgb(0x0e2f4a))
    s.put(7, 11, WHITE)
    b = Layer()
    for i, w in enumerate((4, 4, 3)):
        b.rect(14, 10 + 2 * i, 14 + w - 1, 10 + 2 * i, bar)
    return compose(0x2f8fd0, [g, s, b.plain()])


def vampirism_skills():
    g = Layer()
    body = rgb(0x2b0a12)
    g.poly([(10.4, 9.4), (2.6, 5.6), (4.4, 9.8), (3.4, 14.2), (7.4, 12.6), (9, 16.2), (10.6, 13.2)], body)
    g.poly([(13.6, 9.4), (21.4, 5.6), (19.6, 9.8), (20.6, 14.2), (16.6, 12.6), (15, 16.2), (13.4, 13.2)], body)
    g.disc(12, 12, 3.2, body)
    g.poly([(9.6, 9.6), (9.6, 5.2), (11.8, 8.4)], body)
    g.poly([(14.4, 9.6), (14.4, 5.2), (12.2, 8.4)], body)
    f = Layer()
    f.poly([(10.4, 12.6), (11.6, 12.6), (11, 16.4)], WHITE)
    f.poly([(12.4, 12.6), (13.6, 12.6), (13, 16.4)], WHITE)
    e = Layer()
    e.put(10, 10, rgb(0xff5a5a))
    e.put(13, 10, rgb(0xff5a5a))
    return compose(0xb3203f, [g, f, e])


def vampirism_tree():
    g = Layer()
    line = rgb(0xf4c9c9)
    for a, b in (((12, 6), (7, 12)), ((12, 6), (17, 12)), ((7, 12), (4.5, 18)), ((7, 12), (12, 18)), ((17, 12), (12, 18)), ((17, 12), (19.5, 18))):
        g.line(a[0], a[1], b[0], b[1], line)
    n = Layer()
    n.disc(12, 6, 2.2, rgb(0xffd35a))
    for x, y in ((7, 12), (17, 12)):
        n.disc(x, y, 1.9, WHITE)
    for x, y in ((4.5, 18), (12, 18), (19.5, 18)):
        n.disc(x, y, 1.7, rgb(0xf4c9c9))
    return compose(0x8a1530, [g.plain(), n])


def ascension_codex():
    g = Layer()
    cover, spine, gilt = rgb(0x8a5a2b), rgb(0x5a3a1a), rgb(0xe8c050)
    g.rect(7, 8, 17, 20, cover)
    g.rect(7, 8, 8, 20, spine)
    g.rect(9, 9, 16, 9, gilt)
    g.rect(9, 19, 16, 19, gilt)
    g.rect(16, 10, 16, 18, gilt)
    s = Layer()
    s.poly([(12.5, 10.6), (13.6, 13), (16, 14.1), (13.6, 15.2), (12.5, 17.6), (11.4, 15.2), (9, 14.1), (11.4, 13)], gilt)
    h = Layer()
    h.ring(12, 5, 3.4, 1.4, rgb(0xffe27a))
    return compose(0x2c2a63, [g, s, h])


def horizons_journal():
    sun = Layer()
    sun.disc(12, 9, 4.2, rgb(0xffe27a))
    j = Layer()
    page, spine, ink = rgb(0xfff3d6), rgb(0x8a4a1a), rgb(0xc9a46a)
    j.poly([(4, 13), (11.4, 14.2), (11.4, 20.4), (4, 19.2)], page)
    j.poly([(12.6, 14.2), (20, 13), (20, 19.2), (12.6, 20.4)], page)
    j.rect(11, 14, 12, 20, spine)
    j.line(5.5, 15.4, 10, 16.2, ink)
    j.line(5.5, 17.4, 10, 18.2, ink)
    j.line(14, 16.2, 18.5, 15.4, ink)
    r = Layer()
    r.rect(17, 19, 18, 22, rgb(0xd0323c))
    return compose(0xd9732b, [sun, j, r])


def microphone():
    m = Layer()
    body, grill = rgb(0xe8eef2), rgb(0x9aa7b0)
    m.disc(12, 8, 3.6, body)
    m.rect(9, 8, 15, 12, body)
    m.disc(12, 12, 3.0, body)
    m.line(10, 8, 14, 8, grill)
    m.line(10, 10, 14, 10, grill)
    return m


def voicechat_menu():
    m = microphone()
    s = Layer()
    stand = rgb(0xe8eef2)
    s.line(7, 12, 7, 14, stand)
    s.line(17, 12, 17, 14, stand)
    s.line(7, 15, 17, 15, stand)
    s.rect(11, 16, 12, 18, stand)
    s.rect(9, 19, 14, 19, stand)
    return compose(0x2f8f5b, [m, s])


def voicechat_groups():
    g = Layer()
    head, body = rgb(0xffffff), rgb(0xd7f0e2)
    for cx in (7.5, 16.5):
        g.disc(cx, 9, 2.6, body)
        g.disc(cx, 16, 4, body)
    g.disc(12, 8, 3.0, head)
    g.disc(12, 16.5, 4.6, head)
    return compose(0x2f8f5b, [g])


def voicechat_settings():
    s = Layer()
    gear, hole = rgb(0xe8eef2), rgb(0x2f8f5b)
    s.disc(12, 12, 6, gear)
    for i in range(8):
        a = math.pi * i / 4
        s.disc(12 + 7 * math.cos(a), 12 + 7 * math.sin(a), 1.8, gear)
    s.disc(12, 12, 2.6, hole)
    return compose(0x2f8f5b, [s])


def gear(fill, cog, hole=None):
    """A cog on a plate: the settings badges, each in its mod's colour."""
    s = Layer()
    c = rgb(cog)
    s.disc(12, 12, 5.6, c)
    for i in range(8):
        a = math.pi * i / 4
        s.disc(12 + 6.6 * math.cos(a), 12 + 6.6 * math.sin(a), 1.7, c)
    s.disc(12, 12, 2.4, rgb(hole if hole is not None else fill))
    return [s]


def gem(cx, cy, r, c):
    g = Layer()
    g.poly([(cx, cy - r), (cx + r, cy), (cx, cy + r), (cx - r, cy)], rgb(c))
    g.put(int(cx) - 1, int(cy) - 1, WHITE)
    return g


def infinity_codex():
    g = Layer()
    cover, spine = rgb(0x3a2a6e), rgb(0x22184a)
    g.rect(6, 5, 18, 20, cover)
    g.rect(6, 5, 7, 20, spine)
    p = Layer()
    for i, c in enumerate((0xffd23a, 0xe0402f, 0x3a7ff0, 0x9a4af0, 0xf08a2a, 0x3ac06a)):
        x, y = 9.5 + (i % 3) * 3, 10 + (i // 3) * 4.5
        p.disc(x, y, 1.3, rgb(c))
    return compose(0xc9a43a, [g, p.plain()])


def infinity_panel():
    g = Layer()
    frame, screen = rgb(0x1f2433), rgb(0x8fe3ff)
    g.rect(4, 6, 19, 17, frame)
    g.rect(5, 7, 18, 13, screen)
    k = Layer()
    for i, c in enumerate((0xffd23a, 0xe0402f, 0x3a7ff0, 0x9a4af0, 0xf08a2a, 0x3ac06a)):
        k.rect(5 + i * 2 + i // 3, 15, 5 + i * 2 + i // 3, 16, rgb(c))
    return compose(0x7a4fd0, [g, k.plain()])


def infinity_fear():
    """The Mind stone's Fear Dimension: a yellow eye over a dark rift."""
    g = Layer()
    g.disc(12, 12, 7, rgb(0x14101f))
    g.ring(12, 12, 7, 1.2, rgb(0x5a2a8a))
    e = Layer()
    e.poly([(5, 12), (12, 7.5), (19, 12), (12, 16.5)], rgb(0xffd23a))
    e.disc(12, 12, 2.2, rgb(0x14101f))
    e.put(11, 11, WHITE)
    return compose(0xd8b23a, [g, e])


def jade_config():
    tip = Layer()
    tip.rect(3, 3, 13, 8, rgb(0x14202a))
    tip.rect(4, 4, 12, 4, rgb(0x7ff0b0))
    tip.rect(4, 6, 9, 6, rgb(0xd8f7e6))
    return compose(0x1f5a4a, gear(0x1f5a4a, 0xf0c84a) + [gem(12, 12, 2.4, 0x7ff0b0), tip])


def jes_browser():
    g = Layer()
    stone, dark = rgb(0xd9cfb8), rgb(0x7a6a52)
    g.rect(5, 11, 18, 19, stone)
    g.poly([(4, 11), (11.5, 4), (19, 11)], stone)
    g.rect(10, 14, 13, 19, dark)
    m = Layer()
    m.ring(17, 16, 3.4, 1.3, rgb(0x1d3a5a))
    m.line(19, 18.5, 21, 20.5, rgb(0x1d3a5a), 2)
    return compose(0x4f7f3a, [g, m])


def pingwheel_settings():
    g = Layer()
    g.ring(12, 12, 8, 1.4, rgb(0xfff0c0))
    p = Layer()
    p.poly([(12, 5), (15.5, 11), (12, 19), (8.5, 11)], rgb(0xffd23a))
    p.disc(12, 10.5, 1.4, rgb(0xb04010))
    return compose(0xd0602a, [g.plain(), p])


def voicephysics_settings():
    w = Layer()
    c = rgb(0xe6f2ff)
    for i, r in enumerate((4, 7, 10)):
        w.ring(6, 12, r, 1.3, mix(c, rgb(0x3a6fb0), i * .25))
    w.rect(0, 0, 5, 23, None)
    s = Layer()
    s.disc(6, 12, 2.4, c)
    return compose(0x3a6fb0, [w.plain(), s])


def iris_shaders():
    g = Layer()
    for i, c in enumerate((0xff5a5a, 0xffb43a, 0xfff05a, 0x5ae07a, 0x5ab4ff, 0xb45aff)):
        g.ring(12, 15, 10 - i * 1.2, 1.2, rgb(c))
    g.rect(0, 15, 23, 23, None)
    s = Layer()
    s.disc(12, 15, 2.6, rgb(0xfff6d8))
    return compose(0x23305a, [g.plain(), s])


def modernfix_config():
    w = Layer()
    c = rgb(0xffe1a8)
    w.poly([(6, 17), (14, 9), (16, 11), (8, 19)], c)
    w.disc(16.5, 7.5, 3.6, c)
    w.disc(18, 6, 1.7, rgb(0xc4512a))
    return compose(0xc4512a, [w])


def mod_list(fill, accent):
    g = Layer()
    page, ink = rgb(0xf4f1e8), rgb(accent)
    g.rect(6, 5, 18, 19, page)
    for i in range(4):
        g.rect(8, 7 + 3 * i, 9, 8 + 3 * i, ink)
        g.rect(11, 7 + 3 * i, 16, 8 + 3 * i, mix(ink, page, .45))
    return compose(fill, [g])


def configured_mods():
    return mod_list(0x5a6470, 0x2a8fd0)


def modmenu_mods():
    return mod_list(0x8a3a9a, 0xd05ab0)


def chunkloaders_map():
    g = Layer()
    for y in range(3):
        for x in range(3):
            g.rect(5 + x * 5, 5 + y * 5, 8 + x * 5, 8 + y * 5, rgb(0x8fd07a if (x + y) % 2 else 0x6ab05a))
    c = Layer()
    c.rect(10, 10, 13, 13, rgb(0x7ad8ff))
    c.put(11, 11, WHITE)
    return compose(0x3a5a2a, [g, c])


def xaero_minimap_settings():
    g = Layer()
    g.disc(12, 12, 7.5, rgb(0x6aa84f))
    g.rect(8, 8, 11, 10, rgb(0x3a78c0))
    g.rect(13, 13, 16, 16, rgb(0x9a7a4a))
    a = Layer()
    a.poly([(12, 9), (14.4, 15), (12, 13.6), (9.6, 15)], WHITE)
    return compose(0x1f3a5a, [g, a])


def xaero_waypoints():
    g = Layer()
    g.poly([(12, 4), (17, 12), (7, 12)], rgb(0xff4a4a))
    g.disc(12, 10, 4.6, rgb(0xff4a4a))
    g.poly([(8.4, 12.5), (15.6, 12.5), (12, 20)], rgb(0xff4a4a))
    d = Layer()
    d.disc(12, 10, 1.8, WHITE)
    return compose(0x1f3a5a, [g, d])


def xaero_worldmap_settings():
    g = Layer()
    paper, fold = rgb(0xe8d9a8), rgb(0xb8a070)
    g.poly([(4, 7), (9, 5), (15, 7), (20, 5), (20, 17), (15, 19), (9, 17), (4, 19)], paper)
    g.line(9, 5, 9, 17, fold)
    g.line(15, 7, 15, 19, fold)
    r = Layer()
    r.line(6, 15, 11, 10, rgb(0xd04a3a))
    r.line(11, 10, 17, 12, rgb(0xd04a3a))
    return compose(0x1f3a5a, [g, r.plain()])


def opac_menu():
    g = Layer()
    g.rect(7, 4, 8, 20, rgb(0x5a3a1a))
    g.poly([(8, 4), (18, 7), (8, 11)], rgb(0x4ad0c0))
    b = Layer()
    b.rect(4, 18, 19, 20, rgb(0x6a8a3a))
    return compose(0x2a6a7a, [g, b])


def opac_party():
    g = Layer()
    for cx, c in ((7.5, 0xb8f0e8), (16.5, 0xb8f0e8), (12, WHITE)):
        col = rgb(c) if isinstance(c, int) else c
        g.disc(cx, 9 if cx != 12 else 8, 2.6 if cx != 12 else 3, col)
        g.disc(cx, 16 if cx != 12 else 16.5, 4 if cx != 12 else 4.6, col)
    return compose(0x2a6a7a, [g])


def oreexcavation_shapes():
    g = Layer()
    g.line(6, 18, 15, 9, rgb(0x8a5a2a), 2)
    g.poly([(11, 5), (19, 8), (21, 14), (18, 11), (14, 8)], rgb(0xc8d4e0))
    o = Layer()
    for x, y in ((5, 6), (8, 5), (5, 9)):
        o.rect(x, y, x + 1, y + 1, rgb(0x5ad0ff))
    return compose(0x5a4a7a, [g, o])


def litematica_menu():
    # a blueprint sheet with the ghost cube a placed schematic draws
    p = Layer()
    p.rect(5, 5, 18, 18, rgb(0x2a5aa0))
    for i in (8, 12, 16):
        p.line(i, 5, i, 18, rgb(0x3a6ab8))
        p.line(5, i, 18, i, rgb(0x3a6ab8))
    c = Layer()
    c.poly([(12, 7), (17, 9.5), (12, 12), (7, 9.5)], rgb(0xb8f4ff))
    c.poly([(7, 9.5), (12, 12), (12, 18), (7, 15.5)], rgb(0x5ad0f0))
    c.poly([(12, 12), (17, 9.5), (17, 15.5), (12, 18)], rgb(0x2aa0d0))
    return compose(0x1a3a6a, [p.plain(), c])


BADGES = {
    "voicechat_menu": voicechat_menu,
    "voicechat_groups": voicechat_groups,
    "voicechat_settings": voicechat_settings,
    "enchanted_book": enchanted_book,
    "tensura_status": tensura_status,
    "vampirism_skills": vampirism_skills,
    "ascension_codex": ascension_codex,
    "horizons_journal": horizons_journal,
    "infinity_codex": infinity_codex,
    "infinity_panel": infinity_panel,
    "infinity_fear": infinity_fear,
    "jade_config": jade_config,
    "jes_browser": jes_browser,
    "pingwheel_settings": pingwheel_settings,
    "voicephysics_settings": voicephysics_settings,
    "iris_shaders": iris_shaders,
    "modernfix_config": modernfix_config,
    "configured_mods": configured_mods,
    "modmenu_mods": modmenu_mods,
    "chunkloaders_map": chunkloaders_map,
    "xaero_minimap_settings": xaero_minimap_settings,
    "xaero_waypoints": xaero_waypoints,
    "xaero_worldmap_settings": xaero_worldmap_settings,
    "opac_menu": opac_menu,
    "opac_party": opac_party,
    "oreexcavation_shapes": oreexcavation_shapes,
    "litematica_menu": litematica_menu,
}


def rgba(layer):
    out = bytearray(SIZE * SIZE * 4)
    for y in range(SIZE):
        for x in range(SIZE):
            c = layer.p[y][x]
            if c is not None:
                o = (y * SIZE + x) * 4
                out[o:o + 4] = bytes((c[0], c[1], c[2], 255))
    return bytes(out)
