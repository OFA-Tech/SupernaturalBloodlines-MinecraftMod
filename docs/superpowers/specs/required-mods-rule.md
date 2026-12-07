# The required-mods rule

Every mod but NeoForge is optional (#1236). This mod never forces one, and every split keeps today's behaviour with all mods installed. Every plan follows this page; its Global Constraints carry one line: "Follows `required-mods-rule.md`; the gating scans must stay green". What the 2026-11-30 sweep found and fixed is in `2026-11-30-required-mods-inventory.md`.

## The checklist (every new feature, item, rite, page, setting, payload, data file)

1. **Needs list.** Write down which mods the feature touches. A part's mods are `Part.requiredMods()` only. An `anyOf` part (SUPERNATURAL, HUD, CELESTIALS) guarantees **none** of its anyOf mods. If the feature needs a mod its part does not require, it is gated like any other code outside that part.
2. **Code guard.** Another mod's classes are reached only inside a part that requires that mod, in a mixin whose config plugin applies it only with that mod, or after `ModList.get().isLoaded("<id>")` (see "Code" below).
3. **Data condition.** Data that names `<ns>:` of another mod carries `neoforge:mod_loaded` for it, or `supernaturalbloodlines:part_enabled` for a part whose `requiredMods` include it, or sits in a folder only that mod reads. Entries of another mod in a tag use `{"id": ..., "required": false}`. A rite carries `part_enabled` for the part that registers its factory codec. Its known/sealed advancements carry **no** condition (an advancement that is not loaded loses every player's progress at the next save); code keeps a rite that is not loaded out of view (`RiteUnlocks.present`, `LoadedRites`).
4. **UI gate.** A hub page, launcher, wheel action or provider, Admin row (`SettingEntry.needs`), setting, key bind, tooltip line, creative-tab entry or book link for a mod's feature is hidden when the mod or its part is absent. A client packet for a missing feature is refused, not a crash.
5. **Saved data stays dormant.** Player data our code saves for a part or mod that is later off (our curses, attachments and data components, wolfsbane strains, the rite unlock advancements) is kept in the world and restored when it returns, never dropped. Pattern: core keeps the saved types registered whether the part is on or off (`SpeciesRegistries.registerSaved`, `WolfsbaneStrains.registerSaved`), or registers a stand-in while the part is off (`DormantCurse` for the curses of `enchantedTensura` and `vampirismEnchanted`), all from `AlwaysRegistered.java` (root package, called by `SupernaturalBloodlines`); the rite advancements are always loaded. Items, blocks, entities and effects of an absent mod or part are not registered, so the game drops them as it does for any removed mod. Pin it with a GameTest per saved field.
6. **`keepOnly` runs.** Boot the mod sets the feature touches (see "The matrix") and read the logs; the final task of the plan lists them.

## How the three scans decide

All three are source scans (the other mods' classes are not on the test runtime classpath), in `src/test/java/net/ofatech/supernaturalbloodlines/gating/`, built on `GatingScan` (the mod id to package table, comment and string masking, the part of a path). Each has a known list in `src/test/resources/gating/` of today's offenders. A new offender fails the test, and so does a line whose offender is fixed (delete it). All three lists are empty today; do not add lines to any list without the owner's say. Fix the offender instead.

**Code: `ModRefsSourceTest`.** Every Java file under `src/main/java` is scanned for imports and fully-qualified names of another mod's package. A reference is fine when the file's part requires that mod, when the file is a mixin whose config plugin applies it only with that mod, or when an allow line names a guard that holds. Mixins that target another mod's classes must be gated by their plugin.

The known list (`mod-refs-known.txt`) has one line per (file, mod) with the number of references the file has: a listed file that gains one fails. The allow list (`mod-refs-allow.txt`) has one line per (file, mod): `<file> | <modid> | <guarding file>#<member> | <reason>`. Paths are relative to `src/main/java/net/ofatech/supernaturalbloodlines/`. The member is a method, a constructor, or a top-level `static boolean` flag whose initializer is a plain `isLoaded`. A line holds while one of these is true:

- The guarding file is the file itself: a body of the member checks `isLoaded("<modid>")`, a non-negated check of a part that needs the mod (`GatingScan.gates`), or calls a gate helper.
- Otherwise the member (for a flag, the guarding file) names the file's class, and one of: a body checks `isLoaded("<modid>")`; a body calls a gate helper; a non-negated check of a part that needs the mod comes before the name; the guarding file sits where the mod is sure (its part requires it, its mixin applies only with it); or the guarding file is itself allowed for the mod by a line whose guarding file is not that file.

A Werewolves check counts for Vampirism (Werewolves cannot load without it). A gate helper is a no-argument method of the same file or folder whose whole body is `return <one isLoaded call>;` (`VampirismGate.loaded()`). A guard written inside an offending file retires nothing by itself: a line must name it.

Known limits: a guard is checked to be **in the member**, not proved to dominate the call; the scan does not follow every path into a guarded method; reflection and string class names are invisible to it (review them by hand, and make them fail closed with one warning). `GatingScan.guards`, which `ModRefsSourceTest` uses for `isLoaded`, is a plain text match: a negated or unrelated `isLoaded("<modid>")` in the member counts. `VisibleGatingTest` is negation-aware; this scan is not, so read the guard yourself.

**Data: `DataConditionsTest`.** Every JSON under `data/`, `resourcepacks/` and the Modopedia assets is parsed. An id of another mod (`<ns>:<path>`, also behind `#` and a `<source>/` prefix) must sit where that mod is guaranteed: a `neoforge:conditions` list that holds it (`mod_loaded`; `part_enabled` for a part whose `requiredMods` include it; the list is AND-ed, an `or` guarantees what all branches do; a condition guards its own object), a folder only that mod reads (`data/enchanted/...`, a namespace of the mod, `resourcepacks/vampirism_blood`), or a key our loaders honour (ladder `mods`/`parts`, task `mod`/`part`, a skill file's `kinds` or its own `mod`, as the witch spells' `"mod": "enchanted"`). Tags use `"required": false` for other mods' entries. Rites must carry `part_enabled` for the part that registers their factory (`riteFactory`), and the rite's known/sealed advancements must carry no condition. Every namespace must be ours, vanilla, `c`, `neoforge` or one `GatingScan.modOfNamespace` knows: a new mod's namespace is added there first. The tables at the top of the test (`PACK_MODS`, `FOLDER_MODS`, `PASS_FILES`) list the exceptions, each with its reason. Known limit: a condition is trusted to guarantee a mod by its text; the scan does not check that the loader reading the file honours it.

**UI and payloads: `VisibleGatingTest`.** It checks Other mods badges (`LAUNCHERS`: each `OtherMods.Entry` of `OtherModsOpeners` and `HubClient`), key binds (`KEYS`), wheel providers (`ProviderMods.BY_PROVIDER`), hub pages (`PAGE_MODS`), `openEnchantedBook` links, creative-tab entries, Admin rows (`ADMIN_ROW_BASE`, `SettingEntry.needs`), player settings (`SETTING_MODS`, `NO_MOD_SETTINGS`) and payload handlers (followed two calls deep). What counts as a guard is the `GATES` table in `GatingScan` (the one table every scan reads): the plain `isLoaded("<id>")`, `VampirismGate.loaded()`, `TensuraGate.loaded()`, the Context flags `.werewolves()` and `.enchanted()`, `RiteLinks.hasBook()`; a gate counts when it is not negated and stands in the statement, an enclosing block header, an early `if (!gate) return;` at the method's top level, or (for book links) earlier in the method. A **new** Other mods entry, key, provider, hub page, Admin row that needs a mod, or setting fails the test until it is added to the matching table with its mod, so add it there in the same commit. The server-side lists (Admin rows of a part that is off, creative tabs, the wheel catalogue) are also read live by `PartOffVisibilityGameTests`.

**Logs: `LogCheck`.** Not a source scan: `LogCheckMatrixTest` reads the `latest.log` of every matrix run and prints, per set, the problems (our own errors and warnings outside the allowed list, class-loading and registry errors, a part that failed to initialise). It fails when a saved set has a problem (and is skipped when there is no `build/gating`), so run it after the matrix.

## Adding an allow line

1. Confirm the reference really is unreachable without the mod (read every caller). If you can move the file into the part that requires the mod, do that instead.
2. Add `<file> | <modid> | <guarding file>#<member> | <reason>` to `src/test/resources/gating/mod-refs-allow.txt`, in the order of the file. The reason says which branch of the guard holds ("the only call comes after `isLoaded("enchanted")`").
3. `./gradlew test --tests '*gating*'`. `allowListEntriesStillExist` fails for a stale line (no such member, no reference any more, or the guard gone), which keeps the list honest.
4. A line for data or UI is never an allow line: add the condition or the gate; extend the test's table only for a file only that mod reads, with the reason.

## The matrix

`tools/gating-matrix.ps1` runs `runGameTestServer` once per mod set and saves `latest.log`, `gradle.log`, crash reports and `result.txt` (`state=ran|boot-failed|build-failed|timeout`) under `build/gating/<set>/`, from a reset test world in its own game dir (`build/gating-run`, `-PgameTestDir`; `run/` is never touched). The script exits 1 when a set did not run; Gradle's exit code alone is not enough (an FML dependency stop exits 0): read `result.txt`.

```
pwsh -File tools/gating-matrix.ps1                                   # every default set
pwsh -Command "& ./tools/gating-matrix.ps1 -Sets 'none','vampirism,enchanted'"   # chosen sets ('all' = no -PkeepOnly)
./gradlew test --tests '*LogCheckMatrixTest' --rerun -i              # problems.txt per set
```

A set is `-PkeepOnly=<id>[,<id>...]`: ids `vampirism`, `werewolves`, `tensura`, `enchanted`, `geckolib`, `curios`, `accessories`, `relativeblocks`, `jade`, `jei`, `burnt`, `smouldered`, `waystones`, `sophisticatedbackpacks`, `sophisticatedstorage`, or `none`; a mod that another needs comes along (Werewolves brings Vampirism, Tensura and Enchanted bring GeckoLib, Backpacks and Storage bring Sophisticated Core); an unknown id fails the build. `./gradlew -q linkedMods` prints what a run will have. `-PaddonJars`, `-PtensuraSlotsJar` and `-PecJars` add jars regardless of `keepOnly`. The sets CI runs are the `tools/ci-gametest.sh` steps of `.github/workflows/build.yml`; each saves its log to `build/gating/<set>/`, and the workflow's last step runs `LogCheckMatrixTest`, which fails a set that printed no `GAME TESTS COMPLETE` line, had a required GameTest failure not in `tools/gametest-known-failures.txt`, or has a `LogCheck` problem.

Pick a plan's sets from the mods it touches: the set with only those mods (the feature works), each of those mods alone and the pairs that leave one out (the feature is absent and nothing throws), and `none`. A part-level run (`-PpartsOff=<configKey>`) is a different axis and stays in the plan's own setup list.

## Definition of done

A plan that touches code, data or UI of a mod is done when, in addition to `docs/superpowers/plans/PLAN.md` (per part):

- `./gradlew test --tests '*gating*'` is green with no new line in any known list.
- Each `keepOnly` set the plan's final task lists boots clean (`state=ran`, no problem from `LogCheck` that was not there before) and its GameTests pass.
- The saved data the plan adds is dormant when its mod or part is missing, with a GameTest.
