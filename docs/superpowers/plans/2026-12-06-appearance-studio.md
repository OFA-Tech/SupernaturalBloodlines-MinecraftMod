# Appearance Studio Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans. Steps use checkbox syntax.

**Goal:** One Appearance Studio (hub Profile) with a rotatable live preview, a tab per owned form, per-piece hiding in human form, Vampirism and Werewolves options, Mimicry tiles, three presets; plus a race preview beside Tensura's race picker.

**Architecture:** Pure rules in `core/appearance` (tabs, piece hiding, presets, preview placement). Saved data in `shared/appearance` (`AppearanceSaved`, registered from `AlwaysRegistered`, dormant when a part is off), a new optional channel `appearance` (protocol 1) and a server `AppearanceService`. Client in `parts/supernatural/client/studio` (screen), `parts/raceforms/client` (race preview, preview override, hidden pieces in `FormLooks`).

**Tech Stack:** NeoForge 21.1.265 (MC 1.21.1), Java 21, JUnit 5, NeoForge GameTest.

**Spec:** `docs/superpowers/specs/2026-12-06-appearance-studio-design.md`

## Global Constraints
- Follows `required-mods-rule.md`; the gating scans must stay green; the known lists stay empty; new allow lines only with a holding guard.
- Rule numbers from R517. New art is a placeholder for owner approval.
- Hub protocol stays 26 (hub snapshot unchanged); channel `appearance` protocol 1. CHANGELOG `## Unreleased`.
- Tests first for every rule; `CI=true ./gradlew test --rerun-tasks`; GameTest sets all, tensura, vampirism, vampirism+werewolves, partsOff-raceForms, none.

## Review Focus
- A hidden piece in TRUE form must still draw (test `trueFormIgnoresHidden`).
- An unknown or oversized hidden set from a client must be refused (test `sanitizeDropsUnknownAndCaps`).
- A preset made with a mod that is now gone must apply what it can and skip the rest (test `applySkipsWhatTheModsLack`).
- A player with no tab at all gets no studio button (test `noTabsNoButton`).
- A preview panel must not overlap the race screen at GUI scales 1-4 (test `neverOverlaps`).

## Tasks
### Task 1: spec and plan (this commit)
### Task 2: pure rules (`core/appearance`)
Files: `PieceHide`, `StudioTabs`, `LookPreset`, `PresetBook`, `PreviewPlacement`; tests beside. Tests: `PieceHideTest.{humanFormHides, trueFormIgnoresHidden, sanitizeDropsUnknownAndCaps, humanLikeAlwaysWornAreHideable}`, `StudioTabsTest.{ownedOnlyShow, werewolfFormsFollowSkills, vampireNeedsModAndType, noTabsNoButton}`, `LookPresetTest.{roundTripsThroughCodec, nameIsClipped, applySkipsWhatTheModsLack}`, `PreviewPlacementTest.{neverOverlaps, fallsBackToLeftThenBelow}`.
### Task 3: saved data and channel (`shared/appearance`)
`AppearanceSaved.{HIDDEN, PRESETS}` (HIDDEN synced to trackers, PRESETS to the owner only, both saved and copied on death), `AppearanceNet` (channel `appearance`: `HideToggle`, `PresetOp`, `VampireSet`, `WolfSet`), `AppearanceService` (server rules). GameTests `AppearanceSavedGameTests` (registered with parts off; save/load; death; sync handlers), `AppearanceNetGameTests` (toggle persists and a second fake player's view reads it; refuses unknown piece; presets save, apply, refuse a fourth slot).
### Task 4: hidden pieces in the draw
`FormLooks.update` filters by `PieceHide.visible`; GameTest-free (client); unit-tested through `PieceHide`.
### Task 5: Vampirism and Werewolves bridges
`VampireLook` (reflection), `WolfLook` (direct, guarded, allow lines). GameTests `VampireLookGameTests` (setter round trip), `WolfLookGameTests` (per-form round trip). Registered only with their mods.
### Task 6: studio screen and tabs; preview override; drag to rotate
### Task 7: Mimicry tiles
### Task 8: presets UI and apply
### Task 9: race preview beside Tensura's `ReincarnationScreen`
### Task 10: gating (`PartOffVisibility`-style GameTest: sections absent without their mods), scans, lang, docs (`docs/parts/race_forms.md`, `hud.md`, wiki), CHANGELOG, rules R517+
### Task 11: verify: unit tests, GameTest sets, report
