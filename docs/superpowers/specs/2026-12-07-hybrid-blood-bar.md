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

## Hunger is blood: one value (R546, R548; owner correction 2026-12-07)

The first build (6487b4e2) kept vanilla hunger running silently beside the blood shown. The owner's correction: "the idea was to share the Vampirism bar as well, connecting how we've done for vampires in Tensura as well. So the hunger connected with the blood thirst, so that our raw meat + blood works correctly." So a hybrid type has **one bar: hunger is blood**.

**How a vampire's bar works.** Vampirism's `BloodStats` (one per player, inside `VampirePlayer`) is ticked by `VampirePlayer.onUpdatePlayer` only when the player's faction level is above 0. Each tick it pins vanilla's food level to 10 (so the player can sprint and never starves), moves the vanilla exhaustion into its own blood exhaustion (4 per blood point, 6 in a vampire biome) and zeroes vanilla's, and heals the player with blood. Our Tensura link (`BloodInFoodSpot`) only **draws**: it hides Tensura's food number and draws our drop and Vampirism's blood in the same place; it never writes Tensura's food.

**Design (lead's pick): (a) mirror, not (b) Vampirism's `BloodStats`.** (b) fails the check: `BloodStats` ticks only for a Vampirism faction level above 0, its mutators (`addBlood`, `setBloodLevel`, `addExhaustion`) are package-private, and a player has one faction (a hybrid is in the Werewolves faction). Using it would need a mixin or reflection and would make the hybrid a vampire. So `BloodThirst.syncHunger` does the same job from our side: the thirst is the value, the vanilla food level is a mirror of it.

- Each tick `HybridHunger.blood(mirrored, thirst, food)`: if the thirst changed from outside (bottle, bite, raw meat, command, the first tick after a login) it wins and the food level is set to it; otherwise vanilla can only have lowered the food (exhaustion, starvation, Hunger effect), which is blood spent, or raised it (eaten food), which is taken back. Saturation is held at 0, so vanilla spends 1 point per 4 exhaustion, and every write goes through `setThirst`, which also writes the food level.
- **Migration:** a saved hybrid keeps its thirst as blood; its old food level is overwritten.
- **Food (lead's pick):** only the raw meats of R545 give blood (liver 3, raw 1), a bite and a bottle 5; cooked food, fish, bread give nothing (eaten and wasted). A hybrid at 20 cannot eat (vanilla needs a free food point).
- **Regeneration (lead's pick):** vanilla's natural regeneration runs on the mirrored food, so at 18 or more blood the hybrid regenerates and it costs blood through exhaustion, like a vampire healing with blood. **Sprint:** only above 6, as with food. **Empty:** vanilla starvation damage and Weakness I (R547).
- **Rate (lead's pick, risk):** the exhaustion cost is on top of the old slow fall of R42 (1 per minute, halved by Steady Thirst). An active hybrid spends blood about twice as fast as a vanilla player spends food. If playtest finds it too hard, tune by weighting the exhaustion or dropping the timer; the pure rule does not change.
- Without Werewolves nothing runs (the species part is off), as before.

## Filling (R545)

Drinking and biting already fill (bottle +5, Bite +5). New: **eating raw meat** adds blood on top of the food's own value, in blood points (the 0 to 20 number):

| Food | Blood |
| --- | --- |
| `werewolves:liver` | 3 (lead's pick) |
| raw beef, porkchop, mutton, chicken, rabbit | 1 each (lead's pick) |
| cooked meat, any fish, rotten flesh, anything else | 0 |

"Super short gives": a point falls after one minute (the existing 1200 tick decay), so a raw bite is a little and short by design (lead's pick; no separate timer). Server side, on `LivingEntityUseItemEvent.Finish`, hybrid types only; the table is pure (`RawMeatBlood`) and names the liver by id, so the Werewolves item is never linked. Vampirism's bite never reaches a hybrid (they are not in its faction), so our Bite and bottles are the drink routes.

## Effects when empty (R547)

The Weakness / Strength rules are unchanged. At 0: Weakness I; at 15 or more: Strength I; the Thirst Mastered task (L-HYB-2a) counts days at 15 or more. Since the food level mirrors the blood (R546), empty blood also means vanilla starvation damage.

## Not built

- Half-drop sprites of our own (the half drop is the lower half of the full sprite).
- Rendering was **not seen in a client**: the drawing code compiles and the pure rule and server side are tested.
