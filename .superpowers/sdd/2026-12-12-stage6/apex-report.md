# Stage 6, package 5: apex races (ours)

Lead fixer's report. Branch `feature/cg-s6-apex` (work done on `feature/cg-s6-apex-lead` in worktree `.worktrees/SupernaturalBloodlines/s6-apex-lead`, then `feature/cg-s6-apex` was moved to the same commit). Shots: `docs/superpowers/specs/2026-12-12-stage-6-apex-shots/` (prefix `s6a_`), contact sheet `s6a_sheet_apex.png`.

## What the builder left, and the verdict on it

- 37 grey face masks (`apex_masks.json`, `ApexMasks`, `FaceMask` default branch, `FACE_TINTED`, per-piece `tint` in show_looks.json) and 9 race entries. Kept: the masks work and the tint wiring is right.
- **The 9 race looks were never drawn.** The apex family is `"look": "none", "human": "unchanged"` (tensura.json), so the player has one form and `FormLooks` draws the HUMAN defaults; the builder set every default under `TRUE`. Even if drawn, face masks alone (a few grey pixels on the face) do not make an apex race read at a glance.
- The builder's `rf_specs_apex.js` had 30 real pieces (manes, collars, motes, moons, rings, runes, tendrils, the Hunter's mark...) that were never built or registered.
- `PiecesAssetsTest` FACE_PAINTED change: legitimate. `FACE_PAINTED` now leaves out the tinted apex masks, which are drawn once through their tint by the new `FACE_TINTED` branch of `PiecesLayer.drawFace` (drawing them in both would paint them white first). It does not hide a regression: no older piece has a `tint` key, and the test now also asserts `FACE_TINTED == ApexMasks.names()`, so an older mark leaving FACE_PAINTED would fail.
- A second builder kept writing to the original worktree after my start (it reset the branch to b38b50ce at 19:54 and re-committed its own masks as b0987e2c..2c355a37). I moved to a new worktree from 44e836ab; its 5 later commits are dropped (they only redo the masks already in 25c5e3a8, with a duplicate commit).

## What was done

1. Built the 30 pieces of `rf_specs_apex.js` with `tools/art/blockbench/rf_offline.js` (copied from s6-bodies; the Blockbench window is shared). All grey ramps, at least 4 shades (a few materials were adjusted so no piece is a 2-3 shade placeholder). Mane and ruff lowered so they sit under the face; the witch's rune ring raised to the chest.
2. `show_looks.json`, written by `tools/art/apex_show_looks.py` (additive: new pieces at the end of `pieces`, the 9 `apex_*` shows and 9 races replaced): each race's defaults are HUMAN-form, each default's slot offers the canon piece first and at least 2 alternatives, shared pieces (wings, ears, tails, eyes, halo, crown) are offered where they fit.
3. New `tints` map on a show race (ShowData.Race, ShowLooks.tints, FormLooks.coloured): a race's own default colour for a shared grey piece (alpha's brown ears and tail, elder's near-black wings, void's purple wings, witch's violet ring, tribrid's gold orbs). Grey apex pieces take their geometry tint. Nothing renders grey by default.
4. Looks (defaults; see the sheet):
   - alpha_primeval: fur mane, wolf ears, wolf tail (brown), alpha claws, amber wolf eyes, claw scars.
   - ancestral_witch: glowing rune ring, violet arcane ring behind the head, witch eyes, sigil.
   - elder_vampire: high collar, near-black bat wings, crimson eyes, lines of age.
   - eternal_hunter: Hunter's mark up the right arm and onto the left, brand on the brow.
   - moonblood_hybrid: pale moon disc behind the head, hybrid claws, gold eyes, crescent mark.
   - primordial_hybrid: high ruff, blood mist at the feet, long hybrid claws, gold eyes, hybrid veins.
   - primordial_vampire: floating blood motes, crown, crimson (Luminous) eyes, blood veins.
   - tribrid_ascendant: three glowing rings above the head, three gold orbs, gold eyes, tri-sigil.
   - void_siphon: void tendrils from the back, rift shards, void eyes, void veins.
5. `DevScene`: `real_<apex race>` scenes, `quarter` and `close` flags (real scenes).
6. Lang names (sentence case, the builder's Title Case names fixed to match the file), CHANGELOG line.
7. Test `ShowLooksTest.everyApexRaceStartsFromItsOwnHumanFormLookWithAShapeBeyondTheFace`: HUMAN defaults non-empty, no TRUE defaults, defaults offered, more than face marks, no two races alike, 3+ choices in every default's slot, race tints parsed.

## Verification

- Shots (read): for each race front, side, back, quarter, armour + sword, close front, close side, as a real dev player on that race after a Reset (log `DEVSCENE real supernaturalbloodlines:<race> -> supernaturalbloodlines:<race>` for each); one gallery slot per race in Grimoire, Blood Moon and Tensura (27 shots). 90 shot files + the sheet.
- `gradlew test`: 5191 tests, 0 failures, 0 errors, 4 skipped. `runGameTestServer`: all 3793 required tests passed. `gradlew build`: successful. owo_version swapped only for the shot runs and reverted; build.gradle has no hard-coded devshots scenes. The jar was not copied.

## Concerns

- With armour the apex looks hide like every other piece look (helmet over the head pieces, chestplate over the mane/collar); the tribrid's rings, moon disc, motes, wings, tendrils and mist still show.
- The Eternal Hunter is the quietest look (a red sleeve mark and a brow brand): canon gives a Hunter nothing more than the mark.
- The primordial hybrid's ruff side tufts touch the lower corners of the face at close range.
- Shared files: `show_looks.json` (pieces appended, apex shows/races replaced), `ShowData.Race` gained a `tints` field (any other branch constructing `Race` must add it; only ShowData does today), `FormLooks`, `DevScene` (additive; the `quarter` flag line is the same as s6-bodies'), `en_us.json` (block at the end), `CHANGELOG`, `PiecesAssetsTest`, `ShowLooksTest`, `rf_offline.js` (same file as s6-bodies / s6-dolls).

## Opus check fixes (apex-check-opus.md: 3 should, nice 4-8)

1. Elder Vampire, lore-true (no wings in TVD, Originals or Legacies): the wings, void tendrils and claws are gone from its defaults and its offer (nothing else in its tree has wings). It now starts with the high collar (taller, flared, with lapels down the chest, lighter purple), the vampire face (`vampire_eyes`: red eyes with dark veins under them), an ashen pallor (`ashen_pallor`: pale marks at the temples and under the eyes) and a lapis daylight ring (`daylight_ring`; also left hand and lapis signets on both). Each is first and starred in its slot. Test: no Wings piece in its offer.
2. Eternal Hunter: the Hunter's mark is redrawn as near-black ink line work (`#1c1a2a`): a continuous line up the arm with short strokes off it, along the collarbone to the neck (full), on both arms and both sides of the chest (spread). The brow brand is a 4x3 glowing diamond (`#ff7a3a`) with a mark climbing the cheek; it shows under an iron helmet (armour + sword shot).
3. Void Siphon: `void_tendrils` is four tendrils rooted at the shoulder blades and lower back, each a chain of 4-5 bones (3, 3, 2, 2, 1 px thick) that curls up and out, with a glowing core material (bright centre, dark rim; the piece glows).
- Nice 4: `ShowLooksTest` checks every race's `tints` key is offered by its show; the `ShowData.Race` Javadoc notes tints work on the family-less human-form draw only.
- Nice 5: the moon disc is a full, filled disc (no notch), so from the back it reads as a moon, not a second ring.
- Nice 6: the Primordial Vampire defaults to `crimson_eyes`; the Luminous variant is an alternative.
- Nice 7: the primordial hybrid ruff's side tufts moved 1 px back and down.
- Re-shot: elder vampire, eternal hunter, void siphon, moonblood hybrid, primordial hybrid, primordial vampire (all seven views and their gallery slot in three themes); sheet rebuilt and read.

## Merge notes

- `ShowData.Race` gains `tints`; the 4E branch also edits `ShowData` (`starred`): keep both.
- The `DevScene` `quarter` line is identical to the s6-bodies one.
- This branch predates the 4E gallery changes (`resetsToNone`, race tile first, `givesLook`): re-shoot one apex gallery after merging.
- `rf_offline.js` is shared with the dolls and bodies branches: take the dolls version (it has `--check`).

## Round 2 fixes

- R2-1: a show can name a slot its own way: `"labels": {"apex_elder_vampire": {"CLAWS": "hands"}}` in show_looks.json (a lang key suffix, `studio.gallery.slot.hands` = "Hands"), read by `ShowData.labels` and `ShowLooks.slotLabel`; every gallery theme names slots through `GalleryParts.slotName`, so the tab, the slot list and the header read "Hands" for the elder vampire and "Claws" for everyone else. Test `ShowLooksTest.aShowCanNameASlotItsOwnWay` (label, others keep Claws, every label has a lang name, labels for an unknown show are refused). Shots: `s6a_<theme>-appearance_real_claws_human-elder_vampire-s2.png` in all three themes.
- R2-2: the elder collar stands up higher behind the head with a pale lining, and the daylight ring's lapis is 2x2 on every variant.
- R2-3 (stake bandolier for the hunter): left for the owner, as asked.
- R2-4: the alpha, witch and tribrid shots were not re-taken (those races did not change); re-shoot one apex gallery after the 4E merge.

## Eternal Hunter stake bandolier (owner-approved R2-3)

- `stake_bandolier` (a leather strap from the right shoulder to the left hip, front and back, with three wooden stakes standing a pixel proud of it, so they still show over a chestplate), alternatives `stake_belt` (a waist belt with four stakes hanging point down) and `stake_holster` (two straps round the right thigh and a sheath with two stakes). One grey ramp each, tint `#b08654` (dark shades leather, light shades wood).
- Slot: AURA (it draws over clothes and has no armour hide; Skin holds the Hunter's mark), named "Gear" for the hunter through the per-show label (`"apex_hunter": {"AURA": "gear"}`).
- Starred, not a default: a piece flag `"starred": true` in show_looks.json, read as `ShowData.Piece.starred` / `ShowLooks.starred` / `ShowLooks.starredFirst`; the gallery stars and sorts it first in every theme; `ShowData.parse` refuses a starred piece as a race default. Named and shaped as on the 4E branch (`starred`, `starredFirst`), so the merge is a union, but the `Piece` record differs (this branch also has `glow` and `tint`): resolve by keeping all components.
- DevScene `wear_<piece>` flag on real scenes (picks an option after the Reset). Test `ShowLooksTest.theHuntersStakeBandolierIsAStarredOptionNotADefault`.
- Shots: `s6a_grimoire-scene_real_eternal_hunter-wear_stake_bandolier{,-side,-back,-quarter,-armour-sword}`, belt and holster front and quarter, the Gear gallery in three themes; `s6a_sheet_hunter_stakes.png`.
- Note: the Tensura theme's tip reads "the starred variant is the look your race gives this slot", which is not true of a starred option; the 4E branch rewrites that tip, so it is left for the merge.
