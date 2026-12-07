# Parts

A part is an optional feature set. It is enabled when every mod it requires is installed and its config switch is on. The `@Mod` class logs one line per part at startup: `Part <NAME>: enabled`, `disabled (missing: …)`, `disabled (config)` or `disabled (requires …)`. Disabled parts' classes are never loaded.

| Part | Config key | Required mods | Needs | Checklist |
|---|---|---|---|---|
| `ENCHANTED_TENSURA` | `enchantedTensura` | enchanted, tensura | | [enchanted_tensura](parts/enchanted_tensura.md) |
| `VAMPIRISM_ENCHANTED` | `vampirismEnchanted` | vampirism, enchanted | | [vampirism_enchanted](parts/vampirism_enchanted.md) |
| `ENCHANTED_CURSES` | `enchantedCurses` | enchanted | | [enchanted_curses](parts/enchanted_curses.md) |
| `VAMPIRISM_TENSURA` | `vampirismTensura` | vampirism, tensura | | [vampirism_tensura](parts/vampirism_tensura.md) |
| `SPECIES` | `species` | vampirism | | [species](parts/species.md) |
| `SPECIES_RITES` | `speciesRites` | vampirism, enchanted | `SPECIES` | [species_rites](parts/species_rites.md) |
| `SPECIES_TENSURA` | `speciesTensura` | vampirism, enchanted, tensura | `SPECIES` | [species_tensura](parts/species_tensura.md) |
| `ARTIFACTS` | `artifacts` | vampirism (its rites also need enchanted, checked inside the part) | | [artifacts](parts/artifacts.md) |
| `SUPERNATURAL` | `supernatural` | any of vampirism, tensura, werewolves | | [supernatural](parts/supernatural.md) |
| `SUPERNATURAL_TENSURA` | `supernaturalTensura` | tensura | `SUPERNATURAL` | [supernatural_tensura](parts/supernatural_tensura.md) |
| `HUD` | `hud` | any of vampirism, tensura (Werewolves is an optional extra inside it) | | [hud](parts/hud.md) |
| `CELESTIALS` | `celestials` | any of enhancedcelestials2core (found at runtime, by reflection) | | [celestials](parts/celestials.md) |
| `BOSSES` | `bosses` | vampirism, enchanted, geckolib | `SPECIES`, `SPECIES_RITES` | [bosses](parts/bosses.md) |
| `EVOLUTION_RITES` | `evolutionRites` | vampirism, enchanted, tensura | `SPECIES`, `SPECIES_RITES` | [evolution_rites](parts/evolution_rites.md) |
| `RACE_MERGE` | `raceMerge` | tensura (each group also needs its own addons) | | [race_merge](parts/race_merge.md) |

An "any of" mod list loads the part when at least one of them is installed and guarantees none of them (`Part.anyOfMods`). Plan 22 split the Enchanted-only curses (`ENCHANTED_CURSES`) and the species rites (`SPECIES_RITES`) out of `VAMPIRISM_ENCHANTED` and `SPECIES`, so the species runtime (sirelines, hunters, turning, originals, packs, groups, the Ripper gene) runs with Vampirism alone. A part that needs the species rites classes lists `SPECIES_RITES` in `Part.requiredParts`.
The server and clients need the same part switches and the same linked mods.

## Part data rule

Data files load even when a part's code does not, and a registry whose entries use a part-registered codec fails to load as a whole if one entry names an unregistered type (for example Enchanted's synced `circle_magic/rite`: the world does not start). So **all data a part ships uses the load condition `supernaturalbloodlines:part_enabled`**:

```json
"neoforge:conditions": [ { "type": "supernaturalbloodlines:part_enabled", "part": "<configKey>" } ]
```

- `part` is the part's config key from the table above. The condition is true only when that part is enabled (its mods are installed, its switch is on, the parts it needs are on). An unknown key is false and logs one warning.
- It is registered by core (`PartEnabledCondition`, `EnabledParts`), always, so data of a disabled part still decodes its conditions.
- It implies the part's required mods, so do not add `mod_loaded` for those. Keep `mod_loaded` only for a mod the part does not require (an optional extra such as Werewolves).
- Tags merged into vanilla tags use `"required": false` entries instead (a required entry for a missing id drops the whole tag).
- `./gradlew runGameTestServer -PpartsOff=enchantedTensura,vampirismTensura` writes those switches as `false` into `run/config/supernaturalbloodlines-common.toml` for the run and restores the file afterwards. The core GameTest `partDataFollowsSwitch` checks that part data is present exactly when its part is enabled.

## Permanent attribute modifiers

A modifier added with `addPermanentModifier` is saved with the player, and when its part is later switched off nothing removes it. **Any part that adds permanent attribute modifiers must list their ids in `StalePartModifiers.OWNED` (core), under its `Part`.** On login, core removes the modifiers of every part that is not enabled, by id, from all vanilla attributes (so a new modifier on any attribute is covered). Species lists `supernaturalbloodlines:original` and `supernaturalbloodlines:hybrid`. Test: `disabledPartsLoseTheirSavedModifiers`.

Werewolves and Curios are optional extras inside parts; the pure rules in `core` never import them.

## The one allowed cross-part import: Tensura's hub look

`supernaturalTensura` **Needs `SUPERNATURAL`** (the table above), so `TensuraHubTheme`, `TensuraHubLayout` and the Tensura hub pages may import classes of `parts.supernatural.client.hub` and `.hub.page` (the hub screen, the page views `Stage*Page` and `Book*Page`, the almanac, the page helpers). It is the one exception to "a part imports only `core` and `shared`", and it is safe because the part is never loaded without `supernatural`: `PartLoader` disables it first. Moving those 13 classes into `shared/hub` would drag the whole hub screen with them for no gain; if a third part ever needs them, that is the time to move them.

## Debug commands

Permission level 2. For quick state changes in a test world:

- `/supernaturalbloodlines admin debug get <player>` prints the player's bloodline state.
- `/supernaturalbloodlines admin debug set <player> <species>` sets the species (name, any case).
- `/supernaturalbloodlines admin debug event <player> <event>` runs a `BloodlineEvent` through `BloodlineRules`. **The context is `BloodlineContext.defaults()`: faction NONE, human-like true, no Originals in the world, and `werewolvesLoaded` set from the installed mods (so hybrid types are refused without Werewolves).** Core can't see factions, so events that depend on a faction (for example the Rite of the Five, which needs a hunter) will be refused here. Faction actions in the result are listed but not performed.

Bad species or event names give a normal command error and change nothing.

## Run checks

- `./gradlew runGameTestServer -PnoLinkedMods` runs the GameTests without any linked mod.
- `./gradlew runClient -PnoLinkedMods` starts the game with no linked mod: the log must show every part as `disabled (missing: …)` and no ERROR from `supernaturalbloodlines`.
- `-PnoWerewolves` drops only Werewolves from the run classpath.
- `-PkeepOnly=<id>[,<id>...]` keeps only those linked mods (and the mods they need) on the run classpath, e.g. `./gradlew runGameTestServer -PkeepOnly=vampirism,enchanted`; `none` keeps nothing. `./gradlew -q linkedMods` prints what a run will have. `-PaddonJars`, `-PtensuraSlotsJar` and `-PecJars` add jars regardless of `keepOnly`. `tools/gating-matrix.ps1` runs a list of sets and saves the logs; see `docs/superpowers/specs/required-mods-rule.md` for the rule, the gating scans and the sets a plan runs.
- `-PpartsOff=<configKey>[,<configKey>]` runs `runGameTestServer` with those parts switched off in the config (restored afterwards).
- A part is done when the gating scans are green and its `keepOnly` sets boot clean (`docs/superpowers/plans/PLAN.md`, "Definition of done").
