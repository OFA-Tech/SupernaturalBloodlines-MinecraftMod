# Create Vampirism 1.0 and MekaVamp 1.0 interoperability

Audited the installed OFA - Holy Packs (Client) jars read-only: Create Vampirism 1.0,
Create 6.0.10, MekaVamp 1.0, Mekanism 10.7.19.85, Vampirism 1.10.13, Werewolves
2.0.3.4, Tensura 2.0.1.5 and Enchanted 4.2.7. The recipes below refer to the shipped
jar data; this audit does not change the instance or its saves.

## Organs and processing

| Input | Evidence and treatment |
|---|---|
| `create_vampirism:liver` and `werewolves:liver` | The former is Create Vampirism's non-animal liver, with its own 180 mB compacting recipe. The latter comes from hunters, villagers and humanoid werewolves (also available as chest loot). They share `#supernaturalbloodlines:organs/humanoid_liver` for processing. The original Create recipe ID still yields 180 mB of `vampirism:blood`; the existing `#create_vampirism:organs` sequenced assembly now accepts both for Bloody Mass. |
| `create_vampirism:animal_liver` | Cow and sheep loot. Still uses the separate 190 mB compacting recipe and is still accepted by Create's Bloody Mass assembly. |
| Brain, guts, lungs and stomach | Create has separate animal and non-animal items and recipes. The shipped data has animal loot from cow/pig/chicken/sheep, varying by organ. No corresponding items were identified in the reviewed mods. The shipped data does not show a player loot source for Create's non-animal organs. |
| Hearts | The blood generator's item handler and vampire blaster recipe require `vampirism:human_heart`. The immortality and Augustine rites also name that item. Vampirism's generic heart tag includes the weak heart; adopting that tag here would widen these inputs. Enchanted creeper heart and Tensura marionette heart have different identities. |

Werewolves' `LiverItem`, the raw-meat tags and Bloodlines' `#supernaturalbloodlines:livers`
feeding tag retain their original behavior. Werewolves tasks that name liver and its
consume-item advancement also keep their own requirements. No loot, stack, food
component or ritual reward is changed.

## Blood and holy water

- Curse of Vampires is a non-drinkable Baron drop used to build the blood generator
  and blood feeder. It supplies neither drinkable vampire blood nor any purity tier.
- Holy Blessing is a reusable Create mixing input: pure salt water plus Holy Blessing
  gives back the Blessing and produces Vampirism's **normal holy water bottle**. Use
  that bottle for the Rite of Purification and holy blaster ammo. Using the Blessing
  directly would skip the bottle-producing step.
- Create's organs and Bloody Mass produce `vampirism:blood`. The raw and compressed
  cut-meat compacting recipes name the same fluid but fail to load in Create 6.0.10
  (`fluid` instead of `id` in the result). Create's Blood Filling Station fills Vampirism's own
  `blood_bottle` using Vampirism's `BloodHelper`. That is the ordinary blood item
  Bloodlines already recognizes. The Blood Offering still tests the exact bottle
  and its blood component.
- MekaVamp's rotary recipe converts `vampirism:blood` to/from `mekavamp:blood`.
  Washing `impure_blood` gives `blood`; it does not upgrade ordinary blood.
  Centrifuging **ten units of `mekavamp:vampire_blood`** gives one unit of
  `pure_blood_0`. Electrolysis of lower-purity fluid yields higher-purity chemical
  plus vampire-blood chemical; infusion combines those chemicals in the reverse
  direction. The 0–4 tiers have their own fluid/chemical rotary recipes. The jar
  registers a 250 mB glass-bottle capability mapping its vampire-blood fluid and
  the five pure fluids to Vampirism's existing bottle items. The shipped recipes
  do not provide a path from ordinary Create blood to the vampire/pure chain or
  a rotary pair for MekaVamp's vampire-blood fluid. No new upgrade or conversion
  recipe is introduced.

## Weapons

`VampireBlaster.use` and `HolyBlaster.use` first require the active Vampirism
vampire and hunter factions respectively, then apply their own ammo/reload
checks. They spawn owner-tracked `ThrowableItemProjectile` subclasses; on impact
the damage uses the level's `magic()` source without attacker attribution.
Vampire shots can feed the owner through `IVampirePlayer.drinkBlood`; holy shots
buff the shooter with resistance and have their own blindness/confusion and
extra-damage logic. These are not silver, white oak, or sword-blocking routes.

The active-faction check means Werewolves-faction hybrids cannot fire the vampire
blaster. Extending that permission and deciding what meter a shot feeds would be
a separate balance decision. Attributing the magic damage would also affect
downstream combat hooks, so the projectile route stays as shipped.

## Reproducing the recipe check

Copy Create Vampirism, Create, MekaVamp, Mekanism, Vampirism and Werewolves to a
scratch directory, then run:

```powershell
.\gradlew.bat --offline runGameTestServer '-PkeepOnly=geckolib,curios' "-PaddonJars=$jars" '-PgameTestDir=build/blood-addon-gametest-pack-jars'
```

With those six jars matching the installed pack by SHA-256, all 2,096 required
GameTests passed. The `blood_addon_interop` batch looked up the live compacting
and sequenced-assembly recipes and checked their ingredients and the humanoid
liver output. A separate `runGameTestServer -PkeepOnly=none` run passed all 81
required tests.

The isolated server also reports five other rejected stock Create Vampirism recipes:
processed cut meat, blood-infused iron, salty water, salt extraction and the blood
feeder. Those are separate addon-data defects; the liver and Bloody Mass recipes load.
