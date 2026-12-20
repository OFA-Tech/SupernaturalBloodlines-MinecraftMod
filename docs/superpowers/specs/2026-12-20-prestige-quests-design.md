# Prestige quests and tracked evolution in the hub: design (2026-12-20)

Owner request: "WE MUST ADD the prestige quests from the tensura addon to our hub as well, and on the evolution quests we should only show the tracked one, not all of them."
Facts: `docs/compat/prestige-quests-audit.md`.

## What changes

1. **Prestige section.** The Quests page of every theme gets a "Prestige quests" section under the All and TEN tabs, after the Tensura evolution rows.
   It lists the player's active and completed stextras quests by category (Daily, Weekly, Repeatable, Required), one row per quest:
   the name, `progress/amount` and a bar, green when done. A link under it opens stextras' own Prestige screen.
2. **Tracked evolution only.** `TensuraEvolutionBridge.of` returns only the row of the evolution the player tracks in Tensura.
   With nothing tracked it returns one "no evolution tracked" row, which the client draws as a line plus a link that opens Tensura's evolution screen;
   a race with nothing to evolve into gets no row. When the tracked evolution cannot be read (or may be a target that could not be read), the old list of every target is returned.

## Decisions

| # | Decision | Reason |
|---|----------|--------|
| D1 | Prestige data is read **on the client** from stextras' own client state (`STExtarsStorage$Quests.activeClient/completedClient/progressClient`, `QuestRegistry.INSTANCE.byIdClient`) by reflection. No new payload. | stextras already syncs the player's quests to the owning client (audit 1). A server copy would duplicate its sync and its rules. |
| D2 | The hub protocol goes from 34 to 35, though no codec changes. | The evolution list now means "the tracked one", and a new key (`...tensura.untracked`) travels in it. An older client would show the raw key; the bump keeps a mixed pair apart. |
| D3 | When the Quests page shows the prestige section it sends stextras' own `OpenPrestigeScreenPacket` at most once every 10 seconds. The section is drawn only when the server has that packet's channel (a server without stextras sends no quests). If the packet itself cannot be found, the list is still read and shown as last synced, and nothing is sent. | That is exactly what stextras' screen does on open: its server code assigns the day's quests and resends the state. We add no logic of our own. |
| D4 | No claim button for prestige quests. | stextras has no claim step: it grants rewards itself when a quest completes (audit 1). The hub is read-only; the link to stextras' screen covers rerolls and race prestige. |
| D5 | Quest names: `Component.translatableWithFallback("stextras.quest.<id path>", name)`, e.g. `stextras.quest.daily_expert_kill_carrion_boss` (ids are flat). | stextras has no keys for quest names, only English in its data; project rule: addon text is translated only when the addon ships a translation. The fallback shows its own name; a resource pack that adds the key gets the player's language. Category headers use our own `supernaturalbloodlines.hub.quests.prestige.daily|weekly|repeatable|required` keys (stextras ships them in English only). |
| D6 | Race prestige and elemental souls are not listed. | Race prestige has its own tab in stextras' screen and its category key carries a stray colour letter; elemental souls is a separate screen. The link opens stextras' screen for both. |
| D7 | Section shown under All and TEN only. | stextras is a Tensura addon; the TEN tab already holds the Tensura rows. No new tab, so the filter row and its tests stay as they are. |
| D8 | Tracked evolution read on the server, in the bridge (`TensuraStorages.getPlayerDataFrom(p).getTrackedEvolution()`), by reflection like the rest of the bridge. A tracked race that is not among the current targets counts as nothing tracked, unless some target could not be read (it may be that one: every row is listed). A race with no target at all gets no row. | The rows are built there already. A stale track (left after an evolution) would show a row for a road the player cannot take. |
| D9 | The "open evolution screen" and "open prestige screen" links create Tensura's `EvolutionScreen` and stextras' `STPrestigeScreens` by reflection; the link is not drawn when the class cannot be made. | Both have public no-argument constructors. Without the mod, or after a rename, nothing crashes. |
| D10 | Without stextras the hub is unchanged: the section is not drawn and no packet is sent. Without Tensura the bridge returns an empty list as today. | Optional-mod rule. |
| D11 | Counts use `NumberText.grouped`. | Project rule for numbers. |

## Keys (en_us and pt_br)

`supernaturalbloodlines.hub.quests.prestige` (section head), `.prestige_none` (stextras loaded, nothing synced yet), `.prestige_open` (link),
`.prestige_count` (`%s/%s`), `.prestige.daily|weekly|repeatable|required` (category heads), `supernaturalbloodlines.hub.quests.tensura.untracked`, `supernaturalbloodlines.hub.quests.tensura_open`.

## Tests

- Unit: `TensuraEvolution.trackedOnly` (unreadable keeps all; nothing tracked, or a track not among the targets, gives the untracked row, unless some target was unread and the track is not among the read ones (all rows); no target at all gives no row; a tracked target gives only that row).
  `PrestigeQuests.assemble` (category order, completed after active, done when completed or at the amount, unknown ids skipped). The reader returns nothing without stextras; the 10-second refresh window (`PrestigeQuests.due`).
- GameTest (Tensura): the Lizardman test now covers nothing tracked (one untracked row) and a tracked next evolution (that row alone, Tensura's own progress).
- GameTest (stextras, registered only when it is loaded): every stextras member the reader uses resolves, the refresh packet type is found, stextras' registry holds daily quests, and the client copies read empty on a server.
- `SnapshotIdsWireTest`: golden protocol 35.
