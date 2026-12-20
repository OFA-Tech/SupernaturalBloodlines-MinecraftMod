# Lore library audit (2026-12-20)

Audit of every jar in the owner's pack (`OFA - Holy Packs (Client)\mods`) for story books, diaries, notes and journals a player finds in the world, for the Guide's Diaries chapter. Method: every jar was scanned for loot tables and structure NBT holding `minecraft:written_book` / `writable_book` items or `set_book_contents` / `set_written_book_pages` / `set_components` with book contents, for custom book items and data components, for lore json files, and for classes named like books, diaries, journals, chronicles or notes; each hit was then read by hand (javap for the code, the json and NBT for the text).

Rule used: the Diaries are for story and lore texts found by play (mob drops, chests, NPCs). Guide and manual books that explain mechanics are left out, and so are jokes, decoration and empty books.

## Included

| Mod (version) | Book(s) | Where found | How we read it | Notes |
|---|---|---|---|---|
| Vampirism 1.10.13 | 16 books: `hunterdiary1`, `thevampire`, `poem1`, `report1`, `report2`, `piklach`, `report3`, `everything`, `report4`, `report5`, `s_olace`, `martha1`, `volqonah`, `vampirediary1`, `missingperson1`, `missingperson2` | `vampirism:vampire_book` with the `vampirism:vampire_book` component (`id`, `author`, `title`), filled by the `vampirism:add_book` loot function. Mob drops: advanced vampire, advanced hunter (and their imob variants). Chests: injected into abandoned mineshaft, jungle temple, stronghold corridor and library, desert pyramid; Vampirism's hunter outpost tower chests and crypt. | `vampireBooks.json` at the jar root, the file Vampirism's `VampireBookManager` reads, read at run time from the loaded jar (nothing copied into our repo). | LGPL-3.0. The text is literal English in the json; Vampirism's lang (en_us and pt_br) has only the item name, no book titles or pages, so the books stay in English in every language (the project rule: integrated text is translated only when the mod ships a translation). Pages use `§l`/`§o`/`§r` codes, which the hub draws as bold/italic like the mod's own screen. Checked every page start in 1.10.13: several open with a `§l...§r` heading and some lines start with a space after `\n`; no stray letters, so the text is shown as shipped. |
| Werewolves 2.0.3.4 | none of its own | `werewolves:alpha_werewolf` and `human_werewolf` drop Vampirism's `vampire_book` through `add_book` | covered by the Vampirism group | Confirmed: Werewolves ships no book json, written books or lore items. |
| Twilight Forest 4.8.3345 | 8 structure hint books: `lichtower`, `labyrinth`, `hydralair`, `tfstronghold`, `darktower`, `yeticave`, `icetower`, `trollcave` | Given by a structure's hint creature when the player enters a locked structure (`StructureHints.addBookInformationStatic`). A `minecraft:written_book` whose title is the lang key `twilightforest.book.<name>`, author `twilightforest.book.author`, pages `twilightforest.book.<name>.<n>`. | Its own lang keys, through `Component.translatable`. | LGPL-2.1. In-world story notes from Twilight's past explorers. pt_br covers part of the pages; the rest fall back to English as in the mod. The fallback book `unknown` is left out (it only says the area is protected). |
| Graveyard 4.0.1 | 36 chronicle pages (act 1: 17, act 2: 19) | `graveyard:diary_page` with `custom_data {page:"<id>"}`. Loot: `graveyard:chronicle/pages_world` (injected in its structures), `entities/acolyte`. | Page list from `Chronicle.allPages()` (reflection; Graveyard is not on our classpath), text from `assets/graveyard/chronicle/<id>.json`, titles from its lang `chronicle.graveyard.page.<id>.title`. | GPL-3.0-only. Titles have en_us and pt_br; page text is literal English in the json. Graveyard also has its own Chronicle screen; ours lists the same pages next to the other mods. |
| Supernatural Bloodlines (ours) | `The Hale Fire` | `supernaturalbloodlines:chests/hale_house` (bosses part) | Our lang keys `supernaturalbloodlines.lore.hale_fire.*` | Shown only while the bosses part is on. |

## Left out

| Mod | Candidate | Source | Why left out |
|---|---|---|---|
| Terralith | "Sand" written book | `desert_outpost` structure | A one-line joke, no story. |
| Mysticism | portal books (Torvern, YuutoEnomoto) | structure NBT | Jokes / credits. |
| Infinity Stones Tensura | thank-you book | Vormir structure | Credits text. |
| foxboss_leon_cromwell | El Dorado books | structure NBT | Decorative filler, not readable lore. |
| T&T (Towns and Towers) | outpost writable books, Polish poems | structure NBT | Unsigned writable books with filler/motivational text; not story. |
| YUNG's Better Desert Temples | puzzle maps/books | structure NBT | Puzzle hints, mechanics. |
| Graveyard | crypt riddle writable books | structure NBT | Riddle for a puzzle door, mechanics. |
| Born in Chaos | tombstone writable book | structure NBT | A single epitaph quote. |
| Tensura | dwarf mine legend book | structure NBT | One structure-only book in an unsigned writable book (no stable id to track); could be added later if Tensura makes it a real item. |
| Create Structures Arise, L_Ender's Cataclysm, Vampirism (alchemy), YUNG's Better Strongholds | empty writable books | structure NBT | Empty. |
| Patchouli books (Advanced Peripherals, Extreme Reactors 2, Ad Astra, Cyclic, EnderIO, Industrial Foregoing), Ponder (Create and addons, Infinity, TFMG, Railways), Modopedia (Enchanted, ours), Guide-API (Vampirism guide), GuideME (AE2), Lavender (Terralith), Aether Book of Lore, Alex's Caves Cave Codex, Ascension codex (changelog), Quark Ancient Tome, Dark Utils tomes, Tensura tomes and scrolls, Waystones scrolls, SlimeThroneExtras scroll, Tensura Magicule codex, Book of Dragons, Supplementaries placeable books | — | Manuals, mechanic guides, enchant/skill items or decoration, not story texts. |
| Twilight Forest | "the lore" tips | — | Loading-screen tips, not a found book. |

## Result

Four groups in the Diaries: ours (1 book), Vampirism (16), Twilight Forest (8), Graveyard (36): 61 ids at most. Each group appears only while its mod is loaded (ours only while the bosses part is on).
