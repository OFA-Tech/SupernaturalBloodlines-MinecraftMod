# Touch weaknesses Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans. Steps use checkbox syntax.

**Goal:** A supernatural creature feels the weakness items it holds or carries (ash, vervain, wolfsbane, garlic), with a jar and two pouches as the safe containers.

**Architecture:** One pure decision class (`TouchRules`: kind + what is carried gives an outcome) unit-tested; one server class (`Touch`) that reads the inventory every 10 ticks and applies the outcome, refuses the pickup of loose ash, and owns the damage type; a jar item (a block item over the ash line) and two storage items; a Werewolves-only hook for wolfsbane.

**Tech Stack:** NeoForge 1.21.1, JUnit 5, NeoForge GameTests.

**Spec:** `docs/superpowers/specs/2026-12-07-touch-weaknesses-design.md`

## Global Constraints

- Artifacts part (requires Vampirism only); Werewolves code only in `parts/artifacts/werewolves/` behind `isLoaded("werewolves")`; no Werewolves class in `touch/`.
- Config `artifacts.touch_weaknesses`, default true, translated name; Admin row.
- New items are listed in an existing SB creative-tab listener (no new listener: `SbTabsTest` counts 9).
- Do not touch skill code (the `feature/show-accurate-skills` builder owns it).
- Rule numbers R551 to R555; main's highest was R550.

## Review Focus

- A fake non-ash-bound human and a witch carry everything: nothing happens (tests).
- The jar with 1 use left becomes a glass bottle; a refused pour spends nothing (tests).
- Two scans in the same tick burn once (rate limit test).
- The switch off: nothing happens (test).
- Creative player carrying dust is left alone (unit test).

### Task 1: Decision logic (unit)

**Files:** Create `src/main/java/net/ofatech/supernaturalbloodlines/parts/artifacts/touch/TouchRules.java`, test `src/test/java/net/ofatech/supernaturalbloodlines/parts/artifacts/touch/TouchRulesTest.java`.

**Interfaces:** Produces `record Kind(boolean ashBound, boolean vampire, boolean werewolf)`, `record Carried(boolean looseAsh, boolean jarCarried, boolean jarInHand, boolean vervainInHand, boolean wolfsbaneInHand, boolean vervainPouch, boolean wolfsbanePouch, boolean garlicInHand)`, `record Outcome(boolean dropAsh, boolean weakness, boolean slowness, boolean burn, boolean garlic)`, `static Outcome decide(Kind, Carried)`.

- [ ] Write `TouchRulesTest` (ash bound drops ash and a human does not; jar weakness anywhere, slowness only in hand, only for ash bound; vervain in hand burns a vampire not a werewolf; wolfsbane the reverse; a hybrid both; a pouch gives weakness and no burn; garlic only for a vampire kind). Run, see it fail (class missing).
- [ ] Implement `TouchRules`. Run, pass.

### Task 2: Items, config, data

**Files:** `ArtifactItems.java` (vervain pouch, `ash_uses` component), `MountainAsh.java` (jar, tab), `WolfsbaneStrains.java` (wolfsbane pouch, tab), `ArtifactsConfig.java`, `AdminEntries.java`, `MountainAshLineBlock.java` (`canBeReplaced` accepts the jar), `item/MountainAshJarItem.java`, tags, recipes, damage type, lang, models, textures, `tools/art/touch_items_placeholder.py`, `JeiPages.java`.

- [ ] GameTests first (Task 3 file), see them fail, then add the items and the pour code.

### Task 3: Server rules and GameTests

**Files:** `touch/Touch.java`, `werewolves/WolfsbaneTouch.java`, `ArtifactsPart.java`, `gametest/TouchGameTests.java` (Vampirism), `gametest/TouchWerewolfGameTests.java` (Werewolves).

**Interfaces:** `Touch.scan(Player)` (one scan now, for tests), `Touch.register()`, `Touch.enabled()`, `Touch.WOLF` hook set by `WolfsbaneTouch.register()`.

- [ ] Write the GameTests listed in the spec (pickup refused; handed dust dropped + burn; jar carry Weakness, hand Slowness; human pours and the use count falls, vampire refused; vervain burns a vampire not a human or witch, nothing in inventory; pouch Weakness only; wolfsbane burns a werewolf; garlic applies, an Augustine with the ward is immune; switch off). Compile, run, see them fail.
- [ ] Implement `Touch`, `WolfsbaneTouch`; register in `ArtifactsPart`. Run, pass.

### Task 4: Docs and full verification

- [ ] SPECIES-RULES R551 to R555, wiki Rules-Reference lines, `docs/parts/artifacts.md`, CHANGELOG, `mod-refs-allow.txt` if the gating test asks.
- [ ] `CI=true ./gradlew test --rerun-tasks`; GameTest sets all, vampirism, vampirism+werewolves, none through `tools/ci-gametest.sh` after deleting `build/gating-run/config` and `build/gating`.
- [ ] Commit.
