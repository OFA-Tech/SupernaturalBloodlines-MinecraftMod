# Configuration

Four config files, all NeoForge **COMMON** configs. They are in the `config/` folder of the game (or the server). A part's file is only made when that part is on.

| File | Part | What it holds |
|---|---|---|
| [`supernaturalbloodlines-common.toml`](#core-supernaturalbloodlines-commontoml) | core | the **part switches**, moon control |
| [`supernaturalbloodlines-vampirism_tensura.toml`](#vampirism_tensura-supernaturalbloodlines-vampirism_tensuratoml) | vampirism_tensura | Tensura races, levels, skills, holy damage |
| [`supernaturalbloodlines-species.toml`](#species-supernaturalbloodlines-speciestoml) | species | Originals, hunters, hybrids, packs, eclipse |
| [`supernaturalbloodlines-species_tensura.toml`](#species_tensura-supernaturalbloodlines-species_tensuratoml) | species_tensura | species layers, apex races, sire links |
| [`supernaturalbloodlines-supernatural.toml`](#supernatural-supernaturalbloodlines-supernaturaltoml) | supernatural | whether a finished rite counts for ladder tasks |
| [`supernaturalbloodlines-hub-client.toml`](#supernatural-client-supernaturalbloodlines-hub-clienttoml) | supernatural (client only) | the hub's look |

**COMMON configs are not synced** by NeoForge: the server and each client read their own file. Keep them **equal**, especially the part switches and the species_tensura options. See [For server owners](For-Server-Owners#common-configs-must-match).

Edit a file while the game is closed. Values the game cannot use (out of range, wrong type) are reset to the default by NeoForge. A bad entry in the two **list** options of species_tensura is ignored, logged at ERROR and told to operators in chat on login.

## Core: `supernaturalbloodlines-common.toml`

### `[parts]` (restart required)

Switch a part off to keep it disabled even when its mods are installed. All default `true`.

| Key | Default | Part | Needs mods |
|---|---|---|---|
| `enchantedTensura` | `true` | [enchanted_tensura](Enchanted-Integration) | Enchanted, Tensura |
| `vampirismEnchanted` | `true` | [vampirism_enchanted](Enchanted-Integration) | Vampirism, Enchanted |
| `vampirismTensura` | `true` | [vampirism_tensura](Tensura-Integration#vampirism-and-tensura-part-vampirism_tensura) | Vampirism, Tensura |
| `speciesRites` | `true` | species rites (every rite of the species, the witch altar bonus and siphoning, the coven circle) | Vampirism, Enchanted, and the species part |
| `species` | `true` | species (all the species pages) | Vampirism |
| `enchantedCurses` | `true` | [enchanted_curses](Enchanted-Integration) (the Curses of Insanity and Susceptibility, the Sun and Silver poppets) | Enchanted |
| `speciesTensura` | `true` | [species_tensura](Tensura-Integration#the-species-layer-part-species_tensura) | Vampirism, Enchanted, Tensura, and the species part |
| `artifacts` | `true` | artifacts ([items](Items-And-Blocks)) | Vampirism (the rites also need Enchanted) |
| `hud` | `true` | [hud](Ability-HUD) | none (Tensura, Vampirism and Werewolves are optional extras) |
| `celestials` | `true` | [celestials](Enhanced-Celestials) | none (Enhanced Celestials 2 is optional; without it the part does nothing) |
| `raceMerge` | `true` | race merge: start races are first stages only, duplicate races of Tensura's addons are merged into one line each (R570 to R580) | Tensura (each group also needs its addons) |

The race merge has its own server switch, `race_merge` in `supernaturalbloodlines-race_merge.toml` (Admin: "Race merge", default `true`): off gives the mods' own start lists and evolutions back, moves nobody and takes back what the merge granted. It changes no file of any other mod: the pool, the evolutions and the saved players are handled in code and data.

The switches are read straight from the file early at startup (the config system loads too late for mixins), so a missing file, a missing key, or a bad value means **on**.

### `[werewolves]`

| Key | Default | Range | Does |
|---|---|---|---|
| `full_form_level` | `8` | 1 to 100 | Werewolves level from which **moon control** (Moon Ring, hybrids, Alphas) also allows the full forms (beast and four-legged beast). Below it only the half forms. |
| `moon_bound_werewolves` | `true` | | A werewolf shifts **only** when the full moon forces it, unless something gives them moon control (Moon Ring, hybrid, Alpha, anchor). **Off:** everyone shifts at will. |

## vampirism_tensura: `supernaturalbloodlines-vampirism_tensura.toml`

"Tensura <-> Vampirism sync. Joining Vampirism never changes the Tensura race." (Except a plain human: see [Tensura integration](Tensura-Integration).)

| Key | Default | Does |
|---|---|---|
| `cure_race` | `"tensura:human"` | The race set when a cured player's current race is in the Tensura vampire line. Must be a valid id. |
| `race_level_floor` | `["tensura:vampire=1", "tensura:vampire_overcomer=7", "tensura:vampire_lord=7", "tensura:divine_vampire=-1"]` | `"race=level"`: a Tensura vampire-line race raises the Vampirism level to **at least** `level` (capped at the maximum). `-1` is the maximum vampire level. A race **not listed does not join the faction** (so `tensura:ghoul` is not listed on purpose). A bad entry is skipped with one warning. |
| `werewolf_skill_grants` | `["-1=tensura:godwolf_sense"]` | `"level=skillId"`: a werewolf at that **Werewolves level or higher** is given the Tensura skill, and loses it when the level drops or they leave the faction. `-1` is the maximum werewolf level. |
| `werewolf_beastfolk_enabled` | `true` | A player whose race is exactly `tensura:human` becomes `tensura:beastfolk` when they become a werewolf; an Alpha on the Beastfolk line becomes a `beast_lord`, a True Alpha a `spirit_beast`. Never lowers a race, and every other race is kept. **Off:** werewolves keep their race. Only a join or a rank change after the change counts. Needs Werewolves. |
| `tensura_holy_vs_vampire` | `1.5` (0 to 100) | Tensura **holy** damage (not Vampirism's holy water) to a Vampirism vampire is multiplied by this. **No effect** while species_tensura makes Tensura treat that vampire as undead (`undead_treatment_enabled`, on by default): Tensura then applies its own x3 and this is skipped so the two don't stack. |

## species: `supernaturalbloodlines-species.toml`

All under `[species]`.

| Key | Default | Range | Does |
|---|---|---|---|
| `max_originals_per_world` | `0` | 0 to 10000 | How many Originals (Original and Original hybrid) the world allows. **0 = unlimited.** Counts Originals who no longer log in. |
| `transition_ticks` | `24000` | 20 to 24,000,000 | Play time a werewolf has to drink Doppelgänger Blood after dying with Original-hybrid Vampire Blood in them, in ticks. The same time a player has in the turning to drink human blood. |
| `bite_vampire_cost` | `1` | 0 to 20 | How much of their own blood a vampire loses when biting a vampire (a bite on a vampire never feeds). |
| `bottle_blood_cooldown_seconds` | `60` | 1 to 3600 | Seconds before a vampire (not an Original or an Original hybrid; they have the next row) can use the **Bottle my blood** action again. |
| `bottle_blood_health_cost` | `3.0` | 0 to 19 | Health the **Bottle my blood** action costs. It never kills: at or below the cost it refuses. |
| `bottle_blood_daily_limit` | `8` | 1 to 1000 | How many times one player may use **Bottle my blood** in one game day. |
| `original_bottle_blood_cooldown_seconds` | `1200` | 1 to 86400 | Seconds before an Original or an Original hybrid with the skill **Bottled Blood** can use **Bottle my blood** again. It costs more than half of their blood or thirst, no health, and has no daily limit. |
| `give_blood_cooldown_seconds` | `120` | 1 to 3600 | Seconds before a vampire can use **Force-feed my blood** again, whatever came of it. |
| `vampire_blood_regen_cooldown_seconds` | `600` | 0 to 86400 | A player gets the 90 second Regeneration II pulse of vampire blood once per this many seconds, whatever the source (a forced feed, a bottle, a bite). 0 = every drink gives it. |
| `forced_rites` | `true` | | A rite that asks the one on the centre to sneak can be forced on someone who cannot resist (down, desiccated, at the health limit below, or in a closed Mountain Ash ring). PvP and claims still apply. Off: only a willing target. |
| `forced_rite_cost_multiplier` | `1.5` | 1 to 10 | A forced rite costs this many times its power. |
| `npc_force_feed` | `true` | | Force-feed my blood also works on a villager or a Werewolves werewolf that cannot resist (at or under the health limit below, leashed, a pack Brother, or snapped). A villager that dies carrying vampire blood rises as a vampire villager; a werewolf that dies carrying an Original hybrid's blood rises as a Hybrid mob. Off: players only. |
| `klaus_makes_hybrids` | `true` | | A werewolf that Klaus kills rises as a Hybrid mob sired to him. |
| `phoenix_sword` | `true` | | The Phoenix Sword marks, tracks and traps (R820 to R822). Off: it is an ordinary sword and the rite refuses. |
| `eight_lives` | `true` | | Eight Lives revives, resists offensive magic and poisons witches (R823 to R825). Off: none of it; the rite refuses. |
| `hunters_curse` | `true` | | Killing a player hunter gives 20 minutes of hallucinations (R826). Off: no new curse. |
| `force_feed_health_limit` | `0.30` | 0 to 1 | An unwilling player can be force-fed vampire blood only with PvP on and while they are down or at or under this fraction of their health. A player who sneaks accepts at any health. Vervain and claims block it. Forced blood never names a sire. |
| `vampire_blood_buff_enabled` | `true` | | Vampire blood in a player's system (a bottle, a bite or a forced drink) eases their hunger for the whole window and gives 90 seconds of Regeneration II once per `vampire_blood_regen_cooldown_seconds`. Off: the blood only marks them. |
| `vampire_blood_ticks` | `24000` | 20 to 24,000,000 | How long vampire blood stays in a player's system, in game ticks. Dying while it is there starts the turning. |
| `max_five` | `5` | 1 to 10000 | How many Hunters of the Five the world allows. Lowering it later removes nobody: the Five can stay above it until marks are lost, and no new Rite of the Five works until there are fewer than this. |
| `max_stacked_sparks` | `5` | 1 to 20 | The most [Alpha sparks](Werewolves-And-Packs#stacked-sparks) one werewolf can hold (an Alpha who kills an Alpha from outside their pack takes the victim's on top of their own). Each past the first adds 10% to the Alpha bonuses and a tier to the Roar's Strength. 1 turns it off. **Lowering it clamps the effects at once**; a holder above the new cap drops to it at their next steal. |
| `duel_reconnect_seconds` | `60` | 0 to 600 | A duelist who loses their connection during a [leadership duel](Werewolves-And-Packs#mixed-packs-and-alpha-packs) has this many seconds to come back: the duel is paused (its 2 minute clock stops) and the other one is told. After that they forfeit it. **0 is the old rule: a disconnect is an instant forfeit.** A server that is stopping settles nothing. |
| `left_pack_grace_minutes` | `10` | 0 to 1440 | Someone who left a pack **by choice**, with `/supernaturalbloodlines pack leave` or by leaving its party, in the last this many minutes still counts as a member of it for what a kill does: no spark steal, no blue eyes, no gene awakening, no Hunter mark. Leaving just before a kill gains nothing, and neither does joining another pack. **Someone who was kicked, and the members of a pack that dissolved, get no grace.** Kept in memory: a restart forgets it. 0 turns it off. |
| `absent_leader_days` | `7` | 0 to 3650 | A pack leader offline this many real days loses the lead to the strongest second Alpha **who is here** (online, or seen within the same days), who keeps their spark and stays a second Alpha. The time the server was off does not count and a restart does not erase an absence. 0 turns it off. |
| `opac_link_enabled` | `true` | | With Open Parties and Claims (or Team Claims) installed: a pack gets a party of its own and leaving the party leaves the pack. Only a party the pack made itself is ever touched. **Upgrading:** packs that exist already get their party on the first run, so set this to `false` **before** upgrading to opt out. Turning it off later stops the link but **does not remove** the parties it made. |
| `only_alphas_turn` | `true` | | A werewolf player below Alpha cannot infect a human (R92, the Teen Wolf rule). **Off:** Werewolves' own rule: any werewolf's bite can infect (it then records no pack and no sire). |
| `witch_bonus_enabled` | `true` | | Witches, heretics and tribrids get **altar range x1.5** and **rite power cost x0.75**. Siphoned power is always usable. |
| `siphoner_chance` | `0.25` | 0.0 to 1.0 | Chance that the Rite of Ancestral Calling makes a **siphoner** instead of a witch. |
| `original_line_death` | `true` | | When an Original is killed with white oak, everyone in their line dies with them (offline players on their next login). Replaces `sireline_death`. |
| `original_visibility` | `discovered` | `discovered`, `always` | Whether a player sees the Original of their line (`?` until the Rite of Revelation) or always. |
| `line_rites_enabled` | `true` | | Switches the Rite of the Broken Line and the Rite of the Imprisoned Original on or off. |
| `npc_line_weights` | all `1` | `name=weight` | How likely each Original is the root of a new NPC vampire's line. |
| `imprisonment_ring_max_radius` | `8` | 2 to 16 | The mountain ash circle of the Imprisoned rite must close within this many blocks. |
| `imprisonment_rite_seconds` | `30` | 5 to 300 | How long the Original must stay trapped. |
| `latent_gene_chance` | `0.15` | 0.0 to 1.0 | Chance that a player carries the hidden werewolf gene, rolled **once at first login**. Changing it does not re-roll players who already logged in. |
| `ripper_enabled` | `true` | | The hidden [Ripper gene](Vampires-And-Originals#the-ripper-gene). Off: nobody is rolled, woken or affected, nobody is told, and what players already carry stays saved. |
| `ripper_base_chance` | `0.05` | 0.0 to 1.0 | Chance that someone who turns into a plain vampire, Augustine, heretic, hybrid or tribrid (never an Original) carries the Ripper gene, rolled **once**. Changing it does not re-roll anyone already rolled. |
| `ripper_sire_chance` | `0.5` | 0.0 to 1.0 | The same chance when the sire carries the gene. A Ripper sire never lowers the odds: the higher of this and `ripper_base_chance` is used. |
| `witch_gene_chance` | `0.10` | 0.0 to 1.0 | Chance that a player carries the hidden Witch gene, rolled **once** at login. A carrier is a witch for sure at the Rite of Ancestral Calling; nobody else is locked out of it. Never together with the Siphoner gene. |
| `siphoner_gene_chance` | `0.03` | 0.0 to 1.0 | Chance of the hidden Siphoner gene (never with the Witch gene), rolled with it. |
| `vampire_lineage_gene_chance` | `0.02` | 0.0 to 1.0 | Chance of the hidden Vampire lineage gene (descent from an Original's line). |
| `doppelganger_gene_chance` | `0.05` | 0.0 to 1.0 | Chance that a player carries the hidden doppelgänger gene, rolled **once** at the first login after it exists. Changing it does not re-roll players who were already rolled. It can sit next to the werewolf gene. |
| `gene_visibility` | `discovered` | `discovered` or `always` | `discovered`: a player sees each gene as Unknown until the Rite of Lineage (Reveal), the Rite of Revelation, a Doppelgänger Blood rite with their taglock, a werewolf awakening, or (the doppelgänger gene) being hunted by Klaus finds it. `always`: a player always sees their own genes. Never shown to other players. |
| `doppelganger_villager_chance` | `0.005` | 0.0 to 1.0 | Chance that a villager is a **doppelgänger**, rolled **once**, the first time the villager is loaded (new spawns, breeding, village villagers, and old villagers after the update). Unlimited per world. It looks and trades like any villager. |
| `doppelganger_rite_taglock` | `doppelganger` | `doppelganger` or `human` | Whose taglock the Rite of Doppelgänger Blood accepts. `doppelganger`: a doppelgänger villager or a player with the gene. `human`: any human-like villager or player (the old behaviour). The owner must be nearby or online either way. |
| `alpha_bite_death_chance` | `0.10` | 0.0 to 1.0 | Chance that an Alpha's bite **kills** the human instead of turning them. |
| `hybrid_transition_blood` | `original_hybrid` | `original_hybrid` or `original` | Whose **Vampire Blood** starts the hybrid transition. `original_hybrid`: only blood taken from an **Original hybrid** (as in the show). `original`: blood from any Original or Original hybrid. The bottle records its source's species when the rite fills it. A bottle made before this setting existed is accepted either way. Any other bottle does nothing to a werewolf and is used up. |
| `lunar_eclipse_chance` | `0.03` | 0.0 to 1.0 | Chance that a full-moon night is a **lunar eclipse**: werewolves lose their form actions, rank perks and pack bonus until dawn. |

## artifacts: `supernaturalbloodlines-artifacts.toml`

All under `[artifacts]`.

| Key | Default | Range | Does |
|---|---|---|---|
| `compass_doppelganger_range` | `512` | 1 to 30,000,000 | How far the [Vampire Compass](Items-And-Blocks) in Doppelgängers mode finds a doppelgänger **villager**. Only villagers in loaded chunks are found, so a larger value does not look further than the server keeps loaded. Players with the gene are found anywhere in the dimension, whatever this says. |
## species_tensura: `supernaturalbloodlines-species_tensura.toml`

"The Tensura layer of each species. The race is never replaced (R100)." **COMMON: keep it equal on the server and the clients**, especially `layers`, `undead_treatment_enabled` and `apex_evolutions_enabled`.

| Key | Default | Does |
|---|---|---|
| `layers` | see below | `"SPECIES=skill,skill\|maxMagiculeBonus\|maxAuraBonus\|treatAsUndead"`. Bonuses are fractions (0.2 = +20%). `SPECIES` is a species name or `VAMPIRE` (a Vampirism vampire with no species). A skill without a namespace is a Tensura skill. **An entry replaces the default of the same key.** |
| `rank_skills` | see below | `"RANK=skill,skill"` with RANK `ALPHA`, `TRUE_ALPHA` or `BORN_LEVEL5` (a born werewolf of level 5). Werewolves only. The race never changes; only skills this mod granted are taken back. An entry replaces the default of its key. |
| `undead_treatment_enabled` | `true` | **Plainly:** on, a vampire takes **x3** holy damage from Tensura and gets Tensura's undead rules (infection immunity, Enervation from food); off, they take **x1.5** (the `tensura_holy_vs_vampire` setting) and none of those. Tensura treats a player whose layer says undead as undead (holy and light damage x3, holy exposure, infection immunity, Enervation on food...). A plain Vampirism vampire counts too, so `tensura_holy_vs_vampire` has no effect on it. **Off:** layers still grant skills and bonuses, and Tensura's undead and holy-exposure answers are "no" for **our apex races as well** (they are in Tensura's `tensura:undead` race tag through a data file, and a tag cannot carry a load condition in this NeoForge, so the answers are switched in code). A mod that reads that tag directly, or Tensura's `no_blood` race tag (which includes `#tensura:undead`; Tensura's glow-colour check reads it), still sees the apex races there. To take them out of the tag for good, add a datapack with `data/tensura/tags/manascore_race/races/undead.json` set to `"replace": true` and Tensura's own list: `tensura:ghoul`, `tensura:wight`, `tensura:wight_king`, `tensura:spirit_skeleton`, `tensura:divine_skeleton`. |
| `apex_evolutions_enabled` | `true` | Offer the species' apex race in Tensura's evolution screen. Off: no apex option; species keep working. The server's value is sent to every client when they join and whenever it is saved, so the evolution screen offers exactly what the server accepts. |
| `evolution_progress_multiplier` | `1.25` (1.0 to 10.0) | A player with a species gets this multiple of the EP Tensura credits them (**EP gain only**: evolution requirements are never touched). The name is old; the value is kept from earlier versions. Server side only. **1.0 turns it off.** |
| `sire_subordinate_link_enabled` | `true` | A sired creature or player becomes the sire's Tensura subordinate. A sired player then cannot hurt the sire or the sire's other sired (one way); owner and sired count as allied; a demon lord sire's harvest festival gifts them. **Off:** no link is made or removed. |
| `sire_naming_enabled` | `true` | Siring **names the sired player in Tensura automatically**, with their own current name (no new name). The sire pays Tensura's magicule cost, the sired gets Tensura's EP and stats, **never** a race evolution (LOW). `playerNaming=false` and the sired's own naming toggle do not block it. Tried at the link and at the next login of the sired or the sire (the sire must be online and able to pay). Needs `sire_subordinate_link_enabled`. Off: siring names nobody. |
| `severance_clears_name` | `true` | The Rite of Severance also clears the sired player's Tensura name when the severed sire is their Tensura owner (the EP and stats the naming gave stay), so someone else can name them. Off: the owner goes and the name stays. |
| `resire_naming_reward` | `true` | A sire naming a player whose name a severance cleared pays Tensura's reward again. Off: the re-naming still names the player and costs the sire as usual, but gives the sired no EP and stats a second time. |

### Default `layers`

```toml
layers = [
  "ORIGINAL=blood_mist,drain,charm,self_regeneration|0.20|0|true",
  "ORIGINAL_HYBRID=blood_mist,drain,charm,self_regeneration,beast_transformation,godwolf_sense|0.25|0|true",
  "HYBRID=drain,beast_transformation,self_regeneration|0.10|0|true",
  "WITCH=|0.30|0.10|false",
  "SIPHONER=drain|0.10|0|false",
  "HERETIC=drain,charm,self_regeneration|0.20|0|true",
  "TRIBRID=drain,beast_transformation,self_regeneration,charm|0.30|0|true",
  "HUNTER_OF_THE_FIVE=|0|0.10|false",
  "VAMPIRE=drain|0|0|true"
]
```

Valid species keys: `ORIGINAL`, `ORIGINAL_HYBRID`, `HYBRID`, `WITCH`, `SIPHONER`, `HERETIC`, `TRIBRID`, `HUNTER_OF_THE_FIVE`, `VAMPIRE`. A hunter *potential* has no layer.

### Default `rank_skills`

```toml
rank_skills = [
  "ALPHA=tensura:beast_transformation,tensura:godwolf_sense",
  "TRUE_ALPHA=tensura:beast_transformation,tensura:godwolf_sense,tensura:commander",
  "BORN_LEVEL5=tensura:godwolf_sense"
]
```

## supernatural: `supernaturalbloodlines-supernatural.toml`

| Key | Default | What it does |
|---|---|---|
| `rite_complete_signal` | `true` | A rite that finished counts for ladder tasks (the hook on Enchanted's rites). `false`: no rite counts for any task. |

The ladders themselves are datapack JSON (`data/supernaturalbloodlines/supernatural/ladder/`), not config.

## hud: `supernaturalbloodlines-hud.toml` and `supernaturalbloodlines-hud-client.toml`

Common (server):

| Key | Default | What it does |
|---|---|---|
| `rate_limit_per_second` | `10` | Most HUD payloads one player may send per second. |
| `bite_reach` | `4.0` | How far (blocks) the [Bite action](Ability-HUD#the-bite-action) reaches, from 1 up to 16. Vampirism's own drinking is also limited to the player's interaction range (3), so more only helps the other bites. |
| `[mixins]` `next_preset_active` | `true` | With Tensura, a skill in the next preset (the right column) can be fired. **It applies to every player on the server**: with it on, the skills in preset N+1 count as equipped for passives and for activation, so a player has **6 equipped skills instead of 3** (the same thing Tensura Slots does today). Off: that stops, and Tensura refuses a skill in the next preset again (unless Tensura Slots is installed). Read each time a check runs, so no restart. |
| `[mixins]` `tensura_feed_fills_blood` | `true` | With Tensura and Vampirism, using Tensura's vampire race ability on a creature also fills your Vampirism blood (and takes it from the victim), and a thirsty vampire can use it even when healthy. Off: Tensura's ability works exactly as before and gives no blood. |
| `bite_drain_link` | `true` | With Tensura and Vampirism, a vampire-like player who has Tensura's Drain skill uses Drain on the target of a bite that works (Vampirism's own key, the Bite key, a hybrid's feed), and using Drain on a target also bites it, under every bite rule. Nobody is given Drain. Off: the two stay apart. |
| `[mixins]` `hide_in_controls_mixin` | `true` | Reserved: guards a mixin that does not exist yet. |

Client (each player's own): `hud_enabled` (`true`), `hud_visibility` (`AUTO`, `ALWAYS` or `HIDDEN`), `hide_covered_keys` (`true`), `hide_tensura_skill_hud` (`true`), `blood_in_food_spot` (`true`), `tracker_anchor` (`TOP_CENTER`), `hud_visibility` (`AUTO`, `ALWAYS` or `HIDDEN`), `sprint_leap` (`true`: a werewolf in a transformed form leaps when jumping while sprinting, by Werewolves' own leap with its cooldown; off gives Werewolves' Left Control leap key back), `mode` (`AUTO`, `TENSURA` or `SUPERNATURAL`). `hide_covered_keys` is live: it unbinds and hides the [covered keys](Key-Binds#covered-keys-and-how-to-get-them-back) and, when turned off, gives your recorded binds back (the record is `config/supernaturalbloodlines-hud-keys.json`). `hud_enabled` turns the whole ability HUD (slots, keys, the blood in Tensura's food spot) on or off; `hide_tensura_skill_hud` hides Tensura's own skill HUD while ours is shown; `blood_in_food_spot` shows a vampire's blood in Tensura's food spot (see [Ability HUD](Ability-HUD)); `mode` is the mode the HUD shows (the mode key writes it; you can also set it on the hub Settings page, and it applies at once).

## celestials: `supernaturalbloodlines-celestials.toml`

Only does anything with [Enhanced Celestials 2](Enhanced-Celestials). A factor of `1` turns that effect off. All of them are on the hub's Admin page (section Celestials).

| Key | Default | What it does |
|---|---|---|
| `blood_moon_bite_bonus` | `1.25` | A vampire's bite gives this many times the blood on a Blood Moon (1 to 5). |
| `blood_moon_pack_chance_factor` | `0.5` | A Blood Moon night that is not a full moon spawns wild werewolf packs at this share of the full-moon chance (0 to 1). |
| `blue_moon_rite_cost` | `0.8` | Altar power cost of every rite on a Blue Moon, as a factor (0.1 to 1). It never allows a full-moon rite on another night. |
| `super_moon_rite_cost` | `0.75` | Cost of the Rite of the Moon, the Silver Moon and Immortality on a super moon, on top of the Blue Moon factor (0.1 to 1). |
| `super_blue_skips_forced_shift` | `true` | A Super Blue Moon does not force the Werewolves full-moon shift on anybody. |

## bosses: `supernaturalbloodlines-bosses.toml`

Needs the species part and GeckoLib. All of them are on the hub's Admin page (section Bosses). Mikael, Klaus, Elijah, Rebekah, Kol, Finn, Deucalion, Peter Hale and the Beast of Gévaudan are all in the game, and each `<boss>_enabled` switch decides whether that boss can appear. Klaus needs Werewolves.

| Key | Default | What it does |
|---|---|---|
| `boss_check_seconds` | `5` | How often the boss director looks at the world (1 to 120). |
| `boss_bars_enabled` | `true` | A boss bar for players within 64 blocks of a boss. |
| `original_return_days` | `5` | Days of game time (not of the time of day: sleeping does not shorten them) a desiccated NPC Original stays down before they get up again (1 to 100). Their blood drops at most once per window. |
| `npc_original_stake_needs_open` | `true` | White oak kills an NPC Original only while they are desiccated. Off: it kills a standing one too. |
| `boss_reward_on` | `first_defeat` | When a boss pays its reward, once: `first_defeat` (brought down or killed) or `death` (only when it dies). |
| `mikael_enabled`, `klaus_enabled`, `elijah_enabled`, `kol_enabled`, `rebekah_enabled`, `finn_enabled`, `deucalion_enabled`, `peter_hale_enabled`, `beast_of_gevaudan_enabled` | `true` | Whether that boss can appear. |
| `boss_health_factor` | `1.0` | Every boss's health is multiplied by this (0.1 to 10). |
| `boss_damage_factor` | `1.0` | Every boss's attack damage is multiplied by this (0.1 to 10). |
| `mikael_min_rung` | `3` | The lowest rung of the vampire ladder (0 to 6) at which Mikael hunts a vampire player. |
| `mikael_night_chance` | `0.15` | The chance, once each night, that Mikael comes for a vampire player of that rung. |
| `klaus_chance_per_full_moon` | `0.35` | 0 to 1 | The chance, once each full moon night, that Klaus comes for a doppelgänger (a villager with a player within 64 blocks, or a player with the gene). Needs Werewolves. |
| `klaus_hunts_players` | `true` | | Whether Klaus hunts players who carry the doppelgänger gene, not only villagers. A player is warned first. |
| `klaus_warning_seconds` | `90` | 0 to 600 | How long before he arrives a hunted player is warned. A villager is never warned. 0 = he arrives at once. |
| `elijah_chance_per_day` | `0.05` | 0 to 1 | The chance, once each in-game day, that Elijah comes to a player who has discovered an Original or holds an NPC Original's blood, by day or by night. |
| `elijah_oath_days` | `7` | 1 to 100 | In-game days the oath of Elijah's deal lasts: not to harm or desiccate any NPC Original but Mikael, and not to strike Elijah. Breaking it makes him hostile for good. |
| `elixir_heal_fraction` | `0.5` | 0.05 to 1 | The share of their maximum health the Elixir gives back. |
| `kol_min_mark` | `12` | 1 to 20 | Prey kills a Hunter of the Five needs before Kol comes for them, by night. |
| `kol_cloak_minutes` | `30` | 1 to 1440 | Minutes the Rite of Cloaking hides its performer from the Vampire Compass and from a hunter's sense. |
| `kol_grimoire_sp` | `5` | 0 to 100 | Skill points (the one shared pool) Kol's Grimoire gives when read, once per copy. |
| `finn_chance_per_eclipse` | `0.5` | 0 to 1 | The chance, once each lunar eclipse night, that Finn comes to a witch type or a vampire and begins his ritual. |
| `finn_ritual_seconds` | `120` | 5 to 3600 | Seconds Finn's ritual takes. Left alone it hurts nobody. |
| `link_seconds` | `60` | 5 to 3600 | Seconds a Linking Spell holds two creatures together. |
| `link_damage_share` | `0.5` | 0 to 1 | The part of the damage one linked creature takes that the other takes too (never passed on again). |
| `deucalion_min_sparks` | `3` | 1 to 10 | Stacked sparks a player Alpha needs before Deucalion comes for them, on a full moon night (needs Werewolves). |
| `deucalion_sparks` | `4` | 1 to 10 | The sparks his killer takes, by the rules of a stolen spark (nothing for a True Alpha or somebody who is no werewolf, destroyed for an open protected path, never above `max_stacked_sparks`). |
| `deucalion_pack_alphas` | `3` | 0 to 8 | Alphas of his own pack that come with him. They give no weak spark and no drops, and go when he does. |
| `deucalion_respawn` | `false` | | Whether he may come again, and pay again, `deucalion_respawn_days` after he died. |
| `deucalion_respawn_days` | `7` | 1 to 1000 | In-game days after his death before he may come again (only with `deucalion_respawn` on). |
| `peter_house_enabled` | `true` | | Whether new chunks may generate a burned Hale house (needs Werewolves). Houses already generated stay (new chunks only). |
| `peter_house_chance` | `0.5` | 0 to 1 | The chance a house generates where the world has room for one. |
| `peter_feral_full_moon` | `true` | | Peter shifts on a full moon night and, as the wolf, attacks anything alive that is not a boss. Off: he shifts only at half health and fights who hurts him or comes within 10 blocks. |
| `peter_respawn` | `false` | | Whether he may be found again, and pay again, `peter_respawn_days` after he died. |
| `peter_respawn_days` | `7` | 1 to 1000 | In-game days after his death before he may be found again (only with `peter_respawn` on). |
| `beast_host_chance` | `0.25` | 0 to 1 | The chance, once on each full moon night while the Beast has not begun, that the Host of the Beast of Gévaudan appears to an Alpha, a True Alpha or a Hunter of the Five (needs Werewolves). A Host is made twice in a world at most. |
| `beast_respects_ash` | `true` | | A line of mountain ash stops the Beast, and a closed ring of it round the Beast makes it collapse. Off: it walks through ash, and only its health collapses it. |
| `beast_returns_once` | `true` | | The Spirit that escapes the Valet Pike returns once, at half health, on a later full moon night. Off: an escape is final. |
| `beast_spirit_seconds` | `60` | 10 to 600 | Seconds the Spirit flees before it escapes. |
| `beast_roar_range` | `16` | 4 to 48 | Blocks round the Beast that its Roar reaches. |
| `beast_roar_seconds` | `6` | 1 to 60 | Seconds the Roar's fear (Weakness II and Darkness) lasts. Alphas and True Alphas are immune. |
| `beast_roar_cooldown_seconds` | `20` | 5 to 300 | Seconds between two Roars. |
| `rebekah_delay_seconds` | `60` | 0 to 3600 | How long after The Cure is made at the rite Rebekah arrives for whoever made it. |
| `mikael_stakes_originals` | `false` | Off: Mikael does not hunt Originals or Original hybrids, and his white oak never counts as a white oak kill, so he cannot start line death. On: he hunts them, his stake kills an Original outright and their line dies with them; the hunted player is warned. |

## supernatural (client): `supernaturalbloodlines-hub-client.toml`

A **CLIENT** config: each player picks their own, the server never reads it. It is the one file you may edit while the game runs; an open hub picks the change up at once and stays on its page.

| Key | Default | What it does |
|---|---|---|
| `hub_theme` | `GRIMOIRE` | The [hub](Supernatural-Hub)'s look. `GRIMOIRE`: an open book. `BLOOD_MOON`: a dark screen with a red moon that fills with your ladder. `TENSURA`: Tensura's menu style, made wider; needs Tensura and the `supernaturalTensura` part, otherwise the Grimoire is shown. |

## Part data and the load condition

All data a part ships (rites, recipes, loot, tags, EP, altar blocks) is loaded only when its part is on and its mods are installed (the condition `supernaturalbloodlines:part_enabled`). Switching a part off in `[parts]` removes its data too. See [For server owners](For-Server-Owners#switching-parts-off).

### Moon rules (plan 15a)

| Key | Default | Values | What it does |
|---|---|---|---|
| `full_moon_sleep` | `off` | `off`, `werewolves`, `everyone` | Who cannot use a bed in the Overworld from dusk on a full-moon night. Admin > Species. |
| `npc_packs_enabled` | `true` | | Wild NPC werewolf packs roam on full-moon nights. |
| `npc_pack_chance` | `0.35` | 0 to 1 | Chance per player per full-moon night that a pack spawns near them (a Blood Moon night rolls at `blood_moon_pack_chance_factor` of it). |
| `npc_lone_wolf_chance` | `0.5` | 0 to 1 | The same, for a lone wolf, apart from the pack. |
| `npc_pack_alpha_chance` | `0.7` | 0 to 1 | Chance a pack has an Alpha (the one that can drop a weaker spark). |
| `npc_pack_min_size`, `npc_pack_max_size` | `3`, `5` | 1 to 8 | Wolves in a pack, not counting the Alpha (it leads only as many as the Werewolves mod lets it). |
| `npc_max_packs_per_night` | `3` | 0 to 20 | Most packs one dimension spawns in a night. |
| `npc_pack_dawn_despawn` | `true` | | Wild wolves with no player within 24 blocks leave at dawn. |
| `feral_attack_factor`, `feral_speed_factor` | `1.2`, `1.1` | 1 to 3, 1 to 2 | A wild werewolf in the dark on a full-moon night. 1 = no change. |
| `npc_alpha_spark_enabled` | `true` | | Killing an Alpha of the Werewolves mod gives a werewolf a weaker spark. |
| `weak_spark_grow_days` | `3` | 1 to 30 | Online days a weaker spark takes to grow. |
| `weak_spark_max_held` | `2` | 1 to 5 | Weaker sparks one player may hold. |
| `weak_spark_cooldown_days` | `3` | 0 to 30 | Game days between two weaker sparks for one player. |
| `moonblood_surge_enabled`, `wolf_spirits_enabled` | `true` | | The two pack abilities. |
| `hybrid_pack_moon_control` | `true` | | While a pack's current leader is a hybrid, an Original hybrid or a tribrid, its werewolf members have moon control (the pack's gift, R96). **Off:** no pack gift. |
| `npc_recruit_enabled` | `true` | | The Werewolf Brother rite works. |
| `max_npc_members_per_player`, `max_npc_members_per_pack` | `2`, `6` | 0 to 8, 0 to 24 | Brothers one werewolf may keep, and a whole pack. |
| `npc_hunt_trips`, `npc_chest_sort` | `true` | | A Brother with Hunt on hunts on quiet nights; a Brother with Sort on tidies the chest by its post. |
| `npc_hunt_period_minutes` | `10` | 1 to 120 | Minutes between two hunting trips of one Brother. |
| `npc_weight_brother`, `npc_weight_tensura` | `0.5`, `0.25` | 0 to 1 | What a Brother and a Tensura subordinate count toward the pack bonus (a Beta is 1). |
| `npc_bonus_share` | `0.4` | 0 to 1 | The most of the bonus the wolves may give, as a share of its cap. |
| `tensura_subordinates_join`, `max_tensura_members_per_pack` | `true`, `6` | 0 to 24 | In `supernaturalbloodlines-species_tensura.toml`: the subordinates of pack members join the pack, up to the cap. |
| `delayed_awakening_nights` | `1` | 0 to 3 | A human's werewolf gene awakens at the next dusk (N dusks later) after the kill, not at once. 0 = at once. Admin > Species. |

## Wards, the locator and the plague curses (plan 21)

| Key | Default | Range | What it does |
|---|---|---|---|
| `ward_enabled`, `ward_door_enabled` | `true` | | The Rites of the Ward and the door form. Off: every ward stands down at once (none is deleted). In `supernaturalbloodlines-artifacts.toml`. |
| `ward_radius` | `10` | 1 to 24 | An area ward's half-size in blocks. |
| `ward_max_per_owner`, `ward_max_invites` | `3`, `16` | 1 to 16, 1 to 64 | Standing wards one owner may have; names on a list (the owner counts). |
| `ward_falls_on_owner_death` | `true` | | A ward falls when its owner dies or becomes a vampire. |
| `ward_affects_mobs`, `ward_blocks_werewolves` | `true`, `false` | | Vampire mobs are turned away too; werewolves need an invitation too. |
| `ward_expel_on_revoke`, `ward_expel_seconds` | `true`, `5` | 1 to 300 | Withdrawing an invitation throws a vampire out; how long one may stay inside before it is moved out. |
| `ward_spoken_invites`, `ward_alert_owner`, `ward_use_claims` | `true`, `false`, `true` | | "Come in" and "get out" in chat; tell the owner "your ward was tested" (never who); ask Open Parties and Claims whether the ground may be built on. |
| `locator_enabled`, `locator_tell_target` | `true` | | The Rites of the Locator and the compass's third mode; tell the one looked for. In `supernaturalbloodlines-species.toml`. |
| `locator_minutes`, `locator_range`, `locator_blur` | `30`, `2000`, `32` | 1 to 1440, 0 to 30000000, 8 to 512 | How long a compass stays attuned; how far it finds (0 = the dimension); the width of the square the needle points at. |
| `insanity_enabled`, `insanity_interval_seconds` | `true`, `30` | 1 to 3600 | In `supernaturalbloodlines-enchanted_curses.toml` (the `enchantedCurses` part): the Curse of Insanity, and the base time between hallucinations. |
| `susceptibility_enabled`, `susceptibility_extra_percent`, `susceptibility_max_percent` | `true`, `25`, `200` | 0 to 100, 100 to 1000 | The Curse of Susceptibility: extra damage per strength level plus one, and the most damage taken in percent of normal. |

## groups: `supernaturalbloodlines-groups.toml`
Part of the species part. All on the Admin page (section Groups).

| Key | Default | What it does |
|---|---|---|
| `groups_enabled` | true | Off: nobody can found a new clan, coven or brotherhood (packs and existing groups stay). |
| `clans_enabled` | true | Off: no new clan. |
| `covens_enabled` | true | Off: no new coven. |
| `open_founding` | false | On: anyone can found the group their own kind leads. |
| `max_members` | 0 | Most members of a group, the leader not counted. 0 = no limit. |
| `link_enabled` | true | The circle link: linked witches split a rite's cost. Off: no new circle, every rite is a solo cast, Mastery's Ultimate needs no circle. Nothing already paid is refunded. |
| `link_member_share` | 0.70 | The part of a linked rite's altar bill the circle's members pay; the altar pays the rest (never nothing). |
| `channel_cap` | 3000 | A witch's channel meter. |
| `channel_other_factor` | 0.5 | The share of `channel_cap` a member who is not a witch type has. |
| `channel_regen_minutes` | 10 | Minutes a meter takes to refill. |
| `ep_keep_percent` | 10 | A member whose EP share would leave them under this percent of their base Max EP is left out of the circle. |
| `potency_max_bonus` | 1.0 | The most a large circle adds to a rite's potency. |
| `potency_falloff` | 0.8 | How fast each extra member adds less. |
| `tier1_members`, `tier2_members`, `tier3_members` | 3, 7, 13 | Linked members for the three circle tiers (a smaller later number is raised to the one before). |
| `link_window_seconds` | 30 | Seconds in which the anchor's death hurts the linked members. |
| `link_death_damage_percent` | 60 | Percent of max health they lose (never below 1 HP). |
| `link_death_lethal` | false | They die instead of being hurt. |
| `link_shaken_minutes` | 30 | Minutes a hurt member cannot join any circle. |
| `elder_min_days` | 3 | Days in the coven before an Elder. |
| `members_per_elder` | 4 | One Elder seat per this many members. |
| `vote_hours` | 24 | Hours a vote stays open. |
| `election_cooldown_days` | 7 | Days a coven waits after a vote for a new Regent ends (passed or failed) before it can call another. A cancelled vote starts no wait. |
| `shun_days` | 7 | Days a shunned witch cannot join any coven. |
| `moonlight_ring_enabled` | true | A circle of three can forge a Moon Ring. |
| `sun_ring_forge_enabled` | true | A circle of three can forge a Sun Ring at half power. |
| `sun_ring_day_walker_only` | true | The coven Sun Ring only for a Day Walker or the head of a clan. Default is true for new files; a server that ran the covens build keeps its stored value (set it in the Admin page). |
| `daywalker_days` | 14 | Real days in a clan before a Night Walker becomes a Day Walker by themselves (0: only the head promotes). |
| `exile_days` | 7 | Days an exiled member cannot rejoin that clan. |
| `charter_enabled` | true | Off: every Charter is inert and no contest runs. |
| `charter_min_members` | 3 | Members needed to forge a Charter and to challenge for it. |
| `charter_lost_days` | 7 | Days a Charter can go unseen before it counts as lost. |
| `charter_forge_cost` | writable_book, gold_block | The cost of forging or reforging, one item per line (`id` or `id=count`); it can never be empty. |
| `challenger_min_days` | 7 | Days in the clan before a Day Walker can challenge. |
| `contest_cooldown_days` | 7 | Days between two contests of one clan. |
| `contest_accept_minutes` | 10 | Minutes the head has to accept before it starts anyway. |
| `contest_min_minutes` | 2 | Minutes a contest runs at least. |
| `contest_max_hours` | 1 | Hours after which a contest ends even if midnight never comes. |
| `feed_share_enabled` | true | Off: no shared feeding. |
| `feed_share_percent` | 10 | Percent of a feed each clanmate nearby gets. |
| `feed_share_max` | 2 | The most blood one share gives. |
| `feed_share_radius` | 16 | Blocks. |
| `feed_share_cap_per_minute` | 4 | The most blood a clanmate gets from shares in a minute. |
| `sireline_bonus_percent` | 3 | Attack percent for each clanmate of your sireline nearby (0: off). |
| `sireline_bonus_max_percent` | 15 | The most the bonus adds. |
| `mastery_ultimate_circle` | 7 | Linked members the Rite of Mastery's Ultimate needs. 0 = none. |
| `grand_rites_enabled` | true | The three grand rites can be cast. |
| `grand_rite_cooldown_hours` | 12 | Hours before a coven can cast the same grand rite again. |
| `grand_rite_radius` | 24 | Blocks a grand rite reaches, before potency (never over 48). |
| `fete_minutes` | 10 | Minutes the Fete des Benedictions lasts, before potency. |
| `harvest_xp_levels` | 30 | Experience levels the circle splits to cast the Great Harvest. |
| `harvest_max_blocks` | 2048 | The most blocks the Great Harvest touches. |


### Brotherhood settings

All rows are under Groups in the operator-only Admin page (`supernaturalbloodlines-groups.toml`). The server rechecks permission on edits.

| Key | Default | Effect |
| --- | ---: | --- |
| `brotherhood_enabled` | true | Founding and perks; off retains saved rows and still expires timed curses |
| `lead_by_mark` | true | Immediate takeover by a higher eligible mark |
| `arms_percent` | 3 | Attack bonus per nearby brother; 0 disables the bonus |
| `arms_max_percent` | 12 | Attack bonus cap |
| `arms_radius` | 24 | Attack bonus distance in blocks |
| `sight_share_enabled` | true | Forward the prey sense |
| `sight_radius` | 48 | Shared sight distance from the sensor in blocks |
| `code_enabled` | true | Judge new breaks; existing breaker periods still expire |
| `code_mark_penalty_percent` | 25 | Mark lost per break; 0 disables mark loss |
| `code_breaker_hours` | 24 | Breaker duration in real hours |
| `code_strikes` | 3 | Breaks needed for an expulsion |
| `code_strikes_days` | 7 | Real-day strike window |
| `code_exile_days` | 7 | Real days barred from that group |
| `curse_extends_enabled` | true | Extend the old curse rule to unmarked brothers |
| `brotherhood_curse_hours` | 48 | New timed curse duration in real hours |
| `kol_warning_enabled` | true | Warn the other fitting online brothers |

### Multi-type groups (plan 20e)
Also in `supernaturalbloodlines-groups.toml`, all on the Admin page under Groups.

| Key | Default | What it does |
|---|---|---|
| `multi_type_groups` | true | Off: a group has only its main type (the saved set is kept and read again when this is switched on). |
| `join_rules_enabled` | true | Off: anyone joins any group and nobody is released. Perks are still by member. |
| `release_unfit_members` | true | Off: a member who fits no type stays, with no perks. Turn this off before upgrading a world with mixed groups. |
| `release_grace_seconds` | 30 (0-3600) | How long a member must fit nothing before they are released. |
| `coven_npcs_enabled` | true | Off: no Tensura subordinate joins a coven, and those that did are released. |
| `circle_npcs_per_member` | 1 (0-4) | Coven subordinates per linked witch that count toward a circle's potency and tier. 0 = none. |
