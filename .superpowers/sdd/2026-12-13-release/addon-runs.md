# Addon GameTest runs on the release candidate (2026-12-13)

Commit 2ad0dfdf2 (feature/cosmetic-gallery). `.\gradlew.bat runGameTestServer -PaddonJars=build/addons`, run twice back to back.

Jars in `build/addons`:
- Ascension 3.1.0 and Ascension Core 1.0.0
- Mysticism 2.2.1
- Tensura 2.0.1.5, Tensura Horizons 0.31 and Tensura NEB 2.0.0.3
- Sword Blocking Mechanics 21.1.1 with puzzleslib 21.1.66
- Better Combat 2.4.0 with player-animation-lib 2.0.4

The log shows "Sword Blocking Mechanics mixin applied" and "SwordBlockingHandlerMixin hook in place (4 tag checks)".

| Run | Time | Result |
|---|---|---|
| 1 | 12:11 to 12:12 | 3855 game tests complete in 47.2 s; all 3855 required passed |
| 2 | 12:12 to 12:13 | 3855 game tests complete in 48.1 s; all 3855 required passed |

The known flaky failure ("Value missing: null@manascore_skill:skills" on a race change) did not occur in either run.

## CI sets after the skincompat and gallery2 merges (2026-12-13, code at d3d2d88d9)

Run with `tools/ci-gametest.sh` (Git bash, JAVA_HOME set), results in `build/gating/<set>/`:

- all start=17:56:09 end=17:57:06 state=ran exit=0  All 3858 required tests passed - all-noWerewolves-noCurios start=17:57:06 end=17:57:56 state=ran exit=0  All 3134 required tests passed - partsOff-artifacts start=17:57:56 end=17:58:47 state=ran exit=0  All 3576 required tests passed - tensura start=17:58:47 end=17:59:04 state=ran exit=0  All 428 required tests passed - enchanted start=17:59:04 end=17:59:16 state=ran exit=0  All 95 required tests passed - vampirism+werewolves start=17:59:16 end=17:59:45 state=ran exit=0  All 2085 required tests passed - vampirism+enchanted start=17:59:46 end=18:00:19 state=ran exit=0  All 2365 required tests passed - vampirism+werewolves+enchanted+tensura start=18:00:19 end=18:01:08 state=ran exit=0  All 3803 required tests passed - vampirism+enchanted+curios start=18:01:08 end=18:01:42 state=ran exit=0  All 2373 required tests passed - vampirism+enchanted+accessories start=18:01:43 end=18:02:18 state=ran exit=0  All 2371 required tests passed - jade+jei start=18:02:18 end=18:02:30 state=ran exit=0  All 81 required tests passed
