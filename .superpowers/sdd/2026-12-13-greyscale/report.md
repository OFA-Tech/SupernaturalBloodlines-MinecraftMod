# GeckoLib boot fix and the grey conversion (plan task 9), 2026-12-13

Worktree `cosmetic-gallery`, branch `feature/cosmetic-gallery`, from e8c3f6fcf.

## 1. vampirism+werewolves failed to boot

- **Root cause.** `MobBloodKindsGameTests` belongs to the HUD part and is registered with Werewolves. Its `huntersHuntAWerewolfBossOnlyInItsWolfForm` casts to `DeucalionEntity`, a GeckoLib entity.
- **How that broke the boot.** `RegisterGameTestsEvent.register` reads the class's declared methods, which links and verifies the class. The verifier then loads `DeucalionEntity`. Without Enchanted there is no GeckoLib and no bosses part, so the server stopped with `NoClassDefFoundError: software/bernie/geckolib/animatable/GeoEntity` at `HudPart.java:118`.
- **Not from the jewellery merge.** The same failure happens on 0a448a7c0.
- **Fix.** The test moved unchanged into the bosses part's `DeucalionGameTests`. The bosses part needs Enchanted, and with it GeckoLib, which is the same gate every other GeckoLib use sits behind.
- **Tests.** ModRefsSourceTest, VisibleGatingTest and DataGatingTest pass. `tools/ci-gametest.sh vampirism+werewolves`: state=ran, all 2080 required passed.
- **The moved log.** It is restored to `cg-jewellery/build/gating/vampirism+werewolves`, where it was before. It is the old boot-failed run from that worktree.

## 2. Grey conversion (plan task 9)

- **Encoding.** `py tools/art/item_ramps.py` encoded the remaining 122 item textures; the 32 compass frames share one key. That commit holds PNGs and `item_ramps.json` only.
- **Check.** `item_ramps --check`: 143 hashes matched, 171 encoded. Every texture round-tripped exactly, so the list of textures left in colour is empty.
- **mountain_ash_dust.png.** Its real generator is `tools/art/mountain_ash_line_placeholder.py` (R482, 390eb5fa4, the dark ash). `icons.py` still held an older pile drawing, which would have replaced it on any `--force` run. `icons.py` no longer draws it, and the R482 script skips the encoded PNG unless `--force`.
- **Generators.** A whole `gen_textures.py` run recreated `original_blood.png` and `hybrid_blood.png`, the textures of items retired into Vampire Blood, which `VampireBloodTextTest` forbids. The generator guard now also skips any texture that does not ship, unless `--force`. Since the conversion, a whole run without `--force` writes nothing.
- **Test.** `ItemRampsTest.everyOriginalIsEncoded` failed before the conversion and passes after.
- **In-game check** (runSafeShots, `sheet`, `compass`, `worn`, before at 8ee809204 and after; `docs/superpowers/design/greyscale/`):
  - sheet-2, the compass sheet and all 10 worn sheets are pixel-identical.
  - sheet-1 differs only on the foil items' glint (both grimoires, the three cures, and the six spirit contracts, which were already encoded) and on the spinning compass needle. Crops confirm the art is the same.
  - I read both sheets: no grey item, no magenta.
