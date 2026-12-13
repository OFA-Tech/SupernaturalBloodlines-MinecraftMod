# Witch jewellery and greyscale item art: implementation plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Rings, necklaces and bracelets whose stone decides the effect and whose ingot decides the metal, bound by the existing rites, and all item art shipped as grey plus colour ramps that decode back to today's look exactly.

**Architecture:** One item id per form × stone, with a `metal` component. Effects read master tags through the existing bound-worn rule. A client sprite source decodes grey PNGs by lookup (the `PartRamps` encoding) into sprites under the same ids. Colour choices are palette permutations picked by vanilla item overrides.

**Tech Stack:** NeoForge 1.21.1, Curios 9.5.1, Accessories 1.1.0-beta.54, Werewolves 1.21-2.0.3.4, Enchanted (rites), JUnit 5, GameTests via `tools/ci-gametest.sh`, Python 3.14 + Pillow for art tools (`C:\Users\caiom\AppData\Local\Python\pythoncore-3.14-64\python.exe`).

**Spec:** `docs/superpowers/specs/2026-12-13-jewellery-greyscale-design.md`

## Global Constraints

- Jewellery and rings work only when bound to the wearer (`findBoundWorn`); unbound or foreign pieces do nothing (#1821).
- Rings found in containers are never auto-bound; only the existing first-login bind of carried rings stays (`sblRingsBound`).
- Old ids `sun_ring`, `moon_ring`, `resurrection_ring` keep working; binding and charges are never lost.
- Moon pieces exist only with Werewolves (`null` holders otherwise); every tag/recipe/rite entry for them is `"required": false` or carries `neoforge:mod_loaded`.
- Accessories bracelet slot is `wrist`; Curios is `bracelet`.
- Nothing renders grey by default; every pre-existing texture except the Gilbert ring art decodes to today's RGBA exactly (zero tolerance).
- Colour choices only on jewellery (metal), spirit contracts and blood bottles (dye).
- Shared files (`lang/en_us.json`, `CHANGELOG.md`, `ArtifactsPart.java` test registration, tag files) get additive edits grouped in one commit per task.
- Do not copy the jar into the owner's test client. Do not merge, push or release.
- Verify the checked-out branch before every commit.

## Review Focus

1. Werewolves absent: moon pieces, their recipes, rites and tag entries must load with no error and no registry entry (set `all-noWerewolves-noCurios`). Test added to Task 1.
2. Curios view over Accessories (compat layer): a piece in an Accessories `necklace`/`wrist` slot is seen exactly once and works. Test added to Task 2.
3. A legacy ring that never met a login (in a chest) has no `metal`; it must read its default and still work once bound. Test added to Task 1.
4. A bind-only ward fed a necklace bound to someone else refuses and gives back the necklace as a necklace. Test added to Task 4.
5. Mixed metals in one crafting grid produce nothing (no "first ingot wins"). Test added to Task 5.

## Task order and worktrees

| Task | Branch (worktree under `D:\Development\OFA-TECH\.worktrees\SupernaturalBloodlines\`) | Starts after |
|---|---|---|
| 1 Foundation | `feature/cg-jewellery` (this worktree) | — |
| 7 Grey ramp machinery + ring art | `feature/cg-jewel-ramps` | — (parallel with 1) |
| 2 Effects | `feature/cg-jewel-effects` | 1 |
| 3 Silver | `feature/cg-jewel-silver` | 1 |
| 5 Recipes + kyanite sources | `feature/cg-jewel-recipes` | 1 |
| 4 Rites | `feature/cg-jewel-rites` | 1 and spec Q7 (binding rites 9639a7493 on the base) |
| 6 Worn models + new piece art | `feature/cg-jewel-worn` | 1 and 7 |
| 8 Contract + bottle colours | `feature/cg-jewel-dye` | 7 |
| 9 Grey conversion of every other item texture | `feature/cg-grey-items` | **all others merged** (runs last) |

Each task branch starts from `feature/cg-jewellery` after its prerequisites are merged into it. Task 9 touches only PNGs, `item_ramps.json` and nothing else, so it cannot conflict if it runs last.

Commands used below:
- Unit: `./gradlew test --tests "<fqcn>"`, which passes when the result says `BUILD SUCCESSFUL` and the class shows 0 failures.
- GameTests: `bash tools/ci-gametest.sh <set> <flags>` (flags exactly as in `.github/workflows/build.yml`), then `./gradlew test --tests "*LogCheckMatrixTest"` with `GITHUB_WORKFLOW_REF` unset. A run passes when `build/gating/<set>/result.txt` has `state=ran` and LogCheckMatrixTest passes.
- Shots: `./gradlew runSafeShots -Dsupernaturalbloodlines.devshots.items=<kinds> -Dsupernaturalbloodlines.devshots.items.tag=<tag> -Dsupernaturalbloodlines.devshots.items.quit=true`. Output goes to `run-safeshots/screenshots/itemshots/`. Copy the chosen shots to `docs/superpowers/design/jewellery/` and **read each one** before claiming it is right.

---

### Task 1: Foundation (metal, items, tags, slots, tag lookup, migration)

**Files:**
- Create: `src/main/java/net/ofatech/supernaturalbloodlines/parts/artifacts/jewellery/Metal.java`, `MetalTable.java`, `JewelleryTags.java`
- Modify: `parts/artifacts/ArtifactItems.java` (component, items, creative tab, tag lookups), `ArtifactSlots.java`, `accessories/AccessoriesSlots.java`, `curios/CuriosSlots.java`, `InventorySlots.java`, `RingMigration.java`, `item/BoundRingItem.java` (metal tooltip line), `ArtifactsPart.java` (test registration)
- Data: `data/supernaturalbloodlines/curios/entities/player.json` → `["ring","charm","necklace","bracelet"]`; create `data/curios/tags/item/{necklace,bracelet}.json`, `data/accessories/tags/item/{necklace,wrist}.json`; extend `ring.json` (both) with `vervain_ring`; create `data/supernaturalbloodlines/tags/item/{sunlight_ring,moonlight_ring,vervain_ring,resurrection_ring,jewellery_metals,black_kyanite}.json` and `tags/item/jewellery/{rings,necklaces,bracelets,all}.json`
- Assets: `lang/en_us.json` (9 names, metal tooltip keys `supernaturalbloodlines.metal.<metal>`, `supernaturalbloodlines.ring.metal_migrated`); simple coloured icons + `models/item/*.json` (`item/generated`) for the 9 new items via `art/items/icons.py` + `gen_textures.py`
- Test: `src/test/java/.../parts/artifacts/jewellery/MetalTest.java`, `src/main/java/.../parts/artifacts/gametest/JewelleryFoundationGameTests.java`

**Interfaces:**
- Produces:
  - `enum Metal { SILVER, IRON, GOLD, NETHERITE }` with `Codec<Metal> CODEC` (lower-case names), `StreamCodec<ByteBuf, Metal> STREAM_CODEC`, `static Metal defaultFor(Item item)` (`RESURRECTION_RING` → `NETHERITE`, else `SILVER`).
  - `MetalTable.of(ItemStack) : Optional<Metal>` (order: `silver_ingots`, `c:ingots/netherite`, `c:ingots/gold`, `c:ingots/iron`); `MetalTable.first(List<ItemStack>) : Optional<Metal>`.
  - `ArtifactItems.METAL : DeferredHolder<DataComponentType<?>, DataComponentType<Metal>>` (persistent + synced); `ArtifactItems.metal(ItemStack) : Metal` (= component or `defaultFor`).
  - Items in `ArtifactItems`: `VERVAIN_RING`, `SUN_NECKLACE`, `VERVAIN_NECKLACE`, `SUN_BRACELET`, `VERVAIN_BRACELET` (`DeferredItem<BoundRingItem>`); `MOON_NECKLACE`, `MOON_BRACELET` (null without Werewolves); `BLACK_KYANITE`, `BLACK_RESURRECTION_STONE` (`DeferredItem<Item>`).
  - `JewelleryTags.SUNLIGHT, MOONLIGHT, VERVAIN, RESURRECTION, RINGS, NECKLACES, BRACELETS, ALL, METALS, BLACK_KYANITE : TagKey<Item>`.
  - `ArtifactSlots.findWorn(Player, TagKey<Item>, Predicate<ItemStack>) : Optional<ItemStack>`; `ArtifactItems.findBoundWorn(Player, TagKey<Item>, Predicate<ItemStack>)`, `ArtifactItems.isBoundWorn(Player, TagKey<Item>) : boolean`. Implement via a `Predicate<ItemStack>` overload in `AccessoriesSlots.find`, `CuriosSlots.find` and `InventorySlots.find`; the existing `Item` overloads delegate to it.
  - `RingMigration.METAL_FLAG = "sblJewelleryMetal"`; `RingMigration.runMetal(ServerPlayer) : int` (count given a metal).

- [ ] **Step 1: Write failing tests**
  - `MetalTest.codecRoundTrips()`: every `Metal` encodes to its lower-case name and decodes back.
  - `JewelleryFoundationGameTests`:
    - `metalTableReadsIngotTags`: `of(iron_ingot)==IRON`, `of(gold_ingot)==GOLD`, `of(netherite_ingot)==NETHERITE`, `of(copper_ingot)` empty; under `SilverTestTag.add(SilverIngredients.INGOTS, COPPER_INGOT)` `of(copper)==SILVER`.
    - `legacyRingWithoutMetalReadsDefault` (Review Focus 3): new `sun_ring` stack, no component → `metal(stack)==SILVER`; `resurrection_ring` → `NETHERITE`; bound to p in inventory → `isBoundWorn(p, SUNLIGHT)` true.
    - `boundWornByTagFollowsTheBoundRule`: `sun_necklace` unbound → false; bound to other → false; bound to p → true; a bound `sun_ring` and a foreign `sun_necklace` → true (the foreign one does not hide the own one).
    - `tagsHoldEveryForm`: `SUNLIGHT` contains sun_ring/sun_necklace/sun_bracelet; `NECKLACES` contains the necklaces; `curios:bracelet` and `accessories:wrist` contain both bracelets.
    - `metalMigrationRunsOnce`: carried `sun_ring` with no metal and bound charges 2 on a resurrection ring → `runMetal` returns 2, metals SILVER/NETHERITE, `BOUND_TO` and `CHARGES` unchanged; second call returns 0.
    - `moonPiecesFollowWerewolves` (Review Focus 1): `(MOON_NECKLACE != null) == ModList.get().isLoaded("werewolves")` and the registry has `moon_necklace` exactly then.
- [ ] **Step 2: Run** `./gradlew test --tests "*MetalTest"` and fail on a missing class.
- [ ] **Step 3: Implement** the interfaces above. The component is registered with `COMPONENTS.registerComponentType("metal", …)`. Creative tab RELICS adds the new pieces after the rings; HERBS_AND_BLOCKS adds the two gems. `RingMigration.register` calls `run` then `runMetal`. The metal tooltip goes on `BoundRingItem.appendHoverText`, so `ResurrectionRingItem` also gets it if it extends that class; otherwise add the same line there.
- [ ] **Step 4: Run** the unit test, then `bash tools/ci-gametest.sh all`, `bash tools/ci-gametest.sh all-noWerewolves-noCurios -PnoWerewolves -PnoCurios`, `bash tools/ci-gametest.sh partsOff-artifacts -PpartsOff=artifacts`, and LogCheckMatrixTest. `ItemModelCoverageTest` must pass.
- [ ] **Step 5: Shot** `sheet`, tag `t1`: the 9 new items show icons (no purple-black).
- [ ] **Step 6: Commit** code (`feat(jewellery): metal component, pieces, tags and slots`), then the shared-file edits in one commit (`chore(jewellery): lang, tags and test registration`).

### Task 2: Effects read the master tags

**Files:**
- Modify: `parts/artifacts/SunRing.java`, `werewolves/MoonRing.java`, `ResurrectionRing.java`, `VervainRules.java`, `touch/Touch.java`, `ArtifactsPart.java`
- Data: create `data/supernaturalbloodlines/tags/item/touch/sealed_vervain.json` = `sealed_vervain_pouch` + `#supernaturalbloodlines:vervain_ring`
- Test: create `parts/artifacts/gametest/JewelleryEffectGameTests.java` (do not edit `RingGameTests`; it changes on the binding branch)

**Interfaces:**
- Consumes: Task 1 `isBoundWorn(Player, TagKey)`, `findBoundWorn(Player, TagKey, Predicate)`, `JewelleryTags`.
- Produces: `VervainRules.compulsionImmune(Player) : boolean`; `Touch.SEALED_VERVAIN : TagKey<Item>`.

- [ ] **Step 1: Write failing GameTests** in `JewelleryEffectGameTests`:
  - `sunNecklaceStopsSunDamage`: vampire with bound `sun_necklace` in inventory → `SunRing.wornBy` true and sun damage cancelled; unbound → hurts.
  - `sunBraceletInCuriosBraceletSlot` (curios set): equipped in the Curios `bracelet` slot → `wornBy` true.
  - `piecesInAccessoriesSlotsSeenOnce` (Review Focus 2, accessories set): bound `vervain_necklace` in Accessories `necklace` → `compulsionImmune`; `ArtifactSlots.slotted(p)` lists it once.
  - `moonBraceletGivesMoonControl` (werewolves set): `MoonControl.of(p) == FULL` when the level allows it, NONE unbound.
  - `vervainJewelleryBlocksCompulsionOnly`: bound `vervain_ring` → `compulsionImmune` true, `protects` false, and a vampire biting the wearer is not burned.
  - `vervainJewelleryWeakensVampireWearer`: vampiric player carrying a `vervain_bracelet` gets Weakness and takes no touch-burn damage after one scan.
  - `sameStoneTwiceActsOnce`: two bound resurrection rings, lethal supernatural hit → exactly one ring loses one charge.
  - `differentStonesCombine`: bound `sun_ring` + `vervain_necklace` → sun cancelled and `compulsionImmune`.
- [ ] **Step 2: Run** `bash tools/ci-gametest.sh vampirism+enchanted "-PkeepOnly=vampirism,enchanted"` and confirm the new tests fail.
- [ ] **Step 3: Implement** the tag reads: `SunRing` (3 call sites + `wornBy`, keep the `SUN_RING.isBound()` guard), `MoonRing` source, `ResurrectionRing.ring`, `CompulsionImmunity.register(e -> e instanceof Player p && compulsionImmune(p))`, and `Touch` pouch check `s.is(SEALED_VERVAIN)`.
- [ ] **Step 4: Run** sets `all`, `vampirism+enchanted`, `vampirism+werewolves`, `vampirism+enchanted+curios`, `vampirism+enchanted+accessories`, `all-noWerewolves-noCurios`, then LogCheckMatrixTest. Existing `RingGameTests`, `MoonRingGameTests` and `ResurrectionVervainGameTests` must stay green.
- [ ] **Step 5: Commit** `feat(jewellery): effects follow the stone's master tag`, then the shared-file commit.

### Task 3: Silver jewellery hurts werewolves

**Files:**
- Create: `parts/artifacts/werewolves/SilverJewellery.java`, `parts/artifacts/gametest/JewellerySilverGameTests.java`
- Modify: `ArtifactsPart.java` (register beside `MoonRing.register()`, behind the Werewolves check; test registration in the Werewolves block)

**Interfaces:**
- Consumes: Task 1 `ArtifactItems.metal`, `JewelleryTags.ALL`, `ArtifactSlots.slotted`, `InventorySlots`.
- Produces: `SilverJewellery.register()`; `SilverJewellery.wearsSilver(Player) : boolean` (any `#jewellery/all` stack with `metal==SILVER` in a slot or the inventory, bound or not).

- [ ] **Step 1: Write failing GameTests**:
  - `werewolfWearingSilverGetsSilver`: werewolf player, `sun_ring` with metal SILVER in inventory, tick 20 → has `werewolves:silver`; gold ring → no effect.
  - `werewolfHittingSilverWearerGetsSilver`: werewolf mob hits a player wearing a silver bracelet → attacker has the effect.
  - `silverRingPunchMarksWerewolf`: player with silver ring, empty main hand, `attack(werewolf)` → target has the effect; with a sword in hand → only Werewolves' own rule applies (no extra effect from us).
- [ ] **Step 2: Run** `bash tools/ci-gametest.sh vampirism+werewolves "-PkeepOnly=vampirism,werewolves"` and confirm failure.
- [ ] **Step 3: Implement** with `PlayerTickEvent.Post` (every 10 ticks, `SilverEffect.createSilverEffect(p, 20, 1, true)`) and `AttackEntityEvent` / `LivingDamageEvent.Post`, using durations from `WerewolvesConfig.BALANCE.UTIL.silverItemEffectDuration` / `silverArmorAttackEffectDuration` and the werewolf test `Helper.isWerewolf`.
- [ ] **Step 4: Run** sets `vampirism+werewolves`, `all`, `all-noWerewolves-noCurios`, then LogCheckMatrixTest.
- [ ] **Step 5: Commit** `feat(jewellery): silver pieces burn werewolves like silver armour and tools`.

### Task 4: Rites (bind only, craft and bind, fusion)

Precondition: `git merge-base --is-ancestor 9639a7493 HEAD` succeeds (spec Q7).

**Files:**
- Modify: `parts/artifacts/rite/BindItemRiteFactory.java`, `core/rite/RiteUnlockTable.java`, `book/RitesBook.java` (only if new entries need listing as 9639a7493 did), `data/supernaturalbloodlines/rite_item_tags/ours.json`
- Data (rites): modify `ward_of_return.json` (black_resurrection_stone + netherite_ingot + diamond), `bind_forge_sun_ring.json` (+ `minecraft:lapis_lazuli` ×1), `bind_forge_moon_ring.json` (+ `supernaturalbloodlines:black_kyanite` ×1). Create `ward_of_vervain.json` (input `supernaturalbloodlines:vervain_ring`, power 4000), `bind_forge_vervain_ring.json`, `bind_forge_{sun,moon,vervain}_{necklace,bracelet}.json` (6), `fuse_resurrection_stone.json` (`enchanted:create_item`, `enchanted:large_circle`, power 12000, lapis ×4 + black_kyanite + netherite_ingot). Moon files carry `neoforge:mod_loaded werewolves`.
- For each new rite: modopedia `entries/supernaturalbloodlines/rites/<id>.json` + `sealed/<id>.json`, advancements `rites/known/<id>.json` + `rites/sealed/<id>.json`, `rites/artifacts.json` line, lang. Copy the shape of 9639a7493's `bind_forge_sun_ring` files.
- Test: create `parts/artifacts/gametest/JewelleryRiteGameTests.java`; extend `src/test/java/.../core/rite/RiteUnlockTableTest.java`

**Interfaces:**
- Consumes: Task 1 `MetalTable.first`, `ArtifactItems.METAL`, `JewelleryTags`; `RiteItems.takes(ItemStack, ItemStack)`; `RiteTestSupport.start(helper, rite, target, items)`.
- Produces: `BindItemRiteFactory` behaviour: input matched with `RiteItems.takes(s, new ItemStack(input))`; a bound input keeps its own item (`source.copyWithCount(1)`); a made output gets `METAL` from `MetalTable.first(params.consumedItems)` when present. Table entries `sun_ring → supernaturalbloodlines:sunlight_ring`, `moon_ring → …moonlight_ring`, `vervain_ring → …vervain_ring`.

- [ ] **Step 1: Write failing tests**:
  - `RiteUnlockTableTest`: `ward_of_vervain`, `bind_forge_vervain_ring` → `witchesAnd()`; `bind_forge_sun_necklace`/`_bracelet` → `witchesAnd(VAMPIRE)`; moon forms → `witchesAnd(WEREWOLF)`; `fuse_resurrection_stone` → witches + `OLD_RITES`.
  - GameTests: `wardOfDaylightBindsANecklaceAsANecklace` (unbound `sun_necklace` with metal GOLD → dropped stack is `sun_necklace`, GOLD, bound to target); `wardRefusesForeignNecklace` (Review Focus 4: bound to other → refused, the necklace comes back as `sun_necklace` still bound to its owner); `forgedSunRingTakesGoldMetal` (`bind_forge_sun_ring` → `metal==GOLD`); `forgedVervainBraceletBindsAnyFaction`; `fusionMakesTheStone`; `wardOfReturnMakesANetheriteSignet` (`metal==NETHERITE`, charges 3, bound).
- [ ] **Step 2: Run** `./gradlew test --tests "*RiteUnlockTableTest"` and confirm failure.
- [ ] **Step 3: Implement** the factory changes and data.
- [ ] **Step 4: Run** sets `vampirism+enchanted`, `vampirism+werewolves+enchanted+tensura`, `enchanted`, `all-noWerewolves-noCurios`, `partsOff-artifacts`, then `SilverGameTests` in `all` (rite tables), then LogCheckMatrixTest.
- [ ] **Step 5: Shot** the book pages for two new rites (existing hub/book shot driver), tag `t5`.
- [ ] **Step 6: Commit** `feat(jewellery): rites bind every form, forge each piece and fuse the black stone`, then the shared-file commit.

### Task 5: Table recipes and black kyanite sources

**Files:**
- Create: `parts/artifacts/jewellery/JewelleryRecipe.java` (extends `ShapedRecipe`; serializer `supernaturalbloodlines:jewellery` registered in a new `RECIPE_SERIALIZERS` DeferredRegister in `ArtifactItems`)
- Data: replace `recipe/sun_ring.json`, `recipe/moon_ring.json`; create `recipe/{vervain_ring,sun_necklace,moon_necklace,vervain_necklace,sun_bracelet,moon_bracelet,vervain_bracelet,black_kyanite}.json`; create `loot_table/chests/black_kyanite.json` and `loot_modifiers/black_kyanite_<structure>.json` (×4, `neoforge:add_table`), and list them in `data/neoforge/loot_modifiers/global_loot_modifiers.json` (create if absent, `"replace": false`)
- Test: `parts/artifacts/gametest/JewelleryRecipeGameTests.java`; `src/test/java/.../parts/artifacts/jewellery/JewelleryRecipeDataTest.java`

**Interfaces:**
- Consumes: Task 1 `MetalTable.of`, `ArtifactItems.METAL`, `JewelleryTags.METALS`.
- Produces: recipe type id `supernaturalbloodlines:jewellery` (shaped JSON + the metal slots read from the key's `#jewellery_metals`).

- [ ] **Step 1: Write failing tests**:
  - `JewelleryRecipeDataTest.everyPieceHasARecipe`: each new piece id has a recipe file of type `supernaturalbloodlines:jewellery`; moon ones carry `neoforge:mod_loaded werewolves`; `sun_ring.json` uses `c:gems/lapis`.
  - GameTests: `ingotDecidesMetal` (gold ×4 + lapis → `sun_ring` GOLD, unbound); `silverTagIngotMakesSilver` (copper under `SilverTestTag` → SILVER); `mixedMetalsMakeNothing` (Review Focus 5: 3 gold + 1 iron → `matches` false); `kyaniteRecipe`; `kyaniteLootModifierLoads` (the four modifiers are present in `NeoForgeRegistries`' loot modifier manager after reload).
- [ ] **Step 2: Run** `./gradlew test --tests "*JewelleryRecipeDataTest"` and confirm failure.
- [ ] **Step 3: Implement** `matches` (super + all metal slots the same `Metal`) and `assemble` (super result + `METAL`).
- [ ] **Step 4: Run** sets `all`, `vampirism+werewolves`, `all-noWerewolves-noCurios`, `partsOff-artifacts`, `jade+jei` (recipe view), then LogCheckMatrixTest.
- [ ] **Step 5: Commit** `feat(jewellery): table recipes take the metal from the ingot; black kyanite loot and recipe`.

### Task 6: Worn necklace, bracelet, signet, metal variants, new piece art

**Files:**
- Modify: `art/items/curio.py` (necklace locket, bracelet band, Gilbert signet with an eagle crest part, metal child models), `art/items/icons.py` (Gilbert signet icon, final icons for the new pieces), `parts/artifacts/RingPose.java` (`RINGS` + `vervain_ring`; `BRACELETS`, `NECKLACES` lists; bracelet offset one pixel up the arm), `client/RingDraw.java` (register metal children; `modelFor(stack)` picks `<model>_<metal>`), `client/RingRenderers.java` (register all pieces; necklace drawn from `player.body`), `accessories/AccessoriesRingRenderer.java`, `client/FirstPersonRings.java`, `client/ItemShots.java` (`worn` kind covers necklaces/bracelets/metals)
- Assets (generated): `models/curio/<piece>[_slim][_left][_<metal>].json`, `textures/item/3d/curio_<piece>.png` encoded with Task 7's tool; `item_ramps.json` entries + `choices` for each new piece; item model overrides generated by Task 7's generator
- Test: extend `src/test/java/.../parts/artifacts/RingPoseTest.java` (bracelet sits above the ring, inside `MAX_FACE_SHARE`); `ItemRampsTest` (Task 7) must cover the new entries

**Interfaces:**
- Consumes: Task 1 `ArtifactItems.metal`, items; Task 7 `tools/art/item_ramps.py`, `tools/art/item_overrides.py`, the `metal` palette.
- Produces: `RingDraw.modelFor(ItemStack) : @Nullable String`.

- [ ] **Step 1: Write the failing `RingPoseTest` cases** for the bracelet offset and necklace placement.
- [ ] **Step 2: Run** `./gradlew test --tests "*RingPoseTest"` and confirm failure.
- [ ] **Step 3: Generate art** (`py art/items/curio.py`, `py art/items/gen_textures.py`, then `py tools/art/item_ramps.py`, `py tools/art/item_overrides.py`) and implement the renderers.
- [ ] **Step 4: Run** unit tests (`RingPoseTest`, `ItemRampsTest`, `ItemModelCoverageTest`), sets `vampirism+enchanted+curios`, `vampirism+enchanted+accessories`, `all`, then LogCheckMatrixTest.
- [ ] **Step 5: Shots** `worn,sheet`, tag `t7`: each piece in all 4 metals on classic and slim arms (bracelet visible above the ring, locket on the chest, Gilbert signet black with a silver crest), and first person with a bracelet. Read every shot.
- [ ] **Step 6: Commit** `feat(jewellery): worn lockets, bracelets and the Gilbert signet in every metal`.

### Task 7: Grey ramp machinery and the three rings' art

**Files:**
- Create: `src/main/java/.../core/raceform/ItemRamps.java` (pure: parse JSON → map of id → lookup, permutations), `src/main/java/.../parts/artifacts/client/ItemRampsSource.java` (`SpriteSource`, type `supernaturalbloodlines:item_ramps`), `src/main/resources/assets/minecraft/atlases/blocks.json` (`{"sources":[{"type":"supernaturalbloodlines:item_ramps","file":"supernaturalbloodlines:item_ramps.json"}]}`), `src/main/resources/assets/supernaturalbloodlines/item_ramps.json`, `tools/art/item_ramps.py`, `tools/art/item_overrides.py`, `art/items/ramp_parts.json`, `src/test/resources/item_ramps/originals.json`
- Modify: `core/raceform/PartRamps.java` (extract `static int[] lookup(List<String> ramps)` and `static int decode(int argb, int[] lookup)`, used by `tint`), the client setup of the artifacts part (register on `RegisterSpriteSourceTypesEvent`; `ItemProperties.register(item, rl("tint"), …)` for choice items), `models/item/{sun_ring,moon_ring,resurrection_ring}.json` + `_3d` (overrides per metal, generated)
- Encode: `textures/item/{sun_ring,moon_ring,resurrection_ring}.png`, `textures/item/3d/{sun_ring,moon_ring,resurrection_ring,curio_sun_ring,curio_moon_ring,curio_resurrection_ring}.png`
- Test: `src/test/java/.../core/raceform/ItemRampsTest.java`, `PartRampsTest.java` (if absent, create)

**Interfaces:**
- Produces:
  - `PartRamps.lookup(List<String>) : int[]` (size 256, grey → 0xRRGGBB, 0 = none); `PartRamps.decode(int argb, int[] lookup) : int`.
  - `ItemRamps.parse(JsonObject) : ItemRamps`; `ItemRamps.textures() : Map<String,int[]>`; `ItemRamps.variants() : Map<String, Map<String,int[]>>` (id → suffix → lookup).
  - `item_ramps.py [--hashes | --check] [paths…]`; `item_overrides.py` writes `overrides` on choice items' models and the `<model>_<suffix>.json` children.
  - JSON format exactly as spec §5.1; palette `metal` with entries `silver, iron, gold, netherite`.

- [ ] **Step 1: Take originals first.** Run `py tools/art/item_ramps.py --hashes` on the unchanged tree: it writes SHA-256 of normalised RGBA (alpha 0 → 0x00000000) for **all 146** current textures, minus the 3 Gilbert files (`resurrection_ring.png`, `3d/resurrection_ring.png`, `3d/curio_resurrection_ring.png`). Commit it alone: `test(art): hashes of today's item textures`.
- [ ] **Step 2: Write failing tests**:
  - `PartRampsTest.lookupMatchesRaceFormEncoding`: `lookup(["ffffff 808080"])[252]==0xffffff`, `[204]==0x808080`; part 1's first shade is at 251.
  - `ItemRampsTest.encodedTexturesDecodeToOriginals`: for every key in `item_ramps.json`, decode the PNG(s) and assert the hash equals `originals.json` (skip ids absent from `originals.json`, which are new art).
  - `ItemRampsTest.everyEncodedPixelIsKnown`: no opaque pixel of an encoded PNG decodes to "none".
  - `ItemRampsTest.metalSilverIsTheDefault`: for `item/sun_ring`, variant `silver` equals the default lookup.
- [ ] **Step 3: Run** `./gradlew test --tests "*ItemRampsTest" --tests "*PartRampsTest"` and confirm failure.
- [ ] **Step 4: Implement** the tools, `ItemRamps`, the source (`run(ResourceManager, Output)`: for each id load `textures/<id>.png`, decode, `output.add(id, …)` and each `<id>_<suffix>`), the overrides generator, and encode the 9 ring files.
- [ ] **Step 5: Run** unit tests, then set `all` (client classes load), then LogCheckMatrixTest.
- [ ] **Step 6: Shots** `sheet,worn`, tags `before` (on the parent commit) and `after`. A pixel diff of the sun and moon ring cells must show zero differing pixels; the resurrection ring may differ (Gilbert art lands in Task 6). Also show one gold `sun_ring` (spec Q11).
- [ ] **Step 7: Commit** `feat(art): item textures decode from grey ramps by lookup`.

### Task 8: Spirit contract and blood bottle colours

**Files:**
- Create: `core/tint/TintDyeRecipe.java` (special recipe `supernaturalbloodlines:tint_dye`: one tintable item + one dye → item with `TINT`), recipe file `recipe/tint_dye.json`, tag `tags/item/dye_tintable.json` (6 contracts + `vampire_blood`, `klaus_blood`, `sires_blood`, `doppelganger_blood`, `dragon_blood` with `required:false`)
- Modify: register `TINT : DataComponentType<DyeColor>` (persistent + synced) next to the recipe serializer, in `core` (contracts and bottles live in different parts); `item_ramps.json` (`dye` palette ×16, `choices` on each listed texture: contract seal part, bottle liquid part, pinned in `art/items/ramp_parts.json`); encode those textures; run `item_overrides.py`
- Test: `parts/.../gametest/TintDyeGameTests.java` (in a core GameTest class), `ItemRampsTest` covers the new keys

**Interfaces:**
- Consumes: Task 7 tools and source.
- Produces: `CoreTint.TINT`; item property `supernaturalbloodlines:tint` = `(dyeColor.getId() + 1) / 17f` (0 = no dye = default).

- [ ] **Step 1: Write failing tests**: `dyeSetsTint` (contract + red dye → `TINT==RED`, count 1); `nonTintableRefused` (`sun_ring` + dye → no match); `ItemRampsTest` passes for the contracts and bottles (default = original hash).
- [ ] **Step 2: Run** and confirm failure.
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Run** unit tests, sets `all`, `tensura`, `vampirism+enchanted`, then LogCheckMatrixTest.
- [ ] **Step 5: Shots** `sheet`, tag `t9`: undyed items identical to `before` (pixel diff 0); one red contract and one blue vampire blood.
- [ ] **Step 6: Commit** `feat(art): spirit contracts and blood bottles take a dye colour`.

### Task 9 (last): Grey conversion of every other item texture

Precondition: Tasks 1-8 merged into `feature/cg-jewellery`; nothing else open edits `textures/item/**`.

**Files:**
- Encode: every remaining PNG under `src/main/resources/assets/supernaturalbloodlines/textures/item/**` (the 32 compass frames share one key)
- Modify: `item_ramps.json` only (new keys). No Java, no models.
- Test: `ItemRampsTest` (existing)

- [ ] **Step 1: Run** `py tools/art/item_ramps.py` (encodes everything not yet encoded).
- [ ] **Step 2: Run** `py tools/art/item_ramps.py --check` and `./gradlew test --tests "*ItemRampsTest" --tests "*RingPoseTest" --tests "*CompassModelTest" --tests "*VampireBloodTextTest"` → zero mismatches, and every key in `originals.json` is now encoded (add assertion `ItemRampsTest.everyOriginalIsEncoded`, which fails before this task).
- [ ] **Step 3: Run** set `all`, then LogCheckMatrixTest.
- [ ] **Step 4: Shots** `sheet,compass,worn`, tags `before` (parent) and `after`; pixel diff of the two `sheet` images = 0 except cells of new jewellery art. Read both.
- [ ] **Step 5: Commit** `art: every item texture ships grey and decodes to its colours` (PNGs + `item_ramps.json` only).

---

## Self-review notes

- Spec coverage: §3.1-3.4 → T1; §3.5 → T2, T3; §3.6 → T4, T5; §3.7 → T1; §3.8 → T6; §5.1-5.2 → T7, T9; §5.3 → T7 (metal), T8 (dye); §5.4 → T7.
- Names used across tasks: `Metal`, `MetalTable.of/first`, `ArtifactItems.METAL/metal`, `JewelleryTags.*`, `findBoundWorn(Player, TagKey, Predicate)`, `PartRamps.lookup/decode`, `ItemRamps`, `item_ramps.py`, `item_overrides.py`, `RingDraw.modelFor`.
