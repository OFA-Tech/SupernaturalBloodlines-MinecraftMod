# Check: refs-carrion-slime (lead, 2026-12-12)

**Verdict: PASS after lead fixes.** Ready to merge into feature/cosmetic-gallery.

## What I found
- The builder's last three commits (76ff4cc4, 9c9d2c14, b1e69e4f) broke the branch. The show_looks.json rewrite left ShowData reading a missing array (`NullPointerException: JsonArray.iterator()` inside ExceptionInInitializerError), which caused 78 unit-test failures, 20 GameTest failures and the shots-driver crash. These failures were not pre-existing: on 2f851ff1 the suite passes. The same commits also changed real Beastfolk defaults against the owner rule. I dropped all three with `git reset --hard 2f851ff1`.
- On 2f851ff1 the slime shots showed a humanoid. Root cause: the carrion show scene's `PreviewOverride` stand-in was never cleared, so it carried into every later slime scene. On top of that, the 020efd9e slime textures had blank side faces.
- On 2f851ff1 the ruff read as a flat grey plate, the slime and Carrion grey-ramp textures had a white tint (so they drew grey), the stripes were hidden under side hair, and the stand-in drew Beastfolk horns and tail.

## What I fixed (3733d8e3, e4269394, 7b06a226)
- DevScene clears the override for every scene. Slime bodies face the camera square on. The carrion stand-in has Ears and Tail set to None in the scene only.
- The slime bodies are grey ramps with a colour tint on each geometry, rebuilt from the spec.
- Carrion's wings, ruff, stripes, band and circlet are rebuilt. A `canon` flag stars them in the gallery without making them defaults.

## Evidence
- test: 5182 run, 0 failures, 0 errors, 4 skipped. The XML is newer than the last code commit.
- GameTests: all 3793 required tests passed. build: successful.
- I read all 38 shots in `docs/superpowers/specs/2026-12-12-refs-carrion-slime-shots/`:
  - every slime stage draws in its own colour;
  - Carrion is shown front, side, back and with armour and a sword;
  - the gallery shows the ★ canon tiles in grimoire, blood_moon and tensura.

## Remaining (not blocking)
- Carrion's stripes are limited by the 8x8 face mask.
- Tensura's slime renders smaller than ours.
- The slime's held sword is small (stage 3 concern).
- The slime `.bbmodel` files were regenerated offline.
