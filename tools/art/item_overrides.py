"""Generate tint overrides after item_ramps.py. Palette order is the item property order."""
import json
from copy import deepcopy
from item_ramps import ASSETS, RAMPS

MODELS = ASSETS / "models/item"
PREFIX = "supernaturalbloodlines:item/"


def write(name, model):
    (MODELS / f"{name}.json").write_text(json.dumps(model, indent=2) + "\n", newline="\n")


def generate(name, suffixes, has_3d, prop):
    model = json.loads((MODELS / f"{name}.json").read_text())
    overrides = model.pop("overrides", [])
    if any(set(row["predicate"]) not in ({"supernaturalbloodlines:tint"}, {prop}) for row in overrides):
        raise ValueError(f"{name}: unrelated overrides")
    rows = []
    for i, suffix in enumerate(suffixes, 1):
        child = deepcopy(model)
        if name.endswith("_3d"):
            child = {"parent": PREFIX + name, "textures": {
                slot: texture + "_" + suffix for slot, texture in model["textures"].items()
            }}
        elif "perspectives" in model:
            child["perspectives"]["gui"]["textures"]["layer0"] += "_" + suffix
            if has_3d:
                child["base"]["parent"] += "_" + suffix
        else:
            child["textures"]["layer0"] += "_" + suffix
        variant = f"{name}_{suffix}"
        write(variant, child)
        rows.append({"predicate": {prop: i / (len(suffixes) + 1)},
                     "model": PREFIX + variant})
    model["overrides"] = rows
    write(name, model)


if __name__ == "__main__":
    data = json.loads(RAMPS.read_text())
    for key, choice in data["choices"].items():
        if key.startswith("item/3d/"):
            continue
        name = key.removeprefix("item/")
        palette = data["palettes"][choice["palette"]]
        prop = "supernaturalbloodlines:metal" if choice["palette"] == "metal" else "supernaturalbloodlines:tint"
        has_3d = f"item/3d/{name}" in data["choices"]
        if has_3d:
            generate(name + "_3d", palette, True, prop)
        generate(name, palette, has_3d, prop)
