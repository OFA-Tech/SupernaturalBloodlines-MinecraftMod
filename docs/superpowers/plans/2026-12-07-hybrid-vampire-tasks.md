# Hybrid vampire tasks Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans. Steps use checkbox (`- [ ]`) syntax.

**Goal:** A hybrid, Original hybrid or tribrid (Werewolves faction, R2) can take Vampirism's VAMPIRE tasks at a vampire task master, complete them, and each new kind of vampire task completed pays extra points into its vampire skill pool (R521). Owner decision, option B, 2026-12-07.

**Architecture:** Vampirism keeps one `TaskManager` per faction player (`IFactionPlayer.getTaskManager()`, API) and every entry point uses the player's *current* faction player. Nothing is swapped. We use the `VampirePlayer`'s manager through its API (`hasAvailableTasks`, `openTaskMasterScreen`, `completeTask`, `acceptTask`, `abortTask`, `wasTaskCompleted`). Two small hooks where there is no API: the packet route and the unlock filter.

**Tech Stack:** NeoForge 1.21.1 events, Mixin (`require = 0`, applied only with Vampirism and the supernatural part), Vampirism API.

## How Vampirism gates tasks (read from the 1.10.13 jar)

| Gate | Where | Effect on a hybrid (current faction = Werewolves) |
|---|---|---|
| Who may talk to the vampire task master | `VampireTaskMasterEntity.mobInteract`: `Helper.isVampire(player)` (current faction) | refused (PASS) |
| Whose manager lists tasks | `IDefaultTaskMasterEntity.processInteraction`: `FactionPlayerHandler.getCurrentFactionPlayer(..).getTaskManager()` | the Werewolves manager, which has no vampire task |
| Which tasks a manager offers | `TaskManager.matchesFaction` (`has_faction/vampire` tag vs the manager's faction) then `isTaskUnlocked` (every `TaskUnlocker`: `LvlUnlocker` uses `getLevel()`, 0 outside the current faction; `LordLvlUnlocker`; `ParentUnlocker`) | none from the vampires |
| Where a button press lands | `ServerPayloadHandler.handleTaskActionPacket` (`ServerboundTaskActionPacket(task, entityId, action)`), current faction player's manager | the Werewolves manager, which has no wrapper for the board: NPE |
| Rewards | `TaskManager.applyRewards` -> `ITaskRewardInstance.applyReward(factionPlayer)`: items, `lord_level`, `refinement`; **no task gives skill points** | n/a |

## Decisions (lead's picks)

- **Opening:** a `PlayerInteractEvent.EntityInteract` listener (no mixin) for an eligible hybrid on `vampirism:task_master_vampire`: opens Vampirism's own `TaskBoardMenu` (made through the registered menu type `vampirism:task_master`) and calls `VampirePlayer.getTaskManager().openTaskMasterScreen(entity)`. Remembered per player (`board`), so the route knows the board is a vampire board.
- **Route (hook 1):** `VampireTaskActionMixin`, one head injection on `ServerPayloadHandler.handleTaskActionPacket`: while an eligible hybrid has a vampire board open, the action goes to the `VampirePlayer` manager through the API; every other packet is Vampirism's.
- **Filter (hook 2):** `VampireTaskFilterMixin`, head injections on both `TaskManager.isTaskUnlocked` overloads: for an eligible hybrid's `VampirePlayer` a task whose requirement needs vampire-only state is locked. Hidden requirement ids (`VampireTaskRules.HIDDEN_REQUIREMENTS`): `vampirism:infected_creatures` (our hybrid cannot use the `infect` action, R524), `vampirism:capture_village`, `vampirism:win_village_capture` (a totem is taken for the player's own faction). Level and lord-level tasks stay locked by their own unlockers (a hybrid's vampire level is 0): no change to Vampirism's level rules.
- **Conversion (R601):** **1 vampire skill point for each different vampire-faction task (`has_faction/vampire`) the hybrid has completed** (first completion only; a repeat gives items, no points: no farming; at most the number of reachable vampire tasks). Counted from the `VampirePlayer` manager's own saved completed set (`wasTaskCompleted`) after every routed completion and in the once-a-second upkeep (`VampireSide.sync`), kept in the synced, saved attachment `vampire_task_points` (the client's skill screen needs the number: the manager is server-only). The pool is `R521 copy + vampire_task_points`. Items are given by Vampirism as always. Neutral tasks (no faction tag) give items only.
- **Not done (lead's pick):** no hub entry (Vampirism's own task masters only; the hub has no task list of Vampirism); the inventory task tab still lists the current faction's tasks (a hybrid completes vampire tasks at the board); the board is drawn in the Werewolves colour (the menu reads the current faction player).

## Files

- Create `core/supernatural/VampireTaskRules.java` (pure) + test `VampireTaskRulesTest`.
- Create `parts/supernatural/vampireside/VampireTasks.java` (Vampirism-linked): listener, route, recount, filter predicate.
- Create `mixin/supernatural/VampireTaskActionMixin.java`, `VampireTaskFilterMixin.java`; edit `SupernaturalMixinPlugin`, `supernaturalbloodlines.supernatural.mixins.json`.
- Edit `core/attachment/ModAttachments.java` (`VAMPIRE_TASK_POINTS`), `VampireSide.java` (pool, sync), `SupernaturalPart.java` (register, GameTests).
- Create `parts/supernatural/gametest/VampireTaskGameTests.java`; allow-list lines in `mod-refs-allow.txt`.
- Docs: `SPECIES-RULES.md` (R600-R605), `wiki/Rules-Reference.md`, `docs/parts/supernatural.md`, `CHANGELOG.md`.

## Review Focus

- A plain werewolf next to the vampire task master: still refused, no board.
- A real vampire: same lists as before (infect tasks still offered), its packets untouched.
- A hybrid who is not at a vampire board sends a task packet: Vampirism's own route.
- A hybrid completes the same vampire task twice: points once.
- Save and load: points and the completed set survive; a client with no manager still shows the points.

## Tasks

### Task 1: pure rules
- [ ] Write `VampireTaskRulesTest` (`hiddenRequirement`, `points`, `routes`); watch it fail (class missing).
- [ ] Implement `VampireTaskRules`: `HIDDEN_REQUIREMENTS`, `hidden(Collection<String>)`, `points(int distinctCompleted)`, `routes(boolean eligible, boolean vampireBoardOpen)`.
- [ ] Run `./gradlew test --tests '*VampireTaskRulesTest'`; commit.

### Task 2: GameTests first (fail), then the wiring
- [ ] Write `VampireTaskGameTests`: hybrid sees and opens a vampire list; hybrid completes `v_kill1` through the real packet: +1 point, once; a repeat adds none; save/load; plain werewolf refused; real vampire unchanged; infect tasks hidden from the hybrid only.
- [ ] Run the vampirism+werewolves set; watch them fail for the missing feature.
- [ ] Implement attachment, `VampireTasks`, both mixins, plugin flags, pool, registration; run the set to green.

### Task 3: verify and document
- [ ] Rules, docs, changelog, wiki; `CI=true ./gradlew test --rerun-tasks`; the four GameTest sets (all, vampirism, vampirism+werewolves, none); commit.
