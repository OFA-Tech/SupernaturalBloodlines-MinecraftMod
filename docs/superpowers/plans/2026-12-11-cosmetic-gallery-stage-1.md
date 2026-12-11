# Cosmetic Gallery, Stage 1 (the gallery, no new art) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace the Appearance Studio's show/hide toggles with a per-slot gallery inside the hub (all three themes), built from today's 47 pieces, with ten saved looks, a personal fit per slot and "hide armour under it", while every existing player keeps exactly the look they have.

**Architecture:** A pure slot catalog maps every piece to one slot. A player's choices are a new synced attachment (`appearance_looks`): per form (HUMAN, TRUE), per slot, either "race default" (absent), "none" (empty list) or an explicit list of pieces, plus a palette tint, a fit and a hide-armour flag. A slot left on "race default" keeps today's rule (hidden/shown attachments included), so nobody's drawing changes until they pick something. `FormLooks` runs the race's piece list through a pure resolver; `PiecesLayer` applies the fit; a small mixin skips the armour piece a slot hides. The gallery is a hub route (`HubPageView`) drawn by each theme; Face Fit, Mimicry, Vampire and Werewolf tabs still open the old studio screen until stage 2.

**Tech Stack:** NeoForge 1.21.1, Java 21, Mojang codecs/StreamCodecs, data attachments, JUnit 5 (unit), NeoForge GameTests, Mixin.

**Spec:** `docs/superpowers/specs/2026-12-11-cosmetic-gallery-design.md` (Stage 1). Look: Figma `USFBf74c4I2BWDyfmRxFZO`, page "UI Overhaul — Style Guide", frames "Appearance Studio · Grimoire / Blood Moon / Tensura" (y=11600).

## Global Constraints

- A cosmetic never changes gameplay, race, size or what others take you for (R519).
- No new art in this stage: variants are today's pieces (`PieceNames.ALL`). No addon asset is copied or read.
- Migration keeps today's drawing exactly: no write to a player's data happens without them choosing; "race default" means today's rule.
- The server trusts nothing from the client: every choice is cleaned against the slot catalog; a bad request changes nothing.
- The race forms part off (or Tensura absent): requests refuse and change nothing; saved choices are kept untouched.
- `appearance` channel protocol goes from `3` to `4`; server and every player need the same jar.
- Saved looks: `PresetBook.SLOTS` = 10 (was 3). An old book with 3 entries loads with 7 empty slots added.
- Fit ranges: up and forward -8..8 (pixels, 1/16 block), size 50..150 (percent). Tint: index into the 8-colour palette, or -1 for the race's own tint.
- At most 4 pieces in one slot choice.
- Owner rule: no per-task reviewer; each task passes its own tests, then `gradlew test`, the full GameTest run and a test-client check before the next.
- Optional-mod references need an entry in `src/test/resources/gating/mod-refs-allow.txt` (`ModRefsSourceTest`).
- Every GUI blit turns blending off afterwards (existing rule, `BlendRestoredScanTest`).

## Review Focus

1. A player with old `appearance_hidden` / `appearance_shown` data and no choices: their drawing is identical, in both forms (Task 3 test `legacyHiddenAndShownUnchangedWithNoChoices`).
2. A choice for a slot the current race does not offer (race changed, or a crafted packet): ignored when drawing, kept in the data (Task 3 test `choiceForSlotNotOfferedIsIgnored`).
3. A crafted packet: unknown form or slot, 50 pieces, a piece from another slot, tint 99, fit 1000: refused or clamped, never stored raw (Task 2 `sanitizeDropsEverythingOutOfCatalog`, Task 4 `garbageChoiceChangesNothing`).
4. A saved look from before this version (no `looks` field) applied now: hidden pieces and face fit apply as before, no exception (Task 4 `oldPresetWithoutLooksApplies`).
5. Reset to race default in Human form also clears the old hidden/shown sets, so "reset" really shows the race default (Task 4 `resetHumanClearsLegacySets`).

---

## File Structure

- `core/appearance/Slot.java` (new): the slot enum and which armour piece each can hide.
- `core/appearance/SlotCatalog.java` (new): piece → slot, pieces per slot, the tint palette.
- `core/appearance/SlotChoice.java`, `FormChoices.java`, `LookChoices.java` (new): the saved choices with codecs and cleaning.
- `core/appearance/SlotLooks.java` (new): the resolver (what to draw) and the gallery's tiles (what to offer).
- `core/appearance/LookPreset.java`, `PresetBook.java` (modify): `looks` in a preset, 10 slots.
- `shared/appearance/AppearanceSaved.java`, `AppearanceService.java`, `AppearanceNet.java` (modify): attachment, service, payloads.
- `shared/appearance/PreviewOverride.java` (modify): a hovered tile's choice previewed on the client.
- `parts/raceforms/client/body/FormLooks.java`, `parts/raceforms/client/pieces/PiecesLayer.java` (modify): draw with choices and fit.
- `parts/raceforms/client/mixin/HideArmourMixin.java` (new) + mixins json: hide the armour piece a slot asks to.
- `parts/supernatural/client/hub/page/GalleryModel.java`, `GalleryPanel.java` (new): the route.
- `parts/supernatural/client/hub/HubScreen.java`, `HubPages.java` (modify); `page/AppearancePanel.java` (delete).
- `parts/supernatural/client/hub/DevShots.java` (modify): an `appearance` page for screenshots.
- Lang `assets/supernaturalbloodlines/lang/en_us.json`; docs `docs/parts/race_forms.md`; `CHANGELOG.md`.

All Java paths below are under `src/main/java/net/ofatech/supernaturalbloodlines/` unless they start with `src/`, `docs/` or `CHANGELOG`.

---

### Task 1: Slot catalog

**Files:**
- Create: `core/appearance/Slot.java`, `core/appearance/SlotCatalog.java`
- Test: `src/test/java/net/ofatech/supernaturalbloodlines/core/appearance/SlotCatalogTest.java`

**Interfaces:**
- Produces: `enum Slot { HAIR, HORNS, HEAD, EARS, EYES, MOUTH, SKIN, WINGS, TAIL, AURA, LOWER }` (this order is the gallery's order) with `Optional<EquipmentSlot> armour()` and `String key()` (lowercase name).
- Produces: `SlotCatalog.slotOf(String piece) -> Optional<Slot>`, `SlotCatalog.pieces(Slot) -> List<String>` (in `PieceNames.ALL` order), `SlotCatalog.PALETTE: List<Integer>` (8 RGB ints), `SlotCatalog.MAX_PIECES = 4`.

The mapping (my call; it replaces the spec's single "extra" slot with HEAD, MOUTH, AURA and LOWER so every piece has exactly one home):

| Slot | Pieces | Armour |
|---|---|---|
| HAIR | none yet (stage 3) | HEAD |
| HORNS | horns_small, horns_large, horns_curved, horn_single | HEAD |
| HEAD | crown, halo, leaf_crown, skull_mask, void_head | HEAD |
| EARS | beast_ears, fox_ears, ears_pointed, antennae, gill_fins | HEAD |
| EYES | wolf_eyes, kakugan, extra_eyes, eye_stalk | HEAD |
| MOUTH | tusks, mandibles, tentacles_face | HEAD |
| SKIN | ghoul_veins, fur_overlay, scale_overlay, bone_overlay, chitin_overlay, stone_overlay, bark, oni_skin, metal_overlay, doll_joints | CHEST |
| WINGS | wings_feathered, wings_leather, wings_insect | CHEST |
| TAIL | tail_fox, tails_fox_three, tails_fox_six, tails_fox_nine, tail_lizard, tail_wolf, tail_monkey, tail_scorpion | LEGS |
| AURA | flame_aura, crystal_shards | none |
| LOWER | ghost_lower, serpent_lower, spider_lower | LEGS |

PALETTE: `0xD8B25A, 0xEDE3C8, 0x2B2B33, 0x8E1B22, 0x3A6FA8, 0x3F8A5C, 0xB9C2CC, 0x6A3FA0` (the mockup swatches).

- [ ] **Step 1: Write the failing test**

```java
@Test void everyPieceHasExactlyOneSlot() {
    for (String p : PieceNames.ALL) assertTrue(SlotCatalog.slotOf(p).isPresent(), p);
    long total = Arrays.stream(Slot.values()).mapToLong(s -> SlotCatalog.pieces(s).size()).sum();
    assertEquals(PieceNames.ALL.size(), total);
}
@Test void hairIsEmptyAndHornsInOrder() {
    assertEquals(List.of(), SlotCatalog.pieces(Slot.HAIR));
    assertEquals(List.of("horns_small", "horns_large", "horns_curved", "horn_single"), SlotCatalog.pieces(Slot.HORNS));
}
@Test void unknownPieceHasNoSlot() { assertTrue(SlotCatalog.slotOf("not_a_piece").isEmpty()); }
@Test void armourOfSlots() {
    assertEquals(Optional.of(EquipmentSlot.HEAD), Slot.HORNS.armour());
    assertEquals(Optional.of(EquipmentSlot.CHEST), Slot.WINGS.armour());
    assertEquals(Optional.of(EquipmentSlot.LEGS), Slot.TAIL.armour());
    assertEquals(Optional.empty(), Slot.AURA.armour());
}
@Test void paletteHasEightColours() { assertEquals(8, SlotCatalog.PALETTE.size()); }
```

- [ ] **Step 2: Run it, expect a compile failure** — `.\gradlew.bat test --tests "*SlotCatalogTest"`
- [ ] **Step 3: Implement `Slot` and `SlotCatalog`** (an immutable `Map<String, Slot>` built from the table; `pieces` filters `PieceNames.ALL` by slot).
- [ ] **Step 4: Run it, expect PASS.**
- [ ] **Step 5: Commit** — `git commit -m "feat(appearance): the slot catalog"`

---

### Task 2: Choices model with codecs and cleaning

**Files:**
- Create: `core/appearance/SlotChoice.java`, `core/appearance/FormChoices.java`, `core/appearance/LookChoices.java`
- Test: `src/test/java/net/ofatech/supernaturalbloodlines/core/appearance/LookChoicesTest.java`

**Interfaces:**
- Consumes: `Slot`, `SlotCatalog` (Task 1).
- Produces:
  - `record SlotChoice(Optional<List<String>> pieces, int tint, int up, int forward, int size, boolean hideArmour)`; `SlotChoice.DEFAULT` = (empty, -1, 0, 0, 100, false); `boolean isDefault()`; `SlotChoice cleaned(Slot slot)` (pieces filtered to `SlotCatalog.pieces(slot)`, de-duplicated, first 4 kept; tint to -1 if outside 0..7; up/forward clamped -8..8; size clamped 50..150; hideArmour false when `slot.armour()` is empty); `CODEC`, `STREAM`.
  - `record FormChoices(Map<Slot, SlotChoice> slots)`; `EMPTY`; `SlotChoice of(Slot)` (DEFAULT when absent); `FormChoices with(Slot, SlotChoice)` (a default choice removes the entry); `CODEC` (map keyed by `Slot.key()`, unknown keys dropped), `STREAM`.
  - `record LookChoices(Map<Form, FormChoices> forms)`; only `Form.HUMAN` and `Form.TRUE` keys are kept; `EMPTY`; `FormChoices of(Form)`; `LookChoices with(Form, Slot, SlotChoice)`; `LookChoices reset(Form)`; `boolean isEmpty()`; `CODEC`, `STREAM` (at most 2 forms × 11 slots on the wire).

- [ ] **Step 1: Write the failing tests**

```java
@Test void codecRoundTrip() {
    LookChoices c = LookChoices.EMPTY.with(Form.HUMAN, Slot.HORNS, new SlotChoice(Optional.of(List.of("horns_curved")), 2, 1, -1, 110, true));
    var json = LookChoices.CODEC.encodeStart(JsonOps.INSTANCE, c).getOrThrow();
    assertEquals(c, LookChoices.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
}
@Test void noneIsAnEmptyListAndDiffersFromDefault() {
    SlotChoice none = new SlotChoice(Optional.of(List.of()), -1, 0, 0, 100, false);
    assertFalse(none.isDefault());
    assertTrue(SlotChoice.DEFAULT.isDefault());
}
@Test void choosingDefaultRemovesTheEntry() {
    LookChoices c = LookChoices.EMPTY.with(Form.TRUE, Slot.TAIL, new SlotChoice(Optional.of(List.of()), -1, 0, 0, 100, false)).with(Form.TRUE, Slot.TAIL, SlotChoice.DEFAULT);
    assertTrue(c.isEmpty());
}
@Test void sanitizeDropsEverythingOutOfCatalog() {
    SlotChoice raw = new SlotChoice(Optional.of(List.of("tail_fox", "horns_small", "horns_small", "horns_large", "horns_curved", "horn_single", "x")), 99, 1000, -1000, 5, true);
    SlotChoice c = raw.cleaned(Slot.HORNS);
    assertEquals(Optional.of(List.of("horns_small", "horns_large", "horns_curved", "horn_single")), c.pieces());
    assertEquals(-1, c.tint()); assertEquals(8, c.up()); assertEquals(-8, c.forward()); assertEquals(50, c.size());
    assertFalse(new SlotChoice(Optional.empty(), -1, 0, 0, 100, true).cleaned(Slot.AURA).hideArmour());
}
@Test void resetClearsOneFormOnly() {
    SlotChoice none = new SlotChoice(Optional.of(List.of()), -1, 0, 0, 100, false);
    LookChoices c = LookChoices.EMPTY.with(Form.HUMAN, Slot.EARS, none).with(Form.TRUE, Slot.EARS, none).reset(Form.HUMAN);
    assertTrue(c.of(Form.HUMAN).slots().isEmpty()); assertEquals(none, c.of(Form.TRUE).of(Slot.EARS));
}
@Test void streamRoundTrip() { /* encode with STREAM into Unpooled.buffer(), decode, assertEquals */ }
```

- [ ] **Step 2: Run, expect compile failure** — `.\gradlew.bat test --tests "*LookChoicesTest"`
- [ ] **Step 3: Implement the three records.** Decoding always runs `cleaned(slot)` so data from disk or wire is clean.
- [ ] **Step 4: Run, expect PASS.**
- [ ] **Step 5: Commit** — `git commit -m "feat(appearance): slot choices with codecs and cleaning"`

---

### Task 3: The resolver and the gallery tiles

**Files:**
- Create: `core/appearance/SlotLooks.java`
- Test: `src/test/java/net/ofatech/supernaturalbloodlines/core/appearance/SlotLooksTest.java`

**Interfaces:**
- Consumes: Tasks 1–2.
- Produces:
  - `static <T> List<T> resolve(List<T> drawnToday, List<T> raceAll, Function<T,String> name, Function<T,Integer> tint, BiFunction<String,Integer,T> make, FormChoices choices, Set<Slot> offered)`: for each slot in `offered` with a non-default choice, the pieces of `drawnToday` in that slot are replaced: an empty list draws nothing; an explicit list draws those pieces, each with the race's tint for that piece when `raceAll` has it (else `Tint.NONE`), overridden by `PALETTE[tint]` when the choice has a tint. A default choice with a tint ≥ 0 recolours today's pieces in that slot. Slots not in `offered`, and pieces with no slot, are left as they are. Order of the result: today's order, explicit pieces appended in catalog order.
  - `static <T> Set<Slot> offered(List<T> raceAll, Function<T,String> name, boolean humanForm, boolean humanBodied)`: TRUE form: the slots of every race piece; HUMAN form: humanBodied → same, else only slots holding a `PieceNames.CATCH` piece of the race.
  - `record Tile(Kind kind, String piece)`, `enum Kind { RACE, PIECE, NONE }`; `static List<Tile> tiles(Slot slot, List<String> raceInSlot)`: RACE first (only when `raceInSlot` is not empty), then one PIECE per `SlotCatalog.pieces(slot)`, then NONE.
  - `static SlotChoice choiceFor(Tile t, SlotChoice current)`: RACE → current with pieces empty-Optional; PIECE → current with `Optional.of(List.of(piece))`; NONE → current with `Optional.of(List.of())` (fit, tint and hideArmour carried over).

- [ ] **Step 1: Write the failing tests** (use `record P(String name, int tint)` as T; `ALL_ORC = List.of(new P("tusks",-1), new P("horns_large",0x2a2036))`)

```java
@Test void legacyHiddenAndShownUnchangedWithNoChoices() {
    List<P> today = List.of(new P("tusks", -1));
    assertEquals(today, SlotLooks.resolve(today, ALL_ORC, P::name, P::tint, P::new, FormChoices.EMPTY, Set.of(Slot.MOUTH)));
}
@Test void noneRemovesTheSlot() { /* choices MOUTH = none, offered {MOUTH} → List.of() */ }
@Test void explicitPieceReplacesAndTakesRaceTint() {
    // today [horns_small:-1], choice HORNS=[horns_large], offered {HORNS} → [P("horns_large", 0x2a2036)]
}
@Test void paletteTintOverridesRaceTint() { /* same with tint index 3 → P("horns_large", 0x8E1B22) */ }
@Test void choiceForSlotNotOfferedIsIgnored() {
    // choice HORNS=[horns_curved], offered {MOUTH} → result equals today
}
@Test void humanFormOffersOnlyCatchSlotsUnlessHumanBodied() {
    assertEquals(Set.of(Slot.MOUTH), SlotLooks.offered(ALL_ORC, P::name, true, false));
    assertEquals(Set.of(Slot.MOUTH, Slot.HORNS), SlotLooks.offered(ALL_ORC, P::name, true, true));
}
@Test void tilesStartWithRaceAndEndWithNone() {
    var t = SlotLooks.tiles(Slot.HORNS, List.of("horns_large"));
    assertEquals(SlotLooks.Kind.RACE, t.get(0).kind()); assertEquals(SlotLooks.Kind.NONE, t.get(t.size() - 1).kind()); assertEquals(6, t.size());
    assertEquals(SlotLooks.Kind.PIECE, SlotLooks.tiles(Slot.HORNS, List.of()).get(0).kind());
}
@Test void choiceForKeepsFit() { /* current up=3 → PIECE tile choice keeps up=3 */ }
```

- [ ] **Step 2: Run, expect compile failure** — `.\gradlew.bat test --tests "*SlotLooksTest"`
- [ ] **Step 3: Implement `SlotLooks`.**
- [ ] **Step 4: Run, expect PASS.**
- [ ] **Step 5: Commit** — `git commit -m "feat(appearance): resolve slot choices into pieces"`

---

### Task 4: Saved data, service, network, ten saved looks

**Files:**
- Modify: `shared/appearance/AppearanceSaved.java` (add `LOOKS`), `shared/appearance/AppearanceService.java`, `shared/appearance/AppearanceNet.java` (PROTOCOL `"4"`, two payloads), `core/appearance/LookPreset.java` (field `looks`), `core/appearance/PresetBook.java` (`SLOTS = 10`)
- Test: `src/test/java/net/ofatech/supernaturalbloodlines/core/appearance/LookPresetTest.java` (extend), `shared/appearance/gametest/AppearanceGalleryGameTests.java` (new; register it the way `AppearanceTests` registers `AppearanceGameTests`)

**Interfaces:**
- Consumes: Tasks 1–2.
- Produces:
  - `AppearanceSaved.LOOKS`: attachment `appearance_looks`, default `LookChoices.EMPTY`, serialized when not empty, `copyOnDeath()`, synced to the holder and every tracker with `LookChoices.STREAM` (same as `HIDDEN`).
  - `AppearanceService.choose(ServerPlayer p, Form form, Slot slot, SlotChoice choice) -> boolean` (false with the part off or a form other than HUMAN/TRUE; stores `choice.cleaned(slot)`).
  - `AppearanceService.reset(ServerPlayer p, Form form) -> boolean` (clears that form's choices; HUMAN also sets `HIDDEN` and `SHOWN` to `HiddenPieces.NONE`).
  - `AppearanceNet.Choose(String form, String slot, SlotChoice choice)` id `appearance_choose`; `AppearanceNet.Reset(String form)` id `appearance_reset`; static `handleChoose(ServerPlayer, Choose) -> boolean` refusing unknown names.
  - `LookPreset` gains a 7th component `LookChoices looks` (codec `optionalFieldOf("looks", LookChoices.EMPTY)`; the 6- and 5-argument constructors stay, with `EMPTY`); `capture` stores `p.getData(LOOKS)`, `apply` writes it (part on only), `allowing(pieces=false)` drops it.

- [ ] **Step 1: Write the failing tests**

Unit (`LookPresetTest`):
```java
@Test void oldPresetJsonWithoutLooksParses() { /* {"name":"a","hidden":["tail_fox"]} → looks() == LookChoices.EMPTY */ }
@Test void bookOfThreeBecomesTen() { assertEquals(10, new PresetBook(List.of(LookPreset.EMPTY, LookPreset.EMPTY, LookPreset.EMPTY)).slots().size()); }
```
GameTests (`AppearanceGalleryGameTests`, each `@GameTest(template = "empty")`, succeeding early when the race forms part is off, as `AppearanceGameTests` does):
- `chooseStoresCleanedChoice`: choose HUMAN/HORNS with pieces `["horns_curved","tail_fox"]`, tint 99 → stored pieces `["horns_curved"]`, tint -1.
- `garbageChoiceChangesNothing`: `handleChoose` with form `"WEREWOLF"` and slot `"nope"` → false, `LOOKS` still `EMPTY`.
- `choicesSurviveDeathAndSyncToTrackers`: the same pattern as the existing HIDDEN death and sync tests, with `LookChoices.STREAM`.
- `resetHumanClearsLegacySets`: HIDDEN={"tail_fox"}, SHOWN={"horns_large"}, a HUMAN choice → `reset(HUMAN)` → all three empty; a TRUE choice survives.
- `presetSavesAndAppliesChoices`: choose, `save(p, 7, "x")`, reset, `apply(p, 7)` → choice back; slot 9 valid, slot 10 refused.
- `oldPresetWithoutLooksApplies`: a slot holding a 6-component `LookPreset` with hidden `{"tail_fox"}` → `apply` true, HIDDEN restored, LOOKS stays EMPTY.

- [ ] **Step 2: Run, expect failures** — `.\gradlew.bat test --tests "*LookPresetTest"`, then the GameTest run (`.\gradlew.bat runGameTestServer`)
- [ ] **Step 3: Implement** the attachment, the service methods, the two payloads (same `optional()` registrar), the preset field and `SLOTS = 10`. Class comment of `AppearanceNet`: "protocol 4: the gallery payloads".
- [ ] **Step 4: Run** `.\gradlew.bat test` and the full GameTest run; expect all PASS (update any existing test that asserted 3 slots).
- [ ] **Step 5: Commit** — `git commit -m "feat(appearance): saved slot choices, ten saved looks, protocol 4"`

---

### Task 5: Draw the choices (pieces, tint, fit, hidden armour)

**Files:**
- Modify: `parts/raceforms/client/body/FormLooks.java`, `parts/raceforms/client/pieces/PiecesLayer.java`, `shared/appearance/PreviewOverride.java`
- Create: `parts/raceforms/client/mixin/HideArmourMixin.java`; register it in the `client` array of `src/main/resources/supernaturalbloodlines.supernatural.mixins.json` (add the array if absent)
- Test: `src/test/java/net/ofatech/supernaturalbloodlines/shared/appearance/PreviewOverrideTest.java` (extend)

**Interfaces:**
- Consumes: Tasks 1–4.
- Produces:
  - `FormLooks.Entry` gains `FormChoices choices` (EMPTY when none applies).
  - `PreviewOverride.choices(UUID player, Form form, LookChoices saved) -> FormChoices`: the saved choices with the hovered tile's choice on top (`PreviewOverride.hover(UUID, Form, Slot, SlotChoice)`, `PreviewOverride.clearHover(UUID)`); with no hover, `saved.of(form)`.
  - `HideArmourMixin`: injects at the head of `HumanoidArmorLayer.renderArmorPiece(PoseStack, MultiBufferSource, LivingEntity, EquipmentSlot, int, HumanoidModel)` and cancels when the entity is a player whose `FormLooks` entry has a drawn slot with `hideArmour` whose `armour()` equals that `EquipmentSlot`.

Changes:
- `FormLooks.update`: `choices = PreviewOverride.choices(id, form, p.getData(AppearanceSaved.LOOKS))`, with form HUMAN for the `FormView.NONE` (worn marks) branch and the human branch, TRUE for the true branch. Pass today's list as `drawnToday`, `look.pieces()` (or `LookAssets.worn(race)`) as `raceAll`, and `SlotLooks.offered(...)` for that form. True form with a body or creature drawn: pieces stay empty as today (choices apply to piece looks only in this stage).
- `PiecesLayer.draw`: before `part.render`, for the piece's slot choice: `pose.translate(0, -up/16f, -forward/16f)` and `pose.scale(size/100f, size/100f, size/100f)` when they differ from 0/0/100. Face pieces (`drawFace`) take no fit.

- [ ] **Step 1: Write the failing test** (`PreviewOverrideTest`): `hoverOverridesOneSlotThenClears` — saved HUMAN/EARS=none, hover HUMAN/HORNS=[horns_curved] → both present; `clearHover` → only EARS.
- [ ] **Step 2: Run, expect failure** — `.\gradlew.bat test --tests "*PreviewOverrideTest"`
- [ ] **Step 3: Implement** FormLooks, PiecesLayer, PreviewOverride and the mixin.
- [ ] **Step 4: Run** `.\gradlew.bat test`, the full GameTest run, build the jar and copy it into the test client (`C:\Users\caiom\curseforge\minecraft\Instances\OFA - Holy Packs (Client)\mods`, replacing the previous `supernaturalbloodlines-*.jar`). In game: an existing player looks the same.
- [ ] **Step 5: Commit** — `git commit -m "feat(race-forms): draw slot choices, fit and hidden armour"`

---

### Task 6: The gallery route in the hub

**Files:**
- Create: `parts/supernatural/client/hub/page/GalleryModel.java`, `parts/supernatural/client/hub/page/GalleryPanel.java`
- Modify: `parts/supernatural/client/hub/HubScreen.java` (`openAppearance()` sets the `appearance` route like `openMoon()` instead of opening the studio screen), `parts/supernatural/client/hub/HubPages.java` (`APPEARANCE = new GalleryPanel()`), `src/main/resources/assets/supernaturalbloodlines/lang/en_us.json`
- Delete: `parts/supernatural/client/hub/page/AppearancePanel.java` (unused once the route is the gallery; `shared/hub/profile/AppearanceModel.java` stays while the studio screen uses it)
- Test: `src/test/java/net/ofatech/supernaturalbloodlines/parts/supernatural/client/hub/page/GalleryModelTest.java`

**Interfaces:**
- Consumes: Tasks 1–5; `FormClientView.get()`, `StudioTabs.of(...)`, `LookAssets.of(family).of(race)` (the race's pieces and `humanBodied`), `AppearanceStudioScreen(Screen parent, StudioTabs.Tab want)` for the tabs not in the gallery.
- Produces:
  - `GalleryModel.tabs(List<StudioTabs.Tab> studio) -> List<GalleryModel.TabRow>`, `TabRow(String key, boolean inGallery, StudioTabs.Tab tab)`: HUMAN and TRUE are `inGallery`; FACE, MIMICRY, VAMPIRE, WEREWOLF rows open the studio at that tab.
  - `GalleryModel.slots(Set<Slot> offered) -> List<Slot>` in `Slot` order; `GalleryModel.valueLabel(SlotChoice c) -> String` key: default → `"race"`, empty list → `"none"`, one piece → `"piece"`, more → `"mixed"`.

Layout (follows the approved frames; MAIN and SIDE regions as each theme places them):
- MAIN: title "Appearance", line "<race> · <form>", the form tabs (`TabRow`s), the preview (player entity, drag to turn; move `drawEntity` from the studio screen into a shared helper), the "Armour" preview chip (armour on the preview only), then the slot list (`GalleryModel.slots`) with each slot's value, the selected slot marked with the theme accent.
- SIDE: the selected slot's title, "N variants", the tiles of `SlotLooks.tiles` as framed text tiles (the race tile starred; stage 3 brings thumbnails), the 8 palette swatches plus "own colour" (-1), "Your Fit" steppers (Up, Forward, Size), the "Hide … under it" toggle when `slot.armour()` is present, then "Reset to race default", "Save as a new look", "Apply" and the saved-look selector cycling 1–10 (empty ones read "empty").
- Hovering a tile calls `PreviewOverride.hover`; leaving the tiles or closing calls `clearHover`. A click sends `AppearanceNet.Choose` with `SlotLooks.choiceFor`. Steppers, swatches and the toggle send `Choose` with the changed field. Reset sends `Reset`. Saved looks use the existing `Preset` payload.
- With the race forms part off or no race forms: MAIN shows the existing "no forms" text and only the studio links.
- Use `PageWidgets.button/stepper/toggle`, `PageKit.title/wrapped`, `f.theme()` colours and `t.drawRule`; nothing hand-coloured.
- Lang keys under `supernaturalbloodlines.studio.gallery.`: `title`, `slot.<key>` for every slot, `value.race` ("Race look"), `value.none` ("None"), `value.mixed` ("Mixed"), `variants` ("%s variants"), `colour`, `colour.own`, `fit`, `fit.up`, `fit.forward`, `fit.size`, `hide.head` ("Hide helmet under it"), `hide.chest` ("Hide chestplate under it"), `hide.legs` ("Hide leggings under it"), `reset` ("Reset to race default"), `save` ("Save as a new look"), `apply`, `look` ("Saved look %s of 10"), `look.empty`, `preview.armour`, `seen` ("Everyone sees your look. Only you see your adjustments."). Piece names reuse the existing `supernaturalbloodlines.raceform.piece.<name>` keys.

- [ ] **Step 1: Write the failing tests** (`GalleryModelTest`): `humanAndTrueAreInGalleryOthersOpenStudio`; `slotsFollowEnumOrder` (offered {TAIL, HORNS} → [HORNS, TAIL]); `valueLabels` (default → "race", `Optional.of(List.of())` → "none", one → "piece", two → "mixed").
- [ ] **Step 2: Run, expect failure** — `.\gradlew.bat test --tests "*GalleryModelTest"`
- [ ] **Step 3: Implement** `GalleryModel`, `GalleryPanel`, the route change and the lang keys; delete `AppearancePanel`.
- [ ] **Step 4: Run** `.\gradlew.bat test` (includes `BlendRestoredScanTest` and `ModRefsSourceTest`), the full GameTest run, build, copy the jar to the test client.
- [ ] **Step 5: Commit** — `git commit -m "feat(hub): the appearance gallery route"`

---

### Task 7: Screenshots, Manas Cosmetics check, docs and changelog

**Files:**
- Modify: `parts/supernatural/client/hub/DevShots.java` (an `appearance` page: opens the hub, calls `openAppearance()`, selects HUMAN and the first slot), `docs/parts/race_forms.md` (a "Gallery (stage 1)" section: slot table, choice rules, protocol 4, ten looks), `CHANGELOG.md` (Unreleased)
- Create: `docs/superpowers/specs/2026-12-11-cosmetic-gallery-stage-1-check.md` (what was seen)

- [ ] **Step 1: Screenshots.** `.\gradlew.bat runClient` with JVM args `-Dsupernaturalbloodlines.devshots=grimoire:appearance,blood_moon:appearance,tensura:appearance -Dsupernaturalbloodlines.devshots.scales=2,4 -Dsupernaturalbloodlines.devshots.demo=true -Dsupernaturalbloodlines.devshots.quit=true`. Expected: six PNGs in `run/screenshots/devshots/`. Compare each with its Figma frame; list the differences in the check file and fix layout ones before moving on.
- [ ] **Step 2: Manas Cosmetics check.** Add `manas_cosmetics-neoforge-1.0.7.jar` (client jar) with Architectury API ≥ 13.0.8 to the test client, equip one of its head cosmetics on a player whose race wears horns. Record whether both draw and whether they clash. If they clash on a slot, add `boolean yieldManas` to `SlotChoice` (Task 2 codec, default false) that skips drawing our slot, and a toggle "Leave this slot to Manas Cosmetics" shown only when `ModList.get().isLoaded("manas_cosmetics")`; otherwise write "no clash, no option added". Remove the jars from the test client afterwards.
- [ ] **Step 3: Docs and changelog.** Changelog lines: a gallery per slot; ten saved looks; a personal fit; hide armour under a piece; "server and every player need the same jar (appearance protocol 4)".
- [ ] **Step 4: Full run.** `.\gradlew.bat test`, the full GameTest run, build, copy the jar to the test client; the owner checks the gallery in game and approves before stage 2.
- [ ] **Step 5: Commit** — `git commit -m "docs: the appearance gallery, stage 1"`

---

## Left out of stage 1 (later stages, per the spec)

Thumbnails and new art (stage 3), hair recolour (stage 3), the per-variant fit sidecar and the op fit editor (stage 3, with the art pipeline), Vampirism and Werewolves as slots (stage 2), body variants for true forms (stage 4), addon variants (stage 5).
