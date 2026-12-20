# Guide codex Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Turn the hub's flat Guide into a three-level codex (Landing → Section → Entry) with Back, Continue reading, bookmarks and accent-free search (step 1), then a Bestiary with discovery tiers, live models and facts (step 2).

**Architecture:** Pure catalogues (`GuideSections`, `Bestiary`) and pure state (`GuideNav`, `GuideSearch`, `GuideMarks`) decide what exists, what is visible, what is locked and where the player is. One client glue class (`GuideModel`) feeds them from the hub `Context`, `ModList`, `EnabledParts`, the found-ids list and the language. One shared renderer set (`GuideCodex`) draws the three levels; `GuidePage`, `BookGuidePage` and `StageGuidePage` (Blood Moon + Tensura via a theme hook) only choose look and regions. Step 2 adds a server tracker and boss credit that write `met:`/`slain:` ids into the existing `faction_guide` attachment.

**Tech Stack:** Java 21, NeoForge 1.21.1, JUnit 5 (pure tests), NeoForge GameTests, the hub kit (`HubScreen.Frame`, `PageKit`, `BookKit`, `KitDraw`).

**Spec:** `docs/superpowers/specs/2026-12-20-guide-codex-design.md` (sections cited as §n; decisions D1–D5, builder calls B1–B20). Read it before any task.

## Global Constraints

- Every shown string is a lang key in BOTH `en_us.json` and `pt_br.json`; no `Component.literal` with English (`NoBuiltInEnglishTest`); our keys exist in both (`HubLangCoverageTest`). New pt-BR terms go in `docs/i18n/glossary-pt_br.md`.
- Numbers through `NumberText.grouped` / `NumberText.decimal(v, 1)`; "n / m" is a key with two `%s`.
- Server sends ids and keys only, never English.
- `LadderNet.PROTOCOL` stays **36**. No new attachment, no new hub payload (§2 anti-goals, D2).
- Optional mods: Vampirism, Werewolves, Enchanted, Tensura, GeckoLib entries and counts are absent when the mod (or our part) is absent. Entity types/items/textures are looked up by id string through registries, never by class (§3).
- Every hub region whose content changes calls `f.shows(region, key)` before `f.begin` (pages open at the top); content pinned with `f.floor()`.
- Rows tile: 14 px Grimoire (`BookGuidePage.ROW`), 17 px pitch with a 15 px band in Blood Moon/Tensura; only whole rows are drawn (`f.whole(y,h) && y >= f.clipTop()`); focus rings inset (`UiKit.FOCUS_OUT`).
- Text entries keep today's ids (`hub`, `path`, `race_<r>`, `vampirism_start` …). Boss entries: `supernaturalbloodlines:<boss>`; rules: `rule:<rule>`; books: `book:<group>/<book>` (B11).
- Bookmarks ≤ 32, Back stack ≤ 16 (B8). Search: ≥ 2 chars, ≤ 50 results, NFD + strip `\p{M}`, `Locale.ROOT` lower case (§9).
- Discovery attachment `FactionGuideSaved` keeps `CAP = 512`; each tracker calls `add()` with its own batch (§7.5).
- Check `git branch --show-current` is `feature/guide-codex` before every commit. Commit by path.
- GameTests: delete `build/gating` first; foreground only; three sets via `tools/ci-gametest.sh` (default `-PaddonJars=build/addons`, `noAddons`, `-PkeepOnly=none`); a GameTest that changes the overworld clock restores it; clear inventories of `addNewPlayer` players when an empty hand matters.

## Review Focus

1. A stale bookmark / `guide_last_entry` / Back location that points at an entry no longer visible (race change, part off, mod removed) → not drawn, no crash, Guide falls back to the landing page (§6.2, §6.3). Test in Task 3 (`GuideNavTest.fallsBackWhenLocationGone`) and Task 2 (`visibleIds` used by the filter).
2. A locked entry leaking through search or bookmarks (title or body text) → never matches, star not offered (§9). Test in Task 3 (`GuideSearchTest.lockedNeverMatches`).
3. A Diaries book id that is found but whose mod/group is gone, or a group whose text cannot be read → no empty section, Lore hidden when nothing is visible (§5.1). Test in Task 2 (`loreHiddenWhenNoBooksAndNoBosses`).
4. A Bestiary entity that throws on `EntityType.create` or on first draw → icon fallback, logged once, no crash (§8.3). Covered in Task 8 by the `BestiaryModels` try/catch and the fallback shot.
5. A boss "killed" by `/kill`, the void, or `/sb boss <b> desiccate` → no `slain:` credit (§7.4). GameTests in Task 7.

---

## Step 1: structure (client only)

### Task 1: Split `bosses.body` and add the step-1 UI keys

**Files:**
- Modify: `src/main/resources/assets/supernaturalbloodlines/lang/en_us.json`, `.../pt_br.json`
- Modify: `docs/i18n/glossary-pt_br.md`
- Test: `src/test/java/net/ofatech/supernaturalbloodlines/i18n/BossSplitLangTest.java`

**Interfaces:**
- Produces keys (prefix `supernaturalbloodlines.hub.guide.`): `boss.intro.p1`, `boss.intro.p2`, `boss.<boss>.p<n>` per §5.3 table (mikael p1; klaus p1–p2; elijah p1–p2; rebekah p1–p2; kol p1–p2; finn p1–p3; deucalion p1–p4; peter_hale p1–p4; beast_of_gevaudan p1–p4), `rule.<rule>` and `rule.<rule>.p<n>` (cloaking p1; linking_spell p1–p3; valet_pike p1; white_oak p1–p2), `group.bosses`, `group.rules`, `group.diaries`, `section.<id>` and `section.<id>.intro` for `start, kind, powers, factions, bestiary, lore`, `landing.intro`, `continue`, `bookmarks`, `bookmarks.empty`, `bookmark.add`, `bookmark.remove`, `search`, `search.hint`, `search.empty`, `crumb.root`, `back`, `prev`, `next`, `count` (`%s / %s`), `count.narrate` (`%s of %s`), `result.section` (`%s` muted section name, optional).
- Removes `supernaturalbloodlines.hub.guide.bosses.body` (keeps `bosses` title only if still referenced; keeps `bosses.link`).

- [ ] **Step 1: Write `BossSplitLangTest`** — loads both lang JSONs (same loader style as `HubLangCoverageTest`) and asserts: (a) the set of keys matching `^supernaturalbloodlines\.hub\.guide\.(boss|rule)\.` is equal in en_us and pt_br; (b) `supernaturalbloodlines.hub.guide.bosses.body` is absent in both; (c) each of the 9 bosses has `boss.<boss>.p1`; (d) every key listed in Interfaces exists in both files; (e) the concatenation of all en `boss.*`/`rule.*` paragraph values (order of §5.3) contains every sentence of the old body — check by asserting total char count is within 2% of 8,945 (en) and 9,693 (pt).
- [ ] **Step 2: Run** `.\gradlew.bat test --tests "*BossSplitLangTest*"` → FAIL.
- [ ] **Step 3: Do the split** exactly per §5.3 (paragraph numbers are the `\n\n`-separated paragraphs of the old en value; pt follows the same sentences; the Klaus cut moves only "His Blood cures it…" to p2). Write the UI keys in both languages (intros 1–3 sentences stating only facts already in the Guide, B13). Add new pt terms (Bestiário, Saber, Primeiros passos, Sua espécie, Poderes e sistemas, Facções, Marcadores, Continuar lendo, Regras do mundo) to the glossary.
- [ ] **Step 4: Run** the test → PASS; also `--tests "*HubLangCoverageTest*"`.
- [ ] **Step 5: Commit** `feat(guide): split the bosses chapter into per-boss and world-rule keys; codex UI keys`.

### Task 2: `GuideSections` catalogue (pure)

**Files:**
- Create: `src/main/java/net/ofatech/supernaturalbloodlines/parts/supernatural/client/hub/GuideSections.java`
- Test: `src/test/java/net/ofatech/supernaturalbloodlines/parts/supernatural/client/hub/GuideSectionsTest.java`

**Interfaces:**
- Produces:
  - `enum Kind { TEXT, FACTION, BOSS, RULE, BOOK, CREATURE }` (`CREATURE` used from Task 8).
  - `record Entry(String id, String section, String group, Kind kind)`; `group` null for none.
  - `record Section(String id, String titleKey, String introKey, String icon, List<Entry> entries)`.
  - `record Inputs(SupernaturalRace creature, Optional<SupernaturalRace> magic, boolean werewolves, boolean enchanted, boolean loadout, boolean bosses, boolean vampirism, Map<String, List<String>> books)` — `books`: lore group id → book ids (in `LoreBooks.id` form), only groups that have readable books.
  - `static List<Section> visible(Inputs in)` — sections in order `start, kind, powers, factions, bestiary, lore`, empty ones dropped; entries per §5.2 (race entries from `GuideChapters.forRaces` order; Factions via `FactionGuide.ids(vampirism, werewolves)` grouped `vampirism`/`werewolves`; Bestiary group `bosses` = `BossId` order, the four wolf bosses only when `werewolves` (B12); Lore groups `diaries` (book entries `book:<group>/<book>`, in group order) then `rules` (`rule:cloaking`, `rule:linking_spell`, `rule:valet_pike`, `rule:white_oak`, only when `bosses`)).
  - `static List<String> visibleIds(Inputs in)`; `static Optional<Entry> find(Inputs in, String id)`.
  - `static String sectionOf(String legacyId)` for `GuideLinks.devChapter`: section ids map to themselves, `bosses` → `bestiary`, `diaries` → `lore`.
  - `static final List<String> BOSSES` — `supernaturalbloodlines:` + `mikael, elijah, kol, rebekah, finn, klaus, deucalion, peter_hale, beast_of_gevaudan` in `BossId` order (verify order against `BossId`).
- Consumes: `GuideChapters.forRaces` (keep it; the `bosses` id is dropped from its `GENERAL` list), `FactionGuide.ids`.

- [ ] **Step 1: Write `GuideSectionsTest`**: `everyOldChapterInExactlyOneSection` (for a tribrid + witch with every flag on, each id of old `forRaces(...)`+faction ids except `bosses`/`diaries` appears once); `sectionOrder`; `factionsHiddenWithoutVampirism`; `wolfBossesHiddenWithoutWerewolves`; `bestiaryAndRulesHiddenWithoutBossesPart`; `loreHiddenWhenNoBooksAndNoBosses`; `packAndTrialOnlyForWolfWithWerewolves`; `ritesOnlyWithEnchanted`; `loadoutOnlyWithHud`; `sectionOfLegacyIds` (`bosses`→`bestiary`, `diaries`→`lore`, `powers`→`powers`).
- [ ] **Step 2: Run** → FAIL. **Step 3: Implement.** **Step 4: Run** → PASS, and `GuideChaptersTest` still passes (update its `bosses` expectations).
- [ ] **Step 5: Commit** `feat(guide): GuideSections catalogue (sections, groups, entries, visibility)`.

### Task 3: `GuideNav`, `GuideSearch`, `GuideMarks` (pure) and the client config

**Files:**
- Create: `.../client/hub/GuideNav.java`, `.../client/hub/GuideSearch.java`, `.../client/hub/GuideMarks.java`
- Modify: `.../client/hub/HubClientConfig.java` (strings `guide_last_entry`, list `guide_bookmarks`)
- Test: `GuideNavTest.java`, `GuideSearchTest.java`, `GuideMarksTest.java` (same test package)

**Interfaces:**
- `GuideNav` (static state, cleared on logout via `ClientPlayerNetworkEvent.LoggingOut` registered in `GuideLinks.register`): `record Location(String section, String entry)` with `LANDING = new Location(null, null)`; `static Location at()`; `static void openSection(String s)` (push current, go); `static void openEntry(String section, String entry)` (push current, go); `static void openFromLanding(String section, String entry)` (push LANDING, go); `static void step(String entry)` (replace, no push); `static boolean back()` (pop; false when empty); `static void reset()`; `static String query()` / `static void query(String q)`; `static String book()` derived = entry starting `book:`; `static void keepIn(List<String> visibleIds, Set<String> visibleSections)` (falls back to LANDING and clears the stack when the current location is gone); `static String key()` (the `f.shows` key: `section|entry|query`). Depth cap 16, oldest dropped. Pure helpers `static Optional<String> neighbour(List<String> ids, String id, int dir)` (no wrap).
- `GuideSearch`: `record Doc(String id, String section, String title, String body)`; `static String fold(String s)`; `static List<Doc> find(List<Doc> index, String query)` — empty below 2 folded chars; title matches first then body matches, each in index order; ≤ 50.
- `GuideMarks`: `static final int MAX = 32`; `static List<String> toggle(List<String> marks, String id)` (add at end unless full; remove if present); `static boolean full(List<String> marks)`.
- `HubClientConfig`: `static String guideLastEntry()`, `static void setGuideLastEntry(String id)` (writes only when changed, B18), `static List<String> guideBookmarks()`, `static void setGuideBookmarks(List<String>)`; all safe when the config is not loaded (same try/catch style).

- [ ] **Step 1: Tests**: `GuideNavTest` — `pushPopReturnsToSection`, `entryFromSearchBacksToLanding`, `stepDoesNotPush`, `depthCappedAt16DropsOldest`, `backOnEmptyIsFalse`, `neighbourNoWrap`, `fallsBackWhenLocationGone`, `queryKeptAcrossBack`. `GuideSearchTest` — `foldStripsAccents` ("Gévaudan"→"gevaudan", "Diários"→"diarios"), `minTwoChars`, `titleBeforeBody`, `capAt50`, `lockedNeverMatches` (the index builder only gets unlocked docs — assert `GuideModel`'s pure index function `GuideSearch.index(entries, unlocked, titleFn, bodyFn)` skips locked ids; define `static List<Doc> index(List<GuideSections.Entry> entries, Predicate<String> unlocked, Function<GuideSections.Entry,String> title, Function<GuideSections.Entry,String> body)`). `GuideMarksTest` — `toggleAddsAndRemoves`, `refusesPast32`.
- [ ] **Step 2: Run** → FAIL. **Step 3: Implement.** **Step 4: Run** → PASS.
- [ ] **Step 5: Commit** `feat(guide): navigation stack, accent-free search and bookmarks state`.

### Task 4: Shared codex renderer, `GuideModel`, plain page, Diaries as entries

**Files:**
- Create: `.../client/hub/page/GuideModel.java` (client glue), `.../client/hub/page/GuideCodex.java` (shared drawing of landing/section/entry pieces)
- Modify: `GuidePage.java`, `GuideLinks.java`, `LoreView.java`, `FactionGuideView.java`, `HubScreen.java` (dev variant `guide_<id>` mapping only), `DevShots.java` (old `guide_bosses` scenes)
- Test: extend `GuideSectionsTest`/`GuideNavTest` only if new pure logic appears; `NoBuiltInEnglishTest` must pass.

**Interfaces:**
- `GuideModel` (client): `static GuideSections.Inputs inputs(HubPage.Context c)`; `static List<GuideSections.Section> sections(HubPage.Context c)`; `static boolean unlocked(GuideSections.Entry e)` (faction via `FactionGuideView.open`, book via found list, others true in step 1); `static Component title(GuideSections.Entry e)` ("???" when locked; boss → `entity.supernaturalbloodlines.<boss>`; rule → `…guide.rule.<rule>`; book → book title; text → `GuideChapters.titleKey`); `static Component sectionTitle(String id)`; `static Component counter(GuideSections.Section s)` (B17; §5.5); `static List<GuideSearch.Doc> index(HubPage.Context c)` cached and rebuilt on found-list size+hash, language (reload listener) or visible-id change; `static int drawBody(HubScreen.Frame f, GuideSections.Entry e, int x, int y, int w, boolean dropCap)` (text body / `FactionGuideView.draw` / boss paragraphs / rule paragraphs + Bloodline link for `rule:white_oak` and the six Originals / `LoreView.book`).
- `GuideCodex` (client): handles Esc/Backspace (`GuideNav.back()`), `/` in `charTyped` when not typing (B19), the search field typing (`typing()`, `charTyped`, `keyPressed` Esc clears then leaves), bookmark star toggle, breadcrumb targets, writes `guide_last_entry` on entry open. Exposes `static boolean keyPressed(int key, int mods)`, `static boolean typing()`, `static boolean charTyped(char c)`, plus drawing helpers each page calls: `landingRows(...)`, `searchField(...)`, `results(...)`, `crumbs(...)`, `star(...)`, `entryList(...)`.
- `LoreView`: drops its static `open`; `GuideNav.book()` is the open book (B15); exposes `static Map<String, List<String>> books()` (group → found-or-not book ids) and `static int book(HubScreen.Frame f, String bookId, int x, int y, int w)`; `devOpen` routes to `GuideNav`.
- `GuideLinks.devChapter(id, book)`: section id → `openSection`; entry id → `openFromLanding(sectionOf(entry), id)`; `bosses` → bestiary section; with `book` → that book entry in Lore. Keep signature.
- The three page classes each implement `keyPressed`, `typing`, `charTyped` delegating to `GuideCodex`.

- [ ] **Step 1:** Implement `GuideModel`, `GuideCodex`, rewrite `GuidePage` (plain, §10.4) and the `LoreView` move. `GuidePage` MAIN = `›` list (sections / entries / results), SIDE = intro or entry; each location change `f.shows(region, GuideNav.key())`.
- [ ] **Step 2:** `.\gradlew.bat test` → green (`NoBuiltInEnglishTest`, `HubLangCoverageTest`, `BookGuidePageTest`, `FactionGuideViewTest`, `LoreBooksTest`).
- [ ] **Step 3: Commit** `feat(guide): codex model and shared renderer; plain Guide page; Diaries books as Lore entries`.

### Task 5: Grimoire `BookGuidePage`

**Files:** Modify `BookGuidePage.java`; Test `BookGuidePageTest.java` (keep existing row/ring/roman tests).

- [ ] **Step 1:** Draw §10.1: Landing (left: head, dropcap `landing.intro`, CONTINUE READING row, BOOKMARKS rows, search field; right: CONTENTS rows = roman numeral + item icon + leader + counter). Section (left crumb + head + dropcap intro (+ `boss.intro.p1` for bestiary, B16) + Back link; right ENTRIES rows with group headings, lower-case roman numerals; boss rows with 12 px portrait via `BookKit.face`). Entry (left crumb + star + icon/portrait + Prev/Next links; right title + dropcap body). Keep `ROW = 14`.
- [ ] **Step 2:** Test `BookGuidePageTest.rowsTileAt14` unchanged; add `romanLower` if a lower-case helper is added.
- [ ] **Step 3:** `.\gradlew.bat test` green. **Commit** `feat(guide): Grimoire codex layout`.

### Task 6: Blood Moon and Tensura `StageGuidePage`

**Files:** Modify `StageGuidePage.java` (+ a `boolean tensura` hook from `f.theme()` id, B14).

- [ ] **Step 1:** Blood Moon §10.2: landing 2×3 section cards (icon, title, counter) right; left CONTINUE/BOOKMARKS/search; detail bar `Detail` with Back (disabled on landing), and on entries Previous/Back/Next. Tensura §10.3: left list of `◆` section rows with counters, right "ANALYSIS" pane with continue/bookmarks/search; entries in grouped rows. Rows 17 px pitch, 15 px band.
- [ ] **Step 2:** `.\gradlew.bat test` green. **Commit** `feat(guide): Blood Moon and Tensura codex layouts`.

### Task 7 (step 1 close): screenshots and fixes

- [ ] Rename `guide_bosses` scenes in `DevShots` to `guide_bestiary`; add a `DevDemo` seed for one bookmark and `guide_last_entry` (dev only, via `-Dsupernaturalbloodlines.devshots.guide=...` or the existing demo hook).
- [ ] Shots (scale 2), en_us + pt_br × grimoire, blood_moon, tensura: `guide`, `guide_powers`, `guide_factions`, `guide_search=gev`, `guide_search=zzzz`, `guide_lore`, `guide_rule:white_oak`, `guide_bestiary`, `guide_supernaturalbloodlines:klaus`. Use `C:\Users\caiom\AppData\Local\Temp\opencode\guide-fixes-watchdog.ps1`-style runner pointed at this worktree with `-IgnorePid` for every pre-existing javaw/java. Open every shot; fix cut or overlapping text; commit shots under `docs/screenshots/2026-12-20-guide-codex/step1/`.
- [ ] `.\gradlew.bat build` green. Commit `docs(guide): codex step 1 screenshots`.

## Step 2: Bestiary

### Task 8: `Bestiary` catalogue, tiers and creature text (pure)

**Files:**
- Create: `src/main/java/net/ofatech/supernaturalbloodlines/shared/factionguide/Bestiary.java`
- Modify: lang files, glossary
- Test: `src/test/java/net/ofatech/supernaturalbloodlines/shared/factionguide/BestiaryTest.java`, `BestiaryRewardsTest.java`

**Interfaces:**
- `enum Tier { UNKNOWN, SEEN, DEFEATED }`; `record Para(String key, boolean defeatedOnly)`; `record Entry(String id, List<String> members, String group /* bosses|creatures */, String part /* bosses|species|enchanted_tensura|supernatural */, List<String> mods, boolean peaceful, boolean boss, List<Para> paras, List<String> drops, String modText /* Vampirism guide key or null */)`.
- `static final List<Entry> ENTRIES` (38, order §7.2); `static List<Entry> visible(Predicate<String> modLoaded, Predicate<String> partOn)` (D5: gated entries absent); `static Tier tier(Entry e, Collection<String> found)` (`slain:` any member → DEFEATED unless peaceful; `met:` any member → SEEN; peaceful SEEN is complete); `static String slain(String id)`; `static final Set<String> BOSS_IDS` (9 bosses + `gevaudan_host` + `gevaudan_spirit`); `static Set<String> watched(Predicate<String> modLoaded, Predicate<String> partOn)` (member ids); `static int worstCaseIds()`.
- Keys: `…hub.guide.bestiary.<ns>.<path>.hint`, `.where`, `.p1` (our creatures and Vampirism/Werewolves entries without mod text); `…facts.{health,health_base,attack,drops,reward,where,scaled}`; `…bestiary.tier.{unknown,seen,defeated}`; `…bestiary.narrate.unknown` ("Unknown creature. Hint: %s"); `…bestiary.tensura.unknown`, `…bestiary.tensura.failed`; `group.creatures`.
- B6: check the Vampirism 1.10.13 jar (`build/addons` or gradle cache) for `dracula`/`portal_guard` spawn and `vampirism:hunter` id; record the finding in the commit message.

- [ ] **Step 1: Tests** `BestiaryTest`: `idsUnique`, `thirtyEightWithEverything`, `needsAreKnownPartsOrMods`, `peacefulHaveNoSlain`, `slainWithoutMetIsDefeated`, `vampirismEntriesHiddenWithoutVampirism`, `spiritsNeedOnlyEnchantedAndTensura`, `wolfBossesHiddenWithoutWerewolves`, `worstCaseAtMost400` (§7.5 sum with 120 lore), `everyKeyInBothLanguages`. `BestiaryRewardsTest`: boss drops in the catalogue equal the item ids found in boss sources (`reward()`, `extraRewards()`, `BeastDirector.give`) read as text (style of `ModRefsSourceTest`).
- [ ] **Step 2–4:** FAIL → implement → PASS.
- [ ] **Step 5: Commit** `feat(bestiary): catalogue, tiers and creature text`.

### Task 9: Tracker, death credit, boss credit, D1 backfill (server)

**Files:**
- Create: `shared/factionguide/BestiaryTracker.java`, `shared/factionguide/BestiaryCredit.java`, `core/KillCredit.java` (B2: `static @Nullable ServerPlayer playerOf(DamageSource s)` → source entity, `getKillCredit()`, `OwnableEntity` owner)
- Modify: `SupernaturalPart.java` (register tracker + death listener unconditionally), `FactionGuideTracker.java` (drop the entity scan), `FactionGuide.allMet` (part check), `NpcOriginalEvents.java`, `DeucalionEvents.java`, `PeterEvents.java`, `BeastDirector.java`, bosses part login hook (D1)
- Test: `src/main/java/.../parts/supernatural/gametest/BestiaryGameTests.java`; unit `KillCreditTest` only if pure parts exist.

**Interfaces:**
- `BestiaryTracker.tick(ServerPlayer p)` every 40 ticks at offset 10: one `getEntities(p, box.inflate(16))`, matches `FactionGuide.WATCHED_CREATURES ∪ Bestiary.watched(...)`, adds `met:` batch; skips spectators; skip when everything watched is met.
- Death listener: non-peaceful Bestiary member not in `BOSS_IDS`, killer via `KillCredit.playerOf` → `slain:<type>` + `met:<type>`.
- `BestiaryCredit.defeated(ServerLevel level, String entityId, BlockPos at, Collection<UUID> tally, @Nullable ServerPlayer killer)` — §7.4 recipients (online tally, killer, same-dimension players within 32 blocks; no spectators).
- Call sites per §7.4 table; skip `GENERIC_KILL` / `FELL_OUT_OF_WORLD`; `desiccate()` itself never credits.
- D1: on login (bosses part), grant `met:` for every boss whose `BossIndex` state ≠ `UNSEEN`; wolf bosses only with Werewolves.

- [ ] **Step 1: GameTests** (§13): `nearVampireGetsMet` (Vampirism set only — guard with `ModList`), `hybridKillGivesSlain`, `tamedWolfKillCreditsOwner`, `klausDesiccateCreditsOnlyNear` (players at 10 and 40 blocks), `desiccateCommandCreditsNobody`, `deucalionDeathCreditsTally`, `beastCollapseCreditsTallyAndNear`, `voidKillCreditsNobody`, `loginBackfillsSeenBosses`. Restore any changed clock.
- [ ] **Step 2:** run the default GameTest set → new tests FAIL. **Step 3:** implement. **Step 4:** three sets green.
- [ ] **Step 5: Commit** `feat(bestiary): discovery tracker, kill and boss defeat credit, seen-boss backfill`.

### Task 10: Grid, models, facts and tiers in the UI

**Files:**
- Create: `shared/hub/kit/client/BestiaryModels.java`
- Modify: `GuiEntities.java` (tint overload `drawFollowingMouse(..., float r, float g, float b)` setting `RenderSystem.setShaderColor` inside scissor/pose and resetting), `GuideSections` (Bestiary section from `Bestiary.visible`, kind `CREATURE`/`BOSS`), `GuideModel` (tiers: locked = UNKNOWN; titles "???"; search docs include S paras from SEEN and D paras from DEFEATED; counters Seen+), `GuideCodex` + three pages (grid; entry facts block; `ModelDrag` via `mouseDragged`; reduce-motion rule), `ThemeContrast` + its test (silhouette, cyan frame, chips).

**Interfaces:**
- `BestiaryModels.get(String entityId)` → `Optional<LivingEntity>`, cache dropped on level change/logout, failure cached as empty and logged once; `BestiaryModels.fail(String id)` for a draw-time failure.
- Facts: Health/Attack from `DefaultAttributes.getSupplier(type)` (bosses: `facts.health_base` + muted `facts.scaled`); Drops/Reward item rows from the catalogue; Where; status chip word.
- Grid: whole tiles only, ≤ 12 visible, fixed pose; only hovered/focused tile follows mouse; silhouette tint `(0.08, 0.06, 0.14)`; narration per §11.

- [ ] **Step 1:** implement; `.\gradlew.bat test` green (`ThemeContrastTest`, `NoBuiltInEnglishTest`, lang coverage).
- [ ] **Step 2: Commit** `feat(bestiary): grid, live models, tiers and entry facts in all themes`.

### Task 11 (step 2 close): screenshots, full test sets

- [ ] `DevDemo` found-list seed for mixed tiers (some `met:`, some `slain:`), and an entry whose model fails to render.
- [ ] Shots en_us + pt_br × three themes: landing, a section, Bestiary grid (mixed), Klaus Unknown/Seen/Defeated with model and facts, search results, Lore section, fallback icon. Open each, fix, commit under `docs/screenshots/2026-12-20-guide-codex/step2/`.
- [ ] `.\gradlew.bat build` + three GameTest sets green. Commit.
