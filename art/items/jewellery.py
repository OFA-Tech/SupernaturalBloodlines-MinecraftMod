"""Writes the witch jewellery art (plan task 6) and only that, so the grey-encoded textures of every other item stay as they are.

Icons (icons.py), held 3D models (models3d.py, exported here like curio.py does, without Blockbench) and worn models (curio.py) for the
Vervain Ring, the three Lockets and Bracelets, the two gems and the Gilbert signet (the Resurrection Ring), plus one child model per metal
for every worn piece. Then encodes the new textures to grey ramps and writes the metal overrides:

    py art/items/jewellery.py
"""
import json
import subprocess
import sys
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
import curio  # noqa: E402
import models3d as m3  # noqa: E402
from draw import hexc  # noqa: E402
from icons import ICONS  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "src/main/resources/assets/supernaturalbloodlines"
TEX = ASSETS / "textures/item"
MODELS = ASSETS / "models/item"
NS = "supernaturalbloodlines:item/"

PIECES = ["vervain_ring", "sun_necklace", "moon_necklace", "vervain_necklace", "sun_bracelet", "moon_bracelet", "vervain_bracelet", "resurrection_ring"]
GEMS = ["black_kyanite", "black_resurrection_stone"]
METAL = "d4dae4 aab3c4 6a7388"
NETHERITE = "786673 493c43 241e27"


def palette_png(m, path):
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    assert len(m.pal) <= 256, m.name
    for h, i in m.pal.items():
        im.putpixel((i % 16, i // 16), hexc(h))
    im.save(path)


def held_model(m):
    """models/item/<id>_3d.json from a models3d spec, as bb_helpers.js exports it."""
    spec = m.spec()
    els = []
    for c in spec["cubes"]:
        faces = {}
        for face, idx in c["c"].items():
            if idx is not None:
                px, py = idx % 16, idx // 16
                faces[face] = {"uv": [px + 0.2, py + 0.2, px + 0.8, py + 0.8], "texture": "#0"}
        e = {"name": c["n"], "from": c["f"], "to": c["t"]}
        if "r" in c:
            e["rotation"] = {"angle": c["r"][1], "axis": c["r"][0], "origin": c["o"]}
        e["faces"] = faces
        els.append(e)
    tex = NS + "3d/" + m.name
    (m3.SPEC / f"{m.name}.json").write_text(json.dumps(spec, indent=1))
    return {"textures": {"0": tex, "particle": tex}, "elements": els, "display": spec["display"]}


def write(path, data):
    path.write_text(json.dumps(data, indent=2) + "\n", newline="\n")


def main():
    changed = []
    for name in PIECES + GEMS:
        ICONS[name].img().save(TEX / f"{name}.png")
        changed.append(TEX / f"{name}.png")
        m = m3.MODELS[name]
        palette_png(m, TEX / "3d" / f"{name}.png")
        changed.append(TEX / "3d" / f"{name}.png")
        write(MODELS / f"{name}_3d.json", held_model(m))
        loader = {"loader": "neoforge:separate_transforms", "gui_light": "front", "base": {"parent": NS + f"{name}_3d"},
                  "perspectives": {"gui": {"parent": "minecraft:item/generated", "textures": {"layer0": NS + name}}}}
        write(MODELS / f"{name}.json", loader)

    curio.CURIO.mkdir(parents=True, exist_ok=True)
    worn = {}
    for ring in ("vervain_ring", "resurrection_ring"):
        worn[ring] = {(slim, left): curio.build(ring, slim) for slim in (False, True) for left in (False, True)}
    for piece in curio.BRACELETS:
        worn[piece] = {(slim, left): curio.build_bracelet(piece, slim) for slim in (False, True) for left in (False, True)}
    for piece in curio.NECKLACES:
        worn[piece] = {None: curio.build_necklace(piece)}
    for piece, variants in worn.items():
        for key, m in variants.items():
            name = piece if key is None else piece + ("_slim" if key[0] else "") + ("_left" if key[1] else "")
            write(curio.CURIO / f"{name}.json", curio.to_model(m, left=key is not None and key[1]))
        first = next(iter(variants.values()))
        palette_png(first, TEX / "3d" / f"curio_{piece}.png")
        changed.append(TEX / "3d" / f"curio_{piece}.png")
    # one child per metal for every worn model, the old rings' too: RingDraw picks <model>_<metal>
    for f in sorted(curio.CURIO.glob("*.json")):
        name = f.stem
        if any(name.endswith("_" + metal) for metal in curio.METALS):
            continue
        piece = name.replace("_slim", "").replace("_left", "")
        for metal in curio.METALS:
            write(curio.CURIO / f"{name}_{metal}.json", curio.metal_child(name, f"{NS}3d/curio_{piece}_{metal}"))

    parts_file = ROOT / "art/items/ramp_parts.json"
    parts = json.loads(parts_file.read_text())
    for name in PIECES:
        for key in (f"item/{name}", f"item/3d/{name}", f"item/3d/curio_{name}"):
            # the signet's icon and held model are drawn in netherite, its default; the worn palette is never shown without a metal child
            parts["parts"][key] = {"metal": NETHERITE if name == "resurrection_ring" and "curio_" not in key else METAL}
    # the file's own layout: palettes indented, one part per line
    pal = json.dumps({"palettes": parts["palettes"]}, indent=2)[1:-2]
    rows = ",\n".join(f"    {json.dumps(k)}: {json.dumps(v)}" for k, v in parts["parts"].items())
    parts_file.write_text("{" + pal + ',\n  "parts": {\n' + rows + "\n  }\n}\n", newline="\n")
    json.loads(parts_file.read_text())

    py = sys.executable
    subprocess.run([py, str(ROOT / "tools/art/item_ramps.py"), *map(str, changed)], check=True, cwd=ROOT)
    subprocess.run([py, str(ROOT / "tools/art/item_overrides.py")], check=True, cwd=ROOT / "tools/art")
    print(len(changed), "textures,", len(worn), "worn pieces")


if __name__ == "__main__":
    main()
