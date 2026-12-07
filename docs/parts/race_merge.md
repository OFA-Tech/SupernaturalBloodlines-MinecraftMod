# Part: raceMerge

Requires: `tensura` (config key `raceMerge`, class `parts/racemerge/RaceMergePart`). Design: `docs/superpowers/specs/2026-12-07-race-merge-design.md`; plan: `docs/superpowers/plans/2026-12-07-race-merge.md`; evidence: `2026-12-07-race-merge-audit.md` and `2026-12-07-start-races-and-merged-skills.md`; rules R570-R579 in `docs/superpowers/specs/SPECIES-RULES.md`. Each group is live only when all the mods it names are loaded: it works with any subset of the addons.

## What it does

1. **Start pool 44 -> 36** (R570): `ReincarnationMenu.getRacePool` and `getRandomRacePool` are wrapped (`mixin/racemerge/ReincarnationMenuMixin`, MixinExtras `@WrapMethod`, so it sees what Ascension's and Horizons' hooks added). Removed: `tensura:ogre`, `ascension:zombie` (both still reachable by evolution), `mysticism:dragonoid`, `ascension:angel`, `ascension:fledgling_bloodfiend`, `ascension:whisper_djinn`, `mysticism:attuned_wyrm`, `tensurahorizons:arachnid`. The six `ReincarnationConfig.Races` lists are only read through those two methods (the menu's `racePool` int picks the list); Tensura's screen, `RacePreview` and Great Sage's `ReincarnationScene` call the same two methods (read in the jars), so one hook covers the three. A pick that slips through lands on the first stage: `RaceRedirect` (R571).
2. **Merge** (R571, R572): 76 ids of groups A1-A12 (not A13 Restricted Human, not the four wisps, not `mysticism:true_dragonoid`). Every set of a merged race (menu, command, mod, evolution list, default, awakening, harvest festival) is cancelled and re-done on the kept stage (`RaceRedirect`, on `RaceEvents.SET_RACE`); `getNextEvolutions` and `getDefaultEvolution` of every race instance hide merged ids and carry the table's added edges (`mixin/racemerge/EvolutionListMixin`, also a wrap, after the apex hook). Awakening and harvest-festival targets live on Tensura's race classes and `RaceHelper` calls them directly: they are enforced when set, not hidden in the screen.
3. **Union** (R574): `UnionGrants`: the kept stage gets the skills and resistances of the stages merged into it (`SkillOwners` source `race_merge`; the mark `supernaturalbloodlines:granted` on the skill instance is the per-player record). A tick after a race change, at login, and when the switch changes. Taken back only for a non-evolution set and when the switch goes off; a skill the player had before is never marked. Movement tags (`has_creative_flight` for Dragonewt and the Fallen stages, from Dragonoid and the fallen angels) are a datapack tag file (`data/tensura/tags/manascore_race/races/has_creative_flight.json`, `part_enabled raceMerge`): they follow the part, not the live switch.
4. **Migration** (R577): `RaceMigration` at login moves a player on a merged race to the kept stage, tells them (`supernaturalbloodlines.race_merge.moved`: "Your race %1$s is now %2$s"), then grants the union. EP, aura, magicule and skills are recorded first and put back if the set changed them.
5. **Looks** (R576): a merged race does not exist on a player any more, so the kept race's family and look draw (`race_forms/*.json`, `looks.json` need no change; every merged id keeps its row for a saved world that is read with the switch off).

## What `setRace` does to EP and skills (measured, `SetRaceMeasureGameTests`)

ManasCore 4.0.0.2 `RaceStorage.setRace` fires `SET_RACE`, removes the old race's attribute modifiers, (evolution only: copies the old instance's NBT and calls `onRaceEvolution`), stores the new instance, adds its modifiers, heals, `onRaceSet`, `learnIntrinsicSkills`. Measured with an EP-heavy player (5,000,000 EP, 2,000,000 aura, 1,900,000 magicule, three own skills) over the 76 merged -> kept pairs, with `evolution` false and true (152 sets): **EP, aura, magicule and skills are untouched in 148**. In 4 (Ascension Trickster / Phantom Djinn -> Mysticism Medium Elemental) max magicule drops by 100 and magicule and EP with it: the djinn's own race bonus leaves with the race. The migration records max aura / max magicule / aura / magicule / skills (copies of the skill instances) before the set and puts back whatever changed (`RaceMigration.Kept.restore`); `evolution=false` is used (an evolution would also run `triggerEvolutionRewards`, a bonus the player did not earn).

## The table (`data/supernaturalbloodlines/race_merge/*.json`)

Built by `tools/race_merge/build_merge_data.py` from the audit extraction (the files are checked in; `MergeTableTest` pins the invariants). One file per group, listed in `index.json`:

| Key | Meaning |
|---|---|
| `neoforge:conditions` | what a datapack author reads: `mod_loaded` for every mod of the group and `part_enabled raceMerge` (the loader itself reads `mods`) |
| `mods` | the group is live only when all are loaded |
| `merge` | merged id -> kept stage (one hop; no kept id is itself merged) |
| `start_remove` | removed start race -> the first stage a pick lands on |
| `edges_add`, `edges_remove` | parent -> children added to / removed from its evolution list |
| `awakening_fix` | race -> [wrong target, right target] (also applied to the default evolution) |
| `union` | kept stage -> `skills`, `resistances`, `tags` it gains; `deferred` lists the Horizons arachnid skills that are not granted |

Numbers: 76 merged ids in 12 groups; 8 removed starts (6 merged ones + ogre and zombie); 22 edges added, 1 removed; 8 awakening / default fixes (7 Mysticism races whose awakening left their line: fire ant, drone beetle and its insectar, army wasp and its insectar, scorch wolf, majin lord; and the Mystic Fox default); 44 kept stages with a union: 126 skill entries (31 distinct) and 83 resistance entries (18 distinct) and 7 tag entries.

## Decisions (lead's picks)

- A new part, so it runs with Tensura alone; the switch `race_merge` (`supernaturalbloodlines-race_merge.toml`, Admin section "Race merge", default on) turns the merge off live: pools and evolutions are the mods' own, nobody is moved, and what the merge granted is taken back. The part switch (`parts.raceMerge`) needs a restart and also removes the tag file.
- True Dragonoid stays an unlisted unique (offered from Dragonewt). Restricted Human and the wisps are their own lines. Kumodesu ogres are merged into Tensura's ogre line (they were unreachable).
- Weaknesses: the audit found no weakness on a merged stage that the kept stage lacks other than alignment, and the kept race's alignment wins (Dragonoid and Wisp lose MAJIN, the Bloodfiends become Tensura vampires). So no damage handler was built. The Kumodesu taratect fire weakness (the kept race's own `onHurt`) now applies to migrated Horizons arachnids; the Horizons arachnid skills (`WildRaceSkill` reads the race's `WildStage` NBT) are not granted to taratects.
- Balance consequences to know: Tensura Dragonewts get `has_creative_flight` (the Dragonoid had it); Mysticism's wolves, angels and Fallen gain the Ascension / Tensura skills of the lines merged into them.
- The client hides the removed starts by its own copy of the switch (default on); the server's redirect is the authority.

## Evolution requirements of the added links (read from the owner's Rebalanced config and the jars; nothing is changed)

An added edge keeps the target race's own requirement. Targets with an EP floor in `tensura_rebalanced-evolution.toml` (aura, magicule): `mysticism:true_dragonoid` 1,100,000 / 1,100,000 (Dragonewt -> True Dragonoid), `stextras:ninetail` 154,000 / 286,000 (Mystic Fox -> Ninetail), `ascension:chaotic_deity` 1,596,000 / 2,964,000 and `ascension:divine_angel` 498,750 / 926,250 (Seraph -> Divine Angel / Fallen -> Chaotic Deity). No floor: `mysticism:tengu` (Beastfolk -> Tengu), `tensura:mystic_oni` (Hobgoblin Saint -> Mystic Oni; Tensura's own oni requirement), `mysticism:fallen` (Seraph -> Fallen), `ascension:corrupted_dragon` (Dragon -> Corrupted Dragon), `tensurahorizons:brood_sovereign` / `silk_sovereign` (Arachne), `tensura:divine_fighter` (Wicked Oni), the Mysticism spirit wolves (fang -> spirit wolf, which Mysticism's own awakening already did) and `mysticism:divine_elemental`. The merged races' own floors (for example `ascension:archangel` 79,800 / 148,200) stop applying: the kept stage's floor does (`mysticism:greater_angel` 28,000 / 12,000).

## Known limits

- `tensura_kumodesu:high_ogre` -> `tensura:kijin`: a Kumodesu / Mysticism hook threw `Value missing: null@manascore_skill:skills` in some runs while Kijin's skills were learned; the redirect then sets the kept stage again a tick later outside the event, and the migration puts the skills back (both log a warning).
- The tensura+addons GameTest set has four required failures that exist without this part too (`tensura:predator was not learned`: Mysticism's soul-energy veto on a plain `learnSkill` in the Predator tests); the CI sets do not include addons.
- `getAwakeningEvolution` is not hidden in the evolution screen (it is redirected when set). The client's start pool follows the client's own switch.

## Tests

`MergeTableTest` (unit: the real files), `PartLoaderTest.raceMergeNeedsOnlyTensura`, `AdminEntriesTest`, `ConfigScreenNamesTest`; GameTests `StartPoolGameTests`, `EvolutionRedirectGameTests`, `UnionGrantGameTests`, `MigrationGameTests`, `SetRaceMeasureGameTests` (run with `tools/ci-gametest.sh tensura+addons -PkeepOnly=tensura -PaddonJars=build/addons`, the jars of ascension, ascensioncore, mysticism, SlimeThroneExtras, Tensura_Horizons and tensura_kumodesu in `build/addons`, git-ignored), CI set `partsOff-raceMerge`.
