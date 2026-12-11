# Cosmetic gallery, stage 1: what was checked (2026-12-11)

## Screenshots

Taken with `runClient` and the dev screenshot driver (`DevShots`, page `appearance`, demo player: a True Dragon in Human Form with pieces; HUMAN tab and the first slot selected). Files in `run/screenshots/devshots/` (not committed):

| File | Theme | GUI scale |
| --- | --- | --- |
| `grimoire-appearance-s2.png`, `grimoire-appearance-s4.png` | Grimoire | 2, 4 |
| `blood_moon-appearance-s2.png`, `blood_moon-appearance-s4.png` | Blood Moon | 2, 4 |
| `tensura-appearance-s2.png`, `tensura-appearance-s4.png` | Tensura | 2, 4 |

What they show: all three themes render the gallery route (back button, title, form tabs, preview, slot list, variant tiles, palette, fit steppers, saved-look selector). Grimoire's left page scrolls to show the slot list and its right page scrolls to the save/apply buttons. At scale 4 (480x270 GUI) the slot list is below the fold and the hub scroll bar takes it; at scale 2 most of it fits. Blood Moon's stray Path card behind the side column and an overlong preview were fixed in task 6. Not compared pixel by pixel with the Figma frames. The preview shows the real player; the dev stand-in only supplies tabs and pieces, so hovered pieces the dev player's race does not have are not visible in the shots.

## Manas Cosmetics (CurseForge `manas-cosmetics`)

Run: `manas_cosmetics-neoforge-client-1.0.7.jar` (public CDN, no login) put in `run/mods` next to the dev run's Architectury 13.0.11 and GeckoLib; `runClient` booted into the test world and opened the gallery page.

- Result: both mods load together. Manas logs "Common init complete (version=1.0.7, distribution=client)" and "Client init complete"; no error from either mod or from the mixins. One warning from Manas: its `WalkAnimationState` reflection ("positionOld") fails in the dev environment, so its walk animation sync is off there (it is not our code and does not touch our slots). The mixin refmap warning is the usual dev-environment one.
- Not seen: whether a Manas head cosmetic and our horns overlap on screen. The jar ships no cosmetic content (wings, hats, auras and pets come from the server's wardrobe and ownership files, "server-authoritative"), and a headless driver cannot equip one. So there is no evidence of a clash and the `yieldManas` option was **not added** (no code).
- The jar and everything the run wrote were removed afterwards; `run/mods` is empty again and the repo is unchanged.

## Still to check in game (owner)

1. Picking tiles in every slot and seeing the player change; "None" and "race default" in both forms.
2. Hover preview on the large model (and that it clears on leaving the tile and on closing the page).
3. Fit: up, forward and size steppers move/scale the piece; another player sees it.
4. Hide armour under a piece: helmet, chestplate, leggings per slot.
5. Ten saved looks: save into a slot, apply, apply an old look from before this version.
6. An existing player (old `appearance_hidden` / `appearance_shown` data, no choices) looks exactly as before, in both forms.
7. With Manas Cosmetics installed and one head cosmetic equipped on a horned race: does it overlap our horns? If so, the per-slot "leave this slot to Manas Cosmetics" option is the next step.
8. Server and every player on the same jar (appearance protocol 4).
