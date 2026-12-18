# Own Werewolf Forms Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace Werewolves' human-form ear/claw layer with our own animated pieces (step 1), then add our own Beast, Survivalist and four-legged show-wolf bodies as gallery choices (step 2).

**Architecture:** Step 1 hides `HumanWerewolfLayer` for players and puts our pieces (ears, claws, fangs, Teen Wolf shift options) on the player model through the existing PiecesLayer and gallery slots. Step 2 adds race-form bodies for Werewolves' forms through BodyRenderEvents, with hitbox/eye height from the drawn body.

**Tech Stack:** NeoForge 1.21.1, GeckoLib pieces/bodies, Werewolves 2.0.3.4 (optional), our gallery (GalleryParts/SlotLooks/show_looks.json), rf_offline.js art export, runSafeShots.

**Spec:** `docs/superpowers/specs/2026-12-18-own-werewolf-forms-design.md`

## Global Constraints
- Werewolves optional: no hard class refs outside guarded code; nothing changes without it.
- Default human-form look unchanged for existing players (ears + claws, today's preset colours) (rule 1869).
- Grey ramp art + code tint; ears/claws follow the Ears colour (WolfFurSkin presets + Custom).
- Rank eyes, flare and the Glow (flare) box unchanged.
- Show features canon-checked; no copied character skins or addon models.
- Hitbox follows the drawn body for any new body (step 2).
- Appearance protocol 13 kept unless the wire shape must change; if it changes, bump and say so.

## Review Focus
1. Bosses'Rise dodge roll, Better Combat swing, SBM block, crouch, swim, boat: pieces stay attached.
2. First person in human form: claws on the race arm once; none floating.
3. Werewolves absent, or a non-werewolf player: Werewolves' layer untouched, none of our wolf pieces forced.
4. Hybrids/tribrids/Original kinds in Werewolves' human form get the same pieces; fangs don't clash with Vampirism fangs.
5. Existing saved looks and the "Ears colour" tab keep their colours.

---

### Task 1: Hide Werewolves' human-form layer for players and draw our default pieces
**Files:** new mixin or render hook in `mixin/raceforms` (next to `WerewolfEarsMixin`), `WolfLook`/`WolfHumanForm`, `looks.json`/`show_looks.json`, tests.
- [ ] Failing test: a player in Werewolves' human form resolves default pieces {ears, claws} with today's preset colour; a non-human form or no Werewolves resolves none.
- [ ] Hide `HumanWerewolfLayer` for `AbstractClientPlayer` (mobs keep it). Retire `WerewolfEarsMixin`'s texture swap if no longer reached.
- [ ] Draw our ears (`beast_ears` or new wolf ears) and claws (`wolf_claws*`) via PiecesLayer while in human form; tint from WolfFurSkin presets/Custom, matching today's three Werewolves ear textures.
- [ ] First-person claws on the race arm (FirstPersonHand/CopyHands path), drawn once.
- [ ] Tests pass; commit.

### Task 2: Gallery: wolf human-form slots and Teen Wolf shift options
- [ ] Ears / Claws / Fangs / Face slots offered in Werewolves' human form; one tile per shape, colour in the palette.
- [ ] New grey-ramp art (rf_offline.js) for Teen Wolf brow ridge, sideburns, fangs; starred, canon-checked, never default.
- [ ] Hybrid kinds' fangs coordinate with Vampirism/hybrid fang drawing (one set).
- [ ] Tests (tile lists, defaults unchanged, no duplicate tiles); commit.

### Task 3: Proof for step 1
- [ ] runSafeShots with the pack Werewolves jar: human-form werewolf front/side/rear, dodge roll mid-frame, Better Combat swing, crouch, swim, boat, first person; gallery Wolf tabs. Open every shot.
- [ ] gradlew build 0 failures; fresh runGameTestServer; commit shots + changelog.

### Task 4 (step 2, after owner sees step 1): our Beast and Survivalist bodies
- [ ] Our own upright Beast and Survivalist bodies (reuse wolf-body rig/accent layer), gallery choices; Werewolves' look stays default until owner approval.
- [ ] Four-legged TVD/TO/Legacies wolf as a Beast-form choice; hitbox and eye height from the drawn body; camera checked.
- [ ] Rank eyes and fur colour on each; animations (walk, attack, idle, sit in boats), first person.
- [ ] Tests, shots, build, GameTests; commit.
