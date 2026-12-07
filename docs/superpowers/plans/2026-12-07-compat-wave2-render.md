# Compat wave 2, render and HUD Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans. Steps use checkbox syntax.

**Goal:** make the player-renderer mods, Curios plus Accessories (with the Compatibility Layer), the boss bar and HUD mods and the culling mods work with our creature-copy draw, worn rings, HUD and hunter sense, each one optional.

**Architecture:** decision logic in pure classes (unit-tested); each mod reached by name through reflection behind `isLoaded` (licences: Skin Layers 3D, Entity Culling and Horizons are Protective or All Rights Reserved; ImmediatelyFast is read through its published `ImmediatelyFastApi`). Client facts that only a real client can show get a debug flag and a line in `docs/compat/modpack-wave2-render.md`.

**Tech Stack:** NeoForge 21.1, JUnit 5, javap of the pack jars (read, never extracted).

**Spec:** `docs/superpowers/specs/2026-12-07-modpack-compat-survey.md`, sections I2, I3, I16, I18 and section 2. Rules R680 and up in `SPECIES-RULES.md`. Picks marked "lead's pick".

## Global Constraints

- Every compat is optional and starts only after `ModList.isLoaded(<id>)`; no new `neoforge.mods.toml` entry; no dependency is added (reflection).
- No jar is unpacked in a repo. No code or art of a pack mod is copied.
- Branch `feature/compat-wave2-render`; union lists in shared files (CHANGELOG, `docs/dependencies.md`, `mod-refs-allow.txt`).

## Review Focus

- Skin Layers 3D injects its sleeve mesh into the shared PlayerModel parts: our flat-colour first-person arm must not draw it.
- The Compatibility Layer replaces Curios' storage and cancels Curios' render layer: a stack is then listed by both APIs and must be counted once, drawn once.
- The Compatibility Layer is built to run beside Curios 9.5.1 and newer; the old "known crash pair" warning is wrong for the pack.
- ImmediatelyFast defers GuiGraphics draws: our raw Tesselator draws and `setShaderColor` fades must flush first.
- Entity Culling decides glowing once per tick; the hunter sense writes its flag per frame.

### Task 1 (I2): player-renderer stack

**Files:** Create `compat/skinlayers/SkinLayersGuard.java`, `compat/render/RenderDebug.java`; modify `parts/raceforms/client/body/FirstPersonHand.java`, `body/BodyRender.java`; tests `compat/render/SkinLayersGuardTest`, `RenderDebugTest`.

- [ ] Test `SkinLayersGuardTest.stripsAnInjectedMeshByInterfaceName` (a fake part implementing a same-shape interface gets `setInjectedMesh(null, null)`), `leavesAPartWithoutTheInterface`. Run: FAIL (class missing).
- [ ] Implement `SkinLayersGuard.strip(Object part)`; call it in the flat-colour arm of `FirstPersonHand.draw`.
- [ ] Test `RenderDebugTest.namesTheLoadedStackMods`; implement `RenderDebug` (`-Dsupernaturalbloodlines.debugRender=true`), log once per copy in `BodyRender.setBody` and the arm path in `FirstPersonHand`.
- [ ] Commit.

### Task 2 (I3): Curios plus Accessories

**Files:** Create `core/artifacts/SlotViews.java`; modify `ArtifactSlots`, `ArtifactsClient`, `FirstPersonRings`, `AccessoriesRingRenderer`, `core/LinkedMods`; tests `SlotViewsTest`, `LinkedModsTest`.

- [ ] Tests `SlotViewsTest` (layer: Accessories read only, Curios renderer only; both without layer: both read, both renderers; one mod alone: unchanged) and `LinkedModsTest.crashPairWarnsOnlyForCuriosBelow951`. Run: FAIL.
- [ ] Implement `SlotViews.plan(curios, accessories, layer)`; use it in `ArtifactSlots` and `ArtifactsClient`; `FirstPersonRings` gets one listener that draws the first source with a ring; `LinkedMods.warnCrashPair(loaded, versionOf, log)`.
- [ ] Commit.

### Task 3 (I16): boss bars and HUD

**Files:** Create `compat/immediatelyfast/HudBatching.java`, `compat/horizons/HorizonsHud.java`; modify `skillmap/Gfx.java`, `BossBarView.java`, `BloodInFoodSpot.java`; tests `HudBatchingTest`, `HorizonsHudTest`.

- [ ] Tests: `HudBatchingTest.flushesOnlyWhenBatchingHasData`, `HorizonsHudTest.foodSpotIsNotReadyWhenHorizonsMovesIt`. Run: FAIL.
- [ ] Implement both; flush before `Gfx.draw` and around the portrait `setShaderColor`; `BloodInFoodSpot.ready()` also asks `HorizonsHud`.
- [ ] Commit.

### Task 4 (I18): entity culling

**Files:** Create `compat/entityculling/EntityCullingCompat.java`; modify `client/GlowHold.java`, `client/HunterSenseClient.java`; tests `GlowHoldTest`, `EntityCullingCompatTest`.

- [ ] Tests: `GlowHoldTest.holdsAnIdUntilItExpires`, `EntityCullingCompatTest.registersAFunctionByName`. Run: FAIL.
- [ ] Implement: `GlowHold.holds(int)`, `HunterSenseClient.holds(Entity)`, `EntityCullingCompat` registers `addDynamicEntityWhitelist`.
- [ ] Commit.

### Task 5: rules, docs, CHANGELOG, matrix files, full verification.
