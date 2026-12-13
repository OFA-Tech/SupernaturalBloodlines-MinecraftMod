# Gallery: tiles are types, the palette is colour (design note, 2026-12-13)

Owner requests of 2026-12-13: coloured slot icons, the star as a corner badge, no eye colour for werewolf-likes, and one tile per type with the colour in the palette. This note covers the last two, which change data and behaviour; the first two are drawing only.

## 1. Colour-variant detection rule

Found from the art, never listed by hand. `ColourVariantScan` (test code) builds each choice's art and compares it. `ColourGroupsTest` checks that `race_forms/colour_groups.json` (what the game reads) still matches the art, so a new piece that is a recolour joins its group, or the build fails.

- **What is compared.** Each choice's art is built as follows:
  - A geometry piece is its geometry JSON without `tint` and the uv. Its pixels are the texels of each cube's box-UV area, cube by cube, decoded through `part_ramps.json`. So two layouts of the same painting compare equal.
  - A body of ours is the same, from `geo/models`, plus its accent texture.
  - A face mark is `FaceMask.paint` on seven face layouts: Steve's; two rows tall; an iris that fills the eye; one-pixel eyes; a sclera on the inside; eyes high on the face; eyes at the face edge.
  - An eye style painted on the drake or the draconic body is the eight eye-marker shades through `ShowLooks.paint`.
  - A drake Scales choice is the whole drake texture through `ShowLooks.paint`, with that choice's start colours.
  - A Hair choice is its palette colour on the player's own hair.
- **Same type.** Two choices are the same type when all of these hold:
  - They have the same non-colour flags: slot, face, on top, drawn in the human form (`catch`), glow, glow pass.
  - They have the same shape: the geometry, or the face-mark kind.
  - The same pixels are opaque, with the same alpha.
  - Their colours are a palette swap: a one-to-one map takes every colour of one to a colour of the other. A piece with a pattern of its own, even a few texels, is a different type.
- **Grouping.** The drake's parts and each one-form body's parts are scanned apart from the shared pieces, because they are separate rigs. Within a list, each piece joins the first earlier group head it is a palette swap of.
- **Not merged.** Show-character features with their own geometry stay separate tiles, and so does any piece with a texel pattern of its own.

## 2. Colour-only groups found (catalog-wide, every race)

| Slot | Groups (first piece = the group's type) | Tiles before → after |
|---|---|---|
| Body | motes, motes_violet | 66 → 65 |
| Hair | hair_gold, hair_cream, hair_black, hair_crimson, hair_blue, hair_green, hair_silver, hair_violet | 8 → 1 |
| Eyes | crimson_eyes, violet_eyes, rose_eyes, treyni_eyes, treyni_eyes_teal, treyni_eyes_deep | |
| | milim_eyes_blue, luminous_eyes_crimson, souka_eyes, souka_eyes_gold | |
| | milim_eyes_slit, souka_eyes_slit | |
| | luminous_eyes, luminous_eyes_swapped | |
| | diablo_eyes, diablo_slit | |
| | witch_eyes, void_eyes_hollow | |
| | witch_eyes_ring, witch_eyes_pupil, void_eyes, void_eyes_slit | |
| | drake: ember_full, ember_white · ember_slit, ember_iris_dark, ember_white_iris | |
| | draconic: dnewt_slit, dnewt_green, dnewt_amber | 48 → 28 |
| Eyes (Vampirism) | the six eye styles (iris colour / white sclera / dark sclera / white iris / full / slit) are one eye with an iris colour and a sclera colour | 6 → 1 |
| Lower | djinn_tail_royal, djinn_tail_wishbound · djinn_tail_sovereign, djinn_tail_ascended · djinn_tail_infinite, djinn_tail_omniversal | 17 → 14 |
| Marks | tear_lines, milim_streak_long · tear_short, milim_streak | 57 → 55 |
| Scales (drake) | midnight, veldora_blue, spot_rows, teal_true (the current drake texture has no spot texels, so all four are recolours) | 5 → 2 |
| Horns, Head, Ears, Mouth, Skin, Wings, Tail, Aura, Claws, Spines, Underside, Membrane | none | unchanged (29, 29, 20, 12, 43, 43, 19, 25, 25, 4, 1, 1) |

**Wings.** No wing pair is a palette swap. These were the closest:

| Pair | Same cubes | Texels that break the swap |
|---|---|---|
| milim_wing_dusk / milim_wing_violet_bat | yes | 40 of 3408 |
| souka_wings ("Red bat wings") / milim_wing_violet_bat ("Violet bat wings") | no: the pose differs | 48 |
| gabiru_wings / souka_wings | yes | 856 |
| milim_wing_violet_arch ("Raised violet wings") | | a different pose (geometry) |

By the rule, every wing stays its own tile. Merging these pairs would need a hand-picked tolerance, which is the owner's call (see the report).

## 3. The eye model

- **Types.** One tile per Eyes group above, plus every eye piece that is alone: Hinata's lined eyes, the sockets, extra_eyes, eye_stalk, wolf_eyes, kakugan and so on.
- **Which tile shows.** A group's tile shows the member the player wears. Otherwise it shows the race's default member, otherwise the first member the tree offers. Picking the tile keeps the current colours.
- **Iris and sclera** for a face eye painted in its own colours (FACE_PAINTED):
  - Two colour pickers. Their swatches are the iris colours and the sclera colours of the group's members, then the slot palette.
  - The iris is the colour the mask paints in the iris columns, and the sclera the colour in the sclera columns, read on Steve's layout. (On a slit eye the "sclera" pixels are the coloured ring and the iris pixel is the slit.)
  - The mask is painted as the member's own, then those two colours are swapped for the chosen ones.
  - If the two colours chosen are exactly some member's own, the stored choice is that member with no colour. So picking "green" on Souka's eyes stores `souka_eyes`, as before.
- **Stored.** `SlotChoice.tint` holds the iris, and a new `SlotChoice.sclera` holds the sclera. An explicit colour is `0x1000000 | rgb`, and -1 means the type's own colour. A tint below the palette size keeps its old meaning, a palette index for the tinted face eyes, so no old value changes.
- **Tinted face eyes.** The witch and void eyes, gold_eyes and wolf_eyes keep their one Colour row, which is the iris. The member swatches come first.
- **Drake and draconic eyes.** These are painted with four-shade ramps on the body. The iris picker (the inner cube) and the sclera picker (the outer cube) offer only the members' own ramps. Only a pair that is a member can be picked, so the body's paint code is unchanged.
- **Vampirism eyes.** One "Vampire eyes" tile.
  - Iris picker: eye colour, dark eye colour, white, black.
  - Sclera picker: skin, white, black, eye colour, dark eye colour.
  - Each valid pair is exactly one stored Vampirism eye number (`style * 2 + dark`):

    | Iris | Sclera | Style |
    |---|---|---|
    | eye colour | skin | IRIS |
    | eye colour | white | IRIS_WHITE |
    | eye colour | black | IRIS_DARK |
    | eye colour | eye colour | FULL |
    | white | eye colour | WHITE_IRIS |
    | black | eye colour | SLIT |

    "Eye colour" is the own or the dark colour.
  - Picking white or black for the iris sets the sclera to the eye colour. Picking skin, white or black for the sclera sets the iris back to the eye colour.
  - The old "Own colour / Dark" row is now the two eye-colour swatches.
- **Glow.** Unchanged: the vampire Glow box, the werewolf Rank glow box, and the glow layer of the glowing types.

## 4. Werewolf-likes

Werewolves, hybrids, Original hybrids and tribrids (the werewolf-like test the eye draw already uses) always show their rank colour (#1821). In their Eyes slot:

- **Removed.** The iris and sclera pickers, the Colour row, the member swatches, the Vampirism eye tile with its pickers (EyeLight already draws IRIS_DARK in the rank colour for hybrid kinds in the human form, so a style changed nothing), and every race tile whose type paints the eye colour (FACE_PAINTED and FACE_TINTED eye marks).
- **What stays.**
  - Eye pieces with geometry of their own, which add eyes rather than colour them: extra_eyes and eye_stalk.
  - The draconic and drake eye types (slit and solid), whose tiles keep the member's own colour.
  - The Rank glow or Glow box, which only lights the rank colour.
  - A one-line note: "Your eyes show your rank's colour."
- **The draw.** The world draw skips a FACE_PAINTED eye mark on a werewolf-like, so an old saved choice cannot paint over the rank eyes.

## 5. Migration

- **Stored data.** No stored id changes. Every old colour variant id is that type plus a preset colour: the group's head plus the member's own colours. A member id with no colour override is the canonical way to store that pair, so old saves and current choices draw exactly as before.
- **The table.** `colour_groups.json`: member → group, and each member's swatch colours. The Vampirism eye number maps to (iris, sclera) and back by the table in section 3.
- **Tests.**
  - Every old id maps to a group and a swatch. Picking that swatch on that type stores the same id. Its drawn colours, the face-mask pixels and the eye ramps, equal the colours the swatch shows.
  - All twelve Vampirism eye numbers survive the round trip.
- **Wire.** The protocol rises from `11` to `12`, because `SlotChoice` gains `sclera` (one more VarInt). In saves, `sclera` is optional with a default of -1, so old saves load unchanged.
- **Unchanged.** The filters (Race, Style, Starred, Worn, Glows), one tile per piece, the starred race-look rule (#1789, #1827, #1830: the starred tile is what Reset gives, now shown as its type's tile) and merged-line sharing.
