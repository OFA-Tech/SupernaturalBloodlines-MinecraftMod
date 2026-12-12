# Mixins

Every mixin must be listed here. Budget: at most 3 per part, each `require = 0`, gated by that part's switch.

Convention: one mixin config and one `IMixinConfigPlugin` per part. The config is `supernaturalbloodlines.<part_key>.mixins.json` (the part key in snake_case), the plugin is `<Part>MixinPlugin` in `net.ofatech.supernaturalbloodlines.mixin`, and the mixin classes live in `mixin.<part>` (no separator, like the part package). The plugin applies the config only when all of `Part.requiredMods()` are installed and the part's switch is on (read through `EarlySwitches`, from the toml file, because COMMON configs load after mixins). Otherwise nothing is touched.

## vampirism_tensura (3 of 3)

Config `supernaturalbloodlines.vampirism_tensura.mixins.json`, plugin `VampirismTensuraMixinPlugin`, package `mixin.vampirismtensura`. Applies only when Vampirism and Tensura are installed and `parts.vampirismTensura` is not `false` in `supernaturalbloodlines-common.toml`. The plugin logs one line saying whether the mixins were applied.

| Part | Mixin | Target | Why | Config switch |
|---|---|---|---|---|
| vampirism_tensura | `VampireRaceSunMixin` | `VampireRace.shouldBurn(LivingEntity)` (HEAD, returns false) | Tensura has no config option for its vampire burn (checked in `VampireConfig`). A player in the Vampirism vampire faction already takes Vampirism's sun damage, so Tensura's fire would be a second burn. Also called from `GhoulRace`/`WightRace`, so it is gated on "player is in the Vampirism vampire faction" (`VampireSunRule`). Skipping `shouldBurn` also skips the helmet damage. | `parts.vampirismTensura` |
| vampirism_tensura | `VampirePlayerBiteMixin` | `VampirePlayer.determineBiteType(LivingEntity)` in Vampirism (HEAD, returns `BITE_TYPE.NONE`; string target, because only the Vampirism api jar is on the compile classpath) | A vampire must not bite a player whose Tensura race has the race tag `tensura:no_blood` and is not in our `supernaturalbloodlines:bitable` (the apex races). Checked first: `BloodDrinkEvent` is not cancellable (`setAmount(0)` only changes what the biter gets, the victim has already lost food by then), the bite starts from a custom network packet (`ServerboundStartFeedingPacket`), not a NeoForge interaction event, and the player blood value has no data map or capability to override (the `entity_blood` data map only covers mobs). Only fires when the victim is a player with a bloodless race. | `parts.vampirismTensura` |
| vampirism_tensura | `RaceUtilsSunMixin` | `RaceUtils.isUnderSun(LivingEntity)` (HEAD, returns false) | `VampireRace.onTick` adds Weakness, Slowness and Mining Fatigue (amplifier 3) whenever `isUnderSun` is true, before it ever calls `shouldBurn`. Faction vampires skip them too: Vampirism's sun handling wins (its own sun damage, nausea and weakness by level). The same method gates Tensura's bat form under sun, so a faction vampire may use it by day. Only faction-vampire players are affected; the night/moon-phase branch of `onTick` is unchanged. | `parts.vampirismTensura` |

## species (0 of 3)
The three mixins that were here moved to [species_rites](#species_rites-3-of-3) in plan 22 (fix 7): they target Enchanted, and `species` needs only Vampirism now.
Plan 20c adds no mixin: shared feeding is an event listener at LOWEST behind a ThreadLocal guard, the Charter's protection is `ItemEntityPickupEvent.Pre`, join and leave events and entity flags, and the contest clock reads the overworld day time every second.

Plan 20b added no mixin: the circle link rides the existing RiteCostMixin hook (RiteCost.begin / commit / discard), the anchor's death is a LivingDeathEvent handler that queues the stop of a running rite for the end of the tick, and the Rite of Mastery, the grand rites and the ring rites are ordinary rite factories.

Plan 15d added no mixin either: the Brothers, their orders, hunting trips and the Tensura bridge (`species_tensura` stays at 2 of 3) use NeoForge events and the public navigation API only.
Plan 15b added no mixin: the NPC packs, the weaker spark, Surge and Spirits use NeoForge events only (`EntityTickEvent`, `LivingChangeTargetEvent`, `LivingDeathEvent`, `LivingDropsEvent`, `LevelTickEvent`).


## species_rites (3 of 3)

Config `supernaturalbloodlines.species_rites.mixins.json`, plugin `SpeciesRitesMixinPlugin`, package `mixin.speciesrites`. Applies only when Vampirism and Enchanted are installed and `parts.species` and `parts.speciesRites` are not `false`. The witch bonus has its own switch, `witch_bonus_enabled` in `supernaturalbloodlines-species.toml`: if an Enchanted update makes a mixin miss (`require = 0`), the bonus is simply missing and the log says so; the switch turns the bonus off on purpose.

| Part | Mixin | Target | Why | Config switch |
|---|---|---|---|---|
| species_rites | `AltarRangeMixin` | `AltarBlockEntity.firstTick`, `setupBlockData`, `posWithinRange` (`@Redirect` of `ServerConfig.altarRange.get()`; a `@Unique` field keeps the first answer) | R61: altar range x1.5 when a witch, heretic or tribrid stands within the altar's normal range as the altar loads (`WitchAltarBonus.rangeFor`). The altar has no owner, so a nearby player is the only thing to look at. The three reads must agree or the altar's block count drifts (a block added while the range was wide, removed while it was narrow), so the range is decided on the first read with a level and kept until the altar reloads: a witch arriving later does not widen it, one leaving does not narrow it. | `species`, `witch_bonus_enabled` |
| species_rites | `RiteCostMixin` | `GoldChalkBlockEntity.serverTick` (start cost: `@ModifyVariable` of the local `power`, `@Inject` after `Rite.start()` and at `RETURN`) and `tryConsumePower(int)` (per-tick cost: `@ModifyVariable` of the argument); also implements `ChalkCaster` to expose the private `caster` | R61/R62: cost x0.75 when the caster, or the player on the circle's centre, is a witch type near a linked altar. Only the one-off start cost is then paid from the caster's siphoned power first (`RiteCost`); per-tick costs get the discount only, so siphoned power never syncs every tick. A start cost of 0 skips Enchanted's altar check completely, so a siphoner whose siphoned power covers the rite needs no altar. The siphoned power is taken after `Rite.start()` returned, and not if the rite cancelled itself (`RiteCancelMixin`). | `species`, `witch_bonus_enabled` (cost x0.75 only; siphoned power is always used) | Plan 12c: it also `@Shadow`s the private `type` (the `RiteType` on the circle), exposed through `ChalkCaster.supernaturalbloodlines$type()`, so the cost hook can tell a Rite of Lineage from another rite (Ancestral Voice, S-WIT-6). No new mixin class, no new injection point.
| species_rites | `RiteCancelMixin` | `Rite.cancel()` (HEAD) | A rite that refuses its target in `onStart` (wrong faction, the rules say no) calls `cancel()`; this drops the pending siphoned power so the refused siphoner pays nothing. | `species` |

## species_tensura (2 of 3)

Config `supernaturalbloodlines.species_tensura.mixins.json`, plugin `SpeciesTensuraMixinPlugin`, package `mixin.speciestensura`. Applies only when Vampirism, Enchanted and Tensura are installed and the species and species_tensura switches are on (the plugin uses the same `PartLoader` rule as the part itself, so a part whose required part is off gets no mixins). The plugin logs one line saying whether they were applied.

| Part | Mixin | Target | Why | Config switch |
|---|---|---|---|---|
| species_tensura | `RaceUtilsMixin` | `RaceUtils.isUndead(Entity)` and `RaceUtils.isAffectedByHolyExposure(Entity)` in Tensura (HEAD, returns true), and `RaceUtils.isBloodless(Entity)` (HEAD, returns false for a race in `supernaturalbloodlines:bitable`: the apex races, plan 10) | R100: a species whose layer says `treatAsUndead` (and a plain Vampirism vampire) counts as undead for Tensura: holy and light damage x3 (`DamagingHandler`), holy exposure, infection and so on. The undead and holy-exposure methods are plain static checks with no event, no gamerule and no config (verified with javap, docs/parts/species_tensura.md). The `isBloodless` injection (plan 10) is separate: Tensura's `no_blood` race tag includes `#tensura:undead`, so the undead apex races would be bloodless to Tensura's Drain, Blood Mist and VampireRace feeding; for a `LivingEntity` whose race is in our `bitable` tag it returns false at HEAD (no switch of its own, and it does not depend on `UndeadTreatment`). The plugin checks all three hooks together (`raceUtilsHooked`). Only a `Player` is affected, and only when `UndeadTreatment.applies` says so. If Tensura renames the methods the injection is skipped (`require = 0`) and the layers keep granting skills and bonuses. **13d:** with `undead_treatment_enabled = false` the first two answer false for our apex races too (they sit in `tensura:undead` through a data file, and tags cannot carry load conditions in this NeoForge: checked). | `undead_treatment_enabled` in `supernaturalbloodlines-species_tensura.toml` (the mixin stays applied, the check returns to Tensura's own answer)
| species_tensura | `RaceInstanceMixin` | `ManasRaceInstance.getNextEvolutions(LivingEntity)` in ManasCore (`@At("RETURN")`, `cancellable`, `require = 0`) | R100: the one common-code place that the evolution screen's list, "set tracked" and the server's `contains` check all call, so adding the species' apex race to the (immutable) list makes it pickable and valid server side (`ApexOffer`). Its second injection, on `getEvolutionProgress` (the old x1.25 progress boost), was **removed in plan 10**: the boost now speeds up EP gain only, through Tensura's `AURA_GAIN`/`MAGICULE_GAIN` attributes (`EvolutionBoost`, no event, no mixin). The class stays because the apex offer still needs it, so species_tensura has 2 mixins (the Rite of Severance clearing the Tensura name needs none: `IExistence.setName(null)`; budget stays 2 of 3) (`RaceUtilsMixin`, `RaceInstanceMixin`). Its third, `SireNamingMixin` (a wrap of the `playerNaming` read for a sire's manual naming), was removed when sire naming became automatic: `SireNaming` names the sired through Tensura's own `RequestNamingMenuPacket.name` and lifts the game rule for that call only, no mixin. The plugin looks for the call in `postApply` and logs `RaceInstanceMixin hook in place` or a warning; the part logs a warning at init when the apex hook is missing. | `apex_evolutions_enabled` (apex offer) in `supernaturalbloodlines-species_tensura.toml` |

## hud (2 of 3)

Config `supernaturalbloodlines.hud.mixins.json`, plugin `HudMixinPlugin`, package `mixin.hud`. **Two mixins used:** `VampireRaceFeedMixin` (13c Task 2, below the first) and `AbilityStorageNextPresetMixin` (13b Task 2). Tensura's server refuses a skill that is only in preset N+1 (ManasCore's `ACTIVATE_SKILL` handler in Tensura's `AbilityHandler` calls `isAbilityInActivePreset(slot, skill, mode)`, which only looks at the active preset; `TensuraPresetGameTests` was red without the mixin and is green with it, and no event or API would have changed that answer). `@Pseudo` with the string target `io.github.manasmods.tensura.storage.ability.AbilityStorage`, `require = 0`, at RETURN of the four `isAbilityInActivePreset` overloads, a `false` becomes `true` when the skill is in the next preset at that slot and mode (`parts/hud/tensura/NextPreset`). Switch `next_preset_active` (read when a check runs). Applied only with Tensura installed; `HudMixinPlugin.postApply` logs if fewer than 4 hooks landed. The other two stay reserved, each added only after its task shows that no event or API works, with `require = 0`, its own switch in `supernaturalbloodlines-hud.toml` (`[mixins]`, all `true`) and its own `@Pseudo`/string target; one map entry per mixin in the plugin (simple class name to mod ids).

| Part | Mixin | Target | Why | Config switch |
|---|---|---|---|---|
| hud | (1) `AbilityStorageNextPresetMixin` (13b Task 2) **used** | RETURN of the four `AbilityStorage.isAbilityInActivePreset(...)` overloads (Tensura) | A right-column skill (preset N+1) is refused by Tensura's server without it (shown by `TensuraPresetGameTests`). Needs Tensura. With Tensura Slots installed both mixins run (each only turns false into true at RETURN, so the result is the union). **Skill wheel (W1):** NextPreset.matches is also true inside WheelActivation.scope (one skill, only while the wheel starts or holds it); no new mixin, budget unchanged. | `next_preset_active` |
| hud | (2) `VampireRaceFeedMixin` (13c Task 2) **used** | the one `FoodData.needsFood()` call inside `VampireRace.onActivateAbility` (`@Redirect`, plus HEAD and RETURN injections to remember the player) | Tensura's race ability feeds only when hurt or `needsFood()`, and a Vampirism vampire's food is never short: `TensuraFeedGameTests.aThirstyHealthyVampireFeeds` was red without it. The credit itself needs no mixin (events). Needs Tensura and Vampirism | `tensura_feed_fills_blood` |
| hud | (3) `KeyBindsListHideMixin` (13a Task 4) | Controls list entry build | Only if hiding covered keys on `ScreenEvent.Init.Post` fails. **Not needed:** `KeyHiding` also clears Controlling's `allEntries`, which its search rebuilds from (checked in a running client with Controlling 19.0.5: its search no longer finds a covered key) | `hide_in_controls_mixin` |

## supernatural (1 of 3)
Config `supernaturalbloodlines.supernatural.mixins.json`, plugin `SupernaturalMixinPlugin`, package `mixin.supernatural`. Applies only when Vampirism and Enchanted are installed and `parts.supernatural` is not `false` (the mixin targets Enchanted's `Rite`, the part itself only needs Vampirism). The plugin logs one line saying whether the mixin was applied and, in `postApply`, whether both hooks landed (`RiteCompleteMixin hook in place` or a warning).
| Part | Mixin | Target | Why | Config switch |
|---|---|---|---|---|
| supernatural | `RiteCompleteMixin` | `Rite.start()` (`@Inject` at the `INVOKE` of `stop()`, `require = 0`) and `Rite.cancel()` (HEAD, marks the instance in a `@Unique` field) | Enchanted 4.2.7 fires no event when a rite works (checked with javap: its `*Events` classes are client, common, effects and poppets). `start()` calls `stop()` only when `onStart` returned false, which means the rite is finished; a rite that refuses (`return cancel()`) ends the same way, so `cancel()` marks the instance and the signal is sent only for an instance that was not cancelled. `RiteSignal` then fires `rite:<datapack rite id>:performer / :target` through `TaskSignals` for the caster and for the rite's target (its own target player, else the player on the circle's centre). It is the single "a rite worked" signal for every rite, Enchanted's own types and ours (our rite factories no longer fire anything). A rite that keeps running (`onStart` true) and ends in `tick()` is not signalled: none of the rites the ladders ask for runs over time. Verified with real rites in `RiteSignalGameTests`: an Enchanted `create_item` type counts once, a rite of ours counts once, a cancelled rite counts for nothing. | `rite_complete_signal` in `supernaturalbloodlines-supernatural.toml` (the mixin stays applied, the signal is not sent) |

## supernatural_tensura (0 of 3)

No mixin. Tensura's menu tab for the hub (plan 12 phase 12e Task 5) is added with `ScreenEvent.Init.Post` (`TensuraMenuTab`), so the reserved slot stays unused. If an update to Tensura ever stops the event from placing it, the reserved mixin goes here, `require = 0`, with a switch in `supernaturalbloodlines-supernatural_tensura.toml`.

## celestials (0 of 3)

No mixin. The Blue Moon rite cost is one more factor in the species part's existing RiteCostMixin hook (RiteCost.begin), the Blood Moon bite bonus is a Vampirism event listener, the Super Blue Moon spare is a predicate in ForcedShift, and Enhanced Celestials 2 itself is read by reflection (EcReflect), so none of it needs a mixin. EC's own mixins (LivingEntity, Mob, Player, Entity, NaturalSpawner, Block, menus, TimeCommand, LevelRenderer, lightmap) do not overlap ours.

## bosses (0 of 3)

No mixin. The entities are plain PathfinderMobs; what a blow does to an NPC Original is a LivingIncomingDamageEvent and a LivingDamageEvent.Post listener, the line glue is the species part's own classes, and the hub reads the boss through the existing WorldNowHook.

## evolution_rites (0 of 3)

No mixin. The rites are Enchanted rite factories, the addons are reached by reflection (`Hooks`), the Rite of Mastery goes through `addMasteryPoint` so Tensura's own events fire, and the hub's Mastery tab uses the existing command rows. Plan 19b's Raphael merge is a ManasCore `UNLOCK_SKILL` listener, not a mixin.

## race_merge (2 of 3)

Config `supernaturalbloodlines.race_merge.mixins.json`, plugin `RaceMergeMixinPlugin`, package `mixin.racemerge`. Applies only when Tensura is installed and the `raceMerge` part is on (`PartMixinPlugin`); `postApply` logs whether both hooks landed (a MixinExtras wrap keeps the target method, so the check looks for the handler methods).

- `ReincarnationMenuMixin` on Tensura's `ReincarnationMenu`: `@WrapMethod` of `getRacePool()` and `getRandomRacePool()`, `StartPool.filter` on the result (R570). **Why a wrap and not an `@Inject` at RETURN:** Ascension's own RETURN hook on the same two methods is cancellable and sets its own list, which returns at once and skips every hook placed after it (seen in the tensura+addons GameTest run: our handler was never called); a wrap sees the list after all of them. `require = 0`.
- `EvolutionListMixin` on ManasCore's `ManasRaceInstance`: `@WrapMethod` of `getNextEvolutions(LivingEntity)` and `getDefaultEvolution(LivingEntity)` (R572); it also runs after species_tensura's apex hook on the first, because a wrap is outside every other hook. `require = 0`.
- Reserved: one. `getAwakeningEvolution` / `getHarvestFestivalEvolution` are overridden per Tensura race class and called directly by `RaceHelper`; a mixin on them would need one per class, so they are caught when set (`RaceRedirect`).

## race_forms (2 of 3)

Config `supernaturalbloodlines.race_forms.mixins.json` (client only), plugin `RaceFormsMixinPlugin`, package `mixin.raceforms`. Applies only when Tensura is installed and the `raceForms` part is on (`PartMixinPlugin`); `VampireHeadLayerMixin` also needs Vampirism installed (the plugin's `REQUIRED_MODS`); `postApply` logs whether each hook landed.

| Part | Mixin | Target | Why | Config switch |
|---|---|---|---|---|
| race_forms | `HideArmourMixin` | `HumanoidArmorLayer.renderArmorPiece(PoseStack, MultiBufferSource, LivingEntity, EquipmentSlot, int, HumanoidModel, float x6)V` (HEAD, cancellable, `require = 0`; verified with javap on NeoForge 21.1.265) | A drawn slot of the player's look can ask the armour on its part of the body to stay off (cosmetic gallery). Cancels one armour piece for a player whose `FormLooks` entry has such a slot on that armour slot. It is the six-float overload because NeoForge's `render` calls that one; the six-argument overload only forwards to it and nothing calls it. No event covers it: `RenderLivingEvent` is all or nothing and armour layers are drawn inside the model render. | the slot's "hide armour" choice (saved per player) |
| race_forms | `VampireHeadLayerMixin` | `de.teamlapen.vampirism.client.renderer.entity.layers.VampirePlayerHeadLayer.render(PoseStack, MultiBufferSource, int, Player, float x6)V` (HEAD, cancellable, `@Pseudo`, string target, `require = 0`; verified with javap on Vampirism 1.10.13). It is the overload with the six floats; the one with an `Entity` argument only forwards to it. | Vampirism draws a vampire's red eyes and fangs as two textures of Steve's face (eyes on row 4, mouth on row 6), so they sit in the fringe of a skin with lower eyes. Cancels that draw for players while `VampireHead.takesOver` (our pieces layer is installed and Vampirism's `VampirismPlayerAttributes` could be read by name); `PiecesLayer` then draws the same textures moved to the skin's own eyes and mouth by `VampireFace`, under the rule Vampirism's layer uses (`renderVampireEyes` client option, alive, `vampireLevel > 0`, not disguised, not invisible, eye type clamped 0 to 16, fang type 0 to 6, `RenderType.eyes` when glowing else `entityCutoutNoCull`). Nothing else it draws, and no other entity, is touched. No event covers it: the layer is Vampirism's own. If the hook is missing (a Vampirism update) `postApply` warns and Vampirism keeps drawing. | none (follows Vampirism's own "render vampire eyes" client option and the player's saved eye, fang and glow) |

## Plan 18

Plan 18 adds no mixin: species stays at 3 of 3 and supernatural at 1 of 3. The four Vampirism tweaks (R213) use events only (`LivingDamageEvent.Post`, `PlayerInteractEvent.RightClickBlock`, `PlayerFactionEvent.FactionLevelChangePre`, `EntityJoinLevelEvent`).

## Access transformers

Not a mixin and not counted in the budget. `META-INF/accesstransformer.cfg` makes `Entity.setSharedFlag(int, boolean)` and `getSharedFlag(int)` public, so the species part's `client/HunterSenseClient` can outline entities on one client (see docs/parts/species.md, Hunters: instinct, sense).

**hud: renames.** The two `@Shadow` fields of `AbilityStorageNextPresetMixin` (`activePreset`, `presets`) are not covered by `require = 0`: a Tensura update that renames them makes this mixin config fail to apply (the game logs it and runs on, without the right column working), it does not crash. Every injector in `supernaturalbloodlines.hud.mixins.json` (the four next-preset hooks and the three of `VampireRaceFeedMixin`) is `require = 0`, and `HudMixinPlugin.postApply` logs whether each hook landed. **The next-preset mixin applies to every player on the server** (next-preset skills count as equipped, 6 instead of 3); `next_preset_active = false` in `config/supernaturalbloodlines-hud.toml` (`[mixins]`, a COMMON config) turns it off, and `tensura_feed_fills_blood = false` there does the same for the race feed.
Plan 17a (original lines) adds no mixin.


## Dev tooling (not a part, not counted in the budget)

Config `supernaturalbloodlines.devshots.mixins.json`, plugin `DevShotsMixinPlugin`, package `mixin.dev`. `DevShotsWindowMixin` is applied **only** when the JVM has `-Dsupernaturalbloodlines.devshots.hidden=true`; the plugin answers `false` otherwise, so a normal run and a release jar (which carries the config, never the property) apply nothing. It is client only. Exception to the `require = 0` rule on purpose: it is `require = 1`, because with the property on a missed hook must stop the start, not show a window.

`DevSkinMixin` (`AbstractClientPlayer.getSkin`, RETURN, `require = 1`) is applied only when the JVM has `-Dsupernaturalbloodlines.devshots.skin=low_eyes`: the local player is drawn with a synthetic skin whose eyes sit one row lower than Steve's under a dark fringe (`DevSkin`), so a dev screenshot shows whether Vampirism's eyes and our marks sit on the skin's own eyes.

| Mixin | Target | Why |
|---|---|---|
| `DevShotsWindowMixin` | `Window.<init>`, `@Inject` at the `INVOKE` of `net.neoforged.fml.loading.ImmediateWindowHandler.setupMinecraftWindow(IntSupplier, IntSupplier, Supplier, LongSupplier)J` (verified with javap on NeoForge 21.1.265 / FML 4.0.45) | Sets `GLFW_VISIBLE`, `FOCUSED`, `FOCUS_ON_SHOW`, `DECORATED` to false right before the window is made. In 1.21.1 `Window.<init>` has no `glfwCreateWindow` call: with `earlyWindowControl=false` the call is inside NeoForge's `NoVizFallback`, which creates the window with the hints that are set at that moment. With `earlyWindowControl=true` FML's early window already exists and visible, so `runSafeShots` writes `earlyWindowControl = false` into `run-safeshots/config/fml.toml` only. |

## Other mods' mixins on our targets

Checked against the 33 Tensura addons of the OFA Holy Packs pack (docs/compat/tensura-addons.md): none of them mixes into a class or method we mix into (the nearest, Artifact X Tensura, redirects the call to RaceUtils.isUnderSun and reaches our hook by reflection). Tensura Slots, the one that did (AbilityStorage.isAbilityInActivePreset), is removed from the pack on release; the PR #63 support for running both stays.



Plan 20d adds no mixin.
