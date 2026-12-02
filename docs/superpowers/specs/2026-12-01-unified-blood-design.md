# Batch B: unified blood (design)

Owner decisions: `.superpowers/sdd/2026-12-01-unified-blood/owner-decisions.md` (#5-#15, #28, the plan 18 audit items). Branch `feature/unified-blood` from `feature/repo-cleanup` @ 446c58ec. Rules added: **R363-R369** in `docs/superpowers/specs/SPECIES-RULES.md` (R362 was the last one used).

## 1. What is wrong today

- Three of our bottles (Original's Blood, Hybrid's Blood, Klaus's Blood) plus Vampirism's two. The item name already says the kind ("Original's Blood"), which breaks plan 18's secrecy rule by itself.
- The drink is decided in five places: `BloodBottles.onRightClick` (Vampirism vampire blood), `OriginalBloodItem`, `KlausBloodItem` (its own branch for a dead line), `HybridBloodItem` (venom only), and three click takeovers for Vampirism's `blood_bottle` (`TurningHandler.onRightClick`, `TransitionHandler.onRightClick`, `BloodThirst.onRightClick`). An empty `vampirism:blood_bottle` counts as human blood (the tag has no fill check).
- A human already in the turning who drinks an Original's blood gets `NAME_SIRE` (the sire is renamed). Plan 18 says refused (#10).
- Free oracles on the kind: a werewolf's click on a non-hybrid Original's blood is refused with "only blood taken from an Original hybrid will do" and the bottle is kept, so a werewolf can test bottles for free. The same line reaches the target of a force-feed (`GiveBloodAction` 137-140 via `BloodBottles.refusal`), so the target learns the giver is an Original (audit HIGH).
- The tooltip label (`blood_label`: a name or `?`) tells a common bottle from a secret one.

The reverted attempt (dd953eb9, b1106ab3) failed on four things this design pins with tests: the Klaus venom cure, the dead-line message, display names written into the species field, recipes in the wrong folder. This design adds no recipe at all (#15).

## 2. One item (R363)

- `supernaturalbloodlines:vampire_blood`, class `parts/species/item/VampireBloodItem`, registered by the species part (`SpeciesRegistries.VAMPIRE_BLOOD`), stacks to 16, drink animation, 32 ticks.
- Name: **"Vampire Blood"**. No tooltip line of ours on it, nor on Vampirism's bottles (#8). `BloodTooltip` and its five lang keys are deleted.
- Data: the existing `supernaturalbloodlines:blood_seal` component only (AES-GCM, R210): the source's kind, UUID, name and mob flag. Nothing else is written. `blood_label` is no longer written; it stays registered (saved data stays dormant) and is stripped from a stack whenever `BloodStamp.migrate` touches it. The old plain `blood_source`/`blood_source_species` keep their current migration.
- A bottle with no seal, or one that does not open, is common vampire blood (as today).
- What a client can still tell: a sealed bottle does not stack with an unsealed one (the nonce differs per seal). That says "someone's blood" versus "anonymous", not the kind; accepted in R210 already.
- Art: `textures/item/vampire_blood.png` and the `_3d` model are copies of `original_blood`'s until the owner approves new art (follow-up, with the `give_blood` icon below).

## 3. One decide() (R364)

`core/blood/BloodBottleRules.decide(Body body, Drink drink) -> Effect` is the only place that decides a drink, pure Java (unit-tested). Every route builds its inputs in one server-side place, `BloodBottles.body(ServerPlayer)` and `BloodBottles.drink(MinecraftServer, ItemStack | BloodSource)`, and runs the result in `BloodBottles.run`.

```java
enum Drinker { HUMAN, HUMAN_IN_TURNING, WEREWOLF, WEREWOLF_IN_TRANSITION, OTHER }
record Body(Drinker drinker, boolean canMark, boolean turningWouldComplete, boolean unstable, boolean thirsty, boolean venomed)
record Drink(@Nullable BloodKind kind /* null = human blood */, boolean startsTransition, boolean lineDead)
enum Effect { MARK, MARK_AND_NAME_SIRE, TRANSITION_BLOOD, UNSTABLE, FEED_TURNING, THIRST, CURE_VENOM, DEAD_LINE, NO_EFFECT, REFUSED, PASS }
```

Drinker: werewolf faction -> `WEREWOLF` or `WEREWOLF_IN_TRANSITION` (hybrids, Original hybrids and tribrids are in the werewolf faction and land here); no faction or a Ghoul -> `HUMAN`, or `HUMAN_IN_TURNING` when `inTurning()`; anyone else (vampire, hunter) -> `OTHER`. `thirsty` = a hybrid type, thirst < 20 and Werewolves loaded. `venomed` = has `HYBRID_VENOM`. `startsTransition` = `TransitionBlood.accepts(hybrid_transition_blood, kind)`. `lineDead` = the kind names a sire and `LineIndex.isDead(source id)`.

Vampire blood (`kind != null`):

| Drinker | names a sire (ORIGINAL, ORIGINAL_HYBRID) | any other kind |
|---|---|---|
| HUMAN, canMark | MARK_AND_NAME_SIRE | MARK |
| HUMAN, not canMark | REFUSED | REFUSED |
| HUMAN_IN_TURNING | **REFUSED** (#10; was NAME_SIRE) | REFUSED |
| WEREWOLF | startsTransition ? TRANSITION_BLOOD : **NO_EFFECT** (was REFUSED) | NO_EFFECT |
| WEREWOLF_IN_TRANSITION | startsTransition ? TRANSITION_BLOOD : **UNSTABLE** (was REFUSED) | UNSTABLE |
| OTHER | REFUSED | REFUSED |

Then, in order: a sire-naming result (MARK_AND_NAME_SIRE, TRANSITION_BLOOD) with `lineDead` becomes `DEAD_LINE`; a `REFUSED` with `venomed` becomes `CURE_VENOM` for a hybrid kind and `NO_EFFECT` for every other kind (panel D2: no refusal, so no free test of the kind and no early release).

Human blood (`kind == null`, a filled Vampirism `blood_bottle` or any other item in `#supernaturalbloodlines:blood_drinks`): `WEREWOLF_IN_TRANSITION` and not unstable -> UNSTABLE; `HUMAN_IN_TURNING` and `turningWouldComplete` -> FEED_TURNING; `thirsty` -> THIRST; everyone else -> `PASS` (we do not touch the click; a vampire drinks it through Vampirism as today). The transition goes first, as today.

`run` (the one executor): MARK -> `TurningHandler.drankVampireBlood`; MARK_AND_NAME_SIRE -> `BloodDrink.drank(..., marks=true)` + `drankVampireBlood`; TRANSITION_BLOOD -> `BloodDrink.drank`; UNSTABLE -> `TransitionHandler.drankOtherBlood`; FEED_TURNING -> `TurningHandler.drankHumanBlood`; THIRST -> `BloodThirst.addThirst(p, GAIN)`; DEAD_LINE -> action bar `supernaturalbloodlines.blood.dead_line`; NO_EFFECT -> action bar `bottle.no_effect`; REFUSED -> nothing (the caller tells the drinker, bottle kept); CURE_VENOM -> nothing more. Any consumed drink of a kind that `curesVenom()` also removes `HYBRID_VENOM` (R366). Every consumed drink (everything but REFUSED and PASS) uses one bottle up (`TransitionHandler.useUpBottle`, which gives the glass bottle back).

Why the three changes are safe: each removes a branch whose only visible difference was the kind. A werewolf now drinks any bottle that does not start the transition and is told "The blood does nothing for you" (the bottle is used up, so testing bottles costs them). In the transition, any blood that is not accepted blood ruins it, which is R40's "any other blood".

Refusal text (`BloodBottles.tellRefusal(ServerPlayer)`, the one refusal sender for a click and a force-feed; the action bar every time, the chat copy at most once per 40 ticks per player and line): `HUMAN_IN_TURNING` -> `bottle.turning_has_you`, anyone else -> `bottle.refused`. It takes no source. The key `supernaturalbloodlines.hybrid.blood_refused` is deleted.

## 4. Vampirism's bottles (R365)

Accepted only where Vampirism is loaded. All of this lives in the species part, which requires `vampirism` and `enchanted`, so no extra `isLoaded` is needed in its code; the item ids are only in the two item tags with `"required": false` (they stay as they are).

- `vampirism:vampire_blood_bottle` (`#supernaturalbloodlines:vampire_blood`): common vampire blood, or the sealed kind if it carries a seal (old player-bottled ones and old NPC-Original drops). Not drinkable by anyone through Vampirism, so our click takeover decides it (`BloodBottles.onRightClick`, as today).
- `vampirism:blood_bottle` (`#supernaturalbloodlines:blood_drinks`): human blood **only when it holds blood** (`FluidUtil.getFluidContained(stack)` amount > 0; an item with no fluid handler, from a datapack, counts). One click uses the whole bottle, as today.
- One click listener, `BloodBottles.onRightClick`, replaces the three takeovers in `TurningHandler`, `TransitionHandler` and `BloodThirst`; the `LivingEntityUseItemEvent.Finish` listeners for datapack items that are really drinkable stay. It keeps its place after `Downed`'s click denial (SpeciesPart's ORDER MATTERS comment).
- We never replace, rename or re-register a Vampirism item (#6).

## 5. Venom cure and dead lines (R366)

- `BloodKind.curesVenom()`: true for HYBRID, ORIGINAL_HYBRID, TRIBRID. Hybrid's Blood (always one of these, from the rite) and Klaus's blood (ORIGINAL_HYBRID) both keep curing werewolf venom, as a property of the sealed kind, invisible to a client (#11). A venomed vampire may drink such a bottle even though the table refuses vampires (`CURE_VENOM`); a venomed vampire's click on any other bottle is refused with the usual line, so the bottle is kept and nothing about it is said.
- A bottle of an Original whose line is dead (Klaus after white oak) still cures and says `supernaturalbloodlines.blood.dead_line` ("The blood has gone still. It cannot turn anyone now."), no mark, no sire, no transition. This replaces `item.supernaturalbloodlines.klaus_blood.dead_line`.

## 6. Where bottles come from (R369)

- **Bottle my blood** (#15): unchanged rules (R211), but the output is our `vampire_blood`, sealed with the player's kind. It no longer needs `vampirism:vampire_blood_bottle` to exist.
- **Rite of Original's Blood / Rite of Hybrid's Blood**: same rite ids and rules, output is a sealed `vampire_blood`.
- **NPC Original drops** (`BloodDrops`): the `vampire_blood_bottle` an NPC Original drops is replaced by a sealed `vampire_blood` of the same count. A common vampire mob's drop stays Vampirism's bottle, unstamped.
- **Klaus**: drops a `vampire_blood` sealed `BloodSource(KLAUS uuid, "Klaus", true, ORIGINAL_HYBRID)`; every Vampire Blood is fire resistant (`klaus_blood` was, and a flag only Klaus's bottle had would tell it apart); the bosses part needs the species part, so there is no other case.
- No new recipe (#15).
- **Rite of the Moon**: its ingredient becomes `supernaturalbloodlines:vampire_blood`, any kind. Checking the kind would turn the rite into a test for "is this an Original's blood".
- **Rite of the Locator**: one rite, `rite_of_the_locator_original_blood` (kept id, so progress is kept), ingredient `vampire_blood`, shown as "Rite of the Locator: Blood": it finds whoever a sealed bottle was taken from; an unsealed one is refused as today. `rite_of_the_locator_hybrid_blood`'s rite file, book entry and unlock-table id go (its ingredients would now be identical); its known/sealed advancements stay (required-mods rule 3).

## 7. Old items in saved worlds (R367, #7)

Checked against NeoForge 21.1.265: `ItemStack.CODEC` reads `id` through `BuiltInRegistries.ITEM.holderByNameCodec()`, which calls `MappedRegistry.getHolder(ResourceLocation)`, which follows `BaseMappedRegistry.resolve` (registry aliases). `DeferredRegister.addAlias(from, to)` must be called before `RegisterEvent`. So an alias rewrites the id **wherever a stack is decoded**: player inventory, ender chest, chests, shulker boxes and bundles (their contents components), item frames, dropped items, hoppers, modded containers. The stack keeps every component.

- `supernaturalbloodlines:original_blood` -> alias to `vampire_blood`. Its seal (or old plain source, migrated as today) carries the kind. An unsealed one (only `/give` or creative ever made those; it was "blood from nobody") becomes common vampire blood.
- `supernaturalbloodlines:hybrid_blood` is **not** an alias (panel round 1, D3): a bare Hybrid's Blood from the first release (v0.2.0-alpha) has no seal, so an alias would turn it into common vampire blood and lose the cure. It stays registered by the species part as a hidden legacy item (`LegacyHybridBloodItem`, like `klaus_blood`) that converts on its first touch. A sealed one keeps its seal; a bare one is sealed as a HYBRID source (nil UUID), so it still cures venom.
- `supernaturalbloodlines:klaus_blood` cannot be an alias: it never had a component, so an alias would turn it into common blood and lose Klaus and the cure. It stays registered by the bosses part as a legacy item (`KlausBloodItem`, no creative tab, in `c:hidden_from_recipe_viewers`). Both legacy items (`LegacyBloodItem`) turn into a `vampire_blood` the first time they are touched: in a player's inventory (`inventoryTick`), when a real container's menu that holds one opens (`PlayerContainerEvent.Open`; another mod's virtual slots are left alone), when a dropped item or item frame with one joins the level (`EntityJoinLevelEvent`), and when it is used. Until then it still works (its use runs the same `decide`). The bosses part needs the species part, so there is no "species part off" case for Klaus's Blood: with the species part off the bosses part is off too and the item is gone.
- The `original_blood` alias and the legacy items are registered with the species part. With the species part off none of them exists, so these stacks are dropped on load, like any item of a part that is off (required-mods rule 5; unchanged from today).
- A bare old Original's Blood (no seal, only `/give` or creative made those) becomes common vampire blood: the documented choice (it was "blood from nobody").
- **Rollback.** An older build does not know `vampire_blood`, so it drops every bottle on load (and possibly a shulker box that holds them). The CHANGELOG says to back the world up first.

## 8. Turning, hybrid and tribrid (R364 rows, #10, #13, #14)

- Human: Vampire Blood (any kind) marks; an Original's also names the pending sire (`MARK_AND_NAME_SIRE`). Dying with it starts the turning; a filled `blood_bottle` (or a Ghoul's bite) finishes it.
- Human already in the turning: every vampire blood is refused, "The turning already has you." (#10). The pending sire stays the one from before death.
- Werewolf: accepted Original's blood (`hybrid_transition_blood`: Original hybrid by default, any Original with `original`) gives `TRANSITION_BLOOD`; dying starts the transition; Doppelganger Blood completes it as HYBRID, or as **TRIBRID for a witch-werewolf** (#14, existing `BloodlineRules.doppelgangerBlood`; this batch pins it end to end with the unified bottle). Any other blood during the transition makes it unstable.
- Hybrid types: a filled `blood_bottle` feeds the thirst (+5), as today, now through `decide`.

## 9. Force-feed (R368, audit HIGH)

`GiveBloodAction` goes through the same `decide` (`Drink` built from the giver's live source, `lineDead` false). Then `ForceFeedRules.withoutConsent` for an unwilling target: `TRANSITION_BLOOD` -> `NO_EFFECT` (was REFUSED), `MARK_AND_NAME_SIRE` -> `MARK`; `NAME_SIRE` no longer exists.

- What a force-fed target hears never depends on the giver's kind, except the venom cure, which a hybrid-kind giver's blood still gives (D4: the giver shows themselves by choosing to feed): a REFUSED gets `BloodBottles.tellRefusal` (kind-free; chat at most once per 40 ticks), a NO_EFFECT the same "does nothing" line for every kind. Refusals about the target go to the target only.
- The caster always gets `give_blood.done` and the same cooldown, whatever happened (already so; pinned by a test that compares an Original giver with a common one).
- A hybrid-kind giver's blood cures a venomed target (`CURE_VENOM`; the target alone learns it).
- The `give_blood` icon: a placeholder drawn now at the four `bottle_blood.png` paths and sizes (`textures/gui/hud/`, `gui/sprites/icons/16`, `/32`, `/hud`), `ICON` points at it; the owner approves the art from a contact sheet later (#28, owner follow-up).

## 10. What each mod set gets

| Set | Gets |
|---|---|
| none, tensura, enchanted (alone) | Nothing of this: the species part is off. Old blood stacks are dropped on load as today. No error. |
| vampirism (alone) | Species part off (it needs Enchanted). Same as above; Vampirism's bottles work as Vampirism made them. |
| vampirism + enchanted | Vampire Blood, the turning, Bottle my blood, force-feed, the blood rites (Original's), the Locator, the cure path for venom given by command. No transition, no thirst, no Hybrid's Blood rite (they need Werewolves). |
| vampirism + werewolves | Species part off (needs Enchanted): as "vampirism". |
| vampirism + werewolves + enchanted (and `all`) | Everything: transitions, tribrid, thirst, Hybrid's Blood, Rite of the Moon, Klaus (bosses also needs GeckoLib). |
| species part off | No item, no alias, no legacy item; the bosses part (which needs the species part) is off too. |

## 11. Saved-data safety

- No new component, attachment or saved type. `blood_seal`, `blood_label`, `blood_source`, `blood_source_species` stay in `SpeciesRegistries.registerSaved` (core, always registered).
- The species-part item `vampire_blood` and its two aliases follow rule 5 (not registered while the part is off).
- `klaus_blood` stays registered by bosses, so no Klaus bottle vanishes.
- GameTests pin: an old `original_blood`/`hybrid_blood` stack decoded from NBT in a chest block entity, an item entity and a player's inventory comes back as `vampire_blood` with its seal; a `klaus_blood` in a chest is converted when the chest opens; a `klaus_blood` that is never touched still cures venom.

## 12. Out of scope

Doppelganger Blood and Sire's Blood stay their own items. Vampirism's items and their tasks, trades and loot are not touched. Moving the blood out of the species part (so it would exist without Enchanted) is not done: nothing would drink it there.
