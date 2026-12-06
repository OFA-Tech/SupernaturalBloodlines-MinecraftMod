# Infinity wheel choice Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans.

**Goal:** a per-player `Wheel` setting (OURS_WITH_STONES, OURS_ONLY, INFINITY) that can make our wheel key open Infinity Stones' own wheel.

**Architecture:** one pure enum with the rules (`core/wheel/WheelChoice`); the HUD client config stores it and migrates the old boolean; a small reflective opener (`InfinityWheel`) swaps their key while their screen is open; key cover and the Loadout pages read the same rule.

**Tech Stack:** NeoForge 1.21.1, ModConfigSpec, JUnit 5.

**Spec:** `docs/superpowers/specs/2026-12-06-infinity-wheel-choice-design.md`

## Global Constraints

- Follows `required-mods-rule.md`; the gating scans must stay green; the three known lists stay empty.
- No code or art of Infinity Stones is copied; reflection only.
- Old `infinity_compat_enabled=false` -> `OURS_ONLY`, `true` -> `OURS_WITH_STONES`.

## Review Focus

- Mod missing but `wheel=INFINITY` saved: our wheel opens (rule test).
- Infinity's classes changed: warning once, our wheel opens (`usable` false in the rule test).
- A saved non-default `wheel` with the old key `false`: not overwritten (migration test).

### Task 1: the rules
- Create `core/wheel/WheelChoice.java` (`migrated`, `opensInfinity`) and `WheelChoiceTest`. Commit.

### Task 2: the setting
- `HudClientConfig` (`wheel` key, `wheelChoice()`, `migrateLegacy()`, `infinityCompat()` derived), `PlayerSettings`, lang, `DefaultsTest`, `VisibleGatingTest`, `AdminCoverageTest` (legacy key), migration call on config load. Commit.

### Task 3: the opener and the keys
- `InfinityWheel` (reflection, key swap, restore), `WheelInput` press branch, `CoveredKeyIds` + `KeyCover` (keys given back, their wheel key stays hidden), tests. Commit.

### Task 4: the Loadout notice
- `LoadoutAccess.wheelIsInfinitys()`, `ClientLoadout`, `LoadoutTab`, `StageLoadoutPage`, lang, test of the condition. Commit.

### Task 5: changelog, full runs
- CHANGELOG bullets, `./gradlew test --rerun-tasks`, GameTest sets all, tensura, vampirism, none. Commit.
