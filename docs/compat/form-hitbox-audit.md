# Race-form hitbox audit (2026-12-14)

Owner report: "a slime (initially small) should not need 2 blocks width/height to walk past stuff; hitboxes are not following their model/size/race." Rule #1815: what you see is what you hit.

## Follow-up: insect stages, creature copies and growth (2026-12-15)

Ants, wasps and centipedes now use the race's live standing height. The copy keeps its proportions, so its width and eye height shrink with its model instead of inheriting the narrow player shape. Other authored models (including the wide Phoenix and custom beetle/mantis) keep their starting proportions and size. Any true-form creature copy now uses its creature's native dimensions, including unshaped families; cases found in the audit include Orc Disaster, Lesser Daemon and Lizardman as well as Orc Lord and Greater Daemon. Forms made of pieces on the player keep Tensura's sizing.

The addon audit also found box changes for other Orc and Daemon stages and some undead copies. Divine Boar, the tallest of these audited copies, stands 6.05 blocks high. The Goblin copy already matched the old box.

| Race | True form width × height / eye (blocks) |
|---|---|
| Ant → Fire Ant → Divine Fire Ant | 0.375 × 0.45 / 0.383 → 0.75 × 0.90 / 0.765 → 1.50 × 1.80 / 1.53 |
| Wasp → Army Wasp | 0.30 × 0.45 / 0.383 → 1.50 × 2.25 / 1.91 |
| Centipede | 0.375 × 0.45 / 0.383 |
| Orc Lord | 1.50 × 4.00 / 3.40 |
| Orc Disaster | 1.50 × 5.50 / 4.68 |
| Greater / Lesser Daemon | 1.20 × 4.80 / 4.08 |
| Lizardman | 0.60 × 1.95 / 1.66 |
| Phoenix | 3.81 × 2.56 / 1.61 |
| Storm drake (owner ruling) | 2.80 × 2.60 / 2.03 |

Tensura 2.0.1.5 (CurseForge file `9476869`): `AbsorbDissolveSkill.onPressed` looks up the held Slime Core in the dissolving registry, calls `applySlimeCore`, and consumes it. `applySlimeCore` checks the slime race tag and stores a permanent `tensura:slime_core` modifier on `Attributes.SCALE` alongside the other core bonuses. The default first core takes a regular slime from 0.25 to 0.35 scale. A normal slime copy's box goes from 0.25 × 0.21 / 0.1785 to 0.35 × 0.294 / 0.2499.

The server compares live scale to the race's own baseline for authored bodies and the other creature copies. The form view carries the final box and the single multiplier that both render paths use. `FormService` rebuilds this view from Tensura's attributes on login and on its regular refresh (up to one second after growth). The race-form attachment syncs changes to the player and trackers; the client refreshes dimensions on its next player tick. Older saves without the multiplier load with `1` and recompute it from the player. Both sides need the new network protocol. The drake's ruled box stays fixed, and human form and Mimicry keep their existing sizing.

The server tests exercise a real Slime Core, player NBT reload with the cached view removed, the custom slime body, and growth reset. The `FormView` tests check wire and save round trips. The boxes for creature copies are their native standing collision envelopes: posed legs, arms, tails and wings can still extend past them. Wide forms and large evolutions can need wider/taller passages. A live client and remote observer playtest remain to be done.

## December 14 baseline

Measured by the GameTest `FormHitboxAuditGameTests.writeTheHitboxAudit` (writes `form-hitbox-audit.tsv` in the game dir, one row per registered race of a family with a look; run with `-PaddonJars` for the addon races). Bodies of ours also measured offline from their geometry (`Geometry.bounds`, through every bone's pivot and rotation).

Columns: Tensura's box (form system off: Tensura's `Attributes.SCALE` and width/height multipliers), old true-form box (release 0.7.1-beta), what is drawn (creature copy: the entity type's own box at the look's scale; body of ours: span x length x top at the look's scale), new true-form box. Boxes are width x height / eye, in blocks.

| family | race | Tensura scale | Tensura box | old box | drawn by | drawn W x L x H | new box |
|---|---|---|---|---|---|---|---|
| slime | tensura:slime | 0.25 | 0.60 x 0.45 | **1.60 x 0.30 / 0.22** | creature tensura:slime | 0.25 x 0.25 x 0.21 | 0.25 x 0.21 / 0.18 |
| slime | tensura:metal_slime | 0.28 | 0.66 x 0.50 | 1.76 x 0.33 / 0.25 | creature tensura:metal_slime | 0.25 x 0.25 x 0.21 | 0.25 x 0.21 / 0.18 |
| slime | tensura:god_slime | 0.32 | 0.78 x 0.58 | 2.08 x 0.39 / 0.29 | creature tensura:slime x1.3 | 0.32 x 0.32 x 0.27 | 0.32 x 0.27 / 0.23 |
| slime | tensura:demon_slime | 0.32 | 0.78 x 0.58 | 2.08 x 0.39 / 0.29 | creature tensura:slime x1.2 | 0.30 x 0.30 x 0.25 | 0.30 x 0.25 / 0.21 |
| slime | tensurahorizons:greater_slime | 0.26 | 0.62 x 0.47 | 1.66 x 0.31 / 0.23 | creature tensura:slime x1.3 | 0.32 x 0.32 x 0.27 | 0.32 x 0.27 / 0.23 |
| wolf | mysticism:direwolf | 0.75 | 0.45 x 1.35 | 0.60 x 0.67 / 0.56 | creature tensura:direwolf | 1.00 x 1.00 x 1.30 | 1.00 x 1.30 / 1.11 |
| wolf | mysticism:divine_wolf | 1.00 | 0.60 x 1.80 | 0.80 x 0.90 / 0.75 | creature tensura:direwolf x1.4 | 1.40 x 1.40 x 1.82 | 1.40 x 1.82 / 1.55 |
| ant | mysticism:ant | 0.25 | 0.15 x 0.45 | 0.25 x 0.22 / 0.17 | creature tensura:giant_ant | 2.50 x 2.50 x 3.00 | 2.50 x 3.00 / 2.55 |
| wasp | mysticism:wasp | 0.25 | 0.15 x 0.45 | 0.25 x 0.25 / 0.20 | creature tensura:army_wasp | 1.00 x 1.00 x 1.50 | 1.00 x 1.50 / 1.28 |
| centipede | mysticism:centipede | 0.25 | 0.15 x 0.45 | 0.22 x 0.20 / 0.15 | creature tensura:evil_centipede | 0.75 x 0.75 x 0.90 | 0.75 x 0.90 / 0.76 |
| insect_other | mysticism:beetle | 0.40 | 0.24 x 0.72 | 0.44 x 0.36 / 0.28 | body beetle | 1.00 x 1.76 x 0.60 | 1.00 x 0.60 / 0.34 |
| frog | ascension:frog | 0.70 | 0.42 x 1.26 | 0.63 x 0.56 / 0.42 | creature tensura:aqua_frog | 1.00 x 1.00 x 1.20 | 1.00 x 1.20 / 1.02 |
| spider | tensurahorizons:arachnid | 1.00 | 0.60 x 1.80 | 1.20 x 0.90 / 0.70 | body spider | 2.12 x 2.32 x 1.19 | 2.12 x 1.19 / 0.55 |
| dragon | tensurahorizons:dragon | 1.00 | 0.60 x 1.80 | 2.20 x 2.00 / 1.60 | body dragon | 2.63 x 3.75 x 1.35 | 2.63 x 1.35 / 0.74 |
| dragon | tensura:divine_dragon (dragon body) | 1.00 | 0.60 x 1.80 | 2.20 x 2.00 / 1.60 | body dragon x1.3 | 3.42 x 4.88 x 1.76 | 3.42 x 1.76 / 0.96 |
| dragon | any True Dragon drawn as the drake | - | - | 2.80 x 2.60 / 2.03 (x Tensura scale) | body storm_drake | 2.85 x 4.38 x 2.58 | 2.80 x 2.60 / 2.03 (ruling kept) |
| phoenix | tensurahorizons:phoenix | 1.00 | 0.60 x 1.80 | 1.40 x 1.30 / 1.00 | body phoenix | 3.81 x 3.55 x 2.56 | 3.81 x 2.56 / 1.61 |
| chimera | tensurahorizons:chimeran | 1.00 | 0.60 x 1.80 | 1.60 x 1.70 / 1.40 | body chimera x0.85 | 1.68 x 3.50 x 1.73 | 1.68 x 1.73 / 0.97 |
| beholder | ascension:beholder | 1.55 | 0.93 x 2.79 | 1.86 x 1.86 / 1.08 | body beholder | 0.69 x 0.86 x 1.51 | 0.73 x 1.51 / 1.36 |
| warden | mysticism:warden | 1.50 | 0.90 x 2.70 | 1.35 x 4.35 / 3.82 | creature minecraft:warden | 0.90 x 0.90 x 2.90 | 0.90 x 2.90 / 2.47 |
| golem | tensurahorizons:clay_golem | 1.00 | 0.60 x 1.80 | 1.40 x 2.70 / 2.20 | body golem | 1.94 x 1.28 x 2.38 | 1.94 x 2.38 / 2.09 |
| treant | tensurahorizons:treant | 1.00 | 0.60 x 1.80 | 1.40 x 3.00 / 2.60 | body treant | 1.63 x 0.94 x 2.94 | 1.63 x 2.94 / 2.09 |
| treant | tensurahorizons:world_tree_guardian | 1.00 | 0.60 x 1.80 | 1.40 x 3.00 / 2.60 | body treant x1.4 | 2.27 x 1.31 x 4.11 | 2.27 x 4.11 / 2.93 |

The slime the owner saw: 1.6 wide (2.7 player widths) around a slime drawn 0.25 wide. Every shaped family was off, in both directions (warden 4.35 high around a 2.9 warden, phoenix 1.4 wide under 3.8 of wings, ant 0.25 under a 2.5 giant ant).

Families with no `dims` keep Tensura's box (unchanged): goblin, orc, lizardman, daemon, undead, giant, the piece families and the human-looking ones. Some of their creature copies differ from Tensura's box (orc lord drawn 1.5 x 4.0 in a 0.9 x 2.7 box, greater/lesser daemon drawn 1.2 x 4.8 in 0.75 x 2.25 or 0.9 x 2.7); left for an owner ruling, not changed here.

## Root cause

`FormSizing.dimsFor` built the true-form box as Tensura's incoming box times the family dims' ratio to a player's 0.6 x 1.8. Tensura's incoming box is already the race's size (scale 0.25 for a slime) but also Tensura's own width and height multipliers (a slime's player box is 0.6 x 0.45, not 0.15 x 0.45), and the family dims were hand guesses for a full-size player, so the product had no relation to the body drawn. The bodies are drawn at their own size (a creature copy at the entity's size times the look's scale, a body of ours at its geometry scale times the look's scale) and never follow the player's scale, so no ratio of Tensura's box could match them.

## Fix

The true-form box is now what is drawn, in blocks (`parts/raceforms/DrawnBox`, `core/raceform/DrawnDims`), computed on the server from the same looks.json and geometry the client draws:
- a body of ours (picked in the Body slot, else the look's own): width = the larger of its side-to-side span and its trunk length (head, neck, jaw, tail, horns, stalks may reach past the box front and back, as the drake's snout and tail do, #1831); height = its top; eyes = the middle of its `eyes` bone, else its `head` bone, else 0.9 of the height; all times the look's scale;
- a creature copy of a family with `dims`: the entity type's own box times the look's scale;
- the family `dims` (now in blocks, set to the default race's drawn box) only when the server cannot read the look;
- the drake keeps `ShowLooks.DRAKE_DIMS`, no longer multiplied by Tensura's scale (it is drawn at its own size); human form and Mimicry are unchanged.

## Tests

- `FormSizingGameTests.aSlimesBoxIsTheSlimeThatIsDrawn`: failed on 0.7.1 (1.6 x 0.3 around 0.25 x 0.21).
- `FormSizingGameTests.everyShapedTrueFormBoxIsWhatIsDrawn`: every race of a family with a look (242 boxes in the addon run, including every Body-slot body of the slime, wolf and spirit families): the box holds the drawn span and height, is at most 20% bigger than the drawn body (width against the larger of span and length, height against the top), eyes inside. Failed on 0.7.1 for 240 of 242.
- `DrawnDimsTest` (unit): every body in `PieceNames.MODELS`, the same tolerance; the rule reproduces the drake's ruled box within 0.1.

Exceptions by design: the head, neck and tail of long bodies (wolves, dragon, drake, chimera, scorpion) reach past the box front and back, because a Minecraft box is a square that never turns.

## Greater Slime invisible (owner, 2026-12-14)

A friend on 0.6.0 was invisible as a Greater Slime (`tensurahorizons:greater_slime`, family `slime` in `tensurahorizons.json`). Its look is the creature copy `tensura:slime` with the variant tag `{Variant: 8}`. `BodyRender.create` loaded the bare tag into the fresh copy (`living.load(variant)`); Tensura's `SlimeEntity.readAdditionalSaveData` reads `Size` with `getFloat`, which is 0 for a missing key, and `SlimeRenderer` scales the model by `getSize()`, so the copy was drawn at size 0 while our layer cancelled the player's own render. The same for the God Slime (`{Variant: 6}`) and the Demon Slime (`{Variant: 15}`); the plain Slime and Metal Slime have no variant tag and were drawn. The Mimicry gallery preview had the same load. Shot: `form-hitbox-shots/sheet_1.png`, god_slime row (0.7.1: an empty box with a shadow).

- Since `7ebe22208` (2026-12-05, body render service) with the variant data from `e40e8573f`; in every release from v0.3.0-beta to v0.7.1-beta. Updating to 0.7.1-beta does not fix it.
- Fixed in `9016933ca`: the variant is merged over the copy's own saved data (`LookVariant.apply`). Wolves and orcs also load variant tags; they were drawn (the wolf shots, and the new GameTest passed for them with the old load), and they go through the same merge now.
- `LookEntitiesGameTests.everyRacesTrueFormDrawsABodyOfSomeSize`: every registered race's body of ours exists, and its creature copy built as the client builds it has a box; failed for exactly the three slimes with the old load.
- Workaround on an old jar: pick a slime body (Droplet, Round...) in the Appearance gallery's Body slot (0.7.x), which draws our body instead of the copy.

## Shots

`form-hitbox-shots/sheet_1.png` and `sheet_2.png`: before (0.7.1-beta, left) and after (this branch, right), with the F3+B boxes (`hitbox` DevScene flag; full-size frames are made by the `real_<race>-hitbox` scenes). The Greater Slime has no before frame: the 0.7.1 scene list had no Greater Slime scene.
