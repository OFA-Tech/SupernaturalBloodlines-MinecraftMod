# Art style guide

Written in cosmetic gallery stage 3 and applied by every later stage. It covers the bodies (our own creatures drawn in a player's place) and the pieces (horns, wings, tails, marks) made in Blockbench (`tools/art/blockbench`). Owner approval of the Slime line (stage 3) comes before any other line gets new art.

## Rules

1. **Texel density.** One texture pixel is 1/16 of a block, the same as the player skin. A piece on the head has the head's density; a body is drawn at the size of the creature's hitbox with the same density. No cube face is stretched: its texture rectangle is the cube's size in pixels.
2. **Palette.** One palette per family: one ramp of four shades (highlight, light, base, shade), light to dark. Every colour on the family's art is one of those four, plus the eye colour. Textures of pieces are neutral grey and take their colour as a tint (`RaceLook.tint`); a body whose colours are the point (the slimes) is painted in its ramp and takes a white tint. **Recorded exceptions (painted pieces, white tint, no Colour row):** the harpy wings, and the djinn crowns (`PieceNames.PAINTED_PIECES`), whose gold and gems are the point of a rank; they may become a grey metal ramp plus an accent gem layer later.
   **Owner rule (2026-12-12): all new art is grey with tint, and the defaults reproduce the intended colours.** Wolf line bodies (stage 6, `rf_specs_wolves.js`) are grey ramps whose default tint is in the body's geometry (`"tint"`), one tint per line; a gallery-picked body draws with its own tint, not the race's (`RaceLook.onChosenBody`). Where one tint cannot carry two hues (a lava mark on a charcoal coat), the marks take the line's hue. The older own-colour bodies (Ranga's wolves, the storm drake, the 4E spirit bodies) are painted in their own colours with a white tint and have no Colour row; they are the only exceptions.
   A body made of several materials (the storm drake: scales, plates, sail, ivory, ribs) carries one four-shade ramp per material, still four shades each. The darkest rib and spine shade (`#0a1020`) is the darkest shade of its ramp, not an outline, and is not pure black.
3. **Outlines.** Never pure black. An outline is the shade one step darker than what it borders (the darkest shade of the ramp at the lowest). **Exception: the slime's two eyes** are pure-black ovals (`#101018`): they are the slime's iconic feature, and nothing else on a slime is black.
4. **Light** falls from the top left: the highlight sits on the top and left of every form, the shade on the bottom and right. The renderer lights each cube face by its direction on top of this, so textures stay flat-lit.
5. **Bones.** At most 30 bones per body (today's largest is the scorpion with 30; the average is 17). A body's bones move by their names (`BoneMotion`): `head`, `leg_fl/fr/bl/br`, `leg_l1..`/`leg_r1..`, `wing_*_l/_r`, `tail*`, `stalk*`, `spin*`, `hover`. A body with no legs moves by `hover` and the bones under it.
6. **Animations.** Every body supplies what its bone names give it: idle (`hover`, `tail*`, `stalk*`), walk (legs, or the hop for a body without legs), attack (a squash or a lunge). Fly or swim where the form can. Anything else is a new bone name added to `BoneMotion` with a test.
7. **Armour and weapons.** Every piece is checked over the default armour set (iron) and with a held sword and shield before it is accepted. A piece must not clip through the armour it is worn with, or hide it. A body is checked for where a held item sits (`held` in `looks.json`).
8. **Variants.** A slot a show race offers has the show look plus at least two real alternatives (a different shape, not a recolour) and "none" where the slot is optional. Colour is the tint palette.
9. **No characters' hair, no characters' skins.** A human form takes features only (horns, special eyes, scales, marks, ears, tails, wings), never a character's hair and never a whole skin (owner, 2026-12-11 and 2026-12-12). The Hair slot is the player's own option: a recolour of their own hair.
10. **Our own art.** Nothing is copied from an addon or any other mod. A model of an addon is only ever offered as an extra variant read from the installed addon at run time.

## Slime palettes

The Slime line is the reference: Rimuru in *That Time I Got Reincarnated as a Slime*. True form: a soft droplet, slightly translucent, lighter on top, two simple black oval eyes, no mouth (a smile only when happy).

| Variant | Highlight | Light | Base | Shade |
|---|---|---|---|---|
| Droplet (Slime, Rimuru blue) | `#D4F5FF` | `#8AD8F5` | `#46AEEA` | `#2A7FC4` |
| Metal slime (polished silver) | `#F4F7FA` | `#C6CED6` | `#8F9AA6` | `#5D6874` |
| Demon slime (deep blue) | `#6F8CE0` | `#4560C0` | `#2B419A` | `#182766` |
| God slime (pale gold-white) | `#FFFCEE` | `#F8EBB4` | `#E6CC82` | `#BC9A52` |

Eyes: `#101018`, two ovals of 2 by 3 pixels with a one-pixel highlight in the top-left of each in the ramp's highlight. Body bodies are translucent (alpha about 85 per cent on the base, the highlight opaque).

## Human-form features of the Slime line

Rimuru's human form takes his **gold eyes** and nothing else (no hair, no horns). The gold eyes are the default of the Eyes slot for new players and after "Reset to race default"; nobody's saved look changes.

## Checks before a piece or body is accepted

- Screenshots from the front, the side and the back three-quarter, with and without the default armour, and holding a sword.
- Crouching on a floor in view: the body bends or stays on the floor, never sinks.
- The gallery tile and the 3D preview in all three hub themes.
- Unit tests for any maths; the asset tests (`PiecesAssetsTest`, `PieceModelsTest`) pass.
