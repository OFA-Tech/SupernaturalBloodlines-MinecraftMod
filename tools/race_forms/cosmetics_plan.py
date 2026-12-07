#!/usr/bin/env python3
"""The cosmetics plan of every race: the single hand-made source of the race looks.

  python tools/race_forms/cosmetics_plan.py audit   # writes docs/superpowers/specs/2026-12-05-race-cosmetics-audit.md
  python tools/race_forms/cosmetics_plan.py looks   # writes assets/supernaturalbloodlines/race_forms/looks.json
  python tools/race_forms/cosmetics_plan.py table   # writes the table of what every race is drawn as (arg: output path)

`decide(ns, race, family)` gives, for one race, its verdict (OK, weak, wrong), the family it belongs to now, and the look it gets.
The patterns that put races into families (patterns.txt) and the families themselves (families.json) are changed to match; `seed_families.py` rewrites the
data files from them. "Drawn as today" is read from the files at the commit this work started from (BASE).

Look keys: c creature (id or list of candidates, the first that exists is used), m model (our own body, assets/.../race_forms/geo/models/<m>.json),
v variant NBT of the creature, tint "#rrggbb", s scale, grey (0-1, the player's own skin drawn toward grey), p pieces ("name" or "name:#rrggbb"), plain (the player's own body), hide (model bones left out),
held (item spot), dims are family-level in families.json.
"""
import json
import re
import subprocess
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent.parent
BASE = "6bb51537"
DATA = ROOT / "src/main/resources/data/supernaturalbloodlines/race_forms"
LOOKS = ROOT / "src/main/resources/assets/supernaturalbloodlines/race_forms/looks.json"
AUDIT = ROOT / "docs/superpowers/specs/2026-12-05-race-cosmetics-audit.md"
LANG = HERE / "race_lang.json"

def held(anchor, x=0.0, y=0.0, z=0.0, yaw=0, rot=0, scale=1.0, grip=0.0, off="mirror"):
    """A held-item spot (docs/superpowers/specs/2026-12-07-held-item-spots.md). z is forward. anchor "hand": the creature's hand bone, and x y z (units of the body's
    width, height, width) are only where the item goes when it has none; "head": blocks from the front of its head bone; "body": units of the body's width and
    height from its feet. yaw 90 turns the item across the body (a stick in a mouth), scale is the item's size (1 = as in a hand, at most 0.6 of the creature's
    height: HeldSpotsTest), grip slides it back along its length, off "hide" draws no off-hand item."""
    return {"anchor": anchor, "x": x, "y": y, "z": z, "yaw": yaw, "rot": rot, "scale": scale, "grip": grip, "off": off}


# the item of a creature with no hand: in its mouth (across the jaws, like a dog with a stick), in the front of a slime's body, floating beside a spirit, else
# in front of the body at hand height on the side of the main hand
HELD_HAND = held("hand", 0.35, 0.5, 0.3)
HELD_BODY = held("body", 0.6, 0.5, 0.3)
HELD_BESIDE = held("body", 0.6, 0.55, 0.25, scale=0.3)


def held_mouth(scale, y=-0.06, z=0.05):
    return held("head", 0.0, y, z, yaw=90, scale=scale, grip=0.3, off="hide")

# ---- the family looks: what a race of the family is drawn as unless its own entry says more ----
FAMILY_LOOK = {
    "slime": {"c": "tensura:slime", "held": held("body", 0.0, 0.45, 0.42, scale=0.3, grip=0.3, off="hide")},
    "goblin": {"c": "tensura:goblin", "held": HELD_HAND},
    "ogre": {"p": ["horns_large", "oni_skin"], "held": HELD_HAND},
    "orc": {"c": "tensura:orc", "p": ["tusks"], "held": HELD_HAND},
    "lizardman": {"c": "tensura:lizardman", "held": HELD_HAND},
    "dragon": {"m": "dragon", "p": ["horns_large", "wings_leather", "tail_lizard", "scale_overlay"], "held": held_mouth(0.5)},
    "dragonkin": {"p": ["horns_small", "wings_leather", "tail_lizard", "scale_overlay"], "held": HELD_HAND},
    "serpentfolk": {"p": ["serpent_lower", "scale_overlay", "horns_small"], "held": HELD_HAND},
    "wolf": {"c": "tensura:direwolf", "p": ["wolf_eyes"], "held": held_mouth(0.45)},
    "kitsune": {"p": ["fox_ears", "tail_fox", "fur_overlay"], "held": HELD_HAND},
    "beast_misc": {"p": ["beast_ears", "tail_wolf", "fur_overlay"], "held": HELD_HAND},
    "frog": {"c": "tensura:aqua_frog", "held": held("hand", 0.35, 0.5, 0.3, scale=0.6)},
    "ant": {"c": "tensura:giant_ant", "held": held_mouth(0.45)},
    "wasp": {"c": "tensura:army_wasp", "held": held_mouth(0.4)},
    "centipede": {"c": "tensura:evil_centipede", "held": held_mouth(0.2)},
    "insect_other": {"m": "beetle", "p": ["chitin_overlay", "antennae", "mandibles"], "held": held_mouth(0.2)},
    "insectar": {"p": ["antennae", "mandibles", "chitin_overlay"], "held": HELD_HAND},
    "spider": {"c": "tensura:black_spider", "held": held_mouth(0.5)},
    "arachne": {"p": ["spider_lower", "chitin_overlay", "extra_eyes"], "held": HELD_HAND},
    "spirit": {"p": ["ghost_lower", "flame_aura"], "held": HELD_BESIDE},
    "angel": {"p": ["wings_feathered", "halo"], "held": HELD_HAND},
    "daemon": {"c": "tensura:greater_daemon", "held": HELD_HAND},
    "doll": {"p": ["metal_overlay", "doll_joints"], "held": HELD_HAND},
    "undead": {"c": "tensura:skeleton", "held": HELD_HAND},
    "sculk": {"p": ["scale_overlay:#1d3b45", "crystal_shards:#3fb8c8", "extra_eyes"], "held": HELD_HAND},
    "warden": {"c": "minecraft:warden", "held": HELD_BODY},
    "giant": {"plain": True, "held": HELD_HAND},
    "golem": {"c": "minecraft:iron_golem", "held": HELD_BODY},
    "automaton": {"p": ["metal_overlay", "doll_joints", "crystal_shards"], "held": HELD_HAND},
    "plant": {"p": ["bark", "leaf_crown"], "held": HELD_HAND},
    "treant": {"m": "treant", "p": ["bark", "leaf_crown"], "held": held("body", 0.6, 0.5, 0.3, scale=0.8)},
    "phoenix": {"m": "phoenix", "p": ["wings_feathered", "tail_fox"], "held": held_mouth(0.3)},
    "chimera": {"m": "chimera", "p": ["horns_small", "wings_leather", "tail_wolf", "fur_overlay"], "held": held_mouth(0.45)},
    "beholder": {"m": "beholder", "p": ["eye_stalk", "extra_eyes"], "held": held("body", 0.55, 0.5, 0.3, scale=0.3, off="hide")},
    "deity": {"p": ["halo", "wings_feathered", "crystal_shards"], "held": HELD_HAND},
}

# families added by this work, with the route copied from the family they were split from
NEW_FAMILIES = {
    "dragonkin": {"look": "pieces", "route": {"kind": "rite", "rite": "second_shape"}},
    "serpentfolk": {"look": "pieces", "route": {"kind": "rite", "rite": "second_shape"}},
    "frog": {"look": "creature", "route": {"kind": "rite", "rite": "second_shape"}, "dims": {"width": 0.9, "height": 0.8, "eye": 0.6}},
    "insectar": {"look": "pieces", "route": {"kind": "rite", "rite": "cocoon"}},
    "arachne": {"look": "pieces", "route": {"kind": "rite", "rite": "second_shape"}},
    "doll": {"look": "pieces", "route": {"kind": "possession"}},
    "warden": {"look": "creature", "route": {"kind": "rite", "rite": "second_shape"}, "dims": {"width": 0.9, "height": 2.9, "eye": 2.55}},
    "golem": {"look": "creature", "route": {"kind": "rite", "rite": "shrink"}, "dims": {"width": 1.4, "height": 2.7, "eye": 2.2}},
    "automaton": {"look": "pieces", "route": {"kind": "rite", "rite": "shrink"}},
    "treant": {"look": "model", "route": {"kind": "rite", "rite": "carved_body"}, "dims": {"width": 1.4, "height": 3.0, "eye": 2.6}},
}
# dims given to families that had none because the body drawn is not a player's size (guesses, applied before the race's own scale)
NEW_DIMS = {
    "dragon": {"width": 2.2, "height": 2.0, "eye": 1.6},
    "phoenix": {"width": 1.4, "height": 1.3, "eye": 1.0},
    "chimera": {"width": 1.6, "height": 1.7, "eye": 1.4},
    "beholder": {"width": 1.2, "height": 1.2, "eye": 0.7},
    "ant": {"width": 1.0, "height": 0.9, "eye": 0.7},
    "wasp": {"width": 1.0, "height": 1.0, "eye": 0.8},
    "centipede": {"width": 0.9, "height": 0.8, "eye": 0.6},
    "insect_other": {"width": 1.1, "height": 0.9, "eye": 0.7},
    "spider": {"width": 1.2, "height": 0.9, "eye": 0.7},
}
# the looks that are model-based use the look kind "model"
MODEL_FAMILIES = {"dragon", "phoenix", "chimera", "beholder", "insect_other", "treant"}

# races moved to another family: race id -> new family
MOVES = {}
for r in ("mysticism:dragonoid", "mysticism:true_dragonoid", "ascension:corrupted_dragonkin"):
    MOVES[r] = "dragonkin"
for r in ("tensurahorizons:serpentfolk", "tensurahorizons:greater_serpentfolk", "tensurahorizons:naga"):
    MOVES[r] = "serpentfolk"
for r in ("ascension:frog", "ascension:giant_frog", "ascension:poison_toad", "ascension:frog_monarch", "ascension:swamp_sovereign", "ascension:bog_ancient",
          "ascension:venom_lord"):
    MOVES[r] = "frog"
for r in ("tensurahorizons:arachne",):
    MOVES[r] = "arachne"
for r in ("mysticism:arch_doll", "mysticism:chaos_doll", "mysticism:chaos_metalloid", "mysticism:daemon_doll", "mysticism:devil_doll", "mysticism:greater_doll"):
    MOVES[r] = "doll"
for r in ("mysticism:warden", "mysticism:soul_aberration", "mysticism:enflamed_aberration", "mysticism:lightning_aberration", "mysticism:reaper_aberration"):
    MOVES[r] = "warden"
for r in ("tensurahorizons:clay_golem", "tensurahorizons:magic_golem", "tensurahorizons:living_construct", "tensurahorizons:iron_colossus",
          "tensurahorizons:adamant_colossus", "tensurahorizons:eternal_colossus"):
    MOVES[r] = "golem"
for r in ("tensurahorizons:grand_automaton", "tensurahorizons:divine_automaton"):
    MOVES[r] = "automaton"
for r in ("tensurahorizons:treant", "tensurahorizons:world_tree_guardian", "tensurahorizons:ancient_nature_spirit"):
    MOVES[r] = "treant"
MOVES["mysticism:majin_lord"] = "spirit"
MOVES["mysticism:phantom"] = "spirit"
MOVES["ascension:mindwitness"] = "beholder"


def moved_family(rid, fam):
    if rid in MOVES:
        return MOVES[rid]
    ns, name = rid.split(":")
    if fam in ("ant", "wasp", "centipede", "insect_other") and re.search(r"(_insectar|_savant|soul_insect)$", name) or rid == "mysticism:insect":
        return "insectar"
    return fam


# ---- wolves ----
WOLF = {"direwolf": 0, "red_fang": 1, "green_fang": 3, "blue_fang": 5, "brown_fang": 7, "purple_fang": 9, "black_fang": 11, "darkness_fang": 11, "light_fang": 14,
        "mystical_red_fang": 2, "mystical_green_fang": 4, "mystical_blue_fang": 6, "mystical_brown_fang": 8, "mystical_purple_fang": 10, "mystical_black_fang": 12,
        "mystical_darkness_fang": 12, "mystical_light_fang": 13,
        "gale_spirit_wolf": 4, "storm_spirit_wolf": 4, "ocean_spirit_wolf": 6, "glacier_spirit_wolf": 6, "molten_spirit_wolf": 2, "volcanic_spirit_wolf": 2,
        "mountain_spirit_wolf": 8, "planet_spirit_wolf": 8, "string_spirit_wolf": 10, "antumbra_spirit_wolf": 12, "penumbra_spirit_wolf": 12, "magic_spirit_wolf": 12,
        "frost_wolf": 6, "nivalis_frost_wolf": 6, "scorch_wolf": 2, "blazing_scorch_wolf": 2, "guitar_wolf": 0, "amped_guitar_wolf": 14, "star_wolf": 14,
        "tempest_star_wolf": 15, "divine_wolf": 0}
WOLF_TINT = {"frost_wolf": "#bfe6ff", "nivalis_frost_wolf": "#d8f0ff", "scorch_wolf": "#ffb070", "blazing_scorch_wolf": "#ff8a50", "guitar_wolf": "#ffe08a",
             "amped_guitar_wolf": "#ff9ad0", "light_fang": "#fff4c8", "mystical_light_fang": "#fff0a0", "divine_wolf": "#fff2b0"}

# ---- slimes / orcs ----
SLIME = {
    "slime": ("OK", {"c": "tensura:slime"}, "a slime is a slime"),
    "metal_slime": ("weak", {"c": "tensura:metal_slime"}, "Tensura has its own Metal Slime mob; the plain slime hid the ore body"),
    "demon_slime": ("weak", {"c": "tensura:slime", "v": {"Variant": 15}, "s": 1.2}, "the black slime colour, a little bigger, for the demon stage"),
    "god_slime": ("weak", {"c": "tensura:slime", "v": {"Variant": 6}, "s": 1.3}, "the white slime colour and a bigger body for the divine stage"),
    "greater_slime": ("weak", {"c": "tensura:slime", "v": {"Variant": 8}, "s": 1.3}, "a strengthened slime: green and bigger"),
}
ORC = {
    "orc": ("OK", {"v": {"Variant": 0}}, "the ham orc"),
    "high_orc": ("weak", {"v": {"Variant": 3}}, "evolved orcs are the baked variant"),
    "spirit_boar": ("weak", {"v": {"Variant": 1}, "tint": "#c8d8ff"}, "a spiritual orc: the honey variant with a pale tint"),
    "orc_lord": ("wrong", {"c": "tensura:orc_lord"}, "Tensura has an Orc Lord mob; a plain orc was drawn"),
    "orc_disaster": ("wrong", {"c": "tensura:orc_disaster"}, "Tensura has an Orc Disaster mob; a plain orc was drawn"),
    "divine_boar": ("wrong", {"c": "tensura:orc_disaster", "tint": "#ffe9a8", "s": 1.1}, "the divine boar is beyond the disaster: its mob, gilded"),
}


def wolf_rule(name):
    if name not in WOLF:
        return ("weak", {}, "a direwolf")
    look = {"v": {"Variant": WOLF[name]}}
    if name in WOLF_TINT:
        look["tint"] = WOLF_TINT[name]
    if name.startswith("mystical_") or "spirit_wolf" in name:
        look["s"] = 1.15
    if name == "divine_wolf":
        look["s"] = 1.4
    if name in ("star_wolf", "tempest_star_wolf", "tempest_wolf"):
        look["s"] = 1.25
    verdict = "OK" if name == "direwolf" else "weak"
    return (verdict, look, "the direwolf in the colour or element of its line" if name != "direwolf" else "the direwolf")


# ---- dragons: model texture is a tint of one grey scaled body ----
DRAGON_TINT = {"fire": "#e0663a", "ice": "#8ccaff", "storm": "#e0d85a", "shadow": "#5a4670", "gold": "#e8c458", "void": "#3b3f8a", "plain": "#8aa65e", "star": "#f4efff"}
DRAGON = {
    # tensura
    "divine_dragon": ("gold", 1.3, []),
    # ascension
    "chaos_dragon": ("void", 1.25, []), "corrupted_dragon": ("shadow", 1.1, []), "cursed_dragon": ("shadow", 1.2, []), "demonic_dragon": ("shadow", 1.3, []),
    "demon_dragon_god": ("shadow", 1.6, []),
    # horizons
    "dragon": ("plain", 1.0, []), "ancient_dragon": ("gold", 1.4, []), "aspect_dragon": ("plain", 1.1, []), "balanced_dragon": ("plain", 1.2, []),
    "celestial_dragon": ("star", 1.4, []), "elder_dragon": ("plain", 1.3, []), "flame_dragon": ("fire", 1.1, []), "scorch_dragon": ("fire", 1.0, []),
    "frost_dragon": ("ice", 1.1, []), "ice_dragon": ("ice", 1.1, []), "lightning_dragon": ("storm", 1.1, []), "storm_dragon": ("storm", 1.2, []),
    "sky_dragon": ("storm", 1.0, []), "star_king_dragon": ("star", 1.6, []), "lesser_wyvern": ("plain", 0.7, []),
    "greater_wyvern": ("plain", 1.0, []), "coil_guardian": ("plain", 1.0, ["wing_l", "wing_r"]),
    # mysticism
    "attuned_wyrm": ("plain", 0.9, []), "lesser_pyre_wyrm": ("fire", 0.8, []), "greater_pyre_wyrm": ("fire", 1.1, []), "lesser_glacier_wyrm": ("ice", 0.8, []),
    "greater_glacier_wyrm": ("ice", 1.1, []), "scorchtalon_wyvern": ("fire", 0.9, []), "sunfire_lindwurm": ("fire", 1.0, ["wing_l", "wing_r"]),
    "rimefang_drake": ("ice", 1.0, ["wing_l", "wing_r"]), "rimeblight_hydra": ("ice", 1.3, ["wing_l", "wing_r"]),
    "frostcoil_sea_serpent": ("ice", 1.2, ["wing_l", "wing_r"]),
}
DRAGON_OTHER = {  # races of the dragon family drawn as a mob
    "scorchtail_salamander": ("OK", {"c": "tensura:salamander"}, "Tensura's Salamander is exactly this"),
    "crowned_basilisk": ("OK", {"c": "tensura:basilisk"}, "Tensura's Basilisk is exactly this"),
    "sundeity_loong": ("wrong", {"c": "tensura:feathered_serpent"}, "a wingless sky dragon of the east: Tensura's feathered serpent, not a winged lizard"),
    "world_serpent": ("wrong", {"c": "tensura:feathered_serpent", "s": 1.5}, "a great serpent: the feathered serpent, enlarged"),
    "frostwrought_leviathan": ("wrong", {"c": "tensura:charybdis", "tint": "#a8d8ff"}, "a leviathan of the deep sea: Tensura's Charybdis, frosted"),
    "tempest_leviathan": ("wrong", {"c": "tensura:charybdis", "tint": "#c8c8ff", "s": 1.2}, "a leviathan of oceans and storms: Tensura's Charybdis"),
    "eternal_behemoth": ("wrong", {"c": "tensura:armorsaurus", "s": 1.6}, "a colossal armoured beast: Tensura's Armorsaurus, enlarged"),
}


def dragon_rule(name):
    if name in DRAGON_OTHER:
        return DRAGON_OTHER[name]
    tx, s, hide = DRAGON[name]
    look = {"m": "dragon", "tint": DRAGON_TINT[tx], "s": s}
    if hide:
        look["hide"] = hide
    what = "wingless " if "wing_l" in hide else ""
    return ("weak", look, "our dragon model: a %s%s body in %s colours" % (what, "winged" if not what else "", tx))


# ---- everything else by race name ----
def rule(ns, name, fam):
    rid = ns + ":" + name
    nf = moved_family(rid, fam)
    if fam == "slime":
        return SLIME[name]
    if fam == "goblin":
        return ("OK", {}, "Tensura's Goblin mob")
    if fam == "lizardman":
        return ("OK", {}, "Tensura's Lizardman mob")
    if fam == "orc":
        return ORC[name]
    if fam == "wolf":
        return wolf_rule(name)
    if fam == "ogre":
        look = {"ogre": {"p": ["horns_large", "oni_skin"]}, "high_ogre": {"p": ["horns_large", "oni_skin"]}, "ogre_shaman": {"p": ["horns_small", "oni_skin", "crystal_shards:#7a5aa8"]},
                "ogre_general": {"p": ["horns_large", "oni_skin", "metal_overlay:#4a3c3c"]}, "ogre_king": {"p": ["horns_large", "oni_skin", "crown"]},
                "wrath_oni": {"p": ["horns_curved", "oni_skin", "flame_aura:#ff5a2a"]}}[name]
        return ("weak", look, "ogres were horns on a plain skin; now horns, red skin and the mark of their rank")
    if fam == "evolved":
        return EVOLVED[name]
    if fam == "dragon" and nf == "dragon":
        return dragon_rule(name)
    if nf == "dragonkin":
        look = {"dragonoid": {"p": ["horns_small", "wings_leather", "tail_lizard"]}, "true_dragonoid": {"p": ["horns_small", "wings_leather", "tail_lizard", "halo", "scale_overlay"]},
                "corrupted_dragonkin": {"p": ["horns_curved", "wings_leather", "tail_lizard", "scale_overlay:#3a2a4a"]}}[name]
        return ("wrong", look, "a dragonoid is a human-shaped dragon (Milim), not a four-legged dragon: the player's body with horns, wings and tail")
    if nf == "serpentfolk":
        look = {"serpentfolk": {}, "greater_serpentfolk": {"p": ["serpent_lower", "scale_overlay", "horns_small"]},
                "naga": {"p": ["serpent_lower", "scale_overlay", "horns_curved"]}}[name]
        return ("wrong", look, "scaled people with a snake's lower body: the player's upper body and a serpent tail")
    if nf == "frog":
        look = {"frog": {}, "giant_frog": {"s": 1.6}, "poison_toad": {"tint": "#a8e050"}, "frog_monarch": {"s": 1.5, "tint": "#7ad0a0"},
                "swamp_sovereign": {"s": 1.9, "tint": "#6a9a58"}, "bog_ancient": {"s": 2.2, "tint": "#8a7a50"}, "venom_lord": {"s": 2.0, "tint": "#a060d0"}}[name]
        return ("wrong", look, "a frog line: Tensura's Aqua Frog at the size and colour of its stage (it was fur and a fox tail)")
    if fam == "beast_misc" or fam == "kitsune":
        return BEAST[name]
    if fam in ("ant", "wasp", "centipede") and nf == fam:
        return CREATURE_INSECT(name, fam)
    if nf == "insectar":
        return INSECTAR(name)
    if fam == "insect_other":
        return INSECT_MODEL(name)
    if nf == "arachne":
        return ("wrong", {}, "half human, half spider: the player's upper body with a spider's abdomen and legs, not a full spider")
    if fam == "spider":
        look = {"arachnid": {}, "greater_arachnid": {"c": "tensura:knight_spider"}, "brood_sovereign": {"c": "tensura:knight_spider", "tint": "#9a6a4a"},
                "silk_sovereign": {"c": "tensura:knight_spider", "tint": "#d8d8e8"}, "venom_sovereign": {"c": "tensura:knight_spider", "tint": "#8ad060"},
                "eclipse_broodmother": {"c": "tensura:knight_spider", "tint": "#7a5aa8", "s": 1.4}, "fate_weaver": {"c": "tensura:knight_spider", "tint": "#f0e0a0", "s": 1.3}}[name]
        return ("OK" if name == "arachnid" else "weak", look, "the black spider" if name == "arachnid" else "the armoured knight spider for its higher stages, tinted by its branch")
    if nf == "spirit":
        return SPIRIT[name]
    if fam == "spirit":
        return SPIRIT[name]
    if fam == "angel" and nf == "angel":
        return ANGEL(name)
    if fam == "daemon" and nf == "daemon":
        return DAEMON[name]
    if nf == "doll":
        return DOLL[name]
    if fam == "undead":
        return UNDEAD[name]
    if nf == "warden":
        look = {"warden": {}, "soul_aberration": {"s": 1.25, "tint": "#8ad8ff"}, "enflamed_aberration": {"tint": "#ff9a5a"}, "lightning_aberration": {"tint": "#fff08a"},
                "reaper_aberration": {"s": 1.2, "tint": "#8a8aa8"}}[name]
        return ("wrong", look, "the Warden is a vanilla mob: the sculk race was a scaled overlay on the player")
    if fam == "sculk":
        return SCULK[name]
    if fam == "giant":
        return GIANT(name, nf)
    if nf == "treant":
        look = {"treant": {}, "world_tree_guardian": {"s": 1.4, "tint": "#d8f0c0"}, "ancient_nature_spirit": {"s": 1.1, "tint": "#b8e8e0"}}[name]
        return ("wrong", look, "a walking tree: our treant model")
    if fam == "plant":
        look = {"dryad": {}, "sproutling": {"p": ["leaf_crown", "bark:#7a9a58"]}}[name]
        return ("weak", look, "a woodland spirit: leaves and bark, not fur and horns")
    if fam == "phoenix":
        tint = {"phoenix": "#ff8a3a", "lesser_phoenix": "#ffb060", "greater_phoenix": "#ff6a2a", "blazing_phoenix": "#ff5a20", "dawn_phoenix": "#ffb0c0",
                "eternal_phoenix": "#b8e0ff", "inferno_phoenix": "#c8301a", "radiant_phoenix": "#fff0a0", "solar_phoenix": "#ffd040"}[name]
        look = {"tint": tint}
        if name.startswith("lesser"):
            look["s"] = 0.8
        if name in ("greater_phoenix", "eternal_phoenix", "solar_phoenix"):
            look["s"] = 1.2
        return ("weak", look, "our phoenix model in the colour of its flame (it was wings and a fox tail)")
    if fam == "chimera":
        return ("weak", CHIMERA(name), "our chimera model: lion, goat and serpent in one body; wings, size and colour by line")
    if nf == "beholder":
        return BEHOLDER[name]
    if fam == "deity":
        return DEITY[name]
    if fam == "human_like":
        return HUMAN.get(name, ("OK", {}, "a human-shaped race: the player's own skin"))
    if fam == "beastfolk":
        return BEASTFOLK[name]
    if fam == "harpy":
        return HARPY[name]
    if fam == "tengu":
        return TENGU[name]
    if fam in ("vampire", "apex"):
        return ("OK", {}, "drawn by Vampirism and Werewolves (their forms and Disguise); we add nothing")
    if fam == "taratect":
        return ("OK", {}, "Kumodesu draws taratects itself; we draw nothing on purpose")
    raise KeyError(rid)


def CREATURE_INSECT(name, fam):
    s = 1.0
    tint = None
    if "queen" in name:
        s = 1.3
    if name.startswith("divine_"):
        s = 1.4
    cols = {"fire": "#ff6a40", "hardshell": "#9aa0a8", "blue_centipede": "#5a8aff", "purple": "#a060e0", "yellow": "#e8d050"}
    for k, c in cols.items():
        if k in name:
            tint = c
    look = {}
    if tint:
        look["tint"] = tint
    if s != 1.0:
        look["s"] = s
    verdict = "weak" if look else "OK"
    return (verdict, look, "the %s mob, tinted by its colour and sized by its stage" % fam if look else "Tensura's mob for the line")


def INSECT_MODEL(name):
    kind = "beetle" if "beetle" in name else "mantis" if "mantis" in name else "scorpion"
    tint = {"drone_beetle": "#7ab050", "stag_beetle": "#8a5a3a", "beetle": "#5a6a8a", "mantis": "#78b858", "lixivant_mantis": "#c8e040", "preying_mantis": "#5a9a48",
            "scorpion": "#c8a870", "loxodrome_scorpion": "#5a8ad0", "singularity_scorpion": "#8a5ac8"}
    key = name.replace("divine_", "")
    look = {"m": kind, "tint": tint[key]}
    if kind == "mantis":  # no head bone: the scythe arms are the front of the body
        look["held"] = held("body", 0.4, 0.5, 0.45, scale=0.3, off="hide")
    if name.startswith("divine_"):
        look["s"] = 1.4
    return ("weak", look, "our %s model (it was a scale overlay and an eye stalk)" % kind)


def INSECTAR(name):
    wings = "wasp" in name
    tint = None
    for k, c in {"fire_ant": "#ff6a40", "hardshell": "#9aa0a8", "blue_centipede": "#5a8aff", "purple_centipede": "#a060e0", "yellow_centipede": "#e8d050",
                 "wasp": "#e8c840", "beetle": "#5a6a8a", "mantis": "#78b858", "scorpion": "#c8a870", "ant": "#6a3a2a", "centipede": "#6a4a8a"}.items():
        if k in name:
            tint = c
            break
    ps = ["antennae", "mandibles", "chitin_overlay" + (":" + tint if tint else "")]
    if wings:
        ps.append("wings_insect")
    if "scorpion" in name:
        ps.append("tail_scorpion")
    if "beetle" in name:
        ps.append("horn_single")
    if name.endswith("_savant"):
        ps.append("extra_eyes")
    if "soul_insect" in name:
        el = {"corrosion": "#8ac830", "earth": "#a07a4a", "fantasy": "#e0a0ff", "flame": "#ff7a30", "gravity": "#6a5a9a", "lightning": "#fff060", "paralysis": "#e8e060",
              "poison": "#9a50c8", "spatial": "#50d0d8", "star": "#f0f0ff", "steel": "#aab4c0", "water": "#50a0f0", "wind": "#a0f0c0"}
        for k, c in el.items():
            if name.startswith(k):
                ps = ["antennae", "wings_insect:" + c, "chitin_overlay:" + c, "flame_aura:" + c]
    if name == "insect":
        ps = ["antennae", "chitin_overlay"]
    return ("weak", {"p": ps}, "an insectar is a humanoid insect (Tensura): the player's body with a carapace, antennae and the line's parts; the full insect body was wrong for it")


BEAST = {
    "kitsune": ("weak", {"p": ["fox_ears", "tail_fox", "fur_overlay:#f4ecdc"]}, "a fox spirit: fox ears and a tail"),
    "three_tail_fox": ("weak", {"p": ["fox_ears", "tails_fox_three", "fur_overlay:#f4ecdc"]}, "three tails for three tails"),
    "six_tail_fox": ("weak", {"p": ["fox_ears", "tails_fox_six", "fur_overlay:#f4ecdc"]}, "six tails for six tails"),
    "nine_tail_fox": ("weak", {"p": ["fox_ears", "tails_fox_nine", "fur_overlay:#f4ecdc"]}, "nine tails for nine tails"),
    "divine_kitsune": ("weak", {"p": ["fox_ears", "tails_fox_nine:#fff2c0", "fur_overlay:#fff8e8", "halo"]}, "an Inari-tier fox: nine golden tails and a halo"),
    "monkey": ("wrong", {"p": ["beast_ears", "tail_monkey", "fur_overlay:#8a6038"]}, "a monkey, not a fox: round ears, a long thin tail, brown fur"),
    "monkey_warrior": ("wrong", {"p": ["beast_ears", "tail_monkey", "fur_overlay:#7a5030", "bone_overlay:#8a4a3a"]}, "a monkey, hardened: brown fur and a red warpaint"),
    "monkey_martial_artist": ("wrong", {"p": ["beast_ears", "tail_monkey", "fur_overlay:#a07040"]}, "a monkey: round ears, a long thin tail, golden-brown fur"),
    "monkey_king": ("wrong", {"p": ["beast_ears", "tail_monkey", "fur_overlay:#c89040", "crown"]}, "the Monkey King: a monkey with a crown, not a fox"),
    "sun_wukong": ("wrong", {"p": ["beast_ears", "tail_monkey", "fur_overlay:#d8a040", "crown", "flame_aura:#ffb030"]}, "Sun Wukong: golden monkey, a crown and fire"),
    "divine_fox": ("weak", {"p": ["fox_ears", "tails_fox_nine:#fff2c0", "fur_overlay:#fff8e8", "halo"]}, "a divine fox: nine golden tails and a halo"),
    "mystic_fox": ("weak", {"p": ["fox_ears", "tails_fox_three:#b8d8ff", "fur_overlay:#e0ecff", "flame_aura:#8ab8ff"]}, "a demi-spiritual fox: blue-white tails and a cold flame"),
    "ninetail": ("weak", {"p": ["fox_ears", "tails_fox_nine", "fur_overlay:#f4ecdc"]}, "nine tails for nine tails"),
    "kobold": ("weak", {"p": ["beast_ears", "tail_wolf", "fur_overlay:#8a7a6a"]}, "a dog-like demi-human: dog ears, a short tail, grey-brown fur"),
    "kobold_chieftain": ("weak", {"p": ["beast_ears", "tail_wolf", "fur_overlay:#6a5a4a", "crown"]}, "the chieftain: dark fur and a crown"),
    "kobold_trader": ("weak", {"p": ["beast_ears", "tail_wolf", "fur_overlay:#a08a68"]}, "a trader: pale fur"),
    "kobold_warrior": ("weak", {"p": ["beast_ears", "tail_wolf", "fur_overlay:#5a4a3a", "metal_overlay:#5a5a60"]}, "a warrior: dark fur and plates"),
    "divine_kobold": ("weak", {"p": ["beast_ears", "tail_wolf", "fur_overlay:#f0e8d8", "halo"]}, "a divine kobold: white fur and a halo"),
    "soul_beast": ("weak", {"p": ["beast_ears", "tail_wolf", "fur_overlay:#9ab8d8", "flame_aura:#8ad8ff"]}, "a spirit beast: pale blue fur and a soul flame"),
}


def ANGEL(name):
    wings, halo = "wings_feathered", "halo"
    n = name
    fallen = "fallen" in n or n == "mystic_angel"
    ps = []
    if fallen:
        ps = ["wings_feathered:#3a3448", "halo:#6a6a80"]
        if n in ("fallen_lord", "greater_fallen", "arch_fallen", "fallen_arch_angel", "fallen_greater_angel", "fallen_angel", "fallen"):
            ps.append("horns_small:#2a2030")
        if n in ("arch_fallen", "fallen_arch_angel", "fallen_lord"):
            ps.append("flame_aura:#8a2a6a")
    elif n in ("lesser_angel", "angel", "ascension_angel"):
        ps = [wings, halo]
    elif n in ("greater_angel", "archangel", "arch_angel"):
        ps = [wings, halo, "crystal_shards:#e8f0ff"]
    elif n == "cherub":
        ps = [wings, halo, "extra_eyes:#fff0b0"]
    elif n in ("seraph", "seraphim", "divine_angel"):
        ps = [wings, "halo:#fff0a0", "crown:#f4e8b0", "flame_aura:#fff0b0"]
    elif n == "divine_excelsius":
        ps = [wings, "halo:#fff0a0", "crown:#f4e8b0"]
    elif n == "astral_archon":
        ps = [wings, halo, "extra_eyes:#b8d8ff", "crystal_shards:#b8d8ff"]
    else:
        ps = [wings, halo]
    return ("weak" if fallen or n not in ("angel", "lesser_angel") else "OK", {"p": ps}, "feathered wings and a halo; the rank shows in the crown and the glow, a fallen angel has dark wings and horns")


EVOLVED = {  # human-like races shown with their own marks (shown always: they have one body)
    "hobgoblin": ("OK", {}, "a hobgoblin is human-sized and plain-skinned"),
    "enlightened_hobgoblin": ("OK", {}, "human-sized, plain"),
    "hobgoblin_saint": ("OK", {"worn": ["halo:#c8e8c0"]}, "human-sized; a faint halo for the saint"),
    "kijin": ("weak", {"worn": ["horn_single", "oni_skin:#c88a78"]}, "a kijin has a horn: it was a plain skin"),
    "enlightened_ogre": ("weak", {"worn": ["horn_single", "oni_skin:#c88a78"]}, "an ogre made kijin: one horn"),
    "mystic_oni": ("weak", {"worn": ["horn_single", "oni_skin:#c88a78", "flame_aura:#ff9a50"]}, "an oni of fire elementals: one horn and a flame"),
    "wicked_oni": ("weak", {"worn": ["horns_curved:#4a2a3a", "oni_skin:#a85a6a"]}, "a daemon-leaning oni: curved dark horns"),
    "spirit_oni": ("weak", {"worn": ["horn_single:#d8e8ff", "oni_skin:#a8b8d8", "flame_aura:#a0c8ff"]}, "a spiritual oni: pale horn and cold flame"),
    "death_oni": ("weak", {"worn": ["horns_curved:#2a2a30", "oni_skin:#5a4a5a", "bone_overlay:#c8c0b0"]}, "a wicked oni made spiritual: dark horns and bone"),
    "divine_oni": ("weak", {"worn": ["horn_single:#f4e8b0", "oni_skin:#e8c0a0", "halo"]}, "an oni of divinity: gold horn and a halo"),
    "dragonewt": ("weak", {"worn": ["horns_small", "tail_lizard", "scale_overlay:#5a8a5a"]}, "descendants of dragons: small horns, a tail and scales"),
    "true_dragonewt": ("weak", {"worn": ["horns_small:#e8e0c0", "tail_lizard", "scale_overlay:#6aa0a8", "halo:#d8f0ff"]}, "a spiritual dragonewt: pale horns, a tail, scales"),
    "abyssal_dragonewt": ("weak", {"worn": ["horns_curved:#2a1a3a", "tail_lizard:#3a2a4a", "scale_overlay:#2a2a4a", "extra_eyes:#c07aff"]}, "half dragon, half dimensional horror"),
    "ender_dragonewt": ("weak", {"worn": ["horns_small:#3a2a4a", "tail_lizard:#2a2036", "scale_overlay:#2a1a3a", "extra_eyes:#d070ff"]}, "touched by the End: dark scales, ender-purple eyes"),
    "void_dragonewt": ("weak", {"worn": ["horns_small:#2a2a4a", "tail_lizard:#202040", "scale_overlay:#1a1a3a", "flame_aura:#6a6aff"]}, "flickering between presence and void"),
}

HUMAN = {
    "elf": ("weak", {"worn": ["ears_pointed"]}, "elves have long pointed ears"),
    "elf_saint": ("weak", {"worn": ["ears_pointed", "halo:#d8f0c8"]}, "pointed ears and a faint halo"),
    "enlightened_elf": ("weak", {"worn": ["ears_pointed"]}, "pointed ears"),
    "divine_elf": ("weak", {"worn": ["ears_pointed", "halo"]}, "pointed ears and a halo"),
    "ascendant_elf": ("weak", {"worn": ["ears_pointed", "halo:#d8f0c8"]}, "pointed ears and a faint halo"),
    "merfolk": ("weak", {"worn": ["gill_fins"]}, "merfolk have gill fins"),
    "merfolk_saint": ("weak", {"worn": ["gill_fins", "halo:#c8e8ff"]}, "gill fins and a faint halo"),
    "enlightened_merfolk": ("weak", {"worn": ["gill_fins"]}, "gill fins"),
    "divine_fish": ("weak", {"worn": ["gill_fins", "halo"]}, "gill fins and a halo"),
    "tide_sovereign": ("weak", {"worn": ["gill_fins:#50a0d0", "crown:#8ad8e8"]}, "a sovereign of the tides: gill fins and a crown"),
    "human_saint": ("weak", {"worn": ["halo:#f0f0d8"]}, "a saint is a spiritual life form: a faint halo"),
    "dwarf_saint": ("weak", {"worn": ["halo:#f0f0d8"]}, "a faint halo"),
    "divine_human": ("weak", {"worn": ["halo"]}, "a halo"),
    "divine_dwarf": ("weak", {"worn": ["halo"]}, "a halo"),
    "divine_fighter": ("weak", {"worn": ["halo"]}, "a halo"),
    "forgotten": ("weak", {"worn": ["ghost_lower:#aab4c8"]}, "a ghost: a trailing wisp instead of legs"),
    "empty": ("weak", {"worn": ["ghost_lower:#8a90a8", "void_head:#14141c"]}, "an empty husk of a ghost: a wisp and a hollow face"),
    "runeforged_dwarf": ("weak", {"worn": ["crystal_shards:#d8a050"]}, "a dwarf forged with runes: amber crystal studs"),
}

BEASTFOLK = {
    "beastfolk": ("weak", {"worn": ["beast_ears", "tail_wolf"]}, "beastfolk have the ears and tail of an animal"),
    "beast_lord": ("weak", {"worn": ["beast_ears", "tail_wolf", "crown"]}, "ears, a tail and a crown"),
    "spirit_beast": ("weak", {"worn": ["beast_ears", "tail_wolf", "flame_aura:#a0e0ff"]}, "ears, a tail and a spirit flame"),
    "divine_beast": ("weak", {"worn": ["beast_ears", "tail_wolf", "halo"]}, "ears, a tail and a halo"),
}
HARPY = {
    "harpy": ("wrong", {"worn": ["wings_feathered:#c8a878", "tail_wolf:#c8a878"]}, "a harpy is a winged race: it had no wings at all"),
    "harpy_queen": ("wrong", {"worn": ["wings_feathered:#e8d0a0", "crown"]}, "a winged queen"),
    "harpy_empress": ("wrong", {"worn": ["wings_feathered:#f0dcb0", "crown", "halo:#fff0c0"]}, "a winged empress"),
    "spirit_bird": ("wrong", {"worn": ["wings_feathered:#b0d0f0", "flame_aura:#a0d0ff"]}, "a spiritual harpy: pale wings and a cold flame"),
    "divine_bird": ("wrong", {"worn": ["wings_feathered:#fff0c0", "halo"]}, "a divine harpy: golden wings and a halo"),
}
TENGU = {
    "tengu": ("wrong", {"worn": ["wings_feathered:#2a2a34", "horn_single:#d8c8a8"]}, "an angel in an Okami's body: black wings and a tengu's long nose-horn"),
    "tengu_saint": ("wrong", {"worn": ["wings_feathered:#34343e", "horn_single:#e8dcc0", "halo:#d8e8ff"]}, "a spiritual tengu: black wings and a faint halo"),
    "divine_tengu": ("wrong", {"worn": ["wings_feathered:#f0e8d8", "horn_single:#f4e8b0", "halo"]}, "a divine tengu: white wings and a halo"),
}

SPIRIT = {
    # ascension djinn
    "whisper_djinn": ("wrong", {"p": ["ghost_lower:#9ad8e8", "flame_aura:#9ad8e8"], "plain": True}, "a newborn djinn is a smoke-tailed genie, not the Ifrit"),
    "trickster_djinn": ("wrong", {"p": ["ghost_lower:#b090e0", "horns_small:#6a4a98", "flame_aura:#b090e0"]}, "a djinn of tricks: violet smoke and small horns"),
    "wishbound_djinn": ("wrong", {"p": ["ghost_lower:#e8d078", "flame_aura:#ffe890", "halo:#ffe890"]}, "a wish-granting djinn: gold smoke"),
    "phantom_djinn": ("wrong", {"p": ["ghost_lower:#c8d0e0", "flame_aura:#c8d0e0"]}, "a djinn that left its body: pale smoke"),
    "royal_djinn": ("wrong", {"p": ["ghost_lower:#f0a860", "crown", "flame_aura:#ffc070"]}, "a noble djinn: orange smoke and a crown"),
    "sovereign_djinn": ("wrong", {"p": ["ghost_lower:#d85a3a", "crown", "horns_large:#6a2a1a", "flame_aura:#ff7040"]}, "the sovereign: red smoke, crown and horns"),
    "primordial_djinn": ("wrong", {"p": ["ghost_lower:#5a4a7a", "horns_large:#2a2036", "flame_aura:#8a6ad0", "crystal_shards:#8a6ad0"]}, "an original djinn: dark smoke, horns and crystals"),
    "ascended_djinn": ("wrong", {"p": ["ghost_lower:#fff0b0", "crown", "halo", "flame_aura:#fff0b0"]}, "a djinn crossed into divinity: gold light, crown, halo"),
    "infinite_djinn": ("wrong", {"p": ["ghost_lower:#7a50c8", "horns_curved", "wings_leather:#2a2036", "flame_aura:#c070ff"]}, "fused with element, daemon and dragon: horns and wings"),
    "omniversal_djinn": ("wrong", {"p": ["ghost_lower:#f8f0ff", "crown", "halo", "flame_aura:#fff8ff", "crystal_shards:#fff8ff"]}, "the highest djinn: white-gold light, crown, halo, crystals"),
    # mysticism elementals
    "lesser_elemental": ("wrong", {"m": "wisp", "tint": "#d8f0ff", "s": 0.7}, "an elemental with a mind not yet formed: a small drifting wisp, not the Ifrit"),
    "medium_elemental": ("wrong", {"m": "wisp", "tint": "#a8e8d0", "s": 1.2}, "an elemental taking the form of a mythical creature: a larger wisp"),
    "greater_elemental": ("wrong", {"p": ["ghost_lower:#a8e8d0", "flame_aura:#a8e8d0"]}, "an elemental in a human-like shape: a spirit body with a wisp tail"),
    "elemental_lord": ("wrong", {"p": ["ghost_lower:#c8d8ff", "crown", "flame_aura:#c8d8ff"]}, "a graceful elemental lord: a crown and a pale glow"),
    "divine_elemental": ("wrong", {"p": ["ghost_lower:#fff4c0", "crown", "halo", "flame_aura:#fff4c0"]}, "an elemental of perfection: gold light, crown and halo"),
    "divine_majin_elemental": ("wrong", {"p": ["ghost_lower:#e8c0ff", "horns_curved", "halo", "flame_aura:#e8c0ff"]}, "a divine majin elemental: horns and a halo"),
    "majin_lord": ("wrong", {"p": ["ghost_lower:#8a4a8a", "horns_curved", "crown", "flame_aura:#c060c0"]}, "a majinised elemental lord: dark smoke, horns, crown"),
    "phantom": ("wrong", {"p": ["ghost_lower:#7a8aa8", "wings_leather:#3a4258"]}, "a demi-spiritual Underworld creature: a wisp tail and torn wings"),
    # stextras wisps
    "wispfolk": ("wrong", {"m": "wisp", "tint": "#c8f0b8", "s": 1.0}, "a wisp of the forest's whispers: the wisp body, not the Ifrit"),
    "divine_wisp": ("wrong", {"m": "wisp", "tint": "#fff4c0", "s": 1.5}, "the divine wisp: a large golden wisp"),
    "gale_wisp": ("OK", {"c": "tensura:sylphide", "tint": "#d8fff0"}, "a wind wisp: Tensura's Sylphide is the spirit of wind"),
    "zephyr_wisp": ("OK", {"c": "tensura:sylphide", "tint": "#b8e8ff"}, "a wind master: the Sylphide"),
}

DAEMON = {
    "lesser_daemon": ("OK", {"c": "tensura:lesser_daemon"}, "Tensura's Lesser Daemon"),
    "greater_daemon": ("OK", {"c": "tensura:greater_daemon"}, "Tensura's Greater Daemon"),
    "arch_daemon": ("OK", {"c": "tensura:arch_daemon"}, "Tensura's Arch Daemon"),
    "daemon_lord": ("weak", {"c": "tensura:arch_daemon", "s": 1.15, "tint": "#ffd8d8"}, "above the Arch Daemon: its mob, larger and red-lit"),
    "devil_lord": ("weak", {"c": "tensura:arch_daemon", "s": 1.3, "tint": "#ffb0b0"}, "the final stage: the Arch Daemon, larger still"),
}
DOLL = {
    "greater_doll": ("wrong", {"p": ["metal_overlay", "doll_joints"]}, "a Greater Daemon in a magisteel body is a doll, human-sized, jointed metal"),
    "arch_doll": ("wrong", {"p": ["metal_overlay:#8a9ab0", "doll_joints", "horns_small:#4a4a58"]}, "an Arch Daemon in a magisteel body: jointed metal and small horns"),
    "chaos_doll": ("wrong", {"p": ["metal_overlay:#5a3a4a", "doll_joints", "horns_curved:#2a1a22"]}, "a chaos-aligned doll: dark metal and curved horns"),
    "daemon_doll": ("wrong", {"p": ["metal_overlay:#8a5a5a", "doll_joints", "horns_curved:#4a2a2a"]}, "a named doll: red-tinged metal and curved horns"),
    "devil_doll": ("wrong", {"p": ["metal_overlay:#a07a5a", "doll_joints", "horns_curved", "wings_leather:#3a2a2a"]}, "a doll made divine: horns and wings"),
    "chaos_metalloid": ("wrong", {"p": ["metal_overlay:#3a2a40", "doll_joints", "horns_curved:#1a1220", "wings_leather:#2a1a30", "flame_aura:#a050d0"]}, "a divine chaos doll: black metal, horns, wings and a violet flame"),
}

UNDEAD = {
    "zombie": ("OK", {"c": "tensura:zombie"}, "Tensura's Zombie"),
    "ghoul": ("OK", {"plain": True, "grey": 0.75, "tint": "#d2d2d2", "p": ["kakugan:#ff2a2a", "ghoul_veins"]},
              "a Tokyo Ghoul: the player's own skin drawn grey and a little darker, as if desiccated, with a kakugan (black eyes, red irises) and dark veins round the eyes"),
    "wight": ("wrong", {"c": "tensura:skeleton"}, "a demi-spiritual skeletal undead: the skeleton (it was drawn as a zombie)"),
    "wight_king": ("weak", {"c": "tensura:skeleton", "s": 1.15, "tint": "#d8d8ff"}, "a wight king: a larger, cold-tinted skeleton"),
    "undead_skeleton": ("OK", {"c": "tensura:skeleton"}, "Tensura's Skeleton"),
    "skeleton_warrior": ("weak", {"c": "tensura:skeleton", "tint": "#e8d8c0", "s": 1.05}, "a war-tempered skeleton: a sturdier, tan skeleton"),
    "mage_skeleton": ("weak", {"c": "tensura:skeleton", "tint": "#b8c8ff"}, "a skeleton schooled in magic: blue-tinted bone"),
    "spirit_skeleton": ("weak", {"c": "tensura:skeleton", "tint": "#a8c8ff"}, "a spiritual wight: a ghostly blue skeleton"),
    "divine_skeleton": ("weak", {"c": "tensura:skeleton", "tint": "#ffe8a0", "s": 1.1}, "a divine skeleton: gilded bone"),
    "lich": ("wrong", {"p": ["skull_mask", "bone_overlay", "flame_aura:#6ad88a"], "plain": True}, "a necromancer: the player's body as a robed skeleton with a green soul-flame (a skeleton mob was wrong for a caster)"),
    "elder_lich": ("wrong", {"p": ["skull_mask:#c8c0a8", "bone_overlay:#c8c0a8", "flame_aura:#6ad88a", "crystal_shards:#6ad88a"]}, "a skeletal sage: aged bone and soul crystals"),
    "lich_king": ("wrong", {"p": ["skull_mask", "bone_overlay", "crown:#b8c8c0", "flame_aura:#6ad8c8", "crystal_shards:#6ad8c8"]}, "the king of liches: crown and cold flame"),
    "dullahan": ("wrong", {"p": ["void_head", "bone_overlay:#2a2a34", "metal_overlay:#3a3a48"]}, "the headless rider: armour and no head"),
    "dark_lord_dullahan": ("wrong", {"p": ["void_head", "metal_overlay:#2a2438", "horns_curved:#2a2438", "flame_aura:#8a30c8"]}, "the throneless dark lord: black armour, a headless void and a violet flame"),
    "death_knight": ("wrong", {"p": ["skull_mask:#b8b8c0", "metal_overlay:#3a3a48", "horns_small:#3a3a48", "flame_aura:#3a68d0"]}, "armoured death: plate over bone with a blue flame"),
    "davy_jones": ("wrong", {"p": ["tentacles_face", "crown:#6a8a7a", "gill_fins:#4a7a6a", "bone_overlay:#6a8a7a"]}, "the lord of the deep: a tentacled face, a crown, barnacled bone"),
    "cursed_mariner": ("wrong", {"p": ["bone_overlay:#6a8a7a", "gill_fins:#4a7a6a"]}, "a wight of the cursed sea: sea-green bone and fins"),
    "cursed_dreadnaught": ("wrong", {"p": ["bone_overlay:#5a7a8a", "metal_overlay:#3a4a5a", "gill_fins:#3a6a8a", "flame_aura:#3a8ad0"]}, "a hardened mariner: plate, fins and a storm-blue flame"),
    "phantom_corsair": ("wrong", {"p": ["ghost_lower:#8ab8c8", "bone_overlay:#a8c0c8", "flame_aura:#8ab8c8"]}, "a pirate ghost: a wisp tail and pale bone"),
    "revenant": ("wrong", {"p": ["bone_overlay:#8a4a3a", "flame_aura:#d84a2a"]}, "a husk climbing out of hell: scorched bone and hellfire"),
    "remnant": ("wrong", {"p": ["ghost_lower:#9aa4b8", "bone_overlay:#9aa4b8"]}, "lost souls piecing themselves together: a wisp and faint bone"),
    "divine_inferius": ("wrong", {"p": ["bone_overlay:#e8e0d0", "halo:#f0e8d0", "crown:#f0e8d0"]}, "one who found meaning in death: white bone, a halo and a crown"),
}

SCULK = {
    "sculk_worm": ("weak", {"p": ["scale_overlay:#1d3b45", "crystal_shards:#3fb8c8", "extra_eyes:#3fb8c8"]}, "an ancient sculk dweller: dark scales and cyan sculk crystals"),
    "soul_shrieker": ("weak", {"p": ["scale_overlay:#1d3b45", "crystal_shards:#5ae0f0", "mandibles:#2a5560"]}, "a worm that learned to shriek: crystals and open jaws"),
    "charged_perforator": ("weak", {"p": ["scale_overlay:#3a3a1d", "crystal_shards:#ffe840", "extra_eyes:#ffe840"]}, "a worm that ate lightning: yellow crystals"),
    "molten_perforator": ("weak", {"p": ["scale_overlay:#3a2214", "crystal_shards:#ff8a30", "extra_eyes:#ff8a30"]}, "a worm that ate flame: molten crystals"),
    "magma_worm": ("weak", {"p": ["scale_overlay:#3a1a14", "crystal_shards:#ff5a20", "mandibles:#5a2a1a"]}, "a magma worm: red scales and fire crystals"),
    "overloading_worm": ("weak", {"p": ["scale_overlay:#2a1d45", "crystal_shards:#a070ff", "extra_eyes:#a070ff"]}, "the Reminder: violet crystals"),
}
DEITY = {
    "chaotic_deity": ("weak", {"p": ["halo:#6a3a8a", "wings_feathered:#2a1a3a", "crystal_shards:#a050d0"]}, "a fallen angel ascended into chaos: a dark halo and wings"),
    "cosmic_deity": ("weak", {"p": ["halo", "wings_feathered:#d8e0ff", "crystal_shards:#a0b8ff", "flame_aura:#a0b8ff"]}, "a divine angel past divinity: starlight"),
    "divine_king": ("wrong", {"p": ["halo", "crown", "tail_monkey:#d8a040", "fur_overlay:#d8a040", "beast_ears:#d8a040"]}, "a Monkey King made divine: a golden monkey with crown and halo, not wings"),
    "violence_deity": ("weak", {"p": ["halo:#8a2a2a", "crystal_shards:#ff4a3a", "scale_overlay:#3a1a1a", "extra_eyes:#ff4a3a"]}, "a sculk worm beyond the beast: red crystals, scales and a dark halo"),
    "dissonance_deity": ("weak", {"p": ["halo:#2a5a7a", "crystal_shards:#4ad0ff", "scale_overlay:#1a2a3a", "extra_eyes:#4ad0ff"]}, "a sculk worm beyond the beast: cyan crystals and a dark halo"),
}
BEHOLDER = {
    "beholder": ("weak", {"tint": "#c8a0e8"}, "a central eye with eye stalks: our beholder model"),
    "gauth": ("weak", {"tint": "#8a9ab0", "s": 0.9}, "a lesser beholder with an armoured body"),
    "gazer": ("weak", {"tint": "#c0d8f0", "s": 0.7}, "a floating majin of many eyes: a small beholder"),
    "spectator_gazer": ("weak", {"tint": "#f0d8a0", "s": 0.9}, "a gazer with sharper sight"),
    "death_tyrant": ("weak", {"tint": "#6a8a78", "s": 1.3}, "a beholder beyond death: sickly and larger"),
    "mindwitness": ("wrong", {"tint": "#b8a0d8", "s": 0.9}, "a Spectator fused with domination: an eye-beast, not an angel (it had wings and a halo)"),
}


def GIANT(name, nf):
    if nf == "golem":
        look = {"clay_golem": {"c": ["mysticism:clay_golem", "minecraft:iron_golem"], "tint": "#c8956a"},
                "magic_golem": {"c": ["mysticism:clay_golem", "minecraft:iron_golem"], "tint": "#a8b8ff"},
                "living_construct": {"c": "minecraft:iron_golem", "tint": "#d8e8d8"},
                "iron_colossus": {"c": "minecraft:iron_golem", "s": 1.35},
                "adamant_colossus": {"c": "tensura:elemental_colossus", "tint": "#c8a0ff"},
                "eternal_colossus": {"c": "tensura:elemental_colossus", "s": 1.2}}[name]
        return ("wrong", look, "a golem or colossus is a stone or iron construct: the iron golem or the Elemental Colossus, not a daemon's bone possession shell")
    if nf == "automaton":
        look = {"grand_automaton": {}, "divine_automaton": {"p": ["metal_overlay:#d8c880", "doll_joints", "crystal_shards:#fff0a0", "halo:#fff0a0"]}}[name]
        return ("wrong", look, "a magical construct in human shape: jointed metal, not a bone golem")
    look = {"giant": {}, "ancient_giant": {"p": ["stone_overlay:#8a7a6a"]}, "greater_giant": {"p": ["stone_overlay:#8a8a8a"]},
            "divine_giant": {"p": ["stone_overlay:#c8b890", "crystal_shards:#e8d890", "halo:#f0e8c0"]}, "titan": {"p": ["stone_overlay:#7a6a5a", "crystal_shards:#6aa8c8"]}}[name]
    return ("wrong", look, "a giant is a huge person (Tensura scales the body): the player, enlarged; stone marks for the older ones; not a bone golem")


def CHIMERA(name):
    tints = {"chimeran": "#c0a078", "feral_chimeran": "#a07a50", "mystic_chimeran": "#a8a0d8", "carapace_chimeran": "#7a8a8a", "adaptive_chimeran": "#a8c0a0"}
    n = name
    look = {}
    if n in tints:
        look["tint"] = tints[n]
        look["s"] = 0.85
    else:
        look["tint"] = {"abyss_chimera": "#4a4a7a", "adamant_chimera": "#9aa0b0", "apex_chimera": "#d8a860", "arcane_chimera": "#a070e0", "astral_chimera": "#a8b8ff",
                        "calamity_chimera": "#a03a2a", "chimera_overlord": "#d8c060", "empyrean_chimera": "#fff0b0", "ether_chimera": "#b8d8f0", "leviathan_chimera": "#4a8ab0",
                        "plague_chimera": "#8aa040", "predator_chimera": "#a85a30", "primordial_chimera": "#d8b090", "regenerator_chimera": "#d86a8a", "siege_chimera": "#7a7a60",
                        "sky_chimera": "#a0d0f0", "soul_chimera": "#c0e0e0", "tempest_chimera": "#80a0d0", "undying_chimera": "#9a8a9a", "venom_chimera": "#70b050"}[n]
        if n in ("chimera_overlord", "apex_chimera", "primordial_chimera", "calamity_chimera", "empyrean_chimera"):
            look["s"] = 1.3
    return look


def DAEMON_FAM():
    return DAEMON


def decide(ns, name, fam):
    verdict, look, why = rule(ns, name, fam)
    return {"verdict": verdict, "family": moved_family(ns + ":" + name, fam), "look": look, "why": why}


# ---- what the file says today (at BASE) ----
def git_show(path):
    return subprocess.run(["git", "show", BASE + ":" + path], cwd=ROOT, capture_output=True, text=True, encoding="utf-8", check=True).stdout


def old_state():
    looks = json.loads(git_show("src/main/resources/assets/supernaturalbloodlines/race_forms/looks.json"))
    fams, races = {}, {}
    for f in ("tensura", "tensura_kumodesu", "mysticism", "ascension", "tensurahorizons", "stextras", "ours"):
        d = json.loads(git_show("src/main/resources/data/supernaturalbloodlines/race_forms/%s.json" % f))
        fams.update(d.get("families", {}))
        for r, fam in d.get("races", {}).items():
            races[r] = fam
    return looks, fams, races


def old_drawn(r, fam, looks, fams):
    fd = fams.get(fam, {})
    kind = fd.get("look", "?")
    if kind == "none":
        return "player skin"
    if fd.get("renders_itself"):
        return "nothing (Kumodesu draws it)"
    lk = looks.get(fam, {})
    cre = lk.get("races", {}).get(r) or lk.get("creature")
    parts = []
    if cre:
        parts.append("mob " + cre)
    if lk.get("pieces"):
        parts.append("pieces " + "+".join(lk["pieces"]))
    return "; ".join(parts) or "nothing"


def resolve(look, fam):
    """The look of a race with the family's as the base: a creature or a model of its own replaces the family's, plain drops both."""
    fl = FAMILY_LOOK.get(fam, {})
    r = {"c": fl.get("c"), "m": fl.get("m"), "p": fl.get("p", []), "plain": fl.get("plain", False)}
    if "c" in look:
        r["c"], r["m"] = look["c"], None
    if "m" in look:
        r["m"], r["c"] = look["m"], None
    if look.get("plain"):
        r["c"] = r["m"] = None
        r["plain"] = True
    if "p" in look:
        r["p"] = look["p"]
    for k in ("v", "tint", "s", "hide"):
        if k in look:
            r[k] = look[k]
    return r


def fmt_look(d, fam):
    look = d["look"]
    if "worn" in look:
        return "player skin + " + ", ".join(look["worn"])
    r = resolve(look, fam)
    bits = []
    if r["c"]:
        bits.append("mob " + (" / ".join(r["c"]) if isinstance(r["c"], list) else r["c"]))
    elif r["m"]:
        bits.append("model " + r["m"])
    elif r["p"]:
        bits.append("player skin + " + ", ".join(r["p"]))
    else:
        bits.append("player skin (enlarged by Tensura)")
    if r.get("v"):
        bits.append("variant " + ",".join("%s=%s" % kv for kv in r["v"].items()))
    if r.get("tint"):
        bits.append("tint " + r["tint"])
    if r.get("s"):
        bits.append("scale %s" % r["s"])
    if r.get("hide"):
        bits.append("without " + "/".join(r["hide"]))
    return "; ".join(bits)


def effective(d):
    """The look entry written to looks.json for a race, or None when it is the family's own."""
    look = dict(d["look"])
    if "worn" in look:
        return None
    return look or None


def all_races():
    looks, fams, races = old_state()
    return looks, fams, races


def build_looks():
    looks, fams, races = old_state()
    out = {}
    for fam, base in FAMILY_LOOK.items():
        e = {}
        if "c" in base:
            e["creature"] = base["c"]
        if "m" in base:
            e["model"] = base["m"]
        if base.get("p"):
            e["pieces"] = base["p"]
        if base.get("plain"):
            e["plain"] = True
        if "held" in base:
            e["held"] = base["held"]
        out[fam] = e
    worn = {}
    for rid, fam in sorted(races.items()):
        ns, name = rid.split(":")
        d = decide(ns, name, fam)
        nf = d["family"]
        look = d["look"]
        if "worn" in look:
            worn[rid] = look["worn"]
            continue
        if not look or nf not in out:
            continue
        e = {}
        for k, key in (("c", "creature"), ("m", "model"), ("v", "variant"), ("tint", "tint"), ("s", "scale"), ("grey", "grey"), ("p", "pieces"), ("hide", "hide"), ("plain", "plain"), ("held", "held")):
            if k in look:
                e[key] = look[k]
        # a race that names a creature or a model replaces the family's, and the other way round
        if ("creature" in e or "model" in e or "pieces" in e) and "plain" not in e:
            pass
        out[nf].setdefault("races", {})[rid] = e
    out["worn"] = worn
    return out


def write_looks():
    LOOKS.write_text(json.dumps(build_looks(), indent=2) + "\n", encoding="utf-8")
    print("looks.json written")


def lore_of(rid, lang):
    d = lang.get(rid, {})
    text = (d.get("desc") or "").strip().replace("\n", " ")
    if not text:
        return d.get("name", rid.split(":")[1]) + " (no description in its mod)"
    first = re.split(r"(?<=[.!?])\s", text)[0]
    return first if len(first) <= 110 else first[:107].rstrip() + "..."


def write_audit():
    looks, fams, races = old_state()
    lang = json.loads(LANG.read_text(encoding="utf-8"))
    rows = {}
    counts = {"OK": 0, "weak": 0, "wrong": 0}
    for rid, fam in sorted(races.items()):
        ns, name = rid.split(":")
        d = decide(ns, name, fam)
        if fam in ("taratect", "vampire", "apex"):
            verdict = "OK"
        elif fams.get(fam, {}).get("human") == "unchanged" and not d["look"].get("worn"):
            verdict = "OK"
        else:
            verdict = d["verdict"]
        counts[verdict] += 1
        nf = d["family"]
        route_note = "" if nf == fam else " (family %s -> %s)" % (fam, nf)
        new = fmt_look(d, nf) if fam not in ("taratect", "vampire", "apex") else "unchanged (drawn by another mod)"
        if fam == "taratect":
            new = "nothing of ours (Kumodesu draws it)"
        rows.setdefault(ns, []).append((rid, lang.get(rid, {}).get("name", name), lore_of(rid, lang), old_drawn(rid, fam, looks, fams), verdict, new + route_note, d["why"]))
    lines = ["# Race cosmetics audit (2026-12-05)", "",
             "Every race of Tensura and its addons and ours (%d), what it is, what it was drawn as at `%s`, whether that made sense, and what it is drawn as now. Written before the build and kept as the record; `tools/race_forms/cosmetics_plan.py` is the table it comes from and it writes `looks.json`." % (len(races), BASE), "",
             "**Verdicts:** OK (the drawing fits), weak (a recognisable family look that ignores what this race is: a colour, an element, a stage, a size), wrong (a look that contradicts the race). **Totals: %d OK, %d weak, %d wrong.**" % (counts["OK"], counts["weak"], counts["wrong"]), "",
             "## How a race is drawn", "",
             "- **mob**: a hidden copy of that creature drawn in the player's place (armour hidden, the item held at a fixed spot); `variant` is its NBT, `tint` multiplies its colours, `scale` resizes it. A list means: the first entity type that exists. A mob of another mod is used only when that mod is a sure dependency of the race's mod (Tensura for every addon, Minecraft for all); `mysticism:clay_golem` is listed with `minecraft:iron_golem` behind it.",
             "- **model**: a body of ours, made in Blockbench (`tools/art/blockbench/`), drawn the same way.",
             "- **player skin + pieces**: the player's own body and skin with parts of ours on it (horns, wings, tails, overlays, halo). `plain` is the player's body with nothing added (giants are enlarged by Tensura's own scale).",
             "- A race of a family that is `unchanged` (it already has one human-like body) shows its marks always (**worn**); other families show them in true form only (human form is the player).",
             "- If a mob or model cannot be built, the pieces of the family stand in; if there are none the player is drawn as themselves.", "",
             "## What changed in the family table", "",
             "Families were split where the race's body is not what its old family drew: `dragonkin` (Dragonoid, True Dragonoid, Corrupted Dragonkin: human-shaped), `serpentfolk` (Serpentfolk, Greater Serpentfolk, Naga), `frog` (the frog line), `insectar` (every `_insectar`, `_savant`, soul insect and the base Insect: a humanoid insect), `arachne`, `doll`, `warden`, `golem`, `automaton`, `treant`. Mindwitness moved to `beholder`, Phantom and the Majin Elemental Lord to `spirit`. Every moved family keeps the route (the way to the human-like form) of the family it left. Dims (hitbox) were added where the body drawn is not a player's size: dragon, phoenix, chimera, beholder, treant, golem, warden, frog, ant, wasp, centipede, beetle/mantis/scorpion and spider; they are guesses to be checked in a client. The race lists of every route were re-read: the routes stay as they were.", ""]
    names = {"ascension": "Ascension", "mysticism": "Mysticism", "stextras": "Slime Throne Extras", "supernaturalbloodlines": "Supernatural Bloodlines (ours)", "tensura": "Tensura",
             "tensura_kumodesu": "Kumodesu", "tensurahorizons": "Tensura Horizons"}
    for ns in sorted(rows):
        lines += ["## %s (%d)" % (names[ns], len(rows[ns])), "", "| Race | What it is | Drawn as today | Verdict | New look | Why |", "|---|---|---|---|---|---|"]
        for rid, nm, lore, old, v, new, why in rows[ns]:
            lines.append("| `%s` %s | %s | %s | %s | %s | %s |" % (rid, nm, lore.replace("|", "/"), old, v, new, why))
        lines.append("")
    lines += ["## Models and pieces made for this", "", "See `docs/parts/race_forms.md` (Cosmetics) for the list; sources are in `tools/art/blockbench/`, previews in `docs/art/race_forms/`.", ""]
    AUDIT.write_text("\n".join(lines), encoding="utf-8")
    print(counts)


def write_table(path):
    looks, fams, races = old_state()
    data_fams = {}
    rows = {}
    for f in sorted(DATA.glob("*.json")):
        d = json.loads(f.read_text(encoding="utf-8"))
        data_fams.update(d.get("families", {}))
        for r, fam in d.get("races", {}).items():
            rows[r] = fam
    new = json.loads(LOOKS.read_text(encoding="utf-8"))
    out = ["# All race forms (generated from data/supernaturalbloodlines/race_forms + assets looks.json)", "Total races: %d" % len(rows), ""]
    by_ns = {}
    for r, fam in sorted(rows.items()):
        ns = r.split(":")[0]
        fd = data_fams.get(fam, {})
        if fd.get("human") == "unchanged":
            w = new.get("worn", {}).get(r)
            drawn = "player skin + " + ", ".join(w) if w else "player skin (unchanged)"
        elif fd.get("renders_itself"):
            drawn = "nothing of ours (addon draws it)"
        else:
            lk = new.get(fam, {})
            e = lk.get("races", {}).get(r, {})
            if isinstance(e, str):
                e = {"creature": e}
            cre = e.get("creature") or (None if e.get("model") else lk.get("creature"))
            mod = e.get("model") or (None if e.get("creature") else lk.get("model"))
            pcs = e.get("pieces") if e.get("pieces") is not None else lk.get("pieces", [])
            bits = []
            if cre:
                bits.append("mob " + (" / ".join(cre) if isinstance(cre, list) else cre))
            elif mod:
                bits.append("model " + mod)
            elif e.get("plain") or lk.get("plain"):
                bits.append("player skin, enlarged")
            if pcs and not cre and not mod:
                bits.append("pieces " + "+".join(pcs))
            for k in ("variant", "tint", "scale"):
                if k in e:
                    bits.append("%s %s" % (k, e[k]))
            drawn = "; ".join(bits) or "NOTHING"
        by_ns.setdefault(ns, []).append("| %s | %s | %s |" % (r.split(":")[1], fam, drawn))
    for ns in sorted(by_ns):
        out += ["## %s (%d)" % (ns, len(by_ns[ns])), "", "| Race | Family | Drawn as |", "|---|---|---|"] + by_ns[ns] + [""]
    Path(path).write_text("\n".join(out), encoding="utf-8")
    print(len(rows), "races")


if __name__ == "__main__":
    cmd = sys.argv[1] if len(sys.argv) > 1 else "audit"
    if cmd == "audit":
        write_audit()
    elif cmd == "looks":
        write_looks()
    elif cmd == "table":
        write_table(sys.argv[2])
