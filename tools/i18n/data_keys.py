"""Writes the en_us lines of every shown data name (DataText keys: rungs, skills, quests) from the data JSON's own English. Run from the repo root."""
import glob, json, os, sys
sys.path.insert(0, os.path.dirname(__file__))
import langfile

DATA = "src/main/resources/data/supernaturalbloodlines/supernatural"


def key(kind, id_, field):
    return f"supernaturalbloodlines.{kind}.{id_.lower()}.{field}"


entries = {}
for f in sorted(glob.glob(DATA + "/ladder/*.json")):
    for r in json.load(open(f, encoding="utf-8"))["rungs"]:
        entries[key("rung", r["id"], "name")] = r["name"]
for kind in ("skill", "quest"):
    for f in sorted(glob.glob(f"{DATA}/{kind}/*.json")):
        o = json.load(open(f, encoding="utf-8"))
        entries[key(kind, o["id"], "name")] = o["name"]
print(langfile.add(langfile.EN, entries), "added of", len(entries))
