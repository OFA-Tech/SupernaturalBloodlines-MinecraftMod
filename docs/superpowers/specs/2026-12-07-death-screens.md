# Death screens: which dying state each kind gets (R740 to R743)

Owner, 2026-12-07: check that we use Vampirism's resurrection screen (DBNO, "down but not out") correctly for the vampire, ghoul, hybrid, tribrid and the rest, even when `/kill` runs. Branch `fix/dbno-screen`. Read from Vampirism 1.21-1.10.13 (decompiled in a temp folder) and the code; the results below are pinned by `DeathScreenGameTests`. Not checked in a client.

## How Vampirism decides

- `ModPlayerEventHandler.onLivingDeathFirst` (LivingDeathEvent, HIGHEST) calls `VampirePlayer.onDeadlyHit(source)`; true cancels the death.
- `onDeadlyHit` is true only for a player in the **vampire faction at level 1 or more**, without the `NEONATAL` effect, when `Helper.canKillVampires(source)` is false. That is false only for a source in `vampirism:vampire_immortal` (player and mob attacks, drown, on_fire, fall, magic, wither, explosions, arrows, thrown, freeze, `vampire_on_fire` and more) that is **not** from a hunter mob or a stake, and not in `#bypasses_invulnerability`. Everything else kills: the sun (`vampirism:sun_damage`), `in_fire`, lava, `vampire_in_fire`, the void, **`generic_kill` (`/kill`)**, starvation.
- State: health 0.5, forced sleeping pose, a timer (`dbno_duration`), the client opens the screen. **Give up** (`giveUpDBNO`) deals 10000 of `vampirism:dbno`. **Resurrect** (`tryResurrect`, at timer 0) heals and gives Neonatal. Logging out while down kills.
- The werewolf faction has no such state.

## The table (after this change)

D = Vampirism's state (its screen). O = our `Downed` (our copy of the screen, Give up / wait, 600 ticks, up at half health). X = dies. "kill()" is any plain `kill()` call (the mod's own final kills).

| Kind | Faction | Mob blow | `/kill` command | `/kill` again | `kill()` | Void | Sun | Lava | White oak | Line death | Give up | Heart-rip |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Vampire (plain) | vampire | D | D | X | X | X | X | X | D (X from a Vampirism stake or a hunter mob: Vampirism's rule) | X | X, final | X |
| Heretic, Augustine | vampire | D | D | X | X | X | X | X | as vampire | X | X, final | X |
| Ghoul | vampire L1 | D, turning starts (R20c) | D, turning starts | X | X | X | X | X | as vampire | X | X, final, turning ends | X |
| Original | vampire | D | D | X | X | X | O | O | X (line death) | X | X, final | never killed |
| Original hybrid | werewolf | O | O | X | X | X | O | O | X (line death) | X | X, final | never killed |
| Hybrid, tribrid | werewolf | O | O | X | X | X | O | O | O (ordinary blow) | X | X, final | X |
| Neonatal vampire (no Original) | vampire | X (Vampirism refuses) | X | | X | X | X | X | | X | | X |
| Mortal, hunter, witch | none | X | X | | X | X | X | X | X | X | | X |
| Snapped (Neck Snap, R214) | any vampiric kind | O mode SNAPPED, no blow gets through but the final ones | second `/kill` finishes | | | | | | | | none (no Give up) | |

Never two states at once: the loop in `DeathScreenGameTests` asserts for every kind that exactly one of "Vampirism's state" and "our state" is set.

Other causes:
- **Vervain, Resurrection Ring, Elixir:** not death causes themselves. The Ring saves a human only (not a vampire or werewolf, R622); the Elixir saves anyone from an ordinary death but never from `/kill`'s second blow, a line death, a Give up, a white oak end of an Original, the void or an unstable transition (R168). Both are NORMAL priority and do not see a death another listener cancelled, so a blow that goes into a dying state costs neither.
- **Final death (`FinalDeath`):** Give up (ours), a heart-rip, a pack duel's end, and now Vampirism's Give up (R742).
- **Neck Snap:** an Original-style protected state; unchanged.

## What was wrong (before)

1. **Vampirism's Give up was not final.** `vampirism:dbno` is not in `#bypasses_invulnerability`, so (a) the Elixir (any kind) could take the death back, and (b) for an **Original** the Original rules caught it as an ordinary lethal blow and started our `Downed`: pressing Give up on Vampirism's screen produced a second screen, nobody died. (R742)
2. **Hybrid and tribrid had no dying state at all**; only the Original hybrid had `Downed`. They died on the first lethal blow. (R741)
3. **`/kill` always killed**, so testing a death with `/kill` never showed the screen for anyone. (R743)
4. Line death on an Original (or any kind with `Downed`) went down first and relied on a second `kill()` call to finish; it is now in the final set. (R741)

## Lead's picks

- Hybrid and tribrid get our `Downed` (same screen as the Original hybrid); the screen is the same Give up / wait UX as Vampirism's, not Vampirism's own (the werewolf faction cannot enter it, `onDeadlyHit` needs vampire level 1).
- White oak is final only for an Original and an Original hybrid (the show's rule); a plain hybrid takes it as an ordinary blow.
- `/kill` (the command, detected through `CommandEvent`, only as the typed root command) is a first blow; a second finishes. `kill()` calls stay final because the mod's own final deaths (venom, line death, failed transition, alpha bite) use them. A config switch was not added (a second `/kill` is the way to kill for sure).
- A Neonatal plain vampire has no state (Vampirism's choice, kept).
- A plain vampire in the sun or lava dies, as before: Vampirism does not catch it and no rule of ours asked for it.
- The Ghoul keeps Vampirism's state and the R20c turning lines; our 30 s `Downed` is for a mortal with vampire blood only.

## Not checked

In a real client: the screen's look and the Give up click (GameTests call `giveUpDBNO` and `Downed.giveUp`). A `kill` run through `execute`, and `/kill @r`.
