# Race merge audit: duplicates, evolution lines, feasibility (2026-12-07)

Read-only research. Jars read with javap (race registries, race classes, mixin classes, tag JSON), the instance config folder, the repo, and the Tensura wiki (fandom MediaWiki API). Nothing was run in game; every claim below is bytecode, JSON, config or wiki text. Scripts and raw extraction are in `C:\Users\caiom\AppData\Local\Temp\opencode\rma\` (master.json holds the 458-race graph).

## 0. Numbers

| Mod | Races | Source of the evolution data |
|---|---|---|
| Tensura 2.0.1.5 | 68 | race classes `getNextEvolutions` / `getDefaultEvolution` / `getAwakeningEvolution` / `getHarvestFestivalEvolution` (+ mixins: 3 from Ascension [beastfolk, dragonewt, wight], 2 from Mysticism [greater/arch daemon -> dolls], 7 from Horizons [giant x3, native bridges x3, spirit bird]) |
| Ascension 3.1.0 | 69 | race classes |
| Mysticism 2.2.1 | 186 | race classes + `EvolutionHandler` / `AbilityHandler` events + `MixinGreaterDaemon`/`MixinArchDaemon` |
| Tensura Horizons 0.31 | 87 | 47 explicit classes + 5 stage enums (Wyvern 16 via the 47, Phoenix 9, Living 12, Wild 14, native bridges 5) + mixins |
| Tensura KumoDesu | 22 | race classes |
| Slime Throne Extras 2.1.4 | 13 | race classes |
| ours (ApexSpec) | 9 | none: 9 apex races with no evolution |
| Traddon 2.0.1 (outside the 454, in the mods folder) | 4 | race classes: shardling -> geode_golem -> prism_knight -> diamond_sovereign |
| **total** | **458** (454 + 4 traddon) | |

Races a player can pick at birth or random (effective pool = `config/tensura/reincarnation_config.toml` + Ascension/Horizons mixin additions): **44**.
- config (30): tensura:beastfolk, tensura:harpy, tensura:ogre, tensura:goblin, tensura:giant, tensura:orc, tensura:lizardman, tensura:merfolk, tensura:elf, tensura:human, tensura:dwarf, tensura:slime, tensura:ghoul, tensura:wight, tensura:lesser_daemon, mysticism:insect, mysticism:forgotten, mysticism:lesser_elemental, mysticism:lesser_angel, mysticism:phantom, mysticism:dragonoid, mysticism:sculk_worm, mysticism:direwolf, mysticism:attuned_wyrm, mysticism:restricted_human, tensura_kumodesu:small_lesser_taratect, stextras:kobold, stextras:mystic_fox, stextras:wispfolk, traddon:shardling
- Ascension mixin (7, switchable per race in `config/tensura/ascension-races.toml`): ascension:angel, ascension:frog, ascension:fledgling_bloodfiend, ascension:whisper_djinn, ascension:gazer, ascension:monkey, ascension:zombie
- Horizons mixin (7, no config switch found): tensurahorizons:chimeran, tensurahorizons:lesser_wyvern, tensurahorizons:lesser_phoenix, tensurahorizons:clay_golem, tensurahorizons:sproutling, tensurahorizons:serpentfolk, tensurahorizons:arachnid

**Result:** 13 duplicate groups, 85 races to merge (hide + redirect), of which 8 are birth picks; 6 races to re-parent (kept as variants); 14 evolution fixes. Confidence is marked per row (high / medium / low).

Merged per mod: mysticism 48, ascension 24, kumodesu 5, stextras 5, horizons 3.

## A. Duplicate groups

Rule used: canonical = Tensura's own race, else the addon whose line is fuller and whose names match the Tensura wiki. 'MERGE' = hide from every pool and evolution list and redirect to the target (the id stays registered, see C). 'RE-PARENT' = keep the race as a distinct variant but give it one clear parent.

### A1. Dragonewt = Dragonoid (human-shaped dragon races)

**Canonical:** `tensura: lizardman -> dragonewt -> true_dragonewt -> divine_dragon`

**Evidence:** Wiki Dragonewt: prev Lizardman, next True dragonewt / Soul dragon / Dragon majin (-> Divine dragon). Wiki Dragonoid: 'Milim Nava is the only one to ever exist', Special S, offspring of a True Dragon and a High human, a divine being. A Dragonoid as a birth pick (mysticism:dragonoid, a starter in reincarnation_config.toml) is the Dragonewt tier of the lore. mysticism:true_dragonoid (in the `divine` tag, EP floor 1.1M in tensura_rebalanced-evolution.toml) matches True dragonewt / Divine dragon; if the owner wants the single lore 'Dragonoid' keep only true_dragonoid as an unlisted unique and merge only `dragonoid`.

| Merge this | Display name | Birth pick? | Becomes | Confidence |
|---|---|---|---|---|
| `mysticism:dragonoid` | Dragonoid | birth pick (config) | `tensura:dragonewt` (Dragonewt) | high |
| `mysticism:true_dragonoid` | True Dragonoid | - | `tensura:true_dragonewt` (True Dragonewt) | medium |

| Keep but re-parent | Display name | New parent | Why |
|---|---|---|---|
| `ascension:corrupted_dragonkin` | Corrupted Dragonkin | `tensura:dragonewt` | Dragon majin branch: demon-corrupted dragonewt (already a mixin child of dragonewt) |
| `ascension:ender_dragonewt` | Ender Dragonewt | `tensura:dragonewt` | variant of Dragonewt (already a mixin child) |
| `ascension:void_dragonewt` | Void Dragonewt | `ascension:ender_dragonewt` | keep chain |
| `ascension:abyssal_dragonewt` | Abyssal Dragonewt | `ascension:void_dragonewt` | keep chain |

### A2. Dragon / Wyvern / Wyrm (four-legged dragons)

**Canonical:** `tensurahorizons: lesser_wyvern -> greater_wyvern -> dragon -> {sky, aspect, balanced} -> element/lord stages`

**Evidence:** Wiki Dragon: Lesser dragon (Basilisk, Wyvern) -> Medium dragon -> Archdragon -> Sub-species (Sky, Water) / Element (Earth, Fire, Ice, Wind) -> Dragon lord. The Horizons Wyvern tree (16 races) follows that ladder and has the data (can_glide tag, requirement classes). The Mysticism pyre/glacier wyrm lines (13 races, starter attuned_wyrm) are the same ladder with fire/ice flavour and a second set of names; the Ascension corrupted dragon line (5) is a dark branch of the same ladder.

| Merge this | Display name | Birth pick? | Becomes | Confidence |
|---|---|---|---|---|
| `mysticism:attuned_wyrm` | Attuned Wyrm | birth pick (config) | `tensurahorizons:lesser_wyvern` (Lesser Wyvern) | medium |
| `mysticism:lesser_pyre_wyrm` | Lesser Pyre Wyrm | - | `tensurahorizons:greater_wyvern` (Greater Wyvern) | medium |
| `mysticism:lesser_glacier_wyrm` | Lesser Glacier Wyrm | - | `tensurahorizons:greater_wyvern` (Greater Wyvern) | medium |
| `mysticism:greater_pyre_wyrm` | Greater Pyre Wyrm | - | `tensurahorizons:aspect_dragon` (Aspect Dragon) | medium |
| `mysticism:greater_glacier_wyrm` | Greater Glacier Wyrm | - | `tensurahorizons:aspect_dragon` (Aspect Dragon) | medium |
| `mysticism:scorchtail_salamander` | Scorchtail Salamander | - | `tensurahorizons:flame_dragon` (Flame Dragon) | medium |
| `mysticism:sunfire_lindwurm` | Sunfire Lindwurm | - | `tensurahorizons:flame_dragon` (Flame Dragon) | medium |
| `mysticism:scorchtalon_wyvern` | Scorchtalon Wyvern | - | `tensurahorizons:scorch_dragon` (Scorch Dragon) | medium |
| `mysticism:sundeity_loong` | Sundeity Loong | - | `tensurahorizons:scorch_dragon` (Scorch Dragon) | medium |
| `mysticism:frostcoil_sea_serpent` | Frostcoil Sea Serpent | - | `tensurahorizons:ice_dragon` (Ice Dragon) | low |
| `mysticism:rimefang_drake` | Rimefang Drake | - | `tensurahorizons:ice_dragon` (Ice Dragon) | medium |
| `mysticism:frostwrought_leviathan` | Frostwrought Leviathan | - | `tensurahorizons:frost_dragon` (Frost Dragon) | low |
| `mysticism:rimeblight_hydra` | Rimeblight Hydra | - | `tensurahorizons:frost_dragon` (Frost Dragon) | medium |

| Keep but re-parent | Display name | New parent | Why |
|---|---|---|---|
| `ascension:corrupted_dragon` | Corrupted Dragon | `tensurahorizons:dragon` | dark branch: keep, but hang it under Dragon (it hangs under corrupted_dragonkin today) |
| `ascension:cursed_dragon` | Cursed Dragon | `ascension:corrupted_dragon` | keep chain |
| `ascension:demonic_dragon` | Demonic Dragon | `ascension:cursed_dragon` | keep chain |
| `ascension:demon_dragon_god` | Demon Dragon God | `ascension:demonic_dragon` | keep chain |

### A3. Arachne / Spider (two different 'arachne', two spider lines)

**Canonical:** `tensura_kumodesu: small_lesser_taratect ... zana_horowa -> arachne (22 races)`

**Evidence:** Kumodesu is the fuller line (17 taratect races, own TaratectLayer renderer, eye_height attribute, `divine`/`spiritual` tags, 1.35M/2.5M EP floor for arachne). Horizons registers its own `tensurahorizons:arachne` (a middle stage: greater_arachnid -> arachne -> brood/silk sovereign) with the same display name 'Arachne' as `tensura_kumodesu:arachne` (a final stage). The Tensura wiki has no Arachne/Taratect page, only Black spider / Knight spider.

| Merge this | Display name | Birth pick? | Becomes | Confidence |
|---|---|---|---|---|
| `tensurahorizons:arachnid` | Arachnid | birth pick (+Horizons mixin) | `tensura_kumodesu:small_lesser_taratect` (Small Lesser Taratect) | high |
| `tensurahorizons:greater_arachnid` | Greater Arachnid | - | `tensura_kumodesu:taratect` (Taratect) | medium |
| `tensurahorizons:arachne` | Arachne | - | `tensura_kumodesu:arachne` (Arachne) | high |

| Keep but re-parent | Display name | New parent | Why |
|---|---|---|---|
| `tensurahorizons:brood_sovereign` | Brood Sovereign | `tensura_kumodesu:arachne` | post-arachne apex branch: keep as variants |
| `tensurahorizons:silk_sovereign` | Silk Sovereign | `tensura_kumodesu:arachne` | post-arachne apex branch |
| `tensurahorizons:eclipse_broodmother` | Eclipse Broodmother | `tensurahorizons:brood_sovereign` | keep chain |
| `tensurahorizons:fate_weaver` | Fate Weaver | `tensurahorizons:silk_sovereign` | keep chain |

### A4. Vampire (Tensura vs Ascension Bloodfiend vs ours)

**Canonical:** `tensura: ghoul -> vampire -> vampire_overcomer -> vampire_lord -> divine_vampire`

**Evidence:** Wiki Vampire -> Surmounter; Night stalker is the failed variant. Ascension's 5 bloodfiend ranks are the same ladder (fledgling = new, kindred, noble, elder, progenitor). Our race_mapper already maps bloodfiends to Vampirism levels (bloodfiend_level_floors), so the merge is mostly a rename. `supernaturalbloodlines:*` apex races are ours and stay.

| Merge this | Display name | Birth pick? | Becomes | Confidence |
|---|---|---|---|---|
| `ascension:fledgling_bloodfiend` | Fledgling Bloodfiend | birth pick (+Ascension mixin) | `tensura:ghoul` (Ghoul) | medium |
| `ascension:kindred_bloodfiend` | Kindred Bloodfiend | - | `tensura:vampire` (Vampire) | high |
| `ascension:blood_noble` | Blood Noble | - | `tensura:vampire_overcomer` (Vampire Overcomer) | medium |
| `ascension:elder_bloodfiend` | Elder Bloodfiend | - | `tensura:vampire_lord` (Vampire Lord) | medium |
| `ascension:progenitor_bloodfiend` | Progenitor Bloodfiend | - | `tensura:divine_vampire` (Divine Vampire) | medium |

### A5. Ogre / Kijin / Oni (Tensura vs Kumodesu)

**Canonical:** `tensura: ogre -> kijin / enlightened_ogre -> mystic_oni / wicked_oni -> spirit_oni / death_oni -> divine_oni / divine_fighter`

**Evidence:** Wiki: Hobgoblin/Goblina -> Ogre -> Kijin -> Oni / Wicked oni -> Soul oni -> Divine oni (Divine fighter under Wicked oni). The Kumodesu page says its ogre tree is HEAVILY WIP ('Ogre -> Ogre Shaman -> High Ogre -> Ogre General -> Ogre King -> Wrath Oni or Divine Fighter') and nothing links tensura:ogre to ogre_shaman, so the 5 Kumodesu ogres are unreachable and duplicate Kijin/Oni stages.

| Merge this | Display name | Birth pick? | Becomes | Confidence |
|---|---|---|---|---|
| `tensura_kumodesu:ogre_shaman` | Ogre Shaman | - | `tensura:ogre` (Ogre) | medium |
| `tensura_kumodesu:high_ogre` | High Ogre | - | `tensura:kijin` (Kijin) | medium |
| `tensura_kumodesu:ogre_general` | Ogre General | - | `tensura:mystic_oni` (Mystic Oni) | low |
| `tensura_kumodesu:ogre_king` | Ogre King | - | `tensura:wicked_oni` (Wicked Oni) | low |
| `tensura_kumodesu:wrath_oni` | Wrath Oni | - | `tensura:wicked_oni` (Wicked Oni) | low |

### A6. Wolves: redundant middle stage ('mystical X fang' etc.)

**Canonical:** `mysticism: direwolf -> X fang -> X spirit wolf (= wiki Soul wolf) -> divine_wolf`

**Evidence:** Wiki Direwolf -> Black/Blue/Green/Red fang, Tempest wolf -> Star wolf / Tempest star wolf -> Soul wolf / Divine wolf. Mysticism has 12 element branches x 3 stages (fang, mystical fang, spirit wolf); Mysticism's own awakening already jumps fang -> spirit wolf. The 11 middle stages (8 mystical fangs, nivalis frost wolf, amped guitar wolf, blazing scorch wolf) have no wiki entry and two display names are wrong in lang (mystical_blue_fang reads 'Mystical Black Fang'; gale_spirit_wolf and ocean_spirit_wolf read 'Magic Spirit Wolf').

| Merge this | Display name | Birth pick? | Becomes | Confidence |
|---|---|---|---|---|
| `mysticism:mystical_black_fang` | Mystical Black Fang | - | `mysticism:black_fang` (Black Fang) | low |
| `mysticism:mystical_blue_fang` | Mystical Black Fang | - | `mysticism:blue_fang` (Blue Fang) | low |
| `mysticism:mystical_brown_fang` | Mystical Brown Fang | - | `mysticism:brown_fang` (Brown Fang) | low |
| `mysticism:mystical_darkness_fang` | Mystical Darkness Fang | - | `mysticism:darkness_fang` (Darkness Fang) | low |
| `mysticism:mystical_green_fang` | Mystical Green Fang | - | `mysticism:green_fang` (Green Fang) | low |
| `mysticism:mystical_light_fang` | Mystical Light Fang | - | `mysticism:light_fang` (Light Fang) | low |
| `mysticism:mystical_purple_fang` | Mystical Purple Fang | - | `mysticism:purple_fang` (Purple Fang) | low |
| `mysticism:mystical_red_fang` | Mystical Red Fang | - | `mysticism:red_fang` (Red Fang) | low |
| `mysticism:nivalis_frost_wolf` | Nivalis Frost Wolf | - | `mysticism:frost_wolf` (Frost Wolf) | low |
| `mysticism:amped_guitar_wolf` | Amped Guitar Wolf | - | `mysticism:guitar_wolf` (Guitar Wolf) | low |
| `mysticism:blazing_scorch_wolf` | Blazing Scorch Wolf | - | `mysticism:scorch_wolf` (Scorch Wolf) | low |

### A7. Insects: Savant = Soul insect

**Canonical:** `mysticism: <base> -> <subtype> -> <subtype>_insectar -> <element>_soul_insect -> divine_<subtype>`

**Evidence:** Wiki Insectar: prev Insect, next Soul insect / Divine insect; 'Savant' does not exist. Every `*_savant` has the SAME description as its `*_soul_insect` ('... evolved the right way and became a spiritual life-form') and the same single child (divine_*), and both are listed as next of the insectar. 13 duplicate races; 72 insect races collapse to 59.

| Merge this | Display name | Birth pick? | Becomes | Confidence |
|---|---|---|---|---|
| `mysticism:fire_ant_savant` | Fire Ant Savant | - | `mysticism:flame_soul_insect` (Flame Soul Insect) | high |
| `mysticism:hardshell_ant_savant` | Hardshell Ant Savant | - | `mysticism:earth_soul_insect` (Earth Soul Insect) | high |
| `mysticism:stag_beetle_savant` | Stag Beetle Savant | - | `mysticism:fantasy_soul_insect` (Fantasy Soul Insect) | high |
| `mysticism:drone_beetle_savant` | Drone Beetle Savant | - | `mysticism:lightning_soul_insect` (Lightning Soul Insect) | high |
| `mysticism:blue_centipede_savant` | Blue Centipede Savant | - | `mysticism:water_soul_insect` (Water Soul Insect) | high |
| `mysticism:purple_centipede_savant` | Purple Centipede Savant | - | `mysticism:spatial_soul_insect` (Spatial Soul Insect) | high |
| `mysticism:yellow_centipede_savant` | Yellow Centipede Savant | - | `mysticism:paralysis_soul_insect` (Paralysis Soul Insect) | high |
| `mysticism:lixivant_mantis_savant` | Lixivant Mantis Savant | - | `mysticism:corrosion_soul_insect` (Corrosion Soul Insect) | high |
| `mysticism:preying_mantis_savant` | Preying Mantis Savant | - | `mysticism:steel_soul_insect` (Steel Soul Insect) | high |
| `mysticism:loxodrome_scorpion_savant` | Loxodrome Scorpion Savant | - | `mysticism:poison_soul_insect` (Poison Soul Insect) | high |
| `mysticism:singularity_scorpion_savant` | Singularity Scorpion Savant | - | `mysticism:gravity_soul_insect` (Gravity Soul Insect) | high |
| `mysticism:queen_wasp_savant` | Queen Wasp Savant | - | `mysticism:star_soul_insect` (Star Soul Insect) | high |
| `mysticism:army_wasp_savant` | Army Wasp Savant | - | `mysticism:wind_soul_insect` (Wind Soul Insect) | high |

### A8. Angels: Ascension angel line vs Mysticism angel line

**Canonical:** `mysticism: lesser_angel -> greater_angel -> arch_angel -> cherub -> seraph`

**Evidence:** Wiki Angel: ranks Power ... Throne, Cherub, Seraph; 'Archangel' appears only as a non-canon next. Ascension angel -> archangel -> seraphim -> (divine_angel -> cosmic_deity | fallen_angel -> chaotic_deity) is the same rank ladder with a divine top. Both starters are in the pool (mysticism:lesser_angel from config, ascension:angel injected by the addon).

| Merge this | Display name | Birth pick? | Becomes | Confidence |
|---|---|---|---|---|
| `ascension:angel` | Angel | birth pick (+Ascension mixin) | `mysticism:lesser_angel` (Lesser Angel) | high |
| `ascension:archangel` | Archangel | - | `mysticism:arch_angel` (Arch Angel) | high |
| `ascension:seraphim` | Seraphim | - | `mysticism:seraph` (Seraph) | high |
| `ascension:fallen_angel` | Fallen Angel | - | `mysticism:fallen` (Fallen) | high |

| Keep but re-parent | Display name | New parent | Why |
|---|---|---|---|
| `ascension:divine_angel` | Divine Angel | `mysticism:seraph` | divine tier above Seraph: keep |
| `ascension:cosmic_deity` | Cosmic Deity | `ascension:divine_angel` | keep chain |
| `ascension:chaotic_deity` | Chaotic Deity | `mysticism:fallen` | apex above Fallen: keep |

### A9. Fallen angels: Mysticism has two parallel fallen lines

**Canonical:** `mysticism: lesser_fallen -> greater_fallen -> arch_fallen -> fallen_lord -> fallen`

**Evidence:** Wiki Fallen: Seraphim corrupted by magicules; a corrupted lower angel is a Phantom (mysticism:phantom ladder is wiki-correct). Mysticism's EvolutionHandler (event, not a race list) maps each angel rank to a phantom-ladder race AND to a `fallen_*_angel` race ('retain the light'); a third ladder `lesser_fallen`..`fallen` ('abandon the light') has no list edge at all (all of its races are roots). The first fallen line duplicates the second rank for rank.

| Merge this | Display name | Birth pick? | Becomes | Confidence |
|---|---|---|---|---|
| `mysticism:fallen_lesser_angel` | Fallen Lesser Angel | - | `mysticism:lesser_fallen` (Lesser Fallen) | medium |
| `mysticism:fallen_greater_angel` | Fallen Greater Angel | - | `mysticism:greater_fallen` (Greater Fallen) | medium |
| `mysticism:fallen_arch_angel` | Fallen Arch Angel | - | `mysticism:arch_fallen` (Arch Fallen) | medium |
| `mysticism:fallen_cherub` | Fallen SoulAberration | - | `mysticism:fallen_lord` (Fallen Lord) | medium |
| `mysticism:fallen_seraph` | Fallen ReaperAberration | - | `mysticism:fallen` (Fallen) | high |

### A10. Elementals / Spirits: Mysticism elemental vs Ascension djinn vs Slime Throne Extras wisp

**Canonical:** `mysticism: lesser_elemental -> medium_elemental -> greater_elemental -> elemental_lord (-> majin_lord) -> divine_elemental`

**Evidence:** Wiki Elemental: Lesser -> Medium -> Greater (Ifrit, Sylphide, Undine, War Gnome...) -> Elemental lord; the wiki has no 'djinn' or 'wisp'. Three addons each ship a spirit ladder with a 'spawn_as_spiritual' starter (lesser_elemental, wispfolk, whisper_djinn), 21 races for one lore line. Wisp is wind-only (stextras `wind_max_evos` tag) and carries prestige quest data, so merging it needs the prestige JSON for stextras:divine_wisp re-keyed; djinn tiers are 10 vs 5, so the tier map is lossy.

| Merge this | Display name | Birth pick? | Becomes | Confidence |
|---|---|---|---|---|
| `ascension:whisper_djinn` | Whisper Djinn | birth pick (+Ascension mixin) | `mysticism:lesser_elemental` (Lesser Elemental) | medium |
| `ascension:trickster_djinn` | Trickster Djinn | - | `mysticism:medium_elemental` (Medium Elemental) | low |
| `ascension:phantom_djinn` | Phantom Djinn | - | `mysticism:medium_elemental` (Medium Elemental) | low |
| `ascension:royal_djinn` | Royal Djinn | - | `mysticism:greater_elemental` (Greater Elemental) | low |
| `ascension:wishbound_djinn` | Wishbound Djinn | - | `mysticism:greater_elemental` (Greater Elemental) | low |
| `ascension:primordial_djinn` | Primordial Djinn | - | `mysticism:elemental_lord` (Elemental Lord) | low |
| `ascension:ascended_djinn` | Ascended Djinn | - | `mysticism:elemental_lord` (Elemental Lord) | low |
| `ascension:sovereign_djinn` | Sovereign Djinn | - | `mysticism:elemental_lord` (Elemental Lord) | low |
| `ascension:infinite_djinn` | Infinite Djinn | - | `mysticism:divine_majin_elemental` (Divine Majin Elemental) | low |
| `ascension:omniversal_djinn` | Omniversal Djinn | - | `mysticism:divine_elemental` (Divine Elemental) | low |
| `stextras:wispfolk` | Wispfolk | birth pick (config) | `mysticism:lesser_elemental` (Lesser Elemental) | medium |
| `stextras:gale_wisp` | Gale Wisp | - | `mysticism:medium_elemental` (Medium Elemental) | medium |
| `stextras:zephyr_wisp` | Zephyr Wisp | - | `mysticism:greater_elemental` (Greater Elemental) | medium |
| `stextras:divine_wisp` | Divine Wisp | - | `mysticism:divine_elemental` (Divine Elemental) | medium |

### A11. Fox: Ascension kitsune vs Slime Throne Extras mystic fox

**Canonical:** `stextras: mystic_fox -> ninetail -> divine_fox (+ soul_beast side branch)`

**Evidence:** Wiki: Mystic fox -> Ninehead -> Ninetail -> Divine fox; Soul beast is the elemental-soul variant of Ninehead/Lycanthrope. STExtras uses the wiki names; Ascension's 3/6/9-tail ladder is the same line with different names, entered by a mixin on Beastfolk (Beastfolk -> kitsune, awakening and next).

| Merge this | Display name | Birth pick? | Becomes | Confidence |
|---|---|---|---|---|
| `ascension:kitsune` | Kitsune | - | `stextras:mystic_fox` (Mystic Fox) | high |
| `ascension:three_tail_fox` | 3 Tailed Fox | - | `stextras:mystic_fox` (Mystic Fox) | medium |
| `ascension:six_tail_fox` | 6 Tailed Fox | - | `stextras:mystic_fox` (Mystic Fox) | medium |
| `ascension:nine_tail_fox` | 9 Tailed Fox | - | `stextras:ninetail` (Ninetail) | high |
| `ascension:divine_kitsune` | Divine Kitsune | - | `stextras:divine_fox` (Divine Fox) | high |

### A12. Soul beast: tensura:spirit_beast = stextras:soul_beast

**Canonical:** `tensura: beastfolk -> beast_lord -> spirit_beast -> divine_beast`

**Evidence:** Wiki Soul beast: 'elemental soul variants of lycanthropes and mystic foxes' (prev Lycanthrope; Ninehead). Tensura's spirit_beast is the Beastfolk soul tier; STExtras' soul_beast is the same page placed between mystic_fox and ninetail (wrong order: the wiki puts Ninetail after Ninehead and Soul beast beside it).

| Merge this | Display name | Birth pick? | Becomes | Confidence |
|---|---|---|---|---|
| `stextras:soul_beast` | Soul Beast | - | `tensura:spirit_beast` (Spirit Beast) | medium |

### A13. Human saint ladder: Mysticism restricted human vs Tensura human

**Canonical:** `tensura: human -> enlightened_human -> human_saint -> divine_human`

**Evidence:** restricted_human -> restricted_saint -> bound_enlightenment -> heavenly_restriction is the Human ladder (Enlightened, Saint, Divine human) with Jujutsu-Kaisen flavour; heavenly_restriction is in the `divine` tag. Medium-low confidence: the line also carries its own mechanic (heavenly restriction), so the owner may prefer to keep it as one variant race instead of merging.

| Merge this | Display name | Birth pick? | Becomes | Confidence |
|---|---|---|---|---|
| `mysticism:restricted_human` | Restricted Human | birth pick (config) | `tensura:human` (Human) | low |
| `mysticism:restricted_saint` | Restricted Saint | - | `tensura:human_saint` (Human Saint) | low |
| `mysticism:bound_enlightenment` | Bound Enlightenment | - | `tensura:enlightened_human` (Enlightened Human) | low |
| `mysticism:heavenly_restriction` | Heavenly Restriction | - | `tensura:divine_human` (Divine Human) | low |

### Not duplicates (checked, keep separate)

- Mysticism dolls (6) vs Horizons golems/automata/colossi (7+2) vs Traddon lithoids (4): three different Tensura entries (Doll, Golem/Colossus, none). Only `greater_doll` is an addon-original stage (B8).
- Horizons chimera tree (29 + 4 endings): wiki Chimera, no other addon has one. Horizons phoenix (9): no wiki entry, no duplicate.
- Ascension frog (7), monkey (6), beholder (6), undead/lich/dullahan/mariner (14), STExtras kobold (5): addon-original or crossover, nothing else covers them. Ascension `zombie`/`undead_skeleton` have no counterpart race (Tensura skeleton/zombie are mobs only).
- Mysticism sculk/warden (13), Forgotten/Ascended (8), Kumodesu taratect (17): unique to their addon.
- Within Tensura: `enlightened_ogre` and `kijin` have identical child lists (both between ogre and oni; wiki Kijin is the real ogre evolution, 'Enlightened' is a generic wiki term). Left alone: it is Tensura's own design and the harvest-festival path uses kijin.
- Same display name, different race: `arachne` x2 (A3), `Magic Spirit Wolf` x3 (magic/ocean/gale spirit wolf), `Mystical Black Fang` x2 (mystical_black_fang and mystical_blue_fang). Fixable with a lang override in our resource pack without touching the jars (A3/A6 remove most of them anyway).

## B. Evolution fixes

| # | Topic | Corrected chain | Evidence |
|---|---|---|---|
| B1 | Dragonewt line | tensura:lizardman -> dragonewt -> true_dragonewt -> divine_dragon; Dragon-majin branch ascension:ender_dragonewt -> void -> abyssal and corrupted_dragonkin; remove mysticism:dragonoid from the pool | Wiki Lizardman/Dragonewt/True dragonewt/Divine dragon/Dragon majin infoboxes. Today a player can pick Dragonoid (a Special S unique) at birth. |
| B2 | Kumodesu ogre line is unreachable | tensura:ogre -> kijin/enlightened_ogre -> mystic_oni / wicked_oni -> spirit_oni / death_oni -> divine_oni / divine_fighter (merge ogre_shaman..wrath_oni into it) | Nothing registers an edge from tensura:ogre to kumodesu:ogre_shaman (checked: the only class references to OGRE_SHAMAN are the race classes and the registry); the Kumodesu CurseForge page says ogres are 'NOT YET PRESENT'. ogre_king also lists tensura:divine_fighter as a child, a cross-mod edge into a Tensura line. |
| B3 | Mysticism awakening targets point into other lines | fire_ant awakening -> earth_soul_insect (should be flame_soul_insect); drone_beetle -> fantasy_soul_insect (should be lightning_soul_insect); army_wasp -> star_soul_insect (should be wind_soul_insect); scorch_wolf and blazing_scorch_wolf -> storm_spirit_wolf (should be molten_spirit_wolf); lesser_pyre_wyrm and greater_pyre_wyrm -> frostcoil_sea_serpent (an ice race, should be scorchtalon_wyvern / sundeity_loong); majin_lord -> elemental_lord (should stay in the majin branch: divine_majin_elemental) | Found by comparing each race's getAwakeningEvolution with its own descendants (bytecode of the race classes). 9 races; copy-paste errors. |
| B4 | Fallen / Phantom triple branch | angel ranks -> phantom ladder only for lesser..cherub; Fallen only at Seraph; collapse fallen_*_angel into lesser_fallen..fallen | Wiki Angel: 'When corrupted by magicules, an angel ... becomes known as a phantom'; Fallen = Seraphim corrupted. Mysticism EvolutionHandler maps each rank to phantom, fallen_*_angel and *_fallen. |
| B5 | Tengu is under angels | tensura:beastfolk -> mysticism:tengu -> tengu_saint -> divine_tengu | Wiki Tengu/Okami: beastfolk subspecies. Mysticism TenguRace extends GreaterAngelRace and EvolutionHandler gives it to greater/arch angels only by event; DivineTenguRace declares previous = cherub but TenguSaint is the parent. |
| B6 | Stextras fox order | mystic_fox -> ninetail -> divine_fox, with soul_beast as a side branch (-> tensura:spirit_beast) | Wiki Ninetail prev Ninehead (a Mystic fox subspecies); Soul beast prev Lycanthrope / Ninehead. STExtras makes soul_beast the only step between mystic_fox and ninetail. |
| B7 | Insect base race has no evolution | insect -> (one of ant, beetle, centipede, mantis, scorpion, wasp) by random on SET_RACE (AbilityHandler.random) -> subtype -> insectar -> soul insect -> divine | mysticism:insect has no getNextEvolutions; AbilityHandler picks a random base race when INSECT is set. The six base races (ant..wasp) have no incoming edge and cannot be reached by evolution. |
| B8 | Mysticism dolls hang on mixins | tensura:greater_daemon -> mysticism:greater_doll -> arch_doll -> chaos_doll -> chaos_metalloid (and daemon_doll -> devil_doll) | Edges come from mixins MixinGreaterDaemon / MixinArchDaemon (addEvolution) and Possession; wiki says Greater daemon -> Arch doll directly, so greater_doll is an addon-original extra stage. |
| B9 | Giant line (Horizons mixins) | tensura:giant -> greater_giant -> ancient_giant -> titan -> divine_giant | Horizons GiantRaceMixin / AncientGiantRaceMixin / DivineGiantRaceMixin redirect the three Tensura giants; tensura:divine_giant and ancient_giant still declare the old previous race. Consistent after the mixins, but any other mod reading getPreviousEvolutions of Tensura's races sees the old values. |
| B10 | Native-race bridges (Horizons) | elf_saint -> ascendant_elf -> divine_elf; dwarf_saint -> runeforged_dwarf -> divine_dwarf; merfolk_saint -> tide_sovereign -> divine_fish; harpy_queen -> harpy_empress -> spirit_bird; slime -> greater_slime -> {demon_slime, metal_slime} | Horizons NativeRaceNext/Awakening/PreviousBridgeMixin. Stextras prestige quests (data/stextras/st_quests/race_prestige) and the `divine` tag still key on the Tensura end races, so these four 'extra' stages are the only ones with no lore entry. |
| B11 | Two lines to the same lore end | divine_oni <- spirit_oni, death_oni, hobgoblin_saint; divine_wolf <- 12 spirit wolves; divine_fox / divine_kitsune; divine_vampire / progenitor_bloodfiend; divine_elemental / omniversal_djinn / divine_wisp | tensura:hobgoblin_saint -> divine_oni skips Ogre/Oni entirely (wiki: Divine oni prev Oni). Pick one parent chain per lore end after merging A5, A10, A11. |
| B12 | Inherited harvest-festival leak | after the merge, make getHarvestFestivalEvolution of late stages return nothing | Mysticism wolf/insect stage classes inherit getHarvestFestivalEvolution from the base class (e.g. divine_wolf -> black_fang, spirit wolves -> mystical fang); Tensura's vampire_overcomer/lord/divine_vampire -> vampire and spirit_skeleton -> wight_king. Not verified in game; harmless only if Harvest Festival checks the current stage first. |
| B13 | Ascension entry points are mixins | beastfolk -> kitsune; dragonewt -> ender_dragonewt, corrupted_dragonkin; wight -> cursed_mariner, zombie | MixinBeastfolkRace, MixinDragonewtRace, MixinWightRace. They add children to Tensura races; the zombie -> skeleton -> lich/dullahan lines and the mariner line are otherwise only reachable by the addon-injected zombie starter. |
| B14 | Tensura has no Direwolf line | direwolf (mysticism) stands in for Direwolf -> Tempest wolf -> Star wolf -> Tempest star wolf -> Soul/Divine wolf | Wiki Direwolf infobox. Mysticism's star_wolf / tempest_star_wolf are the wiki's Tempest/Star wolf; keep those as the canonical top, treat the other 9 element branches as variants. |

### Corrected chains per family (after the merges of A)

```
Slime      slime -> [greater_slime] -> metal_slime | demon_slime -> god_slime
Goblin     goblin -> hobgoblin -> enlightened_hobgoblin -> hobgoblin_saint        (hobgoblin -> ogre; drop hobgoblin_saint -> divine_oni)
Ogre/Oni   ogre -> kijin | enlightened_ogre -> mystic_oni | wicked_oni -> spirit_oni | death_oni -> divine_oni | divine_fighter   (+ Kumodesu ogres folded in, A5)
Orc        orc -> high_orc -> orc_lord -> orc_disaster ; high_orc -> spirit_boar -> divine_boar
Lizard     lizardman -> dragonewt -> true_dragonewt -> divine_dragon ; dragonewt -> (ender | corrupted_dragonkin) -> void -> abyssal -> chaos_dragon   (no Dragonoid at birth, A1)
Dragon     lesser_wyvern -> greater_wyvern -> dragon -> sky|aspect|balanced -> ... (Horizons ladder; Mysticism wyrms folded in, A2)
Spider     small_lesser_taratect -> ... -> zana_horowa -> arachne -> brood|silk sovereign -> eclipse_broodmother|fate_weaver   (A3)
Wolf       direwolf -> X fang -> X spirit wolf -> divine_wolf ; star_wolf -> tempest_star_wolf -> storm_spirit_wolf -> divine_wolf   (A6)
Beastfolk  beastfolk -> beast_lord -> spirit_beast (= soul_beast) -> divine_beast ; harpy -> harpy_queen -> [harpy_empress] -> spirit_bird -> divine_bird ; + tengu line (B5)
Fox        mystic_fox -> ninetail -> divine_fox ; soul_beast = spirit_beast side branch   (A11, A12)
Insect     insect -> (base) -> subtype -> insectar -> soul insect -> divine   (no savant, A7)
Spirit     lesser_elemental -> medium -> greater -> elemental_lord (-> majin_lord) -> divine_elemental   (wisp + djinn folded in, A10)
Angel      lesser_angel -> greater -> arch -> cherub -> seraph -> divine_angel -> cosmic_deity ; seraph -> fallen -> chaotic_deity ;
           corrupted ranks: phantom -> field_officer -> general -> staff_officer -> mystic_angel   (A8, A9, B4)
Daemon     lesser_daemon -> greater_daemon -> arch_daemon -> daemon_lord -> devil_lord ; greater_daemon -> greater_doll -> arch_doll -> chaos_doll -> chaos_metalloid | daemon_doll -> devil_doll
Vampire    ghoul -> vampire -> vampire_overcomer -> vampire_lord -> divine_vampire   (bloodfiends folded in, A4)
Human      human -> enlightened_human -> human_saint -> [restricted ladder folded in, A13] -> divine_human ; same for elf, dwarf, merfolk (+ Horizons bridge stages)
Giant      giant -> greater_giant -> ancient_giant -> titan -> divine_giant
```

## C. Feasibility without patching the addons

**Verdict:** the pool, the merge redirect and the player migration are possible with config + ManasCore events (no mixin). Changing the evolution graph needs a hook, and we already own one (`RaceInstanceMixin` on `ManasRaceInstance.getNextEvolutions`, our code, not an addon's). Two things need an additional mixin of ours: hiding the Horizons birth races from the menu, and filtering `getDefaultEvolution` / `getAwakeningEvolution`. Registry ids cannot be removed or aliased, so a 'merge' is always hide + redirect.

### C1. Who can pick what (birth / random / Aspectual reincarnation)

| Control | Path / key | Needs mixin? |
|---|---|---|
| Tensura pools | `config/tensura/reincarnation_config.toml` `[Races]`: `startingRaces`, `randomRaces`, `reincarnationRaces`, `reincarnationRandomRaces`, `reincarnationRacesMastered`, `reincarnationRandomRacesMastered`. Read by static `ReincarnationMenu.getRacePool()` / `getRandomRacePool()`. | no |
| Ascension base races (angel, frog, monkey, whisper_djinn, fledgling_bloodfiend, gazer, zombie) | appended by `MixinReincarnationMenu` to `getRacePool` / `getRandomRacePool` when `[Races.<Line>.<race>] enabled = true` in `config/tensura/ascension-races.toml`. `enabled=false` on a BASE race removes it. On evolved races the flag is documented as 'currently cosmetic'. | no |
| Horizons (lesser_wyvern, chimeran, lesser_phoenix, clay_golem, sproutling, serpentfolk, arachnid) | `ReincarnationMenuMixin.tensurahorizons$prepareRacePools` adds them to all six lists. No Horizons config file exists in the instance and no flag was found in the bytecode. | **yes** (ours, @Inject RETURN on `getRacePool`/`getRandomRacePool`), or veto in SET_RACE after the pick |
| Our choice at pick | `RaceEvents.SET_RACE` listener: veto (Changeable<Boolean>) + message, then redirect. Already used in this repo: `RaceMapperListener`, `FactionRaceRules`, `VampireSync`, `HunterLeftOnPick` (+ `RaceSettled.after` to act one tick later); Mysticism does the same for `insect` (random base race). | no |
| STExtras | `ReincarnationMenuMixin` only touches setRace/skill locks; pool entries come from the config (`stextras:kobold`, `wispfolk`, `mystic_fox` are in `startingRaces`). | no |

### C2. Evolution graph

- There is **no data-driven evolution list** (no JSON/tag/datapack describes next/previous races). Everything is Java: `ManasRace.getNextEvolutions / getPreviousEvolutions / getDefaultEvolution`, Tensura's `getAwakeningEvolution / getHarvestFestivalEvolution / getEvolutionRequirements`, plus the addon mixins listed in section 0 and Mysticism's `EvolutionHandler` / `AbilityHandler` events.
- Data and config that DO exist: tag JSON `data/<ns>/tags/manascore_race/races/*.json` (tensura: beastfolk, can_breath_water, can_glide, cold_blooded, daemon, divine, has_creative_flight, human_like [only human, dwarf, elf, merfolk, beastfolk], limited_ep_in_central, necromancer, need_moist, no_blood, slime, spawn_as_spiritual, spiritual, unable_to_heal_with_food, undead; extended by ascension, mysticism, horizons, kumodesu, stextras). A datapack of ours can add merged/kept races to them with `replace:false`. Tags describe traits, they do not control pools or evolution. Kumodesu ships its tags a second time under the wrong path `data/minecraft/tensura/tags/...` (ignored).
- EP floors per evolution: `config/tensura_rebalanced/` + `tensura_rebalanced-evolution.toml` `minimums = ["race=aura,magicules"]` (already lists ascension, kumodesu:arachne, mysticism true_dragonoid, stextras ninetail/gale_wisp, and `trnightmare:*` for a mod that is not installed); Ascension per-race EP gates in `ascension-races.toml`; Mysticism `config/mysticism/race/**`; Kumodesu `config/tensura_kumodesu/race/*.toml`; STExtras `config/stextras/race/*.toml`; Traddon `config/traddon/race/shardling_config.toml`. These tune numbers, not the graph.
- STExtras prestige quests are datapack data and key by race id: `data/stextras/st_quests/race_prestige/<ns>_<race>.json` (stextras divine_fox, divine_kobold, divine_wisp + 15 tensura divine races). A merge of A10/A11 has to move those keys.
- Hooks we can use without patching the addons: (1) `RaceEvents.SET_RACE` (veto + redirect, fires for picks, evolutions and commands); (2) our `RaceInstanceMixin` on `ManasRaceInstance.getNextEvolutions` (RETURN, `require = 0`, guarded by `SpeciesTensuraMixinPlugin`), extendable to filter hidden races and swap in the canonical race; (3) Tensura admin commands `RaceCommand`, `ForceEvoCommand`, `AwakeningCommand` for tests.
- `Races.evolveRace(ManasRace)` goes straight to `setRace` (bytecode of ManasCore 4.0.0.2 `Races`), without checking `getNextEvolutions`; the list only shapes the UI and the client packet. Whether the server handler `RequestRaceEvolutionPacket` validates against the list was NOT checked: if it does not, hiding a race in `getNextEvolutions` is not enough and the SET_RACE veto is the real gate.
- What a plain data/config route cannot do: remove or alias a registered race id, change an addon's `getDefaultEvolution` / `getAwakeningEvolution` result (Tensura's `RaceHelper.evolveRace(entity)` uses the default one), remove an edge that an addon mixin added to a Tensura race, or drop the Horizons birth additions.

### C3. Players already on a merged race

- The merged ids must stay registered (saves store the race id; the registry cannot drop them without a mixin). They become hidden aliases.
- Migration: the repo already has a login mapping pattern (`RaceMapSync` / `RaceMapperConfig.race_map_login`). A second pass at login + on SET_RACE can call `RaceAPI.getRaceFrom(player).setRace(canonical, ...)`. NOT verified: what `setRace(ManasRaceInstance, boolean, boolean, message)` does with the old instance data (NBT `tag`, learned intrinsic skills, EP/magicule base from `resetExistenceData`, spiritual flags), so a test with an EP-heavy character is needed before shipping.
- Our own keyed data must be extended, not replaced: `data/supernaturalbloodlines/race_forms/<ns>.json` (id -> family), `looks.json`, `race_mapper` keys (`bloodfiend_level_floors`, wolf/beastfolk maps), `FactionRaceRules`, `VampireSync`. Cosmetics already resolve all 454 ids, so aliases keep working.

### C4. Short list of what needs a mixin of ours

1. Remove the 7 Horizons birth races from the menu pools (or accept redirect-on-pick).
2. Filter `getDefaultEvolution` and `getAwakeningEvolution` (we hook only `getNextEvolutions` today).
3. Remove edges that addons add to Tensura's races (beastfolk -> kitsune, dragonewt -> ender/corrupted, wight -> mariner/zombie, giant -> greater_giant, slime -> greater_slime, elf/dwarf/merfolk saint and harpy_queen bridges, greater/arch daemon -> dolls): the existing `getNextEvolutions` hook can do the list part.

## D. Every race (458), by family

Columns: id, display name, cosmetic family (our `race_forms`), effective evolution `from -> to` (ordinary + default edges after the addon mixins; `aw:` = awakening shortcut that is not an ordinary child), birth pick, lore entry on the Tensura wiki, recommendation. Lore kind: canon = same name/page; adapted = maps to a wiki entry with a different name or an extra stage; crossover = other franchise; invented = addon original. `from` is the computed reverse of all `to` lists, so races reached only by an event or mixin that is not a list show `-`.

### 01 Slime (5)

| Mod | Id | Name | Family | From -> To | Birth pick | Lore (kind) | Action |
|---|---|---|---|---|---|---|---|
| tensura | `slime` | Slime | slime | - -> tensurahorizons:greater_slime | birth pick (config) | Slime (canon) | keep |
| tensura | `metal_slime` | Metal Slime | slime | tensurahorizons:greater_slime -> demon_slime | - | none (Tensura-mod original) (invented) | keep |
| tensura | `demon_slime` | Demon Slime | slime | metal_slime, tensurahorizons:greater_slime -> god_slime | - | Demon slime (canon) | keep |
| tensura | `god_slime` | God Slime | slime | demon_slime -> - | - | Ultimate slime (True Dragon line) / divine slime (adapted) | keep |
| horizons | `greater_slime` | Greater Slime | slime | tensura:slime -> tensura:demon_slime, tensura:metal_slime | - | Slime (extra stage) (invented) | keep |

### 02 Goblin / Hobgoblin (4)

| Mod | Id | Name | Family | From -> To | Birth pick | Lore (kind) | Action |
|---|---|---|---|---|---|---|---|
| tensura | `goblin` | Goblin | goblin | - -> hobgoblin (aw: hobgoblin_saint) | birth pick (config) | Goblin (canon) | keep |
| tensura | `hobgoblin` | Hobgoblin | evolved | goblin -> enlightened_hobgoblin, ogre (aw: hobgoblin_saint) | Aspectual reincarnation (mastered) only | Hobgoblin (canon) | keep |
| tensura | `enlightened_hobgoblin` | Enlightened Hobgoblin | evolved | hobgoblin -> hobgoblin_saint | - | Enlightened (generic step) (adapted) | keep |
| tensura | `hobgoblin_saint` | Hobgoblin Saint | evolved | enlightened_hobgoblin -> divine_oni | - | Saint (generic step) (adapted) | fix B11 (-> divine_oni skips Oni) |

### 03 Ogre / Kijin / Oni (14)

| Mod | Id | Name | Family | From -> To | Birth pick | Lore (kind) | Action |
|---|---|---|---|---|---|---|---|
| tensura | `ogre` | Ogre | ogre | hobgoblin -> enlightened_ogre, kijin (aw: spirit_oni) | birth pick (config) | Ogre (canon) | canonical target of A5 |
| tensura | `kijin` | Kijin | evolved | ogre -> mystic_oni, wicked_oni (aw: spirit_oni) | - | Kijin (canon) | canonical target of A5 |
| tensura | `enlightened_ogre` | Enlightened Ogre | evolved | ogre -> mystic_oni, wicked_oni (aw: spirit_oni) | - | Enlightened (generic step) of Ogre (adapted) | keep |
| tensura | `mystic_oni` | Mystic Oni | evolved | enlightened_ogre, kijin -> spirit_oni | - | Oni (canon) | canonical target of A5 |
| tensura | `wicked_oni` | Wicked Oni | evolved | enlightened_ogre, kijin -> death_oni (aw: spirit_oni) | - | Wicked oni (canon) | canonical target of A5 |
| tensura | `spirit_oni` | Spirit Oni | evolved | mystic_oni -> divine_oni | - | Soul oni (canon) | keep |
| tensura | `death_oni` | Death Oni | evolved | wicked_oni -> divine_oni, divine_fighter | - | Death oni (canon) | keep |
| tensura | `divine_oni` | Divine Oni | evolved | death_oni, hobgoblin_saint, spirit_oni -> - | - | Divine oni (canon) | keep |
| tensura | `divine_fighter` | Divine Fighter | human_like | death_oni, tensura_kumodesu:ogre_king -> - | - | Divine fighter (under Divine oni) (canon) | keep |
| kumodesu | `ogre_shaman` | Ogre Shaman | ogre | - -> high_ogre (aw: ogre_king) | - | Ogre line of Kumo desu ga (PV1 tree); Tensura equivalent Ogre/Kijin/Oni (crossover) | MERGE -> tensura:ogre [medium, A5] |
| kumodesu | `high_ogre` | High Ogre | ogre | ogre_shaman -> ogre_general (aw: ogre_king) | - | Ogre line of Kumo desu ga (PV1 tree); Tensura equivalent Ogre/Kijin/Oni (crossover) | MERGE -> tensura:kijin [medium, A5] |
| kumodesu | `ogre_general` | Ogre General | ogre | high_ogre -> ogre_king | - | Ogre line of Kumo desu ga (PV1 tree); Tensura equivalent Ogre/Kijin/Oni (crossover) | MERGE -> tensura:mystic_oni [low, A5] |
| kumodesu | `ogre_king` | Ogre King | ogre | ogre_general -> wrath_oni, tensura:divine_fighter | - | Ogre line of Kumo desu ga (PV1 tree); Tensura equivalent Ogre/Kijin/Oni (crossover) | MERGE -> tensura:wicked_oni [low, A5] |
| kumodesu | `wrath_oni` | Wrath Oni | ogre | ogre_king -> - | - | Ogre line of Kumo desu ga (PV1 tree); Tensura equivalent Ogre/Kijin/Oni (crossover) | MERGE -> tensura:wicked_oni [low, A5] |

### 04 Orc (6)

| Mod | Id | Name | Family | From -> To | Birth pick | Lore (kind) | Action |
|---|---|---|---|---|---|---|---|
| tensura | `orc` | Orc | orc | - -> high_orc (aw: spirit_boar) | birth pick (config) | Orc (canon) | keep |
| tensura | `high_orc` | High Orc | orc | orc -> spirit_boar, orc_lord | Aspectual reincarnation (mastered) only | High orc (canon) | keep |
| tensura | `spirit_boar` | Spirit Boar | orc | high_orc, orc_disaster -> divine_boar | - | Soul boar (canon) | keep |
| tensura | `orc_lord` | Orc Lord | orc | high_orc -> orc_disaster (aw: spirit_boar) | - | Orc Lord (canon) | keep |
| tensura | `orc_disaster` | Orc Disaster | orc | orc_lord -> spirit_boar | - | Orc Disaster (canon) | keep |
| tensura | `divine_boar` | Divine Boar | orc | spirit_boar -> - | - | Divine boar (canon) | keep |

### 05 Lizardman / Dragonewt / Dragonoid (human-shaped dragons) (10)

| Mod | Id | Name | Family | From -> To | Birth pick | Lore (kind) | Action |
|---|---|---|---|---|---|---|---|
| tensura | `lizardman` | Lizardman | lizardman | - -> dragonewt (aw: true_dragonewt) | birth pick (config) | Lizardman (canon) | keep |
| tensura | `dragonewt` | Dragonewt | evolved | lizardman -> true_dragonewt, ascension:ender_dragonewt, ascension:corrupted_dragonkin | Aspectual reincarnation (mastered) only | Dragonewt (canon) | canonical target of A1 |
| tensura | `true_dragonewt` | True Dragonewt | evolved | dragonewt -> divine_dragon | - | True dragonewt (canon) | canonical target of A1 |
| tensura | `divine_dragon` | Divine Dragon | dragon | true_dragonewt -> - | - | Divine dragon (canon) | keep |
| mysticism | `dragonoid` | Dragonoid | dragonkin | - -> true_dragonoid | birth pick (config) | Dragonoid (Milim only: True Dragon x High human) (adapted) | MERGE -> tensura:dragonewt [high, A1] |
| mysticism | `true_dragonoid` | True Dragonoid | dragonkin | dragonoid -> - | - | Dragonoid (Milim only: True Dragon x High human) (adapted) | MERGE -> tensura:true_dragonewt [medium, A1] |
| ascension | `corrupted_dragonkin` | Corrupted Dragonkin | dragonkin | tensura:dragonewt -> corrupted_dragon | - | Dragonewt -> Dragon majin (corrupted) (adapted) | RE-PARENT under tensura:dragonewt [A1] |
| ascension | `ender_dragonewt` | Ender Dragonewt | evolved | tensura:dragonewt -> void_dragonewt | - | Dragonewt (Dragon majin branch) (adapted) | RE-PARENT under tensura:dragonewt [A1] |
| ascension | `void_dragonewt` | Void Dragonewt | evolved | ender_dragonewt -> abyssal_dragonewt | - | Dragonewt (Dragon majin branch) (adapted) | RE-PARENT under ascension:ender_dragonewt [A1] |
| ascension | `abyssal_dragonewt` | Abyssal Dragonewt | evolved | void_dragonewt -> chaos_dragon | - | Dragonewt (Dragon majin branch) (adapted) | RE-PARENT under ascension:void_dragonewt [A1] |

### 06 Dragons / Wyverns / Wyrms (four-legged dragons) (34)

| Mod | Id | Name | Family | From -> To | Birth pick | Lore (kind) | Action |
|---|---|---|---|---|---|---|---|
| horizons | `lesser_wyvern` | Lesser Wyvern | dragon | - -> greater_wyvern | birth pick (+Horizons mixin) | Lesser dragon: Wyvern (canon) | canonical target of A2 |
| horizons | `greater_wyvern` | Greater Wyvern | dragon | lesser_wyvern -> dragon | - | Lesser dragon: Wyvern (adapted) | canonical target of A2 |
| horizons | `dragon` | Dragon | dragon | greater_wyvern -> sky_dragon, aspect_dragon, balanced_dragon | - | Archdragon (adapted) | keep |
| horizons | `sky_dragon` | Sky Dragon | dragon | dragon -> lightning_dragon, celestial_dragon | - | Subspecies dragon: Sky dragon (adapted) | keep |
| horizons | `aspect_dragon` | Aspect Dragon | dragon | dragon -> ice_dragon, flame_dragon | - | Element dragon (class) (adapted) | canonical target of A2 |
| horizons | `lightning_dragon` | Lightning Dragon | dragon | sky_dragon -> storm_dragon | - | Archdragon (invented subtype) (adapted) | keep |
| horizons | `celestial_dragon` | Celestial Dragon | dragon | sky_dragon -> star_king_dragon | - | Archdragon (invented subtype) (adapted) | keep |
| horizons | `ice_dragon` | Ice Dragon | dragon | aspect_dragon -> frost_dragon | - | Element dragon: Ice dragon (adapted) | canonical target of A2 |
| horizons | `flame_dragon` | Flame Dragon | dragon | aspect_dragon -> scorch_dragon | - | Element dragon: Fire dragon (adapted) | canonical target of A2 |
| horizons | `storm_dragon` | Storm Dragon | dragon | lightning_dragon -> - | - | Dragon lord (wind) (adapted) | keep |
| horizons | `star_king_dragon` | Star King Dragon | dragon | celestial_dragon -> - | - | Archdragon (invented subtype) (adapted) | keep |
| horizons | `frost_dragon` | Frost Dragon | dragon | ice_dragon -> - | - | Dragon lord (ice) (adapted) | canonical target of A2 |
| horizons | `balanced_dragon` | Balanced Dragon | dragon | dragon -> elder_dragon | - | Archdragon (invented subtype) (adapted) | keep |
| horizons | `elder_dragon` | Elder Dragon | dragon | balanced_dragon -> ancient_dragon | - | Archdragon (invented subtype) (adapted) | keep |
| horizons | `ancient_dragon` | Ancient Dragon | dragon | elder_dragon -> - | - | Archdragon / Dragon lord (adapted) | keep |
| horizons | `scorch_dragon` | Scorch Dragon | dragon | flame_dragon -> - | - | Dragon lord (fire) (adapted) | canonical target of A2 |
| mysticism | `attuned_wyrm` | Attuned Wyrm | dragon | - -> lesser_glacier_wyrm, lesser_pyre_wyrm (aw: frostcoil_sea_serpent) | birth pick (config) | Dragon (lesser -> element dragon); wyrm/loong names are addon-original (adapted) | MERGE -> tensurahorizons:lesser_wyvern [medium, A2] |
| mysticism | `lesser_glacier_wyrm` | Lesser Glacier Wyrm | dragon | attuned_wyrm -> greater_glacier_wyrm (aw: frostcoil_sea_serpent) | - | Dragon (lesser -> element dragon); wyrm/loong names are addon-original (adapted) | MERGE -> tensurahorizons:greater_wyvern [medium, A2] |
| mysticism | `greater_glacier_wyrm` | Greater Glacier Wyrm | dragon | lesser_glacier_wyrm -> frostcoil_sea_serpent, rimefang_drake | - | Dragon (lesser -> element dragon); wyrm/loong names are addon-original (adapted) | MERGE -> tensurahorizons:aspect_dragon [medium, A2] |
| mysticism | `frostcoil_sea_serpent` | Frostcoil Sea Serpent | dragon | greater_glacier_wyrm -> frostwrought_leviathan | - | Dragon (lesser -> element dragon); wyrm/loong names are addon-original (adapted) | MERGE -> tensurahorizons:ice_dragon [low, A2] |
| mysticism | `frostwrought_leviathan` | Frostwrought Leviathan | dragon | frostcoil_sea_serpent -> - | - | Dragon (lesser -> element dragon); wyrm/loong names are addon-original (adapted) | MERGE -> tensurahorizons:frost_dragon [low, A2] |
| mysticism | `rimefang_drake` | Rimefang Drake | dragon | greater_glacier_wyrm -> rimeblight_hydra | - | none (intermediate stage) (invented) | MERGE -> tensurahorizons:ice_dragon [medium, A2] |
| mysticism | `rimeblight_hydra` | Rimeblight Hydra | dragon | rimefang_drake -> - | - | Dragon (lesser -> element dragon); wyrm/loong names are addon-original (adapted) | MERGE -> tensurahorizons:frost_dragon [medium, A2] |
| mysticism | `lesser_pyre_wyrm` | Lesser Pyre Wyrm | dragon | attuned_wyrm -> greater_pyre_wyrm (aw: frostcoil_sea_serpent) | - | Dragon (lesser -> element dragon); wyrm/loong names are addon-original (adapted) | MERGE -> tensurahorizons:greater_wyvern [medium, A2] |
| mysticism | `greater_pyre_wyrm` | Greater Pyre Wyrm | dragon | lesser_pyre_wyrm -> scorchtail_salamander, sunfire_lindwurm (aw: frostcoil_sea_serpent) | - | Dragon (lesser -> element dragon); wyrm/loong names are addon-original (adapted) | MERGE -> tensurahorizons:aspect_dragon [medium, A2] |
| mysticism | `scorchtail_salamander` | Scorchtail Salamander | dragon | greater_pyre_wyrm -> scorchtalon_wyvern | - | Dragon (lesser -> element dragon); wyrm/loong names are addon-original (adapted) | MERGE -> tensurahorizons:flame_dragon [medium, A2] |
| mysticism | `scorchtalon_wyvern` | Scorchtalon Wyvern | dragon | scorchtail_salamander -> - | - | Dragon (lesser -> element dragon); wyrm/loong names are addon-original (adapted) | MERGE -> tensurahorizons:scorch_dragon [medium, A2] |
| mysticism | `sunfire_lindwurm` | Sunfire Lindwurm | dragon | greater_pyre_wyrm -> sundeity_loong | - | Dragon (lesser -> element dragon); wyrm/loong names are addon-original (adapted) | MERGE -> tensurahorizons:flame_dragon [medium, A2] |
| mysticism | `sundeity_loong` | Sundeity Loong | dragon | sunfire_lindwurm -> - | - | Dragon (lesser -> element dragon); wyrm/loong names are addon-original (adapted) | MERGE -> tensurahorizons:scorch_dragon [medium, A2] |
| ascension | `corrupted_dragon` | Corrupted Dragon | dragon | corrupted_dragonkin -> cursed_dragon | - | Dragon (dead/death dragon family) (adapted) | RE-PARENT under tensurahorizons:dragon [A2] |
| ascension | `cursed_dragon` | Cursed Dragon | dragon | corrupted_dragon -> demonic_dragon | - | Dragon (Death dragon) (adapted) | RE-PARENT under ascension:corrupted_dragon [A2] |
| ascension | `demonic_dragon` | Demonic Dragon | dragon | cursed_dragon -> demon_dragon_god | - | Dragon lord (corrupted) (adapted) | RE-PARENT under ascension:cursed_dragon [A2] |
| ascension | `demon_dragon_god` | Demon Dragon God | dragon | demonic_dragon -> - | - | none (invented) | RE-PARENT under ascension:demonic_dragon [A2] |
| ascension | `chaos_dragon` | Chaos Dragon | dragon | abyssal_dragonewt -> - | - | none (invented) | keep |

### 07 Serpents (Naga) (7)

| Mod | Id | Name | Family | From -> To | Birth pick | Lore (kind) | Action |
|---|---|---|---|---|---|---|---|
| horizons | `serpentfolk` | Serpentfolk | serpentfolk | - -> greater_serpentfolk | birth pick (+Horizons mixin) | Great serpent / Black serpent / Basilisk (magic beasts); serpentfolk invented (adapted) | keep |
| horizons | `greater_serpentfolk` | Greater Serpentfolk | serpentfolk | serpentfolk -> naga | - | Great serpent / Black serpent / Basilisk (magic beasts); serpentfolk invented (adapted) | keep |
| horizons | `naga` | Naga | serpentfolk | greater_serpentfolk -> venom_sovereign, coil_guardian | - | Great serpent / Black serpent / Basilisk (magic beasts); serpentfolk invented (adapted) | keep |
| horizons | `venom_sovereign` | Venom Sovereign | spider | naga -> crowned_basilisk | - | Great serpent / Black serpent / Basilisk (magic beasts); serpentfolk invented (adapted) | keep |
| horizons | `coil_guardian` | Coil Guardian | dragon | naga -> world_serpent | - | Great serpent / Black serpent / Basilisk (magic beasts); serpentfolk invented (adapted) | keep |
| horizons | `crowned_basilisk` | Crowned Basilisk | dragon | venom_sovereign -> - | - | Great serpent / Black serpent / Basilisk (magic beasts); serpentfolk invented (adapted) | keep |
| horizons | `world_serpent` | World Serpent | dragon | coil_guardian -> - | - | Great serpent / Black serpent / Basilisk (magic beasts); serpentfolk invented (adapted) | keep |

### 08 Spiders / Taratect / Arachne (24)

| Mod | Id | Name | Family | From -> To | Birth pick | Lore (kind) | Action |
|---|---|---|---|---|---|---|---|
| kumodesu | `small_lesser_taratect` | Small Lesser Taratect | taratect | - -> small_taratect, lesser_taratect (aw: arch_taratect) | birth pick (config) | Taratect line of Kumo desu ga (not on the Tensura wiki) (crossover) | canonical target of A3 |
| kumodesu | `orthocadinaht` | Orthocadinaht | taratect | poison_taratect, zoa_ele -> - | - | Taratect line of Kumo desu ga (not on the Tensura wiki) (crossover) | keep |
| kumodesu | `small_taratect` | Small Taratect | taratect | small_lesser_taratect -> small_poison_taratect, taratect, great_taratect (aw: arch_taratect) | - | Taratect line of Kumo desu ga (not on the Tensura wiki) (crossover) | keep |
| kumodesu | `taratect` | Taratect | taratect | small_taratect -> great_taratect (aw: arch_taratect) | - | Taratect line of Kumo desu ga (not on the Tensura wiki) (crossover) | canonical target of A3 |
| kumodesu | `great_taratect` | Great Taratect | taratect | small_poison_taratect, small_taratect, taratect, zoa_ele -> greater_taratect (aw: arch_taratect) | - | Taratect line of Kumo desu ga (not on the Tensura wiki) (crossover) | keep |
| kumodesu | `greater_taratect` | Greater Taratect | taratect | great_taratect -> arch_taratect | - | Taratect line of Kumo desu ga (not on the Tensura wiki) (crossover) | keep |
| kumodesu | `arch_taratect` | Arch Taratect | taratect | greater_taratect -> queen_taratect | - | Taratect line of Kumo desu ga (not on the Tensura wiki) (crossover) | keep |
| kumodesu | `queen_taratect` | Queen Taratect | taratect | arch_taratect, ede_saine -> - | - | Taratect line of Kumo desu ga (not on the Tensura wiki) (crossover) | keep |
| kumodesu | `small_poison_taratect` | Small Poison Taratect | taratect | small_taratect -> poison_taratect, zoa_ele, great_taratect (aw: arch_taratect) | - | Taratect line of Kumo desu ga (not on the Tensura wiki) (crossover) | keep |
| kumodesu | `zoa_ele` | Zoa Ele | taratect | small_poison_taratect -> great_taratect, ede_saine, orthocadinaht (aw: arch_taratect) | - | Taratect line of Kumo desu ga (not on the Tensura wiki) (crossover) | keep |
| kumodesu | `ede_saine` | Ede Saine | taratect | zoa_ele -> zana_horowa, queen_taratect | - | Taratect line of Kumo desu ga (not on the Tensura wiki) (crossover) | keep |
| kumodesu | `zana_horowa` | Zana Horowa | taratect | ede_saine -> arachne | - | Taratect line of Kumo desu ga (not on the Tensura wiki) (crossover) | keep |
| kumodesu | `arachne` | Arachne | taratect | zana_horowa -> - | - | Taratect line of Kumo desu ga (not on the Tensura wiki) (crossover) | canonical target of A3 |
| kumodesu | `lesser_taratect` | Lesser Taratect | taratect | small_lesser_taratect -> lesser_poison_taratect (aw: poison_taratect) | - | Taratect line of Kumo desu ga (not on the Tensura wiki) (crossover) | keep |
| kumodesu | `lesser_poison_taratect` | Lesser Poison Taratect | taratect | lesser_taratect -> poison_taratect | - | Taratect line of Kumo desu ga (not on the Tensura wiki) (crossover) | keep |
| kumodesu | `poison_taratect` | Poison Taratect | taratect | lesser_poison_taratect, small_poison_taratect -> great_poison_taratect, orthocadinaht | - | Taratect line of Kumo desu ga (not on the Tensura wiki) (crossover) | keep |
| kumodesu | `great_poison_taratect` | Great Poison Taratect | taratect | poison_taratect -> - | - | Taratect line of Kumo desu ga (not on the Tensura wiki) (crossover) | keep |
| horizons | `arachnid` | Arachnid | spider | - -> greater_arachnid | birth pick (+Horizons mixin) | Black spider / Knight spider (magic beasts); arachne has no page (invented) | MERGE -> tensura_kumodesu:small_lesser_taratect [high, A3] |
| horizons | `greater_arachnid` | Greater Arachnid | spider | arachnid -> arachne | - | Black spider / Knight spider (magic beasts); arachne has no page (invented) | MERGE -> tensura_kumodesu:taratect [medium, A3] |
| horizons | `arachne` | Arachne | arachne | greater_arachnid -> brood_sovereign, silk_sovereign | - | Black spider / Knight spider (magic beasts); arachne has no page (invented) | MERGE -> tensura_kumodesu:arachne [high, A3] |
| horizons | `brood_sovereign` | Brood Sovereign | spider | arachne -> eclipse_broodmother | - | Black spider / Knight spider (magic beasts); arachne has no page (invented) | RE-PARENT under tensura_kumodesu:arachne [A3] |
| horizons | `silk_sovereign` | Silk Sovereign | spider | arachne -> fate_weaver | - | Black spider / Knight spider (magic beasts); arachne has no page (invented) | RE-PARENT under tensura_kumodesu:arachne [A3] |
| horizons | `eclipse_broodmother` | Eclipse Broodmother | spider | brood_sovereign -> - | - | Black spider / Knight spider (magic beasts); arachne has no page (invented) | RE-PARENT under tensurahorizons:brood_sovereign [A3] |
| horizons | `fate_weaver` | Fate Weaver | spider | silk_sovereign -> - | - | Black spider / Knight spider (magic beasts); arachne has no page (invented) | RE-PARENT under tensurahorizons:silk_sovereign [A3] |

### 09 Wolves (Direwolf line) (38)

| Mod | Id | Name | Family | From -> To | Birth pick | Lore (kind) | Action |
|---|---|---|---|---|---|---|---|
| mysticism | `direwolf` | Direwolf | wolf | - -> black_fang, blue_fang, brown_fang, darkness_fang, frost_wolf, green_fang, guitar_wolf, light_fang, purple_fang, red_fang, scorch_wolf, star_wolf (aw: magic_spirit_wolf) | birth pick (config) | Direwolf (canon) | keep |
| mysticism | `black_fang` | Black Fang | wolf | direwolf -> mystical_black_fang (aw: magic_spirit_wolf) | - | Black Fang (canon) | canonical target of A6 |
| mysticism | `mystical_black_fang` | Mystical Black Fang | wolf | black_fang -> magic_spirit_wolf | - | none (intermediate stage) (invented) | MERGE -> mysticism:black_fang [low, A6] |
| mysticism | `magic_spirit_wolf` | Magic Spirit Wolf | wolf | mystical_black_fang -> divine_wolf | - | Soul wolf (elemental soul variant of direwolves) (adapted) | keep |
| mysticism | `blue_fang` | Blue Fang | wolf | direwolf -> mystical_blue_fang (aw: ocean_spirit_wolf) | - | Blue Fang (canon) | canonical target of A6 |
| mysticism | `mystical_blue_fang` | Mystical Black Fang | wolf | blue_fang -> ocean_spirit_wolf | - | none (intermediate stage) (invented) | MERGE -> mysticism:blue_fang [low, A6] |
| mysticism | `ocean_spirit_wolf` | Magic Spirit Wolf | wolf | mystical_blue_fang -> divine_wolf | - | Soul wolf (elemental soul variant of direwolves) (adapted) | fix lang (shows 'Magic Spirit Wolf') |
| mysticism | `brown_fang` | Brown Fang | wolf | direwolf -> mystical_brown_fang (aw: mountain_spirit_wolf) | - | none (elemental fang is addon-original) (invented) | canonical target of A6 |
| mysticism | `mystical_brown_fang` | Mystical Brown Fang | wolf | brown_fang -> mountain_spirit_wolf | - | none (intermediate stage) (invented) | MERGE -> mysticism:brown_fang [low, A6] |
| mysticism | `mountain_spirit_wolf` | Mountain Spirit Wolf | wolf | mystical_brown_fang -> divine_wolf | - | Soul wolf (elemental soul variant of direwolves) (adapted) | keep |
| mysticism | `darkness_fang` | Darkness Fang | wolf | direwolf -> mystical_darkness_fang (aw: penumbra_spirit_wolf) | - | none (elemental fang is addon-original) (invented) | canonical target of A6 |
| mysticism | `mystical_darkness_fang` | Mystical Darkness Fang | wolf | darkness_fang -> penumbra_spirit_wolf | - | none (intermediate stage) (invented) | MERGE -> mysticism:darkness_fang [low, A6] |
| mysticism | `penumbra_spirit_wolf` | Penumbra Spirit Wolf | wolf | mystical_darkness_fang -> divine_wolf | - | Soul wolf (elemental soul variant of direwolves) (adapted) | keep |
| mysticism | `frost_wolf` | Frost Wolf | wolf | direwolf -> nivalis_frost_wolf (aw: glacier_spirit_wolf) | - | none (intermediate stage) (invented) | canonical target of A6 |
| mysticism | `nivalis_frost_wolf` | Nivalis Frost Wolf | wolf | frost_wolf -> glacier_spirit_wolf | - | none (intermediate stage) (invented) | MERGE -> mysticism:frost_wolf [low, A6] |
| mysticism | `glacier_spirit_wolf` | Glacier Spirit Wolf | wolf | nivalis_frost_wolf -> divine_wolf | - | Soul wolf (elemental soul variant of direwolves) (adapted) | keep |
| mysticism | `green_fang` | Green Fang | wolf | direwolf -> mystical_green_fang (aw: gale_spirit_wolf) | - | Green Fang (canon) | canonical target of A6 |
| mysticism | `mystical_green_fang` | Mystical Green Fang | wolf | green_fang -> gale_spirit_wolf | - | none (intermediate stage) (invented) | MERGE -> mysticism:green_fang [low, A6] |
| mysticism | `gale_spirit_wolf` | Magic Spirit Wolf | wolf | mystical_green_fang -> divine_wolf | - | Soul wolf (elemental soul variant of direwolves) (adapted) | fix lang (shows 'Magic Spirit Wolf', same as magic_ and ocean_spirit_wolf) |
| mysticism | `guitar_wolf` | Guitar Wolf | wolf | direwolf -> amped_guitar_wolf (aw: string_spirit_wolf) | - | Guitar wolf (ISEKAI Memories) (canon) | canonical target of A6 |
| mysticism | `amped_guitar_wolf` | Amped Guitar Wolf | wolf | guitar_wolf -> string_spirit_wolf | - | none (intermediate stage) (invented) | MERGE -> mysticism:guitar_wolf [low, A6] |
| mysticism | `string_spirit_wolf` | String Spirit Wolf | wolf | amped_guitar_wolf -> divine_wolf | - | Soul wolf (elemental soul variant of direwolves) (adapted) | keep |
| mysticism | `light_fang` | Light Fang | wolf | direwolf -> mystical_light_fang (aw: antumbra_spirit_wolf) | - | none (elemental fang is addon-original) (invented) | canonical target of A6 |
| mysticism | `mystical_light_fang` | Mystical Light Fang | wolf | light_fang -> antumbra_spirit_wolf | - | none (intermediate stage) (invented) | MERGE -> mysticism:light_fang [low, A6] |
| mysticism | `antumbra_spirit_wolf` | Antumbra Spirit Wolf | wolf | mystical_light_fang -> divine_wolf | - | Soul wolf (elemental soul variant of direwolves) (adapted) | keep |
| mysticism | `purple_fang` | Purple Fang | wolf | direwolf -> mystical_purple_fang (aw: planet_spirit_wolf) | - | none (elemental fang is addon-original) (invented) | canonical target of A6 |
| mysticism | `mystical_purple_fang` | Mystical Purple Fang | wolf | purple_fang -> planet_spirit_wolf | - | none (intermediate stage) (invented) | MERGE -> mysticism:purple_fang [low, A6] |
| mysticism | `planet_spirit_wolf` | Planet Spirit Wolf | wolf | mystical_purple_fang -> divine_wolf | - | Soul wolf (elemental soul variant of direwolves) (adapted) | keep |
| mysticism | `red_fang` | Red Fang | wolf | direwolf -> mystical_red_fang (aw: volcanic_spirit_wolf) | - | Red Fang (canon) | canonical target of A6 |
| mysticism | `mystical_red_fang` | Mystical Red Fang | wolf | red_fang -> volcanic_spirit_wolf | - | none (intermediate stage) (invented) | MERGE -> mysticism:red_fang [low, A6] |
| mysticism | `volcanic_spirit_wolf` | Volcanic Spirit Wolf | wolf | mystical_red_fang -> divine_wolf | - | Soul wolf (elemental soul variant of direwolves) (adapted) | keep |
| mysticism | `scorch_wolf` | Scorch Wolf | wolf | direwolf -> blazing_scorch_wolf (aw: storm_spirit_wolf) | - | none (intermediate stage) (invented) | canonical target of A6; fix B3 (awakening target wrong) |
| mysticism | `blazing_scorch_wolf` | Blazing Scorch Wolf | wolf | scorch_wolf -> molten_spirit_wolf (aw: storm_spirit_wolf) | - | none (intermediate stage) (invented) | MERGE -> mysticism:scorch_wolf [low, A6] |
| mysticism | `molten_spirit_wolf` | Molten Spirit Wolf | wolf | blazing_scorch_wolf -> divine_wolf | - | Soul wolf (elemental soul variant of direwolves) (adapted) | keep |
| mysticism | `star_wolf` | Star Wolf | wolf | direwolf -> tempest_star_wolf (aw: storm_spirit_wolf) | - | Star wolf (canon) | keep |
| mysticism | `tempest_star_wolf` | Tempest Star Wolf | wolf | star_wolf -> storm_spirit_wolf | - | Tempest star wolf (canon) | keep |
| mysticism | `storm_spirit_wolf` | Storm Spirit Wolf | wolf | tempest_star_wolf -> divine_wolf | - | Soul wolf (elemental soul variant of direwolves) (adapted) | keep |
| mysticism | `divine_wolf` | Divine Wolf | wolf | antumbra_spirit_wolf, gale_spirit_wolf, glacier_spirit_wolf, magic_spirit_wolf, molten_spirit_wolf, mountain_spirit_wolf, ocean_spirit_wolf, penumbra_spirit_wolf, planet_spirit_wolf, storm_spirit_wolf, string_spirit_wolf, volcanic_spirit_wolf -> - | - | Divine wolf (canon) | keep |

### 10 Beastfolk / Harpy / Tengu (12)

| Mod | Id | Name | Family | From -> To | Birth pick | Lore (kind) | Action |
|---|---|---|---|---|---|---|---|
| tensura | `beastfolk` | Beastfolk | beastfolk | - -> beast_lord, ascension:kitsune | birth pick (config) | Beastfolk / Lycanthrope (canon) | keep |
| tensura | `beast_lord` | Beast Lord | beastfolk | beastfolk -> spirit_beast | - | Lycanthrope (Beast lord = Carrion's rank, no species page) (adapted) | keep |
| tensura | `spirit_beast` | Spirit Beast | beastfolk | beast_lord -> divine_beast | - | Soul beast (canon) | canonical target of A12 |
| tensura | `divine_beast` | Divine Beast | beastfolk | spirit_beast -> - | - | Divine beast (canon) | keep |
| tensura | `harpy` | Harpy | harpy | - -> harpy_queen (aw: spirit_bird) | birth pick (config) | Harpy (canon) | keep |
| tensura | `harpy_queen` | Harpy Queen | harpy | harpy -> tensurahorizons:harpy_empress | - | Harpy (queen is a title, no species page) (adapted) | keep |
| tensura | `spirit_bird` | Spirit Bird | harpy | tensurahorizons:harpy_empress -> divine_bird | - | Soul bird (canon) | keep |
| tensura | `divine_bird` | Divine Bird | harpy | spirit_bird -> - | - | Divine bird (canon) | keep |
| horizons | `harpy_empress` | Harpy Empress | harpy | tensura:harpy_queen -> tensura:spirit_bird | - | Harpy (extra stage) (invented) | keep |
| mysticism | `tengu` | Tengu | tengu | - -> tengu_saint | - | Tengu (Okami subspecies; winged beastfolk, not angels) (adapted) | RE-PARENT under tensura:beastfolk [B5] |
| mysticism | `tengu_saint` | Tengu Saint | tengu | tengu -> divine_tengu | - | Tengu (Okami subspecies; winged beastfolk, not angels) (adapted) | RE-PARENT under mysticism:tengu [B5] |
| mysticism | `divine_tengu` | Divine Tengu | tengu | tengu_saint -> - | - | Tengu (Okami subspecies; winged beastfolk, not angels) (adapted) | RE-PARENT under mysticism:tengu_saint [B5] |

### 11 Fox / Monkey / Kobold / Frog (misc beasts) (27)

| Mod | Id | Name | Family | From -> To | Birth pick | Lore (kind) | Action |
|---|---|---|---|---|---|---|---|
| ascension | `kitsune` | Kitsune | kitsune | tensura:beastfolk -> three_tail_fox | - | Mystic fox (naming differs) (adapted) | MERGE -> stextras:mystic_fox [high, A11] |
| ascension | `three_tail_fox` | 3 Tailed Fox | kitsune | kitsune -> six_tail_fox | - | Mystic fox (tail count is addon flavour) (adapted) | MERGE -> stextras:mystic_fox [medium, A11] |
| ascension | `six_tail_fox` | 6 Tailed Fox | kitsune | three_tail_fox -> nine_tail_fox | - | Mystic fox / Ninehead (adapted) | MERGE -> stextras:mystic_fox [medium, A11] |
| ascension | `nine_tail_fox` | 9 Tailed Fox | kitsune | six_tail_fox -> divine_kitsune | - | Ninetail (adapted) | MERGE -> stextras:ninetail [high, A11] |
| ascension | `divine_kitsune` | Divine Kitsune | kitsune | nine_tail_fox -> - | - | Divine fox (adapted) | MERGE -> stextras:divine_fox [high, A11] |
| ascension | `monkey` | Monkey | beast_misc | - -> monkey_warrior | birth pick (+Ascension mixin) | none (Killer ape is a different magic beast) (crossover) | keep |
| ascension | `monkey_warrior` | Monkey Warrior | beast_misc | monkey -> monkey_martial_artist | - | none (crossover) | keep |
| ascension | `monkey_martial_artist` | Monkey Martial Artist | beast_misc | monkey_warrior -> monkey_king | - | none (crossover) | keep |
| ascension | `monkey_king` | Monkey King | kitsune | monkey_martial_artist -> divine_king | - | none (Journey to the West) (crossover) | keep |
| ascension | `divine_king` | Divine King | deity | monkey_king -> sun_wukong | - | none (crossover) | keep |
| ascension | `sun_wukong` | Sun Wukong | kitsune | divine_king -> - | - | none (Journey to the West) (crossover) | keep |
| ascension | `frog` | Frog | frog | - -> giant_frog | birth pick (+Ascension mixin) | none (wiki only has Poison frog / Charybdis Toad as beasts) (invented) | keep |
| ascension | `giant_frog` | Giant Frog | frog | frog -> poison_toad | - | none (wiki only has Poison frog / Charybdis Toad as beasts) (invented) | keep |
| ascension | `poison_toad` | Poison Toad | frog | giant_frog -> swamp_sovereign | - | none (wiki only has Poison frog / Charybdis Toad as beasts) (invented) | keep |
| ascension | `swamp_sovereign` | Swamp Sovereign | frog | poison_toad -> bog_ancient, venom_lord | - | none (wiki only has Poison frog / Charybdis Toad as beasts) (invented) | keep |
| ascension | `bog_ancient` | Bog Ancient | frog | swamp_sovereign -> frog_monarch | - | none (wiki only has Poison frog / Charybdis Toad as beasts) (invented) | keep |
| ascension | `venom_lord` | Venom Lord | frog | swamp_sovereign -> frog_monarch | - | none (wiki only has Poison frog / Charybdis Toad as beasts) (invented) | keep |
| ascension | `frog_monarch` | Frog Monarch | frog | bog_ancient, venom_lord -> - | - | none (wiki only has Poison frog / Charybdis Toad as beasts) (invented) | keep |
| stextras | `kobold` | Kobold | beast_misc | - -> kobold_trader (aw: kobold_chieftain) | birth pick (config) | Kobold (canon) | keep |
| stextras | `kobold_trader` | Kobold Trader | beast_misc | kobold -> kobold_warrior | - | Kobold (rank) (adapted) | keep |
| stextras | `kobold_warrior` | Kobold Warrior | beast_misc | kobold_trader -> kobold_chieftain | - | Kobold (rank) (adapted) | keep |
| stextras | `kobold_chieftain` | Kobold Chieftain | beast_misc | kobold_warrior -> divine_kobold | - | Kobold (rank) (adapted) | keep |
| stextras | `divine_kobold` | Divine Kobold | beast_misc | kobold_chieftain -> - | - | none (divine tier) (adapted) | keep |
| stextras | `mystic_fox` | Mystic Fox | kitsune | - -> soul_beast | birth pick (config) | Mystic fox (canon) | canonical target of A11 |
| stextras | `soul_beast` | Soul Beast | beast_misc | mystic_fox -> ninetail | - | Soul beast (fox/lycanthrope soul variant) (canon) | MERGE -> tensura:spirit_beast [medium, A12] |
| stextras | `ninetail` | Ninetail | kitsune | soul_beast -> divine_fox | - | Ninetail (canon) | canonical target of A11 |
| stextras | `divine_fox` | Divine Fox | kitsune | ninetail -> - | - | Divine fox (canon) | canonical target of A11 |

### 12 Insects (Insect / Insectar / Soul insect) (72)

| Mod | Id | Name | Family | From -> To | Birth pick | Lore (kind) | Action |
|---|---|---|---|---|---|---|---|
| mysticism | `insect` | Insect | insectar | - -> - | birth pick (config) | Insect (cryptid) (canon) | fix B7 (no evolution; random base race on set) |
| mysticism | `ant` | Ant | ant | - -> fire_ant, hardshell_ant (aw: earth_soul_insect) | - | Insect (base animal; canon members: Giant ant, Evil centipede, Army wasp, Queen wasp) (adapted) | keep |
| mysticism | `beetle` | Beetle | insect_other | - -> stag_beetle, drone_beetle (aw: lightning_soul_insect) | - | Insect (base animal; canon members: Giant ant, Evil centipede, Army wasp, Queen wasp) (adapted) | keep |
| mysticism | `centipede` | Centipede | centipede | - -> yellow_centipede, blue_centipede, purple_centipede (aw: paralysis_soul_insect) | - | Insect (base animal; canon members: Giant ant, Evil centipede, Army wasp, Queen wasp) (adapted) | keep |
| mysticism | `mantis` | Mantis | insect_other | - -> preying_mantis, lixivant_mantis (aw: steel_soul_insect) | - | Insect (base animal; canon members: Giant ant, Evil centipede, Army wasp, Queen wasp) (adapted) | keep |
| mysticism | `scorpion` | Scorpion | insect_other | - -> loxodrome_scorpion, singularity_scorpion (aw: poison_soul_insect) | - | Insect (base animal; canon members: Giant ant, Evil centipede, Army wasp, Queen wasp) (adapted) | keep |
| mysticism | `wasp` | Wasp | wasp | - -> army_wasp, queen_wasp (aw: wind_soul_insect) | - | Insect (base animal; canon members: Giant ant, Evil centipede, Army wasp, Queen wasp) (adapted) | keep |
| mysticism | `fire_ant` | Fire Ant | ant | ant -> fire_ant_insectar (aw: earth_soul_insect) | - | Insect subspecies (Army wasp / Queen wasp canon; rest invented) (adapted) | fix B3 (awakening target wrong) |
| mysticism | `fire_ant_insectar` | Fire Ant Insectar | insectar | fire_ant -> fire_ant_savant, flame_soul_insect | - | Insectar (canon) | keep |
| mysticism | `fire_ant_savant` | Fire Ant Savant | insectar | fire_ant_insectar -> divine_fire_ant | - | Soul insect (same text as *_soul_insect) (adapted) | MERGE -> mysticism:flame_soul_insect [high, A7] |
| mysticism | `flame_soul_insect` | Flame Soul Insect | insectar | fire_ant_insectar -> divine_fire_ant | - | Soul insect (canon) | canonical target of A7 |
| mysticism | `divine_fire_ant` | Divine Fire Ant | ant | fire_ant_savant, flame_soul_insect -> - | - | Divine insect (canon) | keep |
| mysticism | `hardshell_ant` | Hardshell Ant | ant | ant -> hardshell_ant_insectar (aw: earth_soul_insect) | - | Insect subspecies (Army wasp / Queen wasp canon; rest invented) (adapted) | keep |
| mysticism | `hardshell_ant_insectar` | Hardshell Ant Insectar | insectar | hardshell_ant -> hardshell_ant_savant, earth_soul_insect | - | Insectar (canon) | keep |
| mysticism | `hardshell_ant_savant` | Hardshell Ant Savant | insectar | hardshell_ant_insectar -> divine_hardshell_ant | - | Soul insect (same text as *_soul_insect) (adapted) | MERGE -> mysticism:earth_soul_insect [high, A7] |
| mysticism | `earth_soul_insect` | Earth Soul Insect | insectar | hardshell_ant_insectar -> divine_hardshell_ant | - | Soul insect (canon) | canonical target of A7 |
| mysticism | `divine_hardshell_ant` | Divine Hardshell Ant | ant | earth_soul_insect, hardshell_ant_savant -> - | - | Divine insect (canon) | keep |
| mysticism | `stag_beetle` | Stag Beetle | insect_other | beetle -> stag_beetle_insectar (aw: fantasy_soul_insect) | - | Insect subspecies (Army wasp / Queen wasp canon; rest invented) (adapted) | keep |
| mysticism | `stag_beetle_insectar` | Stag Beetle Insectar | insectar | stag_beetle -> stag_beetle_savant, fantasy_soul_insect | - | Insectar (canon) | keep |
| mysticism | `stag_beetle_savant` | Stag Beetle Savant | insectar | stag_beetle_insectar -> divine_stag_beetle | - | Soul insect (same text as *_soul_insect) (adapted) | MERGE -> mysticism:fantasy_soul_insect [high, A7] |
| mysticism | `fantasy_soul_insect` | Fantasy Soul Insect | insectar | stag_beetle_insectar -> divine_stag_beetle | - | Soul insect (canon) | canonical target of A7 |
| mysticism | `divine_stag_beetle` | Divine Stag Beetle | insect_other | fantasy_soul_insect, stag_beetle_savant -> - | - | Divine insect (canon) | keep |
| mysticism | `drone_beetle` | Drone Beetle | insect_other | beetle -> drone_beetle_insectar (aw: fantasy_soul_insect) | - | Insect subspecies (Army wasp / Queen wasp canon; rest invented) (adapted) | fix B3 (awakening target wrong) |
| mysticism | `drone_beetle_insectar` | Drone Beetle Insectar | insectar | drone_beetle -> drone_beetle_savant, lightning_soul_insect (aw: fantasy_soul_insect) | - | Insectar (canon) | fix B3 (awakening target wrong) |
| mysticism | `drone_beetle_savant` | Drone Beetle Savant | insectar | drone_beetle_insectar -> divine_drone_beetle | - | Soul insect (same text as *_soul_insect) (adapted) | MERGE -> mysticism:lightning_soul_insect [high, A7] |
| mysticism | `lightning_soul_insect` | Lightning Soul Insect | insectar | drone_beetle_insectar -> divine_drone_beetle | - | Soul insect (canon) | canonical target of A7 |
| mysticism | `divine_drone_beetle` | Divine Drone Beetle | insect_other | drone_beetle_savant, lightning_soul_insect -> - | - | Divine insect (canon) | keep |
| mysticism | `blue_centipede` | Blue Centipede | centipede | centipede -> blue_centipede_insectar (aw: water_soul_insect) | - | Insect subspecies (Army wasp / Queen wasp canon; rest invented) (adapted) | keep |
| mysticism | `blue_centipede_insectar` | Blue Centipede Insectar | insectar | blue_centipede -> blue_centipede_savant, water_soul_insect | - | Insectar (canon) | keep |
| mysticism | `blue_centipede_savant` | Blue Centipede Savant | insectar | blue_centipede_insectar -> divine_blue_centipede | - | Soul insect (same text as *_soul_insect) (adapted) | MERGE -> mysticism:water_soul_insect [high, A7] |
| mysticism | `water_soul_insect` | Water Soul Insect | insectar | blue_centipede_insectar -> divine_blue_centipede | - | Soul insect (canon) | canonical target of A7 |
| mysticism | `divine_blue_centipede` | Divine Blue Centipede | centipede | blue_centipede_savant, water_soul_insect -> - | - | Divine insect (canon) | keep |
| mysticism | `purple_centipede` | Purple Centipede | centipede | centipede -> purple_centipede_insectar (aw: spatial_soul_insect) | - | Insect subspecies (Army wasp / Queen wasp canon; rest invented) (adapted) | keep |
| mysticism | `purple_centipede_insectar` | Purple Centipede Insectar | insectar | purple_centipede -> purple_centipede_savant, spatial_soul_insect | - | Insectar (canon) | keep |
| mysticism | `purple_centipede_savant` | Purple Centipede Savant | insectar | purple_centipede_insectar -> divine_purple_centipede | - | Soul insect (same text as *_soul_insect) (adapted) | MERGE -> mysticism:spatial_soul_insect [high, A7] |
| mysticism | `spatial_soul_insect` | Spatial Soul Insect | insectar | purple_centipede_insectar -> divine_purple_centipede | - | Soul insect (canon) | canonical target of A7 |
| mysticism | `divine_purple_centipede` | Divine Purple Centipede | centipede | purple_centipede_savant, spatial_soul_insect -> - | - | Divine insect (canon) | keep |
| mysticism | `yellow_centipede` | Yellow Centipede | centipede | centipede -> yellow_centipede_insectar (aw: paralysis_soul_insect) | - | Insect subspecies (Army wasp / Queen wasp canon; rest invented) (adapted) | keep |
| mysticism | `yellow_centipede_insectar` | Yellow Centipede Insectar | insectar | yellow_centipede -> yellow_centipede_savant, paralysis_soul_insect | - | Insectar (canon) | keep |
| mysticism | `yellow_centipede_savant` | Yellow Centipede Savant | insectar | yellow_centipede_insectar -> divine_yellow_centipede | - | Soul insect (same text as *_soul_insect) (adapted) | MERGE -> mysticism:paralysis_soul_insect [high, A7] |
| mysticism | `paralysis_soul_insect` | Paralysis Soul Insect | insectar | yellow_centipede_insectar -> divine_yellow_centipede | - | Soul insect (canon) | canonical target of A7 |
| mysticism | `divine_yellow_centipede` | Divine Yellow Centipede | centipede | paralysis_soul_insect, yellow_centipede_savant -> - | - | Divine insect (canon) | keep |
| mysticism | `lixivant_mantis` | Lixivant Mantis | insect_other | mantis -> lixivant_mantis_insectar (aw: corrosion_soul_insect) | - | Insect subspecies (Army wasp / Queen wasp canon; rest invented) (adapted) | keep |
| mysticism | `lixivant_mantis_insectar` | Lixivant Mantis Insectar | insectar | lixivant_mantis -> lixivant_mantis_savant, corrosion_soul_insect | - | Insectar (canon) | keep |
| mysticism | `lixivant_mantis_savant` | Lixivant Mantis Savant | insectar | lixivant_mantis_insectar -> divine_lixivant_mantis | - | Soul insect (same text as *_soul_insect) (adapted) | MERGE -> mysticism:corrosion_soul_insect [high, A7] |
| mysticism | `corrosion_soul_insect` | Corrosion Soul Insect | insectar | lixivant_mantis_insectar -> divine_lixivant_mantis | - | Soul insect (canon) | canonical target of A7 |
| mysticism | `divine_lixivant_mantis` | Divine Lixivant Mantis | insect_other | corrosion_soul_insect, lixivant_mantis_savant -> - | - | Divine insect (canon) | keep |
| mysticism | `preying_mantis` | Preying Mantis | insect_other | mantis -> preying_mantis_insectar (aw: steel_soul_insect) | - | Insect subspecies (Army wasp / Queen wasp canon; rest invented) (adapted) | keep |
| mysticism | `preying_mantis_insectar` | Preying Mantis Insectar | insectar | preying_mantis -> preying_mantis_savant, steel_soul_insect | - | Insectar (canon) | keep |
| mysticism | `preying_mantis_savant` | Preying Mantis Savant | insectar | preying_mantis_insectar -> divine_preying_mantis | - | Soul insect (same text as *_soul_insect) (adapted) | MERGE -> mysticism:steel_soul_insect [high, A7] |
| mysticism | `steel_soul_insect` | Steel Soul Insect | insectar | preying_mantis_insectar -> divine_preying_mantis | - | Soul insect (canon) | canonical target of A7 |
| mysticism | `divine_preying_mantis` | Divine Preying Mantis | insect_other | preying_mantis_savant, steel_soul_insect -> - | - | Divine insect (canon) | keep |
| mysticism | `loxodrome_scorpion` | Loxodrome Scorpion | insect_other | scorpion -> loxodrome_scorpion_insectar (aw: poison_soul_insect) | - | Insect subspecies (Army wasp / Queen wasp canon; rest invented) (adapted) | keep |
| mysticism | `loxodrome_scorpion_insectar` | Loxodrome Scorpion Insectar | insectar | loxodrome_scorpion -> loxodrome_scorpion_savant, poison_soul_insect | - | Insectar (canon) | keep |
| mysticism | `loxodrome_scorpion_savant` | Loxodrome Scorpion Savant | insectar | loxodrome_scorpion_insectar -> divine_loxodrome_scorpion | - | Soul insect (same text as *_soul_insect) (adapted) | MERGE -> mysticism:poison_soul_insect [high, A7] |
| mysticism | `poison_soul_insect` | Poison Soul Insect | insectar | loxodrome_scorpion_insectar -> divine_loxodrome_scorpion | - | Soul insect (canon) | canonical target of A7 |
| mysticism | `divine_loxodrome_scorpion` | Divine Loxodrome Scorpion | insect_other | loxodrome_scorpion_savant, poison_soul_insect -> - | - | Divine insect (canon) | keep |
| mysticism | `singularity_scorpion` | Singularity Scorpion | insect_other | scorpion -> singularity_scorpion_insectar (aw: gravity_soul_insect) | - | Insect subspecies (Army wasp / Queen wasp canon; rest invented) (adapted) | keep |
| mysticism | `singularity_scorpion_insectar` | Singularity Scorpion Insectar | insectar | singularity_scorpion -> singularity_scorpion_savant, gravity_soul_insect | - | Insectar (canon) | keep |
| mysticism | `singularity_scorpion_savant` | Singularity Scorpion Savant | insectar | singularity_scorpion_insectar -> divine_singularity_scorpion | - | Soul insect (same text as *_soul_insect) (adapted) | MERGE -> mysticism:gravity_soul_insect [high, A7] |
| mysticism | `gravity_soul_insect` | Gravity Soul Insect | insectar | singularity_scorpion_insectar -> divine_singularity_scorpion | - | Soul insect (canon) | canonical target of A7 |
| mysticism | `divine_singularity_scorpion` | Divine Singularity Scorpion | insect_other | gravity_soul_insect, singularity_scorpion_savant -> - | - | Divine insect (canon) | keep |
| mysticism | `queen_wasp` | Queen Wasp | wasp | wasp -> queen_wasp_insectar (aw: star_soul_insect) | - | Insect subspecies (Army wasp / Queen wasp canon; rest invented) (adapted) | keep |
| mysticism | `queen_wasp_insectar` | Queen Wasp Insectar | insectar | queen_wasp -> queen_wasp_savant, star_soul_insect | - | Insectar (canon) | keep |
| mysticism | `queen_wasp_savant` | Queen Wasp Savant | insectar | queen_wasp_insectar -> divine_queen_wasp | - | Soul insect (same text as *_soul_insect) (adapted) | MERGE -> mysticism:star_soul_insect [high, A7] |
| mysticism | `star_soul_insect` | Star Soul Insect | insectar | queen_wasp_insectar -> divine_queen_wasp | - | Soul insect (canon) | canonical target of A7 |
| mysticism | `divine_queen_wasp` | Divine Queen Wasp | wasp | queen_wasp_savant, star_soul_insect -> - | - | Divine insect (canon) | keep |
| mysticism | `army_wasp` | Army Wasp | wasp | wasp -> army_wasp_insectar (aw: star_soul_insect) | - | Insect subspecies (Army wasp / Queen wasp canon; rest invented) (adapted) | fix B3 (awakening target wrong) |
| mysticism | `army_wasp_insectar` | Army Wasp Insectar | insectar | army_wasp -> army_wasp_savant, wind_soul_insect (aw: star_soul_insect) | - | Insectar (canon) | fix B3 (awakening target wrong) |
| mysticism | `army_wasp_savant` | Army Wasp Savant | insectar | army_wasp_insectar -> divine_army_wasp | - | Soul insect (same text as *_soul_insect) (adapted) | MERGE -> mysticism:wind_soul_insect [high, A7] |
| mysticism | `wind_soul_insect` | Wind Soul Insect | insectar | army_wasp_insectar -> divine_army_wasp | - | Soul insect (canon) | canonical target of A7 |
| mysticism | `divine_army_wasp` | Divine Army Wasp | wasp | army_wasp_savant, wind_soul_insect -> - | - | Divine insect (canon) | keep |

### 13 Elementals / Spirits / Djinn / Wisps (21)

| Mod | Id | Name | Family | From -> To | Birth pick | Lore (kind) | Action |
|---|---|---|---|---|---|---|---|
| mysticism | `lesser_elemental` | Lesser Elemental | spirit | - -> medium_elemental (aw: elemental_lord) | birth pick (config) | Lesser elemental (canon) | canonical target of A10 |
| mysticism | `medium_elemental` | Medium Elemental | spirit | lesser_elemental -> greater_elemental (aw: elemental_lord) | - | Medium elemental (canon) | canonical target of A10 |
| mysticism | `greater_elemental` | Greater Elemental | spirit | medium_elemental -> elemental_lord, majin_lord | - | Greater elemental (canon) | canonical target of A10 |
| mysticism | `elemental_lord` | Elemental Lord | spirit | greater_elemental -> divine_elemental | - | Elemental lord (canon) | canonical target of A10 |
| mysticism | `majin_lord` | Majin Elemental Lord | spirit | greater_elemental -> divine_majin_elemental (aw: elemental_lord) | - | Elemental-demonic lord (Majin) (adapted) | fix B3 (awakening target wrong) |
| mysticism | `divine_elemental` | Divine Elemental | spirit | elemental_lord -> - | - | none (divine tier of Elemental) (adapted) | canonical target of A10 |
| mysticism | `divine_majin_elemental` | Divine Majin Elemental | spirit | majin_lord -> - | - | Elemental-demonic lord (Majin) (adapted) | canonical target of A10 |
| ascension | `whisper_djinn` | Whisper Djinn | spirit | - -> trickster_djinn | birth pick (+Ascension mixin) | Elemental (Ifrit-class); 'djinn' has no wiki page (adapted) | MERGE -> mysticism:lesser_elemental [medium, A10] |
| ascension | `trickster_djinn` | Trickster Djinn | spirit | whisper_djinn -> phantom_djinn | - | Elemental (Ifrit-class); 'djinn' has no wiki page (adapted) | MERGE -> mysticism:medium_elemental [low, A10] |
| ascension | `phantom_djinn` | Phantom Djinn | spirit | trickster_djinn -> royal_djinn | - | Elemental (Ifrit-class); 'djinn' has no wiki page (adapted) | MERGE -> mysticism:medium_elemental [low, A10] |
| ascension | `royal_djinn` | Royal Djinn | spirit | phantom_djinn -> wishbound_djinn | - | Elemental (Ifrit-class); 'djinn' has no wiki page (adapted) | MERGE -> mysticism:greater_elemental [low, A10] |
| ascension | `wishbound_djinn` | Wishbound Djinn | spirit | royal_djinn -> primordial_djinn | - | Elemental (Ifrit-class); 'djinn' has no wiki page (adapted) | MERGE -> mysticism:greater_elemental [low, A10] |
| ascension | `primordial_djinn` | Primordial Djinn | spirit | wishbound_djinn -> ascended_djinn | - | Elemental (Ifrit-class); 'djinn' has no wiki page (adapted) | MERGE -> mysticism:elemental_lord [low, A10] |
| ascension | `ascended_djinn` | Ascended Djinn | spirit | primordial_djinn -> sovereign_djinn | - | Elemental (Ifrit-class); 'djinn' has no wiki page (adapted) | MERGE -> mysticism:elemental_lord [low, A10] |
| ascension | `sovereign_djinn` | Sovereign Djinn | spirit | ascended_djinn -> infinite_djinn | - | Elemental (Ifrit-class); 'djinn' has no wiki page (adapted) | MERGE -> mysticism:elemental_lord [low, A10] |
| ascension | `infinite_djinn` | Infinite Djinn | spirit | sovereign_djinn -> omniversal_djinn | - | Elemental (Ifrit-class); 'djinn' has no wiki page (adapted) | MERGE -> mysticism:divine_majin_elemental [low, A10] |
| ascension | `omniversal_djinn` | Omniversal Djinn | spirit | infinite_djinn -> - | - | Elemental (Ifrit-class); 'djinn' has no wiki page (adapted) | MERGE -> mysticism:divine_elemental [low, A10] |
| stextras | `wispfolk` | Wispfolk | spirit | - -> gale_wisp (aw: zephyr_wisp) | birth pick (config) | Lesser elemental (wind) - 'wisp' has no page (adapted) | MERGE -> mysticism:lesser_elemental [medium, A10] |
| stextras | `gale_wisp` | Gale Wisp | spirit | wispfolk -> zephyr_wisp | - | Medium elemental (wind) (adapted) | MERGE -> mysticism:medium_elemental [medium, A10] |
| stextras | `zephyr_wisp` | Zephyr Wisp | spirit | gale_wisp -> divine_wisp | - | Greater elemental / Sylphide (adapted) | MERGE -> mysticism:greater_elemental [medium, A10] |
| stextras | `divine_wisp` | Divine Wisp | spirit | zephyr_wisp -> - | - | Divine elemental (adapted) | MERGE -> mysticism:divine_elemental [medium, A10] |

### 14 Angels / Fallen / Phantom (28)

| Mod | Id | Name | Family | From -> To | Birth pick | Lore (kind) | Action |
|---|---|---|---|---|---|---|---|
| mysticism | `lesser_angel` | Lesser Angel | angel | - -> greater_angel (aw: cherub) | birth pick (config) | Angel (adapted) | canonical target of A8 |
| mysticism | `greater_angel` | Greater Angel | angel | lesser_angel -> arch_angel (aw: cherub) | - | Angel (Power/Virtue) (adapted) | keep |
| mysticism | `arch_angel` | Arch Angel | angel | greater_angel -> cherub | - | Angel (Dominion/Throne) (adapted) | canonical target of A8 |
| mysticism | `cherub` | Cherub | angel | arch_angel -> seraph | - | Cherub (canon) | keep |
| mysticism | `seraph` | Seraph | angel | cherub -> - | - | Seraph (canon) | canonical target of A8 |
| mysticism | `fallen_lesser_angel` | Fallen Lesser Angel | angel | - -> fallen_greater_angel (aw: fallen_cherub) | - | Fallen (rank stage; wiki has only one 'Fallen') (adapted) | MERGE -> mysticism:lesser_fallen [medium, A9] |
| mysticism | `fallen_greater_angel` | Fallen Greater Angel | angel | fallen_lesser_angel -> fallen_arch_angel (aw: fallen_cherub) | - | Fallen (rank stage; wiki has only one 'Fallen') (adapted) | MERGE -> mysticism:greater_fallen [medium, A9] |
| mysticism | `fallen_arch_angel` | Fallen Arch Angel | angel | fallen_greater_angel -> fallen_cherub | - | Fallen (rank stage; wiki has only one 'Fallen') (adapted) | MERGE -> mysticism:arch_fallen [medium, A9] |
| mysticism | `fallen_cherub` | Fallen SoulAberration | angel | fallen_arch_angel -> fallen_seraph | - | Fallen (rank stage; wiki has only one 'Fallen') (adapted) | MERGE -> mysticism:fallen_lord [medium, A9] |
| mysticism | `fallen_seraph` | Fallen ReaperAberration | angel | fallen_cherub -> - | - | Fallen (Seraphim corrupted by magicules) (adapted) | MERGE -> mysticism:fallen [high, A9] |
| mysticism | `lesser_fallen` | Lesser Fallen | angel | - -> greater_fallen (aw: fallen_lord) | - | Fallen (rank stage; wiki has only one 'Fallen') (adapted) | canonical target of A9 |
| mysticism | `greater_fallen` | Greater Fallen | angel | lesser_fallen -> arch_fallen (aw: fallen_lord) | - | Fallen (rank stage; wiki has only one 'Fallen') (adapted) | canonical target of A9 |
| mysticism | `arch_fallen` | Arch Fallen | angel | greater_fallen -> fallen_lord | - | Fallen (rank stage; wiki has only one 'Fallen') (adapted) | canonical target of A9 |
| mysticism | `fallen_lord` | Fallen Lord | angel | arch_fallen -> fallen | - | Fallen (rank stage; wiki has only one 'Fallen') (adapted) | canonical target of A9 |
| mysticism | `fallen` | Fallen | angel | fallen_lord -> - | - | Fallen (Seraphim corrupted by magicules) (adapted) | canonical target of A8/A9 |
| mysticism | `phantom` | Phantom | spirit | - -> field_officer (aw: staff_officer) | birth pick (config) | Phantom (canon) | keep |
| mysticism | `field_officer` | Field Officer | human_like | phantom -> general (aw: staff_officer) | - | Phantom (field officer) (canon) | keep |
| mysticism | `general` | General | human_like | field_officer -> staff_officer | - | Phantom (general) (canon) | keep |
| mysticism | `staff_officer` | Staff Officer | human_like | general -> mystic_angel | - | Phantom (staff officer = Cherub equivalent) (canon) | keep |
| mysticism | `mystic_angel` | Mystic Angel | angel | staff_officer -> - | - | Mystic angel (canon) | keep |
| ascension | `angel` | Angel | angel | - -> archangel | birth pick (+Ascension mixin) | Angel (adapted) | MERGE -> mysticism:lesser_angel [high, A8] |
| ascension | `archangel` | Archangel | angel | angel -> seraphim | - | Archangel (listed non-canon under Angel) (adapted) | MERGE -> mysticism:arch_angel [high, A8] |
| ascension | `seraphim` | Seraphim | angel | archangel -> divine_angel, fallen_angel | - | Seraph (adapted) | MERGE -> mysticism:seraph [high, A8] |
| ascension | `divine_angel` | Divine Angel | angel | seraphim -> cosmic_deity | - | none (invented) | RE-PARENT under mysticism:seraph [A8] |
| ascension | `fallen_angel` | Fallen Angel | angel | seraphim -> chaotic_deity | - | Fallen (Seraphim corrupted by magicules) (adapted) | MERGE -> mysticism:fallen [high, A8] |
| ascension | `cosmic_deity` | Cosmic Deity | deity | divine_angel -> - | - | none (invented) | RE-PARENT under ascension:divine_angel [A8] |
| ascension | `chaotic_deity` | Chaotic Deity | deity | fallen_angel -> - | - | none (invented) | RE-PARENT under mysticism:fallen [A8] |
| horizons | `astral_archon` | Astral Archon | angel | empyrean_chimera -> - | - | Chimera (artificial magic beast; Battle/War chimera) (adapted) | keep |

### 15 Daemons / Dolls (11)

| Mod | Id | Name | Family | From -> To | Birth pick | Lore (kind) | Action |
|---|---|---|---|---|---|---|---|
| tensura | `lesser_daemon` | Lesser Daemon | daemon | - -> greater_daemon (aw: arch_daemon) | birth pick (config) | Lesser daemon (canon) | keep |
| tensura | `greater_daemon` | Greater Daemon | daemon | lesser_daemon -> arch_daemon | - | Greater daemon (canon) | keep |
| tensura | `arch_daemon` | Arch Daemon | daemon | greater_daemon -> daemon_lord | - | Archdaemon (canon) | keep |
| tensura | `daemon_lord` | Daemon Lord | daemon | arch_daemon -> devil_lord | - | Daemon lord (canon) | keep |
| tensura | `devil_lord` | Devil Lord | daemon | daemon_lord -> - | - | Devil lord (canon) | keep |
| mysticism | `greater_doll` | Greater Doll | doll | - -> arch_doll (aw: daemon_doll) | - | Doll (Greater daemon in a magisteel body; no own page) (adapted) | fix B8 |
| mysticism | `arch_doll` | Arch Doll | doll | greater_doll -> daemon_doll, chaos_doll | - | Arch doll (canon) | keep |
| mysticism | `chaos_doll` | Chaos Doll | doll | arch_doll -> chaos_metalloid | - | Chaos doll (canon) | keep |
| mysticism | `chaos_metalloid` | Chaos Metalloid | doll | chaos_doll -> - | - | Chaos metalloid (canon) | keep |
| mysticism | `daemon_doll` | Daemon Doll | doll | arch_doll -> devil_doll | - | none (addon-original doll tiers) (invented) | keep |
| mysticism | `devil_doll` | Devil Doll | doll | daemon_doll -> - | - | none (addon-original doll tiers) (invented) | keep |

### 16 Golems / Automata / Colossi / Lithoids (13)

| Mod | Id | Name | Family | From -> To | Birth pick | Lore (kind) | Action |
|---|---|---|---|---|---|---|---|
| horizons | `clay_golem` | Clay Golem | golem | - -> magic_golem | birth pick (+Horizons mixin) | Golem / Colossus (Elemental Colossus, Demon Colossus) (adapted) | keep |
| horizons | `magic_golem` | Magic Golem | golem | clay_golem -> living_construct | - | Golem / Colossus (Elemental Colossus, Demon Colossus) (adapted) | keep |
| horizons | `living_construct` | Living Construct | golem | magic_golem -> grand_automaton, iron_colossus | - | Golem / Colossus (Elemental Colossus, Demon Colossus) (adapted) | keep |
| horizons | `grand_automaton` | Grand Automaton | automaton | living_construct -> divine_automaton | - | Golem / Colossus (Elemental Colossus, Demon Colossus) (adapted) | keep |
| horizons | `iron_colossus` | Iron Colossus | golem | living_construct -> adamant_colossus | - | Golem / Colossus (Elemental Colossus, Demon Colossus) (adapted) | keep |
| horizons | `divine_automaton` | Divine Automaton | automaton | grand_automaton -> - | - | Golem / Colossus (Elemental Colossus, Demon Colossus) (adapted) | keep |
| horizons | `adamant_colossus` | Adamant Colossus | golem | iron_colossus -> - | - | Golem / Colossus (Elemental Colossus, Demon Colossus) (adapted) | keep |
| horizons | `eternal_colossus` | Eternal Colossus | golem | siege_chimera, undying_chimera -> eternal_behemoth | - | Chimera (artificial magic beast; Battle/War chimera) (adapted) | keep |
| horizons | `eternal_behemoth` | Eternal Behemoth | dragon | eternal_colossus -> - | - | Chimera (artificial magic beast; Battle/War chimera) (adapted) | keep |
| traddon | `shardling` | shardling | ? | - -> geode_golem | birth pick (config) | none (Traddon lithoid line) (invented) | keep |
| traddon | `geode_golem` | geode_golem | ? | shardling -> prism_knight | - | none (Traddon lithoid line) (invented) | keep |
| traddon | `prism_knight` | prism_knight | ? | geode_golem -> diamond_sovereign | - | none (Traddon lithoid line) (invented) | keep |
| traddon | `diamond_sovereign` | diamond_sovereign | ? | prism_knight -> - | - | none (Traddon lithoid line) (invented) | keep |

### 17 Plants (Treant / Dryad) (5)

| Mod | Id | Name | Family | From -> To | Birth pick | Lore (kind) | Action |
|---|---|---|---|---|---|---|---|
| horizons | `sproutling` | Sproutling | plant | - -> treant | birth pick (+Horizons mixin) | Treant/Dryad line (extra stages) (adapted) | keep |
| horizons | `treant` | Treant | treant | sproutling -> dryad | - | Treant (adapted) | keep |
| horizons | `dryad` | Dryad | plant | treant -> ancient_nature_spirit | - | Dryad (adapted) | keep |
| horizons | `ancient_nature_spirit` | Ancient Nature Spirit | treant | dryad -> world_tree_guardian | - | Treant/Dryad line (extra stages) (adapted) | keep |
| horizons | `world_tree_guardian` | World Tree Guardian | treant | ancient_nature_spirit -> - | - | Treant/Dryad line (extra stages) (adapted) | keep |

### 18 Undead (Wight / Skeleton / Zombie / Lich / Forgotten) (27)

| Mod | Id | Name | Family | From -> To | Birth pick | Lore (kind) | Action |
|---|---|---|---|---|---|---|---|
| tensura | `ghoul` | Ghoul | undead | - -> vampire (aw: vampire_lord) | birth pick (config) | none (mod original ghoul) (invented) | canonical target of A4 |
| tensura | `wight` | Wight | undead | - -> human, wight_king, ascension:cursed_mariner, ascension:zombie (aw: spirit_skeleton) | birth pick (config) | Wight (canon) | keep |
| tensura | `wight_king` | Wight King | undead | wight -> spirit_skeleton | - | Wight king (canon) | keep |
| tensura | `spirit_skeleton` | Spirit Skeleton | undead | wight_king -> divine_skeleton | - | Soul skeleton (canon) | keep |
| tensura | `divine_skeleton` | Divine Skeleton | undead | spirit_skeleton -> - | - | none (divine tier of Wight) (adapted) | keep |
| ascension | `zombie` | Zombie | undead | tensura:wight -> undead_skeleton | birth pick (+Ascension mixin) | Zombie (canon) | keep |
| ascension | `undead_skeleton` | Skeleton | undead | zombie -> skeleton_warrior, mage_skeleton | - | Skeleton (canon) | keep |
| ascension | `skeleton_warrior` | Skeleton Warrior | undead | undead_skeleton -> death_knight | - | Skeleton warrior (ISEKAI Chronicles) (adapted) | keep |
| ascension | `death_knight` | Death Knight | undead | skeleton_warrior -> dullahan | - | Death knight (canon) | keep |
| ascension | `dullahan` | Dullahan | undead | death_knight -> dark_lord_dullahan | - | none (invented) | keep |
| ascension | `dark_lord_dullahan` | Dark Lord Dullahan | undead | dullahan -> - | - | none (invented) | keep |
| ascension | `mage_skeleton` | Mage Skeleton | undead | undead_skeleton -> elder_lich | - | none (invented) | keep |
| ascension | `elder_lich` | Elder Lich | undead | mage_skeleton -> lich | - | none (invented) | keep |
| ascension | `lich` | Lich | undead | elder_lich -> lich_king | - | none (invented) | keep |
| ascension | `lich_king` | Lich King | undead | lich -> - | - | none (invented) | keep |
| ascension | `cursed_mariner` | Cursed Mariner | undead | tensura:wight -> cursed_dreadnaught | - | none (invented) | keep |
| ascension | `cursed_dreadnaught` | Cursed Dreadnaught | undead | cursed_mariner -> phantom_corsair | - | none (invented) | keep |
| ascension | `phantom_corsair` | Phantom Corsair | undead | cursed_dreadnaught -> davy_jones | - | none (invented) | keep |
| ascension | `davy_jones` | Davy Jones | undead | phantom_corsair -> - | - | none (invented) | keep |
| mysticism | `forgotten` | Forgotten | human_like | - -> remnant (aw: revenant) | birth pick (config) | none (addon-original) (invented) | keep |
| mysticism | `remnant` | Remnant | undead | forgotten -> empty, whole (aw: revenant) | - | none (addon-original) (invented) | keep |
| mysticism | `empty` | Empty | human_like | remnant -> revenant | - | none (addon-original) (invented) | keep |
| mysticism | `whole` | Whole | human_like | remnant -> ascended | - | none (addon-original) (invented) | keep |
| mysticism | `revenant` | Revenant | undead | empty -> divine_inferius | - | none (addon-original) (invented) | keep |
| mysticism | `ascended` | Ascended | human_like | whole -> divine_excelsius | - | none (addon-original) (invented) | keep |
| mysticism | `divine_inferius` | Divine Inferius | undead | revenant -> - | - | none (addon-original) (invented) | keep |
| mysticism | `divine_excelsius` | Divine Excelsius | angel | ascended -> - | - | none (addon-original) (invented) | keep |

### 19 Vampires / Bloodfiends / our Apex (18)

| Mod | Id | Name | Family | From -> To | Birth pick | Lore (kind) | Action |
|---|---|---|---|---|---|---|---|
| tensura | `vampire` | Vampire | vampire | ghoul, human -> vampire_overcomer (aw: vampire_lord) | Aspectual reincarnation (mastered) only | Vampire (canon) | canonical target of A4 |
| tensura | `vampire_overcomer` | Vampire Overcomer | vampire | vampire -> vampire_lord | - | Surmounter (canon) | canonical target of A4 |
| tensura | `vampire_lord` | Vampire Lord | vampire | vampire_overcomer -> divine_vampire | - | Vampire (ancestor tier; High blood) (adapted) | canonical target of A4 |
| tensura | `divine_vampire` | Divine Vampire | vampire | vampire_lord -> - | - | none (divine tier of Vampire) (adapted) | canonical target of A4 |
| ascension | `fledgling_bloodfiend` | Fledgling Bloodfiend | vampire | - -> kindred_bloodfiend | birth pick (+Ascension mixin) | Vampire (young) / Ghoul-like (adapted) | MERGE -> tensura:ghoul [medium, A4] |
| ascension | `kindred_bloodfiend` | Kindred Bloodfiend | vampire | fledgling_bloodfiend -> blood_noble | - | Vampire (adapted) | MERGE -> tensura:vampire [high, A4] |
| ascension | `blood_noble` | Blood Noble | vampire | kindred_bloodfiend -> elder_bloodfiend | - | Surmounter (adapted) | MERGE -> tensura:vampire_overcomer [medium, A4] |
| ascension | `elder_bloodfiend` | Elder Bloodfiend | vampire | blood_noble -> progenitor_bloodfiend | - | Vampire ancestor (adapted) | MERGE -> tensura:vampire_lord [medium, A4] |
| ascension | `progenitor_bloodfiend` | Progenitor Bloodfiend | vampire | elder_bloodfiend -> - | - | none (Divine vampire tier) (adapted) | MERGE -> tensura:divine_vampire [medium, A4] |
| ours | `primordial_vampire` | Primordial Vampire | apex | - -> - | - | none (our apex) (invented) | keep |
| ours | `elder_vampire` | Elder Vampire | apex | - -> - | - | none (our apex) (invented) | keep |
| ours | `primordial_hybrid` | Primordial Hybrid | apex | - -> - | - | none (our apex) (invented) | keep |
| ours | `moonblood_hybrid` | Moonblood Hybrid | apex | - -> - | - | none (our apex) (invented) | keep |
| ours | `ancestral_witch` | Ancestral Witch | apex | - -> - | - | none (our apex) (invented) | keep |
| ours | `void_siphon` | Void Siphon | apex | - -> - | - | none (our apex) (invented) | keep |
| ours | `tribrid_ascendant` | Tribrid Ascendant | apex | - -> - | - | none (our apex) (invented) | keep |
| ours | `eternal_hunter` | Eternal Hunter | apex | - -> - | - | none (our apex) (invented) | keep |
| ours | `alpha_primeval` | Primeval Alpha | apex | - -> - | - | none (our apex) (invented) | keep |

### 20 Sculk / Wardens (13)

| Mod | Id | Name | Family | From -> To | Birth pick | Lore (kind) | Action |
|---|---|---|---|---|---|---|---|
| mysticism | `sculk_worm` | Sculk Worm | sculk | - -> soul_shrieker, molten_perforator, charged_perforator (aw: soul_aberration) | birth pick (config) | none (Minecraft Warden crossover) (crossover) | keep |
| mysticism | `soul_shrieker` | Soul Shrieker | sculk | sculk_worm -> warden (aw: soul_aberration) | - | none (Minecraft Warden crossover) (crossover) | keep |
| mysticism | `warden` | Warden | warden | soul_aberration, soul_shrieker -> soul_aberration | - | none (Minecraft Warden crossover) (crossover) | keep |
| mysticism | `soul_aberration` | Soul Aberration | warden | warden -> reaper_aberration, warden | - | none (Minecraft Warden crossover) (crossover) | keep |
| mysticism | `reaper_aberration` | Reaper Aberration | warden | soul_aberration -> - | - | none (Minecraft Warden crossover) (crossover) | keep |
| mysticism | `molten_perforator` | Molten Perforator | sculk | sculk_worm -> magma_worm (aw: enflamed_aberration) | - | none (Minecraft Warden crossover) (crossover) | keep |
| mysticism | `magma_worm` | Magma Worm | sculk | molten_perforator -> enflamed_aberration | - | none (Minecraft Warden crossover) (crossover) | keep |
| mysticism | `enflamed_aberration` | Enflamed Aberration | warden | magma_worm -> violence_deity | - | none (Minecraft Warden crossover) (crossover) | keep |
| mysticism | `violence_deity` | Violence Deity | deity | enflamed_aberration -> - | - | none (Minecraft Warden crossover) (crossover) | keep |
| mysticism | `charged_perforator` | Charged Perforator | sculk | sculk_worm -> overloading_worm (aw: lightning_aberration) | - | none (Minecraft Warden crossover) (crossover) | keep |
| mysticism | `overloading_worm` | Overloading Worm | sculk | charged_perforator -> lightning_aberration | - | none (Minecraft Warden crossover) (crossover) | keep |
| mysticism | `lightning_aberration` | Lightning Aberration | warden | overloading_worm -> dissonance_deity | - | none (Minecraft Warden crossover) (crossover) | keep |
| mysticism | `dissonance_deity` | Dissonance Deity | deity | lightning_aberration -> - | - | none (Minecraft Warden crossover) (crossover) | keep |

### 21 Chimera (26)

| Mod | Id | Name | Family | From -> To | Birth pick | Lore (kind) | Action |
|---|---|---|---|---|---|---|---|
| horizons | `chimeran` | Chimeran | chimera | - -> feral_chimeran, carapace_chimeran, mystic_chimeran, adaptive_chimeran | birth pick (+Horizons mixin) | Chimera (artificial magic beast; Battle/War chimera) (adapted) | keep |
| horizons | `feral_chimeran` | Feral Chimeran | chimera | chimeran -> predator_chimera, venom_chimera | - | Chimera (artificial magic beast; Battle/War chimera) (adapted) | keep |
| horizons | `carapace_chimeran` | Carapace Chimeran | chimera | chimeran -> adamant_chimera, regenerator_chimera | - | Chimera (artificial magic beast; Battle/War chimera) (adapted) | keep |
| horizons | `adamant_chimera` | Adamant Chimera | chimera | carapace_chimeran -> siege_chimera | - | Chimera (artificial magic beast; Battle/War chimera) (adapted) | keep |
| horizons | `regenerator_chimera` | Regenerator Chimera | chimera | carapace_chimeran -> undying_chimera | - | Chimera (artificial magic beast; Battle/War chimera) (adapted) | keep |
| horizons | `mystic_chimeran` | Mystic Chimeran | chimera | chimeran -> ether_chimera, soul_chimera | - | Chimera (artificial magic beast; Battle/War chimera) (adapted) | keep |
| horizons | `adaptive_chimeran` | Adaptive Chimeran | chimera | chimeran -> sky_chimera, abyss_chimera | - | Chimera (artificial magic beast; Battle/War chimera) (adapted) | keep |
| horizons | `predator_chimera` | Predator Chimera | chimera | feral_chimeran -> apex_chimera | - | Chimera (artificial magic beast; Battle/War chimera) (adapted) | keep |
| horizons | `venom_chimera` | Venom Chimera | chimera | feral_chimeran -> plague_chimera | - | Chimera (artificial magic beast; Battle/War chimera) (adapted) | keep |
| horizons | `ether_chimera` | Ether Chimera | chimera | mystic_chimeran -> arcane_chimera | - | Chimera (artificial magic beast; Battle/War chimera) (adapted) | keep |
| horizons | `soul_chimera` | Soul Chimera | chimera | mystic_chimeran -> astral_chimera | - | Chimera (artificial magic beast; Battle/War chimera) (adapted) | keep |
| horizons | `sky_chimera` | Sky Chimera | chimera | adaptive_chimeran -> tempest_chimera | - | Chimera (artificial magic beast; Battle/War chimera) (adapted) | keep |
| horizons | `abyss_chimera` | Abyss Chimera | chimera | adaptive_chimeran -> leviathan_chimera | - | Chimera (artificial magic beast; Battle/War chimera) (adapted) | keep |
| horizons | `apex_chimera` | Apex Chimera | chimera | predator_chimera -> calamity_chimera | - | Chimera (artificial magic beast; Battle/War chimera) (adapted) | keep |
| horizons | `plague_chimera` | Plague Chimera | chimera | venom_chimera -> calamity_chimera | - | Chimera (artificial magic beast; Battle/War chimera) (adapted) | keep |
| horizons | `siege_chimera` | Siege Chimera | chimera | adamant_chimera -> eternal_colossus | - | Chimera (artificial magic beast; Battle/War chimera) (adapted) | keep |
| horizons | `undying_chimera` | Undying Chimera | chimera | regenerator_chimera -> eternal_colossus | - | Chimera (artificial magic beast; Battle/War chimera) (adapted) | keep |
| horizons | `arcane_chimera` | Arcane Chimera | chimera | ether_chimera -> empyrean_chimera | - | Chimera (artificial magic beast; Battle/War chimera) (adapted) | keep |
| horizons | `astral_chimera` | Astral Chimera | chimera | soul_chimera -> empyrean_chimera | - | Chimera (artificial magic beast; Battle/War chimera) (adapted) | keep |
| horizons | `tempest_chimera` | Tempest Chimera | chimera | sky_chimera -> primordial_chimera | - | Chimera (artificial magic beast; Battle/War chimera) (adapted) | keep |
| horizons | `leviathan_chimera` | Leviathan Chimera | chimera | abyss_chimera -> primordial_chimera | - | Chimera (artificial magic beast; Battle/War chimera) (adapted) | keep |
| horizons | `calamity_chimera` | Calamity Chimera | chimera | apex_chimera, plague_chimera -> chimera_overlord | - | Chimera (artificial magic beast; Battle/War chimera) (adapted) | keep |
| horizons | `empyrean_chimera` | Empyrean Chimera | chimera | arcane_chimera, astral_chimera -> astral_archon | - | Chimera (artificial magic beast; Battle/War chimera) (adapted) | keep |
| horizons | `primordial_chimera` | Primordial Chimera | chimera | leviathan_chimera, tempest_chimera -> tempest_leviathan | - | Chimera (artificial magic beast; Battle/War chimera) (adapted) | keep |
| horizons | `chimera_overlord` | Chimera Overlord | chimera | calamity_chimera -> - | - | Chimera (artificial magic beast; Battle/War chimera) (adapted) | keep |
| horizons | `tempest_leviathan` | Tempest Leviathan | dragon | primordial_chimera -> - | - | Chimera (artificial magic beast; Battle/War chimera) (adapted) | keep |

### 22 Phoenix (9)

| Mod | Id | Name | Family | From -> To | Birth pick | Lore (kind) | Action |
|---|---|---|---|---|---|---|---|
| horizons | `lesser_phoenix` | Lesser Phoenix | phoenix | - -> phoenix | birth pick (+Horizons mixin) | none (Phoenix is not a Tensura species) (invented) | keep |
| horizons | `phoenix` | Phoenix | phoenix | lesser_phoenix -> greater_phoenix | - | none (Phoenix is not a Tensura species) (invented) | keep |
| horizons | `greater_phoenix` | Greater Phoenix | phoenix | phoenix -> inferno_phoenix, dawn_phoenix | - | none (Phoenix is not a Tensura species) (invented) | keep |
| horizons | `inferno_phoenix` | Inferno Phoenix | phoenix | greater_phoenix -> blazing_phoenix | - | none (Phoenix is not a Tensura species) (invented) | keep |
| horizons | `dawn_phoenix` | Dawn Phoenix | phoenix | greater_phoenix -> radiant_phoenix | - | none (Phoenix is not a Tensura species) (invented) | keep |
| horizons | `blazing_phoenix` | Blazing Phoenix | phoenix | inferno_phoenix -> solar_phoenix | - | none (Phoenix is not a Tensura species) (invented) | keep |
| horizons | `radiant_phoenix` | Radiant Phoenix | phoenix | dawn_phoenix -> eternal_phoenix | - | none (Phoenix is not a Tensura species) (invented) | keep |
| horizons | `solar_phoenix` | Solar Phoenix | phoenix | blazing_phoenix -> - | - | none (Phoenix is not a Tensura species) (invented) | keep |
| horizons | `eternal_phoenix` | Eternal Phoenix | phoenix | radiant_phoenix -> - | - | none (Phoenix is not a Tensura species) (invented) | keep |

### 23 Human / Elf / Dwarf / Merfolk (+ Restricted human) (23)

| Mod | Id | Name | Family | From -> To | Birth pick | Lore (kind) | Action |
|---|---|---|---|---|---|---|---|
| tensura | `human` | Human | human_like | wight -> enlightened_human, vampire (aw: human_saint) | birth pick (config) | Human (canon) | canonical target of A13 |
| tensura | `enlightened_human` | Enlightened Human | human_like | human -> human_saint | - | Enlightened (canon) | canonical target of A13 |
| tensura | `human_saint` | Human Saint | human_like | enlightened_human -> divine_human | - | Saint (canon) | canonical target of A13 |
| tensura | `divine_human` | Divine Human | human_like | human_saint -> - | - | Divine human (canon) | canonical target of A13 |
| tensura | `elf` | Elf | human_like | - -> enlightened_elf (aw: elf_saint) | birth pick (config) | Elf (canon) | keep |
| tensura | `enlightened_elf` | Enlightened Elf | human_like | elf -> elf_saint | - | Enlightened (adapted) | keep |
| tensura | `elf_saint` | Elf Saint | human_like | enlightened_elf -> tensurahorizons:ascendant_elf | - | Saint (adapted) | keep |
| tensura | `divine_elf` | Divine Elf | human_like | tensurahorizons:ascendant_elf -> - | - | Divine (elf) - no page (adapted) | keep |
| tensura | `dwarf` | Dwarf | human_like | - -> enlightened_dwarf (aw: dwarf_saint) | birth pick (config) | Dwarf (canon) | keep |
| tensura | `enlightened_dwarf` | Enlightened Dwarf | human_like | dwarf -> dwarf_saint | - | Enlightened (adapted) | keep |
| tensura | `dwarf_saint` | Dwarf Saint | human_like | enlightened_dwarf -> tensurahorizons:runeforged_dwarf | - | Saint (adapted) | keep |
| tensura | `divine_dwarf` | Divine Dwarf | human_like | tensurahorizons:runeforged_dwarf -> - | - | Divine (dwarf) - no page (adapted) | keep |
| tensura | `merfolk` | Merfolk | human_like | - -> enlightened_merfolk (aw: merfolk_saint) | birth pick (config) | Merfolk (canon) | keep |
| tensura | `enlightened_merfolk` | Enlightened Merfolk | human_like | merfolk -> merfolk_saint | - | Enlightened (adapted) | keep |
| tensura | `merfolk_saint` | Merfolk Saint | human_like | enlightened_merfolk -> tensurahorizons:tide_sovereign | - | Saint (adapted) | keep |
| tensura | `divine_fish` | Divine Fish | human_like | tensurahorizons:tide_sovereign -> - | - | Divine (merfolk) - no page (adapted) | keep |
| horizons | `ascendant_elf` | Ascendant Elf | human_like | tensura:elf_saint -> tensura:divine_elf | - | none (stage between Elf saint and Divine elf) (invented) | keep |
| horizons | `runeforged_dwarf` | Runeforged Dwarf | human_like | tensura:dwarf_saint -> tensura:divine_dwarf | - | none (stage between Dwarf saint and Divine dwarf) (invented) | keep |
| horizons | `tide_sovereign` | Tide Sovereign | human_like | tensura:merfolk_saint -> tensura:divine_fish | - | none (stage between Merfolk saint and Divine) (invented) | keep |
| mysticism | `restricted_human` | Restricted Human | human_like | - -> restricted_saint (aw: bound_enlightenment) | birth pick (config) | Human (Jujutsu-Kaisen flavour) (adapted) | MERGE -> tensura:human [low, A13] |
| mysticism | `restricted_saint` | Restricted Saint | human_like | restricted_human -> bound_enlightenment | - | Saint (Jujutsu-Kaisen flavour) (adapted) | MERGE -> tensura:human_saint [low, A13] |
| mysticism | `bound_enlightenment` | Bound Enlightenment | human_like | restricted_saint -> heavenly_restriction | - | Enlightened (Jujutsu-Kaisen flavour) (adapted) | MERGE -> tensura:enlightened_human [low, A13] |
| mysticism | `heavenly_restriction` | Heavenly Restriction | human_like | bound_enlightenment -> - | - | Divine human (Jujutsu-Kaisen flavour) (adapted) | MERGE -> tensura:divine_human [low, A13] |

### 24 Giants (5)

| Mod | Id | Name | Family | From -> To | Birth pick | Lore (kind) | Action |
|---|---|---|---|---|---|---|---|
| tensura | `giant` | Giant | giant | - -> tensurahorizons:greater_giant | birth pick (config) | Giant (canon) | keep |
| tensura | `ancient_giant` | Ancient Giant | giant | tensurahorizons:greater_giant -> tensurahorizons:titan | - | True giant / ancient giant (adapted) | keep |
| tensura | `divine_giant` | Divine Titan | giant | tensurahorizons:titan -> - | - | Divine giant (canon) | keep |
| horizons | `greater_giant` | Greater Giant | giant | tensura:giant -> tensura:ancient_giant | - | Giant (extra stage) (invented) | keep |
| horizons | `titan` | Titan | giant | tensura:ancient_giant -> tensura:divine_giant | - | True giant (adapted) | keep |

### 25 Beholders / Gazers (6)

| Mod | Id | Name | Family | From -> To | Birth pick | Lore (kind) | Action |
|---|---|---|---|---|---|---|---|
| ascension | `gazer` | Gazer | beholder | - -> spectator_gazer | birth pick (+Ascension mixin) | none (Beholder is D&D) (crossover) | keep |
| ascension | `spectator_gazer` | Spectator | beholder | gazer -> mindwitness | - | none (D&D) (crossover) | keep |
| ascension | `mindwitness` | Mindwitness | beholder | spectator_gazer -> gauth | - | none (D&D) (crossover) | keep |
| ascension | `gauth` | Gauth | beholder | mindwitness -> beholder | - | none (D&D) (crossover) | keep |
| ascension | `beholder` | Beholder | beholder | gauth -> death_tyrant | - | none (D&D) (crossover) | keep |
| ascension | `death_tyrant` | Death Tyrant | beholder | beholder -> - | - | none (D&D) (crossover) | keep |

## E. Sources, failed fetches, unverified

- Wiki: `https://tensura.fandom.com/api.php?action=parse&page=...&prop=wikitext` worked (about 260 pages parsed; infobox prev/next used). Key pages: Species (hierarchy), Dragonewt, Dragonoid, Lizardman, Ogre, Kijin, Oni, Orc, High orc, Goblin, Hobgoblin, Direwolf, Tempest wolf, Insectar, Angel, Cherub, Seraph, Phantom, Mystic fox, Ninetail, Soul beast, Elemental, Lesser/Greater daemon, Archdaemon, Daemon lord, Devil lord, Arch doll, Chaos doll, Chaos metalloid, Wight, Wight king, Soul skeleton, Vampire, Surmounter, Giant, True giant, Harpy, Dwarf, Elf, Human, Saint.
- **Wiki titles that do not exist (MediaWiki `missingtitle`)**: Races, Evolution, Ghoul, Beast Lord, Elemental Spirits, Lesser Daemon, Greater Daemon, Arch Daemon (the wiki uses 'Lesser daemon', 'Greater daemon', 'Archdaemon'), Fox, Kitsune, Monkey, Phoenix, Lich, Dullahan, Djinn, Taratect, Arachne, Spider, Fallen angel, Naga, Serpent, Frog, Beholder, Gazer, Dragon Lord (exists as 'Dragon lord'), Spirit Beast (exists as 'Soul beast'), Divine Dragon (exists as 'Divine dragon'), Metal slime, Divine giant, Divine devil, Cyclops, Fairy, Sprite. About 360 more titles in the first batch were list fragments of the Species page, not page names, and returned nothing. Races whose lore says 'none' are those without a page.
- Mod pages: Modrinth search API worked (found Tensura: Reincarnated, Mysticism, STExtras, KumoDesu, Ascension as `simply-tensura-addon`, Shin's Tensura Race Models, ...). CurseForge pages fetched: Tensura Horizons, KumoDesu, Tensura Reincarnated (description text only; Horizons and KumoDesu list their trees). CurseForge `slime-throne-extras` returned 403 (Cloudflare); `tensura-ascension` and `mysticism-tensura` slugs returned 404. `tensura-reincarnated.fandom.com` does not exist: no separate Tensura Reincarnated wiki was found.
- Extraction caveats: Horizons Wyvern/Phoenix/Living/Wild/bridge trees were rebuilt from switch tables and enum data, not from per-race classes. Mixin edges (17) are applied from the mixin class names and referenced races; conditions inside them (requirements, kills, items) were not read. Mysticism `EvolutionHandler` and `AbilityHandler` edges are described, not added to the graph. `getEvolutionRequirements` of every race was not read: requirements (EP, kills, items, biome, possession) are not in the tables.
- Tensura's `WightRace.getNextEvolutions` lists `tensura:human` and `HumanRace` lists `tensura:vampire`; conditions unknown. Extra Tensura-side quirk: `hobgoblin -> ogre` is real (matches the wiki), `hobgoblin_saint -> divine_oni` is not.
- Display names come from `tools/race_forms/race_lang.json`; the four Traddon races have no lang entry and no `race_forms` family.
- Recommendations are lore-based and judgement-based; rows marked low are the weakest (stage tiers for djinn/wisp/wyrm, restricted human, ogre tiers).