# Xaero (all) and Jade audit: spec and plan

**Goal:** the owner asked whether the Holy Packs' Xaero mods (Minimap 26.6.0, World Map 1.47.0, XaeroPlus 2.37.2, Waystones Compatibility 2.1.0, Compass to Map 0.1.3, Ping to Map 1.1.2) and Jade mods (Jade 15.10.6, Jade Addons 6.1.2, Mekanism Jade Upgrade 1.5) leak a player our mod hides, and whether we cover them. Answer table: `docs/compat/maps-and-jade.md`. Rules R860 to R862. Lead's picks are marked.

**Constraints:** Xaero (Minimap, World Map, Waystones Compatibility, Compass to Map, Ping to Map) is All Rights Reserved: reflection by name, no code copied, no jar extracted in a repo (jars read with javap and zip listings from the owner's mods folder). XaeroPlus is MIT, still reached only by reading. Everything optional and behind `isLoaded`.

## Findings (read from the jars, 2026-12-08)

1. **World Map with the Minimap:** it draws the Minimap's own radar renderer (`RadarRendererWrapperHelper` wraps the Minimap's `RadarRenderer`, whose provider reads `RadarState.getRadarLists()`), so the R641 prune already covers it.
2. **World Map alone (or with a party mod):** it draws no entities; its only player marker is the *tracked player* list the server syncs (`ClientSyncedTrackedPlayerManager.trackedPlayers`, fed by Open Parties and Claims, FTB Teams or Argonauts: the pack has OPAC). A radar-pruned party member is no longer "rendered on radar", so this list would draw them back as a head at their exact spot. **Leak (fixed here).** The Minimap has the same list class for its own tracker.
3. **XaeroPlus:** its radar mixin only changes how a radar entry is drawn (always icon, always name), on entries we already pruned; its other modules (breadcrumbs, pearls, portals, highways, spawn chunks, beacons, drawing, old chunks) draw the viewer's own data or terrain. Pearls make a waypoint named "Pearl" with no owner. No leak.
4. **Ping to Map:** a Ping Wheel ping makes a temporary Minimap waypoint named after the *author* (tab list name, else the tracked player's name), initials `P`, purple. R643 clears the label of the in-world ping but not this waypoint. **Leak (fixed here):** a hidden author's name is replaced by "Ping" on the waypoint (each client tick, before the next frame).
5. **Waystones Compatibility, Compass to Map:** a waypoint for a waystone or a structure/biome the viewer's own compass found, sent to that viewer only. No leak.
6. **Jade:** coverage re-read. Our only block entity is the Mountain Ash line (keeps `owner` and `emissary`): Jade's built-in providers read neither. Our entities are the named bosses (their names are public: boss bar). Crops are `CropBlock`s that Jade's own crop line covers. Players: `HideHiddenPlayers`. Mekanism Jade Upgrade only adds Mekanism lines. **Lead's pick: no new Jade provider** (the line's owner and Emissary flag, chalk rites, the Phoenix mark and soul are exactly what must not be shown; the jar's uses are an item, which Jade does not show).

## Tasks

- [ ] **T1 `TrackerPrune` (pure) + test.** `static int prune(Map<?,?> tracked, Predicate<UUID> hide)`; `static Map<?,?> trackedPlayers(Object manager)` (field `trackedPlayers` up the class chain); `XaeroReach.follow(Object start, String... methods)`. Test first, watch it fail.
- [ ] **T2 `PingMapRule` (pure) + test.** `static boolean anonymise(String initials, boolean temporary, String name, Set<String> hiddenNames)`, `ANON_NAME = "Ping"`.
- [ ] **T3 adapters.** `XaeroRadarCompat` also prunes the Minimap and World Map tracked-player lists (the viewer keeps their own; a player the client has no entity for stays, a known limit); new `compat/xaero/PingToMapCompat`.
- [ ] **T4 scan test.** `CompatSecrecyScanTest`: the Xaero adapters call `TrackerPrune` and `PingMapRule`, ask `SeenClient`, and no Jade code names the Mountain Ash line's state.
- [ ] **T5 docs, rules R860 to R862, CHANGELOG, matrix.**

## Review focus

- A map entry for a player the client has no entity for (out of range): kept, documented.
- The viewer's own marker is never removed.
- Xaero internals change: one warning, nothing else breaks (separate failure flags per target).
- A user waypoint named like a hidden player is not renamed (only temporary, initials `P`).
