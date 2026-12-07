# Witch Spells Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans. Executed inline by the lead's subagent (executing-plans) on `feature/witch-spells`; run `git branch --show-current` before every commit.

**Goal:** 13 witch spells as wheel/slot actions with witch mana, siphon and magicule costs, mastery tiers, silent Saint casting and a Tensura boost.

**Architecture:** Pure rules in `core/witch` (tier, mana, cost source, target rules, catalogue) with unit tests; server code in `parts/supernatural/witch` (one `WitchSpellAction` per spell, `WitchCasting` pipeline, `SpellEffects`, timed `SpellZones`), installed from `SupernaturalPart`; client bar in `parts/supernatural/client`; Tensura cost and boost in `parts/supernaturaltensura`. Skills are datapack nodes `S-SPL-1..13`.

**Tech Stack:** NeoForge 1.21.1, JUnit 5, NeoForge GameTest, Blockbench MCP (icons), Python placeholders.

**Spec:** `docs/superpowers/specs/2026-12-07-witch-spells-design.md`

## Global Constraints

- Follows `required-mods-rule.md`; the gating scans stay green with no new known line.
- Spells never import Vampirism, Tensura or Enchanted outside the Tensura part; Tensura reaches the cast through `WitchPurse` (shared).
- Witch types are `Species.witchType()`; rules R780-R789; no hub payload; `ModNetwork.PROTOCOL` stays "2".
- Every task: test first, seen red, then code; `git branch --show-current` = `feature/witch-spells` before each commit.

## Review Focus

- A non-witch holding the skill id (granted) is refused. Test in Task 4.
- A target that resists (hook) takes nothing and the cast costs nothing. Task 4.
- Death resets nothing of mastery; mana never goes below 0 or above max. Task 1, 3.
- A refused cast (cooldown, no target, no mana) costs no mana and starts no cooldown. Task 4.
- Tensura loaded but the player has no storage: falls back to mana. Task 1.

## Tasks

### Task 1: Pure rules (`core/witch`)
Files: Create `core/witch/{WitchTier,WitchMana,WitchCost,SpellCatalogue,TargetRules}.java`; Test `src/test/java/.../core/witch/{WitchTierTest,WitchManaTest,WitchCostTest,SpellCatalogueTest,TargetRulesTest}.java`.
Interfaces produced: `WitchTier.of(int casts)->int 0..3`, `power(t)`, `area(t)`, `costFactor(t)`, `silent(t)`, `bonusMana(t)`, `maxMana(int base,int tier)`; `WitchMana.regen(double mana,double max,double perSecond,int seconds)->double`, `WitchMana.take(double,double)`; `WitchCost.source(boolean siphonKind,boolean tensura,boolean haveStorage)->Source{SIPHON,MAGICULE,MANA}`, `amount(Source,double manaCost,int tier,double siphonPer,double magiculePer,double multiplier)->double`; `SpellCatalogue.Spell(id,skill,name,incantation,baseCost,cooldownSeconds,element,offensive)` and `ALL` (13), `byId`; `TargetRules.fair(alive,sameLevel,ownPet,spectatorOrCreative,isPlayer,pvp)`.
- [ ] Tests: `WitchTierTest` (19->0, 20->1, 59->1, 60->2, 149->2, 150->3, power(3)=1.75, costFactor(3)=1.45, area(3)=1.45, silent only at 3, bonusMana(3)=75); `WitchManaTest` (regen caps at max, never negative, take refuses when short); `WitchCostTest` (siphoner always SIPHON, tensura+storage MAGICULE, tensura without storage MANA, no tensura MANA; Incendia mana 8 tier 0 siphon 40, magicule 80 x multiplier 0.85=68, Vados 250); `SpellCatalogueTest` (13 spells, ids `S-SPL-1..13`, base costs and cooldowns from spec, unique incantations); `TargetRulesTest`.
- [ ] Run `./gradlew test --tests '*core.witch*'`: FAIL (classes missing). Implement. Run: PASS. Commit `feat(witch): pure spell rules`.

### Task 2: Skill data
Files: Create `data/.../supernatural/skill/s-spl-1.json..s-spl-13.json` (`kinds ["rule"]`, cost 1); Modify `tree/{witch,siphoner,heretic,tribrid}.json` (13 entries each, rungs and `after` per spec), `ladder/{witch,siphoner,heretic,tribrid}.json` (+2,+3,+4,+4 sp on rungs 1-4), `shared/hub/kit/SkillIcons.java` (13 ids), `SkillDataTest` (COSTS 58, TREES, SP, counts 47->60, tribrid etc.).
- [ ] Update `SkillDataTest` first: FAIL. Add data. `./gradlew test --tests '*supernatural*'`: PASS (fix ladder-pinning tests that read SP). Commit `feat(witch): spell skill nodes`.

### Task 3: State, mana, sync, config, HUD bar, Admin
Files: Create `core/witch/WitchMagic.java` (record + CODEC), `core/attachment/ModAttachments.WITCH_MAGIC`, `core/network/WitchManaPayload.java`, `parts/supernatural/witch/WitchMagicService.java` (get/set/regen tick/sync), `parts/supernatural/client/WitchBar.java`, `SupernaturalConfig` keys, `AdminEntries` rows, lang, `VisibleGatingTest.ADMIN_ROW_BASE`, `AdminEntriesTest` count, placeholder textures + `tools/art/witch_spell_icons_placeholder.py`.
- [ ] Tests: `WitchMagicCodecTest` (round trip, missing fields default), `AdminEntriesTest` count, `ConfigScreenNamesTest` (new keys translated). GameTest `WitchManaGameTests`: a witch regenerates, a human does not, mana is capped at max, kept on respawn copy.
- [ ] Implement; run unit tests; commit `feat(witch): mana pool, sync, bar, config`.

### Task 4: Casting pipeline and the show spells
Files: Create `shared/spell/{SpellTargets,WitchPurse}.java`, `parts/supernatural/witch/{WitchSpells,WitchSpellAction,WitchCasting,SpellEffects,SpellZones,Incantations,WitchCooldowns}.java`, data tag `tags/entity_type/spell_resistant.json`, lang; Modify `SupernaturalPart` (install, register tests).
- [ ] GameTests `WitchSpellGameTests` (each red first): learning S-SPL-1 makes `available` true; a human with the id is refused; cast costs 8 mana; refused cast (no target / cooldown / short of mana) costs nothing and starts no cooldown; siphoner pays 40 siphon and no mana; PvP off refuses a player target; resisting target untouched; Saint casts silently (no action-bar line) with a 25 % shorter cooldown.
- [ ] Per spell tests, one method each: Incendia ignites zombies in the cone; Motus moves a zombie; Scutum cancels an arrow; Ah Sha Lana slows and stuns a prey type; Somnus removes AI and damage wakes; Fluctus knocks back and hurts; Bulla pushes an outsider back; Vados hurts at the centre, less at the edge, leaves the block, with the config on breaks it (not tested: claims).
- [ ] Commit per group: `feat(witch): casting pipeline, Incendia, Motus, Scutum`, `... Ah Sha Lana, Somnus, Fluctus`, `... Bulla, Vados`.

### Task 5: Mushoku set
Files: add Stone Cannon, Quagmire, Deep Mist, Lightning, Healing in `SpellEffects`; `DeepMistClient` (nameplate); GameTests: Stone Cannon hurts an armoured zombie by its full damage, Quagmire holds a zombie, Deep Mist gives invisibility to inside players and hides a mob's target, Lightning paralyses, Healing heals. Commit `feat(witch): Mushoku spells`.

### Task 6: Tensura (cost and boost)
Files: Create `parts/supernaturaltensura/{TensuraWitchPurse,WitchBoost}.java`; Modify `SupernaturalTensuraPart`; GameTests `WitchTensuraGameTests`: magicule is charged and mana is not; boost modifiers present for a witch, gone after becoming human, rise with tier, `witch_tensura_boost` off removes them; no storage falls back to mana.
- [ ] Commit `feat(witch): Tensura magicule cost and attribute boost`.

### Task 7: Art, docs, verification
- [ ] Blockbench icons (13) + python 16 px twins + `HudIcons.OURS`; R780-R789 in SPECIES-RULES.md and wiki/Rules-Reference.md; CHANGELOG; `docs/parts/supernatural.md`; wiki page; `docs/balance.md` rows.
- [ ] `CI=true ./gradlew test --rerun-tasks`; GameTest sets all, vampirism, vampirism+enchanted, tensura, none through `tools/ci-gametest.sh` (delete `build/gating-run/config` and `build/gating` first); gating tests. Commit `docs(witch): rules, changelog, parts`.

## Self-review

Spec coverage: costs (T1,T3,T4,T6), tiers (T1,T4), 13 spells (T4,T5), data (T2), HUD (T3), Tensura (T6), respect hook (T4), config/Admin (T3), art/docs (T7). Mountain ash is declared not done in the spec.
