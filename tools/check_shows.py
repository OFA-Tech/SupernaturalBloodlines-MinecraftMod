import json
path = 'src/main/resources/assets/supernaturalbloodlines/race_forms/show_looks.json'
data = json.load(open(path, encoding='utf-8'))
print('spirit in shows:', 'spirit' in data['shows'])
print('greater_elemental in shows:', 'greater_elemental' in data['shows'])
print('phantom show:', data['races'].get('mysticism:phantom', {}).get('show', 'MISSING'))
print('royal_djinn show:', data['races'].get('ascension:royal_djinn', {}).get('show', 'MISSING'))
print('pixie show:', data['races'].get('stextras:pixie', {}).get('show', 'MISSING'))
print('gale_wisp show:', data['races'].get('stextras:gale_wisp', {}).get('show', 'MISSING'))
# Check if spirit body list has wisps
spirit_names = data['bodies']['spirit']['names']
wisps = [n for n in spirit_names if 'wisp' in n or 'pixie' in n]
print('Wisp/pixie bodies in spirit:', wisps)