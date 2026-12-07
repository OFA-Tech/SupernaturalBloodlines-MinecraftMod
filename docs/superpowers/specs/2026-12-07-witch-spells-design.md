# Witch spells design (2026-12-07; owner-approved scope, lead's picks marked)

Branch `feature/witch-spells` (from main b05e03ac). Sources: `2026-12-07-witch-hunter-lore.md` (spells, incantations, Mushoku tiers), `2026-12-07-witch-hunter-recon.md` (our witch features, `ExtraActions`, Tensura attributes).
Rules R780-R789 (SPECIES-RULES.md). Follows `required-mods-rule.md`.

## 1. What it is

Witch types (witch, siphoner, heretic, tribrid; `Species.isWitchType`-style check, see `core/bloodline/Species.java:13`) get **13 spells**, each a node of a witch branch on the skill map (Supernatural region, our SP), each an `ExtraActions.Action` on the wheel and the six slots. They need Enchanted (owner, 2026-12-07: it brings the witch species) and work without Tensura or Vampirism. `supernatural` is an anyOf part, so the gate is a plain `isLoaded("enchanted")` at each install site, a `"mod": "enchanted"` in each of the 13 skill files (hidden node and tree rows without it) and `needs(ENCHANTED)` on every Admin row below; see R780. Config switch `witch_spells` (default on) in `supernaturalbloodlines-supernatural.toml`, with an Admin row.

| # | Skill | Spell (incantation) | Set | Base cost | Cooldown | Aim | Effect at Beginner |
|---|---|---|---|---|---|---|---|
| 1 | S-SPL-1 | Incendia | show | 8 | 4 s | cone, 7 blocks | ignites for 3 s, 2 magic damage |
| 2 | S-SPL-2 | Motus | show | 10 | 6 s | target, 20 | throws the target 1.4 along the look vector, +0.4 up |
| 3 | S-SPL-3 | Scutum | show | 15 | 15 s | self | 4 s: projectiles that would hit are deflected and cancelled |
| 4 | S-SPL-4 | Healing | Mushoku | 15 | 10 s | target 8 or self | heals 6 (3 hearts), clears poison |
| 5 | S-SPL-5 | Ah Sha Lana | show | 20 | 20 s | target, 16 | Slowness III 4 s + Wither 5 s; on a vampire or werewolf (`Supernatural.isPrey`) a 3 s stun (Slowness VII, Mining Fatigue III) |
| 6 | S-SPL-6 | Phasmatos Somnus | show | 18 | 25 s | target, 12 | 5 s sleep: a mob loses its AI, a player gets Blindness and Slowness VII; any damage wakes it |
| 7 | S-SPL-7 | Fluctus inpulsa | show | 20 | 12 s | self, radius 5 | knockback 1.2 away from the caster, 3 magic damage |
| 8 | S-SPL-8 | Bulla | show | 25 | 30 s | self, dome radius 3 | 5 s: whoever is outside at the cast cannot walk in, whoever is inside cannot walk out |
| 9 | S-SPL-9 | Stone Cannon | Mushoku | 12 | 5 s | target, 32 | 8 damage that ignores armour (a spinning stone, hitscan with a particle trail) |
| 10 | S-SPL-10 | Quagmire | Mushoku | 22 | 20 s | ground at target, radius 4 | 6 s: Slowness VII and no jump for everyone in the mud |
| 11 | S-SPL-11 | Deep Mist | Mushoku | 25 | 40 s | self, radius 5 | 12 s: a fog; players inside are invisible (ambient, no particles), mobs outside 3 blocks lose them as a target, their nameplates are hidden |
| 12 | S-SPL-12 | Lightning | Mushoku | 28 | 18 s | target, 24 | a visual-only bolt, 6 damage, 2 s paralysis (Slowness VII, Weakness, Mining Fatigue) |
| 13 | S-SPL-13 | Vados | show | 50 | 60 s | point, 24 | the ultimate: an explosion of radius 3: 14 damage at the centre falling to 0 at the edge, no block damage |

Prerequisites (the `after` of the tree entry, rungs <= 4 because rung 5 of every witch ladder needs Tensura): 1 r1; 2 r1>1; 3 r2>1; 4 r2>3; 5 r2>2; 6 r3>5; 7 r3>2; 8 r3>3; 9 r3>2; 10 r4>9; 11 r4>8; 12 r4>7; 13 r4>12. Every node costs 1 SP. The four ladders (witch, siphoner, heretic, tribrid) pay +2, +3, +4, +4 SP on rungs 1 to 4 (13 SP, exactly the branch). Players who passed a rung before this change do not get the SP back (lead's pick: the ladder pays on the next rungs; documented in CHANGELOG).

Incantations are from the lore file: "Incendia!", "Motus!", "Scutum!", "Surgere sanus!" (Healing, invented: the lore has no healing spell; lead's pick), "Ah Sha Lana!", "Phasmatos Somnus!", "Fluctus inpulsa!", "Bulla!", "Lapis rotans!" (Stone Cannon, invented), "Terra mollis!" (Quagmire, invented), "Caligo profunda!" (Deep Mist, invented), "Fiate fulguris!", "Vados!".

## 2. Cost: one source per cast, never two

`WitchCost.source(...)` (pure, `core/witch`) picks exactly one:

1. Siphoner or heretic: the **siphon meter** (`BloodlineState.siphonedPower`, cap 1,000, 1,500 with S-SIP-1). Cost = mana cost x `witch_siphon_per_mana` (5). Incendia 8 -> 40 power: one siphon (50) feeds one. Vados 50 -> 250. Always, with or without Tensura (they fuel by siphoning; lead's pick: tribrids do not, a tribrid can siphon but pays like a witch).
2. Otherwise with Tensura loaded **and** the player having Tensura storage: **magicule** = mana cost x `witch_magicule_per_mana` (10) x the player's `MAGIC_COST_MULTIPLIER` attribute value (lead's pick on the conversion: 10 magicule per mana, so Incendia is 80 and Vados 500, a few percent of an awakened player's pool). No witch mana is touched and the mana bar is not drawn.
3. Else the **witch mana** pool.

Tier cost factor (below) applies before the conversion. A refusal for too little costs nothing and starts nothing.

### Witch mana (new, per player)

Attachment `witch_magic` (core, saved, kept on death, always registered so a part switched off keeps it dormant): `mana` (double) and `casts` (spell id -> count). Max mana = `witch_mana_max` (100) + 25 per witch tier (the highest tier of any learned spell). Regeneration = `witch_mana_regen_per_second` (2.0) per second, every 20 ticks, only for witch types with the switch on; a newly created pool starts full. Synced to its owner by an **optional** payload `WitchManaPayload` on the existing registrar (same pattern as `RestartSealedPayload`: a client without it shows no bar; the hub protocol is not touched; `ModNetwork.PROTOCOL` stays "2"). On login, respawn, dimension change and whenever the whole number changes.

HUD: ten orbs (blue) drawn after vanilla's food layer, above it (`gui.rightHeight += 10`), for a witch or tribrid without Tensura; for a siphoner or heretic the same bar shows the siphon meter (purple) of `siphonedPower / cap`. Textures `textures/gui/hud/mana_full.png`, `mana_empty.png`, `siphon_full.png`, `siphon_empty.png` (placeholders). Nothing is drawn for a non-witch, with the switch off, or with Tensura (its own bars show magicule).

## 3. Tiers and silent casting (lead's pick: a mastery counter by casts, not more nodes)

Each spell keeps its own cast count. Tier = Beginner (<20), Intermediate (>=20), Advanced (>=60), Saint (>=150). A cast that counts is one that succeeded and cost something. Tier t gives: power x(1 + 0.25 t) (damage, heal, knockback, duration), area x(1 + 0.15 t) (radius, cone, dome, reach is unchanged), cost x(1 + 0.15 t). At **Saint** the spell is cast **silently**: no incantation line, and a 25 % shorter cooldown (our actions are instants, so "shorter cast time" is a shorter recovery; lead's pick). Reaching a tier shows an action-bar line "Incendia: Intermediate". The witch tier (max over spells) adds 25 max mana per level and sets the Tensura boost.

The incantation is the caster's action-bar line and the action-bar line of players within 24 blocks (`"<name>: Incendia!"` for them), shown when the spell is cast aloud.

## 4. With Tensura (optional, lead's pick on the numbers)

- Cost in magicule (see 2). Our spells read Tensura's element boost attribute for their element: Incendia FLAME_BOOST, Stone Cannon and Quagmire EARTH_BOOST, Fluctus WIND_BOOST, Lightning LIGHTNING_BOOST, Ah Sha Lana none (power is multiplied by the attribute value; base 1.0).
- Attribute modifiers on every witch type (`WitchBoost`, part `supernaturalTensura`, switch `witch_tensura_boost` default on), by witch tier t (0 to 3), operation add_multiplied_total (all these attributes have base 1.0): MAGIC_COST_MULTIPLIER -(0.10 + 0.05 t), CHANT_SPEED +(0.10 + 0.10 t), MAGICULE_REGENERATION_MULTIPLIER +(0.10 + 0.10 t), FLAME/WATER/WIND/EARTH/LIGHTNING_BOOST +(0.05 + 0.05 t). Ids `supernaturalbloodlines:witch/<attr>`. Applied on login, kind change and tier change (checked every 100 ticks); removed when the player stops being a witch type, the switch goes off, or the part goes off (`StalePartModifiers` covers the prefix).

## 5. Respect

- Every target goes through `SpellTargets.fair(user, target)` (pure rules in `core/witch/TargetRules`): alive, same level, not the caster's own pet, not a spectator or creative player, and players only with PvP on (claims and duels answer the real `hurt` call: damage is dealt with `indirectMagic(caster, caster)`, so Open Parties and Claims and the duel code cancel it as for any attack; a spell that was cancelled did not happen and costs nothing).
- **Eight Lives hook:** `net.ofatech.supernaturalbloodlines.shared.spell.SpellTargets` holds `resists(LivingEntity)`: true when an entity type is in the tag `supernaturalbloodlines:spell_resistant` (data tag, ships empty) or any predicate added with `SpellTargets.addResistance(Predicate<LivingEntity>)` says so. Offensive spells (all but Scutum, Healing, Bulla's own side, Deep Mist) skip a resistant target and refuse with "they resist your magic" when it was the only target. `feature/hunter-phoenix` fills it (a tag entry for NPC hunters, a predicate for a player on their Eight Lives); nothing here knows Rayna.
- **Mountain ash:** not implemented (lead's pick: v1 ignores the ring, because the ash rules are package-private to the artifacts part and a spell crossing a ring is a Bennett-ward question for the owner). Listed as not done.
- Healing and Scutum ignore PvP (they hurt nobody).

## 6. Config (all with Admin rows and translated names)

`witch_spells` (bool, true), `witch_mana_max` (int 100, 10-1000), `witch_mana_regen_per_second` (double 2.0, 0.1-100), `witch_siphon_per_mana` (double 5, 0.1-100), `witch_magicule_per_mana` (double 10, 0.1-1000; needs Tensura and Enchanted), `witch_tensura_boost` (bool true; needs Tensura and Enchanted), `witch_vados_destroys_blocks` (bool false: when true Vados also fires a real TNT-style explosion of power 2 at the centre, which claims answer through the explosion event).

## 7. Art and sound

Thirteen placeholder icons, one per spell, at `textures/gui/hud/<id>.png` and the three sprite paths of the copied abilities; made in Blockbench as shaded 32 px renders where its tools are reachable (sources `tools/art/blockbench/spells/*.bbmodel` with previews) and by `tools/art/witch_spell_icons_placeholder.py` for the 16 px slot twins. Models: Bulla dome and Scutum plate previews only (the effects themselves are vanilla particles: `END_ROD`, `ENCHANT`, `FLAME`, `EXPLOSION`, `CLOUD`, `CRIT`). Sounds vanilla (`BLAZE_SHOOT`, `ENDER_DRAGON_FLAP`, `ELDER_GUARDIAN_CURSE`, `TOTEM_USE`, `GENERIC_EXPLODE`, `LIGHTNING_BOLT_THUNDER`). All placeholder until the owner approves.

## 8. Not in v1

Mountain ash crossing; a separate cast time (instants); Tensura skill registration of the spells (they are our actions, not `ManasSkill`s, so they do not show on Tensura's skill screen; owner chose "our actions"); Vampirism's own mana (none).
