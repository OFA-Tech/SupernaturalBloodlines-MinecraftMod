# show_accurate_skills: skill-by-skill audit (Vampirism 1.10.13, Werewolves 2.0.3.4)

Read-only research, 2026-12-07. Source of every row: the trees in `data/<mod>/vampirism/configured_skill_tree/*.json`, node files in `skill_node/`, lang names/descriptions in `assets/<mod>/lang/en_us.json`, `VampireSkills.java` (decompiled, ActionSkill mapping), and the show wiki pages below.

## Which show each kind follows (from our docs)
- Vampires, Originals, hybrids, witches, tribrids: The Vampire Diaries / The Originals / Legacies (SPECIES-RULES: Vampires, Originals, Hybrids, Witches sections).
- Werewolves: **Teen Wolf layer** (SPECIES-RULES "Werewolves (Teen Wolf layer)" R90-R96; packs/ranks/Alpha/True Alpha/spark/eyes are Teen Wolf). The werewolf *curse* and the hybrid werewolf side are TVD (R40-R42v).
- Hunters: the Five (TVD, R80-R84) plus Teen Wolf Argents/Code (brotherhood, plan 20d).

## Evidence sources
| Tag | Page | Fetch |
|---|---|---|
| [V] | https://vampirediaries.fandom.com/wiki/Vampire | webfetch OK (page truncated at line 1009 of 1536; full text re-read through the MediaWiki API) |
| [O] | https://vampirediaries.fandom.com/wiki/Original_Vampire | OK (same truncation; API re-read) |
| [H] | https://vampirediaries.fandom.com/wiki/Hybrid | OK via MediaWiki API (webfetch not used) |
| [W] | https://vampirediaries.fandom.com/wiki/Werewolf (TVD) | OK via API |
| [SH] | https://vampirediaries.fandom.com/wiki/Supernatural_Hunter | OK via API |
| [B5] | https://vampirediaries.fandom.com/wiki/Brotherhood_of_the_Five (and Hunter%27s_Mark) | OK via API |
| [MC] | https://vampirediaries.fandom.com/wiki/Mind_Compulsion | OK via API |
| [DA] | https://vampirediaries.fandom.com/wiki/Daylight_Amulet | OK via API |
| [VE] | https://vampirediaries.fandom.com/wiki/Vervain | OK via API |
| [Witch] | https://vampirediaries.fandom.com/wiki/Witch | OK via API (fetched, used lightly) |
| [TW] | https://teenwolf.fandom.com/wiki/Werewolf | webfetch OK |
| [TWA] | https://teenwolf.fandom.com/wiki/Alpha_Werewolf | OK via API (short page) |
| [TWH] | https://teenwolf.fandom.com/wiki/Hunters | OK via API |
| [TWB] | https://teenwolf.fandom.com/wiki/Wolfsbane | OK via API |
| [TWMA] | https://teenwolf.fandom.com/wiki/Mountain_Ash | OK via API |
| [TWE] | https://teenwolf.fandom.com/wiki/Emissary | OK via API |
| Argent | https://teenwolf.fandom.com/wiki/The_Argent_Family | OK via API |
| FAILED | teenwolf.fandom.com/wiki/Silver, /wiki/Hunter | the pages do not exist (API returned missing); silver is read from TVD [W] (werewolves are not weakened by silver) and [TWH] (silver bullets are a Code symbol) |
| thin | teenwolf.fandom.com/wiki/Teen_Wolf_Pack | fetched but gave no usable lines for the skills; pack facts come from our groups-lore.md |

Show facts used (quoted from the pages):
- [V] Myths: "Garlic", "Holy Items" and "Shapeshifting" (bat, wolf, rat, mist) are myths; "Former Powers": flight and weather were cut as "too supernatural".
- [V] Sunlight burns; only a witch-spelled lapis lazuli daylight ring stops it ([DA]). Hybrids walk in sun with no ring ([H] Day Walking).
- [V] Powers: strength, speed, agility, senses, durability, healing, immortality, emotions, mind compulsion (humans only, not other species), sire bond, telepathy, true face. No teleport, invisibility, freeze, projectiles, hissing.
- [O] Originals add: compulsion of vampires and hybrids, not witches, hunters or werewolves; sun still burns them (rings); only white oak kills.
- [H] Hybrids: day walking, shapeshift at will, venom, compulsion of humans only, silver immunity; no other powers.
- [W] Werewolf (TVD): curse, forced painful turn on full moon, not hurt by silver. [TW] Teen Wolf: Omega/Beta/Alpha, partial and rare full-wolf forms, senses, healing, strength, agility; eye colours; weak to wolfsbane, mountain ash, eclipse, electricity; no silver weakness.
- [SH]/[B5]/[TWH]: hunters use stakes, wooden bullets, vervain, crossbows, wolfsbane bullets, electroshock; no garlic, no holy items, no minions.

## Counts
| Mod | Tree | Nodes | Skills (rows) | LOCK |
|---|---|---|---|---|
| Vampirism | vampire/level | 24 | 28 | 13 |
| Vampirism | vampire/lord | 5 | 6 | 6 |
| Vampirism | hunter/level | 22 | 28 | 7 |
| Vampirism | hunter/lord | 6 | 7 | 7 |
| Werewolves | werewolf/level | 26 | 33 | 4 |
| Werewolves | werewolf/lord | 5 | 6 | 6 |
| **Total** | | **88** | **108** | **43** |

LOCK per mod: Vampirism 33, Werewolves 10.

Verdict totals: FITS 50, CONTRADICTS SHOW 11, NOT IN SHOW 47 (rows).

Policy used for LOCK: a skill whose effect the show contradicts, or that grants a combat/utility power the show never shows, or that duplicates something we already built show-accurately. Neutral crafting, quality-of-life, and anything the show shows is KEEP. "BRIDGE" = the node is a prerequisite for deeper nodes (see Enforcement).

## Table (one row per skill; a node with two skills is an either-or node, listed twice)

| Mod | Tree | Skill id | Name | What it does | Show verdict | Evidence | Action id (wheel/slots) | Recommendation |
|---|---|---|---|---|---|---|---|---|
| Vampirism | vampire/level | `vampirism:vampire` | Becoming a Vampire | Root: become a vampire (level tree start) | FITS | [V] Creation: vampires are reanimated humans who die with vampire blood in them | - | KEEP [ours: turning R20c] |
| Vampirism | vampire/level | `vampirism:night_vision` | Night Vision | Night vision | FITS | [V] Super Senses: vampires "see in total darkness" | - | KEEP |
| Vampirism | vampire/level | `vampirism:vampire_regeneration` | Regeneration | Action: regenerate health faster at a blood cost | FITS | [V] Healing Factor: wounds heal in seconds-minutes, faster on human blood | vampirism:regen | KEEP |
| Vampirism | vampire/level | `vampirism:fledgling` | No longer a fledgling | Unlocks turning into a bat and choosing to infect | CONTRADICTS SHOW | [V] Myths: shapeshifting into a bat is a myth; the only show flight was a removed early power. Infect: [V] Creation, vampires are made by blood then death, not by a bite | vampirism:bat + vampirism:infect (lang text; custom skill class) | LOCK (action: hide on wheel/slots + cancel toggle; BRIDGE (20 nodes below)) [ours: turning R20c-R20e (Ghoul) uses Sanguinare, so lock `bat` only and check `infect` before locking it] |
| Vampirism | vampire/level | `vampirism:vampire_rage` | Vampire Rage | Action: speed + damage boost at higher blood use | FITS | [V] Enhanced Emotions: anger makes a vampire fight above their age (Caroline "angrier") | vampirism:vampire_rage | KEEP |
| Vampirism | vampire/level | `vampirism:advanced_biter` | Advanced Biter | Allows you to suck blood more efficiently and stop at the right moment | FITS | [V] Weaknesses/Animal Blood: feeding control, a vampire can stop feeding | - | KEEP [ours: HUD bite R110] |
| Vampirism | vampire/level | `vampirism:sword_finisher` | Finisher | Instantly kill any non-vampire that has below X percent of their max health using a vampire sword | NOT IN SHOW | [V] no vampire finishing move; kills in the show are stake/heart/decapitation by hand | - | LOCK (passive: block purchase, disable if owned; BRIDGE (3 nodes below)) |
| Vampirism | vampire/level | `vampirism:dark_blood_projectile` | Dark Blood Projectile | Action: fire a blood projectile that deals damage | NOT IN SHOW | [V] Powers list: no ranged blood attack; ranged magic is witch-only [Witch] | vampirism:dark_blood_projectile | LOCK (action: hide on wheel/slots + cancel toggle; BRIDGE (2 nodes below)) |
| Vampirism | vampire/level | `vampirism:blood_charge` | Blood Charge | Sneak-right-click to recharge your blood while on the move | FITS | [V] Creation/Transitioning: donor blood bags feed a vampire (Caroline, Esther) | - | KEEP |
| Vampirism | vampire/level | `vampirism:freeze` | Freeze | Action: temporarily freeze all nearby mobs | NOT IN SHOW | [V] Powers list: no area paralysis; that is witch magic (spells, aneurysms) | vampirism:freeze | LOCK (action: hide on wheel/slots + cancel toggle) |
| Vampirism | vampire/level | `vampirism:sunscreen` | Sunscreen | Action: temporary immunity to direct sun damage, long cooldown | CONTRADICTS SHOW | [V] Sunlight + [DA]: sun burns until a witch-spelled lapis daylight ring; no self-cast timed immunity | vampirism:sunscreen | LOCK (action: hide on wheel/slots + cancel toggle; BRIDGE (6 nodes below)) [ours: Sun Ring / Ward of Daylight R21, R263, R273] |
| Vampirism | vampire/level | `vampirism:vampire_attack_speed` | Permanent Attack Speed Boost | Permanent attack speed boost | FITS | [V] Super Speed / reflexes | - | KEEP |
| Vampirism | vampire/level | `vampirism:vampire_speed` | Permanent Speed Boost | Permanent speed boost | FITS | [V] Super Speed (grows with age) | - | KEEP |
| Vampirism | vampire/level | `vampirism:blood_vision` | Blood Vision | Allows you to see entities through walls in the dark. Toggle with key | FITS | [V] Super Senses: smell blood from metres away; a loose fit for an x-ray | - | KEEP |
| Vampirism | vampire/level | `vampirism:blood_vision_garlic` | Garlic Blood Vision | Additionally identify entities with poisonous blood | CONTRADICTS SHOW | [V] Myths: garlic is a myth; the real poison is vervain [VE] | - | LOCK (passive: block purchase, disable if owned) |
| Vampirism | vampire/level | `vampirism:vampire_attack_damage` | Permanent Attack Damage Boost | Permanent attack damage boost | FITS | [V] Super Strength (grows with age) | - | KEEP |
| Vampirism | vampire/level | `vampirism:vampire_jump` | Permanent Jump Boost | Action: jump boost (lasting) | FITS | [V] Super Agility: jump very high (Elena onto a roof) | vampirism:jump_boost | KEEP |
| Vampirism | vampire/level | `vampirism:neonatal_decrease` | Fast Recovery | Decreases the duration of your neonatal form | FITS | [V] Transitioning: new vampires are weaker, power grows with age | - | KEEP |
| Vampirism | vampire/level | `vampirism:dbno_duration` | Swift Resurrection | Decreases the resurrection timer | FITS | [V] Weaknesses/Broken Neck: death-like state whose length depends on age | - | KEEP [ours: Downed/Neck Snap R214 sets its own times] |
| Vampirism | vampire/level | `vampirism:teleport` | Teleport | Action: teleport to the spot you look at | NOT IN SHOW | [V] Super Speed is a blur, not teleportation; no teleport in the species page | vampirism:teleport | LOCK (action: hide on wheel/slots + cancel toggle) |
| Vampirism | vampire/level | `vampirism:summon_bats` | Summon Bats | Action: summon a bat swarm (needs bat mode) to distract/blind | CONTRADICTS SHOW | [V] Myths: bat form is a myth; Damon-as-crow was cut ("Former Powers") | vampirism:summon_bat | LOCK (action: hide on wheel/slots + cancel toggle; BRIDGE (6 nodes below)) |
| Vampirism | vampire/level | `vampirism:less_sundamage` | Tough Skin | Suffer less damage from direct sunlight | CONTRADICTS SHOW | [V] Sunlight: only a daylight ring helps; no age or skill resistance | - | LOCK (passive: block purchase, disable if owned; BRIDGE (4 nodes below); either-or node (the other pick stays)) [ours: Elder's Skin S-VAM-7 is a pre-existing deviation (R21)] |
| Vampirism | vampire/level | `vampirism:water_resistance` | Water Resistance | Water no longer weakens you | FITS | [V] no water weakness in the show, so removing it is neutral | - | KEEP |
| Vampirism | vampire/level | `vampirism:less_blood_thirst` | Frugal Vampire | Reduces your thirst for blood | FITS | [V] Enhanced Emotions: bloodlust is controlled with age and practice | - | KEEP |
| Vampirism | vampire/level | `vampirism:vampire_disguise` | Disguise | Action: disguise as a non-vampire to trick mobs and players | NOT IN SHOW | [V] True Face: a vampire already looks human until they choose otherwise | vampirism:disguise_vampire | LOCK (action: hide on wheel/slots + cancel toggle; BRIDGE (2 nodes below)) [ours: Race Forms stand aside for Disguise (R428)] |
| Vampirism | vampire/level | `vampirism:half_invulnerable` | Damage Limiter | Action: blocks large hits, costs blood, slows you | NOT IN SHOW | [V] Super Durability is passive; no blood-paid damage cap | vampirism:half_invulnerable | LOCK (action: hide on wheel/slots + cancel toggle; BRIDGE (1 nodes below)) |
| Vampirism | vampire/level | `vampirism:vampire_invisibility` | Invisibility | Action: become invisible | NOT IN SHOW | [V] no invisibility; speed blur only | vampirism:vampire_invisibility | LOCK (action: hide on wheel/slots + cancel toggle) |
| Vampirism | vampire/level | `vampirism:hissing` | Hissing | Action: disorient nearby entities | NOT IN SHOW | [V] no hissing power ("disorient") in the powers list | vampirism:hissing | LOCK (action: hide on wheel/slots + cancel toggle) |
| Vampirism | vampire/lord | `vampirism:vampire_lord` | Become a Vampire Lord |  | NOT IN SHOW | [V]/[H] Sire Bond and armies (Marcel, Klaus hybrids) exist; no lord rank | - | LOCK (passive: block purchase, disable if owned; BRIDGE (4 nodes below)) [ours: lines R120+, clans/covens plan 20b-c] |
| Vampirism | vampire/lord | `vampirism:vampire_minion_stats_increase` | Better Minions | Increases some stats of your minion | NOT IN SHOW | [H] Sire Bond: hybrids obey their sire; no stat system | - | LOCK (passive: block purchase, disable if owned) [ours: clans/covens] |
| Vampirism | vampire/lord | `vampirism:lord_speed` | Lord Movement Speed | Action: speed aura for nearby faction members | NOT IN SHOW | no faction aura in either show | vampirism:lord_speed | LOCK (action: hide on wheel/slots + cancel toggle; either-or node (the other pick stays)) [ours: pack/clan perks] |
| Vampirism | vampire/lord | `vampirism:lord_attack_speed` | Lord Attack Speed | Action: attack-speed aura for nearby faction members | NOT IN SHOW | no faction aura in either show | vampirism:lord_attack_speed | LOCK (action: hide on wheel/slots + cancel toggle; either-or node (the other pick stays)) [ours: pack bonus R94 (Teen Wolf Pack)] |
| Vampirism | vampire/lord | `vampirism:vampire_minion_collect` | Blood collect | Send your minions to collect blood | NOT IN SHOW | no blood-fetching minions | - | LOCK (passive: block purchase, disable if owned) |
| Vampirism | vampire/lord | `vampirism:minion_recovery` | Minion Recovery | Speeds up the time your minions need to recover | NOT IN SHOW | no minion system | - | LOCK (passive: block purchase, disable if owned) |
| Vampirism | hunter/level | `vampirism:hunter` | Becoming an Hunter | Root: become a hunter | FITS | [SH]/[B5] the Five are made by a Hunter's Mark; Teen Wolf Argents [TWH] hunt by Code | - | KEEP [ours: Hunters of the Five R80-R84] |
| Vampirism | hunter/level | `vampirism:stake1` | How to use a Stake | Instantly kill any Vampire that has below X percent of its max health with a stake | FITS | [V] Wood: a stake through the heart kills a vampire | - | KEEP [ours: white oak R32] |
| Vampirism | hunter/level | `vampirism:weapon_table` | Hunter Weapon Table | Learn how to use the Hunter Weapon Table | FITS | [SH] hunters use special weapons (stake sniper rifle, wooden bullets) | - | KEEP |
| Vampirism | hunter/level | `vampirism:hunter_disguise` | Hunter Disguise | Action: cut your detection/visibility radius vs mobs and players | NOT IN SHOW | [SH] hunters hide only the mark (invisible until complete); no stealth action | vampirism:disguise_hunter | LOCK (action: hide on wheel/slots + cancel toggle; BRIDGE (18 nodes below)) |
| Vampirism | hunter/level | `vampirism:basic_alchemy` | Basic Alchemy | Learn how to use the Alchemical Cauldron to craft awesome things. | FITS | [SH] hunters use vervain darts and grenades; [TWB] wolfsbane is brewed | - | KEEP |
| Vampirism | hunter/level | `vampirism:garlic_diffuser` | Vampire Repelling | Learn how to craft a garlic diffuser to keep those Vampires away. | CONTRADICTS SHOW | [V] Myths: garlic repels nothing; vervain is the real weakness [VE] | - | LOCK (passive: block purchase, disable if owned; BRIDGE (4 nodes below)) |
| Vampirism | hunter/level | `vampirism:crucifix_wielder` | Crucifix Wielder | Learn how to properly use a crucifix | CONTRADICTS SHOW | [V] Myths: holy items (crosses, holy water) are a myth | - | LOCK (passive: block purchase, disable if owned; BRIDGE (3 nodes below)) |
| Vampirism | hunter/level | `vampirism:purified_garlic` | Purified Garlic | Purify your garlic to increase its effect. Boost your garlic diffuser with it. | CONTRADICTS SHOW | [V] Myths: garlic | - | LOCK (passive: block purchase, disable if owned; BRIDGE (2 nodes below); either-or node (the other pick stays)) |
| Vampirism | hunter/level | `vampirism:enhanced_blessing` | Greater Blessing | Your blessings may create more powerful items. | CONTRADICTS SHOW | [V] Myths: holy items / blessings | - | LOCK (passive: block purchase, disable if owned; BRIDGE (2 nodes below); either-or node (the other pick stays)) |
| Vampirism | hunter/level | `vampirism:garlic_diffuser_improved` | Improved Diffuser | Learn how to craft a garlic diffuser with a higher range | CONTRADICTS SHOW | [V] Myths: garlic | - | LOCK (passive: block purchase, disable if owned; BRIDGE (1 nodes below); either-or node (the other pick stays)) |
| Vampirism | hunter/level | `vampirism:ultimate_crucifix` | Crucifixion | Allows you to utilize the most holy crucifix | CONTRADICTS SHOW | [V] Myths: holy items | - | LOCK (passive: block purchase, disable if owned; BRIDGE (1 nodes below); either-or node (the other pick stays)) |
| Vampirism | hunter/level | `vampirism:hunter_awareness` | Vampire Awareness | Action: sense nearby vampire players/entities | FITS | [SH] Tracking: huntresses sense and track vampires marked by them | vampirism:awareness_hunter | KEEP [ours: prey glow R81] |
| Vampirism | hunter/level | `vampirism:multitask_brewing` | Multitask Brewing | Brew 5 instead of 3 potions with the potion table at once | NOT IN SHOW | neutral crafting speed; no show claim | - | KEEP |
| Vampirism | hunter/level | `vampirism:durable_brewing` | Durable Brewing | Learn expensive recipes to brew very long lasting potions | NOT IN SHOW | neutral crafting; no show claim | - | KEEP |
| Vampirism | hunter/level | `vampirism:concentrated_brewing` | Concentrated Brewing | Learn expensive recipes to brew very strong potions | NOT IN SHOW | neutral crafting; no show claim | - | KEEP |
| Vampirism | hunter/level | `vampirism:swift_brewing` | Swift Brewing | Speed up your brewing process | NOT IN SHOW | neutral crafting; no show claim | - | KEEP |
| Vampirism | hunter/level | `vampirism:efficient_brewing` | Efficient Brewing | Less is more | NOT IN SHOW | neutral crafting; no show claim | - | KEEP |
| Vampirism | hunter/level | `vampirism:master_brewer` | Master Brewer | Master some completely new potions | NOT IN SHOW | neutral crafting; no show claim | - | KEEP |
| Vampirism | hunter/level | `vampirism:potion_resistance` | Potion Resistance | Action: remove certain negative potion effects | NOT IN SHOW | [SH] hunters are immune to compulsion, not to potions; harmless | vampirism:potion_resistance_hunter | KEEP |
| Vampirism | hunter/level | `vampirism:concentrated_durable_brewing` | Concentrated and Durable Brewing | Long and Strong is finally possible | NOT IN SHOW | neutral crafting; no show claim | - | KEEP |
| Vampirism | hunter/level | `vampirism:hunter_attack_speed` | Increased Attack Speed | Permanent attack speed boost | FITS | [SH] peak human speed and reflexes | - | KEEP |
| Vampirism | hunter/level | `vampirism:hunter_attack_damage` | Increased Attack Damage | Permanent attack damage boost | FITS | [SH] peak human strength | - | KEEP |
| Vampirism | hunter/level | `vampirism:double_crossbow` | Double It | Unlocks Double Crossbow | FITS | [TWH] hunters use crossbows | - | KEEP |
| Vampirism | hunter/level | `vampirism:hunter_attack_speed_advanced` | Attack Swift as the Wind | Reduce your attack cooldown even further | FITS | [SH] peak human speed | - | KEEP |
| Vampirism | hunter/level | `vampirism:enhanced_weapons` | Enhanced Weapons | Allow crafting enhanced weapons including crossbows | FITS | [TWH] crossbows, wolfsbane bullets, Flash Bolts | - | KEEP |
| Vampirism | hunter/level | `vampirism:enhanced_armor` | Enhanced Armor | Unlock crafting enhanced versions of hunter armors | NOT IN SHOW | neutral; no armour system in the show | - | KEEP |
| Vampirism | hunter/level | `vampirism:tech_weapons` | Technology | Learn how to build some advanced weapons | FITS | [SH] stake-firing sniper rifle, explosive stakes; [TWH] electroshock weapon | - | KEEP |
| Vampirism | hunter/level | `vampirism:stake2` | How to Actually use a Stake |  | FITS | [V] Wood: a stake to the heart kills | - | KEEP [ours: white oak R32] |
| Vampirism | hunter/lord | `vampirism:hunter_lord` | Become a Hunter Lord |  | NOT IN SHOW | [SH]/[B5] the Five have no leader rank; Argents follow the Code [TWH] | - | LOCK (passive: block purchase, disable if owned; BRIDGE (5 nodes below)) [ours: Brotherhood plan 20d] |
| Vampirism | hunter/lord | `vampirism:hunter_minion_stats_increase` | Better Minions | Increases some stats of your minion | NOT IN SHOW | hunters have no minions in either show | - | LOCK (passive: block purchase, disable if owned; BRIDGE (1 nodes below)) [ours: Brotherhood] |
| Vampirism | hunter/lord | `vampirism:minion_tech_crossbows` | Technology | Minions can use Semi-Auto Crossbows | NOT IN SHOW | hunters have no minions | - | LOCK (passive: block purchase, disable if owned) |
| Vampirism | hunter/lord | `vampirism:lord_speed` | Lord Movement Speed | Action: speed aura for nearby faction members | NOT IN SHOW | no faction aura in either show | vampirism:lord_speed | LOCK (action: hide on wheel/slots + cancel toggle; either-or node (the other pick stays)) [ours: pack/clan perks] |
| Vampirism | hunter/lord | `vampirism:lord_attack_speed` | Lord Attack Speed | Action: attack-speed aura for nearby faction members | NOT IN SHOW | no faction aura in either show | vampirism:lord_attack_speed | LOCK (action: hide on wheel/slots + cancel toggle; either-or node (the other pick stays)) [ours: pack bonus R94 (Teen Wolf Pack)] |
| Vampirism | hunter/lord | `vampirism:hunter_minion_collect` | Equipment collect | Send your minions to collect resources | NOT IN SHOW | hunters have no minions | - | LOCK (passive: block purchase, disable if owned) |
| Vampirism | hunter/lord | `vampirism:minion_recovery` | Minion Recovery | Speeds up the time your minions need to recover | NOT IN SHOW | no minion system | - | LOCK (passive: block purchase, disable if owned) |
| Werewolves | werewolf/level | `werewolves:werewolf` | Becoming a Werewolf | Root: become a werewolf | FITS | [TW] bitten by an Alpha or born | - | KEEP [ours: R11, R90-R92] |
| Werewolves | werewolf/level | `werewolves:human_form` | Partial Turn | Action: unlocks the first humanlike (partial) werewolf form | FITS | [TW] Appearance: shift to varying degrees, mostly the nearly-human form | werewolves:human_form | KEEP |
| Werewolves | werewolf/level | `werewolves:night_vision` | Night Vision | See in the night in werewolf form | FITS | [TW] Perks: eyeshine, heightened senses in the dark | - | KEEP |
| Werewolves | werewolf/level | `werewolves:sense` | Sense | Action: sense nearby mobs through walls | FITS | [TW] Abilities: heightened senses; chemosignals, scent | werewolves:sense | KEEP |
| Werewolves | werewolf/level | `werewolves:rage` | Rage | Action: temporarily more damage to targets | FITS | [TW] Enhanced Strength; emotion drives the shift | werewolves:rage | KEEP |
| Werewolves | werewolf/level | `werewolves:beast_form` | Beast Form | Action: Beast form, focused on attack power | FITS | [TW] Appearance: bipedal wolf-like creature, Peter's monstrous form | werewolves:beast_form | KEEP [ours: R96 moon control rations full forms] |
| Werewolves | werewolf/level | `werewolves:thick_fur` | Thick Fur | Blocks more incoming damage | NOT IN SHOW | [TW] no extra armour; healing instead | - | KEEP |
| Werewolves | werewolf/level | `werewolves:stun_bite` | Stun Bite | Your bite attack temporarily makes the target unable to move | NOT IN SHOW | [TWA] an Alpha bite turns or kills; no stun effect | - | LOCK (passive: block purchase, disable if owned; BRIDGE (3 nodes below); either-or node (the other pick stays)) |
| Werewolves | werewolf/level | `werewolves:bleeding_bite` | Bleeding Bite | Your bite attack inflicts deep wounds on the target, draining blood and damage over time | FITS | [TWA] wounds from an Alpha heal slowly | - | KEEP |
| Werewolves | werewolf/level | `werewolves:health_after_kill` | Bloodlust | Regenerate health after a kill | NOT IN SHOW | [TW] only the rumour that Alphas grow by killing; healing is general | - | KEEP |
| Werewolves | werewolf/level | `werewolves:beast_rage` | Beast Rage | While raging you ignore the day time penalty of your werewolf form | FITS | [TW] no daytime penalty for werewolves, so removing it fits | - | KEEP |
| Werewolves | werewolf/level | `werewolves:fear` | Frightening | Action: nearby mobs flee from you | NOT IN SHOW | [TW] only the Alpha roar frightens, and not via a skill | werewolves:fear | LOCK (action: hide on wheel/slots + cancel toggle) [ours: Roar R94 / Roar's Echo S-WOL-6] |
| Werewolves | werewolf/level | `werewolves:damage` | Improved Damage | Permanently deal more damage in werewolf form | FITS | [TW] Enhanced Strength | - | KEEP |
| Werewolves | werewolf/level | `werewolves:jump` | Jump | Jump higher when in werewolf form | FITS | [TW] Enhanced Agility: jump | - | KEEP |
| Werewolves | werewolf/level | `werewolves:speed` | Improved Speed | Run faster when in werewolf form | FITS | [TW] Enhanced Agility: run | - | KEEP |
| Werewolves | werewolf/level | `werewolves:survival_form` | Survivalist Form | Action: Survivalist form, focused on speed | FITS | [TW] Evolved Werewolf: a full wolf form, rare (Laura, Talia, Derek only) | werewolves:survival_form | KEEP [ours: R96 gates forms; rarity not enforced] |
| Werewolves | werewolf/level | `werewolves:wolf_pawn` | Wolf Pawn | Receive no damage from blocks like cacti, berry bushes & magma blocks, receive less damage from falling and walk on powder snow without sinking | NOT IN SHOW | [TW] no immunity to cacti or magma; agility only | - | KEEP |
| Werewolves | werewolf/level | `werewolves:climber` | Climber | Automatically step up blocks when in Survivalist Form | FITS | [TW] Enhanced Agility: climb | - | KEEP |
| Werewolves | werewolf/level | `werewolves:efficient_diet` | Efficient Diet | Reduce food saturation consumption in werewolf form | NOT IN SHOW | [TW] no diet system | - | KEEP |
| Werewolves | werewolf/level | `werewolves:arrow_awareness` | Arrow Awareness | You have a high chance to dodge arrows when moving in werewolf form | FITS | [TW] reflexes; they catch and dodge arrows | - | KEEP |
| Werewolves | werewolf/level | `werewolves:movement_tactics` | Movement Tactics | Adds a chance to dodge attacks while sprinting in werewolf form | FITS | [TW] reflexes | - | KEEP |
| Werewolves | werewolf/level | `werewolves:leap` | Leap | Action: leap toward the look direction with an extra key on jump | FITS | [TW] Enhanced Agility: jump; [W] hybrids leap too | werewolves:leap | KEEP [ours: Hybrid Leap R212] |
| Werewolves | werewolf/level | `werewolves:howling` | Howling | Action: boosts attack speed of you and fellow werewolves | NOT IN SHOW | [TW] wolves howl to call or lure; no attack-speed buff | werewolves:howling | LOCK (action: hide on wheel/slots + cancel toggle; BRIDGE (8 nodes below)) [ours: Roar R94] |
| Werewolves | werewolf/level | `werewolves:wolf_pack` | Wolf Pack | Summons wolves when you howl | NOT IN SHOW | [TW] no summoned wolves; packs are people | - | LOCK (passive: block purchase, disable if owned; BRIDGE (7 nodes below); either-or node (the other pick stays)) [ours: packs R94] |
| Werewolves | werewolf/level | `werewolves:digger` | Digger | Increases the speed at which you dig with your claws and increases the tool tier and damage of your claw | NOT IN SHOW | neutral tool speed; claws are in the show but not digging | - | KEEP |
| Werewolves | werewolf/level | `werewolves:not_meat` | Not Meat? | Be able to eat food that's not meat | FITS | [TW] no meat-only diet in the show; removing the limit is neutral | - | KEEP |
| Werewolves | werewolf/level | `werewolves:health_reg` | Improved Regeneration | You regenerate your health faster | FITS | [TW] Accelerated Healing | - | KEEP |
| Werewolves | werewolf/level | `werewolves:free_will` | Free Will | You are no longer forced into werewolf form at full moon | FITS | [TW] Minor Weaknesses: control comes with will and practice | - | KEEP [ours: moon control R96 (counts Free Will)] |
| Werewolves | werewolf/level | `werewolves:silver_blooded` | Silver Blooded | The effect silver has on you is reduced | FITS | [W] Silver: werewolves are not hurt by silver; [TWH] silver bullets are a Code symbol | - | KEEP [ours: R95 lists Silver as a weakness, which conflicts; review] |
| Werewolves | werewolf/level | `werewolves:wear_armor` | Wear Armor | You are able to wear armor | FITS | [TW] clothes survive the bipedal forms | - | KEEP |
| Werewolves | werewolf/level | `werewolves:water_lover` | Water Lover | Receive no de-buff from being under water | FITS | [TW] no water weakness | - | KEEP |
| Werewolves | werewolf/level | `werewolves:hide_name` | Hide Name | Action: hide your name in any werewolf form | FITS | [TW] Unique Abilities: inhibit their scent | werewolves:hide_name | KEEP |
| Werewolves | werewolf/level | `werewolves:enhanced_digger` | Enhanced Digger | Increases the speed at which you dig with your claws and increases the tool tier and damage of your claw | NOT IN SHOW | neutral tool speed | - | KEEP |
| Werewolves | werewolf/lord | `werewolves:werewolf_lord` | Become a Werewolf Lord |  | NOT IN SHOW | [TW] Alpha is the leader rank, not a lord skill | - | LOCK (passive: block purchase, disable if owned; BRIDGE (4 nodes below)) [ours: ranks R91, packs R94] |
| Werewolves | werewolf/lord | `werewolves:werewolf_minion_stats_increase` | Better Minions | Increases some stats of your minion | NOT IN SHOW | [TWA] Alphas have limited mental control of betas; no stat system | - | LOCK (passive: block purchase, disable if owned) [ours: packs] |
| Werewolves | werewolf/lord | `vampirism:lord_speed` | Lord Movement Speed | Action: speed aura for nearby faction members | NOT IN SHOW | no faction aura in either show | vampirism:lord_speed | LOCK (action: hide on wheel/slots + cancel toggle; either-or node (the other pick stays)) [ours: pack/clan perks] |
| Werewolves | werewolf/lord | `vampirism:lord_attack_speed` | Lord Attack Speed | Action: attack-speed aura for nearby faction members | NOT IN SHOW | no faction aura in either show | vampirism:lord_attack_speed | LOCK (action: hide on wheel/slots + cancel toggle; either-or node (the other pick stays)) [ours: pack bonus R94 (Teen Wolf Pack)] |
| Werewolves | werewolf/lord | `werewolves:werewolf_minion_collect` | Collect Resources | Send your minions to collect resources | NOT IN SHOW | no resource-fetching minions | - | LOCK (passive: block purchase, disable if owned) |
| Werewolves | werewolf/lord | `vampirism:minion_recovery` | Minion Recovery | Speeds up the time your minions need to recover | NOT IN SHOW | no minion system | - | LOCK (passive: block purchase, disable if owned) |


## Notes on the table

- **Names:** Vampirism's lang file has no `skill.*` name for most action skills; the name shown is the action's (`action.<mod>.<id>`). The either-or nodes are listed twice, one row per skill.
- **jump_boost:** the skill `vampirism:vampire_jump` is an `ActionSkill` for the action `vampirism:jump_boost` (a lasting action), so it is an action on the wheel even though the lang calls it "Permanent Jump Boost". It FITS (TVD super agility) and stays.
- **fledgling:** its class is a custom one; the lang text says it unlocks both turning into a bat and choosing to infect. Not confirmed from code which action ids it toggles (the decompile shows `new 1(2, true)` only). Treat as `bat` + `infect`.
- **Locked pieces that our mod already covers show-accurately ("covered by ours"):** sun immunity (Sun Ring / Ward of Daylight R21, R263, R273 replace Sunscreen); compulsion (R23, Silver Tongue; Vampirism has no compulsion skill); bite (HUD Bite R110, bite_vampire_cost R20f); turning (R20c-R20e replace Infect); white oak / line death (R32, R122); prey glow (R81, replaces much of Vampire Awareness); packs, Roar, Alpha ranks (R91, R94 replace Howling, Frightening, the werewolf lord tree); clans, covens, Brotherhood (plans 20b-d replace the three lord trees); Neck Snap, Rip Heart, Hybrid Leap (R212-R214, our own actions, not in these trees).
- **Hybrids (R524):** the seven vampire actions made usable for a hybrid type are regen, vampire_rage, vampire_invisibility, hissing, freeze, dark_blood_projectile, teleport. With the switch ON, five of those seven are LOCK (invisibility, hissing, freeze, projectile, teleport), so a hybrid keeps regen and rage. Hybrids are still Day Walkers in the show and need no sunscreen (already excluded by R524).
- **One conflict in our own rules, not in these trees:** SPECIES-RULES R95 lists **Silver** as a werewolf weakness, but both TVD [W] and Teen Wolf [TWH] say silver does not hurt werewolves. `werewolves:silver_blooded` is therefore a FITS/KEEP skill that repairs a non-show penalty. Worth a separate owner decision.
- **Also not show-accurate in our own set (S-VAM-7 Elder's Skin):** it stands for `less_sundamage`; if `less_sundamage` is locked, Elder's Skin has the same problem (a sun-resistance skill the show does not have). Not changed here.
- **Candidates I kept but you may want to lock:** `vampirism:blood_vision` (an x-ray is only a loose fit of super senses), `werewolves:survival_form` (the full wolf form is rare in Teen Wolf, only Evolved Werewolves), `vampirism:potion_resistance`, `werewolves:wolf_pawn`.

## Actions on our wheel and slots (what locking must hide)

Everything the wheel, the six slots and the action key list for Vampirism/Werewolves goes through two classes:
- `parts/hud/action/FactionActions.java`: `unlockedIds(p)` builds the wheel list, `unlocked(p,id)` gates slot use, `toggle(...)` returns `PERM.NOT_UNLOCKED` and calls `handler.toggleAction`. `serving()` also routes a hybrid's vampire actions through `VampireSideActions` (R524).
- `parts/hud/wheel/FactionProvider.java` (wheel entries) and `parts/hud/action/VampireSideActions.java` (`unlockedIds`, the hybrid side).

Our own wheel actions (Bite, Rip Heart, Neck Snap, Hybrid Leap, the other `ExtraActions`) are ours and show-accurate: never locked. Vampirism's Vision entry (`VampirismVision`) is tied to `blood_vision` (KEEP).

Actions that would be locked and are on the wheel/slots when owned (15 ids):
`vampirism:bat` (+ `infect`, see note), `summon_bat`, `sunscreen`, `teleport`, `dark_blood_projectile`, `freeze`, `half_invulnerable`, `vampire_invisibility`, `hissing`, `disguise_vampire`, `disguise_hunter`, `lord_speed`, `lord_attack_speed`, `werewolves:howling`, `werewolves:fear`.

Kept actions (stay on the wheel): `regen`, `vampire_rage`, `jump_boost`, `awareness_hunter`, `potion_resistance_hunter`, `werewolves:human_form`, `rage`, `beast_form`, `survival_form`, `sense`, `leap`, `hide_name`.

## How the lock can be enforced

One server config, working name `show_accurate_skills` (COMMON, default false, with an Admin row, like the R213 tweak keys), plus one pure rule class in `core/skillmap` (`ShowLockRules.locked(skillId)` holding the list above), so the same list drives the server, the map and the tests. Five hooks:

1. **Purchase (server):** `SkillMapService.unlock` -> `ModSkillService.unlockAny` -> `unlockSkill` -> `check()` already returns early refusals (ghoul, unknown, wrong faction). Add `show_locked` there (a lang line `supernaturalbloodlines.supernatural.modskill.refuse.show_locked`). `VampireSide.unlock` (the hybrid path) needs the same check.
2. **Vampirism's own screen (fallback) and the old route:** `SkillUnlockMixin` (`ServerPayloadHandler.handleUnlockSkillPacket`, HEAD, cancellable) currently claims only a hybrid's vampire skills; add a branch that cancels any locked skill id for everyone. It is already installed only when `SupernaturalMixinPlugin` finds the target, so no new mixin is needed.
3. **Map display (client):** add `SHOW_LOCKED` to `core/skillmap/LockReason` (the enum already has COVERED, NOT_YOUR_KIND, RUNG...) and draw it as the locked state with "Not in the show". The client reads the flag through the existing `TweakSync.Payload` (the previews flag rides there), so nothing is decided on the client.
4. **Wheel and slots:** in `FactionActions.unlocked(Player, id)` and `unlockedIds` return false for a locked action id when the switch is on, so FactionProvider, VampireSideActions and the slot picker all drop it; `toggle` then answers `NOT_UNLOCKED`. Back that with a `ActionEvent.ActionActivatedEvent` listener (cancel) so Vampirism's own action key is covered too (the same event `ForcedShift` and `WolfsbaneRules` already hook). End any lasting locked action in progress when the switch flips.
5. **Passives (sword finisher, less_sundamage, blood_vision_garlic, garlic/crucifix recipes):** nothing to hook if the skill is never owned: Vampirism checks `isSkillEnabled`. So purchase-blocking is the whole enforcement for passives.

### The prerequisite chain problem (important)

23 of the 43 LOCK rows are on nodes that other nodes depend on ("BRIDGE" in the table). Examples: `fledgling` gates 20 nodes below it, `hunter_disguise` gates 18, `werewolves:howling` 8, `sunscreen` 6, `summon_bats` 6. In the hunter alchemy chain the garlic and crucifix nodes sit in front of `hunter_awareness` (FITS), so a pure "cannot buy" lock would also strand skills the show supports. Vampirism's `SkillHandler.canSkillBeEnabled` returns `PARENT_NOT_ENABLED` for a child whose parent is not owned, and `enableSkill(skill, boolean)` itself does not check the parent (decompile, `hs/SkillHandler.txt`; **not run, needs a GameTest**). Two ways:
- **A (simple): the bridge node stays buyable but inert.** Its action is hidden and refused, its passive does nothing; the map labels it "No effect (not in the show)". Players spend the point for nothing, so also give a one-line refund.
- **B (pick): skip the bridge.** `ModSkillService` buys a child when the only missing ancestors are all locked, after checking `getLeftSkillPoints() >= cost`, then calls `enableSkill`. No point wasted and the tree stays reachable. Needs one GameTest proving the child is accepted and that Vampirism's own screen still renders it.
I recommend **B**, with **A** as the fallback if the GameTest shows Vampirism's screen or save breaks on an orphan child.

## Already-unlocked skills: disable, do not only block new purchases

Blocking only new purchases leaves a player who bought sunscreen or bat form with it for good, so the mode would not be accurate on an existing server. Recommend **disable, reversibly**:
- When the switch is ON (at login and when the config reloads), for each owned locked skill call `ISkillHandler.disableSkill(skill)` for passives and rely on the action rules (hook 4) for actions, and remember the ids in a small saved list per player ("suspended"). Vampirism computes spent points from the enabled skills, so a disabled skill's points come back automatically.
- When the switch goes OFF, re-enable the suspended skills without a point check (they were paid for) and clear the list. Nothing is lost either way.
- The map shows suspended ones as "Suspended (not in the show)". Do not delete anything and do not refund by hand.
- A simpler fallback, if you do not want a saved list: keep ownership, only suppress actions; passives would stay active, which is not accurate (sun resistance, sword finisher).

## Default

Recommend **OFF** by default: it matches "buyable as normal when OFF", it is non-destructive for existing worlds and for the bought skills, every comparable tweak (R213) ships `false`, and a server that wants the show can switch it on (and later the tool can offer it in the Admin page per server). If the owner wants a "show server" preset, set it ON only in that preset.

## Work estimate if built

Small: one rule class + test, one config key and Admin row, three server hooks (service check, mixin branch, action filter + event), one map state, ~15 lang lines, GameTests for: locked purchase refused, locked action hidden/refused on wheel and slots and by the Vampirism key, bridge-skip buys the child, suspend/restore round trip, hybrid R524 actions narrowed, Vampirism-absent path unchanged (no Vampirism class loaded when only Tensura is present).

