# Possession and body-takeover audit (2026-12-19)

Scope: every skill or mechanic in the pack's Tensura jars that puts a player into another creature's body. Jars read with `javap -c -v`, from
`C:\Users\caiom\curseforge\minecraft\Instances\OFA - Holy Packs\mods`:
tensura-neoforge-2.0.1.5, Tensura_Horizons-0.31, tensura_kumodesu-neoforge-2.0.3 (HOTFIX2), rezero_tensura-2.0.0, tensura_rebalanced_combined-3.2.18,
tno_tensura_extras-1.0.3, tensurauniquemonsters-neoforge-1.0.2, artifact-x-tensura-1.2.1, infinity-stones-tensura-1.3.4.

How the list was built: a string and constant-pool search of every class for `possess`, `takeover`, `parasit`, `PossessionSkill`, `IntrinsicSkills.POSSESSION`, and
for classes that call both `teleportTo` and `discard`/`kill` together with a body-like word (`body`, `corpse`, `vessel`, `host`, `puppet`). Each hit was then
read in bytecode.

[V] = verified from bytecode or a test. [I] = inferred.

## Summary

| # | Mechanic | Mob after | Mob type and NBT kept on the player? | Player | Race changed? | Who draws it today | Our renderer before this branch |
|---|----------|-----------|----------------------------------------|--------|---------------|--------------------|---------------------------------|
| 1 | Tensura **Possession** (intrinsic skill, `PossessionSkill.possess`) and **Possession** magic (`PossessionMagic`, calls the same `possess`) | hurt for 10x its max health and dies normally (removed after its death animation); `die()` + `discard()` only if the hurt is refused [V] | no: only its stats, skills and effects are copied [V] | teleported to the mob, leaves spiritual form, stays a normal player [V] | no (race attribute modifiers re-applied) [V] | nobody: the player is drawn as a player [V] | draws the race form (body or pieces); the possessed mob is missing [V] |
| 2 | Tensura Possession into a **Bone Golem** | killed as in 1 [V] | no: only the race flag `BoneGolem=true` [V] | as 1 | no [V] | nobody | the human form (`PossessionRoute.inGolemBody`), unchanged by this branch [V] |
| 3 | Tensura Possession into **its own clone** (the body left behind by `summonBody`) | discarded, inventory copied back [V] | no [V] | back in their own body [V] | no | nobody | race form, which is right [V] |
| 4 | Tensura **Body Double** (extra skill) | the clone stays; control moves between the player and their own clones [V] | no | teleported into the clone's place [V] | no | nobody | race form, which is right (it is their own body) [I] |
| 5 | Re:Zero **Sloth / Witch of Sloth – Spirit Possession** (`SlothSkill.onDeath`, `WitchOfSlothSkill.onDeath`) | on the player's death: the nearest living entity within 20 blocks is hurt for 9999 and discarded [V] | no [V] | teleported to it, healed to full, death cancelled [V] | no [I] | nobody | race form; the mob is missing [I] |
| 6 | Infinity Stones **SoulNet possession**, mode `MOB` (`Possession.startMob`) | stays alive, NoAI, no gravity, driven by the player's input [V] | no: the session lives in a static map; the origin is in the player's persistent data `infinity_possess_origin` [V] | invisible, invulnerable, no gravity ghost teleported onto the mob every tick [V] | no | the mob draws itself (it is the real mob); `SoulClient.hideGhost` cancels `RenderLivingEvent.Pre` for every ghost id and `SoulClient.hand` cancels the first-person hand [V] | nothing of ours: the ghost is invisible, so `BodyChoice` gives `NONE` [V] |
| 7 | Infinity Stones SoulNet, modes `SPECTATE` and `CONTROL` (another player) | the other player stays a player (a puppet) [V] | no | ghost, as 6 | no | the puppet player is drawn as themselves (with their race form) [V] | correct: the puppet's own form [I] |

Not body takeovers (read and ruled out):

- Infinity Stones `PuppetStrings` (mind): strings on up to N mobs that pull them; no body change [V].
- Infinity Stones `SoulKit.Corpse`: a record of where something died (type, position, time, max health, yaw) for soul skills; nothing is possessed [V].
- Infinity Stones `AstralProjection`: the player leaves their body with a hitbox entity behind; no other creature [V].
- tno_tensura_extras `DiabloSkillController.nextTakeover`/`takeoverRange`: Diablo the NPC's own AI timer; no player involved [V].
- Tensura_Horizons `AstralChimeraRace`, `EmpyreanChimeraRace`: these races are granted Tensura's Possession skill; it is mechanic 1 [V].
- Tensura `LesserDaemonRace`, `DemonSlimeRace`, `TensuraEntityExistenceData`: grant or reference the same Possession skill; mechanic 1 [V].
- Re:Zero `MelancholyAndVaingloryHandler`, `BlessedSkillHandler`: teleport or "possess" in text only; no body [V].
- tensura_kumodesu, tensura_rebalanced_combined, tensurauniquemonsters, artifact-x-tensura: no possession or takeover code found [V].

## Details

### 1. Tensura Possession (`io.github.manasmods.tensura.ability.skill.intrinsic.PossessionSkill`)

- `canPossess(target, player, skill, …)` refuses invulnerable targets, the `tensura:no_possession` tag, the `tensura:spiritual` tag, a target in bat mode,
  a target in spiritual form, and stronger targets; the Bone Golem is a special case [V].
- `possess(instance, player, existence, target, a, b)` [V]:
  1. fires `TensuraEntityEvents.POSSESSION_EVENT.invoker().possess(target, player)`; a `false` result stops it with "activation failed";
  2. `ServerPlayer.teleportTo(level, target.x, y, z, target.yRot, target.xRot)`;
  3. `copyStatsAndSkills(target, player, a, b)` and `CloneEntity.copyEffects(target, player)`;
  4. an owned `CloneEntity`: its inventory is copied onto the owner and its owner reset (mechanic 3);
  5. `existence.setSpiritualForm(false)`; race attribute modifiers re-applied; a Bone Golem target sets the race tag `BoneGolem=true`;
  6. the target gets `skipDropExperience` and `hurt(soul_scatter, maxHealth*10)`; only when that hurt returns false does it get `die(…)` and `discard()`.
     So right after the call the target is dead but usually not yet removed (a GameTest showed `isRemoved()` false, `isAlive()` false).
- Nothing about the target's type or NBT is written anywhere: no capability, no attachment, no race tag except `BoneGolem` [V].
- Leaving the body (`turnSpiritual`, Possession pressed with no target) summons a `CloneEntity` of the player as the empty body (`summonBody`) and sets
  spiritual form [V].
- Rendering: Tensura has no renderer or layer for a possessed body; a possessed player is drawn as a player [V] (no class in the jar references
  `RenderPlayerEvent` with possession, and the player is an ordinary visible player after step 5).
- Our renderer before: the race view (`FormView`) is computed from the race only, so a daemon that possessed a zombie was drawn as the daemon look [V]
  (`FormService.compute`).

### 2. Bone Golem

- The golem is a real mob (`HumanEntityTypes.BONE_GOLEM`, variant textures `textures/entity/golem/bone/bone_golem_<material>.png`) [V], but Tensura kills it on
  possession and keeps only the race flag `BoneGolem` [V]. `DeathHandler` and `ResetScrollItem` clear the flag via `BoneGolemVariant.removeBoneGolemFromRace` [V].
- So Tensura does not store a golem mob. Our new capture would be able to keep one; this branch leaves the golem on the existing route (human form) and
  asks the owner (see the report).

### 5. Re:Zero Spirit Possession

- `SlothSkill.onDeath(instance, entity, source)` and `WitchOfSlothSkill.onDeath`: when the skill is in the active preset, the player's death picks the nearest
  living, non-player entity within 20 blocks, `teleportTo`s onto it, `setHealth(getMaxHealth())`, `target.hurt(genericKill, 9999)`, `target.discard()`, and
  shows "Spirit Possessed: <name>" [V]. No data is stored [V].

### 6. Infinity Stones SoulNet

- `Possession.startMob(player, mob, …)`: records `mobNoAi`/`mobNoGravity`, writes `infinity_possessed_noai` in the mob's persistent data, sets NoAI, clears its
  target, then `begin` stores the origin (`dim`, `x`, `y`, `z`, `yaw`, `pitch`, `inv`) in the player's `Rules.data` under `infinity_possess_origin`, puts the
  session in `SESSIONS`, adds the player to `GHOSTS` and calls `ghostFlags` (`setInvisible(true)`, `setInvulnerable(true)`, `setNoGravity(true)`) [V].
- `follow` teleports the ghost to the mob each tick; `release` restores the mob and sends the player home [V].
- Client: `SoulNet.State(mode, entity, name)` with `SPECTATE`, `CONTROL`, `MOB` [V]; `SoulClient.hideGhost` cancels every ghost's living render,
  `SoulClient.hand` cancels the hand while active, `camera` moves the camera to the body [V]. The addon draws the body; ours must only stay out of it,
  which `BodyChoice` already does for an invisible player [V].
