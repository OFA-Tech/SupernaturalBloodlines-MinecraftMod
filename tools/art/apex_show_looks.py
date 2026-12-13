"""Writes the apex races' block of show_looks.json: the slots of the apex pieces (rf_specs_apex.js), each race's offer, its defaults and its colours.

The apex family keeps the player's body in one form (ours.json: "human": "unchanged"), so a race's defaults are its HUMAN form. A grey piece takes its colour from its
geometry's tint; "tints" gives a race its own colour for a shared grey piece (an alpha's brown ears, a void siphon's purple wings). Run from the repository root; rerunning it is safe.
"""
import json

PATH = "src/main/resources/assets/supernaturalbloodlines/race_forms/show_looks.json"

SLOTS = {
    "AURA": ["stake_bandolier", "stake_belt", "stake_holster", "blood_motes", "blood_mist", "blood_drops", "witch_runes", "witch_orbs", "witch_circle", "void_rift", "void_tears"],
    "SKIN": ["alpha_mane", "alpha_mane_ruff", "alpha_mane_pelt", "elder_collar", "elder_spires", "elder_mantle", "hunter_mark_full", "hunter_mark", "hunter_mark_spread"],
    "CLAWS": ["wolf_claws", "wolf_claws_long", "wolf_claws_rough", "hybrid_claws", "hybrid_claws_long", "hybrid_claws_hooked", "daylight_ring", "daylight_ring_left",
              "daylight_ring_signet"],
    "HEAD": ["moon_disc", "moon_ring", "moon_crescent", "tri_rings", "tri_crown", "tri_orbit"],
    "WINGS": ["void_tendrils"],
}
ON_TOP = {"tri_crown"}
# starred in the gallery and sorted first, never a default (owner 2026-12-12): the hunter's stake bandolier
STARRED = {"stake_bandolier"}

# face masks (apex_masks.json) whose slot, tint or glow this file sets; the builder's other masks keep their entries
# a show's own names for slots (lang key suffix studio.gallery.slot.<name>): the elder vampire's Claws slot holds its rings
LABELS = {"apex_elder_vampire": {"CLAWS": "hands"}, "apex_hunter": {"AURA": "gear"}}

FACE = {
    "vampire_eyes": {"slot": "EYES", "face": True, "tint": "#a01428"},
    "ashen_pallor": {"slot": "MARKS", "face": True, "tint": "#e8e4f0"},
    "hunter_brand": {"slot": "MARKS", "face": True, "tint": "#ff7a3a", "glow": True},
    "hunter_brand_line": {"slot": "MARKS", "face": True, "tint": "#ff7a3a", "glow": True},
    "hunter_brand_scar": {"slot": "MARKS", "face": True, "tint": "#ff7a3a", "glow": True},
}

BLOOD_EYES = ["crimson_eyes", "luminous_eyes_crimson", "violet_eyes"]
WOLF_EYES = ["gold_eyes", "wolf_eyes", "crimson_eyes"]
CLAWS_HYBRID = ["hybrid_claws", "hybrid_claws_long", "hybrid_claws_hooked"]

# per race: the show, its offer (canon pieces first in each slot), the HUMAN defaults and the colours of shared grey pieces
RACES = {
    "alpha_primeval": ("apex_alpha",
                       ["alpha_mane", "alpha_mane_ruff", "alpha_mane_pelt", "wolf_claws", "wolf_claws_long", "wolf_claws_rough", "beast_ears", "fox_ears", "ears_pointed",
                        "tail_wolf", "tail_fox", "tail_lizard", "wolf_eyes", "gold_eyes", "crimson_eyes", "claw_scars", "claw_scars_two", "claw_scars_brow"],
                       ["alpha_mane", "wolf_claws", "beast_ears", "tail_wolf", "wolf_eyes", "claw_scars"],
                       {"beast_ears": "#6b4a2e", "fox_ears": "#6b4a2e", "ears_pointed": "#6b4a2e", "tail_wolf": "#6b4a2e", "tail_fox": "#6b4a2e", "tail_lizard": "#6b4a2e",
                        "wolf_eyes": "#ffb030"}),
    "ancestral_witch": ("apex_witch",
                        ["witch_runes", "witch_orbs", "witch_circle", "halo", "crown", "moon_ring", "witch_eyes", "witch_eyes_ring", "witch_eyes_pupil", "sigil", "sigil_ring", "sigil_crown"],
                        ["witch_runes", "moon_ring", "witch_eyes", "sigil"],
                        {"halo": "#9a6aff", "crown": "#9a6aff", "moon_ring": "#9a6aff"}),
    "elder_vampire": ("apex_elder_vampire",
                      ["elder_collar", "elder_spires", "elder_mantle", "vampire_eyes", "crimson_eyes", "luminous_eyes_crimson", "ashen_pallor", "elder_lines",
                       "elder_lines_deep", "elder_lines_crow", "daylight_ring", "daylight_ring_left", "daylight_ring_signet"],
                      ["elder_collar", "vampire_eyes", "ashen_pallor", "daylight_ring"],
                      {}),
    "eternal_hunter": ("apex_hunter",
                       ["hunter_mark_full", "hunter_mark", "hunter_mark_spread", "hunter_brand", "hunter_brand_line", "hunter_brand_scar", "stake_bandolier", "stake_belt",
                        "stake_holster"],
                       ["hunter_mark_full", "hunter_brand"],
                       {}),
    "moonblood_hybrid": ("apex_moonblood",
                         ["moon_disc", "moon_ring", "moon_crescent", *CLAWS_HYBRID, *WOLF_EYES, "crescent_mark", "crescent_small", "crescent_double", "hybrid_veins",
                          "hybrid_veins_fork", "hybrid_veins_brow", "beast_ears", "fox_ears", "ears_pointed"],
                         ["moon_disc", "hybrid_claws", "gold_eyes", "crescent_mark"],
                         {"beast_ears": "#c8ccd8", "fox_ears": "#c8ccd8", "ears_pointed": "#c8ccd8", "wolf_eyes": "#bfd4ff"}),
    "primordial_hybrid": ("apex_primordial_hybrid",
                          ["alpha_mane_ruff", "alpha_mane", "elder_mantle", "blood_mist", "blood_motes", "blood_drops", "hybrid_claws_long", "hybrid_claws", "hybrid_claws_hooked",
                           *WOLF_EYES, "hybrid_veins", "hybrid_veins_fork", "hybrid_veins_brow", "blood_veins", "blood_veins_fine", "blood_veins_wide"],
                          ["alpha_mane_ruff", "blood_mist", "hybrid_claws_long", "gold_eyes", "hybrid_veins"],
                          {"alpha_mane_ruff": "#7a6660", "alpha_mane": "#7a6660", "elder_mantle": "#5a1424"}),
    "primordial_vampire": ("apex_primordial_vampire",
                           ["blood_motes", "blood_mist", "blood_drops", "crown", "halo", "moon_ring", "crimson_eyes", "luminous_eyes_crimson", "violet_eyes", "blood_veins",
                            "blood_veins_fine", "blood_veins_wide", "elder_mantle", "elder_collar", "elder_spires"],
                           ["blood_motes", "crown", "crimson_eyes", "blood_veins"],
                           {"halo": "#c02040", "moon_ring": "#c02040", "elder_mantle": "#5a1424", "elder_collar": "#5a1424", "elder_spires": "#5a1424"}),
    "tribrid_ascendant": ("apex_tribrid",
                          ["tri_rings", "tri_crown", "tri_orbit", "witch_orbs", "witch_runes", "blood_motes", "gold_eyes", "witch_eyes", "crimson_eyes", "tri_sigil",
                           "tri_sigil_open", "tri_sigil_brow", *CLAWS_HYBRID],
                          ["tri_rings", "witch_orbs", "gold_eyes", "tri_sigil"],
                          {"witch_orbs": "#e8d49a", "witch_runes": "#e8d49a", "blood_motes": "#e8d49a", "witch_eyes": "#e8d49a"}),
    "void_siphon": ("apex_void",
                    ["void_tendrils", "wings_leather", "wings_feathered", "void_rift", "void_tears", "witch_orbs", "void_eyes", "void_eyes_hollow", "void_eyes_slit",
                     "void_veins", "void_veins_spread", "void_veins_cheek"],
                    ["void_tendrils", "void_rift", "void_eyes", "void_veins"],
                    {"wings_leather": "#2a1a4a", "wings_feathered": "#2a1a4a", "witch_orbs": "#7a3aff"}),
}


def main():
    with open(PATH, encoding="utf-8") as f:
        data = json.load(f)
    pieces = data["pieces"]
    for slot, names in SLOTS.items():
        for n in names:
            entry = {"slot": slot}
            if n in ON_TOP:
                entry["onTop"] = True
            if n in STARRED:
                entry["starred"] = True
            pieces[n] = entry
    for n, entry in FACE.items():
        pieces[n] = entry
    for race, (show, offer, defaults, tints) in RACES.items():
        data["shows"][show] = offer
        entry = {"show": show, "defaults": {"HUMAN": {"set": defaults}}}
        if tints:
            entry["tints"] = tints
        data["races"]["supernaturalbloodlines:" + race] = entry
    data.setdefault("labels", {}).update(LABELS)
    with open(PATH, "w", encoding="utf-8", newline="\n") as f:
        f.write(json.dumps(data, indent=1, ensure_ascii=False) + "\n")


if __name__ == "__main__":
    main()
