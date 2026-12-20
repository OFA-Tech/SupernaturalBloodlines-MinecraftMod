"""Cross-batch name check: for each named thing (item, block, entity, rite, skill, rung, action, race), every other en_us line that quotes its English name
should quote its pt_br name. Prints the lines that do not, grouped by name. Reads lang/en_us.json and lang/pt_br.json."""
import json, re, sys
from collections import defaultdict

LANG = "src/main/resources/assets/supernaturalbloodlines/lang/"
NAMED = re.compile(r"^(item|block|entity|rite)\.supernaturalbloodlines\.[^.]+$|^supernaturalbloodlines\.(skill\.[^.]+\.name|rung\.[^.]+\.name|hud\.action\.[^.]+|race\.[^.]+)$")
en = json.load(open(LANG + "en_us.json", encoding="utf-8"))
pt = json.load(open(LANG + "pt_br.json", encoding="utf-8"))
names = {}
for k, v in en.items():
    if NAMED.match(k) and k in pt and len(v) >= 6 and " " in v.strip() and v != pt[k]:
        names.setdefault(v, set()).add(pt[k])
out = defaultdict(list)
for k, v in en.items():
    if k not in pt:
        continue
    low = pt[k].lower()
    for name, ptnames in names.items():
        if name in v and not NAMED.match(k) and not any(p.lower() in low for p in ptnames):
            out[name].append(k)
for name, keys in sorted(out.items(), key=lambda x: -len(x[1])):
    print(f"{name!r} -> {sorted(names[name])}: {len(keys)} lines")
    for k in keys[: int(sys.argv[1]) if len(sys.argv) > 1 else 6]:
        print(f"    {k}: {pt[k][:160]}")
print(sum(len(v) for v in out.values()), "lines,", len(out), "names")
