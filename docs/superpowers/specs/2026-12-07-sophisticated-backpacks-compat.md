# Sophisticated Backpacks compat (design note)

Owner, 2026-12-07: "compat with Sophisticated Backpacks so that our rules don't get bypassed by using it". Optional: nothing changes without the mods, and neither is in `neoforge.mods.toml`. Rules R660 to R663 (main already has R570 to R579, R590 to R596; R600 to R609 are left for the other branches). Every pick below is the lead's pick.

## Mods and licences

| Mod | Version | Build coordinate | Licence |
| --- | --- | --- | --- |
| Sophisticated Backpacks | 3.26.25.2272 (`sophisticatedbackpacks`) | `maven.modrinth:sophisticated-backpacks:7DcHlWYj` | All Rights Reserved |
| Sophisticated Core | 1.5.46.2518 (`sophisticatedcore`, required by both others) | `maven.modrinth:sophisticated-core:nSlqipzg` | All Rights Reserved |
| Sophisticated Storage | 1.6.27.2261 (`sophisticatedstorage`) | `maven.modrinth:sophisticated-storage:FX2sZ99G` | All Rights Reserved |

All three are All Rights Reserved: they are `compileOnly` and dev-run `localRuntime` only, never bundled, and no code of theirs is copied. What we use: the `PlayerInventoryProvider` slot walk and `BackpackWrapper.fromExistingData` (their public API, which finds a backpack wherever it is worn), and three mixin hooks named by method and string (their code is not on our compile classpath for them, and none is copied): `CommonEventHandler.onItemPickup`, `MagnetUpgradeWrapper.canNotPickup`, `FeedingUpgradeWrapper.isEdible`. They have no event or checker we could use (the pickup handler ignores a refusal, the magnet's checker does not know the player, the feeding upgrade has no hook at all), so a mixin each is the smallest thing that holds; a Backpacks update that renames one leaves a log warning and a failing GameTest (`require = 0`, `BackpacksMixinPlugin.postApply`). Modrinth's jars are one byte different from the CurseForge jars of the owner's pack (packaging); same versions.

## What was read (rules that look at a player's items)

| Rule (where) | Looks at | Backpack bypass? | Pick |
| --- | --- | --- | --- |
| R552/R553 Jar of Mountain Ash, vervain and wolfsbane pouches (`Touch.scan`) | inventory, armour, offhand, cursor | **Yes**: a backpack hides them (worn in the chest slot, Curios or Accessories, in the pack, held, nested) | R660: what is inside a carried backpack counts as carried |
| R551 loose ash in the pack (`Touch.scan`) | same | **Yes**: same | R660: loose ash in a carried backpack is taken out, dropped, and burns, as in the pack |
| R551 loose ash pickup (`ItemEntityPickupEvent.Pre`) | the item on the ground | **Yes**: Backpacks' pickup upgrade runs on the same event at normal priority, ignores a refusal and puts the ash in the pack | R661: a mixin on its pickup handler asks `Touch.refusesPickup` first and skips the handler |
| R551 magnet upgrade | the item on the ground | **Yes**: the magnet never fires the pickup event | R661: a mixin on the magnet's `canNotPickup` (the wearer is an argument there) refuses loose ash for an ash-bound wearer; a placed backpack has no wearer and keeps its magnet |
| Desiccated and downed "can do nothing" (`AshDagger`, `Downed`: `UseItemEvent.Start` denied) | the action | **Yes**: the feeding upgrade starts the meal, ignores the denial and finishes it | R662: the upgrade never feeds a desiccated or downed player |
| R546/R548 hybrid hunger is blood, cooked food gives nothing (`BloodThirst`) | the food | **Partly**: the mirror already takes the food back, so nothing is gained, but the upgrade eats the whole stack for nothing, again and again | R662: the upgrade feeds a hybrid only raw meat (which fills blood through the finish event, R545) |
| Vampire food (Vampirism pins food at 10) | none of ours | No rule of ours; the upgrade's meals fire the finish event, so vervain and garlic bread hurt as by hand | none |
| Vervain protection (`VervainRules.protects`: effect or offhand) | offhand | No: a backpack never protected; refill or swapper cannot move vervain to the hand without it being used | unchanged (pinned by a test) |
| Rings, anchors, Cure, charters, Elixir, spirit contracts, blood bottles, glass bottle (`InventorySlots`, `AnchorItems`, `Charters`, `BossEvents17d`, `SpiritContractsSync`) | pack, armour, offhand (rings and anchors also Curios or Accessories) | No: they are benefits or costs paid from the pack. A benefit inside a backpack stays off, as in a vanilla shulker box | R663: only things that weigh on a creature count from a backpack |
| Placed backpack, Sophisticated Storage chests, barrels and shulker boxes | none | storage, no player carries them | no effect (a placed backpack keeps its magnet and its jar weighs on nobody; pinned by tests) |
| Inception upgrade (backpacks in backpacks), crafting, cooking, tool swapper, restock, refill, deposit, sleeping, mob catcher | none of our rules | The swap and refill upgrades only move items between slots of the pack; restock only tops up stacks that are already there. Mob Catcher is a config list of its own | no code; nested backpacks are read to depth 8 |

Not covered, and said so: a jar or pouch put straight in a Curios or Accessories slot (not in a backpack) is still not scanned (R555 note); Ender Linker linked backpacks are read as the item's own data; Mob Catcher can take any mob its config allows (a pack that wants our NPCs out lists them in its config).

## Rules

- **R660** Backpacks are not a hiding place for what weighs on a creature. For an ash-bound player (R551) Touch also reads the contents of every backpack the player carries (main inventory, hands, chest slot, Curios, Accessories, backpacks inside backpacks to depth 8): a Jar of Mountain Ash or a sealed pouch inside weakens as in the pack (R552, R553); loose Mountain Ash inside is taken out, dropped, and burns (R551). Follows `touch_weaknesses`.
- **R661** A backpack never picks up loose Mountain Ash for an ash-bound player: not the pickup upgrade, and not the magnet upgrade of a backpack that player wears or carries. Everything else is still picked up, and a placed backpack keeps its magnet. Follows `touch_weaknesses`.
- **R662** The feeding upgrade does not feed a desiccated or a downed player, and feeds a hybrid type (hunger is blood, R546) only raw meat.
- **R663** A backpack never counts for an item that helps only when held or worn (rings, vervain, anchors, the Cure).

## Build and gating

`compat/backpacks` is not a part. `Backpacks.register()` runs from `ArtifactsPart.init` after `Touch.register()` and only when `sophisticatedbackpacks` and `sophisticatedcore` are both loaded. The mixin config `supernaturalbloodlines.backpacks.mixins.json` is applied by `BackpacksMixinPlugin` only with both mods. The pickup and magnet hooks ask `Backpacks.refusesPickup` (off until `register` ran, so with the artifacts part off they do nothing); the feeding hook asks `shared/supernatural/EatingVeto`, which `AshDagger`, `Downed` and `BloodThirst` fill (so that mixin needs no part). A jar or loose ash in a Curios or Accessories slot that holds a backpack is found by Backpacks' own slot walk; `BackpacksCuriosGameTests` and `BackpacksAccessoriesGameTests` pin it (registered with those mods). `keepOnly` ids `sophisticatedbackpacks`, `sophisticatedcore` (brought by the other two), `sophisticatedstorage`; flags `-PnoBackpacks`, `-PnoStorage`. CI sets: `backpacks`, `backpacks+storage`, `vampirism+backpacks`, `vampirism+werewolves+backpacks`, `all-noBackpacks-noStorage`. `LogCheckMatrixTest` counts 36 to 41.

## Tests

Unit: `EatingVetoTest`. GameTests (`compat/backpacks`, set `vampirism+backpacks`, Werewolves ones in `vampirism+werewolves+backpacks`): each one first with a human or a control that proves the upgrade works in the test, then with the ash-bound player; every one fails without its fix. A set without Backpacks is unchanged (`all-noBackpacks-noStorage`, and every older set).
