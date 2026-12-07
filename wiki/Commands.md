# Commands

The mod has **one command root: `/supernaturalbloodlines`**. Everything is under it; there is no `/sb`, `/bloodline`, `/pack`, `/group`, `/clan`, `/coven`, `/brotherhood`, `/ward`, `/racemap`, `/humanlike` or `/test` any more. (Version 0.3.x and older had them: see the [CHANGELOG](https://github.com/OFA-TECH/SupernaturalBloodlines-MinecraftMod/blob/main/CHANGELOG.md) for the old-to-new table.) Vampirism, Werewolves, Tensura and Enchanted have their own commands too (for example `/vampirism level`), which this mod follows.

"Permission level 2" means an operator (the default `op-permission-level`) or a command block.

## The tree

```
/supernaturalbloodlines
├── bloodline  tree [player] | call | accept <token> | compel <token> discount|follow | mastery [choose <skill>|clear]   (anyone)
├── pack       invite | accept | leave | kick | ally ... | challenge ... | heal | protect | info | emissary | roar | surge | spirits | npc ... | anchor   (needs Werewolves)
├── group      invite | accept | leave | kick | ally ... | challenge ... | info | link ... | elder ... | shun | vote ... | promote | demote | exile | charter ...
│   ├── clan        (the same tree as group)
│   ├── coven       (the same tree as group)
│   └── brotherhood (the same tree as group)
├── ward       invite <player> | uninvite <player> | drop <ward> | info
├── edit <targets> ...    (level 2)  gene | species | turning | transition | blood | ripper | sire | rank | spark | group | rite | sp | skill | mastery | restart
└── admin ...             (level 2)  debug | boss | humanlike | racemap | spirit | ward
```

`<targets>` is an entity selector: a name, a UUID, `@s`, `@a` or `@p`. It may name **many players** (`edit @a gene ripper true`); the command runs for each of them and says in chat what it did for each. A command block or the console must name its targets; there is no "yourself" default, use `@s`.

A branch is there only when its part and mods are (the same switches as before): `bloodline`, `group`, `edit` need the `species` part; `pack` needs `species` and Werewolves; `ward` needs `artifacts`; `admin boss` needs `bosses`; `admin humanlike` and `admin racemap` need `speciesTensura`; `admin spirit` needs `enchantedTensura`; `edit ... sp`/`skill` need the `supernatural` part; `bloodline mastery` and `edit ... mastery` need `evolutionRites`. The words that are only for Werewolves (`edit ... transition`, `rank`, `spark`, the werewolf species) are missing from the tree without Werewolves, and the game says "unknown or incomplete command".

## Everything that exists, at a glance

| Command (after `/supernaturalbloodlines`) | Who | Part / mods | Page section |
|---|---|---|---|
| `bloodline tree`, `call`, `accept`, `compel` | anyone (`tree <other>` level 2) | `species` | [`bloodline`](#bloodline-part-species) |
| `bloodline mastery [choose <skill>\|clear]` | anyone (for themselves) | `evolutionRites` | below |
| `pack ...` | pack members | `species` + Werewolves | [`pack`](#pack-needs-werewolves) |
| `group ...` (`clan`, `coven`, `brotherhood`) | group members | `species` | [`group`](#group-clan-coven-brotherhood-every-one-is-a-button-on-the-group-page) |
| `ward ...` | ward owners | `artifacts` | [`ward`](#ward-part-artifacts) |
| `edit <targets> ...` | level 2 | `species` (and the parts and mods each group names) | [`edit`](#edit-targets-the-operators-tree) |
| `admin debug ...` | level 2 | core, `species`, `supernatural` | [`admin debug`](#admin-debug-permission-level-2) |
| `admin boss <boss> ...` | level 2 | `bosses` | [`admin boss`](#admin-boss-boss--part-bosses-permission-level-2) |
| `admin humanlike list\|add\|remove\|reset` | level 2 | `speciesTensura` | [below](#smaller-operator-commands) |
| `admin racemap sync [player]` | level 2 | `speciesTensura` | [below](#smaller-operator-commands) |
| `admin spirit reset <player> [spirit]` | level 2 | `enchantedTensura` | [below](#smaller-operator-commands) |
| `admin ward dropall <player>` | level 2 | `artifacts` | [`ward`](#ward-part-artifacts) |
| `profile <uuid> <name>` | the clicked player (client side) | `supernatural` hub | what the hub's profile links run; don't type it |

### Smaller operator commands

- `edit <targets> rite list`, `edit <targets> rite learn|forget <rite|lore id|all>`: what a player knows of the gated rites. A rite of an addon or a part that is off is skipped. (This was `/bloodline rites ...`; one command now.)
- `edit <targets> gene doppelganger <true|false>`: the hidden doppelgänger gene (this was `/bloodline gene doppelganger ...`; it is the same as the other genes of `edit ... gene`).
- `bloodline mastery`, `mastery choose <skill>`, `mastery clear`: the same choice the Skills page makes (a player on a client without the hub can use it). `edit <targets> mastery show|clear|set <skill>` does it for other players.
- `admin spirit reset <player> [spirit]`: clears one Greater Spirit's cooldown, or all six.
- `admin racemap sync [player]`: asks Tensura to put the player's race where the bloodline says it should be.
- `admin humanlike list`, `add <race>`, `remove <race>`, `reset`: the list of Tensura races that count as human-like for the rites.

## `bloodline` (part `species`)

| Command | Who | Does |
|---|---|---|
| `bloodline tree [player]` | anyone for **their own** tree; **level 2** to read another player's (offline names work through the profile cache) | prints the sireline: "Sireline of X", "Sired by Y", then every descendant, indented (creatures show their type). Max depth 10. |
| `bloodline call` | an **Original, Original hybrid, hybrid or tribrid** | calls your sired to you. 10 minute cooldown, only starts when someone was called. See [Sirelines](Sirelines#bloodline-call). |
| `bloodline accept <token>` | the sired player | what the **[Accept]** chat button runs. Don't type it. |
| `bloodline compel <token> discount\|follow` | the caster of a compulsion | what the **[Discount]** and **[Follow]** buttons run. Don't type it. |

Tokens last 60 seconds (calls) or 5 seconds (compulsion choices), are tied to one player, and are used once.

## `pack` (needs Werewolves)

| Command | Who | Does |
|---|---|---|
| `pack invite <player>` | the **leader** of a pack (an Alpha or True Alpha) | invite an online player who is in no pack: a werewolf joins as a Beta, another Alpha as a second Alpha, **anyone else as a Packmate**. They get an **[Accept]** button (60 s). |
| `pack kick <player>` | the **leader** | remove a member, online or not. A werewolf Beta becomes an Omega. There is no limit on the size of a pack. |
| `pack ally invite <player>` · `accept <token>` · `remove <player>` | the leader of a pack | make or end an alliance with another pack (its leader answers the **[Accept]**). Allies cannot hurt each other and the [Alpha Roar](Werewolves-And-Packs#alpha-roar) spares them. They share no pack bonus. |
| `pack accept <token>` | the invited player | what the button runs |
| `pack challenge <leader>` · `challenge accept` · `challenge decline` | a **second Alpha** of the pack; the leader | challenge the leader for the lead; the leader accepts or declines. A duel to the first defeat (any death is the defeat), where nobody dies and nobody loses the spark; the winner leads. Within 64 blocks and one dimension; 2 minutes to answer; the same two wait 10 minutes after a duel and a refused challenger 5. See [Werewolves and packs](Werewolves-And-Packs#mixed-packs-and-alpha-packs). |
| `pack leave` | anyone in a pack | leave the pack (a werewolf Beta becomes an Omega). The leader can't; a second Alpha or a Packmate can. |
| `pack info` | a pack member | the pack: its leader, members, Emissary, allies and your anchor |
| `pack heal <player>` | an **Alpha** | give the spark up (it is destroyed, nobody inherits it) to fully heal someone within 4 blocks, curing hybrid venom and wolfsbane. The Alpha becomes a Beta. Not for a True Alpha. |
| `pack protect on\|off` | anyone | **protect my True Alpha path** (on by default while it is open): a kill that would steal a spark destroys it instead (a pack inheritance can still give you one). In the hub: your own Profile and Settings. |
| `pack surge` | a werewolf in a pack | Moonblood Surge: a buff for the pack within 24 blocks, paid for with Weakness and Slowness (240 s cooldown). Also a button on the Home page. |
| `pack spirits` | an **Alpha** or True Alpha | Wolf Spirits: three spirit wolves for three minutes (90 s cooldown). Also a button on the Home page. |
| `pack npc order <number> follow\|guard\|rest` | the wolf's owner or the pack's leader | give a Brother an order. The Pack page has the same buttons; `<number>` is the one `pack npc list` shows. |
| `pack npc hunt <number>`, `pack npc sort <number>` | the same | turn a Brother's hunting trips, or its chest sorting, on or off. |
| `pack npc release <number>` | the wolf's owner only | free a Brother (it goes back to the wild, even if it is out of reach: it is freed when it next loads). A Tensura subordinate is released in Tensura. |
| `pack npc list` | anyone | the wolves of your pack with their numbers (the Pack page shows them as rows). |
| `admin debug npcs list`, `admin debug npcs release <player>` | operators | list every pack wolf, or release a player's (the player can be offline). Admin > Debug has both. |
| `pack roar` | an **Alpha** or True Alpha | the Alpha Roar (60 s cooldown). Same as the **Alpha Roar** slot action (or its [key bind](Key-Binds), where the HUD does not hide it). |
| `pack emissary [player]` | the **leader** | name a witch, siphoner, heretic or tribrid who is **already a member** of the pack (invite them first) as your Emissary. Without a name it clears it. |
| `pack anchor [player]` | a werewolf | name a player as your **anchor**. Without a name it clears it. |

See [Werewolves and packs](Werewolves-And-Packs#packs-and-pack) for what each one means. A refused command says why in chat (for example "Only an Alpha can do that.", "You are not in a pack.").

## `group`, `clan`, `coven`, `brotherhood` (every one is a button on the Group page)

`group invite <player>`, `accept [token]`, `leave`, `kick <player>`, `ally invite|accept|remove`, `info` and `challenge` are the tree every kind of group shares, and the pack's own (`pack invite` and so on) are the same actions. `clan`, `coven` and `brotherhood` are the same tree as `group` under another name (`/supernaturalbloodlines clan promote Bob` is `group promote Bob`). Without Werewolves the groups use `group`, since there is no `pack`.

The clan's literals: `promote <player>`, `demote <player>`, `exile <player>`, `charter forge`, `charter reforge`, `challenge` and `challenge accept` (the head cannot decline). The coven's: `link open|close|join [token]|leave|consent <level>`, `elder add|remove <player>`, `shun <player>`, `vote yes|no <kind>`. A literal that is one kind's only answers "wrong type" in another kind of group, and "off" when that kind is switched off.

### Brotherhood

Uses the shared `group` commands (also available in the hub), including without Werewolves. The Map, Code and mark leadership add no commands. Operators change the sixteen settings in the Admin page.

`group challenge` with no name is the clan's Game of Kings; with the leader's name it is the pack's duel; with an Elder's name it is the coven's call for a new Regent. `challenge accept` and `challenge decline` answer the older open request.

## `admin debug` (permission level 2)

For testing and for operators fixing a player. All of them affect only the player you name, and bad names give a normal command error and change nothing.

| Command | Does |
|---|---|
| `admin debug get <player>` | prints the player's bloodline state |
| `admin debug set <player> <species>` | sets the species. Names (any case): `NONE`, `ORIGINAL`, `ORIGINAL_HYBRID`, `HYBRID`, `WITCH`, `SIPHONER`, `HERETIC`, `TRIBRID`, `POTENTIAL`, `HUNTER_OF_THE_FIVE`. It sets the state only: it does **not** change the player's faction. |
| `admin debug event <player> <event>` | runs a bloodline event through the rules. The **context is the defaults**: no faction, human-like, no Originals in the world, Werewolves loaded as installed. Events that need a faction (such as the Rite of the Five, which needs a hunter) will be refused. Faction actions in the result are listed, **not performed**. |
| `admin debug supernatural <player> show` | prints the player's ladder state: rungs, skill points, done and claimed tasks |
| `admin debug supernatural <player> backfill` | lists the rungs the one-time migration gave this player |
| `admin debug supernatural <player> reset` | forgets all ladder progress; the next login migrates again |
| `admin debug supernatural <player> sp <n>` | adds (or takes) skill points |
| `admin debug supernatural <player> rung <race> <n>` | sets a ladder's rung with no reward |
| `admin debug eclipse start\|stop` | starts or stops a [lunar eclipse](Werewolves-And-Packs#lunar-eclipse). `start` outside the night makes tonight's eclipse and works in daytime until 23216; "An eclipse is already running." / "No eclipse is running." |
| `admin debug npcpack` | a pack of three wolves and an Alpha, 8 blocks from you |

Events (any case): `RITE_OF_IMMORTALITY`, `DIED_WITH_ORIGINAL_BLOOD`, `DRANK_DOPPELGANGER_BLOOD`, `DRANK_OTHER_BLOOD`, `TRANSITION_TIMEOUT`, `UNSTABLE_DEATH`, `JOINED_VAMPIRE`, `RITE_OF_THE_MOON`, `RITE_OF_CLEANSING_BLOOD`, `RITE_OF_THE_SILVER_MOON`, `LEFT_BASE_FACTION`, `ANCESTRAL_CALLING_WITCH`, `ANCESTRAL_CALLING_SIPHONER`, `DIED`, `DRANK_THE_CURE`, `GENE_AWAKENED_AS_VAMPIRE`, `RITE_OF_THE_FIVE`, `KILLED_PREY`, `KILLED_BY_PREY`, `RITE_OF_LINEAGE_AWAKEN`, `CHOSEN_AS_POTENTIAL`, `KILLED_MARKED_HUNTER`, `HUNTER_CURSE_LIFTED`.

`debug eclipse` and `debug npcpack` need the `species` part and Werewolves. `get`, `set` and `event` are core: they work whatever parts are on.

## `admin boss <boss> ...` (part `bosses`, permission level 2)

`spawn` (a boss near you, if the rules allow it), `state` (state, days to return, reward paid, times seen), `desiccate` (bring an NPC Original down), `return` (they get up now), `change` (the Beast's waiting Host becomes the Beast now; `spawn` makes the Host), `reset` (forget the boss: the world has never seen them, a dead one can come back; asks first on the Admin page). Mikael, Klaus, Elijah, Rebekah, Kol and Finn are in this version (Klaus needs Werewolves). Each one has a button in the hub's Admin page, section Bosses.

## `edit <targets>`: the operator's tree

Every way to put players in a state, so any feature can be tried without playing up to it. **Permission level 2 only** (a player below it is told the command is unknown, and nothing runs). `<targets>` comes right after `edit` and may be a selector for many online players; every command says in chat what it did and has tab completion for its words. Nothing here has rules of its own: species go through the mod's own events, outcomes and Vampirism/Werewolves faction handlers (so the sireline, the Vampirism level, the Werewolves faction and, with Tensura, the race follow as in play), blood bottles are sealed the way a bottle is sealed in play, and the rite, skill and mastery commands call the same services as the hub. The checks a rite makes about the world (human-like, the cap of Originals, the Five) are waived.

A group is there only when its part and mods are: everything needs the `species` part (so Vampirism); the groups marked **W** also need Werewolves; `sp` and `skill` need the `supernatural` part; `mastery` needs `evolutionRites`.

| Command (after `edit <targets>`) | Does |
|---|---|
| `gene <werewolf\|doppelganger\|ripper\|witch\|siphoner\|vampire_lineage> <true\|false>` | sets the gene and counts it as **rolled**, so the roll at login never overwrites it. Does not reveal it. (`werewolf` works without Werewolves; it is only a field. Setting `witch` clears `siphoner`, and the other way round.) |
| `gene reveal <gene\|all>`, `gene hide <gene\|all>` | marks genes as discovered / not discovered (what the Genes page shows) |
| `gene show` | the raw value, whether it was rolled, and whether it is known, for each gene |
| `species <kind>` | makes the player this kind from a clean human: `human`, `vampire`, `ghoul`, `original`, `augustine`, `witch`, `siphoner`, `heretic`, `hunter`, `potential`, `hunter_of_the_five`; **W:** `werewolf`, `hybrid`, `tribrid`, `original_hybrid`. A kind the rules refuse says why |
| `species show` | species, faction and level, ghoul, wolf lineage and rank, sire |
| `turning start [sire]` | vampire blood, then death: the player is in the turning (`sire` is a player online or an NPC Original such as `klaus`: the sire they get when it completes) |
| `turning complete`, `turning fail`, `turning time <ticks>` | human blood drunk (they join the vampires, the sire is written), the failure (they die), or the ticks left |
| **W** `transition start [source]` | a werewolf dies with Original's Blood (`source`: `klaus`, `elijah`...): the hybrid transition begins |
| **W** `transition complete`, `transition fail`, `transition time <ticks>` | Doppelgänger Blood drunk (hybrid, or tribrid for a witch), the timeout (they die), or the ticks left |
| `blood give <kind> [source]` | a Vampire Blood bottle sealed with `common`, `original`, `original_hybrid`, `hybrid`, `tribrid`, `heretic`, or an NPC Original (`klaus`, `elijah`...). `original` and `original_hybrid` use Elijah and Klaus unless you name another Original |
| `blood sires <source>` | Sire's Blood of that player or NPC Original (drinkable when a vampire's) |
| `blood effect <seconds>` | vampire blood in the player's system for that long (0 clears it) |
| `ripper wake\|sleep\|remorse\|show`, `ripper animalclock reset` | wakes the gene as a human feed does (the player must be a vampire-like who can carry it, else it says so), puts it to sleep, gives the Remorse now, prints the state, or resets the animal-only clock |
| `sire set <player\|npc>`, `sire clear`, `sire show` | the sire field (the sireline index follows) |
| **W** `rank <alpha\|beta\|omega\|true_alpha\|none>` | the wolf rank (a lineage is added if there is none) |
| **W** `spark give\|take` | one more Alpha spark (a non-Alpha becomes an Alpha); taking the last one makes a Beta |
| `group type show` | the group kinds the player is in |
| `rite learn\|forget <rite\|lore id\|all>`, `rite list` | the rite unlocks: what a player knows of the gated rites |
| `sp add <n>` | skill points (negative takes them) |
| `skill unlock <skill id\|all>` | a Vampirism or Werewolves skill through the mod's own check (`all` goes as far as the points allow) |
| `mastery show\|clear\|set <skill>` | the mastery choice of any player |
| `restart [tensura\|vampirism\|supernatural\|all] [everyone]` | **a restart** (below); `tensura` needs Tensura, `vampirism` needs Vampirism |
| `restart status` | each target's sealed powers and what each one waits for |
| `restart unseal [id\|all]` | the operator's override: gives sealed powers back whatever they wait for |

#### `restart`: everyone goes through the race picker and Great Sage again, and keeps what they earned

`/supernaturalbloodlines edit @a restart` (default `all`; level 2; a selector may name many players).

- **tensura** runs Tensura's own new-player path (`ResetScrollItem.resetEverything`, what `/tensura edit <player> reset all` does): the race is cleared to human, the energy goes back to a starting human's, and Tensura's race picker opens (with Great Sage installed, its opening scene replaces the screen). A player who closes it gets it again at the next login.
- **vampirism** (and Werewolves): the faction and level go to none; the skills the player bought are disabled through Vampirism's own handler.
- **supernatural**: our species goes back to human (the genes stay), the ladder rungs, skill points and tasks go back to the start.
- **Nothing earned is lost, it is sealed.** Tensura skills (with mastery, toggles and modes), Vampirism and Werewolves skills, our hub skills, the known rites and the Rite of Mastery's choice are kept in the player's `restart_sealed` record and cannot be used. They show greyed with a lock and "Sealed: earn it again" on the skill map. They come back **one by one, as they are normally earned**: a race skill when a race that grants it is the player's again; another Tensura skill when maximum magicule is above what Tensura charges to learn it (or, if that cannot be read, maximum EP is back to its value at the restart); a Vampirism or Werewolves skill when the faction and level are reached again (free); a hub skill when its race's rung is reached; a rite when the player is again a kind that knows it. While Tensura's picker is open nothing comes back.
- A player who is **offline** gets it at their next login: add `everyone` (`restart all everyone`) to queue every player who has played here and is not online. `restart status` lists what is sealed and why; `restart unseal` is the operator's override.

### Recipes

- **The hybrid transition:** `edit @s species werewolf`, then `edit @s transition start klaus`. Check `edit @s species show`, then either `edit @s transition complete` (hybrid) or `edit @s transition fail` (they die). To see the real drink instead of the shortcut: `edit @s blood give original_hybrid` and drink it as a werewolf, then die.
- **A tribrid:** `edit @s species tribrid`, or `edit @s species witch` then `edit @s species werewolf` and the transition.
- **A tribrid by birth:** `edit @s species witch`, then `edit @s gene vampire_lineage true`, join the werewolves, and die: you come back a tribrid with no Original hybrid's blood. `edit @s gene reveal all` shows the three new vials.
- **The Ripper:** `edit @s gene ripper true`, `edit @s species vampire`, `edit @s ripper wake`, `edit @s gene reveal ripper` (the Genes page shows it), `edit @s ripper remorse` (the Weakness and Slowness), `edit @s ripper sleep`. To test the diet: `edit @s ripper animalclock reset`.
- **The turning:** `edit @s turning start klaus`, `edit @s turning time 100`, `edit @s turning complete` (the sire is Klaus) or `edit @s turning fail`.
- **Sire's Blood and the Rite of Severance:** `edit @s sire set elijah`, `edit @s blood sires elijah`.
- **A pack:** `edit @s species werewolf`, `edit @s spark give`, `edit @s rank beta`.
- **Everybody at once:** `edit @a gene reveal all`.

(Each recipe is typed after `/supernaturalbloodlines`.)

## Other commands you will use

- `/vampirism level <faction> <level> [player]` and `/vampirism level none @s` (Vampirism): put a player in or out of a Vampirism faction. This mod's rules follow the change (the layer, the race, the sire).
- Tensura's race and owner commands: for example to **reset a player from an apex race** before removing the mod, or to clear a sire link by hand. See [For server owners](For-Server-Owners#removing-the-mod-or-tensura).

## `ward` (part `artifacts`)

| Command | Who | What |
|---|---|---|
| `ward invite <player>` | the owner of a ward | Invites them into every ward of yours. Same as the **Invite** buttons on the Path page's *Your ward* card, or saying "come in". |
| `ward uninvite <player>` | the owner | Withdraws them (a name from your lists, or a UUID); a vampire inside is thrown out unless `ward_expel_on_revoke` is off. |
| `ward drop <ward>` | the owner | Lifts one ward; its id is on the card and in `ward info`. |
| `ward info` | anyone | Lists your wards in chat; the Path page shows the same. |
| `admin ward dropall <player>` | level 2 | Lifts every ward of a player, by online name or by UUID. |

## From the old commands

| Old | New (after `/supernaturalbloodlines`) |
|---|---|
| `/bloodline ...`, `/sb bloodline ...` | `bloodline ...` |
| `/pack ...`, `/sb pack ...` | `pack ...` |
| `/group ...`, `/clan ...`, `/coven ...`, `/brotherhood ...`, `/sb group ...` | `group ...` (`clan`, `coven`, `brotherhood` still work as words of the same tree) |
| `/ward invite\|uninvite\|drop\|info` | `ward ...` |
| `/ward dropall <player>` | `admin ward dropall <player>` |
| `/supernaturalbloodlines debug ...` | `admin debug ...` |
| `/supernaturalbloodlines boss ...` | `admin boss ...` |
| `/humanlike ...`, `/racemap ...` | `admin humanlike ...`, `admin racemap ...` |
| `/bloodline spirit reset ...` | `admin spirit reset ...` |
| `/bloodline rites list\|learn\|forget <player> ...` | `edit <player> rite list\|learn\|forget ...` |
| `/bloodline gene doppelganger <player> <bool>` | `edit <player> gene doppelganger <bool>` |
| `/sb test <group> ... [player]` | `edit <targets> <group> ...` |
| `/sbprofile` (client) | `profile <uuid> <name>` (client) |
