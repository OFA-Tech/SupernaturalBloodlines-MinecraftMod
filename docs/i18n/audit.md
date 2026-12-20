# i18n audit (Task 1)

Later tasks work from this list. Paths are relative to `src/main/java/net/ofatech/supernaturalbloodlines` unless they start with `src/`.

## (a) `Component.literal` in code

Inventory: `NoBuiltInEnglishTest` scans every `Component.literal(...)` under `src/main/java`. The test is the living list: what it does not flag was converted, and everything it lets through is in `src/test/resources/i18n/literal-allowlist.txt`, one line per spot with its reason.

Converted in Task 3:
- `EclipseCommand` replies (4), the two built-in data pack titles (`SupernaturalBloodlines`, `BurntPacks`).
- Admin page setting names: `AdminEdit.nameKeys(id)` tries `hub.admin.key.<id>`, then NeoForge's own `configuration.<path>` keys, then the id in words. `AdminNamesTest` checks that every setting has a key.
- Mimicry "baby" word and villager professions (`MimicryModel.label` with word functions; professions use vanilla `entity.minecraft.villager.<profession>`).
- Profile: the pack bonus is sent as numbers and worded by `hub.profile.bonus_line`; `same_line`, `npc:<id>` line values and a creature's species (entity type id) are worded on the client.
- Tensura evolution progress (`TensuraEvolution`) carries `Component`s, sent with `ComponentSerialization.TRUSTED_STREAM_CODEC`.

Allow-list buckets (see the file for each line):
- Whole files kept in English by the plan: `DebugCommand`, `NpcPackCommand`, `DevDemo`, `DevScene`, plus the dev shot demos `DevWheel` and `BossBarDemo`, and every GameTest class/folder.
- Names: players, creatures, groups, look presets, the welcomed-by list.
- Numbers.
- Text already resolved from a lang or data key before the `literal` call (the page draws a fitted or joined string).
- Fallback ids or words when no lang name exists (an unknown item, action, Tensura skill or setting).
- The Infinity Stones addon's own node names (another mod's text, read from its API).
- Admin debug tools: species, event and race ids exactly as the debug command takes them.
- `RequestToast`'s DevHud toast demo.

## (b) Shown data JSON fields

Found with `tools/i18n/scan_data_text.py`.

| data glob | field | shown? | key |
|---|---|---|---|
| `data/supernaturalbloodlines/supernatural/ladder/*.json` | `rungs[].name` | yes (hub path, toasts) | `supernaturalbloodlines.rung.<id>.name` |
| `data/supernaturalbloodlines/supernatural/skill/*.json` | `name` | yes (skills, skill map, chat) | `supernaturalbloodlines.skill.<id>.name` |
| `data/supernaturalbloodlines/supernatural/quest/*.json` | `name` | yes (quests) | `supernaturalbloodlines.quest.<id>.name` |
| skill descriptions | — | already keys: `hub.skill_desc.<id>` | — |
| `race_merge/*.json` | `title`, `notes[]` | no: maintainer notes, not drawn | — |
| `wheel/overlaps.json` | `note` | no: maintainer note | — |
| `show_accurate/locks.json` | `_comment` | no | — |
| `loot_table/chests/hale_house.json` | written book `pages` | already `{"translate": ...}` keys | — |
| same | written book `title` "The Hale Fire" | yes, but a written book's title is a plain string in vanilla | kept English (book title, like a proper name) |

`DataText.of(kind, id, field, fallback)` reads them, and `DataTextKeysTest` checks every key exists with the JSON's own English. A third-party data pack with no key shows its own `name`.

## (c) Server strings sent to the client

The server-side audit follows below (rows checked in code). Task 3 outcome per row:
- Fixed: Tensura evolution progress, profile facts (line names, `same_line`, pack bonus, creature species), NPC ledger names (an unnamed member is stored with no name and worded from its type on each reader's side; `NpcOrders.fell` sends the mob's display component, and offline notices store `#type:<id>`), `Charters` cost words, `RaceMapper` race names (Tensura's own `<ns>.race.<path>` key), `EclipseCommand`, `/pack info` rank, `/ward info` kind, the Beast phase reply, data pack titles, `/bloodline tree` creature types.
- Kept, recorded: sire-line names of unnamed creatures and the blood item's source name are stored as text when recorded. In single player that is already the player's language (the integrated server shares the client's language); on a dedicated server they stay English. Changing the saved format is out of scope. NPC Original names are proper names.
- Kept: the Admin page's "save failed" detail (an exception message next to a translated label), `testcmd` arguments (operator test tree), incantation words.

## (d) Modopedia: how a book picks its language

Read from `modopedia-neoforge-1.21.1` with javap:
- `BookContentLoader` reads `assets/<any namespace>/modopedia/books/<book>/<language>/**` and groups the files of every namespace by book and language folder.
- `BookOpenHandler` asks `BookContentRegistry.getContent(book, Options.languageCode)`.
- `BookContentImpl.getContent(lang)` returns that language's content if the map has it, else `en_us`, else any language.
- Page text is plain text: no `translate` support in page components (only link tooltips use lang keys).

The Art of Witchcraft book is Enchanted's. Enchanted ships 124 files in `en_us/` and no `pt_br/`. If we add `pt_br/` with our 176 files, a pt_br client gets a `pt_br` content holding only our entries: Enchanted's whole book (its categories, which our entries sit in) disappears for Portuguese players. Copying Enchanted's English entries into our `pt_br/` would copy another mod's text, which the spec forbids, and lang keys in pages are not supported.

**Verdict: drop to follow-up** (spec "Modopedia without a per-language folder" rule: neither way works cleanly). The book stays English for every language. Follow-up: ask Enchanted to ship `pt_br/` (then ours can follow), or a small Modopedia change that merges a language with `en_us` per entry.

## (e) Enchanted and pt_br

Enchanted ships `assets/enchanted/lang/pt_br.json` (used for the glossary), but no Portuguese book folder.

---

## Server-side audit detail

Scope: `src/main/java/net/ofatech/supernaturalbloodlines`. The places where text a player sees is turned into an English `String` on the server (or built from hard-coded English), then sent to a client. Paths below are relative to that package root. Line numbers are from the working tree as read on 2026-12-20, including the uncommitted i18n edits already in the worktree.

Excluded as the brief says: gametest, DebugCommand, NpcPackCommand, DevDemo/DevScene/DevMoves, logger lines, exceptions that are only logged.
**`parts/species/testcmd` (the `/supernaturalbloodlines edit <targets> ...` tree):** treated as a dev/test command and excluded. Its javadoc calls it "the operator's test tree (permission level 2), so every feature can be tried without playing to it". It already replies through `supernaturalbloodlines.test.*` keys. The only English left is in the arguments: the `what` words in `TestSpecies` refusals ("turning start", "transition fail", ...), the `"none"` in `TestGenes:61`, and raw enum or ids in `TestBlood:60` and `TestPack:36/68/77`.

Note on `getString()`: on a dedicated server only vanilla's `en_us` is loaded (the mod's `assets/` lang files are not), so `Component.translatable(modKey).getString()` gives the **raw key** there, and English in single-player. In both cases the client's language is lost.

## Findings

| file:line | what is sent (field / message) | why it is English | suggested fix |
|---|---|---|---|
| `shared/species/TensuraEvolutionBridge.java:102` | `TensuraEvolution.targetName`, sent in `HubSnapshotPayload.tensuraProgress` | `((Component) getRaceName.invoke(target)).getString()` resolves the Tensura race name on the server. Fallback `:104` sends the raw registry id | Make `targetName` a `Component` (codec `ComponentSerialization.STREAM_CODEC`) and send the race-name Component as it is. The fallback becomes `Component.literal(id)` |
| `shared/species/TensuraEvolutionBridge.java:123` | `TensuraEvolution.RequirementLine.text`, same payload | `getRequirementComponent(...).getString()` resolves Tensura's requirement text on the server. Fallback `:125` sends the Java class simple name | Make `text` a `Component` and send it with `ComponentSerialization`. For the fallback, send a key (`TensuraEvolution.key("requirement_unread", simpleName)`) the way `:107/:113` already do |
| `parts/species/profile/SpeciesProfiles.java:247` | `ProfilePayload.facts[LINE]` (own profile) | `Lines.rootName(server, r).getString()`: for an NPC Original that is `Component.translatable(npc.translationKey()).getString()`, so English or the raw key | Send `"npc:" + id` the way `SpeciesHub.rootName` (`SpeciesHub.java:169-171`) does. The client words it (as `LinePageSupport.display`). Player roots stay names |
| `parts/species/profile/SpeciesProfiles.java:259` | `ProfilePayload.facts[LINE]` (another player's profile) | Same `Lines.rootName(...).getString()` | Same: `npc:<id>` token, or a shared helper with `SpeciesHub.rootName` |
| `parts/species/profile/SpeciesProfiles.java:244` (+ client `ProfilePage.java:70`) | `facts[LINE] = ["same_line"]` | A token the client never translates: `ProfilePage.value` translates only SPECIES/RANK/GENES/PRESENCE, so `LINE` is drawn as `Component.literal("same_line")`, and en_us has no key for it | Keep the token on the server and let the client translate LINE tokens (`value.line.same_line`). Strictly this is a client fix, but the token comes from here |
| `parts/species/pack/RankEffects.java:106-107` (sent from `SpeciesProfiles.java:153`) | `facts[BONUS]`, drawn literally by `ProfilePage.bonusCard` (`:237`) | Hard-coded `"+" + n + "% attack, +" + h + " max health"` | Send the two numbers (`List.of(attackPct, health)`). The client builds `Component.translatable("...profile.bonus_line", a, h)` |
| `parts/species/profile/SpeciesProfiles.java:148` | `facts[SPECIES]` for `NPC_CREATURE` | Sends the entity-type **path** (`villager`). The client falls back to `HubModel.pretty(v)`, which is English, for every type without a mod key | Send the full type id. The client uses `EntityType.byString(id).getDescription()` (vanilla key, translated) |
| `parts/species/npc/NpcMembers.java:92` | Ledger `NpcIndex.Entry.name`, sent as `HubSocial.Npc.name` (`SpeciesHub.java:233`), drawn literally (`PackWolves.java:131,199`, `BookPackPage.java:585`) | `mob.getType().getDescription().getString()` (and `getCustomName().getString()`) on the server | Store the type id (already stored as `type`) and a custom name only when the mob has one. The client words an unnamed member from `type`. For custom names, store the Component as JSON, or keep the String since a custom name is player text |
| `parts/species/npc/NpcCommands.java:44,124,132,139` | Chat replies `not_loaded`, `released`, `list_row`, `list_all_row` (arg `e.name()`) | Arg is the ledger name from `NpcMembers:92` (English type name) | Pass `Component.translatable(EntityType desc key)` when there is no custom name (same helper as above) |
| `parts/species/npc/NpcOrders.java:176-181` | Chat `npc.fell`, plus the offline notice stored in `PackIndex` | `m.getDisplayName().getString()` flattens the mob name on the server. The offline notice stores a `String` arg | Online: pass `m.getDisplayName()` (Component). Offline: store the type id (or the Component JSON) in the notice and rebuild the Component at login (`PackIndex.java:188`) |
| `parts/species/sireline/SireRecorder.java:191` | `SirelineIndex` child/sire names for **non-player** entities. Sent in `HubSnapshotPayload.Family.sired`, `.line` (`HubSocial.Kin.name`), `.people` (`SpeciesHub.java:64,66,73`), and in `/bloodline tree` | `e.getName().getString()` for a mob (`Villager`, or a raw key on a dedicated server) | Keep `name` only for players and custom names. For creatures, send the entity type (the index already keeps `entityType`) and let the client word it, or mark creature rows hidden the way ancestors are (`SpeciesHub.java:145-147`) |
| `parts/species/sireline/BloodlineCommand.java:84-85` | `/bloodline tree` reply lines | `Component.literal("- " + l.name() + " (" + entityType + ")")`: an English creature name (from `SireRecorder:191`) plus a raw type id | Build `Component.translatable(KEY + "tree.line", indent, nameComponent)`, where a creature's name is `EntityType.getDescription()` and a player's is a literal. Drop the raw id or put it in a hover |
| `parts/species/sireline/BloodlineCommand.java:78` | `tree.sired_by` arg | `index.nameOf(sire)` can hold an English creature/NPC name (`SireRecorder:191`, `NpcFeed:83`) or a UUID | Same helper: an NPC Original becomes `Component.translatable(npc.translationKey())` (`Lines.rootName` already does this), a creature becomes its type description |
| `parts/species/npc/NpcFeed.java:83` | Sire name recorded for Klaus-made hybrids (shown via `/bloodline tree`, and via `BloodSource`) | `e.getSource().getEntity().getName().getString()` | Do not store a name for an NPC Original (`NpcOriginal.KLAUS.uuid()` is enough). Readers already map NPC Originals to their lang key (`Lines.rootName`, `SpeciesHub.npcName`) |
| `parts/species/item/BloodDrops.java:40` | `BloodSource.name`, written to the item (`BloodStamp`, `BLOOD_SOURCE_NAME_COMPONENT`), shown in the tooltip (`SiresBloodItem.java:66-68`) and fed back as a sire name (`NpcFeed.java:78`) | `victim.getName().getString()` for an NPC Original vampire | Store no display name for an NPC Original (the id is in `BloodSource.id`). Build the tooltip arg from `NpcOriginal.byUuid(id).translationKey()` on the client |
| `parts/speciesrites/rite/ForcedRites.java:111` | `BloodSource.name` on the blood item, same as above | `npc.getName().getString()` | Same as `BloodDrops:40` |
| `parts/species/sireline/SiresBlood.java:85` | `BloodSource.name` for a non-player victim, stored on Sire's Blood (`SiresBloodItem.java:37`) and shown in its tooltip | `e.getName().getString()` for a mob | Store the entity type id for a mob. The tooltip arg becomes `EntityType.getDescription()` (client-side `appendHoverText`), with players and custom names kept as text |
| `parts/species/group/clan/Charters.java:134-145` | Charter cost message (`costWords` → chat) | `item.getDescription().getString()` per cost line, joined into one `Component.literal`. The tag fallback is a raw id | Build a `MutableComponent`: for each line `Component.translatable("...charter.cost_line", count, item.getDescription())`, joined with `", "`. The tag fallback becomes `Component.literal(tagId)` |
| `parts/speciestensura/RaceMapper.java:158-160` | Race-mapper chat messages `refused`, `ghoul`, `no_werewolves`, `werewolf`, `vampire` (arg `raceName`) | `Component.literal(path.replace('_',' '))`, an English-looking id (`blood fiend`) | Use Tensura's race name Component (registry lookup → `getName()`), or `Component.translatableWithFallback(tensuraRaceKey(raceId), prettyPath)` |
| `parts/species/pack/EclipseCommand.java:28` | `/... admin debug eclipse start\|stop` success reply | `Component.literal("The lunar eclipse starts and lasts until dawn." / "The lunar eclipse ends.")` | `Component.translatable("supernaturalbloodlines.eclipse.cmd.started" / ".stopped")` (not on the may-stay-English list) |
| `parts/species/pack/EclipseCommand.java:31` | Same command, failure reply | `Component.literal("An eclipse is already running." / "No eclipse is running.")` | `Component.translatable("supernaturalbloodlines.eclipse.cmd.already" / ".none")` |
| `parts/species/pack/PackCommand.java:634` | `/pack info` line `info.rank` | Arg `w.rank().name()`: the raw enum constant (`ALPHA`, `TRUE_ALPHA`) | `Component.translatable("supernaturalbloodlines.hub.profile.value.rank." + rank.name().toLowerCase(ROOT))` (the profile page already has these keys) |
| `parts/artifacts/ward/WardCommand.java:78` | `/ward info` line `ward.info_line` | Arg `ward.kind().name().toLowerCase()`: a raw token shown to any player | `Component.translatable("supernaturalbloodlines.ward.kind." + kind)` |
| `parts/bosses/command/BossCommand.java:109` | `/... boss` reply `boss.cmd.beast_phase` (op) | Arg `e.phase.name().toLowerCase()`: a raw token | `Component.translatable("supernaturalbloodlines.boss.beast.phase." + phase)` |
| `shared/admin/AdminSettings.java:109` | `AdminSnapshotPayload.Outcome.detail` (status `SAVE_FAILED`), drawn by `AdminPage.java:115` | `e.getMessage()` of the save exception: Java/NightConfig English | Keep the key-based refusal (`...admin.refused.save_failed`, no detail) and log the exception. If the detail is wanted, send it as an untranslated literal next to a translated label |
| `SupernaturalBloodlines.java:74` | Title of the built-in data pack (pack list / `/datapack list`) | `Component.literal("Supernatural Bloodlines: Vampirism blood values")` | `Component.translatable("pack.supernaturalbloodlines.vampirism_blood.title")` |
| `compat/burnt/BurntPacks.java:31` | Title of the built-in Burnt data pack | `Component.literal("Supernatural Bloodlines: wolfsbane burns in Burnt")` | `Component.translatable("pack.supernaturalbloodlines.burnt.title")` |
| `parts/supernatural/witch/Incantations.java:20-21` | Action-bar incantation (self and nearby players) | `spell.incantation()`, the spell words | keep: in-world spell words (invented language), the same in every locale. The `name + ": "` join is fine (player name) |
| `parts/supernatural/skill/SkillService.java:31` | Chat `skill.bought` arg | Was the data-JSON English `name` | **Already fixed in the working tree (uncommitted):** now `DataText.of("skill", id, "name", fallback)`. Verify it is committed |
| `parts/supernatural/task/TaskTracker.java:179` | Chat `quest.done` arg | Was the data-JSON English `name` | **Already fixed in the working tree (uncommitted):** now `DataText.of("quest", id, "name", fallback)`. Verify it is committed |

**Row count: 30** (28 to fix, 1 keep, plus 2 already fixed in the working tree. `TensuraEvolutionBridge` has two rows.)

## Checked and fine

These payloads and records carry only ids, keys, tokens, player names or numbers. Each was verified by reading the codec and the producer.

- `HubSnapshotPayload`
  - `Family.sire` and `ancestors`: player names. A creature or NPC is sent as `""`/hidden, or as an `npc:<id>` token (`SpeciesHub.npcName`, `ancestors`).
  - `Origin.root` and `freedFrom`: an `npc:<id>` token or a player name (`SpeciesHub.java:169-171`).
  - `HubSocial.Member.rank`: tokens (`alpha:3`, `coalpha`, `beta`, `packmate`, `emissary`, `ally`, `coalpha_challenger`), translated on the client.
  - `WorldNowHook.Flags.bossName`: an id the client wraps in `boss.name.<id>`.
  - `Npc.source` and `order`: tokens.
  - Exceptions: `sired` and `line` for creatures, and `npcs[].name` (listed above).
- `GroupViewPayload` / `GroupView.Row.rank`: tokens (`member`, `leader`, `elder`, `day_walker`, `potential`), translated by `GroupLabels.memberRank`. `leaderName`, `Row.name`: player names.
- `ClanViewPayload`: `Charter.holderName` and `Contest.challengerName` are player names. The rest are bytes and numbers.
- `CovenViewPayload`: `anchorName`, `circleNames` and `Vote.subjectName` are player names (`CovenViews.name`, a UUID prefix when unknown). The kind and ballot are enums.
- `BrotherhoodViewPayload`: numbers and flags.
- `HubRequestsPayload` / `HubRequests.Request`: `fromName` is a player name, `token` is an answer token or a compulsion id.
- `WardViewPayload` / `WardHub`: ids, dimension ids, coordinates, player names.
- `ProfilePayload.facts`
  - NAME, SIRE, ANCHOR, PACK (leader name plus `GroupType.id()`): names and ids.
  - SPECIES (enum name), RANK, GENES, PRESENCE: tokens, translated client-side.
  - LEVEL and PACK_DAYS: numbers.
  - Exceptions: LINE, BONUS, and the creature SPECIES (listed above).
- `AdminSnapshotPayload`: `AdminRows.Row` holds ids, kinds, values and choice ids. `Outcome.key` is a lang key. `Outcome.detail` for `INVALID` is the offending user line (`SettingRules.java:99`), user text, fine. Exception: `SAVE_FAILED` (listed above).
- `HubCommandReplyPayload.lines`: already `Component`s via `ComponentSerialization`. They are only as good as the command output (see the EclipseCommand rows).
- `TaskListPayload` / `RealTask.title`: a `Component` taken from Vampirism's `Task.getTitle()`, unflattened.
- `SkillTablePayload` / `LadderTablePayload`: raw data JSON. Names reach the client only as the `DataText` fallback (`BookQuestsPage.java:79`, `HubScreen.java:1090`). `HubSkills.java:71/77` and `HubModel.java:91/129` still use `spec.name()`/`q.name()` directly, but that is a client-side issue (for the client audit).
- `WheelCataloguePayload` / `WheelEntry`: `name`, `modeName`, `modeNames` are `Component`. `WheelCatalogue.coverNote` uses `translatableWithFallback` with keys.
- `FormStatePayload` (`FormNet.payloadFor`): `family` id, `route` tokens (`rite:<id>`, `skill:<id>`, `possession`, `evolution:<ids>`, `none`), `slow` rite id, `reason` enum name. `FormService.forceTrue(p, "carved body lost")` is only logged (`FormService.java:83`).
- `MimicStatePayload` / `MimicNet.AssumeRequest`: form keys and a reason token. `MimicryModel.Row.label` is built **on the client** (`GalleryParts.java:2010`), so it is not a server leak. It does add the English word `"baby"` and profession paths (`MimicryModel.java:41-44`); that is for the client audit.
- `DealOfferPayload` / `DealChoicePayload`: entity id, days, Original ids.
- `BossBarInfoPayload`, `BossHitPayload`, `MoonWarningPayload`, `MobBloodPayload`, `DownedPayload`, `AshHintPayload`, `HallucinationPayload`, `RestartSealedPayload`, `TrialWarn/ConfirmPayload`, `SpiritContractsSync.Payload`, `TweakSync.Payload`, `SpeciesTensuraSync.Payload` (layer ids), `CopiedView` (kind/trait ids), `FormView`, `HiddenPieces`, `SlotChoice`, `AppearanceNet.*` (client→server or ids): numbers, enums, ids.
- `BossBars.java:64` boss bar: `boss.getDisplayName()` Component. `AlphaTrialBoss.java:157,165`: translatable. `NpcMembers.java:64` custom name: translatable.
- `LadderService.java:39-45` and `LoadoutService.java:69-71`: translatable with Component args.
- `Lines.java:239` `rootName` for a player root: `Component.literal(profileName)`, a player name (keep). The NPC branch is translatable.
- `PackCommand.java:268, 652`, `SireCall.java:145`, `GroupCommand.java:165`, `ProfileLink.java:23`, `BeastDirector.java:492`, `NpcCommands.java:140`: player names.
- `RiteUnlockCommand.java:53`: rite ids typed back into the same op command (keep). `RiteUnlocks.java:208` already joins name Components.
- `WolfsbaneRules.java:112`: compares the anvil text with `getHoverName().getString()`. This is fine: the vanilla client sends an empty name when the field still equals its localized hover name, so a non-English client does not cause a rename.
- `SpeciesHub.java:170`: `Lines.rootName(...).getString()` only runs for player roots (NPC roots become `npc:<id>` first).
- `AdminCommands.Row.reason`: a static table compiled into both sides and read on the client (`AdminPage.java:609-618`). Not sent by the server; for the client audit.
