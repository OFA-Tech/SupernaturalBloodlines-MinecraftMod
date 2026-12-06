# Commands

The mod has these command roots: `/bloodline` (also `/sb bloodline`), `/pack` (`/sb pack`), `/group` (`/clan`, `/coven`, `/brotherhood`, `/sb group`), `/ward`, `/supernaturalbloodlines`, `/racemap`, `/humanlike`, `/sbprofile` and the operator tree `/sb test`. Vampirism, Werewolves, Tensura and Enchanted have their own commands too (for example `/vampirism level`), which this mod follows.

"Permission level 2" means an operator (the default `op-permission-level`) or a command block.

## Everything that exists, at a glance

| Command | Who | Part / mods | Page section |
|---|---|---|---|
| `/bloodline tree`, `call`, `accept`, `compel` | anyone (`tree <other>` level 2) | `species` | [`/bloodline`](#bloodline-part-species) |
| `/bloodline gene doppelganger <player> <bool>` | level 2 | `species` | [`/bloodline`](#bloodline-part-species) |
| `/bloodline rites list\|learn\|forget <player> [rite]` | level 2 | `species` | below |
| `/bloodline mastery [choose <skill>\|clear]` | anyone (for themselves) | `evolutionRites` | below |
| `/bloodline spirit reset <player> [spirit]` | level 2 | `enchantedTensura` | below |
| `/pack ...` | pack members | `species` + Werewolves | [`/pack`](#pack-needs-werewolves-sb-pack--is-the-same-tree-for-servers-where-another-mod-also-has-a-pack) |
| `/group ...` (`/clan`, `/coven`, `/brotherhood`) | group members | `species` | [`/group`](#group-clan-literals-also-clan--every-one-is-a-button-on-the-group-page) |
| `/ward ...` | ward owners (`dropall` level 2) | `artifacts` | [`/ward`](#ward-part-artifacts) |
| `/supernaturalbloodlines debug ...` | level 2 | core, `species`, `supernatural` | [`debug`](#supernaturalbloodlines-debug-permission-level-2) |
| `/supernaturalbloodlines boss <boss> ...` | level 2 | `bosses` | [`boss`](#supernaturalbloodlines-boss-boss--part-bosses-permission-level-2) |
| `/racemap sync [player]` | level 2 | `speciesTensura` | below |
| `/humanlike list\|add\|remove\|reset` | level 2 | `speciesTensura` | below |
| `/sbprofile` | the clicked player (client side) | `supernatural` hub | what the hub's profile links run; don't type it |
| `/sb test ...` | level 2 | `species` (and the parts and mods each group names) | [`/sb test`](#sb-test-the-operators-test-tree) |

`/sb bloodline`, `/sb pack` and `/sb group` are the same trees, for servers where another mod owns `/bloodline`, `/pack` or `/group`.

### Smaller operator commands

- `/bloodline rites list <player>`, `/bloodline rites learn|forget <player> <rite|lore id|all>`: what a player knows of the gated rites. A rite of an addon or a part that is off is skipped.
- `/bloodline mastery`, `mastery choose <skill>`, `mastery clear`: the same choice the Skills page makes (a player on a client without the hub can use it).
- `/bloodline spirit reset <player> [spirit]`: clears one Greater Spirit's cooldown, or all six.
- `/racemap sync [player]`: asks Tensura to put the player's race where the bloodline says it should be.
- `/humanlike list`, `add <race>`, `remove <race>`, `reset`: the list of Tensura races that count as human-like for the rites.

## `/bloodline` (part `species`)

| Command | Who | Does |
|---|---|---|
| `/bloodline tree [player]` | anyone for **their own** tree; **level 2** to read another player's (offline names work through the profile cache) | prints the sireline: "Sireline of X", "Sired by Y", then every descendant, indented (creatures show their type). Max depth 10. |
| `/bloodline call` | an **Original, Original hybrid, hybrid or tribrid** | calls your sired to you. 10 minute cooldown, only starts when someone was called. See [Sirelines](Sirelines#bloodline-call). |
| `/bloodline accept <token>` | the sired player | what the **[Accept]** chat button runs. Don't type it. |
| `/bloodline compel <token> discount\|follow` | the caster of a compulsion | what the **[Discount]** and **[Follow]** buttons run. Don't type it. |
| `/bloodline gene doppelganger <player> <true\|false>` | **level 2** | gives or takes the hidden doppelgänger gene. The player must be **online**. It counts as rolled (a later login does not roll over it) and does not reveal the gene to them. See [Werewolves and packs](Werewolves-And-Packs#genes). |

Tokens last 60 seconds (calls) or 5 seconds (compulsion choices), are tied to one player, and are used once.

## `/pack` (needs Werewolves; `/sb pack ...` is the same tree, for servers where another mod also has a `/pack`)

| Command | Who | Does |
|---|---|---|
| `/pack invite <player>` | the **leader** of a pack (an Alpha or True Alpha) | invite an online player who is in no pack: a werewolf joins as a Beta, another Alpha as a second Alpha, **anyone else as a Packmate**. They get an **[Accept]** button (60 s). |
| `/pack kick <player>` | the **leader** | remove a member, online or not. A werewolf Beta becomes an Omega. There is no limit on the size of a pack. |
| `/pack ally invite <player>` · `accept <token>` · `remove <player>` | the leader of a pack | make or end an alliance with another pack (its leader answers the **[Accept]**). Allies cannot hurt each other and the [Alpha Roar](Werewolves-And-Packs#alpha-roar) spares them. They share no pack bonus. |
| `/pack accept <token>` | the invited player | what the button runs |
| `/pack challenge <leader>` · `challenge accept` · `challenge decline` | a **second Alpha** of the pack; the leader | challenge the leader for the lead; the leader accepts or declines. A duel to the first defeat (any death is the defeat), where nobody dies and nobody loses the spark; the winner leads. Within 64 blocks and one dimension; 2 minutes to answer; the same two wait 10 minutes after a duel and a refused challenger 5. See [Werewolves and packs](Werewolves-And-Packs#mixed-packs-and-alpha-packs). |
| `/pack leave` | anyone in a pack | leave the pack (a werewolf Beta becomes an Omega). The leader can't; a second Alpha or a Packmate can. |
| `/pack info` | a pack member | the pack: its leader, members, Emissary, allies and your anchor |
| `/pack heal <player>` | an **Alpha** | give the spark up (it is destroyed, nobody inherits it) to fully heal someone within 4 blocks, curing hybrid venom and wolfsbane. The Alpha becomes a Beta. Not for a True Alpha. |
| `/pack protect on\|off` | anyone | **protect my True Alpha path** (on by default while it is open): a kill that would steal a spark destroys it instead (a pack inheritance can still give you one). In the hub: your own Profile and Settings. |
| `/pack surge` | a werewolf in a pack | Moonblood Surge: a buff for the pack within 24 blocks, paid for with Weakness and Slowness (240 s cooldown). Also a button on the Home page. |
| `/pack spirits` | an **Alpha** or True Alpha | Wolf Spirits: three spirit wolves for three minutes (90 s cooldown). Also a button on the Home page. |
| `/pack npc order <number> follow\|guard\|rest` | the wolf's owner or the pack's leader | give a Brother an order. The Pack page has the same buttons; `<number>` is the one `/pack npc list` shows. |
| `/pack npc hunt <number>`, `/pack npc sort <number>` | the same | turn a Brother's hunting trips, or its chest sorting, on or off. |
| `/pack npc release <number>` | the wolf's owner only | free a Brother (it goes back to the wild, even if it is out of reach: it is freed when it next loads). A Tensura subordinate is released in Tensura. |
| `/pack npc list` | anyone | the wolves of your pack with their numbers (the Pack page shows them as rows). |
| `/supernaturalbloodlines debug npcs list`, `... npcs release <player>` | operators | list every pack wolf, or release a player's (the player can be offline). Admin > Debug has both. |
| `/pack roar` | an **Alpha** or True Alpha | the Alpha Roar (60 s cooldown). Same as the **Alpha Roar** slot action (or its [key bind](Key-Binds), where the HUD does not hide it). |
| `/pack emissary [player]` | the **leader** | name a witch, siphoner, heretic or tribrid who is **already a member** of the pack (invite them first) as your Emissary. Without a name it clears it. |
| `/pack anchor [player]` | a werewolf | name a player as your **anchor**. Without a name it clears it. |

See [Werewolves and packs](Werewolves-And-Packs#packs-and-pack) for what each one means. A refused command says why in chat (for example "Only an Alpha can do that.", "You are not in a pack.").

## `/group` clan literals (also `/clan ...`; every one is a button on the Group page)
`promote <player>`, `demote <player>`, `exile <player>`, `charter forge`, `charter reforge`, `challenge` and `challenge accept` (the head cannot decline). They answer "wrong type" in a pack or a coven and "off" when clans are switched off.

## `/supernaturalbloodlines debug` (permission level 2)

For testing and for operators fixing a player. All of them affect only the player you name, and bad names give a normal command error and change nothing.

| Command | Does |
|---|---|
| `/supernaturalbloodlines debug get <player>` | prints the player's bloodline state |
| `/supernaturalbloodlines debug set <player> <species>` | sets the species. Names (any case): `NONE`, `ORIGINAL`, `ORIGINAL_HYBRID`, `HYBRID`, `WITCH`, `SIPHONER`, `HERETIC`, `TRIBRID`, `POTENTIAL`, `HUNTER_OF_THE_FIVE`. It sets the state only: it does **not** change the player's faction. |
| `/supernaturalbloodlines debug event <player> <event>` | runs a bloodline event through the rules. The **context is the defaults**: no faction, human-like, no Originals in the world, Werewolves loaded as installed. Events that need a faction (such as the Rite of the Five, which needs a hunter) will be refused. Faction actions in the result are listed, **not performed**. |
| `/supernaturalbloodlines debug supernatural <player> show` | prints the player's ladder state: rungs, skill points, done and claimed tasks |
| `/supernaturalbloodlines debug supernatural <player> backfill` | lists the rungs the one-time migration gave this player |
| `/supernaturalbloodlines debug supernatural <player> reset` | forgets all ladder progress; the next login migrates again |
| `/supernaturalbloodlines debug supernatural <player> sp <n>` | adds (or takes) skill points |
| `/supernaturalbloodlines debug supernatural <player> rung <race> <n>` | sets a ladder's rung with no reward |
| `/supernaturalbloodlines debug eclipse start\|stop` | starts or stops a [lunar eclipse](Werewolves-And-Packs#lunar-eclipse). `start` outside the night makes tonight's eclipse and works in daytime until 23216; "An eclipse is already running." / "No eclipse is running." |

Events (any case): `RITE_OF_IMMORTALITY`, `DIED_WITH_ORIGINAL_BLOOD`, `DRANK_DOPPELGANGER_BLOOD`, `DRANK_OTHER_BLOOD`, `TRANSITION_TIMEOUT`, `UNSTABLE_DEATH`, `JOINED_VAMPIRE`, `RITE_OF_THE_MOON`, `RITE_OF_CLEANSING_BLOOD`, `RITE_OF_THE_SILVER_MOON`, `LEFT_BASE_FACTION`, `ANCESTRAL_CALLING_WITCH`, `ANCESTRAL_CALLING_SIPHONER`, `DIED`, `DRANK_THE_CURE`, `GENE_AWAKENED_AS_VAMPIRE`, `RITE_OF_THE_FIVE`, `KILLED_PREY`, `KILLED_BY_PREY`, `RITE_OF_LINEAGE_AWAKEN`, `CHOSEN_AS_POTENTIAL`, `KILLED_MARKED_HUNTER`, `HUNTER_CURSE_LIFTED`.

`debug eclipse` needs the `species` part and Werewolves. `get`, `set` and `event` are core: they work whatever parts are on.

## `/supernaturalbloodlines boss <boss> ...` (part `bosses`, permission level 2)

`spawn` (a boss near you, if the rules allow it), `state` (state, days to return, reward paid, times seen), `desiccate` (bring an NPC Original down), `return` (they get up now), `change` (the Beast's waiting Host becomes the Beast now; `spawn` makes the Host), `reset` (forget the boss: the world has never seen them, a dead one can come back; asks first on the Admin page). Mikael, Klaus, Elijah, Rebekah, Kol and Finn are in this version (Klaus needs Werewolves). Each one has a button in the hub's Admin page, section Bosses.

## `/sb test`: the operator's test tree

Every way to put a player in a state, so any feature can be tried without playing up to it. **Permission level 2 only** (a player below it is told the command is unknown, and nothing runs). Each command takes an optional `[player]` at the end (the player must be online; default: you), says in chat what it did, and has tab completion for its words. Nothing here has rules of its own: species go through the mod's own events, outcomes and Vampirism/Werewolves faction handlers (so the sireline, the Vampirism level, the Werewolves faction and, with Tensura, the race follow as in play), blood bottles are sealed the way a bottle is sealed in play, and the rite, skill and mastery commands call the same services as the hub. The checks a rite makes about the world (human-like, the cap of Originals, the Five) are waived.

A group is there only when its part and mods are: everything needs the `species` part (so Vampirism); the groups marked **W** also need Werewolves (without it the words are not in the tree and the game says "unknown or incomplete command"); `sp` and `skill` need the `supernatural` part; `mastery` needs `evolutionRites`.

| Command | Does |
|---|---|
| `/sb test` | lists the groups that are available |
| `gene <werewolf\|doppelganger\|ripper\|witch\|siphoner\|vampire_lineage> <true\|false> [player]` | sets the gene and counts it as **rolled**, so the roll at login never overwrites it. Does not reveal it. (`werewolf` works without Werewolves; it is only a field. Setting `witch` clears `siphoner`, and the other way round.) |
| `gene reveal <gene\|all> [player]`, `gene hide <gene\|all> [player]` | marks genes as discovered / not discovered (what the Genes page shows) |
| `gene show [player]` | the raw value, whether it was rolled, and whether it is known, for each gene |
| `species <kind> [player]` | makes the player this kind from a clean human: `human`, `vampire`, `ghoul`, `original`, `augustine`, `witch`, `siphoner`, `heretic`, `hunter`, `potential`, `hunter_of_the_five`; **W:** `werewolf`, `hybrid`, `tribrid`, `original_hybrid`. A kind the rules refuse says why |
| `species show [player]` | species, faction and level, ghoul, wolf lineage and rank, sire |
| `turning start [sire] [player]` | vampire blood, then death: the player is in the turning (`sire` is a player online or an NPC Original such as `klaus`: the sire they get when it completes) |
| `turning complete`, `turning fail`, `turning time <ticks>` | human blood drunk (they join the vampires, the sire is written), the failure (they die), or the ticks left |
| **W** `transition start [source] [player]` | a werewolf dies with Original's Blood (`source`: `klaus`, `elijah`...): the hybrid transition begins |
| **W** `transition complete`, `transition fail`, `transition time <ticks>` | Doppelgänger Blood drunk (hybrid, or tribrid for a witch), the timeout (they die), or the ticks left |
| `blood give <kind> [source] [player]` | a Vampire Blood bottle sealed with `common`, `original`, `original_hybrid`, `hybrid`, `tribrid`, `heretic`, or an NPC Original (`klaus`, `elijah`...). `original` and `original_hybrid` use Elijah and Klaus unless you name another Original |
| `blood sires <source> [player]` | Sire's Blood of that player or NPC Original (drinkable when a vampire's) |
| `blood effect <seconds> [player]` | vampire blood in the player's system for that long (0 clears it) |
| `ripper wake\|sleep\|remorse\|show [player]`, `ripper animalclock reset [player]` | wakes the gene as a human feed does (the player must be a vampire-like who can carry it, else it says so), puts it to sleep, gives the Remorse now, prints the state, or resets the animal-only clock |
| `sire set <player\|npc> [player]`, `sire clear [player]`, `sire show [player]` | the sire field (the sireline index follows) |
| **W** `rank <alpha\|beta\|omega\|true_alpha\|none> [player]` | the wolf rank (a lineage is added if there is none) |
| **W** `spark give\|take [player]` | one more Alpha spark (a non-Alpha becomes an Alpha); taking the last one makes a Beta |
| `group type show [player]` | the group kinds the player is in |
| `rite learn\|forget <rite\|lore id\|all> [player]`, `rite list [player]` | the rite unlocks of `/bloodline rites` |
| `sp add <n> [player]` | skill points (negative takes them) |
| `skill unlock <skill id\|all> [player]` | a Vampirism or Werewolves skill through the mod's own check (`all` goes as far as the points allow) |
| `mastery show\|clear\|set <skill> [player]` | the mastery choice of any player |

### Recipes

- **The hybrid transition:** `/sb test species werewolf`, then `/sb test transition start klaus`. Check `/sb test species show`, then either `/sb test transition complete` (hybrid) or `/sb test transition fail` (they die). To see the real drink instead of the shortcut: `/sb test blood give original_hybrid` and drink it as a werewolf, then die.
- **A tribrid:** `/sb test species tribrid`, or `/sb test species witch` then `/sb test species werewolf` and the transition.
- **A tribrid by birth:** `/sb test species witch`, then `/sb test gene vampire_lineage true`, join the werewolves, and die: you come back a tribrid with no Original hybrid's blood. `/sb test gene reveal all` shows the three new vials.
- **The Ripper:** `/sb test gene ripper true`, `/sb test species vampire`, `/sb test ripper wake`, `/sb test gene reveal ripper` (the Genes page shows it), `/sb test ripper remorse` (the Weakness and Slowness), `/sb test ripper sleep`. To test the diet: `/sb test ripper animalclock reset`.
- **The turning:** `/sb test turning start klaus`, `/sb test turning time 100`, `/sb test turning complete` (the sire is Klaus) or `/sb test turning fail`.
- **Sire's Blood and the Rite of Severance:** `/sb test sire set elijah`, `/sb test blood sires elijah`.
- **A pack:** `/sb test species werewolf`, `/sb test spark give`, `/sb test rank beta`.

## Other commands you will use

- `/vampirism level <faction> <level> [player]` and `/vampirism level none @s` (Vampirism): put a player in or out of a Vampirism faction. This mod's rules follow the change (the layer, the race, the sire).
- Tensura's race and owner commands: for example to **reset a player from an apex race** before removing the mod, or to clear a sire link by hand. See [For server owners](For-Server-Owners#removing-the-mod-or-tensura).

## `/ward` (part `artifacts`)

| Command | Who | What |
|---|---|---|
| `/ward invite <player>` | the owner of a ward | Invites them into every ward of yours. Same as the **Invite** buttons on the Path page's *Your ward* card, or saying "come in". |
| `/ward uninvite <player>` | the owner | Withdraws them (a name from your lists, or a UUID); a vampire inside is thrown out unless `ward_expel_on_revoke` is off. |
| `/ward drop <ward>` | the owner | Lifts one ward; its id is on the card and in `/ward info`. |
| `/ward info` | anyone | Lists your wards in chat; the Path page shows the same. |



### Brotherhood

Uses the shared `/group` commands (also available in the hub), including without Werewolves. The Map, Code and mark leadership add no commands. Operators change the sixteen settings in the Admin page.

No new command came with multi-type groups. `/group challenge` with no name is the clan's Game of Kings; with the leader's name it is the pack's duel; with an Elder's name it is the coven's call for a new Regent. `challenge accept` and `challenge decline` answer the older open request.