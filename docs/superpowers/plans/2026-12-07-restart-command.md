# Restart command Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans. Steps use checkbox syntax.

**Goal:** `/supernaturalbloodlines edit <targets> restart [tensura|vampirism|supernatural|all]` restarts players so they go through Tensura's race picker and Great Sage's opening again, keeping earned powers sealed until earned again. Also `restart status` and `restart unseal [id|all]`.

**Architecture:** One new part `restart` (config key `restart`, any of vampirism, tensura, werewolves). Pure rules in `core/restart` (`Sealed`, `SealedState`, `UnsealRules`, `Scope`), the saved record in the attachment `restart_sealed` (copy on death, synced to the owner), the offline queue in world `SavedData`. Each system is a small class in `parts/restart/<system>` entered only behind `ModList.isLoaded`. Branch `feature/restart-command`, from main 58345437. Author's calls are recorded as "lead's pick".

**Tech Stack:** NeoForge 1.21.1, Tensura 2.0.1.5 + ManasCore 4.0.0.2 (read through the API), Vampirism 1.10.13 API, Werewolves 2.0.3.4.

**Spec:** owner-approved design of 2026-12-07 (this file's sections below).

## What Tensura's reset does (read from the jar, tested by `TensuraResetGameTests`)

- A new player is one for whom `ReincarnationMenu.checkForFirstLogin(ServerPlayer)` finds an empty race (on PLAYER_JOIN and PLAYER_RESPAWN): it sets `ITensuraPlayer.inResetProgress = 1`, makes the player invulnerable and opens `ReincarnationMenu` (`MenuRegistry.openExtendedMenu`). With a race but `inResetProgress != 0` it opens the menu again. `ReincarnationMenu.clickMenuButton` sets the race (`setRace`) and `inResetProgress = 0`. So **the "race chosen" mark is `inResetProgress == 0`**.
- `ResetScrollItem.resetEverything(ServerPlayer)` (what `/tensura edit <t> reset all` runs) is the whole new-player path: removes truly-unique ownership, forgets every `TensuraSkillInstance`, resets player data, existence (EP, magicule, aura), effects, spirit, stats, advancements, respawn point, race attribute modifiers, sets the race to `tensura:human` (failsafe), then sets `inResetProgress = 1` and opens the menu (or makes a Slime in Rimuru mode); grants the learnable resistances. It only forgets Tensura skills; other ManasCore skills stay.
- Great Sage: its `ReincarnationScene` replaces Tensura's `ReincarnationScreen` on `ScreenEvent.Opening`, so opening the menu is the only trigger (nothing of ours is needed on the client).
- Offline: nothing to open the menu for; the queue applies the restart at login (`PlayerLoggedInEvent`), where `resetEverything` opens the menu itself.

## Design (lead's picks marked)

- **Tensura:** record every learned `TensuraSkillInstance` with mastery >= 0 that we did not grant (no `supernaturalbloodlines:granted` mark): id, whole instance NBT (mastery, toggled, modes, tag), whether the race's own intrinsic list holds it, the acquiring magicule cost as Tensura charges it, race id. Then `resetEverything`. The reset forgets them, so they are unusable; sealing re-learns them (free: `NoMagiculeCost`) with the recorded NBT. Learnable resistances at negative mastery are Tensura's own and are not sealed (lead's pick). Shown on Tensura's own skill screen: **not** (the skills are not held, there is nothing to grey; lead's pick: our hub, skill map, wheel and slots show the lock).
- **Vampirism / Werewolves:** for the current faction, every enabled skill with a point cost: record `<faction id>`, skill id and the current faction level (the level when bought is not derivable; lead's pick), `disableSkill` through the handler, then `leaveFaction(false)`. Unseal: same faction and level >= recorded: `enableSkill(skill, true)` (free).
- **Supernatural:** our species back to human (`DRANK_THE_CURE` through `BloodlineAccess.applyEvent` and `OutcomeExecutor.run`, genes kept), rungs, raceSince, done/claimed/counters/lifetime, SP and `granted` cleared; bought hub skills moved into the sealed list; known rites (the `known` advancement) revoked and sealed; the Rite of Mastery choice removed and sealed.
- **Unseal rules (pure, `UnsealRules.met`):**
  - race-owned Tensura skill (was in the old race's intrinsic list): only when the current race's intrinsic list holds it (so the old race's skills wait for that race, and for the stage that grants them);
  - other Tensura skill with a readable cost: max magicule > cost (Tensura's own learning check); unreadable: max EP >= EP at restart;
  - Vampirism/Werewolves skill: same faction and level >= recorded;
  - hub skill: the race is the player's again (`raceSince`) and its rung >= the rung at restart;
  - rite: its `known` advancement is back (the player is again a kind that knows it);
  - Mastery choice: the chosen Tensura skill is held again.
- **Checks:** on a SET_RACE (own listener, one tick later), on Vampirism level change, on our Supernatural/Bloodline state change, and a 100-tick poll. Nothing every tick.
- **Offline targets:** `RestartQueue` (SavedData, uuid to scope), applied at login. Online targets: at once, and a summary per player.
- **Display:** the attachment is synced to the owner (`RestartSealedPayload`); `SealedView` on the client; a lock on the hub skill rows, skill map nodes, wheel and slots with the tooltip "Sealed: earn it again".
- **Interplay with feature/race-merge** (race pool filter, evolution redirects, SET_RACE listeners, union skill grants with per-player granted-id tracking): this branch edits none of its files and adds its own SET_RACE listener. We never seal what the merge grants: Tensura skills carrying the `granted` mark and `SupernaturalState.granted` / `BloodlineState.layerSkills` are skipped, and `granted` is emptied by the restart so the union grants re-derive from the new race. Unsealing only touches skills the sealed list names, never the granted-id tracking. After the merge: re-run the restart GameTests; the check to make is that a skill both sealed and granted by the new race resolves as granted (it is held, so the entry is dropped and mastery kept at the higher value).

## Global constraints

- Gating: Tensura parts only when Tensura is loaded, Vampirism parts only when Vampirism is loaded (`ModRefsSourceTest` allow lines, `GatingScan`). Permission level 2. No config switch.
- Rules numbers R590+ in `SPECIES-RULES.md` and the wiki `Rules-Reference`; `wiki/Commands.md`; `CHANGELOG.md`.

## Tasks

### Task 1: Pure rules (red first)
- Files: `core/restart/{Sealed,SealedState,Scope,UnsealRules}.java`; test `core/restart/UnsealRulesTest.java`.
- [ ] Write `UnsealRulesTest` (race-owned waits for the race; cost vs max magicule; EP fallback; faction level; rung with raceSince; rite; mastery; codec round trip; `Scope.parse`). Run: fails to compile.
- [ ] Implement. Run `./gradlew test --tests '*UnsealRulesTest'`: pass.

### Task 2: Record, sync, queue, command shell
- Files: `ModAttachments.RESTART_SEALED`, `core/network/RestartSealedPayload` + `ModNetwork`, `parts/restart/{RestartPart,SealedAccess,RestartQueue,RestartCommand,Restart}`; `Part.RESTART`.
- GameTests (no linked mod): `status` and `unseal` commands, queue at login, summary.

### Task 3: Tensura (set `tensura`)
- First `TensuraResetGameTests` records what `resetEverything` does on a mock player (race human, `inResetProgress` 1, skills forgotten, EP reset). Then restart seals, a met requirement unseals with mastery back, sealed skill cannot be used.

### Task 4: Vampirism and Werewolves (sets `vampirism`, `vampirism+werewolves`)
- Faction none, skills sealed (disabled), re-enabled at the recorded level free.

### Task 5: Supernatural
- Species human, rungs/SP at start, hub skills/rites/mastery sealed and unsealed.

### Task 6: Client display, docs, matrix
- `SealedView` + lock on hub, map, wheel, slots; rules R590+, wiki, CHANGELOG, `docs/parts.md`; full `CI=true ./gradlew test --rerun-tasks` and the five GameTest sets.

## Review Focus
- A restart of a player with nothing to seal (fresh player): no sealed entries, no error.
- Restart twice in a row: sealed entries merge (no duplicates, the first record's mastery wins).
- Restart while dead/offline/FakePlayer: queued or applied without a connection.
- A sealed skill the new race grants: held, so the entry is dropped.
- `unseal <id>` of an id that is not sealed: refusal, nothing changed.
