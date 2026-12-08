# TVDU-inspired witch batch Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans. Run `git branch --show-current` (= `feature/tvdu-witch-batch`) before every commit.

**Goal:** witch families and rare traits as hidden genes, celestial-event rite discount and mana refill, magic linking, and five new Enchanted-only spells.

**Architecture:** pure rules in `core/bloodline` (`MagicGenes` carries family, traits and a `lineRolled` flag) and `core/witch` (`WitchLine` effects, `WitchLink` pool maths) and `core/moon` (`CelestialPower`); server code in `parts/supernatural/witch` (casting reads the line, the link service, the new spells) and `parts/speciesrites/witch/RiteCost` (the discount); config in `SpeciesConfig` (rolls, rite discount) and `SupernaturalConfig` (mana refill factor).

**Tech Stack:** NeoForge 1.21.1, JUnit 5, NeoForge GameTest.

**Spec:** `C:\Users\caiom\.opencode\plan\2026-12-08-ci-fix-and-tvdu-batch.md` (Part 2). Ideas only from The Vampire Diaries Universe (MIT): no code or assets copied. TVDU is not supported alongside this mod (one line in `docs/dependencies.md`, no detection code).

## Global Constraints

- Rules start at R873 (highest on main: R872); renumber at merge if a parallel branch took the same numbers.
- Everything about spells needs Enchanted (`WitchMagicService.enabled()`); families and traits exist as genes without it but only act on witch kinds (`Species.witchType()`).
- Hidden identity: a client never gets another player's kind, genes, family or link partner (except the two linked witches, each other's name); refusals that would reveal a target's kind are the same line for every cause.
- Hub protocol: the Genes map stays `Map<String, Knowledge>` (new gene ids only), so the snapshot layout is unchanged and `PROTOCOL` stays. No synced payload changes.
- New GameTests gate on their part and mod so every part-off set stays green; each new GameTest is seen red before its code.
- Verify: `CI=true ./gradlew test --rerun-tasks`, then the GameTest sets through `tools/ci-gametest.sh`.

## Review Focus

- A human or werewolf with a family or trait gets nothing from it (dormant) and the Genes page says so.
- A refused link (not a witch, not sneaking, far) costs nothing and says the same line for every cause.
- A necromancer who is not a witch kind is not immune; a witch kind is.
- The discount applies to the big rites only, and only while an event runs.
- Without Enchanted nothing of 2.4/2.5 is offered.

## Tasks

1. **Genes (2.1+2.2).** `Genes` ids and lists; `MagicGenes` family, traits, `lineRolled`, codec; `WitchLine` table (max, refill, siphon, school, traits); `MagicGeneHandler` rolls after login (own supplier); `SpeciesConfig` rates and Admin rows; casting and mana read the line; Necromancer ignores our plague curses; Genes page slots; test commands `gene family <name>`, `gene trait <name> <bool>`. Tests: `MagicGenesLineTest`, `WitchLineTest`, `WitchLineGameTests`.
2. **Celestial events (2.3).** `CelestialPower` (pure); `RiteCost` hook (25 % off the eight big rites); mana refill x2; Moon page and Home line; config `celestial_rite_discount`, `celestial_mana_factor`. Tests: `CelestialPowerTest`, `CelestialRiteGameTests`.
3. **Magic linking (2.4).** `WitchLink` (pure pool maths), `WitchLinks` service, `Link magic` action. Tests: `WitchLinkTest`, `WitchLinkGameTests`.
4. **Second spell set (2.5).** Catalogue S-SPL-14..18 (Tribum, Pain, Ostende, Revelio, ancient Desiccation); effects, skill nodes, icons, lang. Tests: catalogue/skill data units and `WitchSpell2GameTests`.
5. **Docs.** SPECIES-RULES, wiki, docs/parts, CHANGELOG, `docs/dependencies.md`.
