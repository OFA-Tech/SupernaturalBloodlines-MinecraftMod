# Cosmetic gallery v2: check against the Figma frames (2026-12-11)

Shots: `run/screenshots/devshots/` (DevShots, `-Dsupernaturalbloodlines.devshots=<theme>:<page>`, scales 2 and 4, demo = a Hybrid Beastfolk in the dev world; the True Dragon of the Figma frames is the demo's form state, the preview is the real dev player). Figma PNGs: `.superpowers/sdd/2026-12-11-cosmetic-gallery-v2/figma-{grimoire,blood_moon,tensura}.png`.

Pages shot for each theme (`<theme>-<page>-s2.png` and `-s4.png`): `appearance` (Human form, Horns), `appearance_true` (True form), `appearance_face`, `appearance_vampire`, `appearance_lizard` (a creature true form: the Lizardman, true form chosen).

## Main shots

| Theme | Scale 2 | Scale 4 |
|---|---|---|
| Grimoire | `run/screenshots/devshots/grimoire-appearance-s2.png` | `run/screenshots/devshots/grimoire-appearance-s4.png` |
| Blood Moon | `run/screenshots/devshots/blood_moon-appearance-s2.png` | `run/screenshots/devshots/blood_moon-appearance-s4.png` |
| Tensura | `run/screenshots/devshots/tensura-appearance-s2.png` | `run/screenshots/devshots/tensura-appearance-s4.png` |

Other shots: `*-appearance_true-*`, `*-appearance_face-*`, `*-appearance_vampire-*`, `*-appearance_lizard-*` (same folder).

## What matches (structure)

Grimoire (left page / right page): title, "<race> · <form>", saved look at the top right (click cycles the ten); the player in a large card beside the Forms list (a row with a dotted leader per form: Human form, True form, each Werewolf form, Face fit, Mimicry when owned; the chosen row marked with the accent); Preview with: Armour checkbox; a rule; Your Fit with leaders and "< 0 >" steppers, "Hide helmet under it", "Reset to race default". Right page: group tabs (Your race / Vampirism / Werewolves), slot tabs, slot title with the variant count, 4-column tiles each with a live thumbnail of the player wearing that variant, name and a "Race look" line, the colour row (eight swatches and a crossed "own colour"), one line about the variant, and at the foot the wax seal APPLY with "Save as a new look" and "Saved looks: N of 10".

Blood Moon: title and race line top left, saved look top right, the form pills over the middle, left card (Your race slot rows with their values, Vampirism, Werewolves, Your Fit), the player in front of a moon disc with a tick ring, right card (slot title with count, 2-column thumbnail tiles, colour row), the bottom bar (variant name, its line, "Save as a new look", primary "Apply").

Tensura: title bar "Status · Appearance", form tabs across the stage, the player in a framed card at the left with the Your race list in a card under it, the tile grid in a card in the middle (4 columns, a tip line under it), the info pane at the right (SLOT, name, line, FROM, SEEN BY, Saved look stepper, Your Fit · only you, Colour, "Save as a new look", "Apply").

Face fit, Mimicry, Vampirism and Werewolves are drawn inside the hub in each theme (Face fit and Vampirism shots included); `AppearanceRedirect` now opens the hub on the matching group; `AppearanceStudioScreen` is deleted.

Lizardman (creature true form, `*-appearance_lizard-*`): the slot list shows greyed with the note "Your true form is the Lizardman body. Its own variants come with the true-form bodies." Human form of the same race offers every slot.

## What still differs

- **Art.** Figma's painted character, the painted horn pictures and the "Veldora" names are not there: the thumbnails are the live player (head zoomed) wearing the placeholder pieces, so tiles of one slot look alike until stage 3 brings art. Tile names are cut with an ellipsis in a narrow tile ("Larg…").
- **Not in the data, so left out:** "Show look: Veldora ★" line, the "Show look" sub-line, "Tensura addon" marks on tiles, the "Sword and shield" and "Walking" preview toggles, scroll-to-zoom on the preview (only "Drag to turn"), the "Other mods" shortcuts in Tensura's left column (the theme's own page list is there instead).
- **Saved look selector.** Figma shows a dropdown arrow; ours cycles the ten on a click (Tensura: a "< 3/10 >" stepper in the pane).
- **Blood Moon / Tensura form tabs** also hold Mimicry and Face fit (Figma shows only Human, True and Werewolf forms).
- **Scale 4 (480 x 270 GUI)** is cramped like every hub page: the Grimoire's left page keeps Your Fit under a scroll (the Reset link is below the fold), its right page scrolls under the seal; Blood Moon's lists scroll inside their cards; Tensura's pane drops the line, FROM/SEEN BY and the colour row when they do not fit, and the left list scrolls.
- **Preview of a creature body.** The dev world has no Lizardman body to draw, so the preview of the Lizardman shot shows the player; the greyed list and the note are what the shot checks.
- **Moon disc** is a soft disc and the theme's tick ring in the accent colour (the theme's own moon emblem needs its model, which the gallery draws itself).
