# The Ripper gene (batch B2): design

Owner decisions: `.superpowers/sdd/2026-12-02-ripper-gene/owner-decisions.md` (#16-#25). Branch `feature/ripper-gene` from `feature/repo-cleanup` @ 39b8a769. Rules added: **R390-R396** in `docs/superpowers/specs/SPECIES-RULES.md`. Follows `required-mods-rule.md`; the three gating known lists stay empty.

A hidden gene for vampire-likes, as with Stefan and Lily in The Vampire Diaries. It is rolled when someone turns, passed down the sire line, asleep until the first human feed, and then a curse with a gift: every human feed drains the victim whole and gives Strength, and afterwards Remorse. Three game days of animal blood only keep it down. Nothing is shown on the HUD.

## 1. Where it lives (data)

One new saved record in core, `RipperState`, held in `BloodlineState.ripper` (like `wolf` and the doppelgänger fields). It rides the existing `bloodline` attachment (`ModAttachments.BLOODLINE`), which core registers whether any part is on or off, so the data is **dormant by construction**: with the species part or a mod absent, or with `ripper_enabled` off, nobody reads or writes it, it is saved with the player and it is there when the part returns (required-mods rule, point 5).

| Field | Meaning |
|---|---|
| `gene` | carries the gene (a roll won, or inherited) |
| `rolled` | the roll was made, once, ever (a cure and a new turning never re-roll) |
| `awake` | the first human feed has happened since the last turning |
| `known` | the player has been told they carry it (waking, the Rite of Revelation, a hunter's sense) |
| `animalSince` | game time (ticks) when the current animal-only stretch began; 0 = none |

Codec: sub-keys `gene`, `rolled`, `awake`, `known`, `animal_since`, all `lenientOptionalFieldOf` with `false`/`0`; in `BloodlineState` it is a tenth field of `EXTRA_CODEC` (key `ripper`, default `RipperState.NONE`). An old save loads as `NONE`. `BloodlineState.NONE`, the `Builder` (`ripper(RipperState)`) and the positional constructor (`BloodlineStateTest`) get the new last component.

**Superseded 2026-12-06 (R474): it is a `Genes.ALL` gene.** The first design kept the Ripper out of `Genes` so that pack-mates, Memory Claws and the hub vials never read it. The owner then decided: "it's a dormant gene when human/werewolf/witch, so it should be in `Genes.ALL` and it should always show in the genes page." It is now the third gene (`Genes.RIPPER`): everyone is rolled once, `known` is the discovered set, and what a client may know follows R10a (Unknown until discovered). The roll, the waking and the diet clock still never leave the server; see R474 in `SPECIES-RULES.md` for the roll, the migration and the secrecy rules.

**One world index for offline sires.** `parts/species/ripper/RipperIndex` (a `SavedData`, file `supernaturalbloodlines_ripper`) holds the UUIDs of players who are Rippers now (gene and a carrier kind). It exists only so a turning can ask "is the sire a Ripper?" when the sire is offline. It is kept by the lifecycle (below), healed at login, and never sent anywhere.

## 2. Who can carry it, and inheritance (#17-#19, R390)

`RipperRules.canCarry(species, vampireFaction, ghoul, inTurning)` (pure):

- **Carriers:** a plain vampire (`Species.NONE`, in the Vampirism vampire faction), an Augustine (vampire faction), a heretic, a hybrid, a tribrid. Not while a Ghoul or in the turning.
- **Never:** `ORIGINAL` and `ORIGINAL_HYBRID` (both are "Originals": they neither carry nor pass it), witches, siphoners, potentials, hunters of the five, humans.

The roll is made **once, at the first moment a player counts as a carrier** (`rolled` then true, never again, even after a cure): `roll < (sire is a Ripper ? max(ripper_base_chance, ripper_sire_chance) : ripper_base_chance)`, defaults 0.05 and 0.50 (the lead's guesses, not the show's). A Ripper sire never lowers the odds (D3, panel round 1): the settings are independent, so a tester who raises the base chance above the sire chance still gets the base. "The sire is a Ripper" = `BloodlineState.sire()` is in `RipperIndex` (a Ripper's gene counts asleep or awake). No sire, an NPC Original, a creature or an Original sire = base chance. The sire line is the existing one: the sire UUID in `BloodlineState.sire`, written by the turning (`BloodlineRules.turningFed` from `pendingSire`), by `InfectionTracker`/`SireRecorder` (Sanguinare) or by the hybrid transition.

When it is evaluated (`RipperLifecycle.recheck(p)`, the one entry point, a no-op while `ripper_enabled` is off): after any `BloodlineAccess` change of species, Ghoul flag, turning or sire; at login (an existing vampire from before the feature is rolled then, by the same rule); and after Vampirism's `PlayerFactionEvent.FactionLevelChanged` for the vampire faction, **queued and run at the end of the tick**: `RipperLifecycle` keeps a set of waiting players (`WAITING`) and drains it on `ServerTickEvent.Post` (`server.execute` ran inline in GameTests and rolled before the sire was written). Every trigger but the login goes through the queue, so the infection sire that `InfectionTracker` writes in the same event is already there. The same call keeps `RipperIndex` right and, when a player stops being a carrier (cure, faction left, becoming an Original), clears `awake` and `animalSince` and keeps `gene`, `rolled` and `known`.

## 3. Waking and the Ripper feed (#20-#22, R391-R392)

**What a feed is.** Vampirism's `BloodDrinkEvent.PlayerDrinkBloodEvent` (the bite of a vampire player) and the hybrid HUD bite (`BiteService.hybridFeed`, through a new shared hook `shared/supernatural/RipperFeedHook`, installed by the species part like `HybridFeed`; the hybrid does not go through Vampirism's event). A drunk bottle is **not** a feed: it neither wakes, nor drains, nor counts for the diet.

**Human or animal.** `TurningHandler.isHumanLikeBlood(victim)` (the one place the mod says it: villagers, traders, hunters, players whose race is human-like) = human. A victim that is a Vampirism vampire, or a player who is not human-like (a vampire, a werewolf, a Tensura race), = neither (no effect at all). Any other creature = animal (`RipperRules.classify`). Zombies count as animal; that is the cost of one rule.

**Order inside the event.** A HIGH listener notes the feeds whose biter is a carrier *at that moment* (an identity set cleared at the end of the tick, the way `AugustineRules` does); the acting LOW listener works only on noted events and only while `getAmount() > 0`, so the Ash Dagger, vervain and any other rule that emptied the bite win, and the bite that completes a Ghoul's turning (the biter is not yet a carrier at HIGH) is not a Ripper feed. A clan's share (`SharedFeed.active()`) is skipped.

**`RipperRules.onFeed(state, kind, now)` (pure).** Needs `gene`.

| Feed on | State | What happens |
|---|---|---|
| human | not awake | wakes: `awake`, `known`, `animalSince = 0`; **this feed is a Ripper feed** |
| human | awake, suppressed | a normal feed; `animalSince = 0` (the next human feed is a Ripper feed) |
| human | awake, not suppressed | Ripper feed; `animalSince = 0` |
| animal | awake, `animalSince == 0` | `animalSince = now`; normal feed |
| animal | otherwise, or not awake | nothing |
| neither | | nothing |

**A Ripper feed** (all of it in the first drink event of the feed, so the player cannot stop half way):
1. The victim is hurt for `RipperRules.LETHAL` (a kill: one number, in one place), except a **player victim with PvP off**, who is hurt for `RipperRules.floorDamage(health, maxHealth, floorFraction)`: brought down to `floorFraction * maxHealth` and no lower (never lethal). `floorFraction` is the existing `force_feed_health_limit` (0.30). A lethal blow is the biter's own attack (`CommonHooks.onPlayerAttackTarget` first, then `damageSources().playerAttack(p)`, so claims, duels, totems and the Resurrection Ring answer); the non-lethal PvP-off blow is `damageSources().magic()` (as `BloodEffects.predatorsThirst` does), which PvP-off does not block. If the victim cannot be hurt (a claim, invulnerability), the feed stays a normal one and **nothing changes** (no wake, no effects).
2. A player victim with PvP off who is already at or under the floor gives nothing: the bite's amount is set to 0, no wake, no effects (a bite that gives nothing is not a feed).
3. The bite's amount becomes at least 20 (Vampirism's blood-bar size; the biter's bar caps it).
4. The biter gets **Strength I for 10 s** (`RipperRules.STRENGTH_TICKS = 200`).
5. **Remorse** when the Strength ends (changed by §11 after panel round 1: started together, Weakness I (-4) cancelled Strength I (+3)): queued in `REMORSE_AT` by player id for 200 ticks after the feed, at once if the Ripper logs out, dropped on a real death (LOWEST, not on a cancelled death; round 3). Weakness I and Slowness I for 60 s (`REMORSE_TICKS = 1200`), and its line (action bar and chat) comes with it; at logout the line waits for the next login, and a player in no level (the End credits) keeps the entry until a tick finds them (round 3). The owed line is a flag in the player's persistent data, so it survives a restart. A clean server stop logs the players out first (`PlayerList.removeAll` fires `PlayerLoggedOutEvent` before `ServerStoppedEvent`), so a waiting Remorse is given at logout and the owed line saved; the stop then clears the waiting Remorse and the bites as a defensive clear. Only a crash or a kill loses a Remorse still waiting (memory only, accepted).
6. On the waking feed only: a private chat line (`ripper.awake`).

## 4. The animal diet (#23, R393)

`suppressed(state, now) = awake && animalSince > 0 && now - animalSince >= 72000` (3 game days, `RipperRules.DIET_TICKS`; game time, so it only runs while the world runs, and it is saved). It is **derived when a feed happens**: no tick, no timer object. The stretch starts with the first animal feed after the last human feed (or after waking); any human feed resets it (table above). Suppression only changes what a human feed does; the gene stays. Known limit (written in `Known-Limits.md`): one animal feed and three days of waiting count as a diet.

## 5. Reveal, to the user only (#24, R394)

- **Waking** tells the user (private chat) and sets `known`.
- **Rite of Revelation** (`RevelationRiteFactory`): for a subject who `rolled` and while `ripper_enabled`, the report gains one line, `gene.revelation.ripper.yes` / `.no`, and a carrier gets `known`. A human who was never a carrier gets no Ripper line at all (a gene never rolled is not "no"). The message goes to the subject only, as the others do; the caster is told nothing.
- **Hunter instinct:** the hunter learns nothing. When a Hunter of the Five's prey sense (`HunterInstinct.onSense`, the hook that already exists) picks up a player who is a Ripper and not yet `known`, **that player** is told once, privately (`ripper.instinct`) and gets `known`. Nothing is sent to the hunter, their brotherhood or anyone else, so no one can use a sense or a rite to probe another player's gene (project rule, R368's reasoning).
- No chat, tooltip, advancement, profile fact, Memory Claws snapshot, hub field or client packet carries it. `known` is saved for one reason: not repeating the instinct message.

## 6. Settings (#25, R395)

In `SpeciesConfig` (next to `latent_gene_chance`), all in the species common file; each has a test override there (`overrideRipperEnabled`, `overrideRipperBaseChance`, `overrideRipperSireChance`, the `latentGeneChance` pattern); a test pins the roll with `RipperLifecycle.useRoll`:

| Key | Default | Range | Reads |
|---|---|---|---|
| `ripper_enabled` | `true` | | `ripperEnabled()`: off = no roll, no wake, no effect, no reveal; saved data stays |
| `ripper_base_chance` | `0.05` | 0.0 to 1.0 | `ripperBaseChance()` |
| `ripper_sire_chance` | `0.50` | 0.0 to 1.0 | `ripperSireChance()` |

Three rows in `AdminEntries` (`species(all, key, BOOL|DOUBLE, NO_MOD)`). **`needs`:** none beyond the part. The species part already needs Vampirism and Enchanted and `AdminRows.of` drops its rows while it is off; unlike `latent_gene_chance` (`WOLF_ONLY`) no row needs Werewolves, because the plain vampire, the Augustine and the heretic carry and feed without it (hybrids and tribrids are two carrier kinds among five). `AdminCoverageTest` (every config key has a row) and `VisibleGatingTest.everySpeciesKeyIsClassified` (a species key outside `WOLF_SPECIES_KEYS` must have empty `needs`) pin this. No Admin command and no hub page is added (testers set `ripper_base_chance` to 1.0).

## 7. What each mod set gets

| Mods | Ripper |
|---|---|
| none, Vampirism, Enchanted, Tensura, Vampirism + Werewolves, Vampirism + Tensura (no Enchanted) | absent: species part off, no listener, no rows, saved data dormant |
| Vampirism + Enchanted | plain vampire, Augustine (species part), heretic; full rules |
| + Werewolves | the hybrid and tribrid carry too (their HUD bite is a feed) |
| + Tensura | victims' "human-like" follows the Tensura race (`SpeciesEligibility`, as the turning does) |
| species part off (`-PpartsOff=species`) | same as absent; the player data in `BloodlineState.ripper` stays and returns |

## 8. Rules (R390-R396)

Numbers: R363-R369 are unified blood. `plan 25` reserves R370-R389; `plan 20e` (docs 2026-11-27) says "renumber from R370 or later" and would collide with plan 25. This batch takes **R390-R396**; plan 20e must start at R397 (a one-line note is added to both 20e docs and plan 25's list in the docs task).

- **R390 (the gene).** A plain vampire, Augustine, heretic, hybrid or tribrid is rolled once, when first a carrier (not a Ghoul or in the turning): the higher of `ripper_sire_chance` (0.50) and `ripper_base_chance` (0.05) if the sire is a Ripper, else `ripper_base_chance`. Originals and Original hybrids never carry it and never pass it. The roll is never repeated (a cure, a new turning). It is saved in `BloodlineState.ripper`, never sent to a client.
- **R391 (waking).** The first feed on a human-like victim after the turning wakes it, and that feed is already a Ripper feed. A bottle is not a feed. A bite that gives nothing (vervain, the Ash Dagger, a victim a claim protects, a player at the PvP-off floor) wakes nothing. The bite that completes a Ghoul's turning wakes nothing.
- **R392 (the Ripper feed).** While awake and not suppressed, a feed on a human drains the victim whole in the first drink event (a kill; a player with PvP off is brought down to `force_feed_health_limit` of their health and no lower), gives Strength I for 10 s, and then Remorse: Weakness I and Slowness I for 60 s. It cannot be stopped half way.
- **R393 (the animal diet).** Three game days (72000 ticks) of animal feeds only, counted from the first animal feed after the last human one, suppress it: a human feed in that time is normal. Any human feed resets the count.
- **R394 (reveal).** The Rite of Revelation tells its subject (a carrier or a vampire-like who was rolled); a hunter's prey sense tells the Ripper it picks up, once. Nobody else is told anything, by any rite, sense, profile, snapshot or client data (R474: it is one of the listed genes now, and an undiscovered one is never sent).
- **R395 (settings and dormancy).** `ripper_enabled` (on), `ripper_base_chance` (0.05) and `ripper_sire_chance` (0.50) are Admin rows of the species part. With the setting, the part or a mod off, nothing runs and the saved data stays.
- **R396 (leaving).** Stopping being a carrier (a cure, leaving the faction, becoming an Original) clears `awake` and the diet count and keeps `gene`, `rolled` and `known`; the next turning needs a new first human feed to wake it.

## 9. Decisions the owner's list did not cover (my picks, kept small)

1. ~~Not a `Genes.ALL` gene~~ (superseded by R474: it is one; a separate `RipperState` still holds its server-only parts).
2. **Hunter instinct tells the Ripper, not the hunter** (a hunter told about another player's gene is a probe).
3. **The waking feed is already a Ripper feed**, and the whole drain happens in one drink event ("cannot stop" without touching Vampirism's feeding or key release).
4. **Hybrids count** as carriers and their HUD bite as a feed; a bottle never does.
5. **Animal** = any creature that is not human-like and not a vampire or a player; **human** = `isHumanLikeBlood`.
6. **The diet clock** starts at the first animal feed after the last human feed, is derived at feed time, and a human feed while suppressed is a normal feed that resets it.
7. **PvP-off floor** reuses `force_feed_health_limit` (no new setting); the non-lethal blow is `magic()`.
8. **Strength I lasts 10 s; Remorse starts when the Strength ends** (changed by §11: the first pick, "with the feed", cancelled the Strength).
9. **A cure clears `awake` and the clock, keeps the gene**; Original hybrids are Originals for this.
10. **`RipperIndex`** (offline sires) and **no Admin command, hub field or profile fact.**

## 10. Tests

Unit: `RipperStateTest`, `RipperRulesTest` (every species is decided), `RipperIndexTest` (save/load), `RipperConfigTest` (the three keys and defaults), `AdminEntriesTest`, and `clientView` stripping in `GeneViewTest`. GameTests in the species part: `RipperGameTests` (roll, sire line, cure, setting off), `RipperFeedGameTests` (waking, drain, Strength, Remorse, diet, one feed per held bite, PvP floor, protected bites, Ghoul turning, bottles, vampire victims, shares), `RipperRevealGameTests` (Revelation, hunter sense and its wiring), `BiteHybridGameTests` (the HUD bite); in core, for every set, `BloodlineSyncGameTests` (no packet for hidden changes) and `RipperDormantGameTests.theGeneIsSavedAndLoadedWhateverIsOn` (the saved round trip) and `.withThePartOffAFeedChangesNothing` (a pin: it has teeth only in `partsOff=species`).

## 11. Changes after panel round 1 (2026-12-02)

- **One bite is one feed.** Vampirism fires the drink event once per sip while the key is held, so RipperFeed keeps the bite per biter (victim, last touch, whether it was a Ripper feed): sips and HUD presses on the same victim within 100 ticks are the same bite, decided once at its first sip. A suppressed bite stays ordinary, a Ripper bite drains and tells once.
- **No packet for hidden state.** BloodlineAccess.set sends nothing to the subject or the trackers when the state changed but the view of it did not (known, animalSince, going to sleep); a state set again unchanged still sends.
- **Remorse starts when the Strength ends** (200 ticks after the feed; at once if the Ripper logs out first; a death cancels it), because Strength I (+3) and Weakness I (-4) began together and cancelled. All three effects show no particles (D1), so a bystander cannot read the gene off them. The Remorse line is also in chat.
- **The wake line names the gene and the cure** (D4): "The Ripper in your blood wakes. You cannot stop. Only animal blood can calm it."
- **GameTest roll.** Only a GameTest server (`GameTestHooks.isGametestServer`) gets `RipperLifecycle.neverRoll()`; a dev client keeps the settings. The chance overrides are gone (tests pin a roll).
- **Hunter sense (D2).** Unchanged: it warns the Ripper at once; that is the point of owner decision #2.

- **One bite window (round 2).** The bite is keyed by (biter, victim), as Keen Fangs and the Augustine are, and reads the one window FeedWindow.CHAIN_TICKS in core/bloodline (100; round 3: BloodEffects, core/bloodline/FeedChain (the Augustine's too) and RipperFeed all test it with `FeedWindow.over(last, now)`). Inclusive at its edge. A, B, A inside the window keeps A's first decision.
- **Remorse by player id (round 2).** Resolved through the levels when due, so a respawn (the End) that replaces the player object still gets it; its line comes with it, not with the feed.
- **Sparks (round 2, reworked in round 3).** BloodlineAccess remembers the last own view it sent each player (`set` and `sendTo` fill it, logout clears it) and `set` sends to the subject when the new own view differs from it, or when the state is set again unchanged. A hidden-only change sends nothing; a spark count that moved outside the state rides the next `set`. No spark rule lives in the core beyond `ownView`.
