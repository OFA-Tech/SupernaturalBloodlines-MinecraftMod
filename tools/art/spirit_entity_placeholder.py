"""Draws the two placeholder entity textures of the Light and Darkness spirits (128x128, the size of Tensura's Sylphide and Undine textures they replace).

Run from the repository root with `py tools/art/spirit_entity_placeholder.py`. Each is a flat two-colour pattern, not a recolour of Tensura's art: the model
(Tensura's) maps its parts onto a 128x128 sheet, so any 128x128 image is a valid texture. Placeholder art: the owner approves the real texture from a
contact sheet (.superpowers/sdd/2026-12-05-plan-25/report.md lists every placeholder).
"""
from pathlib import Path

from PIL import Image

OUT = Path("src/main/resources/assets/supernaturalbloodlines/textures/entity")
# base colour, stripe colour (white and gold for light, purple and black for darkness)
SPIRITS = {
    "light_spirit": ((250, 246, 230, 255), (236, 196, 72, 255)),
    "darkness_spirit": ((38, 18, 56, 255), (130, 70, 190, 255)),
}


def draw(base, stripe) -> Image.Image:
    img = Image.new("RGBA", (128, 128), base)
    for y in range(128):
        for x in range(128):
            if (x // 4 + y // 4) % 5 == 0:
                img.putpixel((x, y), stripe)
    return img


OUT.mkdir(parents=True, exist_ok=True)
for name, (base, stripe) in SPIRITS.items():
    draw(base, stripe).save(OUT / f"{name}.png")
