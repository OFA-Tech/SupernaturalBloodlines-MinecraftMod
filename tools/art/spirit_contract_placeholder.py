"""Draws the six placeholder Spirit Contract item icons (a sealed scroll in the colour of each element) at textures/item/spirit_contract_<element>.png.

Run from the repository root with `py tools/art/spirit_contract_placeholder.py`. It is placeholder art: the owner approves the real one from a contact
sheet (.superpowers/sdd/2026-12-05-plan-25/report.md lists every placeholder).
"""
from pathlib import Path

from PIL import Image

OUT = Path("src/main/resources/assets/supernaturalbloodlines/textures/item")

# 16x16 pixel map: . clear, k outline, p paper, s seal, h highlight on the seal, r ribbon
ART = [
    "................",
    "..kkkkkkkkkkkk..",
    ".kppppppppppppk.",
    ".kppppppppppppk.",
    ".kpkkkkkkkkkkpk.",
    ".kppppppppppppk.",
    ".kpkkkkkkkkkkpk.",
    ".kppppppppppppk.",
    ".kpppprrrrpppkk.",
    ".kpppprssrpppk..",
    ".kpppprshsrppk..",
    ".kppppprssrppk..",
    ".kppppprrrrppk..",
    ".kpppppppppppk..",
    "..kkkkkkkkkkkk..",
    "................",
]
PAPER = (232, 220, 190, 255)
OUTLINE = (58, 42, 30, 255)
ELEMENTS = {
    "fire": ((214, 64, 24, 255), (255, 170, 60, 255)),
    "water": ((40, 110, 214, 255), (140, 200, 255, 255)),
    "wind": ((90, 190, 140, 255), (200, 255, 225, 255)),
    "earth": ((120, 84, 46, 255), (190, 150, 96, 255)),
    "light": ((236, 200, 64, 255), (255, 250, 200, 255)),
    "dark": ((88, 40, 130, 255), (170, 110, 220, 255)),
}


def draw(seal, highlight) -> Image.Image:
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    colours = {"k": OUTLINE, "p": PAPER, "s": seal, "h": highlight, "r": OUTLINE}
    for y, row in enumerate(ART):
        for x, cell in enumerate(row):
            if cell in colours:
                img.putpixel((x, y), colours[cell])
    return img


OUT.mkdir(parents=True, exist_ok=True)
for element, (seal, highlight) in ELEMENTS.items():
    draw(seal, highlight).save(OUT / f"spirit_contract_{element}.png")
