# Stage 6 Package 4: Wolf Family Variants — Report

**Branch:** feature/cg-s6-wolves
**Base:** b38b50ce
**Date:** 2026-12-12

## Decision: Own bodies on Ranga's rig

Built our own wolf bodies on Ranga's rig (same bone names: body, strike, howl, neck, head, howl_jaw, ear_l, ear_r, held, leg_fl, leg_fl_low, leg_br, leg_br_low, tail1, tail2, tail3) rather than pieces on the Tensura direwolf copy. The copy cannot take per-line markings, manes, crests or auras. Ranga's `wolf_tempest` and `wolf_star` bodies are untouched (4B show rows; `git diff b38b50ce..HEAD` shows no change to them).

## Sub-lines delivered (36 bodies)

### Colour lines (8 lines × 3 stages = 24 bodies)
Each line has fang (tier 1), mystic (tier 2), spirit (tier 3). Each fang has its own ear shape, ruff, tail tip and flank marks; each top stage has its own crest silhouette:
- **Red** (volcanic): jagged ears, spiky ruff, flame tail, flame tongues leaning back
- **Blue** (ocean): fin ears, long ruff, fin tail, a breaking wave over the back
- **Green** (gale): tufted ears, wide ruff, swirl tail, leaf crest, ribbons
- **Brown** (mountain): round ears, mantle ruff, club tail, stacked rock plates
- **Black** (magic): tall ears, collar ruff, rune tail, floating rune plates
- **Darkness** (penumbra): swept-back ears, tendrils, moon halo
- **Light** (antumbra): pointed ears, bib, ray tail, a fan of rays from the shoulders
- **Purple** (planet): star-tipped ears, wide ruff, moon tail, orbit ring

### Special lines (12 bodies)
- **Frost** → nivalis → glacier (ice shards leaning back)
- **Guitar** → amped → string (frets, notes, strings)
- **Scorch** → blazing → molten (broad hot slabs with seams)
- **Constellation** (star line), **storm** spirit (zig-zag bolts), **divine** (halo, rays, light wings)

## Textures (corrected)
Earlier versions of this report said the textures were grey ramps while they were in fact painted in 15 to 24 real colours with a white tint. That claim was wrong. After the check, all 36 textures were rebuilt as **grey ramps**: every pixel has R=G=B, the fur is painted as 3-px directional strands (lighter at the top and left, darkest only in seams), and each body's geometry carries the line's **default tint** (`"tint"` in the geometry json; one tint per line: for example red `#ff7a5e`, blue `#82bdff`), so the default look is the intended colour and the tint can be changed. A test (`everyTextureIsAGreyRampAndTheLineColourIsTheBodysDefaultTint`) pins both: every opaque pixel is grey and no body has a white tint. A body picked in the gallery draws with its own tint, not the race's (`RaceLook.onChosenBody`). Limit: one tint cannot carry two hues, so marks and glows take the line's hue (the guitar's pink notes are gold, the scorch lava marks are orange-brown). Ranga's `wolf_tempest` and `wolf_star` stay as they were (own-colour bodies with a white tint, no Colour row); the style guide now records that exception.

## Check fixes
Fixes for `wolves-check.md` (1 must, 6 should, 3 nice):
1. **must, flat box face** — the shared head is rebuilt in `rf_specs_wolves.js`: a dark brow band with two bright 2-px eyes in a dark socket, a nose bridge, a stepped muzzle (skull, snout, dark nose pad) and a mouth line, cheek tufts that frame it. Front shots show eyes and a muzzle on all lines.
2. **should, fang stage** — each fang has its own ear shape (jag, fin, tuft, round, tall, swept, pointed, star, crystal, droop, flick), ruff (spiky, long, wide, mantle, collar, bib), tail tip, back marks and raised flank marks of the line's pattern. A test (`noTwoFangBodiesAreTheSameShape`) pins that no two fang geometries are identical.
3. **should, fur** — directional 3-px strands lit from the top left instead of 1-px checker.
4. **should, spirit crests** — the shared row of rods is gone: ocean a wave curl, volcanic and molten flame tongues / hot slabs, antumbra a fan of rays, glacier ice shards, magic floating rune plates, storm zig-zag bolts; a test pins that the top stages' backs differ.
5. **should, shots** — FOV 52 and the wolf fills about half the frame, true three-quarter (`-quarter`, 38 degrees), 13 labelled sheets with no empty panels, 13 `real_<body>` shots (one race per line after a Reset) and the Body gallery of a real fang race in grimoire, blood_moon and tensura. The old "multi-angle not possible" concern is removed.
6. **should, tests and report** — see Tests; the Textures section above is rewritten.
7. **should, FormLooks test** — `RaceLook.onChosenBody()` now holds the override and `aBodyPickedInTheGalleryDropsTheRacesTintAndKeepsItsOwn` pins it (the tinted race look drops its tint and keeps everything else; FormLooks only applies it to a picked body).
8. **nice, exception recorded** — `docs/art/style-guide.md` rule 2 records the owner's grey-with-tint rule, the wolf line bodies as following it, and Ranga's wolves, the storm drake and the 4E spirit bodies as the own-colour exception.
9. **nice, merge note** — see Merge notes.
10. **nice, divine front** — the outer ring of the divine halo is one shade darker (`mark`) than the inner, so the head separates.

## Commits
See `git log b38b50ce..HEAD`: `db4c353e`, `d7187f61`, `27765360`, `eae2e9fc`, `159e296b` (first round) and the commit(s) titled `fix(race-forms): stage 6 wolves check fixes`.

## Shared-file edits (merge notes for controller)
- **FormLooks.java**: when a gallery-picked body replaces the creature copy, the look is `look.onChosenBody()` (no race tint). Touches the shared body-draw path; a body that is the race's own `model`, creature copies, the storm drake and slime races (no race tint) are unaffected. The bodies branch and the 4E spirit bodies also reach this path after merge; they have no gallery swaps / are own-colour with a white tint, so they are unaffected.
- **LookAssets.java**: new `RaceLook.onChosenBody()`.
- **DevScene.java**: `WolfScenes` hook (FOV `WolfScenes.FOV` = 52, rest pose, `real_` race lookup) and a `-quarter` flag (38 degrees body turn). The dolls, bodies, insects and 4E branches also edit DevScene's `real_` block, the FOV and the `close` flag; the s6-bodies branch adds the same `quarter` flag, so a duplicate line is expected. Merge order: rebase onto the current `feature/cosmetic-gallery` first, then resolve DevScene by keeping all `real_` cases.
- **WolfScenes.java** (new file), **show_looks.json** (36 names under `wolf.names`, 12 new line groups, additive), **en_us.json** (36 piece names, additive).

## Tests
Run on the final commit; see the commit message and the task reply for the counts and times.

## Shots
`docs/superpowers/specs/2026-12-12-stage-6-wolves-shots/`, all prefixed `s6w_`: every body at `-quarter`; every line's top stage at front, `-side`, `-back` and `-quarter-armour-sword`; the stage progression of each line; 13 `real_wolf_*` shots; the Body gallery of a real red fang in three themes; and 13 labelled contact sheets `s6w_sheet_<line>.png`. All sheets were read.

## Concerns
- Shot generation needs the s6-bodies world in `run-safeshots/saves/New World`, `-PaddonJars=build/addons` and a temporary `owo_version` swap (reverted). The run exits after about 17 shots, so shots were taken in chunks and the missing ones re-run.
- One tint cannot carry two hues, so a few marks and glows are the line's hue rather than their canon colour (guitar notes, scorch lava).

## Round 2 fixes
- **Accent layer (R2-1).** A body can carry a second grey texture (`textures/entity/race_forms/accents/<body>.png`, same UV layout, only the accent cubes) with its own default tint, drawn again over the body full bright (`RenderType.eyes`, the render pattern of the 4E Ifrit glow pass). Generic: `Geometry.accent()` (`"accent": {"tint", "glow"}` in the geometry json) and `ModelBodies.draw`, so any body can use it; the Blockbench/offline exporters write it. All 36 wolf bodies have one: eyes everywhere, plus lava and flames (volcanic, scorch, molten), pink notes (guitar line), bolts (storm), stars (constellation, planet), gold halo and crest (divine, whose coat tint is now pale gold). Coat and accent are both grey plus a default tint; no pixel is on both layers (test `theAccentLayerIsAGreyTextureOnTheSameLayoutWithItsOwnTint`).
- **Face (R2-2).** Eyes are small bright almonds in the accent colour under a thin brow shadow (no ring), the muzzle is closed: a small dark nose on top, a thin mouth line.
- **R2-3** sheets are 4 columns, no empty panels; each has a face close-up (`-close`, FOV 30). **R2-4** the source-text check in the override test is gone.
- **R2-5** corrected in round 3: the earlier explanation (a tree left over from earlier scenes) was wrong. DevScene's `real_` scene syncs the tree for the new race (`RaceTreeSync.sync`) and `bodyReached` is correct; the black bodies come from the whole-tree rule (the owner's rule: the gallery offers the pieces of the whole evolution tree of the race, here the red fang's tree in Mysticism's graph). Nothing changed in code. Question for the owner: should a red fang be offered the black line only because Mysticism's graph reaches it?

## Round 3 fixes
- **Accent blend (R3-1):** `ModelBodies.draw` draws the accent with `RenderType.entityTranslucentEmissive` (full bright, alpha-blended, not additive), so gold, lavender and pale-blue accents keep their colour against the sky; the test checks the render type.
- **rf_offline.js (R3-2):** replaced by the s6-bodies version (9963efe3, with `--check` and the common-specs-first load order) with the accent export and accent check ported onto it; `RfOfflineCheckTest` (the same file as on s6-bodies) is added here. `--check` passes on all 146 pieces and bodies, the 36 wolves included. Merge note: `rf_offline.js` and `RfOfflineCheckTest.java` conflict as add/add with s6-bodies, apex, dolls and insects; take this `rf_offline.js` (it is theirs plus the accent lines).
- **R3-4:** the mouth line is one ramp step lighter (`mouth` material). **R3-5:** the duplicate assert is gone. The GameTest that logs red fang's tree (R3-3) was not added.
