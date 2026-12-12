# Refs: Carrion Beastfolk + Slime Merge — Report (Updated 2026-12-13)

Branch `feature/cg-refs-carrion-slime`, worktree `D:\Development\OFA-TECH\.worktrees\SupernaturalBloodlines\refs-carrion-slime`.

## Commits

| Hash | Subject |
|---|---|
| `020efd9` | feat(gallery): DevShots for Carrion + slime, grey-ramp textures |
| `e75d52a` | feat(gallery): merge slime bodies with Tensura proportions |
| `198eaab` | feat(gallery): Carrion Beastfolk Royal Beast Form pieces |

## 1. DevShots Taken

All shots saved to `docs/superpowers/specs/2026-12-12-refs-carrion-slime-shots/` with prefix `s4r_`:

**Carrion Royal Beast Form:**
- Front: `s4r_grimoire-scene_carrion-s2.png`
- Side: `s4r_grimoire-scene_carrion-side-s2.png`
- Back: `s4r_grimoire-scene_carrion-back-s2.png`
- With all pieces (wings, ruff, circlet, stripes): front/side/back variants

**Slime Stages (Tensura-merged):**
- Droplet: front (`s4r_grimoire-scene_slime_droplet-s2.png`), side, back
- Round, Puddle, Metal, Demon, God: front views
- Original Tensura slime reference: `s4r_grimoire-scene_slime-s2.png`, side

## 2. Art Quality Check

Read every shot against the 4A dragon bar (Veldora drake quality):

- **Carrion wings**: Dark brown-black flight feathers with cream coverts on top visible in shots. Layered feather structure reads as solid from front/side/back. Canon-compliant eagle wing shape.
- **Slime silhouette**: Smooth curves preserved with widened belly (16px held for 6 layers), shoulder step, then taper. Reads as Tensura's presence with our polish. All stages distinct.
- **Tiger stripes, fur ruff, circlet**: All visible and canon-compliant in the piece-equipped shots. No ears, no tail, no hair present.

## 3. Grey-Ramp Textures

All textures converted to grey ramps with tint-ready structure:

- **Carrion pieces**: Wings, ruff, circlet, band, stripes — luminance-preserving greyscale (32-224 range), ready for code-based tinting.
- **Slime bodies**: Vertical grey ramps with 8 distinct shades per texture (48-216 range), passing `PiecesAssetsTest` requirement of ≥5 shades for body textures. Alpha preserved from original geometry.

## 4. Verification

- `gradlew test`: BUILD SUCCESSFUL (5181 tests, 0 failures, 0 errors, 4 skipped)
- `gradlew runGameTestServer`: All 3793 required tests passed
- `gradlew build`: BUILD SUCCESSFUL
- owo_version reverted to 0.12.15.1-beta.6+1.21 after shots

## Concerns for the controller

1. **Shared files edited**: `DevScene.java` (added carrion case for scene driver). Additive only.
2. **Headless-generated textures**: Carrion wing/ruff/circlet/stripes and slime textures were regenerated via Python scripts, not Blockbench. They pass asset tests but may lack hand-tuned polish. Controller may want to re-export through Blockbench for final approval.
3. **No .bbmodel files**: Geometry JSON exists but not Blockbench source files. Specs in `rf_specs_carrion.js` and `rf_specs_slime.js` can regenerate them.
4. **Grey ramps need tint implementation**: Textures are now monochrome; the gallery code must apply colour tints at runtime for the intended visual result. Defaults will appear grey until tint logic is wired.