"""Lists data-JSON string fields that look like shown text (letters and a space, not an id).

Usage: python tools/i18n/scan_data_text.py  -> prints dir/field counts and a sample per group.
"""
import json, os, re, sys
from collections import defaultdict

ROOT = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "resources", "data", "supernaturalbloodlines")
TEXTY = re.compile(r"[A-Za-z]{2,}.*\s.*[A-Za-z]")
IDISH = re.compile(r"^[a-z0-9_.:/#-]+$")


def walk(node, path, out):
    if isinstance(node, dict):
        for k, v in node.items():
            walk(v, path + [k], out)
    elif isinstance(node, list):
        for v in node:
            walk(v, path + ["[]"], out)
    elif isinstance(node, str) and TEXTY.search(node) and not IDISH.match(node):
        out.append((".".join(path), node))


groups = defaultdict(list)
for dp, _, fs in os.walk(ROOT):
    for f in fs:
        if not f.endswith(".json"):
            continue
        p = os.path.join(dp, f)
        rel = os.path.relpath(dp, ROOT).replace("\\", "/")
        try:
            data = json.load(open(p, encoding="utf-8"))
        except Exception as e:
            print("BAD", p, e, file=sys.stderr)
            continue
        hits = []
        walk(data, [], hits)
        for field, val in hits:
            groups[(rel, re.sub(r"\.\[\]", "[]", field))].append((f, val))

for (rel, field), vals in sorted(groups.items()):
    print(f"{len(vals):4d} {rel} :: {field} :: e.g. {vals[0][0]} = {vals[0][1][:70]!r}")
