# Skin Mod Compatibility

This document describes how Supernatural Bloodlines interacts with popular skin-modifying mods.

## Skin Layers 3D (tr7zw)

**Status:** Compatible (Route D - Paint Extension)

Skin Layers 3D injects a voxel mesh into the player model's parts, built from the skin texture's outer-layer pixels. Our paint system (FaceMask, HairPaint, VampireMasks, WolfTextures, etc.) draws as overlay passes that re-render model parts with custom mask textures.

### How it works
- **Paint Extension:** Our paint masks now cover both the base layer regions (head front, hat overlay) and the matching outer-layer regions (hat +32x, jacket, sleeves, pants). This ensures our scales, marks, and eye paint land on the voxels Skin Layers generates.
- **Mesh Preservation:** Overlay passes keep the injected voxel mesh intact instead of stripping it. The `SkinLayersGuard.strip` method is only used for first-person creature arms or render types that cannot accommodate the mesh (e.g., certain emissive eye overlays).
- **Z-Fight Prevention:** A tiny polygon offset is applied during overlay rendering to prevent z-fighting between our paint and the voxel shell.
- **3D Piece Anchors:** When Skin Layers is loaded, the anchors of our 3D pieces (horns, wings, tails, ears) are pushed out by the voxel thickness (~0.01 model units) to ensure they sit outside the shell and are never buried.

### Limitations
- Race bodies and creature copies cancel the standard player render event, so they are unaffected by Skin Layers and do not require special handling.
- The 3D pop of scales depends on the underlying skin texture having detail in the outer-layer regions; flat colours will produce flat voxels.

## SkinRestorer

**Status:** Compatible (Route C - Command Guard + Cache Refresh)

SkinRestorer allows players to change their skin via the `/skin` command. This can conflict with our race form system, which relies on specific skin textures for face fitting and overlay painting.

### How it works
- **Command Guard:** We hook into the `/skin` command at `EventPriority.LOWEST`. For any target player who is not in human form (`RaceFormSaved.VIEW.form() != Form.HUMAN`), the command is refused with a translated message: `"supernaturalbloodlines.skinrestorer.blocked"`. Self-only targets are checked against the source player.
- **Cache Refresh:** A client-side tick listener watches for changes in `player.getSkin().texture()`. When a skin change is detected for a player UUID, all skin-dependent caches are cleared:
  - `FaceMaps`
  - `FaceMasks`
  - `GreySkins`
  - `HairPaint`
  - `VampireMasks`
  - `WolfTextures`
  
  This ensures that face fits, eye paints, and other overlays are regenerated using the new skin's pixel data.

### Limitations
- Players in true form (race body) cannot change their skin via `/skin`. They must switch to human form first.
- The cache invalidation is global per skin change event; it does not selectively clear only the affected UUID's entries because most caches are keyed by texture resource location rather than player UUID.