# Gallery: tiles are types, the palette is colour (design note, 2026-12-13, round 2)

The owner's requests of 2026-12-13:

- Coloured slot icons.
- The star as a corner badge.
- Werewolf-like eyes, corrected in round 2.
- One tile per type, with colour in the palette.

Round 2 adds four things:

- Eye types only.
- Wings by shape.
- A Custom colour.
- The supernatural flare.

The first two requests are drawing only. This note covers the rest.

## 1. The type rule (pixel structure, with tolerance)

The rule is found from the art, never by hand. `ColourVariantScan` (test code) builds each choice's art. `ColourGroupsTest` keeps `race_forms/colour_groups.json` equal to what the art says, so a new recolour joins its type or the build fails.

**What is compared:**

- **A geometry piece:** its geometry without `tint`, the uv or the pose. The rotation, pivot and origin are compared apart, as the pose. Its pixels are the texels of each cube's box-UV area, decoded through `part_ramps.json`.
- **A body of ours:** the same, plus its accent texture.
- **A face mark:** `FaceMask.paint` on seven face layouts.
- **An eye on a body of ours:** its eight marker shades.
- **A Hair choice:** its colour.

**Same type.** Two choices are the same type when:

- the flags (on top, glow) and the shape are the same;
- the alpha masks agree on 95 % or more of the texels opaque in either;
- the colour layout is the same:
  - a flat mask must be a palette swap with at most 6 % of its texels off (a touched-up texel, a darker pupil);
  - a painted texture may instead have its luminance in the same rank order (Spearman 0.85 or more);
- the colours differ (a repattern in the same colours is a type of its own).

**Pose family.** A pose that moves 5° or 5 px or less is the same type. A raised or swept pose is a type of its own, and its colours are found once for all poses: the swept red and swept dragon wings are one "Swept bat wings" type.

**Groups.** Each piece joins the first earlier type whose head it matches, then each type splits into pose families. The drake's and each one-form body's parts are scanned apart (separate rigs). The bodies, which come from a set, are taken in name order, so the result never changes from run to run.

**Left out on purpose.** The drake's colour slots (Scales, Underside, Membrane): they are colours already, and drake files belong to the other agent.

## 2. Types found (catalog-wide, every race)

| Slot | Types with colours | Tiles before → after |
|---|---|---|
| Body | motes (3), slime bodies (4) | 66 → 61 |
| Hair | the eight hair colours → "Dyed hair" | 8 → 1 |
| Eyes | see the eye types below | 48 → 25 |
| Wings | Bat wings: violet bat, dragon, red bat, dusk | 43 → 39 |
| | Swept bat wings: swept dragon, swept red | |
| Lower | three djinn tail pairs | 17 → 14 |
| Marks | long cheek lines (tear + Milim's long streak), cheek lines (tear short + Milim's streak) | 57 → 55 |
| Horns, Head, Ears, Mouth, Skin, Tail, Aura, Claws, Spines | none within the tolerance | 29, 29, 20, 12, 43, 19, 25, 25, 4 (unchanged) |

**The eye types:**

| Type | Members |
|---|---|
| Round eyes | crimson, violet, rose, Milim's blue, Luminous' crimson, red-gold, gilded slit, Souka's green and yellow-green, three Treyni |
| Slit eyes | Milim's pale slit, Souka's green slit |
| Solid eyes | bright gold, Milim's pale |
| Odd eyes | luminous, swapped |
| Witch eyes | 2 members |
| Ringed witch eyes | 4 members |
| Drake | solid, two-tone |
| Draconic | slit (3 members) |

**Tile names.** Every eye and wing tile is named by its type, and a test fails if one is named after a colour:

- Round, Slit, Solid, Coloured iris, Lined, Lidded and Odd eyes.
- Bat, Swept bat, Raised bat, Folded bat and Small bat wings.

So "Gold eyes" is now "Coloured iris" in gold, "Lined gold" is "Lined eyes" in gold, and "Raised violet wings" is "Raised bat wings".

## 3. The eye model

- **Rows.** Every eye type has an Iris row and a Sclera row:
  - the type's members' colours (picking one wears that member);
  - the slot palette;
  - a Custom swatch with hue, saturation and brightness bars.

  A slit eye's "iris" is its pupil and its "sclera" its ring, as the mask paints them.
- **Stored.** `SlotChoice.tint` holds the iris and the new `SlotChoice.sclera` holds the sclera. A Custom colour is stored as `0x1000000 | rgb`, and -1 is the type's own. Old palette indexes keep their meaning.
- **Drawn:**
  - A face mark is recoloured: `FaceMask.recolour` swaps its iris and sclera pixels, and paints a sclera when the type has none.
  - An eye on a body of ours (the draconic Dragonewt) uses ramps made from the colours (`ShowLooks.customEyes`).
  - A vampire's eyes get the iris as their main colour and the sclera over every sclera pixel.
  - A werewolf's own eyes are the skin's eyes, in the iris (or rank) colour and the sclera.
- **Vampire eyes** (pure vampires) keep the Iris picker (eye colour, dark, white, black) and the Sclera picker (skin, white, black, eye colour, dark), each with a Custom chip.
- **Other slots:**
  - Hair: its type's swatches plus Custom.
  - Every other piece's Colour row: the palette, "own" and Custom.
  - A Custom colour on a painted piece is drawn on that texture's grey ramp (luminance, the brightest made white) times the colour, so the shading stays.
- **Glow.** Unchanged, except for the flare (section 4).

## 4. Werewolf-likes and the flare (owner corrections of 2026-12-13)

**Calm.** Werewolves, hybrids, tribrids and Original kinds pick their eye type, iris and sclera like anyone, Custom included.

- Their own eyes' Iris row starts with "Rank", the rank's colour now, and that is the default. The Sclera default is the kind's own: dark for hybrid kinds (#1821), the skin's for plain werewolves.
- A hybrid kind has no Vampire eyes tile.

**Angry, transformed or flaring.**

| Kind | Iris | Sclera | Glow |
|---|---|---|---|
| Pure werewolf | rank colour | keeps its pick | yes |
| Hybrid kind | rank colour | dark | yes |
| Pure vampire | its own | its own | yes |
| Pure witch (2026-12-14) | violet, or white | her own, or white | yes, the pure vampire's strength |

A pure witch (`EyeLight.kind`: Witch or Siphoner species, no vampire or wolf side; never a tribrid, heretic or hunter) picks her flare in the Eyes slot's "Witch flare" row: Violet iris (default) or White eyes. It is saved in `AppearanceSaved.WITCH_FLARE` (`WitchFlare`, synced, kept through death), sent with `AppearanceNet.WitchFlareChoice` (appearance protocol 13), drawn by `WitchEyes`, and her Supernatural tile wears it always. She has no blood bar, so hunger never lights it.

When the state ends, the picks come back. The pure rule is `EyeLight.now`.

**The flare** (`Flare`, `FlareService`):

- **Triggers:**
  - any supernatural action (our action and wheel dispatch: faction actions, pack powers, Alpha Roar, witch spells, the bite; plus Vampirism's action event, which also fires for Werewolves' actions from their own keys);
  - every sip of Vampirism's feeding and of the hybrid bite;
  - a hit dealt or taken.
- **How long:** each trigger holds the flare 5 seconds.
- **Hunger** holds it while the blood bar is at 6 of 20 or less: Vampirism's blood for a vampire, the hybrid blood bar for a hybrid kind. 6 is the line under which a player can no longer sprint.
- **Sync.** The server sends a flag (`FlareSync`) only on a change, to the player and to players within 128 blocks who have the channel.

**Gallery lines:**

- Hybrid kinds: "When angry, transformed or vamping out, your eyes take your rank's colour and glow."
- Pure werewolves: "…or using a power…".
- Pure vampires: "Your eyes glow when you vamp out."

## 5. Migration

- **No stored id changes.** Every old colour variant is its type plus that member's swatch, and old saves draw as before. A test checks that every old id maps and draws the swatch's colours.
- **`sclera` is optional** in saves (default -1), and a test loads a save from before it.
- **The werewolf-like default is the Rank swatch**, which is what they drew before. The hybrid kind's default sclera is the dark one.
- **Wire.** The appearance protocol is 12, because a slot choice carries the sclera and a FlareSync payload was added. The server and every player need the same jar. The server keeps only a palette index, a `0x1000000 | rgb` Custom colour or raw RGB in a colour slot, and a sclera only in Eyes.
