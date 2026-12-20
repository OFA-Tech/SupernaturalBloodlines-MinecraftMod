# Faction guides audit (Vampirism, Werewolves, Guide-API)

Read on 2026-12-20 from the pack's jars (`OFA - Holy Packs (Client)/mods`): `Guide-API-VP-1.21.1-2.3.0.jar`, `Vampirism-1.21-1.10.13.jar`, `Werewolves-1.21-2.0.3.4.jar`, with `javap -p -c -v` and the jars' data files. Every fact below names the class, method or file it came from.

## 1. How each book is built

### Vampirism
- `de.teamlapen.vampirism.modcompat.guide.GuideBook implements de.maxanier.guideapi.api.IGuideBook`, in the module `vampirismguide` (lang and images in `assets/vampirismguide/`, inside the Vampirism jar).
- `GuideBook.buildBook()` makes the `Book` (id `guidebook`, title `guide.vampirism.title`, header `guide.vampirism.welcome`, author `Maxanier`, cover `vampirismguide:textures/gui/book_violet_border.png`).
- `GuideBook.buildCategories(List<CategoryAbstract>)` adds eight `CategoryItemStack`s: overview (`guide.vampirism.overview.title`, icon Vampire Fang), vampire, hunter (Human Heart), entity (zombie head), world (Cursed Earth), items (apple), blocks (Dark Stone Bricks), changelog (writable book). Each category's entries come from `buildOverview`, `buildVampire`, `buildHunter`, `buildCreatures`, `buildWorld`, `buildItems`, `buildBlocks`, `buildChangelog`, and `BookHelper.registerLinkablePages` makes them linkable.
- **The text is resolved when the book is built.** `GuideBook.translate(String, Object...)` returns a `String` (`I18n` + `String.format`), and pages are made from it with `PageHelper.pagesForLongText(FormattedText)`. A built `Book` therefore holds text in the language that was active when it was built, already cut into Guide-API's page size.

### Werewolves
- `de.teamlapen.werewolves.modcompat.guide.WerewolvesGuideBook.onVampirismGuideBookCategoriesEvent` listens to Vampirism's guide event and adds one category, `guide.werewolves.entity.werewolf.title` (icon Liver), from `buildWerewolf`, and appends entries to Vampirism's `guide.vampirism.items` and `guide.vampirism.blocks` categories (`buildItems`, `buildBlocks`). Werewolves has no book of its own.
- Its text keys are in `assets/werewolves/lang` (39 `guide.*` keys, all with pt_br); its image `stone1.png` is shipped by the Werewolves jar under the `vampirismguide` namespace.

## 2. Page types used

| Type | Where | Notes |
|---|---|---|
| Text (`PageText` through `PageHelper.pagesForLongText`) | every entry | text already resolved and split |
| `PageHolderWithLinks` | overview, vampire/hunter leveling tables, werewolf leveling table | a page plus links to other entries |
| `PageTextImage`, `PageImage` | `infusion1..5.png`, `hunter_trainer.png`, `taskscreen.png`, `stone1.png`, changelog images | textures under `vampirismguide:textures/images/` |
| `PageEntity` | creatures category | renders a live entity |
| `PageTable` (Vampirism's own, `modcompat.guide.pages`) | infusion requirements, hunter table items, stone altar requirements | rows of resolved strings |
| `PageTaskItemStack` | items category | Vampirism's own |
| Item entries (`BookHelper.info` → `ItemInfoBuilder`) with recipe pages | items and blocks categories | recipes by id, e.g. `vampire/altar_inspiration` |
| `EntryItemStack`, `EntryResourceLocation` | entries | |

## 3. What can be read at run time

- **The `Book` object (rejected as a source).** It exists only with Guide-API, and its pages hold text resolved and split at build time (section 1), so it would not follow the player's language change and would not fit our themes' widths. Reading it would also add a hard path through Guide-API classes.
- **The mods' own lang keys (used).** Every text page is one key under `guide.vampirism.*` / `guide.werewolves.*`. The keys live in the Vampirism and Werewolves jars (not in Guide-API), so they are there whenever the mod is loaded, with or without Guide-API, and `Component.translatable` follows the player's language. The format arguments each key takes were read from the order of the `getstatic`s before each `pagesForLongText` call (for example `vampire.leveling.infusion.intro` gets `ALTAR_INFUSION, ALTAR_PILLAR, ALTAR_TIP`; `hunter.getting_started.become` gets `HUNTER_TRAINER, INJECTION_GARLIC`; `hunter.leveling.train2.text` gets `HUNTER_TABLE, WEAPON_TABLE, POTION_TABLE, ALCHEMICAL_CAULDRON`; `werewolf.leveling.stone.structure` gets `STONE_ALTAR, STONE_ALTAR_FIRE_BOWL, STONE_ALTAR, STONE_ALTAR_FIRE_BOWL, FLINT_AND_STEEL`; `werewolf.un_werewolf.text` gets `INJECTION_UN_WEREWOLF, MED_CHAIR`; `vampire.getting_started.blood` gets the `SUCK` key). Keys whose text uses `%d` (`hunter.leveling.train1.text`, `vampire.leveling.inspiration.requirements`) cannot go through `Component.translatable` (it only knows `%s`); their numbers are shown by our levelling tables instead.
- **The levelling numbers (used, read by reflection).** The guide's own tables call these, so they are the real rules:
  - Vampire 2-4: `VampireLeveling.getInspirationRequirements()` → `AltarInspirationRequirement(targetLevel, bloodAmount)`.
  - Vampire 5-14: `VampireLeveling.getInfusionRequirements()` (static, an array of `AltarInfusionRequirements(targetLevel, pureBloodLevel, pureBloodQuantity, humanHeartQuantity, vampireBookQuantity)`; this is what `FactionLevels` reads), plus the instance method `AltarInfusionRequirements.getRequiredStructurePoints()` = `(int) (8 + 46 * ((targetLevel - 4) / 2) / 5f)` (bytecode of the method; floats 8.0f and 5.0f in the constant pool).
  - Hunter 2-4: `HunterLeveling.getBasicHunterRequirements()` → `BasicHunterRequirement(targetLevel, vampireBloodAmount)`.
  - Hunter 5+: `HunterLeveling.getTrainerRequirements()` → `HunterTrainerRequirement(targetLevel, ironQuantity, goldQuantity, tableRequirement)` with `HunterTableRequirement(requiredTableTier, bookQuantity, vampireFangQuantity, pureBloodQuantity, pureBloodLevel, vampireBookQuantity, resultIntelItem)`. The trainer's fee is iron and gold ingots: `inventory.HunterTrainerMenu` puts `Items.IRON_INGOT` with `ironQuantity()` and `Items.GOLD_INGOT` with `goldQuantity()` in its input slots.
  - Werewolf 2-14: `WerewolfLevelConf.getInstance().getStoneRequirement(int)` → `StoneAltarRequirement(xpAmount, liverAmount, bonesAmount)`, `START_LVL = 2`, `LAST_LVL = 14` (constant values in the class). The static block gives level 2: 50/3/2, 3: 75/4/3 ... 14: 350/15/14 (creatures/livers/bones: `50 + 25 * (level - 2)`, `level + 1`, `level`). `WerewolvesGuideBook.buildWerewolf` loops `level` 2..14 over the same method.
- **Images.** `vampirismguide:textures/images/infusion1..5.png` (742x704), `hunter_trainer.png` (1135x1169) in the Vampirism jar; `stone1.png` (1334x1148) in the Werewolves jar. Loaded by resource location; they exist exactly when their mod does.

## 4. Werewolves facts checked

- Levels 2-14 come from the Stone Altar ritual (`StoneAltarRequirement` range above; key `werewolf.leveling.stone.reach` = "To reach level 2-14").
- The ritual needs four Stone Altar Fire Bowls within 3 blocks, lit with flint and steel (`werewolf.leveling.stone.structure` with the arguments listed in section 3) and must be done at night (`werewolf.leveling.stone.intro`).
- Level 1 gives no skill point: `werewolf.skills.text` says one point comes "with each levelup", and level 1 is the joining, not a level-up.
- Human Form is the first skill node: `data/werewolves/vampirism/configured_skill_tree/werewolf_level.json` has root node `werewolves:werewolf/level_root` (skill `werewolves:werewolf`, the free root) whose only child is `werewolves:werewolf/skill1` = skill `werewolves:human_form` (`data/werewolves/vampirism/skill_node/werewolf/skill1.json`).
- The creatures part of a requirement is counted in kill points: `WerewolfPlayer.onEntityKilled` calls `levelHandler.increaseProgress((int) (victim.getMaxHealth() * 0.2))`, its only caller, so a cow (10 health) gives 2 and a zombie (20) gives 4. The mod's own `werewolf.slayed_creatures.text` says "the sum of the max health", which its code does not do; our tip says what the code does.

## 5. Discovery signals

Existing signals that already sync or are cheap to read on the server:

| Signal | Source | Sync today |
|---|---|---|
| Faction and faction level | `VampirismAPI.factionPlayerHandler(p).getCurrentFaction()` / `getCurrentLevel()` (used already in `restart/VampirismSystem`) | Vampirism syncs it to its own client |
| Faction change | `de.teamlapen.vampirism.api.event.PlayerFactionEvent` | server event |
| Items obtained | the player's inventory (item registry ids, no mod classes) | vanilla |
| Entities met | entities near the player, by entity type id (no mod classes) | vanilla |
| Advancements | Vampirism ships advancements, but they are per mod and not all guide entries have one | vanilla |

Chosen: faction + level, items held and entities nearby, polled on the server every 40 ticks per player, written into one saved, synced attachment of discovered ids. Advancements were not used: the three signals above cover every chapter and need no data of the other mods' advancements.
