# Part: copiedAbilities

Requires: `tensura` and the parts `mimicry` and `hud` (config key `copiedAbilities`, class `parts/copiedabilities/CopiedAbilitiesPart`). Plan: `docs/superpowers/plans/2026-12-05-copied-abilities.md`; design and spike answers: `docs/superpowers/specs/2026-12-05-copied-abilities-design.md`; rules R438-R445 in `docs/superpowers/specs/SPECIES-RULES.md`.

**Not verified in a client.** The build has no client. The ten placeholder icons, how an ability looks in a Supernatural slot or on the wheel, and the look of Tensura's fire bolt and spit projectiles have only been compiled and read. The rules, the table, the saved data, every ability's effect, the cost and cooldown path, the slot and wheel paths and skill copying are tested.

## What it does

A player who holds a Mimicry form (the part `mimicry`) gets what the creature's entry in the table gives: **passive traits** (nine) and up to **two active abilities** (ten kinds), on the Supernatural slots and the wheel like the Alpha Roar. Every ability costs magicules and has a cooldown. Separately, **analysing or eating a creature may teach one of its resistance or common skills** (Predator or Gluttony and an analysis skill needed). A race's true form gives nothing here.

## The abilities

| Kind | Action | Default cost / cooldown (ticks) / power | Examples |
|---|---|---|---|
| `fire_bolt` | instant, Tensura's `FireBoltProjectile` (6 x power damage) | 400 / 60 / 1 | blaze, ghast, tensura:salamander, tensura:ifrit |
| `spit` | instant, Tensura's `MonsterSpitProjectile` | 200 / 40 / 1 | llama, tensura:hell_caterpillar |
| `web_shot` | aimed, Slowness III for `power` s, range 16 | 250 / 100 / 6 | spider, tensura:black_spider |
| `venom_sting` | aimed, Poison II for `power` s and 2 damage, reach 4.5 | 200 / 60 / 6 | cave spider, bee, tensura:giant_ant |
| `acid_touch` | aimed, `power` magic damage, 8 durability off each armor piece | 300 / 80 / 4 | tensura:slime |
| `coercion` | instant, weakens and slows non-player non-boss creatures within 8 blocks, they lose their target | 800 / 200 / 6 | ravager, tensura:direwolf |
| `flap` | instant, up and forward, resets fall | 150 / 40 / 0.7 | bat, parrot, allay, phantom, tensura:giant_bat |
| `leap` | instant, forward spring | 100 / 60 / 1 | rabbit, frog, fox, spider, tensura:horned_rabbit |
| `blink` | instant, teleport along the gaze up to `power` blocks | 600 / 100 / 16 | enderman |
| `flame_aura` | **toggle**, each second costs `cost` and burns non-player creatures within 3.5 blocks for `power` | 100 / 200 / 2 | blaze, tensura:ifrit |

Traits: `fire_immune`, `water_breathing`, `no_fall`, `swimmer`, `step_up`, `leaper`, `swift`, and the drawbacks `sunburn` and `water_sensitive`.

## The table

`data/<ns>/copied_abilities/*.json`; shipped: `vanilla.json` (28 creatures) and `tensura.json` (18, with `neoforge:mod_loaded tensura` and `part_enabled copiedAbilities`). To add a creature of an addon, a datapack or the mod adds one file with the addon's `neoforge:mod_loaded` condition:

```json
{ "neoforge:conditions": [ {"type": "neoforge:mod_loaded", "modid": "some_addon"} ],
  "entries": { "some_addon:fire_imp": {
      "traits": ["fire_immune"],
      "abilities": [ {"kind": "fire_bolt", "cost": 300, "cooldown": 80, "power": 0.8}, {"kind": "leap"} ] } } }
```

`cost`, `cooldown` and `power` may be left out (the kind's defaults apply). A creature type with no entry gets only the traits its type states (fire immune, aquatic, fall damage immune), never an ability.

## Settings (`supernaturalbloodlines-copied_abilities.toml`, Admin section "Copied abilities")

`enabled`, `abilities`, `traits`, `heuristics` (all true); `cost_factor` 1.0 (0..100); `cooldown_factor` 1.0 (0.1..10); `copy_enabled` true; `copy_chance` 0.10; `copy_cost` 5000; `copy_max` 5; `copy_allow_extra`, `copy_allow_unique`, `copy_allow_ultimate` all false. See `docs/balance.md`.

## Packages

| Package | Holds |
|---|---|
| `core/copied/` | pure rules, no game classes: `AbilityDef`, `MobEntry`, `AbilityTable`, `Catalogue`, `CopiedView`, `CopiedState`, `AbilityRules`, `CopyRules`, `Heuristics`, `TraitRules` |
| `shared/copied/` | `CopiedSaved` (the two attachments, registered by core) |
| `parts/copiedabilities/` | `CopiedAbilitiesPart`, `CopiedConfig`, `AbilityLoader`, `AbilityTables`, `CopiedService`, `Traits`, `CopiedActions`, `Kinds`, `Targets`, `Toggles`, `Cost`, `SkillCopy`, `CopiedEvents`, `gametest/` |
| `parts/mimicry` | `MimicService.onChange` (a listener seam), `Acquisition.devouredBy` |

## Saved data

`copied_state` (private, kept through death) and `copied_view` (synced) are registered by core whether the part is on or off. With the part off nothing reads them; copied skills stay learned.

## Placeholder art

`tools/art/copied_ability_icons_placeholder.py` draws ten disc-and-symbol icons (`copied_<kind>.png`, four paths each). The owner approves real art from a contact sheet.

## Checklist

- [x] Table, parser and caps (R438)
- [x] Grants by the held form only; the race's true form decided: none (R439)
- [x] One rule path, cost, cooldown, rate gate (R440)
- [x] Ten kinds (R441)
- [x] Nine traits (R442)
- [x] Skill copying (R443)
- [x] Saved data dormant and back (R444)
- [x] Required mods, protocol, CI set (R445)
- [ ] The icons, the slot and wheel look and the projectiles' visuals checked in a client
- [ ] Follow-ups: Morph's climb, float, undead and intimidate traits; a family's abilities for a race's true form; addon creature entries
