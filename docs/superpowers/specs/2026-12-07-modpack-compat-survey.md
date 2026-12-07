# OFA Holy Packs: compat survey for Supernatural Bloodlines

Read-only survey, no repo change. Date 2026-12-07. Source: `C:\Users\caiom\curseforge\minecraft\Instances\OFA - Holy Packs (Client)` (NeoForge 21.1.267, MC 1.21.1): 412 jars + 2 `.disabled` in `mods`, `config`, `minecraftinstance.json` (443 addons: the rest are resource packs, shader packs and data packs). Method: each jar's `META-INF/neoforge.mods.toml` (id, name, version, licence, description); every jar's mixin configs parsed and the mixin classes grepped for the vanilla/mod classes they target; every `entity_type` tag and `en_us.json` of every jar scanned; our `docs/`, `build.gradle`, `docs/mixins.md`, `docs/compat/tensura-addons.md`, CHANGELOG and tags read. Nothing was run in a client.

## Headline numbers

| | jars |
|---|---|
| Mods in the pack (jar files incl. 2 disabled) | 414 |
| ALREADY COMPAT (incl. the 33 audited Tensura addons) | 54 |
| MAKES SENSE | 93 (HIGH 23, MED 49, LOW 21) |
| NO (no overlap with a rule of ours) | 267 |
| Distinct compat items (section 3) | 26 (HIGH 4, MED 14, LOW 8) |

**Fact that changes the plan: the pack has neither Vampirism nor Werewolves.** No jar, no config folder. `docs/compat/tensura-addons.md` already says "our mod brings them" (boots add Vampirism 1.21-1.10.13 and Werewolves 1.21-2.0.3.4). So everything below that mentions vampire/werewolf rules assumes our jar is installed together with those two; nothing in the pack depends on them. The pack also has no EMI/REI, no FTB mods (no Quests/Chunks/Teams), no Farmer's Delight or other food mod, no Embeddium (Sodium + Iris instead), no Vampirism/Werewolves addon, and no Punchy mods (the Punchy notes are not testable in this pack).

Versions that moved since our last audit: Curios 9.6.1 (we compile 9.5.1, range ok), GeckoLib 4.9.6 (we 4.9.3), Open Parties and Claims 0.34.1 + Team Claims 1.7.0 (audited 0.32.7), Modopedia 1.1.11, StateObserver 1.6.4, JEI 19.76.1.484, Tensura 2.0.1.5 and ManasCore 4.0.0.2 as audited, Better Combat 2.4.0, Controlling 19.0.7 (checked 19.0.5), Jade 15.10.6, Enchanted 4.2.7.

## 1. Top compat items (ordered)

| # | Item | Mods | Priority | Effort | How |
|---|---|---|---|---|---|
| 1 | **I1 Mimicry / Copied Abilities must not copy other mods' bosses; copy draw for non-GeckoLib creatures** | The Aether, Deep Aether, L_Ender's Cataclysm 1.21.1, Mowzie's Cataclysm, Mowzie's Mobs, Bosses of Mass Destruction +8 | HIGH | S (tag) + M (renderer check) | datapack tag only for the rule; the draw check is a client test, no mixin |
| 2 | **I2 Player-renderer stack: EMF/ETF (+ Fresh Animations packs), Not Enough Animations, Player Animator, WATUT, Skin Layers 3D** | Entity Model Features, Entity Texture Features, NotEnoughAnimations, Player Animator, What Are They Up To, 3d-Skin-Layers +1 | HIGH | M (test matrix + ordering fixes) | no mixin; RenderPlayerEvent/RenderLivingEvent priority and a hidden-shot test with each mod on |
| 3 | **I3 Accessories Compatibility Layer + Curios in the same pack (known crash pair) and double ring draw** | Accessories Compatibility Layer | HIGH | S (boot check, doc) + S (renderer choice) | API only; our startup WARN already exists; no mixin |
| 4 | **I4 Things a player carries that Touch weaknesses and the Charter guard do not see (backpacks, Curios/Accessories slots)** | Accessorify | HIGH | M | Sophisticated: its public API / capability (in progress now); Curios/Accessories: our existing reflection slot readers; no mixin |
| 5 | **I5 FinalDeath must beat every other death-saver (totem mods, Re:Zero death)** | Charm of Undying, Void Totem, ReZeroDeath | MED | S | events only (already LOW/LOWEST); verify mixin-style savers |
| 6 | **I6 Blood values, "no blood" and "supernatural" classification for the pack's mobs; werewolf prey** | Alex's Mobs, Mowzie's Mobs, Friends&Foes, Friends&Foes - Flowery Mooblooms, Creeper Overhaul, Golem Overhaul +7 | MED | S-M (data) | datapack only: Vampirism `entity_blood` data map, `supernaturalbloodlines:werewolf_prey`, `supernatural_mobs`, `bitable`/`no_blood` |
| 7 | **I7 Sun rule in the pack's dimensions (Aether, Twilight Forest, Ad Astra planets, Deep Aether)** | The Aether, Deep Aether, The Twilight Forest, Ad Astra, Ad Astra: More Structures, Ad Astra: Giselle Addon +1 | MED | S | config + a dimension tag/datapack; Vampirism sun-damage dimension config; Burnt/Smouldered already handle visuals; no mixin |
| 8 | **I8 Moon and day-length sources: Better Days + Serene Seasons (Plus), Chaos Moon, Lunar Transit** | BetterDays, Serene Seasons, Serene Seasons Plus, Chaos Moon, Ad Astra: Lunar Transit | MED | S (checks) + M (Chaos Moon source) | reflection reader like EcReflect for Chaos Moon (ARR); day counter uses `getDayTime()/24000` already; no mixin |
| 9 | **I9 Sable sub-levels (airships, Create Aeronautics) and sky/position checks** | Sable, Create Aeronautics, Create Aeronautics: Copycat Wing, WaystonesSable, Create: Avionics | MED | M | Sable public helper to project a position out of a sub-level (check name in its API); no mixin |
| 10 | **I10 Voice chat: silence, animal forms and the dying/snapped/cocoon states** | Simple Voice Chat, Voice Physics, Simple Radio | MED | S-M | Simple Voice Chat plugin API (`voicechat-api`, published for plugin authors); no mixin |
| 11 | **I11 LetMeDespawn can remove named / equipped NPC pack members and bosses** | LetMeDespawn | MED | S | its config blacklist or entity tag + our entity-type tag; no mixin |
| 12 | **I12 Minimaps and pings leak hidden state (Xaero radar, Ping Wheel, Xaero add-ons)** | Xaero's Minimap, Xaero's World Map, XaeroPlus, Waystones2Waypoints2, Compass to Map: Xaero's Minimap & Explorer's Compass & Nature's Compass Addon, Ping to Map: Xaero's Minimap & Ping Wheel Addon +1 | MED | S (config/docs) - M if a server-side switch is needed | Xaero server-side "fair play" settings / client config; Ping Wheel server config; no mixin |
| 13 | **I13 Better Combat attributes for our weapons (dagger, stakes) and its animation hooks** | Better Combat, Cataclysm & Better Combat - Compatibility, data | MED | S | datapack only: `weapon_attributes/*.json` with a built-in parent (dagger/spear), same pattern as the pack's `cataclysm_compat` and `alexscavesbettercombat` |
| 14 | **I14 Open Parties and Claims: version drift and claims vs duels, Alpha Trial, bosses, rites** | Open Parties PvP Support | MED | S-M | reflection (already) + OPAC protection API/events; no mixin |
| 15 | **I15 Waystones teleport out of boss fights, rites and Mountain Ash circles** | Waystones, Waystones Teleport Pets | MED | S | Waystones/Balm teleport event (cancelable) + our boss/rite state; no mixin |
| 16 | **I16 Boss bar and HUD stack: Enhanced Boss Bars pack, BOMD/Aether overlays, BetterF3, ImmediatelyFast, Great Sage recolour, Horizons HUD anchors** | ImmediatelyFast, BetterF3, Bosses of Mass Destruction, The Aether, Overflowing Bars | MED | M (client verification) | RenderGuiLayerEvent priorities; one hidden-shot pass; no mixin |
| 17 | **I17 Hunger / food bar owners: Tensura, Ascension, Alex's Caves, Cataclysm, Artifacts** | Alex's Caves, L_Ender's Cataclysm 1.21.1, Artifacts | MED | S (checks) | events + hud layer; verify, no mixin |
| 18 | **I18 Entity culling hides hunter sense / glowing outlines** | EntityCulling, More Culling, Astran Optimisation | MED | S (config) - M (API) | EntityCulling whitelist/API config; no mixin |
| 19 | **I19 Jade Addons and identity: Jade shows the real name over a disguise** | Jade Addons | LOW | S | Jade plugin API (already linked), `IEntityComponentProvider` override for players in a creature/mimic form |
| 20 | **I20 Automated harvest / mob automation touching our crops, bosses and NPCs (Create, Industrial Foregoing, Cyclic, Mob Grinding Utils, Supplementaries cage)** | Create, Industrial Foregoing, Cyclic, Mob Grinding Utils, Supplementaries | LOW | S | item/block tags + entity tags; no mixin |
| 21 | **I21 AlmostUnified recipe rewriting of our ingredients (silver ingots)** | AlmostUnified | LOW | S | datapack: AlmostUnified ignore list or use our `silver_ingots` tag in every recipe |
| 22 | **I22 Bounties for supernatural targets (Bountiful, Bountiful NPC)** | Bountiful, Bountiful Npc | LOW | S | datapack: bounty definitions |
| 23 | **I23 Gravestone and our deaths (Resurrection Ring, final death, hunter body)** | Gravestone Mod, Gravestone Curios Compatibility | LOW | S | Gravestone events/tags + Curios compat already installed (`gravestonecurioscompat`) |
| 24 | **I24 Chat Heads / SkinRestorer / Essential show the real skin and name** | Chat Heads, SkinRestorer, Essential | LOW | S | client config / docs; no mixin |
| 25 | **I25 Jade/JEI-adjacent lookup mods: JEED, Legendary Tooltips, Just Enough Resources, Just Enough Advancements** | Just Enough Effects Descriptions, Legendary Tooltips, Just Enough Resources, Just Enough Advancements | LOW | S | lang keys / data; JER plugin optional |
| 26 | **I26 Tensura addon main-screen mixins vs our hub tab and the vanilla inventory buttons** | recipeessentials mod, Inventory Essentials, Quark | LOW | S | ScreenEvent.Init.Post layout checks; no mixin |

## 2. Likely conflicts and crash risks (mods that mix the same things we do)

Our mixins (docs/mixins.md): Tensura `VampireRace.shouldBurn`, `RaceUtils.isUnderSun/isUndead/isAffectedByHolyExposure/isBloodless`, `AbilityStorage.isAbilityInActivePreset` (4), `ManasRaceInstance.getNextEvolutions/getDefaultEvolution`, `ReincarnationMenu.getRacePool/getRandomRacePool`, `VampireRace.onActivateAbility` food call, Vampirism `VampirePlayer.determineBiteType`, Enchanted `Rite`, `GoldChalkBlockEntity`, `AltarBlockEntity`. All `require = 0`. Everything else is NeoForge events, including the two client hot spots below.

| Risk | Who | Why it matters | Likelihood |
|---|---|---|---|
| Player renderer / creature copy | EMF, ETF (+3 Fresh Animations packs), Not Enough Animations, Player Animator, WATUT, Skin Layers 3D, Iris, Subtle Effects, Accessories, Create, Quark, Supplementaries, Simple Radio, Railways, Ad Astra, Artifacts, FaunaEngine, Block Factory's Bosses; Tensura, Mysticism, Horizons, Kumodesu (PlayerRenderer) | We cancel `RenderPlayerEvent.Pre` and draw a creature copy (BodyRenderEvents, CopyHands, FirstPersonHand, LowerBodyEvents). 19 jars mix `PlayerRenderer`; ours runs before them, but the copy goes through `LivingEntityRenderer`, where EMF/ETF/Skin Layers/NEA/Subtle Effects/Quark/Accessories also hook. We already had one grey-screen bug of this kind (Better Combat + Player Animator first-person pass). | HIGH: visual bug or crash if the copy has no level/UUID |
| Curios + Accessories + Accessories Compatibility Layer | curios 9.6.1, accessories 1.1.0-beta.54, accessories_compat_layer 0.1.13, Accessorify | CHANGELOG: layer + Curios is a known crash pair (we only warn). Ring drawn by both paths; Touch scan reads neither slot type. | HIGH: crash in the pack as shipped |
| Tensura race pool / evolution mixins | Ascension, Mysticism, SlimeThroneExtras, Tensura Horizons, Kumodesu on `ReincarnationMenu`, `TensuraRace` and `ManasRaceInstance`; ours: race_merge (2 `@WrapMethod`) + species_tensura | Five mods change the same race lists; ours are wraps so they run outside the others, and the audit says nothing overlaps. Re-run when any of them updates; Ascension `getAwakeningEvolution` HEAD and Horizons `NativeRace*BridgeMixin` are the nearest. | LOW (checked), regress on update |
| Food bar and hunger | Tensura (`MixinFoodData`), Ascension (`MixinFoodDataWounds`, exhaustion), Alex's Caves, L_Ender's Cataclysm, Artifacts; Overflowing Bars (disabled jar) | Our hybrid bar and "one hunger" sit on the food layer and Vampirism/Tensura food data; five other mods rewrite the same data. Re-enabling Overflowing Bars replaces the bar we draw over. | MED |
| HUD and boss bars | ImmediatelyFast (HUD batching), BetterF3, Enhanced Boss Bars pack, BOMD, Aether, Great Sage (recolours every `drawString`), Tensura Horizons (HUD anchors), Milim/Leon overlays, Xaero minimap HUD, Jade | Our wheel/hub/boss bar draw in `RenderGuiLayerEvent.Pre`; batching reorders raw tessellator calls, recolour can tint our text. | MED |
| Skill, race and hub screens | Tensura addons that mix `MainScreen`/`ReincarnationScreen` (SlimeThroneExtras, Mysticism, Horizons, Better Subs), Recipe Essentials, Inventory Essentials, Quark, Accessories (inventory buttons), JEI/JEI-family overlays | Our Tensura menu tab and inventory buttons are placed by `ScreenEvent.Init.Post` at fixed offsets. | MED |
| Day/night and moon | Better Days, Serene Seasons (+Plus), Chaos Moon, Lunar Transit, Enhanced Celestials 2 | Seasonal day length changes the real-time length of the burn window and the shift window; sleeping is replaced by time speed-up. | MED |
| Sky/position checks | Sable, Create Aeronautics (sub-levels), Ad Astra (planets, oxygen) | `canSeeSky`/`isDay` and block lookups on a ship or another planet. | MED |
| Death savers | Charm of Undying, Void Totem, ReZeroDeath, Re:Zero Tensura, Infinity Stones, Ascension, Horizons phoenix, Gravestone, Accessorify totem slot | Our FinalDeath override is event-based; mixin-style totems act earlier. | MED |
| Lethal sun/fire damage | Tensura Rebalanced core (environmental damage rewrite), Artifact X Tensura (umbrella sun protection) | Documented in the audit: a sun burn is milder, 3-4 of our GameTests cannot use lava/fire killing blows with the core on. | known, owner decision |
| Entity culling vs outlines | Entity Culling, More Culling, Astran Optimisation | Hunter sense/wolf sense outlines through walls. | MED |
| Despawn / capture / grinders | LetMeDespawn, Mob Grinding Utils, Industrial Foregoing, Supplementaries cage, Create | Named NPC pack members and bosses removed outside our rules. | MED |
| Server crash | Tensura Skill Trainer 2.0.5 (crashes a dedicated server on mod construction), Tensura Rebalanced (login listener with test players) | Already documented: client-only mods stay off servers. | known |

## 3. The compat items in detail

### I1. Mimicry / Copied Abilities must not copy other mods' bosses; copy draw for non-GeckoLib creatures

- **Priority / effort:** HIGH / S (tag) + M (renderer check)
- **Mods:** The Aether (`aether`), Deep Aether (`deep_aether`), L_Ender's Cataclysm 1.21.1 (`cataclysm`), Mowzie's Cataclysm (`mowzies_cataclysm`), Mowzie's Mobs (`mowziesmobs`), Bosses of Mass Destruction (`bosses_of_mass_destruction`), The Twilight Forest (`twilightforest`), Bosses'Rise (`block_factorys_bosses`), Born in Chaos (`born_in_chaos_v1`), Cataclysm of Chaos (`cataclysm_of_chaos`), Alex's Caves (`alexscaves`), Alex's Mobs (`alexsmobs`), Call of Yucatan (`call_of_yucutan`), Born In Chaos: Chaos Awaken (`chaosawaken`)
- **How:** datapack tag only for the rule; the draw check is a client test, no mixin
- **Licence:** mostly LGPL/GPL/ARR: reference ids only, nothing copied
- **What:** `supernaturalbloodlines:mimic_forbidden` lists only player, ender dragon, wither and armor stand. The pack puts dozens of bosses in `#c:bosses` (Aether slider/valkyrie/sun spirit, Cataclysm Ignis..Scylla, BOMD Lich/Obsidilith/Gauntlet/Void Blossom, Mowzie Frostmaw/Wroughtnaut/Umvuthi/Sculptor, Twilight `#twilightforest:bosses`, Bosses'Rise, Born in Chaos lords, Deep Aether EOTS). Today a Predator/Gluttony player who eats and analyses one can become it (and take its size and traits). Add `#c:bosses` plus `#twilightforest:bosses`, `#block_factorys_bosses:bf_boss` to `mimic_forbidden` (and to the Copied Abilities exclusion list). Second half: `CopyHands`/`FormActions` only know GeckoLib; Alex's Mobs/Caves/Cataclysm use Citadel `AdvancedModelBox` models and multipart entities (Cerbon's API, Citadel), so arm/mouth anchors and first-person arm need a fallback ("no anchor, draw whole body") for non-Geo renderers.

### I2. Player-renderer stack: EMF/ETF (+ Fresh Animations packs), Not Enough Animations, Player Animator, WATUT, Skin Layers 3D

- **Priority / effort:** HIGH / M (test matrix + ordering fixes)
- **Mods:** Entity Model Features (`entity_model_features`), Entity Texture Features (`entity_texture_features`), NotEnoughAnimations (`notenoughanimations`), Player Animator (`playeranimator`), What Are They Up To (`watut`), 3d-Skin-Layers (`skinlayers3d`), Subtle Effects (`subtle_effects`)
- **How:** no mixin; RenderPlayerEvent/RenderLivingEvent priority and a hidden-shot test with each mod on
- **Licence:** EMF/ETF LGPL-3, Skin Layers/NEA tr7zw Protective, Player Animator MIT, WATUT ARR: none linked
- **What:** Race Forms and Mimicry cancel `RenderPlayerEvent.Pre` and draw a creature copy (BodyRenderEvents, CopyHands, FirstPersonHand, LowerBodyEvents). Seven pack mods mix `PlayerRenderer`/`LivingEntityRenderer` and run on that copy or around it: EMF and ETF swap models and read entity state (UUID, level, variables) from the copy, Fresh Animations (3 resource packs installed: FreshAnimations, FA+Player, FA extensions) is EMF data and will animate the copy's vanilla-model renderer, Not Enough Animations and Player Animator pose arms/bend the body (we already hit Player Animator through Better Combat: CHANGELOG grey-screen fix), Skin Layers 3D draws jacket/hat voxels on the player model, WATUT draws status above the head. Needed: one hidden-shot pass per mod with a creature form on, a guard so the copy entity always has a level and a stable id before EMF/ETF touch it, `RenderPlayerEvent` listeners at a fixed priority, and "form on => skip skin-layer voxels, WATUT bubbles keep the player's head" decisions written in docs/parts/race_forms.md. Crash risk is the copy having no level/UUID in EMF variable lookups.

### I3. Accessories Compatibility Layer + Curios in the same pack (known crash pair) and double ring draw

- **Priority / effort:** HIGH / S (boot check, doc) + S (renderer choice)
- **Mods:** Accessories Compatibility Layer (`accessories_compat_layer`)
- **How:** API only; our startup WARN already exists; no mixin
- **Licence:** Accessories/Curios MIT/LGPL
- **What:** CHANGELOG (compat hardening) says Accessories Compatibility Layer + Curios is a known crash pair and we log a WARN; the OFA pack ships both (layer 0.1.13, Curios 9.6.1, Accessories 1.1.0-beta.54) and also Accessorify. Real boot of the pack with our jar is the proof: if it crashes, the pack fix is dropping the layer (all our ring code reads Accessories natively through reflection). Also check the ring is drawn once: `ArtifactsClient` registers the Curios renderer when Curios is loaded and the Accessories renderer only as fallback, while the layer mirrors Curios items into Accessories slots; and the pending release-blocker "Resurrection Ring charge drops after a revive in a real client of the OFA pack" in docs/parts/artifacts.md.

### I4. Things a player carries that Touch weaknesses and the Charter guard do not see (backpacks, Curios/Accessories slots)

- **Priority / effort:** HIGH / M
- **Mods:** Accessorify (`accessorify`)
- **How:** Sophisticated: its public API / capability (in progress now); Curios/Accessories: our existing reflection slot readers; no mixin
- **Licence:** Sophisticated mods ARR (use public API only); Curios LGPL, Accessories MIT
- **What:** docs/parts/artifacts.md "Touch weaknesses": the scan reads the inventory every 5 ticks and refuses pickup (`ItemEntityPickupEvent.Pre`); "Not scanned: Curios and Accessories slots". A werewolf wearing wolfsbane/silver in a Curios or Accessories slot (Accessorify moves vanilla items such as totems, elytra, shield, quiver into Accessories slots) or in a worn Sophisticated Backpack / Tensura backpack expansion is never burned, and a pickup upgrade (magnet) or an inserted item skips the pickup event. Scan the worn slots through `ArtifactSlots`, scan backpack contents through Sophisticated Core's storage wrapper (public API, the item in progress), and refuse insertion for the same tags. Gravestone returns items without a pickup event but the 5-tick scan still catches them.

### I5. FinalDeath must beat every other death-saver (totem mods, Re:Zero death)

- **Priority / effort:** MED / S
- **Mods:** Charm of Undying (`charmofundying`), Void Totem (`voidtotem`), ReZeroDeath (`rezerodeath`)
- **How:** events only (already LOW/LOWEST); verify mixin-style savers
- **Licence:** LGPL / MIT / GPL
- **What:** The tensura-addons audit made "Give up / Rip Heart is final" override event-based savers. Charm of Undying (Curios totem; mixin on `LivingEntity` totem check), Void Totem (mixin on `LivingEntity`) and ReZeroDeath (separate mod) work in or before `hurt`, not through `LivingDeathEvent`. Add one GameTest-style check per mod (or at least a manual checklist line) that a Rip Heart / Give up death is not saved, and that the Resurrection Ring and Charm of Undying do not both fire.

### I6. Blood values, "no blood" and "supernatural" classification for the pack's mobs; werewolf prey

- **Priority / effort:** MED / S-M (data)
- **Mods:** Alex's Mobs (`alexsmobs`), Mowzie's Mobs (`mowziesmobs`), Friends&Foes (`friendsandfoes`), Friends&Foes - Flowery Mooblooms (`flowerymooblooms`), Creeper Overhaul (`creeperoverhaul`), Golem Overhaul (`golemoverhaul`), Enderman Overhaul (`endermanoverhaul`), Mutant Monsters (`mutantmonsters`), The Graveyard (`graveyard`), RealmRPG - Sea Dwellers - REMASTER (`seadwellers`), Realm RPG: Fallen Adventurers (`realmrpg_skeletons`), Book of Dragons (`bookofdragons`), Deeper and Darker (`deeperdarker`)
- **How:** datapack only: Vampirism `entity_blood` data map, `supernaturalbloodlines:werewolf_prey`, `supernatural_mobs`, `bitable`/`no_blood`
- **Licence:** ids only
- **What:** Vampirism only knows vanilla and its own mobs; our `MobBloodInitializer`/R481 handle Tensura. Modded animals (Aether flying cow/sheepuff, Twilight boar/bighorn/deer, Alex's Mobs, Friends&Foes moobloom, Realm RPG, sea dwellers) have no blood value, so vampires cannot feed on them and werewolves get no prey bonus. Undead/constructs from the pack (`#minecraft:undead` already lists Graveyard ghoul/lich/reaper/revenant/wraith, Cataclysm draugr/remnants, Born in Chaos, Twilight wraith, Quark wraith/forgotten) are bloodless through Tensura's `no_blood` tag, but with Tensura off they are not. One datapack: `entity_blood` entries for about 120 land/aquatic animals, `werewolf_prey` additions, `supernatural_mobs` for Graveyard/Born in Chaos creatures, and `#minecraft:undead` => bloodless in our own tag.

### I7. Sun rule in the pack's dimensions (Aether, Twilight Forest, Ad Astra planets, Deep Aether)

- **Priority / effort:** MED / S
- **Mods:** The Aether (`aether`), Deep Aether (`deep_aether`), The Twilight Forest (`twilightforest`), Ad Astra (`adastra`), Ad Astra: More Structures (`ad_astra_more_structures`), Ad Astra: Giselle Addon (`ad_astra_giselle_addon`), Ad Astra: Lunar Transit (`lunar_transit`)
- **How:** config + a dimension tag/datapack; Vampirism sun-damage dimension config; Burnt/Smouldered already handle visuals; no mixin
- **Licence:** n/a
- **What:** The Aether has a fixed daytime (always day): faction vampires burn forever unless covered, and our Sun Ring/Ward of Daylight/Tensura-hook rules read `isDay()`/`canSeeSky` (`Traits.burnsInSun`, `VampireSunRule`). Ad Astra planets have no atmosphere and no day cycle that matches the overworld. Decide per dimension (burn / safe / always-night) and ship the answer as a tag plus a config line, then add one GameTest per dimension type (`hasFixedTime`, `hasSkyLight`). `MoonRule.nightFor(..., hasFixedTime ...)` already takes fixed time into account for the moon rites.

### I8. Moon and day-length sources: Better Days + Serene Seasons (Plus), Chaos Moon, Lunar Transit

- **Priority / effort:** MED / S (checks) + M (Chaos Moon source)
- **Mods:** BetterDays (`betterdays`), Serene Seasons (`sereneseasons`), Serene Seasons Plus (`sereneseasonsplus`), Chaos Moon (`chaosmoon`), Ad Astra: Lunar Transit (`lunar_transit`)
- **How:** reflection reader like EcReflect for Chaos Moon (ARR); day counter uses `getDayTime()/24000` already; no mixin
- **Licence:** Chaos Moon ARR (reflection only); Better Days LGPL; Serene Seasons ARR
- **What:** The pack changes day and night length by season (Serene Seasons Plus `changeDayNightLengthsWithSeasons = true`, summer day speed 0.59, Better Days ratio 1.09/0.92) and replaces sleeping with a time-speed-up (`enableSleepFeature`). Our moon calendar, "no sleep on a full moon" and the contest clock read `getDayTime()/24000` and `getMoonPhase()`: still correct (a day is 24000 ticks of day time) but the real-time length of a night varies, so vampire burn time, full-moon shift window and werewolf cooldowns shrink or stretch by season; the bed rule must cancel sleeping (`CanPlayerSleepEvent`) rather than skip the night. Chaos Moon (`chaosmoon`) is a separate moon event like Enhanced Celestials: read it as one more `MoonControl` source if it exposes state.

### I9. Sable sub-levels (airships, Create Aeronautics) and sky/position checks

- **Priority / effort:** MED / M
- **Mods:** Sable (`sable`), Create Aeronautics (`aeronautics_bundled`), Create Aeronautics: Copycat Wing (`copycat_wing`), WaystonesSable (`waystonessable`), Create: Avionics (`create_avionics`)
- **How:** Sable public helper to project a position out of a sub-level (check name in its API); no mixin
- **Licence:** Sable PolyForm Shield 1.0 (do not copy; call through its API only)
- **What:** A player standing on an airship is in a sub-level plot: `canSeeSky`, `isDay`, block lookups (Mountain Ash line, Gold Chalk circle, Cocoon, Enchanted altar blocks), the Vampire Compass target and distance checks (`BossDirector`, hunter sense) read plot coordinates instead of world coordinates. Likely results: a vampire never burns on deck, a circle cast on a ship works or fails randomly, boss arenas measure wrong distances. Sable ships a backpack-pickup compat mixin, so it does expect third-party item rules. Project through Sable's helper in the three sun/sky helpers and the circle/line placement checks.

### I10. Voice chat: silence, animal forms and the dying/snapped/cocoon states

- **Priority / effort:** MED / S-M
- **Mods:** Simple Voice Chat (`voicechat`), Voice Physics (`vc_audio_distance`), Simple Radio (`simpleradio`)
- **How:** Simple Voice Chat plugin API (`voicechat-api`, published for plugin authors); no mixin
- **Licence:** Simple Voice Chat ARR but the API artifact is meant to be compiled against
- **What:** Mimicry/Race Forms promise "passes as" perception, Neck Snap (R204), Rip Heart, the Cocoon and the turning dying state silence a player in the show. Today voice chat keeps transmitting. A `MicrophonePacketEvent` handler can drop packets while the player is snapped, dying, cocoon, or in a non-humanoid mimic form (and optionally replace it by a howl/hiss sound for werewolf/Tensura beast forms). Voice Physics (`vc_audio_distance`) and Simple Radio only read the same players.

### I11. LetMeDespawn can remove named / equipped NPC pack members and bosses

- **Priority / effort:** MED / S
- **Mods:** LetMeDespawn (`letmedespawn`)
- **How:** its config blacklist or entity tag + our entity-type tag; no mixin
- **Licence:** LGPL-3
- **What:** LetMeDespawn (`MobMixin`, `ArmorItemMixin`) lets persistent mobs that picked up gear, have a name tag or are tamed despawn. Our NPC pack members, hunters, Original NPCs and Alpha pack bosses are named and carry gear, and a despawn would silently break packs, clans and sire lines (the group index only handles death). Add `supernaturalbloodlines:supernatural_mobs` and the pack-member tag to its blacklist, or set `persistenceRequired` and listen to `MobDespawnEvent`/`checkDespawn`.

### I12. Minimaps and pings leak hidden state (Xaero radar, Ping Wheel, Xaero add-ons)

- **Priority / effort:** MED / S (config/docs) - M if a server-side switch is needed
- **Mods:** Xaero's Minimap (`xaerominimap`), Xaero's World Map (`xaeroworldmap`), XaeroPlus (`xaeroplus`), Waystones2Waypoints2 (`w2w2`), Compass to Map: Xaero's Minimap & Explorer's Compass & Nature's Compass Addon (`compasstomapxaeros`), Ping to Map: Xaero's Minimap & Ping Wheel Addon (`pingtomapxaeros`), Ping Wheel (`pingwheel`)
- **How:** Xaero server-side "fair play" settings / client config; Ping Wheel server config; no mixin
- **Licence:** Xaero ARR (config only), Ping Wheel MIT, XaeroPlus MIT
- **What:** Xaero's radar draws every player as a head with name and the entity icon of mobs: a vampire in a creature/mimic form, a disguised or doppelgänger player, a hidden werewolf gene or a hunter-sense outline shows with real identity on the minimap and world map; Waystones2Waypoints and "Ping to Map" add the same. Decide: disable the player radar by pack config, or keep it and document it as a pack choice. Not code unless the owner wants "form-aware" radar names (Xaero exposes no API for that).

### I13. Better Combat attributes for our weapons (dagger, stakes) and its animation hooks

- **Priority / effort:** MED / S
- **Mods:** Better Combat (`bettercombat`), Cataclysm & Better Combat - Compatibility (`cataclysm_compat`), data (`alexscavesbettercombat`)
- **How:** datapack only: `weapon_attributes/*.json` with a built-in parent (dagger/spear), same pattern as the pack's `cataclysm_compat` and `alexscavesbettercombat`
- **Licence:** Better Combat ARR: data format only
- **What:** Our compat/bettercombat only fixes the first-person creature pass. The pack has Better Combat with extra attribute packs for other mods' weapons; our silver dagger, white oak stake, Mikael's stake and ash dagger have none, so they swing as plain items. Ship attribute JSONs (`bettercombat:dagger` / `spear` parents) and check the stake keeps its "pierce a heart" rule when the swing is the Better Combat attack (our code must read the `LivingIncomingDamageEvent`, not the click).

### I14. Open Parties and Claims: version drift and claims vs duels, Alpha Trial, bosses, rites

- **Priority / effort:** MED / S-M
- **Mods:** Open Parties PvP Support (`opacpvp`)
- **How:** reflection (already) + OPAC protection API/events; no mixin
- **Licence:** OPAC LGPL-3 (can be linked), OPAC PvP Support ARR
- **What:** The audit checked `OpacBackend` against OPAC 0.32.7; the pack now has Open Parties and Claims 0.34.1 with Team Claims 1.7.0 (+ `opacpvp`). Re-check every reflected method. New: OPAC cancels damage, block placement and entity interaction inside claims, so Pack duels, the Alpha Trial, boss fights, Rip Heart/Neck Snap on players, Mountain Ash line placement and ritual circles can be refused in a claim; define which of our rules wins and call OPAC's `IServerData`/protection API for our own placement checks.

### I15. Waystones teleport out of boss fights, rites and Mountain Ash circles

- **Priority / effort:** MED / S
- **Mods:** Waystones (`waystones`), Waystones Teleport Pets (`w2pets`)
- **How:** Waystones/Balm teleport event (cancelable) + our boss/rite state; no mixin
- **Licence:** Waystones ARR (API/event only)
- **What:** Bosses (Klaus, Deucalion, Beast), the Alpha Trial, a running Enchanted rite and a Mountain Ash line are escaped with a waystone, Waystones Teleport Pets or Waystones2Waypoints. Tensura Barriers already blocks teleports across a sealed barrier; ours do not use it. Listen to the Waystones teleport event (Balm `WaystoneTeleportEvent.Pre`) and refuse while `BossDirector`/rite/line state applies.

### I16. Boss bar and HUD stack: Enhanced Boss Bars pack, BOMD/Aether overlays, BetterF3, ImmediatelyFast, Great Sage recolour, Horizons HUD anchors

- **Priority / effort:** MED / M (client verification)
- **Mods:** ImmediatelyFast (`immediatelyfast`), BetterF3 (`betterf3`), Bosses of Mass Destruction (`bosses_of_mass_destruction`), The Aether (`aether`), Overflowing Bars (`overflowingbars`)
- **How:** RenderGuiLayerEvent priorities; one hidden-shot pass; no mixin
- **Licence:** ImmediatelyFast LGPL, BetterF3 MIT, others as listed
- **What:** Our boss bar (`BossBarClient`), hybrid blood bar (`HybridBloodBar`, food layer), vampire blood layers and the wheel draw in `RenderGuiLayerEvent.Pre`. In the pack: Enhanced Boss Bars (resource pack that re-skins the vanilla bar), BOMD and Aether mix `BossHealthOverlay`, BetterF3 has a boss-bar module, Milim/Leon draw their own, Great Sage recolours every `drawString`, Horizons moves Tensura HUD panels, and ImmediatelyFast batches HUD draws (raw `Tesselator`/`BufferBuilder` calls out of order glitch under batching). Overflowing Bars is installed but disabled (`.disabled`): if it is turned on it replaces the food bar our hybrid bar sits on.

### I17. Hunger / food bar owners: Tensura, Ascension, Alex's Caves, Cataclysm, Artifacts

- **Priority / effort:** MED / S (checks)
- **Mods:** Alex's Caves (`alexscaves`), L_Ender's Cataclysm 1.21.1 (`cataclysm`), Artifacts (`artifacts`)
- **How:** events + hud layer; verify, no mixin
- **Licence:** GPL/ARR
- **What:** Hybrid hunger (R544-R548) and the blood-in-food spot rely on the food layer and on Vampirism/Tensura food data. In the pack `FoodData`/`Player` are mixed by Tensura, Ascension (wounds, exhaustion), Alex's Caves (`FoodDataMixin`), L_Ender's Cataclysm (`FoodDataMixin`) and Artifacts (ender pearl hunger cost). Check the hybrid "one hunger" and the vampire feed credit with each (a GameTest with their mixin classes on the classpath is not possible without their jars; use the pack boot).

### I18. Entity culling hides hunter sense / glowing outlines

- **Priority / effort:** MED / S (config) - M (API)
- **Mods:** EntityCulling (`entityculling`), More Culling (`moreculling`), Astran Optimisation (`astranoptimisation`)
- **How:** EntityCulling whitelist/API config; no mixin
- **Licence:** EntityCulling tr7zw Protective, More Culling GPL, Astran ARR
- **What:** `HunterSenseClient` outlines entities through walls with the shared glowing flag (access transformer). Entity Culling (occlusion) and Astran Optimisation (`AggressiveCullingMixin`, `NoRenderMixin`, `NameplateCullingMixin`) can skip entities that are behind blocks, including glowing ones. Add our targets to the culling whitelist (its config accepts entity ids) or document it; Vampirism and Werewolves own senses have the same issue.

### I19. Jade Addons and identity: Jade shows the real name over a disguise

- **Priority / effort:** LOW / S
- **Mods:** Jade Addons (`jadeaddons`)
- **How:** Jade plugin API (already linked), `IEntityComponentProvider` override for players in a creature/mimic form
- **Licence:** Jade CC-BY-NC-SA (API use only), Jade Addons ARR
- **What:** compat/jade has only the blood and cocoon lines. A player in a mimic or creature form or a disguise still shows the player's name and health in Jade (and Jade Addons); provide a provider that hides name/health or shows the form name when `looksHuman` is false.

### I20. Automated harvest / mob automation touching our crops, bosses and NPCs (Create, Industrial Foregoing, Cyclic, Mob Grinding Utils, Supplementaries cage)

- **Priority / effort:** LOW / S
- **Mods:** Create (`create`), Industrial Foregoing (`industrialforegoing`), Cyclic (`cyclic`), Mob Grinding Utils (`mob_grinding_utils`), Supplementaries (`supplementaries`)
- **How:** item/block tags + entity tags; no mixin
- **Licence:** MIT/ARR mix; ids only
- **What:** Vervain, wolfsbane and garlic crops are in no harvest tags for Create harvesters, Industrial Foregoing plant gatherers or Cyclic, and wolfsbane's touch rule is bypassed by a machine. Mob Crusher, Mob Grinding Utils' absorption hopper, Create fans/saws and Supplementaries' cage/jar can kill or capture named NPC pack members and bosses, bypassing line death and pack rules. Add crop tags and a no-capture/no-grind entity tag (`supernatural_mobs`).

### I21. AlmostUnified recipe rewriting of our ingredients (silver ingots)

- **Priority / effort:** LOW / S
- **Mods:** AlmostUnified (`almostunified`)
- **How:** datapack: AlmostUnified ignore list or use our `silver_ingots` tag in every recipe
- **Licence:** ARR (config only)
- **What:** AlmostUnified replaces `werewolves:silver_ingot` style ingredients/results of any recipe with the pack's preferred silver; `silver_dagger` already uses `supernaturalbloodlines:silver_ingots`, but the ring, moonstone and rite recipes name `werewolves:silver_ingot` directly. Use the tag everywhere or add our namespace to the ignore list.

### I22. Bounties for supernatural targets (Bountiful, Bountiful NPC)

- **Priority / effort:** LOW / S
- **Mods:** Bountiful (`bountiful`), Bountiful Npc (`bountiful_npc`)
- **How:** datapack: bounty definitions
- **Licence:** Bountiful GPL-3 (data only)
- **What:** Bounty boards give kill/gather quests; add bounties for vampire/werewolf NPC pack members, Hunter marks, Mountain Ash/vervain/wolfsbane gathering. Pure data.

### I23. Gravestone and our deaths (Resurrection Ring, final death, hunter body)

- **Priority / effort:** LOW / S
- **Mods:** Gravestone Mod (`gravestone`), Gravestone Curios Compatibility (`gravestonecurioscompat`)
- **How:** Gravestone events/tags + Curios compat already installed (`gravestonecurioscompat`)
- **Licence:** Gravestone ARR (events only)
- **What:** On death Gravestone moves inventory and Curios items into a grave; a Resurrection Ring charge and a Rip Heart/Give up final death must still resolve first (FinalDeath runs at LOW/LOWEST), and rings in the grave must keep their `BOUND_TO` owner. `gravestone:player_ghost` is tagged undead in the pack: our hunter/species rules must not treat it as an NPC.

### I24. Chat Heads / SkinRestorer / Essential show the real skin and name

- **Priority / effort:** LOW / S
- **Mods:** Chat Heads (`chat_heads`), SkinRestorer (`skinrestorer`), Essential (`essential`)
- **How:** client config / docs; no mixin
- **Licence:** Chat Heads MPL, SkinRestorer MIT, Essential proprietary
- **What:** Chat Heads draws the real skin next to chat lines, SkinRestorer and Essential change what skin other clients see: the Appearance Studio and Mimicry never change the skin, so these show the truth. Document it as a pack decision.

### I25. Jade/JEI-adjacent lookup mods: JEED, Legendary Tooltips, Just Enough Resources, Just Enough Advancements

- **Priority / effort:** LOW / S
- **Mods:** Just Enough Effects Descriptions (`jeed`), Legendary Tooltips (`legendarytooltips`), Just Enough Resources (`jeresources`), Just Enough Advancements (`jea`)
- **How:** lang keys / data; JER plugin optional
- **Licence:** LGPL/ARR/MIT
- **What:** JEED shows our MobEffect descriptions only when `effect.<ns>.<id>.description` exists; Legendary Tooltips can frame our rings and the Cure with a per-item `legendarytooltips` data file; JER lists our blood drops if we add a plugin; JEA reads our advancements (hunter and supernatural ladders). All optional polish.

### I26. Tensura addon main-screen mixins vs our hub tab and the vanilla inventory buttons

- **Priority / effort:** LOW / S
- **Mods:** recipeessentials mod (`recipeessentials`), Inventory Essentials (`inventoryessentials`), Quark (`quark`)
- **How:** ScreenEvent.Init.Post layout checks; no mixin
- **Licence:** various
- **What:** Beyond the audited Tensura addons, Recipe Essentials adds inventory/recipe-book buttons, Inventory Essentials and Quark add sort/transfer buttons and Accessories adds its own: our hub opener and the Tensura-menu tab (`TensuraMenuTab`, `VampirismButton`) are placed with `ScreenEvent.Init.Post`, so a fixed pixel offset can land on top of one of them. Query `Screen.children()` for free space instead of fixed offsets.

### Already compatible: the gaps that remain

- Sophisticated Backpacks / Core (being built): include `I4` (Touch/Charter see the backpack content) and its magnet/pickup upgrades.
- Curios, Accessories: `I3`, `I4`.
- Better Combat: `I13`. Open Parties and Claims: `I14`. Jade: `I19`.
- Enhanced Celestials 2 (Core, Default Lunar Events, Shaders): `I8` (day length, Chaos Moon as another source).
- Tensura + addons: `I5` (Rebalanced core, Re:Zero), `I16`/`I17` (HUD, food), `I4` (Tensura Backpack Expansion is a worn backpack).
- JEI: a JEI plugin already exists; the pack has no EMI/REI, so nothing else is needed.

## 4. Decisions on mods the owner listed or asked about

| Question | Answer |
|---|---|
| Other backpack/storage mods | Only Sophisticated (Backpacks, Core, Storage, Create integration) and Tensura Backpack Expansion (which makes them worn). Ender Storage has no worn form. Everything covered by `I4`. |
| Other magnet/pickup | Sophisticated magnet upgrade, Artifacts magnetism effect (Item entity mixin, still fires the pickup event), Item Collectors (to a chest), Gravestone (grave retrieval, no pickup event). Only the backpack magnet and Gravestone need work (I4, I23). |
| Food / diet mods (hybrid hunger) | None in the pack (no Farmer's Delight, no Pam's). Only FoodData mixins of Tensura, Ascension, Alex's Caves, Cataclysm, Artifacts: I17. |
| Seasons (sun) | Serene Seasons, Serene Seasons Plus, Better Days: I8. Seasons change crops, not sunlight; the day-length change is the sun issue. |
| Weapon mods (silver / white oak tags) | Silver: Tensura silver swords (already in `silver_blades`), Create crushed silver, Iron Furnaces silver furnace (no weapon). No white oak items anywhere. Nothing to add. |
| Armor/trinket slot mods | Curios, Accessories, Compat Layer, Accessorify, Elytra Slot, Create Jetpack Curios, Mekanism Curios, Gravestone Curios: I3, I4. |
| Minimap / waypoint | Xaero Minimap, World Map, XaeroPlus, Waystones2Waypoints, Ping to Map, Compass to Map, Ping Wheel: I12. |
| Damage / HUD mods | No damage-number mod. HUD: BetterF3, Jade, Overflowing Bars (disabled), Pick Up Notifier, Advancement Plaques: I16. |
| Mob mods (blood values, classification) | Alex's Mobs/Caves, Cataclysm, Mowzie's, Friends&Foes, Creeper/Golem/Enderman Overhaul, Mutant Monsters, Born in Chaos, Graveyard, Twilight Forest, Aether, Sea Dwellers, Realm RPG: I1 (bosses), I6 (blood and prey). |
| Dimension / structure mods | Aether, Deep Aether, Twilight Forest, Ad Astra (+structures), Alex's Caves, Deeper and Darker, Cataclysm, Graveyard, 12 YUNG's, Terralith, Tectonic, Towns and Towers, Create Structures Arise: sun rule I7, bosses I1. White oak, Mountain Ash and the Hale house use `#minecraft:is_forest` / `is_taiga`; Terralith and Tectonic follow vanilla tags, so no work; Twilight Forest forest biomes are not tagged `is_forest` (our Mountain Ash will not generate there; Enchanted's rowan does). |
| Recipe viewers EMI/REI | Not in the pack (JEI only). |
| Quest mods (FTB Quests) | Not in the pack. Bountiful (+ NPC) is the only quest-like mod: I22. Tensura "prestige quests" data packs are SlimeThroneExtras' own. |
| Create (fluid blood) | Create 6.0.10 + addons only as tech; no blood interaction exists. Vampirism blood fluid + Create spouts is a possible later item, not needed now. |
| Farming / cooking | No cooking mod. Crop harvesters (Create, Industrial Foregoing, Cyclic): I20. |
| FTB chunks/claims | Not in the pack; Open Parties and Claims is: I14. |
| Voice chat | Simple Voice Chat + Voice Physics + Simple Radio: I10. |
| Emotes/animations | Quark emotes (config folder `quark_emotes`), Player Animator, Not Enough Animations, WATUT: I2. |
| Shaders / rendering | Iris 1.8.14 + Sodium 0.8.13 + Sodium Extra, ImmediatelyFast, 7 shader packs (Complementary Reimagined/Unbound, Solas, Photon, Sildur's Vibrant, MakeUp Ultra Fast, Amethyst Horizon/Shaders): our custom render types, glowing eyes and outlines need one shader pass; EC2 Shaders and Ascension Core also mix the renderer. Listed under I2/I16, MED. |
| Performance mods | Sodium/Iris/ImmediatelyFast/Entity Culling/More Culling/ModernFix/FerriteCore/Lithium: render and culling items I2, I16, I18. Lithium/ModernFix patches of AI and chunk code touch none of our targets (mixin list scanned). |
| Tags / compat libs | AttributeFix and MaxHealthFix help (our max-health/attribute bonuses are not clipped); Almost Unified: I21. |

## 5. Full inventory (414 jars)

Columns: mod id, name, version, short purpose (from `neoforge.mods.toml`), verdict. Verdict codes: `COMPAT` already has compat (the text says where), `COMPAT + gap Ix` has compat but item Ix is open, `SENSE-H/M/L (Ix)` makes sense (priority H/M/L, item numbers in section 3), `NO`.

### Tensura, its addons and the Re:Zero / Infinity / Sage family (35)

| id | name | version | purpose | verdict |
|---|---|---|---|---|
| `ancient_artifacts` | Ancient Artifacts | 1.0.0 | Tensura addon: ancient artifacts / unique gear | COMPAT - audited in docs/compat/tensura-addons.md |
| `ascension` | Ascension | 1.0.0 | An addon mod for the Tensura mod on NeoForge 1.21.1 | COMPAT + gap I17 - audited + hub opener |
| `ascensioncore` | Ascension Core | 1.0.0 | Shared render and UI library for Ascension and Celestial Moons (shader FX, banners, sky registr | NO |
| `fennix_a_t_combat` | Artifact x Tensura | 1.2.1 | Artifacts and Tensura compatibility: umbrella sunlight protection, racial accessory bonuses, ma | COMPAT - audited (sun hook reached by reflection) |
| `foxboss` | Fox Boss | 1.1.1 | More Bosses for Tensura | COMPAT + gap I16 - audited (snap_immune) |
| `foxboss_leon_cromwell` | Fox Boss: Leon Cromwell | 1.0.3 | Adds Leon Cromwell as a boss to Tensura. | COMPAT + gap I16 - audited (snap_immune) |
| `gearevolution` | Tensura: Gear Evolution | 1.3.0 | Your gear grows with you. Weapons, armor and tools earn EP as you fight and mine, and once an i | COMPAT - audited |
| `greatsage` | Great Sage | 0.0.7.1 | An addon for Tensura: Reincarnated that gives the Great Sage its voice. Every skill you unlock  | COMPAT + gap I16 - hud: Great Sage keys and slot 3 (HudKeysDefaultsTest) |
| `infinity` | Infinity Stones (Tensura Edition) | 1.1.2 | The six Infinity Stones, each with its own power tree, a radial power wheel (H) and the Infinit | COMPAT - hud: Infinity Stones wheel (reflection) + setting |
| `mysticism` | Tensura: Mysticism | 2.2.1 | An expanded world of Tensura: Reincarnated awaits you! Dive into the popular addon you know and | COMPAT - audited (soul-energy grant fix) |
| `rezero_tensura` | Re:Zero Tensura | 1.0.0 | Re:Zero Tensura description. | COMPAT + gap I5 - audited (FinalDeath fix) |
| `rezerodeath` | ReZeroDeath | 1.0.1-1.21.1 | Adds the Re:Zero respawn sound | SENSE-M (I5) - FinalDeath must beat every other death-saver (totem mods, Re:Zero death) |
| `stextras` | SlimeThroneExtras | 2.1.4 |  | COMPAT - audited |
| `tensura` | Tensura: Reincarnated | 2.0.1.5 | TenSura:Reincarnated is a mod about bringing the popular Japanese media 'That Time I Got Reinca | COMPAT + gap I17 - part vampirismTensura/speciesTensura/raceMerge etc. (mixins, docs/mixins.md) |
| `tensura_better_subs` | Tensura: Better Subordinates | 1.2.4 | Expands the list of skills obtainable by subordinates. | COMPAT - audited |
| `tensura_boss_structure` | Tensura Boss Structure | 1.0.3.3 | Adds custom boss structures for Tensura mod. | COMPAT - audited |
| `tensura_cataclysm_addon` | Tensura Cataclysm Addon | 1.2.2 | Tensura existence values, armor growth, boss defenses, damage compatibility and configurable El | COMPAT - audited |
| `tensura_compat_bosses_rise` | Tensura Compat: Bosses'Rise | 1.2.3 | Tensura mob profiles and extracted Bosses'Rise integrations. | COMPAT - audited |
| `tensura_compat_mowzies_mobs` | Tensura Compat Mowzie's Mobs | 1.1.1 | Tensura mob profiles and extracted Mowzie's Mobs integrations. | COMPAT - audited |
| `tensura_kumodesu` | TensuraKumodesu | 2.0.3-1.21.1-HOTFIX2 |  | COMPAT - audited + HumanificationHook |
| `tensura_magic_growth` | Tensura Magic Growth | 1.0.6 | Adds environmental magicule growth, magic ore progression, and high-magicule mob upgrades for T | COMPAT - audited + hub opener |
| `tensura_magicule_engineering` | Tensura: Magicule Engineering | 1.3 | Machines that put a player's magicule (from Tensura) to work. The Magicule Infuser spends store | COMPAT - audited |
| `tensura_neb` | TenSura: Not Enough Bosses | 2.0.0.3 | Official Addon to add more bosses for Tensura: Reincarnated. | COMPAT - audited |
| `tensura_opac` | TenSura Compat: Open Parties and Claims | 2.0.0.0 | Compatibility mod to bridge Tensura:Reincarnated and Open Parties and Claims. | COMPAT - audited |
| `tensura_rebalanced_combined` | Tensura: Rebalanced (combined) | 3.2.18 | Locator that loads 24 balance modules for Tensura and addons | COMPAT + gap I5 - audited (env damage note) |
| `tensura_skill_books` | Skill Study Books | 2.2.3 | Configurable Tensura skill study books with server-authoritative random pools, precise per-entr | COMPAT - audited |
| `tensura_skillobtain` | tensura_skillobtain | 1.1 |  | COMPAT - audited |
| `tensura_trainer` | Tensura Skill Trainer | 2.0.5 | Sleek client-sided AFK skill auto-trainer for Tensura modpack. | COMPAT - audited (client only, never on a server) |
| `tensurabarriers` | Tensura: Barriers | 4.0.0 |  | COMPAT - audited |
| `tensurahorizons` | Tensura Horizons | 0.31 | A Tensura: Reincarnated add-on with 87 added race forms across 7 custom race families and expan | COMPAT + gap I16 - audited (apex ladder fix) |
| `tensuraslots` | Tensura Slots | 1.0.0 |  | NO - disabled in the pack (`.disabled`) |
| `tno_backpack_items` | Tensura Backpack Expansion | 1.0.9 | Adds five Tensura material backpack tiers with native Sophisticated Backpacks 3D rendering, upg | COMPAT + gap I4 - audited (Curios/Accessories back tag) |
| `tno_tensura_extras` | Tensura Extras | 1.0.3 | Adds the Teleport Magic Tube. | COMPAT - audited |
| `tr_unique_monsters` | TensuraUniqueMonsters | 1.0.2 |  | COMPAT - audited |
| `traddon` | TR Addon | 2.0.1 | TR Addon adds new content to Tensura Reincarnated mod. | COMPAT - audited |

### ManasCore / Enchanted / Modopedia (our hard dependencies) (4)

| id | name | version | purpose | verdict |
|---|---|---|---|---|
| `enchanted` | Enchanted | 4.2.7 | Witchcraft and Occultism based on real history and folklore. | COMPAT - rites, altar, species_rites (3 mixins), enchanted_curses |
| `manascore` | ManasCore | 4.0.0.2 | Utility and Core Library for Manas Mods | COMPAT - race/skill API (RaceInstanceMixin, ReincarnationMenuMixin) |
| `modopedia` | Modopedia | 1.1.11 | Data-driven, user-friendly documentation. | COMPAT - artifacts part: worn Art of Witchcraft book; hub |
| `stateobserver` | StateObserver | 1.6.4 | Observing blockstate changes over a large area without a performance hit. | COMPAT - Enchanted runtime dependency |

### Curios, Accessories and wearable slots (15)

| id | name | version | purpose | verdict |
|---|---|---|---|---|
| `accessories` | Accessories | 1.1.0-beta.54+1.21.1 | A extendable and data-driven Accessory Mod for Minecraft. | COMPAT + gap I3 - artifacts part: reflection (AccessoriesSlots, AccessoriesRingRenderer) |
| `accessories_compat_layer` | Accessories Compatibility Layer | 0.1.13 | Modifies commonly used Accessory API's to work with Accessories, unifying a modpack under one A | SENSE-H (I3) - Accessories Compatibility Layer + Curios in the same pack (known crash pair) and double ri |
| `accessorify` | Accessorify | 2.3.6 | Makes some vanilla items more useful using the Accessories API | SENSE-H (I4) - Things a player carries that Touch weaknesses and the Charter guard do not see (backpacks, |
| `aeronautics_curios_compat` | Create Aeronautics Curios Compat | 2.0 | Adds Curios slot and rendering support to the Create Aeronautics Aviator Goggles, and remote Li | NO |
| `artifacts` | Artifacts | 13.2.5 | Adds various new powerful uncraftable items to make exploration a bit more interesting | SENSE-M (I17) - Hunger / food bar owners: Tensura, Ascension, Alex's Caves, Cataclysm, Artifacts |
| `bhc` | Baubley Heart Canisters | 1.21.1-1.6.0 | Heart Canisters for Curios, enjoy! :D | NO |
| `caelus` | Caelus API | 7.0.1+1.21.1 | An API to provide developers access to the elytra's fall flying mechanics through an entity att | NO |
| `charmofundying` | Charm of Undying | 9.1.0+1.21.1 | Adds accessory support for the Totem of Undying, so you don't have to be holding it. | SENSE-M (I5) - FinalDeath must beat every other death-saver (totem mods, Re:Zero death) |
| `create_jetpack_curios` | Create: Jetpack Curios | 1.2.0 | Use backtanks and jetpacks in your back curios/trinket slot. | NO |
| `curios` | Curios API | 9.6.1+1.21.1 | A flexible and expandable accessory/equipment API for users and developers. | COMPAT + gap I3 - artifacts part: rings in a Curios slot (CuriosSlots, RingRenderers) |
| `elytraslot` | Elytra Slot | 9.0.2+1.21.1 | Adds an accessory slot for the elytra, so you can fly and wear chest armor at the same time. | NO |
| `gravestonecurioscompat` | Gravestone Curios Compatibility | 4.2.1 | Adds compatibility between Gravestone and Curios | SENSE-L (I23) - Gravestone and our deaths (Resurrection Ring, final death, hunter body) |
| `mekanismcurios` | Mekanism Curios | 1.2.1 | Integrate some Mekanism items with Curios. | NO |
| `tdelytraslotcompat` | TDElytraSlotCompat | 1.0.0 | Fixes Soul Elytra boost cooldown access in Elytra Slot for Deeper and Darker 1.4.1. | NO |
| `voidtotem` | Void Totem | 4.0.0 | A totem that prevents you from dying in the void. | SENSE-M (I5) - FinalDeath must beat every other death-saver (totem mods, Re:Zero death) |

### Storage, backpacks and item movement (20)

| id | name | version | purpose | verdict |
|---|---|---|---|---|
| `chunkloaders` | Chunk Loaders | 1.2.9 | Chunk Loaders allows you to keep chunks loaded with different tiers of chunk loaders! | NO |
| `clumps` | Clumps | 19.0.0.1 | Clumps xp orbs together. | NO |
| `constructionwand` | Construction Wands Revived | 4.0.14 | Construction Wands make building easier! | NO |
| `easyshulkerboxes` | Easy Shulker Boxes | 21.1.3 | Supercharge shulkes boxes, bundles and backpacks! Fully useable in your inventory with many int | NO |
| `elevatorid` | ElevatorMod | 1.21.1-1.11.4 | Simple port of the elevator from OpenBlocks to 1.8+ | NO |
| `enderstorage` | EnderStorage | 2.13.0.191 | Stores your stuff in the END! Credits: Ecu - original idea, design, chest and pouch texture Ros | NO |
| `getittogetherdrops` | Get It Together, Drops! | 1.21.5-1.4 | Adds configuration options for defining how dropped items should combine. | NO |
| `gravestone` | Gravestone Mod | 1.21.1-1.0.40 | Places a gravestone with your inventory items inside when you die | SENSE-L (I23) - Gravestone and our deaths (Resurrection Ring, final death, hunter body) |
| `ironfurnaces` | Iron Furnaces | 4.3.2 | IronFurnaces introduces a selection of metal furnaces, offering different tiers to fulfill your | NO |
| `itemcollectors` | Item Collectors | 1.1.10 | Item Collectors adds Collectors which collect items in a specified range! Item Collectors range | NO |
| `magnumtorch` | Magnum Torch | 21.1.1 | Powerful torches to prevent mob spawns around your home in a large area. | NO |
| `oreexcavation` | OreExcavation | 1.16.43 | Allows players to mine whole veins of ore, cut down entire trees in one go. Simple and easy to  | NO |
| `pigpen` | PigPen | 21.1.5 | The classic Pig Pen Cipher now in Minecraft! | NO |
| `sophisticated_jei_index` | Sophisticated JEI Index | 1.2.4 | JEI Index Upgrade for Sophisticated Backpacks. When installed, allows JEI recipe transfer to us | NO |
| `sophisticatedbackpacks` | Sophisticated Backpacks | 3.26.25 | Fancy and functional backpacks. | COMPAT + gap I4 - IN PROGRESS (being built now) |
| `sophisticatedcore` | Sophisticated Core | 1.5.46 | A library / shared functionality mod for Sophisticated Storage and Backpacks | COMPAT - IN PROGRESS (Sophisticated Backpacks work) |
| `sophisticatedstorage` | Sophisticated Storage | 1.6.27 | Fancy and functional storage containers. | NO |
| `sophisticatedstoragecreateintegration` | Sophisticated Storage Create Integration | 0.1.25 | Full Featured Sophisticated Storage on Create Contraptions | NO |
| `tbouncepad` | TinkersBouncePad | 1.6.0 | This mod adds an updated version of the Bounce Pad from Tinkers Construct 1.6.4 | NO |
| `wirelesschargers` | Wireless Chargers | 1.0.9+a | Wireless Chargers adds chargers which can charge nearby blocks and players! | NO |

### Rendering, shaders, animation and skins (client) (36)

| id | name | version | purpose | verdict |
|---|---|---|---|---|
| `ambientsounds` | AmbientSounds | 6.3.11 | Expands minecraft's ambient sounds. | NO |
| `animal_armor_trims` | Animal Armor Trims | 2.3.1 | Now you can add trims to horse and wolf armor! | NO |
| `astranoptimisation` | Astran Optimisation | 1.0.0 | ░█████╗░░██████╗████████╗██████╗░░█████╗░███╗░░██╗██╗░██████╗ ███╗░░░███╗░█████╗░██████╗░░█████ | SENSE-M (I18) - Entity culling hides hunter sense / glowing outlines |
| `chat_heads` | Chat Heads | 0.15.7 | See who are you chatting with! This mod adds player heads next to their chat messages. | SENSE-L (I24) - Chat Heads / SkinRestorer / Essential show the real skin and name |
| `chipped` | Chipped | 4.0.2 | Every block needs a friend! | NO |
| `connectedglass` | Connected Glass | 1.1.14 | Connected Glass adds new types of glass with connecting textures! | NO |
| `continuity` | Continuity | 3.0.0+1.21.neoforge | Continuity is a Fabric mod that allows resource packs that use the OptiFine connected textures  | NO |
| `diagonalfences` | Diagonal Fences | 21.1.1 | Fences connecting diagonally? Wait. That's illegal. | NO |
| `diagonalwalls` | Diagonal Walls | 21.1.2 | The missing diagonal blocks are here! After all these years. Finally, you have them all. | NO |
| `diagonalwindows` | Diagonal Windows | 21.1.1 | Now windows are connecting diagonally, too?! This is getting out of hand! | NO |
| `entity_model_features` | Entity Model Features | 3.3.15 | This is an expansion of the ETF mod, it adds support for OptiFine format Custom Entity Model (C | SENSE-H (I2) - Player-renderer stack: EMF/ETF (+ Fresh Animations packs), Not Enough Animations, Player A |
| `entity_texture_features` | Entity Texture Features | 7.2.8 | Adds support for resource-pack driven features for entity textures including some OptiFine feat | SENSE-H (I2) - Player-renderer stack: EMF/ETF (+ Fresh Animations packs), Not Enough Animations, Player A |
| `entityculling` | EntityCulling | 1.12.2 | This mod uses async path-tracing to hide Tiles/Entities that are not visible. | SENSE-M (I18) - Entity culling hides hunter sense / glowing outlines |
| `essential` | Essential | 1.5.2.1 | Friends / skin / cosmetics / world-host client mod | SENSE-L (I24) - Chat Heads / SkinRestorer / Essential show the real skin and name |
| `farsight_view` | Farsight mod | 5.8 | Simple efficient mod to yield higher view distances on client side, regardless of serverside se | NO |
| `fusion` | Fusion | 1.3.17 | Fusion allows resource packs to use additional texture and model types such as connected textur | NO |
| `fzzy_config` | Fzzy Config | 0.7.7+fix1+1.21+neoforge | Configuration engine with automatic GUI generation, client-server syncing, powerful validation  | NO |
| `immediatelyfast` | ImmediatelyFast | 1.6.15+1.21.1 | Speed up and optimize immediate mode rendering in Minecraft | SENSE-M (I16) - Boss bar and HUD stack: Enhanced Boss Bars pack, BOMD/Aether overlays, BetterF3, Immediate |
| `iris` | Iris | 1.8.14-beta.1+mc1.21.1 | Iris is a modern shaders mod for Minecraft intended to be compatible with existing OptiFine sha | NO |
| `lambdynlights` | LambDynamicLights | 4.8.11+1.21.1 | The most feature-complete dynamic lighting mod. | NO |
| `moreculling` | More Culling | 1.0.11 | Processes main resources. | SENSE-M (I18) - Entity culling hides hunter sense / glowing outlines |
| `notenoughanimations` | NotEnoughAnimations | 1.12.7 | Adding and improving animations in Third-Person. | SENSE-H (I2) - Player-renderer stack: EMF/ETF (+ Fresh Animations packs), Not Enough Animations, Player A |
| `playeranimator` | Player Animator | 2.0.4+1.21.1 | A lightweight library to easily animate the player | SENSE-H (I2) - Player-renderer stack: EMF/ETF (+ Fresh Animations packs), Not Enough Animations, Player A |
| `rechiseled` | Rechiseled | 1.2.6 | Rechiseled allows you to exchange between various decorative blocks! | NO |
| `rechiseled_chipped` | Rechiseled: Chipped | 1.3 | Adds a scrollbar to Rechiseled and integrates Chipped blocks into the Rechiseled Chiseling menu | NO |
| `rechiseledae2` | Rechiseled: AE2 | 1.1.0 | Adds rechiseled variants of blocks from Applied Energistics 2. | NO |
| `skinlayers3d` | 3d-Skin-Layers | 1.11.4 | Renders the player skin layer in 3d | SENSE-H (I2) - Player-renderer stack: EMF/ETF (+ Fresh Animations packs), Not Enough Animations, Player A |
| `skinrestorer` | SkinRestorer | 2.11.1+1.21-neoforge | A server-side mod for managing skins. | SENSE-L (I24) - Chat Heads / SkinRestorer / Essential show the real skin and name |
| `sodium` | Sodium | 0.8.13+mc1.21.1 | Sodium is a powerful rendering engine for Minecraft which improves frame rates and reduces lag  | NO |
| `sodium_extra` | Sodium Extra | 0.9.5+mc1.21.1 | Features that shouldn't be in Sodium. | NO |
| `sodiumextras` | Sodium Extras | 1.0.7 | Collection of performance improvements and QOL features for Sodium | NO |
| `sound_physics_remastered` | Sound Physics Remastered | 1.21.1-1.5.2 | Provides realistic sound attenuation, reverberation, and absorption through blocks. | NO |
| `sounds` | Sounds | 2.4.22+lts | A highly configurable sound overhaul mod that adds new sound effects while improving vanilla so | NO |
| `subtle_effects` | Subtle Effects | 1.15.3 | Adding many new subtle details through particles and a few sounds | SENSE-H (I2) - Player-renderer stack: EMF/ETF (+ Fresh Animations packs), Not Enough Animations, Player A |
| `vc_audio_distance` | Voice Physics | 2.12.7 | Shapes how Simple Voice Chat voices fade with distance and muffles them through walls, with ech | SENSE-M (I10) - Voice chat: silence, animal forms and the dying/snapped/cocoon states |
| `watut` | What Are They Up To | 1.21.0-1.2.7 | Lets you see if players are typing, in a GUI, idle, with cool ingame visuals | SENSE-H (I2) - Player-renderer stack: EMF/ETF (+ Fresh Animations packs), Not Enough Animations, Player A |

### HUD, maps, waypoints, tooltips and chat (client) (26)

| id | name | version | purpose | verdict |
|---|---|---|---|---|
| `advancementplaques` | Advancement Plaques | 1.6.8 | Replaces standard advancement toasts with fancy plaques. | NO |
| `beautifiedchatclient` | Beautified Chat Client | 4.0 | A highly configurable mod to change the style and colour of incoming chat messages on the clien | NO |
| `betteradvancements` | Better Advancements | 0.4.3.21 | Improvements to the advancements screen. | NO |
| `betterf3` | BetterF3 | 11.0.3 | Better F3 for Minecraft NeoForge Replaces Minecraft's original debug HUD with a highly customiz | SENSE-M (I16) - Boss bar and HUD stack: Enhanced Boss Bars pack, BOMD/Aether overlays, BetterF3, Immediate |
| `betterpingdisplay` | Better Ping Display | 1.1 | Shows the actual ping number instead of just bars in the player list. | NO |
| `clickadv` | Clickable Advancements mod | 3.8 | Clickable Advancements lets you click on advancements in chat | NO |
| `compasstomapxaeros` | Compass to Map: Xaero's Minimap & Explor | 0.1.3 | Auto-register found structures (Explorer's Compass) and/or biomes (Nature's Compass) as permane | SENSE-M (I12) - Minimaps and pings leak hidden state (Xaero radar, Ping Wheel, Xaero add-ons) |
| `controlling` | Controlling | 19.0.7 | Adds the ability to search for keybinds using their name in the KeyBinding menu, this allows pl | COMPAT + gap I16 - hud KeyHiding clears Controlling's allEntries (checked 19.0.5; pack has 19.0.7) |
| `dimensionviewer` | Dimension Viewer | 2.2.1 | Adds the dimension that a user is currently in to the tab menu and chat name for easy access. T | NO |
| `explorerscompass` | Explorer's Compass Enhance | 1.21.1-neoforge-2.0.01 | Search for and locate structures anywhere in the world. | NO |
| `explorerscompass` | Explorer's Compass | 1.21.1-3.4.0-neoforge | Search for and locate structures anywhere in the world. | NO |
| `inventoryessentials` | Inventory Essentials | 21.1.20 | Basic inventory tweaks. Lightweight and compatible. | SENSE-L (I26) - Tensura addon main-screen mixins vs our hub tab and the vanilla inventory buttons |
| `jade` | Jade | 1.21.1-NeoForge-15.10.6 | Shows what you are looking at (tooltips for blocks and entities) | COMPAT + gap I19 - compat/jade: blood and cocoon lines |
| `jadeaddons` | Jade Addons | 1.21.1-NeoForge-6.1.2 | Jade additional mod supports | SENSE-L (I19) - Jade Addons and identity: Jade shows the real name over a disguise |
| `mod_menu` | Better ModList | 21.1.5 | Enhances neoforge's mods screen. unofficial port of Mod Menu | NO |
| `naturescompass` | Nature's Compass | 1.21.1-3.4.0-neoforge | Search for a biome and get information about it. | NO |
| `overflowingbars` | Overflowing Bars | 21.1.1 | Expand health, armor and armor toughness bars beyond vanilla. Nice and compact without confusin | NO - disabled in the pack (`.disabled`) |
| `pickupnotifier` | Pick Up Notifier | 21.1.1 | Be notified about all the things you've just collected. | NO |
| `pingtomapxaeros` | Ping to Map: Xaero's Minimap & Ping Whee | 1.1.2 | Pop a temporary Xaero's Minimap waypoint when a teammate (or yourself) pings a location with Pi | SENSE-M (I12) - Minimaps and pings leak hidden state (Xaero radar, Ping Wheel, Xaero add-ons) |
| `pingwheel` | Ping Wheel | 1.12.2 | Mark locations similar to the ping mechanism found in modern co-op multiplayer games. | SENSE-M (I12) - Minimaps and pings leak hidden state (Xaero radar, Ping Wheel, Xaero add-ons) |
| `structurecompass` | Structure Compass Mod | 1.21.1-4.2.1 | Adds a compass that can locate structures | NO |
| `travelerstitles` | Traveler's Titles | 1.21.1-NeoForge-5.1.3 | Epic, RPG-like titles when entering biomes & dimensions | NO |
| `w2w2` | Waystones2Waypoints2 | 2.1.0 | Creates a Xaero's Minimap waypoint when a player activates a Waystone. | SENSE-M (I12) - Minimaps and pings leak hidden state (Xaero radar, Ping Wheel, Xaero add-ons) |
| `xaerominimap` | Xaero's Minimap | 26.6.0 | The most vanilla-looking minimap for Minecraft. | SENSE-M (I12) - Minimaps and pings leak hidden state (Xaero radar, Ping Wheel, Xaero add-ons) |
| `xaeroplus` | XaeroPlus | 2.37.2 | Xaero WorldMap / Minimap Extra Features | SENSE-M (I12) - Minimaps and pings leak hidden state (Xaero radar, Ping Wheel, Xaero add-ons) |
| `xaeroworldmap` | Xaero's World Map | 1.47.0 | A self-writing fullscreen map which also works as an add-on to Xaero's Minimap. | SENSE-M (I12) - Minimaps and pings leak hidden state (Xaero radar, Ping Wheel, Xaero add-ons) |

### Claims, parties and multiplayer (10)

| id | name | version | purpose | verdict |
|---|---|---|---|---|
| `globalpacks` | Global Packs | 21.0.6 |  | NO |
| `opacpvp` | Open Parties PvP Support | 1.0.0 | Open Parties and Claims PvP toggle support | SENSE-M (I14) - Open Parties and Claims: version drift and claims vs duels, Alpha Trial, bosses, rites |
| `openpartiesandclaims` | Open Parties and Claims: Team Claims | 1.7.0+opac.0.32.7 | This mod adds the ability to claim and to forceload world chunks, as well as create and manage  | COMPAT + gap I14 - OPAC Team Claims (same link) |
| `openpartiesandclaims` | Open Parties and Claims | 0.34.1 | This mod adds the ability to claim and to forceload world chunks, as well as create and manage  | COMPAT + gap I14 - pack-to-party link (OpacBackend, reflection) |
| `opentogether` | Open Together | 21.1.2 | Open matching double doors, trapdoors, and fence gates with a single click. | NO |
| `simpleradio` | Simple Radio | 1.21.1-4.6.7.10 | Adds a simple radio item for the Simple Voice Chat mod! | SENSE-M (I10) - Voice chat: silence, animal forms and the dying/snapped/cocoon states |
| `voicechat` | Simple Voice Chat | 1.21.1-2.6.22 | A working voice chat in Minecraft! | SENSE-M (I10) - Voice chat: silence, animal forms and the dying/snapped/cocoon states |
| `w2pets` | Waystones Teleport Pets | 1.2-neoforge-1.21.1 | Make all your pets teleport with a Waystone without need to attach them to a lead first. | SENSE-M (I15) - Waystones teleport out of boss fights, rites and Mountain Ash circles |
| `waystones` | Waystones | 21.1.48 | Teleport back to activated waystones. For Survival, Adventure or Servers. | SENSE-M (I15) - Waystones teleport out of boss fights, rites and Mountain Ash circles |
| `waystonessable` | WaystonesSable | 1.0.7 | A compatibility mod that allows Waystones to work properly within Sable's SubLevel system. Fixe | SENSE-M (I9) - Sable sub-levels (airships, Create Aeronautics) and sky/position checks |

### Mobs, bosses and creature overhauls (19)

| id | name | version | purpose | verdict |
|---|---|---|---|---|
| `alexsmobs` | Alex's Mobs | 1.22.17 | New, original, engaging, and aesthetic mobs for Minecraft. | SENSE-H (I1,I6) - Mimicry / Copied Abilities must not copy other mods' bosses; copy draw for non-GeckoLib cr |
| `beekeeperhut` | Friends&Foes - Beekeeper Hut | 3.0.4 | An addon for the Friends&Foes mod, adding a beekeeper hut structure. | NO |
| `block_factorys_bosses` | Bosses'Rise | 2.1.2 | The Minecraft Bosses'Rise introduces a variety of new world bosses to the game, each with uniqu | SENSE-H (I1) - Mimicry / Copied Abilities must not copy other mods' bosses; copy draw for non-GeckoLib cr |
| `born_in_chaos_v1` | Born in Chaos | 1.7.6 | Adds a lot of hostile mobs, with their own characteristics that can complicate your survival | SENSE-H (I1) - Mimicry / Copied Abilities must not copy other mods' bosses; copy draw for non-GeckoLib cr |
| `bosses_of_mass_destruction` | Bosses of Mass Destruction | 1.3.3 | Adds high threat mobs for players to take on. | SENSE-H (I1,I16) - Mimicry / Copied Abilities must not copy other mods' bosses; copy draw for non-GeckoLib cr |
| `bountiful` | Bountiful | 8.0.0-beta.2 | Bountiful adds bounty boards to the world. | SENSE-L (I22) - Bounties for supernatural targets (Bountiful, Bountiful NPC) |
| `bountiful_npc` | Bountiful Npc | 1.1.0 | Add Npc and a better Structure for Bountiful Mod | SENSE-L (I22) - Bounties for supernatural targets (Bountiful, Bountiful NPC) |
| `chaosawaken` | Born In Chaos: Chaos Awaken | 0.1.0 | BiC Addon... CHAOS! | SENSE-H (I1) - Mimicry / Copied Abilities must not copy other mods' bosses; copy draw for non-GeckoLib cr |
| `creeperoverhaul` | Creeper Overhaul | 4.0.6 | Creeper overhaul adds a variety of different biome-specific creeper types to your world, some f | SENSE-M (I6) - Blood values, "no blood" and "supernatural" classification for the pack's mobs; werewolf p |
| `endermanoverhaul` | Enderman Overhaul | 2.0.3 | Enderman Overhaul adds over 20 new enderman variants, each with their own sounds, models, and a | SENSE-M (I6) - Blood values, "no blood" and "supernatural" classification for the pack's mobs; werewolf p |
| `faunaengine` | FAUNA Engine | 1.3 | FAUNA Engine: an entity engine with a lot of features. | NO |
| `flowerymooblooms` | Friends&Foes - Flowery Mooblooms | 3.0.3 | An addon for the Friends&Foes mod, adding one moobloom variant for each flower. | SENSE-M (I6) - Blood values, "no blood" and "supernatural" classification for the pack's mobs; werewolf p |
| `friendsandfoes` | Friends&Foes | 5.0.6 | Adds outvoted and forgotten mobs from the mob vote, expanding on their original concepts and in | SENSE-M (I6) - Blood values, "no blood" and "supernatural" classification for the pack's mobs; werewolf p |
| `golemoverhaul` | Golem Overhaul | 1.1.1 | Golem overhaul adds awesome Golems! | SENSE-M (I6) - Blood values, "no blood" and "supernatural" classification for the pack's mobs; werewolf p |
| `mowziesmobs` | Mowzie's Mobs | 1.8.2 | Mowzie's Mobs adds a variety of high-quality fantasy creatures to your Minecraft world. | SENSE-H (I1,I6) - Mimicry / Copied Abilities must not copy other mods' bosses; copy draw for non-GeckoLib cr |
| `mutantmonsters` | Mutant Monsters | 21.1.1 | Mutant creatures and beasts to face off against. Will you triumph, or will you perish? | SENSE-M (I6) - Blood values, "no blood" and "supernatural" classification for the pack's mobs; werewolf p |
| `realmrpg_balloons` | [NoCube's] Realm RPG: Treasure Balloons | 1.0.0 | Adds treasure balloons, that occasionally fly past player. | NO |
| `realmrpg_skeletons` | Realm RPG: Fallen Adventurers | 1.1.0 | Adds skeletons wtih treasures around the world | SENSE-M (I6) - Blood values, "no blood" and "supernatural" classification for the pack's mobs; werewolf p |
| `villagertradingplus` | VillagersTradingPlus | 1.1.1+mc1.21.1 | A library that replaces Minecraft's villager trading with a datapack-driven system. Support: ht | NO |

### Dimensions, biomes and world generation (38)

| id | name | version | purpose | verdict |
|---|---|---|---|---|
| `aether` | The Aether | 1.5.10 | The Aether Team presents the original Aether mod! Up to date for modern Minecraft versions and  | SENSE-H (I1,I7,I16) - Mimicry / Copied Abilities must not copy other mods' bosses; copy draw for non-GeckoLib cr |
| `aether_emissivity` | Emissivity | 1.0.2 | Adds various emissive textures for the Aether's content. | NO - worldgen follows `#minecraft:is_forest`; no work |
| `aether_enhanced_extinguishing` | Enhanced Extinguishing | 1.0.0 | Improves the consistency of fire being disallowed in the Aether by adding new extinguished vari | NO - worldgen follows `#minecraft:is_forest`; no work |
| `aether_protect_your_moa` | Protect Your Moa | 1.0.0 | An addon centered around equipment for Moas, allowing them to be outfitted with chests and craf | NO - worldgen follows `#minecraft:is_forest`; no work |
| `alexscaves` | Alex's Caves | 2.0.10 | Explore new rare cave biomes hidden under the surface of the Overworld... | SENSE-H (I1,I17) - Mimicry / Copied Abilities must not copy other mods' bosses; copy draw for non-GeckoLib cr |
| `alexscavesbettercombat` | data | 1.0.1 | Better Combat weapon attributes for Alex's Caves weapons | SENSE-M (I13) - Better Combat attributes for our weapons (dagger, stakes) and its animation hooks |
| `berksforge` | Book of Dragons: Berk's Forge | 1.0.0 | An unofficial Book of Dragons addon from Berk's forge. Dragon scale armor that makes you firepr | NO - worldgen follows `#minecraft:is_forest`; no work |
| `bettercaves` | YUNG's Better Caves | 1.21.1-NeoForge-3.1.6 | A complete overhaul of Minecraft's cave generation! | NO - worldgen follows `#minecraft:is_forest`; no work |
| `betterdeserttemples` | YUNG's Better Desert Temples | 1.21.1-NeoForge-4.1.5 | A complete redesign of Minecraft's desert temples! | NO - worldgen follows `#minecraft:is_forest`; no work |
| `betterdungeons` | YUNG's Better Dungeons | 1.21.1-NeoForge-5.1.4 | A complete redesign of Minecraft's dungeons! | NO - worldgen follows `#minecraft:is_forest`; no work |
| `betterendisland` | YUNG's Better End Island | 1.21.1-NeoForge-3.1.2 | A complete redesign of the End island, making the Ender Dragon fight much more fun and interest | NO - worldgen follows `#minecraft:is_forest`; no work |
| `betterfortresses` | YUNG's Better Nether Fortresses | 1.21.1-NeoForge-3.1.5 | A complete redesign of Minecraft's Nether Fortresses! | NO - worldgen follows `#minecraft:is_forest`; no work |
| `betterjungletemples` | YUNG's Better Jungle Temples | 1.21.1-NeoForge-3.1.2 | A complete redesign of Minecraft's Jungle Temples! | NO - worldgen follows `#minecraft:is_forest`; no work |
| `bettermineshafts` | YUNG's Better Mineshafts | 1.21.1-NeoForge-5.1.1 | The long-awaited and much-needed abandoned mineshaft overhaul! | NO - worldgen follows `#minecraft:is_forest`; no work |
| `betteroceanmonuments` | YUNG's Better Ocean Monuments | 1.21.1-NeoForge-4.1.2 | A complete redesign of Minecraft's ocean monuments! | NO - worldgen follows `#minecraft:is_forest`; no work |
| `betterstrongholds` | YUNG's Better Strongholds | 1.21.1-NeoForge-5.1.3 | A complete redesign of Minecraft's strongholds! | NO - worldgen follows `#minecraft:is_forest`; no work |
| `betterwitchhuts` | YUNG's Better Witch Huts | 1.21.1-NeoForge-4.1.1 | Adds new and improved witch huts to swamps! | NO - worldgen follows `#minecraft:is_forest`; no work |
| `bookofdragons` | Book of Dragons | 1.4.2-1.21.1 | A Dreamworks Dragons/ How to Train Your Dragon themed mod that introduces dragons from the movi | SENSE-M (I6) - Blood values, "no blood" and "supernatural" classification for the pack's mobs; werewolf p |
| `call_of_yucutan` | Call of Yucatan | 1.0.13-neoforge-1.21.1-hotfix. | Maya and Aztec inspired dungeons, puzzles, traps, monsters and gods. | SENSE-H (I1) - Mimicry / Copied Abilities must not copy other mods' bosses; copy draw for non-GeckoLib cr |
| `cataclysm` | L_Ender's Cataclysm 1.21.1 | 3.33 | Boss-heavy dungeon and structure mod (Ignis, Leviathan, Scylla, Harbinger ...) | SENSE-H (I1,I17) - Mimicry / Copied Abilities must not copy other mods' bosses; copy draw for non-GeckoLib cr |
| `cataclysm_compat` | Cataclysm & Better Combat - Compatibilit | 1.1.0 | Configure attributes and Better Combat weapon behavior for L_Ender's Cataclysm weapons. | SENSE-M (I13) - Better Combat attributes for our weapons (dagger, stakes) and its animation hooks |
| `cataclysm_of_chaos` | Cataclysm of Chaos | 1.3.1 | A bridge between Born in Chaos and L_Ender's Cataclysm. Dark Metal armor upgrades into Cursium, | SENSE-H (I1) - Mimicry / Copied Abilities must not copy other mods' bosses; copy draw for non-GeckoLib cr |
| `cataclysmfortresses` | Cataclysm x YUNG's Better Nether Fortres | 1.21.1 | Cataclysm's Ignited Berserkers can now spawn in YUNG's Better Nether Fortresses after defeating | NO - worldgen follows `#minecraft:is_forest`; no work |
| `chaosmoon` | Chaos Moon | 1.21.1 | Adds a 'Born In' Chaos Moon to Enhanced Celestials | SENSE-M (I8) - Moon and day-length sources: Better Days + Serene Seasons (Plus), Chaos Moon, Lunar Transi |
| `deep_aether` | Deep Aether | 1.21.1-1.1.5.1 | Deep Aether is an unofficial addon for the Aether Mod which aims to add extra content to the Ae | SENSE-H (I1,I7) - Mimicry / Copied Abilities must not copy other mods' bosses; copy draw for non-GeckoLib cr |
| `deeperdarker` | Deeper and Darker | 1.4.1 | A Minecraft mod featuring new blocks, items, armor, and hidden mysteries to complement the Deep | SENSE-M (I6) - Blood values, "no blood" and "supernatural" classification for the pack's mobs; werewolf p |
| `graveyard` | The Graveyard | 4.0.1+mc1.21.1 | Adds new bosses, structures, mobs and blocks themed around the graveyard. Support: https://www. | SENSE-M (I6) - Blood values, "no blood" and "supernatural" classification for the pack's mobs; werewolf p |
| `hugestructureblocks` | Huge Structure Blocks | 1.1.6 | Structure blocks. But bigger. | NO - worldgen follows `#minecraft:is_forest`; no work |
| `mowzies_cataclysm` | Mowzie's Cataclysm | 1.2.2 | Mowzie's Cataclysm is a mod that connects L_Enders_Catclysm and Mowzie's Mobs with new and miss | SENSE-H (I1) - Mimicry / Copied Abilities must not copy other mods' bosses; copy draw for non-GeckoLib cr |
| `seadwellers` | RealmRPG - Sea Dwellers - REMASTER | 25.09.2026 |  | SENSE-M (I6) - Blood values, "no blood" and "supernatural" classification for the pack's mobs; werewolf p |
| `skyvillages` | Sky Villages | 1.0.6 | Villages in the land of clouds! | NO - worldgen follows `#minecraft:is_forest`; no work |
| `t_and_t` | Towns and Towers | 1.13.11 | Spice up your world with new villages, pillager outposts, and even new ships! | NO - worldgen follows `#minecraft:is_forest`; no work |
| `tectonic` | Tectonic | 3.0.28 | Terrain shaping brought to new heights, grander and more varied than ever before! | NO - worldgen follows `#minecraft:is_forest`; no work |
| `terralith` | Terralith | 2.6.2 | Overworld biome and terrain overhaul | NO - worldgen follows `#minecraft:is_forest`; no work |
| `twilightforest` | The Twilight Forest | 4.8.3345 | An enchanted forest dimension. | SENSE-H (I1,I7) - Mimicry / Copied Abilities must not copy other mods' bosses; copy draw for non-GeckoLib cr |
| `yungsbridges` | YUNG's Bridges | 1.21.1-NeoForge-5.1.1 | Adds naturally occurring bridges throughout the world! | NO - worldgen follows `#minecraft:is_forest`; no work |
| `yungscavebiomes` | YUNG's Cave Biomes | 1.21.1-NeoForge-3.1.1 | Adds new vanilla+ cave biomes and underground content! | NO - worldgen follows `#minecraft:is_forest`; no work |
| `yungsextras` | YUNG's Extras | 1.21.1-NeoForge-5.1.1 | Extra structures and vanilla+ content added throughout the game! | NO - worldgen follows `#minecraft:is_forest`; no work |

### Recipe viewers and lookup (JEI family) (27)

| id | name | version | purpose | verdict |
|---|---|---|---|---|
| `ae2jeiintegration` | AE2 JEI Integration | 1.2.1 | AE2 JEI integration | NO - JEI plugin already covers it |
| `clientcrafting` | clientcrafting mod | 2.1 | clientcrafting mod | NO - JEI plugin already covers it |
| `durabilitytooltip` | Durability Tooltip | 1.2.0 | Durability Tooltip shows you the durability of an item! | NO - JEI plugin already covers it |
| `enchdesc` | EnchantmentDescriptions | 21.1.11 | Adds descriptions of enchantment effects to their descriptions. | NO - JEI plugin already covers it |
| `helditemtooltips` | Held Item Tooltips | 21.1.0 | See item enchantments, potion effects, shulker box contents and much more directly above your h | NO - JEI plugin already covers it |
| `jea` | Just Enough Advancements | 21.1.1 |  | SENSE-L (I25) - Jade/JEI-adjacent lookup mods: JEED, Legendary Tooltips, Just Enough Resources, Just Enoug |
| `jearchaeology` | Just Enough Archaeology | 1.21.1-1.2.0 | JEI and EMI integration for the archaeology system and for sniffers added in 1.20 | NO - JEI plugin already covers it |
| `jeb_1_21_1` | JEB_1.21.1 | 1.1.3-1.21 | It is a lightweight alternative to mods like JEI (Just Enough Items). | NO - JEI plugin already covers it |
| `jeed` | Just Enough Effects Descriptions | 1.21-2.3.6 | REI/JEI/EMI addon that shows effects and their descriptions | SENSE-L (I25) - Jade/JEI-adjacent lookup mods: JEED, Legendary Tooltips, Just Enough Resources, Just Enoug |
| `jei` | Just Enough Items | 19.76.1.484 | JEI is an item and recipe viewing mod for Minecraft, built from the ground up for stability and | COMPAT - compat/jei: info pages, hidden items, sealed-rite filter |
| `jei_biome` | JEI Biome | 1.21.1-neoforge-1.13 | View biome mob spawns, ore distribution, and related biome block information directly in JEI. | NO - JEI plugin already covers it |
| `jei_mekanism_multiblocks` | Just Enough Mekanism Multiblocks | 7.23 | Add JEI page for calculate mekanism multiblock cost | NO - JEI plugin already covers it |
| `jei_structures` | JEI Structures | 4.5 | Adds a JEI structure index for exported structure mobs and loot. | NO - JEI plugin already covers it |
| `jeistuff` | Just Enough Stuff | 1.21.1-1.4.0 | Shows more stuff in JEI | NO - JEI plugin already covers it |
| `jeresources` | Just Enough Resources | 1.6.0.57 | Adds Resources and Mob Drops to JEI | SENSE-L (I25) - Jade/JEI-adjacent lookup mods: JEED, Legendary Tooltips, Just Enough Resources, Just Enoug |
| `jerm` | Just Enough Repair Materials | 1.21.1-1.2 | Just Enough Repair Materials | NO - JEI plugin already covers it |
| `just_enough_beacons` | Just Enough Beacons | 1.3.0 | JEI addon to display useful information about beacons. | NO - JEI plugin already covers it |
| `justenoughbreeding` | Just Enough Breeding | 3.3.1 | JEI/REI/EMI plugin that displays breeding information | NO - JEI plugin already covers it |
| `justenoughprofessions` | Just Enough Professions (JEP) | 1.21.1-4.0.5 | Adds info about professions to JEI | NO - JEI plugin already covers it |
| `justenoughrecipesharing` | Just Enough Recipe Sharing (JERS) | 1.21.1-1.0.3 | A JEI addon which allows sharing recipes in chat. | NO - JEI plugin already covers it |
| `justenoughstructures` | Just Enough Structures | 1.3.0 | Browse every structure in the game, spin it around in 3D and open its chests to see what they c | NO - JEI plugin already covers it |
| `legendarytooltips` | Legendary Tooltips | 1.5.5 | Gives rare items a fancy tooltip and adds additional tooltip configuration options. | SENSE-L (I25) - Jade/JEI-adjacent lookup mods: JEED, Legendary Tooltips, Just Enough Resources, Just Enoug |
| `mekagenjei` | MekaGenJei | 1.2 | Mekanism : Generator Addon to include some deep-use of some items | NO - JEI plugin already covers it |
| `polymorph_plus` | Polymorph+ | 1.5.1+1.21.1 | No more recipe conflicts! Adds an option to choose the crafting result if more than one is avai | NO - JEI plugin already covers it |
| `recipeessentials` | recipeessentials mod | 4.7 | recipeessentials mod | SENSE-L (I26) - Tensura addon main-screen mixins vs our hub tab and the vanilla inventory buttons |
| `searchables` | Searchables | 1.0.2 | A library mod to facilitate adding search bars with auto complete and search types. | NO - JEI plugin already covers it |
| `smithingtemplateviewer` | SmithingTemplateViewer | 1.0.4 | View how your smithing templates will look in your armor | NO - JEI plugin already covers it |

### Performance, fixes and server tuning (25)

| id | name | version | purpose | verdict |
|---|---|---|---|---|
| `aiimprovements` | AI-Improvements | 1.21-0.5.3 | Small adjustments and improvements to AI logic focusing on optimizations for increased server p | NO - no overlap with our targets |
| `almostunified` | AlmostUnified | 1.21.1-1.4.2 | Unify all resources. | SENSE-L (I21) - AlmostUnified recipe rewriting of our ingredients (silver ingots) |
| `attributefix` | AttributeFix | 21.1.3 | Extends the maximum attribute ranges to allow for higher values. | NO - no overlap with our targets |
| `bcc` | Better Compatibility Checker | 21.1.8 | Modpack compatibility checker for servers | NO - no overlap with our targets |
| `betterchunkloading` | betterchunkloading mod | 5.4 | betterchunkloading mod | NO - no overlap with our targets |
| `chunksending` | chunksending mod | 4.1 | Balances chunk network load | NO - no overlap with our targets |
| `cristellib` | Cristel Lib | 3.1.7 | A Library mod for easy structure config and runtime datapacks. | NO - no overlap with our targets |
| `dynview` | Dynamic view distance | 4.0 | Dynamic view distance mod which dynamically changes chunk view distance to fit server load | NO - no overlap with our targets |
| `fastbench` | Fast Workbench | 9.1.3 | Speeding up crafting operations - massively. | NO - no overlap with our targets |
| `fastfurnace` | FastFurnace | 9.0.1 | Furnacing things faster, performance-wise | NO - no overlap with our targets |
| `fastsuite` | Fast Suite | 6.0.7 | Introduces multithreading to the json recipe system. | NO - no overlap with our targets |
| `ferritecore` | Ferrite Core | 7.0.3 | Reduces memory usage. | NO - no overlap with our targets |
| `forgeconfigapiport` | Forge Config API Port | 21.1.6 | Provides NeoForge's & Forge's config systems to other modding ecosystems. Designed for a multi- | NO - no overlap with our targets |
| `justenoughthreads` | Just Enough Threads | 0.14.10 | Speeds up JEI startup with budgeted ingredient indexing, asynchronous startup work, and targete | NO - no overlap with our targets |
| `letmedespawn` | LetMeDespawn | 1.26.11.1 | Tweaks mob despawn rules to prevent accidental persistent mobs to increase performance. | SENSE-M (I11) - LetMeDespawn can remove named / equipped NPC pack members and bosses |
| `limitedchunks` | limitedchunks mod | 4.1 | Limited chunks mod which unloads chunks a give time after the last visiting player logs off | NO - no overlap with our targets |
| `lithium` | Lithium | 0.15.4+mc1.21.1 | Lithium is a free and open-source optimization mod for Minecraft which makes a wide range of pe | NO - no overlap with our targets |
| `lithostitched` | Lithostitched | 1.8.1 | A library mod with new configurability and compatibility enhancements for worldgen | NO - no overlap with our targets |
| `maxhealthfix` | MaxHealthFix | 21.1.4 | Fixes the infamous MC-17876 bug. This bug would cause players with above 20 health to be reset  | NO - no overlap with our targets |
| `modernfix` | ModernFix | 5.28.0+mc1.21.1 | Egregious, yet effective performance improvements for modern Minecraft | NO - no overlap with our targets |
| `netherportalfix` | NetherPortalFix | 21.1.1 | Ensures correct destinations when travelling back and forth through Nether Portals in Multiplay | NO - no overlap with our targets |
| `packetfixer` | PacketFixer | 3.3.1 | A simple mod to solve various problems with packets. | NO - no overlap with our targets |
| `smoothchunk` | Smoothchunk mod | 4.4 | Spreads chunk saves over time smoothly | NO - no overlap with our targets |
| `spark` | spark | 1.10.124 | spark is a performance profiling plugin/mod for Minecraft clients, servers and proxies. | NO - no overlap with our targets |
| `structureessentials` | Structure Essentials mod | 5.2 | Essential Utilities for structures | NO - no overlap with our targets |

### Applied Energistics 2 and addons (18)

| id | name | version | purpose | verdict |
|---|---|---|---|---|
| `advanced_ae` | Advanced AE | 1.6.12-1.21.1 | An AE2 addon that adds a lot of utilities and quality of life. | NO - tech; no overlap with our rules |
| `ae2` | Applied Energistics 2 | 19.2.20 | A Mod about Matter, Energy and using them to conquer the world... | NO - tech; no overlap with our rules |
| `ae2additions` | AE Additions | 6.0.2 | A mod with helpful additions for Applied Energistics 2 | NO - tech; no overlap with our rules |
| `ae2ct` | AE2:Crafting Tree | 1.21.1-1.1.1 | AE2:Crafting Tree | NO - tech; no overlap with our rules |
| `ae2importexportcard` | AE2 Import Export Card | 1.21.1-1.9.1 | This mod adds an import, export and block picker card to wireless terminals from Applied Energi | NO - tech; no overlap with our rules |
| `ae2netanalyser` | AE2NetworkAnalyzer | 1.21-2.1.6-neoforge | Add a tool to analyze your AE network easily. | NO - tech; no overlap with our rules |
| `ae2qolrecipes` | AE2 QoL Recipes | 1.3.0 | QoL Recipes for Applied Energistics | NO - tech; no overlap with our rules |
| `ae2things` | AE2 Things | 1.4.2-beta | This mod adds a new type of cell the DISK: Deep Item Storage disK. This cell has no type limits | NO - tech; no overlap with our rules |
| `ae2wtlib` | AE2WTLib | 19.5.1 | Adds Wireless versions of ae2 Terminals with infinite range capabilities. | NO - tech; no overlap with our rules |
| `aeinfinitybooster` | AEInfinityBooster | 2.1.2 | Adds Infinite Range Card and Dimension Card to AE2 | NO - tech; no overlap with our rules |
| `appflux` | AppliedFlux | 1.21-2.2.0-neoforge | Store energy in cells! | NO - tech; no overlap with our rules |
| `appliedschematicannon` | Applied Schematicannon | 1.0.14 | a simple mod let Schematicannon can extract item from ME Network | NO - tech; no overlap with our rules |
| `appmek` | Applied Mekanistics | 1.6.3 | Use Mekanism resources through your ME network | NO - tech; no overlap with our rules |
| `bigger_ae2` | Bigger AE2 | 21.2.3 | A mod added more ae cells and so on. | NO - tech; no overlap with our rules |
| `createappliedkinetics` | Create: Applied Kinetics | 1.5.6-1.21.1 | Yes | NO - tech; no overlap with our rules |
| `megacells` | MEGA Cells | 4.11.0 | ME Greater Accumulation Cells - For when kilobytes just won't do. | NO - tech; no overlap with our rules |
| `merequester` | ME Requester | 1.21.1-1.5.1 | Keep resources in your ME-System in stock. | NO - tech; no overlap with our rules |
| `polyeng` | Polymorphic Energistics | 0.4.1 | Polymorph support for Applied Energistics 2. | NO - tech; no overlap with our rules |

### Mekanism family (9)

| id | name | version | purpose | verdict |
|---|---|---|---|---|
| `densemekanism` | Dense Mekanism | 1.2 | Adds dense ores for Mekanism ores. | NO - tech; no overlap with our rules |
| `mekajadeupgrade` | MekaJadeUpgrades | 1.5-21.1 | Mekanism addon to add extra tooltips on Jade to show installed upgrades | NO - tech; no overlap with our rules |
| `mekanism` | Mekanism | 10.7.19 | Mekanism is a Minecraft add-on featuring high-tech machinery that can be used to create powerfu | NO - tech; no overlap with our rules |
| `mekanism_tfmg_compat` | Mekanism ↔ TFMG Compat | 0.4-1.21.1 | Compatibility addon that integrates Mekanism and TFMG with recipes. | NO - tech; no overlap with our rules |
| `mekanismadditions` | Mekanism: Additions | 10.7.19 | Additions module for Mekanism, contains miscellaneous things that do not thematically fit in th | NO - tech; no overlap with our rules |
| `mekanismgenerators` | Mekanism: Generators | 10.7.19 | Generators module for Mekanism | NO - tech; no overlap with our rules |
| `mekanismtools` | Mekanism: Tools | 10.7.19 | Tools module for Mekanism | NO - tech; no overlap with our rules |
| `polymek` | Polymorphic Mekanism | 1.0.2 | Compatible with Mekanism and Polymorph, including Formulaic Assemblicator, QIO, and Robit. | NO - tech; no overlap with our rules |
| `uranium_compat` | Uranium Compat | 1.0.0 |  | NO - tech; no overlap with our rules |

### Create family (19)

| id | name | version | purpose | verdict |
|---|---|---|---|---|
| `aeronautics_bundled` | Create Aeronautics | 1.3.3 | Expands the Create mod with physics-based contraptions, to build anything from cars to planes.  | SENSE-M (I9) - Sable sub-levels (airships, Create Aeronautics) and sky/position checks |
| `copycat_wing` | Create Aeronautics: Copycat Wing | 1.0.4 | A useful wing addon of Create Aeronautics! | SENSE-M (I9) - Sable sub-levels (airships, Create Aeronautics) and sky/position checks |
| `copycats` | Create: Copycats+ | 3.0.11+mc.1.21.1-neoforge | All the copycats you've ever wanted, combined into a single mod! | NO - tech; no overlap with our rules |
| `create` | Create | 6.0.10 | Technology that empowers the player. | SENSE-L (I20) - Automated harvest / mob automation touching our crops, bosses and NPCs (Create, Industrial |
| `create_avionics` | Create: Avionics | 0.4.0 | Processes main resources. | SENSE-M (I9) - Sable sub-levels (airships, Create Aeronautics) and sky/position checks |
| `create_connected` | Create: Connected | 1.3.4-mc1.21.1 | Quality-of-life blocks that you wish existed in Create. | NO - tech; no overlap with our rules |
| `create_dragons_plus` | Create: Dragons Plus | 1.11.9 | Library mod for DragonsPlusMinecraft Create-addons. | NO - tech; no overlap with our rules |
| `create_enchantment_industry` | Create: Enchantment Industry | 2.4.2 | Enchantment, Experience, Enhancement and Enlightening - with Create | NO - tech; no overlap with our rules |
| `create_enchantment_industry_plus` | create_enchantment_industry_plus | 1.1.1 | This is a sub mod for the Create Enchantment Industrty mod that adds little things | NO - tech; no overlap with our rules |
| `create_pattern_schematics` | Create: Pattern Schematics | 2.0.10 | Create repeating schematic designs! | NO - tech; no overlap with our rules |
| `create_rustic_structures` | Create: Rustic Structures | 1.0.1 | This mod adds functional and decorative structures using Create blocks. | NO - tech; no overlap with our rules |
| `create_structures_arise` | Create: Structures Arise | 176.49.50 | \u00A7eComplete your world with create: structures arise. more create loot for you to enjoy! Se | NO - tech; no overlap with our rules |
| `create_ultimate_factory` | Create: Ultimate Factory | 2.2.4 | An addon for the Create mod developed to increase automation possibilities, adding 30 (reasonab | NO - tech; no overlap with our rules |
| `createaddition` | Create Crafts & Additions | 1.7.2 | Create Crafts & Additions extends Create and acts as a bridge between electric and kinetic ener | NO - tech; no overlap with our rules |
| `createcobblestone` | Create Cobblestone | 1.5.1+neoforge-1.21.1-160 | Adds a block generating cobblestone using SU, stopping cobblestone generators from eating your  | NO - tech; no overlap with our rules |
| `creategoggles` | Create Goggles | 6.1.1 | Adds Goggle helmets and armored backtanks | NO - tech; no overlap with our rules |
| `railways` | Create: Steam 'n' Rails 1.21.1 | 0.2.1+neoforge-mc1.21.1 | Unofficial port of Create: Steam 'n' Rails to 1.21.1. This mod bring all of the features from S | NO - tech; no overlap with our rules |
| `sable` | Sable | 2.0.6 | Interactive moving block structures with physics. | SENSE-M (I9) - Sable sub-levels (airships, Create Aeronautics) and sky/position checks |
| `tfmg` | Create: The Factory Must Grow | 1.2.0 | Create: The Factory Must Grow brings the age of steel, oil and electricity to the Create mod | NO - tech; no overlap with our rules |

### Other tech, automation and computers (22)

| id | name | version | purpose | verdict |
|---|---|---|---|---|
| `ad_astra_giselle_addon` | Ad Astra: Giselle Addon | 8.6 | Just add good things in my think for Ad Astra | SENSE-M (I7) - Sun rule in the pack's dimensions (Aether, Twilight Forest, Ad Astra planets, Deep Aether) |
| `ad_astra_more_structures` | Ad Astra: More Structures | 1.0.2 | Add lots of structures, dungeons and bosses in the Ad Astra planets. | SENSE-M (I7) - Sun rule in the pack's dimensions (Aether, Twilight Forest, Ad Astra planets, Deep Aether) |
| `adastra` | Ad Astra | 1.16.26 | Space exploration: rockets, planets, oxygen, space suits | SENSE-M (I7) - Sun rule in the pack's dimensions (Aether, Twilight Forest, Ad Astra planets, Deep Aether) |
| `advancedperipherals` | Advanced Peripherals | 1.21.1-0.8.2a | Advanced Peripherals provides multiple extensions for ComputerCraft in form of Peripherals, Poc | NO - tech; no overlap with our rules |
| `bigreactors` | Extreme Reactors | 1.21.1-2.4.28 | Adds large, multiblock power generation machines to Minecraft. This is a continuation of the 1. | NO - tech; no overlap with our rules |
| `cb_multipart` | CBMultipart | 3.5.0.155 | Open source library for facilitation of multiple functional parts in the one block space. | NO - tech; no overlap with our rules |
| `codechickenlib` | CodeChicken Lib | 4.6.1.529 | CodeChickenLib is a library of systems to help make various aspects of minecraft modding easier | NO - tech; no overlap with our rules |
| `computercraft` | CC: Tweaked | 1.119.0 | CC: Tweaked is a fork of ComputerCraft, adding programmable computers, turtles and more to Mine | NO - tech; no overlap with our rules |
| `cyclic` | Cyclic | 1.14.2 | cyclic | SENSE-L (I20) - Automated harvest / mob automation touching our crops, bosses and NPCs (Create, Industrial |
| `enderio` | Ender IO | 8.2.14-beta | Compact conduits, painted things and all sorts of stuff and bling. This is the monolithic jar,  | NO - tech; no overlap with our rules |
| `industrialforegoing` | Industrial Foregoing | 1.21-3.6.40 | Automate Everything | SENSE-L (I20) - Automated harvest / mob automation touching our crops, bosses and NPCs (Create, Industrial |
| `lunar_transit` | Ad Astra: Lunar Transit | 1.1.0-beta.9 | Reach transit height and look around a surrounding star field. Aim at a planet for a yellow out | SENSE-M (I7,I8) - Sun rule in the pack's dimensions (Aether, Twilight Forest, Ad Astra planets, Deep Aether) |
| `mifa` | More Industrial Foregoing Addons | 2.1.0 | This mod adds additional efficiency, processing and speed addons to Industrial Foregoing. | NO - tech; no overlap with our rules |
| `mob_grinding_utils` | Mob Grinding Utils | 1.1.10+mc1.21.1 | A mod that adds a fun ways to farm mobs | SENSE-L (I20) - Automated harvest / mob automation touching our crops, bosses and NPCs (Create, Industrial |
| `projectred_core` | ProjectRed Core | 4.22.0 | Redstone. The way it was meant to be. | NO - tech; no overlap with our rules |
| `projectred_expansion` | ProjectRed Expansion | 4.22.0 | Redstone. The way it was meant to be. | NO - tech; no overlap with our rules |
| `projectred_illumination` | ProjectRed Illumination | 4.22.0 | Redstone. The way it was meant to be. | NO - tech; no overlap with our rules |
| `projectred_integration` | ProjectRed Integration | 4.22.0 | Redstone. The way it was meant to be. | NO - tech; no overlap with our rules |
| `projectred_transmission` | ProjectRed Transmission | 4.22.0 | Redstone. The way it was meant to be. | NO - tech; no overlap with our rules |
| `tesseract` | Tesseract | 1.0.40 | Tesseract allows you to transport Items, Fluid and Energy | NO - tech; no overlap with our rules |
| `toms_peripherals` | Tom's Peripherals | 1.3.1 |  | NO - tech; no overlap with our rules |
| `zerocore` | Zero CORE 2 | 1.21.1-2.4.21 | Utility mod and multiblock API | NO - tech; no overlap with our rules |

### Gameplay, building and quality of life (35)

| id | name | version | purpose | verdict |
|---|---|---|---|---|
| `amendments` | Amendments | 1.21-2.3.5 | Many tweaks to Vanilla Blocks | NO - no overlap with our rules |
| `ascended_quark` | Ascended Quark | 1.1.7 | A small mod that aims to bring compatibility between Quark and the Aether mod! (And Addons too! | NO - no overlap with our rules |
| `bettercombat` | Better Combat | 2.4.0+1.21.1 | Easy, spectacular and fun melee combat system from Minecraft Dungeons. | COMPAT + gap I13 - compat/bettercombat: first-person creature fix (reflection) |
| `betterdays` | BetterDays | 3.3.6.3 | Gives you control over the passage of time by allowing you to customize the length of the day-n | SENSE-M (I8) - Moon and day-length sources: Better Days + Serene Seasons (Plus), Chaos Moon, Lunar Transi |
| `betterthanmending` | BetterThanMending | 2.2.0 | A mod to improve the mending behavior in vanilla Minecraft. | NO - no overlap with our rules |
| `blueflame` | Blue Flame Burning | 1.21.1-1.1.1 | Makes soul fire burn entities with a blue flame instead of regular flames. | NO - no overlap with our rules |
| `burnt_combined` | Burnt | 1.10.5.4 | Burnt, bundled into one download: the base Burnt fire-spread engine plus the Burnt Additions co | COMPAT - compat/burnt: ash rules, no-burn lists (data + ids) |
| `connectiblechains` | Reconnectible Chains | 2.6.1+1.21.1 | Connect your fences with a decorative chain! | NO - no overlap with our rules |
| `darkutils` | DarkUtilities | 21.1.1 | A bit of everything. | NO - no overlap with our rules |
| `denseores` | Dense Ores | 1.2.2 | Ores that drop more materials! | NO - no overlap with our rules |
| `dwm` | DoctorWhoMod | 1.0.17 | Immerse yourself in the «Doctor Who» universe - travel, explore and survive! | NO - no overlap with our rules |
| `easyanvils` | Easy Anvils | 21.1.0 | Be ready for overhauled anvils! Items stay, better name tags, many tweaks! | NO - no overlap with our rules |
| `easymagic` | Easy Magic | 21.1.4 | Enchanting tables as they always should have been! Items stay after closing, and easy re-rolls. | NO - no overlap with our rules |
| `enchantinginfuser` | Enchanting Infuser | 21.1.4 | An all-new enchanting table: Choose your enchantments for fair prices! Plus no more randomness! | NO - no overlap with our rules |
| `endercrop` | Ender Crop | 1.21.1-2026.11.10.1 | Adds an ender pearl crop and tilled end stone to grow it on. | NO - no overlap with our rules |
| `enhancedcelestials2core` | Enhanced Celestials 2: Core | 2.0.3.4 | A minecraft mod adding new Lunar Events! | COMPAT + gap I8 - celestials part: lunar events read by reflection (EcReflect) |
| `enhancedcelestials2defaultlunarevents` | Enhanced Celestials 2: Default Lunar Eve | 2.0.1.4 | Default lunar events (blood moon, blue moon, harvest moon, super moon and their variants) for E | COMPAT - celestials part (EC2 default events) |
| `enhancedcelestials2shaders` | Enhanced Celestials 2: Shaders | 2.0.0.4 | Shader Support For Enhanced Celestials 2 | COMPAT - celestials part (EC2 stack, read through core) |
| `guideme` | GuideME | 21.1.22 | GuideME offers the foundation for your mods or modpacks guidebook. | NO - no overlap with our rules |
| `infected_ore_info` | Infected Ore Info | 1.1.0 | Shows Born in Chaos infected diamond ore as the corresponding vanilla diamond ore in Jade. | NO - no overlap with our rules |
| `leavesbegone` | Leaves Be Gone | 21.1.1 | Quick leaf decay from cutting down trees. Built for great performance and mod compat! | NO - no overlap with our rules |
| `morecandles` | More Candles | 0.8.1-1.21.1-neoforge | adds more candles, including soul candle and redstone candle | NO - no overlap with our rules |
| `mru` | MRU | 1.0.41+1.21.1 | A library mod which provides various utilities for Cassian and IMB11's mods. | NO - no overlap with our rules |
| `nyctography` | Nyctography | 21.1.8 | Adds a Nyctography font set to Minecraft. | NO - no overlap with our rules |
| `quark` | Quark | 4.1-489 | Small things, improving Minecraft bit by bit. | SENSE-L (I26) - Tensura addon main-screen mixins vs our hub tab and the vanilla inventory buttons |
| `quarkoddities` | Quark Oddities | 1.21.1 | Crazier Small things. | NO - no overlap with our rules |
| `reggadium` | Reggadium | 1.3-beta | Performance optimization mod for Minecraft and Create, featuring native vertex acceleration and | NO - no overlap with our rules |
| `relativeblocks` | Olaf's Relatively Placed Blocks | 1.0.3-neoforge+mc1.21.1 | Lets small blocks share one block space, pushed aside relative to where you are facing. Which b | COMPAT - compat: our crops and altar blocks kept out of its shared spaces |
| `runelic` | Runelic | 21.1.5 | Adds the Runelic font system to the game. | NO - no overlap with our rules |
| `sereneseasons` | Serene Seasons | 10.1.0.3 | Adds seasons with changing colors, temperature shifting, and more! | SENSE-M (I8) - Moon and day-length sources: Better Days + Serene Seasons (Plus), Chaos Moon, Lunar Transi |
| `sereneseasonsplus` | Serene Seasons Plus | 5.2.4.1 | Some additions to Serene Seasons. :). | SENSE-M (I8) - Moon and day-length sources: Better Days + Serene Seasons (Plus), Chaos Moon, Lunar Transi |
| `supplementaries` | Supplementaries | 1.21.1-4.1.4 | Many functional and useful Vanilla+ blocks | SENSE-L (I20) - Automated harvest / mob automation touching our crops, bosses and NPCs (Create, Industrial |
| `suppsquared` | Supplementaries Squared | 1.21-1.2.18 | Additional block variations for Supplementaries | NO - no overlap with our rules |
| `swordblockingmechanics` | Sword Blocking Mechanics | 21.1.1 | Sword blocking is back! Exactly like it used to be, or different? Your choice! | NO - no overlap with our rules |
| `visualworkbench` | Visual Workbench | 21.1.2 | Items stay inside crafting tables and are also rendered on top. It's really fancy! | NO - no overlap with our rules |

### Libraries and APIs (56)

| id | name | version | purpose | verdict |
|---|---|---|---|---|
| `almanac` | Almanac | 1.26.11.1 | Loader independent library mod for frikinjay's mods. | NO - library, nothing of ours touches it |
| `architectury` | Architectury | 13.0.12 | A intermediary api aimed to ease developing multiplatform mods. | COMPAT - dependency of Tensura / ManasCore |
| `athena` | Athena | 4.0.6 | Crossplatform Baked Model Loader | NO - library, nothing of ours touches it |
| `baguettelib` | BaguetteLib | 2.0.7 | A library mod about adding more events into the modding API (and more stuff) | NO - library, nothing of ours touches it |
| `balm` | Balm | 21.0.68 | Abstraction Layer (but not really) for Blay's multiplatform mods | NO - library, nothing of ours touches it |
| `bookshelf` | Bookshelf | 21.1.81 | Bookshelf is a library mod that provides code, frameworks, and utilities for other mods. Many m | NO - library, nothing of ours touches it |
| `cerbons_api` | Cerbons API | 1.3.0 | API Library for CERBONS's minecraft mods. | NO - library, nothing of ours touches it |
| `citadel` | Citadel | 2.7.6 | A shared code library for many of Alexthe666's mods. Code used from LLibrary with permission. | NO - library, nothing of ours touches it |
| `cloth_config` | Cloth Config v15 API | 15.0.140 | An API for config screens. | NO - library, nothing of ours touches it |
| `collective` | Collective | 8.88 | Collective is a shared library with common code for all of Serilum's mods. | NO - library, nothing of ours touches it |
| `common_storage_lib` | Common Storage Lib: Core | 0.0.10 | Abstraction of the mod loader's resource storage system, allowing for easy access to items, flu | NO - library, nothing of ours touches it |
| `commonnetworking` | Common Networking | 1.0.21-1.21.1 | This mod unifies networking in to a single location to work with Forge and Fabric, so developer | NO - library, nothing of ours touches it |
| `configured` | Configured | 2.6.3 | Creates a simple GUI config for every mod! | NO - library, nothing of ours touches it |
| `configureddefaults` | Configured Defaults | 21.1.3 | Allows for providing defaults for files absent in .minecraft like configs. A quintessential mod | NO - library, nothing of ours touches it |
| `connector` | Sinytra Connector | 2.0.0-beta.17 | Loads Fabric mods on NeoForge | NO - library, nothing of ours touches it |
| `connectorextras` | Connector Extras | 1.12.1+1.21.1 | Integrating Connector with third-party APIs | NO - library, nothing of ours touches it |
| `corgilib` | CorgiLib | 5.0.0.10 | Library with handy utilities. | NO - library, nothing of ours touches it |
| `coroutil` | CoroUtil | 1.21.0-1.3.9 | It utils | NO - library, nothing of ours touches it |
| `creativecore` | CreativeCore | 2.13.57 | A simple but powerful coremod. | NO - library, nothing of ours touches it |
| `cupboard` | Cupboard mod | 4.2 | Cupboard library for utilities and configs | NO - library, nothing of ours touches it |
| `dataanchor` | Data Anchor | 2.0.0.18 | Simple mod with helpful data attaching and networking utilities including attaching data to ent | NO - library, nothing of ours touches it |
| `fabric_api` | Forgified Fabric API | 0.116.15+2.3.6+1.21.1 | Core API module providing key hooks and intercompatibility features. | NO - library, nothing of ours touches it |
| `flib` | flib | 0.2.9 | mod | NO - library, nothing of ours touches it |
| `gaboulibs` | gaboulibs | 1.9 |  | NO - library, nothing of ours touches it |
| `geckolib` | GeckoLib 4 | 4.9.6 | GeckoLib is an animation engine for Minecraft Mods, with support for complex 3D keyframe-based  | COMPAT - race forms: CopyHandsGeo, FirstPersonGeoArm, bosses (Klaus) |
| `glitchcore` | GlitchCore | 2.1.0.2 | A library mod aimed at abstracting mod loaders and providing various utilities for our mods. | NO - library, nothing of ours touches it |
| `glodium` | Glodium | 1.21-2.2-neoforge | Codelib | NO - library, nothing of ours touches it |
| `hpslib` | HPSlib | 1.6.0 | Unified shared library mod for HP's Minecraft mods, providing reusable UI widgets, adaptive lay | NO - library, nothing of ours touches it |
| `iceberg` | Iceberg | 1.3.2 | A library containing events, helpers, and utilities to make modding easier. | NO - library, nothing of ours touches it |
| `kambrik` | Kambrik | 8.0.0-beta.2 | A Light-weight Kotlin Library Mod! | NO - library, nothing of ours touches it |
| `kotlinforforge` | Kotlin for Forge | 5.13.0 | Kotlin language provider | NO - library, nothing of ours touches it |
| `lexiconfig` | Lexiconfig | 1.4.22-novel | This is a config API that aims to provide many integrations alongside other libraries, and to b | NO - library, nothing of ours touches it |
| `libx` | LibX | 1.21.1-6.0.9 | A library mod for minecraft. | NO - library, nothing of ours touches it |
| `lionfishapi` | lionfishapi | 3.1 |  | NO - library, nothing of ours touches it |
| `mezz_config` | Mezz Config | 0.7.1 | Config library (used by JEI family) | NO - library, nothing of ours touches it |
| `monolib` | MonoLib | 4.1.2 | A non-invasive library mod for Fabric and (Neo)Forge. | NO - library, nothing of ours touches it |
| `moonlight` | Moonlight Lib | 1.21.1-3.9.3 | A small library with many cool unique features, from dynamic asset generation to dynamic villag | NO - library, nothing of ours touches it |
| `necronomicon` | Necronomicon | 1.6.0 | An utility library for my mods! | NO - library, nothing of ours touches it |
| `nirvana_lib` | Nirvana Lib | 2.2.0 | Library for Nirvana mods | NO - library, nothing of ours touches it |
| `owo` | oωo | 0.12.15.6-beta.1+1.21 | yes its bad i know thanks | NO - library, nothing of ours touches it |
| `placebo` | Placebo | 9.9.4 | 1 (one) library boi | NO - library, nothing of ours touches it |
| `prickle` | PrickleMC | 21.1.11 | Bringing Prickle, the JSON based configuration file format to Minecraft. | NO - library, nothing of ours touches it |
| `prism` | Prism | 1.0.11 | A library all about color! Provides lots of color-related functionality for dependent mods. | NO - library, nothing of ours touches it |
| `prismpanel` | PrismPanel | 0.0.2 | An unofficial, loader-neutral companion that refines Sodium's native video-settings interface.  | NO - library, nothing of ours touches it |
| `puzzleslib` | Puzzles Lib | 21.1.66 | Why it's called Puzzles, you ask? That's the puzzle! | NO - library, nothing of ours touches it |
| `resourcefulconfig` | Resourcefulconfig | 3.0.11 | A library for creating config files for your mod across multiple platforms. | NO - library, nothing of ours touches it |
| `resourcefullib` | Resourceful Lib | 3.0.12 | Team Resourceful Library | NO - library, nothing of ours touches it |
| `resourcepackoverrides` | Resource Pack Overrides | 21.1.0 | Ensures important resource packs stay always active and helps clean up the pack selection scree | NO - library, nothing of ours touches it |
| `smartbrainlib` | SmartBrainLib | 1.16.11 | A library mod for smarter Brains and easier usage of the Brain system. | COMPAT - dependency of Tensura |
| `supermartijn642configlib` | SuperMartijn642's Config Library | 1.1.8 | Config Lib makes dealing with config files just a bit easier. | NO - library, nothing of ours touches it |
| `supermartijn642corelib` | SuperMartijn642's Core Lib | 1.1.27 | SuperMartijn642's Core Lib adds lots of basic implementations for guis that allow for similar c | NO - library, nothing of ours touches it |
| `terrablender` | TerraBlender | 1.21.1-4.1.0.8 | A library mod for adding biomes in a simple and compatible manner with Minecraft's new biome/te | NO - library, nothing of ours touches it |
| `titanium` | Titanium | 1.21-4.0.56 | A Lib | NO - library, nothing of ours touches it |
| `yet_another_config_lib_v3` | YetAnotherConfigLib | 3.8.2+1.21.1-neoforge | YetAnotherConfigLib (yacl) is just that. A builder-based configuration library for Minecraft.  | NO - library, nothing of ours touches it |
| `yungsapi` | YUNG's API | 1.21.1-NeoForge-5.1.9 | API Library for YUNG's minecraft mods. | NO - library, nothing of ours touches it |
| `zeta` | Zeta | 1.1-41 | A fully featured Library designed around loading highly configurable, agile developed. modular  | NO - library, nothing of ours touches it |

## 6. Not checked / limits

- Nothing was run: no boot, no client, no GameTest. Every "likely" is from jar contents (mixin target strings, tags, lang keys) and our docs.
- Mixin targets come from string matches in the mixin classes of each jar (nested jar-in-jar mods such as the Rebalanced modules were not unpacked). Create/Sable/Quark list many `Entity`/`Player` hits that are plain gameplay, only the render targets were used for risk.
- Licences are the `license` field of each toml. Punchy / Fluid & Foolish were not touched (their licences forbid unpacking); Burnt is read by id only. Sable (PolyForm Shield), Supplementaries (Team License), Xaero, Waystones and Sophisticated mods are All Rights Reserved: use their public API or ids, never copy code.
- Recipes/loot of the pack's datapacks and the 3 Tensura "prestige quests" zips were not diffed against our namespace beyond the existing audit.
