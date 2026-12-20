# Guide: accordion groups, list filters and a Bestiary of every mod (design and plan)

Date: 2026-12-20. Branch `feature/guide-bestiary-all`. The owner approved all three parts.

## 1. Accordion groups

- A grouped section (Factions, Bestiary, Lore; any section whose entries carry a group) draws each group as a header row:
  `Vampirism   0/16 ▸` closed, `▾` open. The counter is found / total of the group's entries, the same rule as the section counters.
- Open groups are stored per player in the hub client config (`guide_open_groups`, a list of `section/group` keys). Nothing is
  stored at first, so every group starts closed; a group the player opens stays open across sessions.
- A header is a normal target: the mouse or Enter/Space toggles it. Narration: "Vampirism, 0 of 16, collapsed" (lang keys
  `guide.group.narrate.open` / `.closed`).
- `Frame.shows` keys keep the location, the filters and the page, never the open groups: a new section or filter starts at the
  top, a toggle leaves the scroll where it is.
- Pure helper `GuideFolds` (toggle / open / key) with unit tests. All three themes and the plain Guide use the same rows
  (`GuideCodex.Row` gains a fold state; the Bestiary grid draws the same header row over its tiles).

## 2. Filters (Bestiary and Lore)

- Copy the Appearance gallery pattern: a header chip row reserved at the top of the list region (`GalleryParts.textTabs`),
  and a bottom bar reserved at its foot with the count ("12 of 812") and Previous / Next page buttons.
- Chips: Found / Unknown / All; Mod: a chip that opens a wrapped row of mod chips listing only mods with entries in this section;
  Bosses / Creatures / Both (Bestiary only); Sort: By mod (grouped, with the accordion) / A–Z (one flat list).
- Filters change only the visible list. The landing page, section cards and progress bars keep counting every entry.
- Pure helper `GuideFilter` (state, keep, sort, page slice) with unit tests. State is per session (not saved).
- Paging: the rows (group headers plus entries of open groups, or the flat list) are cut into pages of
  `GuideFilter.PAGE` rows; the page resets when a filter changes.

## 3. A Bestiary of every installed mod

- Catalogue (`BestiaryCatalog`, registry side; pure rule in `Bestiary.includes`): every registered entity type that is living
  (`DefaultAttributes.hasSupplier`, which every `LivingEntity` type must have), summonable (`EntityType.canSummon`, which drops
  the player and internal types) and not in a short skip list (`minecraft:armor_stand`, `shortcut:` comment). Projectiles,
  boats, minecarts, items, displays, markers and part entities are not living, so they never pass.
- A type that is a member of a curated entry is never added again (a curated entry whose part or mod is off stays absent, D5).
- Boss: `c:bosses` (`Tags.EntityTypes.BOSSES`) or one of our bosses. Cached; the cache is dropped on `TagsUpdatedEvent`.
- Grouping: by mod namespace (ours first, then by namespace); inside a mod, bosses first, curated order, then the rest by id.
- Non-curated entries: name from the type's own translation key (its mod's lang file gives pt_br), the live model through
  `BestiaryModels`, health / attack / armor from default attributes, a "kind" line (boss or its MobCategory), no drops, no lore.
  "Where" is omitted: biome spawn settings are not synced to the client, so it is not cheap. The Unknown hint is generic
  (`bestiary.auto.hint` with the mod's name).
- Tiers as ours: Unknown (silhouette and hint), Seen (`met:` within 16 blocks: name, model, kind), Defeated (`slain:`: stats).
- Discovery without Vampirism: `BestiaryTracker` runs every 40 ticks, queries entities within 16 blocks and looks each type up
  in a hash set of watched types (built once, rebuilt on tag reload or part change); it never loops over all types.

### Storage

- New player attachment `supernaturalbloodlines:bestiary`: a sorted list of `met:<type>` and `slain:<type>` ids (a set of type
  ids, two tiers). Persistent, kept on death, synced to its owner only, sync cap 4096 ids (about 1,500 types × 2 tiers with room).
  Stable across mod changes (ids, not registry indexes). Membership checks: binary search on the server, a cached `HashSet` on
  the client.
- `faction_guide` keeps faction, level, item and lore ids, plus `met:` of the creatures a faction chapter unlocks on
  (`FactionGuide.WATCHED_CREATURES`), so the faction guides work as before.
- Login migration (`BestiarySaved.split`, unit tested): `slain:*` and `met:*` move from `faction_guide` into `bestiary`; `met:`
  of faction-watched creatures is copied and stays.
- The client now receives a new synced attachment and a smaller `faction_guide`: bump `LadderNet.PROTOCOL` 36 → 37 and note it
  in the CHANGELOG.

## Plan

1. Commit this design.
2. Storage: `BestiarySaved`, migration, tracker, credit, backfill, worst-case count; tests (unit + GameTests).
3. Catalogue: `Bestiary.includes`, auto entries, `BestiaryCatalog`, Guide sections grouped by mod, entry head (kind, armor),
   generic hint; lang en_us / pt_br, glossary.
4. Accordion: `GuideFolds`, config, header rows in all themes; tests.
5. Filters: `GuideFilter`, header chips, bottom bar, paging; tests.
6. Protocol bump, CHANGELOG, GameTests (three sets), shots in en_us and pt_br for the three themes.
