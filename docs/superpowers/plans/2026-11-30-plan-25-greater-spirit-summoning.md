# Plan 25: Rite of Elemental Communion (Greater Spirit Summoning)

**Date:** 2026-11-30
**Part:** `enchantedTensura` (`Part.ENCHANTED_TENSURA`, package `parts/enchantedtensura`; requires Enchanted AND Tensura, **not** Vampirism and not the species part)
**Status:** BUILT 2026-12-05 on `feature/plan-25-spirit-summoning` (not yet merged). The audit against today's code, with every conflict and its pick, is `.superpowers/sdd/2026-12-05-plan-25/audit.md`; the rules are R370-R377 in `SPECIES-RULES.md`. Where this text and the audit disagree, the audit and the code win (no hero egg item, no light or dark shard, six rite files, config in `EnchantedTensuraConfig`, contracts in `shared/spirit`).
**Owner decisions:** All 6 open questions answered with builder's recommended picks

---

## Lore Context

In Tensura canon, True Hero awakening has **two paths**:
1. **Blessed Path** (5% chance on reincarnation): Instantly receive all 6 spirits + Hero Egg
2. **Gathered Path** (current Tensura mod): Defeat each Greater Spirit boss individually in the world, collect their drops, then receive the Hero Egg

Our rite adds a **third path** via Enchanted circle magic: summon each Greater Spirit through a ritual using element-specific reagents, defeat it in a controlled arena encounter, and earn its Spirit Contract — providing an alternative to hunting them as world bosses.

Collecting all 6 contracts and combining them at an Enchanted altar forges the Hero Egg, granting True Hero awakening.

---

## The 6 Greater Spirits & Their Reagent Sets

| Spirit | Element | Boss Stats (Tensura) | Current Tensura Drops | Rite Reagents |
|--------|---------|---------------------|----------------------|---------------|
| **Ifrit** | Fire | 400 HP, 800 SP, 120–150k EP | HQ Magic Crystal + Elemental Essence + 1–3 Fire Shards | Blaze Rod ×3 + Fire Elemental Shard ×2 + Nether Wart Block ×1 + High Quality Magic Crystal ×1 |
| **Undine** | Water | 400 HP, 800 SP, 120–150k EP | HQ Magic Crystal + Elemental Essence + 1–3 Water Shards | Prismarine Crystals ×3 + Water Elemental Shard ×2 + Heart of the Sea ×1 + High Quality Magic Crystal ×1 |
| **Sylphide** | Wind | 400 HP, 800 SP, 120–150k EP | HQ Magic Crystal + Elemental Essence + 1–3 Wind Shards | Feather ×8 + Wind Elemental Shard ×2 + Phantom Membrane ×2 + High Quality Magic Crystal ×1 |
| **War Gnome** | Earth | 400 HP, 800 SP, 120–150k EP, 20 armor | HQ Magic Crystal + Elemental Essence + 1–3 Earth Shards | Iron Block ×2 + Earth Elemental Shard ×2 + Emerald ×4 + High Quality Magic Crystal ×1 |
| **Greater Light Spirit** | Light | 400 HP, 800 SP, 120–150k EP | (from Hinata fight) | Glowstone Block ×3 + Light Elemental Shard ×2 + Totem of Undying ×1 + High Quality Magic Crystal ×1 |
| **Greater Darkness Spirit** | Dark | 400 HP, 800 SP, 120–150k EP | (from Hinata fight) | Obsidian ×4 + Dark Elemental Shard ×2 + Ender Pearl ×3 + High Quality Magic Crystal ×1 |

**Universal anchor:** Every spirit requires 1× High Quality Magic Crystal (`tensura:high_quality_magic_crystal`), tying all summons to Tensura's existing economy.

---

## Rite Mechanics

### Rite Identity
- **Rite IDs:** `supernaturalbloodlines:rite_of_elemental_communion_<fire|water|wind|earth|light|dark>` (one file per spirit, one factory) and `rite_of_the_hero_egg`
- **Display name:** "Rite of Elemental Communion"
- **Book entry:** Sealed until caster is witch-like AND has read Finn's Notes (lore gate, consistent with other ultimate rites like Ascension's Blood Sovereign)
- **EP cost:** 50,000 per spirit (configurable via Admin row `spirit_communion_ep_cost`)

### Caster Requirements
- Must be witch-like (witch, heretic, siphoner, tribrid, or any race that fits coven type per plan 20e rules)
- Minimum 50,000 EP (configurable)
- Must have read Finn's Notes (unseals the book entry)

### Circle & Arena
- Standard 7-block radius chalk circle (Enchanted's existing circle validation)
- On activation, circle creates a **damage/teleport boundary** (not physical blocks) at configurable radius (default 16 blocks from centre)
- Spirit spawns inside the circle as a named boss entity with identical stats to Tensura's version
- Boundary prevents spirit from leaving; players can enter/exit freely
- Arena persists for configurable time limit (default 10 minutes / 12,000 ticks)

### Summoning Conditions (per spirit)
Each spirit must be summoned under specific environmental conditions:

| Spirit | Condition |
|--------|-----------|
| Ifrit | Daytime, clear sky (no rain/thunder) |
| Undine | Rain active OR player within 16 blocks of water source |
| Sylphide | Player Y > 100 OR thunderstorm active |
| War Gnome | Player Y < 40 (underground) |
| Light Spirit | Noon (time 6000 ± 500), clear sky, Overworld |
| Darkness Spirit | Midnight (time 18000 ± 500), new moon phase, Overworld |

Refusal messages explain the exact condition not met (consistent with plan 23 rite refusal improvements).

### Flow
1. Caster places reagents on circle centre + activates rite (sneak + use on centre block, consistent with blood rites consent pattern)
2. Server validates: caster is witch-like, has EP, correct time/conditions, reagents present, no active cooldown
3. Reagents consumed, cooldown starts (configurable, default 3 in-game days per spirit)
4. Spirit spawns as named boss entity inside circle; arena boundary activates
5. Chat announcement: "[Spirit Name] has been summoned! Defeat it within 10 minutes."
6. Player must defeat the spirit within the time limit
7. **On defeat:** Spirit drops standard Tensura loot + a **Spirit Contract Item**; arena dissolves; chat: "You have earned [Spirit Name]'s contract!"
8. **On timeout/failure:** Spirit despawns; arena dissolves; reagents already consumed; cooldown applies; chat: "The spirit faded. You may try again in 3 days."
9. Collecting all 6 contracts in inventory unlocks the altar forging recipe

### Cooldown
- Per-spirit cooldown: 3 in-game days (configurable via Admin row `spirit_communion_cooldown_days`)
- Tracked per-player per-spirit in player data attachment
- Survives logout/restart
- Admin can reset via `/supernatural reset_spirit_cooldown <player> <spirit>`

---

## New Items

### Spirit Contracts (6 items)
All registered by `shared/spirit/SpiritSaved` (always, so a world keeps them; they name no Tensura, Enchanted or Vampirism class):

| Item ID | Display Name | Tooltip |
|---------|-------------|---------|
| `supernaturalbloodlines:spirit_contract_fire` | Ifrit's Contract | "A pact with the Greater Fire Spirit. Burns faintly in your hand." |
| `supernaturalbloodlines:spirit_contract_water` | Undine's Contract | "A pact with the Greater Water Spirit. Cool to the touch." |
| `supernaturalbloodlines:spirit_contract_wind` | Sylphide's Contract | "A pact with the Greater Wind Spirit. Whispers when held." |
| `supernaturalbloodlines:spirit_contract_earth` | War Gnome's Contract | "A pact with the Greater Earth Spirit. Heavy as stone." |
| `supernaturalbloodlines:spirit_contract_light` | Light Spirit's Contract | "A pact with the Greater Light Spirit. Glows softly." |
| `supernaturalbloodlines:spirit_contract_dark` | Darkness Spirit's Contract | "A pact with the Greater Darkness Spirit. Absorbs nearby light." |

Each contract:
- Stack size: 1
- Rarity: EPIC
- Has a custom data component storing which spirit it represents
- Renders with element-coloured glow in inventory
- Shows in Hub Bloodline/Skills page under "Spirit Contracts" section

### Hero Egg Forging
- When player holds all 6 contracts in inventory, a new altar recipe becomes available
- Forging consumes all 6 contracts and produces 1× Tensura Hero Egg (`tensura:hero_egg`)
- Forging requires an Enchanted altar (existing infrastructure)
- Chat announcement on forge: "The six spirits unite! You have forged the Hero Egg."
- Granting the egg triggers Tensura's existing True Hero awakening logic

---

## Integration Points

### Tensura True Hero Check
- Extend Tensura's Hero Egg granting logic to also trigger when player receives the forged egg from our altar recipe
- Our forged egg is identical to Tensura's native `tensura:hero_egg` (same item ID, same NBT)
- No mixin needed: our altar recipe outputs the real Tensura item

### Hub Display
- Add "Spirit Contracts" section to Bloodline page (between "Your Profile" and "Next Step")
- Shows 6 contract slots in a 2×3 grid, filled/unfilled based on player's inventory + ender chest
- Each slot shows the contract icon (if owned) or a greyed silhouette (if not)
- Tooltip on owned contract: spirit name + element
- Tooltip on unowned contract: "Summon via Rite of Elemental Communion"
- When all 6 are owned, show golden border around the grid + text: "Ready to forge the Hero Egg at an altar"

### Enchanted Book Entry
- New sealed entry: "Rite of Elemental Communion"
- Unsealed when: caster is witch-like AND has read Finn's Notes (`finns_notes` lore ID)
- Entry contains: lore description, reagent list per spirit, summoning conditions, arena mechanics
- Generated from JSON data files (consistent with plan 52 rites book system)

### Admin Configuration
New config keys in `EnchantedTensuraConfig` (`supernaturalbloodlines-enchanted_tensura.toml`; the enchantedTensura part had no config):

| Key | Type | Default | Description |
|-----|------|---------|-------------|
| `spirit_communion_enabled` | boolean | true | Master toggle for the rite |
| `spirit_communion_ep_cost` | int | 50000 | EP cost per spirit summon |
| `spirit_communion_cooldown_days` | int | 3 | In-game days between attempts per spirit |
| `spirit_communion_arena_radius` | int | 16 | Blocks from centre for arena boundary |
| `spirit_communion_time_limit_ticks` | int | 12000 | Max ticks before spirit despawns (10 min) |
| `spirit_communion_ifrit_requires_clear_sky` | boolean | true | If false, Ifrit can be summoned in any weather |
| `spirit_communion_undine_requires_rain` | boolean | true | If false, Undine can be summoned anywhere near water |
| `spirit_communion_sylphide_requires_height` | boolean | true | If false, Sylphide can be summoned at any Y level |
| `spirit_communion_war_gnome_requires_underground` | boolean | true | If false, War Gnome can be summoned at any Y level |
| `spirit_communion_light_requires_noon` | boolean | true | If false, Light Spirit can be summoned at any time |
| `spirit_communion_dark_requires_midnight` | boolean | true | If false, Darkness Spirit can be summoned at any time |

Admin UI entries added to `AdminEntries.java` under section `"spiritCommunion"`.

---

## Owner Decisions (Locked)

1. **Reagent balance:** Keep as proposed; High Quality Magic Crystal as universal anchor ties all spirits to Tensura's existing economy ✅
2. **Light/Dark spirits:** Create custom entities using Tensura's existing spirit model with recoloured textures (white/gold for Light, purple/black for Dark); don't proxy other mobs ✅
3. **Contract combination:** Require combining all 6 contracts at an Enchanted altar into the Hero Egg (not auto-combine in inventory); feels more ritualistic and prevents accidental triggering ✅
4. **EP gate:** 50,000 EP per spirit is right; below True Demon Lord threshold (200k) but above mid-game ✅
5. **Arena barrier:** Damage/teleport boundary (not physical blocks); less visually intrusive and consistent with Enchanted circles ✅
6. **Prior kills:** Rite always works regardless of prior boss kills; farming contracts allowed for players who lost items or want extras ✅

---

## Build status (2026-12-05)

| Plan task | Status |
|---|---|
| 0 contract items | built (`shared/spirit`, no component; six items carry the spirit) |
| 1 lang | built |
| 2 rite data | built (six files and the forge) |
| 3 config and Admin | built (11 rows, section `enchantedTensura`) |
| 4 rite logic | built (`ElementalCommunionRiteFactory`, `SpiritCommunion`, `CommunionRules`) |
| 5 arena | built (`SpiritArena`) |
| 6 spirits | built (four Tensura, two ours) |
| 7 drop and cooldown | built |
| 8 altar forge | built as the Rite of the Hero Egg (a rite on an altar-powered circle; the egg is a player state) |
| 9 hub grid | built; not seen in a client |
| 10 book and lore gate | built (generated; lore `finn`) |
| 11-12 GameTests | built (`SpiritCommunionGameTests`, `SpiritSavedGameTests`; hub display states are not GameTest-able headless) |
| 13 screenshots | not done (no client) |
| 14 keepOnly boots | run; see the report |

## Build Phases

### Phase 25a: Spirit Contract Items & Data (Tasks 0–3)
- **Task 0:** Register 6 SpiritContractItem classes in SpeciesRegistries with custom data components
- **Task 1:** Add lang entries for all 6 contracts + tooltips + rite name + refusal messages
- **Task 2:** Create rite JSON data file (`rite_of_elemental_communion.json`) with reagent sets per spirit
- **Task 3:** Add Admin config keys + AdminEntries rows for all 10 settings

### Phase 25b: Rite Logic & Arena (Tasks 4–7)
- **Task 4:** Implement `ElementalCommunionRite` class extending our rite framework with per-spirit condition checks
- **Task 5:** Implement arena boundary (damage/teleport) via tick listener scoped to active summons
- **Task 6:** Implement spirit spawning (reuse Tensura's existing spirit entities for Ifrit/Undine/Sylphide/War Gnome; create custom Light/Dark spirit entities)
- **Task 7:** Implement contract drop on spirit defeat + cooldown tracking in player data attachment

### Phase 25c: Altar Forging & Hub Integration (Tasks 8–10)
- **Task 8:** Add altar recipe for 6 contracts → Hero Egg (Enchanted altar integration)
- **Task 9:** Add "Spirit Contracts" section to Hub Bloodline page with 2×3 grid display
- **Task 10:** Wire sealed book entry with Finn's Notes lore gate + generate book pages from JSON

### Phase 25d: Testing & Polish (Tasks 11–14)
- **Task 11:** GameTests for each spirit's summoning conditions, contract drop, cooldown, and refusal messages
- **Task 12:** GameTests for altar forging, Hub display states, and book entry sealing/unsealing
- **Task 13:** Screenshots at scale 4 for all 3 themes (Grimoire, Blood Moon, Tensura) showing contracts grid, rite circle, and arena
- **Task 14 (close):** the `keepOnly` boots (`tools/ci-gametest.sh`, the sets of `build.yml`; each set `state=ran`, no new `LogCheck` problem, then the gating scans green): `enchanted,tensura` (the rite works; new CI step), `tensura` and `enchanted` (no rite, no grid, nothing throws), `vampirism,enchanted` (the contract items are in `shared/spirit` and name no Tensura class), `vampirism,enchanted,tensura`, `none`, and `-PpartsOff=enchantedTensura` (new CI step: the part off with every mod loaded). A world saved with contracts and a cooldown keeps them in each (`SpiritSavedGameTests`).

---

## Files to Create/Modify

### New Files
- `src/main/java/net/ofatech/supernaturalbloodlines/shared/spirit/SpiritContractItem.java`, `SpiritSaved.java` (as built)
- `src/main/java/net/ofatech/supernaturalbloodlines/core/spirit/` (pure rules)
- `src/main/java/net/ofatech/supernaturalbloodlines/parts/enchantedtensura/rite/ElementalCommunionRiteFactory.java`, `HeroEggRiteFactory.java`
- `src/main/java/net/ofatech/supernaturalbloodlines/parts/enchantedtensura/spirit/` (`LightSpiritEntity`, `DarknessSpiritEntity`, `SpiritCommunion`, `SpiritArena`, ...)
- `src/main/resources/data/supernaturalbloodlines/enchanted/circle_magic/rite/rite_of_elemental_communion_*.json`, `rite_of_the_hero_egg.json`
- `src/main/resources/assets/supernaturalbloodlines/textures/item/spirit_contract_*.png` (6 textures)
- `src/main/resources/assets/supernaturalbloodlines/models/item/spirit_contract_*.json` (6 models)

### Modified Files
- `src/main/java/net/ofatech/supernaturalbloodlines/AlwaysRegistered.java` (registers `SpiritSaved`)
- `src/main/java/net/ofatech/supernaturalbloodlines/parts/enchantedtensura/EnchantedTensuraConfig.java` (new, 11 keys)
- `src/main/java/net/ofatech/supernaturalbloodlines/shared/admin/AdminEntries.java` (11 new rows)
- `src/main/resources/assets/supernaturalbloodlines/lang/en_us.json` (contract names, tooltips, rite text, refusals)
- `src/main/java/net/ofatech/supernaturalbloodlines/parts/supernatural/client/hub/page/BloodlinePage.java` (contracts grid section)
- `src/main/java/net/ofatech/supernaturalbloodlines/core/rite/RiteUnlockTable.java` (the seven rites, lore `finn`)
- `src/test/java/net/ofatech/supernaturalbloodlines/book/RitesBook.java` (the book chapter and the advancements are generated from it)

---

## Global Constraints

- **Required mods:** follows `docs/superpowers/specs/required-mods-rule.md`; the gating scans (`./gradlew test --tests '*gating*'`) must stay green, with no new line in a known list. The rite, its data and its Tensura classes need Enchanted and Tensura (its part's `requiredMods`); anything placed outside that part (the contract items in `SpeciesRegistries`, the Hub grid) is gated for the mods it touches. The saved cooldown and the contract components stay dormant when a mod or part is missing.

## Rules Reserved

- **R370–R389:** Greater Spirit Summoning rules (R390-R396 are the Ripper gene, batch B2; plan 20e starts at R397)
- Protocol: the hub protocol `LadderNet.PROTOCOL` went 22 → 23 (the Admin page lists more rows); the required `ModNetwork.PROTOCOL` is unchanged (no component, the grid uses an optional channel)

---

## Test Checklist

- [ ] Each spirit refuses when its condition is not met (with correct refusal message)
- [ ] Each spirit spawns correctly when conditions are met
- [ ] Arena boundary prevents spirit from leaving
- [ ] Spirit drops contract on defeat
- [ ] Spirit despawns on timeout without dropping contract
- [ ] Cooldown applies after success and failure
- [ ] Cooldown survives logout/restart
- [ ] All 6 contracts display correctly in Hub grid
- [ ] Altar forging consumes 6 contracts and produces Hero Egg
- [ ] Book entry is sealed until Finn's Notes is read
- [ ] Book entry unseals correctly for witch-like players
- [ ] Admin config toggles work (disable rite, change EP cost, etc.)
- [ ] All changes compile without errors
- [ ] No regressions in existing Tensura/Enchanted compat
- [ ] Works correctly with Tensura addons installed (Ascension, Mysticism, Horizons)
- [ ] Works correctly without Tensura addons (base Tensura only)

---

## Dependencies

- **Required mods:** Tensura (any supported version), Enchanted (any supported version)
- **Required parts:** `enchantedTensura` (auto-enabled when both mods present)
- **Existing infrastructure reused:**
  - Enchanted circle validation (`ChalkCircle`)
  - Enchanted altar crafting
  - Our rite framework (`Rite`, `RiteFactory`, `RiteTargets`)
  - Our rite book generation system (plan 52)
  - Tensura's existing spirit entities (Ifrit, Undine, Sylphide, War Gnome)
  - Tensura's Hero Egg item and True Hero awakening logic
  - Our Hub page framework (plan 16)
  - Our Admin config system

---

## Risk Assessment

| Risk | Likelihood | Impact | Mitigation |
|------|-----------|--------|------------|
| Tensura spirit entity API changes between versions | Low | High | Use reflection for entity spawning; fall back to custom entity if API missing |
| Light/Dark spirit entities conflict with Tensura addon entities | Medium | Medium | Namespace our entities under `supernaturalbloodlines:` prefix; check for conflicts at init |
| Arena boundary interferes with other mods' chunk loading | Low | Medium | Use player-scoped ticket system; clean up on spirit despawn |
| Altar forging conflicts with Enchanted's existing recipes | Low | Low | Use unique recipe ID; test with all Enchanted recipes loaded |
| Contract data component not synced to client | Medium | Low | Add network payload for contract state sync; test multiplayer |

---

## Changelog Entry (Draft)

```
### Added
- Rite of Elemental Communion: summon Greater Spirits (Ifrit, Undine, Sylphide, War Gnome, Light, Darkness) via Enchanted circle magic as an alternative path to True Hero awakening
- 6 Spirit Contract items earned by defeating summoned spirits
- Altar forging recipe: combine all 6 contracts into Tensura's Hero Egg
- Spirit Contracts grid on Hub Bloodline page showing collection progress
- Sealed book entry for the rite (unlocked by reading Finn's Notes)
- 10 new Admin config keys for tuning spirit summoning mechanics
```