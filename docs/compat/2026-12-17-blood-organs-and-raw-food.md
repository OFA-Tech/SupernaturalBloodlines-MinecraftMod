# The raw food and organs of the pack (owner 2026-12-17)

Checked against the installed OFA - Holy Packs (Client) jars: Werewolves 2.0.3.4, Vampirism 1.10.13
(sha256 E12DAFE7...382F97), Tensura 2.0.1.5, Create Vampirism 1.0, Alex's Caves 2.0.10, Deep Aether 1.1.5.1,
Born in Chaos 1.7.6, Quark 4.1-490 and L_Ender's Cataclysm 3.33. No item id, drop, recipe or loot changed.
Vampires are unchanged. Everything below is optional tag data or a hook that runs only with Create Vampirism.

## What Werewolves reads (jar and its sources)

- `Helper.isMeat` = the item has a food component **and** is in `werewolves:werewolf_food`
  (or the config `customMeatItems`).
- `Helper.isRawMeat` = `isMeat` **and** in `werewolves:raw_food` = `#c:rawmeats` + `#werewolves:raw_fish`.
- A werewolf player (`PlayerMixin.eatWerewolf`): food is scaled by the `FOOD_GAIN` attribute; a raw meat then
  gets nutrition and saturation **doubled**; other meat keeps its value; non-meat gives 0 unless the
  player has the `not_meat` skill.
- `werewolf_food` holds `#werewolves:raw_food`, so anything put in `c:rawmeats` or `werewolves:raw_fish`
  also becomes edible for a werewolf (if it has a food component).

## Werewolf side

`data/c/tags/item/rawmeats.json` (additive, every entry `"required": false`):

| item | mod |
|---|---|
| `tensura:raw_armorsaurus_meat`, `raw_blade_tiger_meat`, `cattledeer_beef`, `raw_giant_bat_meat`, `raw_serpent_meat`, `giant_ant_leg`, `knight_spider_leg` | Tensura |
| `alexscaves:vesper_wing` | Alex's Caves |
| `deep_aether:raw_quail` | Deep Aether |
| `born_in_chaos_v1:monster_flesh` | Born in Chaos |
| `cataclysm:amethyst_crab_meat` | L_Ender's Cataclysm |
| the ten Create Vampirism organs (below) | Create Vampirism |

`data/werewolves/tags/item/raw_fish.json` (additive, optional): `#c:foods/raw_fish` and `#c:raw_fish`.
In the pack these hold only raw fish: vanilla's, Tensura's six raw fish and fins, Alex's Caves'
trilocaris_tail/radgill/lanternfish/tripodfish/sea_pig, Deep Aether's raw_aerglow_fish, Deeper Darker's
angler_fish and Alex's Mobs' blobfish/flying_fish/raw_catfish/cosmic_cod.

Cooked items are never listed. `#tensura:raw_monster_consumables` was not used as a whole because it also
holds `chilled_slime`.

## Create Vampirism organs made edible

`compat/bloodaddons/CreateOrganFoods` adds a food component through `ModifyDefaultComponentsEvent` (the
pattern the wolfsbane plants use). The main class registers it only when `create_vampirism` is loaded; it
names no Create Vampirism class, and an organ that already has a food component is left alone.

| organ | nutrition | saturation | hybrid blood |
|---|---|---|---|
| `create_vampirism:liver` | 6 | 0.4 | 3 (`#supernaturalbloodlines:livers`) |
| `create_vampirism:animal_liver` | 5 | 0.35 | 3 (`#supernaturalbloodlines:livers`) |
| `brain`, `guts`, `lungs`, `stomach` | 3 | 0.3 | 1 (`#supernaturalbloodlines:raw_meats`) |
| `animal_brain`, `animal_guts`, `animal_lungs`, `animal_stomach` | 2 | 0.25 | 1 (`#supernaturalbloodlines:raw_meats`) |

The humanoid liver matches `werewolves:liver` (6 / 0.4). The other organs are at raw-beef level (3 / 0.3),
and the animal ones are a little lower. None has a food effect. These values are a design choice, because
Create Vampirism ships no food values.

Arm, leg, cut meat, compressed cut meat, processed cut meat and Bloody Mass stay non-food. They are Create
processing inputs.

## Hybrid / tribrid / Original hybrid blood

A hybrid type's blood from food comes only from `BloodThirst.eatRaw` -> `RawMeatBlood.drops`:

1. `#supernaturalbloodlines:livers` = 3: `werewolves:liver`, `create_vampirism:liver`, `create_vampirism:animal_liver`.
2. 1 drop: vanilla raw meat, `#c:foods/raw_meat`, `#c:raw_meat`, and the new `#supernaturalbloodlines:raw_meats`,
   which holds the eight non-liver Create organs, `quark:crab_leg`, `born_in_chaos_v1:monster_flesh`,
   and `cataclysm:amethyst_crab_meat`. `alexscaves:dinosaur_chop` is left out: it is a placed block eaten by
   right-clicking it, so a held-item food tag never applies. `artifacts:everlasting_beef` is left out
   because it is infinite food.
3. Hearts: their own explicit mapping, `RawMeatBlood.HEARTS`, not the livers tag (see below). Heart blood
   counts as human blood for saturation.

The fish behaviour is unchanged. `BloodThirst` does not read `werewolves:raw_fish`, so hybrids still get 1
drop only from the fish that other mods put in `c:foods/raw_meat` / `c:raw_meat` (Tensura's fish, Alex's Mobs'
lobster tail).

### The heart conversion

From the Vampirism 1.10.13 jar (javap of `ModItems.lambda$static$69` / `$91`, both
`VampirismItemBloodFoodItem`):

| heart | human food | vampire food | blood a vampire drinks |
|---|---|---|---|
| `vampirism:human_heart` | 5 / 1.0 | 20 / 1.5 | 20 |
| `vampirism:weak_human_heart` | 3 / 1.0 | 10 / 0.9 | 10 |

`VampirismItemBloodFoodItem.finishUsingItem` passes the vampire food's nutrition to `drinkBlood`.
`BloodStats.maxBlood` starts at 20 (`bipush 20`). A hybrid type's thirst runs 0 to 20
(`HybridFeed.MAX_THIRST`). The two bars use the same scale, so the same share of a full bar is the same
number of points: the human heart gives 20 and the weak heart gives 10, capped at 20 by
`BloodThirst.addThirst`. `RawMeatBloodTest` fails if `MAX_THIRST` ever changes, so the conversion would then
have to be redone. A non-vampire who eats a heart still gets Vampirism's own Nausea.

## Tests

- `RawFoodTagsDataTest` (unit): the four tag files list exactly the approved ids, every entry is optional,
  nothing cooked, smoked, infinite or a heart is listed, and every item id (plus both hearts) exists as an item
  model in a pack jar (skipped without the pack folder).
- `RawMeatBloodTest.heartsGiveTheVampireAmount` (unit).
- `RawFoodGameTests` (registered with Create Vampirism, Create, Vampirism, Werewolves, Tensura and the species
  part). Each item is really eaten through its own `finishUsingItem`, then the use-finish event:
  - a werewolf at 0 food gets twice its FOOD_GAIN-scaled nutrition from the seven Tensura raw meats and the ten
    Create organs;
  - `tensura:cooked_armorsaurus_meat` is not in `werewolves:raw_food`, is not doubled, and gives a hybrid no blood;
  - each hybrid type gets +3 from both Create livers and +1 from the other eight organs;
  - arm, leg, cut meats and Bloody Mass have no food component;
  - for each heart, a level 1 vampire emptied to 0 blood eats it, and each hybrid type at 0 thirst gains the
    same amount; a hybrid at 15 is capped at 20.
- `BloodAddonGameTests` now expects both Create livers in `#supernaturalbloodlines:livers`.

## Limits

- Not playtested in a client.
- Quark, Born in Chaos, Alex's Caves, Deep Aether and Cataclysm are not in the GameTest jar set, so their items
  are covered only by the jar-id check, not by an eating test. Whether they have a food component was not
  checked in bytecode.
- Per-world Werewolves serverconfig (`customMeatItems`, `customRawMeatItems`) was not checked.
