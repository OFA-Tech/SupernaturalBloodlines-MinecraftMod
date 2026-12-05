# Mimicry (project 2 of 3): design

Branch `feature/mimicry` from `feature/repo-cleanup` @ 87811a57 (Race Forms is merged there). Rules reserved: **R430-R437** in `docs/superpowers/specs/SPECIES-RULES.md` (R429 is Race Forms' last; R430-R439 were free). Follows `required-mods-rule.md`; the three gating known lists stay empty. Every open call below is the lead's pick, recorded with its reason ("lead's pick"); the owner asked for full auto and no questions.

Project 3 (abilities of the copied creature) is out of scope. A Mimicry form gives **look, size, the "passes as" perception and a few purely physical traits**; no mob ability is put on a key.

Ideas only come from iChun's Morph (LGPL: acquired forms, a selection menu, a hidden copy drawn in the player's place, size and eye height, per-form traits) and Wimer's Tensura Plunder (ARR: mimic what Predator or Gluttony absorbed, a search bar in the form menu, variants such as a blacksmith villager, analysis by Great Sage). No code, no dependency. Lore (Tensura wiki): Mimicry is an Extra skill under Predator: transform into any analysed target and take on its traits; extra mass from black mist that absorbs damage, then a short cooldown once the mist is dissolved; apparent age and size can change; works on monsters, not only humans.

## 1. Spike answers (read-only: `javap` of tensura 2.0.1.5 from the Gradle cache and ManasCore 4.0.0.2; nothing run, nothing written to the mods folder)

- **S1 The stub.** `PredatorSkill.getModeId` is `predator.predation, predator.analysis, predator.stomach, predator.mimicry, predator.isolation` (modes 0-4). `onPressed` is a `tableswitch`; mode 3 calls `MenuHelper.sendComingSoonMessage` and nothing else. `GluttonySkill` modes are 0 predation, 1 stomach, **2 mimicry**, 3 isolation, 4 corrosion, 5 receive, 6 provide; mode 2 (and mode 6) call the same stub.
- **S2 Predator's "analysis" mode is not entity analysis.** Case 1 of `PredatorSkill.onPressed` calls `openRefiningMenu` (refine and analyse items). `PredatorSkill` does not implement `IAnalysisSkill`. Entity analysis in this Tensura is `IAnalysisSkill` (`getAnalysisLevel`, `getAnalysisRadius`), implemented by `GreatSageSkill`, `AnalystSkill`, `CreatorSkill`, `MathematicianSkill`, `AnalyticalAppraisalSkill`. `SkillHelper.refreshAnalysisAttributes` sets the player's `TensuraAttributes.ANALYSIS_LEVEL` and `ANALYSIS_DISTANCE` (through `AttributeHelper.addAnalysisAttributes`) for every `IAnalysisSkill` instance whose tag `Activated` is true, and Farsight and Dragon Eye use the same attributes. The HUD (`OverlayHandler`) reads the attributes. **Nothing in Tensura remembers which creature was analysed.** There is no Raphael skill in 2.0.1.5 (Great Sage evolves nowhere in this jar); an addon's Raphael would implement `IAnalysisSkill` and be covered by the attributes.
- **S3 Predation does not record what it ate.** `PredatorMistProjectile` (Gluttony's `GluttonyMistProjectile` extends it) damages with `TensuraDamageTypes.DEVOURED`, drains energy, and `devourTarget`/`devourRandomSkill`/`devourAllSkills` plunder skills (firing `TensuraSkillEvents.SkillPlunderEvent`). Nothing is stored per entity type. Our own record is needed.
- **S4 A press can be answered and cancelled without a mixin.** `SkillStorage.startHoldSkill` fires `SkillEvents.ACTIVATE_SKILL.activateSkill(Changeable<ManasSkillInstance>, owner, keyNumber, mode)` and returns without activating when the result `isFalse()`. The 4th argument is the mode index. So a listener that sees skill id `tensura:predator` with mode 3, or `tensura:gluttony` with mode 2, can do Mimicry's work and return `EventResult.interruptFalse()`, which keeps the Coming Soon line from being sent. (Race Forms already registers a listener on this event for Humanification.)
- **S5 Reused from Race Forms.** `BodyRender.setBody(UUID, ResourceLocation, CompoundTag)` already takes a variant tag; `FormLookSync` decides each tracked player's body every 10 ticks from the synced view; `BodyRenderEvents` cancels `RenderPlayerEvent.Pre` and draws the copy; `FormSizing` answers `EntityEvent.Size` from the synced view; `LooksHuman.install` is the one perception predicate (installed by `PassAsHumanEvents`); `FormNet`/`FormStatePayload`/`FormClientView` are the channel pattern; `AppearancePanel` is the hub route.
- **S6 Part dependencies exist** (`Part.requiredParts()`), so a part may require another.

## 2. Where it lives, and why (lead's pick)

**A new part `mimicry`** (`Part.MIMICRY`, config key `mimicry`, class `parts/mimicry/MimicryPart`), `requiredMods = [tensura]`, `requiredParts = {RACE_FORMS}`.

- *Why not inside `raceForms`:* Mimicry is a power that a server may want off while keeping race looks, and a part switch is how this mod lets an owner say so. It has its own settings, its own saved data and its own matrix axis (`partsOff-mimicry`), which keeps the dormancy rule testable on its own.
- *Why it requires `raceForms`:* the body renderer, the sizing listener, the perception predicate and the Appearance panel are Race Forms' services. Mimicry is a client of them, not a copy. With `raceForms` off, `mimicry` is off too (the loader enforces it).
- *Why Tensura only:* every hook is Tensura's (Predator, Gluttony, analysis attributes, the Devoured damage type). Vampirism and Enchanted are not involved.
- *Saved data* (three attachments) is registered by core (`shared/mimicry/MimicSaved`, called from `AlwaysRegistered`) whether the part is on or off.
- *The hub piece* lives in the supernatural part's client hub and reaches Mimicry only through seams in `shared/mimicry/` (vanilla types only), as the Race forms section does.

| Package | Holds |
|---|---|
| `core/mimicry/` | `MimicKey`, `MimicBook`, `MimicView`, `MimicState`, `MimicRules`, `MimicSearch`, `MimicTraits`, `MimicVariants`, `FormBox`. Vanilla types only; no game state. |
| `shared/mimicry/` | `MimicSaved` (attachments), `MimicStatePayload`, `MimicClientView` (client holder the hub reads). Vanilla types only. |
| `parts/mimicry/` | `MimicryPart`, `MimicryConfig`, `MimicService` (the server's judge), `Acquisition` (absorbed, analysed), `MistShield`, `PhysicalTraits`, `MimicPerception`, `PredatorKey`, `net/MimicNet`, `client/` (look sync, equipment, registration), `gametest/`. |

## 3. Acquisition (lead's pick)

A form is **mimicable** when the player has **absorbed** it and **analysed** it, in either order. Both sets are kept per player (`MimicBook`); the form list is their intersection.

- *Absorbed:* a living entity dies from damage of type `tensura:devoured` whose entity is the player (the mist is their projectile; both Predator's and Gluttony's mist use that type), and the player owns `tensura:predator` or `tensura:gluttony`. A kill by the mist is "absorbed with predation". (A mob that is eaten without dying is not recorded: Predator's items-only and block modes do not apply to creatures.)
- *Analysed:* the player owns Predator or Gluttony, their `ANALYSIS_LEVEL` attribute is at least 1 (some analysis skill is switched on: Great Sage, Analyst, Creator, Mathematician, Analytical Appraisal, an addon's Raphael, Farsight, Dragon Eye) and the creature is the one under the crosshair within their `ANALYSIS_DISTANCE`. Checked every 10 ticks on the server (one ray per analysing player). A creature that dies of the mist while its killer's analysis is on and within range counts as analysed too (you analysed it by eating it).
- *Which creatures:* a `LivingEntity` whose type is not in the entity type tag `supernaturalbloodlines:mimic_forbidden` (players, the Ender Dragon, the Wither; a data tag the owner can extend, entries of other mods are `required:false`). Predator's own refining "analysis" mode is not entity analysis (S2), so this is the one place the lore's "analysed" is given a mechanical meaning.
- *Variant tag:* a form is a type plus a variant string. Variants: `profession=<id>` for villagers and zombie villagers (a blacksmith villager is its own form; no profession or nitwit-less is the plain villager), and `baby=1` for anything that reports `isBaby()` (lore: apparent age). The variant becomes the NBT of the hidden copy (`VillagerData`, `IsBaby`, `Age`), so the copy looks like what was eaten.
- *Cap:* 256 mimicable forms and 512 entries per set (setting `max_forms`); a new creature past the cap is not recorded (one debug line). The list is the player's, saved, kept through death.
- Tensura-only play: nothing here needs Vampirism or Enchanted.

## 4. Using a form (lead's pick)

- **Hub:** the Appearance panel gets a **Mimicry** section (shown when the part is on and the player owns Predator or Gluttony): the current form, a search field (type to filter by name, Backspace deletes), a scrollable list of mimicable forms (name plus variant label), and **Assume** and **Return to my shape** buttons. The section sits under the Race form section and the panel opens for a player with either. The server judges every request; the client shows what the server last said.
- **The key:** Tensura's own Predator mode 3 press (Gluttony mode 2) is the in-combat toggle, hooked where the Coming Soon line was sent. Guards: the part is on, the entity is a server player, the skill id and mode match. Press while mimicking: return to own shape. Press while not: assume the **last** form used if it is still mimicable and the cooldown allows, else open the Appearance panel on the Mimicry section (a server-to-client open request). The press never consumes the skill's own cooldown or magicule. With the part off the listener is not registered and Tensura's own line shows as before.
- **Mist and cooldown (the lore):** assuming a form raises black mist: a **shield of `mist_shield` HP (default 10)** that soaks incoming damage before health (`LivingIncomingDamageEvent`; damage that bypasses invulnerability is not soaked). When the shield is used up the mist dissolves (the form stays: Rimuru kept Shizu's shape) and `mistEndedAt` is set; ending a form while the mist is still up dissolves it the same way. **A new form cannot be assumed until `cooldown_ticks` (default 400, 20 s) after the mist dissolved.** Returning to the own shape is never blocked. The first assume of a new player has no cooldown.
- **Drop rules:** death, a lost Predator and Gluttony, a form no longer in the list and the part going off all return the player to their own shape quietly (the saved book stays). Spiritual form is not special-cased.
- **Interplay with Race Forms:** the mimic look wins while a form is assumed (draw, hitbox, eye height, perception); the race form underneath is untouched and its bonuses and catches keep running. Pieces are not drawn over a body.

## 5. The look (lead's pick)

- **Body:** `FormLookSync` asks the synced `MimicView` first: a present form means `BodyRender.setBody(player, type, MimicVariants.tag(variant))`. The same service, the same cancel-and-draw event, the same `PoseMirror`. A type that cannot be built falls back to drawing the player (the service's own failure path).
- **Armor and hands:** a copy whose renderer is a `HumanoidMobRenderer` (zombie, skeleton, piglin, Tensura's humanoids) is given the player's armor and held items each frame, so the renderer draws them. Any other copy is drawn without armor, and the held item at a fixed spot (`HeldItemSpot` with a default spot that suits a medium mob). Armor still protects.
- **Size and eye height:** the form's own box from `EntityType.getDimensions()` (width, height, eye height), clamped to width 0.25-3.0, height 0.25-4.0, eye inside the box, baby forms at half size. It rides the same `EntityEvent.Size` path: `FormSizing.dimsFor` asks the mimic view first and returns the absolute box (the player's race scale does not apply to a copied body). The server computes it once and sends it in the `MimicView`.
- **Traits, purely physical:** from the box only, as transient attribute modifiers while the form is held (`PhysicalTraits`, setting `traits`, default on): a small form (height 0.9 or less) fits one-block gaps by its box and is light (`safe_fall_distance` +3); a heavy form (width 1.4 or more, or height 2.5 or more) has `knockback_resistance` +0.3. No ability, no key, no attack. Project 3 builds on this.

## 6. Passing as the form (lead's pick)

- `core/raceform/PassAsHuman.looksHuman(raceHumanLike, form, mimic)`: while a form is assumed the answer is the **form's**: true when its type is in the entity type tag `supernaturalbloodlines:mimic_human` (villagers, wandering traders, illagers, witches and Tensura's human NPCs; data, extendable), false otherwise. A human who mimics a goblin no longer looks human; a goblin who mimics a villager does. The `LooksHuman` seam is unchanged; `PassAsHumanEvents` installs the new answer. Biology (taking a species, being turned, blood, groups) still reads the race.
- A monster does not choose a mimic of its **own kind** as a target (`LivingChangeTargetEvent`, setting `kin_ignore`, default on), unless the player hurt it. This is the "passes as that monster" half of the rule and costs one event listener.

## 7. Required mods, per feature

| Feature | Needs | Part | Guard |
|---|---|---|---|
| Pure rules, saved data, payload types | none | core, shared | `AlwaysRegistered` |
| Acquisition, service, mist, traits, key hook, perception | tensura | mimicry | the part (`requiredMods`) |
| Body draw, equipment, held spot | tensura (client) | mimicry | the part's client registration |
| Appearance Mimicry section | tensura | supernatural client | seam `MimicClientView`; `VisibleGatingTest` |
| Tag data (`mimic_forbidden`, `mimic_human`) | none; other mods' entries `required:false` | data | `DataConditionsTest` |

## 8. Saved data and protocol

Attachments registered by core: `mimic_book` (private, saved, kept through death), `mimic_state` (private, saved, kept through death), `mimic_view` (public, synced to trackers, not kept through death: a respawned player is in their own shape). With the part or Tensura off nothing reads them and the world keeps them; a GameTest pins each field. One optional channel `mimicry` (protocol 1): state to the owner (forms list, current, shield, cooldown, reason, an "open the panel" flag), requests to the server (assume a form, return). **CHANGELOG:** new part, three attachments, a new optional channel, the hub protocol raised to 25 (new Admin rows); operators update client and server together.

## 9. Settings (`supernaturalbloodlines-mimicry.toml`, Admin section "Mimicry")

`enabled` (true), `cooldown_ticks` (400), `mist_shield` (10.0), `max_forms` (256), `traits` (true), `kin_ignore` (true).

## 10. Rules reserved (written in `SPECIES-RULES.md` by the docs task)

R430 acquisition; R431 forms, variants and the list; R432 assume, mist and cooldown; R433 look, size and traits; R434 passing as the form; R435 the Predator key and the Appearance section; R436 saved data, privacy and dormancy; R437 required mods, protocol and not-verified-in-a-client.

## 11. Verification

Pure rules: unit tests first. Server behaviour: GameTests (acquisition by devoured death, analysis, intersection, cap, assume and return, cooldown to the tick, mist soak and dissolve, traits, size, perception, kin, the key hook, dormancy per field, the part-off set). `CI=true ./gradlew test --rerun-tasks` after every task; the full matrix at the end, stopped on the first failure and fixed against one set with `tools/ci-gametest.sh`; strict `LogCheckMatrixTest`; the addon registry run only if race or family data changed (it does not). **Client rendering is not verified here (no client in the build):** the copy draw, the equipment mirror, the held spot, the panel layout and search field.

## 12. Not done (and why)

- Copied abilities: project 3.
- Mimicking another player: needs their skin and name tag; the type is forbidden.
- A per-form size slider ("change apparent size"): the lore's size change is the form's own box and baby variants; a free slider would let a player be smaller than any creature for free.
- Gluttony's other stub (mode 6, "provide"): not Mimicry.
