# Olaf's Relatively Placed Blocks compat (design note)

Optional. Without the mod nothing changes; with it, up to four small blocks share one block space, and a few of our blocks are kept out of that.

## The mod

- Official mod: Fabric/Forge only. We build and test against the **unofficial NeoForge port 1.0.3** (`olafsrelativeblocks-1.0.3-neoforge+mc1.21.1`, mod id `relativeblocks`, CurseForge project 1691165, file 8870706, NeoForge 21.1.249 or newer). Modrinth has no NeoForge build; its newest versions (2.0.2) are Fabric.
- It adds one block, `relativeblocks:block_cluster`, with a block entity (`BlockClusterBlockEntity`, up to four cells of saved `BlockState`s). The cluster forwards shape, random ticks, signal, `canSurvive`, `animateTick`, use and break to its members.
- **How it decides what is small** (`RelativePlacement.computeClass`): no registry, no config. A block is `INELIGIBLE` when it is in the tag `relativeblocks:relative_placement_denied`, has a block entity, has an empty or taller-than-1.5 shape, or has fewer than two collision-box axes of at most half a block. A block with no collision box is `FREE`; one thin in two axes is `QUARTER`; a sideways-connecting one (fences, panes, walls) is `PLANAR`. Tags `relative_placement_paired` and `relative_placement_pair_only` cover levers, buttons and torches. So other mods' blocks join by shape, and the only switch a pack has is the denylist tag (a later 2.0.x on Fabric adds `config/relativeblocks.json`; the 1.0.3 port has none).
- No Java API is needed; we reference its classes only in one GameTest (`RelativePlacement.classify`, public).

## What compat means here (lead's picks)

| Pick | Why |
|---|---|
| **Our crops stay out**: `vervain`, `yellow_wolfsbane`, `northern_blue_wolfsbane`, and Enchanted's `enchanted:garlic`, through the denylist tag in our jar (`data/relativeblocks/tags/block/relative_placement_denied.json`, `replace: false`, every entry `required: false`). | A crop has no collision box, so the shape rule would let it share. Our code looks crops up by position: `EnchantedGarlic` polls the block at a vampire's feet (a cluster would hide the garlic), and the Harvest rite bone-meals a `CropBlock` it finds at a position. A crop also fills its own patch (the later 2.0.2 of the mod keeps crops out itself). |
| **Wolf lichen may share.** | A decorative one-pixel carpet; nothing of ours reads it by position. Its look inside a cell is **not checked in a client**. |
| **Kept out by the mod's own rules, no entry needed** (pinned by a GameTest): Mountain Ash line and Enchanted chalk (block entities; the circle detection, `CircleSites`, scans block entities), the Cocoon (a half-block slab, one small axis), Blood Stone and Condensed Magicule (full blocks), Mountain Ash sapling (our entry in `#minecraft:saplings`, which the mod's tag lists). | They are ritual, altar or arena blocks whose shape or block entity matters. |
| **Scans do not look inside a cluster.** Recorded, not adapted. | Everything of ours that reads a block by position either reads a block that is kept out (crops, chalk, line, cocoon, altars, garlic) or a full or door-like block the mod never combines (`WardRiteFactory` doors, trapdoors and gates, `CarvedBodyCatch` logs, altar blocks). The Harvest rite skips a vanilla or modded crop that someone put inside a cluster: bone meal there would call `setBlock` on the cluster position, so looking inside needs the mod's private cell context, which is not worth a hard link. |
| **No new part, switch, setting or required mod.** | Data tag plus one GameTest. The mod is not in `neoforge.mods.toml`: nothing orders against it. |

## Required-mods rule (`required-mods-rule.md`)

- Feature row in `2026-11-30-required-mods-inventory.md`: "Olaf's Relatively Placed Blocks denylist". Code gate: only `OrpbSharingGameTests`, registered by `ArtifactsPart.init` after `isLoaded("relativeblocks")` (allow line in `mod-refs-allow.txt`; `GatingScan` knows the package `com.lukeolafp.relativeblocks` and the namespace). Data gate: the tag names other mods' blocks only with `required: false`.
- The three gating known lists stay empty.
- `keepOnly` id `relativeblocks` (`build.gradle`; compileOnly always, `localRuntime` when kept). CI sets: `vampirism+enchanted+relativeblocks` (artifacts on: the three GameTests run) and `relativeblocks` (the tag names blocks that are not registered, and the game must boot clean).

## Tests

- `OrpbDenylistTest` (unit): every block we register through a class that extends `CropBlock` is in the tag; Enchanted's garlic is; the tag replaces nothing and every entry is optional.
- `OrpbSharingGameTests` (GameTest, set `vampirism+enchanted+relativeblocks`): `RelativePlacement.classify` says `INELIGIBLE` for the crops and garlic (every age) and for the ritual blocks, and not `INELIGIBLE` for the lichen, with a poppy as control. Blocks of a part or mod that is off are skipped; vervain and the Mountain Ash line must be present.
- Mutation check: with the tag emptied the crop test fails (`vervain ... is FREE`).

## Not verified

No client run: how a cluster looks, how the lichen draws inside a cell, and how a vampire in a cluster of flowers next to garlic behaves are untested. Only port 1.0.3 was tested; a newer port may classify differently, and the GameTest would then say so.
