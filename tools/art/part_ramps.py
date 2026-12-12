"""After RF.save / face export, encode each material's four shades as neutral greys for PartRamps."""
import json
from pathlib import Path

from PIL import Image

assets = Path(__file__).resolve().parents[2] / "src/main/resources/assets/supernaturalbloodlines"
textures = assets / "textures/entity/race_forms"
for names, ramps in json.loads((assets / "race_forms/part_ramps.json").read_text()).items():
    shades = {tuple(bytes.fromhex(rgb)): 252 - 48 * shade - part
              for part, ramp in enumerate(ramps) for shade, rgb in enumerate(ramp.split())}
    for name in names.split():
        path, = textures.glob(f"*/{name}.png")
        image = Image.open(path).convert("RGBA")
        pixels = image.get_flattened_data() if hasattr(image, "get_flattened_data") else list(image.getdata())
        if all(r == g == b and r in shades.values() for r, g, b, a in pixels if a):
            continue
        image.putdata([((shades[r, g, b],) * 3 + (a,)) if a else (0, 0, 0, 0)
                       for r, g, b, a in pixels])
        image.save(path)
