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
