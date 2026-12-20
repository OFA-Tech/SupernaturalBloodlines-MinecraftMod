# Lore library (Diaries) design (2026-12-20)

The Guide gets a **Diaries** chapter (pt_br "Diários") after the faction chapters: the story books, diaries and notes the player has found, grouped by mod, each readable in the hub. Which books and why: `docs/compat/lore-library-audit.md`.

## Decisions

- **Storage: the faction guide attachment, not a new one.** A found book is the id `lore:<group>/<book>` in `FactionGuideSaved` (attachment `faction_guide`): saved, kept through death, synced to its owner only, ids only grow. Groups are mod ids: `lore:vampirism/report1`, `lore:twilightforest/lichtower`, `lore:graveyard/the_arrival`, `lore:supernaturalbloodlines/hale_fire`.
- **Cap 256 to 512.** The faction guides write about 120 ids; the Diaries add one per book, 61 in the audited pack and more if a mod adds books. A list over the cap fails to decode on the client, so it is raised with room to spare (`FactionGuideSaved.CAP`).
- **Discovery** (`LoreTracker`, beside `FactionGuideTracker`): every 40 ticks, offset 20 ticks from the faction scan, every inventory, armour and offhand stack is checked; and on `RightClickItem` (reading) the used stack counts at once. It runs whatever mods are loaded (our own book needs none), and each mod's item is only read while that mod is.
  - Vampirism: `vampirism:vampire_book` with the `vampirism:vampire_book` component; its `id` must be in the mod's `vampireBooks.json` (`VampireBookStack`, the only class that names Vampirism, called behind `isLoaded("vampirism")`).
  - Twilight Forest: a `minecraft:written_book` whose title is `twilightforest.book.<name>` for one of the eight structure books and whose author is `twilightforest.book.author`, as the mod writes them (a book a player signs gets the player's name as author, so a copied title does not count).
  - Graveyard: `graveyard:diary_page` whose `custom_data.page` is in `Chronicle.allPages()`.
  - Ours: a written book whose first page is the key `supernaturalbloodlines.lore.<book>.page1`.
  - A book with no contents, an unknown id, or a player's own book is ignored.
- **Text stays in each mod, read at run time.** Vampirism's `vampireBooks.json` from its loaded jar (the file its `VampireBookManager` reads), Twilight's and our lang keys, Graveyard's `chronicle/<id>.json` through the client resource manager. Nothing is copied into our repo, so there is no license question about redistributing the text. Text with no translation in the mod stays as shipped (Vampirism's books and Graveyard's pages are English only).
- **Groups and guards.** `LoreBooks.groups`: ours while the bosses part is on (it places our book), each other group while its mod is loaded; no group means no chapter. A group whose text cannot be read (an update changed the layout) is empty and not drawn.
- **Layout (all three themes, one view `LoreView`).** The list: intro line, then per group the mod's display name, a rule, "Found: 3/16" (`NumberText`), and one line per book: its title when found (click or keyboard focus opens it), "???" when not. An open book: "‹ Back to the Diaries", the title in the theme's title font, "by <author>", a rule, then every page with "Page n of m" above it (pages scroll with the chapter). The open book is remembered across theme switches; a book not found yet cannot be opened.
- **No hub protocol bump.** The ids ride the attachment's own NeoForge sync; no hub payload changed (still 35). The client never gets English from the server: only ids.

## Tests

- Unit: `LoreBooksTest` (id scheme, groups per mod, Twilight and our book matching, json parsing that drops books without pages, our keys in both languages).
- GameTest: `LoreGameTests` (no mods needed: our book from its real loot table found when held, reading counts at once, unknown and contentless books ignored, the Twilight book ignored without Twilight); `VampireLoreGameTests` (with Vampirism: the 16 ids read from the jar with no empty page, a held book found by its component id, an unknown id and a contentless book ignored).
- Not covered by a GameTest: Twilight Forest and Graveyard are not on the dev runtime; their matching is unit-tested and their reading code is reflection/resource based with a logged fallback.
