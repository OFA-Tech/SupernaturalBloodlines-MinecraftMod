# Prestige quests and tracked evolution: audit (2026-12-20)

Read with `javap` and by unpacking the jars from the owner's pack (`OFA - Holy Packs (Client)\mods`):
`SlimeThroneExtras-neoforge-2.1.5.jar` (mod id `stextras`) and `tensura-neoforge-2.0.1.5.jar`. Nothing was run in game for this audit.

## 1. Slime Throne Extras (stextras) quests

### Data
- Quests are JSON under `data/stextras/st_quests/<category>/<rarity>/<id>.json`. The jar ships 1,182 files:
  daily 229, weekly 47, repeatable 18, required 688 (folders `0` to `20`, one per prestige level),
  race_prestige 20 and elemental_souls 180.
- A quest's id is flattened from its path: `daily/expert/kill_carrion_boss.json` is `stextras:daily_expert_kill_carrion_boss` (seen in the GameTest log).
- One quest, for example `daily/novice/kill_slime.json`: `{"name": "Kill Slime", "creator": "kill", "type": "tensura:slime", "amount": 8, "rewards": {"re": 11}}`.
- **The quest name is a plain English string in the data.** There is no language key for a quest name or description.
  The jar's `en_us.json` has 259 keys and no `pt_br.json`. The quest-related keys are the menu titles:
  `stextras.prestige_menu` ("Prestige Menu"), `stextras.prestige_menu.quest_category_1` to `_4`
  (Daily, Weekly, Repeatable and Required Quests), and `_5` ("Race Prestige Info", which starts with a stray colour-code letter `d`).
  `STPrestigeQuestFormatter` builds the descriptions in code as English strings.
- Classes: `quest.definition.QuestDefinition` (public fields `id`, `name`, `creator` (`QuestObjectiveType`, 26 kinds),
  `amount`, `rewards` (`QuestRewardSet`: items, skills, re, xp, elementalMastery, commands), `category` (`QuestCategory`),
  `rarity` (`QuestRarity`: NOVICE to MASTER), `prestige`, `cooldownSeconds`, `race` and more).
  `QuestCategory` is DAILY, WEEKLY, REQUIRED, REPEATABLE, RACE_PRESTIGE and ELEMENTAL_SOULS.
- `quest.registry.QuestRegistry.INSTANCE` holds the definitions: `byId`/`byCategory` on the server and
  `byIdClient`/`byCategoryClient` on the client (`SyncQuestDefinitionsPacket` fills the client copy).

### Per-player state
- `storage.quest.STExtrasQuestStorage`: per category, the active set, the completed set and a progress map, plus cooldowns and reroll salts.
  Players carry it through the mixin interfaces `ISTExtrasQuests.stextras$getQuests()` (server) and
  `ClientSTExtrasQuests.stextras$clientQuests()` (client).
- `storage.STExtarsStorage$Quests` (sic) is the static facade. Server: `active(player, category)`, `completed(...)`.
  **Client: `activeClient(QuestCategory)`, `completedClient(QuestCategory)`, `progressClient(ResourceLocation)` and
  `cooldownRemainingClient(ResourceLocation)`.**
- **Sync: stextras sends the state to the owning client itself** (`net.STExtrasQuestSync`, an NBT payload of the whole storage
  or of one category). `HandlePrestigeListeners` (progress), the assignment services and `ServerPlayerMixin` call it, and
  `handler.ServerHooks.syncAllToClient` runs at login. The exact timing of each call was not traced.
  A client mod can read the player's prestige quests without any packet of its own.
- `net.C2S.OpenPrestigeScreenPacket` (no fields) is what stextras' own screen sends when it opens. The server then runs
  `PlayerQuestAssignmentService.ensurePlayerMatchesSchedule`, `RepeatableQuestService.ensureRepeatablesApplied`,
  sends the whole storage (`STExtrasQuestSync.sendWithRaceIds`) and the boss-kill count, and clears the dirty flag.
  It does not open a screen: the client opens `client.screen.STPrestigeScreens` itself (public no-argument constructor,
  a Tensura `SimpleScreen`; it is also added to Tensura's main screen by `ScreenHelperMixin`).

### Claiming and rewards
- **There is no claim step.** `handler.HandlePrestigeListeners` counts progress from game events and, when a quest reaches
  its amount, marks it completed and calls `quest.reward.QuestRewardService.grant` on the spot (the only other caller is
  `QuestCommands`). No client-to-server packet accepts or claims a quest. The C2S packets are open screen, skill lock/unlock,
  elemental souls and configured key commands.
- Daily and weekly quests are assigned by schedule (`QuestScheduleService`), repeatables by `RepeatableQuestService`,
  required quests per prestige level by `RequiredQuestSelector`. Rerolls are commands and FTB Quests rewards only.

## 2. Tracked evolution (Tensura)

- **Source:** `io.github.manasmods.tensura.storage.player.ITensuraPlayer#getTrackedEvolution()` returns a
  `ManasRace` (null when nothing is tracked). The player data comes from
  `io.github.manasmods.tensura.storage.TensuraStorages.getPlayerDataFrom(LivingEntity)`.
- Stored in `TensuraPlayerStorage` (a ManasCore `Storage`, field `trackedEvolution`, written in `save`/`load`).
- **Set:** Tensura's `EvolutionScreen` sends `RequestEvolutionPacket.getSetTrackedEvolutionPacket(raceId)` (action
  `SET_TRACKED_RACE`) and also sets it on its client copy. The server handler stores it and calls `markDirty()`.
- **Synced to the client:** yes. `EvolutionScreen` reads `getTrackedEvolution()` from the client's own player data
  (`TensuraStorages.getPlayerDataFrom(minecraft.player)`), so ManasCore's storage sync carries it.
  Our hub reads it on the server, where the evolution rows are built, so no new sync is needed.
- `EvolutionScreen` has a public no-argument constructor, so a client can open it with `Minecraft.setScreen(new EvolutionScreen())`.
- stextras has no evolution tracking of its own. Its "track your race prestige progress" hover is the Race Prestige tab of its own screen.

## 3. What our hub shows today (main at ad91c9524)

- The Quests page is `BookQuestsPage` in the Grimoire and `StageQuestsPage` in the Blood Moon and Tensura themes
  (`QuestsPage` is the shared fallback no theme uses). `QuestFilter` holds the tabs: All, SB, VMP, WW, ENC and TEN.
- Under All and TEN, `TensuraRows` lists **every** evolution target: each of `getNextEvolutions`, plus the awakening and
  harvest festival targets, with their requirement lines and progress. The rows are built on the server by
  `shared.species.TensuraEvolutionBridge.of(player)` (reflection, empty without Tensura) and sent in `HubSnapshotPayload.tensuraProgress`,
  capped at 8 targets by `TensuraEvolution.cap`.
- No stextras data reaches the hub. The hub has no prestige section.
- `LadderNet.PROTOCOL` is "34"; `SnapshotIdsWireTest` pins the snapshot's bytes and that number together.
