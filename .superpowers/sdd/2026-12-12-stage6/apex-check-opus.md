# Stage 6, Package 5 (apex races) check

Checker: Claude Opus 5.5, an independent check of the lead fixer's work. Worktree `s6-apex`, branch `feature/cg-s6-apex` at 4795d19c. I reviewed the commits 3299d909, 6551d824 and ab85567d, on top of the builder's 25c5e3a8..44e836ab.

What I read:
- Plan Package 5.
- `apex-report.md` and the lead's own `apex-check.md`.
- The diff of `ShowData`, `ShowLooks`, `FormLooks`, `ShowLooksTest` and `PiecesAssetsTest`.
- The 9 apex race entries and shows in `show_looks.json`.
- The palette, tint and bone count of all 30 new piece textures, read with a script.
- At full size: `s6a_sheet_apex.png`.
- On contact sheets: all 9 Grimoire gallery shots, and 8 scene shots (elder vampire front and close, hunter front, void quarter, moonblood back, witch back, primordial vampire close, alpha close).

**Tests:** the newest test XML in the lead's worktree (`s6-apex-lead`) is from 22:53, after the last code commit at 22:42 and the shots commit at 22:50. The branch was moved to those same commits, so the run counts. The XML in `s6-apex` itself (20:13) is stale and irrelevant. I did not re-run gradle.

These are our own races, so I judged them on whether they read at a glance and fit TVD, Originals and Legacies lore, against the style guide and the 4A bar. Canon sheets do not apply.

## Verdict: FIXES NEEDED

0 must, 3 should and 5 nice.

The lead's core fix is right: the builder had set the defaults under the TRUE form, which the one-form apex family never draws. They are now HUMAN-form defaults with real body pieces. Seven of the nine races read at a glance and differ from each other:
- the alpha's brown fur mane, ears, tail and amber eyes;
- the witch's violet rune ring;
- the moonblood's pale moon behind the head;
- the primordial hybrid's dark ruff and blood pool at the feet;
- the primordial vampire's crown and blood motes;
- the tribrid's three gold rings with orbs;
- the void siphon's purple tendrils.

The problems are:
- the elder vampire's default is generic bat wings rather than TVD;
- the hunter is still a patterned sleeve;
- the void tendrils read as debris.

## Owner rule: grey ramps with default tints

**Met.**
- All 30 new textures are pure grey with four shades (105, 155, 205 and 240), no colour pixels and no black.
- Every geometry has a coloured `tint` (the mane `#8a6a48`, blood `#a0142c`, moon `#bfd4ff`, tribrid `#e8d49a`, void `#7a3aff` and so on). Glow is set on the motes, mist, moon, rings and witch pieces.
- The shared grey pieces that the races reuse (ears, tails, leather wings, orbs, the moon ring) get their race colour from the new `tints` map.
- No piece renders grey in any shot.

## The new `tints` field (`ShowData.Race`, `ShowLooks.tints`, `FormLooks.coloured`)

**Sound.**

How it works:
- `coloured()` adds a `PieceRef(name, rgb)` for each race tint to the "race pieces" list that `SlotLooks.resolve` reads colours from.
- A chosen piece then takes the race's colour unless the player picked a swatch.
- A piece the race already wears keeps its own tint, so no current look changes.

Scope:
- It is applied only on the family-less HUMAN path, which is the apex path.
- On a race with a family, the tints would silently do nothing (nice 4).
- `ShowLooksTest` pins one value (the alpha's ears) and that a race with no tints gets none.

Merge risks:
- `Race` gained a record component. No other branch constructs `Race` today, but the 4E branch also edits `ShowData` (`starred`).
- Nothing checks that each tint key names a piece the race's show offers, so a typo would silently do nothing (nice 4).

## Gallery: each race's own piece first

**Yes.** In every gallery shot the race's default is the first, starred tile:
- Ancestral runes;
- Long hybrid claws;
- Crimson eyes;
- Moon disc;
- Tribrid sigil;
- Hunter's mark (full arm);
- Wolf tail;
- Leather wings;
- Void tendrils.

Each is followed by two alternatives and None. The test asserts at least three choices in every default's slot.

This branch is based on 44e836ab, before the 4E gallery changes (`resetsToNone`, race tile first, `givesLook`). After the merge, re-shoot one apex gallery (nice 8).

## Race by race

| Race | Read and lore fit |
|---|---|
| Alpha primeval | Strong. Fur mane, wolf ears, wolf tail, claws and amber eyes fit a TVD alpha (golden eyes, the turn). Clearly the "wolf" apex. |
| Ancestral witch | Strong. A violet rune ring at the chest and an arcane ring behind the head fit the Originals' ancestral magic. |
| Elder vampire | **Off-lore** (fix 1). The near-black bat wings dominate every view, but TVD and Originals vampires never have wings. The high collar barely shows behind the wings. |
| Eternal hunter | **Weak** (fix 2). From the front it is a red-and-white checked sleeve that reads as a patterned shirt. The brow brand is not visible at normal distance, and with armour nothing at all is left. The TVD Hunter's mark is a dark ink tattoo that spreads up the arm, not red. |
| Moonblood hybrid | Good. A pale moon disc behind the head, gold eyes and claws. It is a clear "moon" race. From the back the crescent reads well. |
| Primordial hybrid | Good. A dark ruff, a blood pool at the feet, long claws and gold eyes. The ruff touches the face corners up close (reported). |
| Primordial vampire | Good. Crown, floating blood motes and crimson eyes with veins. The crown is a fair "first of the line" mark for the Originals' king. |
| Tribrid ascendant | Strong. Three gold rings in a gyroscope above the head with three orbs fit Hope's three natures, and the look is clearly apex. |
| Void siphon | Fits as a theme (siphoners drain magic), but the tendrils read as debris (fix 3). |

Distinctness: no two looks share a silhouette, and a test pins it. The closest pair is the witch and the moonblood, which both have a ring or disc behind the head (nice 5).

Against the 4A bar: the pieces are simple, mostly one bone with a few cubes, but they are clean, lit from the top-left and do their job. The mane, rings, moon and blood pool are at the bar. The tendrils and the hunter's mark are below it.

## Fix list

1. **should**: elder vampire default (`show_looks.json` `supernaturalbloodlines:elder_vampire`); shots `real_elder_vampire*`.

   **Wrong:**
   - `wings_leather` is the main feature, but TVD, Originals and Legacies vampires have no wings. This is a generic fantasy vampire.
   - The `elder_collar` that should carry the "elder" read is hidden behind the wings and dark on dark.

   **Do:**
   - Make the default the aristocratic elder: `elder_mantle` (or the collar enlarged into a standing mantle with a lighter inner lining), crimson eyes, and the vampire face that TVD shows (dark veins under the eyes; `blood_veins` exists).
   - Keep the wings as an offered option, not a default.
   - Ask the owner, since wings may have been a deliberate choice.
   - Re-shoot.

2. **should**: eternal hunter (`hunter_mark*`, `hunter_brand*`); shots `real_eternal_hunter*`.

   **Wrong:**
   - The mark is a red and white checker over the whole sleeve, so it reads as clothing.
   - The brand is invisible at normal distance.
   - With armour the race shows nothing.
   - The owner's apex rule is that a race reads at a glance from its whole body.

   **Do:**
   - Repaint the mark as a dark-ink tattoo (near-black tint, as in TVD), with clean branching lines climbing from the wrist to the shoulder. It should not fill the sleeve.
   - Add one body piece a hunter would carry, so the race reads with a chestplate too. For example, a bandolier of wooden stakes across the chest or a stake holster at the hip. Make it a default and offer None.
   - Make the brow brand at least 3×3 px.
   - Ask the owner about the bandolier.

3. **should**: `void_tendrils`; shots `real_void_siphon-quarter`, `-side`.

   **Wrong:** from the side and three-quarter the tendrils are separate purple sticks and squares scattered around the back. They read as debris or particles, not tendrils.

   **Do:**
   - Build 3-4 continuous tendrils from the shoulder blades, each 4-5 tapering segments that curl outward and up, as the dragon's tail is built.
   - Keep `void_rift` as the scattered shards.

4. **nice**: `tints` validation and scope.

   **Wrong:**
   - A tint key that is not in the race's show does nothing silently.
   - Tints only work on family-less races.

   **Do:** add a `ShowDataTest` case that every race's `tints` key is offered by its show, and note the family-less scope in the `ShowData.Race` Javadoc.

5. **nice**: moonblood and witch from the back.

   **Wrong:** both show a ring or disc behind the head.

   **Do:** give the moon disc a filled pale face (a soft glow plate inside the crescent), so the moonblood reads as a moon, not a second ring.

6. **nice**: primordial vampire Eyes tiles.

   **Wrong:** the default `luminous_eyes_crimson` and the plain `crimson_eyes` both label as "Crimson…". The default is also a variant of Luminous Valentine's show piece, from another show, used as a TVD race default.

   **Do:** default to `crimson_eyes` and offer the Luminous variant. Or keep it, but give it a distinct name such as "Glowing crimson eyes".

7. **nice**: primordial hybrid ruff.

   **Wrong:** the side tufts touch the lower face corners up close (reported).

   **Do:** pull them 1 px back.

8. **nice**: merge notes.

   **Wrong:** these points are not yet in the report.

   **Do:** add them:
   - `ShowData.Race` gains `tints`, and the 4E branch also edits `ShowData` (`starred`).
   - The `DevScene` `quarter` line is identical to the s6-bodies one.
   - The base predates the 4E gallery changes, so re-shoot one apex gallery after merging.
   - `rf_offline.js` is shared with the dolls and bodies branches; take the dolls version, which has `--check`.

## Round 2

I reviewed only 456cce54. What I read:
- The report's "Opus check fixes" section and its merge notes.
- The `show_looks.json`, `ShowData` and `ShowLooksTest` diff.
- The palette and tint of the new and changed textures (daylight rings, collar, hunter mark, tendrils, moon disc), read with a script. All are grey four-shade ramps with a coloured tint.
- At full size: the rebuilt `s6a_sheet_apex.png`.
- 3× crops of the elder vampire (front, three-quarter, close, back), the hunter (front, close) and the void siphon (side, three-quarter).

The test XML is from 23:21, after the commit at 23:20. I did not re-run gradle.

### Verdict: FIXES NEEDED

0 must, 1 should and 3 nice.

| # | Result |
|---|---|
| 1 should (elder vampire) | **Fixed for lore.** Wings, tendrils and claws are gone from its defaults and its offer, and a test pins "no Wings piece". It now has a tall flared collar with lapels, red eyes with dark veins under them (the TVD vampire face), an ashen pallor and a lapis daylight ring. This is a TVD elder. The cost is that the whole-body read is now quiet (nice R2-2). |
| 2 should (hunter) | **Fixed.** The mark is near-black ink line work up the arm and along the collarbone, no longer a patterned sleeve. The brow brand is a glowing orange diamond with a cheek mark, and it shows under an iron helmet. The bandolier I suggested was not added; it was an owner question (nice R2-3). |
| 3 should (void tendrils) | **Fixed.** Four chained, tapering tendrils with a glowing core curl from the shoulder blades and read as tendrils from the side and three-quarter. The crosses floating above the head are the `void_rift` shards, which is intended. |
| 4-8 nice | **Fixed.** A test checks the `tints` keys, and the Javadoc notes the family-less scope. The moon disc is now filled and reads as a moon from the back. The primordial vampire defaults to `crimson_eyes`. The ruff moved back. The merge notes are written. |

### The daylight ring in the Claws slot: yes, confusing enough to fix (R2-1)

On an elder vampire the gallery tab reads "Claws", and its tiles are "Daylight ring", "Left-hand ring" and "Signet". A player looking for the ring will not open "Claws", and a player who opens "Claws" finds jewellery.

The slot itself is the right technical home: it draws at the hands, has no armour hide, and no other slot fits. So the fix is the label, not a move.

### Remaining fixes

R2-1. **should**: slot label for the elder vampire's ring.

**Wrong:** the tab and the slot header read "Claws" for rings.

**Do:** add an optional per-show slot label in `show_looks.json`, for example `"labels": {"CLAWS": "Hands"}` on `apex_elder_vampire`, read by `ShowData` and used by the gallery's slot list, tab and header. It is a small data-driven change, and other shows (the hunter, later jewellery) can reuse it. Do not rename the global Claws label, because the harpy's talons and the daemon's claws use it. Add a test that the elder vampire's Claws slot shows as "Hands".

R2-2. **nice**: elder vampire's whole-body read; shots `real_elder_vampire`, `-back`.

**Wrong:** from the front the collar is dark purple lapels over the player's own shirt, and from the back only a dark collar edge behind the head shows. At normal distance the race reads mostly from its face. The owner's apex rule is "read at a glance from the whole body".

**Do:** give the collar a lighter inner lining and let it rise higher behind the head (a stand-up Victorian collar), or offer `elder_mantle` as a short shoulder cape. The ring could also be 1 px bigger, so the lapis shows at distance.

R2-3. **nice**: the hunter's body piece (owner question). With a chestplate on, only the brow brand is left. A stake bandolier (Skin or Aura slot, with a None option) would carry the race under armour. Ask the owner; it is not a blocker.

R2-4. **nice**: report. The shots of the alpha, witch and tribrid were not re-taken, because those races did not change. Note that their gallery shots predate the new defaults' neighbours, and re-shoot one gallery after the 4E merge, as the merge notes already say.
