# Hunter Phoenix Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans (inline; the lead's pick for one session). Steps use checkbox syntax.

**Goal:** the Phoenix Sword (X mark, tracking, herb paste, soul trap, haunting), Eight Lives (revive, resistance, witch poison, final-death damage) and the wider Hunter's Curse.

**Architecture:** pure rules in `core/hunter` (unit-tested); items, effects, world data and listeners in `parts/species/phoenix`; two rite factories in `parts/speciesrites`; three switches in `SpeciesConfig`.

**Tech Stack:** NeoForge 1.21.1, Vampirism API, Enchanted rites, JUnit 5, GameTests.

**Spec:** `docs/superpowers/specs/2026-12-07-hunter-phoenix-design.md`

## Global Constraints

- Rule numbers R820 to R829. Branch `feature/hunter-phoenix`: run `git branch --show-current` before every commit.
- Everything needs Vampirism only (species part); rites also Enchanted. Nothing may load a Vampirism class when it is absent.
- Never write in the main checkout; never extract jars inside a repo.
- Additive edits in CHANGELOG, rules files, `RiteUnlockTable`, `RitesBook`, creative tabs, `AdminEntries` (other branches edit them).
- The shared predicate is `net.ofatech.supernaturalbloodlines.core.hunter.MagicResist`.

## Review Focus

- A chosen death (`FinalDeath`), `/kill`, the void must not use up a life.
- An Original stabbed to death must not be trapped; a stab that does not kill must not trap.
- A hidden mark must not glow; the mark must survive a logout (world data, not memory).
- The 8th death must be real; a holder with 0 lives is not resistant.
- The final-death damage must never kill a target.

## Tasks

### Task 1: core rules (unit tests first)
**Files:** create `core/hunter/EightLives.java`, `MagicResist.java`, `PhoenixRules.java`; tests `src/test/.../core/hunter/EightLivesTest.java`, `MagicResistTest.java`, `PhoenixRulesTest.java`.
- `EightLives`: `START=8`; `boolean revives(int left)` (left>=2); `int after(int left)`; `int used(int left)` (START-left); `double attackBonus(int used)` (0.06*used); `double speedBonus(int used)` (0.02*used); `double healthBonus(int used)` (2*used); `boolean final(int left)`; `boolean saves(ElixirRules.Kind)` (OTHER only).
- `MagicResist`: `REDUCTION=0.75`; `register(Predicate<LivingEntity>)`; `resists(LivingEntity)`; `float reduce(LivingEntity,float)`; `float cut(float amount)` (pure).
- `PhoenixRules`: `isTrappable(boolean vampiric, boolean original)`; `boolean lethalTrap(float healthAfter)`; `float finalDamage(float health, float max)` = min(0.7*max, health-1), >=0; `boolean hidden(long hiddenUntil,long now)`; `int hauntedLeft(long until,long now)`; `boolean cursed(long until,long now)`.
- [ ] Write tests with the spec's numbers, run `./gradlew test --tests '*hunter*'` -> fail (no classes), implement, pass. Commit.

### Task 2: items, effects, switches, art, data
**Files:** `parts/species/phoenix/PhoenixRegistries.java` (items, effects), `SpeciesRegistries` (call), `SpeciesConfig` + `AdminEntries` (3 keys, `AdminEntriesTest` +3), lang, textures, recipes (stone, paste), tags, `tools/art/hunter_phoenix_placeholder.py`.
- [ ] Run the art script, add lang, recipes (conditions `part_enabled species`), damage tag `offensive_magic`, creative tab entries (WEAPONS, BLOOD_AND_CURES). `./gradlew test` for Admin and lang coverage tests. Commit.

### Task 3: failing GameTests, then the sword runtime
**Files:** `parts/species/phoenix/PhoenixData.java` (SavedData: marks, hidden, trapped, pendingHeavy, cursedUntil), `PhoenixSword.java` (damage and death listeners), `PhoenixTracking.java` (tick), `HerbPasteItem.java`, `HauntedEffect`, `PhoenixScarEffect`; GameTests `PhoenixGameTests` (vampirism set).
- [ ] Write GameTests: markOnNonFatalHit, markNeedsVampiricTarget, trackedByMarker, pasteHidesMark, killingStabHauntsPlayer, originalNotTrapped, npcDropsSoul, markSurvivesReload (data round trip). Run the `vampirism` set: they fail (red). Implement; set passes. Commit.

### Task 4: Eight Lives runtime
**Files:** `parts/species/phoenix/EightLivesRuntime.java`, `PhoenixBlood.java`, hook in `Siphoning`; GameTests `EightLivesGameTests`.
- [ ] Tests: revive count 7 then final, bonus stack, chosen death not saved, resistance value 75%, witch poisoned by siphon and bite, final death damages marked and never kills, `/kill` not saved, holder with 0 lives not resistant, switch off. Red, implement, green. Commit.

### Task 5: Hunter's Curse
**Files:** `parts/species/phoenix/HuntersCurseTimed.java`; GameTest `HuntersCurseGameTests`.
- [ ] Tests: killer of a hunter hallucinates for 20 minutes (spy on `HallucinationPayload`), no damage, hunter of the Five not double-cursed, switch off. Commit.

### Task 6: rites
**Files:** `parts/speciesrites/rite/HunterRiteFactory.java` (codec: `action` = `forge_phoenix_sword` | `eight_lives`), 2 rite JSON, `RiteUnlockTable`, `RitesBook` (+ regenerate: `RITES_BOOK_WRITE=1`), lang desc lines, `SpeciesRitesPart`; GameTests `PhoenixRiteGameTests` (vampirism+enchanted).
- [ ] Tests: sword forged by a hunter, refused for a non-hunter (ingredients back), Eight Lives gate (level, one per player), rites in unlock table. Commit.

### Task 7: docs and verification
- [ ] Rules R820 to R829 in `SPECIES-RULES.md` and `wiki/Rules-Reference.md`, CHANGELOG, `docs/parts/species.md`, `wiki/Hunters-Of-The-Five.md`, `Configuration.md`, `Items-And-Blocks.md`.
- [ ] `CI=true ./gradlew test --rerun-tasks`; GameTests all, vampirism, vampirism+enchanted, vampirism+werewolves, none via `tools/ci-gametest.sh` after deleting `build/gating-run/config` and `build/gating`. Commit.
