"""Adds or sets keys in a lang file without reformatting the lines already there (en_us mixes escaped and raw non-ASCII).

As a module: add(path, {key: value}) appends new keys before the closing brace; existing keys with a different value raise unless replace=True.
"""
import json

EN = "src/main/resources/assets/supernaturalbloodlines/lang/en_us.json"


def add(path, entries, replace=False):
    text = open(path, encoding="utf-8").read()
    current = json.loads(text)
    fresh = {}
    for k, v in entries.items():
        if k in current:
            if current[k] != v:
                if not replace:
                    raise SystemExit(f"{k} already holds {current[k]!r}, not {v!r}")
                old = json.dumps(k, ensure_ascii=False) + ": " + json.dumps(current[k], ensure_ascii=False)
                if old not in text:
                    raise SystemExit(f"cannot find the line of {k} to replace")
                text = text.replace(old, json.dumps(k, ensure_ascii=False) + ": " + json.dumps(v, ensure_ascii=False), 1)
            continue
        fresh[k] = v
    if fresh:
        body = text.rstrip()
        assert body.endswith("}")
        body = body[:-1].rstrip()
        lines = ",\n".join(f"  {json.dumps(k, ensure_ascii=False)}: {json.dumps(v, ensure_ascii=False)}" for k, v in fresh.items())
        text = body + ",\n" + lines + "\n}\n"
    json.loads(text)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        f.write(text)
    return len(fresh)
