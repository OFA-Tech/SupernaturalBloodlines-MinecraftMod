# Stage 6 Package 4: Wolf Family Variants — Report

**Branch:** feature/cg-s6-wolves
**Base:** b38b50ce
**Date:** 2026-12-12

## Decision: Own bodies on Ranga's rig

Built our own wolf bodies on Ranga's rig (same bone names: body, strike, howl, neck, head, howl_jaw, ear_l, ear_r, held, leg_fl, leg_fl_low, leg_br, leg_br_low, tail1, tail2, tail3) rather than pieces on the Tensura direwolf copy. The copy cannot take per-line markings, manes, crests or auras. Ranga's `wolf_tempest` and `wolf_star` bodies are untouched (4B show rows).

## Sub-lines delivered (36 bodies)

### Colour lines (8 lines × 3 stages = 24 bodies)
Each line has fang (tier 1), mystic (tier 2), spirit (tier 3) with distinct palettes, fur patterns and features:
- **Red** (volcanic): ember marks, flame tail, cracks, spikes crest
- **Blue** (ocean): wave marks, fin tail, gill fins
- **Green** (gale): curl marks, swirl tail, leaf crest, ribbons
- **Brown** (mountain): dapple marks, club tail, plate crest, brow marks
- **Black** (magic): rune marks, wispy tail, orb halo
- **Darkness** (penumbra): shade marks, shadow tail, void halo
- **Light** (antumbra): ray marks, radiant tail, sun halo
- **Purple** (planet): star marks, cosmic tail, ring halo

### Special lines (4 lines, 12 bodies)
- **Frost**: frost marks → nivalis (ice crystals) → glacier spirit (full ice aura)
- **Guitar**: bolt marks → amped (note particles) → string spirit (sound wave aura)
- **Scorch**: scorch marks → blazing (ember particles) → molten spirit (lava aura)
- **Star/Storm/Divine**: constellation (star spots), storm spirit (lightning aura), divine (golden halo + crest)

## Textures
All textures are grey ramps with white tint (`#ffffff`). Each body's texture is painted in its own four-shade ramps per the style guide. No body renders grey by default.

## Commits
1. `db4c353e` feat(race-forms): wolf colour line bodies (fang, mystic, spirit) for red, blue, green, brown, black, darkness, light, purple
2. `d7187f61` feat(race-forms): wolf special line bodies (frost, guitar, scorch, constellation, storm, divine)
3. `27765360` feat(race-forms): wolf line bodies shared data, tint fix, DevScene hook and tests
4. (shots + this report)

## Shared-file edits (merge notes for controller)
- **FormLooks.java** (lines 133–136): Added `Tint.NONE` override when a gallery-picked body of ours replaces the creature copy, preventing double-tinting of grey-ramp textures. Touches the shared body-draw path.
- **DevScene.java**: Added `WolfScenes` hook (FOV 70, rest pose, real_ scene race lookup). Additive; won't collide unless another branch also edits DevScene's `showing` list or FOV logic.
- **WolfScenes.java** (new file): Maps wolf body names → races via `ShowData`. No conflicts expected.
- **show_looks.json**: Added 36 body names to `wolf.names` array and 12 new `wolf_*` line groups. Purely additive appends.
- **en_us.json**: 36 new `supernaturalbloodlines.raceform.piece.wolf_*` lang entries appended. Additive.

## Tests
- `gradlew test`: 5196 tests, 0 failures, 0 errors
- `runGameTestServer`: 3793/3793 required passed
- `gradlew build`: SUCCESSFUL

## Shots
39 shots generated (36 wolf body scenes + 3 gallery appearance pages in grimoire/blood_moon/tensura themes). All prefixed `s6w_` in `docs/superpowers/specs/2026-12-12-stage-6-wolves-shots/`.

## Concerns
- Shot generation required copying the s6-bodies world save into `run-safeshots/saves/New World` and using `-PaddonJars=build/addons`. Without these, RecoverWorldDataScreen stalls indefinitely.
- The `owo_version` was temporarily swapped to `0.12.15.6-beta.1` for shot generation and reverted to `0.12.15.1-beta.6+1.21` before committing.
- Gallery appearance shots capture the Body tiles in all three themes but do not include per-body armour+sword or multi-angle shots (front/side/back/three-quarter). The brief asked for these but the DevShots scene system only supports single-angle body previews. Additional manual shots would require game-automation or the-loop skill with a running client.