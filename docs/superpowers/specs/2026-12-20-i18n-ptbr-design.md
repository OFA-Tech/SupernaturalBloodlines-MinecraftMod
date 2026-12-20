# Languages and Portuguese (Brazil): design

Date: 2026-12-20. Status: approved by the owner ("go ahead").
This is project 1 of 3. Project 2 is Slime Throne Extras prestige quests plus showing only the tracked Tensura evolution. Project 3 is the Vampirism and Werewolves guides in our Grimoire through Guide-API. Both later projects build on this one.

## Intent
Brazilian players, starting with the owner's own group, should be able to play the whole mod in Portuguese: hub, HUD, tooltips, items, quests, messages and the Enchanted book. The hub must also be ready for any other language later. Every new string in projects 2 and 3 must be translatable from the start.

## Goals
- `assets/supernaturalbloodlines/lang/pt_br.json` holds a Portuguese line for **every** key in `en_us.json`. That is 5,106 keys today, plus every key this project adds.
- **No user-facing English is built in:**
  - **Data JSON** names and descriptions become translation keys. This covers ladder rung names (`data/supernaturalbloodlines/supernatural/ladder/*.json` `"name"`) and tree, skill and task text under `data/supernaturalbloodlines/supernatural/**`, plus any other data file that carries shown text (race_forms, wheel, copied_abilities and so on). The builder audits for these.
  - **Code literals.** The roughly 35 `Component.literal("...")` calls that show user text become `Component.translatable`. Debug, dev and GameTest-only text may stay English (see the allowlist).
- **Text from the server reaches each player in their own language:** anything the server builds and sends, such as chat, action bar, titles, hub payload strings and toasts, travels as a translatable component or a key with arguments, never as an English string resolved on the server. The builder audits the hub, HUD and ladder payloads for `String` fields that hold display text, and converts each one.
- **Other mods' text uses their keys:** where we show text from Tensura, Vampirism, Werewolves, Enchanted, Infinity Stones or any other mod, we reference that mod's own key. Their pt_br, where it exists, then applies. We never copy their English into our lang.
- **The Enchanted book gets a Portuguese copy:** the Art of Witchcraft modopedia book (`assets/supernaturalbloodlines/modopedia/books/art_of_witchcraft/en_us/**`, 177 files) gets a `pt_br/` copy. Modopedia picks the folder by language; the builder confirms that and how it falls back.
- **No clipping in Portuguese:** every hub page, the HUD, the skill wheel and the tooltips are checked in pt_BR in all three themes (Grimoire, Blood Moon, Tensura) at GUI scale 2. Anything cut off, overlapping, or squeezed beyond legibility gets fixed, by wrapping, an ellipsis with a full-text tooltip, or layout room. This must hold for English too.

## Non-goals
- Languages other than pt_BR. The structure supports them; no content is written for them.
- Translating other mods' own screens or lang files. Slime Throne Extras is English only; handling it is project 2's call.
- Changing names that are brands or proper nouns: the theme names Grimoire, Blood Moon and Tensura, and character names.

## Anti-goals (a failure even if it "works")
- Mixed-language screens because some text was resolved on the server in English.
- Portuguese that reads like a machine translation, or uses different words than Tensura's and Vampirism's own pt_br for the same concept.
- Broken placeholders: `%s`, `%1$s` and `%d` missing, reordered wrongly, or added.
- A new key added later in English only, without a test failing.

## Terminology
- **Tensura concepts** (magicules, EP, races, skill names shown by Tensura and so on) use Tensura's own `pt_br.json` from its jar.
- **Vampire and hunter concepts** use Vampirism's `pt_br.json`, including `assets/vampirismguide/lang/pt_br.json`.
- **Werewolf concepts** use Werewolves' `pt_br.json`.
- **Witch and coven concepts** use Enchanted's pt_br if it ships one; the builder checks.
- The builder extracts a glossary from those files into `docs/i18n/glossary-pt_br.md` before translating, and every translation batch follows it.
- **Proper nouns stay as they are:** theme names, show characters (Klaus, Elijah, Bennett and so on) and mod names.
- **Register:** informal "você", second person. That matches the English "you" voice of the Grimoire.

## Guards (tests)
1. **Unit: every key is translated.** Every en_us key exists in pt_br, and pt_br has no keys that en_us lacks. Placeholders match per key, the same multiset of `%s`, `%d`, `%n$s` and `%%`. Formatting codes (`§x`) match. No pt_br value is empty, and none is identical to English unless the key is on a short allowlist (proper nouns, numbers, symbols) kept in the test resources.
2. **Unit: no shown English in code.** A source scan fails on `Component.literal("<letters>")` outside an allowlist of debug, dev, command-feedback-for-ops and GameTest classes. It mirrors the existing source-scan tests such as `ModRefsSourceTest`.
3. **Unit: no shown English in data.** A data scan fails if a data JSON field known to be shown (`name`, `title`, `description`, `text`, and whatever else the audit finds) holds plain text instead of a key, or a key that is missing from en_us.
4. **Unit or GameTest: no English from the server.** Payload codecs carry components or keys. Where practical, a GameTest builds each hub payload for a test player and checks it holds no resolved English, for example through a "language = pt_br" client-side decode in unit tests.
5. **The Portuguese book is complete.** Every file under the modopedia `en_us/` has a `pt_br/` counterpart with the same structure (ids, links, item references), and only text fields differ.

## Clipping check
- Dev shots of every hub page, HUD mode, wheel and the gallery in all three themes, with the client language set to pt_br. The builder adds a dev property for the language if the shot tooling lacks one.
- Every shot is opened and checked by eye. Fixes go in the shared drawing helpers (wrapping, ellipsis plus tooltip) rather than per string where possible.
- English shots of the same pages are retaken after the fixes to confirm nothing regressed.

## Approach
Approaches considered:
- **(a) In-repo pt_br.json and a modopedia pt_br copy, translated by AI subagents in batches by area, each batch checked against English and the glossary, with the owner reviewing in game afterwards. Chosen.**
- (b) An external platform such as Crowdin. Rejected: it adds infrastructure and still needs a first translation.
- (c) Machine translation in one pass with no glossary. Rejected: it fails the terminology anti-goal.

Order of work, each step committed:
1. Audit: the literal, data-text and server-string inventory, plus the modopedia language mechanics. Write the glossary.
2. Convert built-in English to keys (code, data, payloads), adding the en_us lines. All existing tests stay green.
3. Add the guards (tests 1–5), red first, because pt_br is missing.
4. Translate in batches by key prefix or area until test 1 is green. Then the modopedia book until test 5 is green.
5. Clipping pass with shots in pt_br and en_us; fix.
6. Full verification: `gradlew build`, then runGameTestServer with addons, without addons and with keepOnly=none, deleting `build/gating` before each run.

## Owner decisions
- Order: languages first, then prestige and tracked evolution, then guides.
- Portuguese covers everything our mod adds, the Enchanted book included.
- Integrations show the other mod's own translation.
- Proper nouns and theme names stay as they are.

## Calls made after the builder check (mine; the owner can override)
- **Admin page.** The op-only Admin hub page and its buttons are hub pages, so they are translated and screenshotted. Excluded and kept in English: debug and dev commands and their replies (`DebugCommand`, `NpcPackCommand`, DevDemo, DevScene, DevMoves), GameTest text, and log lines. Any reply from a command a non-op can run counts as player-facing and gets translated.
- **Guard 2 scope.** Besides literal strings, it also flags `Component.literal(<variable>)` in hub and HUD client classes. The flag stays off only where the variable is known to be a player name, a number, or text already resolved from a key. Those spots are on the allowlist with a reason.
- **Modopedia without a per-language folder.** If Modopedia does not pick the book folder by language, the builder uses whatever translatable text Modopedia pages support, such as lang keys in page text. If neither works cleanly, the book drops out of this project as a noted follow-up. No patch to Modopedia.
- **Done and merge.**
  - The work merges into `main`, which is the only branch left, after the full verification and one code-review-team pass with fixes until it is clean.
  - The owner reads the Portuguese after the merge, and wording fixes are follow-ups. This is not a release: a release still waits on the owner's in-game yes.

## Left to the builder
- Exact key naming for converted data text. The pick is a key derived from the id, for example `supernaturalbloodlines.ladder.<id>.name`, with the JSON keeping an English `name` only as a fallback for third-party data packs.
- How each payload is converted (component or key plus args).
- How the clipping fixes are written.
- How translation batches are split.
