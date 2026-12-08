# Race merge: one line per creature, first stage at the start (design)

Owner approval 2026-12-07, branch `feature/race-merge` (from main 6270fc0f). Evidence: `2026-12-07-race-merge-audit.md` (13 groups A1-A13, fixes B, feasibility C, every race D)
and `2026-12-07-start-races-and-merged-skills.md` (44 start races, how each mod adds them, per-stage union of skills, resistances, alignment, tags). Rules R570+ in
`SPECIES-RULES.md` and `wiki/Rules-Reference.md`. "Lead's pick" marks a call the owner did not make.

## What the owner decided

> **Amendment (owner 2026-12-07, group A14, R580):** Mysticism's Forgotten line is merged into the Phantom line (Forgotten -> Phantom, Remnant -> Field Officer, Whole -> General, Ascended -> Staff Officer, Divine Excelsius -> Mystic Angel); Empty -> Revenant -> Divine Inferius stay as the Phantom line's second path (Field Officer offers `[general, empty]`). So 44 -> 35 starts, 81 merged ids, 49 union stages. See `docs/parts/race_merge.md`.

1. **Every start race is the first stage of its line.** The start pool goes 44 -> 36 (35 with A14). Removed: `tensura:ogre`, `ascension:zombie` (both still reachable by evolution),
   `mysticism:dragonoid`, `ascension:angel`, `ascension:fledgling_bloodfiend`, `ascension:whisper_djinn`, `mysticism:attuned_wyrm`, `tensurahorizons:arachnid`.
   A filter of ours on `ReincarnationMenu.getRacePool` / `getRandomRacePool` (the six `ReincarnationConfig.Races` lists are only read through those two, by the `racePool` int),
   applied after Horizons' and Ascension's mixins. A `SET_RACE` redirect catches a pick that slips through. Great Sage's carousel (`ReincarnationScene`) and Tensura's
   `ReincarnationScreen` call the same two methods on the menu (checked in the jars), so one mixin covers all three.
2. **Merge A1-A12** into the kept line (A13 Restricted Human is not merged; the wisps are not merged and stay their own line beside Elementals). Merge = hidden + every evolution
   that led to a merged race redirected to the kept stage + players on a merged race moved at login (chat message names old and new). EP, skills and magicule are kept.
3. **No power lost.** The kept stage gains the union of the merged stages' intrinsic skills and resistances (Tensura resistance skills), granted by a listener that tracks what it
   granted. The kept race's alignment wins; mechanics (spirit body, WISP_MODE, restricted) follow the kept race. Mysticism's spirit body is the angels'. Horizons wyverns gain fire or
   cold resistance from the merged pyre / glacier wyrms.
4. **Evolution fixes B**, **5. merged races use the kept race's look**, **6. switch `race_merge`** (default on, Admin row), **7. gating**: a group is live only when all its mods load.

## Numbers (from `data/supernaturalbloodlines/race_merge/*.json`, built by `tools/race_merge/build_merge_data.py`)

- 85 audited merges - 4 (A13) - 4 (wisps) - 1 (`true_dragonoid`, lead's pick) = **76 merged ids** in 12 groups, **6 start races merged** + **2 mid-line starts** (ogre, zombie) removed = **8 removed starts**.
- 22 edges added to kept races (redirect targets for the merged children, re-parents from the audit, Fallen under Seraph) + 1 edge removed (hobgoblin saint -> divine oni) + 3 re-parents
  (Tengu under beastfolk, Mystic fox -> Ninetail, hobgoblin saint -> mystic oni) + **7 awakening fixes**.
- Union grants: **45 kept stages** gain **126 skill entries (31 distinct skills)** and **83 resistance entries (18 distinct)**, 7 tag entries, and the Horizons arachnid skills are *listed
  but not granted* (see below).

## Architecture

New part `raceMerge` (`Part.RACE_MERGE`, requires Tensura only, like `raceForms`), config file `supernaturalbloodlines-race_merge.toml` with the switch `race_merge` (default true; Admin row,
translated name). Part off or switch off = the mods' original pools and evolutions, no migration, no grants, and what we granted is revoked (R575).

| Piece | Where | Notes |
|---|---|---|
| Table | `core/racemerge/MergeTable` (pure) | Loads `data/supernaturalbloodlines/race_merge/index.json` + the files it lists from the classpath (lead's pick: the pool filter runs from a mixin before any datapack reload, and the client needs it too). A group is *live* when every mod in its `mods` is loaded (`Predicate<String>`). |
| Start pool | mixin `ReincarnationMenuMixin` (own config `supernaturalbloodlines.race_merge.mixins.json`, plugin `RaceMergeMixinPlugin extends PartMixinPlugin`, priority 2000) @RETURN of both pool getters | removes `start_remove` keys |
| Redirect | `RaceRedirect` on `RaceEvents.SET_RACE` | a set of a merged / removed-start race (picks and evolutions alike) is cancelled and re-done on the kept stage (nested `setRace`, guarded); an awakening fix rewrites a wrong awakening target |
| Evolution list | mixin `RaceInstanceMixin2` on `ManasRaceInstance.getNextEvolutions` + `getDefaultEvolution` (RETURN, priority 2000, after the apex hook) | maps merged ids to kept, drops self, adds `edges_add`, removes `edges_remove`. `getAwakeningEvolution` / `getHarvestFestivalEvolution` live on Tensura's race classes (overridden per race, `RaceHelper` calls the race directly), so they are enforced by the SET_RACE redirect, not filtered in the screen (lead's pick, noted as a limit) |
| Union grants | `UnionGrants` via `SkillOwners` source `race_merge` | `wants(p, skill)` = the skill is in the union of the player's current race; grant on SET_RACE (settled a tick later through `RaceSettled`) and on login; release what we granted when the stage is left; a skill the player had before is never marked, so never taken |
| Migration | `RaceMigration` on login | old id -> `merge` target; preserves EP, magicule, aura and skills (measured first, section below); message `supernaturalbloodlines.race_merge.moved` |
| Looks | `race_forms` families and `looks.json` already resolve all 454 ids; the redirect makes a merged race a kept race, so the kept race's look is what draws; the preview (`RacePreview`) lists only races the pool offers (checked by `RacePreviewPlanTest`) | |

### Lead's picks

- A new part (not inside `speciesTensura`, which needs Vampirism and Enchanted): the feature must run with Tensura and any addons alone.
- `mysticism:true_dragonoid` stays a registered unique, offered from Dragonewt as an extra evolution (the agent's earlier pick "True Dragonoid kept as unique"). Not merged.
- Union is computed from **intrinsic** skills and from the **resistance / nullification entries of the Ascension "intrinsic learnable" lists** (granted outright: the owner said no power
  lost). Other learnables are not granted (they are mastery unlocks).
- Horizons arachnid skills (`WildRaceSkill` kinds read the Horizons race's `WildStage` NBT) are not granted to Kumodesu taratects: listed under `deferred`, and the Kumodesu fire weakness
  (the kept race's own `onHurt`) now applies to migrated arachnids.
- Weaknesses: the audit found no weakness on a merged stage that the kept stage lacks, other than alignment (kept wins: Dragonoid and Wisp lose MAJIN; Bloodfiend becomes MAJIN-free Tensura vampire).
  So **no damage handler is built**; the table has a `weaknesses` list ready (empty).
- Tags: movement tags (`has_creative_flight`) are added to the kept races by datapack tag files with `part_enabled raceMerge` and `neoforge:mod_loaded` conditions; they follow the part (restart), not the live switch.
- The client hides the 8 removed starts by its own copy of the switch (default on); the server's redirect is the authority.
- The redirect cancels the merged set and re-does it on the kept race, so `RaceMapperListener`, `FactionRaceRules` and `HunterLeftOnPick` see the kept race from the nested set (they also see the merged
  one first when they run before ours; they only act on ids in their own tables, none of which is a merged id except the bloodfiends, whose `bloodfiend_level_floors` entry is still read by the login mapper).

## What `setRace` does to EP and skills (to be measured, P4 first task)

ManasCore 4.0.0.2 `RaceStorage.setRace(instance, evolution, teleport, message)`: fires `SET_RACE`, removes the old race's attribute modifiers, (evolution only: copies the old instance's
NBT into the new one and calls `onRaceEvolution`), stores the instance, adds attribute modifiers, heals to max, `onRaceSet`, `learnIntrinsicSkills`. It never touches the EP storage.
Tensura's `TensuraRace.onRaceSet` / `ReincarnationMenu.setRace` may reset EP on a non-evolution set; the GameTest `MigrationKeepsEpGameTests` records EP, max aura, max magicule and skills
before and after both `evolution=false` and `evolution=true`. The migration uses whichever keeps them and restores explicitly anything that changed (R578).

## Evolution requirements of the new links (checked in the jars, not changed)

Edges we add keep the target race's own `getEvolutionRequirements` (EP floors from `tensura_rebalanced-evolution.toml` where listed, Ascension per-race EP gates, Mysticism / Kumodesu /
STExtras race tomls): dragonewt -> true_dragonoid keeps Mysticism's EP floor (1.1M, true_dragonoid in `divine`); beastfolk -> tengu has none in Mysticism's tengu class; hobgoblin saint ->
mystic oni uses Tensura's oni requirement; Kumodesu ogres are no longer used (merged into Tensura ogres, which keep their own). Listed in `docs/parts/race_merge.md`.

## Not in this change

Restricted Human (A13) stays its own race, wisps stay their own line (their prestige quest data is keyed by id and stays valid); no new race models; no datapack-reloadable table; no client sync of the switch.
