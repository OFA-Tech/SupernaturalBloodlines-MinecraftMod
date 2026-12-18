# Our own werewolf forms (design, owner-approved 2026-12-18)

## Why
Werewolves (2.0.3.4) draws a human-form werewolf's ears and claws in `HumanWerewolfLayer`, a copy of the vanilla
player model's pose. Animation mods (Bosses'Rise dodge roll, Better Combat, Sword Blocking Mechanics) and our race
bodies move bones that copy never sees, so the ears and claws float or stay still. Our own pieces hang on the body's
bones and follow every animation. The owner wants our own forms, with more looks from Teen Wolf, TVD, The Originals
and Legacies.

## Goals
- Step 1 (now): our own human-form werewolf look. Werewolves' ear/claw layer is hidden for players; our ears, claws
  and fangs are drawn instead, as gallery pieces with the Ears colour and rank eyes. Teen Wolf shift features (brow
  ridge, sideburns, fangs) are options. Every show feature is canon-checked before it ships.
- Step 2 (staged, later): our own Beast and Survivalist bodies as gallery choices, plus a four-legged TVD/TO/Legacies
  wolf as a Beast-form choice whose hitbox and camera follow the drawn body.

## Non-goals
- No change to Werewolves' gameplay: abilities, stats, form switching, levels, rank logic all stay Werewolves'.
- No copies of character skins or addon models (memory 1743); shapes are our own, from show traits.

## Anti-goals
- A look change for existing players: by default a human-form werewolf must look like today (ears + claws in its
  current fur/ears colour), only now following animations (rule 1869).
- Floating or detached pieces in any pose, first person included.

## Constraints
- Werewolves is optional: everything behind its loaded check; without it nothing changes.
- Grey ramp art with code tint (all art grey rule); ears take the existing Ears colour (WolfFurSkin presets + Custom).
- Rank eyes and the Glow (flare) box keep working (rules 1883, 1925, glow box).
- What you see is what you hit (memory: drawn body = hitbox) for any step-2 body.
- Network: avoid a protocol bump if the choices fit the existing look/slot data.

## Approaches
1. **Our pieces on the player model, Werewolves' layer hidden (picked for step 1).** Small: reuses PiecesLayer,
   the gallery slots, `beast_ears`, `wolf_claws*`, `tail_wolf`, fangs. Follows every animation for free.
2. Keep Werewolves' layer and re-pose it from our bones: fragile mixin into another mod's renderer; rejected.
3. Full custom renderer for every form at once: too big for one step; split into step 2.

## Decided
- Step 1 default look = our ears + claws tinted to match today's Werewolves ear/claw colours per preset, so nobody's
  look changes; Teen Wolf brow/sideburns/fangs are options, never defaults.
- Step 2 bodies are gallery choices; Werewolves' own Beast/Survivalist stay the default until the owner approves ours.

## Left to the builder
- Exact bone anchors and sizes, which existing pieces to reuse vs. new art, the hide hook (mixin or render event),
  first-person claws on the race arm, tests and shots.
