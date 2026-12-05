#!/usr/bin/env python3
"""Seeds src/main/resources/data/supernaturalbloodlines/race_forms/<mod>.json from the race inventory.

  python tools/race_forms/seed_families.py [inventory] [outdir]

inventory: one race id per line (default build/race-inventory.txt, written by RaceInventoryGameTests.dump).
Families come from families.json, ids are sorted into families by patterns.txt (first match wins); ids that match nothing go to
build/race-unmatched.txt and are left out of the files (a race with no row changes nothing). Standard library only.
"""
import json
import re
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent.parent
inventory = Path(sys.argv[1]) if len(sys.argv) > 1 else ROOT / 'build' / 'race-inventory.txt'
outdir = Path(sys.argv[2]) if len(sys.argv) > 2 else ROOT / 'src' / 'main' / 'resources' / 'data' / 'supernaturalbloodlines' / 'race_forms'

PART = {"type": "supernaturalbloodlines:part_enabled", "part": "raceForms"}
FILES = {  # namespace -> (file stem, conditions)
    'tensura': ('tensura', [{"type": "neoforge:mod_loaded", "modid": "tensura"}, PART]),
    'tensura_kumodesu': ('tensura_kumodesu', [{"type": "neoforge:mod_loaded", "modid": "tensura_kumodesu"}]),
    'mysticism': ('mysticism', [{"type": "neoforge:mod_loaded", "modid": "mysticism"}]),
    'ascension': ('ascension', [{"type": "neoforge:mod_loaded", "modid": "ascension"}]),
    'tensurahorizons': ('tensurahorizons', [{"type": "neoforge:mod_loaded", "modid": "tensurahorizons"}]),
    'stextras': ('stextras', [{"type": "neoforge:mod_loaded", "modid": "stextras"}]),
    'supernaturalbloodlines': ('ours', [PART]),
}

patterns = []
for line in (HERE / 'patterns.txt').read_text(encoding='utf-8').splitlines():
    if not line.strip() or line.startswith('#'):
        continue
    family, regex = line.split('\t', 1)
    patterns.append((family, re.compile(regex)))
families = json.loads((HERE / 'families.json').read_text(encoding='utf-8'))
families.pop('_comment', None)

ids = sorted({l.strip() for l in inventory.read_text(encoding='utf-8').splitlines() if ':' in l.strip()})
rows = {ns: {} for ns in FILES}
unmatched = []
for rid in ids:
    ns = rid.split(':', 1)[0]
    if ns not in FILES:
        unmatched.append(rid)
        continue
    for family, rx in patterns:
        if rx.search(rid):
            rows[ns][rid] = family
            break
    else:
        unmatched.append(rid)

outdir.mkdir(parents=True, exist_ok=True)
for ns, (stem, conditions) in FILES.items():
    doc = {"neoforge:conditions": conditions}
    if ns in families:
        doc["families"] = families[ns]
    doc["races"] = dict(sorted(rows[ns].items()))
    (outdir / (stem + '.json')).write_text(json.dumps(doc, indent=2) + '\n', encoding='utf-8')

(ROOT / 'build').mkdir(exist_ok=True)
(ROOT / 'build' / 'race-unmatched.txt').write_text('\n'.join(unmatched) + '\n', encoding='utf-8')
counts = {}
for ns in rows:
    for f in rows[ns].values():
        counts[f] = counts.get(f, 0) + 1
print(len(ids), 'ids,', sum(len(r) for r in rows.values()), 'placed,', len(unmatched), 'unmatched')
print(', '.join(f'{k} {v}' for k, v in sorted(counts.items())))
