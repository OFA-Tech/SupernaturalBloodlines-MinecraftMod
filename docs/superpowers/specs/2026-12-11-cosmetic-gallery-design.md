# Cosmetic gallery, show-accurate true forms and the Appearance Studio refactor

Owner request 2026-12-10/11. Status: design, approved approach C, waiting for the owner's approval of this document.

## Intent

The mod works; it does not yet look crafted. The owner is unhappy with the cosmetics, the true forms and appearance in general:

- pieces can only be shown or hidden, there is no choice between variants of the same piece;
- true forms do not follow Tensura's own look from the anime and manga (a True Dragon should be a Veldora-like dragon, with a Veldora-like human form, and so on);
- the models look generic;
- Vampirism's and Werewolves' appearance options sit in side tabs instead of being part of one place.

Success: a player opens the Appearance Studio and browses a gallery: for each form they own and each slot (body, horns, tail, wings, ears, eyes, marks, hair), a grid of variants with a live preview, the show look first. The Tensura races the show depicts look like the show; every other race looks like it belongs to the same art style.

## Goals

1. **One cosmetic catalog.** Every piece of every look is a variant in a slot; a race offers a set of variants per slot and names its default.
2. **A gallery in the Appearance Studio**, per form, with saved looks (presets), replacing today's hide toggles.
3. **Show-accurate looks for the races the show depicts** (the list below), true form and human form, in popularity order.
4. **A style guide** and a quality pass that brings every addon family (Mysticism, Ascension, Horizons, Kumodesu, SlimeThrone, ours) up to it.
5. **Vampirism and Werewolves inside the gallery**: Vampirism's fangs, eyes and glowing eyes, and Werewolves' skin and eyes per form, are slots like any other.
6. **Official addon models as extra gallery choices** where the pack has them (approach C): `tensura_neb`'s Veldora (True Dragon true form) and Carrion's Royal Beast form (Beastfolk true form).

## Non-goals

- No new races, no change to evolution, skills or any rule. A cosmetic never changes gameplay (R519 stays: never your race, never what others take you for). Hitboxes stay the family's; a variant never changes size.
- No uploading custom textures or skins by players.
- No change to Tensura's own race-pick screen beyond the existing preview beside it.
- Show-accurate looks are not promised for races the show never depicts (about 420 addon races); they get the style pass.

## Anti-goals (a failure even if it works)

- Art that looks generated or placeholder: flat single-colour boxes, noisy textures, proportions off the player body.
- Pieces that clip through armour or the held item in common poses.
- A gallery so large it cannot be browsed (hundreds of tiles in one grid).
- Losing anyone's current look: every saved hide toggle and preset must come through as an equivalent selection.
- A look that disappears or crashes when an optional mod is missing.

## Constraints

- Blockbench through the Blockbench MCP is the modelling tool; sources stay in `tools/art/blockbench/`, the game reads exported geometry JSON with our own geometry parser and bone motion (see `docs/parts/race_forms.md`, "Pieces and bodies").
- Fan art of the show is drawn by us. **No addon asset is copied into our jar**; an addon model is read at run time from the installed addon only.
- Every optional mod stays optional (ModRefsSourceTest, gating): a variant names the mod it needs and is offered only when that mod is loaded; a saved choice of a missing variant falls back to the race default, and is kept so it comes back when the mod does.
- The appearance data is synced to every tracking player; changing its wire format raises the `appearance` channel protocol (today 3). Server and players run the same jar.
- Werewolves draws a form only for a player who is in it (2026-12-06 spike): a Werewolves form that is not the current one cannot be previewed live.
- Owner process rules: each stage passes its own tests, the full GameTest run and a test-client check before the next; no per-feature reviewer.

## Inspiration: Manas Cosmetics (owner 2026-12-11)

The owner pointed at ManasMods' Manas Cosmetics (1.21.1, NeoForge/Fabric, Architectury + GeckoLib; All Rights Reserved, custom licence: no decompiling, no derivative assets, no redistribution) as inspiration, **with our own Appearance hub, not theirs.** Ideas we take (ideas only, no code or assets):

- named slots, each a Blockbench model plus a small sidecar of position, scale and rotation;
- a live in-game fit editor for the art team (an op command that nudges a variant's sidecar and writes it back), and a personal fine-tune per player that only changes their own fit;
- up to 10 named saved looks (we have 3 today; raise to 10);
- hide vanilla armour under a cosmetic, per slot;
- cosmetics are purely visual (already our R519).

Left out: ownership, tickets, crates, kits and LuckPerms gating (no monetisation in our mod), pets, weapon skins and auras (out of this project).

**Integration if needed:** when Manas Cosmetics is installed, both mods draw on the same player. The builder checks in stage 1 that our pieces and theirs do not fight (same bone, double hat) and, if they do, gives our gallery a per-slot "leave this to Manas Cosmetics" choice. No code of theirs is called beyond what their public API (if any) offers; their wardrobe is never replaced or opened by ours.

## Approaches considered

- **A. All our own art.** One consistent style, works without any addon; most modelling, and Veldora and Carrion are redone although the pack ships them.
- **B. Borrow where the pack has it** (`tensura_neb` models when loaded, ours for the rest). Less work for the iconic characters; mixed styles, the looks vanish without the addon, and a boss model shrunk to player size often reads wrong (Veldora's geometry is about 19 blocks long).
- **C. Our own art as the base, borrowed models as extra gallery variants. Chosen by the owner (2026-12-11).** One coherent style that never depends on an addon, and players who want the exact official model can pick it ("Veldora (Tensura addon)").

## The show races (goal 3)

The Tensura races of the show, grouped by line, with the character the look follows. Order is the build order; it is my call from how prominent each is in the show (there is no pick data yet).

| # | Line (race ids) | True form | Human form |
|---|---|---|---|
| 1 | Slime: `slime`, `metal_slime`, `demon_slime`, `god_slime` | Rimuru's blue droplet slime (metal: silver) | Rimuru: silver-blue hair, gold eyes, slim build |
| 2 | True Dragon: `divine_dragon`, and the dragon family stages that are true dragons | Veldora-like dragon: long neck, four limbs, two wing pairs, horned head, scaled tail | Veldora: blond swept hair, gold slit eyes |
| 3 | Ogre: `ogre`, `enlightened_ogre`, `kijin`, the oni stages (`wicked`, `mystic`, `spirit`, `death`, `divine`) | Ogre: large horned brute | Kijin/Oni: Benimaru, Shuna, Shion style horns (1, 2 or a pair), red or purple eyes |
| 4 | Dragonoid: `mysticism:true_dragonoid` (and Dragonewt merged from `mysticism:dragonoid`) | Milim's dragon form: horns, wings, tail | Milim: pink twin tails, blue eyes, horns hidden |
| 5 | Vampire: `vampire`, `vampire_lord`, `vampire_overcomer`, `divine_vampire` | already human-like | Luminous: silver-white hair, red and blue eyes, bat wings as a piece |
| 6 | Daemon: `lesser_daemon`, `greater_daemon`, `arch_daemon`, `daemon_lord`, `devil_lord` | horned winged daemon | Diablo: black hair with a red streak, gold eyes, horns and wings hidden or shown |
| 7 | Wolf: Mysticism's direwolf line (`direwolf`, tempest and star wolves) | Ranga: black wolf, star mark, horn | none (as in the show) |
| 8 | Lizardman: `lizardman`, `dragonewt`, `true_dragonewt` | Gabiru's lizardman | Dragonewt: human with scales, horns and tail |
| 9 | Goblin: `goblin`, `hobgoblin`, `enlightened_hobgoblin`, `hobgoblin_saint` | small green goblin | hobgoblin: Rigurd/Gobta style |
| 10 | Orc: `orc`, `high_orc`, `orc_lord`, `orc_disaster`, `spirit_boar`, `divine_boar` | boar-headed orc; Orc Disaster as Geld | none |
| 11 | Beastfolk: `beastfolk`, `beast_lord`, `spirit_beast`, `divine_beast` | Carrion's Royal Beast form (lion) | Carrion: lion ears, mane hair |
| 12 | Harpy: `harpy`, `harpy_queen`, `spirit_bird`, `divine_bird` | wings and talons | Frey style |
| 13 | Elf, Dwarf, Merfolk lines | already human-like | ears; beard and build; fins and scales |
| 14 | Giant: `giant`, `ancient_giant`, `divine_giant` | Dagruel style | none |
| 15 | Skeleton: `wight`, `wight_king`, `spirit_skeleton`, `divine_skeleton` | Adalmann's skeleton | none |
| 16 | Dryad (SlimeThrone line) | Treyni's tree spirit | Treyni |
| 17 | Spirits and elementals (Mysticism) | Ifrit and the elementals | humanoid elemental |
| 18 | Angels (Mysticism) | show angels | halo and wings as pieces |
| 19 | Human line | the player's skin | saint and divine stages: halo, eyes |

The Ghoul (Tokyo Ghoul look, done 2026-12) stays.

## The design

### The catalog

A data-driven catalog under `data/supernaturalbloodlines/cosmetics/`:

- **Slot**: `body` (true-form body or the human-form skin), `hair`, `horns`, `ears`, `eyes`, `tail`, `wings`, `marks`, `extra`; plus the integration slots `vampire_fangs`, `vampire_eyes`, `vampire_glow` (Vampirism) and `werewolf_skin`, `werewolf_eyes` per Werewolves form (Werewolves).
- **Variant**: id, slot, display name (lang key), the model (our geometry id, or an addon entity's geometry for approach C), texture(s), tint palette (zero or more named colours), the mods it needs, the forms it fits (true, human, a Werewolves form), and where it attaches (bone).
- **Race offer**: per race (or family, with per-race overrides, as `race_forms` does today): which variants each slot offers and the default. The defaults of the show races are the show look.

The family table (`race_forms/*.json`, `FamilyTable`) keeps the forms, routes and hitbox dims; the catalog takes over what is drawn. Today's 45 pieces and 9 bodies become the first variants, so stage 1 changes nothing visible.

### What a player saves

Per form: slot -> variant id, tint, or "none". Replaces `appearance_hidden` and `appearance_shown`; presets store selections.

**Migration keeps every look exactly as it draws today** (my call, from the anti-goal): on first load, a player with saved appearance data gets explicit selections written that reproduce today's drawing: a hidden piece is "none", a shown true-form piece in human form (`appearance_shown`) is selected, the catches (`wolf_eyes`, `tusks`) stay selected, and every other human-form slot of a race whose human form showed nothing is "none". The new race defaults apply only to a player with no saved appearance data, or after "Reset to race default". Presets migrate the same way.

**Face fit stays** as its own tab: it is a fitting adjustment (eight nudges, `appearance_face_fit`), not a variant. The painted face masks (`kakugan`, `ghoul_veins`, `wolf_eyes`) become variants of the `eyes` and `marks` slots, drawn the same way as today.

A choice whose variant is not offered (mod missing, race changed) falls back to the default for drawing and is kept.

### Human form

**Owner (2026-12-11): a human form follows the character's features, never their whole skin.** Nobody becomes Veldora: a True Dragon's human form keeps the player's own skin and takes Veldora's characteristics (blond hair colour, gold slit eyes, horns or scales where the show has them). The "Human form" column of the show table lists features to carry, not a skin to copy. No bundled character skins.

How features are drawn (my call):
- **Hair colour**: a recolour of the player's own hair pixels, found with `FaceMap`'s hair line and drawn through the same GPU readback as `GreySkins`/`SkinImages`; the `hair` slot's variants are colours and the tint palette.
- **Hair shape** where the show look needs it (Milim's twin tails, Carrion's mane, a Kijin's long hair): a 3D piece in the `hair` slot that sits over the head like today's head pieces (lifted over the hat layer).
- **Eyes and marks**: painted on the skin like today's face masks (`eyes`, `marks` slots).
- **Horns, ears, tail, wings, scales**: 3D pieces as today.

### The gallery screen

Mockups in all three hub themes (Grimoire book, Blood Moon night, Tensura status window), built from the existing Skills screens and kit sheets of the UI overhaul style guide: https://www.figma.com/design/USFBf74c4I2BWDyfmRxFZO (page "UI Overhaul — Style Guide", frames "Appearance Studio · Grimoire / Blood Moon / Tensura" at y=11600). The gallery follows the overhaul rules: 1 texel = 1 GUI px, no gradients, light from the top-left, Minecraft-style pixel font. The screen layouts above are the structure; the Figma frames are the look.

```
+--------------------------------------------------------------+
| [Human] [True form] [Beast] [Mimicry] [Saved looks]           |
+------------------+----------------+--------------------------+
|                  | Slots          | Variants: Horns          |
|   live preview   |  > Body        | [show*] [curved] [none]  |
|   (drag to turn) |    Hair        | [twin ] [broken] [ ... ] |
|                  |  > Horns       |                          |
|                  |    Eyes        | Tint: o o o o o          |
|                  |    Tail        |                          |
|                  |    Vampire...  | Needs: Tensura addon     |
+------------------+----------------+--------------------------+
| [Reset to race default]                   [Save look] [Apply] |
+--------------------------------------------------------------+
```

- The tabs are today's (`StudioTabs`): one per owned form; Mimicry keeps its creature tiles.
- A tile is a thumbnail; hovering previews the variant on the live model at once; Apply sends it.
- Thumbnails (my call): pre-rendered by the art pipeline from the Blockbench sources at build time, so the grid stays cheap; addon-model variants and Werewolves forms the player is not in fall back to a live mini render or a static image.
- A slot the race does not offer is not listed; a variant whose mod is missing is not shown.
- The show look is marked and sorted first.

### Vampirism and Werewolves

- Vampirism's fangs, eye type and glowing eyes are the `vampire_*` slots, written through Vampirism's own setters as the bridge does today; tiles show each option on the preview.
- Werewolves' skin and eyes per form are `werewolf_*` slots on that form's tab, written through Werewolves' setters. The form the player is in previews live; the others show a still image and keep the "Open Werewolves' screen" button.
- Hybrids and tribrids see both sets, on their human and wolf tabs.
- Our own extra variants for these slots (for example glowing yellow werewolf eyes, matching the werewolf villagers) are allowed where the mod's setter can carry them; otherwise they are our overlay.

### Addon models as variants (approach C)

- `tensura_neb:veldora` -> a `body` variant of the True Dragon's true form, scaled to the dragon family's hitbox; `carrion` with his Royal Beast texture -> a `body` variant of the Beastfolk true form. Luminous ships only a texture, and a human form never takes a character's skin, so she is not an addon variant.
- Read from the installed addon at run time (its geometry and texture resource locations); offered only when `tensura_neb` is loaded; named "(Tensura addon)".

### Style guide (goal 4)

A short `docs/art/style-guide.md`, written in stage 3 and applied by every later stage: texel density matched to the player skin (1 px = 1/16 block on pieces), a palette per family with one shade ramp each, no pure black outlines, at most N bones per body (builder sets N from today's bodies), the animation set every body supplies (idle, walk, attack, fly or swim where the form can), pieces checked over the default armour set and with a held sword and shield.

## Seeing the result

No body, piece or studio screen built so far has been seen in a client. Each stage's test-client check uses a screenshot harness (my call): the builder launches the owner's test client (`OFA - Holy Packs (Client)`) with the game-automation tooling, opens a test world and captures the studio and each look from fixed angles, with and without the default armour and a held sword. The screenshots go with each stage's report. **The owner approves the Slime reference (stage 3) before stage 4 starts**, and each stage-4 batch by its screenshots (my call: art quality and show accuracy cannot be tested automatically).

## Stages

Each ships on its own branch and passes its own tests, the full GameTest run and a test-client check.

1. **Catalog and gallery, no new art.** Catalog format and loader, saved selections with migration from `appearance_hidden` and presets, the gallery screen, today's pieces and bodies as the first variants. Visible result: the gallery, everyone still looks the same.
2. **Vampirism and Werewolves as gallery slots.**
3. **Style guide and art pipeline**: thumbnails, the guide, one reference race done end to end (the Slime line) to prove the pipeline.
4. **Show races 2-19** in table order, a few lines per stage, each with its true form, human form pieces, variants and the show look as default.
5. **Approach C addon variants** (Veldora, Carrion, Luminous).
6. **Addon families quality pass** to the style guide, family by family.

## Left to the builder

- Catalog file layout, ids and the loader; how variants attach to bones of creature-copy looks.
- The design of variants beyond the show look. **Amount (my call):** each slot a show race offers has the show look plus at least two real alternatives (a different shape, not a recolour; colour is the tint palette) and "none" where the slot is optional. Addon families may share one pool of alternatives per family.
- Thumbnail size and atlas.
- The protocol number bump and the migration test fixtures.
- Exact Vampirism and Werewolves setter calls (reuse the existing bridges).

## Calls made for the owner to check

- Build order of the show lines (by prominence in the show).
- Migration keeps today's drawing exactly; new defaults only for new players or "Reset".
- Face fit stays its own tab; face masks become `eyes`/`marks` variants.
- Hair colour is a recolour of the player's own hair; hair shape is a 3D piece only where the show needs it.
- At least two shape alternatives per slot for show races; addon families may share a pool.
- Thumbnails pre-rendered at build time.
- From Manas Cosmetics (ideas only): sidecar fit per variant with an op fit editor and a personal per-player nudge, 10 saved looks, per-slot "hide armour under it"; a "leave this slot to Manas Cosmetics" choice only if the two mods clash.
- Screenshot harness on the test client; owner art approval after the Slime reference and per show batch.
