# Compat wave 2, part B: food and world (blood data, sun, day length, food bar)

Plan: `docs/superpowers/plans/2026-12-07-compat-wave2-food-world.md`. Items I6, I7, I8 and I17 of `docs/superpowers/specs/2026-12-07-modpack-compat-survey.md`. Rules R700 to R705. Everything is optional: data files sit behind `neoforge:mod_loaded` (or `required: false` in tags and dimension-type tags); the only new code reads the level and an item tag.

**Not verified in a client.** Nothing was booted with the real pack. The pack mods are not on our test classpath (only Vampirism, Werewolves and Tensura are), so the proof for them is: unit tests that read the pack jars (zip listing only, nothing unpacked; they skip when the pack folder is absent), the Vampirism sun question asked on stand-in levels of every listed dimension type, and the pure rules.

## What the pack's mods do, and what we do

| Item | Mod (jar in the pack) | What it does | What we do |
|---|---|---|---|
| I6 | Alex's Mobs 1.22.17, Alex's Caves 2.0.10, Cataclysm 3.33, Twilight Forest 4.8.3345, The Aether 1.5.10, Deep Aether 1.1.5.1, Friends&Foes, Graveyard, Quark, Mowzie's, Golem Overhaul, Mutant Monsters, Book of Dragons, Deeper and Darker, Born in Chaos | Vampirism computes blood only for an animal outside the monster and water categories; the rest has none, and Vampirism has no data for them | `entity_blood.json`: 148 creatures with blood, 204 with none (R700); prey and spirit tags (R701) |
| I6 | Creeper Overhaul, Enderman Overhaul, Sea Dwellers, Realm RPG Skeletons, Cataclysm of Chaos, Chaos Awaken, BOMD, Bosses'Rise, Call of Yucatan | monsters and bosses; two jars (Realm RPG Skeletons, Cataclysm of Chaos, Chaos Awaken) have no language entries for entities | left out on purpose: Vampirism never computes blood for a monster, so no entry changes anything; bosses stay unset |
| I7 | The Aether (own day cycle, `AetherTimeAttachment`) | dimension type: sky light, no fixed time | burns as the overworld does; not listed |
| I7 | Ad Astra: 11 planets and orbits | dimension types: sky light, no fixed time, no oxygen | burn as the overworld does; not listed (oxygen is not ours) |
| I7 | Twilight Forest `twilight_forest_type` | sky light, `fixed_time` 13000 (permanent dusk) | listed: no sun damage |
| I7 | Tensura boss area, hell, labyrinth; Mysticism elemental realm and kamui; Ascension hyperbolic chamber; Infinity soul world; Doctor Who tardis | sky light and a `fixed_time` | listed: no sun damage |
| I8 | Better Days 3.3.6.3, Serene Seasons 10.1.0.3 and Plus 5.2.4.1 | change how fast the day clock runs (and replace sleeping by a time speed-up, with their own mixins); the day is still 24000 | night windows and phases are unchanged; the werewolf moon warning counts real ticks (R703) |
| I8 | Chaos Moon 1.0.2 (All Rights Reserved; an Enhanced Celestials data event, no code) | `chaos_moon` on phases 0 to 7, `super_chaos_moon` on phase 0 | not a full moon and no mood (lead's pick) |
| I8 | Ad Astra: Lunar Transit | its own mixin on the moon sky backdrop (client); no clock | nothing to do |
| I17 | Alex's Caves and Cataclysm `FoodDataMixin`, Artifacts `EnderPearlItemMixin` and `PlayerMixin` | change the food level or eating; none touches our thirst | the mirror writes blood back every tick (R704); raw meat of other mods fills blood (R705) |

## Dimension types, read from the pack jars

| Dimension type | has_skylight | fixed_time | Sun for a vampire |
|---|---|---|---|
| minecraft:overworld, aether:the_aether, ad_astra:* (all 11) | yes | none | burns |
| twilightforest:twilight_forest_type | yes | 13000 | none |
| tensura:boss_area, tensura:hell, tensura:labyrinth | yes | 3000, 6000, 3000 | none |
| mysticism:elemental_realm, mysticism:kamui_dimension | yes | 6000 | none |
| ascension:hyperbolic_chamber, infinity:soulworld, dwm:tardis | yes | 6000 | none |
| the Nether and the End | no | fixed | none (Vampirism's own file) |
| others of the pack with no sky or an own fixed night (Deeper and Darker's otherside, the AE2 spatial storage, the Infinity realms without sky, Tensura Magicule Engineering's dungeon) | no | most fixed | none already (no sky light) |

`SunDimensionDataTest` re-reads these in the jars and fails when a listed type has a day cycle or a planet has gained a fixed time.

## Sun, the code spots

- `SunWorld.up(level)` (new, `core/sun`) answers for our own sunburn trait (`Traits.burnsInSun`, Copied Abilities).
- Vampirism's own sun damage, the Smouldered hit count (`vampirism:sun_damage`), the Sun Ring and the sun vignette do not read our code: they read Vampirism, and Vampirism reads the tag through `data/supernaturalbloodlines/vampirism/no_sun_damage.json`. `VampireSunRule` (the Tensura mixins) is about who is a vampire, not where.
- The Vampirism file is read from every namespace's `vampirism/no_sun_damage.json`, so the data pack is picked up when Vampirism is loaded and ignored without it.

## Day length, the grep

180 uses of `getDayTime`, `% 24000`, `getMoonPhase`, `isDay` and `hasFixedTime` were read. Every one works on the day clock in day-time units (`floorMod(dayTime, 24000)` against the night window 12786 to 23216, `dayTime / 24000` for the day number), which stays right when the clock is slowed or sped up. Only `LiveHud` turned day-time ticks into a wait (the moon warning: "1:40 to the forced shift"): it now divides by the observed speed (`DayRate`). Sleeping: Better Days' and Serene Seasons Plus's own sleep features run through their own mixins; our full-moon bed rule uses `CanPlayerSleepEvent`, which a time speed-up sleeping does not skip (not checked in a client).

## Food, by source

See R704. Alex's Caves and Cataclysm (`FoodDataMixin`) and Artifacts (ender pearl hunger cost, post-eating effects) only act on the food level or on eating, never on the thirst, and the mirror (`BloodThirst.syncHunger`, after `PlayerTickEvent.Post`) reads the level every tick. The one new source we route is raw meat (R705).

## Lead's picks (no review panel)

1. Which creatures have blood and how much; bosses and monsters unset.
2. The Aether and the Ad Astra planets burn; fixed-time dimensions do not; `sun_always` ships empty.
3. Chaos Moon is no full moon and no mood.
4. Other mods' food is wasted for a hybrid; a tagged raw meat fills one blood.

## Not checked

A client run with the pack; Ad Astra's oxygen and Aether's own sun rules against a live vampire; Better Days' and Serene Seasons Plus's sleeping against our bed rule; Alex's Caves, Cataclysm and Artifacts hunger with a live hybrid (their classes are not on our classpath; only their mixin target was read).
