# Part: race_forms

Requires: `tensura` only (config key `raceForms`, class `parts/raceforms/RaceFormsPart`). Its rites live in `enchanted_tensura` (they need Enchanted too). Plan: `docs/superpowers/plans/2026-12-05-race-forms.md`; design: `docs/superpowers/specs/2026-12-05-race-forms-design.md`; rules R420-R429 in `docs/superpowers/specs/SPECIES-RULES.md`; what the research found in the jars: `docs/superpowers/specs/2026-12-05-race-forms-spike.md`.

**Not verified in a client.** The build has no client. The body draw (the hidden creature copy, `PoseMirror`, the held-item spot), the pieces layer, the Appearance panel's layout and its preview, first-person hands and every placeholder texture have only been compiled and read, never seen. The rules, the table, the field list, the data files and everything server side are tested.

**Animation of the copy (also Mimicry's).** The copy is never ticked, so `PoseMirror` sets everything an animation reads before each draw. GeckoLib 4.9.6 (`GeoEntityRenderer`) decides `isMoving` from the entity's delta movement (`(|dx|+|dz|)/2 >= 0.015`) **and** a non-zero walk-animation speed; the delta was never set, which froze every GeckoLib creature (all Tensura families) whatever the walk animation said. The copy's delta is now position minus last tick's position (a remote player's own delta is 0 on a client). Water and fall-flying state are mirrored too. Not seen in a client: the walk, run, jump and swim clips of each family.

**Punchy / Player Animator (Punchy, Punchy Moves, Better Combat).** Read from the jars: they animate the player model (`AbstractClientPlayer` / `PlayerModel` checks in their `LivingEntityRenderer` and `PlayerRenderer` mixins; first-person through the item-in-hand and arm renderers). The creature body is drawn after `RenderPlayerEvent.Pre` is cancelled and its copy is not a player, so none of their third-person animations touch it and they do not fight our renderer. Human form and normal play are untouched. First-person hands keep the player's arm (Punchy's first-person animation still plays on it); no compat code was added, so nothing optional is referenced. Not seen in a client: a Punchy first-person swing while in a creature form.

**Fluid & Foolish and Punchy! Expressions (playtest).** Fluid & Foolish 1.0.1 is an animation-only pack for Punchy Moves (`assets/punchy_moves/animations/*.animation.json` and a compat file; no model, texture or face). The face is Punchy! Expressions, which Punchy Moves nests: it has mixins on `PlayerRenderer`, `GameRenderer` and `LevelRenderer` plus a skin-texture one (`FacePlayerRendererMixin`, `FaceHttpTextureMixin`), described as "eyes and brows that blink, glance and react", so the eyes of the owner's face are drawn through the skin texture and move; Punchy Moves also separates the player's skin meshes (`PlayerMeshSeparationMixin`). A 3D box floating a fraction in front of the face (what the wolf's eyes were) cannot line up with that, hence the face pieces above. Their code is all-rights-reserved with a notice forbidding analysis by AI tools, so the work stopped at the manifests, mixin lists and the pack's readme (a few mixin classes were opened before the notice was seen, and dropped); nothing was copied or depended on, and no compat code was added.

## What it does

A Tensura player is drawn as their race (a creature copy, or pieces), reaches a human-like form by the show's route or by a family rite, switches only from the Appearance button of the Profile page, and passes as human in that form. Race bonuses are 10% lower in human form. See R420-R429.

## Packages

| Package | Holds |
|---|---|
| `core/raceform/` | pure rules, no game classes: `FamilyTable` (parse, resolve, fallback), `FormRoute`, `FormRules` (switch, serve), `HumanBonus`, `FormCost`, `PassAsHuman`, `ShouldDraw`, `PieceNames`, `FormState`, `FormView` |
| `shared/raceform/` | vanilla types only: `RaceFormSaved` (the two attachments, registered by core), `LooksHuman` and `PackKin` (seams), `FormStatePayload`, `FormClientView` |
| `parts/raceforms/` | `RaceFormsPart`, `RaceFormsConfig`, `FamilyLoader`, `FormService`, `FormEvents`, `FormSizing`, `HumanFormBonus`, `PassAsHumanEvents`, `routes/` (skills, possession, Humanification), `catches/` (Moon-Bound, Feast, Carved Body), `net/FormNet`, `aside/` (Werewolves, Disguise), `client/` (body render, pieces, look assets), `gametest/` |
| `parts/enchantedtensura/` | `rite/FormRiteFactory`, `block/CocoonBlock`, the eight rite files |
| `parts/supernatural/client/hub/page/AppearancePanel` and `shared/hub/profile/AppearanceModel` | the panel and what it shows |

## The family table

`data/supernaturalbloodlines/race_forms/<mod>.json`, one file per source mod (`tensura`, `tensura_kumodesu`, `mysticism`, `ascension`, `tensurahorizons`, `stextras`, `ours`) and `fallback.json`. Each has a `neoforge:conditions` list: `mod_loaded` for its mod, and `part_enabled raceForms` on `tensura`, `ours` and `fallback`. Keys: `families` (id to `{look, route, slow, dims, renders_itself, human}`) and `races` (race id to a family id, or `{family, tier, creature}`). `look` is `creature`, `pieces`, `addon` or `none`; `route` is `{kind: evolution|possession|skill|rite|none, ...}`; `slow` is `{rite}`; `dims` is `{width, height, eye}`; `human: "unchanged"` marks a family that already looks human.

**How an OP adds a race:** add its id under a family in the file of its mod (a datapack may override or add a file the same way). A race that is in no file and matches no `fallback.json` pattern changes nothing. A bad route is dropped with one logged line; a file that does not parse is skipped. Regenerate the seeded files with `tools/race_forms/seed_families.py` (it reads `build/race-inventory.txt`, written by the GameTest `RaceInventoryGameTests.dump`); the hand-made definitions are `tools/race_forms/families.json`, the id patterns `patterns.txt`.

The client's looks are `assets/supernaturalbloodlines/race_forms/looks.json`, generated by `tools/race_forms/cosmetics_plan.py looks` (the one hand-made table of what each race is drawn as; `cosmetics_plan.py audit` writes `docs/superpowers/specs/2026-12-05-race-cosmetics-audit.md`, `cosmetics_plan.py table <file>` lists what every race is drawn as). See "Cosmetics" below.

## Settings (`supernaturalbloodlines-race_forms.toml`, Admin section "Race forms")

`enabled` (true), `switch_cooldown_ticks` (600), `human_form_penalty` (0.10), `feast_hunger_factor` (1.5) and one `ep_<rite>` per rite (see `docs/balance.md`).

## Seams and routes

- `LooksHuman` and `PackKin` default to the race and to false; the part installs the form-aware answers.
- Skill routes read ownership by id through ManasCore (Kumodesu is never loaded as a class). Humanification: owning it opens the taratects' human form; pressing it only says where the switch is (`SkillEvents.ACTIVATE_SKILL`, no mixin).
- Possession polls Tensura's `BoneGolem` race flag every 20 ticks (no event exists for a destroyed golem or a reset scroll).
- The hitbox is NeoForge's `EntityEvent.Size` (no mixin), at the lowest priority so it has the last word after Tensura's own width and height multipliers. In human form every family is a vanilla player's box in every pose (`core/raceform/FormDims`: 0.6 x 1.8, eyes 1.62, crouching 1.5 / 1.27, swimming 0.6) and the race's scale is cancelled (`FormSizing.syncScale`), whether or not the family has the Shrink rite; the true form keeps the race's size (a family's shape rescales it). One access transformer line opens `WalkAnimationState` for the pose copy.

## Cosmetics (what every race looks like)

The audit of all 454 races, with what each was drawn as, a verdict (OK, weak, wrong) and the new look, is `docs/superpowers/specs/2026-12-05-race-cosmetics-audit.md`. Reading it: the first pass drew a family with one creature or one set of pieces whatever the race was (all spirits as the Ifrit, giants and golems as a daemon's Bone Golem, wolves of every colour as one direwolf, dragons as horns on a player).

**looks.json.** A family entry gives the look of every race of the family; its `races` map overrides single races (a string is a creature; an object may carry `creature` (an id or a list: the first entity type that exists is used), `model` (one of our bodies), `variant` (NBT loaded into the creature copy: a wolf's or slime's colour, an orc's type), `tint` (`#rrggbb`, multiplies the creature or body), `scale`, `pieces` (`"name"` or `"name:#rrggbb"`), `plain` (the player's own body), `hide` (bones of a body left out), `held`). A race that names a creature or a body drops the family's; everything it does not name it inherits. `worn` maps a race id to the pieces it always wears: races of a family that already looks human (kijin, elves, harpies, tengu, beastfolk, merfolk, dragonewts, saints) have one body, so their marks show always. If a creature or body cannot be built, the pieces of the look stand in; with none the player is drawn as themselves. `FormLooks` works the choice out every ten ticks (it needs `FormLookSync`, which passes the variant and calls it).

**Creatures.** Only Minecraft, Tensura (a sure dependency of every addon here) and the race's own mod are named; a mob of another addon (`mysticism:clay_golem` for a Horizons golem) is listed with `minecraft:iron_golem` behind it. `CosmeticsDataTest` checks that rule; the GameTest `LookEntitiesGameTests` checks that every named entity type exists whenever its mod is loaded and that every registered race resolves to a look (the all set and the addon run). Mobs of Cataclysm and Ice and Fire are not named: neither is installed in the instance this was built against and their ids could not be read.

**Pieces and bodies.** 45 pieces and 9 bodies (dragon, beetle, mantis, scorpion, phoenix, chimera, treant, beholder, wisp) were made in Blockbench: sources `tools/art/blockbench/pieces|models/*.bbmodel`, built by `tools/art/blockbench/rf_lib.js` with the specs in `rf_specs_pieces.js` and `rf_specs_models.js` (run through the Blockbench MCP's `risky_eval`; the lib writes the .bbmodel, the texture PNG and the geometry JSON). The game reads the geometry JSON (`assets/.../race_forms/geo/pieces|models/<name>.json`, `core/raceform/Geometry`, `GeometryModels` builds the layer definition) from its own jar; a body's bones move by their names (`BoneMotion`: `head`, `leg_fl/fr/bl/br`, `leg_l1..`/`leg_r1..`, `wing_*_l/_r`, `tail*`, `stalk*`, `spin*`, `hover`). Textures are light, neutral, shaded pixel art (64x32 to 128x128); the colour is a tint: the geometry's own (`tint`) or the one a race asks for, so one dragon texture serves fire, ice, storm, shadow and gold. Creature copies are tinted by wrapping their buffers (`TintedBuffers`). Previews: `.superpowers/sdd/2026-12-05-race-cosmetics/previews/` (not committed).

**Face pieces and lower bodies (playtest fixes).** `PieceNames.FACE` (the wolf's eyes) has no model: its texture is a 64x64 mask in the skin's own layout (`tools/art/wolf_eyes_face.py`, lit pixels only on the head's front face), and `PiecesLayer` draws the player's own head once more with it and the additive `RenderType.eyes`, so it lies exactly on the face plane through the same cubes and transform, follows any animation of the head, and cannot z-fight or float whatever a pack or another mod does to the face. `PieceNames.LOWER` (`spider_lower`, `serpent_lower`, `ghost_lower`) is a body from the hips down: a look with one leaves the player's legs out (`LowerBodyEvents` hides them after the renderer has set the visible parts, and `PiecesLayer` skips the pieces' leg mounts), so nothing swings through it. The arachne's lower body was rebuilt to seat the torso on a thorax with the abdomen behind and eight legs on the flanks (preview in `.superpowers/sdd/2026-12-05-pt-forms/previews/`, not committed). Leggings and boots are not hidden. Kumodesu's Arachne (`tensura_kumodesu:arachne`, family taratect) is drawn by Kumodesu itself (its own layer on the player renderer); we draw nothing for it.

**Families split by the audit** (route copied from the family each left): `dragonkin`, `serpentfolk`, `frog`, `insectar`, `arachne`, `doll`, `warden`, `golem`, `automaton`, `treant`; Mindwitness moved to `beholder`, Phantom and the Majin Elemental Lord to `spirit`. Dims (the hitbox) were added for dragon, phoenix, chimera, beholder, treant, golem, warden, frog, ant, wasp, centipede, beetle/mantis/scorpion and spider; they are guesses.

**Still not seen in a client** (none is in the build): every body and piece (the proportions, the bone motion, the tints, glow, the translucent pieces over armour), the tinted creature copies, the held-item spots of the new bodies, the hitbox guesses, and whether Tensura already draws marks on its own races (the worn pieces would then double up; they can be removed from `worn` in looks.json). **Follow-up:** a sculk worm, hydra and sea serpent body; Cataclysm and Ice and Fire dragons once their ids are read; glowing eyes as a second layer; a client switch for the worn marks; Tensura's guitar wolf textures (they are not in its variant list).
## Checking every addon race against the real registry

`RaceInventoryGameTests.everyRegisteredRaceHasAFamily` needs the addon jars. Copy ascension, ascensioncore, mysticism, SlimeThroneExtras, Tensura_Horizons and tensura_kumodesu into a scratch folder (`ascension` will not boot without `ascensioncore`) and run `tools/ci-gametest.sh tensura+addons -PkeepOnly=tensura -PaddonJars=<folder>`. On 2026-12-05 the registry held 454 races (ascension 69, mysticism 186, stextras 13, tensura 68, kumodesu 22, horizons 87, ours 9) and every one has a family; removing one row makes the test fail. The same run writes `build/gating-run/race-inventory.txt`, the input of `tools/race_forms/seed_families.py`.

## Checklist

- [x] Family table, fallback, loader and the 454 seeded races (R420)
- [x] Routes: evolution (text), possession, skills, Humanification, rites (R421, R426)
- [x] Switching, cooldown, the channel and the panel's model (R422)
- [x] Hitbox, eye height, Shrink (R423)
- [x] Human form bonus (R424)
- [x] Passing as human, pack kin (R425)
- [x] Catches: Moon-Bound, Feast, Cocoon, Carved Body (R427)
- [x] Step aside for taratects, Werewolves forms and Disguise (R428)
- [x] Saved data dormant and back (R429)
- [x] Cosmetics of every race: looks per race, our bodies and pieces from Blockbench, hitbox dims (the audit)
- [ ] The body draw, the pieces and bodies, the Appearance panel and the Cocoon checked in a client

## The Appearance Studio (R517-R519)

Pure rules in `core/appearance` (`PieceHide`, `StudioTabs`, `LookPreset`, `PresetBook`, `PreviewPlacement`, `RacePreviewPlan`); saved data `appearance_hidden` (synced to trackers) and `appearance_presets` (owner only) registered by core; the server side is `shared/appearance/AppearanceService` behind the optional channel `appearance` (protocol 1). The draw: `FormLooks.update` filters the pieces with `PieceHide` in a human-like form; `PreviewOverride` lets the studio (the viewer, a chosen form) and `RacePreview` (a client-only dummy standing for the race on Tensura's race picker) go through the same draw as a real player. Client: `parts/supernatural/client/studio/AppearanceStudioScreen`, `parts/raceforms/client/RacePreview`.

- [x] Rules, saved data, channel, service and GameTests (toggle, sync to a second view, presets, Vampirism and Werewolves round trips, sections absent without their mods)
- [ ] The studio screen, the Mimicry tiles, the race preview and the placement at GUI scales 1-4 checked in a client (art: the tile palette button and frames are placeholders for owner approval)
