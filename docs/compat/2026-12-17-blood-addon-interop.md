# Create Vampirism 1.0 and MekaVamp 1.0 against our systems (2026-12-17)

Read-only audit of the two pack addons (`create_vampirism-1.0.jar`, `MekaVamp-1.0.jar` in OFA - Holy Packs
(Client)), their jars read in `C:\Users\caiom\AppData\Local\Temp\opencode\cv-mekavamp`, never inside the repo.
The pack itself was not touched.

## What the addons contain

**Create Vampirism** (modid `create_vampirism`, by JoGamer207):
- Organs (player `brain`, `guts`, `liver`, `lungs`, `stomach` and `animal_*` from cow/pig/chicken/sheep loot), `bloody_mass`,
  `arm`/`leg`, `cut_meat` line, `salt`/`salty_bucket`, `holy_pearl`, `holy_blessing`, `curse_of_vampire` (loot from
  `vampirism:entities/vampire_baron`).
- Recipes (Create `compacting`/`cutting`/`pressing`/`mechanical_crafting`): every organ and the cut meat compact into
  **`vampirism:blood` fluid** (175-750 mB); `blood_generator`, `blood_filling_station`, `blood_feeder`, `blood_infused_iron_ingot`.
- Weapons: `vampire_blaster_item` (crafted with `vampirism:human_heart`, drinks from `IVampirePlayer.drinkBlood`),
  `holy_blaster_item` (crafted with `vampirism:holy_water_bottle_ultimate`, `magic` damage, resistance on vampires).
  Ammo from `vampirism:blood_infused_iron_ingot` / `vampirism:holy_water_bottle_normal`.
- It has **no blood bottle item and no pure blood item**.

**MekaVamp** (modid `mekavamp`, by World_Savior; needs Vampirism >= 1.10.12 and Mekanism):
- Chemicals `mekavamp:blood`, `mekavamp:impure_blood`, `mekavamp:vampire_blood`, `mekavamp:pure_blood_0..3`, fluid
  `mekavamp:pure_blood_N` (purity component copied from Vampirism's).
- Chain: `vampirism:blood` fluid --rotary--> chemical `blood` --washing--> `blood` --centrifuge (10)--> `vampire_blood`
  --activate--> `impure_blood` --rotary--> `vampirism:impure_blood` fluid --rotary--> chemical `blood`... and
  `pure_blood_N+1` + `vampire_blood` --infuse--> 2x `pure_blood_N`; electrolysis of `mekavamp:pure_blood_N` fluid -> `vampire_blood`.
- Bottle capability: `vampirism:vampire_blood_bottle` and `vampirism:pure_blood_0..4` hold their fluids (250 mB), a glass
  bottle can be filled from the pure blood and vampire blood fluids.
- Result: **MekaVamp produces Vampirism's own `vampire_blood_bottle` and `pure_blood_N` items**, which our code already reads.

## Equivalences wired (commit dba7fd28e)

| Addon item | Stands in for | How |
|---|---|---|
| `create_vampirism:curse_of_vampire` | vampire blood (Vampirism's `vampire_blood_bottle`), not a pure blood | `tags/item/vampire_blood.json` entry behind `mod_loaded vampirism`; read by `TurningHandler` (marks in turning) and `BloodBottles.held` |
| `create_vampirism:holy_blessing` | Vampirism's `holy_water_bottle_normal` | `tags/item/holy_water.json` + `rite_item_tags/create_vampirism.json` (new file, `mod_loaded create_vampirism`) fill the Rite of Purification slot |

Kept exact on purpose: `vampirism:blood_bottle` (the Blood Offering carries the `vampirism:bottle_blood` component),
`vampirism:vampire_blood_bottle` and `vampirism:pure_blood_0..4` (purity). No item id, drop table or purity was changed.

The two tag ids are now public constants `OurTags.VAMPIRE_BLOOD` / `OurTags.BLOOD_DRINKS` (+ new `OurTags.HOLY_WATER`);
`TurningHandler.VAMPIRISM_VAMPIRE_BLOOD` and `TransitionHandler.BLOOD_DRINKS` are the same keys as before.

Tests: `RiteItemDataTest.theBloodAddonsFillTheTagsOfTheBottlesTheyStandInFor` (unit), `RiteItemScanTest` (scan, green),
`RiteItemTagGameTests.theBloodAddonsBloodFillsTheTagsTheBottlesFill` (in game, real pack only). 67 unit tests of the
rite table, scan, unlock and book suites passed on `dba7fd28e`.

## Left as is, with reason

- **Weapons** (`vampire_blaster_item`, `holy_blaster_item`): they go through Vampirism's own `IVampirePlayer` API and
  `magic` damage, the same route our silver weapons already use; they are not in any of our weapon restrictions
  (`silver_blades`, SBM exempt tag). Tagging them holy water or silver would break the owner's weapon restrictions.
- **Organs / `livers` tag**: Vampirism's own `human_heart` is worth 200 blood in Vampirism's data map, a cow liver 7.
  The liver tag would let a raw animal organ feed a hybrid type; purity and balance say no.
- **MekaVamp fluids/chemicals**: they only ever give Vampirism's items or `vampirism:blood` fluid; no new item of ours
  maps to them.
- **`create_vampirism:holy_water_bottle_normal` (ammo recipe)**: our rite takes the normal bottle only, as before;
  the ultimate bottle would add a stronger holy water to the rite, which the owner has not approved.
- **`create_vampirism:bloody_mass` / `cut_meat` -> `blood_drinks`**: the compacted fluid is human blood in Vampirism's
  model too (Vampirism's own `blood_bottle` is rotten flesh + glass), so a datapack can add them; not done because
  it would let a hybrid in transition drink them, which changes the transition.

## Not verified

- The new GameTest runs only in a production client, i.e. in the owner's pack; it has not been run.
- The mod's own tag files are not reloaded by the test harness, so the unit tests check the files, not a live reload.
- The curse's effect when drunk by a mortal player (turning) was reasoned from the tag, not played.