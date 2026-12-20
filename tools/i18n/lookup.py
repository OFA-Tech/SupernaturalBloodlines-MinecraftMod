"""Shows how the pack mods translate a word: python tools/i18n/lookup.py word [word...] (prints up to 4 en -> pt pairs per source)."""
import re, sys
sys.path.insert(0, __file__.rsplit("\\", 1)[0].rsplit("/", 1)[0])
import zipfile, json, os

MODS = r"C:\Users\caiom\curseforge\minecraft\Instances\OFA - Holy Packs (Client)\mods"
SOURCES = [("Tensura", "tensura-neoforge-", "assets/tensura/lang/"), ("Vampirism", "Vampirism-", "assets/vampirism/lang/"),
           ("VGuide", "Vampirism-", "assets/vampirismguide/lang/"), ("Werewolves", "Werewolves-", "assets/werewolves/lang/"),
           ("Enchanted", "enchanted-neoforge-", "assets/enchanted/lang/")]
data = []
for label, prefix, lang in SOURCES:
    j = next(os.path.join(MODS, f) for f in sorted(os.listdir(MODS)) if f.startswith(prefix) and f.endswith(".jar"))
    with zipfile.ZipFile(j) as z:
        en = json.loads(z.read(lang + "en_us.json").decode("utf-8-sig"))
        pt = json.loads(z.read(lang + "pt_br.json").decode("utf-8-sig"))
    data.append((label, en, pt))
sys.stdout.reconfigure(encoding="utf-8")
for w in sys.argv[1:]:
    print("==", w)
    rx = re.compile(r"\b" + re.escape(w) + r"\b", re.I)
    for label, en, pt in data:
        hits = [(e, pt[k]) for k, e in en.items() if isinstance(e, str) and k in pt and rx.search(e)]
        hits.sort(key=lambda h: len(h[0]))
        for e, p in hits[:4]:
            print(f"  [{label}] {e[:60]} -> {p[:70]}")
