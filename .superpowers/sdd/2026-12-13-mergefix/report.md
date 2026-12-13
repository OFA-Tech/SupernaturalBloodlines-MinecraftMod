# Merged-lines fix (must 1 of the post-merge check)

Branch `feature/cg-mergefix`, based on e2f9afe5f. Lead fixer: Claude Opus 5.5.

## Root cause

`EvolutionLine.mergedLines` (f641f1709) walked up from each merge group to every graph root, then took every branch below each root. In the race graph, Tensura's `WightRace` lists `tensura:human` as a next evolution (Ascension's mixin adds `cursed_mariner` and `zombie` to it as well). That makes Wight a root above Human, so the walk came back down through Wight into the whole undead tree: skeletons, liches, dullahans, the mariner line and zombies.

- **A13 (restricted human)** went from 12 to 30 races.
- **A04 (bloodfiend)** went from 11 to 34 races.

The same "every branch below a root" step also pulled in smaller trees:
- The Direwolf root brought in the star wolf line for A06.
- The Beastfolk root brought in the Tengu line for A11 and A12.
- The angel roots brought in Divine Angel and Cosmic Deity for A09.
- The fire ant line came in for A16.

`RaceChangeReset` decides `RaceChange.wipes` from the same `RaceLine.tree`, so the over-wide line also changed which race changes reset the look. For example, Human to Wight King did not reset any more.

## The actual Wight / Human path (from the data)

The edges below come from `fixtures/race_evolutions.json`, which is read from the race classes in the 2026-12-07 audit:

- `tensura:wight` -> `tensura:human`, `tensura:wight_king`, `ascension:cursed_mariner`, `ascension:zombie` (awakening: `spirit_skeleton`).
- `tensura:human` -> `tensura:enlightened_human`, `tensura:vampire`, `mysticism:bound_enlightenment` (A13 adds this edge) (awakening: `human_saint`).

Wight is **above** Human, never below it. Human's own tree is Human, Enlightened Human, Divine Human, Human Saint, Bound Enlightenment, Heavenly Restriction and the vampire line. Both Human and Wight are first stages in Tensura's start pool (`startingRaces`, `reincarnationRaces`).

## The rule as implemented

`EvolutionLine.mergedLines(all, next, groups, firstStage)`: for each merge group, the line is:

- **Down:** every race on every branch below any member (the kept race and the races merged into it, treated as one node).
- **Up:** every race on the path above any member, stopping at a first stage. A first stage is included, but the walk does not go past it. A race that nothing evolves into ends the walk the same way.
- An ancestor's other branches are never walked.

Every race on a line is offered the union of the line (unchanged from f641f1709). `EvolutionLine.tree` is unchanged.

A first stage at runtime (`RaceLine.firstStages`) is a race in any of Tensura's four non-mastered pools (`startingRaces`, `randomRaces`, `reincarnationRaces`, `reincarnationRandomRaces`), minus the race merge's `start_remove` races. The merge part now installs those through `MergedRaces.installStartRemoved`, so that Ogre and Zombie, which are mid-line, are not treated as first stages. The mastered pools are left out because they start players mid-line (Dragonewt, Vampire, Hobgoblin, High Orc), and counting them would cut Lizardman off the Dragonewt line. If the config cannot be read, the set is empty and the walk falls back to graph roots.

The race-change reset needs no code of its own. It already reads `RaceLine.tree`, which now holds the corrected line, and `MergedLinesTest.aRaceChangeResetsOnlyOutsideTheCorrectedLine` pins this.

## Line sizes, old to new (audit graph, 466 races)

| Group | Old | New |
|---|---|---|
| A01 dragonoid | 15 | 15 (unchanged) |
| A04 bloodfiend | 34 | 11 |
| A06 wolves | 38 | 35 |
| A09 fallen | 21 | 19 |
| A11 kitsune | 16 | 11 |
| A12 soul beast | 13 | 8 |
| A13 restricted human | 30 | 12 |
| A16 insects | 15 | 11 |
| Other 8 groups | | unchanged |

88 races offer a different set of pieces; none gains a piece.

## Before and after examples (what the gallery offers)

- **tensura:human**: 33 to 9 pieces. Lost the Aura, Ears, Horns, Lower, Marks and Mouth slots. Lost skull_mask, bone_overlay, void_head, crown, the 12 skeleton show pieces (sockets, wight_lights, adalmann_flames, teeth, nose, cracks, ribs, collar), flame_aura, gill_fins, tentacles_face, ghost_lower and metal_overlay. Head now offers Halo only, and Skin offers Ghoul veins only (shots).
- **tensura:vampire / ascension:kindred_bloodfiend** (merged into Vampire): 33 to 9 pieces, with the same slots and pieces lost as Human.
- **tensura:ghoul / bloodfiends**: 33 to 5 pieces. Also lost Head and Hinata's eyes.
- **tensura:wight_king, ascension:lich and the dullahans**: 33 to between 4 and 12 pieces. They lost the vampire, ghoul and Hinata eyes and the Human line's halo, but kept the undead pieces of their own tree.
- **tensura:wight**: 33 to 31 pieces. It keeps Human and the vampire line below it (rule #1764) and lost only the ghoul's kakugan and ghoul_veins.
- **mysticism:star_wolf / tempest_star_wolf / storm_spirit_wolf**: dropped off the fang wolves' line (A06) and lost the 33 fang, mystic and spirit wolf bodies. The fang wolves lost wolf_tempest, wolf_star, wolf_constellation and wolf_spirit_storm.
- **ascension and stextras kitsune, beast_lord, spirit_beast**: lost the Tengu pieces (horn_single, crown, wings_feathered). The Tengu lost the fox tails, ears and carrion pieces.
- **tensura:true_dragonewt, lizardman and the A01 line**: no change. A True Dragonewt still gets Milim's claws, tail, horn facet and the souka horns, plus Aura and Marks. A Lizardman still gets the wings and Milim's claws.

## Tests

- `EvolutionLineTest`:
  - New `linesThatShareOnlyARootDoNotShare`, the negative test: root -> {a, b}, and a merge on a; b and b2 stay out.
  - New `theWalkUpStopsAtAFirstStage`.
  - The existing test passes `id -> false`.
- `MergedLinesTest`:
  - Uses the audit instance's start pool, less `startRemoved`.
  - New `aLizardmanIsOfferedTheWingsOfItsLine`.
  - New `unrelatedLinesThatShareOnlyAnAncestorDoNotSharePieces`: Human, Bound Enlightenment, Vampire, Ghoul, Divine Vampire and Kindred Bloodfiend reach no Wight, Lich or Dullahan and are not offered skeleton sockets, ribs, wight lights, Adalmann's flames, skull mask or void head. The A04 line holds Human but not Enlightened Human. No line holds Wight.
  - New `aRaceChangeResetsOnlyOutsideTheCorrectedLine`:
    - These changes reset: Human to Wight King, Vampire to Lich, Kindred Bloodfiend to Death Knight, Human to Wight.
    - These changes keep the look: True Dragonewt to True Dragonoid, Lizardman to Dragonewt, Vampire to Blood Noble, Human to Vampire.
  - The union test (all 16 groups) and the Dragonewt test are unchanged and pass.
- Both new real-data tests failed on the old rule before the fix. I ran them red first: Human reached `tensura:wight`, and the synthetic root test had b and b2 in the line.
- `GalleryNoDuplicateTilesTest` passes. It does not depend on lines.
- Unit test count: 5288 at e2f9afe5f, now 5293 (+2 in `EvolutionLineTest`, +3 in `MergedLinesTest`). `test --rerun`: 5293 run, 0 failures, 0 errors, 4 skipped, rerun after the commit.
- GameTests without addons (`runGameTestServer`): all 3807 required tests passed. `build`: see the commit summary.

## Addon GameTests: base comparison

The jar folder used was `build/addons` without `bettercombat`, because bettercombat needs `playeranimator`, which is in no folder here, and the game will not load with it. That folder holds ascension, ascensioncore, mysticism, puzzleslib, SwordBlockingMechanics, Tensura, Tensura Horizons and tensura_neb.

I ran the same set at 109bdf1a4 (base) and at e2f9afe5f (old rule) in a scratch worktree, and on this branch (fix), with `runGameTestServer -PaddonJars=build/addons-gt`.

These 8 failures are the same at the base, at e2f9afe5f and with the fix:
- `themodekeyshiftandaslotkeysteppredatorback`, `aslotkeywithnomodekeyactivatesanddoesnotchangethemode`, `themodekeyandaslotkeysteppredatorthroughitsfivemodesandaround` and `therightcolumnchangesthemodeinthenextpresetandleavestheactiveonealone`: "tensura:predator was not learned".
- `ascensionlichesareundeadforourrules`: "fixture did not set race ascension:blood_noble".
- `bloodfiendracesqualifyasvampiresforrites`: "fixture did not set race ascension:fledgling_bloodfiend".
- `bloodfiendpicksgettheirfloorandneverloweralevel`: the floors fixture.
- `everywolfandbeastracesetbycommandismapped`: mysticism wolves map to null.

A 9th failure, "Value missing: null@manascore_skill:skills", landed on a different test in each run: `lizardmanogreandgoblinarehumanlikebydefault` at the base, `aflaggedplayerwhochangesracegetsthenewracesdefaults` at e2f9afe5f, and `switchingtheruleoffgivestheoldsetback` on the first fix run. The second fix run did not have it (8 failures). It is a flaky race in Tensura's skill data and does not follow the code.

**The old rule caused none of the 8 failures.** All 8 already fail at 109bdf1a4. The bloodfiend and lich fixtures fail because the race merge redirects the merged Ascension races, not because of the gallery line.

## Shots

Shots were taken with `runSafeShots -PaddonJars=build/addons-gt` and a temporary owo 0.12.15.6-beta.1 swap, which was reverted with `git checkout -- gradle.properties`. They are at scales 2 and 4 in `docs/superpowers/specs/2026-12-13-mergefix-shots/`, with contact sheets `sheet_*`. I read them all. Two new DevScene scenes were added: `real_human_race` (tensura:human) and `real_bloodfiend` (ascension:kindred_bloodfiend, which the merge redirects to Vampire; the log says "kindred_bloodfiend -> tensura:vampire").

- `mfx_dnewt_<theme>-appearance_real_claws_human`: True Dragonewt in human form (`wear_dnewt_humanoid`). Claws shows "None · Race look", Long red, Hooked and Short claws, 4 of 4, in all three themes.
- `mfx_human_<theme>-appearance_real_head_human`: plain Human. Head shows Halo and None (2 of 2), with no skull mask, crown or void head.
- `mfx_human_<theme>-appearance_real_skin_human`: plain Human. Skin shows Ghoul veins and None (2 of 2), with no bone overlay.
- `mfx_bloodfiend_<theme>-appearance_real_head_human` and `..._eyes_human`: Bloodfiend (Vampire). Head shows Halo and None. Eyes shows the vampire and ghoul eyes and Hinata's eyes, with no undead pieces.

## Concerns

1. **A13 makes Human's whole tree one merged line.** Restricted Human is merged into Human, so the A13 line is everything below Human: the Enlightened, Divine and Saint branch, Bound Enlightenment and Heavenly Restriction, and the vampire line. A vampire is therefore offered the Human Saint's halo and Hinata's eyes, and a Divine Human the vampire's pieces. That is what rule #1796 says (every race of a merged line), and it did not change here, but the owner may not expect it.
2. **The A04 line includes Human as an ancestor of Vampire, and Ghoul as a member.** So a plain Human is offered the ghoul's Ghoul veins and kakugan, and this was already so before f641f1709. It follows rules 1 to 3. If the owner wants a plain Human to have no ghoul pieces, the merged line should only apply to races at or below the group, and an ancestor would get the line only through #1764.
3. **First stages come from Tensura's config pools.** A pack that takes Human out of the start pools would let the walk climb past Human to Wight again. Graph roots alone cannot tell Human from mid-line races, because Wight -> Human is a real edge.
4. **The "Halo" tile thumbnail on the Head slot shows no visible halo** (Blood Moon s4). The halo is probably above the cropped tile area. This predates this fix and I did not change it.
5. **`build/addons` contains bettercombat without playeranimator**, so `-PaddonJars=build/addons` does not boot. The addon runs here used `build/addons-gt` (no bettercombat). Whoever added bettercombat to the folder should add playeranimator.
