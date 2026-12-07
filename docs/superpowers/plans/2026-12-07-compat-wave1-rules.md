# Compat wave 1, part A (rules compats) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans. Steps use checkbox syntax.

**Goal:** Five owner-approved compats from `docs/superpowers/specs/2026-12-07-modpack-compat-survey.md` (I1, I4, I5, I11, I15), each optional and gated on `isLoaded(modid)`.

**Architecture:** Data tags for I1. One slot reader (`shared/slots/WornStacks`, fed by the artifacts part from its Curios and Accessories readers) for I4. `FinalDeath` learns the `hurt`-path savers for I5. Persistence on our own entities for I11. A `shared/teleport/TeleportGuard` decision plus a Waystones compat listener for I15.

**Spec:** the survey sections I1, I4, I5, I11, I15; rules R620 to R624 in `docs/superpowers/specs/SPECIES-RULES.md`. Records are "lead's pick" where the survey left a choice.

## Global Constraints

- Every other mod is optional: `ModList.isLoaded(id)` before any class of it is named; allow lines in `src/test/resources/gating/mod-refs-allow.txt`.
- API, events, tags and reflection only. No code copied from any jar (Waystones, Balm: All Rights Reserved; LetMeDespawn LGPL, Charm of Undying LGPL, Void Totem: read only).
- Additive edits in `build.gradle`, `build.yml`, `CHANGELOG.md`, `docs/dependencies.md` (parallel branches touch them).

## Review Focus

- A bound NPC member whose source is Tensura keeps its place when LetMeDespawn is in the pack.
- A Charter held in a trinket slot is seen as held; a non-member holding it there loses it.
- A final death taken by a `hurt`-path totem saver (Charm of Undying, Void Totem) is still final.
- A teleport that is refused says why and costs nothing.
- Creative and spectator players are never refused.

### Task 1: I1 bosses are not forms (R620)
- Test first: `MimicTagsDataTest.forbiddenHoldsOtherModsBosses` (tag lists `#c:bosses`, `#twilightforest:bosses`, `#block_factorys_bosses:bf_boss`, all `required:false`); GameTests `anotherModsBossIsNeverAForm`, `aTableEntryOnTheBossTagStaysAForm` (Tensura set), `aBossIsNeverACopySource` (`SkillCopyGameTests`).
- `Acquisition.forbidden(EntityType<?>)` = in `mimic_forbidden` and not in `mimic_allowed`; `keyOf` and `SkillCopy.attempt` use it.

### Task 2: I11 our entities stay (R621)
- Test first: GameTests `aBoundMemberOfAnySourceStaysPut`, `aHybridMobIsPersistent`.
- `NpcMembers.bind` sets persistence for every source; `HybridMob` constructor sets it.

### Task 3: I5 final death beats the savers (R622)
- Test first: unit test `FinalDeathLethalTest` (the decision), GameTest `aSaverAfterTheDamageDoesNotTakeBackAChosenHit`.
- `FinalDeath` records a lethal `LivingDamageEvent.Post` for a chosen death and `run` finishes a victim that is alive after it; `LivingUseTotemEvent` is cancelled for every chosen death.

### Task 4: I4 slots are carried and worn (R623)
- Test first: GameTests in `TouchSlotsGameTests` (Curios, Accessories) and `CharterSlotsGameTests`.
- `ArtifactSlots.forEachSlotted`, `shared/slots/WornStacks`, `Touch.scan`, `CharterScan`.

### Task 5: I15 teleports are refused (R624)
- Test first: unit `TeleportRulesTest`; GameTest `WaystonesGameTests` (set `waystones`).
- `shared/teleport/TeleportGuard`, `compat/waystones`, `EntityTeleportEvent` for pearls and chorus.

### Task 6: docs
- CHANGELOG, `docs/parts/*`, `docs/dependencies.md`, `docs/compat/modpack-wave1-rules.md`, rules files, CI sets.
