# Touch weaknesses: what a supernatural creature feels when it holds or carries a weakness item (spec)

Owner request and approval 2026-12-07. Branch `feature/touch-weaknesses` (from main 8a9e315c). Rules R551 to R555. Everything lives in the **artifacts** part
(`parts/artifacts/touch/`), which requires Vampirism only; Werewolves-only pieces sit in `parts/artifacts/werewolves/` and are registered behind
`isLoaded("werewolves")` (as the wolfsbane strains are); Enchanted garlic is named by item tag entries that resolve only when Enchanted is there.

## Kinds (one predicate each, reused)

| Name | Who | Predicate |
|---|---|---|
| ash bound | what Mountain Ash stops: vampires, werewolves, hybrids, Originals, heretics, tribrids (an Augustine too) | `Supernatural.isAshBound(player)` |
| vampire kind | vampires, Originals, hybrids, heretics, tribrids | `Supernatural.isVampiric(player)` |
| werewolf kind | werewolves, hybrids, tribrids | `WolfsbaneStrains.isWerewolfType(player)` (Werewolves only) |

Witches and humans are none of these: they touch everything freely. A Ghoul is a vampire once its turning completes (the predicates already say so).
Creative and spectator players are skipped by every effect below (lead's pick).

## Items

- **Loose Mountain Ash** = item tag `supernaturalbloodlines:touch/loose_mountain_ash` = the dust (lead's pick: the tree's logs, planks, leaves and sapling are wood, not loose ash).
- **Jar of Mountain Ash** `mountain_ash_jar` (new): stacks to 1, data component `ash_uses` (default 16, 0 to 16), tooltip "Uses: n / 16", a bar when not full.
- **Loose vervain** (item tag `touch/loose_vervain`) = `vervain` (the herb). Not loose (lead's pick): `vervain_seeds` (a seed is not the herb), `vervain_tea` (a drink in a bottle), the sealed pouch.
- **Loose wolfsbane** = every plant `WolfsbaneStrains.strainOfPlant` names: Werewolves' wolfsbane, Enchanted's flower (tag `wolfsbane/common`), yellow, northern blue and wolf lichen. Not loose (lead's pick): the seeds and the three ashes (the cures).
- **Sealed Vervain Pouch** `sealed_vervain_pouch`, **Sealed Wolfsbane Pouch** `sealed_wolfsbane_pouch` (Werewolves only). Storage only: they are not vervain or wolfsbane for any other rule. Crafting: leather + vervain; paper + common wolfsbane; each one alone gives the herb back (the pouch opens to `werewolves:wolfsbane`, lead's pick).
- **Garlic** = item tag `touch/garlic` = `vampirism:garlic`, `enchanted:garlic` (both `required: false`).
- Silver and white oak: held, nothing happens (R95 unchanged).

## Behaviour (all only with `touch_weaknesses` on, default on)

1. **Loose ash, ash bound** (R551): the player cannot pick it up (the pickup is refused, the item stays). If it is in the inventory, an armour or hand slot, or the cursor by any route, it is dropped at once (checked every 5 ticks on the player's own tick) and the player takes **2.0 damage (1 heart)** of our damage type `touch_burn` (bypasses armour), at most once per 40 ticks per player.
2. **Jar** (R552): an ash-bound carrier gets **Weakness I** while the jar is anywhere in the inventory and **Slowness I** while it is in either hand. Anyone else feels nothing. Carrying never breaks a ring and never blocks the carrier (no change to `AshBarrier`). A human or witch pours a line with the jar exactly as with dust (same placement, walls and ceilings); **each placed ash block costs 1 use** (none in creative). The last use turns the jar into a glass bottle. An ash-bound player who tries to pour is refused with an action-bar line and no use is spent. Crafting: glass bottle + dust (16 uses). Refill (lead's pick): jar + dust in a shapeless recipe gives a full jar (one dust refills it; it does not check that the jar is empty).
3. **Loose vervain in a hand** (R553): a vampire kind takes **1 damage** (`touch_burn`) once per second (20 ticks) and **Weakness I** while it is held in the main or off hand. **Loose wolfsbane in a hand**: the same for a werewolf kind. In an inventory slot: nothing. A **pouch** carried anywhere (or held) by its kind gives **Weakness I only**, no damage. A hybrid or tribrid feels both herbs.
4. **Garlic in a hand** (R554): a vampire kind gets Vampirism's garlic effect (`vampirism:garlic`, level I, 100 ticks, renewed each scan; a vampire player's Disguise ends, as Vampirism's own garlic hit does). An Augustine with Garlic Ward (S-AUG-1, R203) is immune because the existing Ward denies the effect.
5. **Switch and gating** (R555): `touch_weaknesses` (artifacts config, Admin row, translated name). Off: no pickup block, no drop, no burn, no effect, no refusal to pour. The jar and the pouches still exist and craft. Items and recipes need the artifacts part; the wolfsbane pouch and its recipes need Werewolves.

## Lead's picks (not asked)

Creative/spectator skipped; loose ash = dust only; 2.0 damage and 40-tick cooldown for ash; vervain seeds and ashes not loose; one dust refills a jar; pouch opens to `werewolves:wolfsbane`; garlic effect 100 ticks; scan every 5 ticks; own damage type `touch_burn`; JEI info page for the jar; placeholder art for the jar and both pouches (`tools/art/touch_items_placeholder.py`, awaiting owner approval).

## Not done

The creative/spectator skip has no test (a fake player cannot be put in creative). No in-game look at the jar, pouches or their tooltips (placeholder textures). Curios and Accessories slots are not scanned for the jar or herbs (inventory, armour, hands and cursor only).
