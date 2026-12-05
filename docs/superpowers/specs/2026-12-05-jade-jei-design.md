# Jade and JEI compat: design

Branch `feature/jade-jei`. Plan: `docs/superpowers/plans/2026-12-05-jade-jei.md`. Part guide: `docs/compat/jade-jei.md`. Follows `required-mods-rule.md`; the gating scans must stay green and all three known lists stay empty.

Both mods are **optional**, and neither is a part: nothing here is switched by a config key. The code sits in `compat/jade` and `compat/jei`, found by each mod's own annotation scan (`@WailaPlugin`, `@JeiPlugin`), so a class of ours that names Jade or JEI is never loaded unless that mod is. The shared rules (what may be sent, which pages exist) are vanilla-typed and sit in `shared/compat`, which the unit tests read.

## What was checked first

- **Vanilla recipe types already show in JEI by themselves.** Every recipe of ours is a vanilla type (crafting, smelting, stonecutting: 18 files) or Enchanted's (kettle: 1, spinning wheel: 3); none registers a recipe type or serializer of its own. Nothing to add for recipes.
- **Enchanted already ships a JEI category for circle-magic rites** (`EJeiPlugin`, `RiteCategory`, `JeiRiteRecipe`): it lists every entry of the synced rite registry whose factory returns outputs. Ours do (every one of our factories overrides `getOutputs`), so they appear with their items and power for free. It has **no secrecy**: a rite the player has not learned (sealed in the book as "???") is listed with its items. That is the one thing this design has to fix on the JEI side.
- **Jade and Vampirism:** the installed Vampirism jar (1.10.13) carries no Jade plugin, so a vampire's view of a mob's blood is ours to add.
- **Our names:** our bosses and NPCs are real entities with lang names, and Jade already prints name, health and the mod's name for them. No provider is needed for names.

## Lead's picks

| # | Pick | Reason |
|---|---|---|
| 1 | Jade and JEI are `compileOnly` and `localRuntime` only, never declared in `neoforge.mods.toml`. `build.gradle` gets two `keepOnly` ids (`jade`, `jei`), two drop flags (`-PnoJade`, `-PnoJei`), and `linkedModRequires` is unchanged (neither needs another linked mod). | The pattern every other optional mod follows. An optional `[dependencies]` block with a version range would stop the game from loading on a Jade or JEI outside it; undeclared costs only load order, and nothing of ours needs to load after them. |
| 2 | Jade 15.10.6 (CurseForge file 8591319, via curse.maven, `jade_curse_file_id`); JEI 19.64.0.455 (the owner's version; `mezz.jei:jei-1.21.1-common-api` and `-neoforge-api` to compile, `jei-1.21.1-neoforge` to run; `jei_version`). | curse.maven is the host the build already uses for CurseForge-only mods, and no host the build already uses carries Jade; 15.10.6 is the newest 1.21.1 NeoForge file. JEI 19.64 is what the instance runs, so a compile that passes there passes for the owner. |
| 3 | New packages `compat/jade` and `compat/jei`; the rule `required-mods-rule.md` gets no new mechanism, only two entries in `GatingScan` (`snownee.jade` and `mezz.jei` package prefixes, `jade` and `jei` ids) and allow lines (below). | The gating scans already model "a file outside a part may name a mod when a guard holds". A plugin class found by annotation is exactly a self-guarded entry. |
| 4 | **JEI information pages** for 15 entries: Vampire Blood, Wes's Syringe, Sun / Moon / Resurrection Ring, The Cure, The Elixir, The True Cure, Vampire Compass, Hearing Device, Mountain Ash Dust, Vervain, Cocoon, Condensed Magicule, and the six Spirit Contracts (one page for all six). | These are the items whose use is not a recipe. Not included: Sire's Blood, Doppelgänger Blood, Klaus's Blood (the first two would say whose blood a bottle holds or name a gene; the third is hidden), the grimoires and torn pages (their book entry is the page), poppets and the Taser (their tooltip says it), and the Memory Claws (consent text is long and already in the tooltip). |
| 5 | A page says what the item does, never what is hidden: no sire, no gene, no kind of blood, no sealed rite. Three pages reuse the item's own tooltip text, so they cannot say more than the tooltip. A unit test fails a page of ours that names a hidden thing (`JeiPagesTest`). | Secrecy is a hard rule; a test, not care, holds it. |
| 6 | **JEI hides what no creative tab lists** of our items (`JeiPages.hiddenItems`): the legacy items (Klaus's Blood, the old Hybrid's Blood) and any item registered for a mod that is not there (`ItemMods`: the Moon Ring without Werewolves, The Cure without Enchanted, ...). | The creative tabs already carry the whole "hidden, not disabled" rule (`ItemMods`, `PartOffVisibilityGameTests.creativeTabsListOnlyLoadedItems`), so JEI reads the tabs instead of keeping a second list. An item of a part or mod that is off is not registered, so JEI never sees it. |
| 7 | **JEI shows only the rites the player has learned** on Enchanted's rite page: a gated rite that the book would show as "???" is hidden from the page, and shown again when the player learns it. The answer is `RiteLinks.known`, the same one the book and the hub use (the client's own advancement progress). Checked on joining and every 2 seconds, and a hide or unhide is done only when the set changes. Before the player's advancements arrive nothing gated is shown. | Cheap per player: JEI lets a plugin hide recipes at runtime (`IRecipeManager.hideRecipes`), so no category of our own is needed, and the rites render with Enchanted's page, our items and our power values. |
| 8 | If the rite page cannot be filtered (JEI or Enchanted changed their API), the whole rite page is hidden and one warning is logged. | Fail closed: a sealed rite is never shown by mistake. |
| 9 | **No Rite category of our own.** | Enchanted's already renders our rite JSONs; a second one would duplicate it and have to re-do the secrecy. |
| 10 | The known limit of 7: only the gated rites are filtered. An **open** rite (`RiteUnlockTable.OPEN`) is always listed, as the book lists it. A rite of a part that is off is not in the registry, so JEI never lists it. A rite whose road is closed (`RiteUnlockTable.dormant`, server side) is not filtered on the client, as `LoadedRites.presentOnClient` documents: the book has the same limit. | The client cannot see the server's dormant predicate; the book already lives with that. |
| 11 | **Jade: two providers.** (a) The **blood of a mob**, to a viewer who is a vampire (Vampirism's faction, the viewer's own state), on a creature that is not a player and has a pool: `Blood: n / max`, from Vampirism's own store, else ours (`MobBloodStorage`). (b) The **cocoon**: whether the viewer's own human form from it is open. | (a) is the one thing the owner asked for that Jade cannot show without us. (b) is the "cocoon progress" of the brief: the cocoon has no progress bar (it is sleep in a bed), the one state worth showing is the viewer's own flag. |
| 12 | **Not added to Jade: the chalk circle, the arena, bosses, NPCs.** The chalk is Enchanted's block, and what is ours about a circle is its members, which is group membership (secret). The arena is a radius around a circle, not a block or an entity. Bosses and NPCs already show their names, health and mod through Jade. | Each would add either a leak or nothing. |
| 13 | **No provider ever sends anything about a player.** The blood line skips players before it reads anything; no other provider reads a player. Jade's own line for a player (the user name, as the name tag shows it) is untouched. | A player's blood, food, race, form and genes are theirs; a mimic's or a form-holder's true identity cannot be reached when nothing about a player is read. |
| 14 | Wire format: three keys, `sb_blood`, `sb_max`, `sb_cocoon_open` (`JadeShare.KEYS`), written only through `JadeShare`. A provider returns early rather than send a partial reading. `shouldRequestData` is false for a player. | One list to test, and Jade merges every provider's keys into one tag, so ours must be namespaced. |
| 15 | Matrix: two new sets, `jade+jei` (`-PkeepOnly=jade,jei`: both compat mods and none of ours, every provider must stay off) and `all-noJade-noJei` (`-PnoJade -PnoJei`: everything but those two). The existing `all` set now has both on the classpath (so the plugins load beside Vampirism, Enchanted and Tensura); every other `keepOnly` set has neither. | A plugin that fails to register is a logged error, which `LogCheck` already fails; and the two sets prove both "compat mods without ours" and "ours without the compat mods". |
| 16 | The Jade blood and cocoon behaviour is GameTested on the server (the providers call `BloodSource.collect` and `CocoonSource.collect`); the drawing in Jade's overlay and every JEI screen are **not** testable without a client and are listed under "Unverified". | The build has no client. |

## Feature table (required mods)

Rows for `docs/superpowers/specs/2026-11-30-required-mods-inventory.md` ("Compat: Jade and JEI").

| Feature | Mods | Code gate | Data gate | UI gate | Status |
|---|---|---|---|---|---|
| Jade plugin class `compat/jade/SbJadePlugin` | jade | found by Jade's annotation scan; `register` and `registerClient` return early unless `isLoaded("jade")` | none | none | OK |
| Jade blood of a mob (`BloodServerProvider`, `BloodClientProvider`, `BloodSource`) | jade, vampirism | registered only after `isLoaded("vampirism")`; `appendServerData` returns early without it | none | the line is drawn only from what the server sent | OK |
| Jade cocoon line (`CocoonServerProvider`, `CocoonClientProvider`, `CocoonSource`) | jade, plus the `enchantedTensura` and `raceForms` parts (enchanted, tensura) | registered only when `EnabledParts.isEnabled("enchantedTensura")`; the server side also needs `raceForms` | none | as above | OK |
| JEI plugin class `compat/jei/SbJeiPlugin`: pages, hidden items | jei | found by JEI's annotation scan; every method returns early unless `isLoaded("jei")` | none | JEI's own | OK |
| JEI rite filter (`RiteVisibility`) | jei, enchanted (modopedia, as `RiteLinks.known` needs it) | reached only after `isLoaded("enchanted")` in `onRuntimeAvailable` | none (our rites already carry `part_enabled`) | the rite page of Enchanted | OK |

Allow lines (`mod-refs-allow.txt`), one per (file, mod): nine for the plugin classes and their providers, one for the GameTest class's Vampirism helper. The three known lists stay empty. The tables of `VisibleGatingTest` are not touched: Jade and JEI add no launcher, key, wheel provider, hub page, Admin row or setting.

## Secrecy

What is hidden, and how each path is closed:

| Secret | Why it cannot leak through Jade or JEI | Test |
|---|---|---|
| Ripper gene | no compat file names the gene or the bloodline state | `CompatSecrecyScanTest.noCompatCodeNamesAHiddenState`; `JadeGameTests.nothingIsSentAboutAPlayerWhateverTheyHide` (a player holding the gene) |
| Original, sire, line | same; no provider reads a player | same two |
| Blood kind of a bottle | JEI pages never show a bottle's seal; the pages name no kind (`JeiPagesTest.noPageNamesAHiddenThing`); JEI does not tell stacks of one item apart | `JeiPagesTest` |
| True race of a form-holder, a mimic's identity | nothing about a player is read; the cocoon reads only the viewer's own flag | `CompatSecrecyScanTest.theOnlyPlayerStateReadIsTheViewers`; `JadeGameTests.theCocoonLineIsTheViewersOwnAnswerOnly` |
| Hidden Groups membership | no chalk-circle member count is shown (pick 12) | `CompatSecrecyScanTest` (no group type is named) |
| Dormant curses | no curse is named in compat code | same scan |
| A sealed rite | hidden from Enchanted's rite page by the book's own answer; the whole page is hidden if it cannot be filtered | `JeiPagesTest.aSealedRiteIsHiddenAnOpenOrLearnedOneIsNot` (the rule); the screen is unverified |
| Anything else in the wire | `JadeShare.KEYS` is the whole wire format; a tag is written only through `JadeShare` | `JadeShareTest`; `CompatSecrecyScanTest.aProviderWritesItsTagOnlyThroughJadeShare`; `JadeGameTests.onlyOurKeys` on every tag |

## Unverified

Jade's overlay and JEI's screens have only been compiled and read, never seen in a client: the blood line and cocoon line text and placement, the config names in Jade's screen, the information pages, the hidden-item list after joining a world, and the rite page's hide and unhide when a rite is learned. The rite filter relies on the client's advancement progress arriving after the join (it is re-read every two seconds).
