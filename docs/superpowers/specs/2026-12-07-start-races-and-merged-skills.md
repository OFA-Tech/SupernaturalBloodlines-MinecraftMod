# Starting races and merged-race skills (2026-12-07)

Read-only research. Sources: the jars in the CurseForge instance (javap on race classes, mixins, config classes, tag JSON, lang), the instance `config/` folder, the repo, `docs/superpowers/specs/2026-12-07-race-merge-audit.md` (13 groups, 85 merges) and the Tensura wiki dump from that audit. Nothing was run in game. Scripts and raw output: `C:\Users\caiom\AppData\Local\Temp\opencode\rma\` (`ex4.json` = per-race skills/stats/tags, `gen_tables.md` = the section 2 appendix, `master.json` = evolution graph).

---

# 1. Starting races

## 1.1 The effective pool: 44 races (30 config + 7 Ascension + 7 Horizons)

A new player's selection menu and its "Random" button use the same set (`startingRaces` and `randomRaces` are identical in the config). Counted on this instance:

| Source | Count | Where it lives |
|---|---|---|
| `config/tensura/reincarnation_config.toml` `[Races] startingRaces` / `randomRaces` | 30 | includes the races Mysticism (10), Kumodesu (1), Traddon (1) and STExtras (3) appended to it |
| Ascension mixin | 7 | `ascension-races.toml`, appended at runtime |
| Horizons mixin | 7 | hard-coded, appended at runtime |
| **Total** | **44** | |

The Aspectual magic [Reincarnation] uses other lists: `reincarnationRaces` (18 entries now), `reincarnationRandomRaces` (12, Tensura base races only), `reincarnationRacesMastered` (25) and `reincarnationRandomRacesMastered` (15). Horizons adds its 7 to all six lists. Not new-player picks, but mid-level races are reachable there: **`tensura:hobgoblin`, `tensura:high_orc`, `tensura:dragonewt`, `tensura:vampire`** are mastered-Aspectual-only picks (stage 2 of their lines; correct first stages goblin / orc / lizardman / ghoul).

## 1.2 Every start race (stage = position in its line, from the registered `getPreviousEvolutions` / `getNextEvolutions` data)

"Stage 1 of N" = no previous stage in the mod data; N = longest chain from there. **MID** = the data has a previous stage.

| # | Mod | Id | Name | Line | Stage in line | Added by | Note |
|---|---|---|---|---|---|---|---|
| 1 | tensura | `tensura:beastfolk` | Beastfolk | Beastfolk -> Beast Lord -> Spirit Beast -> Divine Beast ... | 1 of 6 | config list (Tensura default) |  |
| 2 | tensura | `tensura:harpy` | Harpy | Harpy -> Harpy Queen -> Harpy Empress -> Spirit Bird -> Divine Bird | 1 of 5 | config list (Tensura default) |  |
| 3 | tensura | `tensura:ogre` | Ogre | Goblin -> Hobgoblin -> Ogre -> Kijin/Enlightened -> Oni ... | MID: stage 3 of 7 (data prev = hobgoblin; wiki Ogre prev = Hobgoblin/Goblina) | config list (Tensura default) | first stage = tensura:goblin (already a start). Tensura default pick, own `ogre_config.toml`. |
| 4 | tensura | `tensura:goblin` | Goblin | Goblin -> Hobgoblin -> Enlightened Hobgoblin -> Hobgoblin Saint -> Divine Oni ... | 1 of 7 | config list (Tensura default) |  |
| 5 | tensura | `tensura:giant` | Giant | Giant -> Greater giant(H) -> Ancient -> Titan(H) -> Divine giant | 1 of 5 | config list (Tensura default) | Horizons mixins insert greater_giant/titan. |
| 6 | tensura | `tensura:orc` | Orc | Orc -> High Orc -> Spirit Boar -> Divine Boar ... | 1 of 6 | config list (Tensura default) |  |
| 7 | tensura | `tensura:lizardman` | Lizardman | Lizardman -> Dragonewt -> True Dragonewt -> Divine Dragon ... | 1 of 7 | config list (Tensura default) |  |
| 8 | tensura | `tensura:merfolk` | Merfolk | Merfolk -> Enlightened Merfolk -> Merfolk Saint -> Tide Sovereign -> Divine Fish | 1 of 5 | config list (Tensura default) |  |
| 9 | tensura | `tensura:elf` | Elf | Elf -> Enlightened Elf -> Elf Saint -> Ascendant Elf -> Divine Elf | 1 of 5 | config list (Tensura default) |  |
| 10 | tensura | `tensura:human` | Human | Human -> Enlightened -> Saint -> Divine | 1 (data quirk: tensura:wight lists human in getNextEvolutions) | config list (Tensura default) | plain first stage in the wiki; the wight->human edge is a Tensura quirk, not a mid start. |
| 11 | tensura | `tensura:dwarf` | Dwarf | Dwarf -> Enlightened Dwarf -> Dwarf Saint -> Runeforged Dwarf -> Divine Dwarf | 1 of 5 | config list (Tensura default) |  |
| 12 | tensura | `tensura:slime` | Slime | Slime -> Greater Slime -> Demon Slime -> God Slime ... | 1 of 5 | config list (Tensura default) |  |
| 13 | tensura | `tensura:ghoul` | Ghoul | Ghoul -> Vampire -> Overcomer -> Lord -> Divine vampire | 1 of 5 | config list (Tensura default) | Tensura-mod original first stage (wiki Vampire has no prev). |
| 14 | tensura | `tensura:wight` | Wight | Wight -> Wight King -> ... (+ zombie/cursed_mariner from Ascension) | 1 of 7 | config list (Tensura default) |  |
| 15 | tensura | `tensura:lesser_daemon` | Lesser Daemon | Lesser Daemon -> Greater Daemon -> Arch Daemon -> Daemon Lord -> Devil Lord | 1 of 5 | config list (Tensura default) |  |
| 16 | ascension | `ascension:angel` | Angel | Angel -> Archangel -> Seraphim -> Divine angel / Fallen angel | 1 of 5 | Ascension mixin (ascension-races.toml enabled) | FIRST STAGE (no prev in data, matches wiki Angel base). See angel finding. |
| 17 | ascension | `ascension:frog` | Frog | Frog -> Giant Frog -> Poison Toad -> Swamp Sovereign -> Bog Ancient ... | 1 of 6 | Ascension mixin (ascension-races.toml enabled) |  |
| 18 | ascension | `ascension:fledgling_bloodfiend` | Fledgling Bloodfiend | Fledgling -> Kindred -> Blood noble -> Elder -> Progenitor | 1 of 5 | Ascension mixin (ascension-races.toml enabled) | first stage (= Ghoul tier of the Tensura vampire line). |
| 19 | ascension | `ascension:whisper_djinn` | Whisper Djinn | Whisper -> Trickster/Phantom -> Royal/Wishbound -> ... -> Omniversal (10) | 1 of 10 | Ascension mixin (ascension-races.toml enabled) |  |
| 20 | ascension | `ascension:gazer` | Gazer | Gazer -> Spectator -> Mindwitness -> Gauth -> Beholder ... | 1 of 6 | Ascension mixin (ascension-races.toml enabled) |  |
| 21 | ascension | `ascension:monkey` | Monkey | Monkey -> Monkey Warrior -> Monkey Martial Artist -> Monkey King -> Divine King ... | 1 of 6 | Ascension mixin (ascension-races.toml enabled) |  |
| 22 | ascension | `ascension:zombie` | Zombie | Wight -> Zombie -> Undead skeleton -> Lich/Dullahan ... | MID: stage 2 of 7 (child of tensura:wight via MixinWightRace) | Ascension mixin (ascension-races.toml enabled) | first stage = tensura:wight (a start already). Either drop zombie from `ascension-races.toml` (enabled=false) or drop the wight->zombie edge. |
| 23 | mysticism | `mysticism:insect` | Insect | Insect -> (random base ant/beetle/centipede/mantis/scorpion/wasp) -> subtype -> Insectar -> Soul insect -> Divine | placeholder: 1, but SET_RACE re-rolls it into one of 6 base races | config list, auto-added by Mysticism | the six bases are roots (stage 1 of their sub-line); `insect` has no next list. Not mid-level, but the player never stays `insect`. |
| 24 | mysticism | `mysticism:forgotten` | Forgotten | Forgotten -> Remnant -> ... -> Ascended -> Divine excelsius | 1 of 5 | config list, auto-added by Mysticism |  |
| 25 | mysticism | `mysticism:lesser_elemental` | Lesser Elemental | Lesser -> Medium -> Greater -> Elemental lord -> Divine elemental | 1 of 5 | config list, auto-added by Mysticism | first stage (wiki Lesser elemental, prev N/A). |
| 26 | mysticism | `mysticism:lesser_angel` | Lesser Angel | Lesser -> Greater -> Arch -> Cherub -> Seraph | 1 of 5 | config list, auto-added by Mysticism | FIRST STAGE (no prev in data, matches wiki Angel base). See angel finding. |
| 27 | mysticism | `mysticism:phantom` | Phantom | Phantom -> Field officer -> General -> Staff officer -> Mystic angel | 1 of 5 | config list, auto-added by Mysticism | root; wiki Phantom is a parallel race of Angel, not a later angel stage. |
| 28 | mysticism | `mysticism:dragonoid` | Dragonoid | Dragonoid -> True Dragonoid | 1 of 2 | config list, auto-added by Mysticism | LORE mismatch: wiki Dragonoid = unique Milim (Special S). Tier-wise it is the Dragonewt tier; correct first stage = tensura:lizardman (-> dragonewt). |
| 29 | mysticism | `mysticism:sculk_worm` | Sculk Worm | Sculk worm -> Shrieker/Perforators -> ... -> Warden | 1 of 5 | config list, auto-added by Mysticism |  |
| 30 | mysticism | `mysticism:direwolf` | Direwolf | Direwolf -> X fang -> (mystical X fang) -> X spirit wolf -> Divine wolf | 1 of 5 | config list, auto-added by Mysticism |  |
| 31 | mysticism | `mysticism:attuned_wyrm` | Attuned Wyrm | Attuned -> Lesser pyre/glacier -> Greater -> ... (13 races) | 1 of 5 | config list, auto-added by Mysticism | first stage; wiki equivalent Lesser dragon (Wyvern/Basilisk). |
| 32 | mysticism | `mysticism:restricted_human` | Restricted Human | Restricted human -> Saint -> Bound enlightenment -> Heavenly restriction | 1 of 4 | config list, auto-added by Mysticism | first stage of its own mechanic line. |
| 33 | tensura_kumodesu | `tensura_kumodesu:small_lesser_taratect` | Small Lesser Taratect | Small lesser taratect -> ... -> Zana Horowa -> Arachne | 1 of 8 | config list, auto-added by Kumodesu | first stage (the ogre line of the same mod has no such link). |
| 34 | stextras | `stextras:kobold` | Kobold | Kobold -> Kobold trader -> ... (5) | 1 of 5 | config list, auto-added by STExtras patcher |  |
| 35 | stextras | `stextras:mystic_fox` | Mystic Fox | Mystic fox -> Soul beast -> Ninetail -> Divine fox | 1 of 4 | config list, auto-added by STExtras patcher | first stage in data; wiki rank is already S~Special S (high-tier start). |
| 36 | stextras | `stextras:wispfolk` | Wispfolk | Wispfolk -> Gale wisp -> Zephyr wisp -> Divine wisp | 1 of 4 | config list, auto-added by STExtras patcher |  |
| 37 | tensurahorizons | `tensurahorizons:chimeran` | Chimeran | Chimeran -> Feral Chimeran -> Predator Chimera -> Apex Chimera -> Calamity Chimera ... | 1 of 6 | Horizons mixin (no switch) |  |
| 38 | tensurahorizons | `tensurahorizons:lesser_wyvern` | Lesser Wyvern | Lesser Wyvern -> Greater Wyvern -> Dragon -> Sky Dragon -> Lightning Dragon ... | 1 of 6 | Horizons mixin (no switch) |  |
| 39 | tensurahorizons | `tensurahorizons:lesser_phoenix` | Lesser Phoenix | Lesser Phoenix -> Phoenix -> Greater Phoenix -> Inferno Phoenix -> Blazing Phoenix ... | 1 of 6 | Horizons mixin (no switch) |  |
| 40 | tensurahorizons | `tensurahorizons:clay_golem` | Clay Golem | Clay Golem -> Magic Golem -> Living Construct -> Grand Automaton -> Divine Automaton | 1 of 5 | Horizons mixin (no switch) |  |
| 41 | tensurahorizons | `tensurahorizons:sproutling` | Sproutling | Sproutling -> Treant -> Dryad -> Ancient Nature Spirit -> World Tree Guardian | 1 of 5 | Horizons mixin (no switch) |  |
| 42 | tensurahorizons | `tensurahorizons:serpentfolk` | Serpentfolk | Serpentfolk -> Greater Serpentfolk -> Naga -> Venom Sovereign -> Crowned Basilisk | 1 of 5 | Horizons mixin (no switch) |  |
| 43 | tensurahorizons | `tensurahorizons:arachnid` | Arachnid | Arachnid -> Greater Arachnid -> Arachne -> Brood Sovereign -> Eclipse Broodmother | 1 of 5 | Horizons mixin (no switch) |  |
| 44 | traddon | `traddon:shardling` | shardling | Shardling -> Geode golem -> Prism knight -> Diamond sovereign | 1 of 4 | config list, auto-added by Traddon |  |

## 1.3 Mid-level starts (flagged)

Hard flags in the 44 (the data itself has a previous stage):

| Race | Stage | Correct first stage | Comment |
|---|---|---|---|
| `tensura:ogre` | 3 of 7 (goblin -> hobgoblin -> ogre) | `tensura:goblin` (already a start) | Tensura's own default. Wiki Ogre prev = Hobgoblin/Goblina, so lore agrees it is not a first stage. Ogre has its own config and `hasGuaranteeElemental`. Remove from the lists if "no mid-level starts" is strict. |
| `ascension:zombie` | 2 of 7 (wight -> zombie) | `tensura:wight` (already a start) | `MixinWightRace` makes zombie a child of Wight, while Ascension also injects it as a base race (starting EP 500-1000). Fix by `enabled=false` for zombie in `ascension-races.toml` (keeps it reachable from Wight) or by dropping the Wight child edge. |

Tier-vs-lore flags (stage 1 in the data, higher tier by lore):

| Race | Data | Lore | Correct first stage |
|---|---|---|---|
| `mysticism:dragonoid` | stage 1 of 2 | Wiki: Dragonoid = Milim only (Special S), a divine hybrid. Tier-wise it is a Dragonewt. | `tensura:lizardman` (-> dragonewt -> true dragonewt). Remove from all lists. |
| `stextras:mystic_fox` | stage 1 of 4 | Wiki rank S ~ Special S already; its soul_beast/ninetail are higher | keep; no lower race exists |
| `mysticism:insect` | placeholder | rerolled on SET_RACE into one of six base races | the six bases are the real stage 1 |

Mastered-Aspectual-only mid picks (not new-player): `tensura:hobgoblin` (first = goblin), `tensura:high_orc` (orc), `tensura:dragonewt` (lizardman), `tensura:vampire` (ghoul).

Everything else (the other 42 of 44) is a registered root: no previous stage in the mod data and no previous page in the wiki. `tensura:human` shows a data quirk (Wight's `getNextEvolutions` lists human), not a mid start.

## 1.4 Angel finding

- `ascension:angel`: no previous stage; next = archangel -> seraphim -> divine_angel | fallen_angel. First stage. Its class extends Tensura's `HarpyRace`: HOLY alignment, +80 max HP (config), flight through the harpy upward boost (1.2), skills angel_wings (glide), light_transform; physical body (no `spiritual` tag).
- `mysticism:lesser_angel`: no previous stage; next = greater_angel -> arch_angel -> cherub -> seraph (awakening to cherub). First stage. Its lang text is the wiki Angel paragraph. Tags `spawn_as_spiritual` + `spiritual` + `has_creative_flight`, respawn dimension Elemental Realm, skills magic_resistance / possession / light_manipulation.
- Wiki: base race Angel (B+) -> Power -> Virtue -> Dominion -> Throne -> Cherub -> Seraph; "Archangel" is only a non-canon `next`. So **neither is mid-level**; the Mysticism ladder simply names the ranks differently (lesser/greater/arch = Angel..Throne). The real lore difference is the body: wiki angels are incorporeal spiritual life-forms that incarnate; Mysticism models that (spawn spiritual), Ascension models an already incarnated angel.
- Fallen / phantom: wiki says an angel exposed to Otherworld magicules becomes a **Phantom** (parallel race, B ~ Special S) and a high-ranking angel that loses its purpose becomes a **Fallen** (Special S, Majin). `mysticism:phantom` is a root of its own ladder (correct as a start, but note Mysticism's EvolutionHandler also maps every angel rank to phantom ladder races by event). `mysticism:fallen_lesser_angel` and `mysticism:lesser_fallen` are roots that are **not** starts (no list edge into them, only the Mysticism EvolutionHandler event), although lore says Fallen only comes from a Seraph; `ascension:fallen_angel` (Seraphim branch) is lore-correct.

## 1.5 Roots that are not starts, where lore says the line starts elsewhere

| Race | Where it should start (lore) | Today |
|---|---|---|
| `tensura_kumodesu:ogre_shaman` (and its 4 successors) | Ogre (wiki Kumo Desu tree: Ogre -> Shaman -> High ogre -> General -> King -> Wrath oni) | no edge from `tensura:ogre`: unreachable; **Kijin** (data: ogre -> kijin) is the lore-correct Ogre step |
| `mysticism:ant, beetle, centipede, mantis, scorpion, wasp` | Insect | reachable only via the `insect` SET_RACE roll (insect has no next list) |
| `mysticism:fallen_lesser_angel`, `mysticism:lesser_fallen` | Seraph (Fallen) / angel corruption | event-only roots |
| `mysticism:tengu` | Beastfolk subspecies | root; given to greater/arch angels by event |
| `mysticism:greater_doll` | Greater daemon | edge exists only through `MixinGreaterDaemon` |
| `ascension:kitsune` | Beastfolk (mixin child) | correct edge, but the mixin sets it as awakening of beastfolk |
| 9 `supernaturalbloodlines:*` apex races | by design roots, no evolution | not in any pool |

## 1.6 How each mod puts its races into the pool (and how to remove or replace them)

| Mod | Starts | Mechanism | Switch / key | Remove or replace without patching code? |
|---|---|---|---|---|
| Tensura | 15 | the list itself | `config/tensura/reincarnation_config.toml` `[Races] startingRaces / randomRaces / reincarnationRaces / reincarnationRandomRaces / reincarnationRacesMastered / reincarnationRandomRacesMastered` (static `ReincarnationMenu.getRacePool()/getRandomRacePool()` read them) | **Yes**: edit the lists. Any registered race id works as a replacement. |
| Mysticism | 10: attuned_wyrm, direwolf, dragonoid, forgotten, insect, lesser_angel, lesser_elemental, phantom, restricted_human, sculk_worm | `MysticismConfigs` appends its static list into Tensura's `ReincarnationConfig.Races` lists (`startingRaces`, `randomRaces`, `reincarnationRaces`, `reincarnationRacesMastered`) **only when** `config/mysticism/general.toml` `[General] refresh = true` (it is `false` now) | `refresh` | **Yes**. Keep `refresh = false` or the next launch re-adds them. |
| Kumodesu | 1 (small_lesser_taratect) | `KumodesuConfig` appends to `startingRaces` + `randomRaces` | `config/tensura_kumodesu/general.toml` `[General] refresh = false` | **Yes**, same rule |
| Traddon | 1 (shardling) | `TrAddonConfigs` appends to `startingRaces`, `randomRaces`, `reincarnationRaces` (+ skills total_reflection, devastator) | `config/traddon/general.toml` `[General] refresh = false` | **Yes**, same rule |
| STExtras | 3 (kobold, wispfolk, mystic_fox) | `TensuraConfigPatcher` injects into `startingRaces` + `randomRaces` once and records it | `config/stextras/internal/tensura_config_patcher_state.toml` (`applied`, `optOut`); a value removed by hand is logged as "opted out by manual removal" and stays out | **Yes** (remove from the Tensura list; the state file remembers the opt-out) |
| Ascension | 7: angel, frog, fledgling_bloodfiend, whisper_djinn, gazer, monkey, zombie | `MixinReincarnationMenu` post-processes the two pool getters and appends `AddonRaceConfig.BASE_RACE_IDS` whose race is `enabled` | `config/tensura/ascension-races.toml` `[Races.<Line>.<race>] enabled = false` (all 69 are `true`; the flag only works on the 7 base races) | **Yes** (data) |
| Horizons | 7: lesser_wyvern, chimeran, lesser_phoenix, clay_golem, sproutling, serpentfolk, arachnid | `ReincarnationMenuMixin` rewrites all six lists of `ReincarnationConfig.Races` in memory (`tensurahorizons$withStartingRaces`, adds the 7 ids when missing) | none found | **No.** Needs our own mixin (post-filter on the pool getters and the six config fields, applied after Horizons) or a `RaceEvents.SET_RACE` veto/redirect after the pick (the repo already does that in `RaceMapperListener`, `FactionRaceRules`, `HunterLeftOnPick`). Editing the toml is useless: Horizons puts them back each time. |
| Ours | 0 | none | | |

A `SET_RACE` listener is also the only way to handle players who **already** have a removed race.


---

# 2. Merged races: what the merged-away stages carry that the kept stage lacks

## 2.0 Headline numbers (85 merged stages)

| Group | Merged stages | extra skills (intrinsic or learnable) | extra resistance / nullification | tag diff | alignment diff | nothing but stats |
|---|---|---|---|---|---|---|
| A1 Dragonoid -> Dragonewt | 2 | 1 | 0 | 2 | 2 | 0 |
| A2 Wyrms -> Horizons wyverns | 13 | 12 | 12 | 6 | 4 | 1 |
| A3 Horizons arachnid -> Kumodesu | 3 | 3 | 0 | 0 | 1 | 0 |
| A4 Bloodfiend -> Tensura vampire | 5 | 5 | 5 | 0 | 5 | 0 |
| A5 Kumodesu ogres -> Tensura | 5 | 1 | 0 | 0 | 1 | 3 |
| A6 Mystical fangs etc. | 11 | 11 | 0 | 0 | 0 | 0 |
| A7 Savants | 13 | 0 | 0 | 0 | 0 | 13 |
| A8 Ascension angels -> Mysticism | 4 | 4 | 4 | 1 | 0 | 0 |
| A9 Fallen `fallen_*_angel` | 5 | 5 | 0 | 5 | 0 | 0 |
| A10 Djinn + wisps -> elementals | 14 | 14 | 14 | 7 | 11 | 0 |
| A11 Kitsune -> mystic fox | 5 | 5 | 5 | 2 | 5 | 0 |
| A12 Soul beast | 1 | 0 | 0 | 0 | 1 | 0 |
| A13 Restricted human | 4 | 4 | 0 | 1 | 2 | 0 |
| **Total** | **85** | **65** | **40** | **24** | **32** | **17** |

- **68 of 85** carry something the kept stage does not (skill, resistance, tag or alignment). **17 carry only different stat numbers**: `attuned_wyrm`, 3 Kumodesu ogres, 13 savants.
- **65 stages** have intrinsic skills the kept stage lacks (3 of them are Horizons-only skills with no Tensura equivalent: arachnid line). **40** list resistance or nullification skills the kept stage lacks (Mysticism wyrm fire/cold, all Ascension angel/djinn/bloodfiend/kitsune learnables). **32** differ in `Alignment` (HOLY / MAJIN / DEFAULT, which Tensura uses for holy exposure damage, majin chance and hero egg: `RaceUtils.isAffectedByHolyExposure`, `RaceHelper.applyMajinChance`, `RacesHandler.grantHeroEgg`). **24** have race tags the kept stage lacks (`spiritual`, `divine`, `has_creative_flight`, `spawn_as_spiritual`).
- Real **weaknesses** that live in race classes (no damage-type immunity lists exist anywhere): Tensura `cold_blooded` + cold-biome slowness/weakness (lizardman/dragonewt), Ghoul/Vampire daylight weakness + fragility effects, fire damage x2 on the whole Kumodesu taratect line (`SmallLesserTaratectRace.onHurt`, inherited up to arachne), and the MAJIN alignment. All of those sit on the **kept** side except MAJIN on Mysticism wolves/insects/fallen/dragonoid, Ascension fallen angel, STExtras fox/wisp. So most merges *add* weaknesses to migrated players (Dragonoid becomes cold-blooded, Bloodfiend becomes MAJIN + sun weak, Arachnid becomes fire weak) and a few *remove* one (Dragonoid/Wisp lose MAJIN).
- Not found anywhere: damage-type immunity lists, per-race effect immunities in handlers. Every resistance is a Tensura resistance/nullification skill (intrinsic or learnable). Handlers outside the race classes that name a merged race: only evolution lists, Mysticism's tag datagen, the STExtras prestige-quest JSON (`data/stextras/st_quests/race_prestige/<ns>_<race>.json` keyed by race id, divine_wisp among them) and `stextras:elemental_souls/*_max_evos` tags.
- Where skills are defined: Mysticism = `intrinsicSkills` lists in `config/mysticism/race/**.toml` (editable, any skill id); Tensura, Ascension, Kumodesu, STExtras = hard-coded Java (Ascension also has "intrinsic learnable" lists); Horizons = a stage switch (Wyvern) / stage enum (Wild: arachnid) in Java. Stats: Tensura/Kumodesu/STExtras/Mysticism have TOML; Ascension has `ascension-races.toml`; Horizons stats are enum constants.

## 2.1 What each group carries (details per race in the appendix, section 3)

**A1 Dragonoid -> Dragonewt.** `dragonoid` has dragon_ear, dragon_eye only (the kept Dragonewt has those plus dragon_mode, the 3 breaths, magic_resistance, scale_armor), so nothing to add. `true_dragonoid` adds `divine_ki_release` (config `intrinsicSkills`), which Tensura gives only at Divine Dragon. Tags: Dragonoid has `has_creative_flight` + `spiritual` and MAJIN alignment; Dragonewt has `can_glide` + `cold_blooded` (cold-biome Slowness/Weakness every tick; both Lizardman and Dragonewt) and DEFAULT (true dragonewt HOLY). Mysticism rolls HP 30-1080 / attack 1-5 / speed 0.10-0.18 within the stage; Tensura Dragonewt is fixed (HP +34, spiritual HP 150, flight boost 0.1).

**A2 Wyrms -> Horizons wyverns.** The Horizons Wyvern line has **no resistance skill at all** (skills: scale_armor, regeneration tiers, draconic claws/glide/breath/roar, aspect_shift, arc_fang / astral_ray / glacial_prison / eruption and the apex skills). Everything elemental is carried by the wyrms: pyre line `tensura:flame_attack_resistance` (+ `mysticism:profaned_prominence`, `heat_resistance`, `flame_transform`), glacier line `tensura:cold_resistance` + `mysticism:cryogenic_cessation` (+ ultrasonic_waves, hydraulic_propulsion, sound_manipulation, poisonous/paralysing breath, infinite_regeneration, dragon_mode, divine_ki_release at the tops). Tags: Mysticism apexes have `divine`, `spiritual`, and (`frostwrought_leviathan`, `rimeblight_hydra`) `has_creative_flight`; Horizons stages carry only `can_glide`. `scorchtalon_wyvern` has a flight boost 0.5 ability. Sizes: Mysticism +0.3 to +3.0 (`sundeity_loong`), `attuned_wyrm` has knockback resistance 1.0 (full) in config. Horizons `scorch_dragon` (and ELDER/ANCIENT) get no regeneration skill because the regen switch only covers stages 0-12. Fire vs cold is lost for the two merges that fold *both* pyre and glacier into one Horizons stage (`greater_wyvern`, `aspect_dragon`).

**A3 Horizons arachnid -> Kumodesu taratect.** Horizons stage skills (custom `WildRaceSkill` kinds): arachnid_body (armour 2 + 2/tier and normal poison immunity), silk_thread (lash 12 + 10/tier damage / grapple), +wall_crawl, silk_snare (greater arachnid), +needle_volley, spider_instinct (arachne). Kumodesu stages: sticky_steel_thread, poison, spidermovement (small lesser / taratect), arachne adds divine_ki_release, mana_manipulation, thought_acceleration, sage, chant_annulment, ultraspeed_regeneration, egglaying. Kumodesu keeps a per-race model (TaratectLayer), custom width/height/eye height, and `onHurt` that doubles fire damage (a weakness Horizons arachnids do not have); the Horizons stage skills read the race's `WildStage` NBT, so granting them to a Kumodesu race is not safe.

**A4 Bloodfiend -> Vampire.** Ascension bloodfiends grant Tensura skills `drain` (all ranks), `blood_mist` (kindred+), `body_armor` (noble+), `titanification` (progenitor) as intrinsic, and a long learnable list (blood_frenzy, prickly_hands, darkness resistance -> nullification, poison resistance -> nullification, magic resistance, physical resistance, mana_manipulation, mortal_fear, snake_eye, spatial_motion, majesty, ultraspeed -> infinite regeneration). Tensura Ghoul/Vampire grant paralysis, strength, charm, steel_strength, shadow_motion, coercion, self_regeneration, and apply Weakness / Slowness / Mining Fatigue / Fragility ticks; Ghoul and Vampire are `undead` / `unable_to_heal_with_food`, MAJIN. Bloodfiend: DEFAULT alignment, living, no sun weakness found.

**A5 Kumodesu ogres -> Tensura.** No skills (only `wrath_oni`: divine_ki_release, weaponcreation). The difference is stats: Kumodesu high_ogre HP 140 / speed 0.30 / swim 1.1 vs Tensura Kijin HP 10 / 0.02 / 0.2; wrath_oni HP 1480, speed 0.45, swim 2.5.

**A6 Wolves.** All 11 mystical/odd middle stages grant `tensura:godwolf_sense` (kept fang stages do not); `nivalis_frost_wolf` adds ultra_instinct + cryogenic_cessation, `blazing_scorch_wolf` adds ultra_instinct + profaned_prominence. Alignment MAJIN on both sides.

**A7 Savants.** Nothing unique: the savant has fewer skills than the soul insect (kept side adds the element manipulation / resistance / transform skills and the `spiritual` tag on 5). Only flight speed (`setFlyingSpeed`) on the winged ones, identical on the soul insect.

**A8 Ascension angels -> Mysticism.** Intrinsic: angel_wings (glide) + light_transform (all), magic_aura, self_regeneration (archangel+), body_armor (seraphim), divine_ki_release (archangel), possession (fallen_angel). Learnable: gravity_flight, holy_attack_resistance (all), holy_attack_nullification and light_attack_nullification (seraphim), sacred_haki, magic_light_transform, majesty, ultraspeed_regeneration, infinite_regeneration, darkness_attack_resistance (fallen). Alignment HOLY / MAJIN on both sides. Mysticism side: magic_resistance, possession, light_manipulation, physical resistance (arch), holy resistance + light_domination (seraph); tags `has_creative_flight`, `spiritual`, `spawn_as_spiritual`, respawn in the Elemental Realm; Ascension `archangel` carries the `divine` tag.

**A9 `fallen_*_angel` -> `lesser_fallen`...** `light_manipulation` (+light_domination at the top) vs the kept `darkness_manipulation`; the merged ones have the tags `spiritual` + `has_creative_flight` which the kept `*_fallen` stages **lack**; `FallenLesserAngel.onRaceSet` also grants `mysticism:magisteel_body` and turns the spiritual form on (kept does not).

**A10 Djinn / wisps -> elementals.** Djinn: charm, self_regeneration, irons_spellbooks (a compat skill), body_armor, light_transform, divine_ki_release, titanification, giantification, drain, blood_mist (cumulative per tier; nonsensical mix) and about 30 learnables (magic nullification, holy nullification, flame / spatial resistance, haki, regeneration, law_manipulation). Wisps: wind_transform + magic_resistance on every stage; STExtras `WISP_MODE` toggle effect, respawn in the Labyrinth (Tensura dimension), `epAndAbilityRequirement`, prestige quest for divine_wisp, `wind_max_evos` tag, MAJIN alignment. The Mysticism side rolls a random element on set and grants that element's magic and resistance, respawns in the Elemental Realm, `spawn_as_spiritual`.

**A11 Kitsune -> mystic fox.** Kitsune stages: charm, sharpened_claws (all), divine_ki_release (six tail+), light_transform (nine tail+); learnables flame resistance -> nullification, holy resistance -> nullification, magic resistance -> nullification, regeneration tiers, spatial_motion, thought_acceleration, sacred_haki, majesty. STExtras side: beast_transformation, self_regeneration, charm (ninetail+), `spiritual` tag, speed-buff toggle; MAJIN (Ascension kitsune is DEFAULT).

**A12 Soul beast -> Spirit beast.** No skills or tags unique; stat jump only (HP 160 -> 580) and the kept stage gains the `beastfolk` tag.

**A13 Restricted human -> Human.** The line is one mechanic: `mysticism:restricted` ("cursed from birth ... stopping you from learning other skills": it vetoes learning any other skill) on all four stages, `tenacity` (bound_enlightenment, heavenly_restriction: repairs the body with pure aura, no mana), `spiritual` on bound_enlightenment, no `human_like` tag. Tensura Human has none of it.

## 2.2 How our mod can give the kept race the union

| Layer | What it can carry | Data-only? | How |
|---|---|---|---|
| Race **tags** (`has_creative_flight`, `spiritual`, `divine`, `spawn_as_spiritual`, `can_glide`, `human_like`) | all 24 tag diffs (A9 fallen flight + spiritual, A2 apex flight, A10 spiritual...) | **yes** | datapack JSON in our jar, `data/tensura/tags/manascore_race/races/<tag>.json` with `"replace": false` listing kept race ids (same layout the addons use) |
| **Mysticism-kept** skill lists (A6, A8, A9, A10) | every missing skill id (`godwolf_sense`, `angel_wings`, `light_transform`, `cold_resistance`...) | **yes** | edit `intrinsicSkills` in `config/mysticism/race/**.toml`; any registered skill id from any mod is accepted (`MysticismRaceUtils.parseResourceIntoSkills`). Ship it as a modpack config default. |
| **Hard-coded** kept races (Tensura, Horizons, Kumodesu, STExtras, Ascension): A1, A2, A3, A4, A5, A11, A12, A13 | skills / resistances | **no, small code** | one generic listener: config `race_skill_grants` (`race_id=skill,skill`), run on `RaceEvents.SET_RACE` (+ login), grant through `SkillOwners.grant` and take back with `SkillOwners.release` when the race changes. The repo already has the pattern and the helpers: `shared/tensura/SkillOwners`, `SkillGrantSpec`, `WerewolfSkillGrants`, `VampireSyncConfig.werewolfSkillGrants`. `SkillOwners.grant` bypasses Tensura's magicule charge and Mysticism's soul-energy charge. No mixin. |
| One-time **migration** of existing players | give the skills the old race had | **small code** | same listener with an optional `from=<old race>` key, applied once when `SET_RACE` fires with the old race in the event; solves "fire vs cold" in A2 where two wyrm lines collapse into one stage |
| **Attributes** (stats) | HP / attack / speed / size deltas | **yes for everyone** (Tensura `config/tensura/race/*.toml`, Kumodesu `race/*.toml`, STExtras `race/*.toml`, Ascension `ascension-races.toml`); **no** for Horizons (enum constants) and for per-player carry-over | recommend **not** carrying stat deltas: merged stages are intermediate rolls and the kept stage has its own balance (Tensura rebalanced mods). The 2 real gaps are A5 (Kumodesu ogres much stronger, but unreachable) and A12 (soul beast weaker). |
| **Alignment / weaknesses** (MAJIN vs DEFAULT, cold-blooded, sun weakness, fire damage) | not transferable as data | **no, needs a mixin** | `getAlignment` and the tick effects are Java methods of each race class. Cheapest: accept the kept race's. A mixin on `RaceUtils.isAffectedByHolyExposure` is the only lever if a MAJIN weakness must follow the player. |
| Race **mechanics** (spiritual body start, respawn dimension, WISP_MODE toggle, flight toggle, `restricted`, model layer, eye height) | none | no | belongs to the race class; follow the kept race. Flight alone can be moved with the tag. |

**Data-vs-code verdict:** about two thirds is data (tags via our datapack, Mysticism toml edits, all stats via existing tomls). The skill/resistance union on Tensura/Horizons/Kumodesu/STExtras/Ascension races needs **one small generic listener** (~100 lines, reuses `SkillOwners`, no mixin, config-driven). Alignment, weaknesses, spiritual body, respawn and per-race mechanics cannot be carried by data or by our grants and need either acceptance or a targeted mixin (not recommended).

**Not verified (needs one in-game test with an EP-heavy character):** what `setRace` / `evolveRace` does with the old race's intrinsic skills and with the `ManasRaceInstance` NBT (Horizons keeps `WildStage`, `WildHostileKills`, `WildBossKills` there); whether `restricted` also vetoes `SkillOwners.grant`; whether `spawn_as_spiritual` is re-evaluated on a migration (it is read when the race is first set).

## 2.3 Conflicts and recommended resolution

| # | Conflict | Where | Recommendation (pick) |
|---|---|---|---|
| 1 | **Spiritual vs physical body.** Mysticism angel / fallen / elemental start spiritual (`spawn_as_spiritual`, spiritual form, Elemental Realm respawn); Ascension angel and djinn have a physical body; the wisp respawns in the Labyrinth | A8, A9, A10 | Keep the kept (Mysticism) body: wiki angels are incorporeal. Do not carry the Ascension physical body. If the owner wants a physical angel, keep `ascension:angel` as a re-parented "incarnated" variant instead of merging it. For migrated players the existing body is left alone (the tag is read at first set). |
| 2 | **Holy vs majin (alignment).** HOLY angels are immune to holy exposure; MAJIN races take it | A1, A4, A10, A11 | Follow the kept race. Both angel ladders already agree (HOLY / fallen MAJIN). Accept: Dragonoid and wisps lose MAJIN, bloodfiends and kitsune gain it. |
| 3 | **Cold-blooded dragonewt** (cold biome slowness/weakness) vs Dragonoid (none) | A1 | Follow the kept (Tensura design). Optional: nothing to carry. |
| 4 | **Creative flight vs glide.** Mysticism dragonoid / apex wyrms / angels / fallen / elementals = `has_creative_flight` (toggle); Dragonewt and wyverns = `can_glide` + flight boost | A1, A2, A9 | Tags are data: add `has_creative_flight` to the kept fallen stages (A9) so migrated fallen keep flight. For A1/A2 follow the kept glide (Tensura balance); add the tag only to `tensurahorizons:frost_dragon` if the owner wants the hydra/leviathan flight preserved. |
| 5 | **Heavenly restriction vs Human.** `mysticism:restricted` blocks learning every other skill (and probably our grants); Human learns freely | A13 | **Do not merge.** Keep the four races as one re-parented variant line under `tensura:human` (the audit already rates A13 low). If merged anyway, give the skill only to opted-in players. |
| 6 | **Vampire body.** Ghoul/Vampire = undead, unable to heal with food, sun/fragility weakness, MAJIN; Bloodfiend = living, DEFAULT. Our `race_mapper` already maps bloodfiend ranks to Vampirism levels | A4 | Follow Tensura (kept). Carry over `drain` / `blood_mist` / blood_frenzy as grants only if the owner wants them; **re-key the `bloodfiend_level_floors` mapping to the Tensura vampire stages**. |
| 7 | **Light vs dark.** `fallen_*_angel` keep light (`light_manipulation`), `lesser_fallen`... take darkness | A9 | Kept (darkness). Add only the two tags from conflict 4; skip `light_manipulation`. Keep the MAGISTEEL body only if desired (one grant). |
| 8 | **Wisp-specific mechanics** (wind-only, `WISP_MODE`, Labyrinth respawn, prestige quest, `wind_max_evos` tag) vs random-element Mysticism elementals | A10 | Weakest merge of the 85. Pick: keep `stextras:wispfolk`...`divine_wisp` as a **re-parented wind variant** (not merged); merge only the Ascension djinn. If merged: re-key the prestige JSON to `mysticism:divine_elemental`, set element = wind for migrated wisps, drop `WISP_MODE`. |
| 9 | **Two dragon systems.** Mysticism wyrms are elemental (fire/cold resistance) lines; Horizons wyverns have no resistances | A2 | Grant `flame_attack_resistance` (+heat_resistance) on Horizons flame/scorch, `cold_resistance` + `cryogenic_cessation` on ice/frost via `race_skill_grants`; use `from=` for the two stages (`greater_wyvern`, `aspect_dragon`) that receive both lines. |
| 10 | **Horizons arachnid skills have no home** (WildRaceSkill depends on `WildStage` NBT) | A3 | Drop them. Kumodesu stays. Players become fire-weak (Kumodesu `onHurt`: fire damage x2), keep the Kumodesu model and eye height. |
| 11 | **Kumodesu ogre stats** (speed 0.3-0.45, swim to 2.5) vs Tensura | A5 | Follow Tensura; the Kumodesu ogres are unreachable anyway. |
| 12 | **Soul beast weaker than Spirit beast** | A12 | Migration is an upgrade; no action. |


---

# 3. Appendix: per-pair data (generated from bytecode + the instance config)

Legend: `skills+` = intrinsic skills the merged race has that the kept race does not (id as the Tensura skill registry). `learn+` = Ascension "intrinsic learnable" skills (granted as learnable, they appear after the race mastery) the merged race lists that the kept race lacks. `res+` = resistance/nullification skills inside skills+/learn+. `tag+` = race tags merged-only, `tag-` = kept-only. `align` = Tensura Alignment (HOLY / MAJIN / DEFAULT; MAJIN races take extra holy exposure damage and use Majin-chance mechanics, HOLY ones get hero egg). Stats are the config numbers (Mysticism: `roll_*` = min/max roll range). Horizons races are listed manually.


## A1 - Dragonewt = Dragonoid (human-shaped dragon races)

- `mysticism:dragonoid`->`tensura:dragonewt` (high)
  - skills+: -
  - res+: -
  - tag+: ['tensura:has_creative_flight', 'tensura:spiritual'] ; tag-: ['tensura:can_glide', 'tensura:cold_blooded'] ; align: merged MAJIN / kept DEFAULT
  - mechanics (merged): onActivateAbility@Dragonoid
  - stats merged: {"HP": 0.0, "ATK": 0.0, "ASPD": 0.0, "MSPD": 0.0, "size": 0.0, "spHP": 20.0, "KBR": 0.0, "roll_HP": [30, 1080], "roll_AttackDamage": [1.0, 5.0], "roll_MovementSpeed": [0.1, 0.18]}
  - stats kept:   {"HP": 34.0, "ATK": 1.0, "ASPD": 0.3, "MSPD": 0.03, "size": 0.0, "spHP": 150.0, "KBR": 0.2}
- `mysticism:true_dragonoid`->`tensura:true_dragonewt` (medium)
  - skills+: tensura:divine_ki_release
  - res+: -
  - tag+: ['tensura:divine', 'tensura:has_creative_flight'] ; tag-: ['tensura:can_glide', 'tensura:spiritual'] ; align: merged MAJIN / kept HOLY
  - mechanics (merged): onActivateAbility@Dragonoid
  - stats merged: {"HP": 0.0, "ATK": 0.0, "ASPD": 0.0, "MSPD": 0.0, "size": 0.0, "spHP": 20.0, "KBR": 0.0}
  - stats kept:   {"HP": 460.0, "ATK": 3.0, "ASPD": 0.5, "MSPD": 0.05, "size": 0.0, "spHP": 3240.0, "KBR": 0.4}

## A2 - Dragon / Wyvern / Wyrm (four-legged dragons)

- `mysticism:attuned_wyrm`->`tensurahorizons:lesser_wyvern` (medium)
  - skills+: -
  - res+: -
  - tag+: - ; tag-: ['tensura:can_glide'] ; align: merged DEFAULT / kept DEFAULT
  - stats merged: {"HP": 0.0, "ATK": 1.0, "ASPD": 0.5, "MSPD": 0.0, "size": 0.3, "spHP": 0.0, "KBR": 1.0}
  - kept (Horizons): scale_armor, self_regeneration, draconic_claws, wyvern_glide
- `mysticism:lesser_pyre_wyrm`->`tensurahorizons:greater_wyvern` (medium)
  - skills+: tensura:flame_attack_resistance
  - res+: tensura:flame_attack_resistance
  - tag+: - ; tag-: ['tensura:can_glide'] ; align: merged DEFAULT / kept DEFAULT
  - stats merged: {"HP": 30.0, "ATK": 1.5, "ASPD": 0.5, "MSPD": 0.03, "size": 0.5, "spHP": 120.0, "KBR": 0.04}
  - kept (Horizons): scale_armor, self_regeneration, draconic_claws, wyvern_glide, body_armor, scale_volley, magic_sense
- `mysticism:lesser_glacier_wyrm`->`tensurahorizons:greater_wyvern` (medium)
  - skills+: tensura:cold_resistance
  - res+: tensura:cold_resistance
  - tag+: - ; tag-: ['tensura:can_glide'] ; align: merged DEFAULT / kept DEFAULT
  - stats merged: {"HP": 40.0, "ATK": 1.0, "ASPD": 1.0, "MSPD": 0.03, "size": 0.5, "spHP": 160.0, "KBR": 0.04}
  - kept (Horizons): scale_armor, self_regeneration, draconic_claws, wyvern_glide, body_armor, scale_volley, magic_sense
- `mysticism:greater_pyre_wyrm`->`tensurahorizons:aspect_dragon` (medium)
  - skills+: tensura:flame_attack_resistance, mysticism:profaned_prominence
  - res+: tensura:flame_attack_resistance
  - tag+: - ; tag-: ['tensura:can_glide'] ; align: merged DEFAULT / kept DEFAULT
  - stats merged: {"HP": 180.0, "ATK": 1.8, "ASPD": 0.5, "MSPD": 0.03, "size": 0.8, "spHP": 720.0, "KBR": 0.08}
  - kept (Horizons): scale_armor, rapid_regeneration(h), claws, glide, body_armor, scale_volley, magic_sense, draconic_breath, draconic_roar, aspect_shift
- `mysticism:greater_glacier_wyrm`->`tensurahorizons:aspect_dragon` (medium)
  - skills+: tensura:cold_resistance, mysticism:cryogenic_cessation
  - res+: tensura:cold_resistance
  - tag+: - ; tag-: ['tensura:can_glide'] ; align: merged DEFAULT / kept DEFAULT
  - stats merged: {"HP": 180.0, "ATK": 3.0, "ASPD": 2.0, "MSPD": 0.02, "size": 0.8, "spHP": 660.0, "KBR": 0.05}
  - kept (Horizons): scale_armor, rapid_regeneration(h), claws, glide, body_armor, scale_volley, magic_sense, draconic_breath, draconic_roar, aspect_shift
- `mysticism:scorchtail_salamander`->`tensurahorizons:flame_dragon` (medium)
  - skills+: tensura:flame_attack_resistance, mysticism:profaned_prominence, tensura:dragon_skin, tensura:dragon_eye, tensura:heat_resistance
  - res+: tensura:flame_attack_resistance, tensura:heat_resistance
  - tag+: - ; tag-: ['tensura:can_glide'] ; align: merged MAJIN / kept DEFAULT
  - stats merged: {"HP": 380.0, "ATK": 4.5, "ASPD": 1.8, "MSPD": 0.03, "size": 0.5, "spHP": 1520.0, "KBR": 0.09}
  - kept (Horizons): as aspect_dragon + ultraspeed_regeneration, eruption, (aspect_shift)
- `mysticism:sunfire_lindwurm`->`tensurahorizons:flame_dragon` (medium)
  - skills+: tensura:flame_attack_resistance, mysticism:profaned_prominence, tensura:dragon_ear, tensura:dragon_skin, tensura:flame_transform
  - res+: tensura:flame_attack_resistance
  - tag+: ['tensura:spiritual'] ; tag-: ['tensura:can_glide'] ; align: merged DEFAULT / kept DEFAULT
  - stats merged: {"HP": 440.0, "ATK": 6.0, "ASPD": 5.0, "MSPD": 0.03, "size": 1.0, "spHP": 1760.0, "KBR": 0.09}
  - kept (Horizons): as aspect_dragon + ultraspeed_regeneration, eruption, (aspect_shift)
- `mysticism:scorchtalon_wyvern`->`tensurahorizons:scorch_dragon` (medium)
  - skills+: tensura:flame_attack_resistance, mysticism:profaned_prominence, tensura:dragon_skin, tensura:dragon_eye, tensura:heat_resistance, tensura:dragon_mode, tensura:divine_ki_release
  - res+: tensura:flame_attack_resistance, tensura:heat_resistance
  - tag+: ['tensura:divine'] ; tag-: ['tensura:can_glide'] ; align: merged MAJIN / kept DEFAULT
  - mechanics (merged): onActivateAbility@ScorchtalonWyvern
  - stats merged: {"HP": 780.0, "ATK": 6.5, "ASPD": 1.0, "MSPD": 0.05, "size": 1.0, "spHP": 3120.0, "KBR": 0.1}
  - kept (Horizons): claws, glide, body_armor, scale_volley, magic_sense, breath, roar, aspect_shift, eruption, scorch_cataclysm (NO regeneration skill: the regen switch only covers stages 0-12)
- `mysticism:sundeity_loong`->`tensurahorizons:scorch_dragon` (medium)
  - skills+: tensura:flame_attack_resistance, mysticism:profaned_prominence, tensura:dragon_ear, tensura:dragon_skin, tensura:flame_transform, tensura:dragon_mode, tensura:divine_ki_release
  - res+: tensura:flame_attack_resistance
  - tag+: ['tensura:divine', 'tensura:spiritual'] ; tag-: ['tensura:can_glide'] ; align: merged DEFAULT / kept DEFAULT
  - stats merged: {"HP": 920.0, "ATK": 7.0, "ASPD": 5.5, "MSPD": 0.05, "size": 3.0, "spHP": 3680.0, "KBR": 0.1}
  - kept (Horizons): claws, glide, body_armor, scale_volley, magic_sense, breath, roar, aspect_shift, eruption, scorch_cataclysm (NO regeneration skill: the regen switch only covers stages 0-12)
- `mysticism:frostcoil_sea_serpent`->`tensurahorizons:ice_dragon` (low)
  - skills+: tensura:cold_resistance, mysticism:cryogenic_cessation, tensura:dragon_ear, tensura:dragon_skin, tensura:ultrasonic_waves, tensura:hydraulic_propulsion
  - res+: tensura:cold_resistance
  - tag+: ['tensura:spiritual'] ; tag-: ['tensura:can_glide'] ; align: merged DEFAULT / kept DEFAULT
  - stats merged: {"HP": 340.0, "ATK": 7.0, "ASPD": 1.0, "MSPD": 0.03, "size": 1.0, "spHP": 1360.0, "KBR": 0.06}
  - kept (Horizons): as aspect_dragon + ultraspeed_regeneration, glacial_prison, (aspect_shift)
- `mysticism:rimefang_drake`->`tensurahorizons:ice_dragon` (medium)
  - skills+: tensura:cold_resistance, mysticism:cryogenic_cessation, tensura:dragon_eye, tensura:dragon_skin
  - res+: tensura:cold_resistance
  - tag+: - ; tag-: ['tensura:can_glide'] ; align: merged MAJIN / kept DEFAULT
  - stats merged: {"HP": 380.0, "ATK": 6.0, "ASPD": 0.8, "MSPD": 0.03, "size": 1.0, "spHP": 1520.0, "KBR": 0.06}
  - kept (Horizons): as aspect_dragon + ultraspeed_regeneration, glacial_prison, (aspect_shift)
- `mysticism:frostwrought_leviathan`->`tensurahorizons:frost_dragon` (low)
  - skills+: tensura:cold_resistance, mysticism:cryogenic_cessation, tensura:dragon_ear, tensura:dragon_skin, tensura:ultrasonic_waves, tensura:hydraulic_propulsion, tensura:dragon_mode, tensura:sound_manipulation, tensura:divine_ki_release
  - res+: tensura:cold_resistance
  - tag+: ['tensura:divine', 'tensura:has_creative_flight', 'tensura:spiritual'] ; tag-: ['tensura:can_glide'] ; align: merged DEFAULT / kept DEFAULT
  - mechanics (merged): onActivateAbility@FrostwroughtLeviathan
  - stats merged: {"HP": 880.0, "ATK": 14.0, "ASPD": 1.5, "MSPD": 0.05, "size": 1.2, "spHP": 3520.0, "KBR": 0.08}
  - kept (Horizons): as ice_dragon + absolute_winter
- `mysticism:rimeblight_hydra`->`tensurahorizons:frost_dragon` (medium)
  - skills+: tensura:cold_resistance, mysticism:cryogenic_cessation, tensura:dragon_eye, tensura:dragon_skin, tensura:dragon_mode, tensura:poisonous_breath, tensura:paralysing_breath, tensura:infinite_regeneration, tensura:divine_ki_release
  - res+: tensura:cold_resistance
  - tag+: ['tensura:divine', 'tensura:has_creative_flight'] ; tag-: ['tensura:can_glide'] ; align: merged MAJIN / kept DEFAULT
  - mechanics (merged): onActivateAbility@RimeblightHydra
  - stats merged: {"HP": 1080.0, "ATK": 5.5, "ASPD": 1.0, "MSPD": 0.05, "size": 1.2, "spHP": 4320.0, "KBR": 0.08}
  - kept (Horizons): as ice_dragon + absolute_winter

## A3 - Arachne / Spider (two different 'arachne', two spider lines)

- `tensurahorizons:arachnid`->`tensura_kumodesu:small_lesser_taratect` (high)
  - skills+: (Horizons arachnid line: arachnid_body, silk_thread)
  - res+: -
  - tag+: - ; tag-: - ; align: merged DEFAULT / kept DEFAULT
  - stats merged: {}
  - stats kept:   {"HP": -12.0, "ATK": -0.7, "ASPD": -0.9, "MSPD": 0.07, "size": -0.37, "spHP": -48.0, "KBR": -0.15}
- `tensurahorizons:greater_arachnid`->`tensura_kumodesu:taratect` (medium)
  - skills+: (Horizons arachnid line: arachnid_body, silk_thread, wall_crawl, silk_snare)
  - res+: -
  - tag+: - ; tag-: - ; align: merged DEFAULT / kept DEFAULT
  - stats merged: {}
  - stats kept:   {"HP": 99.0, "ATK": -0.1, "ASPD": -0.3, "MSPD": 0.073, "size": -0.2, "spHP": 140.0, "KBR": -0.1}
- `tensurahorizons:arachne`->`tensura_kumodesu:arachne` (high)
  - skills+: (Horizons arachnid line: arachnid_body, silk_thread, wall_crawl, silk_snare, needle_volley, spider_instinct)
  - res+: -
  - tag+: - ; tag-: ['tensura:divine', 'tensura:spiritual'] ; align: merged DEFAULT / kept MAJIN
  - stats merged: {}
  - stats kept:   {"HP": 1030.0, "ATK": 6.5, "ASPD": 0.9, "MSPD": 0.15, "size": 0.0, "spHP": 10300.0, "KBR": 0.45}

## A4 - Vampire (Tensura vs Ascension Bloodfiend vs ours)

- `ascension:fledgling_bloodfiend`->`tensura:ghoul` (medium)
  - skills+: tensura:drain
  - learn+: tensura:magic_sense, tensura:danger_sense, ascension:blood_frenzy, tensura:darkness_attack_resistance
  - res+: tensura:darkness_attack_resistance
  - tag+: - ; tag-: ['tensura:unable_to_heal_with_food', 'tensura:undead'] ; align: merged DEFAULT / kept MAJIN
  - mechanics (merged): onRaceSet@FledglingBloodfiend("fledgling_bloodfiend")
  - stats merged: {"HP": 80.0, "spHP": 480.0, "MSPD": 0.1, "ATK": 4.0}
  - stats kept:   {"HP": -6.0, "ATK": 0.0, "ASPD": -0.5, "MSPD": -0.02, "size": 0.0, "spHP": -20.0, "KBR": 0.0}
- `ascension:kindred_bloodfiend`->`tensura:vampire` (high)
  - skills+: tensura:blood_mist, tensura:drain
  - learn+: tensura:mana_manipulation, tensura:mortal_fear, tensura:poison_resistance, tensura:magic_sense, tensura:danger_sense, ascension:blood_frenzy, tensura:darkness_attack_resistance
  - res+: tensura:poison_resistance, tensura:darkness_attack_resistance
  - tag+: - ; tag-: ['tensura:unable_to_heal_with_food'] ; align: merged DEFAULT / kept MAJIN
  - mechanics (merged): onRaceSet@FledglingBloodfiend("fledgling_bloodfiend")
  - stats merged: {"HP": 215.0, "spHP": 1290.0, "MSPD": 0.2, "ATK": 6.0}
  - stats kept:   {"HP": 10.0, "ATK": 3.0, "ASPD": 0.0, "MSPD": 0.0, "size": 0.0, "spHP": 0.0, "KBR": 0.2}
- `ascension:blood_noble`->`tensura:vampire_overcomer` (medium)
  - skills+: tensura:body_armor, tensura:drain
  - learn+: tensura:snake_eye, tensura:ultraspeed_regeneration, tensura:darkness_attack_nullification, ascension:prickly_hands, ascension:blood_blade, ascension:blood_resistance, ascension:blood_manipulation, tensura:mana_manipulation, tensura:mortal_fear, tensura:poison_resistance, tensura:magic_sense, tensura:danger_sense, ascension:blood_frenzy, tensura:darkness_attack_resistance
  - res+: tensura:darkness_attack_nullification, ascension:blood_resistance, tensura:poison_resistance, tensura:darkness_attack_resistance
  - tag+: - ; tag-: ['tensura:unable_to_heal_with_food'] ; align: merged DEFAULT / kept MAJIN
  - mechanics (merged): onRaceSet@FledglingBloodfiend("fledgling_bloodfiend")
  - stats merged: {"HP": 425.0, "spHP": 2550.0, "MSPD": 0.25, "ATK": 9.0}
  - stats kept:   {"HP": 80.0, "ATK": 3.0, "ASPD": 0.2, "MSPD": 0.01, "size": 0.0, "spHP": 300.0, "KBR": 0.3}
- `ascension:elder_bloodfiend`->`tensura:vampire_lord` (medium)
  - skills+: tensura:body_armor, tensura:drain
  - learn+: tensura:spatial_motion, tensura:majesty, tensura:physical_attack_resistance, tensura:snake_eye, tensura:darkness_attack_nullification, ascension:prickly_hands, ascension:blood_blade, ascension:blood_resistance, ascension:blood_manipulation, tensura:mana_manipulation, tensura:mortal_fear, tensura:poison_resistance, tensura:magic_sense, tensura:danger_sense, ascension:blood_frenzy, tensura:darkness_attack_resistance
  - res+: tensura:physical_attack_resistance, tensura:darkness_attack_nullification, ascension:blood_resistance, tensura:poison_resistance, tensura:darkness_attack_resistance
  - tag+: - ; tag-: ['tensura:spiritual', 'tensura:unable_to_heal_with_food'] ; align: merged DEFAULT / kept MAJIN
  - mechanics (merged): onRaceSet@FledglingBloodfiend("fledgling_bloodfiend")
  - stats merged: {"HP": 655.0, "spHP": 3930.0, "MSPD": 0.35, "ATK": 12.0}
  - stats kept:   {"HP": 320.0, "ATK": 5.0, "ASPD": 0.5, "MSPD": 0.03, "size": 0.0, "spHP": 2940.0, "KBR": 0.5}
- `ascension:progenitor_bloodfiend`->`tensura:divine_vampire` (medium)
  - skills+: tensura:titanification, tensura:body_armor, tensura:drain
  - learn+: tensura:poison_nullification, tensura:magic_resistance, tensura:spatial_motion, tensura:majesty, tensura:physical_attack_resistance, tensura:snake_eye, tensura:darkness_attack_nullification, ascension:prickly_hands, ascension:blood_blade, ascension:blood_resistance, ascension:blood_manipulation, tensura:mana_manipulation, tensura:mortal_fear, tensura:poison_resistance, tensura:magic_sense, tensura:danger_sense, ascension:blood_frenzy, tensura:darkness_attack_resistance
  - res+: tensura:poison_nullification, tensura:magic_resistance, tensura:physical_attack_resistance, tensura:darkness_attack_nullification, ascension:blood_resistance, tensura:poison_resistance, tensura:darkness_attack_resistance
  - tag+: - ; tag-: ['tensura:divine', 'tensura:unable_to_heal_with_food'] ; align: merged DEFAULT / kept MAJIN
  - mechanics (merged): onRaceSet@FledglingBloodfiend("fledgling_bloodfiend")
  - stats merged: {"HP": 1020.0, "spHP": 6120.0, "MSPD": 0.5, "ATK": 16.0}
  - stats kept:   {"HP": 880.0, "ATK": 7.0, "ASPD": 0.7, "MSPD": 0.07, "size": 0.0, "spHP": 5900.0, "KBR": 0.7}

## A5 - Ogre / Kijin / Oni (Tensura vs Kumodesu)

- `tensura_kumodesu:ogre_shaman`->`tensura:ogre` (medium)
  - skills+: -
  - res+: -
  - tag+: - ; tag-: - ; align: merged DEFAULT / kept DEFAULT
  - stats merged: {"HP": 20.0, "ATK": 5.0, "ASPD": 1.0, "MSPD": 0.12, "size": 0.25, "spHP": 150.0, "KBR": 0.1}
  - stats kept:   {"HP": 6.0, "ATK": 1.0, "ASPD": 0.1, "MSPD": 0.01, "size": 0.0, "spHP": 15.0, "KBR": 0.1}
- `tensura_kumodesu:high_ogre`->`tensura:kijin` (medium)
  - skills+: -
  - res+: -
  - tag+: - ; tag-: - ; align: merged DEFAULT / kept DEFAULT
  - stats merged: {"HP": 140.0, "ATK": 5.5, "ASPD": 1.5, "MSPD": 0.3, "size": 0.5, "spHP": 460.0, "KBR": 0.3}
  - stats kept:   {"HP": 10.0, "ATK": 3.0, "ASPD": 0.2, "MSPD": 0.02, "size": 0.0, "spHP": 100.0, "KBR": 0.2}
- `tensura_kumodesu:ogre_general`->`tensura:mystic_oni` (low)
  - skills+: -
  - res+: -
  - tag+: - ; tag-: - ; align: merged DEFAULT / kept DEFAULT
  - stats merged: {"HP": 180.0, "ATK": 6.3, "ASPD": 2.3, "MSPD": 0.35, "size": 0.5, "spHP": 580.0, "KBR": 0.4}
  - stats kept:   {"HP": 140.0, "ATK": 4.0, "ASPD": 0.4, "MSPD": 0.03, "size": 0.0, "spHP": 400.0, "KBR": 0.2}
- `tensura_kumodesu:ogre_king`->`tensura:wicked_oni` (low)
  - skills+: -
  - res+: -
  - tag+: - ; tag-: - ; align: merged DEFAULT / kept MAJIN
  - stats merged: {"HP": 580.0, "ATK": 5.5, "ASPD": 2.5, "MSPD": 0.4, "size": 0.5, "spHP": 3430.0, "KBR": 0.45}
  - stats kept:   {"HP": 110.0, "ATK": 3.5, "ASPD": 0.4, "MSPD": 0.03, "size": 0.0, "spHP": 460.0, "KBR": 0.2}
- `tensura_kumodesu:wrath_oni`->`tensura:wicked_oni` (low)
  - skills+: tensura:divine_ki_release, tensura_kumodesu:weaponcreation
  - res+: -
  - tag+: - ; tag-: - ; align: merged MAJIN / kept MAJIN
  - stats merged: {"HP": 1480.0, "ATK": 7.0, "ASPD": 3.0, "MSPD": 0.45, "size": 0.0, "spHP": 6130.0, "KBR": 0.5}
  - stats kept:   {"HP": 110.0, "ATK": 3.5, "ASPD": 0.4, "MSPD": 0.03, "size": 0.0, "spHP": 460.0, "KBR": 0.2}

## A6 - Wolves: redundant middle stage ('mystical X fang' etc.)

- `mysticism:mystical_black_fang`->`mysticism:black_fang`, `mysticism:amped_guitar_wolf`->`mysticism:guitar_wolf` (low)
  - skills+: tensura:godwolf_sense
  - res+: -
  - tag+: - ; tag-: - ; align: merged MAJIN / kept MAJIN
  - mechanics (merged): onActivateAbility@Direwolf; onBeingTargeted@Direwolf
- `mysticism:mystical_blue_fang`->`mysticism:blue_fang` (low)
  - skills+: tensura:godwolf_sense
  - res+: -
  - tag+: - ; tag-: - ; align: merged MAJIN / kept MAJIN
  - mechanics (merged): onRaceSet@BlueFang; onActivateAbility@Direwolf; onBeingTargeted@Direwolf
  - stats merged: {"HP": 380.0, "ATK": 3.0, "ASPD": 0.0, "MSPD": 0.03, "size": 0.0, "spHP": 2320.0, "KBR": 0.1}
  - stats kept:   {"HP": 25.0, "ATK": 3.0, "ASPD": 0.1, "MSPD": 0.027, "size": 0.0, "spHP": 265.0, "KBR": 0.0}
- `mysticism:mystical_brown_fang`->`mysticism:brown_fang` (low)
  - skills+: tensura:godwolf_sense
  - res+: -
  - tag+: - ; tag-: - ; align: merged MAJIN / kept MAJIN
  - mechanics (merged): onRaceSet@BrownFang; onActivateAbility@Direwolf; onBeingTargeted@Direwolf
  - stats merged: {"HP": 380.0, "ATK": 3.0, "ASPD": 0.0, "MSPD": 0.03, "size": 0.0, "spHP": 2320.0, "KBR": 0.1}
  - stats kept:   {"HP": 25.0, "ATK": 3.0, "ASPD": 0.1, "MSPD": 0.027, "size": 0.0, "spHP": 265.0, "KBR": 0.0}
- `mysticism:mystical_darkness_fang`->`mysticism:darkness_fang` (low)
  - skills+: tensura:godwolf_sense
  - res+: -
  - tag+: - ; tag-: - ; align: merged MAJIN / kept MAJIN
  - mechanics (merged): onRaceSet@DarknessFang; onActivateAbility@Direwolf; onBeingTargeted@Direwolf
  - stats merged: {"HP": 380.0, "ATK": 3.0, "ASPD": 0.0, "MSPD": 0.03, "size": 0.0, "spHP": 2320.0, "KBR": 0.1}
  - stats kept:   {"HP": 25.0, "ATK": 3.0, "ASPD": 0.1, "MSPD": 0.027, "size": 0.0, "spHP": 265.0, "KBR": 0.0}
- `mysticism:mystical_green_fang`->`mysticism:green_fang` (low)
  - skills+: tensura:godwolf_sense
  - res+: -
  - tag+: - ; tag-: - ; align: merged MAJIN / kept MAJIN
  - mechanics (merged): onRaceSet@GreenFang; onActivateAbility@Direwolf; onBeingTargeted@Direwolf
  - stats merged: {"HP": 380.0, "ATK": 3.0, "ASPD": 0.0, "MSPD": 0.03, "size": 0.0, "spHP": 2320.0, "KBR": 0.1}
  - stats kept:   {"HP": 25.0, "ATK": 3.0, "ASPD": 0.1, "MSPD": 0.027, "size": 0.0, "spHP": 265.0, "KBR": 0.0}
- `mysticism:mystical_light_fang`->`mysticism:light_fang` (low)
  - skills+: tensura:godwolf_sense
  - res+: -
  - tag+: - ; tag-: - ; align: merged MAJIN / kept MAJIN
  - mechanics (merged): onRaceSet@LightFang; onActivateAbility@Direwolf; onBeingTargeted@Direwolf
  - stats merged: {"HP": 380.0, "ATK": 3.0, "ASPD": 0.0, "MSPD": 0.03, "size": 0.0, "spHP": 2320.0, "KBR": 0.1}
  - stats kept:   {"HP": 25.0, "ATK": 3.0, "ASPD": 0.1, "MSPD": 0.027, "size": 0.0, "spHP": 265.0, "KBR": 0.0}
- `mysticism:mystical_purple_fang`->`mysticism:purple_fang` (low)
  - skills+: tensura:godwolf_sense
  - res+: -
  - tag+: - ; tag-: - ; align: merged MAJIN / kept MAJIN
  - mechanics (merged): onRaceSet@PurpleFang; onActivateAbility@Direwolf; onBeingTargeted@Direwolf
  - stats merged: {"HP": 380.0, "ATK": 3.0, "ASPD": 0.0, "MSPD": 0.03, "size": 0.0, "spHP": 2320.0, "KBR": 0.1}
  - stats kept:   {"HP": 25.0, "ATK": 3.0, "ASPD": 0.1, "MSPD": 0.027, "size": 0.0, "spHP": 265.0, "KBR": 0.0}
- `mysticism:mystical_red_fang`->`mysticism:red_fang` (low)
  - skills+: tensura:godwolf_sense
  - res+: -
  - tag+: - ; tag-: - ; align: merged MAJIN / kept MAJIN
  - mechanics (merged): onRaceSet@RedFang; onActivateAbility@Direwolf; onBeingTargeted@Direwolf
  - stats merged: {"HP": 380.0, "ATK": 3.0, "ASPD": 0.0, "MSPD": 0.03, "size": 0.0, "spHP": 2320.0, "KBR": 0.1}
  - stats kept:   {"HP": 25.0, "ATK": 3.0, "ASPD": 0.1, "MSPD": 0.027, "size": 0.0, "spHP": 265.0, "KBR": 0.0}
- `mysticism:nivalis_frost_wolf`->`mysticism:frost_wolf` (low)
  - skills+: tensura:godwolf_sense, tensura:ultra_instinct, mysticism:cryogenic_cessation
  - res+: -
  - tag+: - ; tag-: - ; align: merged MAJIN / kept MAJIN
  - mechanics (merged): onActivateAbility@Direwolf; onBeingTargeted@Direwolf
  - stats merged: {"HP": 380.0, "ATK": 3.0, "ASPD": 0.0, "MSPD": 0.03, "size": 0.0, "spHP": 2320.0, "KBR": 0.1}
  - stats kept:   {"HP": 25.0, "ATK": 3.0, "ASPD": 0.1, "MSPD": 0.027, "size": 0.0, "spHP": 265.0, "KBR": 0.0}
- `mysticism:blazing_scorch_wolf`->`mysticism:scorch_wolf` (low)
  - skills+: tensura:godwolf_sense, tensura:ultra_instinct, mysticism:profaned_prominence
  - res+: -
  - tag+: - ; tag-: - ; align: merged MAJIN / kept MAJIN
  - mechanics (merged): onActivateAbility@Direwolf; onBeingTargeted@Direwolf
  - stats merged: {"HP": 380.0, "ATK": 3.0, "ASPD": 0.0, "MSPD": 0.03, "size": 0.0, "spHP": 2320.0, "KBR": 0.1}
  - stats kept:   {"HP": 25.0, "ATK": 3.0, "ASPD": 0.1, "MSPD": 0.027, "size": 0.0, "spHP": 265.0, "KBR": 0.0}

## A7 - Insects: Savant = Soul insect

- `mysticism:fire_ant_savant`->`mysticism:flame_soul_insect` (high)
  - skills+: -
  - res+: -
  - tag+: - ; tag-: - ; align: merged MAJIN / kept MAJIN
  - mechanics (merged): onRaceSet@FireAnt
  - stats merged: {"HP": 580.0, "ATK": 0.5, "ASPD": 0.2, "MSPD": 0.015, "size": 0.0, "spHP": 1935.0, "KBR": 0.4}
  - stats kept:   {"HP": 430.0, "ATK": 0.25, "ASPD": 0.1, "MSPD": 0.013, "size": -0.25, "spHP": 2395.0, "KBR": 0.3}
- `mysticism:hardshell_ant_savant`->`mysticism:earth_soul_insect` (high)
  - skills+: -
  - res+: -
  - tag+: - ; tag-: - ; align: merged MAJIN / kept MAJIN
  - mechanics (merged): onRaceSet@HardshellAnt
  - stats merged: {"HP": 900.0, "ATK": 0.0, "ASPD": 0.0, "MSPD": 0.01, "size": -0.25, "spHP": 4635.0, "KBR": 0.8}
  - stats kept:   {"HP": 740.0, "ATK": -0.25, "ASPD": -0.25, "MSPD": -0.005, "size": -0.25, "spHP": 6265.0, "KBR": 0.6}
- `mysticism:stag_beetle_savant`->`mysticism:fantasy_soul_insect`, `mysticism:yellow_centipede_savant`->`mysticism:paralysis_soul_insect` (high)
  - skills+: -
  - res+: -
  - tag+: - ; tag-: - ; align: merged MAJIN / kept MAJIN
- `mysticism:drone_beetle_savant`->`mysticism:lightning_soul_insect` (high)
  - skills+: -
  - res+: -
  - tag+: - ; tag-: - ; align: merged MAJIN / kept MAJIN
  - mechanics (merged): onActivateAbility@DroneBeetleSavant; setFlyingSpeed@DroneBeetleSavant; onRaceSet@DroneBeetle
  - stats merged: {"HP": 430.0, "ATK": 2.0, "ASPD": 1.0, "MSPD": 0.1, "size": 0.0, "spHP": 1835.0, "KBR": 0.3}
  - stats kept:   {"HP": 380.0, "ATK": 2.0, "ASPD": 1.5, "MSPD": 0.15, "size": -0.25, "spHP": 6265.0, "KBR": 0.3}
- `mysticism:blue_centipede_savant`->`mysticism:water_soul_insect` (high)
  - skills+: -
  - res+: -
  - tag+: - ; tag-: - ; align: merged MAJIN / kept MAJIN
  - mechanics (merged): onRaceSet@BlueCentipede
  - stats merged: {"HP": 425.0, "ATK": 2.0, "ASPD": 0.0, "MSPD": 0.35, "size": 0.0, "spHP": 1250.0, "KBR": 0.0}
  - stats kept:   {"HP": 355.0, "ATK": 1.75, "ASPD": 0.0, "MSPD": 0.33, "size": 0.0, "spHP": 1630.0, "KBR": 0.0}
- `mysticism:purple_centipede_savant`->`mysticism:spatial_soul_insect` (high)
  - skills+: -
  - res+: -
  - tag+: - ; tag-: - ; align: merged MAJIN / kept MAJIN
  - mechanics (merged): onRaceSet@PurpleCentipede
  - stats merged: {"HP": 380.0, "ATK": 1.75, "ASPD": 0.8, "MSPD": 0.03, "size": 0.0, "spHP": 1130.0, "KBR": 0.0}
  - stats kept:   {"HP": 355.0, "ATK": 1.5, "ASPD": 0.7, "MSPD": 0.03, "size": 0.0, "spHP": 1480.0, "KBR": 0.0}
- `mysticism:lixivant_mantis_savant`->`mysticism:corrosion_soul_insect`, `mysticism:preying_mantis_savant`->`mysticism:steel_soul_insect`, `mysticism:loxodrome_scorpion_savant`->`mysticism:poison_soul_insect`, `mysticism:singularity_scorpion_savant`->`mysticism:gravity_soul_insect` (high)
  - skills+: -
  - res+: -
  - tag+: - ; tag-: ['tensura:spiritual'] ; align: merged MAJIN / kept MAJIN
- `mysticism:queen_wasp_savant`->`mysticism:star_soul_insect` (high)
  - skills+: -
  - res+: -
  - tag+: - ; tag-: ['tensura:spiritual'] ; align: merged MAJIN / kept MAJIN
  - mechanics (merged): onActivateAbility@QueenWaspSavant; setFlyingSpeed@QueenWaspSavant
  - stats merged: {"HP": 240.0, "ATK": 1.5, "ASPD": 0.5, "MSPD": 0.025, "size": 0.0, "spHP": 1280.0, "KBR": 0.0}
  - stats kept:   {"HP": 200.0, "ATK": 1.25, "ASPD": 0.45, "MSPD": 0.023, "size": 0.0, "spHP": 2010.0, "KBR": 0.0}
- `mysticism:army_wasp_savant`->`mysticism:wind_soul_insect` (high)
  - skills+: -
  - res+: -
  - tag+: - ; tag-: ['tensura:spiritual'] ; align: merged MAJIN / kept MAJIN
  - mechanics (merged): onActivateAbility@ArmyWaspSavant; setFlyingSpeed@ArmyWaspSavant; onRaceSet@ArmyWasp
  - stats merged: {"HP": 600.0, "ATK": 2.5, "ASPD": 0.4, "MSPD": 0.35, "size": 0.5, "spHP": 3650.0, "KBR": 0.0}
  - stats kept:   {"HP": 550.0, "ATK": 2.0, "ASPD": 0.35, "MSPD": 0.0, "size": 0.5, "spHP": 5650.0, "KBR": 0.3}

## A8 - Angels: Ascension angel line vs Mysticism angel line

- `ascension:angel`->`mysticism:lesser_angel` (high)
  - skills+: tensura:light_transform, ascension:angel_wings
  - learn+: tensura:holy_attack_resistance, tensura:gravity_flight
  - res+: tensura:holy_attack_resistance
  - tag+: - ; tag-: ['tensura:has_creative_flight', 'tensura:spawn_as_spiritual', 'tensura:spiritual'] ; align: merged HOLY / kept HOLY
  - mechanics (merged): onRaceSet@Angel("angel"); getUpwardBoost@Angel; onActivateAbility@Harpy
  - stats merged: {"HP": 80.0, "spHP": 480.0, "MSPD": 0.2, "ATK": 3.0}
  - stats kept:   {"HP": 20.0, "ATK": 0.4, "ASPD": 0.0, "MSPD": 0.01, "size": 0.0, "spHP": 90.0, "KBR": 0.1}
- `ascension:archangel`->`mysticism:arch_angel` (high)
  - skills+: tensura:divine_ki_release, tensura:magic_aura, tensura:self_regeneration, tensura:light_transform, ascension:angel_wings
  - learn+: tensura:sacred_haki, tensura:magic_light_transform, tensura:light_attack_nullification, tensura:holy_attack_resistance, tensura:gravity_flight
  - res+: tensura:light_attack_nullification, tensura:holy_attack_resistance
  - tag+: ['tensura:divine'] ; tag-: ['tensura:has_creative_flight', 'tensura:spawn_as_spiritual', 'tensura:spiritual'] ; align: merged HOLY / kept HOLY
  - mechanics (merged): getUpwardBoost@Archangel; onRaceSet@Angel("angel"); onActivateAbility@Harpy
  - stats merged: {"HP": 230.0, "spHP": 1380.0, "MSPD": 0.3, "ATK": 5.0}
  - stats kept:   {"HP": 100.0, "ATK": 2.0, "ASPD": 0.2, "MSPD": 0.01, "size": 0.0, "spHP": 580.0, "KBR": 0.4}
- `ascension:seraphim`->`mysticism:seraph` (high)
  - skills+: tensura:body_armor, tensura:magic_aura, tensura:self_regeneration, tensura:light_transform, ascension:angel_wings
  - learn+: tensura:holy_attack_nullification, tensura:ultraspeed_regeneration, tensura:majesty, tensura:sacred_haki, tensura:magic_light_transform, tensura:light_attack_nullification, tensura:gravity_flight
  - res+: tensura:holy_attack_nullification, tensura:light_attack_nullification
  - tag+: - ; tag-: ['tensura:has_creative_flight'] ; align: merged HOLY / kept HOLY
  - mechanics (merged): getUpwardBoost@Seraphim; onRaceSet@Angel("angel"); onActivateAbility@Harpy
  - stats merged: {"HP": 450.0, "spHP": 2700.0, "MSPD": 0.4, "ATK": 8.0}
  - stats kept:   {"HP": 1060.0, "ATK": 4.0, "ASPD": 0.7, "MSPD": 0.08, "size": 0.0, "spHP": 6300.0, "KBR": 0.8}
- `ascension:fallen_angel`->`mysticism:fallen` (high)
  - skills+: tensura:possession, tensura:body_armor, tensura:magic_aura, tensura:self_regeneration, tensura:light_transform, ascension:angel_wings
  - learn+: tensura:infinite_regeneration, tensura:holy_attack_nullification, tensura:ultraspeed_regeneration, tensura:majesty, tensura:sacred_haki, tensura:magic_light_transform, tensura:light_attack_nullification, tensura:holy_attack_resistance, tensura:gravity_flight
  - res+: tensura:holy_attack_nullification, tensura:light_attack_nullification, tensura:holy_attack_resistance
  - tag+: - ; tag-: - ; align: merged MAJIN / kept MAJIN
  - mechanics (merged): getUpwardBoost@FallenAngel; onRaceSet@Angel("angel"); onActivateAbility@Harpy
  - stats merged: {"HP": 770.0, "spHP": 4620.0, "MSPD": 0.5, "ATK": 12.0}
  - stats kept:   {"HP": 1080.0, "ATK": 4.5, "ASPD": 0.7, "MSPD": 0.08, "size": 0.0, "spHP": 6350.0, "KBR": 0.8}

## A9 - Fallen angels: Mysticism has two parallel fallen lines

- `mysticism:fallen_lesser_angel`->`mysticism:lesser_fallen` (medium)
  - skills+: mysticism:light_manipulation
  - res+: -
  - tag+: ['tensura:has_creative_flight', 'tensura:spiritual'] ; tag-: - ; align: merged MAJIN / kept MAJIN
  - mechanics (merged): onRaceSet@FallenLesserAngel(IntrinsicMysticism.MAGISTEEL_BODY); onActivateAbility@FallenLesserAngel; getRespawnDimension@FallenLesserAngel; triggerEvolutionRewards@FallenLesserAngel(Intrinsic.LIGHT_TRANSFORM,Intrinsic.POSSESSION,IntrinsicMysticism.MAGISTEEL_BODY,TensuraAttributes.MAX_AURA,TensuraAttributes.MAX_MAGICULE)
  - stats merged: {"HP": 20.0, "ATK": 0.4, "ASPD": 0.0, "MSPD": 0.01, "size": 0.0, "spHP": 90.0, "KBR": 0.1}
  - stats kept:   {"HP": 30.0, "ATK": 0.5, "ASPD": 0.1, "MSPD": 0.01, "size": 0.0, "spHP": 100.0, "KBR": 0.1}
- `mysticism:fallen_greater_angel`->`mysticism:greater_fallen` (medium)
  - skills+: mysticism:light_manipulation
  - res+: -
  - tag+: ['tensura:has_creative_flight', 'tensura:spiritual'] ; tag-: - ; align: merged MAJIN / kept MAJIN
  - mechanics (merged): onRaceSet@FallenLesserAngel(IntrinsicMysticism.MAGISTEEL_BODY); onActivateAbility@FallenLesserAngel; getRespawnDimension@FallenLesserAngel; triggerEvolutionRewards@FallenLesserAngel(Intrinsic.LIGHT_TRANSFORM,Intrinsic.POSSESSION,IntrinsicMysticism.MAGISTEEL_BODY,TensuraAttributes.MAX_AURA,TensuraAttributes.MAX_MAGICULE)
  - stats merged: {"HP": 60.0, "ATK": 1.0, "ASPD": 0.0, "MSPD": 0.02, "size": 0.0, "spHP": 200.0, "KBR": 0.2}
  - stats kept:   {"HP": 80.0, "ATK": 1.2, "ASPD": 0.2, "MSPD": 0.02, "size": 0.0, "spHP": 220.0, "KBR": 0.2}
- `mysticism:fallen_arch_angel`->`mysticism:arch_fallen` (medium)
  - skills+: mysticism:light_manipulation
  - res+: -
  - tag+: ['tensura:has_creative_flight', 'tensura:spiritual'] ; tag-: - ; align: merged MAJIN / kept MAJIN
  - mechanics (merged): onRaceSet@FallenLesserAngel(IntrinsicMysticism.MAGISTEEL_BODY); onActivateAbility@FallenLesserAngel; getRespawnDimension@FallenLesserAngel; triggerEvolutionRewards@FallenLesserAngel(Intrinsic.LIGHT_TRANSFORM,Intrinsic.POSSESSION,IntrinsicMysticism.MAGISTEEL_BODY,TensuraAttributes.MAX_AURA,TensuraAttributes.MAX_MAGICULE)
  - stats merged: {"HP": 100.0, "ATK": 2.0, "ASPD": 0.2, "MSPD": 0.01, "size": 0.0, "spHP": 580.0, "KBR": 0.4}
  - stats kept:   {"HP": 110.0, "ATK": 2.3, "ASPD": 0.4, "MSPD": 0.01, "size": 0.0, "spHP": 600.0, "KBR": 0.4}
- `mysticism:fallen_cherub`->`mysticism:fallen_lord` (medium)
  - skills+: mysticism:light_manipulation
  - res+: -
  - tag+: ['tensura:has_creative_flight', 'tensura:spiritual'] ; tag-: - ; align: merged MAJIN / kept MAJIN
  - mechanics (merged): onRaceSet@FallenLesserAngel(IntrinsicMysticism.MAGISTEEL_BODY); onActivateAbility@FallenLesserAngel; getRespawnDimension@FallenLesserAngel; triggerEvolutionRewards@FallenLesserAngel(Intrinsic.LIGHT_TRANSFORM,Intrinsic.POSSESSION,IntrinsicMysticism.MAGISTEEL_BODY,TensuraAttributes.MAX_AURA,TensuraAttributes.MAX_MAGICULE)
  - stats merged: {"HP": 620.0, "ATK": 3.0, "ASPD": 0.5, "MSPD": 0.04, "size": 0.0, "spHP": 3702.0, "KBR": 0.6}
  - stats kept:   {"HP": 640.0, "ATK": 3.5, "ASPD": 0.8, "MSPD": 0.04, "size": 0.0, "spHP": 3742.0, "KBR": 0.6}
- `mysticism:fallen_seraph`->`mysticism:fallen` (high)
  - skills+: mysticism:light_manipulation, mysticism:light_domination
  - res+: -
  - tag+: ['tensura:has_creative_flight'] ; tag-: - ; align: merged MAJIN / kept MAJIN
  - mechanics (merged): onRaceSet@FallenLesserAngel(IntrinsicMysticism.MAGISTEEL_BODY); onActivateAbility@FallenLesserAngel; getRespawnDimension@FallenLesserAngel; triggerEvolutionRewards@FallenLesserAngel(Intrinsic.LIGHT_TRANSFORM,Intrinsic.POSSESSION,IntrinsicMysticism.MAGISTEEL_BODY,TensuraAttributes.MAX_AURA,TensuraAttributes.MAX_MAGICULE)
  - stats merged: {"HP": 1060.0, "ATK": 4.0, "ASPD": 0.7, "MSPD": 0.08, "size": 0.0, "spHP": 6300.0, "KBR": 0.8}
  - stats kept:   {"HP": 1080.0, "ATK": 4.5, "ASPD": 0.7, "MSPD": 0.08, "size": 0.0, "spHP": 6350.0, "KBR": 0.8}

## A10 - Elementals / Spirits: Mysticism elemental vs Ascension djinn vs Slime Throne Extras wisp

- `ascension:whisper_djinn`->`mysticism:lesser_elemental` (medium)
  - skills+: tensura:self_regeneration, tensura:charm
  - learn+: tensura:magic_sense, tensura:danger_sense, tensura:farsight, tensura:magic_resistance
  - res+: tensura:magic_resistance
  - tag+: - ; tag-: ['tensura:has_creative_flight', 'tensura:spawn_as_spiritual', 'tensura:spiritual'] ; align: merged DEFAULT / kept DEFAULT
  - mechanics (merged): onRaceSet@WhisperDjinn("whisper_djinn")
  - stats merged: {"HP": 65.0, "spHP": 390.0, "MSPD": 0.1, "ATK": 3.0}
  - stats kept:   {"HP": -12.0, "ATK": -0.8, "ASPD": 0.0, "MSPD": 0.01, "size": -0.75, "spHP": 120.0, "KBR": 0.0}
- `ascension:trickster_djinn`->`mysticism:medium_elemental` (low)
  - skills+: tensura:self_regeneration, tensura:charm
  - learn+: tensura:magic_aura, tensura:mana_manipulation, tensura:magic_sense, tensura:danger_sense, tensura:farsight, tensura:magic_resistance
  - res+: tensura:magic_resistance
  - tag+: - ; tag-: ['tensura:has_creative_flight', 'tensura:spiritual'] ; align: merged DEFAULT / kept DEFAULT
  - mechanics (merged): onRaceSet@WhisperDjinn("whisper_djinn")
  - stats merged: {"HP": 160.0, "spHP": 960.0, "MSPD": 0.15, "ATK": 5.0}
  - stats kept:   {"HP": 5.0, "ATK": -0.5, "ASPD": 0.1, "MSPD": 0.02, "size": -0.5, "spHP": 425.0, "KBR": 0.0}
- `ascension:phantom_djinn`->`mysticism:medium_elemental` (low)
  - skills+: tensura:body_armor, tensura:self_regeneration, tensura:charm
  - learn+: tensura:snake_eye, tensura:spatial_motion, tensura:spatial_attack_resistance, tensura:magic_aura, tensura:mana_manipulation, tensura:magic_sense, tensura:danger_sense, tensura:farsight, tensura:magic_resistance
  - res+: tensura:spatial_attack_resistance, tensura:magic_resistance
  - tag+: - ; tag-: ['tensura:has_creative_flight', 'tensura:spiritual'] ; align: merged DEFAULT / kept DEFAULT
  - mechanics (merged): onRaceSet@WhisperDjinn("whisper_djinn")
  - stats merged: {"HP": 285.0, "spHP": 1710.0, "MSPD": 0.2, "ATK": 6.0}
  - stats kept:   {"HP": 5.0, "ATK": -0.5, "ASPD": 0.1, "MSPD": 0.02, "size": -0.5, "spHP": 425.0, "KBR": 0.0}
- `ascension:royal_djinn`->`mysticism:greater_elemental` (low)
  - skills+: tensura:divine_ki_release, tensura:body_armor, tensura:self_regeneration, tensura:charm
  - learn+: tensura:thought_acceleration, tensura:sacred_haki, tensura:holy_attack_resistance, tensura:flame_attack_resistance, tensura:snake_eye, tensura:spatial_motion, tensura:spatial_attack_resistance, tensura:magic_aura, tensura:mana_manipulation, tensura:magic_sense, tensura:danger_sense, tensura:farsight, tensura:magic_resistance
  - res+: tensura:holy_attack_resistance, tensura:flame_attack_resistance, tensura:spatial_attack_resistance, tensura:magic_resistance
  - tag+: ['tensura:divine'] ; tag-: ['tensura:has_creative_flight', 'tensura:spawn_as_spiritual', 'tensura:spiritual'] ; align: merged HOLY / kept DEFAULT
  - mechanics (merged): onRaceSet@WhisperDjinn("whisper_djinn")
  - stats merged: {"HP": 430.0, "spHP": 2580.0, "MSPD": 0.25, "ATK": 8.0}
  - stats kept:   {"HP": 180.0, "ATK": 0.0, "ASPD": 0.2, "MSPD": 0.02, "size": 0.0, "spHP": 1260.0, "KBR": 0.0}
- `ascension:wishbound_djinn`->`mysticism:greater_elemental` (low)
  - skills+: tensura:light_transform, tensura:divine_ki_release, tensura:body_armor, tensura:self_regeneration, tensura:charm
  - learn+: tensura:ultraspeed_regeneration, tensura:multilayer_barrier, tensura:magic_nullification, tensura:thought_acceleration, tensura:sacred_haki, tensura:holy_attack_resistance, tensura:flame_attack_resistance, tensura:snake_eye, tensura:spatial_motion, tensura:spatial_attack_resistance, tensura:magic_aura, tensura:mana_manipulation, tensura:magic_sense, tensura:danger_sense, tensura:farsight, tensura:magic_resistance
  - res+: tensura:magic_nullification, tensura:holy_attack_resistance, tensura:flame_attack_resistance, tensura:spatial_attack_resistance, tensura:magic_resistance
  - tag+: ['tensura:divine'] ; tag-: ['tensura:has_creative_flight', 'tensura:spawn_as_spiritual', 'tensura:spiritual'] ; align: merged HOLY / kept DEFAULT
  - mechanics (merged): onRaceSet@WhisperDjinn("whisper_djinn")
  - stats merged: {"HP": 605.0, "spHP": 3630.0, "MSPD": 0.3, "ATK": 10.0}
  - stats kept:   {"HP": 180.0, "ATK": 0.0, "ASPD": 0.2, "MSPD": 0.02, "size": 0.0, "spHP": 1260.0, "KBR": 0.0}
- `ascension:primordial_djinn`->`mysticism:elemental_lord` (low)
  - skills+: tensura:titanification, tensura:light_transform, tensura:divine_ki_release, tensura:body_armor, tensura:self_regeneration, tensura:charm
  - learn+: tensura:hero_haki, tensura:mortal_fear, tensura:holy_attack_nullification, tensura:ultraspeed_regeneration, tensura:multilayer_barrier, tensura:magic_nullification, tensura:thought_acceleration, tensura:sacred_haki, tensura:holy_attack_resistance, tensura:flame_attack_resistance, tensura:snake_eye, tensura:spatial_motion, tensura:spatial_attack_resistance, tensura:magic_aura, tensura:mana_manipulation, tensura:magic_sense, tensura:danger_sense, tensura:farsight, tensura:magic_resistance
  - res+: tensura:holy_attack_nullification, tensura:magic_nullification, tensura:holy_attack_resistance, tensura:flame_attack_resistance, tensura:spatial_attack_resistance, tensura:magic_resistance
  - tag+: ['tensura:divine'] ; tag-: ['tensura:has_creative_flight', 'tensura:spawn_as_spiritual', 'tensura:spiritual'] ; align: merged HOLY / kept DEFAULT
  - mechanics (merged): onRaceSet@WhisperDjinn("whisper_djinn")
  - stats merged: {"HP": 795.0, "spHP": 4770.0, "MSPD": 0.4, "ATK": 12.0}
  - stats kept:   {"HP": 430.0, "ATK": 1.0, "ASPD": 0.35, "MSPD": 0.02, "size": 0.0, "spHP": 8625.0, "KBR": 0.0}
- `ascension:ascended_djinn`->`mysticism:elemental_lord` (low)
  - skills+: tensura:titanification, tensura:light_transform, tensura:divine_ki_release, tensura:body_armor, tensura:self_regeneration, tensura:charm
  - learn+: tensura:infinite_regeneration, tensura:law_manipulation, tensura:hero_haki, tensura:mortal_fear, tensura:holy_attack_nullification, tensura:ultraspeed_regeneration, tensura:multilayer_barrier, tensura:magic_nullification, tensura:thought_acceleration, tensura:sacred_haki, tensura:holy_attack_resistance, tensura:flame_attack_resistance, tensura:snake_eye, tensura:spatial_motion, tensura:spatial_attack_resistance, tensura:magic_aura, tensura:mana_manipulation, tensura:magic_sense, tensura:danger_sense, tensura:farsight, tensura:magic_resistance
  - res+: tensura:holy_attack_nullification, tensura:magic_nullification, tensura:holy_attack_resistance, tensura:flame_attack_resistance, tensura:spatial_attack_resistance, tensura:magic_resistance
  - tag+: ['tensura:divine'] ; tag-: ['tensura:has_creative_flight', 'tensura:spawn_as_spiritual', 'tensura:spiritual'] ; align: merged HOLY / kept DEFAULT
  - mechanics (merged): onRaceSet@WhisperDjinn("whisper_djinn")
  - stats merged: {"HP": 970.0, "spHP": 5820.0, "MSPD": 0.5, "ATK": 13.0}
  - stats kept:   {"HP": 430.0, "ATK": 1.0, "ASPD": 0.35, "MSPD": 0.02, "size": 0.0, "spHP": 8625.0, "KBR": 0.0}
- `ascension:sovereign_djinn`->`mysticism:elemental_lord` (low)
  - skills+: tensura:drain, tensura:blood_mist, tensura:titanification, tensura:light_transform, tensura:divine_ki_release, tensura:body_armor, tensura:self_regeneration, tensura:charm
  - learn+: tensura:majesty, tensura:magic_darkness_transform, tensura:spatial_attack_nullification, tensura:infinite_regeneration, tensura:law_manipulation, tensura:hero_haki, tensura:mortal_fear, tensura:holy_attack_nullification, tensura:ultraspeed_regeneration, tensura:multilayer_barrier, tensura:magic_nullification, tensura:thought_acceleration, tensura:sacred_haki, tensura:holy_attack_resistance, tensura:flame_attack_resistance, tensura:snake_eye, tensura:spatial_motion, tensura:spatial_attack_resistance, tensura:magic_aura, tensura:mana_manipulation, tensura:magic_sense, tensura:danger_sense, tensura:farsight, tensura:magic_resistance
  - res+: tensura:spatial_attack_nullification, tensura:holy_attack_nullification, tensura:magic_nullification, tensura:holy_attack_resistance, tensura:flame_attack_resistance, tensura:spatial_attack_resistance, tensura:magic_resistance
  - tag+: ['tensura:divine'] ; tag-: ['tensura:has_creative_flight', 'tensura:spawn_as_spiritual', 'tensura:spiritual'] ; align: merged HOLY / kept DEFAULT
  - mechanics (merged): onRaceSet@WhisperDjinn("whisper_djinn")
  - stats merged: {"HP": 1135.0, "spHP": 6810.0, "MSPD": 0.6, "ATK": 14.0}
  - stats kept:   {"HP": 430.0, "ATK": 1.0, "ASPD": 0.35, "MSPD": 0.02, "size": 0.0, "spHP": 8625.0, "KBR": 0.0}
- `ascension:infinite_djinn`->`mysticism:divine_majin_elemental` (low)
  - skills+: tensura:giantification, tensura:drain, tensura:blood_mist, tensura:titanification, tensura:light_transform, tensura:body_armor, tensura:self_regeneration, tensura:charm
  - learn+: tensura:ultra_instinct, tensura:earth_manipulation, tensura:majesty, tensura:magic_darkness_transform, tensura:spatial_attack_nullification, tensura:infinite_regeneration, tensura:law_manipulation, tensura:hero_haki, tensura:mortal_fear, tensura:holy_attack_nullification, tensura:ultraspeed_regeneration, tensura:multilayer_barrier, tensura:magic_nullification, tensura:thought_acceleration, tensura:sacred_haki, tensura:holy_attack_resistance, tensura:flame_attack_resistance, tensura:snake_eye, tensura:spatial_motion, tensura:spatial_attack_resistance, tensura:magic_aura, tensura:mana_manipulation, tensura:magic_sense, tensura:danger_sense, tensura:farsight, tensura:magic_resistance
  - res+: tensura:spatial_attack_nullification, tensura:holy_attack_nullification, tensura:magic_nullification, tensura:holy_attack_resistance, tensura:flame_attack_resistance, tensura:spatial_attack_resistance, tensura:magic_resistance
  - tag+: - ; tag-: - ; align: merged HOLY / kept MAJIN
  - mechanics (merged): onRaceSet@WhisperDjinn("whisper_djinn")
  - stats merged: {"HP": 1280.0, "spHP": 7680.0, "MSPD": 0.8, "ATK": 15.0}
  - stats kept:   {"HP": 680.0, "ATK": 2.0, "ASPD": 0.5, "MSPD": 0.1, "size": 0.0, "spHP": 12630.0, "KBR": 0.5}
- `ascension:omniversal_djinn`->`mysticism:divine_elemental` (low)
  - skills+: tensura:giantification, tensura:drain, tensura:blood_mist, tensura:titanification, tensura:light_transform, tensura:body_armor, tensura:self_regeneration, tensura:charm
  - learn+: tensura:physical_attack_nullification, tensura:ultra_instinct, tensura:earth_manipulation, tensura:majesty, tensura:magic_darkness_transform, tensura:spatial_attack_nullification, tensura:infinite_regeneration, tensura:law_manipulation, tensura:hero_haki, tensura:mortal_fear, tensura:holy_attack_nullification, tensura:ultraspeed_regeneration, tensura:multilayer_barrier, tensura:magic_nullification, tensura:thought_acceleration, tensura:sacred_haki, tensura:holy_attack_resistance, tensura:flame_attack_resistance, tensura:snake_eye, tensura:spatial_motion, tensura:spatial_attack_resistance, tensura:magic_aura, tensura:mana_manipulation, tensura:magic_sense, tensura:danger_sense, tensura:farsight, tensura:magic_resistance
  - res+: tensura:physical_attack_nullification, tensura:spatial_attack_nullification, tensura:holy_attack_nullification, tensura:magic_nullification, tensura:holy_attack_resistance, tensura:flame_attack_resistance, tensura:spatial_attack_resistance, tensura:magic_resistance
  - tag+: - ; tag-: ['tensura:has_creative_flight', 'tensura:spawn_as_spiritual'] ; align: merged HOLY / kept DEFAULT
  - mechanics (merged): onRaceSet@WhisperDjinn("whisper_djinn")
  - stats merged: {"HP": 1470.0, "spHP": 8820.0, "MSPD": 1.0, "ATK": 16.0}
  - stats kept:   {"HP": 680.0, "ATK": 2.0, "ASPD": 0.5, "MSPD": 0.1, "size": 0.0, "spHP": 12630.0, "KBR": 0.5}
- `stextras:wispfolk`->`mysticism:lesser_elemental` (medium)
  - skills+: tensura:wind_transform, tensura:magic_resistance
  - res+: tensura:magic_resistance
  - tag+: - ; tag-: ['tensura:has_creative_flight'] ; align: merged MAJIN / kept DEFAULT
  - mechanics (merged): onActivateAbility@Wispfolk(STExtrasMobEffects.WISP_MODE); getRespawnDimension@Wispfolk(TensuraDimensions.LABYRINTH)
  - stats merged: {"HP": 0.0, "ATK": -0.7, "ASPD": 0.0, "MSPD": 0.03, "size": -0.25, "spHP": 0.0, "KBR": 0.0}
  - stats kept:   {"HP": -12.0, "ATK": -0.8, "ASPD": 0.0, "MSPD": 0.01, "size": -0.75, "spHP": 120.0, "KBR": 0.0}
- `stextras:gale_wisp`->`mysticism:medium_elemental` (medium)
  - skills+: tensura:wind_transform, tensura:magic_resistance
  - res+: tensura:magic_resistance
  - tag+: ['tensura:spawn_as_spiritual'] ; tag-: ['tensura:has_creative_flight'] ; align: merged MAJIN / kept DEFAULT
  - mechanics (merged): onActivateAbility@Wispfolk(STExtrasMobEffects.WISP_MODE); getRespawnDimension@Wispfolk(TensuraDimensions.LABYRINTH)
  - stats merged: {"HP": 30.0, "ATK": -0.5, "ASPD": 0.0, "MSPD": 0.04, "size": -0.25, "spHP": 300.0, "KBR": 0.0}
  - stats kept:   {"HP": 5.0, "ATK": -0.5, "ASPD": 0.1, "MSPD": 0.02, "size": -0.5, "spHP": 425.0, "KBR": 0.0}
- `stextras:zephyr_wisp`->`mysticism:greater_elemental` (medium)
  - skills+: tensura:wind_transform, tensura:magic_resistance
  - res+: tensura:magic_resistance
  - tag+: - ; tag-: ['tensura:has_creative_flight', 'tensura:spawn_as_spiritual'] ; align: merged MAJIN / kept DEFAULT
  - mechanics (merged): getRespawnDimension@ZephyrWisp; onActivateAbility@Wispfolk(STExtrasMobEffects.WISP_MODE)
  - stats merged: {"HP": 580.0, "ATK": 4.0, "ASPD": 0.5, "MSPD": 0.07, "size": -0.15, "spHP": 3000.0, "KBR": 0.1}
  - stats kept:   {"HP": 180.0, "ATK": 0.0, "ASPD": 0.2, "MSPD": 0.02, "size": 0.0, "spHP": 1260.0, "KBR": 0.0}
- `stextras:divine_wisp`->`mysticism:divine_elemental` (medium)
  - skills+: tensura:wind_transform, tensura:magic_resistance
  - res+: tensura:magic_resistance
  - tag+: ['stextras:elemental_souls/wind_max_evos', 'tensura:spiritual'] ; tag-: ['tensura:has_creative_flight', 'tensura:spawn_as_spiritual'] ; align: merged MAJIN / kept DEFAULT
  - mechanics (merged): getRespawnDimension@ZephyrWisp; onActivateAbility@Wispfolk(STExtrasMobEffects.WISP_MODE)
  - stats merged: {"HP": 980.0, "ATK": 6.0, "ASPD": 1.0, "MSPD": 0.12, "size": -0.15, "spHP": 6000.0, "KBR": 0.2}
  - stats kept:   {"HP": 680.0, "ATK": 2.0, "ASPD": 0.5, "MSPD": 0.1, "size": 0.0, "spHP": 12630.0, "KBR": 0.5}

## A11 - Fox: Ascension kitsune vs Slime Throne Extras mystic fox

- `ascension:kitsune`->`stextras:mystic_fox` (high)
  - skills+: tensura:charm, ascension:sharpened_claws
  - learn+: tensura:magic_sense, tensura:danger_sense, tensura:farsight, tensura:flame_attack_resistance
  - res+: tensura:flame_attack_resistance
  - tag+: - ; tag-: ['tensura:spiritual'] ; align: merged DEFAULT / kept MAJIN
  - stats merged: {"HP": 150.0, "spHP": 900.0, "MSPD": 0.15, "ATK": 5.0}
  - stats kept:   {"HP": 12.0, "ATK": 0.0, "ASPD": -0.5, "MSPD": 0.02, "size": 0.0, "spHP": 0.0, "KBR": 0.0}
- `ascension:three_tail_fox`->`stextras:mystic_fox` (medium)
  - skills+: tensura:charm, ascension:sharpened_claws
  - learn+: tensura:magic_aura, tensura:mana_manipulation, tensura:snake_eye, tensura:magic_resistance, tensura:magic_sense, tensura:danger_sense, tensura:farsight, tensura:flame_attack_resistance
  - res+: tensura:magic_resistance, tensura:flame_attack_resistance
  - tag+: - ; tag-: ['tensura:spiritual'] ; align: merged DEFAULT / kept MAJIN
  - stats merged: {"HP": 380.0, "spHP": 2280.0, "MSPD": 0.25, "ATK": 8.0}
  - stats kept:   {"HP": 12.0, "ATK": 0.0, "ASPD": -0.5, "MSPD": 0.02, "size": 0.0, "spHP": 0.0, "KBR": 0.0}
- `ascension:six_tail_fox`->`stextras:mystic_fox` (medium)
  - skills+: tensura:divine_ki_release, tensura:charm, ascension:sharpened_claws
  - learn+: tensura:ultraspeed_regeneration, tensura:spatial_motion, tensura:thought_acceleration, tensura:sacred_haki, tensura:flame_attack_nullification, tensura:holy_attack_resistance, tensura:magic_aura, tensura:mana_manipulation, tensura:snake_eye, tensura:magic_resistance, tensura:magic_sense, tensura:danger_sense, tensura:farsight, tensura:flame_attack_resistance
  - res+: tensura:flame_attack_nullification, tensura:holy_attack_resistance, tensura:magic_resistance, tensura:flame_attack_resistance
  - tag+: ['tensura:divine'] ; tag-: ['tensura:spiritual'] ; align: merged DEFAULT / kept MAJIN
  - stats merged: {"HP": 665.0, "spHP": 3990.0, "MSPD": 0.35, "ATK": 12.0}
  - stats kept:   {"HP": 12.0, "ATK": 0.0, "ASPD": -0.5, "MSPD": 0.02, "size": 0.0, "spHP": 0.0, "KBR": 0.0}
- `ascension:nine_tail_fox`->`stextras:ninetail` (high)
  - skills+: tensura:light_transform, tensura:divine_ki_release, ascension:sharpened_claws
  - learn+: tensura:infinite_regeneration, tensura:majesty, tensura:magic_nullification, tensura:holy_attack_nullification, tensura:ultraspeed_regeneration, tensura:spatial_motion, tensura:thought_acceleration, tensura:sacred_haki, tensura:flame_attack_nullification, tensura:holy_attack_resistance, tensura:magic_aura, tensura:mana_manipulation, tensura:snake_eye, tensura:magic_resistance, tensura:magic_sense, tensura:danger_sense, tensura:farsight, tensura:flame_attack_resistance
  - res+: tensura:magic_nullification, tensura:holy_attack_nullification, tensura:flame_attack_nullification, tensura:holy_attack_resistance, tensura:magic_resistance, tensura:flame_attack_resistance
  - tag+: ['tensura:divine'] ; tag-: ['tensura:spiritual'] ; align: merged DEFAULT / kept MAJIN
  - stats merged: {"HP": 1070.0, "spHP": 6420.0, "MSPD": 0.5, "ATK": 16.0}
  - stats kept:   {"HP": 300.0, "ATK": 5.0, "ASPD": 0.5, "MSPD": 0.08, "size": 0.0, "spHP": 4500.0, "KBR": 0.2}
- `ascension:divine_kitsune`->`stextras:divine_fox` (high)
  - skills+: tensura:light_transform, tensura:divine_ki_release, ascension:sharpened_claws
  - learn+: tensura:mana_manipulation, tensura:infinite_regeneration, tensura:majesty, tensura:magic_nullification, tensura:holy_attack_nullification, tensura:ultraspeed_regeneration, tensura:spatial_motion, tensura:thought_acceleration, tensura:sacred_haki, tensura:flame_attack_nullification, tensura:holy_attack_resistance, tensura:magic_aura, tensura:snake_eye, tensura:magic_resistance, tensura:magic_sense, tensura:danger_sense, tensura:farsight, tensura:flame_attack_resistance
  - res+: tensura:magic_nullification, tensura:holy_attack_nullification, tensura:flame_attack_nullification, tensura:holy_attack_resistance, tensura:magic_resistance, tensura:flame_attack_resistance
  - tag+: - ; tag-: ['stextras:elemental_souls/earth_max_evos', 'tensura:divine', 'tensura:spiritual'] ; align: merged DEFAULT / kept MAJIN
  - stats merged: {"HP": 1250.0, "spHP": 7500.0, "MSPD": 0.6, "ATK": 18.0}
  - stats kept:   {"HP": 980.0, "ATK": 6.0, "ASPD": 1.1, "MSPD": 0.1, "size": 0.0, "spHP": 7000.0, "KBR": 0.3}

## A12 - Soul beast: tensura:spirit_beast = stextras:soul_beast

- `stextras:soul_beast`->`tensura:spirit_beast` (medium)
  - skills+: -
  - res+: -
  - tag+: - ; tag-: ['tensura:beastfolk'] ; align: merged MAJIN / kept HOLY
  - mechanics (merged): onActivateAbility@MysticFox(MobEffects.MOVEMENT_SPEED)
  - stats merged: {"HP": 160.0, "ATK": 3.0, "ASPD": 0.0, "MSPD": 0.04, "size": 0.0, "spHP": 440.0, "KBR": 0.1}
  - stats kept:   {"HP": 580.0, "ATK": 4.0, "ASPD": 0.6, "MSPD": 0.1, "size": 0.0, "spHP": 6340.0, "KBR": 0.2}

## A13 - Human saint ladder: Mysticism restricted human vs Tensura human

- `mysticism:restricted_human`->`tensura:human` (low)
  - skills+: mysticism:restricted
  - res+: -
  - tag+: - ; tag-: ['tensura:human_like'] ; align: merged DEFAULT / kept DEFAULT
  - stats merged: {"HP": 10.0, "ATK": 0.5, "ASPD": 0.1, "MSPD": 0.05, "size": 0.0, "spHP": 0.0, "KBR": 0.0}
  - stats kept:   {"HP": 0.0, "ATK": 0.0, "ASPD": 0.0, "MSPD": 0.0, "size": 0.0, "spHP": 0.0, "KBR": 0.0}
- `mysticism:restricted_saint`->`tensura:human_saint` (low)
  - skills+: mysticism:restricted
  - res+: -
  - tag+: - ; tag-: ['tensura:spiritual'] ; align: merged DEFAULT / kept HOLY
  - stats merged: {"HP": 120.0, "ATK": 1.5, "ASPD": 0.3, "MSPD": 0.015, "size": 0.0, "spHP": 450.0, "KBR": 0.15}
  - stats kept:   {"HP": 480.0, "ATK": 2.0, "ASPD": 0.5, "MSPD": 0.05, "size": 0.0, "spHP": 3000.0, "KBR": 0.2}
- `mysticism:bound_enlightenment`->`tensura:enlightened_human` (low)
  - skills+: mysticism:restricted, mysticism:tenacity
  - res+: -
  - tag+: ['tensura:spiritual'] ; tag-: - ; align: merged DEFAULT / kept DEFAULT
  - stats merged: {"HP": 720.0, "ATK": 3.0, "ASPD": 0.75, "MSPD": 0.075, "size": 0.0, "spHP": 4500.0, "KBR": 0.3}
  - stats kept:   {"HP": 80.0, "ATK": 1.0, "ASPD": 0.2, "MSPD": 0.01, "size": 0.0, "spHP": 300.0, "KBR": 0.1}
- `mysticism:heavenly_restriction`->`tensura:divine_human` (low)
  - skills+: mysticism:restricted, mysticism:tenacity
  - res+: -
  - tag+: - ; tag-: - ; align: merged DEFAULT / kept HOLY
  - stats merged: {"HP": 1470.0, "ATK": 4.5, "ASPD": 1.05, "MSPD": 0.15, "size": 0.0, "spHP": 9000.0, "KBR": 0.45}
  - stats kept:   {"HP": 980.0, "ATK": 3.0, "ASPD": 0.7, "MSPD": 0.1, "size": 0.0, "spHP": 6000.0, "KBR": 0.3}
