# Compat: Xaero's maps (all) and Jade (all): what leaks, what is covered

The owner's question: *do we have compatibility with the Xaero maps (all) and Jade mods?* Read from the jars of the OFA Holy Packs (Client) on 2026-12-08 (javap and zip listings only; nothing extracted in a repo). Plan: `docs/superpowers/plans/2026-12-08-xaero-all-maps-jade.md`. Rules R860 to R862. The base rule and the first wave: `docs/compat/hidden-state.md` (R640 to R645). Lead's picks are marked.

**Not verified in a client.** The decisions are unit tested (`TrackerPruneTest`, `PingMapRuleTest`, `CompatSecrecyScanTest`) and the hooks compile; the map markers, the renamed waypoint and the tooltips have not been seen. Xaero is All Rights Reserved: every hook is a method or field name read through reflection, no code copied.

## The answer

| Mod (version) | Licence | Draws or does | Verdict |
|---|---|---|---|
| Xaero's Minimap 26.6.0 | ARR | radar (heads and icons of players, mobs), waypoints, its own tracked-player list | **Fixed** earlier (R641): radar pruned each tick. **Fixed here (R860):** the tracked-player list is pruned by the same rule. |
| Xaero's World Map 1.47.0 | ARR | with the Minimap: draws the Minimap's own radar renderer from the same lists (`RadarRendererWrapperHelper`), so R641 covers it. Alone: draws no entity, only the tracked-player list a party or team mod syncs from the server (OPAC is in the pack) | **Covered** with the Minimap (R641). **Fixed here (R860)** with or without the Minimap: its tracked-player list is pruned (a radar-pruned party member would otherwise come back as a head from this list). |
| XaeroPlus 2.37.2 | MIT | its radar mixin only changes how a radar entry is drawn (always icon, always name) on entries we already removed; modules: breadcrumbs, pearls (a waypoint "Pearl", no owner), portals, highways, spawn chunks, beacons, drawing, old chunks, render distance: the viewer's own data or terrain | **Covered, no leak.** Nothing to hook. |
| Xaero's Waystones Compatibility 2.1.0 (`w2w2`) | ARR | a Minimap waypoint when the viewer activates a waystone (payload to that player) | **No leak** (the viewer's own). |
| Compass to Map 0.1.3 | ARR | a permanent waypoint for a structure or biome the viewer's own Explorer's or Nature's Compass found, sent to that player only. Our Hale house is a plain world structure (`#supernaturalbloodlines:hale_house`) a compass may find: its boss is public (boss bar) | **No leak.** |
| Ping to Map 1.1.2 | ARR | a temporary Minimap waypoint (initials `P`, purple) for every Ping Wheel ping, **named after the author** from the packet and the tab list | **Leak, fixed here (R861):** a waypoint named after a hidden author is renamed "Ping" on the tick it appears. |
| Jade 15.10.6 | n/a | tooltips for blocks and entities | **Covered** (`docs/compat/jade-jei.md`, R642): blood line, cocoon line, no tooltip for a hidden player. |
| Jade Addons 6.1.2 | ARR | providers for Create, ComputerCraft, EnderIO, Lootr, Oritech blocks; none for our entities or players | **Covered, no leak**; the one ray-trace callback (R642) runs before every provider and add-on anyway. |
| Mekanism Jade Upgrade 1.5 | MIT | Mekanism lines only | **No leak.** |

## Why each fix

- **R860 tracked-player list.** `ClientSyncedTrackedPlayerManager` (Minimap: `XaeroMinimapSession.getMinimapProcessor().getSyncedTrackedPlayerManager()`; World Map: `WorldMapSession.getMapProcessor().getClientSyncedTrackedPlayerManager()`) keeps a private map `trackedPlayers` by id. Each client tick, after Xaero's update, `XaeroRadarCompat` removes the ids whose client entity is drawn as a creature, invisible or cloaked (`SeenClient.onRadar`). Gated by `isLoaded("xaerominimap")` and `isLoaded("xaeroworldmap")` apart, one failure flag per target (radar, Minimap list, World Map list). The viewer's own entry is never removed.
- **R861 ping waypoint.** `PingToMapCompat` walks `BuiltInHudModules.MINIMAP.getCurrentSession().getWorldManager().getCurrentWorld().getCurrentWaypointSet().getWaypoints()` and renames a waypoint that is temporary, has initials `P` and a name equal to a hidden player's game-profile name (`PingMapRule.anonymise`). A saved waypoint of the viewer, or another add-on's temporary one, is never touched. The waypoint is created in the task queue at the start of a tick and this runs at the end of that tick, before the next frame.
- **R862 Jade: no new provider (lead's pick).** What of ours Jade could show and the reason it is left out: the **Mountain Ash line** (its block entity keeps the placer's id and an Emissary flag: both are secrets; Jade's own providers read neither), the **ritual chalk** and its rite (a ritual in progress is the caster's business), the **Phoenix mark and soul** (the hunter's secret), the **Mountain Ash Jar's uses** (an item: Jade does not show held items; the jar already has its own bar), **herb crops** (wolfsbane is a `CropBlock`: Jade's own crop line shows its growth), the **bosses and NPCs** (their names are public: boss bar). `CompatSecrecyScanTest` now fails if a Jade file names a line, a chalk, the Phoenix pieces or an owner.

## Known leaks left

- A **tracked party member out of the client's range** (no entity here) is drawn by Xaero from the list the server syncs: we cannot tell his form. A party shares that on purpose; a pack that wants a cloaked or shifted member off the party map must turn off the party tracker (OPAC "share location" or Xaero's tracked players) for them.
- A **ping from a player the client does not track** keeps the tab-list name on the waypoint (as it does on the ping, R643).
- Chat Heads, SkinRestorer, Essential (R644): unchanged.
- Xaero internals change: one warning per target and the old behaviour; nothing breaks.
- Not seen in a client: the radar, the tracked-player heads, the renamed waypoint, the tooltips.

## Optional extras not done (lead's pick)

No automatic waypoints from our features. The only places we could mark are secret ones (the cocoon is the owner's, a ring's owner, the Phoenix mark) or already visible (the death waypoint is Xaero's own and shows the viewer their own death, so it leaks nothing). Adding a Xaero API dependency for markers would buy nothing the player cannot place by hand.

## Tests

`TrackerPruneTest` (the map is found by field name up the class chain; removal keeps the rest in order; a frozen map is a failure and not a leak; the manager is reached through Xaero's method names; a missing link is no error, a renamed method is), `PingMapRuleTest` (only a temporary `P` waypoint named after a hidden author; saved waypoints and other add-ons untouched; null safe), `CompatSecrecyScanTest` (both adapters prune the tracked lists and the ping waypoint through the shared answer, ask `SeenClient`, gate each mod; no Jade file reads a line, a chalk, a Phoenix piece or an owner). Matrix: no new GameTest and no new set (Xaero, Ping to Map and Jade Addons are not on the test runtime); the Jade sets (`jade+jei`, `all-noJade-noJei`) are unchanged because no Jade code changed.
