# Cosmetic Gallery, Stage 3: style guide, hair colour option, and the Slime reference line

**Goal:** prove the art pipeline on one line end to end and get the owner's approval before any other race gets new art. Spec: `docs/superpowers/specs/2026-12-11-cosmetic-gallery-design.md` ("Stages" 3, "Human form", "Style guide", show table row 1).

**Owner rules (binding):** human forms take the character's features on the player's own skin, never the whole skin (#1741); our own art, no addon assets copied (#1743); art is approved by the owner from test-client screenshots, Slime first (#1739); nobody's current look changes (#1742); gallery rules (#1751, feedback-gallery-layout memory); every task passes its tests, the full GameTests and a test-client jar copy.

## Today

The Slime family (`race_forms/looks.json` → `slime`) draws Tensura's own slime creature as the true form (`tensura:slime`, `tensura:metal_slime`, Variant 15/6/8 with scale for demon, god and greater slime). The human form has no slime features. There is no hair slot content and no hair recolour.

## Decisions (my calls)

1. **True form stays Tensura's slime creature as the default** (it already is Rimuru's blue droplet; metal is silver), and our own Blockbench slime body is added as gallery variants of the `SKIN`/body for the true form: "Droplet" (show look, Rimuru-blue, two black eyes, glossy highlight), "Metal" (silver, for metal slime), "Demon" (deep blue with a faint aura ring), "God" (pale gold-white with a light halo ring). Each ≥ the show look plus two real shape alternatives where the slot is optional (spec "Amount"): body shapes Droplet / Round / Puddle. Bodies supply idle, hop (walk) and squash (attack) animations.
2. **Human form features (Rimuru), amended by the owner 2026-12-12: no character hair.** A human form takes features only (horns, special eyes, scales, marks, ears, tails, wings), never a character's hair. Rimuru's human-form feature is the gold eyes only, as the EYES default (painted, using the eye styles; new players or Reset only). No silver-blue hair default and no long or short hair pieces; no race or character gets a HAIR default. Slim build is not a cosmetic (no size changes, R519) — skipped and noted.
3. **Hair recolour (neutral player option):** the HAIR slot stays as a plain option for the player's own hair, with no race default. Its variants are colours (the 8 swatches + custom picker, same widget as fur). The recolour maps the player's hair pixels (above the FaceMap hair line plus the head's top/back/side faces and the hat layer) by luminance onto the chosen colour, keeping light and dark. Pixels that are skin tone are left alone. Cached per (skin, colour). Pure function + tests on a synthetic skin.
4. **Style guide** `docs/art/style-guide.md`: texel density 1 px = 1/16 block; a palette per family with one 4-shade ramp; outlines a darker shade, never pure black; light from the top-left; max bones per body = the largest of today's 9 bodies; animation set (idle, walk, attack; fly/swim where the form can); every piece checked over the default armour set and with sword and shield. Slime palette ramps written in it.
5. **Thumbnails stay live** (the gallery already renders each tile live; pre-rendering at build time is dropped — record why: live tiles already exist, cost is fine, no atlas needed).
6. **Defaults apply only to new players or Reset to race default** (migration rule unchanged).

## Tasks

1. Style guide doc + Slime palette. Commit `docs(art): style guide`.
2. Hair: HAIR slot colour variants and the recolour (pure part tested), drawn in the world, preview and tiles; protocol bump if the payload changes (CHANGELOG note). Commit `feat(gallery): hair colour`.
3. Slime bodies in Blockbench (via the Blockbench MCP; sources in `tools/art/blockbench/models/slime_*.bbmodel`, exported geometry + textures like today's bodies, `rf_specs_models.js` entries), registered as true-form body variants of the slime family with the show look default for new players only. Animations idle/hop/squash. Commit `feat(race-forms): slime bodies`.
4. Rimuru human-form feature: gold eyes default only (no hair default, no hair pieces). Commit `feat(race-forms): Rimuru features for the slime line`.
5. Screenshots for owner approval, in the owner's test client where possible (game-automation skill), else DevShots: each slime stage true form (front, side, back three-quarter, with and without default armour, holding a sword), the human form with its defaults (gold eyes) and the hair colour option on the player's own hair, the gallery HAIR and body slots in all three themes. Put them in `docs/superpowers/specs/2026-12-12-stage-3-slime-shots/` (git-ignored copies are fine; list the paths in the report). Full `gradlew test`, GameTests, build, jar into the test client. CHANGELOG. Commit `docs: stage 3 slime reference`.

**Stop after task 5 for the owner's approval.** Stage 4 does not start before it.
