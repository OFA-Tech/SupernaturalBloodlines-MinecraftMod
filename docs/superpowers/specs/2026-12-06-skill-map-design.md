# The skill map (design, owner decisions 2026-12-06)

Branch `feature/skill-map` (from main 10ea7b90). Status: design approved by the owner 2026-12-06 (section 17); implementation plan in `docs/superpowers/plans/2026-12-06-skill-map.md`. Owner: "instead of Vampirism's own skill screens, one skill map of our own" (inspiration: Path of Exile's passive tree, Enshrouded's skill tree, the Infinity Stones mod's tree screen). Owner decisions (2026-12-06): the map is for **every player**; it holds Vampirism's skills and actions (vampire and hunter), Werewolves' skills, and our own Supernatural skills; every node says which **kind of skill point** buys it; the screen shows the player's **credits of each kind** (e.g. "Vampire 3 · Werewolf 5 · Supernatural 2"); Vampirism's and Werewolves' own skill screens open our map instead (as the Appearance Studio replaced their appearance screens). Approach chosen (lead's pick, owner OK): **our map as one screen over each mod's own skills** (section 9).

Marks: "(lead's pick)" is a call of mine the owner may change; "(unverified)" is something I read but did not run. Everything about the two mods comes from `javap`, a file listing and data JSON of `Vampirism-1.21-1.10.13.jar` and `Werewolves-1.21-2.0.3.4.jar` (nothing was run in a game).

## 1. Intent

A player today meets three skill systems in three places: Vampirism's advancement-style screen (its key, or the Other mods badge; for a hybrid after R520 a chooser between two of them), the hub's Skills page (our S-* skills, our SP), and, for Werewolves, the same Vampirism screen with a different tree. Each pays with a different point, and none shows the others. The owner wants one place, readable at a glance, that looks like the big skill maps: a canvas you drag and zoom, regions per class, glowing paths for what you own, a side panel that tells you what a node does and what it costs, and one line saying what you can spend.

## 2. Goals, non-goals, anti-goals

**Goals**
1. One screen for every player (human to tribrid) that shows every skill and action node of the mods that are installed, ours included.
2. Every node says which point kind buys it and its cost; the header shows the credits of each kind the player can ever hold.
3. Unlocking a Vampirism or Werewolves node goes through **that mod's own rules and save** (costs, prerequisites, points, locking), so a player's existing skills carry over untouched.
4. Hybrids, Original hybrids and tribrids see their vampire and werewolf sides together (builds on R520-R523).
5. Vampirism's and Werewolves' skill screens open the map instead; their keys and menu buttons keep working.
6. An unlocked action node is usable from our wheel and slots (the hybrid-actions work, section 10).
7. Required-mods rule: a region of an absent mod does not exist; the map with no linked mod is just our region.
8. R339-style secrecy: the map shows the player's own state only.

**Non-goals (v1)**
- Moving existing players to a new point system or rebalancing costs.
- Changing any cost, prerequisite or effect of a Vampirism or Werewolves skill.
- Vampirism's **refinements** (accessory items with refinement sets; `SkillHandler.refinementItems`, `equipRefinementItem`): they are not nodes. Their screen stays as is (the container screen). Recorded, not built.
- Editing their trees (adding nodes to their registry) or adding nodes of ours into their skill handlers.
- Respec for our own S-* skills (none exists today; see section 8).
- A map for the Tensura skills of Tensura itself.

**Anti-goals** (things the map must never do)
- Never show or send anything about another player (R339): no "players with this skill", no online counts.
- Never reveal a hidden gene (Ripper, see `2026-12-02-ripper-gene-design.md`): no node, region, tooltip, filter or search result may exist only for a hidden gene, and the preview regions are identical for everyone.
- Never grant a skill by writing the other mod's save directly when its handler API can do it (no `enabledSkills.add`).
- Never crash or lose saved data when a mod is absent: our saved fields stay dormant (rule 5 of `required-mods-rule.md`).

## 3. How Vampirism 1.10.13 defines skills (findings)

### 3.1 Data-driven trees (datapack registries)
Everything below is JSON in the jar, so a map can read it at runtime (and a datapack or a modpack can change it).

| File | Content |
|---|---|
| `data/vampirism/vampirism/skill_tree/{vampire,hunter}/{level,lord}.json` | One tree: `display` item, `name`, `faction`, `unlock_predicate` (`type_specific: vampirism:player_faction`). Four trees: vampire level, vampire lord, hunter level, hunter lord. Java: `ISkillTree` (`faction()`, `unlockPredicate()`, `name()`, `display()`). |
| `.../vampirism/skill_node/<faction>/<name>.json` | One node: `{"skills":[ids]}`, plus an optional list of **locking nodes** (not used by any shipped node; every shipped file has only `skills`). 57 node files: 28 hunter, 29 vampire. Java: `ISkillNode` (`skills()`, `lockingNodes()`, `containsSkill`). |
| `.../vampirism/configured_skill_tree/<tree>.json` | The **shape**: `{"skill_tree": id, "node": rootNode, "children": [ {"node": id, "children": [...]} ]}`. A strict tree: one parent per node. Vampire level is a trunk (`level_root` → `skill2` night vision → `skill3` regeneration → `skill4` fledgling) that forks into three limbs (offensive 1-6, defensive 1-7 with a side fork at 3 and at 5, utility 1-6 with the extra `util15` hissing). Java (**not API**): `entity.player.skills.SkillTreeConfiguration` and `SkillTreeNodeConfiguration` (`node()`, `children()`, `elements()`, `elementCount()`). |
| `data/vampirism/tags/vampirism/skill_tree/{faction,type}/*.json` | Tags grouping trees by faction and by type (level/lord). |

- **Skills** live in the registry `vampirism:skill` (`VampireSkills`, `HunterSkills`, registered in code). `ISkill`: `getName()`, `getDescription()`, `getSkillPointCost()` (**cost is in code**, not data: vampire skills cost 1-3, root skills 0), `getFaction()`, `allowedSkillTrees()`, `onEnable/onDisable`. Subclasses seen: `SimpleVampireSkill`/`VampireLordSkill` (attributes, toggles), **`ActionSkill`** (`getActionID()`, `action()`; implements `IActionSkill`) for the skills that give an action.
- **Nodes with two skills** (12 of the 57: vampire `defensive2` speed or attack speed, `defensive5` damage or jump, `defensive6`, `util2` less sun damage or water resistance, `lord_skill3`; hunter `weapon1`, `weapon3`, `alchemy4`, `alchemy5`, `potion2`, `potion3`, `lord_3`) are **either-or**: `SkillHandler.canSkillBeEnabled` returns `OTHER_NODE_SKILL` when another skill of the same node is enabled. `ISkillHandler$Result` is the full list of reasons: `OK, ALREADY_ENABLED, PARENT_NOT_ENABLED, NOT_FOUND, NO_POINTS, OTHER_NODE_SKILL, LOCKED_BY_OTHER_NODE, LOCKED_BY_PLAYER_STATE`.
- **Locking nodes** (`LOCKED_BY_OTHER_NODE`, `SkillHandler.isSkillNodeLocked`) are the exclusive-branch mechanism of the API. **No shipped node uses it**, but the map's node model must carry it, because a datapack or another addon can (section 6.1).
- **Unlock rule** (bytecode of `SkillHandler.canSkillBeEnabled`): refused while the Oblivion effect is on the player (`LOCKED_BY_PLAYER_STATE`); already enabled; the node is locked by another node; for a non-root node, **the parent node must have an enabled skill** (`isNodeEnabled(parent)`); `getLeftSkillPoints() >= cost`; and no other skill of the node is enabled. A root node needs no parent. The root skill (`vampirism:vampire`, cost 0) is enabled when the tree is unlocked (`updateUnlockedSkillTrees`).
- **Unlock/reset packets:** `network.ServerboundUnlockSkillPacket(ResourceLocation skillId)` names **no faction**, so it always lands on the sender's *current* faction player (`ServerPayloadHandler.handleUnlockSkillPacket`); a sync follows. Reset is `ServerboundSimpleInputEvent(RESET_SKILLS)` for the current faction player only; per the 2026-12-06 hybrid spec it eats an Oblivion potion unless creative (unverified again here). `ServerboundRequestSkillTreePacket` asks the server for the tree data; `ClientboundSkillTreePacket` sends the `SkillTreeConfiguration` list (the shape) to the client; `ClientSkillTreeData` holds it.
- **Points:** `SkillHandler.getLeftSkillPoints = max(0, sum(provider.getSkillPoints(factionPlayer)) - sum(cost of enabled skills))`. Providers are the public registry `SkillPointProviders` (API): `vampirism:leveling` = `(level-1) * skillPointsPerLevel` (balance config), `vampirism:lord_leveling` = `lordLevel * skillPointsPerLordLevel`, and `config_unlock_all`. `getLevel()` is the level in the **current** faction only (0 otherwise), which is why a hybrid's `VampirePlayer` handler had 0 points until R521 added `hybrid_vampire_side`. A faction's level tree and lord tree **share one pool** (the handler sums all providers).
- **Hunter:** same classes, `HunterSkills`; hunter points come from the hunter level. Hunter skills are mostly crafting and brewing unlocks and passive bonuses (`weapon*`, `alchemy*`, `potion*`, lord skills for minions), with `hunter_disguise` and a few attribute skills. No actions found among them (not checked skill by skill; unverified).
- **Vampire actions behind skills** (`ActionSkill`): `vampire_regeneration` (regen), `vampire_rage`, `vampire_invisibility`, `hissing`, `freeze`, `dark_blood_projectile`, `teleport`, `sunscreen`, `half_invulnerable`, `summon_bats`, `vampire_disguise`, `vampire_jump`. The hybrid verdict per action and the paused worktree are in section 10.

### 3.2 How Vampirism draws the tree: can its layout be reused?
**No.** The shape in data is only parent/children; **positions are computed on the client when the screen opens** and nowhere stored:
- `SkillsScreen(IFactionPlayer, Screen)` (single class for every faction, Werewolves included) builds one `SkillsTabScreen` per unlocked tree (advancement-tab look, `AdvancementTabType.LEFT`).
- `SkillNodeScreen` computes each node's `x`,`y` in its constructor: a child sits **60 px to the right of its parent**, siblings are stacked by `ClientSkillTreeData.getNodeHeight/getTreeHeight`, and a node's width by its `elementCount` (1 or 2 skills, 56 px icons). The fields are **private**, `SkillTreeConfiguration` and `ClientSkillTreeData` are **not in the API jar** (our compile classpath has the API jar only), and the content window is a fixed 234 x 173 area inside the screen (`enableScissor`), zoom 0.25-2.0.
- So we cannot embed their widget or ask it for coordinates. What we **can** read: the nodes' skills through the API registries (`ISkillNode.skills()`, `ISkill` name, description, cost, `IActionSkill`), and the **shape** (the nested children) either through `ClientSkillTreeData.instance(level).getConfiguration(tree)` by reflection, or by reading the same datapack JSON ourselves. **Lead's pick:** our own **layout** (section 6), shape read by a small adapter that reflects on `ClientSkillTreeData` and fails closed with one warning (the pattern of `VampireSideActions.update` and `SkillUnlockMixin.skillId`); fallback if it fails: the layout falls back to the node list sorted by tree order, with no edges, and a log line, so the screen never crashes.
- Their textures (`textures/gui/skills/...`, a background per tree) are not reused; icon lookup (an action skill uses its action's icon, others a texture named from the skill id) is private (`getSkillIconLocation`): unverified, the builder reads the constants and falls back to our placeholder frame.

## 4. How Werewolves 2.0.3.4 defines skills (findings)

- **Same machinery as Vampirism**, data under `data/werewolves/vampirism/...`: `skill_tree/werewolf/{level,lord}.json` (display `werewolves:liver`, faction `werewolves:werewolf`, `unlock_predicate` with the faction), `skill_node/werewolf/*.json` (31 files), `configured_skill_tree/werewolf_{level,lord}.json`. Skills are `werewolves:*` entries of the **same** `vampirism:skill` registry (`ModSkills`, `ModSkills$Nodes`, `ModSkills$Trees`), classes `SimpleWerewolfSkill`, `SimpleWerewolfSkill$AttributeSkill`, `$LordWerewolfSkill`, `DiggerSkill`, **`FormActionSkill extends ActionSkill`** (beast, survival, human form).
- **No screen of its own** for skills: the jar has no reference to Vampirism's `SkillsScreen` and its `client/gui` has only appearance, minion stats/appearance, altar and diffuser screens. The werewolf tree is shown by Vampirism's `SkillsScreen(WerewolfPlayer, ...)`, opened by Vampirism's key (`ModKeys`) and its container menu (`VampirismContainerScreen`). **One redirect of `SkillsScreen` therefore covers both mods.**
- **Shape of the level tree:** `level_root` (`werewolves:werewolf`) → `skill1` (human form) → `skill2` (night vision **or** sense) → three limbs: **beast** (`beast1` rage → `beast2` beast form → `beast3` thick fur → `beast4` stun **or** bleeding bite → `beast5` health after kill → `beast6` beast rage, `beast7` fear; side `beast3_1` damage), **survival** (`survival1` jump or speed → `survival2` survival form → `survival3` wolf pawn or climber → `survival4` efficient diet or arrow awareness → `survival5` movement tactics; side `survival31` leap), **utility** (`util1` howling → `util2` wolf pack or digger → `util3` not-meat or health regen → `other1..6`). The lord tree has `lord_root` and `lord_2..5` (`lord_3` and `lord_5` reuse `vampirism:lord_speed/lord_attack_speed/minion_recovery`).
- **Points:** the same `SkillHandler` and the same provider registry, with the Werewolves faction's level and lord level. No separate currency. Hybrids: the werewolf handler is the current faction's; the vampire side has its own pool (R521).
- **Forms:** `human_form`, `beast_form`, `survival_form` skills are what makes `WerewolfForm` BEAST/SURVIVALIST available (the Appearance Studio already reads this). A form-action node is an ACTION node for the map; Werewolves' own action key and our wheel serve it today (current faction).
- **Exclusive branches:** none through locking nodes; the either-or nodes are the two-skill nodes (`skill2`, `survival1`, `survival3`, `survival4`, `beast4`, `util2`, `util3`).

## 5. Our own skills today (`SkillTable`)

- Data: `data/supernaturalbloodlines/supernatural/skill/<id>.json` (`SkillSpec`: `id` like `S-VAM-4`, `name`, `cost` in **our SP**, `grantedOnly`, `kinds` ∈ `ATTR, RULE, TENSURA, BLOOD, VAMPIRISM`, `attribute`, `tensura_skill`, `vampirism_skill`, `params`), 12 trees `supernatural/tree/<race>.json` (`SkillTree.Entry(skill, rung, after, quest)`), quests `supernatural/quest/`. 47 skill files (S-VAM 9, S-WOL 9, S-WIT 7, S-HUN 5, S-SIP 5, S-ORI 4, S-HYB 3, S-HUM 3, S-AUG 2; heretic, tribrid, original hybrid reuse them through their own tree files). `SkillTable.parse` takes a file whole or rejects it with one line; a TENSURA skill needs Tensura, a VAMPIRISM skill needs Vampirism (`SkillSpec.KIND_MODS`); the tree is pruned of hidden skills. The table is synced to clients (`SkillTablePayload`, `SkillTable.clientCopy()`).
- Rules (`SkillRules.buy`): the skill must be in the tree of the creature race or the magic race; **rung** of that race's ladder reached, **prerequisite** `after` owned, **quest** finished, `SP >= cost`; refusals `GHOUL_FROZEN, UNKNOWN_SKILL, GRANTED_ONLY, ALREADY_OWNED, COVERED, NOT_IN_TREE, RUNG, PREREQUISITE, QUEST, SP`. State is `SupernaturalState.skills/sp/quests/rungs` (core attachment). Purchase: hub Skills page → `SkillService.buy` (server). No exclusivity inside our trees, **no respec** exists.
- **Bridge skills:** S-VAM-7 (`kinds: ["vampirism"]`, `vampirism_skill: vampirism:less_sundamage`) **enables a Vampirism skill** for its owner (`SkillEffects`, `VampirismSkillAccess.covers`): the map shows it as an **alias** of the Vampirism node (section 6.4), not as a second node.
- UI today: `parts/supernatural/client/hub/page/SkillsPage` (and `BookSkillsPage` for the Enchanted book), `SkillTreeViews`/`VampirismScreens`/`SkillTreeChooser`/`OtherModsOpeners` (R500, R520: the chooser and the badge).

## 6. The node model

### 6.1 One node (pure record in `core/skillmap`, no game classes)

| Field | Meaning |
|---|---|
| `id` | Map-wide unique string: a foreign skill is its resource id (`vampirism:night_vision`, `werewolves:leap`), ours the catalogue id (`S-VAM-4`). |
| `source` | `VAMPIRISM`, `WEREWOLVES`, `SUPERNATURAL`. |
| `region` | `VAMPIRE`, `HUNTER`, `WEREWOLF`, `SUPERNATURAL` (and `lord` as a flag of the node, not a fifth region). |
| `pointKind` | Which credit buys it: `VAMPIRE`, `HUNTER`, `WEREWOLF`, `SUPERNATURAL`. A hybrid's vampire side pays with `VAMPIRE` too (it is its own pool, shown under the same label; R521). |
| `cost` | Foreign: `ISkill.getSkillPointCost()`. Ours: `SkillSpec.cost`. |
| `parents` | The node ids that must be owned first: foreign = the parent **node's** skills (any one of them, as the handler checks); ours = `after` (one skill) plus the rung and quest as separate lock reasons. |
| `exclusive` | A group id: the other skills of the same Vampirism node (either-or), and any node listed in `lockingNodes`. Ours: none today. |
| `kind` | `PASSIVE`, `ACTION`, `ATTRIBUTE`. Foreign: `ACTION` when the skill is an `IActionSkill`; otherwise `PASSIVE`, except ids in a small **overrides file** of ours (`data/.../skillmap/foreign.json`, id → `kind`, `icon`) that marks attribute skills; Vampirism does not expose "this skill is an attribute modifier" in its API (unverified), so an attribute label for a foreign node is best effort. Ours: `ATTR` → `ATTRIBUTE`; `RULE`, `BLOOD`, `VAMPIRISM`, `TENSURA` → `PASSIVE` (a TENSURA skill that gives a wheel power is also `ACTION` when `WheelCatalogue` lists it; builder decides). |
| `icon` | Foreign: its action's icon or the skill texture when found; else our placeholder frame by `kind`. Ours: `skillmap/foreign.json`-style override or placeholder. |
| `title`, `description` | Foreign: `ISkill.getName()` / `getDescription()` (their translated text; a skill with no description gets one generic line). Ours: the existing `SkillSpec.name` and its lang description. The side panel adds the **price line** and the **source line**, always: "Costs 2 Vampire skill points", "Vampirism skill" / "Supernatural skill (bought with Supernatural points)". |
| `lockReasons` | A client-computed list for the panel: `PARENT`, `POINTS`, `OTHER_IN_NODE`, `EXCLUSIVE`, `RUNG`, `QUEST`, `OBLIVION`, `NOT_YOUR_KIND`, `GHOUL_FROZEN`. |
| `state` | `OWNED`, `AVAILABLE`, `LOCKED`, `PREVIEW` (a region of a kind the player does not belong to: shown greyed, read-only). |

`NodeView` = node + state for this player, built on the client from (a) the registries/trees (data) and (b) the player's own handlers and `SupernaturalState` (state). The **server decides every unlock**; the client's state only gates the button.

### 6.2 Regions and layout
- **Canvas:** an unbounded 2D canvas, origin at the centre. Our units are 1 node slot = 56 px at zoom 1.
- **Centre = Supernatural (our region).** Every player has it; our trees are small (at most 11 entries per race), laid out by rung left-to-right in rows per race tree the player holds (creature tree row, magic tree row). Around it, three **arms**:
  - **Vampire** (arm to the left, tree grows leftward), then its **Lord** limb at the far end,
  - **Werewolf** (arm to the right), lord at the far end,
  - **Hunter** (arm downward), lord at the far end.
  (Lead's pick: the arm directions above; the owner's screenshots set the feel, not the geometry.)
- **Their trees as subtrees:** each configured tree is laid out by a pure `RegionLayout.place(shape, direction)` (a tidy tree: depth along the arm axis at 64 px, siblings spread by subtree width, two-skill nodes as a side-by-side **or pair** joined by a small "or" mark). The vampire trunk and its three limbs then fan out the way their own screen does, but in our coordinates. The layout is **deterministic from the shape**, cached per data reload, and unit-tested without the game.
- **Region chrome:** a faded background plate per region (colour from `HubTheme`; placeholder art, section 15), a region title, and a **border gate** where a lord limb starts ("Lord level needed" until the player has a lord level).
- **Bridge/alias nodes (S-VAM-7):** drawn on top of the Vampirism node it stands for (one extra badge "also bought with Supernatural points"), not as a separate node, and refused by the existing `COVERED` rule when the Vampirism skill is owned. S-VAM-7 is in no hybrid tree (R522), so the alias exists for vampires only.
- **Pan/zoom:** left-drag on empty canvas pans, wheel zooms around the cursor (range 0.25 to 2.0 like Vampirism's), WASD and arrows pan, `Home` recentres, a **"My region"** button jumps to the player's first live region; the camera and the selected node are remembered for the session. **Search** (lead's pick, small): a text box that dims non-matching nodes and jumps to the first match; matching on the shown name, description and source word (so "regen" finds the Vampirism skill and ours).
- **Performance:** about 57 + 31 + 47 nodes plus edges; cull off-screen, draw edges in one pass. No concern.

### 6.3 Glow and state drawing
Owned node: lit frame + glow; edge from an owned parent to an owned child: **lit path** (animated slow shimmer, off under reduced-motion setting if the hub has one). Available node: pulsing outline; edge parent-owned to it: dim lit. Locked: dark frame; preview region: desaturated everything. Either-or pair: once one is owned the other shows a lock with "other choice taken".

### 6.4 Who sees which regions
Computed on the client from synced state only (the player's own faction, race, owned mods). **Live** = the player belongs to it; **preview** = shown greyed with a one-line "Needs: become a vampire" and no interaction; **absent** = does not exist.

| Player | Vampire region | Hunter | Werewolf | Supernatural |
|---|---|---|---|---|
| Human, no faction | preview | preview | preview | live (their own trees: human tree) |
| Vampire (any vampire race, Original, Heretic) | live | preview | preview | live |
| Hunter | preview | live | preview | live |
| Werewolf | preview | preview | live | live |
| Hybrid, Original hybrid, tribrid | **live** (vampire side, own pool, R520-R523) | preview | live | live |
| Ghoul | as the faction they have; S-* are frozen (`GHOUL_FROZEN`) | | | live but every node locked "frozen" |

- **Heretic** is in the vampire faction (R63): vampire region live, as Vampirism's own screen shows today.
- **Previews (lead's pick):** shown for regions whose mod is installed, so a human can see what the factions offer. They contain only public, mod-defined content and are the same for every player, so they say nothing about anyone. A server switch (`skill_map_previews`, default on, Admin row) can turn them off.
- **Absent mods:** no Vampirism → no Vampire and no Hunter region and no foreign node anywhere; no Werewolves → no Werewolf region; Vampirism absent also removes S-* skills of kind VAMPIRISM/TENSURA as `SkillTable` already does. With neither mod the map is the Supernatural region alone, so the screen still replaces the hub's Skills page for everyone (section 10). This follows `required-mods-rule.md` (new surface: one page and one screen gate, a `VisibleGatingTest` table entry, section 13).
- **Hidden genes:** the Supernatural region only ever lists skills of the trees the player's **public** race and magic race have. The Ripper gene has no tree and no node; the builder adds a test that no node, string or panel line depends on the hidden-gene state of any player.

## 7. Point kinds and the credits line

- Kinds: **Vampire**, **Hunter**, **Werewolf**, **Supernatural**. A kind is shown in the header only when the player has a live region of it (the vampire side of a hybrid counts as Vampire).
- Sources of the numbers (client reads what the server already syncs; no new secrets):
  - Vampire / Hunter / Werewolf: the faction player's `ISkillHandler.getLeftSkillPoints()` of the relevant handler (`VampirePlayer`, `HunterPlayer`, `WerewolfPlayer`; for a hybrid the `VampirePlayer` one, which already has the R521 pool). Vampirism syncs the skill handler to the owner (its `serializeUpdateNBT`); the hybrid vampire handler is synced by `VampireSide` (it already syncs after an unlock; **the sync of the non-current handler to the owner on login is unverified**: a GameTest must prove it).
  - Supernatural: `SupernaturalState.sp`.
- Header text: `Vampire 3 · Werewolf 5 · Supernatural 2` (zero shown as 0, never hidden, so a player learns they are out). A tooltip per credit says where the points come from ("Vampire points: 1 per vampire level, server setting" using `skillPointsPerLevel` is read from the handler's total, not from the config), and that lord and level trees share one pool.
- A node's panel line: "Costs 2 Vampire points. You have 3." (green) or "You have 1." (red).

## 8. Unlock flow through each mod's own path

**Principle:** the map never edits another mod's save. It asks that mod's **handler API** (`ISkillHandler.canSkillBeEnabled/enableSkill`) on the server, or sends their own packet.

**Chosen path (lead's pick): one packet of ours, `SkillMapUnlock(String nodeId)`**, handled server side:

1. Validate the sender (alive, a player, node id known, the node's region live for them and the mod loaded) and rate-limit like our other hub packets.
2. By `source`:
   - **SUPERNATURAL** → `SkillService.buy` (unchanged; `SkillRules` decides).
   - **VAMPIRISM / WEREWOLVES** → pick the handler of the node's faction: the sender's current faction player when it is that faction, else (a hybrid, vampire node) the `VampirePlayer` (this is `VampireSide.unlock` today, generalised into `FactionSkillUnlock.unlock(player, skillId)`). Call `handler.canSkillBeEnabled(skill)`; on `OK`, `enableSkill(skill)`; sync the handler (the sync call used in `VampireSide`, `FactionBasePlayer.sync` by reflection; builder reuses what `VampireSide.unlock` does). A refusal message uses the `Result` name (`NO_POINTS`, `PARENT_NOT_ENABLED`, `OTHER_NODE_SKILL`, `LOCKED_BY_OTHER_NODE`, `LOCKED_BY_PLAYER_STATE`) with our own lang lines.
3. Reply with the changed state (the player's handlers already sync; our own state payload for SUPERNATURAL as today), and a short chat or action-bar line.

Why our own packet instead of Vampirism's `ServerboundUnlockSkillPacket`: theirs names no faction and its class is not in the API jar; to send it the client would need reflection, and the Werewolves/vampire-side split needs the mixin. With our packet **the mixin is not needed by the map**. Keep `SkillUnlockMixin` (lead's pick) so a click that still arrives from a client without our map (a direct packet, another mod) keeps working for hybrids; revisit when the redirect has shipped for a release.

**Reset / respec (per mod, unchanged rules):**
- Vampirism and Werewolves: their reset is one button for the **current faction** (Oblivion potion). The map offers **"Reset <faction> skills"** on the panel of a live region only for the player's current faction, sending **their own** reset (`ServerboundSimpleInputEvent(RESET_SKILLS)`, by reflection, or `ISkillHandler.resetSkills()` after the same cost check on the server; builder chooses what keeps the Oblivion cost). A hybrid's vampire side has **no reset** (R523: leaving the hybrid type takes it back); the map says so on the region ("Vampire side resets if you stop being a hybrid") instead of a button. Open call: a respec for the vampire side (owner question 3).
- Ours: **no respec exists**; the map does not invent one. A skill listed in no tree of the player (race change) is dormant as `SkillRules.active` already does.
- A player who changes faction: the other mod's handler is already reset by Vampirism's own rule; the map just shows the region as preview.

## 9. The three approaches, and why 1

| | 1. Our map over each mod's own skills (**chosen**) | 2. Our own tree with their skills as rewards | 3. Ours only + links to their screens |
|---|---|---|---|
| What a Vampirism/Werewolves node is | Their real skill, saved and costed by them | A node of ours whose purchase hands out their skill | not on the map |
| Owner goal (everything in one place) | Yes | Yes | **No** (rejected by the owner) |
| Existing players | Nothing to migrate | Every player's skills and spent points must be mapped to nodes and re-balanced; two ledgers can drift | Nothing |
| Costs and prerequisites | Theirs, untouched; the map follows their rules | Ours, a second copy of their rules to keep in sync after each of their updates | Theirs |
| Their balance configs (`skillPointsPerLevel`) | Still work | Break or are ignored | Work |
| Risk | Reflection into non-API classes for the tree **shape**; our layout limited by their tree shapes | Largest: migration, double economy, hybrid logic redone | None, but not what was asked |
| Cost to build | Medium | High | Low |

**Why 1:** it is the only option that meets the owner's goal without a migration and without owning another mod's balance. The price is the shape reflection (fails closed) and that our canvas must follow their parent/child structure; both are acceptable (section 14).

## 10. Redirects and hub integration

**Redirect.** `ScreenEvent.Opening` for `de.teamlapen.vampirism.client.gui.screens.skills.SkillsScreen` (one class; matched **by class name**, so neither mod's classes load; same method as `AppearanceRedirect` / `ScreenRedirect`): cancel and open `SkillMapScreen(parent, focus)` where `focus` is the faction of the cancelled screen's `IFactionPlayer` (read by the same reflection `VampirismScreens` already uses, or "my region" when unknown). This **replaces `SkillTreeChooser`**: the chooser's two buttons become the two live regions of the map; `OtherModsOpeners` entry `vampirism_tree` and the Vampirism key (`ModKeys` opens `SkillsScreen`) land on the map with no other change. A letter-through flag (`through(Runnable)` as in `AppearanceRedirect`) lets a "Open Vampirism's own screen" debug button (dev/Admin only, off by default) reach the original. If the map throws on open (reflection failed), the redirect falls back to Vampirism's screen once and logs a warning, so a player is never locked out of skills.

**Hub (settled in section 17).** The hub's **Skills tab opens the map** (the map is the only purchase UI, S-* skills included); `SkillsPage` and `BookSkillsPage` are reduced to opening the map. The hub's Other mods badge for Vampirism's tree keeps its place and opens the map.

**Wheel and slots (action nodes).** An owned ACTION node must be usable from our skill wheel and six slots:
- Our side's wheel entries already exist (`WheelCatalogue`, `FactionProvider` lists the **current faction player's** unlocked actions, `parts/hud/...`).
- The paused work in `..\SupernaturalBloodlines-hybrid-actions` (branch `feature/hybrid-vampire-actions`, **uncommitted**) adds what a hybrid lacks: `VampireSideActions` (ticks the `VampirePlayer` action handler, which Vampirism only ticks for a vampire level above 0 via `VampirePlayer.onUpdate → updateActions()`; ends lasting actions on death, logout and when the player stops being a hybrid; names which handler serves an action, `FactionActions.serving`), `VampireSideRules.actionUsable`, and edits in `FactionActions`, `FactionProvider`, `VampirismSides`, `HudPart`. **Usable (7):** `regen`, `vampire_rage`, `vampire_invisibility`, `hissing`, `freeze`, `dark_blood_projectile`, `teleport`. **Excluded (reasoned):** `sunscreen` (hybrids do not burn), `half_invulnerable` (its blood cost sits in a vampire-only damage hook), `bat`, `summon_bat`, `disguise_vampire`, `jump_boost` (depend on sun/garlic/vampire state), `infect` (we have our own bite). **This work becomes step 1 of the build** (section 12): finish it, run its GameTests (none has run), add R524, docs and CHANGELOG, merge, **then** the map. The map marks an excluded action node "Unlocked, not usable as a hybrid" with its reason, so no one buys a dead node by surprise.
- The panel of an owned action node shows how it is used ("On your skill wheel", the slot button "Put in slot..." if the wheel offers it; the existing assignment UI does the work, the map only links).

## 11. Secrecy (R339 and hidden genes)

- The map's data is the player's own state plus public, mod-defined content. No packet carries another player's data; the new packet `SkillMapUnlock` carries one string.
- Previews are identical for all players (section 6.4). A region title for "Hunter" does not tell anyone the viewer is or is not a hunter, because everyone sees it (when previews are on) and live/preview is drawn only on the viewer's own screen.
- The state of a skill the player owns comes from their own handlers. No "recommended for you" text, no "players who chose this".
- A hidden gene (Ripper) never changes the map: no extra region, node, search hit, credit or error text. When the builder adds a skill that only exists for a hidden gene, it must not be added to the map; test: the node list and every string for a player with the gene equals the one for the same player without.

## 12. Build plan outline (what is left to the builder)

Order (each step merges green before the next; no step depends on in-game checking only):
1. **Hybrid actions** (finish the paused worktree, section 10). Rules R524+.
2. **Core model** (`core/skillmap`, pure, no game classes, 100% unit tests): `MapNode`, `Region`, `PointKind`, `NodeState`, `LockReason`, `RegionLayout.place` (tidy tree, or-pairs), `SkillMapState` (who sees which regions, credits), `Search`. Tests: layout of the real Vampirism, Werewolves and our tree shapes from fixture JSON copied into test resources (the 57 + 31 + 12 files), no overlap, deterministic, either-or pairs adjacent, empty shape, a shape with a cycle or a missing node (reject with one line).
3. **Sources (client reads):** `VampirismTreeSource` and `WerewolvesTreeSource` (API registries + the shape adapter with reflection, fail closed), `SupernaturalTreeSource` (`SkillTable.clientCopy()`), `PlayerCredits`. GameTests: the adapter finds all 4 + 2 trees and every node of each; a hybrid's `VampirePlayer` handler state reaches the client.
4. **Server:** `SkillMapUnlock` packet (new optional channel, own version, like `appearance`; **the hub protocol stays unchanged** if the snapshot is untouched, a note to confirm), `FactionSkillUnlock` (generalised `VampireSide.unlock`), the reset path, refusals. GameTests per mod path: a vampire, a werewolf, a hunter, a hybrid on each side, either-or refusal, no points, parent missing, Oblivion.
5. **Screen:** `SkillMapScreen`, `MapCanvas` (transform, pan, zoom, culling), `NodeRenderer`, `SidePanel` (Unlock, Reset, links), credits header, search; placeholder art (section 15). Client unit tests for the transform and the hit test (pure maths in core).
6. **Redirect and hub:** `SkillMapRedirect` (replaces `SkillTreeChooser`; keep its tests' intent), Skills page summary, book link, Other mods entry, `VisibleGatingTest` tables, Admin row for previews, lang keys.
7. **Docs and rules:** new rules (suggested R525-R534), `docs/parts/supernatural.md`, wiki Rules-Reference, CHANGELOG (the player-facing change: "one skill map"), `required-mods-inventory` line.
8. **Verification:** the gating sets (`none`, `vampirism`, `vampirism,werewolves`, all), the full `CI=true ./gradlew test`, GameTests, and an in-game pass of section 16.

## 13. Required-mods rule applied (checklist of `required-mods-rule.md`)

1. **Needs:** `SKILL MAP` is part SUPERNATURAL's UI (an `anyOf` part: guarantees no mod). Foreign nodes need `vampirism` / `werewolves` through `ModList.isLoaded` guards and sources living in packages the existing scans know (`parts/hud/client/vampirism` style). The shared pure model is mod-free.
2. **Code guard:** reflection into `ClientSkillTreeData` and the sync call stay behind `isLoaded("vampirism")` and fail closed; the only mixin (`SkillUnlockMixin`) is already applied only with Vampirism (config plugin).
3. **Data:** the overrides file and our lang keys name `vampirism:`/`werewolves:` ids only inside a `neoforge:mod_loaded` condition or a folder only that mod reads (`DataConditionsTest`).
4. **UI gate:** the screen, the redirect listener, the Skills-page button, the Other mods entry and the Admin row are added to the `VisibleGatingTest` tables (`LAUNCHERS`, `PAGE_MODS`, `ADMIN_ROW_BASE`, ...) in the same commit; a packet for a missing region is refused, not a crash.
5. **Saved data stays dormant:** the map saves nothing new except the **camera/selection** (client only, not saved). No attachment added; nothing of Vampirism/Werewolves is copied into our save.
6. **`keepOnly` runs:** `none`, `vampirism`, `vampirism,werewolves`, `werewolves`-free pairs, all (section 12 step 8); read the logs with `LogCheckMatrixTest`.

## 14. Risks

| Risk | Impact | Mitigation |
|---|---|---|
| Reflection into `ClientSkillTreeData` / `SkillTreeConfiguration` breaks on a Vampirism update | no edges / no layout for foreign trees | Adapter fails closed (node list without edges, one warning), a **GameTest that fails loudly in CI** when the adapter finds no tree; pin the Vampirism version in the test jar. Fallback option: read the same datapack JSON ourselves (`configured_skill_tree`) and send it in our channel (more code, no reflection). |
| Their skill data changes (a pack edits trees, adds `lockingNodes`) | layout assumptions broken | Layout takes any tree; locking nodes carried in the model; shape cycles/missing nodes rejected with one line. |
| Handler sync for a non-current faction player (hybrid) not reaching the owner | credits/state wrong on the map | GameTest at login and after unlock; fall back to an own sync payload for the vampire side. |
| Two screens double-counting a skill (S-VAM-7) | double benefit / confusion | Alias node rule (6.2); `COVERED` unchanged. |
| A player in the middle of a faction change sees a stale region | confusing state | Region visibility recomputed on every state sync; opening the map re-reads. |
| The map is large and slow on weak PCs | stutter | Culling, one batched edge pass, no per-frame allocation (test with a 1000-node synthetic tree). |
| Redirect traps the player (map crash) | no skill access | Fallback to Vampirism's screen once per session with a warning; the hub page summary always works. |
| Our unlock skips a Vampirism rule | exploits | Always `canSkillBeEnabled` then `enableSkill`; a GameTest per `Result` value; no cost computed by us. |
| `skillPointsPerLevel` etc. changed by a server | credits differ per server | The map shows the handler's real number, never computes its own. |
| Preview regions become a spoiler or exposure | secrecy | Same for everyone; server switch; hidden-gene test. |

## 15. Placeholder art (v1)

No final art in this branch. v1 uses generated or drawn placeholders, each a separate texture so art can replace them without code: a **node frame set** (round passive, square attribute, diamond action; states: locked, available, owned, preview, 24 px at zoom 1 with a 64 px source), a **path** line (dim, lit, available), **region plates** (four tintable fills with a soft edge, 512 px tiles), a **centre medallion**, **gate** marker for lord limbs, an **or** mark, a **panel frame** from `HubTheme` (already in the hub kit), and icons: the foreign skill's own icon where found, else the frame's glyph. Colours: Vampire crimson, Hunter bronze, Werewolf moonlit blue, Supernatural violet (lead's pick; reuse `HubTheme` where it already has them). Paths for the texture IDs: `supernaturalbloodlines:textures/gui/skillmap/*.png`.

## 16. Test plan

- **Unit (pure core, no game):** `MapNode` mapping of `SkillSpec` and of a fixture foreign skill; `RegionLayout` on fixture shapes (Vampirism level, Werewolves level, our hybrid tree), determinism and no overlap; `SkillMapState` (region visibility table of 6.4 row by row, absent mods); credits string; search; lock-reason ordering; transform and hit test; a layout fuzz (random trees up to 500 nodes, no throw, no overlap).
- **GameTests (linked mods):** the shape adapter on the real Vampirism/Werewolves data; `SkillMapUnlock` for each source and each `Result`; the hybrid's two sides; the vampire-side action usable from the wheel after a map unlock; an Oblivion-effect refusal; the sync after unlock; a missing-mod packet refused.
- **Gating sets:** `none`, `vampirism`, `vampirism,werewolves`, `werewolves` alone (cannot load without Vampirism, so the set brings it), and the full set; `LogCheckMatrixTest` clean.
- **Mutation checks:** drop the parent check, drop the handler's `canSkillBeEnabled`, drop the region-visibility rule: each must fail a test.
- **In game (owner or builder with a client):** open the map from Vampirism's key, the Other mods badge and the hub; redirect holds (Vampirism's screen never shows); pan/zoom/search; unlock a Vampirism, a Werewolves and a Supernatural node as a vampire, werewolf, hunter, hybrid, tribrid and a human with a preview; lit paths; credits line; glow and panel text; a mod removed; the wheel after unlocking an action node as a hybrid.

## 17. Owner answers (2026-12-06) and builder-check settlements

All four owner questions were answered **yes to the lead's picks**:

1. **Previews: YES.** Greyed previews of the regions the player does not belong to, with the server switch `skill_map_previews` (Admin row, default on).
2. **Supernatural at the centre, the faction regions as arms.** Confirmed (section 6.2).
3. **No new respec rule in v1.** Vampirism's own resets stay; the hybrid vampire side and our own skills have none.
4. **Keep `SkillUnlockMixin` for one release** after the redirect ships.

Builder-check settlements (lead's calls, supersede earlier wording in sections 6.4, 10 and 12):

- **The map REPLACES the hub Skills page as the place to buy every skill, our S-* skills included.** The hub's Skills tab opens the map. This settles the 6.4 vs 10 inconsistency: section 10's "SkillsPage keeps a summary and a button" is dropped. `SkillsPage` and `BookSkillsPage` are reduced to opening the map (their tests migrate to the map).
- **The hybrid-actions work is step 1 but not a hard prerequisite for the map core** (model, sources, packet, screen); only the wheel integration of action nodes depends on it.
- Previews are rendered only for regions whose mod is loaded; with `skill_map_previews` off a player sees only live regions.
