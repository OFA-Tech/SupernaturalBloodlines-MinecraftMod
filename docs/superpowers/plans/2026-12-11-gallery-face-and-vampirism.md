# Gallery: Vampirism face items, eye height, live Face fit preview

**Owner (2026-12-11):** "integrate properly the Vampirism, and facial changes, check each of them and set it as a gallery item. Also the face fit is missing eye height … my character [red eyes sit in the fringe, above the skin's own eyes]. The face fit is not really showing how it affects the player head; it would be nice to have something that shows how it would be."

**Root cause of the screenshot:** the red eyes there are Vampirism's own (`VampirePlayerHeadLayer`, textures `vampirism:textures/entity/vanilla/eyes<N>.png` / `fangs<N>.png`), drawn at Steve's fixed eye and mouth rows. Our Face fit only moves our marks (kakugan, wolf eyes, veins, tusks), so it can never move Vampirism's eyes. And `FaceFit` has row, gap, width and per-eye x, but no eye height (1 or 2 rows), so a 2-row eye can't be matched.

## Decisions (my calls)

1. **We draw Vampirism's eyes and fangs for players ourselves**, fitted to each skin like our marks: a client mixin cancels `VampirePlayerHeadLayer`'s render for players only when our race forms part is on (other entities untouched); our `PiecesLayer`/`FaceMasks` draw Vampirism's eye texture N and fang texture N moved to the skin's detected eyes and mouth (with the player's Face fit), glowing when Vampirism's glow option is on, using the same rule Vampirism uses for when they show (vampire player, not disguised, Vampirism's own client settings respected). If the mixin target is not found the mixin must fail soft (require = 0) and Vampirism keeps drawing.
2. **Vampirism is a gallery group made of items**: slot tabs Fangs, Eyes, Glow. Fangs: one tile per Vampirism fang type (0..6 as Vampirism has), Eyes: one tile per eye type (0..16), each tile a head thumbnail of the player wearing it (fitted), the current one starred; Glow: On / Off tiles. Choosing sends the existing `AppearanceNet.Vampire` payload (no protocol change for this). Shown only to a vampire kind with Vampirism loaded, as now.
3. **Our face marks stay gallery items** in Eyes and Mouth (kakugan, wolf eyes, extra eyes, tusks, …); check each one draws at the fitted position in the thumbnail and on the player.
4. **Eye height**: `FaceFit` gains `eyeHeight` (0 = automatic, 1, 2) as a ninth value; the face finder reports the detected eye height; masks (ours and Vampirism's) draw 1 or 2 rows tall. The codec reads old 8-value data as eyeHeight 0. Wire: 9 bytes, so `AppearanceNet.PROTOCOL` 4 → 5 (server and every player need the same jar). Also widen `RANGE` only if a test skin needs it; keep it 3 otherwise.
5. **Live Face fit preview**: the Face fit section shows a large pixel view of the player's own head front (8×8 face plus hat layer, scaled up to fill the preview box, nearest-neighbour) with what will be drawn on it — Vampirism eyes/fangs (if a vampire) and our marks — plus thin outlines of the detected eye boxes, mouth row and hair line. Every stepper change updates it at once (client-side preview of the fit before the server echoes it is fine). Beside it the 3D preview keeps showing the whole player.

## Tasks

1. `FaceFit.eyeHeight` + finder + masks + codec/stream + protocol 5, with unit tests (old 8-value list → eyeHeight 0; stream round trip of 9; a synthetic skin with 2-row eyes detected as 2; mask draws 2 rows). Commit `feat(face-fit): eye height`.
2. Take over Vampirism's eyes and fangs for players (Decision 1), fitted; a unit test for the pure part (texture N + face map + fit → pixel rows the mask covers, e.g. Steve eyes at row 4 move to row 6 on a skin whose eyes are at row 6). Check in the dev client with a vampire demo that eyes land on the skin's eyes. Commit `feat(vampirism): fangs and eyes follow each skin's face`.
3. Vampirism gallery group as items (Decision 2) and our face marks checked (Decision 3); thumbnails use the head framing. Commit `feat(gallery): Vampirism fangs, eyes and glow as gallery items`.
4. Face fit live head preview (Decision 5) in all three themes. Commit `feat(gallery): live face preview in Face fit`.
5. Full run: `gradlew test`, full GameTests, build, jar into the test client; DevShots for all three themes of: Vampirism Eyes slot, Face fit; compare with the Figma style (same chrome as the other gallery pages); CHANGELOG Unreleased lines (incl. "appearance channel 4 → 5"). Commit `docs: face items and eye height`.

## Constraints

Everything from the stage 1 and v2 plans holds (each theme's own kit, blending off after every blit, ModRefsSourceTest allowlist for new Vampirism references, no copied assets — Vampirism's textures are used by resource location at runtime, never copied).
