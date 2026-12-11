# Cosmetic Gallery v2 (fix stage 1 to match the approved design) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans. Steps use checkbox (`- [ ]`) syntax.

**Goal:** Make the in-game Appearance gallery work for every race and look like the three approved Figma frames, and move every Appearance section (Face fit, Mimicry, Vampirism, Werewolves) into the hub so the old vanilla-style studio screen is never shown.

**Why (owner test, 2026-12-11):** a Lizardman (human-like) saw "This form has no pieces you can change" in both forms; Face fit opened the old grey studio screen; the hub page looked like a settings list, not the Figma design.

**Root cause of the empty page:** `SlotLooks.offered` only offers slots the race's own look already uses (True form) or a catch piece (Human form). Lizardman's look is a creature copy (`looks.json` family `lizardman` has `creature` and no `pieces`), so both forms offered nothing. The drawing side (`FormLooks`) uses the same rule, so both must change together.

**Spec:** `docs/superpowers/specs/2026-12-11-cosmetic-gallery-design.md`. **Look:** the Figma frames, exported to `.superpowers/sdd/2026-12-11-cosmetic-gallery-v2/figma-{grimoire,blood_moon,tensura}.png` (file `USFBf74c4I2BWDyfmRxFZO`, frames 143:2, 146:2, 148:2). Builds on stage 1 (`docs/superpowers/plans/2026-12-11-cosmetic-gallery-stage-1.md`, commits 483b8e93..ef07c54e).

## Global Constraints

- Everything from stage 1's Global Constraints still holds (no new art, migration keeps looks, server cleans everything, protocol 4 unless a payload changes — then 5, ten saved looks, fit and tint ranges, max 4 pieces).
- Each theme draws the gallery with its own kit, the way its other pages do: Grimoire with `BookKit` (leaders, seal, link, chips, cards), Blood Moon with its stage pieces (pills, cards over the sky, round rails), Tensura with its status-window panels and brackets. No hand-picked colours.
- Every GUI blit turns blending off afterwards (`BlendRestoredScanTest`).
- Owner rule: no per-task reviewer; tests, full GameTests, jar in the test client, and screenshots compared side by side with the Figma PNGs before reporting.

## Decisions (my calls, recorded for the owner)

1. **Which slots a form offers.** Human form: every slot that has catalog pieces, for every race (a human-like race wears what it picks on its own body). True form: the same when the race's true form is drawn on the player (pieces look); when the true form is a creature or one of our bodies, the slot list still shows, greyed, with the line "Your true form is the <name> body. Its own variants come with the true-form bodies." (stage 4). One rule in `SlotLooks.offered`, used by the gallery and by `FormLooks`.
2. **Thumbnails without new art.** Each variant tile renders the player wearing that tile's choice, framed on the slot's body part (head slots: the head, three-quarter view; wings, tail, lower body: the whole body from behind three-quarter; skin and aura: the whole body). Done with a one-frame drawing override in `FormLooks`, not by changing the player's real look.
3. **Choices apply on click** (as stage 1). The primary button (Grimoire's wax seal "APPLY", Blood Moon's and Tensura's Apply button) applies the selected saved look; "Save as a new look" saves into the next empty of the ten (or the selected one when all are full).
4. **The old studio screen is retired.** Face fit, Mimicry, Vampirism and Werewolves are drawn in the gallery. `AppearanceRedirect` (which sends Vampirism's and Werewolves' appearance screens to us) opens the hub's appearance route instead. Delete `AppearanceStudioScreen` and what only it used.

## Layout (all three themes, from the Figma frames)

- **Left column / left page:** title "Appearance", the line "<race> · <form>", the saved-look selector at the top right ("Storm Lord · saved look 3 of 10 ▾", cycling the ten). A large preview (about half the column's width, at least 60% of its height) beside the **Forms** list: one row per form the player has — Human form, True form, Werewolf forms, Mimicry, Face fit — each with a dotted leader (Grimoire) or a right-aligned value (others) saying its state ("wearing", "dragon", "3 shapes", "auto"); the selected row is marked with the accent. Under it **Preview with**: Armour (checkbox). Below a rule: **Your Fit** rows Up, Forward, Size as "‹ 0 ›" steppers and "Hide <helmet> under it ✓ yes / no", and the "Reset to race default" link.
- **Right column / right page:** group tabs "Your race · Vampirism · Werewolves" (only those the player has; a group not available greyed), then the slot tabs of the group (Hair, Horns, Head, Ears, Eyes, Mouth, Skin, Wings, Tail, Aura, Lower; the empty Hair tab is hidden until stage 3), the slot title with the variant count on the right, the tile grid (4 columns, 3 when narrow; each tile: thumbnail on an inset, name, a sub-line for the race look "Race look"/"None"), the colour swatches (8, plus "own colour" as a crossed swatch), a one-line description of the hovered or chosen variant, then the Apply button and "Save as a new look" with "Saved looks: N of 10".
- **Face fit** selected in Forms: the right side shows the eye and mouth steppers, the found-or-not note and "Back to automatic" (ported from `AppearanceStudioScreen.buildFace`).
- **Mimicry** selected: the right side shows the creature tiles (ported from `buildMimicry`/`renderTiles`), with the search box.
- **Vampirism / Werewolves** group tabs: slots are that mod's options (Vampirism: fangs, eye colour, glowing eyes; Werewolves per form: skin, eyes, glowing eyes), drawn as tiles/steppers with the same chrome; they send the existing `Vampire`/`Wolf` payloads.
- Blood Moon: left card = Forms + slot list of the current group; the preview stands in front of the moon in the middle; right card = the 2-column tile grid; the bottom rail holds the description, "Save as a new look" and "Apply" (see the PNG). Tensura: left = the page list (unchanged), middle = preview, forms and the grid, right info pane = show look, source, Your Fit, colour (see the PNG).

---

### Task 1: One rule for offered slots, used by drawing and gallery

**Files:** `core/appearance/SlotLooks.java`, its test; `parts/raceforms/client/body/FormLooks.java`; `parts/supernatural/client/studio/StudioHooks.java` (or wherever `RacePieces` is filled) to also say whether the true form is drawn with pieces.

- [ ] Test first (`SlotLooksTest`): `humanFormOffersEverySlotWithPieces` (any race, even one with no pieces → every slot except HAIR); `trueFormWithBodyOffersNone` and `trueFormWithPiecesOffersEverySlotWithPieces`.
- [ ] Change `offered(...)` to the rule in Decision 1 (signature gains `boolean trueFormOnPlayer`; `humanBodied` no longer matters for slots — keep it for which race pieces show by default).
- [ ] `FormLooks.update`: compute choices and resolve **before** deciding the entry is empty (a human-form player with no catch pieces but a chosen horn must get an entry). Keep today's drawing for players with no choices (stage 1 test `legacyHiddenAndShownUnchangedWithNoChoices` must still pass).
- [ ] `gradlew test`; commit `fix(appearance): every slot is offered where pieces can be worn`.

### Task 2: Thumbnails

**Files:** `parts/raceforms/client/body/FormLooks.java` (a thumbnail override: `FormLooks.drawing(UUID, Entry)` set around one GUI render and read first by `of(UUID)`), a new `parts/supernatural/client/hub/page/GalleryThumbs.java` (renders the player into a rect with a framing per `Slot`, scissored to the tile, using the same entity draw as `PreviewPane`).

- [ ] The override never leaks: set and cleared in a try/finally around the one entity draw; unit-test the framing table (`Slot` → head/body/back) in a small pure helper.
- [ ] Commit `feat(gallery): live thumbnails of each variant`.

### Task 3: The gallery per theme, matching the Figma frames

**Files:** split `GalleryPanel` into `GalleryState` (the shared state and actions: form, group, slot, look, yaw, hover, send) and three views: `BookGalleryPage` (Grimoire), `StageGalleryPage` (Blood Moon), `TensuraGalleryPage` (in `parts/supernaturaltensura/client`, beside the theme's other pages). `HubThemeViews` gains `default HubPageView appearance() { return HubPages.appearance(); }`, each theme returns its own; `HubScreen.currentView()` asks the theme. Port Face fit, Mimicry, Vampirism and Werewolves sections from `AppearanceStudioScreen`; point `AppearanceRedirect` at the hub route; delete `AppearanceStudioScreen` and `AppearancePanel` leftovers. Lang keys for every new text under `supernaturalbloodlines.studio.gallery.`.

- [ ] `GalleryModelTest` grows: forms rows (Human, True, each Werewolf form, Mimicry, Face fit — only those owned), group tabs (Your race always; Vampirism when a vampire; Werewolves when it has a wolf form), slot tabs per group.
- [ ] DevShots: pages `appearance` (Human, first slot), `appearance_true`, `appearance_face`, `appearance_vampire` for each theme; add a demo race with a creature true form (a Lizardman) to check Decision 1's note.
- [ ] Run the shots at GUI scales 2 and 4. **Put each shot beside its Figma PNG** (read both images) and fix every difference in structure: what is on which side, the preview size, the forms list, the tile grid with thumbnails, the colour row, the fit block, the Apply/Save placement. Differences that are only art (Figma's painted thumbnails and character) are expected. List what still differs in `docs/superpowers/specs/2026-12-11-cosmetic-gallery-v2-check.md` with the shot paths.
- [ ] Commit `feat(gallery): each theme draws the gallery like its design; the studio moves into the hub`.

### Task 4: Full run and hand-off

- [ ] `gradlew test`, full GameTests, build, jar into `C:\Users\caiom\curseforge\minecraft\Instances\OFA - Holy Packs (Client)\mods` (replace the old jar only).
- [ ] CHANGELOG "Unreleased": the gallery works for every race; Face fit, Mimicry, Vampirism and Werewolves are in the gallery; tiles show thumbnails.
- [ ] Commit `docs: gallery v2`.
