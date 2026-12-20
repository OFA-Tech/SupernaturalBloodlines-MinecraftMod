"""Builds docs/i18n/glossary-pt_br.md: pairs en_us and pt_br values by key from the pack mods' jars, keeps short terms our en_us uses.

Usage: python tools/i18n/glossary.py "<mods folder>"
"""
import json, os, re, sys, zipfile
from collections import defaultdict

MODS = sys.argv[1] if len(sys.argv) > 1 else r"C:\Users\caiom\curseforge\minecraft\Instances\OFA - Holy Packs (Client)\mods"
ROOT = os.path.join(os.path.dirname(__file__), "..", "..")
SOURCES = [  # (label, jar prefix, lang path prefix)
    ("Tensura", "tensura-neoforge-", "assets/tensura/lang/"),
    ("Vampirism", "Vampirism-", "assets/vampirism/lang/"),
    ("Vampirism guide", "Vampirism-", "assets/vampirismguide/lang/"),
    ("Werewolves", "Werewolves-", "assets/werewolves/lang/"),
    ("Enchanted", "enchanted-neoforge-", "assets/enchanted/lang/"),
]
OURS = [
    ("bloodline", "linhagem", "the mod name Supernatural Bloodlines stays"),
    ("lineage (werewolf)", "ascendência", "kept apart from bloodline"),
    ("sire / to sire", "criador / criar", "the vampire who turned you; \"sire bond\" = vínculo de criador"),
    ("sired (noun)", "cria(s)", "the ones a vampire turned"),
    ("sire line", "linha de criadores", ""),
    ("Original (the Originals)", "Original (os Originais)", "Klaus, Elijah... proper names stay"),
    ("hybrid / tribrid", "híbrido / tríbrido", ""),
    ("heretic", "herege", ""),
    ("ripper", "estripador", "TVD dub"),
    ("coven", "coven", "kept, masculine: o coven; witches' group"),
    ("clan", "clã", "vampire group"),
    ("brotherhood", "irmandade", "hunter group"),
    ("pack", "alcateia", "Werewolves"),
    ("Alpha / Beta / Omega", "Alfa / Beta / Ômega", "Werewolves"),
    ("True Alpha", "Alfa Verdadeiro", ""),
    ("spark (Alpha spark)", "centelha", ""),
    ("witch", "bruxa (bruxo for a man)", "Enchanted"),
    ("rite", "rito", "Enchanted: Rite of Binding = Rito de Vinculação"),
    ("circle (rite circle)", "círculo", "Enchanted: Small/Medium/Large Circle = Círculo Pequeno/Médio/Grande"),
    ("gene", "gene", ""),
    ("rung", "degrau", "a step of a ladder"),
    ("ladder", "escada", ""),
    ("quest", "missão", ""),
    ("task", "tarefa", "Vampirism: Task Master = Mestre das Tarefas"),
    ("skill", "habilidade", "Tensura/Vampirism/Werewolves"),
    ("skill points", "pontos de habilidade", "Vampirism"),
    ("full moon", "lua cheia", ""),
    ("eclipse (lunar)", "eclipse (lunar)", ""),
    ("form / beast form", "forma / forma da fera", "Werewolves"),
    ("to shift", "transformar-se", ""),
    ("turning (being turned)", "transformação", "\"turned\" = transformado"),
    ("transition", "transição", ""),
    ("ward (magic protection)", "proteção", ""),
    ("seal / sealed", "selo / selado", ""),
    ("compel / compulsion", "compelir / compulsão", "TVD dub"),
    ("to feed / feeding", "alimentar-se / alimentação", ""),
    ("bite", "mordida", "Werewolves"),
    ("fang", "presa", "Vampirism guide; prey is also presa: rephrase when both meet"),
    ("prey", "presa", ""),
    ("hunt", "caçada / caçar", ""),
    ("day walker", "Caminhante Diurno", "clan rank"),
    ("daylight ring / sun ring", "anel diurno / Anel do Sol", ""),
    ("elder", "ancião", ""),
    ("vervain", "verbena", "TVD dub"),
    ("white oak", "carvalho branco", ""),
    ("wolfsbane", "acônito", "Werewolves, Enchanted"),
    ("stake", "estaca", "Vampirism"),
    ("holy water", "água benta", "Vampirism"),
    ("cure", "cura", ""),
    ("siphon / siphoner", "sifonar / sifonador", "TVD dub"),
    ("anchor", "âncora", ""),
    ("mist", "névoa", ""),
    ("howl / roar", "uivo / rugido", ""),
    ("claws", "garras", ""),
    ("severance", "Separação", "Tensura"),
    ("magicules", "magículas", "Tensura"),
    ("EP (Existence Points)", "EP (Pontos de Existência)", "Tensura"),
    ("charter (clan)", "carta", ""),
    ("member / leader", "membro / líder", ""),
    ("invite", "convite / convidar", ""),
    ("duel / challenge", "duelo / desafio", ""),
    ("claim (a reward)", "resgatar", ""),
    ("reward", "recompensa", ""),
    ("hub (the mod menu)", "painel", "page names follow it"),
    ("profile", "perfil", ""),
    ("loadout", "conjunto", "a set of skills in slots"),
    ("preset", "predefinição", ""),
    ("skill wheel", "roda de habilidades", ""),
    ("gallery / appearance / studio", "galeria / aparência / estúdio", ""),
    ("path (hub page)", "caminho", ""),
    ("spirit", "espírito", "Tensura, Enchanted"),
    ("Admin", "Admin", ""),
    ("Grimoire, Blood Moon, Tensura (themes)", "unchanged", "proper nouns"),
    ("Klaus, Elijah, Bennett, Deucalion, Peter...", "unchanged", "proper nouns"),
]
RULES = """- Informal "você", second person, as the English "you" voice.
- Keep `%s`, `%d`, `%1$s`, `%%` and `§x` codes exactly; positional `%1$s` may be reordered when Portuguese needs it.
- Proper nouns, theme names (Grimoire, Blood Moon, Tensura) and mod names stay as they are.
- Item and mob names from another mod are not in our lang: we use that mod's key.
- Short UI labels (buttons, tabs) stay short; prefer a shorter Portuguese word over a long literal one.
"""
CODES = re.compile(r"§.|%(\d+\$)?[sd]")


def jar(prefix):
    for f in sorted(os.listdir(MODS)):
        if f.startswith(prefix) and f.endswith(".jar"):
            return os.path.join(MODS, f)
    raise SystemExit("no jar " + prefix)


def load(z, path):
    return json.loads(z.read(path).decode("utf-8-sig"))


ours = json.load(open(os.path.join(ROOT, "src/main/resources/assets/supernaturalbloodlines/lang/en_us.json"), encoding="utf-8"))
corpus = "\n".join(ours.values()).lower()

pairs = defaultdict(lambda: defaultdict(set))  # en term -> source -> pt variants
for label, prefix, lang in SOURCES:
    with zipfile.ZipFile(jar(prefix)) as z:
        en, pt = load(z, lang + "en_us.json"), load(z, lang + "pt_br.json")
    for k, e in en.items():
        p = pt.get(k)
        if not isinstance(e, str) or not isinstance(p, str) or not p.strip():
            continue
        e, p = CODES.sub("", e).strip(), CODES.sub("", p).strip()
        if not (1 <= len(e.split()) <= 3) or len(e) < 3 or e.lower() == p.lower() and len(e.split()) > 1:
            continue
        pairs[e][label].add(p)

rows, seen = [], set()
for e, by in sorted(pairs.items(), key=lambda kv: kv[0] != kv[0].capitalize()):
    if e.lower() in seen:
        continue
    seen.add(e.lower())
    n = len(re.findall(r"\b" + re.escape(e.lower()) + r"\b", corpus))
    if n >= 3:
        rows.append((n, e, by))
rows.sort(key=lambda r: (-r[0], r[1].lower()))
rows = rows[:260]

out = os.path.join(ROOT, "docs/i18n/glossary-pt_br.md")
with open(out, "w", encoding="utf-8", newline="\n") as f:
    f.write("# pt_BR glossary\n\n")
    f.write("Generated by `tools/i18n/glossary.py` from the pt_br files in the pack's jars (Tensura, Vampirism, vampirismguide, Werewolves, Enchanted), "
            "keeping terms of one to three words that our en_us uses at least three times (count = uses in our en_us). Where the mods disagree, the "
            "source order in the Terminology rule of the spec wins: Tensura for Tensura concepts, Vampirism for vampires and hunters, Werewolves for "
            "werewolves, Enchanted for witches. Our own terms are at the end and were picked by hand.\n\n")
    f.write("| English | pt_BR | Source | Count |\n|---|---|---|---|\n")
    for n, e, by in rows:
        cells = "; ".join(f"{' / '.join(sorted(v))}" for v in by.values())
        f.write(f"| {e} | {cells} | {', '.join(by.keys())} | {n} |\n")
    f.write("\n## Our terms (picked by hand; these win over the table above)\n\n| English | pt_BR | Note |\n|---|---|---|\n")
    for e, p, note in OURS:
        f.write(f"| {e} | {p} | {note} |\n")
    f.write("\n## Rules\n\n" + RULES)
print(len(rows), "rows ->", out)
