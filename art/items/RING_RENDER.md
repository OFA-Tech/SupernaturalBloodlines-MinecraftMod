# Worn ring rendering (Curios ring slot): spec for the coder

Assets only; no Java was written. A Curios `ICurioRenderer` draws one of these models on the player's arm while the ring is equipped.

## What the ring looks like
Small jewellery at the hand, not a cuff: a **1 px tall, 0.4 px thick silver band at the very bottom of the arm** (the lowest pixel, where the hand is), wrapping the outer face and half of the front and back faces. It is open on the inner side of the arm (against the body). On the outer face (the back of the hand when the arm hangs) sits a **stone of 2 x 1.2 px, raised 0.5 px**, with one highlight pixel. Stones: sun = royal blue lapis with a gold fleck; moon = dark blue-black **kyanite** with a lighter blue streak; resurrection (Gilbert) = black onyx. See `art/previews/items/ring_worn_preview.png` (full body, classic and slim, then close-ups of the six variants).

## Models
`assets/supernaturalbloodlines/models/curio/<ring>[_slim][_left].json` for `sun_ring`, `moon_ring`, `resurrection_ring` (12 files). Textures are `textures/item/3d/curio_<ring>.png` (a 16x16 flat-colour palette shared by the four variants). Blockbench sources: `art/blockbench/items/item_curio_<ring>.bbmodel` (classic, right arm). Rebuild with `py art/items/curio.py`.

| File | Use for |
|---|---|
| `<ring>.json` | right arm, classic (Steve, 4 px wide) |
| `<ring>_left.json` | left arm, classic |
| `<ring>_slim.json` | right arm, slim (Alex, 3 px wide) |
| `<ring>_slim_left.json` | left arm, slim |

Each is a plain block model (no display transforms, no parent) in 0..16 block-model units, **1 unit = 1 pixel of the player model**. It is authored upright (y up) with the ring centre at (8, 8, 8): the band is at y 7.5..8.5, the stone on the **-X** side for the right-arm files and **+X** for the `_left` files, which is the outward side when the arm hangs down. The band is 0.3 px clear of the arm skin, so it sits over the 0.25 px sleeve layer.

## Where it attaches
- **Bone:** the arm `ModelPart` of `PlayerModel`: `rightArm` / `leftArm`. Apply `arm.translateAndRotate(poseStack)` first so the ring follows arm swing, sneaking and use poses. It is not a held item.
- **Which hand:** Curios slot index 0 on the right arm, index 1 on the left. A single ring goes on the right arm.
- **Arm-local pose** (ModelPart space: +Y is down, the front of the player is -Z, pixel units; the arm cube spans y = -2..10, so its **bottom (hand end) is y = 10**):

| Arm | Offset to the ring centre (x, y, z) px | Model file |
|---|---|---|
| Classic right | (-1.0, 9.5, 0) | `<ring>.json` |
| Classic left | (+1.0, 9.5, 0) | `<ring>_left.json` |
| Slim right | (-0.5, 9.5, 0) | `<ring>_slim.json` |
| Slim left | (+0.5, 9.5, 0) | `<ring>_slim_left.json` |

  y = 9.5 puts the band at arm-local y 9..10 (the lowest pixel), with the stone at y 8.8..10. x is the centre of the arm cube (classic cube x = -3..1 right, -1..3 left; slim -2..1 and -1..2).
- **Scale and place (2026-12-06, ring-signet; supersedes the 1.0 scale and the offsets in the table above for where the ring is drawn):** the models are not changed. They are drawn **small, uniformly at `RingPose.SCALE` = 0.4**, so the band's hole (4.6 px in the model) is about 1.8 px, one finger, and its footprint on the hand is about 2.2 px (never over 3). The centre goes **1.25 px up from the end of the hand** (`RingPose.Y` = 8.75, not 9.5) and is moved **out to the back of the hand** (`Placement.out`) and **0.5 px to the front** (`Placement.z`), so the stone stands 0.6 px off the skin (`STONE_REACH`) and the band is a thin strip on the surface, not a ring round the arm (most of its length is inside the arm cube). With chest armor the same numbers apply from the outside of the 1 px shell (`ARMOR_SHELL`): the ring is moved out, never stretched. A creature's arm: scale `0.4 * min(width, depth) / 4`, at most 0.8 and never wider than 3/4 of the face (`RingPose.onCreature`). Numbers and bounds are pinned by `RingPoseTest`; a picture of them is `tools/art/ring_signet_preview.py`.
- **Rotation:** the models are y-up and arm space is y-down, so rotate 180 degrees about X before rendering: `Axis.XP.rotationDegrees(180)`. That keeps the stone on the outer X side and mirrors Z, which only matters for the stone details (they are symmetric enough that nothing needs a fix).
- **Recentre:** the model centre is (8, 8, 8) block-model units, so after the rotation translate by (-0.5, -0.5, -0.5) blocks and render the baked model.

Order for the coder (not code to copy): `armPart.translateAndRotate` -> `translate(ox/16, 9.5/16, 0)` -> `mulPose(XP 180)` -> `translate(-0.5, -0.5, -0.5)` -> render the baked curio model. The preview was built with exactly this transform (the models mirrored in Z, offset (-5 + ox, 12.5) in a y-up player).

## Slim versus classic
Pick by the player's skin model (`PlayerSkin.model() == SLIM`). Slim uses the `_slim*` files, whose band hugs a 3 px arm (outer face 0.5 px closer to the body) and uses the slim offsets above. Z width is the same (4 px).

## First person and armor
- First person: the same four steps, with the arm part set up like `PlayerRenderer.renderHand` (`setupAnim(0)`, `xRot = 0`), drawn from `RenderArmEvent`; always the classic or slim file of the player's own skin, never scaled.
- Chest armor (third person): the armor shell is the arm cube grown 1 px, so the ring is moved out by that pixel (`RingPose.onPlayer(slim, true)`); it is not stretched any more (the old `scaleX/scaleZ` made it a cuff).

## Notes
- Hide the ring when the arm is hidden (spectator, invisibility) and when the player model is not the vanilla `PlayerModel`.
- Crouching, swimming and elytra need no special case: the ring is attached to the arm part.
- Do not mirror with a negative scale to get the left hand (it flips face winding); use the `_left` files.
- The held item model (what `sun_ring.json` shows in hands, on the ground and in frames) is a separate small model; see `models3d.py` `RING`.

- **End face (2026-12-06, ring-end; supersedes the ring-signet place above, the models, colours and the 0.4 scale are unchanged):** the ring lies on the **end (fist) face of the arm cube**, the bottom face of a hanging arm (arm frame y = `RingPose.END_Y` = 10), centred across the arm and 0.5 px toward the front (`Placement.z`, the fingers' side), turned about the front-to-back axis (`RingPose.turnDegrees`: right -90, left +90) so the stone points down the arm, away from the face, and stands `STONE_REACH` = 0.6 px off it (`Placement.out`); the band is a thin 0.5 x 2.2 px strip on the face and its legs sink into the hand. Slim and wide, left and right, and creature hands (the bone's lowest end, `ArmBox.handY`) use the same rule. **Chest armor needs no offset:** the end-face pixels (u 48-51, v 16-19) of all seven vanilla `*_layer_1` armor textures are fully transparent, so no sleeve covers it (a modded armor that paints it can hide the ring). In the first person at rest the end face points away from the camera, so the fist hides the ring; it shows when the arm swings or turns. Preview: `tools/art/ring_signet_preview.py`.
