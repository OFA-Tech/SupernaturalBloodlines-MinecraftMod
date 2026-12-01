# Unified Blood (batch B) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace Original's, Hybrid's and Klaus's Blood with one secret-keeping item, `supernaturalbloodlines:vampire_blood` ("Vampire Blood"), decide every drink (ours and Vampirism's bottles, force-feed included) in one pure `decide()`, and migrate old items in saved worlds.

**Architecture:** The pure table lives in `core/blood/BloodBottleRules` (unit-tested). `parts/species/item/BloodBottles` builds its inputs from a player and a stack or source, runs the result, and owns the one click takeover. Old `original_blood`/`hybrid_blood` ids become registry aliases; `klaus_blood` stays a legacy item that converts itself on first touch.

**Tech Stack:** Java 21, NeoForge 21.1.265 (Minecraft 1.21.1), JUnit 5, NeoForge GameTests, Vampirism 1.21-1.10.13 (optional), Werewolves (optional).

**Spec:** `docs/superpowers/specs/2026-12-01-unified-blood-design.md` (rules R363-R369). Owner decisions: `.superpowers/sdd/2026-12-01-unified-blood/owner-decisions.md`.

## Global Constraints

- Follows `required-mods-rule.md`; the gating scans must stay green. No line is added to `mod-refs-known.txt`, `mod-refs-allow.txt` or any other known list.
- Required mods of this work: the species part (`vampirism`, `enchanted`); transition, thirst and the Hybrid's Blood rite also `werewolves`; Klaus also the bosses part (`geckolib`). No new Vampirism class reference outside `parts/species` or `parts/bosses`.
- Tooltip of `vampire_blood`: the item name "Vampire Blood" and nothing else. No kind, name, `?` or warning line on any blood bottle.
- No kind may change what a refusal says or whether a bottle is kept, except where the spec's table says so (REFUSED rows are kind-free).
- No new recipe. Never replace or re-register a Vampirism item.
- Every commit on `feature/unified-blood` (`git branch --show-current` before each commit).
- Path prefix `src/main/java/net/ofatech/supernaturalbloodlines/` is written `…/` below; tests under `src/test/java/net/ofatech/supernaturalbloodlines/`.

## Review Focus

1. A stack of `original_blood` inside a shulker box inside a chest (nested container component) must load as `vampire_blood` with its seal. Pinned in Task 2 (`oldBottleInANestedShulkerLoads`).
2. A werewolf repeatedly clicking a plain Original's bottle must not get a kept bottle plus an explanation (the old free oracle). Pinned in Task 4 (`werewolfUsesUpAnyNonStartingBottle`).
3. A venomed vampire holding a common bottle must keep it and hear the generic line, same as holding a hybrid's when not venomed. Pinned in Task 4 (`venomedVampireKeepsANonCuringBottle`).
4. An empty `vampirism:blood_bottle` clicked by a player in the turning must not finish the turning. Pinned in Task 3 (`emptyBloodBottleIsNotHumanBlood`).
5. A `klaus_blood` lying on the ground in a chunk loaded after the update must turn into a Klaus-sealed bottle, and one never touched must still cure venom. Pinned in Task 6 (`droppedKlausBloodConverts`, `untouchedKlausBloodStillCures`).

---

### Task 1: The pure table

**Files:**
- Modify: `…/core/blood/BloodKind.java` (add `curesVenom()`)
- Modify: `…/core/blood/BloodBottleRules.java` (replace `Drinker`, `Effect`, `decide`)
- Modify: `…/core/blood/ForceFeedRules.java` (`withoutConsent`)
- Test: `src/test/java/.../core/blood/BloodBottleRulesTest.java` (rewrite), `BloodKindTest.java`, `ForceFeedRulesTest.java`

**Interfaces:**
- Produces:
  - `BloodKind.curesVenom(): boolean` (HYBRID, ORIGINAL_HYBRID, TRIBRID)
  - `BloodBottleRules.Drinker { HUMAN, HUMAN_IN_TURNING, WEREWOLF, WEREWOLF_IN_TRANSITION, OTHER }`
  - `BloodBottleRules.Body(Drinker drinker, boolean canMark, boolean turningWouldComplete, boolean unstable, boolean thirsty, boolean venomed)`
  - `BloodBottleRules.Drink(@Nullable BloodKind kind, boolean startsTransition, boolean lineDead)`; `Drink.HUMAN_BLOOD = new Drink(null, false, false)`
  - `BloodBottleRules.Effect { MARK, MARK_AND_NAME_SIRE, TRANSITION_BLOOD, UNSTABLE, FEED_TURNING, THIRST, CURE_VENOM, DEAD_LINE, NO_EFFECT, REFUSED, PASS }`
  - `BloodBottleRules.decide(Body, Drink): Effect`
  - `BloodBottleRules.cures(Body, Drink, Effect): boolean` = `venomed && kind != null && kind.curesVenom() && effect != REFUSED && effect != PASS`
  - `BloodBottleRules.usesUpBottle(Effect): boolean` = not REFUSED and not PASS
  - `ForceFeedRules.withoutConsent(Effect)`: `TRANSITION_BLOOD -> NO_EFFECT`, `MARK_AND_NAME_SIRE -> MARK`, else unchanged

- [ ] **Step 1: Write the failing tests.** In `BloodBottleRulesTest`, one test per row of the spec's table (§3), using a helper `body(Drinker d)` with all flags false and `with(...)` variants:
  - `humanWhoCanBeMarked`: ORIGINAL and ORIGINAL_HYBRID -> `MARK_AND_NAME_SIRE`; COMMON_VAMPIRE, HYBRID, TRIBRID, HERETIC -> `MARK`.
  - `humanWhoCannotBeMarkedIsRefused`: every kind -> `REFUSED`.
  - `humanInTheTurningIsRefusedEveryKind`: every kind, `canMark` true or false -> `REFUSED` (R364, #10).
  - `werewolf`: ORIGINAL_HYBRID with `startsTransition` -> `TRANSITION_BLOOD`; ORIGINAL without -> `NO_EFFECT`; every non-naming kind -> `NO_EFFECT`.
  - `werewolfInTransition`: accepted Original -> `TRANSITION_BLOOD`; ORIGINAL not accepted -> `UNSTABLE`; COMMON_VAMPIRE -> `UNSTABLE`.
  - `otherIsRefused`: every kind -> `REFUSED`.
  - `deadLine`: HUMAN canMark + ORIGINAL_HYBRID + `lineDead` -> `DEAD_LINE`; WEREWOLF + accepted + `lineDead` -> `DEAD_LINE`; `lineDead` on COMMON_VAMPIRE changes nothing (`MARK`).
  - `venom`: OTHER + venomed + HYBRID -> `CURE_VENOM`; OTHER + venomed + COMMON_VAMPIRE -> `REFUSED`; `cures(body(HUMAN).venomed, ORIGINAL_HYBRID, MARK_AND_NAME_SIRE)` true; `cures(..., REFUSED)` false.
  - `humanBlood`: WEREWOLF_IN_TRANSITION stable -> `UNSTABLE`, unstable -> `PASS`; HUMAN_IN_TURNING with `turningWouldComplete` -> `FEED_TURNING`, without -> `PASS`; WEREWOLF `thirsty` -> `THIRST`, not thirsty -> `PASS`; WEREWOLF_IN_TRANSITION thirsty and stable -> `UNSTABLE` (transition first); HUMAN, OTHER -> `PASS`.
  - `noRefusalDependsOnKind`: for every `Drinker` and flag combination, `decide` returns REFUSED for one kind iff it returns REFUSED for every kind, except the OTHER+venomed `CURE_VENOM` row (assert the exception set equals exactly {OTHER venomed with a curing kind}).
  - `BloodKindTest.curesVenom`: true exactly for HYBRID, ORIGINAL_HYBRID, TRIBRID.
  - `ForceFeedRulesTest.withoutConsent`: the three mappings above; `CURE_VENOM`, `MARK`, `UNSTABLE`, `NO_EFFECT`, `REFUSED` unchanged.

- [ ] **Step 2: Run** `./gradlew test --tests '*core.blood*'`. Expected: compile FAIL (no `Body`/`Drink`).

- [ ] **Step 3: Implement** the types and `decide` in `BloodBottleRules` exactly as the spec's §3 table and its two post-rules (dead line first, then venom). Remove `NAME_SIRE` and the old four-argument `decide`. Update the callers (`BloodBottles.decide/run`, `OriginalBloodItem`) to the new signatures with today's behaviour (build `Body`/`Drink` inline) so the build compiles; Task 3 replaces that code.

- [ ] **Step 4: Run** `./gradlew test --tests '*core.blood*'`. Expected: PASS.

- [ ] **Step 5: Commit** `git commit -m "feat(blood): one decide() for every drink (R364)"`.

---

### Task 2: The item, the aliases, the art placeholder

**Files:**
- Create: `…/parts/species/item/VampireBloodItem.java`
- Modify: `…/parts/species/SpeciesRegistries.java` (add `VAMPIRE_BLOOD`, remove `ORIGINAL_BLOOD` and `HYBRID_BLOOD`, add the two aliases)
- Delete: `…/parts/species/item/OriginalBloodItem.java`, `…/parts/species/item/HybridBloodItem.java`
- Create: `src/main/resources/assets/supernaturalbloodlines/models/item/vampire_blood.json`, `vampire_blood_3d.json`, `textures/item/vampire_blood.png`, `textures/item/3d/vampire_blood.png` (copies of the `original_blood` ones); delete the `original_blood`/`hybrid_blood` models and textures
- Modify: `src/main/resources/assets/supernaturalbloodlines/lang/en_us.json` (add `item.supernaturalbloodlines.vampire_blood: "Vampire Blood"`; remove `item...original_blood`, `item...hybrid_blood`)
- Modify: `…/client/BloodShots.java:82-83` (use `VAMPIRE_BLOOD`)
- Test: create `…/parts/species/gametest/VampireBloodGameTests.java`; register it in `SpeciesPart`'s GameTest registration next to `BloodBottleGameTests`

**Interfaces:**
- Consumes: nothing from Task 1 yet (the item's use is wired in Task 4).
- Produces: `SpeciesRegistries.VAMPIRE_BLOOD: DeferredItem<VampireBloodItem>` (id `vampire_blood`, `stacksTo(16)`); `VampireBloodItem` with `getUseAnimation = DRINK`, `getUseDuration = 32`.

- [ ] **Step 1: Write the failing GameTests** (`VampireBloodGameTests`, `@GameTestHolder`, template as the other species tests):
  - `oldOriginalBloodLoadsAsVampireBlood`: build a sealed stack with `BloodStamp.write` on a `vampire_blood`, `save` it to a tag with the registry access, rewrite `id` to `supernaturalbloodlines:original_blood`, `ItemStack.parse` it: item is `VAMPIRE_BLOOD`, `BloodStamp.read` gives the same source.
  - `oldHybridBloodLoadsAsVampireBlood`: same with `hybrid_blood` and kind HYBRID.
  - `oldBottleInAChestLoads`: place a chest, `loadWithComponents` a tag whose `Items` list holds an `original_blood` stack: slot 0 is `vampire_blood` with its seal.
  - `oldBottleInANestedShulkerLoads`: a chest holding a shulker box item whose `minecraft:container` component holds an `original_blood`: after load, the inner stack is `vampire_blood` with its seal.
  - `oldBottleOnTheGroundLoads`: `ItemEntity` loaded from a tag with an `original_blood` item: its item is `vampire_blood`.
  - `oldPlainSourceStillMigrates`: a tag with id `original_blood` and the old plain `blood_source` (no species): after load and `BloodStamp.migrate`, it reads ORIGINAL_HYBRID (today's rule) and has no `blood_source` left.
  - `unsealedOldOriginalBloodIsCommon`: id `original_blood`, no components -> `BloodStamp.kindOf == COMMON_VAMPIRE`.
  - `tooltipIsOnlyTheName`: `stack.getTooltipLines(TooltipContext.of(level), null, TooltipFlag.NORMAL)` for an unsealed, a common-sealed and an ORIGINAL-sealed `vampire_blood` each equals exactly one line whose contents is `translatable("item.supernaturalbloodlines.vampire_blood")`.

- [ ] **Step 2: Run** `./gradlew runGameTestServer "-PkeepOnly=vampirism,enchanted"`. Expected: compile FAIL (`VAMPIRE_BLOOD` missing).

- [ ] **Step 3: Implement.** Register `vampire_blood`; call `ITEMS.addAlias(id("original_blood"), id("vampire_blood"))` and the same for `hybrid_blood` in `SpeciesRegistries` (static, before `register`). `VampireBloodItem.use`/`finishUsingItem` temporarily return `pass`/the stack (Task 4 wires them). Replace every remaining `ORIGINAL_BLOOD`/`HYBRID_BLOOD` item reference (`grep -rn "ORIGINAL_BLOOD\b\|HYBRID_BLOOD\b" src/main/java` minus `ORIGINAL_BLOOD_EFFECT`) with `VAMPIRE_BLOOD`; the rite factories and data move in Task 5 and Task 8, so for now only make them compile.

- [ ] **Step 4: Run** the same command. Expected: `GAME TESTS COMPLETE`, the 8 new tests pass, and `ItemModelCoverageGameTests` still passes.

- [ ] **Step 5: Commit** `feat(blood): one Vampire Blood item; old Original's and Hybrid's Blood ids alias to it (R363, R367)`.

---

### Task 3: BloodBottles builds the inputs, runs the effect, owns the click

**Files:**
- Modify: `…/parts/species/item/BloodBottles.java`
- Modify: `…/parts/species/turning/TurningHandler.java` (remove `onRightClick` and its registration)
- Modify: `…/parts/species/hybrid/TransitionHandler.java` (remove `onRightClick` and its registration; keep `useUpBottle`, `drankOtherBlood`, the `Finish` listener)
- Modify: `…/parts/species/hybrid/BloodThirst.java` (remove `onRightClick`; keep `addThirst`)
- Modify: `src/main/resources/assets/supernaturalbloodlines/lang/en_us.json` (add `supernaturalbloodlines.blood.dead_line`: "The blood has gone still. It cannot turn anyone now."; remove `supernaturalbloodlines.hybrid.blood_refused`)
- Test: `…/parts/species/gametest/BloodBottleGameTests.java`, `HybridGameTests.java`, `HybridTraitsGameTests.java`, `GhoulGameTests.java` (update callers), plus new tests in `VampireBloodGameTests`

**Interfaces:**
- Consumes: Task 1 types.
- Produces:
  - `BloodBottles.body(ServerPlayer p): Body` (Drinker as in spec §3; `thirsty` = `HybridTraits.isHybrid(species) && thirst < HybridFeed.MAX_THIRST && ModList.get().isLoaded("werewolves")`; `turningWouldComplete` = `TurningHandler.wouldComplete(p)`; `canMark` = `TurningHandler.wouldMark(p)`)
  - `BloodBottles.drink(MinecraftServer server, BloodSource source): Drink` (`startsTransition` via `TransitionBlood.accepts(SpeciesConfig.transitionBloodAnyOriginal(), kind.speciesName())`; `lineDead` = `kind.namesSire() && LineIndex.get(server).isDead(source.id())`)
  - `BloodBottles.drinkOf(ServerPlayer p, ItemStack stack): Optional<Drink>`: `#vampire_blood` or `VAMPIRE_BLOOD` -> `drink(server, sourceOf(server, stack))`; `#blood_drinks` holding blood -> `Drink.HUMAN_BLOOD`; else empty. "Holding blood": `FluidUtil.getFluidContained(stack)` is empty (no handler) or its amount > 0.
  - `BloodBottles.decide(ServerPlayer p, Drink d): Effect` and `BloodBottles.run(ServerPlayer p, BloodSource source /* null for human blood */, Drink d, Effect e)`: the executor of spec §3, including the venom removal when `cures(...)`.
  - `BloodBottles.refusal(ServerPlayer p): Component` (`HUMAN_IN_TURNING` -> `bottle.turning_has_you`, else `bottle.refused`; no source parameter).
  - `BloodBottles.drinkStack(ServerPlayer p, ItemStack stack): Effect` = drinkOf + decide + (REFUSED: action-bar refusal, return) + (PASS: return) + `useUpBottle` + `run`.

- [ ] **Step 1: Write the failing GameTests** (in `VampireBloodGameTests` unless noted; use the existing `TestPlayers`/`RecordingPlayer` helpers and Vampirism stacks by id as `BloodBottleGameTests` does):
  - `emptyBloodBottleIsNotHumanBlood`: a player in the turning clicks a `vampirism:blood_bottle` with no `vampirism:bottle_blood` component: still `inTurning()`, the click not cancelled.
  - `filledBloodBottleFinishesTheTurning`: same, the bottle filled with `FluidUtil.getFluidHandler(stack).ifPresent(h -> h.fill(new FluidStack(BuiltInRegistries.FLUID.get(ResourceLocation.parse("vampirism:blood")), 900), FluidAction.EXECUTE))` (no Vampirism class): the player joins the vampires (the existing turning assertion), the bottle is used up.
  - `vampireDrinksBloodBottleThroughVampirism`: a vampire's click on a filled `blood_bottle` is not cancelled by us (PASS).
  - `humanInTheTurningRefusesOriginalBlood`: a human in the turning with pending sire A clicks a `vampire_blood` sealed ORIGINAL by B: bottle kept, action bar `bottle.turning_has_you`, pending sire still A (#10).
  - `refusalIsTheSameForEveryKind`: a hunter clicks a common, an ORIGINAL and a HYBRID bottle: each kept, each with action bar `bottle.refused`, nothing else heard.
  - In `HybridGameTests`/`HybridTraitsGameTests` (Werewolves sets): the existing transition and thirst bottle tests keep passing through the new click (no test change beyond imports).

- [ ] **Step 2: Run** `./gradlew runGameTestServer "-PkeepOnly=vampirism,werewolves,enchanted"`. Expected: the new tests FAIL.

- [ ] **Step 3: Implement** the methods above and register one `RightClickItem` listener, `BloodBottles.onRightClick`, which calls `drinkStack` for a stack `drinkOf` recognises (and only when `stack.getUseDuration(p) == 0`, as today, so our own item's drink goes through its use, Task 4). On a consumed effect: `setCancellationResult(CONSUME)`, `setCanceled(true)`. Keep it registered where `BloodBottles.register()` is today (after `OriginalRules.register()`). Delete the three old takeovers.

- [ ] **Step 4: Run** the same command and `"-PkeepOnly=vampirism,enchanted"`. Expected: both `GAME TESTS COMPLETE`, new tests pass, `TurningGameTests`, `HybridGameTests`, `HybridTraitsGameTests`, `GhoulGameTests` pass.

- [ ] **Step 5: Commit** `feat(blood): one click takeover and one executor for every bottle; an empty blood bottle is not blood (R364, R365)`.

---

### Task 4: Drinking Vampire Blood, the venom cure, the dead line

**Files:**
- Modify: `…/parts/species/item/VampireBloodItem.java`
- Modify: `…/parts/species/gametest/BloodBottleWerewolfGameTests.java` (replace `OriginalBloodItem.REFUSED` expectations)
- Test: `VampireBloodGameTests`, create `…/parts/species/gametest/VampireBloodWerewolfGameTests.java` (registered under `ModList.get().isLoaded("werewolves")` in `SpeciesPart`)

**Interfaces:**
- Consumes: `BloodBottles.drinkOf`, `decide`, `run`, `refusal` (Task 3).
- Produces: `VampireBloodItem.use` (server: `decide`; REFUSED or PASS -> action-bar `refusal(p)`, `fail`; else start using; client: always start using), `finishUsingItem` (server: re-decide, REFUSED -> stack unchanged; else `run` and `createFilledResult(..., GLASS_BOTTLE)`).

- [ ] **Step 1: Write the failing GameTests:**
  - `humanIsMarkedByCommonBlood`, `humanIsMarkedAndNamedByOriginalBlood` (pending sire = source; the chat line uses `Lines.shownName`, so an undiscovered line prints `?`).
  - `venomedVampireDrinksHybridBloodAndIsCured`: vampire with `HYBRID_VENOM` drinks a HYBRID-sealed bottle: no venom, a glass bottle back.
  - `venomedVampireKeepsANonCuringBottle`: same vampire, COMMON-sealed: venom stays, bottle kept, action bar `bottle.refused`.
  - `deadLineCuresAndSays`: mark `LineIndex` dead for `NpcOriginal.KLAUS.uuid()`; a venomed vampire and a human each drink a Klaus-sealed bottle: venom gone, action bar `supernaturalbloodlines.blood.dead_line`, the human is not marked and has no `BLOOD_SOURCE` data.
  - In `VampireBloodWerewolfGameTests`: `werewolfUsesUpAnyNonStartingBottle` (default setting, ORIGINAL-sealed bottle: used up, `bottle.no_effect`, no `ORIGINAL_BLOOD_EFFECT`), `werewolfStartsTheTransitionWithOriginalHybridBlood` (effect present, `BLOOD_SOURCE` = source), `transitionIsRuinedByNonStartingOriginalBlood` (unstable), `witchWerewolfBecomesATribrid` (witch-layer werewolf drinks an ORIGINAL_HYBRID bottle, `kill()`, after respawn `inTransition()`, then `TransitionHandler.drankDoppelganger`: species TRIBRID; #14), `werewolfBecomesAHybrid` (same without the witch layer: HYBRID).

- [ ] **Step 2: Run** `./gradlew runGameTestServer "-PkeepOnly=vampirism,werewolves,enchanted"`. Expected: FAIL.

- [ ] **Step 3: Implement** `VampireBloodItem` as in Interfaces. Update `BloodBottleWerewolfGameTests` cases that expected a kept bottle plus `blood_refused` to expect a used-up bottle plus `bottle.no_effect`.

- [ ] **Step 4: Run** the same command. Expected: PASS, and `BloodBottleWerewolfGameTests` passes.

- [ ] **Step 5: Commit** `feat(blood): Vampire Blood drinks through decide(); hybrid kinds cure venom, a dead line only cures (R364, R366)`.

---

### Task 5: Where bottles come from

**Files:**
- Modify: `…/parts/species/item/BottleBloodAction.java` (output `VAMPIRE_BLOOD`; delete `BLOOD_BOTTLE` and the `bottle == Items.AIR` branch)
- Modify: `…/parts/species/rite/OriginalBloodRiteFactory.java:49,73`, `HybridBloodRiteFactory.java:48,70` (output `VAMPIRE_BLOOD`)
- Modify: `…/parts/species/item/BloodDrops.java` (replace an NPC Original's `#vampire_blood` drop by a sealed `VAMPIRE_BLOOD` of the same count)
- Modify: `…/parts/species/item/BloodStamp.java` (`write` no longer sets `blood_label`; `migrate` also removes `blood_label`)
- Modify: `…/parts/bosses/entity/KlausEntity.java:99` (species on: `BloodMigration.klaus(1)`; off: `KLAUS_BLOOD`)
- Create: `…/parts/species/item/BloodMigration.java` with `public static ItemStack klaus(int count)` (a `VAMPIRE_BLOOD` sealed `BloodSource(NpcOriginal.KLAUS.uuid(), "Klaus", true, ORIGINAL_HYBRID)`)
- Delete: `…/parts/species/item/BloodTooltip.java` and its registration in `SpeciesPart:211`; lang keys `tooltip.supernaturalbloodlines.blood.{common,from,strange,warning,transition}`
- Test: update `BloodBottleGameTests` (every `BLOOD_LABEL_COMPONENT` and `BloodTooltip` assertion becomes "no label, no extra tooltip line"; `bottleItem()` becomes `VAMPIRE_BLOOD`), `OriginalGameTests:764,795`, `BloodlineGameTests:89`, `KlausGameTests`, `ElijahGameTests` where they read Klaus's bottle

**Interfaces:**
- Consumes: `BloodStamp.write`, `EnabledParts.snapshot().contains(Part.SPECIES)`.
- Produces: `BloodMigration.klaus(int): ItemStack` (Task 6 uses it).

- [ ] **Step 1: Write/adjust the failing GameTests:** `bottleBloodGivesVampireBlood` (a hybrid player: output item `VAMPIRE_BLOOD`, sealed HYBRID, no `blood_label`), `originalRiteGivesVampireBlood`, `hybridRiteGivesVampireBlood` (Werewolves sets), `npcOriginalDropIsVampireBlood` (the drop's item is `VAMPIRE_BLOOD`, sealed with the Original's root id; a common vampire mob's `vampire_blood_bottle` drop is untouched), `klausDropsSealedVampireBlood` (in `KlausGameTests`), `migrateStripsTheLabel` (a stack with an old `blood_label` loses it on `migrate`).
- [ ] **Step 2: Run** `./gradlew runGameTestServer` (all mods). Expected: FAIL.
- [ ] **Step 3: Implement** the file changes listed.
- [ ] **Step 4: Run** the same and `"-PkeepOnly=vampirism,enchanted"`. Expected: PASS; `grep -rn "BLOOD_LABEL_COMPONENT" src/main/java` only finds `SpeciesRegistries` and `BloodStamp.migrate`.
- [ ] **Step 5: Commit** `feat(blood): rites, Bottle my blood, NPC Originals and Klaus give Vampire Blood; no tooltip lines (R363, R369)`.

---

### Task 6: Klaus's Blood as a legacy item

**Files:**
- Modify: `…/parts/bosses/item/KlausBloodItem.java` (delete `appendHoverText`; `inventoryTick` converts; `use`/`finishUsingItem` delegate)
- Modify: `…/parts/species/item/BloodMigration.java` (`register()`: `PlayerContainerEvent.Open` and `EntityJoinLevelEvent` listeners; `convert(ItemStack): ItemStack`)
- Create: `src/main/resources/data/c/tags/item/hidden_from_recipe_viewers.json` (`{"values":[{"id":"supernaturalbloodlines:klaus_blood","required":false}]}`)
- Modify: `…/parts/species/SpeciesPart.java` (call `BloodMigration.register()`); lang: remove `item.supernaturalbloodlines.klaus_blood.tooltip` and `.dead_line`, keep the item name
- Test: `…/parts/bosses/gametest/KlausGameTests.java`

**Interfaces:**
- Consumes: `BloodMigration.klaus(int)`, `BloodBottles.drinkStack` (Task 3).
- Produces: `BloodMigration.convert(ItemStack s)`: a `klaus_blood` stack -> `klaus(s.getCount())`, anything else returned as is. Runs only on a server with the species part on (`EnabledParts.snapshot().contains(Part.SPECIES)`) and only when `BuiltInRegistries.ITEM.containsKey(id("klaus_blood"))` (bosses on).

- [ ] **Step 1: Write the failing GameTests** (`KlausGameTests`): `klausBloodInInventoryConverts` (a `klaus_blood` x3 in slot 5, one server tick: slot 5 is `VAMPIRE_BLOOD` x3 and `BloodStamp.read` gives Klaus's uuid, ORIGINAL_HYBRID, npc), `klausBloodInAChestConvertsWhenOpened` (`player.openMenu` on a chest holding one: the chest slot is converted), `droppedKlausBloodConverts` (spawn an `ItemEntity` with `klaus_blood`: after `EntityJoinLevelEvent`, its item is `VAMPIRE_BLOOD` sealed Klaus), `untouchedKlausBloodStillCures` (call `KlausBloodItem.finishUsingItem` on a venomed vampire directly: no venom, glass bottle back), `klausBloodIsHiddenFromRecipeViewers` (`stack.is(Tags.Items.HIDDEN_FROM_RECIPE_VIEWERS)`).
- [ ] **Step 2: Run** `./gradlew runGameTestServer`. Expected: FAIL.
- [ ] **Step 3: Implement.** `convert` of a count-N stack returns one stack of N with a single seal (one `BloodStamp.write`); in `inventoryTick` replace the slot in place via `player.getInventory().setItem(slot, convert(stack))` when `entity instanceof ServerPlayer` and the slot index points at this stack (`getInventory().getItem(slot) == stack`). `finishUsingItem` on a server with the species part on calls `BloodBottles.drinkStack` semantics through `decide`/`run` with `BloodMigration.klaus`'s source; with species off it keeps today's body minus the tooltip.
- [ ] **Step 4: Run** `./gradlew runGameTestServer` and `-PpartsOff=species`. Expected: PASS in both (`BossesPartOffGameTests` and the Klaus tests in the species-off set still pass with the old behaviour).
- [ ] **Step 5: Commit** `feat(blood): Klaus's Blood turns into Vampire Blood the first time it is touched (R367)`.

---

### Task 7: Force-feed tells the target nothing about the giver's kind

**Files:**
- Modify: `…/parts/species/blood/GiveBloodAction.java:132-142`
- Create: `src/main/resources/assets/supernaturalbloodlines/textures/gui/hud/give_blood.png` and `textures/gui/sprites/icons/{16,32,hud}/give_blood.png` (placeholder art drawn with a small script, `tools/art/give_blood_placeholder.py` run with `py`, same sizes as the `bottle_blood.png` at each path: a red drop over a hand silhouette on transparent); `ICON` -> `textures/gui/hud/give_blood.png`
- Test: `…/parts/species/gametest/GiveBloodGameTests.java`, `GiveBloodWerewolfGameTests.java`

**Interfaces:**
- Consumes: `BloodBottles.body`, `drink`, `decide`, `run`, `refusal(ServerPlayer)`; `ForceFeedRules.withoutConsent`.
- Produces: nothing new.

- [ ] **Step 1: Write the failing GameTests:**
  - `GiveBloodWerewolfGameTests.targetHearsTheSameForEveryGiverKind`: an unwilling downed werewolf is force-fed by an ORIGINAL giver, then (reset) by a common vampire giver: the target's action-bar keys after `received` are identical (`bottle.no_effect`), neither contains `blood_refused`.
  - `GiveBloodGameTests.casterHearsTheSameWhateverHappened`: an Original and a common vampire feed a willing human, a human in the turning and a hunter: the caster's action-bar key is always `give_blood.done` and `ActionClock.left` equal.
  - `GiveBloodGameTests.turningTargetIsRefusedWithoutTheSire`: a willing human in the turning fed by an Original: target hears `bottle.turning_has_you`, pending sire unchanged.
  - `GiveBloodGameTests.hybridBloodCuresAVenomedTarget`: willing venomed vampire fed by a HYBRID giver: venom gone.
  - `GiveBloodGameTests.iconIsDrawn`: `GiveBloodAction.INSTANCE.icon()` path ends with `give_blood.png` and the resource exists (`server.getResourceManager()` is server-side: check the file via `GiveBloodAction.class.getResource("/assets/supernaturalbloodlines/textures/gui/hud/give_blood.png") != null`).
- [ ] **Step 2: Run** `./gradlew runGameTestServer "-PkeepOnly=vampirism,werewolves,enchanted"`. Expected: FAIL.
- [ ] **Step 3: Implement**: effect = `willing ? decide : withoutConsent(decide)`; `run`; on REFUSED `receiver.displayClientMessage(BloodBottles.refusal(receiver), true)`. Draw the placeholder.
- [ ] **Step 4: Run** the same. Expected: PASS.
- [ ] **Step 5: Commit** `fix(blood): a force-fed target is never told the giver's kind; give_blood placeholder icon (R368)`.

---

### Task 8: Rites and the book

**Files:**
- Modify: `src/main/resources/data/supernaturalbloodlines/enchanted/circle_magic/rite/rite_of_the_moon.json` (`original_blood` -> `vampire_blood`)
- Modify: `.../rite/rite_of_the_locator_original_blood.json` (`original_blood` -> `vampire_blood`)
- Delete: `.../rite/rite_of_the_locator_hybrid_blood.json`, its Modopedia entry `assets/.../modopedia/.../rites/rite_of_the_locator_hybrid_blood.json`; keep its advancement files
- Modify: `…/core/rite/RiteUnlockTable.java:36` (drop `rite_of_the_locator_hybrid_blood`)
- Modify: Modopedia entries `rites/original_blood.json:41`, `rites/hybrid_blood.json:50`, `rites/rite_of_the_locator_original_blood.json` (item ids, text "Vampire Blood")
- Modify: lang (`rite...rite_of_the_locator_original_blood`: "Rite of the Locator: Blood"; desc keys: "a bottle of Vampire Blood"; remove the `_hybrid_blood` locator keys; rite descriptions `original_blood.1`, `hybrid_blood.1`: "Fills a bottle with Vampire Blood from ...")
- Test: `…/parts/artifacts/gametest/LocatorGameTests.java:140,189`, `RitesBookTest` / rite unlock tests under `src/test`

- [ ] **Step 1: Adjust the failing tests:** `LocatorGameTests` uses `vampire_blood` for both cases (a sealed hybrid's bottle finds the hybrid; an unsealed one fails "no one's blood"); add `riteOfTheMoonTakesAnyVampireBlood` (in the existing Rite of the Moon GameTest class: a common-sealed `vampire_blood` is accepted).
- [ ] **Step 2: Run** `./gradlew test` and `./gradlew runGameTestServer`. Expected: FAIL (old ids).
- [ ] **Step 3: Implement** the data and table changes.
- [ ] **Step 4: Run** `./gradlew test --tests '*gating*'`, `./gradlew test`, `./gradlew runGameTestServer`. Expected: all PASS; `DataConditionsTest` green with no new known line.
- [ ] **Step 5: Commit** `feat(rites): the Rite of the Moon and the Locator take Vampire Blood (R369)`.

---

### Task 9: Rules, docs, wiki, changelog

**Files:**
- Modify: `docs/superpowers/specs/SPECIES-RULES.md`: add R363-R369 (one bullet each, from the spec's §2-§9) in a new section "## Unified blood (batch B, owner 2026-12-01)"; amend R208 (force-feed: target-only kind-free refusals, `withoutConsent` table), R210 (no label, no tooltip line), R211 (output is `vampire_blood`), R164 (Klaus drops Vampire Blood), R42v (cure is the bottle's hybrid kind) with "(changed by R36x)".
- Modify: `docs/parts/species.md`, `docs/parts/bosses.md`; `wiki/Items-And-Blocks.md`, `wiki/Vampires-And-Originals.md`, `wiki/Hybrids-And-Original-Hybrids.md`, `wiki/Heretics-And-Tribrids.md`, `wiki/Original-Bloodlines.md`, `wiki/Rites.md`, `wiki/Rules-Reference.md`, `wiki/For-Players.md`, `wiki/Configuration.md`, `wiki/Known-Limits.md`, `wiki/Parts-And-Compatibility.md`, `wiki/Supernatural-Hub.md` (every mention of the three old bottles; the "what each mod set gets" table of spec §10 goes in `Parts-And-Compatibility.md`)
- Modify: `CHANGELOG.md`: new top section `## Unreleased (batch B: unified blood)` (one item, migration, the three rule changes, Vampirism bottles, force-feed fix, removed tooltip lines, placeholder art)
- Create: `.superpowers/sdd/2026-12-01-unified-blood/owner-follow-ups.md`: approve art for `vampire_blood` (item + 3d) and `give_blood` (four icon sizes) from a contact sheet.

- [ ] **Step 1:** `grep -rn "Original's Blood\|Hybrid's Blood\|Klaus's Blood\|Strange blood" wiki docs/parts src/main/resources/assets` lists every hit; edit each.
- [ ] **Step 2:** Run the grep again. Expected: only rite names ("Rite of Original's Blood", "Rite of Hybrid's Blood"), the `klaus_blood` item name, and history in CHANGELOG.
- [ ] **Step 3: Commit** `docs(blood): rules R363-R369, wiki, changelog`.

---

### Task 10: Final verification

- [ ] **Step 1:** `git branch --show-current`. Expected: `feature/unified-blood`.
- [ ] **Step 2:** `CI=true ./gradlew test`. Expected: BUILD SUCCESSFUL, 0 failures; `gating` tests green with no new known/allow line (`git diff --stat feature/repo-cleanup -- src/test/resources/gating` shows nothing).
- [ ] **Step 3:** The 15 CI GameTest sets, each: `tools/ci-gametest.sh <name> <flags>` (bash), exactly as `.github/workflows/build.yml` and `build-no-mods.yml` run them:
  `all`; `all-noWerewolves-noCurios -PnoWerewolves -PnoCurios`; `partsOff-species -PpartsOff=species`; `partsOff-artifacts -PpartsOff=artifacts`; `partsOff-celestials -PpartsOff=celestials`; `partsOff-bosses -PpartsOff=bosses`; `partsOff-evolutionRites -PpartsOff=evolutionRites`; `partsOff-species+artifacts "-PpartsOff=species,artifacts"`; `noLinkedMods -PnoLinkedMods`; `vampirism -PkeepOnly=vampirism`; `tensura -PkeepOnly=tensura`; `enchanted -PkeepOnly=enchanted`; `vampirism+werewolves "-PkeepOnly=vampirism,werewolves"`; `vampirism+enchanted "-PkeepOnly=vampirism,enchanted"`; and the `build-no-mods.yml` `noLinkedMods` (same command, kept as its own run).
  Expected: each `build/gating/<name>/result.txt` says `state=ran`.
- [ ] **Step 4:** The required-mods `keepOnly` sets this plan touches (rule doc, "The matrix"), not all covered by CI: `pwsh -Command "& ./tools/gating-matrix.ps1 -Sets 'none','vampirism,werewolves,enchanted'"`. Expected: `state=ran` for both. (`vampirism`, `enchanted`, `tensura`, `vampirism,werewolves`, `vampirism,enchanted`, `all` came from Step 3.)
- [ ] **Step 5:** `GATING_LOGS_REQUIRED=1 CI=true ./gradlew test --tests '*LogCheckMatrixTest' --rerun -i`. Expected: PASS; no set prints a new `LogCheck` problem, every set has `GAME TESTS COMPLETE`, no required GameTest failure outside `tools/gametest-known-failures.txt`.
- [ ] **Step 6:** If anything failed, fix it in the task that owns it (with its test) and repeat from Step 2. Then hand the branch to the eight-panel review.
