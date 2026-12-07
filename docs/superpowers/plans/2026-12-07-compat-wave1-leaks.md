# Compat wave 1, part B: hidden-state leaks (Xaero, Ping Wheel, Jade Addons, Chat Heads / SkinRestorer / Essential) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans. Steps use checkbox (`- [ ]`) syntax.

**Goal:** the other mods of the owner's pack (survey items I12, I19, I24; I18 is culling, not hiding, so it is skipped) never show what the mod hides: who is under a creature form or a mimic, where an invisible or cloaked player is.

**Architecture:** one pure rule, `SeenAs` (vanilla types only), says how a bystander sees a player: `SHOWN`, `CREATURE` (drawn as a creature copy or a body of ours), `INVISIBLE` (invisible to the viewer, no creature stands in), `CLOAKED` (Rite of Cloaking running). `SeenClient` (client) feeds it from what the client already knows (the creature copy, the body, the invisible flag, the cloak time). Each compat is a thin optional adapter that asks only `SeenAs`. Every adapter is behind `isLoaded(modid)`; none is a part, none has a config key.

**Spec:** `docs/superpowers/specs/2026-12-07-modpack-compat-survey.md` I12, I19, I24; secrecy rules: `JadeShare.KEYS`, `CompatSecrecyScanTest`.

## Global Constraints

- Optional: `compileOnly` only (no `localRuntime`, so no new GameTest set and no `keepOnly` id); nothing loads without its mod.
- API / events / config / reflection only; no mod code or asset copied; All Rights Reserved mods (Xaero, Jade Addons) are reached by name through reflection, never linked (as Better Combat).
- No new mixin.
- A creature-form player, a mimic and an invisible player show on no radar, tooltip or ping label as who they are. Fail closed: if a hook cannot be applied, the leak is closed (hidden), not left open.

## Lead's picks

1. **Xaero radar can only show or hide a player** (no API gives it another icon): it **hides** a player who is `CREATURE`, `INVISIBLE` or `CLOAKED`, even when the user turned off Xaero's own "hide invisible". It does it after Xaero's own per-tick update (`RadarSession` lists), by name through reflection. The creature itself is not drawn on the radar.
2. **The cloak is synced** (`CLOAK_UNTIL`, a long, to the clients that track the player) so the radar can hide a cloaked player; the owner asked for the cloaking rite to hide there too. The rite's other effects are unchanged.
3. **Jade: one ray-trace callback** hides the whole tooltip for a `CREATURE` or `INVISIBLE` player. It runs before every provider, so Jade's own name and health lines, Jade Addons and any other addon are covered at once. A creature copy has no server twin Jade could read, so "show the form's name" is not offered.
4. **Jade Addons 6.1.2** has no provider for our entities or for players (Create, ComputerCraft, EnderIO, Lootr, Oritech blocks and the target-modifier data only): checked in the jar; documented, and held by the callback above.
5. **Ping Wheel** (MIT, compile against it): a ping whose author is `CREATURE`, `INVISIBLE` or `CLOAKED` is re-made anonymous (no name, no head); a ping that follows an `INVISIBLE` entity is cut loose from it (it stays where it was made). If a ping cannot be re-made it is removed.
6. **Chat Heads, SkinRestorer, Essential: known leaks, no hook.** None exposes an API or event for the head or name (Chat Heads is mixins and config only, Essential is closed). Our looks never change a skin or a name, so there is nothing to show instead; the name is in the chat line itself, as in vanilla. Documented.

## File Structure

- Create `shared/compat/SeenAs.java` (pure) and `RadarPrune.java` (pure list pruning), tests in `src/test/.../shared/compat/`.
- Create `client/SeenClient.java`: `SeenAs of(Player viewer, Player target)`.
- Create `compat/xaero/XaeroRadarCompat.java`, `compat/jade/HideHiddenPlayers.java`, `compat/pingwheel/PingWheelCompat.java`.
- Modify `core/attachment/ModAttachments.java` (`CLOAK_UNTIL` synced), `compat/jade/SbJadePlugin.java`, `build.gradle`/`gradle.properties` (Ping Wheel), `GatingScan.java` + `mod-refs-allow.txt`, `CompatSecrecyScanTest.java`.
- Docs: `docs/compat/hidden-state.md`, `docs/dependencies.md`, rules R640 to R645, `CHANGELOG.md`.

### Task 1: `SeenAs` and `SeenClient`
- [ ] Tests (`SeenAsTest`): self is `SHOWN`; a creature copy is `CREATURE` even when invisible (Tensura spiritual form); invisible with no copy is `INVISIBLE`; cloaked alone is `CLOAKED`; cloaked and creature is `CREATURE`; `onRadar` true only for `SHOWN`; `jadeTooltip` false for `CREATURE`/`INVISIBLE`; `pingAuthorNamed` false for `CREATURE`/`INVISIBLE`/`CLOAKED`; `pingFollows` false only for `INVISIBLE`.
- [ ] Run, see it fail (class missing). Implement. Run, see it pass.
- [ ] `CLOAK_UNTIL` gets `.sync(ByteBufCodecs.VAR_LONG)`; a test holds that it is synced.

### Task 2: Xaero radar (`XaeroRadarCompat`)
- [ ] Tests: `RadarPruneTest` (removes what the predicate hides from every list, keeps order, counts, ignores non-players, survives an immutable list by reporting failure); a reflection test against stand-in classes with Xaero's names (`BuiltInHudModules.MINIMAP.getCurrentSession().getRadarSession().getState().getRadarLists()` then `RadarList.getEntities()`).
- [ ] Implement behind `isLoaded("xaerominimap")`, `ClientTickEvent.Post`; any reflection failure: one warning, and the radar is left to Xaero (known leak, logged).

### Task 3: Jade (`HideHiddenPlayers`)
- [ ] Tests: `CompatSecrecyScanTest` extended to `compat/xaero`, `compat/pingwheel` and the new Jade file: they name no hidden state and no raw client state (they go through `SeenClient`); `JadeShare`-free file writes no tag.
- [ ] Register `addRayTraceCallback` in `SbJadePlugin.registerClient`; the callback returns `null` for an `EntityAccessor` of a hidden player.

### Task 4: Ping Wheel (`PingWheelCompat`)
- [ ] Tests: the pure decisions in `SeenAsTest`; `PingWheelRulesTest` for the choice table (keep, anonymise, cut loose).
- [ ] Implement behind `isLoaded("pingwheel")`, client tick, over `PingManager.PING_REPO`.

### Task 5: Known leaks and docs
- [ ] `docs/compat/hidden-state.md` (what each mod shows, what is done, what is left), `docs/dependencies.md`, rules, CHANGELOG, `mod-refs-allow.txt`.

## Review Focus

- A player with a creature copy, one invisible by the Vampirism action (`setInvisible(true)`), one cloaked: each must be off the radar and out of Jade and ping labels.
- The player's own radar marker, own tooltip, own pings are never touched.
- A mod that changed its internals: the compat turns itself off with one warning, never crashes the client.
- Without the mod, no class of it loads (the allow-list and `ModRefsSourceTest` hold it).
- Not seen in a client: every on-screen result.
