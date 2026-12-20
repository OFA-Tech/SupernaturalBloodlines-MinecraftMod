# Guide codex: landing page, sections, entries, Bestiary (design)

Date: 2026-12-20. Status: design for building; no product code is written yet.
Branch: `feature/guide-codex`, cut from `origin/main` at `41dd0f5ff`. It **builds on `feature/guide-fixes`** (`4ef0be4b0`, `7072d3481`, `0897212a3`), which is under review and merges into main first. Rebase onto main after that merge, before any code is written.

Inputs: `guide-redesign-research.md` and `guide-research-bestiary-books.md` (owner's temp folder, 2026-12-20), `2026-12-20-faction-guides-design.md`, `2026-12-20-lore-library-design.md`, and the Guide code as it is on `feature/guide-fixes`.

---

## 1. Intent

The hub's Guide today is one flat list of up to about 24 chapters. The `bosses` chapter alone is about 9,000 characters of scrolling text (8,945 in en_us, 9,693 in pt_br, 29 paragraphs in each). Players cannot find things in it, and nothing in the Guide rewards exploring.

The Guide becomes a small codex with three levels: **Landing page → Section → Entry**. A **Bestiary** section gives every boss and creature a page that opens up as the player meets and defeats it. The work ships in two steps:

- **Step 1:** the new structure, with all current content moved into it.
- **Step 2:** the Bestiary's discovery tiers and live models.

## 2. Goals, non-goals, anti-goals

**Goals**
- G1. A landing page with:
  - one card per section, each with a counter;
  - a "Continue reading" row;
  - search over unlocked entries only;
  - bookmarks;
  - Back.
- G2. Section pages: an intro, then the section's entries. In the Bestiary the entries are a grid of models or silhouettes.
- G3. Entry pages: title, model or icon, short labelled facts (Health, Attack, Drops, Where), then the text.
- G4. The bosses chapter split into one entry per boss. The world rules move to Lore.
- G5. A Bestiary of our 9 bosses and our mobs, plus the Vampirism and Werewolves creatures, with three tiers: unknown, seen, defeated.
- G6. All three themes (Grimoire, Blood Moon, Tensura) and the plain fallback page draw the same structure in their own look.
- G7. Every text in en_us and pt_br.

**Non-goals (not in this work; they may come later)**
- Other pack mods' bosses and creatures (Cataclysm, Mowzie's, Alex's Mobs and others).
- An "Other kinds" list of all races. Your Kind shows only the player's own races, as today.
- A "New" marker on entries, chat or toast unlock notices, a free mode or an op "reveal all" toggle (see owner question Q3), "See also" links beyond the existing Bloodline link, and epithets.
- Opening an entry from the world (a boss bar key, or using an item on a mob).
- Per-boss world state on the page (Active, Desiccated, Dead for good). It would need a snapshot field.
- New lore text. Step 1 only moves and splits existing text.

**Anti-goals (do not do these)**
- Do not copy other mods' textures or layouts. Enchanted, Vampirism and the Infinity codex are inspiration only.
- No pannable node tree (Ascension) and no 3D flip book (Alex's Caves).
- No live model for every tile at once in a long index (Alex's Mobs draws 89 of them).
- No English built into code, and no English sent by the server.
- No new attachment and no new hub payload.
- Nothing in our Java may name a Vampirism or Werewolves class outside the existing guarded classes.
- Do not let search or bookmarks reveal a locked entry's name or text.
- Do not encourage killing peaceful mobs: traders and villagers have no defeated tier (see 7.1).

## 3. Constraints

| Constraint | What it means here |
|---|---|
| Translation | Every shown string is a lang key in `en_us.json` and `pt_br.json`. `NoBuiltInEnglishTest` scans `Component.literal` in the hub packages. `HubLangCoverageTest` checks our keys exist in both languages. The server sends ids only. Numbers go through `NumberText` (`grouped`, `decimal`). Text read from Vampirism or Werewolves keys follows those mods' own translations, as the faction guides already do. |
| Optional mods | Bosses part needs `vampirism`, `enchanted` and `geckolib` (`Part.BOSSES`). Species part (hybrid mob, werewolf villager and trader) needs `vampirism`. Enchanted-Tensura part (light and darkness spirits) needs `enchanted` and `tensura`, but **not** Vampirism. Klaus, Deucalion, Peter Hale and the Beast also need `werewolves`. The hub (Supernatural part) needs none of these. Every entry carries the parts and mods it needs and is hidden without them. Entity types, items and textures are looked up by id string through the registries, never by class, so the hub never loads a class from a missing part or mod. |
| Protocol | `LadderNet.PROTOCOL` is 36 after `feature/guide-fixes`. **Neither step changes it.** Step 1 is client-only. Step 2 adds ids to the `faction_guide` attachment, which travels by NeoForge's attachment sync, not by a hub payload. It would go to 37 only if the owner picks server-scaled boss health (Q2). |
| Discovery storage | Attachment `supernaturalbloodlines:faction_guide` (`FactionGuideSaved.FOUND`): a sorted `List<String>`, grow-only, `copyOnDeath`, synced to its owner only (`holder == to`), `CAP = 512`. `add()` refuses a whole batch that would pass the cap and warns once. The cap check is in 7.5. |
| Boss facts | `BossIndex` is per world, server-only and not synced. Per-player defeat credit is new (7.4). |
| Configs | `BossesConfig` is a COMMON config, so on a dedicated server the client's copy is not the server's. The client must never show `healthFactor()`, `damageFactor()` or `enabled(boss)` as if they were the server's values. |
| Existing ids | Text entries keep today's chapter ids (`hub`, `path`, `race_vampire`, `vampirism_start` …), so `GuideLinks.devChapter`, the dev shots and the tests keep working. The id `bosses` stops being an entry (6.4). |

## 4. Approaches

These are the three options from the research, section 7.

- **A. Sections inside today's two-pane list.** The list gets collapsible section headings, and bosses are split under a Bestiary heading.
  - For: least code; the page classes stay.
  - Against: it stays list-first, with no landing page, and boss models must fit the narrow side pane. It does not meet the owner's layout.
- **B. Three-level codex: landing → section → entry. (Picked.)**
  - For:
    - it is the owner's decided layout;
    - it scales as content grows (Diaries already proves list-in-section);
    - the Bestiary gets a full entry spread for its model and facts;
    - the 9,000-character wall is gone.
  - Cost:
    - shared navigation state;
    - one shared renderer set used by the three theme pages;
    - about 150 new lang keys per language;
    - a new tracker for creatures without Vampirism.
- **C. A separate Bestiary hub tab plus a lighter Guide.**
  - For: the Bestiary gets the whole screen.
  - Against:
    - it adds one more hub tab;
    - it needs a `HubPage` value, gating and a protocol bump;
    - lore and rules end up in two places, with two discovery UIs.

**Why B:** the owner decided B. It also has the fewest moving parts once the discovery UI lives in one place, and it needs no protocol bump.

## 5. Information architecture

### 5.1 Sections (in order)

Section ids are fixed strings. Titles and intros are lang keys:
- title: `supernaturalbloodlines.hub.guide.section.<id>`;
- intro: `supernaturalbloodlines.hub.guide.section.<id>.intro`.

The icon is an item id string, drawn only if the item exists.

| # | id | Title (en / pt) | Icon | Shown when |
|---|---|---|---|---|
| I | `start` | Getting Started / Primeiros passos | `minecraft:book` | always |
| II | `kind` | Your Kind / Sua espécie | the race's emblem (as the hub already draws it) | always |
| III | `powers` | Powers & Systems / Poderes e sistemas | `minecraft:enchanted_book` | always |
| IV | `factions` | Factions / Facções | `vampirism:vampire_fang` | Vampirism loaded (same as `FactionGuide.ids`) |
| V | `bestiary` | Bestiary / Bestiário | `minecraft:skeleton_skull` | at least one entry shown (bosses part on, or a creature entry's mod or part present) |
| VI | `lore` | Lore / Saber | `minecraft:writable_book` | at least one entry shown (a Diaries group, or bosses part on for the world rules) |

A section with no visible entries is hidden. This follows the rule `GuideChapters.forRaces` uses today.

### 5.2 Every current chapter, mapped

| Today's chapter id | Section | Group inside the section | New entry id | Visibility rule (unchanged unless noted) |
|---|---|---|---|---|
| `hub` | start | — | `hub` | always |
| `path` | start | — | `path` | always |
| `out_cold` | start | — | `out_cold` | always |
| `moon` | start | — | `moon` | always |
| `loadout` | start | — | `loadout` | HUD part on |
| `race_<creature>` | kind | — | `race_<creature>` | always (the player's creature race) |
| `race_<magic>` | kind | — | `race_<magic>` | player has a magic race |
| `skills` | powers | — | `skills` | always |
| `quests` | powers | — | `quests` | always |
| `rites` | powers | — | `rites` | Enchanted loaded |
| `bloodline` | powers | — | `bloodline` | always |
| `pack` | powers | — | `pack` | Werewolves loaded and a wolf race |
| `trial` | powers | — | `trial` | Werewolves loaded and a wolf race |
| `vampirism_start`, `vampirism_vampire`, `vampirism_vampire_leveling`, `vampirism_hunter`, `vampirism_hunter_leveling` | factions | Vampirism | same ids | `FactionGuide` rules (locked shows "???" plus a hint) |
| `werewolves_werewolf`, `werewolves_leveling`, `werewolves_skills`, `werewolves_cure` | factions | Werewolves | same ids | `FactionGuide` rules |
| `bosses` (split, see 5.3) | bestiary and lore | Bosses / World rules | `supernaturalbloodlines:<boss>` and `rule:<rule>` (B11) | bosses part on |
| `diaries` (`LoreView.CHAPTER`) | lore | Diaries, one sub-group per mod as today | each book is an entry: `book:<group>/<book>` | `LoreBooks.groups` rules. A book not found is "???" and cannot be opened. |

Bestiary creature entries are new in step 2 (see 7.2).

### 5.3 How `bosses.body` is split

The 29 paragraphs (the same count in en_us and pt_br) become one key per paragraph:
- boss entries: `supernaturalbloodlines.hub.guide.boss.<boss>.p<n>`;
- the bosses group intro: `supernaturalbloodlines.hub.guide.boss.intro.p<n>`;
- world rules: `supernaturalbloodlines.hub.guide.rule.<rule>.p<n>`.

Rules for the split:
- **Where a paragraph mixes origin and reward, step 1 cuts it at the sentence named below.** Step 2 can then hide rewards until the boss is defeated without anyone re-splitting translations.
- The **Tier** column is what step 2 uses: S = shown from Seen, D = shown only once Defeated. **Step 1 shows every paragraph to everyone**, as today.
- A cut makes no new text. Each sentence goes to exactly one key, in both languages.
- `bosses.body` is deleted.

| Para (en) | Starts with | Goes to | Tier |
|---|---|---|---|
| 1 | "Some of the Originals are in the world" | `boss.intro.p1` | — |
| 29 | "Each boss pays one reward" | `boss.intro.p2` | — |
| 2 | "Mikael comes at night" | `boss.mikael.p1` | S |
| 3 | "Klaus comes on a full moon" … "Mountain ash holds him too." minus the Blood sentence | `boss.klaus.p1` | S |
| 3 (part) | "His Blood cures it and counts as the blood of an Original hybrid." | `boss.klaus.p2` | D |
| 4 | "Elijah is calm." … "there is no second deal." | `boss.elijah.p1` | S |
| 4 (rest) | "His reward is the Elixir…" | `boss.elijah.p2` | D |
| 5 | "Rebekah comes for whoever makes The Cure" … "and Elijah too." | `boss.rebekah.p1` | S |
| 5 (rest) | "Her reward is the True Cure…" | `boss.rebekah.p2` | D |
| 6 | "Kol comes by night" | `boss.kol.p1` | S |
| 7 | "Mountain ash holds him. Bring him down and he drops Kol's Grimoire." | `boss.kol.p2` | D |
| 9 | "Finn comes on a lunar eclipse" | `boss.finn.p1` | S |
| 10 | "Hurt him for more than a fifth" … "Mountain ash holds him too." | `boss.finn.p2` | S |
| 10 (rest) | "His reward is Esther's Grimoire." | `boss.finn.p3` | D |
| 14 | "Deucalion comes on a full moon night" | `boss.deucalion.p1` | S |
| 15 | "If he loses you" | `boss.deucalion.p2` | S |
| 16 | "He dies like any wolf. The reward is paid once" | `boss.deucalion.p3` | D |
| 17 | "A werewolf who is paid also learns the Demon Wolf Roar" | `boss.deucalion.p4` | D |
| 18 | "Peter Hale waits in a burned Hale house" | `boss.peter_hale.p1` | S |
| 19 | "He is a burned man" | `boss.peter_hale.p2` | S |
| 20 | "He dies like any wolf, once." | `boss.peter_hale.p3` | D |
| 21 | "The Memory Claws lie where he fell" | `boss.peter_hale.p4` | D |
| 22 | "The Beast of Gévaudan has a man to wear" | `boss.beast_of_gevaudan.p1` | S |
| 23 | "The Beast rears up and Roars" | `boss.beast_of_gevaudan.p2` | S |
| 24 | "It cannot be killed" | `boss.beast_of_gevaudan.p3` | S |
| 26 | "The player who does the most to the Beast takes its Mantle" | `boss.beast_of_gevaudan.p4` | D |
| 8 | "Read the grimoire once for skill points" (Rite of Cloaking) | `rule.cloaking.p1` | — |
| 11, 12, 13 | "The Linking Spell is a witch-type rite" and the two after it | `rule.linking_spell.p1..p3` | — |
| 25 | "The Valet Pike is made by a witch type" | `rule.valet_pike.p1` | — |
| 27, 28 | "Nothing but white oak kills an Original"; "If your Original dies to white oak" | `rule.white_oak.p1..p2` | — |

Notes on the split:
- Klaus's cut: only the sentence "His Blood cures it and counts as the blood of an Original hybrid." goes to p2 (Defeated). "The bite of the wolf is werewolf venom, which only works on vampires.", "Werewolves must be installed." and "Mountain ash holds him too." stay in p1 (Seen). The pt_br cut follows the same sentences.
- Titles:
  - each boss entry's title is the boss's entity name key (`entity.supernaturalbloodlines.<boss>`), which already exists;
  - each rule gets one new title key, `…guide.rule.<rule>`: "White oak and line death", "The Linking Spell", "The Valet Pike", "Kol's Grimoire and the Rite of Cloaking";
  - the bosses group heading is `…guide.group.bosses`.
- The "Open the Bloodline page" link (`guide.bosses.link`, which is kept) moves to `rule.white_oak` and to the six Original boss entries.
- The Host and the Spirit get their own Bestiary entries in step 2 (titles from their entity names). In step 1 they appear only in the Beast's text.

### 5.4 Groups inside sections

- Factions: groups "Vampirism" and "Werewolves". The group title is the mod's display name from `ModList`, so no key is needed.
- Bestiary: groups "Bosses" and "Creatures".
- Lore: groups "Diaries" (sub-grouped by mod, with LoreView's "Found: n/m" line) and "World rules".
- Group titles we own are lang keys under `supernaturalbloodlines.hub.guide.group.*`.

### 5.5 Counters
- A section card's counter is "unlocked / visible" when the section has locked entries (Factions, Bestiary, Lore). Otherwise it is just the visible count (Getting Started, Your Kind, Powers).
- In the Bestiary, "unlocked" means Seen or better.
- Numbers go through `NumberText.grouped`, and the "n / m" form is a key with two `%s`.

## 6. Navigation and state

### 6.1 Locations
A location is a record `(section, entry, book)`. Any of them may be null:
- the landing page is `(null, null, null)`;
- a section page is `(section, null, null)`;
- an entry page is `(section, entry, null)`;
- a Diaries book is an entry page whose entry is `book:<group>/<book>`.

### 6.2 Where each piece of state lives

| State | Where | Why |
|---|---|---|
| Current location and the Back stack | Client memory, a static `GuideNav` shared by all Guide page classes. It is a `Deque<Location>` with at most 16 entries (the oldest drops). It survives a theme switch and closing and reopening the hub in the same session, and is cleared on logout. | Today each theme page keeps its own `chapter` field, so a theme switch loses the place. One shared holder fixes that, as `LoreView`'s static open book already does. |
| Last-read entry ("Continue reading") | Client config `HubClientConfig`, a new string `guide_last_entry` (an entry id, empty for none). Written when an entry page opens. | It is a personal UI preference. Nothing to sync, no cap pressure, no protocol change. Entry ids are catalogue ids, the same on every world. |
| Bookmarks | Client config, a new string list `guide_bookmarks` (entry ids, at most 32, in the order added). | Same as above. |
| Discovery | Server attachment `faction_guide` (unchanged). | It is game state, owned by the server. |

The row shows only what the player can see in this world and these mods:
- A "Continue reading" id or bookmark that is not visible here (mod missing, part off, other race) is not drawn, but it stays in the config.
- A bookmark that is locked here is drawn as a "???" row. It can be opened to its locked state, like any locked entry.
- Only an unlocked entry can be bookmarked. The star is not drawn on a locked entry.
- When `guide_last_entry` is empty or not visible, the Continue reading row is not drawn.
- With no visible bookmarks, the Bookmarks heading shows the empty line `…guide.bookmarks.empty` ("No bookmarks yet. Use the star on an entry.").

### 6.3 Moves
- Open a section card → push the landing page, go to the section.
- Open an entry from a section → push the section, go to the entry.
- Open an entry from search, Continue reading or a bookmark → push the landing page, go to the entry. Back then returns to the landing page, where the player was.
- Prev and Next on an entry page walk the visible entries of the **same section**, in order, including locked ones. They replace the location and do not push, so Back still goes up one level. At the first or last entry, the missing action is drawn disabled; it does not wrap.
- **Back** pops the stack. With an empty stack the Guide's Back does nothing, and Esc falls through to `HubScreen.back()` and then closes the hub, as today.
- A breadcrumb line on section and entry pages ("Guide › Bestiary › Klaus") is drawn in the muted colour. Each crumb is a focus target that pops to its level.
- Each move calls `f.shows(region, locationKey)` so every page opens at the top. This keeps the guide-fixes rule (owner rule: pages open at the top).
- When the hub reopens, it shows the stack's current location (as today's chapter field does within a session). After a restart it shows the landing page.
- If the current location stops being visible (a race change, or a part switched off by Admin), the Guide falls back to the landing page and clears the stack.

### 6.4 Dev shots
`GuideLinks.devChapter(id, book)` keeps its signature:
- an id that is a section id opens that section;
- an entry id opens that entry;
- the old `bosses` opens the Bestiary section, so old shot scripts still land somewhere sensible.

## 7. Bestiary discovery (step 2)

### 7.1 Tiers

| Tier | Needs | Shows |
|---|---|---|
| Unknown | nothing | A silhouette (the model drawn with `GuiGraphics.setColor(0.08, 0.06, 0.14, 1)`, as the Infinity codex does). The title is "???", with the hint key `…bestiary.<entry>.hint` (a vague clue, e.g. Klaus: "Something comes on a full moon for those who carry an old blood."). Not searchable, no star. |
| Seen | any `met:<id>` of the entry's ids | Name, a turnable model, **Where** (`…bestiary.<entry>.where`), and every S-tier paragraph (lore and origin). |
| Defeated | any `slain:<id>` of the entry's ids | Everything above, plus Health, Attack, Drops/Reward, the D-tier paragraphs, and a "Defeated" chip (text, not only colour). |

`seen` is implied by `defeated`: a `slain:` id unlocks both tiers, even with no `met:` id.

**Peaceful entries** (werewolf villager, werewolf trader, Vampirism villagers, experts and representatives, and the Host, who cannot be hurt) have no defeated tier. Seen shows everything, and no `slain:` id is tracked for them.

### 7.2 Entries and their ids

Entry id = the entity id, or for a group the first member's id. Text keys sit under `supernaturalbloodlines.hub.guide.bestiary.<namespace>.<path>.*`. Bosses reuse the `boss.<boss>.p<n>` keys from 5.3.

**Ours** (namespace `supernaturalbloodlines`): 16 entries.

| Entry | Part / mods | Peaceful | Text |
|---|---|---|---|
| `mikael`, `elijah`, `kol`, `rebekah`, `finn` | bosses | no | `boss.*` |
| `klaus`, `deucalion`, `peter_hale`, `beast_of_gevaudan` | bosses + `werewolves` | no | `boss.*` |
| `gevaudan_host` | bosses + `werewolves` | yes | new short `p1` (B5) |
| `gevaudan_spirit` | bosses + `werewolves` | no | new short `p1` (B5) |
| `hybrid_mob` | species | no | new short `p1` (B5) |
| `werewolf_villager`, `werewolf_wandering_trader` | species | yes | new short `p1` (B5) |
| `light_spirit`, `darkness_spirit` | enchantedTensura (`enchanted` + `tensura`, **no Vampirism**) | no | new short `p1` (B5) |

**Vampirism** (namespace `vampirism`, Vampirism loaded): 18 entries. Lore text reuses the mod's own `guide.vampirism.entity.<x>.text` where it exists, resolved with `FactionGuideView.modText`; the rest get our own keys.
- vampire, advanced_vampire, vampire_baron, hunter, advanced_hunter, hunter_trainer (mod text);
- vampire_minion, hunter_minion (mod text `entity.minion.text`);
- task_master_vampire, task_master_hunter (mod text `entity.taskmaster.text`, peaceful);
- villager_converted, villager_vampire_faction, villager_hunter_faction, villager_angry (ours; the two experts are peaceful);
- **group** `converted_creature`, whose members are converted_creature, converted_cow, converted_sheep, converted_horse, converted_donkey and converted_mule (ours);
- blinding_bat, ghost (Cryptwraith) and remains_defender (Ancient Crystal) (ours).

Left out: the internal types `*_imob`, `dummy_creature`, `hunter_trainer_dummy`, `dead_mob`, `dark_blood_projectile`, `vulnerable_remains_dummy`, `vampire_hunter` (a duplicate name) and `portal_guard`. `dracula` is out unless the builder finds that it spawns in 1.10.13 (B6).

**Werewolves** (namespace `werewolves`, Werewolves loaded; it needs Vampirism): 4 entries, all with our own text.
- **group** `werewolf_beast`, with members werewolf_beast and werewolf_survivalist (both are called "Werewolf" in the mod);
- human_werewolf (Lycanthrope);
- alpha_werewolf;
- task_master_werewolf (peaceful).

**Total: 38 entries** when every mod is present. The owner's estimate was about 55; the real count is lower once internal and duplicate entity types are dropped.

**Discovery ids:**
- `met:<entity id>`, one per member type, within 16 blocks. This is the existing family, and the Vampirism and Werewolves creatures already in `FactionGuide.WATCHED_CREATURES` reuse their ids.
- `slain:<entity id>`, one per non-peaceful member type.

**Grid order:** Bosses first, in `BossId` order, then the Host and the Spirit. Then Creatures: ours, then Vampirism, then Werewolves, each in catalogue order. The order is fixed in the catalogue, not alphabetical, so it does not change with the language.

### 7.3 Tracking without Vampirism
- **Seen.** The entity scan moves out of `FactionGuideTracker` into a new `BestiaryTracker` in `shared.factionguide`. It is registered in `SupernaturalPart` **unconditionally**, next to `LoreTracker`:
  - every 40 ticks, at a 10-tick offset (the faction scan runs at 0 and the lore scan at 20);
  - one `getEntities(p, box.inflate(16))` call;
  - matches against `FactionGuide.WATCHED_CREATURES ∪ Bestiary.WATCHED`, each id filtered by "its mod is loaded and its part is on".
  
  `FactionGuideTracker` keeps faction, level and item signals and stays behind `isLoaded("vampirism")`. The `allMet` shortcut becomes "every watched creature of a loaded mod and enabled part is met", so a player who has met everything costs nothing.
- **Defeated (ordinary mobs).** A `LivingDeathEvent` listener (not cancelled, server side), also registered unconditionally:
  - if the dead entity's type is a non-peaceful Bestiary member, and its killer is a `ServerPlayer` or the owner of the killer (an `OwnableEntity` whose owner is a `ServerPlayer`), then `slain:<type>` goes to that player;
  - the killer is resolved by a new vanilla resolver in `core`: source entity → `getKillCredit()` → the owner of an `OwnableEntity`. `SparkHandler.killerOf` and `MarkTracker.killerOf` do different jobs (pack filtering, no owner resolution) and stay as they are.
- **Our own creatures always count**, whatever mods are loaded. A Vampirism or Werewolves id is only matched while that mod is loaded.
- A player in spectator mode is skipped by both the scan and the credit.

### 7.4 Per-player boss defeat credit
**What was verified.** `core.boss.DamageTally` is a per-boss map of player UUID to damage dealt, with a pet's damage counted for its owner. It exists only for **Deucalion** (on the entity), **Peter Hale** (on the entity) and the **Beast** (in `BossIndex.Entry.tally`, saved). The six Originals have **no tally**. They are never killed by ordinary damage: `NpcOriginalEvents` desiccates them (`DefeatRules`), and only white oak on an open one kills them (`onDeath`). The Beast never dies: it collapses (`BeastDirector.collapse`), which also records `witnesses` within `NEAR = 64` blocks. The Spirit is ended by a Valet Pike blow (`BeastDirector.killed`).

**Decision:** one server hook, `BestiaryCredit.defeated(ServerLevel level, String entityId, BlockPos at, Collection<UUID> tally, @Nullable ServerPlayer killer)`. It lives in `shared.factionguide` and names no part class. It grants `slain:<entityId>` (and `met:<entityId>`) to:
1. every **online** player in the tally;
2. the killer, if any;
3. every player in the same dimension within **32 blocks** of `at`.

Offline tally players get nothing (B7). The bosses part calls it:

| Boss | Event | Call site | Tally passed |
|---|---|---|---|
| Mikael, Klaus, Elijah, Kol, Rebekah, Finn | desiccated by a blow | `NpcOriginalEvents`, at the places that call `boss.desiccate()` from a damage event (not inside `desiccate()` itself, so `/sb boss <b> desiccate` credits nobody) | empty; killer = `source.getEntity()` resolved to a player or a pet's owner |
| same six | killed by white oak | `NpcOriginalEvents.onDeath` | empty; killer as above |
| Deucalion | death | `DeucalionEvents` (after `KILLED`) | `d.tally()` |
| Peter Hale | death | `PeterEvents` (after `KILLED`) | `p.tally()` |
| Beast of Gévaudan | collapse | `BeastDirector.collapse` | `entry.tally` (the witnesses at 64 blocks are not used; the 32-block rule applies) |
| Gévaudan Spirit | ended by the pike | `BeastDirector.killed` | `entry.tally`; killer = striker |

Rules:
- The ordinary death listener (7.3) skips a fixed set held in the `Bestiary` catalogue: the 9 boss ids plus `gevaudan_host` and `gevaudan_spirit`. A boss is then never credited twice by two paths.
- A `/kill` or void death credits nobody:
  - Originals: the `GENERIC_KILL`/`FELL_OUT_OF_WORLD` early return exists only in `onDamage` (`NpcOriginalEvents.java:66`). `onDeath` (line 118) runs for every death, so the credit call inside `onDeath` happens only when `OriginalRules.isWhiteOakKill` holds and the damage type is neither of those two.
  - Desiccation credit is given at the two damage-event sites only: the direct `desiccate()` (about line 86) and the deferred `desiccateAfterHit()` path in `afterDamage` (about line 114), using that event's source.
  - Deucalion and Peter: today their `onDeath` adds the killer to an empty tally on a command kill and still pays the reward (`DeucalionEvents.java:95`, `PeterEvents.java:59`). That stays. Only the Bestiary credit skips `GENERIC_KILL` and `FELL_OUT_OF_WORLD`. This mismatch is deliberate: rewards keep their existing behaviour.
- The Beast is Defeated at collapse, even though the Spirit can still escape. Bringing the Beast down is the defeat, and ending the Spirit is the Spirit's own entry. The Mantle paragraph (D tier) may then show to someone who never ends the Spirit. This is accepted: the text says the Mantle goes to whoever did the most.
- `BestiaryCredit.defeated` takes `DamageTally` itself (it is in `core`, so this is allowed); empty for the Originals.

### 7.5 Cap check (512)

| Family | Worst case |
|---|---|
| `faction:` | 3 |
| `level:` (vampire 14, hunter up to its last level, werewolf 14) | about 45 |
| `item:` (watch list) | about 40 |
| `met:` faction creatures (overlap with the Bestiary) | about 13 |
| `lore:` (61 in the audited pack, more if mods add books) | 61 (allow 120) |
| Bestiary `met:` (member types: 16 ours, 23 Vampirism, 5 Werewolves, minus about 13 overlap) | about 31 |
| Bestiary `slain:` (non-peaceful member types) | about 36 |
| **Total** | **about 230; about 290 with the lore allowance** |

No cap change is needed.

Two rules for the builder:
- Each tracker (`FactionGuideTracker`, `LoreTracker`, `BestiaryTracker`) and `BestiaryCredit` calls `add()` separately with its own batch. A refusal near the cap then never blocks the other families. `FactionGuide.allMet` gains a part check beside its mod check.
- A unit test sums the catalogues' worst case (with a fixed allowance of 120 lore ids) and asserts it is at most 400, so the next feature still has room.

## 8. Entry facts

### 8.1 Where each fact comes from

| Fact | Tier | Source | Format |
|---|---|---|---|
| Title | Seen | entity name key (`EntityType.getDescription()`); a group uses its first member's name | — |
| Model | Seen (silhouette when Unknown) | client `EntityType.create(clientLevel)`, cached per type (8.3) | live, turnable |
| Where | Seen | our key `…bestiary.<entry>.where`, written from the spawn rules (`SpawnRules`, `BossDirector`, the mods' spawn data). Server numbers stay as words in the existing style ("rung 3 unless the server changes it"), so no config value is read on the client. | wrapped text |
| Health | Defeated | `DefaultAttributes.getSupplier(type).getBaseValue(MAX_HEALTH)` on the client. Bosses are labelled "Base health" (`…facts.health_base`), with a muted note "A server may scale boss health." (`…facts.scaled`). | `NumberText.grouped` for whole values, else `NumberText.decimal(v, 1)` |
| Attack | Defeated | same supplier, `ATTACK_DAMAGE`, when the type has it; otherwise the row is left out (Host, Spirit, traders) | as Health |
| Drops / Reward | Defeated (Seen for peaceful entries) | a list of item ids in the `Bestiary` catalogue (loot tables are server data and not on the client). Each item is drawn as icon + name if it exists, and skipped if it does not. Boss rewards come from the boss code (`reward()`, `extraRewards()`, `BeastDirector.give`) and are checked by a test (13). Entries with no drops leave the row out. | item row |
| Status chip | all | the tier: "Unknown", "Seen", "Defeated" | text chip |

Fact labels are keys: `supernaturalbloodlines.hub.guide.facts.{health,health_base,attack,drops,reward,where,scaled}`.

### 8.2 Text entries
Non-Bestiary entries show:
- title;
- an icon if the entry has one (race emblem, section icon);
- a bookmark star;
- Prev and Next;
- the text (today's body key, or `FactionGuideView.draw`, or the Diaries book reader);
- any `GuideLinks` link.

### 8.3 Models
- `BestiaryModels`, a client-only cache: `Map<String, Optional<LivingEntity>>` per entity id, created with `EntityType.create(level)`. The whole map is dropped when the client level changes and on logout. A type that throws on create, or on its first draw, is cached as empty and logged once. The tile then falls back to the spawn egg or portrait icon (`textures/gui/boss/<name>.png` by path for bosses), darkened when Unknown.
- Drawing goes through `GuiEntities.drawFollowingMouse`. It needs a tint parameter (or an overload) so the silhouette colour is set inside its scissor and pose, and reset after.
- Entry page: the model follows a point moved by `ModelDrag`, through `HubPageView.mouseDragged`. With `reduce_motion` on, it does not follow the mouse, but dragging still turns it.
- Grid: only tiles wholly inside the clip are drawn (the guide-fixes "whole row" rule). Tiles use a fixed pose. Only the hovered or focused tile follows the mouse. At most 12 tiles are visible at once.
- A group entry draws its first member's model.

### 8.4 Step 1 entry icons
In step 1 the Bestiary shows only the 9 bosses, as text entries with their portrait (24×24, by texture path, the default form) as the icon. It has no tiers and no models.

## 9. Search

- One field on the landing page.
- `/` focuses the field when no field is typing. It is also a focus target, so Tab reaches it.
- While the query has 2 or more characters, the landing page's section list is replaced by up to 50 results. Each result is the entry title plus a muted section name. Enter or a click opens it (6.3).
- Results are ordered: title matches first, then text matches; inside each, in catalogue order.
- An empty result shows `EmptyState` with the key `…guide.search.empty`.
- **The index holds only entries that are visible and unlocked for this player**, and only text the player can read now:
  - titles;
  - text entries' body text;
  - unlocked faction parts;
  - Bestiary S paragraphs from Seen, plus D paragraphs from Defeated;
  - Diaries books: title and author only (pages can be long).
- Matching is a case-insensitive substring match on `Locale.ROOT` lower case after accent folding (`Normalizer` NFD, with `\p{M}` stripped), so "gevaudan" finds "Gévaudan" and "diarios" finds "Diários".
- The index is cached. It is rebuilt when:
  - the found-ids list changes (compare its size and hash);
  - the language changes (the existing reload listener in `GuideLinks.register`);
  - the visible entry set changes.
- The typing plumbing is the hub's own: the view's `typing()` and `charTyped`, as `GalleryParts.searchKey`/`searchChar` do. `GalleryParts.search` is tied to `GalleryState`, so the builder lifts only the field drawing into a small shared helper, or copies the 20 lines (B3).
- Esc while typing clears the query, and a second Esc leaves the field.
- The query is kept in `GuideNav`, so Back from a result returns to the same result list.

## 10. Layout per theme

The regions are the existing `MAIN` (left) and `SIDE` (right) of each theme. The three levels share one rule:
- **Landing:** left = intro and personal rows; right = sections.
- **Section:** left = intro; right = entries or the grid.
- **Entry:** left = head (model, facts, star, Prev/Next); right = text.

Rows tile exactly: 14 px in the Grimoire, 17 px with a 15 px band in Blood Moon and Tensura, as fixed in guide-fixes. Focus rings are drawn inset.

### 10.1 Grimoire (open parchment book, `BookGuidePage`)

Landing:
```
+------------------------------+------------------------------+
| THE GUIDE                    | CONTENTS                     |
| subtitle                     | I.   [i] Getting Started ..5 |
| ---------------------------- | II.  [i] Your Kind ........2 |
| Dropcap intro text ......... | III. [i] Powers & Systems .6 |
| ............................ | IV.  [i] Factions ......4/9  |
| CONTINUE READING             | V.   [i] Bestiary ....12/38  |
|   > Klaus .......... Bestiary| VI.  [i] Lore ..........9/65 |
| BOOKMARKS                    |                              |
|   * The Valet Pike ..... Lore|                              |
|   * Werewolf levelling       |                              |
| Index: [search........]      |                              |
+------------------------------+------------------------------+
```

Section (Powers & Systems):
```
+------------------------------+------------------------------+
| Guide > Powers & Systems     | ENTRIES                      |
| POWERS & SYSTEMS             | i.   Skills .................|
| Dropcap intro ...........    | ii.  Quests .................|
| ......................       | iii. Rites ..................|
|                              | iv.  Bloodline ..............|
|                    < Back    | v.   The pack ...............|
+------------------------------+------------------------------+
```

Bestiary grid (step 2):
```
+------------------------------+------------------------------+
| Guide > Bestiary             | BOSSES                       |
| BESTIARY   Seen 12 / 38      | +----+ +----+ +----+ +----+  |
| Intro .....................  | |MDL | |####| |MDL | |####|  |
| ...........................  | +----+ +----+ +----+ +----+  |
|                              | Mikael  ???   Elijah  ???    |
|                              | CREATURES                    |
|                              | +----+ +----+ +----+ +----+  |
|                              | |MDL | |MDL | |####| |MDL |  |
|                              |  ...                         |
+------------------------------+------------------------------+
```
Tiles have an ink frame; `####` is the silhouette and "???" is drawn in italics. A Defeated tile has a small check mark plus the word in its tooltip.

Entry (Klaus, Defeated):
```
+------------------------------+------------------------------+
| Guide > Bestiary > Klaus  [*]| KLAUS                        |
|      .-----------.           | Dropcap paragraph p1 ....... |
|     (   MODEL     )  drag    | ............................ |
|      '-----------'           | p2 (reward) ................ |
| Defeated                     | ............................ |
| Base health ........... 240  | [Open the Bloodline page]    |
| Attack .................. 9  |                              |
| Reward ... [i] Klaus's Blood |                              |
| Where ... full moon, for a   |                              |
|   doppelganger               |                              |
| < Prev            Next >     |                   (dog-ear) |
+------------------------------+------------------------------+
```

### 10.2 Blood Moon (dark red cards, `StageGuidePage`; a floating detail bar at the foot)

Landing:
```
+-----------------------------+  +------------------------------+
| [moonHead: THE GUIDE]       |  | +----------+ +----------+    |
| CONTINUE  > Klaus           |  | | [i]      | | [i]      |    |
| BOOKMARKS * Valet Pike      |  | | Getting  | | Your     |    |
|           * Werewolf lvl    |  | | Started 5| | Kind   2 |    |
| [search.................]   |  | +----------+ +----------+    |
|                             |  |  ... 2 x 3 section cards ... |
+-----------------------------+  +------------------------------+
[ detail bar: "The Guide"  ·  Back (disabled on landing) ]
```

Section: the left card holds the intro. The right card has numbered rows `01 Skills`, `02 Quests` …, with a group separator line. The detail bar shows Back.

Bestiary grid: the right card is a tile grid with a blood-red frame for bosses and grey for creatures. Locked tiles are a black silhouette with a padlock glyph drawn by `KitDraw` (not a font glyph).

Entry:
```
+-----------------------------+  +------------------------------+
| Guide > Bestiary > Klaus [*]|  | KLAUS                        |
|  [  MODEL on dark vignette ]|  | p1 ........................  |
|  (Defeated)                 |  | p2 ........................  |
|  (Health 240) (Attack 9)    |  |                              |
|  Reward [i] Klaus's Blood   |  |                              |
|  Where: full moon ...       |  |                              |
+-----------------------------+  +------------------------------+
[ detail bar: Klaus  ·  Previous  ·  Back  ·  Next ]
```
Stat values sit in red pills. Previous, Next and Back are `Detail` actions, as Previous and Next are today.

### 10.3 Tensura (Tensura UI, wider; the detail is a side pane)

Landing:
```
+------------------------------------+---------------------------+
| ◆ GETTING STARTED            5     | « ANALYSIS »              |
| ◆ YOUR KIND                  2     | Continue: Klaus           |
| ◆ POWERS & SYSTEMS           6     | Bookmarks:                |
| ◆ FACTIONS                 4/9     |  · The Valet Pike         |
| ◆ BESTIARY               12/38     |  · Werewolf levelling     |
| ◆ LORE                    9/65     | [ search_______________ ] |
+------------------------------------+---------------------------+
```

Section: the left list panel is grouped by group heading, with diamond bullets. The right "appraisal" panel shows the section intro.

Bestiary grid: "monster cards" with a cyan frame. A locked card reads "Unidentified" (`…bestiary.tensura.unknown`), and the silhouette is the same as the other themes'. There is no rank letter (it would be an invented stat).

Entry:
```
+------------------------------------+---------------------------+
| Guide > Bestiary > Klaus      [*]  | REPORT                    |
|  +-----------+  Health   240       | p1 ...................... |
|  |  MODEL    |  Attack     9       | p2 ...................... |
|  +-----------+  Reward  [i] Blood  |                           |
|  Status: Defeated                  |                           |
|  Where: full moon ...              |                           |
+------------------------------------+---------------------------+
[ side pane detail: Previous · Back · Next ]
```
The Unknown state reads "Analysis failed: insufficient data" (`…bestiary.tensura.failed`) above the hint.

### 10.4 Plain page (`GuidePage`)
The plain page uses the same three levels in its simple style:
- MAIN: a `›`-marked list (sections, entries or search results);
- SIDE: the intro or the entry;
- the Bestiary as a list with icons, not a grid.

## 11. Keyboard and accessibility

- **Focus:** every card, row, tile, crumb, star, Back, Prev, Next and the search field is an `f.target(...)` with a tooltip list. Tab, Up and Down move focus, and Enter or Space activates, through the existing `HubScreen` code.
- **Back:** Esc and Backspace go to the view first (`HubPageView.keyPressed`):
  - the Guide pops its stack and returns true;
  - with an empty stack it returns false, so `HubScreen.back()` and then closing behave as today;
  - while typing, Esc clears or leaves the search field (9), and Backspace deletes a character.
- **Left and Right** stay as hub page switching. The Guide does not take them. Prev and Next are focusable actions, not arrow keys.
- **`/`** focuses search. There are no other letter hotkeys, so nothing clashes with hub hotkeys or chat keys.
- **Narration:** a silhouette tile narrates "Unknown creature. Hint: <hint>", never "???". A tile's narration includes its tier word. Counters narrate "12 of 38" (a key with two `%s`).
- **State never only by colour:** the tier is always also a word (chip or tooltip). A locked row has "???" plus its hint.
- **Contrast:** new colours (silhouette on parchment, the Tensura cyan frame, the chips) are added to `ThemeContrast` and checked like the HNT colours.
- **Reduce motion:** models do not follow the mouse, and nothing animates on hover. Dragging still works.
- **Scroll:** every location change resets scroll (`f.shows`). Content is pinned with `f.floor()`, as guide-fixes does.

## 12. Steps and done criteria

### Step 1: structure (client only)
Build:
- the `GuideSections` catalogue (pure): sections → groups → entries, with visibility from the hub `Context`, parts and mods. It replaces `GuideChapters.forRaces` as the source of the list; `forRaces` may stay as a helper.
- `GuideNav` (6), the landing, section and entry renderers shared by the three page classes (B14), search (9) and bookmarks plus continue reading (6.2).
- The bosses split (5.3) in both languages, with Lore's world rules. Diaries is moved under Lore: each book is an entry page, and `LoreView`'s list and reader are reused.

Done when:
1. Every chapter in 5.2 is reachable in all three themes and on the plain page, in en_us and pt_br, and nothing else changed in what a player can read.
2. `supernaturalbloodlines.hub.guide.bosses.body` is gone. Each `boss.*.p<n>` and `rule.*.p<n>` key exists in both languages, and a test asserts the same key set in both.
3. Back, breadcrumb, Prev and Next, Continue reading, bookmarks (persisted across a restart) and search (no locked entry ever matches) all work. A theme switch keeps the location.
4. `LadderNet.PROTOCOL` is still 36. No server code changed.
5. `./gradlew test` is green, including `NoBuiltInEnglishTest`, `HubLangCoverageTest`, `BookGuidePageTest` and the new tests in 13.
6. Screenshots (13) taken and checked by eye: no row overlaps, no half rows at clip edges, no text outside its card.

### Step 2: Bestiary
Build:
- the `Bestiary` catalogue (pure; 7.2, 8.1) and the tier rule (pure);
- `BestiaryTracker`, the death listener and `BestiaryCredit` with its call sites (7.3, 7.4);
- `BestiaryModels`, the tinted `GuiEntities` draw, the grid and the facts block;
- the step-1 boss entries become Bestiary entries with tiers;
- creature entries and their keys in both languages.

Done when:
1. A player with no ids sees silhouettes and hints only. Meeting a mob within 16 blocks makes it Seen. A kill (own or pet's) makes it Defeated. Peaceful entries are complete at Seen.
2. Boss credit matches 7.4, including group credit and no credit for commands or the void.
3. The tracker runs without Vampirism: the light and darkness spirits are tracked with only Enchanted and Tensura. No Vampirism or Werewolves entry or id appears without its mod.
4. The cap test (7.5) passes. The attachment still syncs only to its owner.
5. Models turn by drag, follow the mouse only when reduce motion is off, and fall back to an icon on a render failure without crashing.
6. `LadderNet.PROTOCOL` is still 36, unless the owner picked Q2's other option.
7. Tests and screenshots as in 13.

## 13. Testing and screenshots

**Unit tests (pure, no game):**
- `GuideSectionsTest`:
  - every 5.2 chapter is in exactly one section;
  - visibility per mod, part and race (the same matrix as `GuideChaptersTest`);
  - empty sections are hidden;
  - section order.
- `GuideNavTest`: push, pop, Prev/Next within a section, the depth cap, and entry-from-search returning to the landing page.
- `GuideSearchTest`: accent folding, the minimum length, and locked entries never matching by title or text.
- `BossSplitLangTest`:
  - `boss.*` and `rule.*` keys equal in both languages;
  - no leftover `bosses.body`;
  - every boss has at least one S paragraph.
- `BestiaryTest` (step 2):
  - ids unique;
  - every entry's needs are known parts or mods;
  - peaceful entries have no `slain:` id;
  - tier rule: `slain` without `met` is Defeated;
  - the worst-case id count is at most 400 (7.5);
  - every `.hint`, `.where` and `p<n>` key exists in both languages.
- `BestiaryRewardsTest` (step 2): the catalogue's boss reward item ids match the item ids that the boss classes' `reward()`, `extraRewards()` and `BeastDirector.give` hand out. Read from source, in the style of `ModRefsSourceTest`.

**GameTests (step 2):**
- `BestiaryGameTests` (with Vampirism and Werewolves in the dev runtime):
  - a player near a vampire gets `met:vampirism:vampire`;
  - killing a hybrid mob gives `slain:`;
  - a tamed wolf's kill credits its owner;
  - Klaus desiccated with two players at 10 and 40 blocks credits only the near one;
  - `/sb boss klaus desiccate` credits nobody;
  - a Deucalion death credits every online player in its tally;
  - a Beast collapse credits tally and nearby players.
- Without Vampirism: the no-Vampirism CI gating set (from the required-mods sweep) must boot. Unit tests cover the spirit entry's visibility and id rules. A GameTest for the spirits in that set is a builder call (B10).

**Screenshots** (`DevShots` and `DevDemo` scenes, in all three themes and in en_us and pt_br):
- landing page with a bookmark and Continue reading;
- a section page (Powers);
- Factions with one locked entry;
- search results ("gev");
- the empty search state;
- a Diaries book inside Lore;
- a world-rule entry;
- step 1: the Bestiary list with portraits;
- step 2:
  - the Bestiary grid with mixed tiers, seeded by a `DevDemo` found list;
  - Klaus entry Unknown, Seen and Defeated;
  - the fallback icon for a type that cannot render.

The old dev shot names that used the `bosses` chapter are renamed to the new scenes.

## 14. Left to the builder (decided as builder calls)

These were settled while writing or in the builder check (section 15), and are marked so the builder can change them with a one-line reason in the commit.

- B1. Class names and packages:
  - `GuideSections` and `GuideNav` sit beside `GuideChapters`;
  - `Bestiary`, `BestiaryTracker` and `BestiaryCredit` go in `shared.factionguide`;
  - `BestiaryModels` goes in `shared.hub.kit.client`.
- B2. The name and package of the new `core` killer resolver (7.3).
- B3. Whether the search field is a small helper lifted out of `GalleryParts.search`, or its own 20 lines.
- B4. Exact pixel sizes of cards and tiles per theme, within the row and band rules in 10.
- B5. Entry `where` and `hint` wording and the short new `p1` texts for our creatures. These are new player-facing text: keep each to 1–3 sentences, cite the source rule class in the commit message, and never state a number that is a server setting (say "unless the server changes it").
- B6. Whether `dracula` and `portal_guard` spawn in Vampirism 1.10.13. Include each one only if it does. Confirm that `vampirism:hunter` (not `vampire_hunter`) is the registry id of the basic hunter.
- B7. Offline tally players are not credited. A later login backfill from the Beast's saved tally is possible but out of scope.
- B8. The bookmark limit (32) and the stack depth (16).
- B9. Whether the world-rule entries need only the bosses part (as the old chapter did) or also their own parts (artifacts for white oak, rites for the Linking Spell). Default: bosses part only, as today.
- B10. A GameTest for the spirits in the no-Vampirism CI set, if that set loads Enchanted and Tensura; otherwise unit tests only.

## 15. Builder check (open questions)

A fresh builder read (2026-12-20) raised 24 points. Fixes to wrong claims (7.3 killer resolver, 7.4 command guards, 7.5 `add()` rule) are already written into those sections. The rest are settled here.

**Already answered (answer restated):**
- 15.1 Protocol reads 35 in this worktree. It is 36 after rebasing onto main once `feature/guide-fixes` has merged (header).
- 15.2 Desiccation credit sites: the two damage-event sites named in 7.4.
- 15.3 Light and darkness spirits never spawn in the world. They come only from the Greater Spirit Summoning rite (`SpiritCommunion.summon`, `SpiritArena`), so their Where and hint name the rite (B5).
- 15.4 Vampirism text reuse: `FactionGuideView.modText` takes a `FactionGuide.Text`. Build a `Text` per entry, or add a key overload. A missing mod key falls back to our own key (B6).

**Minor, settled by the designer (builder calls; change with a one-line reason):**
- B11. **Entry ids are namespaced entity ids from step 1 on** (`supernaturalbloodlines:klaus`), so bookmarks, `guide_last_entry` and dev shots survive step 2. Text entries keep plain ids; world rules are `rule:<rule>`; Diaries books are `book:<group>/<book>`.
- B12. **Werewolf bosses in step 1** (Klaus, Deucalion, Peter, the Beast) are hidden without Werewolves, as in step 2. They cannot spawn there. This is an accepted change from today.
- B13. **Step 1 is allowed to change order and add UI text.** The "no new lore text" non-goal means lore. Step 1 adds UI keys in both languages: the landing title, subtitle and intro; six section intros; group headings; rule titles; and the search, bookmark, breadcrumb, counter and Back strings. Intros are 1–3 sentences and state only facts already in existing text. Done criterion 1 reads "same content readable; order and headings may change".
- B14. **Blood Moon and Tensura share `StageGuidePage`.** There are three page classes, not four: `GuidePage`, `BookGuidePage` and `StageGuidePage`. The Tensura look (side pane, cyan cards, "Analysis failed") comes from a small theme hook inside `StageGuidePage`, not a new class.
- B15. **`GuideNav` is the only owner of the open Diaries book.** `LoreView` drops its static `open` and reads it from `GuideNav`.
- B16. **The Bestiary intro.** `boss.intro.p1` is shown with `section.bestiary.intro` on the section page's left. `boss.intro.p2` sits under the Bosses heading.
- B17. **Counters:**
  - one unit per entry;
  - world rules always count as unlocked;
  - Factions count chapter-level locks only;
  - Diaries count books.
- B18. **`guide_last_entry` is written only when it changes**, and bookmarks only when toggled.
- B19. **The `/` hotkey is read in `charTyped` when not typing**, not as `GLFW_KEY_SLASH`, so it works on ABNT2 keyboards. That `/` is swallowed and never typed into the field.
- B20. **The Beast is Defeated at collapse** and the Spirit at the pike blow, as written in 7.4.

**Owner-only:** Q4 (extended), Q1 (side effect noted) and Q5 below.

## 16. Owner-only questions

- **Q1. Existing worlds.** Bosses that were already met or defeated before step 2 have no `met:` or `slain:` ids, so they show as silhouettes.
  - *Pick:* on each login, grant `met:` for every boss whose `BossIndex` state is not `UNSEEN` (the world has seen it). Grant no defeated backfill.
  - Side effect: a player who joins later also "has seen" those bosses. It needs a login hook in the bosses part, with the Werewolves check for the four wolf bosses. The alternative is no backfill: old worlds start with silhouettes.
- **Q2. Boss health.** Show base health (no protocol change), or the server's scaled health (adds `healthFactor` and `damageFactor` to the hub snapshot, protocol 37)?
  - *Pick:* base health with the "A server may scale boss health" note.
- **Q3. Free mode.** Do you want a server or op option that makes every Bestiary entry readable (as Ascension does)?
  - *Pick:* not now. Add it later as a COMMON config if a server asks.
- **Q4. Hidden boss text.** Step 2 hides reward paragraphs (the D tier) that every player can read today.
  - *Pick:* accept. It is what the tiers are for, and the Where and origin text stays readable from Seen.
  - Note: the Lore world rules stay open and do reveal some of those facts. `rule.cloaking` says what Kol's Grimoire does, `rule.valet_pike` says how to end the Spirit, and `boss.intro.p2` says each boss pays one reward. *Pick:* accept that too. Lore is rules, not a spoiler gate.
- **Q5. Bosses switched off on the server.** The client cannot read the server's `enabled(boss)`, so a disabled boss stays a silhouette forever and still counts in "n / 38".
  - *Pick:* accept for now. If servers complain, send the list of enabled bosses with the existing hub snapshot later (protocol bump at that time).
