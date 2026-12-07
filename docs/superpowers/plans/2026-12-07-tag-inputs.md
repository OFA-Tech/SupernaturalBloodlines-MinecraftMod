# Tag inputs Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans. Steps use checkbox syntax.

**Goal:** every rite, recipe and rule input that is not one of our unique items accepts its shared tag.

**Architecture:** a data table `rite_item_tags/*.json` (item id to tag) read by a reload listener and consulted by the mixin on Enchanted's `isSameItemPartial`; data-only recipe edits; nine small code spots move to tags.

**Tech Stack:** NeoForge 1.21.1, Enchanted 4.2.7 mixin, JUnit 5, GameTest.

**Spec:** `docs/superpowers/specs/2026-12-07-tag-inputs-design.md` (audit: `2026-12-07-tag-audit.md`).

## Global Constraints

- Follows `required-mods-rule.md`; the gating scans must stay green (one `ModRefsSourceTest` allow line for each new GameTest class that links Enchanted).
- Parallel builders (witch-spells, hunter-phoenix) own new spells, the Phoenix Sword and Eight Lives: do not touch their code; CHANGELOG and SPECIES-RULES edits are additive (R760 and up).
- Never extract jars inside a repo.

## Review Focus

- A component-bearing requirement must stay exact (test: a named shard with a custom name refuses a tag member).
- One way only: a tag member fills the named item, the named item never fills a tag member's slot.
- A bad table line must not drop the rest of the file (unit test).
- The table must work with Enchanted alone (no Werewolves): vanilla entries load, Werewolves ones are skipped by their condition.
- Mastery offering: a tag member counts as the kind and a stand-in outside the tag is still short.

### Task 1: the table (parse, loader, matcher, mixin)

- [ ] Write `RiteItemTableTest` (parse, merge, problems, accepts, kindOf); run, see it fail (no class).
- [ ] `compat/riteitems/RiteItemTable` (pure), `RiteItems` (stack side), `RiteItemTagLoader` + event; mixin and plugin use them.
- [ ] Data files; `RiteItemDataTest` green.
- [ ] Commit.

### Task 2: mastery offering

- [ ] `MasteryTagGameTests` red; `MasteryRiteFactory.takeOffering` uses `RiteItems.kindOf`; green.

### Task 3: recipes (data) and tags

- [ ] `RiteItemScanTest` red (recipes name table items); edit the recipes, add the tags, extend `touch/garlic`.

### Task 4: code spots

- [ ] Empty bottles, raw meat livers, silver ammo, Taser, Charter cost, ash daggers, Enchanted garlic block tag, vervain.

### Task 5: GameTests, docs, matrix

- [ ] `RiteItemTagGameTests`; allow lines; rules R760+, CHANGELOG, docs; `CI=true ./gradlew test --rerun-tasks`; matrix sets all, vampirism+enchanted, vampirism+werewolves, tensura, none.
