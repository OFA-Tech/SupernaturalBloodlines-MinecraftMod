# Copied abilities (project 3 of 3): design

Branch `feature/copied-abilities` from `feature/repo-cleanup` @ e93f57ba (Race Forms and Mimicry are merged there). Rules reserved: **R438-R445** in `docs/superpowers/specs/SPECIES-RULES.md` (R437 is Mimicry's last). Follows `required-mods-rule.md`; the three gating known lists stay empty. The owner asked for full auto and no questions: every open call below is the lead's pick, recorded with its reason ("lead's pick").

Ideas only, no code, no dependency: iChun's Morph (LGPL: per-mob trait and ability data in JSON; traits such as fall negate, fire immunity, water breathing, step height, sunburn, water sensitivity; abilities such as flight flap, effect attack) and Wimer's Tensura Plunder (ARR: each mimicked form gets an ability on a key, instant or hold; Great Sage analysis copies resistance skills from targets; a chance to gain a skill from what was eaten). Everything here is built on our own code.

## 1. Spike answers (read-only: `javap` of Tensura 2.0.1.5 and ManasCore 4.0.0.2 from the Gradle cache and `build/manascore-modules`, our own source; nothing run, nothing written to the mods folder)

- **S1 One action mechanism already exists.** `shared/hud/ExtraActions.Action` (`id`, `name`, `note`, `icon`, `available(Player)` on both sides, `trigger(ServerPlayer, target)` on the server, `aimed()`, `targetReach()`, `cooldownTicks`, `cooldownLeft`) is what the Alpha Roar, Rip Heart, Neck Snap, Give Blood, Hybrid Leap and Bottle my blood use. `OursProvider` lists every available one on the wheel (as INSTANT or AIMED), `LoadoutService.offerDefaults` puts a newly available one in the first free Supernatural slot once, and frees the slot when it stops being available (`prune`), `ActionService.runExtra` does the rate and state checks (cannot act, available, cooldown start through `ExtraActions.cooldownStarted`). **No new key, no new wheel entry type.** An action is instant or aimed; the only held power is Bite, and there is no mode switch.
- **S2 Tensura's own projectiles are cheap to reuse.** `FireBoltProjectile(Level, LivingEntity)` (a `TensuraFlyingProjectile`, GeckoLib), `MonsterSpitProjectile(Level, LivingEntity)` (a vanilla `Projectile`) and `FlareCircleEntity(Level, LivingEntity)` have owner constructors; `shoot(x,y,z,speed,inaccuracy)` is vanilla. `WebBulletProjectile` is an arrow built around an ammo stack (not reused). `CoercionSkill` is a skill with its own press logic (not reused: it would need the player to own the skill; we apply our own effect).
- **S3 Costs.** `TensuraStorages.getExistenceFrom(player)` gives `IExistence` with `getMagicule`, `setMagicule`, `markDirty` (the rites already pay this way). The skill price route is `ManasSkill.createDefaultInstance` + `SkillStorage.learnSkill`; Tensura vetoes a learned skill when max magicule is too low unless the instance carries `NoMagiculeCost` (`SkillOwners.grant` writes the tags; it also stamps a "granted by us" mark that makes a source forget the skill later, which a copied skill must not carry).
- **S4 Skills of any creature are readable.** `SkillAPI.getSkillsFrom(LivingEntity)` returns a `SkillStorage` for any living entity (`getLearnedSkills`, `getSkill`, `learnSkill`). `io.github.manasmods.tensura.ability.skill.Skill.getType()` is `Skill$SkillType` with `RESISTANCE, INTRINSIC, COMMON, EXTRA, UNIQUE, ULTIMATE`. `IAnalysisSkill` state is the `ANALYSIS_LEVEL`/`ANALYSIS_DISTANCE` attributes Mimicry already reads (`Acquisition.analysisRange`, `Acquisition.lookedAt`).
- **S5 The form is already synced.** `MimicSaved.VIEW` (public) holds the held form's key. The client cannot read a data reload, so what the client needs (which abilities the player has now) travels in one small synced attachment of our own.
- **S6 Data loading.** `FamilyLoader` (a `SimpleJsonResourceReloadListener` that evaluates `neoforge:conditions` itself) is the pattern; `Part.requiredParts()` lets a part require parts.

## 2. Where it lives, and why (lead's pick)

**A new part `copiedAbilities`** (`Part.COPIED_ABILITIES`, config key `copiedAbilities`, class `parts/copiedabilities/CopiedAbilitiesPart`), `requiredMods = [tensura]`, `requiredParts = {MIMICRY, HUD}`.

- *Why not inside `mimicry`:* a server may want Mimicry's looks and not mob powers (powers are the balance-sensitive half), and a part switch is how this mod lets an owner say so. It has its own settings, saved data and matrix axis (`partsOff-copiedAbilities`).
- *Why it requires `mimicry`:* the abilities of a held form are read from the form Mimicry gives. Without Mimicry there is no form, so the part is off (the loader enforces it).
- *Why it requires `hud`:* abilities are reached on the existing Supernatural slots and the wheel (S1); without the HUD part there is no key to put them on, and "reuse the existing UI" is the owner's rule. `hud` needs Tensura or Vampirism, and we need Tensura, so it holds with Tensura alone.
- *Saved data* (two attachments) is registered by core (`shared/copied/CopiedSaved`, called from `AlwaysRegistered`) whether the part is on or off.

| Package | Holds |
|---|---|
| `core/copied/` | `AbilityDef`, `MobEntry`, `AbilityTable`, `Catalogue`, `CopiedView`, `CopiedState`, `AbilityRules`, `CopyRules`, `Heuristics`. Vanilla and Java types only. |
| `shared/copied/` | `CopiedSaved` (attachments). |
| `parts/copiedabilities/` | `CopiedAbilitiesPart`, `CopiedConfig`, `AbilityLoader`, `AbilityTables`, `CopiedService`, `Traits`, `CopiedActions`, `Kinds`, `SkillCopy`, `CopiedEvents`, `gametest/`. |

## 3. The table (lead's pick)

Data: `data/<ns>/copied_abilities/*.json`, read on every reload by `AbilityLoader` (conditions evaluated by the loader, like `FamilyLoader`; a file whose mod or part is off adds nothing). One file per mod: `vanilla.json`, `tensura.json` (condition `neoforge:mod_loaded tensura`), and further files for addons (`neoforge:mod_loaded <addon>`).

```json
{ "neoforge:conditions": [ ... ],
  "entries": { "minecraft:blaze": {
      "traits": ["fire_immune"],
      "abilities": [ {"kind": "fire_bolt", "cost": 400, "cooldown": 60, "power": 1.0} ] } } }
```

- A later file (path order) overrides an earlier one for the same entity type. A datapack can add or replace any entry, so addon mobs need no code.
- **Validation (pure, `AbilityTable.parse`):** unknown kinds and traits are dropped with a problem line; at most **2 abilities** and **4 traits** per type; `cost` clamped 0..1,000,000, `cooldown` 20..72,000 ticks, `power` 0..100; the same kind twice keeps the first; a type that is not a resource location is dropped.
- **Unknown mobs (lead's pick):** an entity type with no entry gets traits from three facts and no ability: fire-immune type -> `fire_immune`; type in the vanilla `aquatic` tag -> `water_breathing` + `swimmer`; type in `fall_damage_immune` -> `no_fall` (setting `heuristics`, default on). Reason: they are free, safe, and keep addon mobs from feeling empty; an active ability needs a hand-set cost and cooldown, so it comes only from a data entry.
- **Variants:** the table is keyed by entity type; a baby or a villager's profession has the type's entry.

## 4. The abilities (lead's pick: ten kinds and nine traits)

An ability is an **active action** on the existing Supernatural slot or the wheel. Each has a **kind** (the behaviour, in code) and a per-mob **cost** (magicules taken from the player's current magicule), **cooldown** and **power**. All server-authoritative.

| Kind | Kind of action | Effect (power) | Used by (examples) |
|---|---|---|---|
| `fire_bolt` | instant | Tensura's `FireBoltProjectile` along the look vector (S2), 6 x `power` damage | blaze, ghast, tensura:salamander, tensura:ifrit |
| `spit` | instant | Tensura's `MonsterSpitProjectile` | llama, trader llama, tensura:hell_caterpillar |
| `web_shot` | aimed | Slowness III on the creature in sight within 16 blocks for `power` seconds (6) | spider, tensura:black_spider |
| `venom_sting` | aimed | creature within reach 4: Poison II for `power` seconds (6) and 2 damage | cave spider, bee, spider, tensura:giant_ant |
| `acid_touch` | aimed | creature within reach 4: `power` magic damage (4) and 8 durability off each armor piece | tensura:slime |
| `coercion` | instant | every non-player, non-boss creature within 8 blocks: Weakness and Slowness for `power` seconds (6) and its target is dropped | tensura:direwolf, ravager |
| `flap` | instant | an upward and forward impulse of `power` (0.7), fall distance reset | bat, parrot, allay, bee, phantom, tensura:giant_bat |
| `leap` | instant | a forward and upward spring of `power` (1.0) | rabbit, frog, fox, spider, tensura:horned_rabbit |
| `blink` | instant | teleports along the look vector up to `power` blocks (16) to the last free two-block space | enderman |
| `flame_aura` | **toggle** | while on, each second: costs `cost`, sets fire and hurts non-player creatures within 3.5 blocks for `power` (2); ends when pressed again, out of magicules, the form ends, death or logout | blaze, tensura:ifrit |

**Hold and mode switch (lead's pick):** `ExtraActions` has no release and no mode (S1). A hold becomes a **toggle** (`flame_aura`, the Ifrit Flare Circle idea): a lost key release can never leave it running, and the server ends it on its own. A mode switch becomes **two separate abilities** of the same form (the 2-ability cap), each its own slot or wheel entry. Reason: reusing the slot and wheel was the owner's rule; a new key or mode mechanism would be a second UI to keep right.

**Passive traits (nine, free):** `fire_immune` (cancels fire and lava damage and stops burning), `water_breathing` (no drowning), `no_fall` (no fall damage), `swimmer` (+0.5 `water_movement_efficiency`), `step_up` (+0.4 `step_height`), `leaper` (+0.15 `jump_strength`), `swift` (+12% `movement_speed`), and two **drawbacks**: `sunburn` (burns in daylight in the open without a helmet, like undead) and `water_sensitive` (1 damage every second in water or rain, like an Enderman). Traits are applied only while the form is held and the setting `traits` is on. Tensura-adjacent identifiers do not appear in traits (all vanilla events and attributes).

**Climb, float, undead and intimidate traits of Morph are not done** (see section 11).

## 5. Using an ability (lead's pick)

- **Availability:** the player holds a Mimicry form (`MimicSaved.VIEW.form()`), the part and `abilities` are on, and the form's entry lists the kind. `CopiedService.refresh(player)` writes the list into the synced `copied_view` (kinds and traits) whenever the form changes (a listener seam in `MimicService.refresh`), on login, respawn, clone, dimension change and every 20 ticks. `Action.available(player)` reads `copied_view` on both sides, so the wheel and `LoadoutService` see an ability only while the form is held; `prune` frees the slot when the form ends and `offerDefaults` puts it back when the form returns (the existing "freed" and "placed" lines say so).
- **The rules (`AbilityRules.canUse`, in this order):** `OFF` (setting), `NO_FORM` (form not held or the kind is not in the entry), `COOLDOWN` (per kind, saved game-time deadline), `RATE` (no ability of the player in the last 5 ticks: a flood of packets for different kinds still costs the cooldown each), `NO_MAGICULE` (the cost, scaled by `cost_factor`, is more than the player's current magicule). A refusal is an action-bar line and costs nothing. On success: the magicules are taken, then the kind runs, then the cooldown starts (`cooldown` times `cooldown_factor`) and `ExtraActions.cooldownStarted` tells the slot. A kind that finds no target (aimed ones) refuses **before** taking anything.
- **Aimed abilities** use the target the HUD resolved, else the server's own look-ray (`Acquisition.lookedAt`), so a slot press works with no client targeting.
- **Cost, never free (lead's pick):** every ability costs magicules. A player with no `IExistence` storage (Tensura storage missing) cannot use abilities.
- **Mist and cooldown of Mimicry** are unchanged; ending the form ends a running toggle.

## 6. The race's true form (lead's pick: no abilities, hook left)

A race's true form (Race Forms) does **not** get its family's abilities in this project. Reasons: the form costs nothing and is the default state, so its powers would stack for free on top of the race's own Tensura skills, which is the "breaks balance without a cost" case the owner warned about; the family table covers 450 races and has no per-creature entry to size an ability from; Mimicry already has the cost (mist, cooldown, being absorbed and analysed). The seam is open: `CopiedService.grantsFor(player)` is the single place that decides which table entry a player has, so a later change adds the family there.

## 7. Skill copying (lead's pick)

Plunder's and Great Sage's idea, with our own limits. A player who owns **Predator or Gluttony** (the Mimicry gate) and has an analysis skill on (`Acquisition.analysisRange > 0`) may **learn one skill of a creature they analyse or eat**:

- *Trigger:* every 10 ticks the creature in the crosshair within analysis range; and a creature that dies of the mist while the analysis covers it.
- *Once per creature type and route:* the (type, route) pair is recorded in `copied_state.tried` (cap 2048). A creature type gets one roll when analysed and one when eaten. This stops farming one mob. A failed roll and a creature whose skills are all out of bounds record the pair; a creature with no skill at all, a refusal for money and a refusal of the gate do not. Tensura gives every creature a set of skills of its own (a cow holds the same ones as a zombie, found by the GameTests), so candidates exist on any mob and the chance, the price and the cap are what limit it.
- *Candidates:* the creature's learned skills whose Tensura `Skill.getType()` is **resistance or common** (always allowed), plus extra, unique, ultimate only if their setting is on (`copy_allow_extra`, `copy_allow_unique`, `copy_allow_ultimate`, **all off by default**); `INTRINSIC` (racial) never. Skills that are not Tensura `Skill` instances (an addon's own class) are not candidates. Skills the player owns are not candidates.
- *Roll:* `copy_chance` (0.10), one uniformly chosen candidate. *Cost:* `copy_cost` magicules (5,000) taken from the current magicule on success only; short of it, the roll is refused with a line and the pair is **not** recorded.
- *Cap:* `copy_max` (5) skills copied per player, ever (`copied_state.copied` counter); past it no roll is made.
- *How it is learned:* an instance with `NoMagiculeCost` and `NoSoulEnergyCost` (Tensura's own price is replaced by ours), **no** "granted by us" mark, so no source of ours ever forgets it. It is permanent like any learned skill. Message in the action bar names skill and creature.
- *Switch:* `copy_enabled` (default on). With the part off nothing rolls, and nothing already learned is touched.

## 8. Required mods, per feature

| Feature | Needs | Part | Guard |
|---|---|---|---|
| Pure rules, saved data | none | core, shared | `AlwaysRegistered` |
| Service, traits, actions, skill copy, loader | tensura | copiedAbilities (+ mimicry, hud) | the part (`requiredMods`, `requiredParts`) |
| Data files naming Tensura entities | tensura | data | `neoforge:mod_loaded tensura` in the file |
| Data files naming addon entities | that addon | data | `neoforge:mod_loaded <addon>` |
| Action icons and lang | none | assets | none |

## 9. Saved data and protocol

Core registers two attachments: `copied_view` (public, synced, saved only while non-empty, not kept through death: a respawned player is in their own shape) and `copied_state` (private, saved, kept through death: cooldown deadlines, tried creatures, copied count). With the part or Tensura off nothing reads them and the world keeps them (a GameTest pins each field). **No new channel.** The abilities travel on the existing HUD loadout, wheel and action payloads. The hub protocol goes **25 -> 26** (the new Admin rows change the snapshot), CHANGELOG line: update client and server together.

## 10. Settings (`supernaturalbloodlines-copied_abilities.toml`, Admin section "Copied abilities")

`enabled` (true), `abilities` (true), `traits` (true), `heuristics` (true), `cost_factor` (1.0, 0..100), `cooldown_factor` (1.0, 0.1..10), `copy_enabled` (true), `copy_chance` (0.10, 0..1), `copy_cost` (5000, 0..10,000,000), `copy_max` (5, 0..50), `copy_allow_extra` (false), `copy_allow_unique` (false), `copy_allow_ultimate` (false).

## 11. Not done (and why)

- Morph's `climb`, `float`, `undead` and `intimidate` traits and its flight toggle: climbing and floating need a movement mixin or creative-flight state that other flight skills also write; they are follow-ups.
- Abilities from a race's true form (section 6).
- Addon mob entries beyond a few cheap ones: the data format needs no code, so these are data-only follow-ups (the report lists the gaps).
- Tensura's own skills as mob abilities (Black Spider's Sticky Thread, Giant Ant's Acid etc. as the real skills): the player would need to own the skill; a copy of a skill is what section 7 is for.
- Client look of the ability icons: placeholder art (`tools/art/copied_ability_icons_placeholder.py`), listed for the owner's approval.

## 12. Verification

Pure rules: unit tests first. Server behaviour: GameTests (table loading and conditions, each kind's effect, cost and refusal paths, cooldown to the tick, rate gate, toggle start and end, each trait on and off, form change adds and removes abilities, slot offer and prune, skill copy routes, caps and switches, dormancy per field, the part-off set). `CI=true ./gradlew test --rerun-tasks` after every task; the full matrix at the end, stopped on the first failure and fixed against one set with `tools/ci-gametest.sh`; strict `LogCheckMatrixTest`; an addon registry run only if a data file names an addon entity. **Client rendering is not verified here (no client in the build):** the icons, the wheel and slot look of an ability, and the Tensura projectiles' visuals.
