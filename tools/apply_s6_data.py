import json

path = 'src/main/resources/assets/supernaturalbloodlines/race_forms/show_looks.json'
with open(path, 'r', encoding='utf-8') as f:
    data = json.load(f)

# 1. Add wisp/pixie bodies to the spirit body list (additive)
new_bodies = ['gale_wisp', 'zephyr_wisp', 'divine_wisp', 'pixie', 'high_pixie', 'wispfolk']
for b in new_bodies:
    if b not in data['bodies']['spirit']['names']:
        data['bodies']['spirit']['names'].append(b)

# 2. Add "spirit" show if missing — lists all spirit body pieces for generic spirit races
if 'spirit' not in data['shows']:
    data['shows']['spirit'] = list(data['bodies']['spirit']['names'])

# 3. Add new piece entries
new_pieces = {
    'phantom_lower': {'slot': 'LOWER', 'palette': [10524876]},
    'djinn_aura': {'slot': 'AURA', 'palette': [13148415], 'glow': True},
    'djinn_aura_dense': {'slot': 'AURA', 'palette': [14729471], 'glow': True},
    'djinn_crown_royal': {'slot': 'HEAD', 'onTop': True, 'palette': [16767072]},
    'djinn_crown_sovereign': {'slot': 'HEAD', 'onTop': True, 'palette': [16769152]},
    'djinn_crown_primordial': {'slot': 'HEAD', 'onTop': True, 'palette': [11577480], 'glow': True},
    'djinn_crown_trickster': {'slot': 'HEAD', 'onTop': True, 'palette': [13152488]},
    'djinn_crown_wishbound': {'slot': 'HEAD', 'onTop': True, 'palette': [15788224], 'glow': True},
    'elemental_lord_crest': {'slot': 'HEAD', 'onTop': True, 'palette': [16775376], 'glow': True},
    'majin_lord_crest': {'slot': 'HEAD', 'onTop': True, 'palette': [12617896], 'glow': True},
    'divine_elemental_aura': {'slot': 'AURA', 'palette': [16775376], 'glow': True},
    'divine_majin_aura': {'slot': 'AURA', 'palette': [13668528], 'glow': True}
}
for name, entry in new_pieces.items():
    if name not in data['pieces']:
        data['pieces'][name] = entry

# 4. Add new race defaults (all use existing shows: spirit or greater_elemental)
new_races = {
    'mysticism:phantom': {'show': 'spirit', 'defaults': {'TRUE': {'set': ['phantom_lower', 'djinn_aura'], 'clear': ['LOWER']}}},
    'mysticism:elemental_lord': {'show': 'greater_elemental', 'defaults': {'TRUE': {'set': ['elemental_lord_crest', 'elemental_body', 'elemental_trail', 'divine_elemental_aura'], 'clear': ['AURA']}}},
    'mysticism:majin_lord': {'show': 'greater_elemental', 'defaults': {'TRUE': {'set': ['majin_lord_crest', 'elemental_body', 'elemental_trail', 'djinn_aura_dense'], 'clear': ['AURA']}}},
    'mysticism:divine_elemental': {'show': 'greater_elemental', 'defaults': {'TRUE': {'set': ['elemental_lord_crest', 'elemental_body', 'elemental_trail', 'divine_elemental_aura'], 'clear': ['AURA']}}},
    'mysticism:divine_majin_elemental': {'show': 'greater_elemental', 'defaults': {'TRUE': {'set': ['majin_lord_crest', 'elemental_body', 'elemental_trail', 'divine_majin_aura'], 'clear': ['AURA']}}},
    'ascension:whisper_djinn': {'show': 'spirit', 'defaults': {'TRUE': {'set': ['djinn_aura']}}},
    'ascension:royal_djinn': {'show': 'spirit', 'defaults': {'TRUE': {'set': ['djinn_crown_royal', 'djinn_aura']}}},
    'ascension:sovereign_djinn': {'show': 'spirit', 'defaults': {'TRUE': {'set': ['djinn_crown_sovereign', 'djinn_aura_dense']}}},
    'ascension:ascended_djinn': {'show': 'spirit', 'defaults': {'TRUE': {'set': ['djinn_crown_sovereign', 'djinn_aura_dense']}}},
    'ascension:infinite_djinn': {'show': 'spirit', 'defaults': {'TRUE': {'set': ['djinn_crown_sovereign', 'djinn_aura_dense']}}},
    'ascension:omniversal_djinn': {'show': 'spirit', 'defaults': {'TRUE': {'set': ['djinn_crown_sovereign', 'djinn_aura_dense']}}},
    'ascension:phantom_djinn': {'show': 'spirit', 'defaults': {'TRUE': {'set': ['phantom_lower', 'djinn_aura'], 'clear': ['LOWER']}}},
    'ascension:primordial_djinn': {'show': 'spirit', 'defaults': {'TRUE': {'set': ['djinn_crown_primordial', 'djinn_aura_dense']}}},
    'ascension:trickster_djinn': {'show': 'spirit', 'defaults': {'TRUE': {'set': ['djinn_crown_trickster', 'djinn_aura']}}},
    'ascension:wishbound_djinn': {'show': 'spirit', 'defaults': {'TRUE': {'set': ['djinn_crown_wishbound', 'djinn_aura_dense']}}},
    'stextras:pixie': {'show': 'spirit'},
    'stextras:high_pixie': {'show': 'spirit'},
    'stextras:divine_wisp': {'show': 'spirit'},
    'stextras:gale_wisp': {'show': 'spirit'},
    'stextras:wispfolk': {'show': 'spirit'},
    'stextras:zephyr_wisp': {'show': 'spirit'}
}
for race, entry in new_races.items():
    if race not in data['races']:
        data['races'][race] = entry

# Verify before writing
assert 'spirit' in data['shows'], 'spirit show missing!'
assert 'greater_elemental' in data['shows'], 'greater_elemental show missing!'

with open(path, 'w', encoding='utf-8') as f:
    json.dump(data, f, indent=1, ensure_ascii=False)
    f.write('\n')

print('OK: added', len(new_bodies), 'bodies,', len(new_pieces), 'pieces,', len(new_races), 'races')
print('spirit in shows:', 'spirit' in data['shows'])
print('spirit show entries:', len(data['shows']['spirit']))