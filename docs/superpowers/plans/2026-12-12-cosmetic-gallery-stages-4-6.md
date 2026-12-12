# Cosmetic Gallery, Stages 4-6 (show races, character features, addon families)

**Owner (2026-12-12):** stage 4 approved as planned; stage 5 changed: no copies of character skins and no addon models, only our own models and pieces built from each character's features (anime, manga, wiki) so the mod is rich in honest, stylish, correct cosmetics; stage 6 approved. Build all stages; do NOT release 0.7.0 (owner validates first). Builders may be other models; every batch is checked by Claude Opus 5.5 before it is accepted.

Spec: `docs/superpowers/specs/2026-12-11-cosmetic-gallery-design.md` (show table, Human form, Style guide). Reference stage: `docs/superpowers/plans/2026-12-12-cosmetic-gallery-stage-3-slime.md` and its report `.superpowers/sdd/2026-12-12-stage3-slime/report.md` — every batch copies its pipeline (Blockbench sources in `tools/art/blockbench/`, exported geometry, `looks.json`, gallery variants, live tiles) and follows `docs/art/style-guide.md`.

## Binding rules

- **Owner 2026-12-12: no character hair.** No race or character gets a hair default or a hair-shape piece. Only features: horns, special eyes, scales, marks, ears, tails, wings, true-form bodies. The player's own hair stays theirs (the neutral HAIR colour slot is a player option only).
- **Canon only, verified.** Every feature must be manga/anime canon. Before a batch is modelled, a canon sheet per character/race (`docs/art/canon/<name>.md`) lists each feature with at least one citation (wiki section with the chapter/episode it cites, or the manga chapter / anime episode directly) and marks it `confirmed` or `unconfirmed`. Only `confirmed` features are built. `docs/art/show-characters.md` is an unchecked first pass and must not be used as a source on its own (it already contains doubtful claims, e.g. Veldora's horn count and face marks).
- **Dragon race: our own Veldora-inspired dragon body,** customizable like the other cosmetics: body parts as slots (horns, head crest, wings, tail, back spines, scale pattern) each with variants, plus colour (swatches + custom picker for scales, underside and wing membrane), and eyes using the eye styles. The default is the canon Veldora look. Addon models (tensura_neb) may be opened only as visual reference; nothing from them is read at runtime or copied.

- Human forms carry features on the player's own skin (eyes, horns, ears, tails, wings, marks); never a whole character skin and never a character's hair (#1741).
- All art is ours; nothing read or copied from tensura_neb or any addon (#1743 updated).
- Offered pieces come from the race's whole evolution tree incl. merges; empty slots locked (#1751).
- Nobody's current look changes; new defaults only for new players or Reset (#1742).
- Each slot a show race offers: the show look (starred, sorted first) plus at least two real shape alternatives, plus None where optional.
- Each batch: unit tests, full GameTests, build, jar into the test client, DevShots of every new look (true form front/side/back three-quarter, with and without armour and a sword; human form defaults; gallery slots in all three themes).

## Stage 4 batches (show table rows 2-19)

| Batch | Rows |
|---|---|
| 4A | 2 True Dragon (our customizable Veldora-inspired dragon body; human-form features only, e.g. eyes, canon-checked), 3 Ogre/Kijin/Oni (horn sets 1/2/pair, red or purple eyes), 4 Dragonoid (Milim: horns, wings, tail, eyes; no hair) |
| 4B | 5 Vampire (Luminous features: heterochromia red/blue, wings if canon; no hair), 6 Daemon (Diablo: eyes; horns and wings shown or hidden; no hair), 7 Wolf (Ranga: black wolf, star mark, horn), 8 Lizardman/Dragonewt (Gabiru; dragonewt scales, horns, tail) |
| 4C | 9 Goblin/Hobgoblin, 10 Orc (Geld for Orc Disaster), 11 Beastfolk (lion ears, tail; Carrion beast form body), 12 Harpy (Frey: wings, talons) |
| 4D | 13 Elf/Dwarf/Merfolk (ears; fins and scales), 14 Giant (Dagruel), 15 Skeleton (Adalmann), 16 Dryad (Treyni) |
| 4E | 17 Spirits and elementals (Ifrit-style flame body, humanoid elemental), 18 Angels (halo, wings), 19 Human line (saint and divine: halo, eyes) |

| 4D-later | Merfolk forearm fin and webbed hands (left out of 4D; build once canon-confirmed) |
| 4D-later | Dwarf beard (owner 2026-12-12: race-wide hair/beard features are allowed), coloured from the player's own hair, with 2+ shape alternatives |

## Stage 5: named character variants (our own art)

For each iconic character, one extra starred-set of variants built from their official look, offered to the matching race tree: Veldora (dragon body variant set and human-form features), Milim, Benimaru/Shuna/Shion (Kijin horns and eyes), Diablo, Luminous, Carrion (Royal Beast form body), Ranga, Gabiru, Geld, Treyni, Rimuru (done in stage 3). Named "<Character> look". Research each on the Tensura wiki (EN `https://tensura.fandom.com/api.php?action=parse&page=<Title>&format=json&prop=wikitext`, PT wiki) and note EN/PT conflicts.

## Stage 6: addon families quality pass

Family by family (Mysticism, Ascension, Horizons, Kumodesu (only where Kumodesu does not draw its own), SlimeThrone, ours) to the style guide: palettes, shade ramps, outlines, bone counts, animation set, armour/sword checks; replace the placeholder piece textures listed in `docs/superpowers/specs/2026-12-05-race-cosmetics-audit.md` first.

## Process per batch

0. Canon pass: a researcher writes the batch's canon sheets; a second, different model re-checks every `confirmed` feature against its citation and demotes any it cannot verify. Only then does modelling start.
1. Builder subagent (the controller picks the best-fit model per batch from anthropic, 8token or openai; 8token only ever as a subagent) builds the batch on `feature/cosmetic-gallery`, one commit per row, and writes `.superpowers/sdd/2026-12-12-stage<N>/<batch>-report.md` with shot paths.
2. Checker subagent (model: anthropic/claude-opus-5-5 high) reads the brief, the diff and every shot, judges show accuracy and style-guide compliance, and lists concrete fixes; the builder fixes; the checker re-reads until it passes (max 3 rounds, then the controller rules).
3. Controller (me) reads the representative shots, records the batch in the ledger, and starts the next batch. Batches run one at a time (one worktree).
