# Gallery rework: icons, star badge, rank eyes, types and colours (2026-12-13)

Worktree `cg-gallery2`, branch `feature/cg-gallery2`, from b1834d7bb. I touched no drake files. The design note is `docs/superpowers/specs/2026-12-13-gallery-types-colours-design.md`.

## Results

1. **Coloured tab icons. Done.** Each slot icon has its own colour: ivory horns, red wings, an eye with a blue iris, brown hair, a gold head with red gems, and so on. Each colour is drawn as a ramp: a dark outline, the colour itself and a lighter highlight, plus an accent for the iris, gems and teeth.
   - The chosen slot sits on its chip with an accent bar under it.
   - A locked slot uses the same ramp in a faded grey (alpha 0x66).
   - Tests check the colours, that every icon reads on both light and dark pages (outline luma under 80, body over 70), and that locked icons are pure grey and faded.
2. **The star is a badge. Done.** It is a 7×7 gold star with a dark edge in the tile's top-right corner, and its tooltip says "Starred". Tile names leave the star out, wrap to 2 lines and end in "…" when cut, and the full name is in the tooltip. The Vampirism tiles lost their inline star too.
3. **Werewolf-likes. Done.** Werewolves, hybrids, Original hybrids and tribrids now always show their rank colour in every form:
   - `EyeLight.decide` returns RANK for any werewolf-like.
   - `EyeLight.style` gives IRIS_DARK for any hybrid kind.
   - Their Eyes slot drops the Vampirism eye tile and its pickers, the Own/Dark row, all colour swatches, and every eye face mark (tiles, the starred default and the race tile).
   - The world draw skips eye face marks on werewolf-likes.
   - **What stays:** extra_eyes and eye_stalk, the draconic and drake eye shapes (in their own colours), the fangs, and the Glow / Rank glow box, plus the note "Your eyes always show your rank's colour…".
4. **Types and colours. Done, with no wire change.**
   - `ColourVariantScan` finds the colour groups from the art. Two pieces are the same type when they have the same flags, the same geometry or face-mask kind and the same alpha, and one's colours are a one-to-one palette swap of the other's. Pixels are compared through `part_ramps`, cube by cube in box-UV order, and face masks are compared on 7 face layouts.
   - `colour_groups.json` holds the result, and `ColourGroupsTest` fails when it no longer matches the art.
   - The gallery shows one tile per type, named after the type (Round eyes, Slit eyes, Dyed hair, Solid eyes and so on).
   - The members of a type become swatches: an Iris row and a Sclera row for eyes whose colours differ in both, otherwise a single Colour row.
   - Vampirism's 6 eye styles are now 1 "Vampire eyes" tile, with an Iris picker (eye colour, dark, white, black) and a Sclera picker (skin, white, black, eye colour, dark). All 12 stored numbers survive the round trip.
   - **Migration:** a swatch stores the member's own id, so every old id still means exactly the same look. A test checks that every old id maps to its type and swatch and back, and that its drawn iris and sclera equal the swatch colours.
   - **Protocol:** unchanged at 11. The first draft of the note had a `sclera` field and protocol 12; I dropped that.

## Tile counts (before → after)

Catalog-wide (every race):

| Slot | Before | After |
|---|---|---|
| Body | 66 | 65 |
| Hair | 8 | 1 |
| Eyes | 48 | 28 |
| Vampirism eyes | 6 | 1 |
| Lower | 17 | 14 |
| Marks | 57 | 55 |
| Horns, Head, Ears, Mouth, Skin, Wings, Tail, Aura, Claws, Spines, Scales, Underside, Membrane | unchanged | unchanged |

Hybrid True Dragonewt (the owner's case):

| Slot | Before | After |
|---|---|---|
| Eyes, draconic | 4 | 2 (Slit, Solid) |
| Eyes, humanoid (race eye tiles + 6 vampire styles) | — | Extra eyes, None |
| Hair | 8 | 1 + 8 swatches |
| Wings | 3 | 3 |
| Body | 2 | 2 |

The owner's other cases:

| Case | Before | After |
|---|---|---|
| Pure vampire Eyes (True Dragonewt) | 9 + 6 | 9 + 1 |
| Plain werewolf Eyes | — | 0 tiles + note + Rank glow |

## Verification

- `test --rerun`: 5339 tests, 0 failures, 0 errors, 4 skipped. The newest XML is from 14:24:02, after the last commit at 14:21:48.
- `runGameTestServer`: all 3852 required tests passed.
- `build`: successful.
- **Shots:** `docs/superpowers/specs/2026-12-13-gallery2-shots/`. There are 42 gallery shots (`g2_*`): 3 themes × 7 views × s2/s4. The views are the hybrid's Eyes (draconic), Eyes (humanoid), Hair, Wings and Body, the vampire's Eyes and the werewolf's Eyes. I read every shot through the two contact sheets, `g2_sheet_s2.png` and `g2_sheet_s4.png`.
- **Figma:** in frames 143:2, 146:2 and 148:2 the old "screen" capture is hidden, and a new "screen · types and colours 2026-12-13" layer holds the hybrid Eyes shot for each theme. I read back the screenshot of 146:2.

## Concerns

- **"Always rank" changes a pinned rule.** Hybrid kinds outside Werewolves' human form used to keep their chosen eye colour and style (EyeLightTest pinned that). They now always get the rank colour with a dark sclera. Without Werewolves there is no rank, so they draw their own colour with a dark sclera and can't change it.
- **Wings.** No wing pair is an exact palette swap, so "Red bat wings" and "Violet bat wings" stay separate tiles:
  - dusk/violet bat differ in 40 of 3408 texels;
  - Souka/violet bat are posed differently;
  - "Raised violet" is a different geometry.
  Merging them would need a tolerance or a repaint. That is the owner's call.
- **No free custom colour** for hair or eyes. The palette is the colours the art comes in. A custom RGB would need a new stored field and protocol 12.
- **Some groups cross characters.** tear_lines + milim_streak_long are one type ("Long cheek lines"), and Milim's blue eyes are in Souka's Round-eyes group. Only the members a tree offers are shown, but the type names are generic.
- **Starred tile.** The starred tile (#1830) is now the type's tile and shows the colour worn. Reset still gives the race's own member.
- **A draw oddity I did not fix.** The draconic body shots show one red and one yellow eye on the dragon head (a vampire/rank eye drawn on the head under the body?). It is outside this task.
- **Shared files touched:** GalleryParts, GalleryState, GalleryModel, SlotIcons, EyeLight, PiecesLayer, DevDemo (`@tag`), DevScene (`draconic` flag), en_us.json (additive block), CHANGELOG, and the new `race_forms/colour_groups.json`.
