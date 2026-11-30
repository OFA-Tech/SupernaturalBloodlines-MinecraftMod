# Required-mods inventory (2026-11-30)

What each feature needs, and whether its code, its data and its UI are gated on that. Input to the required-mods sweep (batch A2, Tasks 1-6). Every mod is optional (#1236): a feature shows and loads only when the mods it needs are installed.

Built from the four 2026-11-30 gating audits (read-only, on main 09ffdc4d), re-checked against this branch. Paths are relative to `src/main/java/net/ofatech/supernaturalbloodlines/` unless they start with `src/` or `data/`. Line numbers are as read on 2026-11-30 and were corrected where an audit lead had moved or was wrong (see "Audit leads corrected").

How it was checked: the `isLoaded` call sites, every part's `init`, the rite factory registrations against the rite JSON, a scan of imports and fully qualified names of other mods' packages (gametests left out), and the data folders. The scan is a heuristic: a class that links another mod and is called only from a guarded place shows up as "guard=false" and was traced by hand only where listed below. Task 2 (code check) replaces the heuristic with a test.

## Legend

- **Gate columns**: `part` = only runs/loads when the part is enabled (`PartLoader.enabledParts`, which needs `requiredMods`, and for `anyOf` parts one of them); `isLoaded` = a `ModList.isLoaded("<id>")` check; `folder` = the folder is read only by the other mod; `cond` = `part_enabled` / `neoforge:mod_loaded` in `neoforge:conditions`; `req:false` = tag entry with `"required": false`.
- **Status**: `OK`, or the offender with file:line and a severity (HIGH = crash or whole-registry failure, MEDIUM = visible wrong thing or reachable bad path, LOW = latent or dev-only).
- `anyOf` parts (SUPERNATURAL, HUD, CELESTIALS) guarantee none of their anyOf mods.

## Mods (id, package, where declared)

| Mod id | Package(s) | In `neoforge.mods.toml` | Tested series (`LinkedMods.TESTED`) | Reached by |
|---|---|---|---|---|
| vampirism | `de.teamlapen.vampirism` | optional, `[1.10.13,)` | 1.10.13 | direct classes |
| werewolves | `de.teamlapen.werewolves` | optional, `[2.0.3,)` | 2.0.3 | direct classes (inside `isLoaded("werewolves")` only) |
| tensura | `io.github.manasmods.tensura`, `io.github.manasmods.manascore` | optional, `[2.0.1,)` | 2.0.1 | direct classes |
| manascore_race | `io.github.manasmods.manascore` | optional, `[4.0.0,)` | 4.0 | direct classes (races) |
| enchanted | `net.favouriteless.enchanted` | optional, `[4.2.7,)` | 4.2.7 | direct classes |
| modopedia | `net.favouriteless.modopedia` | not declared | none | reflection (`HubClient.openEnchantedBook`) and `client/book/EnchantedBook`, `client/hub/DevBook` |
| curios | `top.theillusivec4.curios` | optional, `[9.5,)` | 9.5, 9.6 | direct classes in `artifacts/curios/CuriosSlots` only |
| accessories | `io.wispforest.accessories` | not declared | none | reflection (`artifacts/accessories/AccessoriesSlots`, `RiteLinks.hasBook`) plus `AccessoriesRingRenderer` |
| geckolib | `software.bernie.geckolib` | optional, `[4.7,)` | 4.9 | bosses part (required by `Part.BOSSES`) |
| enhancedcelestials2core | `dev.corgitaco` | optional, `[0,)` | 2.0.3 | reflection (`celestials/EcReflect`) |
| openpartiesandclaims | (reflection only) | optional, `[0,)` | none | `artifacts/ward/ClaimGuard.java:67`, species `opac_link_enabled` |
| ascension | none | not declared | 1.0 | `isLoaded("ascension")`, `mod_loaded` in evolution rites |
| mysticism | none | not declared | 2.2 | `mod_loaded` in `evolve_butcher` |
| stextras | none | not declared | 2.1 | `mod_loaded` in `evolve_imitator` |
| greatsage | none | not declared | none | `mod_loaded` in `evolve_raphael`, `isLoaded("greatsage")` in a gametest |
| tensurahorizons | none | not declared | 0.31 | `LinkedMods` warning only |
| tensura_kumodesu | none | not declared | 2.0.3 | `LinkedMods` warning only |
| infinity | none | not declared | none | `parts/hud/client/wheel/infinity/InfinityCompat` (reads classes; setting `infinity_compat_enabled`) |
| accessories_compat_layer | none | not declared | none | `LinkedMods.warnCrashPair` (known crash with Curios) |
| foxablazeultimate | none | not declared | none | reflection probe `parts/evolutionrites/probe/FoxAblazeProbe.java:21,24` (`com.foxablazeultimate.world.FoxAblazeGameRules`) |

Task 2/3's scan tables need the first ten rows plus `ascension`, `mysticism`, `stextras`, `greatsage`, `infinity`, `foxablazeultimate`. `infinity` is also met as a skill namespace in the Tensura wheel (`core/wheel/PowerSource.java:11`, `StoneRules.java:25`, `hud/wheel/TensuraUse.java:45`, `TensuraProvider.java:157`), which are strings and sit behind the Tensura gate.

## Parts and what they need

| Part | Config key | requiredMods | anyOf | requiredParts | Init class |
|---|---|---|---|---|---|
| ENCHANTED_TENSURA | enchantedTensura | enchanted, tensura | | | `parts/enchantedtensura/EnchantedTensuraPart` |
| VAMPIRISM_ENCHANTED | vampirismEnchanted | vampirism, enchanted | | | `parts/vampirismenchanted/VampirismEnchantedPart` |
| VAMPIRISM_TENSURA | vampirismTensura | vampirism, tensura | | | `parts/vampirismtensura/VampirismTensuraPart` |
| SPECIES | species | vampirism, enchanted | | | `parts/species/SpeciesPart` |
| SPECIES_TENSURA | speciesTensura | vampirism, enchanted, tensura | | SPECIES | `parts/speciestensura/SpeciesTensuraPart` |
| ARTIFACTS | artifacts | vampirism | | | `parts/artifacts/ArtifactsPart` (see offenders: its rites need Enchanted) |
| SUPERNATURAL | supernatural | none | vampirism, tensura, werewolves | | `parts/supernatural/SupernaturalPart` |
| SUPERNATURAL_TENSURA | supernaturalTensura | tensura | | SUPERNATURAL | `parts/supernaturaltensura/SupernaturalTensuraPart` |
| HUD | hud | none | vampirism, tensura | | `parts/hud/HudPart` |
| CELESTIALS | celestials | none | enhancedcelestials2core | | `parts/celestials/CelestialsPart` |
| BOSSES | bosses | vampirism, enchanted, geckolib | | SPECIES | `parts/bosses/BossesPart` |
| EVOLUTION_RITES | evolutionRites | vampirism, enchanted, tensura | | SPECIES | `parts/evolutionrites/EvolutionRitesPart` |

`parts/speciesrites/SpeciesRitesPart` is not in `Part` and nothing calls it: a dead stub (it only logs when Enchanted is loaded). Not a gating problem; note it for the cleanup.

How a part's failure is handled: `PartLoader.initAll` (PartLoader.java:47-55) catches `ReflectiveOperationException | LinkageError` and drops the whole part with one error log. A missing mod's class inside `init` therefore costs the part, not the game.

Conditions: `supernaturalbloodlines:part_enabled` is registered outside every part (SupernaturalBloodlines.java:47-49), so the data of a disabled part still decodes its conditions. `part_enabled` implies the part's `requiredMods` (docs/parts/enchanted_tensura.md:163).

## neoforge.mods.toml (Task 0 step 2)

`src/main/templates/META-INF/neoforge.mods.toml` has 11 dependency blocks: `neoforge` and `minecraft` are `type="required"`; the other nine (tensura, manascore_race, vampirism, werewolves, enchanted, openpartiesandclaims, enhancedcelestials2core, curios, geckolib) are all `type="optional"`. **No offender.** Every range has a floor and no cap (an out-of-range optional mod stops FML).

Not declared although used: accessories, modopedia, ascension, mysticism, stextras, greatsage, infinity (see table). Declaring them is not needed to load (an undeclared mod is just absent from `isLoaded`), but then nothing orders our load after them; they are reached only from code that runs after mod construction.

## Feature table by part

### ENCHANTED_TENSURA (enchanted + tensura)

| Feature | Mods | Code gate | Data gate | UI gate | Status |
|---|---|---|---|---|---|
| Spirit poppet, Condensed Magicule block (`enchantedtensura/PartItems`, `PartBlocks`) | enchanted, tensura | part | recipe/loot `cond` part | creative tab entry inside the part | OK |
| Rites purification, purification_holy_water, magicule_offering (factories `EnchantedTensuraPart.java:23-24`) | enchanted, tensura (+vampirism for holy water) | part | `part_enabled enchantedTensura`; holy water also `mod_loaded vampirism` | none | OK |
| Curses magicule_drain, skill_seal | enchanted, tensura | part | rites `part_enabled enchantedTensura` | none | OK in code; saved-data issue below |
| 13 Tensura altar blocks, 2 `entity_existence` entries (`data/tensura/...`) | enchanted, tensura | n/a | `cond` part | n/a | OK |
| Saved curses of our types | | | | | MEDIUM: dropped when the part is off and not restored (docs/parts/enchanted_tensura.md:162) |

### VAMPIRISM_ENCHANTED (vampirism + enchanted)

| Feature | Mods | Code gate | Data gate | UI gate | Status |
|---|---|---|---|---|---|
| `faction_rite` factory (`VampirismEnchantedPart.java:23`), rites cleansing_blood, silver_moon | vampirism, enchanted (+werewolves for silver_moon) | part; werewolf bits behind `isLoaded("werewolves")` (`VampirismEnchantedPart.java:28`, `FactionRiteFactory.java:126,163,195`) | `part_enabled vampirismEnchanted`; silver_moon also `mod_loaded werewolves` | none | OK |
| Items sun_poppet, silver_poppet (silver only with Werewolves, `PartItems.java:27`), block blood_stone | vampirism, enchanted (+werewolves) | part / `isLoaded` | `cond` part | creative tab inside the part | OK |
| Curses insanity, susceptibility; rite blood_offering | vampirism, enchanted | part | `part_enabled vampirismEnchanted` | Admin rows `vampirism_enchanted.*` come from the part's config | OK |
| Altar blocks `data/vampirism/enchanted/altar/block/*` and `data/werewolves/enchanted/altar/block/wolfsbane.json` | vampirism, enchanted (+werewolves) | n/a | `part_enabled vampirismEnchanted` (+ `mod_loaded werewolves` for wolfsbane) | n/a | OK |
| Hallucination payload (`core/network/HallucinationPayload`, sent by `InsanityCurse`) | | core registrar, handler loads client class lazily | | | OK |

### VAMPIRISM_TENSURA (vampirism + tensura)

| Feature | Mods | Code gate | Data gate | UI gate | Status |
|---|---|---|---|---|---|
| Holy damage bridge, race hooks, werewolf skill grants (`VampirismTensuraPart.java:44` gates the werewolf grants) | vampirism, tensura (+werewolves) | part; `isLoaded("werewolves")` | n/a | none | OK |
| Mixins `RaceUtilsSunMixin`, `VampirePlayerBiteMixin`, `VampireRaceSunMixin` | vampirism, tensura | `VampirismTensuraMixinPlugin` (required:false) | n/a | n/a | OK |
| `tensura/entity_existence/*` for Vampirism and Werewolves entities (18 files) | tensura (+vampirism, werewolves) | n/a | `part_enabled vampirismTensura`; werewolf ones also `mod_loaded werewolves` | n/a | OK |

### SPECIES (vampirism + enchanted)

| Feature | Mods | Code gate | Data gate | UI gate | Status |
|---|---|---|---|---|---|
| Items original/hybrid/doppelganger blood, augustine syringe, moonstone, sires blood, silver dagger, taser, rite pages, clan charter (`SpeciesRegistries`), white oak set (`item/WhiteOak`) | vampirism, enchanted | part | recipes/loot `part_enabled species` | creative tab inside the part | OK |
| 17 species-only rites plus the artifacts+species ones (factories `SpeciesPart.java:145-160`) | vampirism, enchanted (+werewolves for alpha_trial, werewolf_brother, lineage_*, hybrid_blood, doppelganger_blood, moon) | part; `AlphaTrialRiteFactory`/`WerewolfBrotherRiteFactory` registered only behind `isLoaded("werewolves")` (`SpeciesPart.java:155-158`) | `part_enabled species` (+`mod_loaded werewolves`) | none | OK |
| Species rites using `supernaturalbloodlines:faction_rite`: immortality, augustine, rite_of_the_five, rite_of_the_moon | vampirism, enchanted | codec registered by VAMPIRISM_ENCHANTED, not SPECIES | gated on `part_enabled species` only | none | **HIGH (config-off case)** `data/supernaturalbloodlines/enchanted/circle_magic/rite/{immortality,augustine,rite_of_the_five,rite_of_the_moon}.json`: with `species` on and `vampirismEnchanted` off, `circle_magic/rite` is a synced registry and an unknown type fails the whole registry load (docs/parts/enchanted_tensura.md:163). Fix: gate these four on `vampirismEnchanted` as well |
| Werewolf pack stack: AlphaRoar, pack index/leader/duel, NPC packs, eclipse, gene awakening, EyeSync, `/pack`, `/npcpack`, `/eclipse` (`SpeciesPart.java:223-260`) | werewolves | `isLoaded("werewolves")` | n/a | Admin `npc_*` actions gated (`AdminPage.java:420,453`); `PackKeybinds` only with Werewolves (`SpeciesPart.java:290`) | OK |
| Payloads Downed, DownedGiveUp, Roar, TrialWarn, TrialConfirm, RoarEffect (`SpeciesPart.java:261-289`) | vampirism, enchanted (+werewolves for roar/trial) | server handlers for Roar and TrialConfirm check `isLoaded("werewolves")` (`:271,:283`) | n/a | `.optional()` registrar | OK |
| Turning, ghoul, blood bottles, sireline, lines, clan/coven/brotherhood groups, Siphoning, hunters | vampirism, enchanted | part | `part_enabled species` | hub pages guarded by `isLoaded` in `HubClient`, `HubView`, `ProfilePage` | OK |
| Mixins `AltarRangeMixin`, `RiteCancelMixin`, `RiteCostMixin` | enchanted | `SpeciesMixinPlugin` (required:false) | n/a | n/a | OK |
| `LineageRiteFactory.awaken()` links `WerewolfFaction` at `parts/species/pack/LineageRiteFactory.java:87` | werewolves | caller `LineageRite.onStart` checks `isLoaded` at `:109`; `awaken` has no own check | | | LOW: add the check inside `awaken` |
| Admin rows `ward_use_claims`, `opac_link_enabled` | openpartiesandclaims (soft) | | | rows listed whenever the owning part's config is loaded | LOW: needs OPAC; see "Admin rows" |
| Loot modifier `old_rites_in_ancient_places` | | | `part_enabled species` | | OK |

### SPECIES_TENSURA (vampirism + enchanted + tensura)

| Feature | Mods | Code gate | Data gate | UI gate | Status |
|---|---|---|---|---|---|
| Race mapper, rank skills, species layer, apex races, undead treatment | vampirism, enchanted, tensura (+werewolves, ascension, mysticism) | part; `RaceMapper.java:45,47` behind `isLoaded("werewolves")`; ascension/mysticism by `isLoaded` | `data/tensura/tags/manascore_race/races/*` are `req:false` | none | OK |
| Mixins `RaceInstanceMixin`, `RaceUtilsMixin` | tensura | `SpeciesTensuraMixinPlugin` (required:false) | n/a | n/a | OK |
| `SpeciesTensuraSync` payload | tensura | part | n/a | `.optional()` | OK |
| ApexRaces without the part (`SupernaturalBloodlines.java:82-86`) | tensura | `isLoaded("tensura")` | n/a | n/a | OK (deliberate) |

### ARTIFACTS (vampirism only)

| Feature | Mods | Code gate | Data gate | UI gate | Status |
|---|---|---|---|---|---|
| Rite factories bind_item, coven_forge, requires_desiccated, ward, locator + `LocatorNotices` (`ArtifactsPart.java:48-53`) | **enchanted** | none; `Part.ARTIFACTS` requires only vampirism (`core/Part.java:17-18`) | rites live in the Enchanted-only folder `enchanted/circle_magic/rite` (folder gate) | n/a | **HIGH** `ArtifactsPart.java:48-53`: calls Enchanted's `RiteFactoryRegistry` with no `isLoaded("enchanted")`; `PartLoader.java:51` drops the whole part (rings, ward, compass, ash dagger, vervain) |
| The Cure item (`item/TheCureItem.java:57`, import `:18`) | vampirism, enchanted | none | n/a | in creative tab | **HIGH** calls `FactionRiteFactory.baseFaction`, whose class implements Enchanted's `RiteFactory` (`parts/vampirismenchanted/rite/FactionRiteFactory.java:16-17`); also links `parts/vampirismenchanted` while ARTIFACTS does not need VAMPIRISM_ENCHANTED |
| Sun ring, resurrection ring (`ArtifactItems`), moon ring (only with Werewolves, `ArtifactItems.java:87`), charges, desiccated, lodged dagger, ash dagger, cursed ash dagger, compass, hearing device, vervain, vervain seeds, vervain tea | vampirism (+werewolves for moon ring; enchanted for the rites that make them) | part; moon ring `isLoaded("werewolves")` | recipes `part_enabled artifacts`; loot `part_enabled artifacts` | creative tab (`ArtifactItems.java:148`) | see rows above and the kettle row |
| Mountain ash trees, ash line, dust (`MountainAsh`) | vampirism | part | biome modifier `mountain_ash_trees.json` gated (see Data) | tab | OK |
| Wolfsbane strains, wolf lichen, poison (`artifacts/werewolves/*`, 17 registrations) | werewolves | registered only behind `isLoaded("werewolves")` (`ArtifactsPart.java:72-77`) | loot modifiers `yellow_wolfsbane_seeds_in_villages`, `northern_blue_wolfsbane_seeds_in_ruins` and biome modifier `wolf_lichen.json` carry `mod_loaded werewolves` | tab entries registered inside the guarded block | OK (see loot-modifier lead in Data) |
| Kettle recipe `recipe/kettle/vervain_tea.json` | enchanted | n/a | type `enchanted:kettle`, condition only `part_enabled artifacts` | | **HIGH** data: without Enchanted the recipe fails to decode. Use `part_enabled vampirismEnchanted`, or add `mod_loaded enchanted` |
| Ward (door, claims, expel), `/ward` | vampirism (+openpartiesandclaims soft) | part; `ClaimGuard.java:67` `isLoaded("openpartiesandclaims")` | rites `part_enabled artifacts` | Admin rows `ward_*` from the part's config | OK |
| Ring slot access (Curios / Accessories) | curios or accessories | `ArtifactSlots.java:24,27,40,46` each behind `isLoaded`; `CuriosSlots` only reached behind `isLoaded("curios")` | `data/curios/tags`, `data/accessories/tags` (our items) and `data/supernaturalbloodlines/curios/entities/player.json` (Curios folder) | | OK |
| Ring renderers | curios, accessories | `ArtifactsPart.java:58-60` registers `RingRenderers::registerModels` only with Curios; `AccessoriesRingRenderer.registerModels` (`accessories/AccessoriesRingRenderer.java:58`) has **no caller** | | | MEDIUM rendering fault, not a crash: Accessories ring arm models are never baked (not only in an Accessories-only world) |
| Vampire Compass third mode `LocatorBridge`, `WardHub` source | species (soft, via shared hooks) | shared hooks | | | OK |

### SUPERNATURAL (no required mod; anyOf vampirism, tensura, werewolves)

| Feature | Mods | Code gate | Data gate | UI gate | Status |
|---|---|---|---|---|---|
| Ladder, skills, tasks, tweaks, hub, Admin page, requests, ward/group/clan views | none guaranteed | part | `data/supernaturalbloodlines/supernatural/{ladder,skill,tree,quest}` | hub pages | see rows below |
| Vampirism-typed task listeners (`Detectors.java:50`, `:86-102`), drink/kill/dying detectors | vampirism | `isLoaded("vampirism")` at `:50`, `:114`, `:140` | ladder tasks | none | OK |
| `UnlockModSkillPayload` -> `ModSkillService.unlock` (`net/LadderNet.java:66-71`, registered unconditionally at `SupernaturalPart.java:61`) | vampirism | **none**: `ModSkillService.java:52` (`Ghouls.isGhoul`, `shared/vampirism/Ghouls.java:19`), `:38-39`, `:56`, `:60` reach `VampirismRegistries`/`VampirismAPI` | n/a | the client button is gated (`SkillsPage.java:257-281`), so only a modified client reaches it | MEDIUM: early-return `no_vampirism` (lang key `modskill.refuse.no_vampirism` exists, `lang/en_us.json:455`) before `check()` |
| `VampirismSkillAccess.exists`, `.apply` (`shared/supernatural/VampirismSkillAccess.java:50-52`, `:59-82`) | vampirism | `has()` checks `isLoaded` at `:39`; `exists` and `apply` do not | | | LOW latent (callers `SkillEffects.java:109`, `StalePartModifiers.java:76` are guarded) |
| `VampirismTweaks` (sunlight, hostile mobs) | vampirism | `SupernaturalPart.java:63` | n/a | Admin rows (below) | OK in code |
| Skill `S-VAM-7` (`vampirism_skill`, `vampirism:less_sundamage`) | vampirism | `SkillSpec.mod()` returns `tensura` for the tensura kind and **null for the vampirism kind** (`core/supernatural/SkillSpec.java:77-79`: "the supernatural part itself needs Vampirism", which is wrong for a Tensura-only or Werewolves-only install) | skill JSON `skill/s-vam-7.json` has no mod | shown in the Vampire tree only when the race exists | LOW: `mod()` should return `vampirism` for the vampirism kind |
| Ladder tasks `level` with `faction: vampirism:*` (augustine, vampire, hunter, heretic, original) have no `mod` key | vampirism | task detectors need the Vampirism listeners | `data/.../ladder/*.json`; `LadderTable.java:150`, `SkillTable.java:135` accept a missing `mod` | a task that can never complete would show | LOW: add `"mod": "vampirism"`. Werewolf ladder tasks already carry `mod` |
| Skills `s-vam-5`, `s-hun-4`, `s-wit-5`, `s-wol-3` (`tensura_skill`) | tensura | `SkillSpec.mod()` returns `tensura` for them | | hidden without Tensura | OK (audit lead was wrong, see below) |
| Hub launchers Vampirism, Werewolves, Enchanted (`HubClient.java:104-119`) | vampirism / werewolves / enchanted + modopedia | `isLoaded` per launcher | n/a | gated | OK |
| Hub skills page, profile actions, `factionNamespace()`, `SettingsPage.applies` (`:39-46`) | per row | `isLoaded` | n/a | gated | OK |
| Rites button `HomePage.java:413-414` and every `RiteLinks.open` caller | enchanted + modopedia | `f.view.context().enchanted()` (= `isLoaded("enchanted")`, `HubView.java:31`); the button is disabled, not hidden, when `RiteLinks.hasBook()` is false | n/a | disabled with a tooltip | LOW: `HubClient.openEnchantedBook` (`:166-173`) throws `IllegalStateException` without Modopedia, but only reachable through the disabled state; Modopedia is undeclared |
| Mixin `RiteCompleteMixin` (calls `RiteSignal`) | enchanted | `SupernaturalMixinPlugin` (required:false) | n/a | n/a | OK; `RiteSignal` imports Enchanted (`task/RiteSignal.java:5-6`), called from the mixin and from `HubClient.java:113` behind `isLoaded("enchanted")` |
| Key binds `HubKeybinds` (two), `TweakClient` | none | `Dist.CLIENT` | n/a | always (the hub is always there) | OK |
| Dev screenshot hooks `DevShots` (`HubClient.java:62`, `DevShots.java:203-230`), `client/DyingShots.java:104` | vampirism | system-property flag only; `DevShots.java:203` checks `isLoaded` | n/a | n/a | LOW, dev only |
| GameTest registrations `SupernaturalPart.java:114-128` (Vampirism-importing tests) | vampirism, werewolves | not gated (only the Werewolves, Tensura and Enchanted tests are) | n/a | n/a | LOW: fires only on the GameTest server |

### SUPERNATURAL_TENSURA (tensura; requires SUPERNATURAL)

| Feature | Mods | Code gate | Data gate | UI gate | Status |
|---|---|---|---|---|---|
| Tensura skill grants, EP (`TensuraSkillEffects`), Primeval roar (`PrimevalRoarGrant`, links Vampirism) | tensura (+vampirism for the roar) | part; `PrimevalRoarGrant.register` only behind `isLoaded("vampirism")` (`SupernaturalTensuraPart.java:15-16`, werewolves at `:24`) | | | OK |

### HUD (no required mod; anyOf vampirism, tensura)

| Feature | Mods | Code gate | Data gate | UI gate | Status |
|---|---|---|---|---|---|
| Wheel catalogue: Ours always, Faction provider, Tensura provider (`HudPart.java:46-61`), `WheelGate` installs | vampirism / tensura | `isLoaded` | `data/supernaturalbloodlines/wheel/{overlaps,tensura_kinds}.json` are our own folder and name only strings | wheel actions hidden by `VampirismGate`/`TensuraGate`/`WheelGate` | OK |
| Bite service, Vampirism and werewolf bite, faction actions, loadout service (`BiteService.java:64,71,137`, `LoadoutService.java:92,121,143,161`, `ActionService.java:143`) | vampirism (+werewolves) | `isLoaded` | n/a | gated | OK |
| Tensura feed fills blood (`TensuraFeed`, `MobBloodInitializer`) | vampirism + tensura | `HudPart.java:63`, `SupernaturalBloodlines.java:53` | n/a | setting `blood_in_food_spot` gated (`SettingsPage.java:43`) | OK |
| HUD client: Tensura slots/input/flags (`HudClient.java:30`), Vampirism blood and actions (`HudClient.java:31`), sprint leap (`:37-38`, needs Vampirism + Werewolves), `HudStanding`, `HudModeState`, `ClientLoadout` statics | tensura / vampirism / werewolves | `isLoaded` | n/a | gated | OK |
| Sun-overlay handler `parts/hud/client/vampirism/VampireBlood.java:72-90` reads `ArtifactItems.SUN_RING.get()` (`:82`) | vampirism, artifacts part | the handler is Vampirism-gated but the item belongs to ARTIFACTS | n/a | every GUI frame while the sun overlay is drawn | HIGH (unverified, from the audit): `SUN_RING` (`ArtifactItems.java:84`) is unbound when ARTIFACTS is off or failed to load; NeoForge `DeferredHolder.get()` throws on an unbound holder. Fix: check the holder is bound (`isBound()`) or the part enabled |
| Wheel key binds (`HudKeys.java:28`), `HudNet` payloads | none | `Dist.CLIENT`; `HudNet` registrars | n/a | key binds always exist; `KeyCover.registerRestoreOnly` when HUD is off | OK |
| Mixins `AbilityStorageNextPresetMixin` (tensura), `VampireRaceFeedMixin` (tensura race) | tensura | `HudMixinPlugin` (required:false, `:14-16,47-55`) | n/a | n/a | OK |
| Admin rows `bite_reach` (`AdminEntries.java:68`), `wheel_unslotted_tensura` (`:71`), `mixins.next_preset_active` (`:74`), `mixins.tensura_feed_fills_blood` (`:75`) | vampirism / tensura / both | n/a | n/a | listed whenever the HUD config is loaded | MEDIUM (see "Admin rows") |
| Client setting `infinity_compat_enabled` (`shared/admin/PlayerSettings.java:30`, `HudClientConfig.java:50`) | infinity | `InfinityCompat` is quiet when Infinity is missing | n/a | always shown on the player Settings page | MEDIUM: add `case "infinity_compat_enabled" -> isLoaded("infinity")` to `SettingsPage.applies` |
| GameTest registrations (`HudPart.java:67-111`) | vampirism, tensura, werewolves | gated per test | n/a | n/a | OK |

### CELESTIALS (no required mod; anyOf enhancedcelestials2core)

| Feature | Mods | Code gate | Data gate | UI gate | Status |
|---|---|---|---|---|---|
| Enhanced Celestials link (`EcReflect`, adapter installed only when loaded, `CelestialsPart.java:49`) | enhancedcelestials2core | `isLoaded(EC_MOD)` + reflection with a failure counter | | | OK |
| Blood Moon bite (`BloodMoonBite`), Super Blue Moon | vampirism / werewolves | `CelestialsPart.java:73,76` | n/a | n/a | OK |
| Lunar eclipse event and 3 modifiers (`data/supernaturalbloodlines/enhancedcelestials2core/lunar/{event,event_modifier}/*`) | enhancedcelestials2core | n/a | folder gate only (Enhanced Celestials reads it); no `part_enabled celestials` | | LOW: with the part off and EC installed the event still loads. Add `part_enabled celestials` |
| Tag `enhancedcelestials2defaultlunarevents/tags/item/harvest_moon_crops.json` | enhancedcelestials2defaultlunarevents | n/a | `req:false` | | OK |
| Admin section `celestials` | | the part's config | | listed only with the part | OK |

### BOSSES (vampirism + enchanted + geckolib; requires SPECIES)

| Feature | Mods | Code gate | Data gate | UI gate | Status |
|---|---|---|---|---|---|
| Rite factories cloaking, linking, valet_pike, frequency (`BossesPart.java:40-47`) | enchanted | part | rites `part_enabled bosses` (+artifacts, species, `mod_loaded werewolves` for pike and frequency) | | OK |
| Entities (mikael, klaus, elijah, rebekah, kol, finn, deucalion, peter_hale, gevaudan_host, beast_of_gevaudan, gevaudan_spirit), director, bars, deals, `/boss` | vampirism, enchanted, geckolib (+werewolves for the four wolf-line bosses) | part; spawn gated `BossDirector.java:395`, `:911`; `MantleEvents.java:64` | | `BossBarClient` registered with the part | OK |
| Items mikaels_stake, klaus_blood, the_elixir, the_true_cure, grimoires, memory_claws, mantle_of_the_beast, valet_pike, sebastien_tricorn (`BossItems.java:28-61`) | vampirism, enchanted (+werewolves for the pike and the mantle) | part only | | `BossItems.java:72,75` put `valet_pike` and `mantle_of_the_beast` in the creative tab even without Werewolves | MEDIUM, new lead: a werewolf-only item shown with Werewolves absent (the mantle's wrap is "a shifted werewolf type may use"). Decide: register them behind `isLoaded("werewolves")` (as `MOON_RING` is, `ArtifactItems.java:87`) or leave them out of the tab |
| Hale house structure and worldgen (`HaleHouse`, `data/supernaturalbloodlines/worldgen/{structure,structure_set,template_pool}`) | | part registers the structure type | worldgen JSON has no `part_enabled bosses` (not re-read) | | not verified: confirm the structure JSON is condition-gated, since the structure type exists only with the part |
| Payloads BossBarInfo, BossHit, DealOffer, DealChoice (`BossesPart.java:62-76`) | | `.optional()` | | | OK |
| GameTest registrations (`BossesPart.java:88-108`: Deucalion, Peter, Beast tests use Werewolves) | werewolves | not gated | | | LOW |

### EVOLUTION_RITES (vampirism + enchanted + tensura; requires SPECIES)

| Feature | Mods | Code gate | Data gate | UI gate | Status |
|---|---|---|---|---|---|
| Rite factories evolution, mastery (`EvolutionRitesPart.java:35-36`), `/mastery`, `EvoGrant` | vampirism, enchanted, tensura | part | rites `part_enabled evolutionRites`; `mod_loaded` ascension (blood_sovereign, deus_sanguis, great_mage, king_of_curses), mysticism (butcher), stextras (imitator), greatsage (raphael) | | OK |
| GameTests | ascension, greatsage | `isLoaded` per test | | | OK |

### Core / shared / client

| Feature | Mods | Code gate | Data gate | UI gate | Status |
|---|---|---|---|---|---|
| Part loading, `part_enabled` condition, attachments, bloodline/supernatural sync payloads, `FinalDeath`, `RiteUnlockFallback`, `/debug` | none | n/a | | | OK |
| Vampirism blood values data pack `resourcepacks/vampirism_blood` (`SupernaturalBloodlines.java:60-64`) | vampirism | `isLoaded` | | | OK |
| `core/network/ModNetwork.java:42-60`: Hallucination, Glow, EyeColor, Eclipse payloads | (enchanted, werewolves) | registered for everyone; client handlers load their class on arrival only; senders are guarded (`EyeSync.register` sits in the Werewolves block `SpeciesPart.java:242`; `InsanityCurse` is in VAMPIRISM_ENCHANTED) | | | OK |
| `client/EyeColorClient.java:4` imports Werewolves, `:87-88` | werewolves | `WerewolvesForm` inner class, called only behind `isLoaded` (`:60`) | | | OK (imports are in the inner class; confirm in Task 2) |
| `client/DyingShots.java:104` | vampirism | dev flag only | | | LOW |
| `shared/vampirism/Ghouls`, `shared/supernatural/PlayerRaces` (`:18` guarded), `VampirismSkillAccess` (see above), `shared/werewolves/{ForcedShift,MoonControl}` (callers register behind `isLoaded("werewolves")`), `shared/tensura/{PrimevalAlpha,RaceTags,SkillOwners}` (callers are tensura parts) | vampirism, werewolves, tensura | class linked only by guarded callers, except `Ghouls` called at `ModSkillService.java:52` | | | see ModSkillService |
| Mixin plugins (`PartMixinPlugin.java:34-44`, `HudMixinPlugin`, `SupernaturalMixinPlugin`, `SpeciesMixinPlugin`, `SpeciesTensuraMixinPlugin`, `VampirismTensuraMixinPlugin`, `DevShotsMixinPlugin`): six `*.mixins.json`, all `required:false` | | gated by part and mod | | | OK |
| `LinkedMods` (version warnings, Accessories compat layer x Curios crash-pair warning) | all | n/a | | | OK |

### Admin rows and player settings (UI gates)

`AdminRows.of` already drops a row whose config is not loaded (`shared/admin/AdminRows.java:21-31`: "a part that is off has none"). So rows of an off part are hidden; the offenders are rows whose **config is loaded** while the **mod their setting acts on is missing**, plus rows in `core` (always loaded).

| Row (`shared/admin/AdminEntries.java`) | Needs | Shown when | Status |
|---|---|---|---|
| `parts.<every Part>` (`:47-49`) | the part's mods | always (core file) | MEDIUM: toggle for a part that cannot load. Hide when its `requiredMods` are missing |
| `werewolves.full_form_level`, `werewolves.moon_bound_werewolves` (`:50-51`) | werewolves | always (core file) | MEDIUM |
| `vampire_feed_blood`, `tweak_sunlight_ignites_vampires`, `tweak_hostile_mobs_attack_vampires` (`:61,62,64`) | vampirism | SUPERNATURAL on (Tensura or Werewolves only) | MEDIUM |
| `tweak_skeletons_attack_werewolves` (`:65`) | werewolves | SUPERNATURAL on | MEDIUM |
| `bite_reach` (`:68`) | vampirism | HUD on | MEDIUM |
| `wheel_unslotted_tensura` (`:71`), `mixins.next_preset_active` (`:74`) | tensura | HUD on (Vampirism only) | MEDIUM |
| `mixins.tensura_feed_fills_blood` (`:75`) | vampirism + tensura | HUD on | MEDIUM |
| `ward_use_claims` (`:80`), `opac_link_enabled` (`:103`) | openpartiesandclaims | owning part on | MEDIUM |
| Section chips: `AdminPage.java:171` lists every `AdminEntries.SECTIONS` id, even for an off part | the part | always | LOW: the chip for an off part opens an empty list |
| Actions `npc_release` and the pack buttons (`AdminPage.java:420,453`) | werewolves | gated | OK |
| Player setting `infinity_compat_enabled` (`PlayerSettings.java:30`) | infinity | always | MEDIUM (see HUD) |

Pattern to copy: `SettingsPage.applies` (`parts/supernatural/client/hub/page/SettingsPage.java:39-46`).

## Data inventory (`src/main/resources/data`)

| Folder | Files | Reads it | Gate | Status |
|---|---|---|---|---|
| `supernaturalbloodlines/enchanted/circle_magic/rite` | 61 | Enchanted only (folder gate) | every rite has `part_enabled`; werewolf rites add `mod_loaded werewolves`; evolution rites add `mod_loaded` ascension, mysticism, stextras, greatsage | factory/part mismatch for four species rites (HIGH above); all other factory types are registered by the part that gates the rite (checked: the 30 factory types in the folder against the part that registers each) |
| `data/tensura/enchanted/altar/block`, `data/tensura/entity_existence` | 13 + 18 | Enchanted / Tensura | `part_enabled enchantedTensura` / `vampirismTensura` (+ `mod_loaded werewolves`) | OK |
| `data/vampirism/enchanted/altar/block`, `data/werewolves/enchanted/altar/block` | 2 + 2 | Enchanted | `part_enabled vampirismEnchanted` (+ `mod_loaded werewolves`) | OK |
| `supernaturalbloodlines/recipe` | 22 | vanilla | `part_enabled` per recipe | HIGH: `kettle/vervain_tea.json` (above); rest not re-read |
| `supernaturalbloodlines/loot_modifiers` + `neoforge/loot_modifiers/global_loot_modifiers.json` | 5 + 1 | NeoForge | each modifier conditioned (`part_enabled`, `mod_loaded`) | MEDIUM, unverified: the global list names all five ids, four of which are conditioned out on some installs (`yellow_wolfsbane_seeds_in_villages`, `northern_blue_wolfsbane_seeds_in_ruins`, `old_rites_in_ancient_places`, `curses_in_ancient_places`); confirm 1.21.1 does not log for a listed id that did not load |
| `supernaturalbloodlines/advancement` (`rites/known`, `rites/sealed`) | 96 | vanilla | 72 have no `part_enabled` | LOW: no `display`, no other-mod ids, criteria `minecraft:impossible`; they only add dead entries when a part is off. Re-decide in Task 3 |
| `supernaturalbloodlines/supernatural` (ladder 13, skill 47, tree 12, quest 1) | 73 | our loaders | `mods`/`parts` per rung, `mod`/`part` per task | LOW: vampirism tasks lack `mod`; `S-VAM-7` (above) |
| `supernaturalbloodlines/wheel` | 2 | our loader | strings only | OK |
| `supernaturalbloodlines/enhancedcelestials2core` | 4 | Enhanced Celestials | folder gate | LOW (above) |
| `supernaturalbloodlines/curios`, `data/curios/tags`, `data/accessories/tags` | 1 + 3 + 3 | Curios / Accessories | folder gate; tags hold our items | OK |
| `supernaturalbloodlines/tags` (entity_type, item, `manascore_race/races`, worldgen) and `data/{minecraft,c,tensura,enhancedcelestials2defaultlunarevents}/tags` | 15 + 20 + 1 + 2 + 1 | vanilla / ManasCore | `req:false` for every other-mod and our-own entry that may be absent | OK |
| `supernaturalbloodlines/damage_type` | 9 | vanilla | none | OK (our own types) |
| `supernaturalbloodlines/neoforge/biome_modifier` | 2 | NeoForge | `wolf_lichen`: `part_enabled artifacts` + `mod_loaded werewolves`; `mountain_ash_trees` not re-read | OK / not re-read |
| `supernaturalbloodlines/loot_table`, `worldgen`, `structure` | 20 + 8 + 3 | vanilla | tables are referenced by gated modifiers; worldgen has no condition (it decodes without foreign ids) | OK; structure see BOSSES |
| `assets/supernaturalbloodlines` | | client | no foreign mods' assets | OK |

## Saved data

| Field | Owner | Status |
|---|---|---|
| Magicule Drain, Skill Seal curses | ENCHANTED_TENSURA, stored in Enchanted's saved data | FIXED (6g): with Enchanted loaded and the part off, `DormantCurse` holds both ids and keeps the saved fields; without Enchanted its file is not loaded and stays as it was (docs/parts/enchanted_tensura.md) |
| Apex races held by a saved player when SPECIES_TENSURA is off | | OK: `ApexRaces.register()` (`SupernaturalBloodlines.java:82-86`) |
| Species attachments (sire, line, infection_sire, downed, pending_*, action_ready, last_call, npc_mark/bond, trial_mark, villager_discount, ...) on players and mobs | SPECIES | FIXED (6g): NeoForge dropped an unregistered attachment on load; `SpeciesRegistries.registerSaved` registers them with the part off |
| Species components on stacks (blood_seal, blood_label, old blood_source*, on Vampirism bottles too; rite_lore, charter_*, blood_source_name) | SPECIES | FIXED (6g): same `registerSaved`; the ones on our own items still go with the item when the part is off (unknown item ids are dropped) |
| Wolfsbane coating on any weapon | ARTIFACTS + Werewolves | FIXED (6g): `WolfsbaneStrains.registerSaved` whenever the strains are not registered |
| Artifacts components (bound_to, charges, compass_mode, locator_*) and `lodged_dagger` | ARTIFACTS | not fixable here: they sit only on our artifact items (or hold one), which are dropped as unknown items with the part off |
| Group types, rosters and other species/bosses/artifacts SavedData files | their part | OK: a part that is off never loads its SavedData, so the file stays as it was; group types are our own enum, not a registry |
| Ripper flag | | does not exist yet (B2) |

## Offenders, ranked

HIGH
1. `parts/artifacts/ArtifactsPart.java:48-53` Enchanted factories and `LocatorNotices` with no `isLoaded("enchanted")`; the whole artifacts part is dropped on a Vampirism-only install.
2. `parts/artifacts/item/TheCureItem.java:57` links `FactionRiteFactory` (an Enchanted `RiteFactory`) from a part that does not need Enchanted.
3. `data/supernaturalbloodlines/recipe/kettle/vervain_tea.json:2-3` `enchanted:kettle` under `part_enabled artifacts` only.
4. `data/supernaturalbloodlines/enchanted/circle_magic/rite/{immortality,augustine,rite_of_the_five,rite_of_the_moon}.json` `faction_rite` under `part_enabled species`; only VAMPIRISM_ENCHANTED registers the codec, and an unknown type fails the whole `circle_magic/rite` registry (config-off case).
5. (unverified) `parts/hud/client/vampirism/VampireBlood.java:82` `ArtifactItems.SUN_RING.get()` on an unbound holder.

MEDIUM
6. `parts/supernatural/skill/ModSkillService.java:52,56,60` (reached from `parts/supernatural/net/LadderNet.java:66-71`, `SupernaturalPart.java:61`): crafted packet, no Vampirism check.
7. `parts/artifacts/ArtifactsPart.java:58-60` / `accessories/AccessoriesRingRenderer.java:58`: Accessories ring models never baked (no caller).
8. `shared/admin/AdminEntries.java` rows listed in "Admin rows"; `shared/admin/PlayerSettings.java:30`.
9. `parts/bosses/BossItems.java:52-61,72,75` valet_pike and mantle_of_the_beast in the creative tab without Werewolves (new lead).
10. Saved curses (above; fixed in 6g), global loot modifier list (unverified).

LOW
11. `shared/supernatural/VampirismSkillAccess.java:50-52,59-82`; `core/supernatural/SkillSpec.java:77-79` (vampirism kind has no mod); vampirism ladder tasks without `mod`; `parts/species/pack/LineageRiteFactory.java:87`; dev hooks (`client/DyingShots.java:104`, `DevShots`, `HubClient.java:62`); GameTest registrations (`SupernaturalPart.java:114-128`, `BossesPart.java:95-97`, `SpeciesPart.java:302`); lunar eclipse data; advancements; Admin section chips; `HubClient.openEnchantedBook` without Modopedia; dead `SpeciesRitesPart`.

## Audit leads corrected

- `ModSkillService` lines: the unguarded reach is at `:52` (`Ghouls`, a Vampirism-API class) and `:56`, `:60`, and again `:38-39` in `unlock`; the audit cited `:51-56`.
- Skills `s-hun-4`, `s-wit-5`, `s-wol-3` need no change: they are `kinds: ["tensura"]`, and `SkillSpec.mod()` (`:77`) returns `tensura` for them, so `SkillTable.java:135` already hides them. Only `s-vam-7` (the vampirism kind) is exposed, through `SkillSpec.mod()` returning null for that kind. `s-vam-5` is a tensura skill too (the audit grouped it with the missing-`mod` ones).
- Werewolf ladder tasks already carry `"mod": "werewolves"`; the missing-`mod` tasks are the `vampirism:*` level tasks only.
- `AccessoriesRingRenderer.registerModels` has no caller at all, not only in an Accessories-only world.
- Admin rows: rows of a part that is off are already filtered (`AdminRows.java:21-31`), so the offenders are the core rows and rows whose mod is missing while the part is on, not every `parts.*`-style row of an off part.
- `VampireBlood.java:72-82`: the unbound read is at `:82`; `:72` is the method start.
- The `faction_rite` mismatch is worse than the audit's MEDIUM: an unknown factory type fails the whole synced `circle_magic/rite` registry (docs/parts/enchanted_tensura.md:163), so the world does not start in that config.
- `foxablazeultimate`: reached by the reflection probe `FoxAblazeProbe` in the evolution rites part (no `isLoaded` call, which is why an `isLoaded` grep misses it); added to the mod table.

## Boot matrix (Task 5, 2026-11-30)

`tools/gating-matrix.ps1` runs `./gradlew runGameTestServer` once per mod set from a reset `run/world`, and saves `latest.log`, the Gradle output and any crash report under `build/gating/<set>/` (git-ignored). `./gradlew test --tests '*LogCheckMatrixTest' --rerun -i` reads those logs with `LogCheck` and writes `problems.txt` per set. `LogCheck` applies the "part failed to initialise" and trigger rules (data parse errors, `NoClassDefFoundError`) to the whole log; our own WARN/ERROR lines (checked against an exact-message allow list) only before the GameTests start, because the tests provoke some on purpose (a failing test is reported by the test). Wall-clock is the whole Gradle run (JVM start, mod load, world, tests), measured on a warm Gradle daemon.

The exit code alone does not say whether the run worked. Observed: an FML dependency stop (`all`, `accessories`) exits 0, and so does a mod-loading exception thrown while firing `RegisterGameTestsEvent` (`tensura`, `enchanted,tensura`); a failed world/registry load (the Vampirism-without-Enchanted sets) exits 1, and so does a run whose GameTests fail. The script therefore writes `state=` into `result.txt`: `ran` (a `GAME TESTS COMPLETE` line), `boot-failed` (the server task started, no completion line), `build-failed` (Gradle never started the task), `timeout` (killed). `LogCheckMatrixTest` prints that state next to each count.

| Set (`-PkeepOnly=`) | Result | Seconds | GameTests (passed / failed) | LogCheck problems (top lines) | Parts started |
|---|---|---|---|---|---|
| all (no flag) | boot-failed | 8 | none ran | 0 (not ours) | none: FML stops first, see B1 |
| all, `-PnoAccessories` | ran | 50 | 2828 / 2 | 0 | enchanted_tensura, vampirism_enchanted, vampirism_tensura, species, species_tensura, artifacts, supernatural, supernatural_tensura, hud, bosses, evolution_rites |
| none | ran | 14 | 16 / 1 | 0 | none |
| vampirism | boot-failed | 13 | none ran | 3: `Part ARTIFACTS failed to initialise`; `NoClassDefFoundError: net/favouriteless/enchanted/api/circle_magic/RiteFactoryRegistry`; `Unbound values in registry ... worldgen/configured_feature: [supernaturalbloodlines:mountain_ash]` | artifacts (failed), supernatural, hud |
| vampirism,werewolves | boot-failed | 12 | none ran | 3, same, plus `wolf_lichen` unbound | artifacts (failed), supernatural, hud |
| tensura | boot-failed | 11 | none ran | 1: `NoClassDefFoundError: de/teamlapen/vampirism/api/entity/player/vampire/IDrinkBloodContext` (while firing `RegisterGameTestsEvent`) | supernatural, supernatural_tensura, hud |
| enchanted | ran | 13 | 16 / 1 | 0 | none |
| vampirism,enchanted | ran | 39 | 1896 / 2 | 0 | vampirism_enchanted, species, artifacts, supernatural, hud, bosses |
| vampirism,tensura | boot-failed | 14 | none ran | 3, same as `vampirism` | vampirism_tensura, artifacts (failed), supernatural, supernatural_tensura, hud |
| enchanted,tensura | boot-failed | 11 | none ran | 1, same as `tensura` | enchanted_tensura, supernatural, supernatural_tensura, hud |
| vampirism,enchanted,geckolib | ran | 34 | 1896 / 2 | 0 | same as vampirism,enchanted (geckolib is already pulled in by enchanted) |
| geckolib (extra) | ran | 12 | 16 / 1 | 0 | none |
| curios (extra) | ran | 12 | 16 / 1 | 0 | none |
| vampirism,curios (extra) | boot-failed | 12 | none ran | 3, same as `vampirism` | artifacts (failed), supernatural, hud |
| accessories (extra) | boot-failed | 8 | none ran | 0 (not ours) | none: FML stops first, see B1 |

Not run: nothing from the brief's list. The extra sets (geckolib, curios, vampirism+curios, accessories) were cheap, so they were run too. Every set is repeatable with `pwsh -NoProfile -Command "& ./tools/gating-matrix.ps1 -Sets '<set>'"` (an entry may carry Gradle flags after a bar, e.g. `'all|-PnoAccessories'`; with `-File`, a comma list is one set, so name several sets in one `-Command` call).

Probe, not part of the commit: `tensura` and `enchanted,tensura` never reach a test because `SupernaturalPart`'s `RegisterGameTestsEvent` listener (`SupernaturalPart.java:114-128`) throws a `NoClassDefFoundError` for a Vampirism class. To see what is behind that, the listener was temporarily changed to skip a test class that fails to link (reverted, `git status` clean). Then `tensura` ran 162 tests with 46 failures and `enchanted,tensura` ran 197 tests with 46 failures (`build/gating/*-probe/`, `-asis` holds the unmodified boot). Nearly all failures are `NoClassDefFoundError: de/teamlapen/vampirism/api/VampirismAPI` or `VReference` from tests in the SUPERNATURAL and HUD parts that need Vampirism but are registered whenever the part is on. Two failures are not of that kind (see B6 and B7).

### Findings

B1. **The default run does not boot in a fresh checkout.** `./gradlew runGameTestServer` with no flag (and `-PkeepOnly=accessories`) ends in `Mod accessories requires owo 0.12.15.0+1.21 or above; owo is not installed`, with exit code 0. `build.gradle:293` links Accessories (`curse.maven:accessories-938917:7583320`, `transitive = false`) into `localRuntime`, and nothing links owo; `run/mods` of the main checkout is empty too. `build.yml:28` runs exactly this command. Not a mod-gating fault of ours, but every "all mods" run needs `-PnoAccessories` until owo is linked (or Accessories dropped from the default set). Task 6: decide which.

B2. **ARTIFACTS is enabled on a Vampirism-only install and fails, and the world then does not load.** Offender 1 above, now seen at runtime: `Part ARTIFACTS failed to initialise` (`NoClassDefFoundError: net/favouriteless/enchanted/api/circle_magic/RiteFactoryRegistry`), the part's blocks are never registered, and `worldgen/configured_feature/mountain_ash.json` (and, with Werewolves, `wolf_lichen.json`) and `worldgen/placed_feature/mountain_ash.json` still decode, so `RegistryDataLoader` fails with `Unknown registry key ... supernaturalbloodlines:mountain_ash_log` / `mountain_ash_sapling` / `wolf_lichen` and `Unbound values in registry`. Hit by every set with Vampirism and without Enchanted (vampirism; vampirism,werewolves; vampirism,tensura; vampirism,curios). This is the HIGH of the offender list, and it is worse than "the part is dropped": the server cannot start. It also settles the Task 0 lead on `mountain_ash_trees.json`: data of the part is gated correctly (sets without Vampirism load), the break comes only from the part failing half way. Frozen already as `parts/artifacts/ArtifactsPart.java | enchanted` in `mod-refs-known.txt`; no new row. Offender 5 (`VampireBlood` / `SUN_RING`) could not be checked in these sets because the world never loads.

B3. **GameTest registration without a Vampirism gate stops a Tensura-only server.** `SupernaturalPart.java:114-128` registers test classes that link Vampirism types (`DetectorGameTests`, `BloodSkillGameTests`, `ModSkillGameTests`, found by the probe) whenever the part is on. On the GameTest server this kills mod loading (`Failed to start the minecraft server`) in `tensura` and `enchanted,tensura`; in a real game the event does not fire. The existing LOW lead, now a blocker for running the tensura sets. The source scan cannot express it (the listener names test classes, not Vampirism classes), so no known-list row.

B4. **`creativetabslistonlyloadeditems` (Task 4) is not part-aware.** It fails in every set where BOSSES is off (none, enchanted, geckolib, curios, and both tensura probes) with `valet_pike`/`mantle_of_the_beast is no longer listed without Werewolves: delete it from KNOWN_TAB_ITEMS`, because those items are only added by the bosses part (`PartOffVisibilityGameTests.java:80-81`). In the BOSSES-on sets without Werewolves (vampirism,enchanted[,geckolib]) it passes, which confirms offender 9 at runtime. Test fix for Task 6: check the "still listed" direction only when `Part.BOSSES` is enabled. The two known rows in `visible-known.txt` stay.

B5. **`onlyEveryFifthTickBuildsForAViewer` and `aCooldownChangeSendsExactlyOneUpdate` fail in every set with the HUD part and Vampirism that boots** (vampirism,enchanted; vampirism,enchanted,geckolib; all without Accessories): `tick 5 did not build` and `payloads after the cooldown began: 1`. `WheelSync.push` (`parts/hud/wheel/WheelSync.java:93-98`) returns early when the catalogue revision has not changed, so the build the tests expect every fifth tick does not happen. Looks like a plan-24 optimisation (the comment says "Task 3.4") that the tests were not updated for; not a gating problem and not compared against the base branch.

B6. **`offeringconsumesmagicules` fails only in `enchanted,tensura` (probe)**: `expected 1000 magicules left, have 2525.0`; it passes with every mod. An ENCHANTED_TENSURA test that depends on another mod being there, or on an ordering; not looked into further.

B7 (rechecked with the stricter `LogCheck`, which also matches the bare logger name `supernaturalbloodlines`, exact-message allow list, and applies the trigger and "part failed to initialise" rules to the whole log). **No `ERROR`/`WARN` of ours (either logger name), no data parse error and no `NoClassDefFoundError`/`ClassNotFoundException` anywhere in the log of any set that boots** (none, enchanted, geckolib, curios, vampirism,enchanted[,geckolib], all without Accessories): 0 problems each. During the GameTest phase the sets with Vampirism log 54 to 55 WARN/ERROR lines of ours (refused OP rows, forced failures and so on, provoked by the tests and not checked). Four of them use the bare logger name (all without Accessories only: `An evolution rite names the probe "no.such"`, `FoxAblaze's single-owner rule could not be read (com.foxablazeultimate.world.FoxAblazeGameRules)`, two `still holds Great Sage's Raphael`); the FoxAblaze one is a fail-closed warning of a mod that is not installed, so it is a real log line rather than test noise, and one warning of that kind is the intended behaviour. The part status lines match `Part.requiredMods()`/`anyOfMods()` in every set (checked by reading the `Part X: enabled/disabled (...)` lines).

Gap in what the matrix covers: only sets that boot get tests; nothing ran under `tensura`, `enchanted,tensura`, `vampirism`, `vampirism,werewolves`, `vampirism,tensura` or `vampirism,curios` as shipped. Rerun this table after Task 6.

## Not covered here (later tasks)

Mixin targets and runtime links beyond the plugin gates (Task 2), every JSON under `data/` read line by line against the mod table (Task 3), client/server packet pairing for a client without a mod (Task 4). The boot runs for `-PkeepOnly` are in the Boot matrix section above (Task 5).
