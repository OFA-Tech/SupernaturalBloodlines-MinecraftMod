"""Translation batches for pt_br.

  split: writes build/i18n/en/batch-NN.json, at most 400 en_us keys each, in en_us order, cut at a key-prefix change when one is near.
  merge: reads build/i18n/pt/batch-NN.json and writes lang/pt_br.json in en_us order (keys with no translation yet are left out).
  check NN: placeholder and § code check of one translated batch against en_us.
"""
import json, os, re, sys

LANG = "src/main/resources/assets/supernaturalbloodlines/lang/"
EN_DIR, PT_DIR = "build/i18n/en", "build/i18n/pt"
MAX, SOFT = 400, 330


def en_us():
    return json.load(open(LANG + "en_us.json", encoding="utf-8"))


def prefix(k):
    return ".".join(k.split(".")[:3])


def split():
    os.makedirs(EN_DIR, exist_ok=True)
    batches, cur = [], {}
    for k, v in en_us().items():
        if len(cur) >= MAX or (len(cur) >= SOFT and prefix(k) != prefix(list(cur)[-1])):
            batches.append(cur)
            cur = {}
        cur[k] = v
    batches.append(cur)
    for i, b in enumerate(batches, 1):
        json.dump(b, open(f"{EN_DIR}/batch-{i:02d}.json", "w", encoding="utf-8", newline="\n"), ensure_ascii=False, indent=2)
        print(f"batch-{i:02d}: {len(b)} keys, {prefix(next(iter(b)))} .. {prefix(list(b)[-1])}")


PH = re.compile(r"%(?:(\d+)\$)?([sd%])")


def slots(v):
    out, n = set(), 1
    for m in PH.finditer(v):
        if m.group(2) == "%":
            out.add("%%")
        else:
            out.add((int(m.group(1)) if m.group(1) else n, m.group(2)))
            if not m.group(1):
                n += 1
    return out


def check(nn):
    en = en_us()
    pt = json.load(open(f"{PT_DIR}/batch-{nn}.json", encoding="utf-8"))
    src = json.load(open(f"{EN_DIR}/batch-{nn}.json", encoding="utf-8"))
    bad = [f"missing {k}" for k in src if k not in pt] + [f"extra {k}" for k in pt if k not in src]
    for k, v in pt.items():
        if k in en:
            if slots(en[k]) != slots(v):
                bad.append(f"placeholders {k}: {en[k]!r} -> {v!r}")
            if sorted(re.findall("§.", en[k])) != sorted(re.findall("§.", v)):
                bad.append(f"codes {k}: {en[k]!r} -> {v!r}")
            if not v.strip() and en[k].strip():
                bad.append(f"empty {k}")
    print("\n".join(bad) if bad else f"batch-{nn}: ok ({len(pt)} keys)")
    return not bad


def merge():
    pt = {}
    for f in sorted(os.listdir(PT_DIR)):
        if f.endswith(".json"):
            pt.update(json.load(open(f"{PT_DIR}/{f}", encoding="utf-8")))
    out = {k: pt[k] for k in en_us() if k in pt}
    with open(LANG + "pt_br.json", "w", encoding="utf-8", newline="\n") as w:
        w.write(json.dumps(out, ensure_ascii=False, indent=2) + "\n")
    print(f"pt_br.json: {len(out)} keys")


if __name__ == "__main__":
    {"split": split, "merge": merge}.get(sys.argv[1], lambda: sys.exit(0 if check(sys.argv[2]) else 1))()
