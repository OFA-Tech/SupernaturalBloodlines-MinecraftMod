# show_accurate_skills Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans. Steps use checkbox syntax.

**Goal:** a server switch `show_accurate_skills` (default OFF) that locks the Vampirism and Werewolves skills and actions the shows do not have.

**Architecture:** one JSON list (`data/supernaturalbloodlines/show_accurate/locks.json`: skill ids and action ids) read by a pure `core/skillmap/ShowLocks`; a pure `ParentSkip` rule lets a child of only-locked parents be bought; one Vampirism-linked class (`ShowAccurateSkills`) applies both to the server's unlock route, `SkillUnlockMixin`, the hybrid vampire side and the map's status; `ShowAccurateSync` suspends and restores owned locked skills and ends locked actions; `FactionActions`/`ClientActions` hide locked actions; a `ActionActivatedEvent` listener blocks Vampirism's own key.

**Tech Stack:** NeoForge 1.21.1, Vampirism 1.10.13 and Werewolves 2.0.3.4 APIs, JUnit, NeoForge GameTest.

**Spec:** `docs/superpowers/specs/2026-12-07-show-accurate-skills-audit.md` (table, enforcement notes, prerequisite chain) and the owner's design of 2026-12-07 (below).

## Global Constraints

- Default OFF; server config `show_accurate_skills` with an Admin row (client copy, needs Vampirism) and a translated config name (`ConfigScreenNamesTest`).
- Locked, owner list: vampire level `vampirism:bat` ACTION only (fledgling stays: it also gives infect), summon_bats, teleport, vampire_invisibility, freeze, dark_blood_projectile, hissing, vampire_disguise, half_invulnerable, sword_finisher, sunscreen, less_sundamage; the whole vampire lord tree; hunter_disguise, crucifix_wielder, enhanced_blessing, ultimate_crucifix; the whole hunter lord tree; werewolves howling, wolf_pack, the whole werewolf lord tree. NOT locked: garlic_diffuser, purified_garlic, garlic_diffuser_improved, blood_vision_garlic, stun_bite, fear, every KEEP.
- A locked node is shown with a lock badge and "Locked: Show accurate skills"; the server refuses it through the same route; never around Vampirism's or Werewolves' rules.
- A locked node does not block its children (only locked ancestors missing: buyable; points and either-or still checked).
- Owned locked skills: disabled through the mod's `disableSkill` (points come back by Vampirism's own sum), remembered per player, restored free when the switch goes off, kept through relog, restart and death. Running locked actions end.
- Locked actions: not on our wheel, not in the six slots, toggle refused, Vampirism's key blocked (`ActionActivatedEvent`). The hybrid vampire side (R524) obeys the same.
- Rules R560-R565 (the other builder holds R549-R559).

## Review Focus

- A locked skill owned by a hybrid's VampirePlayer handler (not the current faction's) is suspended and restored too.
- Switch ON then OFF in one second, relog with the list saved, death (the list is copied).
- `vampirism:lord_speed` and two more skills sit in three trees (three handlers): the saved list names the faction.
- A child whose parent node is an either-or pair of which only one is locked is NOT skippable.
- Infect stays usable when `bat` is locked (fledgling remains owned and enabled).

## Tasks

### Task 1: the list, the skip rule, the config (pure + config)
- Create `core/skillmap/ShowLocks.java` (`parse(String json)`, `current()`, `skill(String)`, `action(String)`), `core/skillmap/ParentSkip.java` (`adjust(...)`), `LockReason.SHOW_LOCKED`, `NodeLook.withLock()`; `src/main/resources/data/supernaturalbloodlines/show_accurate/locks.json`; `SupernaturalConfig.showAccurateSkills()`; Admin row; lang; `TweakSync.Payload(altarDisabled, skillMapPreviews, showAccurateSkills)`; `LadderNet.PROTOCOL` "29".
- Tests: `ShowLocksTest` (owner list exact, every NOT-locked id absent, bat only as action), `ParentSkipTest`, `NodeLookTest`, `ConfigScreenNamesTest`, `AdminEntriesTest`, `SnapshotIdsWireTest`.
- [ ] write the tests, see them fail, implement, see them pass, commit.

### Task 2: purchase refusal and parent skip (server + mixin + map status)
- `parts/supernatural/showaccurate/ShowAccurateSkills.java` (Vampirism-linked): `refusal(level, handler, skill)`; used by `ModSkillService.unlockSkill`, `VampireSide.unlock`, `SkillUnlockMixin`, `ForeignSource` (status). `ForeignShapes` moves to `parts/supernatural/skillmap/` (public) so the server reads the shape too.
- GameTests (`ShowAccurateGameTests`, vampirism; `ShowAccurateWolvesGameTests`, vampirism+werewolves): locked buy refused ON / allowed OFF; child of a locked parent buyable ON, refused OFF; points and either-or still checked.

### Task 3: owned skills suspended and restored
- `ShowAccurateSync` + attachment `show_suspended` (list of `faction=skill`, copy on death); tick every 20 ticks and at login.
- GameTests: ON suspends + refunds, OFF restores free, save/load of the player keeps the list.

### Task 4: actions
- `FactionActions.unlocked/unlockedIds`, `VampireSideActions.unlockedIds`, `ClientActions.entries/unlocked`, `ActionActivatedEvent` listener, end running locked actions.
- GameTests: locked action not in `unlockedIds` and not on the wheel list, slot freed, toggle refused, Vampirism's own `toggleAction` refused, infect still usable with bat locked, hybrid side.

### Task 5: docs
- R560-R565 in SPECIES-RULES, wiki Rules-Reference, `docs/parts/supernatural.md`, CHANGELOG (protocol 28 -> 29), allow-list entries.
