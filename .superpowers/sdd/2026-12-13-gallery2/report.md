# Gallery rework, round 2 (2026-12-13)

Worktree `cg-gallery2`, branch `feature/cg-gallery2`. Round 1 (icons, star badge) was accepted. The design note `docs/superpowers/specs/2026-12-13-gallery-types-colours-design.md` is rewritten for round 2. No drake files were touched.

## Results

1. **Eye tiles are types only.**
   - Types are now found by pixel structure: a 95 % alpha mask match; a colour layout within 6 % of a palette swap, or Spearman luminance rank 0.85 or higher on painted textures; and a pose family within 5° / 5 px.
   - The eye tiles are now Round, Extra, Coloured iris, Lined, Solid, Slit, Odd, Witch, Ringed witch, the drake's two and the draconic Slit/Solid. "Gold eyes", "Bright gold", "Pale eyes" and "Lined gold" are now swatches of their type.
   - Every eye type has an Iris row and a Sclera row: the type's colours, the slot palette, and Custom.
   - A test fails if any eye or wing tile is named after a colour.
2. **Wings are one tile per shape.** Bat wings (violet bat, dragon, red bat and dusk merged), Swept bat, Raised bat, Folded bat, Small, Leather, Small bat. The pose families stay separate types.
   - Defaults are unchanged: swatches store the old ids, and the migration test checks that every old id draws the same colours.
   - The same tolerance pass ran on Horns, Tail, Ears, Marks, Claws and the other slots. Only Marks and Lower merged.
3. **Custom colour.**
   - Hue, saturation and brightness bars for iris, sclera, hair and every piece's colour row. On painted pieces the colour is drawn over the grey ramp, so the shading stays.
   - Protocol 12: `SlotChoice` carries `sclera`, and FlareSync was added.
   - The server keeps only a palette index or a `0x1000000|rgb` custom value, and keeps a sclera only in Eyes.
4. **The hybrid shot showed the draconic body.** The scene was wrong, not the draw:
   - The round-1 shots ran after a scene that picked the Dragonewt's draconic body in the human form's Body slot. That is a real choice the game allows.
   - The real shots now run after the plain hybrid scene. The draconic views are shot separately.
   - The header now says which body is worn ("Draconic form").
5. **One red and one yellow eye on the draconic head.** The red "eye" was a nostril, painted in the mouth's dark red just under the brow.
   - Fixed: the nostrils are now dark scale and moved lower, re-exported from the spec (`rf_offline --check` is clean).
   - `DraconicHeadTest` was red before the fix and green after.
6. **Werewolf-like eyes, using the owner's corrected rule.**
   - **Calm:** werewolf-likes pick their eyes freely. Their Iris row always starts with "Rank", which is the default, so nobody's look changes.
   - **Angry, in a beast form, or flaring:** the iris takes the rank colour and glows. Hybrid kinds also get a dark sclera.
   - Werewolves' human form counts as calm, not transformed.
   - A calm hybrid that picks an eye type wears that type, and the race default stays as before.
7. **Vamp-out / supernatural flare.** One hook covers our action dispatch (wheel, slots, pack powers, Alpha Roar, witch spells, the bite) plus Vampirism's action event, which also catches Werewolves' own keys. Every feeding sip, and any hit dealt or taken, also flares.
   - Each trigger holds the flare for 5 s.
   - **Hunger:** blood at 6 of 20 or less, on both Vampirism's blood bar (vampires) and the hybrid blood bar. 6 is the line below which a player can no longer sprint.
   - The flag is sent only when it changes.
   - What the flare does by kind: a pure werewolf gets the rank iris and glow; a hybrid kind gets the dark sclera, rank iris and glow; a pure vampire keeps its own iris and glows.

## Tile counts, catalog-wide (before → after)

| Slot | Before | After |
|---|---|---|
| Eyes | 48 | 25 |
| Wings | 43 | 39 |
| Hair | 8 | 1 + swatches + Custom |
| Body | 66 | 61 |
| Lower | 17 | 14 |
| Marks | 57 | 55 |

Unchanged (shapes differ beyond the tolerance): Horns 29, Head 29, Ears 20, Mouth 12, Skin 43, Tail 19, Aura 25, Claws 25, Spines 4.

Hybrid True Dragonewt, as offered:

| Slot | Before | After |
|---|---|---|
| Eyes | 9 race + 6 vampire | 6 types + None |
| Wings | — | 7 shapes + None |
| Hair | 8 | 1 |

## Verification

- **Unit tests:** 5360 tests, 0 failures, 0 errors, 4 skipped. The XML is from 16:21:37; the last code commit was at 16:18:43.
- **GameTests:** all 3858 required passed. They include `FlareGameTests` (a pure werewolf's action flares then calms, a hybrid's Werewolves action, a hungry hybrid, a hit, a human never flares) and the tribrid spell flare in `WitchLineGameTests`.
- **Build:** successful.
- **Unit test coverage:** `EyeMoodTest` and `EyeLightTest` cover every state for every kind (calm custom, angry, transformed, flaring, hungry hybrid, calm restore). `SlotChoiceCustomTest` covers the wire, the save, old saves and server validation. `ColourGroupsTest` covers groups from the art and the migration of every old id.
- **Shots:** `docs/superpowers/specs/2026-12-13-gallery2-shots/round2/` holds 112 shots, plus `g2r2_sheet_gallery_s2/s4.png`, `g2r2_sheet_eyes_moods.png` and `g2r2_eyes_moods_zoom.png`. I read every sheet.
- **Figma:** frames 143:2, 146:2 and 148:2 now have the round-2 hybrid Eyes shot. I read back the screenshot of 146:2.

## Concerns

- **The pure werewolf's calm custom eyes do not show in the dev shot.** The client mood is right (the log reads teal iris, pink sclera) and the mask is built, but the werewolf scene still shows the skin's gold eyes, pixel-identical with and without the pick. I did not find what covers it: it is not Werewolves' face overlay or the hat layer, as far as I tested. The hybrid and the vampire show their picks. Check this in game before release.
- **At Tensura GUI scale 4** the slot pane now clips the colour rows and bars at the footer instead of overlapping Apply and Save. The pane does not scroll, so at that scale the Sclera row and the bars below it are cut off.
- **The Figma readback of 146:2** may show the image from before the Rank swatch change (the green swatch is selected in it). The upload succeeded with a new hash, so it is possibly a render cache.
- **The flare also fires on any hit dealt or taken**, PvE included. The 5 s hold and the 6/20 hunger line are my picks.
- **Groups still cross characters.** Milim's blue eyes are in Souka's Round group, and tear lines share a group with Milim's streaks. The type names are generic.
- **Shared files touched:** GalleryParts, GalleryState, GalleryModel, SlotIcons, EyeLight, EyeMood (new), VampireHead, WolfEyes, PiecesLayer, EyeColorClient, HubScreen (`within`), TensuraGalleryPage, ActionService, BiteService, WitchCasting, AppearanceNet (protocol 12), en_us.json, CHANGELOG, `colour_groups.json`, and the dnewt_draconic art.
