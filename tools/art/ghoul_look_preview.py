"""A contact sheet of the Ghoul look at 8x: the two face masks, the vanilla Steve skin before and after the grey (the same arithmetic as core/raceform/Grey.java,
GREY and TINT as in looks.json), and the face with the kakugan and veins on it (the glow approximated by adding the red of the iris).

  python tools/art/ghoul_look_preview.py <steve.png> <out.png>
"""
import sys
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
PIECES = ROOT / "src/main/resources/assets/supernaturalbloodlines/textures/entity/race_forms/pieces"
GREY, TINT = 0.75, 0xD2D2D2
S = 8


def grey(skin):
    out = skin.copy()
    px = out.load()
    for y in range(out.height):
        for x in range(out.width):
            r, g, b, a = px[x, y]
            lum = 0.299 * r + 0.587 * g + 0.114 * b
            r, g, b = (round(c + (lum - c) * GREY) for c in (r, g, b))
            px[x, y] = (r * (TINT >> 16) // 255, g * (TINT >> 8 & 255) // 255, b * (TINT & 255) // 255, a)
    return out


def checker(w, h):
    img = Image.new("RGBA", (w, h))
    px = img.load()
    for y in range(h):
        for x in range(w):
            c = 70 if (x // S + y // S) % 2 else 90
            px[x, y] = (c, c, c, 255)
    return img


def up(img, k=S):
    return img.resize((img.width * k, img.height * k), Image.NEAREST)


def on_checker(img):
    sheet = checker(img.width * S, img.height * S)
    sheet.alpha_composite(up(img))
    return sheet


def face(skin, marks):
    head = skin.crop((8, 8, 16, 16)).copy()
    for mask in marks:
        head.alpha_composite(mask.crop((8, 8, 16, 16)))
    return head


def glow(head, kakugan):
    px, k = head.load(), kakugan.crop((8, 8, 16, 16)).load()
    for y in range(8):
        for x in range(8):
            r, g, b, a = k[x, y]
            if a and r > 0:
                pr, pg, pb, pa = px[x, y]
                px[x, y] = (min(255, pr + r), min(255, pg + g // 4), min(255, pb + b // 4), pa)
    return head


if __name__ == "__main__":
    steve = Image.open(sys.argv[1]).convert("RGBA")
    kakugan = Image.open(PIECES / "kakugan.png").convert("RGBA")
    veins = Image.open(PIECES / "ghoul_veins.png").convert("RGBA")
    greyed = grey(steve)
    ghoul_face = glow(face(greyed, [veins, kakugan]), kakugan)
    cells = [on_checker(kakugan), on_checker(veins), on_checker(steve), on_checker(greyed)]
    faces = [up(f, 4 * S) for f in (face(steve, []), face(greyed, []), ghoul_face)]
    width = sum(c.width for c in cells) + 10 * (len(cells) + 1)
    height = cells[0].height + faces[0].height + 30
    sheet = Image.new("RGBA", (width, height), (24, 24, 28, 255))
    x = 10
    for c in cells:
        sheet.paste(c, (x, 10))
        x += c.width + 10
    x = 10
    for f in faces:
        sheet.paste(f, (x, cells[0].height + 20))
        x += f.width + 10
    Path(sys.argv[2]).parent.mkdir(parents=True, exist_ok=True)
    sheet.convert("RGB").save(sys.argv[2])
