# Compat wave 2, food and world: spec and plan

> **For agentic workers:** REQUIRED SUB-SKILL: superpowers:executing-plans. Steps use checkbox syntax.

**Goal:** four optional compats for the OFA Holy Packs (survey items I6, I7, I8, I17): blood data for the pack's creatures, the sun in other dimensions, day length and the moon, and the food bar owners.

**Architecture:** data first (Vampirism `entity_blood` data map, entity-type and dimension-type tags, Vampirism's own `no_sun_damage` file), one small pure rule per code fix, every data id proved against the pack jars by a unit test that skips when the jars are absent.

**Tech stack:** NeoForge 1.21.1 data packs, JUnit 5 unit tests, the existing GameTest sets (Tensura is the only pack mod on our test classpath).

**Spec:** `docs/superpowers/specs/2026-12-07-modpack-compat-survey.md` sections 2, I6, I7, I8, I17.

## Global constraints

- Everything optional: data behind `neoforge:mod_loaded` (or `required: false` in tags), code behind `isLoaded`.
- Pack jars are read (zip listing), never unpacked in a repo. Many are All Rights Reserved: ids, tags, data and reflection only.
- Additive edits only in the shared files (build.gradle, CHANGELOG, docs, rules, gating files). Rules take R700 and up.
- A parallel builder owns the renderer, ring drawing, boss bars/HUD and culling. Out of bounds except the one `LiveHud` line named in task 3.

## Review focus

- A vampire in a dimension with a fixed time must not burn (Tensura labyrinth, Mysticism realms) while a real day cycle (Aether, Ad Astra) still burns: task 2.
- A mod absent must leave no trace: a data id of an absent mod is skipped, never an error: tasks 1 and 2 (`DataConditionsTest`, LogCheck).
- Seasonal day length must not make a countdown lie: task 3.
- Another mod's food must not feed or starve a hybrid in a way the owner did not choose: task 4.

## Lead's picks (no panel; owner approved the direction)

1. **Blood:** animals and flesh creatures get a value on Vampirism's scale (tiny 1-3, wolf/sheep 6-8, cow/horse 10-13, bear/rhino 13-18, whale/elephant 20). Undead, constructs, elementals, plants, candy, slimes and arthropods are 0 (as Tensura's `no_blood`, R481). Bosses are left unset. Only `werewolf_prey` (wild herbivores and small game) and `supernatural_mobs` (spirits, wraiths, liches) change; `Supernatural.isPrey` stays "vampire and werewolf types".
2. **Sun:** a vampire burns only where a real sky sun has a day cycle. `#supernaturalbloodlines:no_sun_damage` (dimension types) is fed to Vampirism's own `no_sun_damage` file and read by our own sunburn trait; `#supernaturalbloodlines:sun_always` (empty) forces our trait to burn by day-less sky. The Aether (own day cycle, `AetherTimeAttachment`) and Ad Astra planets (skylight, no fixed time) burn as the overworld does.
3. **Moon:** every day-time window stays on `dayTime % 24000` (Better Days and Serene Seasons Plus change how fast it advances, not its scale). The one real-tick user, the werewolf moon warning clock, is divided by the observed day-time rate. Chaos Moon (an Enhanced Celestials event on phases 0 to 3) is **not** a full moon and not a mood: the real phase decides.
4. **Food:** the thirst stays the truth. Other mods' food that raises the bar is wasted (as cooked food), what lowers it (Artifacts ender pearl cost, hunger effects) spends blood; raw meat of any mod in `#c:foods/raw_meat` fills blood like vanilla raw meat.

## Tasks

### Task 1: I6 blood data
- Test first: `parts/compat/ModdedMobBloodDataTest` (unit): pack entries carry a `mod_loaded` condition, every id is in `docs/superpowers/research/compat-wave2/entity-ids.txt`, that list is a subset of the jars when they exist, named animals have blood and named undead have 0, the two tags list only optional ids.
- Data: `resourcepacks/vampirism_blood/.../entity_blood.json` (appended), tags `werewolf_prey`, `supernatural_mobs`.
- Commit.

### Task 2: I7 sun
- Test first: `core/sun/SunRuleTest` (pure `SunRule.burns`), `SunDimensionDataTest` (tag and Vampirism file are well formed, every dimension type exists in its jar).
- Code: `core/sun/SunRule`, `Traits.burnsInSun` reads the tags.
- Data: `tags/dimension_type/no_sun_damage.json`, `sun_always.json`, `data/supernaturalbloodlines/vampirism/no_sun_damage.json`.
- Commit.

### Task 3: I8 day length, moon
- Test first: `core/hud/DayRateTest`, `core/moon/LunarMoodChaosTest`.
- Code: `core/hud/DayRate`, `MoonClock.realTicks`, `LiveHud.tick` (one line).
- Commit.

### Task 4: I17 food
- Test first: `RawMeatBloodTest` (tag), `HybridHungerTest` (source table).
- Code: `RawMeatBlood.drops(id, tagged)`, `BloodThirst` reads `#c:foods/raw_meat`.
- Commit.

### Task 5: verify and docs
- `CI=true ./gradlew test --rerun-tasks`, then the five GameTest sets with `tools/ci-gametest.sh`.
- CHANGELOG, `docs/compat/modpack-wave2-food-world.md`, rules R700 and up, `docs/dependencies.md`, gating files only if a scan asks.
