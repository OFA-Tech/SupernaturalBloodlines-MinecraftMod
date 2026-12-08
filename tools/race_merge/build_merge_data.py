"""Builds src/main/resources/data/supernaturalbloodlines/race_merge/*.json from the 2026-12-07 race audit extraction.

Inputs (read only, not in the repo): the audit's extraction folder (RMA below): master.json (the 458-race evolution graph), ex4.json /
ex11.json (per-race intrinsic skills, tags, alignment) and report_actions.py (the audit's groups A1-A13 and the re-parent rows).
Run: python tools/race_merge/build_merge_data.py <rma folder> <output folder>
The output is checked in; the unit tests (RaceMergeTableTest) pin its invariants, so a re-run that breaks one fails there.
"""
import collections
import json
import os
import re
import sys

RMA = sys.argv[1]
OUT = sys.argv[2]
sys.path.insert(0, RMA)
os.chdir(RMA)
import report_actions as ra  # noqa: E402

d = json.load(open('ex4.json'))
al = json.load(open('ex11.json'))
master = json.load(open('master.json'))
RESRE = re.compile(r'resist|nullif', re.I)
TENS = {'Intrinsic', 'Resistance', 'Common', 'Extra', 'Unique'}
MOVEMENT_TAGS = {'tensura:has_creative_flight', 'tensura:can_glide', 'tensura:can_breath_water'}


def sid(x):
    x = x.strip().strip('"')
    if x.startswith('CFG:'):
        return None
    if ':' in x and '.' not in x:
        return x
    if '.' in x:
        owner, nm = x.split('.', 1)
        nm = nm.lower()
        if owner in TENS:
            return 'tensura:' + nm
        if owner.endswith('Mysticism'):
            return 'mysticism:' + nm
        if owner == 'Addon':
            return 'ascension:' + nm
        if owner.startswith('Kumo'):
            return 'tensura_kumodesu:' + nm
        if owner == 'STExtras':
            return 'stextras:' + nm
    return None


def intrinsic(r):
    v = d[r]
    if v.get('horizons_stage'):
        return None
    out = [sid(x) for x in v['skills_java']]
    tl = v.get('toml') or []
    if tl:
        out += list(tl[0]['vals'].get('intrinsicSkills', []) or [])
    return list(dict.fromkeys(x for x in out if x))


def learnable(r):
    v = d[r]
    u = []
    for k, lst in v.get('other', {}).items():
        if k == 'getIntrinsicLearnable':
            for c, rf in lst:
                if c in ('GoblinRace', 'TensuraRace', 'DefaultRace', 'OgreRace', 'HarpyRace'):
                    continue
                u += [sid(x) for x in rf if not x.startswith(('CFG', 'CALL', '"'))]
    return list(dict.fromkeys(x for x in u if x))


def tags(r):
    return set(d[r]['tags'])


def align(r):
    a = al.get(r, {}).get('getAlignment')
    return a[1][0].split('.')[-1] if a and a[1] else 'DEFAULT'


# Horizons-only skills (WildRaceSkill kinds read the Horizons race's WildStage NBT): listed, never granted to a race of another mod
HZ_ONLY = {
    'tensurahorizons:arachnid': ['tensurahorizons:arachnid_body', 'tensurahorizons:silk_thread'],
    'tensurahorizons:greater_arachnid': ['tensurahorizons:arachnid_body', 'tensurahorizons:silk_thread', 'tensurahorizons:wall_crawl', 'tensurahorizons:silk_snare'],
    'tensurahorizons:arachne': ['tensurahorizons:arachnid_body', 'tensurahorizons:silk_thread', 'tensurahorizons:wall_crawl', 'tensurahorizons:silk_snare',
                                'tensurahorizons:needle_volley', 'tensurahorizons:spider_instinct'],
}

# the owner's pick: the first stage a NEW pick of a removed start race lands on
START_REMOVED = {
    'mysticism:dragonoid': 'tensura:lizardman',
    'mysticism:attuned_wyrm': 'tensurahorizons:lesser_wyvern',
    'tensurahorizons:arachnid': 'tensura_kumodesu:small_lesser_taratect',
    'ascension:fledgling_bloodfiend': 'tensura:ghoul',
    'ascension:angel': 'mysticism:lesser_angel',
    'ascension:whisper_djinn': 'mysticism:lesser_elemental',
}
START_ONLY = {'tensura:ogre': 'tensura:goblin', 'ascension:zombie': 'tensura:wight'}

# Fallen comes from a Seraph (wiki); the soul beast -> ninetail edge dies with the merge, the fox reaches Ninetail through B6 instead
EXTRA_EDGES = {'mysticism:seraph': ['mysticism:fallen']}
EDGE_SKIP = {('tensura:spirit_beast', 'stextras:ninetail')}
WISPS = {'stextras:wispfolk', 'stextras:gale_wisp', 'stextras:zephyr_wisp', 'stextras:divine_wisp'}
SKIP_MERGE = {'mysticism:true_dragonoid'}  # lead's pick: the one lore 'Dragonoid' stays an unlisted unique
SLUG = {'A1': 'a01_dragonoid', 'A2': 'a02_wyrms', 'A3': 'a03_arachne', 'A4': 'a04_bloodfiend', 'A5': 'a05_ogres', 'A6': 'a06_wolves', 'A7': 'a07_savants',
        'A8': 'a08_angels', 'A9': 'a09_fallen', 'A10': 'a10_djinn', 'A11': 'a11_kitsune', 'A12': 'a12_soul_beast'}

merge = {}
group_of = {}
for g in ra.GROUPS:
    if g['code'] == 'A13':
        continue
    for k, (t, _c) in g['merges'].items():
        if k in SKIP_MERGE or k in WISPS:
            continue
        merge[k] = t
        group_of[k] = g['code']


def red(x):
    return merge.get(x, x)


def enext(r):
    return master[r]['enext'] if r in master else []


files = {}
for g in ra.GROUPS:
    code = g['code']
    if code not in SLUG:
        continue
    ms = {k: t for k, t in merge.items() if group_of[k] == code}
    kept_ids = sorted(set(ms.values()))
    union = collections.OrderedDict()
    edges_add = collections.OrderedDict()
    notes = []
    for t in kept_ids:
        sk, rs, tg, deferred = [], [], [], []
        for k in [m for m, tt in ms.items() if tt == t]:
            if k in HZ_ONLY:
                deferred += HZ_ONLY[k]
                continue
            kp = intrinsic(t)
            sp = intrinsic(k)
            lm, lk = learnable(k), (learnable(t) if kp is not None else [])
            extra = [x for x in sp if kp is None or x not in kp]
            lextra = [x for x in lm if (kp is None or x not in kp) and x not in lk and x not in extra and RESRE.search(x)]
            for x in extra:
                if RESRE.search(x):
                    rs.append(x)
                else:
                    sk.append(x)
            rs += lextra
            tg += sorted(x for x in tags(k) - tags(t) if x in MOVEMENT_TAGS)
            if align(k) != align(t):
                notes.append('%s is %s, %s is %s: the kept race wins' % (k, align(k), t, align(t)))
            for n in enext(k):
                n2 = red(n)
                # a merged child would skip stages of the kept line (or join two merged stages): only the hand-listed EXTRA_EDGES add one
                if n in merge or (t, n2) in EDGE_SKIP:
                    continue
                if n2 != t and n2 not in [red(c) for c in enext(t)] and n2 not in edges_add.get(t, []):
                    edges_add.setdefault(t, []).append(n2)
        entry = collections.OrderedDict()
        entry['skills'] = list(dict.fromkeys(sk))
        entry['resistances'] = list(dict.fromkeys(rs))
        entry['tags'] = list(dict.fromkeys(tg))
        if deferred:
            entry['deferred'] = list(dict.fromkeys(deferred))
        if any(entry.values()):
            union[t] = entry
    # the audit's re-parent rows: the child hangs under its new parent
    for child, (parent, why) in g['reparent'].items():
        p2 = red(parent)
        if child not in [red(c) for c in enext(p2)] and child not in edges_add.get(p2, []):
            edges_add.setdefault(p2, []).append(child)
    for parent, kids in EXTRA_EDGES.items():
        if parent in kept_ids:
            edges_add.setdefault(parent, []).extend(k for k in kids if k not in edges_add.get(parent, []))
    # a child of another mod in edges_add is skipped when that race is not registered: only the merge itself decides the gate
    mods = sorted({x.split(':')[0] for x in list(ms) + list(ms.values())})
    starts = {k: v for k, v in START_REMOVED.items() if k in ms}
    out = collections.OrderedDict()
    out['id'] = code
    out['title'] = g['title']
    out['mods'] = mods
    out['merge'] = ms
    out['start_remove'] = starts
    out['edges_add'] = edges_add
    out['union'] = union
    out['notes'] = notes
    # an edge to a race of a mod the group does not name (a re-parent of an Ascension dragon under a Horizons one) is its own file, live only with both mods
    foreign = collections.OrderedDict()
    for parent in list(edges_add):
        for child in list(edges_add[parent]):
            if child.split(':')[0] not in mods or parent.split(':')[0] not in mods:
                foreign.setdefault(parent, []).append(child)
                edges_add[parent].remove(child)
        if not edges_add[parent]:
            del edges_add[parent]
    files[SLUG[code]] = out
    for parent, kids in foreign.items():
        for child in kids:
            ns = sorted({parent.split(':')[0], child.split(':')[0]})
            key = SLUG[code] + 'x_' + child.split(':')[1]
            files[key] = collections.OrderedDict(id=code + 'x', title='%s: %s under %s' % (g['title'], child, parent), mods=ns, merge={}, start_remove={},
                                                 edges_add={parent: [child]}, union={}, notes=[])

# the start races that are mid-line but not merged
files['s1_ogre'] = collections.OrderedDict(
    id='S1', title='Tensura Ogre is stage 3 of Goblin -> Hobgoblin -> Ogre: not a start (still reachable by evolution)',
    mods=['tensura'], merge={}, start_remove={'tensura:ogre': START_ONLY['tensura:ogre']}, edges_add={}, union={}, notes=[])
files['s2_zombie'] = collections.OrderedDict(
    id='S2', title='Ascension Zombie is stage 2 under Wight: not a start (still reachable by evolution)',
    mods=['ascension', 'tensura'], merge={}, start_remove={'ascension:zombie': START_ONLY['ascension:zombie']}, edges_add={}, union={}, notes=[])

# B: evolution fixes (the nine cross-line Mysticism awakening targets, Tengu, hobgoblin saint, fox order)
ay = lambda f, wrong, right: (f, [wrong, right])  # noqa: E731
# found by comparing every Mysticism race's awakening target with its own descendants (tools/race_merge/README.md): the races whose target is not a
# descendant. The four more of the audit (lesser/greater pyre wyrm, blazing scorch wolf, elemental_lord itself) are merged away or already right.
awk = collections.OrderedDict([
    ('mysticism:fire_ant', ['mysticism:earth_soul_insect', 'mysticism:flame_soul_insect']),
    ('mysticism:drone_beetle', ['mysticism:fantasy_soul_insect', 'mysticism:lightning_soul_insect']),
    ('mysticism:drone_beetle_insectar', ['mysticism:fantasy_soul_insect', 'mysticism:lightning_soul_insect']),
    ('mysticism:army_wasp', ['mysticism:star_soul_insect', 'mysticism:wind_soul_insect']),
    ('mysticism:army_wasp_insectar', ['mysticism:star_soul_insect', 'mysticism:wind_soul_insect']),
    ('mysticism:scorch_wolf', ['mysticism:storm_spirit_wolf', 'mysticism:molten_spirit_wolf']),
    ('mysticism:majin_lord', ['mysticism:elemental_lord', 'mysticism:divine_majin_elemental']),
])
files['b03_awakening'] = collections.OrderedDict(
    id='B3', title='Mysticism awakening targets that point into another line (wrong target, right target)', mods=['mysticism'], merge={}, start_remove={},
    edges_add={}, awakening_fix=awk, union={}, notes=['seven live rows; lesser/greater pyre wyrm and blazing scorch wolf had the same fault but are merged away'])
files['b05_tengu'] = collections.OrderedDict(
    id='B5', title='Tengu is a beastfolk line', mods=['mysticism', 'tensura'], merge={}, start_remove={},
    edges_add={'tensura:beastfolk': ['mysticism:tengu']}, union={}, notes=[])
files['b06_fox_order'] = collections.OrderedDict(
    id='B6', title='Mystic fox goes to Ninetail; Soul beast (merged into Spirit beast) is its side branch', mods=['stextras'], merge={}, start_remove={},
    edges_add={'stextras:mystic_fox': ['stextras:ninetail']}, awakening_fix={'stextras:mystic_fox': ['stextras:soul_beast', 'stextras:ninetail']}, union={},
    notes=['the default evolution of the fox was the soul beast: it stays in the fox line'])
files['b11_hobgoblin_saint'] = collections.OrderedDict(
    id='B11', title='Hobgoblin saint reaches the oni stage, not Divine oni', mods=['tensura'], merge={}, start_remove={},
    edges_add={'tensura:hobgoblin_saint': ['tensura:mystic_oni']}, edges_remove={'tensura:hobgoblin_saint': ['tensura:divine_oni']}, union={}, notes=[])

os.makedirs(OUT, exist_ok=True)
for f in os.listdir(OUT):
    if f.endswith('.json') and f != 'a14_phantom.json':  # a14 is hand-written from the Mysticism jar
        os.remove(os.path.join(OUT, f))
for name, body in files.items():
    # the loader reads `mods` itself; the conditions are what the data-gating scan (DataConditionsTest) and a datapack author read: every mod the group names is required
    conds = [{'type': 'neoforge:mod_loaded', 'modid': m} for m in body['mods']] + [{'type': 'supernaturalbloodlines:part_enabled', 'part': 'raceMerge'}]
    body = collections.OrderedDict([('neoforge:conditions', conds)] + list(body.items()))
    json.dump(body, open(os.path.join(OUT, name + '.json'), 'w', encoding='utf-8', newline='\n'), indent=2, ensure_ascii=False)
    open(os.path.join(OUT, name + '.json'), 'a', newline='\n').write('\n')
# the movement tags: the kept stage joins the tag of the merged stage (optional entries: a race of an addon that is not there is skipped; the part's own tag file never
# applies while the part is off because the tags are read only by Tensura's checks of races the merge put there)
tag_entries = collections.OrderedDict()
for body in files.values():
    for stage, u in body['union'].items():
        for tag in u['tags']:
            tag_entries.setdefault(tag, [])
            if stage not in tag_entries[tag]:
                tag_entries[tag].append(stage)
for tag, stages in tag_entries.items():
    ns, name = tag.split(':')
    tagdir = os.path.join(OUT, '..', '..', ns, 'tags', 'manascore_race', 'races')
    os.makedirs(tagdir, exist_ok=True)
    path = os.path.join(tagdir, name + '.json')
    json.dump(collections.OrderedDict([('neoforge:conditions', [{'type': 'supernaturalbloodlines:part_enabled', 'part': 'raceMerge'}]), ('replace', False), ('values', [collections.OrderedDict([('id', s), ('required', False)]) for s in sorted(stages)])]),
              open(path, 'w', encoding='utf-8', newline='\n'), indent=2)
    open(path, 'a', newline='\n').write('\n')
json.dump(collections.OrderedDict(files=sorted(list(files) + ['a14_phantom'])), open(os.path.join(OUT, 'index.json'), 'w', encoding='utf-8', newline='\n'), indent=2)
open(os.path.join(OUT, 'index.json'), 'a', newline='\n').write('\n')
print('merged', len(merge), 'files', len(files),
      'union entries', sum(len(f['union']) for f in files.values()),
      'skills', sum(len(e['skills']) for f in files.values() for e in f['union'].values()),
      'resistances', sum(len(e['resistances']) for f in files.values() for e in f['union'].values()))
