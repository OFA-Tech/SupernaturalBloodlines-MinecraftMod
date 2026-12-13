# Stage 6 apex: check

Checked against the branch by the lead fixer, after the fixes in apex-report.md.

| Requirement | Result |
|---|---|
| All 9 apex races have a unique themed look, no fallback to the plain player | Pass: each draws its defaults in its one (human-unchanged) form; no two alike (test); every race has non-face pieces (test, shots) |
| Looks use existing pieces where they fit | Pass: wings_leather, beast_ears, tail_wolf, wolf/gold/crimson/luminous eyes, crown, halo alternatives |
| New textures are grey ramps with default tints wired | Pass: 30 new pieces, 4 shades each (PiecesAssetsTest), tint in each geometry; race `tints` for shared pieces; no grey piece in any shot |
| Every slot: canon first and starred, 2+ alternatives, None | Pass: gallery shots in 3 themes; test asserts 3+ choices per default slot |
| Nobody's current look changes | Pass: only Reset/new players get the defaults (ShowLooks.reset path), the apex races had no show entry before |
| FACE_PAINTED test change legitimate | Pass: apex masks are drawn through their tint, not as painted; test now pins FACE_TINTED to exactly the apex masks |
| Shots: front, side, back, quarter, armour + sword, face close-ups per race; gallery in 3 themes; one sheet | Pass: 63 scene shots + 27 gallery shots, `s6a_sheet_apex.png`; every shot read |
| test / GameTests / build | Pass: 5191 tests 0 failures 0 errors; 3793 required GameTests passed; build successful |
| owo_version and build.gradle | Pass: gradle.properties reverted after every run; no devshots scenes in build.gradle |

Open (not blocking): Eternal Hunter reads quieter than the others; primordial hybrid ruff touches the face corners at close range; armour covers body pieces as it does for every race.
