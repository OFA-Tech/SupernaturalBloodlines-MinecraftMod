"""Encode item textures and verify their default RGBA against the pre-conversion art."""
import argparse
import colorsys
import hashlib
import json
from collections import defaultdict
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "src/main/resources/assets/supernaturalbloodlines"
TEXTURES = ASSETS / "textures"
RAMPS = ASSETS / "item_ramps.json"
ORIGINALS = ROOT / "src/test/resources/item_ramps/originals.json"
GILBERT = {"item/resurrection_ring", "item/3d/resurrection_ring", "item/3d/curio_resurrection_ring"}


def pixels(key):
    with Image.open(TEXTURES / f"{key}.png") as image:
        rgba = image.convert("RGBA")
        return rgba.size, [p if p[3] else (0, 0, 0, 0) for p in rgba.get_flattened_data()]


def digest(data):
    return hashlib.sha256(b"".join(map(bytes, data))).hexdigest()


def make_ramps(colours, pins):
    ramps = list(pins.values())
    pinned = [rgb for ramp in ramps for rgb in ramp.split()]
    if len(set(pinned)) != len(pinned) or not set(pinned) <= colours:
        raise ValueError(f"duplicate or missing pinned colour: {pins}")
    groups = defaultdict(list)
    for rgb in sorted(colours - set(pinned)):
        h, s, v = colorsys.rgb_to_hsv(*bytes.fromhex(rgb))
        groups[round(h * 12) % 12 if s > .12 else -1].append((v, rgb))
    for cluster in groups.values():
        by_value = [rgb for _, rgb in sorted(cluster, reverse=True)]
        ramps.extend(" ".join(by_value[i:i+4]) for i in range(0, len(by_value), 4))
    return ramps


def lookup(ramps):
    if len(ramps) > 48 or any(not 1 <= len(r.split()) <= 4 for r in ramps):
        raise ValueError(f"invalid ramp size: {ramps}")
    return {(252 - 48 * shade - part,) * 3: tuple(bytes.fromhex(rgb))
            for part, ramp in enumerate(ramps) for shade, rgb in enumerate(ramp.split())}


def remap(data, table):
    return [(*table[p[:3]], p[3]) if p[3] else p for p in data]


def verify(key, data, originals):
    if key in originals and digest(data) != originals[key]:
        raise ValueError(f"{key}: RGBA SHA-256 mismatch")


def texture_id(path):
    p = Path(path)
    if p.is_file():
        p = p.resolve().relative_to(TEXTURES)
    return p.with_suffix("").as_posix()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    mode = parser.add_mutually_exclusive_group()
    mode.add_argument("--hashes", action="store_true")
    mode.add_argument("--check", action="store_true")
    parser.add_argument("paths", nargs="*")
    args = parser.parse_args()
    keys = sorted(p.relative_to(TEXTURES).with_suffix("").as_posix()
                  for p in (TEXTURES / "item").rglob("*.png"))
    if args.hashes:
        if RAMPS.exists():
            parser.error("take hashes before encoding")
        hashes = {k: digest(pixels(k)[1]) for k in keys if k not in GILBERT}
        ORIGINALS.parent.mkdir(parents=True, exist_ok=True)
        with ORIGINALS.open("x", encoding="utf8") as out:
            out.write(json.dumps(hashes, indent=2) + "\n")
        print(f"{len(hashes)} originals, {len(keys)} textures")
        return
    originals = json.loads(ORIGINALS.read_text())
    config = json.loads((ROOT / "art/items/ramp_parts.json").read_text())
    doc = json.loads(RAMPS.read_text()) if RAMPS.exists() else {"textures": {}, "choices": {}}
    groups = doc["textures"]
    encoded = {k: names for names in groups for k in names.split()}
    selected = {texture_id(p) for p in args.paths} if args.paths else set(keys)
    missing = (selected | set(originals) | set(encoded)) - set(keys)
    if missing:
        parser.error(f"missing textures: {missing}")
    if args.check:
        for key in sorted(selected):
            data = pixels(key)[1]
            if key in encoded:
                data = remap(data, lookup(groups[encoded[key]]))
            verify(key, data, originals)
        print(f"{len(selected & set(originals))} hashes matched, {len(selected & set(encoded))} encoded")
        return

    doc["palettes"] = config["palettes"]
    compass = " ".join(k for k in keys if k.startswith("item/vampire_compass_"))
    for key in sorted(selected):
        size, data = pixels(key)
        if key in encoded and all(r == g == b for r, g, b, a in data):
            verify(key, remap(data, lookup(groups[encoded[key]])), originals)
            continue
        names = compass if key in compass.split() else key
        if names == compass and not set(names.split()) <= selected:
            parser.error("encode all compass frames together")
        pins = config["parts"].get(key, {})
        if names == compass and key != names.split()[0]:
            ramps = groups[names]
        else:
            colours = {bytes(p[:3]).hex() for name in names.split() for p in pixels(name)[1] if p[3]}
            ramps = make_ramps(colours, pins)
        table = lookup(ramps)
        grey = remap(data, {rgb: level for level, rgb in table.items()})
        verify(key, remap(grey, table), originals)
        groups[names] = ramps
        for index, part in enumerate(pins):
            palette = {"seal": "dye", "liquid": "dye", "metal": "metal"}.get(part)
            if palette:
                doc["choices"][key] = {"part": index, "palette": palette}
        image = Image.new("RGBA", size)
        image.putdata(grey)
        image.save(TEXTURES / f"{key}.png")
    RAMPS.write_text(json.dumps(doc, indent=2) + "\n", newline="\n")


if __name__ == "__main__":
    main()
