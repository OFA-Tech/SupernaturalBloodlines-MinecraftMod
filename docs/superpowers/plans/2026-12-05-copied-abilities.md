# Copied abilities Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A player who holds a Mimicry form gets that creature's passive traits and up to two active abilities on the existing Supernatural slots and wheel, paid in magicules; analysing or eating a creature may teach the player one of its resistance or common skills.

**Architecture:** Pure rules and the table parser in `core/copied`; two saved attachments registered by core; a new Tensura-only part `copiedAbilities` (requires parts `mimicry` and `hud`) with a data loader, a service that writes a synced view from the held form, ten `ExtraActions.Action` kinds, nine traits and the skill-copy rule. No new channel or key.

**Tech Stack:** NeoForge 21.1 / Minecraft 1.21.1, ManasCore 4.0.0.2 (`SkillAPI`), Tensura 2.0.1.5 (projectiles, `IExistence`, `Skill.getType`), JUnit 5, NeoForge GameTests.

**Spec:** `docs/superpowers/specs/2026-12-05-copied-abilities-design.md`

## Global Constraints

- Follows `required-mods-rule.md`; the gating scans stay green; the three known lists stay empty.
- Saved data is registered by core whether the part is on or off (`AlwaysRegistered`), each field pinned by a GameTest.
- Hub protocol 25 becomes 26; CHANGELOG line: update client and server together. No new channel.
- No new mod dependency; no code from Morph or Plunder; no new key.
- No review-round or decision tags in code comments.
- Rules R438-R445. Every commit: `git branch --show-current` must say `feature/copied-abilities`.

## Review Focus

- A form that leaves (return, death, lost skill, part off) must take every ability, trait and toggle with it, without throwing. Tests: `CopiedServiceGameTests.returningTheFormRemovesAbilitiesAndTraits`, `deathEndsAToggle`, `flameAuraEndsWithTheForm`.
- A refused use (no magicule, cooldown, no target, wrong form) must cost nothing and start no cooldown. Tests: `ActionRulesGameTests.refusalsCostNothing`, `AbilityRulesTest`.
- A flood of use requests for different kinds must not bypass the rate gate. Test: `ActionRulesGameTests.rateGateStopsAFlood`.
- An unknown or hostile data file (bad kind, 9 abilities, negative cost, bad JSON) must not break loading or grant more than the caps. Tests: `AbilityTableTest.badEntriesAreDroppedAndCapped`, `AbilityLoaderGameTests.aBrokenFileLoadsNothingElseBreaks`.
- Skill copy must not hand out unique or ultimate skills by default, must not repeat for the same creature type, and must not charge on a refusal. Tests: `CopyRulesTest`, `SkillCopyGameTests.uniqueIsNeverCopiedByDefault`, `oneRollPerTypeAndRoute`, `shortOfMagiculesChargesNothing`.

---

### Task 1: Pure rules and the table

**Files:** Create `core/copied/{AbilityDef,MobEntry,Catalogue,AbilityTable,CopiedView,CopiedState,AbilityRules,CopyRules,Heuristics}.java`; Test `src/test/java/.../copied/{AbilityTableTest,CatalogueTest,CopiedViewStateTest,AbilityRulesTest,CopyRulesTest,HeuristicsTest}.java`.

**Interfaces:**
- Produces: `Catalogue.KINDS` (the ten kind ids), `Catalogue.TRAITS` (the nine), `Catalogue.isAimed(kind)`, `isToggle(kind)`; `AbilityDef(String kind, int cost, int cooldown, double power)`; `MobEntry(List<String> traits, List<AbilityDef> abilities)`; `AbilityTable.parse(List<Source(String name, String json)>) -> AbilityTable` with `entry(ResourceLocation type) -> Optional<MobEntry>`, `problems()`, `size()`, `EMPTY`; `CopiedView(List<String> kinds, List<String> traits)` with `NONE`, `CODEC`, `STREAM`, `has(kind)`, `hasTrait(t)`; `CopiedState(Map<String,Long> readyAt, Set<String> tried, int copied)` with `NONE`, `CODEC`, `ready(kind, now)`, `withReady(kind, at)`, `withTried(key, cap)`, `withCopied()`; `AbilityRules.canUse(Facts(boolean on, boolean held, boolean ready, boolean rateOk, double magicule, double cost)) -> Use {OK, OFF, NO_FORM, COOLDOWN, RATE, NO_MAGICULE}`, `cost(base, factor)`, `cooldown(base, factor)`; `CopyRules.decide(Facts(boolean on, boolean gate, boolean tried, int copied, int max, boolean anyCandidate, double roll, double chance, double magicule, double cost)) -> Copy {OK, OFF, NO_GATE, TRIED, CAP, NO_CANDIDATE, FAILED, NO_MAGICULE}` and `allowed(String type, boolean extra, boolean unique, boolean ultimate)`; `Heuristics.traits(boolean fireImmune, boolean aquatic, boolean fallImmune) -> List<String>`.

- [ ] **Step 1: Write the failing tests.** `AbilityTableTest`: `parsesAnEntry` (a blaze with `fire_immune` and a `fire_bolt` of cost 400, cooldown 60, power 1), `laterFileOverridesEarlier`, `badEntriesAreDroppedAndCapped` (unknown kind and unknown trait dropped with a problem line; 3 abilities keep 2; 5 traits keep 4; cost -5 clamps to 0, cooldown 1 to 20, power 500 to 100; the same kind twice keeps the first; a key that is not a resource location is dropped; invalid JSON in one source leaves another source loaded). `CatalogueTest`: ten kinds, nine traits, aimed set = `web_shot, venom_sting, acid_touch`, toggle set = `flame_aura`. `CopiedViewStateTest`: both codecs round trip; `NONE` encodes nothing; `ready` is true at the deadline tick and false one before; `withTried` at the cap returns the same state. `AbilityRulesTest`: the refusal order (`OFF` before `NO_FORM` before `COOLDOWN` before `RATE` before `NO_MAGICULE`), `OK` when the magicule equals the cost, `cost(400, 1.5) == 600`, `cooldown(60, 0.5) == 30` and never below 1. `CopyRulesTest`: decision order, `allowed("resistance"...)` and `("common")` true by default, `extra`, `unique`, `ultimate` only with their flag, `intrinsic` never (even with every flag), roll `< chance` passes and `== chance` fails. `HeuristicsTest`: each fact gives its traits, none gives empty.
- [ ] **Step 2: Run** `./gradlew test --tests '*copied*'`. Expected: FAIL (types missing).
- [ ] **Step 3: Implement** the types in `core/copied` (vanilla, Gson and Java types only, like `FamilyTable`). Caps: 2 abilities, 4 traits; clamps cost 0..1,000,000, cooldown 20..72,000, power 0..100.
- [ ] **Step 4: Run** the same command. Expected: PASS.
- [ ] **Step 5: Commit** `feat(copied): the table, view, state and the pure rules`.

### Task 2: The part, settings, saved data and the loader

**Files:** Create `shared/copied/CopiedSaved.java`, `parts/copiedabilities/{CopiedAbilitiesPart,CopiedConfig,AbilityLoader,AbilityTables}.java`, `gametest/{CopiedSavedGameTests,CopiedPartOffGameTests,AbilityLoaderGameTests}.java`, data `data/supernaturalbloodlines/copied_abilities/{vanilla,tensura}.json`; Modify `core/Part.java` (`COPIED_ABILITIES("copiedAbilities", "...parts.copiedabilities.CopiedAbilitiesPart", List.of("tensura"))`, `requiredParts` `Set.of(MIMICRY, HUD)`), `shared/admin/AdminEntries.java` (`COPIED_FILE`, section `copiedAbilities`, 13 rows), `AlwaysRegistered.java`, `LadderNet.java` (protocol 26); update the tests that count Admin rows and protocol (`PartLoaderTest`, `AdminEntriesTest`, `AdminCoverageTest`, `SnapshotIdsWireTest`, `VisibleGatingTest` `SETTING_MODS`), lang `supernaturalbloodlines.hub.admin.section.copiedAbilities`.

**Interfaces:**
- Consumes: Task 1 types.
- Produces: `CopiedSaved.VIEW`, `CopiedSaved.STATE` (`DeferredHolder<AttachmentType<..>>`); `CopiedConfig.enabled()`, `abilities()`, `traits()`, `heuristics()`, `costFactor()`, `cooldownFactor()`, `copyEnabled()`, `copyChance()`, `copyCost()`, `copyMax()`, `copyAllow(String type)`, `override(key, value)`; `AbilityTables.get() -> AbilityTable`, `set(AbilityTable)`; `AbilityLoader(ICondition.IContext)`.

- [ ] **Step 1: Write the failing tests.** `PartLoaderTest.copiedAbilitiesNeedsTensuraMimicryAndHud` (requiredMods `tensura`, requiredParts `{MIMICRY, HUD}`; off when mimicry or hud is off). GameTests: `CopiedSavedGameTests.twoAttachmentsRegisteredWithEveryPartOff`, `eachFieldSurvivesASaveLoad` (view with kinds and traits; state with readyAt, tried, copied), `stateIsPrivateAndViewIsSynced`, `stateIsCopiedOnDeathViewIsNot`, `aNewPlayerHasNothing`; `CopiedPartOffGameTests.nothingRegisteredWhilePartOff` (no copied `ExtraActions`); `AbilityLoaderGameTests.theShippedTableHasBlazeAndEnderman`, `aFileWhoseModIsOffAddsNothing` (a synthetic source with `neoforge:mod_loaded` of a missing mod), `aBrokenFileLoadsNothingElseBreaks`.
- [ ] **Step 2: Run** `CI=true ./gradlew test --tests '*PartLoaderTest'`. Expected: FAIL (no `COPIED_ABILITIES`).
- [ ] **Step 3: Implement** the enum entry, config (like `MimicryConfig`; `copyAllow("extra"|"unique"|"ultimate")`), saved attachments (like `MimicSaved`; the view `sync`ed, the state `copyOnDeath`), the loader (like `FamilyLoader`, folder `copied_abilities`, sources in path order), the data files (the first set of section 4's mobs: vanilla blaze, ghast, magma_cube, strider, spider, cave_spider, bee, bat, parrot, allay, phantom, chicken, wolf, fox, rabbit, frog, goat, horse, donkey, mule, llama, trader_llama, enderman, slime, ravager, drowned, dolphin; Tensura salamander, ifrit, direwolf, black_spider, giant_ant, slime, undine, sylphide, horned_rabbit, giant_bat, hell_moth, blade_tiger, hound_dog, one_eyed_owl, pegasus, unicorn, hover_lizard), the Admin rows (`SettingEntry.of(COPIED_FILE, "copiedAbilities", key, type)`), `AlwaysRegistered` (`CopiedSaved.register(modBus)`), protocol 26.
- [ ] **Step 4: Run** `CI=true ./gradlew test --rerun-tasks`, then `tools/ci-gametest.sh tensura -PkeepOnly=tensura` and `tools/ci-gametest.sh partsOff-copiedAbilities -PpartsOff=copiedAbilities`. Expected: `state=ran exit=0`.
- [ ] **Step 5: Commit** `feat(copied): the copiedAbilities part, settings, saved data and table loader`.

### Task 3: The service and the traits

**Files:** Create `parts/copiedabilities/{CopiedService,Traits,CopiedEvents}.java`, `gametest/{CopiedServiceGameTests,TraitGameTests}.java`; Modify `parts/mimicry/MimicService.java` (a `onChange(Consumer<ServerPlayer>)` seam called at the end of `refresh`).

**Interfaces:**
- Consumes: Tasks 1-2; `MimicSaved.VIEW`.
- Produces: `CopiedService.refresh(ServerPlayer)`, `grantsFor(ServerPlayer) -> Optional<MobEntry>` (the one place that decides the table entry), `abilitiesOf(ServerPlayer) -> List<AbilityDef>`, `defOf(ServerPlayer, String kind) -> Optional<AbilityDef>`; `Traits.register()`, `Traits.sync(ServerPlayer, CopiedView)`.

- [ ] **Step 1: Write the failing GameTests.** `CopiedServiceGameTests`: `assumingABlazeGivesItsAbilitiesAndTraits` (view kinds `[fire_bolt, flame_aura]`, traits `[fire_immune]`), `returningTheFormRemovesAbilitiesAndTraits`, `anUnlistedTypeGetsOnlyHeuristicTraits` (a mob with `fireImmune()` type and no entry: `fire_immune` only; with `heuristics` off nothing), `settingsOffGiveNothing` (`enabled`, `abilities`, `traits` each), `deathKeepsStateNotView`, `noFormNoAbilities`, `aDatapackEntryOverridesTheShippedOne`. `TraitGameTests`: `fireImmuneCancelsFireAndLavaDamage`, `waterBreathingStopsDrowning`, `noFallCancelsFallDamage`, `swimmerStepUpLeaperSwiftAreModifiersThatLeaveWithTheForm` (each attribute value while held and back to base after), `sunburnSetsFireInDaylightWithoutAHelmetOnly`, `waterSensitiveHurtsOncePerSecondInWater`, `traitsSettingOffAppliesNone`, `aTraitFromAnotherSourceIsNotRemoved` (a modifier with another id on the same attribute stays).
- [ ] **Step 2: Run** `tools/ci-gametest.sh tensura -PkeepOnly=tensura`. Expected: FAIL.
- [ ] **Step 3: Implement.** `CopiedService.refresh` reads `MimicSaved.VIEW.form()`, picks the table entry (else heuristics from `EntityType.fireImmune()`, the `aquatic` and `fall_damage_immune` tags), writes `CopiedSaved.VIEW` only when it changed, ends toggles of abilities no longer held, and calls `Traits.sync`. `CopiedEvents` calls it on login, respawn, clone, dimension change, every 20 ticks and from the `MimicService.onChange` seam. Traits: fire, drowning and fall by `LivingIncomingDamageEvent`/`LivingBreatheEvent`/`LivingFallEvent`; attribute traits as transient modifiers `supernaturalbloodlines:copied_<trait>` (ADD_VALUE, `swift` ADD_MULTIPLIED_BASE 0.12) set only when changed; sunburn and water sensitivity in a once-a-second player tick.
- [ ] **Step 4: Run** `CI=true ./gradlew test --rerun-tasks` and the `tensura` set. Expected: PASS.
- [ ] **Step 5: Commit** `feat(copied): the held form's abilities and traits`.

### Task 4: The actions

**Files:** Create `parts/copiedabilities/{CopiedActions,Kinds,Toggles,Cost}.java`, `gametest/{ActionRulesGameTests,KindGameTests,ActionWheelGameTests}.java`, `tools/art/copied_ability_icons_placeholder.py` and ten `textures/gui/hud/copied_<kind>.png`; Modify lang (`supernaturalbloodlines.copied.<kind>.name` and `.note`, `supernaturalbloodlines.copied.refused.*`).

**Interfaces:**
- Consumes: Tasks 1-3; `ExtraActions.Action`.
- Produces: `CopiedActions.install()` (ten `ExtraActions.Action`, id `supernaturalbloodlines:copied_<kind>`), `CopiedActions.use(ServerPlayer, String kind, LivingEntity target) -> Optional<String> refusalKey`, `Kinds.run(ServerPlayer, AbilityDef, LivingEntity target) -> boolean`, `Toggles.on(ServerPlayer, kind)`, `Toggles.stop(ServerPlayer, kind)`, `Cost.take(ServerPlayer, double) -> boolean`.

- [ ] **Step 1: Write the failing GameTests.** `ActionRulesGameTests`: `refusalsCostNothing` (no form, cooldown, no magicule, no target: magicule unchanged, no cooldown started), `useTakesTheScaledCostAndStartsTheScaledCooldown` (`cost_factor` 2, `cooldown_factor` 0.5), `cooldownEndsToTheTick`, `rateGateStopsAFlood` (two kinds in one tick: the second is `RATE`; allowed 5 ticks later), `aPlayerWithoutTensuraStorageCannotUse`, `cannotActBlocksIt` (downed via `ExtraActions.addBlocker`). `KindGameTests`: `fireBoltSpawnsTensurasProjectileOwnedByThePlayer`, `spitSpawnsTensurasSpit`, `webShotSlowsTheLookedAtCreatureAndNotOneBehindABlock`, `venomStingNeedsReachAndPoisons`, `acidTouchHurtsAndWearsEveryArmorPiece`, `coercionWeakensNearbyNonBossNonPlayerAndDropsTheirTarget`, `flapMovesUpAndResetsFall`, `leapMovesForward`, `blinkStopsBeforeAWall` and `blinkNeverEndsInsideABlock`, `flameAuraTogglesPaysEachSecondHurtsAndEndsWhenBroke`, `flameAuraEndsWithTheForm`, `deathEndsAToggle`. `ActionWheelGameTests`: `anAvailableAbilityIsOnTheWheelAndLockedFormHidesIt` (`WheelCatalogue.build`), `theLoadoutOffersItInAFreeSlotAndPrunesItWhenTheFormEnds` (`LoadoutService.offerDefaults`/`prune`), `aSlotPressRunsIt` (`ActionService.trigger`), `aimedKindsAreMarkedAimed`.
- [ ] **Step 2: Run** `tools/ci-gametest.sh tensura -PkeepOnly=tensura`. Expected: FAIL.
- [ ] **Step 3: Implement.** One `CopiedActions.Kind` class per `ExtraActions.Action` (`available(p)` reads `CopiedSaved.VIEW` and `CopiedConfig`), the shared `use` path runs `AbilityRules.canUse` on facts read from the player (magicule through `TensuraStorages.getExistenceFrom`, ready from `CopiedState`, rate from a per-player last-use game time cleared on logout), takes the cost, runs the kind, writes the deadline and calls `ExtraActions.cooldownStarted`. Aimed kinds fall back to `Acquisition.lookedAt` when the HUD sent no target. Toggle state is in memory only (a `Toggles` set cleared by logout, death, form end and `ExtraActions.addStopper`); its once-a-second tick pays the cost and applies the effect. Placeholder icons from the script (32x32 flat symbols).
- [ ] **Step 4: Run** `CI=true ./gradlew test --rerun-tasks`, `./gradlew test --tests '*gating*'` and the `tensura` set. Expected: PASS.
- [ ] **Step 5: Commit** `feat(copied): ten abilities on the slots and the wheel`.

### Task 5: Skill copying

**Files:** Create `parts/copiedabilities/SkillCopy.java`, `gametest/SkillCopyGameTests.java`; Modify `parts/mimicry/Acquisition.java` only if a seam for the eaten route is needed (a listener list, no behaviour change), `CopiedEvents`.

**Interfaces:**
- Consumes: Tasks 1-2; `Acquisition.holdsSkill`, `analysisRange`, `lookedAt`.
- Produces: `SkillCopy.attempt(ServerPlayer, LivingEntity target, Route route, double roll) -> CopyRules.Copy` (`Route {ANALYSED, EATEN}`), `SkillCopy.candidates(ServerPlayer, LivingEntity) -> List<ManasSkill>`.

- [ ] **Step 1: Write the failing GameTests.** `uniqueIsNeverCopiedByDefault` (a creature holding only a unique skill: `NO_CANDIDATE`; with `copy_allow_unique` it is a candidate), `resistanceAndCommonAreCandidates`, `intrinsicIsNeverACandidate`, `aSkillTheClonerOwnsIsNotACandidate`, `oneRollPerTypeAndRoute` (second attempt `TRIED`; the eaten route is a separate roll), `aFailedRollStillRecordsThePair`, `shortOfMagiculesChargesNothing` (and does not record), `successLearnsTheSkillChargesTheCostAndCountsIt` (the skill is held, carries no granted mark, magicule down by `copy_cost`, `copied` 1), `theCapStopsTheNext`, `needsPredatorOrGluttonyAndAnAnalysisSkillOn`, `theAnalyseTickReachesTheLookedAtCreature`, `theEatenRouteFiresOnADevouredDeath`, `settingOffRollsNothing`, `learnedSkillsStayWhenThePartIsOff` (dormancy).
- [ ] **Step 2: Run** the `tensura` set. Expected: FAIL.
- [ ] **Step 3: Implement.** Candidates are `SkillAPI.getSkillsFrom(target).getLearnedSkills()` whose skill is a Tensura `Skill` and `CopyRules.allowed(type.getSerializedName(), ...)`. Learn with a fresh `createDefaultInstance` carrying `NoMagiculeCost` and `NoSoulEnergyCost` (the latter removed afterwards as `SkillOwners.grant` does) and no granted mark. A 10-tick player tick and a `LivingDeathEvent` (Devoured damage, like `Acquisition`) call `attempt`; the roll comes from the player's `RandomSource`.
- [ ] **Step 4: Run** `CI=true ./gradlew test --rerun-tasks` and the `tensura` set. Expected: PASS.
- [ ] **Step 5: Commit** `feat(copied): analysing or eating a creature may teach one resistance or common skill`.

### Task 6: Docs, rules, CI

**Files:** Modify `docs/superpowers/specs/SPECIES-RULES.md` (R438-R445 and the Mimicry note "R438-R439 are free"), `docs/balance.md`, `CHANGELOG.md`, `.github/workflows/build.yml` (a `partsOff-copiedAbilities` step), `docs/parts/mimicry.md` (a line: abilities are in copiedAbilities); Create `docs/parts/copied_abilities.md`.

- [ ] **Step 1: Write** the rules (each with its test names), the part doc (packages, table format with an example, how to add an addon mob, settings, what is not verified in a client, the checklist), the balance numbers (every cost, cooldown and power in the table) and the CI step.
- [ ] **Step 2: Run** `CI=true ./gradlew test --rerun-tasks`. Expected: PASS.
- [ ] **Step 3: Commit** `docs(copied): rules R438-R445, part doc, balance, changelog, CI set`.

### Task 7: Verification matrix

**Files:** Create `.superpowers/sdd/2026-12-05-copied-abilities/verify.sh` (a copy of Mimicry's with LF endings, `partsOff-copiedAbilities` and `partsOff-mimicry+copiedAbilities` added), `report.md`.

- [ ] **Step 1:** `CI=true ./gradlew test --rerun-tasks`; read the count.
- [ ] **Step 2:** `"C:\Program Files\Git\bin\bash.exe" .superpowers/sdd/2026-12-05-copied-abilities/verify.sh`. On a GameTest failure the matrix stops: fix against that one set with `tools/ci-gametest.sh <name> <flags>` and run the whole matrix again; a second failed fix changes the approach.
- [ ] **Step 3:** strict `LogCheckMatrixTest` (the script's last step). The addon registry run only if a data file names an addon entity.
- [ ] **Step 4:** write `report.md`; commit `docs(copied): verification report`.
