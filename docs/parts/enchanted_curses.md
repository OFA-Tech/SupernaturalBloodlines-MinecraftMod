# Part: enchanted_curses

Requires: `enchanted`. Package: `net.ofatech.supernaturalbloodlines.parts.enchantedcurses`. Plan: `docs/superpowers/plans/2026-11-27-plan-22-dynamic-gating.md` (Fix 6). Config switch `parts.enchantedCurses`; settings in `supernaturalbloodlines-enchanted_curses.toml`.

What it holds (moved out of `vampirism_enchanted`, ids unchanged):

- **Curse of Insanity** (`supernaturalbloodlines:insanity`, rite `curse_insanity`) and **Curse of Susceptibility** (`supernaturalbloodlines:susceptibility`, rite `curse_susceptibility`), R320 to R324. The curse types need only Enchanted. The Susceptibility rite takes a Vampirism blood bottle, so its rite file also carries `neoforge:mod_loaded vampirism`.
- **Sun poppet** (`sun_poppet`): guards against Vampirism's sun damage, so the item is registered only with Vampirism (`ItemMods`, `neoforge:mod_loaded vampirism` on its recipe).
- **Silver poppet** (`silver_poppet`): only with Werewolves, as before.

Settings: `insanity_enabled`, `insanity_interval_seconds`, `susceptibility_enabled`, `susceptibility_extra_percent`, `susceptibility_max_percent`, under `[enchanted_curses]`. They used to be in `supernaturalbloodlines-vampirism_enchanted.toml`; defaults are unchanged and old values are not copied.

Saved data (rule 5): a saved curse is Enchanted's data, keyed by the curse type id. While this part is off and Enchanted is present, `AlwaysRegistered` registers `DormantCurse` under both ids (it was keyed to `vampirismEnchanted` before), so the saved fields are kept and the real curse reads them again when the part is back. Pinned by `PlagueCurseGameTests.plagueCursesOfAnOffPartStayDormantAndReturn` (save, stand-in, back, same bytes) and `BloodlineGameTests.savedDataOfAnOffPartStays` (the stand-in is registered exactly when this part is off; run with `-PpartsOff=enchantedCurses` and `-PkeepOnly=enchanted`).

Checks: Enchanted only: the Insanity rite and curse work; Vampirism + Enchanted: all four; Vampirism only: nothing (`./gradlew runGameTestServer -PkeepOnly=enchanted`, `-PpartsOff=enchantedCurses`).
