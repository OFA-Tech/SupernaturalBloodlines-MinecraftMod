"""White oak and mountain ash block textures (16x16, seeded, so a rerun gives the same files) and a preview sheet.

Placeholder art until the owner approves it. Run: python tools/art/tree_textures.py
Writes src/main/resources/assets/supernaturalbloodlines/textures/block/{white_oak,mountain_ash}_{log,log_top,planks,leaves,sapling}.png
(white_oak_leaves too) and .superpowers/sdd/2026-12-06-trees/contact-sheet.png (everything at 8x, tiled once more on the right).
"""
import random
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
from _png import write_png  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
BLOCK = ROOT / "src/main/resources/assets/supernaturalbloodlines/textures/block"
PREVIEW = ROOT / ".superpowers/sdd/2026-12-06-trees/contact-sheet.png"
N = 16
CLEAR = (0, 0, 0, 0)


def hexc(s, a=255):
    s = s.lstrip("#")
    return (int(s[0:2], 16), int(s[2:4], 16), int(s[4:6], 16), a)


def blank():
    return [[CLEAR] * N for _ in range(N)]


def clamp(v, lo, hi):
    return max(lo, min(hi, v))


def bark(pal, seed, furrows, lenticels=()):
    """Vertical grain: each column has its own tone, now and then a pixel steps a shade, dark furrows run in pieces."""
    rng = random.Random(seed)
    base = [rng.randint(1, len(pal) - 2) for _ in range(N)]
    base = [round((base[x - 1] + 2 * base[x] + base[(x + 1) % N]) / 4) for x in range(N)]
    g = blank()
    for x in range(N):
        for y in range(N):
            i = base[x] + (rng.choice((-1, 1)) if rng.random() < 0.2 else 0)
            g[y][x] = hexc(pal[clamp(i, 0, len(pal) - 1)])
    for fx in furrows:
        y = rng.randint(0, 3)
        while y < N:
            run = rng.randint(3, 7)
            for yy in range(y, min(N, y + run)):
                g[yy][fx] = hexc(pal[0])
                if fx + 1 < N and rng.random() < 0.6:
                    g[yy][fx + 1] = hexc(pal[1])
            y += run + rng.randint(1, 4)
    for x, y, w in lenticels:
        for dx in range(w):
            g[y][(x + dx) % N] = hexc(pal[-1])
    return g


def log_top(side, wood, seed):
    """Two pixels of bark around square growth rings."""
    rng = random.Random(seed)
    g = blank()
    for y in range(N):
        for x in range(N):
            if x < 2 or y < 2 or x > 13 or y > 13:
                g[y][x] = side[y][x]
                continue
            ring = int(max(abs(x - 7.5), abs(y - 7.5)))
            if rng.random() < 0.08:
                ring += 1
            g[y][x] = hexc(wood[ring % 2])
    for y in (7, 8):
        for x in (7, 8):
            g[y][x] = hexc(wood[2])
    return g


def planks(pal, seed):
    """Four boards of four rows: a dark line under each, one joint per board, faint horizontal grain."""
    rng = random.Random(seed)
    g = blank()
    tones = [1, 2, 1, 2]
    rng.shuffle(tones)
    for b in range(4):
        joint = rng.randint(3, 12)
        for y in range(4):
            for x in range(N):
                c = pal[tones[b]]
                if y == 3:
                    c = pal[0]
                elif x == joint or x == joint + 1 and y == 0:
                    c = pal[0]
                elif rng.random() < 0.14:
                    c = pal[clamp(tones[b] + rng.choice((-1, 1)), 1, len(pal) - 1)]
                g[b * 4 + y][x] = hexc(c)
        sx = rng.randint(0, 9)
        for x in range(sx, sx + rng.randint(3, 6)):
            g[b * 4 + 1][x % N] = hexc(pal[clamp(tones[b] + 1, 1, len(pal) - 1)])
    return g


def leaves(pal, seed, cells, stretch, holes, berries=()):
    """Wrapping nearest-seed clumps in four greens, a dark rim on the lower right of each, and see-through gaps like vanilla leaves."""
    rng = random.Random(seed)
    seeds = [(rng.uniform(0, N), rng.uniform(0, N), rng.randint(0, len(pal) - 1)) for _ in range(cells)]
    hole = set(rng.sample(range(cells), holes))

    def nearest(px, py):
        best, bi = 1e9, 0
        for i, (sx, sy, _) in enumerate(seeds):
            dx = min(abs(px - sx), N - abs(px - sx)) * stretch
            dy = min(abs(py - sy), N - abs(py - sy))
            d = dx * dx + dy * dy
            if d < best:
                best, bi = d, i
        return bi

    own = [[nearest(x + 0.5, y + 0.5) for x in range(N)] for y in range(N)]
    g = blank()
    for y in range(N):
        for x in range(N):
            s = own[y][x]
            if s in hole:
                continue
            i = seeds[s][2]
            if own[(y + 1) % N][(x + 1) % N] != s:
                i = max(0, i - 1)
            elif own[(y - 1) % N][(x - 1) % N] != s:
                i = min(len(pal) - 1, i + 1)
            g[y][x] = hexc(pal[i])
    for _ in range(4):
        x, y = rng.randrange(N), rng.randrange(N)
        g[y][x] = CLEAR
    for bx, by in berries:
        for dx, dy, c in ((0, 0, "#c8321c"), (1, 0, "#e5561f"), (0, 1, "#a8261a"), (1, 1, "#c8321c"), (0, -1, "#f08a2c")):
            g[(by + dy) % N][(bx + dx) % N] = hexc(c)
    return g


def sprite(rows, legend):
    assert len(rows) == N and all(len(r) == N for r in rows), "sprite rows must be 16x16"
    g = blank()
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != ".":
                g[y][x] = hexc(legend[ch])
    return g


WHITE_OAK_BARK = ["#6f6b62", "#9b978b", "#bab6aa", "#d3cfc3", "#e9e6dc"]
WHITE_OAK_WOOD = ["#e0d3b0", "#cbbb93", "#a8946c"]
WHITE_OAK_PLANKS = ["#8e8670", "#d9d1b9", "#cdc4aa", "#e6dfca"]
WHITE_OAK_LEAF = ["#2f5224", "#487a31", "#689b40", "#8ab957"]

ASH_BARK = ["#4e4238", "#6a5c50", "#7c6d60", "#8d7e70", "#a2937f"]
ASH_WOOD = ["#c4a276", "#ad8a5f", "#8c6b44"]
ASH_PLANKS = ["#6e5338", "#b8996f", "#aa8a60", "#c6a97e"]
ASH_LEAF = ["#2c4f26", "#447a2d", "#62993a", "#84b852"]

WHITE_OAK_SAPLING = sprite([
    "................",
    "................",
    ".....dgg.gd.....",
    "...dgllhllggd...",
    "..dgllhllllhgd..",
    "..glhlllgllllg..",
    ".dglllhlllhlggd.",
    "..gllhllglllgd..",
    "...dgllhllggd...",
    "....dgglgdgd....",
    ".......tk.......",
    ".......tu.......",
    ".......tk.......",
    "......ttuk......",
    ".......tuk......",
    "......tuuuk.....",
], {"d": "#3f6a2c", "g": "#5c8f3a", "l": "#7db04c", "h": "#a0cc67", "t": "#d3cfc3", "u": "#a9a599", "k": "#77736a"})

ASH_SAPLING = sprite([
    "................",
    "......r.o.......",
    ".....rorr.......",
    "......ld.l......",
    "....lgls.gl.....",
    "...ghlgsgglh....",
    "....gls.lg......",
    "..lglgsgllg.....",
    "..ghgls.gghl....",
    "....lgsgl.......",
    "......s.........",
    "......S.........",
    "......s.........",
    ".....sS.........",
    "......s.........",
    ".....sSs........",
], {"r": "#c8321c", "o": "#f08a2c", "d": "#3d6a2a", "g": "#5a9334", "l": "#7bb347", "h": "#9ccb5c", "s": "#6a5c50", "S": "#8d7e70"})


def textures():
    ash_side = bark(ASH_BARK, 11, furrows=[3, 11], lenticels=[(2, 3, 2), (9, 6, 3), (5, 10, 2), (12, 13, 2), (0, 8, 2)])
    oak_side = bark(WHITE_OAK_BARK, 7, furrows=[2, 6, 10, 14])
    return {
        "white_oak_log": oak_side,
        "white_oak_log_top": log_top(oak_side, WHITE_OAK_WOOD, 3),
        "white_oak_planks": planks(WHITE_OAK_PLANKS, 5),
        "white_oak_leaves": leaves(WHITE_OAK_LEAF, 21, cells=30, stretch=1.0, holes=4),
        "white_oak_sapling": WHITE_OAK_SAPLING,
        "mountain_ash_log": ash_side,
        "mountain_ash_log_top": log_top(ash_side, ASH_WOOD, 4),
        "mountain_ash_planks": planks(ASH_PLANKS, 6),
        "mountain_ash_leaves": leaves(ASH_LEAF, 33, cells=36, stretch=0.5, holes=5, berries=[(3, 3), (11, 6), (6, 11), (13, 13)]),
        "mountain_ash_sapling": ASH_SAPLING,
    }


def contact_sheet(tex):
    scale, gap = 8, 12
    order = ["log", "log_top", "planks", "leaves", "sapling"]
    names = [f"{w}_{k}" for w in ("white_oak", "mountain_ash") for k in order]
    cell = N * scale
    width = 5 * cell + 6 * gap + 2 * cell + gap
    height = 2 * cell + 3 * gap
    bg = [(58, 58, 64, 255), (70, 70, 78, 255)]

    def pixel(px, py):
        col = (px - gap) // (cell + gap)
        row = (py - gap) // (cell + gap)
        x0 = gap + col * (cell + gap)
        y0 = gap + row * (cell + gap)
        base = bg[((px // 16) + (py // 16)) % 2]
        if 0 <= col < 5 and 0 <= row < 2 and 0 <= px - x0 < cell and 0 <= py - y0 < cell:
            r, g, b, a = tex[names[row * 5 + col]][(py - y0) // scale][(px - x0) // scale]
            return blend(base, (r, g, b, a))
        tx0 = gap + 5 * (cell + gap)
        if row in (0, 1) and 0 <= px - tx0 < 2 * cell and 0 <= py - y0 < cell:
            kind = ("white_oak_leaves", "white_oak_log") if row == 0 else ("mountain_ash_leaves", "mountain_ash_log")
            name = kind[0] if (py - y0) < cell // 2 else kind[1]
            return blend(base, tex[name][((py - y0) // scale) % N][((px - tx0) // scale) % N])
        return base

    def blend(base, c):
        a = c[3] / 255
        return (int(base[0] * (1 - a) + c[0] * a), int(base[1] * (1 - a) + c[1] * a), int(base[2] * (1 - a) + c[2] * a), 255)

    write_png(PREVIEW, width, height, pixel)


def main():
    tex = textures()
    for name, grid in tex.items():
        write_png(BLOCK / f"{name}.png", N, N, lambda x, y, g=grid: g[y][x])
    contact_sheet(tex)
    print("wrote", len(tex), "textures and", PREVIEW)


if __name__ == "__main__":
    main()
