# Hybrid blood bar (2026-12-07)

Owner (playtest screenshot as a Hybrid, the HUD showed the food number and drumsticks): "hybrid/tribrid should keep the blood drops in the food HUD! (that can also be filled by eating raw meat (liver being the best) but super short gives..." Approved, no questions; open calls are marked **lead's pick**. Rules R544-R547 in SPECIES-RULES.md.

## What existed

- **Hybrid thirst** is `BloodlineState.thirst()`, 0 to 20 (default 20), saved and synced with the bloodline. `BloodThirst` (species part, Werewolves only) lowers it by 1 every 1200 ticks (2400 with Steady Thirst, S-HYB-1), refreshes short effects each second (Weakness I at 0, Strength I from 15) and fills it: a human-blood bottle +5 (`BloodBottleRules` THIRST), our HUD Bite on a victim +5 (`HybridFeed`, R110 row 3). Hybrid, Original hybrid and tribrid are the hybrid types (`Species.hybridType()`); all three already have it. No new store is needed.
- **The HUD showed none of it.** `BloodSpotRule` knew two blood cases: a Vampirism vampire with Tensura (their blood in Tensura's food number, "20" beside the food icon) and a vampire without Tensura (Vampirism's own bar). A hybrid sits in the Werewolves faction, so Vampirism gives it no blood stats and it saw plain food.

## What the bar shows and where (R544)

- A hybrid type with Vampirism and Werewolves loaded sees its **thirst as blood**, both where food would be:
  - **With Tensura:** Tensura's food number and icon ("20 [drop]") are replaced by our drop and the thirst, by `BloodInFoodSpot` (the same code path and the `blood_in_food_spot` setting as a vampire).
  - **Without Tensura:** vanilla's food bar is skipped and **ten drops** are drawn in its place (`HybridBloodBar`, same 9 px step and height, two points a drop, half a drop for an odd point). `blood_empty.png` and `blood_full.png` (ours, already used for the vampire) are the sprites; a mount's own hearts still win the place, as in vanilla.
- A plain werewolf, a human and every other species keep their food. A Vampirism vampire keeps Vampirism's bar (or Tensura's food spot with our drop) unchanged.
- Pure choice: `BloodSpotRule.sourceOf(species, vampirismVampire, werewolves)` and `decide(...)`. A saved hybrid species without Werewolves has no thirst effects, so it shows food.

## Hunger (R546, lead's pick)

The food level is **not removed**: it still falls, still fills from eating, and starvation, sprint-blocking at 6 and natural regeneration work as in vanilla. The bar only shows blood in its place, so hunger is silent. Why: removing hunger would change every plain-vanilla rule (regen, sprint) for three species; hiding a number is the smallest change. Risk: a hybrid can starve without a warning on the HUD; the owner may want a hunger hint (not built).

## Filling (R545)

Drinking and biting already fill (bottle +5, Bite +5). New: **eating raw meat** adds blood on top of the food's own value, in blood points (the 0 to 20 number):

| Food | Blood |
| --- | --- |
| `werewolves:liver` | 3 (lead's pick) |
| raw beef, porkchop, mutton, chicken, rabbit | 1 each (lead's pick) |
| cooked meat, any fish, rotten flesh, anything else | 0 |

"Super short gives": a point falls after one minute (the existing 1200 tick decay), so a raw bite is a little and short by design (lead's pick; no separate timer). Server side, on `LivingEntityUseItemEvent.Finish`, hybrid types only; the table is pure (`RawMeatBlood`) and names the liver by id, so the Werewolves item is never linked. Vampirism's bite never reaches a hybrid (they are not in its faction), so our Bite and bottles are the drink routes.

## Effects when empty (R547)

Unchanged. At 0: Weakness I; at 15 or more: Strength I; the Thirst Mastered task (L-HYB-2a) counts days at 15 or more. Nothing new is added: no damage, no hunger drain.

## Not built

- A hunger hint on the blood bar.
- Half-drop sprites of our own (the half drop is the lower half of the full sprite).
- Rendering was **not seen in a client**: the drawing code compiles and the pure rule and server side are tested.
