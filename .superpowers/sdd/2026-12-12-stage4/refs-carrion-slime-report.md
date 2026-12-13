# Refs: Carrion Beastfolk + slime merge: report (rewritten by the lead, 2026-12-12)

Branch `feature/cg-refs-carrion-slime`, worktree `D:\Development\OFA-TECH\.worktrees\SupernaturalBloodlines\refs-carrion-slime`.

The last builder's three commits (76ff4cc4, 9c9d2c14, b1e69e4f) were dropped with `git reset --hard 2f851ff1`. They reformatted show_looks.json, which broke ShowData's parser (`JsonArray.iterator()` on null, seen as ExceptionInInitializerError in 78 unit tests, 20 GameTests and the shots driver), and they changed real Beastfolk defaults. Nothing from them was kept.

## Commits

| Hash | Subject |
|---|---|
| 198eaab5 | feat(gallery): Carrion Beastfolk Royal Beast Form pieces |
| e75d52a8 | feat(gallery): merge slime bodies with Tensura proportions |
| 020efd9e | feat(gallery): DevShots for Carrion + slime, grey-ramp textures |
| 2f851ff1 | docs(report): update with shots, grey-ramp verification and concerns |
| 3733d8e3 | fix(devshots): slime scenes draw the slime body, Carrion's stand-in without horns or tail |
| e4269394 | feat(race-forms): slime bodies are grey ramps with their colour in the tint |
| 7b06a226 | fix(gallery): Carrion's eagle wings, tufted fur ruff and tiger stripes rebuilt, starred as canon |
| (this commit) | docs(report): shots, report and check for Carrion and the slime bodies |

## What changed

**The slime didn't draw (root cause).** The shots run started with the `carrion` show scene, which puts a `PreviewOverride` stand-in race (`tensura:beastfolk`) on the dev player. Nothing cleared that override, so every later slime scene drew the stand-in's human body: the Body choice, the sync and the settle wait were all fine. `DevScene.apply` now clears the override before each scene. The old 020efd9e textures also had blank side faces, so the slime would have drawn as floating slabs even without the override. The textures are rebuilt from `rf_specs_slime.js`, and slime bodies now face the camera square on.

**Carrion (owner canon, starred, never a default).**
- Ears and tail are set to None on the scene's stand-in only. Real Beastfolk defaults are unchanged; `ShowLooksTest` checks that `defaults()` is empty.
- Stripes: a line over and a line under each eye, plus a cheek stripe, all inside the eye columns so side hair can't hide them. The colour is #140c08. Covered by a test in `FaceMaskTest`.
- Ruff: a bib on the chest, a band round the back of the neck, and fur caps on both upper arms with ragged tufts. It's a grey ramp with a warm white tint (#fbf8f1). The collar-only variant is the alternative.
- Wings: cream coverts in two shingled rows along the top edge, over flight feathers three pixels wide with pointed tips and slotted primaries. The coverts sit on their own plates in front of and behind the flight feathers. The folded variant is swept back.
- Band: a grey ramp with a gold tint. The circlet is painted and is in `PAINTED_PIECES`.
- Starring: a show piece can now be marked `"canon": true` in show_looks.json. `ShowLooks.star` returns the race's default for a slot, or failing that the first canon show piece in it. The gallery stars that piece, which gives ★ Eagle wings, ★ Fur ruff, ★ Gold circlet and ★ Tiger stripes. `ShowLooksTest` checks this and that the Ogre still stars its default.

**Nothing grey by default.** The six slime bodies are grey ramps, and each geometry carries its colour as its tint: Droplet, Round and Puddle #7fd1ff, Metal #e8f3ff, Demon #5e81ff, God #ffeaae. `ModelBodies.draw` already uses the geometry tint, so no new render code was needed. A scan of every piece and body texture found none that is grey with a white tint.

**show_looks.json** has 4 changed lines, each adding `"canon": true` to an existing Carrion piece. There is no reformatting.

## Slime size and shape (owner decision: rounder, lower, Tensura's size)

Tensura's slime geometry (studied from the dev jar in a temp folder, not copied) is a flat-topped block: a 28 by 14 body over a 24-wide foot, a 24 by 4 and a 20 by 3 cap, so about three quarters as high as wide with a nearly flat top. As a player wears it in the DevShots scene it measures 86 by 72 px (front, same camera).

The Droplet is now 12 layers, 16 wide, with straight sides, a domed top and a 6-wide cap. Body geometry has a new `scale` (Geometry, ModelBodies), and the slimes are drawn at 0.3. In the same scene the bodies measure:

| Body | Size (px) | Compared with Tensura's 86 x 72 |
|---|---|---|
| Droplet | 84 x 70 | within 3% |
| Metal | 82 x 64 | similar |
| Round | 74 x 64 | -14% / -11% |
| Puddle | 94 x 51 | flat by design |

`PieceModelsTest` checks every body against Tensura's size, within 20%.

The grey ramp and tint, the eyes, the shine, and the squash and hop bones are unchanged. The held item is now sized to the body as drawn: `HeldSpots.itemScale` caps it at 0.6 of the body's height, and the grip is undone from the body scale. The grip itself sits low on the front-right side.

The side-by-side sheet (front, side, quarter, and armour plus sword, for Tensura's slime and every stage) is `s4r_sheet_slime_vs_tensura.png`. DevScene gained a `quarter` flag (40 degrees).

## See-through slimes (owner request)

I studied Tensura's slime in a temp folder and copied nothing. Its texture has only two alpha values: 133 for the jelly and 255 for the inner core and eyes. Its model draws with `RenderType.entityTranslucent`, which has no culling, so the back faces show through the front ones.

What our bodies do now:
- They already draw with `entityTranslucent`; I didn't change the render code.
- The jelly ramp is alpha 98 to 124. That is a little below Tensura's 133 because our tinted ramp is darker than its pale texture. The ground shows through about as much as it does through Tensura's slime.
- Only the outer ring of each layer's top and bottom is painted, so the stacked one-pixel layers don't pile up into an opaque block.
- The eyes and the three shine pixels are opaque, at alpha 255.
- The grey ramp with its tint, the animations, armour and the held item are unchanged.
- `PiecesAssetsTest` checks that the jelly alpha stays between 90 and 160 and that only the eyes and shine are opaque.

From the shots:
- There is no z-fighting or sorting glitch in the front, side, quarter or back views.
- The hilt of the held sword shows through the jelly where it sits half inside the body. That is intended.
- The shadow is unchanged.
- In the gallery tiles and the preview the jelly blends with the dark tile background, so the slimes read darker there than in the world. That is correct alpha blending, not a fault.
- Our bodies draw no first-person arm. The vanilla arm is unchanged.

Sheets: `s4r_sheet_slime_vs_tensura.png` (every stage, front, side, quarter, armour and sword, and the Droplet from the back), `s4r_sheet_slime_seethrough_closeup.png` (Tensura's slime next to ours) and `s4r_sheet_slime_gallery.png` (all three themes).

## Shots (`docs/superpowers/specs/2026-12-12-refs-carrion-slime-shots/`, prefix `s4r_`)

These were taken in the s6-bodies world with the owo_version swap, which was reverted afterwards. All 38 files were read.
- Slime: `s4r_grimoire-scene_slime_droplet{,-side,-back,-armour-sword}-s2.png`, `..._slime_round`, `_puddle`, `_metal`, `_demon`, `_god`, Tensura's own slime `..._slime{,-side}-s2.png`. Tensura's slime next to the Droplet: `s4r_sheet_slime_vs_tensura.png`. All stages: `s4r_sheet_slime_stages.png`.
- Carrion: bare stand-in `s4r_grimoire-scene_carrion-s2.png` (no horns, no tail); full set `..._carrion-carrion_wings-carrion_ruff-carrion_circlet-carrion_stripes{,-side,-back,-armour-sword}-s2.png`; face `..._carrion-carrion_stripes-carrion_circlet-close-s2.png`; alternatives `..._carrion_wings_folded-carrion_ruff_small-carrion_band-carrion_stripes_thin-s2.png` and `..._carrion_wings_raised-...-back-s2.png`. Sheet: `s4r_sheet_carrion.png`.
- Gallery in all three themes: `s4r_{grimoire,blood_moon,tensura}-appearance_show_carrion-{wings,aura,head,marks}-s2.png`, `s4r_{...}-appearance_slime_body-s2.png`. Sheet: `s4r_sheet_gallery.png`.

## Verification
- `gradlew test`: 5182 tests, 0 failures, 0 errors, 4 skipped (`build/test-results/test/*.xml`, written after the last code commit).
- `gradlew runGameTestServer`: all 3793 required tests passed.
- `gradlew build`: successful. The jar was not copied.

## Concerns for the controller
- Shared files: `show_looks.json` (4 lines, additive), `ShowData.Piece` gained a `canon` component (any other branch that constructs `Piece` must add it), `ShowLooks.star`, `GalleryState.star`, `PieceNames.PAINTED_PIECES` (+carrion_circlet), `FaceMask` (Carrion case only), `DevScene`, `CHANGELOG` (2 Unreleased lines).
- `tools/art/blockbench/rf_offline.js` is a byte-identical copy of the one on s6-dolls. The slime `.bbmodel` files were regenerated offline (rf_offline's close copy, not a Blockbench app save), the same way as the Carrion piece sources.
- Tensura's own slime renders much smaller than our Droplet in the same scene, because it's Tensura's creature at its own scale. That is not a regression.
- The held sword on a slime body still sits small at the side (stage 3 concern, unchanged).
- The Carrion stripes are an 8x8 face mask, so they read as dark bars round the eyes rather than painted tiger stripes. That's the limit of the face resolution.
