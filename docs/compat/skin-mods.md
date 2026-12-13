# Skin mods: Skin Layers 3D and SkinRestorer

Tested with the owner's pack jars: `skinlayers3d-neoforge-1.12.0-mc1.21.1.jar` and `skinrestorer-2.11.1-1.21-neoforge.jar`. Both are optional; nothing of
either is linked when it is not installed.

## Skin Layers 3D (tr7zw)

Skin Layers turns the skin's outer layer (hat, jacket, sleeves, trousers) into a shell of one-pixel voxels. In its default compatibility mode it injects
that shell into the player model's `hat`, `jacket`, `leftSleeve`, `rightSleeve`, `leftPants` and `rightPants` parts before the model is drawn, and each
part's own `render` then draws the voxels instead of its flat cube, with whatever texture the caller binds, at the outer layer's UVs.

Our paint is drawn after the model, as overlay passes that draw the player's own parts again with a mask texture. So with the shell on a part, drawing a
mask through it paints the voxels. What we do (`compat/skinlayers/SkinLayers3D`, `core/raceform/SkinShell`):

- **Face paint** (face marks and eyes, Vampirism's fitted eyes and fangs, Werewolves' rank eyes): every mask also carries its paint on the hat's region
  (32 to the right), only on hat pixels the skin has, so only on voxels. With the shell on the hat the mask is drawn through both the head and the hat:
  a voxel in front of an eye shows the eye, the face shows it where the hat is empty. Without Skin Layers nothing changes (the head's cube never reads the
  hat's pixels, and the mask is drawn through one part as before).
- **Skin pieces** (Scales, fur, bark and the other Skin-slot paints): the piece is drawn just over the skin (0.08 instead of its inflate) where the shell
  is on that part, then once more through the jacket, sleeves and trousers with its texture laid onto their nets, only where the skin has voxels. The
  voxels take the pattern and stand out of the thin layer, so the scales get the skin's 3D relief. That second pass is drawn 1% larger about the joint so
  it wins the depth test against Skin Layers' own draw of the same voxels.
- **3D pieces on the head** (horns, ears, crowns): a bone rooted where the hat has a voxel moves out by the shell's thickness there (the sides and front
  0.72, the top 0.33, read off shots), less what it already stands off the head (a piece lifted onto the hat by `FaceOffsets` does not move), and 0.1 past
  it so no face sits in the voxels' plane. Pieces on the body (wings, tails) do not move: the jacket stands only 0.3 off the body, and a wing moved out
  flickered against the sleeves' voxels in the shots.
- No pass strips the shell: every pass of ours uses an entity render type the voxels draw into.
- **Race bodies and creature copies** cancel the player render (`BodyRenderEvents`), so Skin Layers never builds or draws a shell on them; nothing to do.

Limits: with Skin Layers' compatibility mode off it draws the shell from a layer of its own and our parts carry none; our paint then stays on the skin,
under the shell. The shell is read from the skin `player.getSkin()` returns, which is what Skin Layers reads too.

## SkinRestorer

`/skin` is refused for a player drawn as anything but their own skin (`core/appearance/SkinShown`, read from what the server stores and every client is
sent): a family's true form (its creature copy, body of ours, a body picked in its Body slot, the drake, or its pieces), a race with no forms drawn as a
one-form body picked in the gallery (the draconic True Dragonewt, which is also its reset look), or Werewolves' beast form. Their skin is not what shows,
and a new one would only surprise them on the way back. In the human form, the Dragonewt's humanoid look, or with no race body at all, `/skin` works as
before. The client draw asks `SkinShown` for the one-form body too; `SkinShownTest` checks the two cannot disagree (every one-form body ships its model, and
no race offering one has a family with a human form of its own).

How (`compat/skinrestorer/SkinRestorerGuard`, `core/command/CommandGuard`): on `RegisterCommandsEvent` at `EventPriority.LOWEST`, after SkinRestorer has
built `/skin`, every executable node under it but `config` is rebuilt from its own builder with a checking command and added to the same parent, which
Brigadier merges into the old node (only the command is replaced; requirements, suggestions and children stay). A node with `targets` checks those
players and refuses, naming the ones in a race body (an operator's own form does not matter); any other node checks the player running it. No
SkinRestorer class is touched. If `/skin` is missing or has no executable node, a warning is logged and nothing is wrapped.

When a skin does change, `SkinCacheWatcher` (client) sees the new texture on the player and lets go of everything made from the old one: face fit,
masks, hair paint, grey skins, eye masks and Skin Layers' pixels. Those caches are keyed by the skin texture, so the new skin is read fresh either way;
this frees the old one's textures at once.

Tests: `CommandGuardTest` (the guard on SkinRestorer's tree shape: self and targets, refusal and pass-through, `config` left alone),
`SkinRestorerGameTests` (registered only with SkinRestorer: the real `/skin clear` refused in the true form and on a draconic True Dragonewt, run in the human
form and on a humanoid or plain one), `SkinShownTest`, `SkinChangesTest`
(the watcher's change detection), `SkinShellTest` (masks, nets, voxel-only paint, the shell's thickness and the push).
