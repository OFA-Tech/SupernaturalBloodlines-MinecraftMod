# Witch jewellery and greyscale item art: design

Date: 2026-12-13. Branch: `feature/cg-jewellery` (base 109bdf1a). Replaces the draft at `%TEMP%/opencode/jewellery-greyscale-spec.md`.
Owner decisions are final: project memory #1794 (jewellery), #1821 (bound-only), the 2026-12-13 ring binding design, and the brief of 2026-12-13.
Every claim about current code below was checked against the worktree at 109bdf1a and against commit 9639a7493 (binding rites, on `feature/cosmetic-gallery`).

## 1. What exists today (checked)

| Area | Fact | Where |
|---|---|---|
| Rings | `sun_ring`, `moon_ring` (registered only with Werewolves, else `MOON_RING == null`), `resurrection_ring` (charges, default 3) | `parts/artifacts/ArtifactItems.java` |
| Bound rule | `findBoundWorn(p, item, filter)` = worn **and** `BOUND_TO == p.getUUID()`; every ring effect goes through it | `ArtifactItems.java:186-198` |
| Worn | `ArtifactSlots.findWorn`: Accessories, then Curios, then inventory/armour/offhand. Inventory counts as worn | `ArtifactSlots.java` |
| Slots | Curios gives players `ring` and `charm` (`data/supernaturalbloodlines/curios/entities/player.json`); tags `curios:ring`, `accessories:ring` list the 3 rings | `data/{curios,accessories}/tags/item/ring.json` |
| Curios slot ids | `necklace`, `bracelet`, `ring` exist in Curios 9.5.1 | Curios jar `data/curios/curios/slots/` |
| Accessories slot ids | `necklace`, **`wrist`** (no `bracelet`), `ring`; every slot is on players by default | Accessories 1.1.0-beta.54 jar |
| Sun | `SunRing`: cancels `vampirism:sun_damage` in `LivingIncomingDamageEvent` and keeps a hidden `vampirism:sunscreen` on a vampire wearer. **There is no `VampirismSunMixin`.** `SunRing.wornBy` also hides the sun vignette | `parts/artifacts/SunRing.java`, `parts/hud/client/vampirism/VampireBlood.java:89` |
| Moon | `MoonRing` adds a `MoonControl` source (FULL control: shift at will and no forced full-moon shift) | `parts/artifacts/werewolves/MoonRing.java`, `shared/werewolves/MoonControl.java` |
| Resurrection | `LivingDeathEvent` at NORMAL; a human killed by a supernatural attacker; first bound worn ring with charges; −1 charge | `parts/artifacts/ResurrectionRing.java` |
| Vervain | `VervainRules.protects(p)` = vervain effect or vervain in offhand. It feeds compulsion immunity **and** the bite/punch burn | `parts/artifacts/VervainRules.java` |
| Touch | carried and slotted items: loose vervain burns vampires, the sealed vervain pouch only weakens them (R553) | `parts/artifacts/touch/Touch.java`, `TouchRules.java` |
| Silver | Our code has no silver damage rule. Werewolves does it: `Helper.isSilverItem` = `ISilverItem` or tag `werewolves:type/silver`; a werewolf holding silver or wearing silver armour gets the Silver effect (20 ticks, amp 1, every 10 ticks, `tickTool`); a silver tool hit applies Silver to a werewolf, and a werewolf that hits silver armour gets it (`ModEntityEventHandler.onEntityAttacked`) | Werewolves 1.21-2.0.3.4 |
| Binding rites | factory `supernaturalbloodlines:bind_item` (`BindItemRiteFactory`): with `input`, binds a found unbound item and keeps its components (bind only); without `input`, makes `output` from the rite's materials and binds it (craft and bind). Rites: `ward_of_daylight`, `ward_of_the_moon`, `bind_resurrection_ring` (bind only); `bind_forge_sun_ring`, `bind_forge_moon_ring`, `ward_of_return` (craft and bind). Binds the player on the circle, else the caster | 9639a7493 (not yet on our base) |
| Rite inputs by tag | `rite_item_tags/*.json` + `SilverIngredientMixin` let any item of a tag fill a slot that names an exact id; `RiteItems.takes(have, need)` asks the same table | `compat/riteitems/` |
| Login migration | `RingMigration`: once per player (flag `sblRingsBound`), binds unbound rings the player carries | `parts/artifacts/RingMigration.java` |
| Worn art | `RingDraw` draws `models/curio/<ring>[_slim][_left].json`, which sample palette PNGs `textures/item/3d/curio_<ring>.png` (multi-colour, made by `art/items/curio.py`) | `parts/artifacts/client/` |
| Item art | 146 PNGs: 94 in `textures/item/`, 52 in `textures/item/3d/` (incl. 3 `curio_*`); 156 item model JSONs; rings use `neoforge:separate_transforms` (GUI icon, 3D model elsewhere) | assets |
| Colour handlers | none registered (true) | — |
| Grey precedent | `PartRamps` + `tools/art/part_ramps.py`: each material's ramp (up to 4 shades) is encoded as grey `252 − 48·shade − part`, and decoded by **lookup**, so the default look is exact | `core/raceform/PartRamps.java` |

## 2. Draft errors corrected

1. Accessories has no `bracelet` slot. The bracelet tag is `data/accessories/tags/item/wrist.json`.
2. Metal is not cosmetic only. Silver keeps Werewolves' silver effects (owner).
3. Metals are four, read from the ingot tag: silver, iron, gold, netherite (black). The draft mapped iron to silver and dropped iron.
4. There is no `VampirismSunMixin`; daylight is `SunRing` (damage event + hidden sunscreen).
5. Effects must use `findBoundWorn`, not `findWorn`: unbound or foreign jewellery does nothing (#1821).
6. Vervain jewellery gives compulsion immunity only. The draft also made it burn biters, which `VervainRules.protects` does for the tea and the offhand herb.
7. `stone_type` and `form_type` components are dropped. Item tags are per item id, so the owner's master tag per effect only works if the effect and form are in the id (§3.1).
8. The draft's tint plan multiplies a grey by a colour. That cannot rebuild today's hue-shifted ramps (silver `#aab3c4 / #d4dae4 / #6a7388` is not one hue times a grey), so a pixel-exact check would fail. We decode by lookup like `PartRamps` (§5).
9. "An unset piece shows pure grey" breaks the rule that nothing renders grey by default. There are no unset pieces: the table and the rites make a finished piece.
10. Counts: 146 item textures, not ~80. Sun ring stone colours are `#1f3a9a / #3d5fc0 / #152a78` with a pyrite fleck `#e8c850`; `#6a7388` is the band's shadow.
11. The resurrection ring becomes the Gilbert ring, a black signet with a silver eagle crest, so it is not silver. Its look changes on purpose and is left out of the pixel check.
12. The draft forgot the binding rites. Jewellery uses the `bind_item` model and its rites (§4), and adds no binding mechanism of its own.
13. The draft's "rare drop from ender mobs" for black kyanite is replaced (Q3).
14. The draft says "same stone does not stack, collect into a set". Each effect is already a yes/no check per effect, so there is nothing to collect. One death uses one charge from one ring.

## 3. Jewellery

### 3.1 Items

The form decides the slot, and the stone decides the effect, so each item is one form × one stone. Metal is a component.

| Effect (stone) | Ring | Necklace (locket) | Bracelet | Needs |
|---|---|---|---|---|
| Daylight (lapis lazuli) | `sun_ring` (kept) | `sun_necklace` | `sun_bracelet` | — |
| Moonlight (black kyanite) | `moon_ring` (kept) | `moon_necklace` | `moon_bracelet` | Werewolves (null otherwise, as `MOON_RING`) |
| Anti-compulsion (vervain herb) | `vervain_ring` | `vervain_necklace` | `vervain_bracelet` | — |
| Resurrection (Black Resurrection Stone) | `resurrection_ring` (kept, Gilbert signet) | — | — | — (Q1) |

New materials: `black_kyanite` (gem, stack 64) and `black_resurrection_stone` (gem, stack 16).

All pieces use `BoundRingItem` (stack 1, owner tooltip), or `ResurrectionRingItem` for the resurrection ring, with one tooltip line for the metal.

### 3.2 Components

| Component | Type | Status |
|---|---|---|
| `bound_to` | UUID | existing, unchanged |
| `charges` | int | existing, unchanged |
| `metal` | `Metal` enum `silver / iron / gold / netherite`, persistent + synced | new. Absent reads as the item's default (`Metal.defaultFor(item)`: `resurrection_ring` → netherite, else silver) |

### 3.3 Metal from the ingot

`MetalTable.of(ItemStack)` → `Optional<Metal>`, checked in this order: `#supernaturalbloodlines:silver_ingots` (already holds `c:ingots/silver`, Werewolves, Tensura) → silver; `c:ingots/netherite` → netherite; `c:ingots/gold` → gold; `c:ingots/iron` → iron. Tag `#supernaturalbloodlines:jewellery_metals` lists all four, for recipe slots.

### 3.4 Tags

- Master per effect (owner's naming): `supernaturalbloodlines:sunlight_ring`, `moonlight_ring`, `vervain_ring`, `resurrection_ring`. Each holds every form of that effect. Effects, rites and other mods read these.
- Specific: `supernaturalbloodlines:jewellery/rings`, `jewellery/necklaces`, `jewellery/bracelets`, and `jewellery/all`.
- Slots: `curios:ring|necklace|bracelet`, `accessories:ring|necklace|wrist`. Curios players get `necklace` and `bracelet` added to `curios/entities/player.json`.
- Entries for the optional moon pieces use `"required": false`, as today.

### 3.5 Effects (one rule each, all through the bound rule)

Add `ArtifactSlots.findWorn(Player, TagKey<Item>, Predicate<ItemStack>)` and `ArtifactItems.findBoundWorn(Player, TagKey<Item>, Predicate<ItemStack>)` / `isBoundWorn(Player, TagKey<Item>)`. The worn order (Accessories, Curios, inventory) stays.

- Daylight: `SunRing` checks `isBoundWorn(p, SUNLIGHT_RING)` instead of the item (damage cancel, sunscreen, `wornBy`).
- Moonlight: `MoonRing` source checks `MOONLIGHT_RING`.
- Resurrection: `ResurrectionRing.ring` uses `findBoundWorn(p, RESURRECTION_RING_TAG, charges > 0)`.
- Anti-compulsion: new `VervainRules.compulsionImmune(p) = protects(p) || isBoundWorn(p, VERVAIN_RING)`. Only `CompulsionImmunity` uses it. `protects` (the burns) is unchanged.
- Touch: vervain jewellery counts as the sealed pouch. A vampiric wearer or carrier is weakened and never burned. Tag `touch/sealed_vervain` = pouch + `#vervain_ring`, read where `Touch` reads the pouch today.
- No stacking: two copies of one effect act once (boolean checks; one charge per death). Different effects combine because each reads its own tag.
- Silver (only with Werewolves, `parts/artifacts/werewolves/SilverJewellery`), for jewellery whose `metal` is silver, mirroring Werewolves' silver armour and tools:
  - a werewolf player who wears it (slot or inventory, the same reach as the effects) gets Werewolves' Silver effect, 20 ticks amp 1 every 10 ticks, the same as holding silver;
  - a werewolf that hits a wearer in melee gets Silver for Werewolves' `silverArmorAttackEffectDuration`;
  - a wearer's barehanded melee hit on a werewolf applies Silver for `silverItemEffectDuration`.
  - It calls `SilverEffect.createSilverEffect` and reads `WerewolvesConfig.BALANCE.UTIL` (the package already links Werewolves). Binding is not needed: silver burns whoever wears it.
- Iron, gold and netherite have no material rule today (Q6).

### 3.6 Making jewellery (the binding model of 9639a7493)

- Crafting table: new recipe type `supernaturalbloodlines:jewellery`, a shaped recipe whose metal slots take `#jewellery_metals`. It only matches when every metal slot holds the same metal, and the result gets `metal` from `MetalTable`. Results are unbound and do nothing until a rite binds them. Patterns: ring `" M ", "MSM", " M "` (as today); necklace `"SCS", "M M", " J "` (C = `minecraft:chain`, J = stone, S = string); bracelet `"MJM"` + `"S S"`. Stones: lapis `c:gems/lapis`, black kyanite `#supernaturalbloodlines:black_kyanite`, vervain `#supernaturalbloodlines:vervain`. Today's `recipe/sun_ring.json` (gold + glowstone) and `recipe/moon_ring.json` (silver + amethyst) are replaced by the stone recipes (Q2). Resurrection ring: no table recipe, as today.
- Bind only: `BindItemRiteFactory` changes in two small ways. (a) `input` matching uses `RiteItems.takes`, so with a table entry `sun_ring → #sunlight_ring` (and the same for moon, vervain, resurrection) a necklace or bracelet fills the ward's ring slot. (b) A bound input keeps its own item (`transmuteCopy` to the source's item when it is in the output's master tag), so a necklace stays a necklace. `ward_of_daylight`, `ward_of_the_moon` and `bind_resurrection_ring` keep their ids. New: `ward_of_vervain` (any faction).
- Craft and bind: one `bind_item` rite (no input) per new form × effect: `bind_forge_vervain_ring`, `bind_forge_{sun,moon,vervain}_{necklace,bracelet}`. The factory sets `metal` from the first consumed stack that `MetalTable` knows (the existing `bind_forge_sun_ring` uses gold ingots, so it now makes a gold Sun Ring). For other metals, craft at the table and then bind. Gates as the ward of the same effect (`witchesAnd(VAMPIRE)`, `witchesAnd(WEREWOLF)`, `witchesAnd()` for vervain).
- `ward_of_return` (craft and bind the Gilbert ring): items become `black_resurrection_stone` + 1 `minecraft:netherite_ingot` + 1 diamond, which makes a netherite signet (Q4).
- Fusion: `fuse_resurrection_stone`, `enchanted:create_item`, large circle, power 12000, items lapis ×4 + `black_kyanite` + `minecraft:netherite_ingot`, gate `witchesAnd()` + `OLD_RITES` (Esther's era, as `ward_of_return`).
- Black kyanite source (Q3): a global loot modifier adds it (1 to 2, low weight) to `ancient_city`, `stronghold_library`, `woodland_mansion` and `bastion_treasure` chests, plus a table recipe: 4 amethyst shards + 4 obsidian + 1 lapis → 1 black kyanite.
- Every new rite gets a modopedia entry (rites + sealed), the known/sealed advancements, a `RiteUnlockTable` line, the `rites/artifacts.json` listing and lang, following 9639a7493.

### 3.7 Old rings

`sun_ring`, `moon_ring` and `resurrection_ring` keep their ids, binding and charges. `RingMigration` gets a second one-time flag, `sblJewelleryMetal`: on login, every carried legacy ring without `metal` gets its default (silver; netherite for the resurrection ring), and nothing else changes. `Metal.defaultFor` also covers rings in chests that never meet a login. The first-login bind (`sblRingsBound`) is unchanged and never binds rings found in containers.

### 3.8 Worn models

- Ring: today's models stay per item (`RingPose.RINGS` gains `vervain_ring`). The resurrection ring gets a signet model: a flat black face with a silver eagle crest as an untinted detail part.
- Necklace: a locket on the chest (`models/curio/<item>_necklace.json`), drawn from the body part. Bracelet: a band one pixel above the ring on the same arm (`<item>[_slim][_left]`). Curios renderers are registered per item. Accessories uses the reflection path of `AccessoriesRingRenderer`, and the bracelet is added to `FirstPersonRings`.
- Metal: the palette texture gets one permutation per metal (§5.3), and a small generated child model per metal points `#0` at it. `RingDraw.registerModels` registers them.

## 4. Order of work and the binding branch

The binding rites (9639a7493) are on `feature/cosmetic-gallery`, which our base does not contain. The tasks that edit `BindItemRiteFactory`, the ring rites or the rites book start only after that commit is on `feature/cg-jewellery` (Q7). The other tasks do not touch those files.

## 5. Greyscale art

### 5.1 Rule

All our item art (`textures/item/**`, including the 3D palettes and the worn `curio_*` palettes) ships as grey, encoded the way `PartRamps` encodes it. Each material ramp (1 to 4 shades, light to dark) is one part. Pixel grey = `252 − 48·shade − part` (part 0..47). Alpha is kept, and a clear pixel is `(0,0,0,0)`. The colours live in `assets/supernaturalbloodlines/item_ramps.json`:

```json
{
  "textures": { "item/sun_ring": ["d4dae4 aab3c4 6a7388", "3d5fc0 1f3a9a 152a78", "e8c850", "c6d6f6"] },
  "palettes": { "metal": { "silver": "d4dae4 aab3c4 6a7388", "iron": "…", "gold": "…", "netherite": "…" } },
  "choices":  { "item/sun_ring": { "part": 0, "palette": "metal" } }
}
```

Keys may list several textures separated by spaces (the 32 compass frames share one key), as `part_ramps.json` does.

### 5.2 Decoding: exact by lookup

A client sprite source `supernaturalbloodlines:item_ramps`, registered on `RegisterSpriteSourceTypesEvent` and listed in `assets/minecraft/atlases/blocks.json` (items and curio models use the blocks atlas), reads the JSON. For each texture it loads the grey PNG, decodes every pixel by lookup and outputs the sprite under the **same id**. Models that already name `supernaturalbloodlines:item/x` need no change. Decode logic is one pure function shared with `PartRamps`: `PartRamps.lookup(List<String> ramps) → int[256]` and `PartRamps.decode(int argb, int[] lookup)`.

Default = exact. A unit test decodes every texture and compares the SHA-256 of its RGBA to `src/test/resources/item_ramps/originals.json`, the hashes of today's PNGs taken before conversion with clear pixels normalised to 0. The tolerance is zero. Changed on purpose and left out of the check: only the Gilbert ring art (resurrection ring icon, 3D and curio).

### 5.3 Colour choices (jewellery, spirit contracts, blood bottles only)

- `choices` names a part and a palette. The source also outputs `<id>_<entry>` for every palette entry, with that part's ramp swapped. Today's look is one of the entries, so `<id>_silver` matches the default.
- An item property `supernaturalbloodlines:tint` (index of the stack's choice) picks the variant through vanilla `overrides`. A generator writes these model files; there is no runtime tint code.
- Jewellery: the choice is `metal` (from the ingot).
- Spirit contracts and blood bottles (Q5): a `supernaturalbloodlines:tint` component holding a `DyeColor`, set by crafting the item with any dye (`supernaturalbloodlines:tint_dye` special recipe). Palettes `dye` × 16 on the contract's seal part and the bottle's liquid part. Absent = today's look.
- Every other item: one fixed default, which is today's look.

### 5.4 Tools

- `tools/art/item_ramps.py`: encodes each coloured PNG to grey plus a ramps entry. It is idempotent, skipping a texture that is already encoded, like `part_ramps.py`. It groups colours by hue cluster, then cuts each cluster into ramps of up to 4 shades by brightness. `art/items/ramp_parts.json` pins the named parts (metal, stone, seal, liquid) of choice items. `--check` decodes everything and compares against `originals.json`. `--hashes` writes `originals.json` from the current coloured PNGs and must run before the first encode.
- The art generators (`art/items/gen_textures.py`, `curio.py`) still draw colour, and `item_ramps.py` runs after them, the same way `part_ramps.py` runs after the race-form export.
- (2026-12-13) The generators skip every texture `item_ramps.json` lists unless run with `--force`, so a whole run never overwrites the grey textures; after `--force`, run `item_ramps.py` on what was written. `art/items/jewellery.py` does both for the jewellery.

## 6. Open questions (with picks)

| # | Question | Pick |
|---|---|---|
| Q1 | Resurrection in necklace and bracelet too? | No. Only the Gilbert ring (owner: "goes in the Gilbert resurrection ring"). The master tag lets us add forms later. |
| Q2 | Replace today's table recipes (gold+glowstone sun, silver+amethyst moon) with the stone recipes? | Yes. The stone decides the effect. The rite forge recipes keep their ward materials and gain the stone (lapis ×1, black kyanite ×1). |
| Q3 | Black kyanite source | Chest loot modifier (4 structure chests) + table recipe (4 amethyst, 4 obsidian, 1 lapis). No ore and no worldgen. |
| Q4 | Gilbert ring craft-and-bind materials | Black Resurrection Stone + netherite ingot + diamond (replaces totem + 4 gold), giving a netherite signet. |
| Q5 | How players pick colours for contracts and bottles | Craft with a dye: 16 discrete palettes on the seal (contract) or liquid (bottle). |
| Q6 | Material rules for iron, gold, netherite | None now; only silver has a rule. |
| Q7 | Get the binding rites onto our base | Merge `feature/cosmetic-gallery` (contains 9639a7493) into `feature/cg-jewellery` before Task 4 (rites) starts, or rebase once it lands on main. |
| Q8 | Vervain jewellery on a vampire | It still blocks compulsion. The wearer is weakened like the sealed pouch and never burned. |
| Q9 | Display names | "Sun/Moon/Vervain Ring", "… Locket" for necklaces, "… Bracelet"; the resurrection ring stays "Resurrection Ring" (tooltip: Gilbert ring). |
| Q10 | Blocks and entity textures | Out of scope (items, item 3D and worn curio palettes only). Race-form textures already use `PartRamps`. |
| Q11 | Does `neoforge:separate_transforms` pass `overrides`? | Assumed yes. Task 7 proves it with a shot. If it does not, the rings' GUI icon falls back to the default metal and the 3D model still switches. |
