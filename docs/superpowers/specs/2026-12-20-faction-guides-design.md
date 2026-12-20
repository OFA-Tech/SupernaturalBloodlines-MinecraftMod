# Faction guides in the hub's Guide (design)

Project 3 of the hub expansion. Recon: `docs/compat/faction-guides-audit.md`.

## What it does
The Guide page (all three themes: Grimoire `BookGuidePage`, Blood Moon and Tensura `StageGuidePage`, and the plain `GuidePage`) gets the Vampirism and Werewolves guide chapters after our own chapters. A chapter or a part of one that the player has not discovered yet is a greyed "???" line. Each levelling chapter has a table of what every level needs, read from the mods' own code, and our community tips, marked "Tip"/"Dica".

## Decisions

| # | Decision | Reason |
|---|---|---|
| 1 | Do not read Guide-API's `Book`. Build the chapters from the mods' own lang keys, through a small catalog of ours (`FactionGuide`). | The `Book` holds text resolved and split at build time (audit section 1): it would not follow the player's language and would not fit our widths. The keys are in the Vampirism/Werewolves jars, so the guide works with or without Guide-API. Guide-API needs no guard because we never name it. |
| 2 | Vampirism chapters show only with Vampirism loaded, Werewolves chapters only with Werewolves loaded. Without them the chapter list is exactly today's. | Optional-mod rule. |
| 3 | Levelling numbers are read by reflection from `VampireLeveling`, `HunterLeveling` and `WerewolfLevelConf` (`FactionLevels`), on the client when the page draws, and cached. A failure (renamed class) logs once, and the table and the totals tip under it say "This table could not be read.". A chapter title or text part whose key, item or creature the installed mod no longer has reads "???", and so does a missing item's name in a tip or the table legend. A renamed picture is not checked (the server cannot see client textures). | They are not in the Vampirism API jar we compile against; reflection by class name keeps our Java free of mod references. Both sides run the same mod jars, so there is nothing to sync. |
| 4 | Discovery: one saved attachment `faction_guide` (a sorted list of ids), kept on death and synced with NeoForge's attachment sync. | Per player, server-owned, no new payload, so the hub protocol (LadderNet "34") does not change. |
| 5 | Signals: faction and level (`faction:<id>`, `level:<id>:<n>` for every level reached), items held (`item:<id>`) for a short watch list, and entities within 16 blocks (`met:<id>`) for a short watch list, polled every 40 ticks per player (`FactionGuideTracker`, registered only with Vampirism). | All three exist and are cheap; advancements do not cover every chapter. A poll needs no per-event hooks and catches every way of getting an item. Ids only grow, so a cure never hides what was read. |
| 6 | Unlock rules are pure data (`FactionGuide`: each chapter and part lists the ids that unlock it, any of them) and the id rules are pure (`FactionGuide.discovered`). | Unit-testable without the game. |
| 7 | A level row is shown for every level reached plus the next one; later rows are "???". | Keeps the "more to find" hint while the next step is always readable. |
| 8 | Text and tips are drawn with `PageKit.wrapped`, the tables as rows of item icon + count in the theme's ink, images as the original texture scaled to the side width. | Matches each theme; the brief allows original images. |
| 9 | Tips are our own keys `supernaturalbloodlines.hub.guide.faction.tip.*` (en_us and pt_br), each backed by an audit fact; totals in tips are computed from the same level data and shown with `NumberText`. | Rule (B) and "never invent a mechanic". |
| 10 | Keys whose text has `%d` are left out; their numbers are in the tables. | `Component.translatable` only knows `%s` (audit section 3). |
| 11 | The Werewolves "lord" and Vampirism "infecting" texts are left out. | Their format arguments could not be read with certainty from the bytecode. |

## Chapters
- `vampirism_start` (always), `vampirism_vampire` (met a vampire, has a fang, or vampire faction), `vampirism_vampire_leveling` (vampire faction), `vampirism_hunter` (met a hunter or trainer, has a garlic injection, or hunter faction), `vampirism_hunter_leveling` (hunter faction).
- `werewolves_werewolf` (met a werewolf or werewolf faction), `werewolves_leveling`, `werewolves_skills`, `werewolves_cure` (werewolf faction).

## Tests
Unit: catalog keys exist in the mods' lang data where we can read it (our own keys in en_us and pt_br), discovery rules, row visibility, tip totals. GameTests (with Vampirism and Werewolves): reflection reads the real tables (werewolf level 2 = 50/3/2, level 14 = 350/15/14; vampire 2-4 and 5-14 present; hunter 2-4 and 5+ present); the tracker writes `faction:`/`level:` ids for a werewolf player and `item:` ids for a held liver.
