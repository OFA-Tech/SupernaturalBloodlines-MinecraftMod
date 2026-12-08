# Linked-mod dependencies

No linked mod's jar, code or assets are in this repo. Everything is pulled from Maven or CurseMaven at build time.
All of them are `compileOnly` (never published) and, for dev runs, `localRuntime`. All are `transitive = false`:
the published POMs point at other repos and older versions (JEI, Guide-API, ...), so every runtime jar is listed by hand.
Version values live in `gradle.properties`.

| Mod | Coordinate | Repository | Compile | Runtime | Why |
|---|---|---|---|---|---|
| Vampirism | `de.teamlapen.vampirism:Vampirism:1.21-1.10.13` (`api` classifier for compile) | `maven.maxanier.de/releases` | api jar | full jar | vampire part. teamlapenlib is bundled inside the full jar, no separate artifact |
| Werewolves | `de.teamlapen.werewolves:Werewolves:1.21-2.0.3.4` | `maven.paube.de/releases` | full jar | full jar | werewolf part (no api classifier is published). Requires Vampirism at runtime |
| Enchanted | `net.favouriteless.enchanted:enchanted-neoforge-1.21.1:4.2.7` | `maven.favouriteless.dev/releases` | yes | yes | witch / curse part |
| stateobserver | `net.favouriteless.stateobserver:stateobserver-neoforge-1.21.1:1.6.3` | same | no | yes | Enchanted runtime dep |
| modopedia | `net.favouriteless.modopedia:modopedia-neoforge-1.21.1:1.1.10` | same | no | yes | Enchanted runtime dep |
| Tensura: Reincarnated | `curse.maven:tensura-reincarnated-643695:9476869` (tensura-neoforge-2.0.1.5) | `cursemaven.com` | yes | yes | slime / race part (`tensura_file_id`) |
| ManasCore | `curse.maven:manascore-619025:8022425` (manascore-neoforge-4.0.0.2) | `cursemaven.com` | outer + nested modules | outer jar | race / skill / storage API used by Tensura (`manascore_file_id`) |
| Architectury | `dev.architectury:architectury-neoforge:13.0.11` | `maven.architectury.dev` | yes | yes | required by Tensura and ManasCore (`>=13.0.8`) |
| GeckoLib | `software.bernie.geckolib:geckolib-neoforge-1.21.1:4.9.3` | `dl.cloudsmith.io/public/geckolib3/geckolib/maven/` | yes | yes | Tensura needs `>=4.7.5`, Enchanted `4.7`; 4.9.3 is what the pack runs. The bosses part (plan 17) lists it as an optional dependency `[4.7,5)` and requires it to be present (Enchanted already does). Klaus (17c) is a `GeoEntity` (common code) with a `GeoEntityRenderer` and the `AutoGlowingGeoLayer` in `parts/bosses/client` (client only) |
| SmartBrainLib | `net.tslat.smartbrainlib:SmartBrainLib-neoforge-1.21.1:1.16.11` | `dl.cloudsmith.io/public/tslat/sbl/maven/` | yes | yes | Tensura needs `>=1.16.7` |
| TerraBlender | `com.github.glitchfiend:TerraBlender-neoforge:1.21.1-4.1.0.8` | `maven.minecraftforge.net` | no | yes | Tensura needs `>=4.1.0.0` |
| Curios | `top.theillusivec4.curios:curios-neoforge:9.5.1+1.21.1` (`api` classifier for compile) | `maven.theillusivec4.top` | api jar | full jar | artifacts part: rings in a Curios `ring` slot (`curios_version`). Optional: without it rings work from the inventory |
| Jade | `curse.maven:jade-324717:8591319` (Jade-1.21.1-NeoForge-15.10.6) | `cursemaven.com` | yes | yes | `compat/jade`: a vampire's mob-blood line and the cocoon line (`jade_curse_file_id`). Optional and not a part; not declared in `neoforge.mods.toml` (docs/compat/jade-jei.md) |
| JEI | `mezz.jei:jei-1.21.1-common-api` and `jei-1.21.1-neoforge-api` for compile, `jei-1.21.1-neoforge` for runtime, `19.64.0.455` | `maven.blamejared.com` | api jars | full jar | `compat/jei`: information pages, hidden items, the sealed-rite filter (`jei_version`). Optional and not a part; not declared in `neoforge.mods.toml` |

| Olaf's Relatively Placed Blocks (unofficial NeoForge port) | `curse.maven:olafs-relatively-placed-blocks-unofficial-neoforge-1691165:8870706` (1.0.3, `relativeblocks_file_id`) | `cursemaven.com` | yes | yes | optional compat: our crops and Enchanted's garlic stay out of its shared spaces (a data tag); one GameTest links `RelativePlacement`. Needs NeoForge 21.1.249+. Not in `neoforge.mods.toml`. See `docs/superpowers/specs/2026-12-05-orpb-compat-design.md` |
| Burnt Basic (the fire engine) | `curse.maven:burnt-basic-1001031:9757225` (1.10.5.4, mod id `burnt`, `burnt_curse_file_id`); the owner's `burnt-1.10.5.4-neoforge-1.21.1.jar` is `burnt_combined`, which jar-in-jars it and Burnt Additions | `cursemaven.com` | yes | yes | optional compat (`compat/burnt`): our ritual blocks stay out of its fire and White Oak and wolfsbane leave ash when it burns them (data tags plus ids; no Burnt class is named outside one GameTest). Needs Cloth Config. Not in `neoforge.mods.toml`. See `docs/superpowers/specs/2026-12-06-burnt-smouldered-design.md` |
| Cloth Config | `me.shedaniel.cloth:cloth-config-neoforge:15.0.140` (`clothconfig_version`) | `maven.shedaniel.me` | no | yes (with Burnt) | required by Burnt only; never on the compile classpath |
| Smouldered (client side only) | `curse.maven:smouldered-1807773:9656513` (0.1.1, `smouldered_curse_file_id`) | `cursemaven.com` | yes | yes | optional compat (`compat/smouldered`): a sun hit chars a vampire and a creature or mimicry body copy shows the player's char, through its public `Tracker`; client code only, never loaded on a server. Not in `neoforge.mods.toml`. See the same design note |
| Ping Wheel | `curse.maven:ping-wheel-734339:7996932` (1.12.2, mod id `pingwheel`, `pingwheel_curse_file_id`) | `cursemaven.com` | yes | no | optional compat (`compat/pingwheel`, MIT): a ping of a player drawn as a creature, invisible or cloaked is anonymous. Compile only: not on the test runtime, no GameTest set. Xaero's Minimap and Jade Addons (All Rights Reserved) are never linked or declared here: Xaero by method name through reflection, Jade Addons through Jade's own API (`docs/compat/hidden-state.md`) |
| Sophisticated Backpacks | `maven.modrinth:sophisticated-backpacks:7DcHlWYj` (3.26.25.2272, mod id `sophisticatedbackpacks`, `sophisticatedbackpacks_version_id`) | `api.modrinth.com/maven` | yes | yes | optional compat (`compat/backpacks`): what a carried backpack holds counts for the touch rules, its pickup and magnet upgrades do not take loose Mountain Ash for an ash-bound player, its feeding upgrade does not feed a desiccated, downed or hybrid player cooked food (R660 to R663). All Rights Reserved: compile-only and dev-run only, never bundled. Not in `neoforge.mods.toml`. See `docs/superpowers/specs/2026-12-07-sophisticated-backpacks-compat.md` |
| Sophisticated Core | `maven.modrinth:sophisticated-core:nSlqipzg` (1.5.46.2518, mod id `sophisticatedcore`, `sophisticatedcore_version_id`) | `api.modrinth.com/maven` | yes | yes | the library both others need (the magnet checker and the feeding upgrade live in it); stays on the runtime classpath while Backpacks or Storage does. All Rights Reserved |
| Sophisticated Storage | `maven.modrinth:sophisticated-storage:FX2sZ99G` (1.6.27.2261, mod id `sophisticatedstorage`, `sophisticatedstorage_version_id`) | `api.modrinth.com/maven` | yes | yes | in the pack with Backpacks (it takes Backpacks as an optional dependency); our code names none of it: placed chests, barrels and shulker boxes are storage like the vanilla ones. Run in the sets so the two boot together. All Rights Reserved |

The three Sophisticated jars are the versions of the owner's pack (`sophisticatedbackpacks-1.21.1-3.26.25.2272`, `sophisticatedcore-1.21.1-1.5.46.2518`, `sophisticatedstorage-1.21.1-1.6.27.2261`); Modrinth's files are one byte different from CurseForge's (packaging), same code. Modrinth's Maven takes the version id, not the number.

| Waystones and Balm | `net.blay09.mods:waystones-neoforge:21.1.48+1.21.1` and `net.blay09.mods:balm-neoforge:21.0.68+1.21.1` (`waystones_version`, `balm_version`; the versions the OFA pack runs) | `maven.twelveiterations.com/repository/maven-public` | yes | yes | optional compat (`compat/waystones`): a Waystones warp is refused in a boss fight, mid-rite and across a closed ash ring, through Balm's `WaystoneTeleportEvent.Pre`. Waystones is All Rights Reserved: its public API and event only, nothing copied. Balm comes with it. Not in `neoforge.mods.toml`. See `docs/compat/modpack-wave1-rules.md` |

**The Vampire Diaries Universe (TVDU) is not supported alongside this mod.** Its ideas (witch families, linked magic, the dome spell) are built into ours and no code or assets of it are used; there is no detection and no warning code. Do not run the two together.

**Enhanced Celestials 2 is not in this table: it is not a dependency at all.** It is All Rights Reserved and has no public source or Maven artifact, so nothing of it is compiled against, bundled or copied, and the celestials part reads it by reflection (parts/celestials/EcReflect, resolved once; a missing member logs one warning and turns the lunar source off). Tested with Enhanced Celestials 2 Core 2.0.3.4 and Default Lunar Events 2.0.1.4 (which also need CorgiLib and Data Anchor). For a manual check in the dev client, download the four jars yourself and run Gradle with `-PecJars=<folder of the jars>`; they go to `localRuntime` only when that property is set (off by default, so CI and the GameTests never have EC).

The OFA pack runs Accessories, which ships a Curios compatibility layer, so the Curios API is the one targeted. Curios classes are only loaded behind `ModList.isLoaded("curios")` (`parts/artifacts/curios/CuriosSlots`).

## Where the coordinates came from

- Vampirism / Werewolves: directory listings and POMs on the two Maven hosts (`maven-metadata.xml` for the version list); Vampirism's own `neoforge.mods.toml` for teamlapenlib.
- Enchanted and friends: Enchanted's POM (Gradle metadata) and `gradle/libs.versions.toml` on GitHub branch `1.21.1`.
- Tensura / ManasCore: CurseForge file pages (project 643695 file 9476869; project 619025 file 8022425); the page shows the CurseMaven line.
- Tensura's runtime deps: its `neoforge.mods.toml` (manascore_storage / skill / race, architectury, geckolib, smartbrainlib, terrablender).

## ManasCore nested modules

The real ManasCore modules (`race`, `skill`, `storage`, `network`, ...) are jar-in-jar under `META-INF/jars/` of the outer jar,
so `io.github.manasmods.manascore.race.api.RaceAPI` is not visible from the CurseMaven artifact alone.

- Compile: the `extractManascoreModules` Gradle task (a `Sync`) unpacks `META-INF/jars/*.jar` into `build/manascore-modules/`, and those jars are on `compileOnly` (and `testCompileOnly`).
- Runtime: only the outer jar is added; FML unpacks the nested modules itself (jar-in-jar).
- Nothing is committed: `build/` is ignored.

## Run switches

Pass on the Gradle command line, e.g. `.\gradlew.bat runClient -PnoLinkedMods`. CI boots the GameTest server with several of these flags (the list is the steps of `.github/workflows/build.yml`; `build-no-mods.yml` boots with `-PnoLinkedMods`); how those runs are checked and the rule for which sets a plan runs are in `docs/superpowers/specs/required-mods-rule.md`.

| Property | Effect |
|---|---|
| `-PnoLinkedMods` | no linked mod on the runtime classpath (compile classpath unchanged). Use to prove the game starts with every part "disabled (missing mods)" |
| `-PkeepOnly=<id>[,<id>...]` | only these linked mods on the runtime classpath, plus what they need (Werewolves brings Vampirism; Tensura and Enchanted bring GeckoLib). Ids: `vampirism`, `werewolves`, `tensura`, `enchanted`, `geckolib`, `curios`, `accessories`, `relativeblocks`, `jade`, `jei`, `burnt`, `smouldered`, `waystones`, `sophisticatedbackpacks`, `sophisticatedstorage` (Sophisticated Core, id `sophisticatedcore`, comes with either); `none` keeps nothing; an unknown id fails the build. A `-Pno*` flag drops on top of it. `tools/gating-matrix.ps1` runs it per set |
| `./gradlew -q linkedMods` | prints the linked mods the run classpath will have under the flags given |
| `-PnoWerewolves` | drops only Werewolves from runtime |
| `-PnoWaystones` | drops only Waystones (and the Balm it needs) from runtime |
| `-PnoCurios` | drops only Curios from runtime. The artifacts GameTests that need Curios are then not registered, and the inventory path must still pass |
| `-PnoAccessories` | drops only Accessories from runtime |
| `-PnoJade`, `-PnoJei` | drop only Jade, or only JEI, from runtime |
| `-PnoBurnt`, `-PnoSmouldered` | drop only Burnt (and the Cloth Config it needs), or only Smouldered, from runtime |
| `-PnoBackpacks`, `-PnoStorage` | drop only Sophisticated Backpacks, or only Sophisticated Storage, from runtime (Core goes when neither is left) |
| `-PaddonJars=<folder>`, `-PtensuraSlotsJar=<jar>`, `-PecJars=<folder>` | add those jars to the dev run classpath **regardless of `-PkeepOnly`** (Tensura addons, Tensura Slots, Enhanced Celestials 2): do not combine them with a `keepOnly` set that is meant to leave Tensura out |

## `neoforge.mods.toml`

All six are `type="optional"`, `ordering="AFTER"`:

| modId | range |
|---|---|
| `tensura` | `[2.0.1,2.0.2)` |
| `manascore_race` | `[4.0.0,4.1)` |
| `vampirism` | `[1.10.13,1.11)` |
| `werewolves` | `[2.0.3,2.1)` |
| `enchanted` | `[4.2.7,4.3)` |
| `curios` | `[9.5,10)` |

The real versions (Tensura 2.0.1.5, ManasCore 4.0.0.2, Vampirism 1.10.13, Werewolves 2.0.3.4, Enchanted 4.2.7) all fall inside these ranges, so no change was needed.

**Compat wave 2 (render and HUD) adds no dependency:** Skin Layers 3D, Entity Culling and Tensura Horizons are reached by name through reflection (Protective or All Rights Reserved licences), ImmediatelyFast needs no call; see `docs/compat/modpack-wave2-render.md`.
