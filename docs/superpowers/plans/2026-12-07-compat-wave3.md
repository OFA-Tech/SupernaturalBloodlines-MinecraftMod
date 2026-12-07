# Compat wave 3 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans. Short spec and plan in one; the survey is the spec.

**Goal:** the owner-approved compat items I9, I10, I13, I14, I20, I21, I22, I23, I25, I26 of the modpack survey, plus blood data for Creeper and Enderman Overhaul, each optional and each with a test that fails first.

**Architecture:** data behind `mod_loaded` or the other mod's own data folder; code only behind `isLoaded` or by reflection; one commit per item; shared lists (GatingScan, mod-refs-allow, build files) only grow.

**Tech Stack:** NeoForge 1.21.1, JUnit 5 unit tests, GameTests (`tools/ci-gametest.sh`), pack jars read by zip listing only (never unpacked in a repo).

**Spec:** `docs/superpowers/specs/2026-12-07-modpack-compat-survey.md` sections I9, I10, I13, I14, I20, I21, I22, I23, I25, I26, 4. Result and picks: `docs/compat/modpack-wave3.md`. Rules R720 to R729.

## Global Constraints

- Never extract a jar in a repo; temp reads only under `C:\Users\caiom\AppData\Local\Temp\opencode\cw3-jars\`.
- All Rights Reserved mods: API, tags, data, reflection only.
- Branch `feature/compat-wave3`; `git branch --show-current` before every commit.

## Tasks

1. **Blood data** (`entity_blood.json`, `ModdedMobBloodDataTest.creeperAndEndermanOverhaulCreaturesHaveBloodData`).
2. **I9 Sable** `compat/sable/SableWorld.distSqr`; test `SableWorldTest` (stand-in companion class in test sources).
3. **I10 voice chat** `compat/voicechat/SbVoicechatPlugin`, `VoiceRules.silent`; test `VoiceRulesTest`; dependency `voicechat-api`.
4. **I13 Better Combat** `data/supernaturalbloodlines/weapon_attributes/*.json`; test `WeaponAttributesDataTest`.
5. **I14 OPAC** `OpacApiNamesTest`; `PackDuel.apart` refuses in a claim; GameTest `aDuelInsideSomeoneElsesClaimIsRefused`.
6. **I20 machines** `core/automation/Machines`, `MachineGuard`, tag `machine_proof` and five foreign capture tags; tests `MachinesTest`, `MachineProofDataTest`, GameTest `MachineGameTests`.
7. **I21 AlmostUnified** recipes take `#supernaturalbloodlines:silver_ingots`; test `SilverRecipesDataTest`.
8. **I22 Bountiful** no content; `BountifulPoolsTest`.
9. **I23 Gravestone** no code; `GravestoneOrderTest`.
10. **I25 lookups** JEED descriptions; `EffectDescriptionsTest`.
11. **I26 menu tab** `core/hud/TabSlot`; `TabSlotTest`.
12. **Docs and verification** rules, wiki, CHANGELOG, `docs/compat/modpack-wave3.md`; `CI=true ./gradlew test --rerun-tasks`; GameTest sets all, vampirism, vampirism+werewolves, tensura, none.

## Review Focus

- A fake player named like a test player must not become a machine: pinned by `MachinesTest.ourOwnTestPlayersAreNotMachines`.
- A missing Sable, voice chat or Better Combat must change nothing: `SableWorldTest.withoutSableTheDistanceIsTheVanillaOne`, the plugin class loads only with voice chat, the weapon files are read only by Better Combat.
- A claim mod that is absent must not refuse duels: `ClaimGuard.allows` is true without it.