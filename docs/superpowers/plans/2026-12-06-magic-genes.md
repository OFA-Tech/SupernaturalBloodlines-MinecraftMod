# Magic genes (Witch, Siphoner, Vampire lineage) and the gene rites Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans. Steps use checkbox syntax.

**Goal:** Three new hidden genes (Witch, Siphoner, Vampire lineage) on the Genes page, a gene-aware Rite of Ancestral Calling, a tribrid route for a witch-werewolf with the lineage gene, and four rites that give genes. Genes are a bonus path: nobody is locked out of a basic species.

**Architecture:** One new pure record `MagicGenes(witch, siphoner, lineage, rolled)` on `BloodlineState` (saved in `Extra`, lenient defaults), read through `Genes` like the other three genes (`has`, `rolled`, `forClient`, `reveal`). Rolls and the migration are pure in `core/bloodline/MagicGenes`; a login listener in the species part applies them. The Ancestral Calling table and the lineage death are `BloodlineRules` outcomes. Gift rites are four `RiteFactory` classes in `speciesrites/rite`, with rite JSON, book data from `RitesBook`, `RiteUnlockTable` entries and lang.

**Tech Stack:** NeoForge 1.21.1, Java 21, JUnit 5, NeoForge GameTest, Enchanted rite framework.

**Spec:** `docs/superpowers/specs/SPECIES-RULES.md` (R10a, R60-R71, new R510 onward).

## Global Constraints

- New rule numbers from R510 (other builders use R482-R509).
- Chances are admin config in `SpeciesConfig` and `AdminEntries`: `witch_gene_chance` 0.10, `siphoner_gene_chance` 0.03, `vampire_lineage_gene_chance` 0.02.
- Siphoner never with Witch from the roll. Doppelganger and Ripper are not giftable.
- A client never gets an undiscovered gene; Jade shows nothing; `CompatSecrecyScanTest` stays green.
- No review-round tags in comments.

## Review Focus

- A player with no magic gene still becomes a witch or siphoner by the rite (75/25), with no gene needed.
- A carrier is never turned into the other species by the rite's random roll.
- A witch carrier who turns vampire still loses magic (R61); lineage gene alone does nothing.
- Migration runs once and never overwrites a rolled or commanded gene.
- A refusal of a gift rite (excluded gene, wrong caster, bad blood) returns the ingredients and changes nothing.

### Task 1: Pure model (`MagicGenes`, `Genes`, codec)
- Files: `core/bloodline/MagicGenes.java` (new), `Genes.java`, `BloodlineState.java`; tests `MagicGenesTest`, `GeneViewTest`, `BloodlineStateTest`.
- Produces: `MagicGenes.roll(double magic, double lineage, double witchChance, double siphonerChance, double lineageChance)`, `MagicGenes.migrate(BloodlineState)`, `Genes.WITCH|SIPHONER|VAMPIRE_LINEAGE`, `Genes.ALL` of six.
- [ ] failing tests, run, implement, run, commit.

### Task 2: Config, login roll, migration, `/sb test gene`
- Files: `SpeciesConfig`, `AdminEntries`, `parts/species/magicgene/MagicGeneRoll.java`, `SpeciesPart`, `TestGenes`; tests `AdminEntriesTest`, `TestArgsTest`, GameTest `MagicGeneGameTests`.
- [ ] failing tests, implement, commit.

### Task 3: Rules (Ancestral Calling table, lineage death) and the rite
- Files: `BloodlineRules`, `BloodlineEvent`, `AncestralCallingRiteFactory`, `TransitionHandler`; tests `BloodlineRulesTest`, `AncestralCallingTableTest`, GameTests.
- Table: no gene -> 75/25 by `siphoner_chance`; witch gene -> witch; siphoner gene -> siphoner. Carrier bonus (lead's pick): +1 skill point. A rite-made witch or siphoner gets the matching gene, known.
- Lineage death: species witch (or witch layer) in the werewolf faction with the lineage gene dies -> tribrid at once (R64 path), reveals the gene, own message.
- [ ] failing tests, implement, commit.

### Task 4: Genes page
- Files: `BloodlineGenes`, `BloodlinePage`, `HubSnapshotPayload`, `DevDemo`, lang; tests view/secrecy.
- Six vials, two rows of three, all three themes, placeholder colours.

### Task 5: Gift rites
- Rites: `kindred_magic` (Witch gene), `drained_vessel` (Siphoner gene), `moonblood` (werewolf gene), `old_blood` (Vampire lineage). Factory `GeneGiftRiteFactory(gene)`, rite JSON, `RiteUnlockTable`, `RitesBook` CATS and ICON, lang, regenerate the book.
- [ ] failing GameTests, implement, regenerate book, commit.

### Task 6: Docs, CHANGELOG, wiki, verification
- `SPECIES-RULES.md` (R60-R71 amendments, R510+), `docs/parts/species.md`, `docs/parts/species_rites.md`, wiki `Rites`, `Werewolves-And-Packs`, `Configuration`, `Rules-Reference`, CHANGELOG `## Unreleased`.
- `CI=true ./gradlew test --rerun-tasks`, then the five GameTest sets through `tools/ci-gametest.sh`.
