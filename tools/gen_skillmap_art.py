"""Writes the placeholder skill-map art (white shapes, tinted by the screen) with the standard library only.

    python tools/gen_skillmap_art.py

Each texture is its own file so real art can replace it without code. 64x64 RGBA unless noted.
"""
import math
import os
import struct
import zlib

OUT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "supernaturalbloodlines", "textures", "gui", "skillmap")
S = 64


def png(path, w, h, px):
    raw = b"".join(b"\x00" + b"".join(struct.pack("BBBB", *px(x, y)) for x in range(w)) for y in range(h))

    def chunk(tag, data):
        c = struct.pack(">I", len(data)) + tag + data
        return c + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)

    with open(path, "wb") as f:
        f.write(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0)) + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))


def shape(sd):
    def px(x, y):
        d = sd((x + 0.5 - S / 2) / (S / 2 - 3), (y + 0.5 - S / 2) / (S / 2 - 3)) * (S / 2 - 3)
        if d > 1.0:
            return (255, 255, 255, 0)
        if d > -4.0:
            return (255, 255, 255, 255 if d <= 0 else int(255 * (1 - d)))
        return (255, 255, 255, 70)
    return px


def disc(u, v):
    return math.hypot(u, v) - 1


def box(u, v):
    return max(abs(u), abs(v)) - 0.86


def diamond(u, v):
    return (abs(u) + abs(v)) - 1.15


def plate(x, y):
    u, v = (x + 0.5 - S / 2) / (S / 2), (y + 0.5 - S / 2) / (S / 2)
    e = max(0.0, 1.0 - max(abs(u), abs(v)) ** 4)
    return (255, 255, 255, int(255 * e * e))


def medallion(x, y):
    u, v = (x + 0.5 - S / 2) / (S / 2), (y + 0.5 - S / 2) / (S / 2)
    r = math.hypot(u, v)
    if r > 1:
        return (255, 255, 255, 0)
    a = 255 if (0.82 < r <= 0.96 or 0.18 < r < 0.28 or abs(abs(u) - abs(v)) < 0.05 and r > 0.28 and r < 0.82) else 90
    return (255, 255, 255, a)


def gate(x, y):
    u, v = (x + 0.5 - S / 2) / (S / 2), (y + 0.5 - S / 2) / (S / 2)
    inside = abs(u) < 0.7 and v > -0.9 and (v > -0.2 or math.hypot(u, v + 0.2) < 0.7)
    rim = inside and not (abs(u) < 0.5 and v > -0.9 and (v > -0.2 or math.hypot(u, v + 0.2) < 0.5))
    return (255, 255, 255, 255 if rim else (60 if inside else 0))


def orm(x, y):
    u, v = (x + 0.5 - S / 2) / (S / 2), (y + 0.5 - S / 2) / (S / 2)
    return (255, 255, 255, 255 if abs(math.hypot(u, v) - 0.6) < 0.12 else 0)


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    for name, fn in (("node_round", shape(disc)), ("node_square", shape(box)), ("node_diamond", shape(diamond)), ("plate", plate), ("medallion", medallion), ("gate", gate), ("or", orm)):
        png(os.path.join(OUT, name + ".png"), S, S, fn)
        print("wrote", name)
