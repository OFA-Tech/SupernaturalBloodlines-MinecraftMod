# Skill output scaling: audit (2026-12-20)

Owner's request: some Tensura skills scale their output; bring Tensura's own way of changing it to our action slots HUD, for any skill that supports it.

Read with `javap -p -c` from the pack jars (`tensura-neoforge-2.0.1.5.jar`, the `manascore-skill` jar inside it, `rezero_tensura-2.0.0.jar`), the same jars the dev classpath uses.

## How Tensura does it

**Input: hold the skill's slot key and scroll the mouse wheel.** There is no dedicated key and no modifier.

- ManasCore registers the scroll listener: `io.github.manasmods.manascore.skill.ManasCoreSkillClient.init()` adds a lambda to architectury's `ClientRawInputEvent.MOUSE_SCROLLED`. On each scroll it loops over `SkillAPI.getSkillsFrom(player).getLearnedSkills()`. For each skill it fires `SkillEvents.SKILL_SCROLL_CLIENT` with a `Changeable<Integer>` (the mode, 0 by default), then calls `ManasSkillInstance.canScroll(player, mode)`. Every skill that passes goes into a `Map<ResourceLocation, Integer>` (skill id to mode). If the map is not empty it sends `RequestSkillScrollPacket(delta, map)` and cancels the scroll (`EventResult.interruptFalse()`), so the hotbar does not move.
- Tensura narrows this to the slot key that is held: `io.github.manasmods.tensura.handler.client.PlayerInputHandler.init()` registers a `SKILL_SCROLL_CLIENT` listener (`lambda$init$1`). If `TensuraKeybinds.ACTIVATE_SLOT_1/2/3` is down and that slot of the active preset holds this skill, it sets the mode to `AbilitySlot.getMode()` and passes. If the player is staff casting (`Magic.isStaffCasting`) it uses the staff's `TensuraDataComponents.MODE`. In every other case it returns `interruptFalse`. So without a held slot key, nothing is sent.
- The same file's raw scroll listener (`lambda$init$0`) is a separate feature. With `NEXT_ABILITY_MODE` or `PREVIOUS_ABILITY_MODE` held (Left Alt in the pack), scrolling changes the preset (`RequestAbilityModeChangePacket.changePresetPacket(delta, true)`), or the spell on a spell-cast weapon (`RequestSpellChangePacket`). With sprint held on a `ITensuraMount` it runs `RequestMountAbilityPacket`. None of these is output scaling.

**Packet:** `io.github.manasmods.manascore.skill.impl.network.c2s.RequestSkillScrollPacket`, a record `(double delta, Map<ResourceLocation, Integer> skillList)`, type `manascore_skill:request_skill_scroll`. The map holds at most 100 entries (`validateList`). The delta is the raw vertical scroll delta (one notch is ±1).

**Server handler:** `RequestSkillScrollPacket.handle` (server env only, queued on the server thread) does this for each entry:
1. It fires `SkillEvents.SKILL_SCROLL`. Tensura's `io.github.manasmods.tensura.handler.AbilityHandler.lambda$init$6` refuses (`interruptFalse`) a `TensuraSkill` that is not staff casting and fails `IAbility.isAbilityInActivePreset(skill, mode)`. Our next-preset mixin (`NextPreset`) makes that check true for the HUD's right column, as it already does for activation.
2. It checks `inst.canScroll(player, mode)`, then `inst.canActivateSkill(player, mode)`.
3. It calls `inst.onScroll(player, delta, mode)`, then `Skills.checkAndMarkDirty(inst)`, which syncs the instance to the client.

**Detection (how a skill declares support):** the skill overrides `ManasSkill.canScroll(ManasSkillInstance, LivingEntity, int mode)` (default false) and `onScroll(...)`. There is no interface or flag. Overrides found: Tensura's AirFlightArt, ClairvoyanceMagic, Coercion, Farsight, Haki / DemonLordHaki / HeroHaki / SacredHaki, MolecularManipulation, MortalFear, DragonEye, Giantification, Titanification, ChosenOne, Fighter, Gluttony, Pride (delegates to its sub-skills), Reaper, Reflector and Villain, plus rezero_tensura's Envy and WitchOfEnvy. Most `canScroll` overrides gate on mastery (`getMastery`/`isMastered`). Reflector, Giantification and Titanification also read `isShiftKeyDown`, so those scale only while the player sneaks.

**Storage, min, max, step:** per skill, in the skill instance's NBT (`ManasSkillInstance.getOrCreateTag()`). There is no shared key, and every skill picks its own rule in `onScroll`:

| Skill | Tag | Step per notch | Range |
|---|---|---|---|
| Reflector | `scale` (double) | 0.1 | 0.1 to 1.0, wraps |
| Fighter | `scale` (float) | 5 × (int) delta | 5 to the config's attack boost, wraps |
| Haki family | `scale` (double), through `HakiSkill.changeEPUsed` → `getNewScale` | config | mastered only |
| Farsight, Clairvoyance, DragonEye | `range` | 2.0 | per skill |
| Gluttony | `range` | 3.0 | per skill |
| MolecularManipulation | `range` | per skill | per skill |
| Giantification, Titanification | `size` | per skill | per skill |
| Reaper | `clones` | 1 | per skill |

**Magicule cost:** output does not change the cost. `HakiSkill.getMagiculeCost` reads only the config's `magiculeCost`. The scale is read where the effect happens: `summonHaki` multiplies `EnergyHelper.getMaxEP` by it, Fighter reads it in `onDamageEntity`, Reflector and Coercion in `onPressed`, MortalFear and SacredHaki in `onHeld`.

**Tensura's display:** there is no HUD element. `onScroll` sends an action-bar message (`displayClientMessage(..., true)`) with `tensura.skill.power_scale` ("…%" for scale) or `tensura.skill.range`, in dark aqua. Nothing on Tensura's skill overlay shows the value.

## Our HUD today

- A Tensura-mode slot key goes through `HudInput.note` → `tick` → `press` → `TensuraInput.press`, which sends `SkillAPI.skillActivationPacket` (release: `skillReleasePacket`) or, with the mode key held, `RequestAbilityModeChangePacket.changeModePacket`. That is **mode** cycling (`KeyPlan.modeChange`, `ModeKeyRule`, `InputPlan`). Modes are a separate thing: `AbilitySlot.getMode()` selects which of a skill's modes the slot fires. Output is a per-skill NBT value changed only through `onScroll`.
- `CoveredKeyIds.all` covers (unbinds and hides through `KeyCover` / `KeyHiding`) `tensura.keybinding.ability.slot_1..3` whenever our slot mode works. Tensura's scroll filter needs `ACTIVATE_SLOT_n.isDown()`, and an unbound key is never down. **So with our HUD active, a player cannot change any skill's output today.** Holding our own slot key does nothing either, because Tensura asks for its own key.
- Our wheel (`TensuraUse`) starts skills on the server and has no scroll path.

## Plan that follows from this

- The client sends ManasCore's own `RequestSkillScrollPacket(delta, {skillId: mode})` for the skill in our selected slot. The server side is unchanged ManasCore and Tensura code, so preset check, `canScroll`, `canActivateSkill`, `onScroll`, storage, clamping and sync all stay theirs.
- Support is detected on the client with `inst.canScroll(player, mode)`, the same call ManasCore makes, so addon skills work and there is no list of skills.
- Key: "Skill output (hold + scroll)". Tensura's own input is not a modifier but its slot key, which we already cover, so there is no Tensura default to mirror. Default **K** (free in the pack's options.txt, `pack-bound-keys.txt` and vanilla; the grave accent is reserved for Vampirism's wheel in the staged keymap). While K is held, the wheel scrolls the output of the slot whose key is held, otherwise the last-used Tensura slot. Our slot key + scroll alone is left as it is: it also activates the skill, and Tensura's own version behaves the same way.
- Hiding: nothing new. Tensura's slot keys are already hidden, and the new key covers their scroll use.
- Display: the instance's tag is synced to the client. The slot shows the first value it finds among `scale` / `range` / `size` / `clones`, only for a skill whose `canScroll` is true. Those four are Tensura's tag keys, not a skill list; a skill using another key shows a plain "±" mark.
