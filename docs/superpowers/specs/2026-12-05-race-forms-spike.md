# Race Forms: spike answers (Task 1)

Read-only: `javap -p -c` of the jars in `C:\Users\caiom\curseforge\minecraft\Instances\SupernaturalBloodlines\mods` and the patched NeoForge 21.1.265 sources; nothing was run and nothing was extracted into the repo. Jar versions: tensura 2.0.1.5, ManasCore 4.0.0.2 (race and skill in nested jars), tensura_kumodesu 2.0.3-1.21.1-HOTFIX2, ascension 3.1.0, mysticism 2.2.1, Tensura_Horizons 0.31, SlimeThroneExtras 2.1.4, Vampirism 1.10.13, Werewolves 2.0.3.4.

## S1 Render

- Tensura's client mixins (`io.github.manasmods.tensura.mixin.client`): `MixinLivingEntityRenderer` (pain overlay, Dinnerbone flip), `MixinEntityRenderDispatcher` (black flame, multipart hitboxes), `MixinPlayerRenderer` (Falsifier arm pose), `MixinItemInHandLayer` (Falsifier item, Ogre guillotine scale), `MixinAbstractClientPlayer` (FOV). None swaps the player model or reads the race. They act per rendered entity, so they are harmless on a creature copy.
- Invisibility of a spiritual player is the common `MixinEntity.isInvisible` (true for `IExistence.isSpiritualForm()`, for the presence-concealment attribute, and in the spiritual world) on the player entity. `PlayerRenderer.render` posts `RenderPlayerEvent.Pre` first (after `setModelProperties`), before `LivingEntityRenderer.render` reads `isBodyVisible`: an invisible player still fires the event. A hidden copy entity has its own `isInvisible` (false), so drawing it needs no override of Tensura's mixin. The draw rule is ours: draw the creature for a spirit-family player out of body although `isInvisible()` is true.
- Kumodesu: `PlayerRenderMixin` adds `TaratectLayer` in the `PlayerRenderer` constructor and hides parts for `small_lesser_taratect` and the legs of `arachne`; `PlayerLikeRendererMixin.kumodesu$hideParts` and `LivingEntityRendererMixin` (shadow, model offset). The taratect decision is `TaratectLayer.getRaceMap()`: a Java map of 17 `KumodesuRaces` (small_lesser_taratect, orthocadinaht, small_taratect, taratect, great_taratect, greater_taratect, arch_taratect, queen_taratect, small_poison_taratect, zoa_ele, ede_saine, zana_horowa, arachne, lesser_taratect, lesser_poison_taratect, poison_taratect, great_poison_taratect) to entity types. No tag, no data. Their mixins sit at the head of `render`, before the event line, so they run whether or not we cancel; for those 17 we do not cancel (`renders_itself`).
- Used by Tasks 10, 21, 22.

## S2 Possession

- The golem flag is on the race instance: `RaceAPI.getRaceFrom(p).getRace()` is `Optional<ManasRaceInstance>`; `instance.getTag().getBoolean("BoneGolem")`. `PossessionSkill.possess` sets it with `getOrCreateTag` + `markDirty`; `BoneGolemVariant.removeBoneGolemFromRace(Player, ManasRaceInstance)` clears it and is called directly by `DeathHandler` and `ResetScrollItem`: there is no event for a destroyed golem or a reset scroll.
- Spiritual form: `TensuraStorages.getExistenceFrom(LivingEntity).isSpiritualForm()` / `setSpiritualForm(boolean)`. The golem's material: `BoneGolemVariant.getVariantFromStats(Player)`.
- The only event is `TensuraEntityEvents.PossessionEvent.possess(LivingEntity, Entity)` (Architectury, `EventResult`), fired before the possession and able to veto it. So the possession route polls every 20 ticks and refreshes on clone and respawn.
- `LIMITED_SPIRITUAL_MAX_AURA` and `LIMITED_SPIRITUAL_MAX_MAGICULE` (`TensuraAttributes`) cap the maximum EP: read by `EnergyHelper.getMaxAura/getMaxMagicule/gainAura/gainMagicule`, set by `BoneGolemEntity.copyStatAndRace` and `EnergyHelper.applySpiritualEPLimit/removeSpiritualEPLimit`. We add no cap.
- Used by Task 10.

## S3 Addons

- Mod ids (race namespaces equal them): `tensura`, `ascension`, `mysticism`, `tensurahorizons`, `stextras`, `tensura_kumodesu`. Data files: `tensura`, `ascension`, `mysticism`, `tensurahorizons`, `stextras`, `tensura_kumodesu`, `ours`, `fallback` (the plan's `kumodesu.json` and `horizons.json` are renamed to match the mod ids; `neoforge:mod_loaded` takes the mod id).
- Tensura entity types usable as a creature copy (`tensura:` namespace): `slime`, `metal_slime`, `supermassive_slime`, `goblin`, `orc`, `orc_lord`, `orc_disaster`, `lizardman`, `direwolf`, `giant_ant`, `army_wasp`, `evil_centipede`, `hell_moth`, `hell_caterpillar`, `black_spider`, `knight_spider`, `ifrit`, `sylphide`, `undine`, `beast_gnome`, `war_gnome`, `lesser_daemon`, `greater_daemon`, `arch_daemon`, `bone_golem`, `skeleton` and `zombie` (humanoid), `dwarf`, `tempest_serpent`, `salamander`, `basilisk`, `charybdis`, `feathered_serpent`, `elemental_colossus`. There is no plain `gnome`: the gnome family uses `beast_gnome`. Mysticism, Horizons, ascension and stextras register no creature mobs used here.
- SCALE values of ascension and Horizons races are not needed: Shrink reads the player's live `Attributes.SCALE` (see S7), so no table of values is kept.
- Used by Tasks 5, 20, 23.

## S4 NeoForge 21.1.265

- `AttachmentType.Builder`: `sync(StreamCodec<? super RegistryFriendlyByteBuf, T>)` sends to everyone who receives the holder and, for a `ServerPlayer`, also to the player (`AttachmentSync.syncEntityUpdate` adds it, "players do not track themselves"); `sync(BiPredicate<IAttachmentHolder, ServerPlayer>, StreamCodec)` is the conditional form; `sync(AttachmentSyncHandler)` the raw one. `copyOnDeath()` needs a serializer. A type with no `sync` is never sent.
- **`EntityEvent.Size` exists and is fired** from `Entity.refreshDimensions` (with the pose, old and new dimensions) and from the `Entity` constructor (standing pose, entity not built yet: guard with `isAddedToLevel`/`firstTick`). `setNewSize` replaces the dimensions and `Entity.eyeHeight` is read from the result afterwards. `LivingEntity.getDimensions(pose)` is `getDefaultDimensions(pose).scale(getScale())` (the sleeping pose is fixed). So a per-player hitbox and eye height need **no mixin** (Task 13).
- `RenderPlayerEvent.Pre(player, renderer, partialTick, poseStack, bufferSource, packedLight)` is cancellable; first-person hands (`renderRightHand`, `renderLeftHand`) do not fire it. `PlayerWakeUpEvent(player, wakeImmediately, updateLevel)` has `wakeImmediately()`. `ClientPlayerNetworkEvent.LoggingIn/LoggingOut/Clone` and `AddReloadListenerEvent` exist.
- Used by Tasks 7, 13, 19, 21.

## S5 Skills

- Ownership is read by id with ManasCore only: `SkillAPI.getSkillsFrom(p).getSkill(ResourceLocation)` is an `Optional<ManasSkillInstance>` (the repo's `EvoSkills.held` does it). Ids: `tensura:beast_transformation` and `tensura_kumodesu:humanification`. **No jar has a "Concealed Form" skill** (searched the language files of all six jars); the dragonoid family therefore takes the Second Shape rite, not a skill (spec table row changes, Tasks 5 and 9).
- `HumanificationSkill` extends Tensura's `Skill` (intrinsic) and only overrides `getSkillIcon`. A press does nothing. ManasCore fires `SkillEvents.ACTIVATE_SKILL` (`activateSkill(Changeable<ManasSkillInstance>, LivingEntity, int, int)`), `UNLOCK_SKILL` and `REMOVE_SKILL` (both before the change, `EventResult`): the press can be answered without a mixin by a listener that matches the skill id string, and a learn or a forget is seen by a refresh scheduled for the next tick. Task 11 needs no mixin and no allow line.
- Used by Tasks 9, 11.

## S6 Step aside

- Werewolves transformed: `VampirismAPI.factionPlayerHandler(p).getCurrentFactionPlayer().filter(f -> f instanceof IWerewolfPlayer w && w.getForm().isTransformed())`, as `EyeColorClient.WerewolvesForm` does on the client, in its own class behind `ModList.isLoaded("werewolves")`. Server side `de.teamlapen.werewolves.util.FormHelper.getForm(p).isTransformed()`.
- Vampirism Disguise: `IActionHandler.isActionActive(ResourceLocation)` on the faction player's action handler with `vampirism:disguise_vampire` (`EnchantedGarlic` already names that id). Vampirism's own overlay reads it for the local player; whether it is synced for other players is not known from bytecode, so the check is best effort and "unknown" counts as not disguised (we draw).
- Used by Task 22.

## S7 Bonuses

- A race's attribute modifiers are `ManasRace.getAttributeModifiers()`: `Map<Holder<Attribute>, AttributeTemplate(ResourceLocation id, double amount, Operation operation)>`; ManasCore applies them as permanent modifiers (`ManasRaceInstance.addAttributeModifiers`). Our `EvolutionBoost` and `PrimevalBoost` (ids `ep_boost`...) belong to the apex lines, which are `unchanged` and have no form; `RankSkills` grants skills, not attributes. So "the race bonus" is exactly these templates.
- Scaling the positive part: for every template with `amount > 0` on an attribute other than `Attributes.SCALE` (size is Shrink's, not a bonus), add a transient modifier of `-penalty * amount` with the same operation. Modifier ids are unique per attribute instance, so the id carries the operation: `supernaturalbloodlines:race_form_human_add`, `..._mult_base`, `..._mult_total`. For ADD_VALUE and ADD_MULTIPLIED_BASE the result is exactly 90 percent of the race's share; for ADD_MULTIPLIED_TOTAL it is the same on the sum of that operation (the product of several is approximate).
- Used by Task 12.

## S8 Human-like sites

Every existing site in our code is biology; the perception sites are Tensura's.

| Site | file:line | Mark | Reason |
|---|---|---|---|
| `SpeciesEligibility.isHumanLike` via `SpeciesContext` | `parts/species/SpeciesContext.java:30` | biology | taking a species |
| `SpeciesEligibility.HumanLikeCheck` seam, set by `TensuraHumanLikeCheck` | `parts/species/SpeciesEligibility.java:12`, `parts/speciestensura/SpeciesTensuraPart.java:47` | biology | the seam itself stays on the race |
| `TurningHandler.isHumanLikeBlood` | `parts/species/turning/TurningHandler.java:98,284` | biology | whose blood a bite takes (turning) |
| `HumanLikeBlood` readers | `parts/hud/bite/BiteService.java:149`, `parts/supernatural/skill/BloodEffects.java:57`, `parts/supernatural/task/Detectors.java:126` | biology | blood is the body's |
| `RipperFeed` | `parts/species/ripper/RipperFeed.java:167` | biology | feeding kind |
| `DoppelgangerBloodRiteFactory` | `parts/speciesrites/rite/DoppelgangerBloodRiteFactory.java:68` | biology | blood |
| `PotentialChooser` | `parts/species/hunter/PotentialChooser.java:87` | biology | who may be chosen as a hunter potential (a species) |
| `Groups.brotherFacts`, `Groups.facts` (`humanLike`) | `parts/species/group/Groups.java:48,61` | biology | a membership is saved state; a switch of form must not orphan members |
| `BrotherhoodFit`, `GroupTypes`, `GroupKinds`, `BloodlineRules` (`c.humanLike()`) | `core/group/brotherhood/BrotherhoodFit.java:15`, `core/group/GroupTypes.java:33`, `core/group/GroupKinds.java:32`, `core/bloodline/BloodlineRules.java:267,428,446,463` | biology | pure rules fed by the sites above |
| `Detectors` villager victim | `parts/supernatural/task/Detectors.java:149` | n/a | the victim is a villager, not a player |
| Falmuth Knight targeting | Tensura `FalmuthKnightEntity.shouldTarget` (max EP, spiritual tag, MAJIN alignment, `TensuraRaceTags.HUMAN_LIKE` through `ManasRaceInstance.is`) | **perception** | a human NPC decides who is a monster by looking at them |
| Hinata Sakaguchi targeting | Tensura `HinataSakaguchiEntity` (`TensuraRaceTags.HUMAN_LIKE`) | **perception** | same |
| Villager trading | vanilla `Villager` and Tensura's `TensuraMerchantEntity` read no race | none | nothing gates it today, so there is nothing to route |
| Hunter sense | `parts/species/hunter/HunterInstinct.senses` (prey by `MarkTracker.isPrey`) | none | prey is a supernatural species, never a Tensura race |
| Vampirism's hunters and villagers | read the Vampirism faction | none | never the Tensura race |

Used by Tasks 15, 16: the perception work is a `LivingChangeTargetEvent` listener for Tensura's human NPCs that drops a player whose form looks human; the `LooksHuman` seam stays so any later site routes through one predicate; the two plan tests for villagers and hunter sense are replaced by `villagerTradeIsNotRaceGated` and `hunterSenseReadsNoRace` assertions of the current behaviour.

## S9 Rites

- `MagiculeOfferingRiteFactory` takes the cost with `TensuraStorages.getExistenceFrom(caster)`: `getMagicule()` must cover it, then `setMagicule(getMagicule() - cost)` and `markDirty()`; a short caster gets `RiteTell.refuse(player, key)` and `cancel()`, and Enchanted returns the ingredients. So "EP" for the form rites is magicule, taken on success only.
- `RiteUnlockTable.OPEN` rites are not gated: `RiteUnlocks.isKnown` returns true for them and `present` and `RiteKinds` (which only derives kinds for the gated rites) never filter them, for a Tensura-only player as for anyone.
- `DataConditionsTest.factoryParts()` reads `RiteFactoryRegistry.get().register(X.ID, ...)` call sites in part packages with a regex, and `riteOffenders()` requires the rite's `part_enabled` conditions to include the registering part; `partsNamed` collects every `part_enabled` in the list, so a second one (`raceForms`) is accepted. `FormRiteFactory` must be registered with exactly `RiteFactoryRegistry.get().register(FormRiteFactory.ID, ...)`.
- Root-package GameTests (`SpiritSavedGameTests`) are `@GameTestHolder(SupernaturalBloodlines.MODID)` + `@PrefixGameTestTemplate(false)` classes with `@GameTest(template = "empty")` methods; NeoForge discovers them, there is no registration. They use `TestPlayers.create(helper)`; a save and load is `saveWithoutId(nbt)` then `load(nbt)` on a second player, death is `restoreFrom(old, false)`.
- Used by Tasks 7, 17.

## S10 Groups

- A pack member is "a werewolf" in exactly two places, both in `parts/species/group/Groups.java`: line 47 (`brotherFacts`) and line 59 (`facts`), each `VampirismSupernatural.isWerewolf(p) || state.wolf().lineage() != Lineage.NONE`. Plan 20e is already merged in this base (386b4ce9 is an ancestor of c658a818), so the hook is built against this file with no rebase risk: one private `werewolfFact(p)` replaces both lines and ORs in `PackKin.werewolfLike(p)`.
- Used by Task 16.
