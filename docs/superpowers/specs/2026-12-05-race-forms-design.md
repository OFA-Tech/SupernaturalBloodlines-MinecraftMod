# Race Forms (project 1 of 3): design

Branch `feature/race-forms` from `feature/repo-cleanup` @ c658a818. Rules reserved: **R420-R429** in `docs/superpowers/specs/SPECIES-RULES.md` (highest used anywhere today is R396 on this line and R397 as 20e's start; R420 leaves 20e room). Follows `required-mods-rule.md`; the three gating known lists stay empty. Owner decisions are recorded here as decided; nothing in section 1 is open. Race inventory (454 races, ~24 families) and the Bone Golem facts: memory file `reference-tensura-race-inventory-2026-12-05.md` (read from jars with javap, never run).

Projects 2 (Mimicry) and 3 (copied abilities) are out of scope. Project 2 reuses the body-render service of section 6; that is why it is built as a service, not as race code. Full new models for the ~80 races with no mob are out of scope: they get "pieces" only.

## 1. What the owner decided

A Tensura player looks like their race, and reaches a human-like form the way the show does, or through a rite where the show gives none.

- **True form** changes the look, the hitbox and the eye height. The player keeps hands and items. Armor is hidden (it still protects) on non-humanoid forms. Held items are drawn at a fixed spot on creature models.
- **Families with a creature mob** (Tensura or an addon) are drawn Morph-style: a hidden client-side copy of the mob mirrors the player's position, rotation, pose and limb motion every frame and is rendered in the player's place. Only the idea comes from iChun's Morph (LGPL); the code is our own. **Families with no mob** get a "pieces" layer on the player (horns, wings, tails, fur or scales): simple shared parts with placeholder textures made by a script under `tools/art/`, for the owner's approval.
- **Size** is Tensura's: races are already sized through `Attributes.SCALE` (slime -0.75, orc +0.5 ...). We reuse it and add hitbox or eye height only where a form's mob shape needs it (wolf, slime).
- **Step aside** for Kumodesu's taratect races (its `TaratectLayer` draws them), for Werewolves forms while transformed, and for Vampirism's Disguise.
- **Coverage:** all 454 races. Family membership is a data table (race id to family); a registry-pattern fallback is the last resort; a race that is in neither changes nothing, so an addon update cannot break anything.
- **One route to a human-like form per family** (section 4). Show routes need no Enchanted; the family rites are Enchanted rites. A naming-route family also has its rite, slower and dearer. Already human-looking families (human, elf, dwarf, merfolk lines, restricted humans, vampires and bloodfiends, our 9 apex races, harpy, tengu) change nothing. Divine, saint and deity tiers use their family's route at a higher cost.
- **Passing as human:** in human form villagers trade, human NPCs and hunters treat the player as human. Race bonuses are **10% lower** in human form; true form keeps full strength.
- **Switching** only from the hub Profile page's Appearance button: a "Race form" section with true and human form side by side with a preview, the current form, and for a locked form its unlock route. **30 seconds** between switches. No skill-wheel entry. Family catches still apply (a full moon, for wolves).
- **Without Enchanted** the rite-route families stay in true form (a feature whose mod is absent is hidden, not shown disabled); Tensura's own routes still work. The whole feature needs Tensura.

## 2. Where it lives, and why

**A new part `raceForms`** (`Part.RACE_FORMS`, config key `raceForms`, class `parts/raceforms/RaceFormsPart`), `requiredMods = [tensura]`, no required parts.

- *Why not `speciesTensura`:* it needs Vampirism and Enchanted as well, and the feature does not. A Tensura-only server must still get race looks and the Tensura routes.
- *Why not `enchantedTensura`:* it needs Enchanted, which the show routes, the look and the pass-as-human rules do not.
- *The rites* are the one piece that needs Enchanted and Tensura and not Vampirism, so they go in **`enchantedTensura`** (`parts/enchantedtensura/rite/FormRiteFactory`, one factory, eight rite files). Their JSON carries `part_enabled enchantedTensura` **and** `part_enabled raceForms` (the list is AND-ed), because the rite needs the form service. The factory codec is registered by `enchantedTensura` whether `raceForms` is on or off; with it off the rite files do not load.
- *The hub piece* lives in the `supernatural` part's client hub (its `anyOf` already includes Tensura) and talks to `raceForms` only through seams in `shared/raceform/` (vanilla types only), like `HumanLikeBlood` and `EclipseFeed`.
- *Saved data* is registered by core (`shared/raceform/RaceFormSaved`, called from `AlwaysRegistered`) whether the part is on or off.

Layout (pure rules in core so they are plain unit tests):

| Package | Holds |
|---|---|
| `core/raceform/` | `RaceFamily`, `FamilyTable` (parse, resolve, fallback), `FormRoute`, `FormRules` (available forms, switch rule, cooldown), `HumanBonus`, `FormCost`, `PassAsHuman`, `FormState`, `FormView` + codecs. No game classes. |
| `shared/raceform/` | `RaceFormSaved` (attachments), `LooksHuman` (seam), `FormClientView` (client holder the hub reads). Vanilla types only. |
| `parts/raceforms/` | `RaceFormsPart`, `RaceFormsConfig`, `FamilyLoader` (data reload), `FormService` (server), `routes/` (Tensura-driven routes), `catch/` (Moon-Bound, Feast, Carved Body, Shrink), `net/FormNet`, `aside/` (Werewolves, Disguise), `mixin` for dimensions, `client/` (body render, pieces, look assets), `gametest/`. |
| `parts/enchantedtensura/` | `rite/FormRiteFactory`, `item`/`block` for the Cocoon, rite JSON, lang. |
| `parts/supernatural/client/hub/` | the Appearance panel and its Profile wiring. |

## 3. Data

**Family table** (server data, reloaded): `data/supernaturalbloodlines/race_forms/<source>.json`, one file per source mod (`tensura`, `kumodesu`, `mysticism`, `ascension`, `horizons`, `stextras`, ours), each with a `neoforge:mod_loaded` condition for its mod (the `tensura` file with `part_enabled raceForms`). Keys: `families` (id to definition) and `races` (race id to family id, optionally `{family, tier, creature}`).

A family definition: `look` (`creature` | `pieces` | `addon` | `none`), `route` (a `FormRoute`, section 4), `dims` (optional `width`, `height`, `eye`), `renders_itself` (Kumodesu taratects: no draw from us), `human` (`unchanged` for the families that already look human). `tier` 1 normal, 2 saint, 3 divine or deity; the fallback guesses it from the id (`saint`, `divine`, `deity`) only when a race has no row.

**Fallback by registry pattern** (`FamilyTable.fallback(raceId)`): ordered list of `(namespace?, regex, family)` in `race_forms/fallback.json`, applied only to a race with no row, and logged once per race. A race that matches nothing = no change.

**Look assets** (client): `assets/supernaturalbloodlines/race_forms/looks.json`, family id to `{creature: "<entity type id>"}` or `{pieces: [...]}`, plus a held-item spot `{x,y,z,rot}` and optional per-race creature overrides. A missing entity type falls back to pieces or to nothing. The server never sends a look; it sends only the **FormView**.

**FormView** (what everyone near the player may know): `family` (string), `form` (`TRUE` | `HUMAN`), `dims` (three floats or none). Synced to every player that tracks the owner.

**FormState** (private, saved): `current` (default TRUE), `switchedAt` (game time), `humanUnlocked` (set of route ids that opened it: `rite:moon_bound`, `skill:beast_transformation`, `golem` ...), `anchor` (Carved Body's tree: dimension and position, or none). Sent only to its owner.

## 4. Routes, one per family

A `FormRoute` is one of: `EVOLUTION(raceId...)` (the evolved race simply looks human, so there is no switch; the Race form section says "Reach <race>"), `POSSESSION` (human form while the player is in a Bone Golem body), `SKILL(skillId)` (the human form is unlocked while the skill is owned), `RITE(riteId)`, or `NONE` (unchanged family). A family has one **primary** route and may list a **slow** rite (`slow`) for naming-route families. The rite cost is multiplied by tier (section 8).

| Family (inventory) | Look | Primary route | Slow rite |
|---|---|---|---|
| slime (5) | creature `tensura:slime`, dims low and wide | RITE Shed Skin (one fixed human shape until Mimicry) | |
| goblin (4) | creature | EVOLUTION hobgoblin line | Second Shape |
| ogre / oni / kijin (14) | pieces (horns) | EVOLUTION kijin line | Second Shape |
| orc (6) | creature (tusks kept in human form) | RITE Feast | |
| lizardman / dragonewt (8) | creature | EVOLUTION dragonewt | Second Shape |
| dragon / wyrm / wyvern / serpent / dragonoid (~43) | pieces; serpents with a mob use it | RITE Second Shape (no jar has a Concealed Form skill) | |
| wolf (38) | creature `tensura:direwolf`, dims for a wolf | RITE Moon-Bound | |
| beastfolk / harpy / tengu (13) | unchanged | NONE | |
| kobold / fox / kitsune / frog / monkey (27) | pieces | SKILL Beast Transformation (kitsune, monkey king); others RITE Second Shape | |
| insects (72) | creature per race (ants, wasps, centipede, moths) or pieces | RITE Cocoon | |
| spider / taratect / arachne (24) | `addon` for Kumodesu taratects (we step aside); creature for Tensura spiders | SKILL Humanification (Kumodesu, made to work) | |
| spirit / elemental / wisp / djinn (21) | creature (ifrit, sylphide, undine, gnome); spirit form drawn instead of Tensura's invisibility | POSSESSION | |
| angel / fallen / phantom (27) | pieces (wings, halo) | POSSESSION | |
| daemon / devil / doll (11) | creature | POSSESSION | |
| undead (27) | creature (skeleton, zombie humanoids) | RITE Flesh | |
| vampire / bloodfiend (9) | unchanged | NONE | |
| sculk (13) | pieces | RITE Second Shape | |
| giant / golem / construct (12) | creature (golem) | RITE Shrink (size goes, race stays) | |
| plant (5) | pieces | RITE Carved Body | |
| phoenix (9) | pieces (wings) | RITE Second Shape | |
| chimera (29) | pieces | RITE Second Shape | |
| beholder / gazer (6) | pieces (eye) | RITE Second Shape | |
| human-like lines (~22) | unchanged | NONE | |
| our apex (9) | unchanged | NONE | |

**Possession** (Tensura): the human form is the player's own body while Tensura's `BoneGolem` race flag is set (they possess a golem); out of the body, spiritual form draws the family's creature instead of invisibility. The golem's material still caps power as Tensura does; we add no cap.

**Skill routes**: owning the skill unlocks the human form; the switch is still the hub button (no skill press). Humanification, an empty stub in Kumodesu, becomes meaningful only as this unlock (the spike checks it can be hooked without a mixin; if not, ownership of the stub alone is the unlock and the skill description says so).

## 5. Switching

Hub only. `FormRules.canSwitch(state, unlocked, now, cooldown, catches)` answers `OK` or a reason: `LOCKED`, `COOLDOWN` (seconds left), `MOON` (Moon-Bound, section 7), `GOLEM` (Possession families switch by body, not by button), `NO_FORM` (unchanged family), `OFF` (setting off). The server is the only judge; the client shows what the server last said. **Cooldown 600 ticks** (30 s, setting `switch_cooldown_ticks`), measured from `switchedAt`. A forced return (full moon, lost tree) does not start the cooldown. Death, a race change and a race reset recompute the family and keep `humanUnlocked` only for routes still valid for the new family (a goblin who evolves has nothing to switch).

## 6. The look

**Body render service** (`parts/raceforms/client/body/`, reusable by Mimicry): `BodyRender.setBody(UUID player, ResourceLocation entityType, @Nullable CompoundTag variant)` and `clear(UUID)`; it owns one hidden client-side `LivingEntity` copy per player, created on first use and dropped when the player leaves tracking range or the type changes. Each frame (`RenderPlayerEvent.Pre`, cancelled, then the copy drawn through `EntityRenderDispatcher` at the player's interpolated position) a thin **`PoseMirror`** copies position, `yRot`, `yBodyRot`, `yHeadRot`, `xRot`, pose, sneaking, sprinting, swimming, on-ground, `walkAnimation` (position and speed), `swingTime`, `hurtTime`, `deathTime`, `tickCount`, delta movement, in-water and fall-flying. The delta movement is the distance the player covered in the last tick (position minus `xo/yo/zo`), because the copy is never ticked and GeckoLib reads the entity's delta movement, not its walk animation, for `isMoving` (Tensura's walk, run and jump clips hang on it); another player's own delta is 0 on a client. Vehicle and passengers are not mirrored: the copy is never added to the world and cannot ride or carry a rider. The list of fields is a plain table that a unit test pins; the copy and the draw are the only untestable lines. Armor is hidden because the player model is not drawn (the player's armor still protects; nothing is equipped on the copy). Held items are drawn after the copy at the family's spot from `looks.json`. First-person hands keep the player's arm (not verified).

**Pieces layer** (`client/pieces/PiecesLayer`): a `RenderLayer` added to the two player renderers; a fixed set of shared parts (`horns_small`, `horns_large`, `wings_feathered`, `wings_leather`, `tail_fox`, `tail_lizard`, `tail_wolf`, `fur_overlay`, `scale_overlay`, `halo`, `eye_stalk`, `wolf_eyes`, `tusks`) and one texture each. Textures are generated by `tools/art/race_form_pieces_placeholder.py` and are placeholders until the owner approves art.

**Hitbox and eye height:** `Attributes.SCALE` from the race stays the base. Where a family has `dims`, a listener on NeoForge's `EntityEvent.Size` (fired by `Entity.refreshDimensions`, no mixin) reads the synced FormView on both sides. In human form the dims and the race's own scale offset are replaced by the normal player ones (Shrink, and every family when human).

**Step aside** (`aside/`): `renders_itself` families draw nothing from us; a player transformed by Werewolves, or with Vampirism's Disguise active, is not redrawn. These two checks reference other mods' classes, so each has an allow line in `mod-refs-allow.txt` whose guard is the `isLoaded` of that mod.

**Client rendering is not verified here (no client in the build).** The plan keeps render code thin and tests the rules, the table and the field list; the owner checks the look in game.

## 7. Rites, catches, costs

Eight rites in `enchantedTensura`, all **open** in `RiteUnlockTable.OPEN` (known to everyone who has the book; the factory refuses a caster whose family is wrong with its own refusal line). Each unlocks the human form for the caster's family and sets `humanUnlocked += rite:<id>`.

| Rite | Family | Catch |
|---|---|---|
| Moon-Bound | wolves | human form has wolf eyes, counts as werewolf-like for packs, and is forced back to wolf form from dusk of every full moon until dawn (`MoonRule`) |
| Feast | orcs | tusks kept; hunger exhaustion x`feast_hunger_factor` (1.5) in human form |
| Cocoon | insects | the rite makes a Cocoon block; sleeping one night in it (through to morning) unlocks the form |
| Carved Body | plants | ties the body to a home log within 6 blocks of the circle; if that block stops being a log the body is lost: human form locked, current form true |
| Flesh | undead | none (the race and its undead treatment stay) |
| Shrink | giants, golems | human form removes the race's scale, nothing else |
| Shed Skin | slime | one fixed human shape (placeholder skin) until Mimicry |
| Second Shape | chimera, beholder, phoenix, sculk, misc beasts, dragons without the skill | generic |

A naming-route family may perform the rite of its flavour (Second Shape) as a slower path. **Cost:** altar power from the rite JSON, plus a Tensura EP cost taken from the caster: `FormCost.ep(base, tier, slow)` = `base * tierFactor(tier) * (slow ? 2 : 1)`, `tierFactor` 1, 2, 4. Numbers are the lead's guesses, kept in settings and in `docs/balance.md`. The rites follow `BrokenLineRiteFactory`'s shape (refusal to the caster, ingredients returned) and the Magicule Offering rite's way of taking EP.

## 8. Passing as human and the bonus

One class, `core/raceform/PassAsHuman`, with two entry points: `looksHuman(raceHumanLike, form)` (true when the race is human-like or the form is HUMAN) for what people **see**, and the existing race check for what a body **is**. The seam `shared/raceform/LooksHuman` is what villager trade, human NPC reactions and hunter sensing call; the spike lists every existing site (the `SpeciesEligibility.HumanLikeCheck` seam, `TurningHandler.isHumanLikeBlood`, `HumanLikeBlood`, `GroupTypes`/`BrotherhoodFit` inputs, `PotentialChooser`, the supernatural task detectors) and sorts each as *perception* (uses `looksHuman`) or *biology* (stays on the race: taking a species, being turned). **Race bonuses**: in human form the race's positive attribute modifiers are scaled to 90% (`HumanBonus.scale`, setting `human_form_penalty` 0.10); true form is untouched. The spike names which modifiers those are.

## 9. The Appearance panel

`ProfileActions` gains `Viewer.raceForm` (read from the client's own synced FormView, so no hub protocol change) and `Kind.OPEN_APPEARANCE`. When the viewer has race forms, the Appearance button opens a hub-owned Appearance panel: the **Race form** section (true and human form side by side with a preview, the current form, switch buttons with the reason the server last gave, the unlock route of a locked form in words) and links to Vampirism's and Werewolves' own screens as before. Without race forms (Vampirism-only, Werewolves-only, or the part off) the button opens exactly what it opens today. Vampirism's screen is Vampirism's class and cannot be extended, which is why the panel is ours.

## 10. Required mods, per feature

| Feature | Needs | Part | Guard |
|---|---|---|---|
| Family table, FormView, FormState, pure rules | none | core | none |
| Saved attachments | none | core (`AlwaysRegistered`) | always registered |
| Form service, Tensura routes, sizing, bonus | tensura | raceForms | the part |
| Possession route | tensura | raceForms | the part |
| Kumodesu Humanification, other addons' families | tensura + that addon (data only) | raceForms | `neoforge:mod_loaded` in the family file |
| Body render, pieces | tensura (client) | raceForms | the part's client registration |
| Step aside: Werewolves, Disguise | werewolves / vampirism, optional | raceForms | `isLoaded` + allow line |
| Pass as human (seam) | none to call; Tensura to set it | shared / raceForms | default = race only |
| Rites, Cocoon block | enchanted + tensura | enchantedTensura (+ raceForms data) | the two `part_enabled` |
| Appearance panel | tensura (for the section) | supernatural client | `VisibleGatingTest` tables |
| Pack kin (wolf human form) | werewolves for packs | species / groups seam | seam default false |

## 11. Saved data and protocol

`race_form` (FormView) and `race_form_state` (FormState) are attachments registered by `RaceFormSaved` from `AlwaysRegistered`, whether the part is on or off. With the part or Tensura off nothing reads them and a world keeps them; GameTests pin each field. One optional payload channel `raceforms` (state to owner, switch request to server); the FormView rides the attachment sync. **CHANGELOG:** a new attachment, a new optional channel and a new part: operators update client and server together; an older jar drops the attachments as unknown ids.

## 12. Rules reserved (written in `SPECIES-RULES.md` by the docs task)

R420 families and the table; R421 forms and routes; R422 switching; R423 look, hitbox, armor, held items; R424 bonus; R425 passing as human; R426 rites and cost; R427 catches; R428 step aside and the Enchanted-less server; R429 saved data, privacy and dormancy.

## 13. Verification

Pure rules: plain unit tests first. Server behaviour: GameTests, including the Tensura-driven routes, the cooldown, each catch, dormancy of each saved field, and the rites' refusals. `CI=true ./gradlew test --rerun-tasks` after every task; the full GameTest matrix (`verify.sh`) at the end, stopped on the first failure and fixed against one set with `tools/ci-gametest.sh`; strict `LogCheckMatrixTest`. No render claim is made without a client.

## 14. Open questions: answered by the spike

The spike is `2026-12-05-race-forms-spike.md` (S1-S10, read from the jars and the patched NeoForge sources, nothing run). What it settled, and what it changed:

- **No mixin for the hitbox.** NeoForge 21.1.265 fires `EntityEvent.Size` from `Entity.refreshDimensions`, and `Entity.eyeHeight` follows the result. Section 6's "mixin on the player's dimensions" becomes an event listener on both sides.
- **No "Concealed Form" skill exists** in any of the six jars. The dragonoid family takes the Second Shape rite (section 4 table); `tensura:beast_transformation` and `tensura_kumodesu:humanification` are the only skill routes.
- **Humanification can be answered without a mixin**: ManasCore's `SkillEvents.ACTIVATE_SKILL` carries the skill instance; ownership alone is the unlock.
- **Spirit form needs no override**: Tensura's invisibility is `Entity#isInvisible` of the player, `RenderPlayerEvent.Pre` still fires for it, and a hidden copy has its own visibility. The draw rule is ours; the `FormView` carries no spirit flag.
- **Possession has no destroy or reset event**: the golem flag is `ManasRaceInstance.getTag().getBoolean("BoneGolem")`; the route polls every 20 ticks and refreshes on clone and respawn.
- **Race bonus** is `ManasRace.getAttributeModifiers()` (templates); the penalty is one transient modifier per operation, size (`Attributes.SCALE`) excluded.
- **Perception sites**: every existing human-like site in our code is biology and stays on the race; the perception sites are Tensura's Falmuth Knight and Hinata (race tag `human_like`), handled by a `LivingChangeTargetEvent` listener. Nothing gates villager trading or hunter sense by race today.
- **Pack kin** is two lines in `Groups.java` (47 and 59), built against the merged 20e code.
- The addon data files are named after their mod ids (`tensurahorizons`, `tensura_kumodesu`).

## 15. Lead decisions on the plan author's notes

- The perception/biology split is accepted: perception sites (human NPCs, villagers, hunter sense) use "looks human now"; biology sites (taking a species, being turned, blood, group membership, hunter potential) stay on the race.
- The Appearance panel is hub-owned and opens from the existing Profile Appearance button for players who have race forms; it also offers the Vampirism and Werewolves appearance screens when those mods are present. A Vampirism-only or Werewolves-only player keeps today's button behaviour.
- Family rites are in the open rite list; the factory refuses the wrong family, and the refusal goes through `RiteTell` so it names the reason.
- Plan 20e is already merged in this base (386b4ce9 is an ancestor of c658a818); the pack-kin hook is built against the current Groups code.
