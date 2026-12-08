# Infinity wheel choice (design)

Approved by the owner on 2026-12-06. Branch `feature/infinity-wheel-choice`.

## Why

Players like the look and the features of Infinity Stones' own wheel (mod id `infinity`). Infinity Stones is All Rights Reserved: this design takes ideas and calls only. No code and no art of it is copied; its screen is opened by reflection.

## The setting

A per-player client setting **Wheel** on the hub Settings page, shown only when Infinity Stones is installed (`SettingEntry.needs("infinity")`). It lives in the HUD client file (`supernaturalbloodlines-hud-client.toml`, key `wheel`) and takes effect at once.

| Choice | Our wheel key opens | Stones |
|---|---|---|
| `OURS_WITH_STONES` (default) | our wheel | entries on our wheel (today's behaviour) |
| `OURS_ONLY` | our wheel | plain Tensura skills; Infinity's own wheel key and soul key are given back |
| `INFINITY` | Infinity's `WheelScreen` | in Infinity's wheel; our stone compat does nothing |

It replaces the boolean `infinity_compat_enabled`. The old key stays in the spec only to migrate (below); it is not on the Settings page.

### OURS_ONLY keeps what the old switch did (difference from the brief)

The brief said Infinity's key "stays hidden, as the old switch did when off". It did not: with `infinity_compat_enabled=false` the stones become plain Tensura skills and Infinity's wheel key and soul-control key come back (`StoneRules.wheelKeyCovered`, `CoveredKeyIds`, CHANGELOG W5b: "his wheel key and his own menus work as before"). Lead's pick: `OURS_ONLY` keeps exactly that, because the stones are then plain Tensura skills and Infinity's own wheel is the only place for their menus. Hiding the key there would strand them.

### Migration

On loading the HUD client file: an old `infinity_compat_enabled=false` becomes `wheel=OURS_ONLY`, then the old key is reset to `true` so it migrates once. An old `true` is the default (`OURS_WITH_STONES`). A `wheel` that is already not the default is never overwritten. Pure rule: `WheelChoice.migrated(legacyOn, current)`.

## INFINITY

- **The key stays ours.** Pressing our wheel key (`HudKeys.WHEEL`) opens `com.infinitystones.tensura.client.wheel.WheelScreen` (public no-argument constructor) directly, by reflection, behind `isLoaded("infinity")`. The required-mods scans do not see strings and reflection, so there is no allow line, and the three known lists stay empty. If the class or its key cannot be read (a changed Infinity), one warning is logged and our own wheel opens instead (`InfinityWheel.usable()`).
- **Their own wheel key stays hidden** from Controls, as today. Their soul-control key is given back (the compat that offered soul control on our wheel does nothing in this mode, and a covered key would leave a possessed player no way out).
- **Our powers** are reached through the six HUD action slots. The hub Loadout tab and page show "Your wheel is Infinity's: fill your slots here." in this mode (`supernaturalbloodlines.hub.skills.loadout.infinity_wheel`).
- **Pure rule.** `WheelChoice.opensInfinity(choice, infinityLoaded, screenUsable)` decides which wheel opens; the key press, the key cover and the Loadout notice all read it.

## Spike: hold-to-open (resolved)

Read from the bytecode of `infinity-stones-tensura-1.0.0.jar` (signatures and control flow only):

- The screen's constructor sets `openKeyHeld = true`. Each `tick()` calls `WheelKeys.isPhysicallyDown(Minecraft)` while `openKeyHeld`, and `keyReleased` / `mouseReleased` call `releasedOpenKey()` for a key that matches `WheelKeys.WHEEL`. Both read **their** `KeyMapping` `WheelKeys.WHEEL` (`getKey()`, `matches`).
- `releasedOpenKey()` clears `openKeyHeld`; if the screen was open under 200 ms and nothing was used, it runs the tap (repeat the last power) and closes. Otherwise the screen stays open (click to close: their key pressed again closes it, `keyPressed` -> `beginClose`).
- Their key is hidden (unbound) while our key covers it. Opened from our key with their key unbound, `isPhysicallyDown` is false on the first tick: the screen would count the key as released at once, run the tap, and be click-to-close with a key nobody can press (only Esc closes it).

**Fix (lead's preferred, needs no mixin):** while their screen is open from our key, set their `KeyMapping` key to our wheel key's current key (`KeyMapping.setKey`), so their held check, their release and their click-to-close all read our key; restore their key when the screen is no longer the open screen (polled each client tick). `setKey` does not touch the key map, so our key still reaches only our mapping. Nothing about this is saved.

Not verified in a running client (see "Verification").

## Known limits (INFINITY)

Things on our wheel that no HUD slot can hold (`WheelRules.slotTarget` is `NONE` for Context and Infinity entries; since 2026-12-08, R902, Great Sage's menu, assess, scan, magic sense and thought acceleration are slottable and run on the client, so they are not in this list):

- The **Great Sage voice lines and panic**.
- The **Fear Dimension panel** entry (R901): his own key opens it, and it is given back with the other Infinity keys.
- **Context actions**: arrow type, naming, dodge.
- **Pray** and **soul control** entries of the stones compat.
- Tensura skills with no slot, and Vampirism's vision.

Nothing new is built for them. What we do: while INFINITY is chosen, our wheel screen never opens, so the keys it replaced are **given back** (Great Sage's keys, Vampirism's action wheel and vision keys, Tensura's race-ability key, the Context keys, Infinity's soul-control key). With `hide_covered_keys` on, the player gets those mods' own keys again; nothing is lost that has a key. The Settings row's note says so in one line (`supernaturalbloodlines.hub.settings.note.wheel`).

Other differences to know: our tap-or-hold timing (`wheel_tap_ms`) does not apply (their screen opens on the press and has its own tap); the aim hint and our side panel are ours only.

## Verification

Infinity Stones is not on the test or GameTest classpath (only a developer jar path read by `InfinityJar`, skipped when absent). The INFINITY path is verified by compile, by unit tests of the pure rules, and by a jar-shape test against the real jar when it is present. What needs an in-game check is listed in the final report.
