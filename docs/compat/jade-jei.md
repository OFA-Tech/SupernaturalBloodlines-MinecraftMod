# Compat: Jade and JEI

Both are **optional** and neither is a part: no config key, no `neoforge.mods.toml` block. Plan: `docs/superpowers/plans/2026-12-05-jade-jei.md`; design and the lead's picks: `docs/superpowers/specs/2026-12-05-jade-jei-design.md`. Code: `compat/jade`, `compat/jei` (found by each mod's annotation scan, so never loaded without it) and the vanilla-typed rules in `shared/compat`.

**Not verified in a client.** The build has no client. Jade's overlay lines and JEI's screens (the information pages, the item list after joining, the rite page's hide and unhide) have only been compiled and read. The rules, the wire format and every server side are tested.

Verified 2026-12-05: 4022 unit tests (0 failed, 1 skipped), 38 GameTest sets all `state=ran` with every required test passed (including `jade+jei` and `all-noJade-noJei`), strict `LogCheckMatrixTest` green.

## JEI

- **Recipes:** nothing to add. Our recipes are vanilla types or Enchanted's, which JEI lists by itself.
- **Information pages** (`JeiPages.PAGES`): Vampire Blood, Wes's Syringe, Sun / Moon / Resurrection Ring, The Cure, The Elixir, The True Cure, Vampire Compass, Hearing Device, Mountain Ash Dust, Vervain, Cocoon, Condensed Magicule, and one page for the six Spirit Contracts. Text is `jei.supernaturalbloodlines.info.<item>` in the lang file (three pages reuse the item's own tooltip). A page is skipped when its item is not registered or the mod it exists for (`ItemMods`) is absent. To add a page, add an entry to `JeiPages.PAGES` and its lang text; `JeiPagesTest` checks the text exists, the items are named in the lang, and that a page of ours names no hidden thing.
- **Hidden items:** every item of ours that no creative tab lists (ours are the four `SbTabs`: Weapons, Relics, Blood & Cures, Herbs & Blocks) is taken out of JEI's list when the world is joined (Klaus's Blood, the old Hybrid's Blood, and the items that exist for an absent mod). An item of a part or mod that is off is not registered, so it is never there.
- **Rites:** Enchanted's own JEI category lists our rites with their items and power. Ours keeps the sealed ones off it: a gated rite the player has not learned (the book's "???" entry) is hidden, and shown when it is learned. An open rite is always shown. The check is `RiteLinks.known`, the book's own answer, run when the world is joined and every 2 seconds, acting only when the set changes. Before the player's advancements arrive nothing gated is shown. If JEI cannot be asked, the whole rite page is hidden and one warning is logged. Limit: a rite whose road is closed on the server (`RiteUnlockTable.dormant`) is not known to the client, as in the book.

## Jade

- **Blood of a mob** (`supernaturalbloodlines:blood`; Jade's config shows it as "Supernatural Bloodlines: blood of creatures"): `Blood: n / max` on a creature that is not a player and has a pool, for a viewer who is a vampire (Vampirism's faction). The value is Vampirism's own store, else ours (`MobBloodStorage`, Tensura mobs). Needs Vampirism.
- **Cocoon** (`supernaturalbloodlines:cocoon`): whether the viewer's own human form from the cocoon is open. Needs the `enchantedTensura` and `raceForms` parts.
- **Not added:** the chalk circle (what is ours about it is its members), the arena (a radius, not a block or an entity), bosses and NPCs (Jade already shows their names and health).
- **Players:** nothing about a player is ever sent. Jade's own line for a player is shown, except for a player drawn as a creature or invisible: `HideHiddenPlayers` (a ray-trace callback, before every provider and add-on, Jade Addons included) returns no tooltip for them (R642, `docs/compat/hidden-state.md`).

## What is sent, and who may see it

`JadeShare.KEYS` is the whole wire format: `sb_blood`, `sb_max`, `sb_cocoon_open`. A provider writes only through `JadeShare`. The server decides from the viewer's own state; the client draws only what it was sent. The tests:

| Test | Holds |
|---|---|
| `JadeShareTest` | who is shown what, the two keys, clamping, the one cocoon key |
| `JadeGameTests` | a vampire sees a mob's blood and only the two keys; a human sees nothing; nothing about a player with a held Ripper gene, another vampire, or the viewer; a second player is not told the first one's cocoon answer; every tag's keys are in `JadeShare.KEYS` |
| `CompatSecrecyScanTest` | no compat code names a hidden state (gene, sire, Original, line, species, curse, group index, mimic or form state, looks-human); tags are written only through `JadeShare`; the one read of a player's state is `FormService.state(viewer)` |
| `JeiPagesTest` | every page has its text; no page of ours names a hidden thing; hidden items and rites as above |

## Required mods

Follows `required-mods-rule.md`. Allow lines name the guards: the plugin classes are self-guarded by an early `isLoaded` return (`SbJadePlugin#register`, `SbJeiPlugin#registerRecipes`), each provider by the plugin member that registers it, `BloodSource` by `BloodServerProvider#appendServerData` (an early return without Vampirism), `RiteVisibility` by `SbJeiPlugin#onRuntimeAvailable`. The three known lists stay empty. Matrix sets: `jade+jei` (`-PkeepOnly=jade,jei`: both compat mods, none of ours) and `all-noJade-noJei` (`-PnoJade -PnoJei`); every other `keepOnly` set has neither mod, and `all` has both.

## Versions

Jade 15.10.6 (`jade_curse_file_id=8591319`), JEI 19.64.0.455 (`jei_version`). Neither is declared in `neoforge.mods.toml`: an optional dependency with a range would stop the game on a version outside it, and nothing of ours needs to load after them.

## Checklist

- [x] JEI information pages, hidden items, the sealed-rite filter
- [x] Jade blood line, cocoon line
- [x] Secrecy tests, scan, matrix sets, docs
- [ ] The Jade lines, the JEI pages, the item list and the rite page's hide and unhide seen in a client
