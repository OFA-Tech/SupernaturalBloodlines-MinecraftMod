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


BADGES = {
    "voicechat_menu": voicechat_menu,
    "voicechat_groups": voicechat_groups,
    "voicechat_settings": voicechat_settings,
    "enchanted_book": enchanted_book,
    "tensura_status": tensura_status,
    "vampirism_skills": vampirism_skills,
    "ascension_codex": ascension_codex,
    "horizons_journal": horizons_journal,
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
