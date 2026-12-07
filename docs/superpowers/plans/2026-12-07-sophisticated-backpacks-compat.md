# Sophisticated Backpacks compat Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans. Steps use checkbox syntax.

**Goal:** a backpack (worn, carried, nested, with upgrades) never lets a player dodge R551 to R553 or the "can do nothing" and hybrid-hunger rules.

**Architecture:** Touch gets a `Carrier` seam (what a backpack holds counts as carried, and loose ash can be taken out); `compat/backpacks` fills it with Backpacks' own slot walk; three small mixins (pickup handler, magnet `canNotPickup`, feeding `isEdible`) ask `Touch.refusesPickup` and `EatingVeto`, which three rules fill.

**Tech Stack:** NeoForge 1.21.1, Sophisticated Backpacks 3.26.25.2272 + Core 1.5.46.2518 (+ Storage 1.6.27.2261), Mixin, GameTest.

**Spec:** `docs/superpowers/specs/2026-12-07-sophisticated-backpacks-compat.md`

## Global Constraints

- Everything gated on `isLoaded("sophisticatedbackpacks") && isLoaded("sophisticatedcore")`; no class of theirs named outside `compat/backpacks` (allow lines in `mod-refs-allow.txt`).
- Not in `neoforge.mods.toml`; `compileOnly` + `localRuntime`; no copied code.
- Rules R660 to R663. Touch rules keep following `touch_weaknesses`.

## Review Focus

- A backpack inside a backpack inside the chest slot (depth) still weakens.
- An empty or never-opened backpack (no stored data) must not crash the scan and must not create data.
- A creative or spectator player is skipped as before.
- A human with the same backpack and upgrades gets exactly what Backpacks gives (controls in every test).
- The magnet blocks only loose ash, and only near an ash-bound player.

### Task 1: Dependencies and CI sets
**Files:** `build.gradle`, `gradle.properties`, `.github/workflows/build.yml`, `tools/gating-matrix.ps1`, `LogCheckMatrixTest` (36 to 41), `GatingScan`, `docs/dependencies.md`, `docs/superpowers/specs/required-mods-rule.md`.
- [ ] Modrinth maven repo, three `compileOnly`, three `localRuntime` behind `keepOnly` ids and `-PnoBackpacks`, `-PnoStorage`; `./gradlew compileJava` passes; commit.

### Task 2: Failing tests (RED)
**Files:** `compat/backpacks/BackpacksGameTests.java`, `BackpacksWerewolfGameTests.java`, `compat/CompatGameTests.java`, `mod-refs-allow.txt`, `EatingVetoTest`.
- [ ] Tests: `aJarInAWornBackpackWeakensAVampire`, `aJarInANestedBackpackWeakensAVampire`, `aJarInABackpackIsNothingToAHuman`, `aJarInAPlacedBackpackIsNothing`, `looseAshInABackpackIsDroppedAndBurns`, `aPickupUpgradeDoesNotTakeAshForAVampire` (+ human control), `aMagnetUpgradeDoesNotTakeAshForAVampire` (+ control), `aFeedingUpgradeDoesNotFeedADesiccatedPlayer` (+ control), `vervainInABackpackDoesNotProtect`; Werewolves: `aPouchInABackpackWeakensAWerewolf`, `aFeedingUpgradeFeedsAHybridOnlyRawMeat`, `aFeedingUpgradeDoesNotEatCookedFoodForAHybrid`; Curios and Accessories variants when those are loaded.
- [ ] Run set `vampirism+backpacks` and `vampirism+werewolves+backpacks`: the new tests fail for the missing rule (not for a typo); controls pass.

### Task 3: The fix (GREEN)
**Files:** `Touch.java` (`Carrier`, `addCarrier`, `refusesPickup`, `holdsBack`), `compat/backpacks/{Backpacks,BackpackCarrier}.java`, `shared/supernatural/EatingVeto.java`, `AshDagger`, `Downed`, `BloodThirst` (register a veto), `mixin/BackpacksMixinPlugin.java`, `mixin/backpacks/{BackpackPickupMixin,MagnetUpgradeMixin,FeedingUpgradeMixin}.java`, `supernaturalbloodlines.backpacks.mixins.json`, `neoforge.mods.toml` (`[[mixins]]`), `ArtifactsPart.init`.
- [ ] Implement per the spec; run the same sets: all green.

### Task 4: Docs and full verification
**Files:** `CHANGELOG.md`, `docs/parts/artifacts.md`, `docs/parts/species.md`, `SPECIES-RULES.md`, `wiki/Rules-Reference.md`.
- [ ] `CI=true ./gradlew test --rerun-tasks`; GameTest sets `all`, `backpacks`, `backpacks+storage`, `vampirism+backpacks`, `vampirism+werewolves+backpacks`, `vampirism`, `none`, `all-noBackpacks-noStorage` through `tools/ci-gametest.sh` after deleting `build/gating-run/config` and `build/gating`; `LogCheckMatrixTest`; commit.
