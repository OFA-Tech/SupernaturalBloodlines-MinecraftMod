#!/usr/bin/env python3
"""Writes src/main/resources/assets/supernaturalbloodlines/race_forms/looks.json (the client's family-to-look table).

Run from the repository root: python tools/race_forms/make_looks.py. The table below is the single hand-made source: edit it, run this, commit the output.
A family with a `creature` is drawn as a copy of that entity type; `pieces` are the shared parts on the player (and, in human form, only the catch pieces
`wolf_eyes` and `tusks` are drawn); `races` overrides the creature of single races; `held` is where the item in the hand is drawn on a creature copy.
"""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent.parent
OUT = ROOT / "src/main/resources/assets/supernaturalbloodlines/race_forms/looks.json"

HELD_BIG = {"x": 0.0, "y": 0.9, "z": 0.5, "rot": 0}
HELD_SMALL = {"x": 0.0, "y": 0.35, "z": 0.35, "rot": 0}
HELD_LOW = {"x": 0.0, "y": 0.3, "z": 0.45, "rot": 90}

LOOKS = {
    "slime": {"creature": "tensura:slime", "held": HELD_LOW},
    "goblin": {"creature": "tensura:goblin", "held": HELD_SMALL},
    "ogre": {"pieces": ["horns_large"]},
    "orc": {"creature": "tensura:orc", "pieces": ["tusks"], "held": HELD_BIG},
    "lizardman": {"creature": "tensura:lizardman", "held": HELD_BIG},
    "dragon": {"pieces": ["horns_large", "wings_leather", "tail_lizard", "scale_overlay"],
               "races": {"mysticism:scorchtail_salamander": "tensura:salamander", "tensurahorizons:crowned_basilisk": "tensura:basilisk"}},
    "wolf": {"creature": "tensura:direwolf", "pieces": ["wolf_eyes"], "held": HELD_SMALL},
    "kitsune": {"pieces": ["tail_fox", "fur_overlay"]},
    "beast_misc": {"pieces": ["fur_overlay", "tail_fox"]},
    "ant": {"creature": "tensura:giant_ant", "held": HELD_LOW},
    "wasp": {"creature": "tensura:army_wasp", "held": HELD_LOW},
    "centipede": {"creature": "tensura:evil_centipede", "held": HELD_LOW},
    "insect_other": {"pieces": ["scale_overlay", "eye_stalk"]},
    "spider": {"creature": "tensura:black_spider", "held": HELD_LOW},
    "spirit": {"creature": "tensura:ifrit", "held": HELD_BIG, "races": {"stextras:gale_wisp": "tensura:sylphide", "stextras:zephyr_wisp": "tensura:sylphide"}},
    "angel": {"pieces": ["wings_feathered", "halo"]},
    "daemon": {"creature": "tensura:greater_daemon", "held": HELD_BIG, "races": {"tensura:lesser_daemon": "tensura:lesser_daemon", "tensura:arch_daemon": "tensura:arch_daemon"}},
    "undead": {"creature": "tensura:skeleton", "held": HELD_BIG, "races": {"ascension:zombie": "tensura:zombie", "tensura:ghoul": "tensura:zombie", "tensura:wight": "tensura:zombie"}},
    "sculk": {"pieces": ["scale_overlay", "eye_stalk"]},
    "giant": {"creature": "tensura:bone_golem", "held": HELD_BIG},
    "plant": {"pieces": ["fur_overlay", "horns_small"]},
    "phoenix": {"pieces": ["wings_feathered", "tail_fox"]},
    "chimera": {"pieces": ["horns_small", "wings_leather", "tail_wolf", "fur_overlay"]},
    "beholder": {"pieces": ["eye_stalk", "halo"]},
    "deity": {"pieces": ["halo", "wings_feathered"]},
}

OUT.parent.mkdir(parents=True, exist_ok=True)
OUT.write_text(json.dumps(LOOKS, indent=2) + "\n", encoding="utf-8")
print(len(LOOKS), "families")
