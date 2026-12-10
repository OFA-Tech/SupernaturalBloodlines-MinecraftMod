#!/usr/bin/env python3
"""Where a race's held item goes: the fixture the tests read and the report of docs/superpowers/specs/2026-12-07-held-item-spots.md.

  python tools/race_forms/held_report.py fixture   # writes src/test/resources/fixtures/race_creature_bones.json (needs the mod jars, read only)
  python tools/race_forms/held_report.py report    # writes the spec's tables from the fixture, looks.json and the race data (no jars needed)

A race is (a) a humanoid model with an arm (the player's own body, or a creature drawn with a vanilla-style arm model), (b) a GeckoLib creature with a hand
bone, or (c) neither: its item goes to the spot of its family (looks.json "held"). The bone picks here are the same rules as core/raceform/HandBones.java;
HeldSpotsTest checks the counts the fixture holds against the Java rules, so the two cannot drift apart.
"""
import json
import os
import re
import sys
import zipfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent.parent
MODS = Path(os.environ.get("SB_MODS", r"C:\Users\caiom\curseforge\minecraft\Instances\SupernaturalBloodlines\mods"))
FIXTURE = ROOT / "src/test/resources/fixtures/race_creature_bones.json"
LOOKS = ROOT / "src/main/resources/assets/supernaturalbloodlines/race_forms/looks.json"
DATA = ROOT / "src/main/resources/data/supernaturalbloodlines/race_forms"
MODELS = ROOT / "src/main/resources/assets/supernaturalbloodlines/race_forms/geo/models"
SPEC = ROOT / "docs/superpowers/specs/2026-12-07-held-item-spots.md"

# renderers that draw a vanilla-style arm model (PlayerLikeRenderer: LivingEntityRenderer with a humanoid model)
HUMANOID = {"tensura:goblin", "tensura:zombie", "tensura:skeleton"}
# creatures drawn by a vanilla or unknown-model renderer with no ArmedModel and no GeckoLib
VANILLA = {"minecraft:iron_golem": 2.7, "minecraft:warden": 2.9, "mysticism:clay_golem": 2.7}
# entity id -> the geo file its renderer draws (the default is assets/tensura/geo/entity/<name>.geo.json)
GEO_ALIAS = {"tensura:metal_slime": "slime", "tensura:evil_centipede": "evil_centipede_head"}

ITEM_BLOCKS = 1.0
MAX_SHARE = 0.6


def normal(name):
    return re.sub(r"[^a-z]", "", name.lower())


def accepted(kind, side, initial):
    if kind == "item":
        return [side + "item", "item" + side, side + "handitem", "handitem" + side]
    if kind == "hand":
        return [side + "hand", "hand" + side, initial + "hand", "hand" + initial]
    return [side + "arm", "arm" + side, side + "forearm", "forearm" + side, side + "lowerarm", "lowerarm" + side, initial + "arm", "arm" + initial]


def pick_hand(bones, left):
    side, initial = ("left", "l") if left else ("right", "r")
    for kind in ("item", "hand", "arm"):
        acc = accepted(kind, side, initial)
        for b in bones:
            if normal(b) in acc:
                return b
    return None


HEAD_ORDER = [["head"], ["rotatinghead", "rotatedhead"], ["jaw"], ["mouth"], ["neck"]]


def pick_head(bones):
    for names in HEAD_ORDER:
        for b in bones:
            if normal(b) in names:
                return b
    return None


def geo_info(z, path):
    d = json.loads(z.read(path))
    g = d["minecraft:geometry"][0]
    bones = [b["name"] for b in g["bones"]]
    ys = [(c["origin"][1], c["origin"][1] + c["size"][1]) for b in g["bones"] for c in b.get("cubes", [])]
    height = (max(h for _, h in ys) - min(l for l, _ in ys)) / 16.0 if ys else 1.0
    return bones, round(height, 3)


def build_fixture():
    creatures = set()
    looks = json.loads(LOOKS.read_text(encoding="utf-8"))

    def add(c):
        if isinstance(c, list):
            creatures.update(c)
        elif c:
            creatures.add(c)

    for fam, v in looks.items():
        if fam == "worn":
            continue
        add(v.get("creature"))
        for e in v.get("races", {}).values():
            add(e if isinstance(e, str) else e.get("creature"))
    zips = {}
    out = {"creatures": {}, "models": {}}
    for c in sorted(creatures):
        ns, name = c.split(":")
        if c in HUMANOID:
            out["creatures"][c] = {"kind": "humanoid"}
        elif c in VANILLA:
            out["creatures"][c] = {"kind": "vanilla", "height": VANILLA[c]}
        else:
            jar = next(MODS.glob(ns + "-neoforge-*.jar"))
            z = zips.setdefault(jar, zipfile.ZipFile(jar))
            geo = GEO_ALIAS.get(c, name)
            bones, height = geo_info(z, "assets/%s/geo/entity/%s.geo.json" % (ns, geo))
            out["creatures"][c] = {"kind": "geo", "geo": geo, "height": height, "bones": bones}
    for f in sorted(MODELS.glob("*.json")):
        d = json.loads(f.read_text(encoding="utf-8"))
        bones = []

        def walk(b, out_list):
            out_list.append(b["name"])
            for ch in b.get("children", []):
                walk(ch, out_list)

        for m in d["mounts"]:
            for b in m["bones"]:
                walk(b, bones)
        out["models"][f.stem] = {"bones": bones}
    out["counts"] = classify_all(out)[1]
    FIXTURE.parent.mkdir(parents=True, exist_ok=True)
    FIXTURE.write_text(json.dumps(out, indent=1) + "\n", encoding="utf-8")
    print("fixture written", out["counts"])


# ---- every race ----
def races():
    rows, fams = {}, {}
    for f in sorted(DATA.glob("*.json")):
        if f.name == "fallback.json":
            continue
        d = json.loads(f.read_text(encoding="utf-8"))
        fams.update(d.get("families", {}))
        for r, v in d["races"].items():
            rows[r] = v if isinstance(v, str) else v["family"]
    return rows, fams


def resolve(spec, race):
    """(creature candidates, model, plain, held) of a race: its entry on top of the family's, as LookAssets.merge does."""
    e = spec.get("races", {}).get(race)
    cre, mod, plain, held = spec.get("creature"), spec.get("model"), spec.get("plain", False), spec.get("held")
    if e is not None:
        if isinstance(e, str):
            e = {"creature": e}
        if "creature" in e:
            cre, mod, plain = e["creature"], None, False
        if "model" in e:
            mod, cre, plain = e["model"], None, False
        if e.get("plain"):
            cre, mod, plain = None, None, True
        if "held" in e:
            held = e["held"]
    return ([cre] if isinstance(cre, str) else cre), mod, plain, held


def classify(fx, cre, mod):
    """a, b or c for a look; with the reason."""
    if mod:
        return "c", "our body %s (no hand bone is drawn on)" % mod
    if not cre:
        return "a", "the player's own body"
    info = fx["creatures"].get(cre[0])
    if info is None:
        return "c", "unknown creature"
    if info["kind"] == "humanoid":
        return "a", "a humanoid model with an arm (%s)" % cre[0]
    if info["kind"] == "vanilla":
        return "c", "%s: no arm model, no hand bone" % cre[0]
    if pick_hand(info["bones"], False) or pick_hand(info["bones"], True):
        return "b", "%s: hand bone %s" % (cre[0], pick_hand(info["bones"], False) or pick_hand(info["bones"], True))
    return "c", "%s: no hand bone" % cre[0]


def classify_all(fx):
    rows, fams = races()
    looks = json.loads(LOOKS.read_text(encoding="utf-8"))
    counts = {"a": 0, "b": 0, "c": 0}
    detail = []
    for race, fam in sorted(rows.items()):
        fd = fams.get(fam, {})
        if fd.get("renders_itself") or fd.get("human") == "unchanged" or fam not in looks:
            counts["a"] += 1
            detail.append((race, fam, "a", "drawn as the player (or by another mod)", None))
            continue
        cre, mod, plain, held = resolve(looks[fam], race)
        k, why = classify(fx, cre, mod)
        counts[k] += 1
        detail.append((race, fam, k, why, held))
    return detail, counts


def write_report():
    fx = json.loads(FIXTURE.read_text(encoding="utf-8"))
    detail, counts = classify_all(fx)
    looks = json.loads(LOOKS.read_text(encoding="utf-8"))
    fams = {}
    for race, fam, k, why, held in detail:
        f = fams.setdefault(fam, {"a": 0, "b": 0, "c": 0, "why": {}})
        f[k] += 1
        f["why"].setdefault(why, 0)
        f["why"][why] += 1
    lines = ["# Held item spots (2026-12-07)", "",
             "Owner playtest 2026-12-07: as a slime, a held sword is drawn huge and standing in the middle of the screen behind the creature in the third person.", "",
             "## Root cause", "",
             "`HeldItemSpot.draw` put the item at the spot of the family's look in the frame of the body (`180 - bodyYaw` about Y, like the vanilla renderer). In that frame the front of a creature is **-z**; the spots in looks.json are written as if +z were the front (the Mimicry default `HeldSpotDefault` says \"in front of the body\" too), so every item that has no hand was drawn **behind** the creature. The slime's spot was also `rot 90` about X, which turns the item's blade from standing up toward the back, and the item is drawn at the size of a held sword (about 1 block) whatever the creature, a 0.5 block slime included. From behind (third person) the sword is between the camera and the slime, near the camera: huge and vertical. Found by reading the code and the models (not reproduced in a client): the lizardman's old fallback spot had the same sign.", "",
             "## What changed", "",
             "- A spot is now `{anchor, x, y, z, yaw, rot, scale, grip, off}` (looks.json `held`); z is **forward** (the frame draws it at -z), the item points forward like a hand-held item (`rot` 0), `yaw` 90 turns it across the body (a stick in a mouth), `scale` is the size of the item (1 = as in a hand) and is clamped to 0.6 of the creature's height at draw time, `grip` shifts the item back along its own axis so it is held by its middle, `off` is `mirror` (the off-hand item on the other side) or `hide`.",
             "- `anchor`: `hand` (the creature's hand bone or arm; this spot is the fallback when none is found), `head` (the head bone, found by name: head, rotatinghead, jaw, mouth, neck; the item sits at the front of the head box so it follows head motion; no head bone: the `body` spot), `body` (a spot on the body: x and z in units of the creature's width, y in units of its height, z forward).", "",
             "- The class is what the creature has, the spot says what is used: an `army_wasp` has a leg bone that matches a hand, but its look says `head`, so the item is in its mandibles; a creature that draws its own items (lizardman, orcs, daemons, goblin, skeleton, zombie) draws both hands itself and ignores the spot.", "- Held by the first anchor that works: the creature's own item layer, then `head` when the look says so and a head bone exists, then the hand bone, then the spot on the body.", "", "## Counts (%d races)" % sum(counts.values()), "",
             "| class | races | what |", "|---|---|---|",
             "| (a) humanoid model with an arm | %d | the player's own body (pieces, plain, worn marks, races drawn by another mod) and creatures with a vanilla-style arm model (goblin, zombie, skeleton) |" % counts["a"],
             "| (b) GeckoLib creature with a hand bone | %d | the item goes on the creature's own hand bone (HandBones) |" % counts["b"],
             "| (c) neither | %d | the item goes to the family's spot below |" % counts["c"], "",
             "## Per family", "", "| family | a | b | c | held spot (anchor x y z yaw rot scale off) | classes |", "|---|---|---|---|---|---|"]
    for fam in sorted(fams):
        h = looks.get(fam, {}).get("held") or {}
        spot = "-" if not h else "%s %s %s %s %s %s %s %s" % (h.get("anchor", "body"), h.get("x", 0), h.get("y", 0), h.get("z", 0), h.get("yaw", 0), h.get("rot", 0), h.get("scale", 1), h.get("off", "mirror"))
        why = "; ".join("%s (%d)" % (w, n) for w, n in sorted(fams[fam]["why"].items()))
        lines.append("| %s | %d | %d | %d | %s | %s |" % (fam, fams[fam]["a"], fams[fam]["b"], fams[fam]["c"], spot, why))
    lines += ["", "## Races of class (c)", ""]
    for race, fam, k, why, held in detail:
        if k == "c":
            lines.append("- `%s` (%s): %s" % (race, fam, why))
    lines += ["", "Generated by `python tools/race_forms/held_report.py report`; the bones are in `src/test/resources/fixtures/race_creature_bones.json` (made from the jars by `fixture`).", ""]
    SPEC.parent.mkdir(parents=True, exist_ok=True)
    SPEC.write_text("\n".join(lines), encoding="utf-8")
    print("report written", counts)


if __name__ == "__main__":
    cmd = sys.argv[1] if len(sys.argv) > 1 else "report"
    {"fixture": build_fixture, "report": write_report}[cmd]()
