# Required-Mods Sweep Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Every feature, item, rite, page, action, setting and data file of Supernatural Bloodlines loads and shows only when the mods it needs are installed, and the build fails if a future change breaks that.

**Architecture:** `core/Part.java` stays the one source of "which mods a part needs". Three checks enforce it: a source scan (Java that names another mod's classes), a data scan (JSON that names another mod's ids), and a UI scan (things a player sees). Each check starts with a frozen list of today's offenders, so the build stays green; Task 6 fixes them and empties the lists, and from then on any new offender fails the build. A real boot matrix with the new `-PkeepOnly` flag proves it at runtime.

**Tech Stack:** NeoForge 1.21.1, Gradle (ModDevGradle), JUnit 5 unit tests, NeoForge GameTests, GitHub Actions.

**Spec:** this plan plus the owner rule in project memory #1236 ("every other mod is optional… our mod only adds content from mods that are installed and never forces one") and #1283 (Vampirism refs behind `ModList.isLoaded("vampirism")`). Inputs: the four gating-audit reports of 2026-11-30 (Vampirism-absent, Tensura/Enchanted-absent, small mods, data/resources).

## Global Constraints

- A part's mods = `Part.requiredMods()` only. An `anyOf` part (SUPERNATURAL, HUD, CELESTIALS) guarantees **none** of its anyOf mods.
- Code outside a part that requires mod X may reach X's classes only after `ModList.get().isLoaded("<x>")` (same method, or a caller that is named in the allow-list and itself guards).
- Data naming `<ns>:` of another mod needs `neoforge:mod_loaded` for that mod, or `supernaturalbloodlines:part_enabled` for a part whose `requiredMods` include it, or lives in a folder only that mod reads. Tag entries for other mods use `{"id": …, "required": false}`.
- UI for a mod's feature (hub page, launcher, wheel action, Admin section/row, setting, key bind, tooltip line, creative-tab entry, book link) is hidden when the mod or its part is absent.
- Never change behaviour with every mod installed (#1236: "Every split keeps today's behaviour with all mods installed").
- Mod id ↔ package table (used by every scan): `vampirism` de.teamlapen.vampirism · `werewolves` de.teamlapen.werewolves · `tensura` io.github.manasmods.tensura, io.github.manasmods.manascore · `enchanted` net.favouriteless.enchanted · `modopedia` net.favouriteless.modopedia · `curios` top.theillusivec4.curios · `accessories` io.wispforest.accessories · `geckolib` software.bernie.geckolib · `enhancedcelestials2core` dev.corgitaco · plus any addon id found in `LinkedMods.java` (Task 0 fills the rest).
- Work goes on `feature/required-mods-sweep`, merges into `feature/repo-cleanup` only after the eight reviewer panels report no bugs (#1263, #1278). Run `git branch --show-current` before every commit.

## Review Focus

1. **A mod present but a different version / API missing** (e.g. Accessories beta API, Tensura 2.0.1.5 pin): reflective or optional calls must fail closed with one warning, not crash. Pin with a GameTest that installs a failing probe (pattern: `EcReflectFailSafeTest`).
2. **Part switched off by config while its mods are installed:** data and UI must also disappear (the `faction_rite` case: species rites under `part_enabled species` but codec registered by `vampirismEnchanted`). Pin with `PartOffDataTest` rows in Task 3.
3. **Client without a mod, server with it (or the reverse):** payloads registered for a missing mod must not be sent to that client, and a client packet for a missing feature must be refused, not crash (`UnlockModSkillPayload` → `ModSkillService`). Pin in Task 4.
4. **Werewolves without Vampirism is impossible (Werewolves depends on Vampirism), but Vampirism without Werewolves is common:** every werewolf path in a Vampirism-only part must stay guarded. Covered by the `keepOnly=vampirism` boot in Task 5.
5. **Saved data from a mod later removed** (curses, bottles, Ripper flag, group types): loading a world must keep the data dormant and restore it when the mod returns. Pin with one GameTest per saved field in Task 6 fixes.

---

### Task 0: Inventory of what needs what

**Files:**
- Create: `docs/superpowers/specs/2026-11-30-required-mods-inventory.md`

- [ ] **Step 1:** Merge the four 2026-11-30 gating-audit reports into one table: feature (item / rite / page / action / setting / data folder) → mods it needs → code gate → data gate → UI gate → status (OK / offender + file:line). Add every mod id and package from `LinkedMods.java` and `neoforge.mods.toml` to the mod table above.
- [ ] **Step 2:** Confirm every dependency in `src/main/templates/META-INF/neoforge.mods.toml` other than neoforge and minecraft is `type="optional"`. List any that is not as an offender.
- [ ] **Step 3: Commit** `docs(gating): inventory of the mods each feature needs`.

### Task 1: Real mod sets in the build and CI

**Files:**
- Modify: `build.gradle:186-252` (linked-mod block)
- Modify: `.github/workflows/build.yml:54-61`, `.github/workflows/build-no-mods.yml:28`

**Interfaces:**
- Produces: Gradle property `-PkeepOnly=<id>[,<id>…]` (ids from the mod table; `none` keeps nothing), and task `linkedMods` that prints the kept ids one per line.

- [ ] **Step 1:** Add `keepOnly`: when set, each linked runtime dependency is added only if its mod id is in the list (Vampirism's runtime pulls nothing else; Werewolves needs Vampirism; Tensura brings ManasCore and Architectury; Enchanted brings StateObserver and Modopedia; GeckoLib brings SmartBrainLib). Existing `-PnoLinkedMods`, `-PnoWerewolves`, `-PnoCurios`, `-PnoAccessories` keep working.
- [ ] **Step 2:** Add task `linkedMods`.
- [ ] **Step 3: Verify:** `./gradlew linkedMods -PkeepOnly=vampirism` prints only `vampirism`; `-PkeepOnly=none` prints nothing; no flag prints every linked id.
- [ ] **Step 4:** CI: `build-no-mods.yml` uses `-PnoLinkedMods` (drop the unread `-PnoOtherMods`). `build.yml` single-mod jobs use `-PkeepOnly=vampirism`, `tensura`, `enchanted` instead of `-PaddonJars`. Add jobs `vampirism,werewolves` and `vampirism,enchanted`.
- [ ] **Step 5: Commit** `build: -PkeepOnly runs a real mod set; CI single-mod jobs use it`.

### Task 2: Source scan for other mods' classes

**Files:**
- Create: `src/test/java/net/ofatech/supernaturalbloodlines/gating/ModRefsSourceTest.java`
- Create: `src/test/resources/gating/mod-refs-allow.txt` (format per line: `<file path> | <modid> | <guarding caller file>#<method> | <reason>`)
- Create: `src/test/resources/gating/mod-refs-known.txt` (today's offenders, from Task 0)

**Interfaces:**
- Consumes: `Part.values()`, `Part.requiredMods()` (pure; already used by `PartLoaderTest`).
- Produces: helper `GatingScan.modOf(String importOrFqn) -> Optional<String>` and `GatingScan.partOf(Path javaFile) -> Optional<Part>` in `src/test/java/.../gating/GatingScan.java`, reused by Tasks 3 and 4.

- [ ] **Step 1: Write the tests:**
  - `everyModReferenceSitsInAPartThatNeedsIt`: for each `.java` under `src/main/java`, each import or fully-qualified name mapping to mod X: pass if `partOf(file)` requires X; else pass if the file is in the allow-list for X and the named caller file's method body contains `isLoaded("X")`; else it must be in the known list. Failure message lists `file:line modid`.
  - `knownListHasNoFixedEntries`: every known-list entry still offends (so fixed files must be removed).
  - `allowListEntriesStillExist`: every allow-list file and caller exists.
  - `mixinTargetsAreGated`: every mixin class targeting another mod's class (read from `*.mixins.json` + the `@Mixin` target) is in a config whose plugin `shouldApplyMixin` checks that mod, or the mixin config itself is part-gated. Offenders go to the known list.
- [ ] **Step 2: Run** `./gradlew test --tests '*ModRefsSourceTest'`: PASS with the known list filled (verify it FAILS when one known entry is deleted).
- [ ] **Step 3: Commit** `test(gating): source scan for other mods' classes, with today's offenders frozen`.

### Task 3: Data scan for other mods' ids

**Files:**
- Create: `src/test/java/net/ofatech/supernaturalbloodlines/gating/DataConditionsTest.java`
- Create: `src/test/resources/gating/data-known.txt`

- [ ] **Step 1: Write the tests** over every JSON in `src/main/resources/data` and `src/main/resources/assets/*/modopedia`:
  - `foreignIdsHaveAMatchingCondition`: each string `"<ns>:…"` with `<ns>` mapping to mod X needs a top-level `neoforge:conditions` with `mod_loaded X`, or `part_enabled P` with X in `P.requiredMods()`, or a path under a folder only X reads (`data/<X-namespace>/…`, `…/enchanted/circle_magic/…` for enchanted, Curios/Accessories slot folders). Strings that are our own ids or `minecraft:`/`c:`/`neoforge:` are skipped.
  - `foreignTagEntriesAreOptional`: tag files listing another mod's entry use `"required": false` unless the tag file itself is conditioned for that mod.
  - `riteFactoryTypesRegisteredByTheGatingPart` (Review Focus 2): a rite JSON whose `type` is one of our factory ids (`faction_rite`, the artifacts factories, …) has a `part_enabled` condition for the part that registers that factory, or one whose `requiredParts` includes it. Map factory id → registering part with a table in the test, filled from `RiteFactoryRegistry.get().register` call sites (grep).
- [ ] **Step 2: Run** `./gradlew test --tests '*DataConditionsTest'`: PASS with `data-known.txt` filled; FAIL if an entry is removed.
- [ ] **Step 3: Commit** `test(gating): data files name other mods only under a matching condition`.

### Task 4: What players see and what clients can send

**Files:**
- Create: `src/test/java/net/ofatech/supernaturalbloodlines/gating/VisibleGatingTest.java`
- Create: `src/test/resources/gating/visible-known.txt`
- Test (GameTest): `src/main/java/net/ofatech/supernaturalbloodlines/gametest/PartOffVisibilityGameTests.java`

- [ ] **Step 1: Write the source-scan tests** (reuse `GatingScan`):
  - `launchersAndPagesForAModAreGuarded`: each `addLauncher("<x>"` / hub page / wheel catalogue entry / `KeyMapping` registration whose id or class names mod X follows an `isLoaded("X")` in the same method or sits in a part requiring X.
  - `payloadHandlersForAModAreGuarded` (Review Focus 3): each payload registered in `ModNetwork` / `LadderNet` / part net classes whose handler reaches mod-X code is registered behind `isLoaded("X")`, or its handler returns early when X is absent.
- [ ] **Step 2: Write the GameTests** (run under `keepOnly` sets in Task 5): `adminHidesSectionsOfOffParts` (an `AdminEntries.SECTIONS` id whose part is off is not offered to the client), `creativeTabsListOnlyLoadedItems`, `wheelOffersNoActionOfAMissingMod`. Each reads the live lists; first check whether `AdminPage` already filters by part and pin the current behaviour if it does.
- [ ] **Step 3: Run** `./gradlew test --tests '*VisibleGatingTest'`: PASS with known list filled.
- [ ] **Step 4: Commit** `test(gating): pages, launchers, keys and payloads only for installed mods`.

### Task 5: Boot and GameTest matrix

**Files:**
- Create: `tools/gating-matrix.ps1` (runs each set, saves `run/logs/latest.log` per set under `build/gating/<set>/`, resets `run/world` between runs per #1264)
- Create: `src/test/java/.../gating/LogCheck.java` + `LogCheckTest.java`

**Interfaces:**
- Produces: `LogCheck.problems(List<String> lines) -> List<String>`: lines at WARN/ERROR from logger `supernaturalbloodlines`, any `NoClassDefFoundError`/`ClassNotFoundException`/`Failed to load` that names our package or a datapack of ours, and "part … failed to initialise". Expected one-off warnings (LinkedMods untested version) are allowed by an exact-message list.

- [ ] **Step 1: Test `LogCheck`** with fixed sample lines: a `NoClassDefFoundError: de/teamlapen/...` from our class → reported; an untested-version warning → not reported; an ERROR from another mod → not reported.
- [ ] **Step 2: Implement `LogCheck`**; run `./gradlew test --tests '*LogCheckTest'`: PASS.
- [ ] **Step 3: Run the matrix** with `./gradlew runGameTestServer -PkeepOnly=<set>` for: `none`, `vampirism`, `vampirism,werewolves`, `tensura`, `enchanted`, `vampirism,enchanted`, `vampirism,tensura`, `enchanted,tensura`, `vampirism,enchanted,geckolib`, and all mods. Record in the inventory doc: GameTests passed/failed, `LogCheck` problems, parts started (from the loader's log line).
- [ ] **Step 4:** Every problem found becomes a row in the matching known list (Tasks 2–4) or a new inventory row. **Commit** `test(gating): boot matrix script and log check; matrix results`.

### Task 6: Fix every offender

One commit per offender group; each starts by deleting its known-list rows (test goes red), then fixes, then green. Known starting set, confirm against Task 0:

- [ ] ARTIFACTS: wrap `ArtifactsPart.java:47-52` Enchanted rite-factory registrations and `LocatorNotices.register()` in `isLoaded("enchanted")`; condition the artifacts rite JSONs on `mod_loaded enchanted`. GameTest under `keepOnly=vampirism`: Sun Ring, Vervain, Ash Dagger exist.
- [ ] `ModSkillService.check`: early return when `!isLoaded("vampirism")`; refuse the payload with the existing `modskill.refuse.no_vampirism` line.
- [ ] Species rites using `faction_rite`: add `part_enabled vampirismEnchanted` next to `part_enabled species` in the six rite files (or make SPECIES require VAMPIRISM_ENCHANTED in `Part.requiredParts`; pick the condition, it keeps species running when only the rite is lost).
- [ ] Admin rows for absent mods (`AdminEntries.java:47-51, 61-65, 68, 71, 74-75, 80, 103`: Vampirism feed/tweaks, `bite_reach`, Werewolves, Tensura mixin switches, OPAC claims): filter in `AdminPage` by mod, like `SettingsPage.applies` (`SettingsPage.java:39-46`). Settings: add `infinity_compat_enabled -> isLoaded("infinity")`.
- [ ] Accessories-only worlds: register `AccessoriesRingRenderer::registerModels` when Accessories is loaded and Curios is not (`ArtifactsPart.java:58-60`).
- [ ] Latent guards: `VampirismSkillAccess.exists/apply` (`:50-52, 59-82`), `LineageRiteFactory.awaken` (`:76-87`), `DyingShots.java:104`; GameTest registrations that load Vampirism/Werewolves/bosses classes (`SupernaturalPart.java:114-128`, `BossesPart.java:95-97`, `SpeciesPart.java:302`).
- [ ] Data: `recipe/kettle/vervain_tea.json` (`enchanted:kettle` under `part_enabled artifacts`) → `part_enabled vampirismEnchanted`; `"mod": "vampirism"` on skills `s-vam-5`, `s-vam-7`, `s-hun-4`, `s-wit-5`, `s-wol-3` and the `vampirism:*` level tasks in ladders augustine, vampire, hunter, heretic, original; `part_enabled` on the 72 ungated rite advancements (match each rite JSON); `part_enabled celestials` on the 4 `enhancedcelestials2core` lunar files.
- [ ] Boot `keepOnly=vampirism` and check whether `global_loot_modifiers.json` naming conditioned-out modifiers logs an error; if so, move those entries into a mod-only pack like `resourcepacks/vampirism_blood`.
- [ ] With the ARTIFACTS fix: guard `TheCureItem.java:57-59` (calls `FactionRiteFactory`, an Enchanted `RiteFactory`) with `isLoaded("enchanted")`; in `VampireBlood.java:72-82` check `ArtifactItems.SUN_RING` is bound before `.get()` (render path, every frame).
- [ ] Rites button (`HomePage.java:413-414`) also checks Modopedia, since `HubClient.openEnchantedBook` throws without it; trace who sends `EyeColorPayload` (`EyeColorClient.java:3-4`) and that `DevShots.registerIfRequested` returns before Vampirism calls.
- [ ] Trace and gate if needed: `RiteSignal.java:5-6` callers (Enchanted), `MantleEvents.java:127` (Werewolves).
- [ ] Everything else the scans and matrix list (Vampirism listeners, Tensura refs in HUD with Vampirism only, unconditioned data, visible launchers and Admin rows).
- [ ] Saved data of an off mod stays dormant and returns (Review Focus 5): enchanted-tensura curses first (`docs/parts/enchanted_tensura.md:162`).
- [ ] **Verify:** all three known lists are empty; `./gradlew test` green; matrix re-run shows zero `LogCheck` problems.

### Task 7: The rule for every later batch

**Files:**
- Create: `docs/superpowers/specs/required-mods-rule.md`
- Modify: each batch plan (B unified blood, B2 Ripper, C plan 22, D plan 23, E 20e, F plan 24, G plan 25): add to its Global Constraints one line "Follows `required-mods-rule.md`; the gating scans must stay green" and to its final task the `keepOnly` sets it touches.

- [ ] **Step 1:** Write the rule doc: the checklist (needs list per feature, code guard, data condition, UI gate, saved data dormant, `keepOnly` runs) and how to add an allow-list entry.
- [ ] **Step 2:** Update `docs/parts.md` / `PLAN.md` "Definition of done" with "gating scans green and the part's `keepOnly` boots clean".
- [ ] **Step 3: Commit** `docs(gating): the required-mods rule every plan follows`.

---

**Placement in the order:** runs as batch **A2**, right after the batch A bug fixes (it absorbs A's guard fixes) and before B, so unified blood, the Ripper gene and every later batch are checked by the scans from day one.
