import json

path = 'src/main/resources/assets/supernaturalbloodlines/lang/en_us.json'
with open(path, 'r', encoding='utf-8') as f:
    data = json.load(f)

# Remove wrong-prefix keys and add correct ones
wrong_prefix = 'piece.supernaturalbloodlines.'
right_prefix = 'supernaturalbloodlines.raceform.piece.'
body_wrong = 'body.supernaturalbloodlines.'
body_right = 'supernaturalbloodlines.raceform.body.'

pieces_to_fix = [
    'phantom_lower', 'djinn_aura', 'djinn_aura_dense',
    'djinn_crown_royal', 'djinn_crown_sovereign', 'djinn_crown_primordial',
    'djinn_crown_trickster', 'djinn_crown_wishbound',
    'elemental_lord_crest', 'majin_lord_crest',
    'divine_elemental_aura', 'divine_majin_aura'
]

bodies_to_fix = [
    'gale_wisp', 'zephyr_wisp', 'divine_wisp',
    'pixie', 'high_pixie', 'wispfolk'
]

names = {
    'phantom_lower': 'Phantom Lower',
    'djinn_aura': 'Djinn Aura',
    'djinn_aura_dense': 'Dense Djinn Aura',
    'djinn_crown_royal': 'Royal Crown',
    'djinn_crown_sovereign': 'Sovereign Crown',
    'djinn_crown_primordial': 'Primordial Crown',
    'djinn_crown_trickster': 'Trickster Crown',
    'djinn_crown_wishbound': 'Wishbound Crown',
    'elemental_lord_crest': 'Elemental Lord Crest',
    'majin_lord_crest': 'Majin Lord Crest',
    'divine_elemental_aura': 'Divine Elemental Aura',
    'divine_majin_aura': 'Divine Majin Aura',
    'gale_wisp': 'Gale Wisp',
    'zephyr_wisp': 'Zephyr Wisp',
    'divine_wisp': 'Divine Wisp',
    'pixie': 'Pixie',
    'high_pixie': 'High Pixie',
    'wispfolk': 'Wispfolk'
}

removed = 0
added = 0

# Remove wrong keys
for p in pieces_to_fix:
    wk = wrong_prefix + p
    if wk in data:
        del data[wk]
        removed += 1

for b in bodies_to_fix:
    wk = body_wrong + b
    if wk in data:
        del data[wk]
        removed += 1

# Add correct keys
for p in pieces_to_fix:
    rk = right_prefix + p
    if rk not in data:
        data[rk] = names[p]
        added += 1

for b in bodies_to_fix:
    rk = body_right + b
    if rk not in data:
        data[rk] = names[b]
        added += 1

with open(path, 'w', encoding='utf-8') as f:
    json.dump(data, f, indent=1, ensure_ascii=False)
    f.write('\n')

print(f'Removed {removed} wrong keys, added {added} correct keys')