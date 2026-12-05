# The Ripper gene Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A hidden Ripper gene for vampire-likes: rolled once when someone turns (5%, 50% from a Ripper sire, Originals never), woken by the first human feed, then full drain + Strength + Remorse on every human feed unless three game days of animal blood hold it down; shown only to its owner.

**Architecture:** A pure `RipperState` + `RipperRules` in core (saved in `BloodlineState.ripper`, so dormant by construction), a species-part package `parts/species/ripper/` (lifecycle/roll/index, the feed listener, the reveal), one shared hook for the hybrid HUD bite, three species settings with Admin rows.

**Tech Stack:** Java 21, NeoForge 1.21.1, JUnit 5 (pure rules), NeoForge GameTests (the world), Vampirism `BloodDrinkEvent`.

**Spec:** `docs/superpowers/specs/2026-12-02-ripper-gene-design.md` (rules R390-R396). Owner decisions: `.superpowers/sdd/2026-12-02-ripper-gene/owner-decisions.md`.

## Global Constraints

- Follows `required-mods-rule.md`; the gating scans must stay green; **no line is added to any `src/test/resources/gating/*` known list or allow list**. Ripper code lives in `parts/species/` (the species part needs `vampirism` and `enchanted`), so Vampirism classes are allowed there; core and `shared/` code touches vanilla classes only.
- Required mods of the feature: `vampirism`, `enchanted` (the species part). Optional: `werewolves` (hybrid and tribrid carriers), `tensura` (a victim's "human-like" follows the Tensura race). Every other set: absent, nothing throws.
- Numbers (verbatim from the spec): base chance `0.05`, sire chance `0.50`, diet `72000` game ticks (3 game days), Strength I `200` ticks, Remorse = Weakness I + Slowness I `1200` ticks, PvP-off floor = `force_feed_health_limit` (0.30), full feed amount at least `20`.
- Secrecy: the gene is **never** in `Genes.ALL`, never in a snapshot, profile fact, Memory Claws snapshot or client packet; `BloodlineAccess.clientView` strips it for the subject and for everyone else. A rite or sense about a player tells that player only.
- Rule numbers R390-R396 (R370-R389 are plan 25's; plan 20e starts at R397).
- Every new `BloodlineState` field is saved with `lenientOptionalFieldOf` and defaults; an old save loads unchanged.
- No new HUD element, no hub page, no Admin command, no new item or block.
- Branch check before every commit: `git branch --show-current` prints `feature/ripper-gene`.

## Review Focus

Failure modes the spec implies that no single task's happy path covers (each has its test in the task named):

1. A bite something emptied (vervain, Ash Dagger, a claim, a player already at the PvP-off floor, an invulnerable victim) must not wake the gene, drain, or give Remorse. (Task 5)
2. The bite that completes a Ghoul's turning must not wake the gene; neither must a drunk bottle. (Task 5)
3. A cure then a new turning must not re-roll, and must need a new first human feed. A player on the diet who relogs (or whose world restarts) keeps the clock. (Tasks 4 and 5)
4. A sire who is offline, an NPC Original, a creature or an Original must not crash the roll (base chance), and an Original with a Ripper sire never gets the gene. (Task 4)
5. `ripper_enabled` off, or the species part off, must change nothing and lose nothing, and the gene must never reach a pack-mate's profile, a Memory Claws snapshot or the caster of a rite. (Tasks 7 and 8)

---

### Task 1: `RipperState`, saved in `BloodlineState`, never sent

**Files:**
- Create: `src/main/java/net/ofatech/supernaturalbloodlines/core/bloodline/RipperState.java`
- Modify: `src/main/java/net/ofatech/supernaturalbloodlines/core/bloodline/BloodlineState.java` (record component, `NONE`, `Extra`, `EXTRA_CODEC`, `CODEC` xmap, `Builder`)
- Modify: `src/main/java/net/ofatech/supernaturalbloodlines/core/BloodlineAccess.java` (`clientView`)
- Modify: `src/test/java/net/ofatech/supernaturalbloodlines/core/bloodline/BloodlineStateTest.java:22` (positional constructor gets the new last argument `RipperState.NONE`)
- Test: `src/test/java/net/ofatech/supernaturalbloodlines/core/bloodline/RipperStateTest.java`, `GeneViewTest.java`

**Interfaces:**
- Produces: `record RipperState(boolean gene, boolean rolled, boolean awake, boolean known, long animalSince)`; `RipperState.NONE`; `RipperState.CODEC` (keys `gene`, `rolled`, `awake`, `known`, `animal_since`, all lenient with `false`/`0`; the compact constructor clamps `animalSince` to `>= 0`); withers `withGene(boolean)`, `withRolled(boolean)`, `withAwake(boolean)`, `withKnown(boolean)`, `withAnimalSince(long)`; `BloodlineState.ripper()` and `BloodlineState.Builder.ripper(RipperState)` (null becomes `NONE`).

- [ ] **Step 1: Write the failing tests** in `RipperStateTest`: `codecRoundTripKeepsEveryField` (all five set, encode with `RipperState.CODEC`, decode, equal); `anEmptyTagDecodesToNone`; `bloodlineStateRoundTripKeepsTheRipperAndAnOldSaveLoadsAsNone` (encode a `BloodlineState` whose `ripper` is `new RipperState(true, true, true, true, 123L)` with `BloodlineState.CODEC` and assert it decodes equal; decode a tag without a `ripper` key and assert `ripper().equals(RipperState.NONE)`); `negativeAnimalSinceIsClamped`. In `GeneViewTest` add `theRipperNeverReachesAnyClient`: for `viewerIsSubject` true and false and `alwaysVisible` true and false, `BloodlineAccess.clientView(state with ripper (true,true,true,true,99), ...)` has `ripper().equals(RipperState.NONE)`.
- [ ] **Step 2: Run** `./gradlew test --tests '*RipperStateTest' --tests '*GeneViewTest' --tests '*BloodlineStateTest'`. Expected: compile FAIL (`RipperState` missing).
- [ ] **Step 3: Implement** `RipperState` as above; add `ripper` as the **last** component of `BloodlineState` (after `knownLine`), `RipperState.NONE` in `NONE`, a tenth `ripper` element in `Extra`/`EXTRA_CODEC` (key `ripper`, `RipperState.CODEC.lenientOptionalFieldOf("ripper", RipperState.NONE)`), carried through the `CODEC` xmap and `Builder`; the compact constructor turns null into `NONE`. In `BloodlineAccess.clientView(s, viewerIsSubject, alwaysVisible)` add `.ripper(RipperState.NONE)` to the builder chain (next to `.knownLine(null)`). Update `BloodlineStateTest:22`.
- [ ] **Step 4: Run** the same command. Expected: PASS.
- [ ] **Step 5: Commit** `git add -A src && git commit -m "feat(ripper): RipperState saved in BloodlineState and stripped from every client view (R390, R394)"`.

---

### Task 2: `RipperRules`, the pure rules

**Files:**
- Create: `src/main/java/net/ofatech/supernaturalbloodlines/core/bloodline/RipperRules.java`
- Test: `src/test/java/net/ofatech/supernaturalbloodlines/core/bloodline/RipperRulesTest.java`

**Interfaces:**
- Consumes: `RipperState` (Task 1), `Species`.
- Produces (all `public static`, no Minecraft classes):
  - constants `long DIET_TICKS = 72000`, `int STRENGTH_TICKS = 200`, `int REMORSE_TICKS = 1200`, `int FULL_FEED = 20`;
  - `boolean canCarry(Species species, boolean vampireFaction, boolean ghoul, boolean inTurning)`;
  - `boolean passesRoll(double roll, boolean sireIsRipper, double baseChance, double sireChance)`;
  - `enum FeedKind { HUMAN, ANIMAL, NEITHER }` and `FeedKind classify(boolean humanLike, boolean isPlayer, boolean isVampire)`;
  - `boolean suppressed(RipperState r, long now)`;
  - `record FeedResult(RipperState state, boolean ripperFeed, boolean woke)` and `FeedResult onFeed(RipperState r, FeedKind kind, long now)`;
  - `float drainDamage(boolean victimIsPlayer, boolean pvp, float health, float maxHealth, double floorFraction)`;
  - `RipperState leftCarrier(RipperState r)`.

- [ ] **Step 1: Write the failing tests** (`RipperRulesTest`), with these assertions:
  - `originalsNeverCarry`: `canCarry(ORIGINAL|ORIGINAL_HYBRID, true, false, false)` is false for every flag combination.
  - `carrierKinds`: true for `NONE` and `AUGUSTINE` only with `vampireFaction`; true for `HERETIC`, `HYBRID`, `TRIBRID` with `vampireFaction` false; false for `WITCH`, `SIPHONER`, `POTENTIAL`, `HUNTER_OF_THE_FIVE`; false for every kind when `ghoul` or `inTurning`.
  - `rollIsStrictlyBelowTheChance`: `passesRoll(0.049, false, 0.05, 0.5)` true, `(0.05, false, ...)` false, `(0.49, true, 0.05, 0.5)` true, `(0.5, true, ...)` false, `(0.0, false, 0.0, 0.5)` false.
  - `classifyTable`: human-like -> HUMAN whatever else; not human-like and (player or vampire) -> NEITHER; else ANIMAL.
  - `anUngenedStateNeverChanges`: `onFeed(NONE, HUMAN, 5)` returns the same state, `ripperFeed` false.
  - `firstHumanFeedWakes`: gene, not awake -> `woke`, `ripperFeed`, `awake`, `known`, `animalSince == 0`.
  - `animalFeedStartsTheClockOnlyOnce`: awake, `animalSince 0`, ANIMAL at 100 -> `animalSince == 100`; ANIMAL at 500 -> still 100; not awake + ANIMAL -> unchanged; NEITHER -> unchanged.
  - `suppressionBoundary`: `suppressed` false at `animalSince + 71999`, true at `+72000`; false when `animalSince == 0` or not awake.
  - `aSuppressedHumanFeedIsNormalAndResets`: `ripperFeed` false, `animalSince == 0`; the next HUMAN feed is a Ripper feed.
  - `anUnsuppressedHumanFeedIsARipperFeedAndResets`: `animalSince 100`, now 100+71999 -> `ripperFeed` true, `animalSince == 0`.
  - `drainDamageTable`: mob victim -> `health`; player + pvp -> `health`; player + no pvp, health 20/max 20, floor 0.30 -> 14.0; health 6 -> 0.0 (exactly the floor); health 5 -> 0.0.
  - `leavingKeepsTheGeneAndClearsAwakeAndClock`.
- [ ] **Step 2: Run** `./gradlew test --tests '*RipperRulesTest'`. Expected: compile FAIL.
- [ ] **Step 3: Implement** the signatures above. `onFeed` follows the spec's §3 table exactly; `drainDamage` is `max(0, health - floorFraction * maxHealth)` for a player with PvP off, else `health`.
- [ ] **Step 4: Run** the same command. Expected: PASS.
- [ ] **Step 5: Commit** `feat(ripper): the pure rules (R390-R393, R396)`.

---

### Task 3: Settings and Admin rows

**Files:**
- Modify: `src/main/java/net/ofatech/supernaturalbloodlines/parts/species/SpeciesConfig.java` (next to `LATENT_GENE_CHANCE`, around 61, 381, 636)
- Modify: `src/main/java/net/ofatech/supernaturalbloodlines/shared/admin/AdminEntries.java` (after the `species(all, "latent_gene_chance", ...)` block, around line 131)
- Modify: `src/main/resources/assets/supernaturalbloodlines/lang/en_us.json` only if `AdminCoverageTest` or a lang test asks for the three row labels (follow the neighbours of `latent_gene_chance`)
- Test: `src/test/java/net/ofatech/supernaturalbloodlines/shared/admin/AdminCoverageTest.java` and `.../gating/VisibleGatingTest.java` (existing, must stay green with no edit)

**Interfaces:**
- Produces: `SpeciesConfig.ripperEnabled(): boolean`, `ripperBaseChance(): double`, `ripperSireChance(): double`; constants `DEFAULT_RIPPER_BASE_CHANCE = 0.05`, `DEFAULT_RIPPER_SIRE_CHANCE = 0.50`; test overrides `overrideRipperEnabled(Boolean)`, `overrideRipperBaseChance(Double)`, `overrideRipperSireChance(Double)` (null clears), the same shape as `overrideLatentGeneChance`. Keys `species.ripper_enabled` (BOOL, default true), `species.ripper_base_chance` and `species.ripper_sire_chance` (DOUBLE, `defineInRange(..., 0.0, 1.0)`), each with a one-sentence comment saying what it does and that changing a chance does not re-roll anyone already rolled.

- [ ] **Step 1: Write the failing check.** Add the three `species(all, ...)` rows first, with no config key: run `./gradlew test --tests '*AdminCoverageTest'`. Expected: FAIL naming the three ids (a row without a key).
- [ ] **Step 2: Implement** the three config values and accessors in `SpeciesConfig`, and the rows `species(all, "ripper_enabled", BOOL, NO_MOD)`, `species(all, "ripper_base_chance", DOUBLE, NO_MOD)`, `species(all, "ripper_sire_chance", DOUBLE, NO_MOD)`. `needs` stays empty: the species part's own mods are the gate (spec §6).
- [ ] **Step 3: Run** `./gradlew test --tests '*AdminCoverageTest' --tests '*VisibleGatingTest' --tests '*gating*'`. Expected: PASS, with `VisibleGatingTest.everySpeciesKeyIsClassified` green and **no edit** to `WOLF_SPECIES_KEYS`.
- [ ] **Step 4: Commit** `feat(ripper): ripper_enabled and the two chances, with Admin rows (R395)`.

---

### Task 4: The lifecycle: roll once, the sire line, the index

**Files:**
- Create: `src/main/java/net/ofatech/supernaturalbloodlines/parts/species/ripper/RipperIndex.java`
- Create: `src/main/java/net/ofatech/supernaturalbloodlines/parts/species/ripper/RipperLifecycle.java`
- Modify: `src/main/java/net/ofatech/supernaturalbloodlines/parts/species/SpeciesPart.java` (`init`, next to `DoppelgangerGene.register()` at line 163: `RipperLifecycle.register();`; and `e.register(RipperGameTests.class)` near line 336)
- Create: `src/main/java/net/ofatech/supernaturalbloodlines/parts/species/gametest/RipperGameTests.java` (`@PrefixGameTestTemplate(false)`, template `"empty"`, `TestPlayers.createMortal`; model: `GeneGameTests`)

**Interfaces:**
- Consumes: `RipperRules.canCarry/passesRoll/leftCarrier`, `SpeciesConfig.ripper*`, `BloodlineAccess.addListener`, `PlayerFactionEvent.FactionLevelChanged` (as `InfectionTracker.onJoined` uses it).
- Produces: `RipperIndex.get(MinecraftServer): RipperIndex` (`SavedData`, name `supernaturalbloodlines_ripper`, a saved list of UUIDs), `boolean has(UUID)`, `void set(UUID, boolean)`; `RipperLifecycle.register()`, `RipperLifecycle.recheck(ServerPlayer)` (the one entry point; no-op while `ripperEnabled()` is false), `boolean isCarrier(ServerPlayer)` (reads species, the Vampirism vampire faction, `ghoul`, `inTurning` into `RipperRules.canCarry`), `useRoll(DoubleSupplier)` and `resetRoll()` (test hooks, as `GeneHandler`).

- [ ] **Step 1: Write the failing GameTests** in `RipperGameTests` (each sets `SpeciesConfig.overrideRipper*` and `RipperLifecycle.useRoll` in a `try`, and resets them in `finally`, as `GeneGameTests` does):
  - `aTurnedVampireIsRolledOnceAtTheBaseChance`: a plain vampire (`VampirismAPI.factionPlayerHandler(p)` joined the vampire faction through the same helper `TurningGameTests` uses) with roll `0.049` and base `0.05` -> `ripper().rolled() && gene()`; a second `recheck` with roll `0.99` changes nothing; roll `0.05` gives `gene() == false`.
  - `aRipperSireRaisesTheChance`: sire online Ripper (`RipperIndex.set(sire, true)`), child `sire(sireUuid)`, roll `0.4` with base `0.05` and sire `0.5` -> gene; the same with a sire that is not in the index -> no gene. An offline sire is the same case (the index only; the sire has no `ServerPlayer`). An NPC Original sire (`NpcOriginal.KLAUS.uuid()`) and a random creature UUID -> base chance, no exception.
  - `originalsNeverCarryEvenWithARipperSire`: species `ORIGINAL` and `ORIGINAL_HYBRID`, sire in the index, roll `0.0`, chances 1.0 -> `rolled()` false.
  - `everyCarrierKindIsRolled`: `AUGUSTINE` (vampire faction), `HERETIC`, and, when `ModList.get().isLoaded("werewolves")`, `HYBRID` and `TRIBRID`, roll `0.0` -> `gene()`.
  - `aGhoulAndAHumanInTheTurningAreNotRolled`: `ghoul(true)` and `turningTicksLeft(100)` -> `rolled()` false; completing the turning (`TurningHandler.drankHumanBlood`) rolls them, with the sire the turning wrote.
  - `aCureKeepsTheGeneAndTheNextTurningDoesNotRerollIt`: awake Ripper, species back to `NONE` and faction left -> `gene && rolled && known` kept, `awake` false, `animalSince == 0`, `RipperIndex.has` false; turned again with roll `0.99` -> `gene()` still true.
  - `anExistingVampireIsRolledAtLogin`: a vampire with `ripper == NONE` and `RipperLifecycle.recheck` called from the login listener's body -> rolled.
  - `theIndexFollowsTheGene`: `RipperIndex.has(uuid)` true exactly while gene and carrier.
  - `aSireWrittenInTheSameFactionEventIsSeen`: a Sanguinare infection (`InfectionSire` pending from a Ripper in the index) then the faction join -> the child's roll used the sire chance (the deferred `server.execute`).
- [ ] **Step 2: Run** the species GameTests for the class (`./gradlew runGameTestServer -PkeepOnly=vampirism,enchanted` and read `build/.../latest.log` for `RipperGameTests`; or the project's usual single-class filter). Expected: the new tests FAIL (class missing, then assertions).
- [ ] **Step 3: Implement** `RipperIndex` (`SavedData` with a `Factory`, as `LineIndex` does) and `RipperLifecycle.register()`: a `BloodlineAccess` listener (every change calls `recheck`), a `PlayerLoggedInEvent` listener, and a `PlayerFactionEvent.FactionLevelChanged` listener that calls `p.server.execute(() -> recheck(p))`. `recheck`: `carrier = isCarrier(p)`; if `carrier && !rolled`: roll with `RipperRules.passesRoll(roll.getAsDouble(), RipperIndex.has(sire), base, sire chance)` where `sire` = `BloodlineAccess.get(p).sire()` (null = not a Ripper), then set `gene`+`rolled`; if `!carrier` and (`awake` or `animalSince > 0`): `RipperRules.leftCarrier`; finally `RipperIndex.set(uuid, carrier && gene)`. Write the state with `BloodlineAccess.set` only when it changed (the listener re-enters; `BloodlineAccess` already guards re-entrancy).
- [ ] **Step 4: Run** the same GameTests. Expected: PASS.
- [ ] **Step 5: Commit** `feat(ripper): the gene is rolled once at the turning and follows the sire line (R390, R396)`.

---

### Task 5: The feed: waking, the Ripper feed, Remorse, the animal diet

**Files:**
- Create: `src/main/java/net/ofatech/supernaturalbloodlines/parts/species/ripper/RipperFeed.java`
- Modify: `src/main/java/net/ofatech/supernaturalbloodlines/parts/species/SpeciesPart.java` (`RipperFeed.register();` after `RipperLifecycle.register();`)
- Modify: `src/main/resources/assets/supernaturalbloodlines/lang/en_us.json` (keys below)
- Test: `RipperGameTests` (more tests; post `new BloodDrinkEvent.PlayerDrinkBloodEvent(VampirismAPI.vampirePlayer(biter), amount, 0.5f, false, ctx)` on `NeoForge.EVENT_BUS` as `BloodSkillGameTests` and `ResurrectionVervainGameTests` do)

**Interfaces:**
- Consumes: `RipperRules.classify/onFeed/drainDamage/STRENGTH_TICKS/REMORSE_TICKS/FULL_FEED`, `TurningHandler.isHumanLikeBlood(LivingEntity)`, `SharedFeed.active()`, `SpeciesConfig.ripperEnabled()/forceFeedHealthLimit()`, `RipperLifecycle.isCarrier`.
- Produces: `RipperFeed.register()` (a `HIGH` listener that notes the events whose biter is a carrier at that moment in an identity set cleared by `ServerTickEvent.Post`; a `LOW` listener that acts on a noted event with `getAmount() > 0`, skipping `SharedFeed.active()`); `public static int bite(ServerPlayer biter, LivingEntity victim, int amount)` returns the amount the biter gets and does the effects (the hybrid hook in Task 6 calls it too). Lang keys: `supernaturalbloodlines.ripper.awake` = "The hunger tears loose. You cannot stop." (private chat), `supernaturalbloodlines.ripper.remorse` = "Remorse." (action bar).

- [ ] **Step 1: Write the failing GameTests** (`RipperGameTests`), each with the biter a carrier with `gene` true, base/sire chances irrelevant:
  - `theFirstHumanFeedWakesAndDrainsTheVictimWhole`: villager victim, event amount 2 -> `awake() && known()`, the villager is dead, `event.getAmount() >= 20`, the biter has Strength (amplifier 0) with duration `<= 200` and Weakness + Slowness (amplifier 0) with duration `<= 1200`, the chat has `ripper.awake`, the action bar has `ripper.remorse`.
  - `aSecondHumanFeedIsAlsoARipperFeed`: awake, no clock -> victim dead again, no second `ripper.awake` line.
  - `animalFeedsNeverWakeAndStartTheClockOnlyWhenAwake`: cow victim, not awake -> nothing changes (state equal); awake -> `animalSince == game time`, the cow lives, the amount is unchanged.
  - `threeAnimalDaysSuppressAndAHumanFeedResets`: awake, `animalSince = now - 72000` -> a villager feed is normal (the villager lives, amount unchanged, no effects) and `animalSince == 0`; the next villager feed kills; at `now - 71999` the first one already kills.
  - `theClockSurvivesASaveAndReload`: `saveWithoutId` / `load` into a second test player (as `BloodlineGameTests.bloodlineSurvivesSaveLoad`), then the suppressed behaviour above still holds.
  - `thePvpOffFloor`: `TestPlayers.withPvp(level, false, ...)`: a player victim (`createMortal`) at full health -> health drops to exactly `0.30 * max` and is alive, amount 20; a second event with the victim at the floor -> amount 0, state unchanged (no wake if it was the first); with PvP on -> the victim dies.
  - `aProtectedBiteIsNoFeed`: amount 0 before the Ripper listener (use the Ash Dagger or vervain path from `ResurrectionVervainGameTests.bite`), an invulnerable victim, and a victim whose `hurt` is cancelled (`LivingIncomingDamageEvent` cancelled by a test listener) -> `awake` still false, no effects, no kill.
  - `theBiteThatCompletesAGhoulsTurningDoesNotWake`: a Ghoul in the turning drinks from a villager (`onDrinkBlood` -> `drankHumanBlood`) -> turned, `rolled` after, `awake()` false; the next villager feed wakes.
  - `aBottleIsNotAFeed`: `TurningHandler`/Vampirism drink of a filled blood bottle (no entity in the context) -> state unchanged.
  - `nonHumanNonAnimalVictimsDoNothing`: a vampire player victim, a werewolf-faction victim -> state unchanged, amount unchanged.
  - `aCloudShareIsSkipped`: `SharedFeed.run(() -> post the event)` -> state unchanged.
- [ ] **Step 2: Run** the species GameTests. Expected: the new tests FAIL.
- [ ] **Step 3: Implement** `RipperFeed.bite(biter, victim, amount)`: `kind = RipperRules.classify(isHumanLikeBlood(victim), victim instanceof Player, isVampire(victim))`; for HUMAN compute `damage = RipperRules.drainDamage(...)` with `pvp = server.isPvpAllowed()`; a player victim at the floor (damage 0, health at or under the floor) returns 0 and changes nothing; call `RipperRules.onFeed`; if `ripperFeed`: hurt the victim (PvP-on or mob: `CommonHooks.onPlayerAttackTarget(biter, victim)` then `victim.hurt(biter.damageSources().playerAttack(biter), damage)`; PvP-off player: `victim.hurt(victim.damageSources().magic(), damage)`); **if the hurt is refused, return the unchanged amount and write no state**; else write the new state, add Strength I (`STRENGTH_TICKS`), Weakness I and Slowness I (`REMORSE_TICKS`) as `MobEffectInstance(..., 0, false, true, true)`, send the two lang lines (`ripper.awake` only when `woke`), return `Math.max(amount, FULL_FEED)`. For an ANIMAL/suppressed feed apply the state only. The `LOW` listener does `e.setAmount(bite(...))`. Nothing runs while `!SpeciesConfig.ripperEnabled()`.
- [ ] **Step 4: Run** the same GameTests. Expected: PASS.
- [ ] **Step 5: Commit** `feat(ripper): waking, the full-drain feed, Strength and Remorse, the three-day animal diet (R391-R393)`.

---

### Task 6: The hybrid bite is a feed

**Files:**
- Create: `src/main/java/net/ofatech/supernaturalbloodlines/shared/supernatural/RipperFeedHook.java` (vanilla classes only; model: `HybridFeed`)
- Modify: `src/main/java/net/ofatech/supernaturalbloodlines/parts/hud/bite/BiteService.java` (`hybridFeed`, line ~166-180)
- Modify: `SpeciesPart.java` (install the hook next to `HybridFeed.set`, line ~174)
- Test: `RipperGameTests`

**Interfaces:**
- Produces: `RipperFeedHook.set(BiConsumer<ServerPlayer, LivingEntity>)` and `RipperFeedHook.bite(ServerPlayer, LivingEntity)` (default: no-op, so without the species part the HUD bite is unchanged); `SpeciesPart` installs `(p, v) -> RipperFeed.bite(p, v, BiteService.HYBRID_BITE_BLOOD)` guarded by `RipperLifecycle.isCarrier(p)`.

- [ ] **Step 1: Write the failing GameTest** `aHybridsBiteOnAVillagerWakesTheGene` (skip with `helper.succeed()` unless `ModList.get().isLoaded("werewolves")`): a `HYBRID` carrier in human form (`VampirismSupernatural.isWerewolf` true as `HybridFeed` requires) presses `BiteService.press(p, villagerId)` -> the villager is dead, `awake()`, thirst +5 as before, Remorse applied. A second test `aHybridsBiteOnACowChangesNothingButTheClock`.
- [ ] **Step 2: Run** `RipperGameTests` with `-PkeepOnly=vampirism,enchanted,werewolves`. Expected: FAIL.
- [ ] **Step 3: Implement** the hook and call `RipperFeedHook.bite(p, target)` in `BiteService.hybridFeed` after `VampirismBite.drain(...)` and before `HybridFeed.feed(p)`; install it in `SpeciesPart`.
- [ ] **Step 4: Run** the same GameTests, then `./gradlew test --tests '*gating*'`. Expected: PASS, no new line in any list.
- [ ] **Step 5: Commit** `feat(ripper): a hybrid's HUD bite is a feed (R391)`.

---

### Task 7: Reveal to the user only

**Files:**
- Modify: `src/main/java/net/ofatech/supernaturalbloodlines/parts/species/rite/RevelationRiteFactory.java` (`report`, `onStart`)
- Create: `src/main/java/net/ofatech/supernaturalbloodlines/parts/species/ripper/RipperReveal.java`
- Modify: `SpeciesPart.java` (`RipperReveal.register();`)
- Modify: `src/main/resources/assets/supernaturalbloodlines/lang/en_us.json`
- Test: `RipperGameTests`; the existing `RevelationGameTests` must stay green unchanged

**Interfaces:**
- Consumes: `HunterInstinct.onSense(BiConsumer<ServerPlayer, List<Integer>>)` (`parts/species/hunter/HunterInstinct.java:38`), `RipperLifecycle.isCarrier`.
- Produces: `RevelationRiteFactory.ripperLines(BloodlineState s)` -> `Component` ("" when `!s.ripper().rolled()`), appended by `onStart` after the gene lines only while `SpeciesConfig.ripperEnabled()`, which also sets `known` for a carrier; `RipperReveal.register()` hooks the sense; `RipperReveal.sensed(ServerPlayer hunter, List<Integer> ids)` tells each sensed player who is a carrier with `gene` and not `known` once, privately. Lang keys: `supernaturalbloodlines.gene.revelation.ripper.yes` = "You carry the Ripper gene.", `...ripper.no` = "You do not carry the Ripper gene.", `supernaturalbloodlines.ripper.instinct` = "A hunter's sense stirs your blood. You carry the Ripper gene."

- [ ] **Step 1: Write the failing GameTests:**
  - `theRiteTellsTheSubjectAndOnlyTheSubject`: a rolled carrier's taglock -> the owner hears `gene.revelation.ripper.yes` and has `known`; the caster hears no Ripper line and nothing else is sent to them; a rolled non-carrier hears `.no`; a human who never rolled (a mortal) hears no Ripper line; with `overrideRipperEnabled(false)` nobody hears one and `known` stays false.
  - `revelationStillRevealsTheTwoGenesAndNotTheRipper`: after the rite `revealedGenes()` equals `Set.of(WEREWOLF, DOPPELGANGER)` for a subject rolled for both (the existing assertion), i.e. the Ripper is not a `Genes` entry.
  - `aHuntersSenseTellsTheRipperOnceAndTheHunterNothing`: a hunter with 5 kills and a Ripper in range: `RipperReveal.sensed(hunter, ids)` -> the Ripper hears `ripper.instinct` once and has `known`; a second call says nothing; the hunter, a non-Ripper vampire and a bystander hear nothing (`received(...)` empty); a Ripper who is `known` is not told again.
  - `noOneElseEverSeesIt`: for a Ripper, `SpeciesProfiles` facts for a pack-mate and `SpeciesProfiles.snapshot(observer, subject)` (Memory Claws) are identical to those of the same player with `ripper == NONE`; `BloodlineAccess.clientView(...)` for subject and others has `ripper == NONE`; `HubSnapshotPayload` genes map has exactly the keys of `Genes.ALL`.
- [ ] **Step 2: Run** `RipperGameTests` and `RevelationGameTests`. Expected: the new tests FAIL.
- [ ] **Step 3: Implement** as in Interfaces. `sensed` looks up each id with `hunter.level().getEntity(id)`, keeps `ServerPlayer`s only, and does nothing while `!SpeciesConfig.ripperEnabled()`.
- [ ] **Step 4: Run** the same GameTests. Expected: PASS.
- [ ] **Step 5: Commit** `feat(ripper): the Rite of Revelation and a hunter's sense tell the Ripper, nobody else (R394)`.

---

### Task 8: Off means off, and the data stays

**Files:**
- Modify: `src/main/java/net/ofatech/supernaturalbloodlines/gametest/BloodlineGameTests.java` (`savedDataOfAnOffPartStays`, line ~65: add the Ripper round trip)
- Create: `src/main/java/net/ofatech/supernaturalbloodlines/gametest/RipperDormantGameTests.java` (registered where `BloodlineGameTests` is, for every set; model: `BossesPartOffGameTests`)
- Test: both

- [ ] **Step 1: Write the failing/pinning tests:**
  - In `savedDataOfAnOffPartStays`: `BloodlineState` with `ripper = new RipperState(true, true, true, true, 4242)` saved with `saveWithoutId` and loaded into a fresh player equals the original `ripper()` (asserted in every set; the `partsOff-species` set proves it).
  - `RipperDormantGameTests.aFeedChangesNothingWhileTheSpeciesPartIsOff`: when `!EnabledParts.isEnabled("species")` and Vampirism is loaded: a vampire with an awake gene, a villager, a posted `PlayerDrinkBloodEvent` -> state equal, villager alive, no Strength/Weakness/Slowness on the biter, `event.getAmount()` unchanged. With the part on, `succeed()` straight away.
  - `RipperGameTests.rippersEnabledOffChangesNothingAndLosesNothing`: `overrideRipperEnabled(false)`: no roll (`rolled` stays false for a new vampire), an awake Ripper's feed on a villager is a normal feed (villager alive, state equal), the rite and the sense say nothing; then `overrideRipperEnabled(true)`: the same gene is back and works (the data was never touched).
- [ ] **Step 2: Run** `RipperGameTests` and the `BloodlineGameTests`. Expected: the new tests FAIL only where behaviour is missing (the round trip passes once Task 1 is in; keep it as the pin).
- [ ] **Step 3: Implement** only what is missing (the three listeners already return early while `!ripperEnabled()`; the part-off case needs nothing, no listener is registered).
- [ ] **Step 4: Run** `./gradlew runGameTestServer -PpartsOff=species` and read the log for `RipperDormantGameTests`/`savedDataOfAnOffPartStays`. Expected: PASS.
- [ ] **Step 5: Commit** `test(ripper): the gene is dormant, not lost, with the setting, the part or a mod off (R395)`.

---

### Task 9: Rules, wiki, changelog

**Files:**
- Modify: `docs/superpowers/specs/SPECIES-RULES.md` (new section `## The Ripper gene (batch B2, owner 2026-12-02)` after "Unified blood": R390-R396, one bullet each, text from the spec's §8; amend R10a/R10b only if they say "the two genes are all genes": add "(the Ripper is not one of them, R394)")
- Modify: `docs/parts/species.md` (a section "The Ripper gene (batch B2)": the classes, the hooks, the tests)
- Modify: `docs/superpowers/specs/2026-11-30-required-mods-inventory.md` (a row in "Feature table by part" for the species part and one in "Saved data" for `BloodlineState.ripper` and `RipperIndex`)
- Modify: `docs/superpowers/plans/2026-11-27-plan-20e-multi-type-groups.md:3` and `2026-11-27-plan-20e-build.md:3`, and the `R370-R389` line in `2026-11-30-plan-25-greater-spirit-summoning.md:227` (one sentence: "R390-R396 are the Ripper gene; 20e renumbers from R397; R370-R389 are plan 25's")
- Modify: `wiki/Vampires-And-Originals.md` (a "The Ripper gene" section: what it is, who carries it, waking, the feed, the diet, how it is found; no number of how to probe another player), `wiki/Configuration.md` (the three keys after `latent_gene_chance`), `wiki/Rules-Reference.md` (R390-R396), `wiki/Rites.md` (Revelation also names the Ripper gene), `wiki/Hunters-Of-The-Five.md` (the sense tells the Ripper, not the hunter), `wiki/Known-Limits.md` (the diet limit: one animal feed and three days count)
- Modify: `CHANGELOG.md` (a new top section `## Unreleased (batch B2: the Ripper gene)`)

- [ ] **Step 1:** Write each section. The changelog says in plain words: new hidden gene; who can carry it and the odds; how it wakes; what a Ripper feed does (kills a human victim, a player with PvP off is left at 30% health); the diet; who is told; the three settings; saved worlds: old saves load unchanged and existing vampires are rolled at their next login; **not changed:** no HUD element, no command.
- [ ] **Step 2: Check** `git grep -n "R39[0-6]" docs wiki CHANGELOG.md` shows each rule number exactly once as a definition, and `git grep -n "R39[7-9]"` is empty.
- [ ] **Step 3: Run** `./gradlew test --tests '*Docs*' --tests '*gating*'` if such tests exist (a docs test may check rule ids); expected PASS.
- [ ] **Step 4: Commit** `docs(ripper): rules R390-R396, wiki, changelog, rule-number notes in plans 20e and 25`.

---

### Task 10: Final verification

**Files:** none (read-only), except to fix what the runs find.

- [ ] **Step 1:** `git branch --show-current` prints `feature/ripper-gene`. `CI=true ./gradlew test` (all unit and gating tests; the three known lists still empty: `git diff 39b8a769 -- src/test/resources/gating` prints nothing). Expected: BUILD SUCCESSFUL.
- [ ] **Step 2: The CI GameTest sets**, one by one, with Git Bash from the repo root (`"C:\Program Files\Git\bin\bash.exe" -lc "tools/ci-gametest.sh <name> <args>"`). `.github/workflows/build.yml` has **14** `ci-gametest.sh` steps (the brief said 15; run every step that file has, and re-count it before starting): `all`; `all-noWerewolves-noCurios -PnoWerewolves -PnoCurios`; `partsOff-species -PpartsOff=species`; `partsOff-artifacts -PpartsOff=artifacts`; `partsOff-celestials -PpartsOff=celestials`; `partsOff-bosses -PpartsOff=bosses`; `partsOff-evolutionRites -PpartsOff=evolutionRites`; `partsOff-species+artifacts "-PpartsOff=species,artifacts"`; `noLinkedMods -PnoLinkedMods`; `vampirism -PkeepOnly=vampirism`; `tensura -PkeepOnly=tensura`; `enchanted -PkeepOnly=enchanted`; `vampirism+werewolves "-PkeepOnly=vampirism,werewolves"`; `vampirism+enchanted "-PkeepOnly=vampirism,enchanted"`. Expected for each: `build/gating/<set>/result.txt` has `state=ran` and every `Ripper*`/`savedDataOfAnOffPartStays` test passes (the species-only tests run only where the part is on; `partsOff-species` runs the dormant tests).
- [ ] **Step 3: The feature's `keepOnly` sets** that CI does not run: `pwsh -Command "& ./tools/gating-matrix.ps1 -Sets 'vampirism,enchanted,werewolves','vampirism,enchanted,tensura','vampirism,werewolves','none'"` (`vampirism,enchanted` is the CI step above). Expected: `state=ran` for each; `vampirism,enchanted,werewolves` runs the hybrid tests of Task 6; `vampirism,werewolves` and `none` have no species part, so no `RipperGameTests`, and no error in the log.
- [ ] **Step 4: The log check:** `GATING_LOGS_REQUIRED=1 ./gradlew test --tests '*LogCheckMatrixTest' --rerun --console=plain`. Expected: PASS, no problem for any saved set that was not there before; `tools/gametest-known-failures.txt` is unchanged.
- [ ] **Step 5: Secrecy review by hand:** grep the diff for every place that sends player data (`git diff 39b8a769 -- src | grep -n -E "sendTo|sendSystemMessage|displayClientMessage|Payload"`) and confirm each Ripper line goes to the subject only (the rite's owner, the sensed Ripper, the biter).
- [ ] **Step 6: Commit** any fix with its own message; report the results (set by set) in the batch's review notes `.superpowers/sdd/2026-12-02-ripper-gene/`.
