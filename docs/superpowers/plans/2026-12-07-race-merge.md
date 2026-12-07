# Race merge Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Start races are all first stages (44 -> 36), duplicate races of 12 groups are merged into the kept line with no power lost, existing players are moved at login.

**Architecture:** One data table (`data/supernaturalbloodlines/race_merge/*.json`, pure `MergeTable`) drives four hooks: a pool mixin on `ReincarnationMenu`, an evolution-list mixin on `ManasRaceInstance`,
a `SET_RACE` redirect, and a union-grant listener on `SkillOwners`; a login migration moves saved players. New part `raceMerge` (Tensura only) with switch `race_merge`.

**Tech Stack:** NeoForge 1.21.1, ManasCore `RaceEvents.SET_RACE`, Mixin, Gson, JUnit 5, GameTests (`-PaddonJars=build/addons`).

**Spec:** `docs/superpowers/specs/2026-12-07-race-merge-design.md` (evidence: the audit and the start-races report in the same folder).

## Global Constraints

- Branch `feature/race-merge`; run `git branch --show-current` before every commit. One commit per phase (P1-P5), plus the docs commit first.
- Addon code is read through reflection / mixins only, never copied; configs of the owner's instance are never edited: behaviour changes from code and data.
- Every group is live only when all mods of its `mods` list are loaded; the part needs Tensura only. Works with any subset of addons.
- Switch `race_merge` default **true**. Off = the mods' original pools and evolutions, no migration, no grants (ours revoked).
- Kept race's alignment wins; mechanics follow the kept race; start pool 44 -> 36 with exactly the eight ids named in the spec.
- TDD: each behaviour has a test that fails first (the GameTests are run before and after the fix, the failing output is noted in the commit body).
- Rules R570-R579 in `docs/superpowers/specs/SPECIES-RULES.md` + `wiki/Rules-Reference.md`; `docs/parts/race_merge.md`; CHANGELOG.

## Review Focus

- A merged race whose kept race is not registered (addon updated, race renamed): nothing redirects, nothing throws, the player keeps the race.
- A player on a merged race with the switch off: untouched; switch turned on later: moved at the next login.
- Migration of an offline-then-online player with a huge EP: EP, max aura, max magicule, skills unchanged.
- The SET_RACE redirect must not loop (merged -> kept -> merged): `ReentrancyGuard` + a table test that no kept id is itself merged.
- A skill the player already had before the grant is never revoked; a skill another source (species layer, werewolf levels) wants is never revoked by us.
- A pick of a start race when only some addons are loaded: the pool keeps its other entries; the removed ids are only removed when their group is live.

## File structure

- `core/racemerge/MergeTable.java` (pure table + queries), `core/racemerge/MergeGroup.java` (record), `core/racemerge/RedirectRules.java` (pure target resolution), `core/racemerge/UnionRules.java` (pure grant diff).
- `parts/racemerge/RaceMergePart.java` (init), `RaceMergeConfig.java` (switch), `RaceMergeData.java` (classpath loader + live table), `StartPool.java`, `RaceRedirect.java`, `UnionGrants.java`, `RaceMigration.java`, `gametest/*`.
- `mixin/racemerge/ReincarnationMenuMixin.java`, `mixin/racemerge/EvolutionListMixin.java`, `mixin/RaceMergeMixinPlugin.java`, `resources/supernaturalbloodlines.race_merge.mixins.json`.
- `tools/race_merge/build_merge_data.py` (builds the data; checked in with its output), `docs/parts/race_merge.md`.

### Task 0: the data table and the pure table (docs commit + table commit)

**Files:** Create `core/racemerge/{MergeTable,MergeGroup,RedirectRules,UnionRules}.java`, test `src/test/.../racemerge/MergeTableTest.java`; data files already built by the script.
**Interfaces:**
- Produces: `MergeTable.load(Function<String,Optional<InputStream>> open, Predicate<String> modLoaded): MergeTable`; `kept(String id): Optional<String>`; `isMerged(String)`; `startRemoved(): Map<String,String>`;
  `startRemovedIds(): Set<String>`; `evolutions(String raceId, List<String> original): List<String>`; `redirectEvolution(String from, String to): Optional<String>`; `awakeningFix(String from, String to): Optional<String>`;
  `union(String keptId): Union` (`skills`, `resistances`, `tags`, all lists of ids); `groups(): List<MergeGroup>`.

- [ ] **Step 1: tests (fail: class missing).** `everyMergedIdMapsToAKeptStageOfTheSameFamily` (the kept id is not itself merged; same family prefix by `FamilyTable` row when present; no two-hop chains), `noStartRaceIsMidLine` (every kept
  start target has no previous stage in the audit graph: reads `race_merge/starts.json`), `startPoolShrinksFrom44To36`, `unionListsAreNonEmptyWhereTheAuditSays` (dragonewt tags, wolves skills, angels/fallen/djinn/fox/vampire/wyverns
  skills and resistances, Horizons wyverns carry flame_attack_resistance and cold_resistance), `groupIsDeadWithoutItsMods`, `redirectToSelfUsesTheFirstAddedEdge`, `trueDragonoidIsNotMerged`, `restrictedHumanAndWispsAreNotMerged`.
- [ ] **Step 2: run** `./gradlew test --tests '*MergeTableTest'` - FAIL (no class).
- [ ] **Step 3: implement** the four classes (Gson, `LinkedHashMap` order kept). `evolutions`: map each id through `merge`, drop self and duplicates, append `edges_add[raceId]` not present, remove `edges_remove[raceId]`.
- [ ] **Step 4: run** - PASS. **Step 5: commit** `docs(race-merge): design and plan` (docs only, first) and `feat(race-merge): the merge table and its data` together with P1.

### Task 1 (P1): the start pool filter and the SET_RACE redirect

**Files:** Part enum `RACE_MERGE`, `parts/racemerge/*`, `mixin/racemerge/ReincarnationMenuMixin`, plugin + mixin json, `AdminEntries` (part switch + `race_merge`), lang, `PartLoaderTest`, `AdminEntriesTest`, `ConfigScreenNamesTest`, `AdminCoverageTest`, `ModRefsSourceTest` allow lines, GameTest `StartPoolGameTests`, CI step `partsOff-raceMerge`.
**Interfaces:**
- Consumes: `MergeTable` (Task 0). Produces: `RaceMergeData.table(): MergeTable` (live groups only, empty when the switch is off), `RaceMergeConfig.enabled(): boolean`, `StartPool.filter(List<ManasRace>): List<ManasRace>`, `RaceRedirect.register()`.

- [ ] **Step 1: GameTests (fail).** `startPoolExcludesTheEight` (a `ReincarnationMenu` for a test player: `getRacePool()` and `getRandomRacePool()` contain none of the eight and still contain the other 36 that the loaded mods offer), `pickingARemovedRaceRedirects` (pick `ascension:angel` -> the player is `mysticism:lesser_angel`), `switchOffRestoresThePool` (`RaceMergeConfig.override("race_merge", false)`: the eight are back), `greatSageCarouselReadsTheSamePool` (when greatsage is loaded: its scene's list = the menu's, by calling the menu getters it calls; skipped otherwise).
- [ ] **Step 2: run before the fix:** `tools/ci-gametest.sh tensura+addons -PkeepOnly=tensura -PaddonJars=build/addons` - the new tests FAIL (pool still has the eight).
- [ ] **Step 3: implement** the part, switch, mixin (`@Inject(method={"getRacePool()Ljava/util/List;","getRandomRacePool()Ljava/util/List;"}, at=@At("RETURN"), cancellable=true)`, `priority = 2000`), `RaceRedirect` (SET_RACE: `!evolution || any`, merged or start-removed id -> cancel + nested `setRace(kept, evolution, teleport=false)` under `ReentrancyGuard`).
- [ ] **Step 4: run** the same sets - PASS; `./gradlew test` for the touched tests. **Step 5: commit** `feat(race-merge): start pool 44 -> 36 and the redirect`.

### Task 2 (P2): evolution redirects and fixes

**Files:** `mixin/racemerge/EvolutionListMixin`, `RaceRedirect` (awakening fix, redirect-to-self), tests `EvolutionRedirectGameTests`.
- [ ] **Step 1: GameTests (fail):** `evolutionListNeverOffersAMergedRace` (for every kept stage that has a merged child in the audit graph, its `getNextEvolutions` has no merged id and has the kept successor), `evolvingIntoAMergedRaceLandsOnTheKeptStage` (set `ascension:kindred_bloodfiend` with evolution=true -> `tensura:vampire`), `mysticismAwakeningFixes` (7 rows: old race + wrong target -> right target), `tenguUnderBeastfolk`, `hobgoblinSaintToOni`, `ogreLineReachableFromTensuraOgre`, `foxToNinetail`, `insectRerollLeftAlone` (`mysticism:insect` set still re-rolls).
- [ ] **Step 2: run (fail), Step 3: implement, Step 4: run (pass).** Requirements of each new link are recorded in `docs/parts/race_merge.md` (read from the jars).
- [ ] **Step 5: commit** `feat(race-merge): evolution redirects and fixes`.

### Task 3 (P3): union grants

**Files:** `core/racemerge/UnionRules` (pure diff: `toGrant(union, held)`, `toRelease(oldUnion, newUnion)`), `parts/racemerge/UnionGrants`, `SkillOwners` source `race_merge`, tag files `data/tensura/tags/manascore_race/races/has_creative_flight.json` (conditions), GameTests `UnionGrantGameTests`.
- [ ] **Step 1: tests (fail):** unit `UnionRulesTest` (grant what is missing; never release a skill the player held before; release only what we granted and the new stage does not want), GameTests: `keptStageGainsTheUnion` (a `mysticism:lesser_angel` player holds `ascension:angel_wings`, light_transform, holy_attack_resistance), `wyvernsGetFireAndCold` (greater_wyvern holds both resistances; flame_dragon fire; ice_dragon cold), `leavingTheStageRevokesOnlyOurs`, `skillHeldBeforeIsNeverTaken`, `switchOffRevokesOurs`, `loginGrantsToExistingPlayers`.
- [ ] **Step 2-4:** red, implement, green. **Step 5: commit** `feat(race-merge): union grants`.

### Task 4 (P4): login migration

**Files:** `parts/racemerge/RaceMigration`, lang `race_merge.moved`, GameTests `MigrationGameTests`, `SetRaceKeepsEpGameTests`.
- [ ] **Step 1: tests (fail):** `setRaceMeasurement` (EP-heavy player: record EP, max aura, max magicule, skill ids around `setRace(.., false)` and `(.., true)`; the test asserts what the migration relies on), `loginMovesAMergedPlayerAndKeepsEp`, `messageNamesOldAndNew`, `migrationSkippedWhenSwitchOff`, `migrationChainOfTwoStages` (savant -> soul insect), `loginGrantsUnion`.
- [ ] **Step 2-4:** red, implement (preserve explicitly whatever `setRace` resets), green. **Step 5: commit** `feat(race-merge): login migration`.

### Task 5 (P5): looks and docs

**Files:** `docs/parts/race_merge.md`, `SPECIES-RULES.md` R570-R579, `wiki/Rules-Reference.md`, `wiki/Configuration.md`, `CHANGELOG.md`, `docs/parts.md`, `RacePreviewPlanTest` case, `RaceMergeLooksGameTests` (a migrated player's family is the kept race's).
- [ ] Steps: test (fail) `mergedRaceUsesKeptLook`, implement if needed, docs, full verification (see below), commit `docs(race-merge): rules, part guide, changelog` / `feat(race-merge): looks`.

### Verification (before the final report)

`CI=true ./gradlew test --rerun-tasks`; delete `build/gating-run/config` and `build/gating`; then via Git bash `tools/ci-gametest.sh` sets: `all`, `tensura -PkeepOnly=tensura`, `tensura+addons -PkeepOnly=tensura -PaddonJars=build/addons`, `partsOff-raceForms -PpartsOff=raceForms`, `noLinkedMods -PnoLinkedMods`. A failing set is fixed against that set alone before the rest.
