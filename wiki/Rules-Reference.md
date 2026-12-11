# Rules reference

The species rules, with their ids (the "R" numbers used in the code, the changelog and the issue tracker). This is a readable summary: where the plans and the code disagreed, **the code wins**, and the notes below say where. Page links point to the full explanation.

## General

| Id | Rule |
|---|---|
| **R1** | Only players whose Tensura race is human-like can take a bloodline or become one of the Five. Without Tensura everyone qualifies. |
| **R2** | Hybrid types (hybrid, Original hybrid, tribrid) are in the werewolf faction with a vampire layer. For every rule they count as **both** vampire and werewolf. |
| **R3** | Species come only from rites, items and the events below. **The Tensura race is never replaced by a species** (R100). Species unlock apex evolutions. |
| **R4** | Ordinary deaths keep everything (species, rank, mark, sire), except where a rule says otherwise. |
| **R5** | No show names. |

## Humans

| Id | Rule |
|---|---|
| **R10** | The hidden werewolf gene: rolled once at first login (15%) and kept secret. The Rite of Lineage (Reveal) shows it. |
| **R11** | A human with the gene who kills a villager or a player becomes a **born** werewolf (Omega). |
| **R12** | The Rite of Lineage (Awaken) gives the gene. With no faction: a born Omega. A vampire or Original: a bound hybrid or Original hybrid (R24, R35). Hunters and werewolves are refused. |
| **R13** | Resurrection Ring: 3 charges, only against supernatural killers. |

## Vampires

| Id | Rule |
|---|---|
| **R20** | You become one through Vampirism's infection. The Tensura race is **kept**, and you get the vampire layer. Tensura's vampire line joins the faction at a level floor. A cure resets the race to human **only** if it is in that line. |
| **R20a** | A player with no species who joins the vampires with the race exactly `tensura:human` becomes `tensura:vampire`. Every other race is kept. Not configurable. |
| **R20b** | Werewolves follow Tensura's Beastfolk line: an exact `tensura:human` becomes `tensura:beastfolk` when they become a werewolf; on the line an Alpha is a `beast_lord` and a True Alpha a `spirit_beast`. Never lowered; other races kept. Config `werewolf_beastfolk_enabled`. |
| **R21** | Sun damage comes only from Vampirism. A bound Sun Ring blocks it. |
| **R22** | Cured by the Rite of Cleansing Blood or The Cure. |
| **R23** | From level 10, can compel villagers and lesser vampire mobs. |
| **R24** | **Hybrid-awakening rule:** a vampire with the gene who kills a villager or a player becomes a **bound hybrid**, keeping their sire. The Vampirism level carries over (capped). |
| **R25** | A vampire who kills one of the Five gets the hunter's curse. |

## Originals

| Id | Rule |
|---|---|
| **R30** | Rite of Immortality: human-like, no faction, full moon, 12,000 power, a villager sacrificed, a world cap (unlimited by default). |
| **R31** | Vampire faction, +20% attack, +4 max health. Can make Vampire Blood (someone else's blood needs their consent: they sneak on the centre; without it the caster is told only that the rite would change nothing). |
| **R32** | Non-white-oak lethal damage puts the Original into **Vampirism's dying state** (or this mod's own downed state for an Original hybrid). A **white oak** hit kills instantly. Void and a plain `kill()` still kill; the `/kill` command is a first blow (R743). |
| **R33** | The White Oak Ash Dagger desiccates an Original, not an Original hybrid (30 minutes, until pulled out). The Cursed White Oak Ash Dagger (the Rite of the Cursed Dagger) desiccates both. Either hurts any non-human who wields it. A miss looks the same for everyone the dagger does not lodge in. NPC Original bosses take either dagger only from a player's hand. |
| **R34** | Only The Cure works on Originals. |
| **R35** | An **Original hybrid needs the gene**: a natural gene awakened by a kill (bound), or the gene from the Rite of Lineage (Awaken) (bound). The Rite of the Moon without the gene is refused. On a bound hybrid it breaks the curse. |
| **R36** | Replaced by R122 (line death, on by default; the old `sireline_death` switch is gone). |

## Hybrids

| Id | Rule |
|---|---|
| **R40** | A werewolf who dies with Vampire Blood of an Original hybrid (any Original with `hybrid_transition_blood = original`) in them starts a transition (24,000 ticks of play): Doppelgänger Blood makes them a hybrid with that Original as sire; any other blood makes them unstable and then they die; running out of time kills them. |
| **R41** | R24 also makes a hybrid. |
| **R42** | Traits: speed and attack grow over 50 in-game days, blood thirst 0 to 20 (Weakness at 0, Strength at 15+), shifting at will once unbound (R96). |
| **R42v** | **Venom:** werewolf, hybrid, Original hybrid and tribrid hits poison vampires: 1 damage every 40 ticks plus hallucinations, and it kills a non-Original vampire after 12,000 ticks. Originals only get Weakness II. **Only Vampire Blood of a hybrid kind cures it** (R366). |
| **R43** | A hybrid can't hurt their sire. The sire can use `/supernaturalbloodlines bloodline call`. |
| **R44** | Cleansing Blood turns them into a plain werewolf. The Cure turns them human. |
| **R45** | A second dose of Original's Blood does nothing. |
| **R363** | One bottle of vampire blood, **Vampire Blood**; its tooltip is its name and nothing else; old Original's and Hybrid's Blood turn into it. |
| **R364** | One table decides every drink (our bottle, Vampirism's two bottles, a force-feed): a human in the turning is refused every vampire blood; a werewolf uses up any bottle that does not start the transition; every refusal says the same thing whatever the kind. |
| **R365** | Vampirism's vampire blood bottle is common vampire blood; its blood bottle is human blood only when it holds blood. |
| **R366** | Blood of a hybrid kind cures werewolf venom; the blood of a dead line only cures and says so. |
| **R367** | Old Original's, Hybrid's and Klaus's Blood in saved worlds become Vampire Blood (aliases and a first-touch conversion). |
| **R368** | A force-fed target is never told by a refusal what kind the giver is. |
| **R369** | Rites, Bottle my blood, NPC Original drops and Klaus give Vampire Blood; the Rite of the Moon and the Locator take any Vampire Blood. |
| **R390** | The hidden **Ripper gene**: a plain vampire, Augustine, heretic, hybrid or tribrid is rolled once (5%, 50% with a Ripper sire, never lower than the base); Originals never carry or pass it. |
| **R391** | It wakes at the first feed on a human (not a bottle); a bite that gives nothing wakes nothing. |
| **R392** | An awake Ripper's feed on a human drains the victim whole, gives Strength I for 10 s, then, when it ends, Remorse (Weakness I and Slowness I for 60 s). A held bite is one feed. A player is left at 30% health when PvP is off. |
| **R393** | Three in-game days of animal feeds only suppress it; any human feed resets the count. |
| **R510** | Witch, Siphoner and Vampire lineage are hidden genes, rolled once (10%, 3% never with Witch, 2%), Unknown until discovered, never shown to others. Six vials, two rows of three. |
| **R511** | The Rite of Ancestral Calling: no gene, the old 75% witch and 25% siphoner (nobody is locked out); a Witch or Siphoner carrier gets that result for sure and 1 skill point. |
| **R512** | A witch-werewolf with the Vampire lineage gene becomes a tribrid at death with no Original hybrid's blood. A witch who turns vampire still loses magic. |
| **R513** | Rites that give a gene: Kindred Magic (Witch), the Drained Vessel (Siphoner), the Moonblood (werewolf). The doppelgänger and the Ripper cannot be given. |
| **R515** | Rite of the Old Blood (Vampire lineage gene): needs an Original's sealed Vampire Blood, refuses an Original subject, a carrier and any other bottle without naming it; a carrier cannot receive the Rite of Immortality (R30). |
| **R516** | Forced rites: a consent rite can be forced on someone who is down, desiccated, at the health limit or in a closed ash ring, for 1.5x the power; the victim is told which rite; NPC Originals only give blood. |
| **R514** | An existing witch, siphoner, heretic or tribrid gets their gene, known, at the next login. |
| **R610** | Whoever casts a rite can learn it before needing its result; the one it is done to need not know it. Witch types (witch, siphoner, heretic, tribrid) know Immortality, Cloaking, Linking, the Cure, the Valet Pike, Ward of Return, Original's Blood, Hybrid's Blood, Cleansing Blood, Silver Moon, Lineage: Awaken and Reveal, both Wards and the spirit rites by kind; the Rite of the Moon is known to Originals and every hybrid kind; the Finn-only line and Ultimate rites also drop as an old page; the curses' page drops with Enchanted Curses too; without the bosses part Finn's Notes drop as a page. |
| **R611** | A heretic keeps the siphoner's rites (it has the siphoner kind as well as the vampire kind). |
| **R394** | Only the Ripper is told: the Rite of Revelation tells its subject, a hunter's sense tells the Ripper it picks up. Nobody else is told, and it is not one of the listed genes. |
| **R395** | `ripper_enabled` and the two chances are settings; with them, the part or a mod off the gene is dormant, not lost. |
| **R396** | A cure or leaving the vampires puts it to sleep and keeps the gene; the next turning needs a new first human feed. |

## Original hybrids

| Id | Rule |
|---|---|
| **R50** | They follow the Original rules (R31 to R34) and the hybrid rules (R42, R42v). Werewolf faction. |

## Witches, siphoners, heretics

| Id | Rule |
|---|---|
| **R60** | Rite of Ancestral Calling: 75% witch, 25% siphoner. Only for players with no faction or the werewolf faction. |
| **R61** | Witch: altar range x1.5 and rite cost x0.75. Joining the vampires removes their magic. |
| **R62** | Siphoner: drains up to 1,000 power from blocks, mobs and players. Joining the vampires makes them a heretic. A siphoner can't start the hybrid transition. |
| **R63** | Heretic: vampire faction, keeps siphoning. |
| **R64** | A witch-werewolf who completes the hybrid transition becomes a tribrid. |
| **R65** | Siphoned power resets on death. |

## Tribrids

| Id | Rule |
|---|---|
| **R70** | Hybrid traits plus the witch bonuses. |
| **R71** | Cleansing Blood turns them into a witch-werewolf. The Cure turns them human. |

## Hunters of the Five

| Id | Rule |
|---|---|
| **R80** | Rite of the Five: 10,000 power, only for human-like Vampirism hunters, while fewer than 5 marked hunters exist (config). |
| **R81** | **Prey** = vampires, werewolves, hybrids, Originals, heretics, tribrids. **Witches and siphoners are not prey.** The mark grows per prey kill (+1% attack, +0.5% speed, capped at +20% and +10%). From 5 kills nearby prey glows, visible only to that hunter. Marked hunters are immune to compulsion. |
| **R82** | A marked hunter killed by **prey** loses the mark. A random online eligible hunter becomes a potential, whose first prey kill makes them one of the Five. |
| **R83** | **Hunter's curse:** any prey killer of a marked hunter hallucinates until a potential activates. Humans and witches are exempt. It doesn't stack. |
| **R84** | Instinct: after 3 in-game days without a prey kill, Weakness until the next one. |

## Werewolves

| Id | Rule |
|---|---|
| **R90** | **Born:** half the full-moon forced-shift chance. (The old "four-legged form 5 levels sooner" is **not possible**, see [Known limits](Known-Limits).) **Bitten:** counts double for the pack bonus. |
| **R91** | **Ranks.** Omega: no pack, -10% attack and speed. Beta: in a pack. Alpha: red eyes, +20% attack, +4 max health, the Roar. **True Alpha:** no per-world limit, very hard to earn (max Werewolves level, 30 in-game days as a Beta, 300 defender kills, never killed an innocent, never stole a spark); Alpha perks +10%. Betas and Omegas have gold eyes; an innocent kill turns them blue for good. |
| **R92** | Only Alphas turn humans, with a 10% chance the bite kills instead. Wild werewolf mobs make Omegas. A human turned by an Alpha joins that Alpha's pack and sireline. |
| **R93** | **The spark:** stolen by killing an Alpha from outside the pack (the killer keeps their own and gains every spark the victim had: the stacked sparks); a kill inside the pack changes nothing; inherited by the strongest second Alpha, else the strongest Beta, when the Alpha leaves or is cured; given up to heal someone; earned (R91). |
| **R94** | **Pack:** 3 or more Betas near their online Alpha give +5% attack per Beta (up to +25%) and Regeneration to the Betas. **Roar:** buffs the pack and forces other werewolves out of wolf form. **Emissary:** a witch whose rites cost 10% less near the pack. **Anchor:** an item or a nearby player halves the forced full-moon shift. |
| **R240 to R249** | **Groups** (see [Groups](Groups)): a group's type follows its leader (pack, clan, coven, brotherhood); a leader who changes kind switches the type and loses nobody; the founding gate by kind; invite, leave, kick, alliances across types; the heir by type when a leader stays away 7 days; one command tree (`/supernaturalbloodlines group`, `/supernaturalbloodlines clan`, `/supernaturalbloodlines coven`, `/supernaturalbloodlines brotherhood`). |
| **R95** | **Weaknesses.** Wolfsbane strains: common (Weakness and Nausea), yellow (damage over time), northern blue (lethal in 6,000 ticks unless cured with the ash of the same strain), wolf lichen (no healing and no transforming for 1,200 ticks). Silver. **Mountain ash** lines block vampires, werewolves, hybrids, Originals, heretics and tribrids; witches pass. Lunar eclipse: 3% of full moons, no powers until dawn. Electricity: lightning or a Taser stops forms and healing for 30 s. |
| **R96** | **Moon control** (`moon_bound_werewolves`, default on). Without control a werewolf transforms **only** when the full moon forces it. Control comes from a bound **Moon Ring** (half forms at will, full forms from Werewolves level 8), **hybrids, Original hybrids and tribrids** once unbound, **Alphas and True Alphas**, and **born werewolves with an anchor** (half only), and **the werewolf members of a pack whose current leader is a hybrid, Original hybrid or tribrid** (`hybrid_pack_moon_control`, default on; live: it ends on leaving, a kick or a change of leader). The Moon Ring and the exemptions also stop the forced full-moon shift. |

## Tensura links

| Id | Rule |
|---|---|
| **R100** | **The race is kept and species are a layer on it:** Tensura skills, attributes and a magicule or aura bonus; Tensura treats vampire types as undead (holy and light damage x3, holy exposure and the rest); +25% EP gain (`evolution_progress_multiplier`, 1.25 by default; it speeds up EP gain only and does not touch the evolution progress or its requirements); and **one apex evolution** pickable at saint tier or higher in Tensura's evolution screen. Apex races keep the human-like tag (and undead for vampire types). Losing the species doesn't remove a chosen apex race, but its species-only skills go dormant. **Note:** the code makes Tensura treat the layer as undead in general, not only for holy damage and sunlight, and a plain Vampirism vampire too. |
| **R101** | A sire becomes their sired's **Tensura permanent owner**. Siring **names the sired** in Tensura **automatically**, with the sired's own current name (never a new one), when Tensura is installed and the part is on: the name is the compatibility link. It costs the sire Tensura's magicules and gives the sired Tensura's naming rewards (EP and stats); it is a LOW naming, so a sired **player** never gets the evolution step. `playerNaming=false` does not block it, and the sired's own naming toggle is not needed. It waits for the sire to be online and able to pay (tried at the link and at each login of either). Siring needs no consent. |
| **R101b** | The **Rite of Severance** breaks the whole sire bond of a sired player: no Tensura owner link, no sire naming exception, they can hurt their sire (R43 ends), no `/supernaturalbloodlines bloodline call`, and the sire's compelled creatures no longer spare them. **The sire stays recorded** (the tree shows it) and **sireline death still applies** (blood, not bond). A new sire replaces the old one and ends the severance. Performer: a witch, siphoner, heretic or tribrid at an altar, with the sired in the circle. Cost: **the night of a full moon**, 6000 power, **Sire's Blood** of the sired's own sire (taken with a silver blade and a glass bottle) and a **Spirit of Otherwhere**. Siring itself needs no consent. See [Rite of Severance](Rite-Of-Severance). |
| **R102** | Werewolf ranks grant Tensura skills, and the race is kept. |
| **R103** | Hunters and werewolves can't be undead or daemon races. **Exception:** an apex race of this mod, for vampire-type species only (Original, Original hybrid, hybrid, heretic, tribrid). |

## Original bloodlines (R120 to R127)

| Id | Rule |
|---|---|
| **R120** | Every vampire belongs to the **line of one Original**, stored server-wide: a player Original's own UUID, or one of six fixed NPC roots (Mikael, Finn, Elijah, Kol, Rebekah, Klaus). An Original is the root of their own line and never a member of it. A player made Original is the root of their own line even if an Original sired them; the branch below them moves with them. |
| **R121** | A child of an Original joins that Original's line; a child of a member joins the member's root; a child of a sire with no line has none. A player turned by an NPC inherits the NPC's line. Vampirism vampire creatures get a weighted NPC root when they first appear (not the types in `#line_exempt`); an un-sired one keeps it on the creature alone, a sired one is a member of the line. A cured player leaves it. |
| **R122** | **Line death** (`original_line_death`, on by default): killing an Original or Original hybrid with white oak kills every vampire and player in their line (never a converted animal or villager). Only a melee white-oak blow by someone other than the Original counts: the Original's own white oak, or a death with no killer, does nothing. Offline players pay at login, once, if still in the line and still supernatural. Someone freed by a rite survives. |
| **R123** | A player sees the Original of their line as **?** until they discover it (`original_visibility`: `discovered` or `always`). The Rite of Revelation (which also reveals genes) discovers it; discovery is per player. Player ancestors are visible, NPC ancestors and an NPC sire are **?**. |
| **R165** | Being hunted by Klaus (a doppelgänger player, `klaus_hunts_players`) discovers the doppelgänger gene for the target, and the message says why. The howl is heard by the target alone. |
| **R166** | (Replaced by R530.) Mountain ash holds every boss; before, only a line laid by a pack Emissary held Klaus, Mikael and the others. |
| **R167** | Elijah's deal: one per player ever; an oath that holds through its last day; broken by a blow to Elijah or to any NPC Original but Mikael while it binds; then he is hostile for good and makes no more deals. The offer lists every NPC Original but Elijah, the same for everybody, so it never gives away which line the player is in. A tamed animal or a minion strikes for its owner, unless the Original was already after that owner (then it is defending them); any other mob's blow never breaks it. |
| **R168** | The Elixir saves from any death but a line death, `/kill`, the white oak end of an Original, a death that is part of turning into something (vampire blood still running, Original blood, an unstable hybrid transition) and the void, once; the Resurrection Ring goes first. |
| **R169** | Rebekah answers a Cure made at the rite (not a given one) after `rebekah_delay_seconds`, only while she is unseen or lost, and hunts whoever cast it. |
| **R170** | Elijah comes once a day to a player who knows an Original or holds an NPC Original's blood; he fights only after a broken oath or when hit. |
| **R172** | The Rite of Cloaking hides its performer from the Vampire Compass and from a hunter's sense for `kol_cloak_minutes`; a new cloak never shortens a running one. |
| **R173** | Kol comes by night, once a night, to a Hunter of the Five with at least `kol_min_mark` kills on the ground in the overworld; fast, with a leap; he withdraws after a minute with nobody to hunt. |
| **R174** | Kol's Grimoire pays `kol_grimoire_sp` skill points once per copy; the Cloaking rite needs a witch type and a read grimoire and gives it back. |
| **R175** | Finn comes under a lunar eclipse, one roll a night, to a witch type or a vampire; a finished ritual puts his next visit a week away. |
| **R176** | Finn's ritual hurts nobody. Hurt him for a fifth of his health or pull him 24 blocks from the ring and he fights instead. |
| **R177** | The Linking Spell is a witch-type rite: exactly two living creatures inside the chalk (5.5 blocks, feet within 2), never an NPC Original or a boss or one already linked; a player (a player Original too) only if they sneak in the circle with a lead in the main hand and PvP is on. Damage is shared in the performer's name. Every refusal is the same message at the same cost, so it never names an Original. Damage is shared once, never in a loop; it ends with a death, a dimension change or its time; linked players are told at both ends. |
| **R178** | Deucalion comes on a full moon night, once per world, for a player Alpha who stacks at least `deucalion_min_sparks` (3; a True Alpha counts as holding the full stack), with `deucalion_pack_alphas` Alphas of his own; he drops to fours below three quarters of his health or with his target within 8 blocks at night, and never changes back; his glasses go with the shift. He may come again only with `deucalion_respawn` on. |
| **R179** | The player who does the most damage to Deucalion (a tie goes to the last blow; a pet's damage is its owner's) takes `deucalion_sparks` (4) by the rules of a stolen spark: a True Alpha takes nothing (but learns the Roar), an open protected path to True Alpha destroys them, the stack never goes above `max_stacked_sparks`, and somebody who is no werewolf gets nothing. The game tells whoever is paid nothing why. His pack gives no weak spark and no drops. A mob's kill pays nothing. |
| **R180** | The Demon Wolf Roar (S-WOL-11, learned from Deucalion): on the Alpha Roar (from its slot, its key or /supernaturalbloodlines pack roar), with a cooldown of its own (2 minutes), the other **player** Alphas within 32 blocks who are not in your pack are forced to shift, except where PvP is off, in spectator mode or on your own team. A Beta is not. |
| **R181** | Peter Hale waits in a burned Hale house (a one-piece jigsaw, `structure/hale_house.nbt`, in forests and taigas, spacing 40, `peter_house_enabled` and `peter_house_chance` read for each house). **Many houses, one Peter**: he is made when a player in the overworld stands within 24 blocks of a piece of any house and the index says he has not been seen (or was lost); every other house stays empty. He is a burned man until he has met a full moon, then a whole one; at half health, or on a full moon night with `peter_feral_full_moon` on, he shifts into the Alpha (a quadruped, 1.4 by 1.7) for good. As the wolf on a full moon night he is **feral**: he takes anything alive within 24 blocks that is not a boss or a player who cannot be hurt, through walls too. He pounces at a target 3 to 4.3 blocks away, **only while he can see it** (never through a wall or a floor), standing still while the animation plays and ending where its root bone does; the pounce lands only on a target he still sees. The player who calls him is told once, on the action bar and in chat, that the house is not empty (never his name). `/locate structure supernaturalbloodlines:hale_house` finds a house; its chest holds a book about the fire. Needs Werewolves. |
| **R182** | Peter's death pays once (`boss_reward_on`): the Memory Claws lie where he fell for anybody (never burn, never despawn), and his one Alpha spark goes through `SparkHandler.grantFromBoss` to **the player who did the most damage to him** (a tie to the last blow, a pet's damage its owner's, a mob's or the environment's nobody's), by the rules of a stolen spark: a True Alpha takes none, an open protected path destroys it, the stack never passes `max_stacked_sparks`, and a player who is no werewolf is told so. A mob's hit never counts as a white oak kill, and he is no Original, so no line is ever touched. `peter_respawn` (off) lets him be found again `peter_respawn_days` after he died. The reward is paid at the last priority of the death event, so anything that cancels the death (a totem, the Elixir) leaves him alive and unpaid. |
| **R184** | The Beast of Gévaudan's encounter: the Host, the Beast, the Spirit, the escape. The Beast collapses at a quarter of its health or inside a closed ring of mountain ash; the Spirit has `beast_spirit_seconds`; an escape returns it once at half health, a second one is for good; a Host is made twice in a world at most. |
| **R185** | The Host is invulnerable but to the void and `/kill`, cannot be leashed, ridden, pushed or sent to another dimension, and his death fails the night; only a direct blow of the Valet Pike hurts the Spirit (not a snowball or arrow thrown while holding it), and a death of it without a pike blow is an escape. A Host or Beast the index has lost fails the night; a Spirit nobody can find is taken as escaped 200 ticks after its time. The Spirit runs slower than a sprinting player and stops for a second every four. |
| **R186** | The Roar: after a 40-tick rear-up everyone in range is shaken (Weakness II and Darkness) except Alphas, True Alphas, creative and spectating players and the bosses; a hostile mob of no pack runs. |
| **R187** | The Beast heals 2 a second unless wolfsbane is on it, takes 0.6 of what shots do and a heart at most from a wolfsbane pulse, is stunned for a second at most by a Hearing Device, and cannot be taken below 1 health by blows. |
| **R188** | The Valet Pike is made by a witch type on a full moon night (by day everything is given back) from the bottled blood of an NPC Original, a Hunter of the Five, an Original, a hybrid, a tribrid, an Alpha, or an advanced vampire or werewolf (rung 4 up); a plain player's is not enough. Every refusal is the same message at the same cost. It is never dropped. |
| **R189** | A blow of the Valet Pike on the Spirit ends the Beast for good; nothing else touches the Spirit. |
| **R190** | The Rite of the Frequency (a werewolf, in the overworld, a full moon night, the pike given back, a Hearing Device and an echo shard) brings the Host near the caster once, or makes the waiting Host change now; it needs Werewolves and the Beast switched on. |
| **R191** | The Mantle of the Beast: for a shifted werewolf type who wears it, every two minutes it weakens and slows the enemies within 6 blocks for 20 seconds; for anyone else it does nothing. It goes once to the player who did the most damage to the Beast over the whole encounter: to them if they are here, kept for them in the world and handed over at login if not (never to the striker), and the striker and everyone near are told who got it. The wrap that finds no enemy is not spent and says nothing; it spares the wearer's pack and teammates, and players where PvP is off. No spark, no pike. |
| **R183** | The Memory Claws: right-click another **player** to be given a **snapshot** of their sire and genes as they know them at that moment. It is written into the user's own record (never the pack's) and shown on that player's Profile page; the target's later discoveries never reach it, and a second use takes a new snapshot. What it shows is what the discovery rules already show: the sire as the Bloodline page shows it (never an NPC Original or a creature) and the genes **that player has discovered themselves**; nothing is discovered by it and no line is named. The target must **agree on purpose**: sneak, with a lead in the main hand, **looking at the user** (the look within about 25 degrees of their eyes, with a clear line), where PvP is on, and the user must be allowed to hurt them (no teams). Where PvP is off the claws say so. The target is told on the action bar and in chat. Consent is asked before anything hidden is read, every refusal says the same words and costs nothing, a non-player is refused with its own line, and it never works on the user. 12 uses; a 30-second cooldown that the item keeps itself (the wait says the seconds left, whoever the target is). |
| **R171** | The True Cure is the same change as The Cure; an Original drinks it with no rite and their line is untouched. |
| **R124** | When an Original lies open to white oak (desiccated, in the dying state or downed), every online member of the line is warned once per opening. A member who has not discovered the Original is never told the name. |
| **R125** | **Rite of the Broken Line** (witch-type, lunar eclipse): frees only the target, who becomes the head of their own line (not an Original) and keeps their sire bond; the people they sired stay in the line. Wrong blood, a wrong Original and an open ring all give the same plain refusal, "The rite fails." |
| **R126** | **Rite of the Imprisoned Original** (harder, lunar eclipse): the Original must be brought down (downed, in the dying state or desiccated) and stay inside a closed mountain ash circle for the whole rite; it frees the target's whole branch, never the Original's whole line. |
| **R127** | `line_rites_enabled` switches both rites. A freed player's record says which rite freed them. |

## Plan 18: Augustines, blood and the Cursed Dagger (R200 to R205)

R192 to R199 are not used. The full text of each is in `docs/superpowers/specs/SPECIES-RULES.md`.

| Id | Rule |
|---|---|
| **R200** | **Augustines** are plain vampires who took Wes's serum (`Species.AUGUSTINE`). Refused: not a vampire, already a species or a witch layer, a Ghoul, in a transition. Cleansing Blood, the cure and leaving the faction make one human again. An Augustine cannot awaken as a hybrid, is prey (R81), and on the Tensura side is treated as a plain vampire. |
| **R201** | **Rite of Augustine:** four garlic, a holy water, a human heart and a golden apple, medium circle, 16,000 power. Acts on the vampire on the centre (the caster if nobody stands there); a refusal gives the ingredients back. Known to vampires. |
| **R202** | **Wes's syringe** (glass bottle, iron ingot, vampire blood bottle, garlic): sneak and use it in the air, or on another player who sneaks. Whatever the reason a use does nothing, the player sees the same one line and keeps the syringe. |
| **R203** | **An Augustine in play:** +10% attack and +2 health (an Original has +20% and +4), 3 times the blood from a vampire and a third from anyone else, Garlic Ward (no garlic effect) and Blessed Skin (half holy-water damage); both skills are dormant for anyone else. |
| **R204** | **Rip Heart** (skill S-VAM-8): tear the heart out of the creature you look at when it has `rip_heart_health` (10) or less. Final, and it reaches a downed or snapped target. **An Original, an Original hybrid, an NPC Original and a boss are never killed**, and the user gets the same line and cooldown whatever the target is. |
| **R205** | **Rite of the Cursed Dagger:** a White Oak Ash Dagger, 2 white oak ash and an echo shard, medium circle, 20,000 power, make a **Cursed White Oak Ash Dagger** (R33). The rite acts on nobody, so no one on the centre is touched, told or asked. Sealed in the book until you are a witch, a siphoner or a tribrid. Artifacts and species parts. |

## Apex races (R100)

| Species | Apex race |
|---|---|
| Original | Primordial Vampire |
| Original hybrid | Primordial Hybrid |
| Hybrid | Moonblood Hybrid |
| Witch | Ancestral Witch |
| Siphoner, heretic | Void Siphon |
| Tribrid | Tribrid Ascendant |
| Hunter of the Five | Eternal Hunter |

Details are on [Tensura integration](Tensura-Integration#apex-evolutions).

## Covens (R250 to R268)
| Rule | In short |
|---|---|
| **R250** | The Regent appoints Elders (a vote when there are some); a candidate has 3 days in the coven; one seat per four members. |
| **R251** | A shunned witch cannot join any coven for 7 days. |
| **R252** | A member at a gold chalk opens a circle; the others accept a call. Thirteen at most, one circle each. |
| **R253** | A started rite is split among the circle: 70% of the altar's bill and the rite's EP. Nothing is charged before it starts. |
| **R254** | A bigger circle gives a rite more potency, each member less than the one before. |
| **R255** | Tiers at 3, 7 and 13 linked members; grand rites name their tier. |
| **R256** | The anchor's death during the rite hurts the linked members (60% of max health, never below 1 HP) and stops the rite. |
| **R257** | The channel meter: 3000 power for a witch type, half for others; over it is a nosebleed, then pain, then you cannot link. |
| **R258** | Consent is yours alone and the hub shows each member only their own meter, consent and ballot. |
| **R259** | Votes: Regent and Elders, a strict majority once all voted or 24 hours passed; fewer than three electors: the Regent decides. |
| **R260** | A shunning vote removes a member for 7 days. |
| **R261** | An Elder can call for a new Regent naming an Elder; one call per 7 days, counted from the end of the vote. |
| **R262** | A circle of three forges a Moon Ring for a werewolf of a pack, for half the silver. |
| **R263** | A circle of three forges a Sun Ring at half power. |
| **R264** | Fete des Benedictions: Luck I and Regeneration I near the chalk. |
| **R265** | Night Watch: monsters outlined and slowed until dawn. |
| **R266** | Great Harvest: crops grow, levels split, no creature harmed. |
| **R267** | Mastery's Ultimate needs a circle of seven (waived when circles are off). |
| **R268** | A coven casts the same grand rite once per 12 hours. |

## Clans (R270 to R281)

| Rule | What it says |
|---|---|
| **R270** | A new clan member is a Night Walker; the head promotes or demotes; the clock promotes after 14 days unless the head demoted them. |
| **R271** | The Charter: forged by the head of a clan of three, one live Charter per clan; the server row is the truth, other stacks are dust. |
| **R272** | A Day Walker with 7 days challenges; the head cannot refuse; one contest per clan per 7 days. |
| **R273** | The coven Sun Ring is for a Day Walker or the head of a clan by default; the rank is read when it is forged. |
| **R274** | A feed shares a little blood with clanmates nearby; never from bottles, blocks or between clanmates. |
| **R275** | +3% attack per clanmate of your sireline within 32 blocks, up to 15%. |
| **R276** | Exile bars a member from that clan for 7 days; a kick has no bar. |
| **R277** | At the first midnight after the minimum, the online Day Walker or head holding the Charter leads. |
| **R278** | A lost Charter can be reforged after 24 hours. |
| **R279** | A dropped Charter cannot be picked up by outsiders, hurt or despawned. |
| **R280** | A type switch or an off switch makes it all dormant; nothing is deleted. |
| **R281** | Nothing about other clans, species or a sireline root reaches the hub. |

## Brotherhood (R290–R299)

See [Groups](Groups#brotherhood) for fit and leadership, and [Hunters of the Five](Hunters-Of-The-Five#in-a-brotherhood) for the Code and curse. The Map only changes the display.

## Multi-type groups (R331-R339)
See [Groups](Groups#several-types-at-once-plan-20e).

| Rule | In short |
|---|---|
| **R331** | A leader's kinds give a set of types; the main type is the single-type answer and is always in it. |
| **R332** | Who may join: a pack everyone, a clan vampire-like, a coven witch-like, a brotherhood humans and hunters; judged at accept with the generic refusal. |
| **R333** | A perk needs the group to have the type and the member to fit it. |
| **R334** | A member who fits no type is released after the grace: quietly, no ban, never the leader, never from a pack. |
| **R335** | Every type's succession works; the first route to move the lead wins, the others end with no winner. |
| **R336** | Coven NPCs: witch-like Tensura subordinates join a coven and stand in its circle; they never pay. |
| **R337** | The group tab's icon cycles through the types; Reduce motion shows the main type; the tooltip lists them. |
| **R338** | A lost type goes dormant and returns; each type has its own term; old builds read the main type. |
| **R339** | The set reaches members only; a refusal and an invite say nothing about kinds. |
| **R517** | Hidden pieces: hide a tail, ears or marks while in a human-like form (the true form shows everything); cosmetic only, saved and seen by everyone. |
| **R518** | The Appearance Studio: a rotatable live preview, a tab per form you own (Human, True, each Werewolves form, Mimicry tiles, Vampire), Vampirism and Werewolves options kept by those mods. |
| **R519** | Three saved looks you apply in one click (what is missing is skipped); a live preview of each race beside Tensura's race picker. |
| **R524** | A hybrid uses seven Vampirism vampire actions (regeneration, rage, invisibility, hissing, freeze, dark blood projectile, teleport) from the wheel and slots; the others are left out with a reason. |
| **R525** | The skill map: one canvas with a region per kind (Vampire, Hunter, Werewolf, Supernatural at the centre); pan, zoom, search; owned paths light up. |
| **R526** | Every node shows which kind of point buys it; the header shows your credits; Unlock goes through Vampirism's, Werewolves' or our own rules, never around them. |
| **R527** | Vampirism's skill screen, the hub's Skills tab and the badge open the skill map; the hybrid chooser is gone. |
| **R528** | Greyed previews of the regions you are not in can be switched off by the server (`skill_map_previews`). |
| **R529** | The map shows nothing about other players and nothing about hidden genes. |
| **R530** | Mountain ash (a line or a closed ring) holds Mikael, Klaus, Elijah, Rebekah, Kol, Finn, Deucalion, Peter Hale and the Beast (with `beast_respects_ash`); the Host and the Spirit pass. |
| **R531** | Wolf bosses and vampire bosses fight each other; Klaus fights wolves and lesser vampires, not the Originals; the Originals do not fight each other. A boss is never taken below half its health by another side's creature. Switch: `boss_faction_fights`. |
| **R532** | The skill map is one constellation drawn the same everywhere: real skill icons, straight links, your portrait in the middle, inside the hub's Skills page (with its Skill map, Slots and Mastery tabs in every theme) or full screen. |
| **R560** | Server setting `show_accurate_skills` (off by default) locks the Vampirism and Werewolves skills and actions the shows do not have (list: `data/supernaturalbloodlines/show_accurate/locks.json`): 30 skill ids and 14 action ids; garlic, Stun Bite, Frightening and fledgling are not locked. |
| **R561** | A locked skill shows a lock badge and "Locked: Show accurate skills" on the map and cannot be bought (also not from Vampirism's own screen); a locked action is off the wheel and slots, cannot be toggled and cannot be started with Vampirism's own key. A hybrid's vampire side obeys the same locks. |
| **R562** | A locked skill does not block the skills after it: a node whose missing parents are all locked can be bought; a missing parent that is not locked still blocks. |
| **R563** | A locked skill you already own is switched off and its points come back; it is given back free when the setting is turned off, also after a relog or restart. A running locked action ends. |
| **R564** | The bat action is locked but Infect is not (the fledgling skill stays unlocked and only its bat action is on the list). |
| **R549** | Mountain ash holds the Hybrid mob (a closed ring or a line), from inside and outside, like a hybrid player. |
| **R550** | The Hybrid mob wears one of 17 skins from the Werewolves human werewolves (2) and the Vampirism vampires (15), read from those mods and not copied, saved with it; a werewolf that rose as a Hybrid prefers a werewolf human skin. Gold glowing eyes mark every one. |
| **R551** | A creature the mountain ash holds (vampires, werewolves, hybrids, Originals, heretics, tribrids) cannot pick up loose ash. Ash that ends up in its hands or inventory drops out at once and burns it for one heart (at most every two seconds). Witches and humans touch ash freely. |
| **R552** | The Jar of Mountain Ash (a glass bottle plus a dust): 16 uses, anyone can carry it. A carrier the ash holds is weakened (Weakness I) with it anywhere, slowed (Slowness I) in hand, and cannot pour it. Humans and witches pour a line from it, one use per ash block; the last use leaves a glass bottle; a dust refills it. |
| **R553** | Loose vervain in a hand burns a vampire kind (1 damage a second plus Weakness); loose wolfsbane (any strain) in a hand does the same to a werewolf kind. In a pocket: nothing. The sealed pouches (storage only) weaken their kind when carried or held, with no damage. |
| **R554** | Garlic in a hand gives a vampire kind Vampirism's garlic effect; an Augustine with Garlic Ward is immune. Silver and white oak held do nothing. |
| **R555** | The switch `touch_weaknesses` (Admin, default on) turns all of R551 to R554 off. |
| **R620** | No boss of another mod (`#c:bosses` and their own tags) can be mimicked or copied from; the Tensura Ifrit stays a form through `mimic_allowed`. |
| **R621** | Every pack member and Hybrid mob is persistent, so LetMeDespawn does not take them. |
| **R622** | A chosen death (Give up, Rip Heart) is final against every saver, a totem mod's included (Charm of Undying, Void Totem). |
| **R623** | The touch weaknesses and the Charter scan also read Curios and Accessories slots (and Accessorify's). |
| **R624** | A Waystones warp is refused in a boss fight, mid-rite and across a closed ash ring; creative and spectator are never refused. |
| **R660** | Backpacks do not hide what weighs on a creature: what is inside a backpack an ash-bound player carries (worn in the chest, Curios or Accessories slot, in the pack, in a hand, or in another backpack) counts: a jar or pouch weakens, loose ash is dropped and burns. A placed backpack is storage. |
| **R661** | A backpack's pickup upgrade and magnet upgrade do not take loose Mountain Ash for an ash-bound player (everything else still, and a placed backpack keeps its magnet). |
| **R662** | A backpack's feeding upgrade does not feed a desiccated or downed player, and feeds a hybrid type only raw meat (it fills blood, R545). |
| **R663** | A backpack does not count for what helps only when held or worn (rings, anchors, vervain, the Cure). |
| **R590** | An operator's `edit <targets> restart` puts players through Tensura's race picker and Great Sage's opening again (Tensura's own new-player reset), takes the faction and level, puts our species back to human and the ladder at the start. |
| **R591** | What a restart takes is sealed, not lost: Tensura skills (with mastery), Vampirism and Werewolves skills, hub skills, known rites and the mastery choice are kept in the player's record and cannot be used. |
| **R592** | A sealed power comes back one by one, as it is normally earned: a race skill with a race that grants it, a Tensura skill when maximum magicule is above its cost (or maximum EP is back), a faction skill at the recorded level (free), a hub skill at its rung, a rite when its kind is the player's again. |
| **R593** | The check runs a tick after a race, faction, level or state change and every 100 ticks; never every tick. |
| **R594** | An offline player's restart waits in the world's saved data and runs once at their next login; `everyone` queues all who are away. |
| **R595** | `restart status` lists what is sealed and what each power waits for; `restart unseal [id\|all]` is the operator's override; every restart prints a summary per player. |
| **R596** | The skill map draws a sealed faction skill locked, "Sealed: earn it again", and does not let it be bought. |
| **R600** | A hybrid, Original hybrid or tribrid can use Vampirism's vampire task masters (the vampire village NPCs): take, accept, abort and complete their tasks, next to the Werewolves tasks. A plain werewolf still cannot; a vampire is as before. |
| **R601** | Each different vampire task a hybrid type completes pays 1 extra vampire skill point (a repeat of the same task gives its items only); the points go into the hybrid's vampire pool next to the points copied from its Werewolves level. Items are given as always. |
| **R602** | A hybrid is not offered the vampire tasks that need vampire-only state: infecting creatures and the village capture tasks. Level and lord tasks stay locked (a hybrid's vampire level is 0). |
| **R603** | Two small Vampirism hooks make it work (the task button packet and the task filter); both apply only with Vampirism installed and the supernatural part on. |
| **R604** | A plain werewolf, vampire, hunter, heretic or human is unchanged; a player who stops being a hybrid type is refused again and has no vampire points. |
| **R605** | Not done: the board in the vampire colour; none of the hub's task rows, the profile line or the altar click has been seen in a client. |
| **R606** | A hybrid type has a vampire side level 0-14 that Vampirism never sees: altar rituals plus half the different vampire tasks done. It shows next to the level on the player's own profile. |
| **R607** | A hybrid clicking Vampirism's Altar of Inspiration (empty hand) does one ritual for the side level: it takes 4000 mB of blood for the first two, 7000 for the third and 10000 after, and never joins the vampires. |
| **R608** | The four vampire minion tasks open for a hybrid by side level 8, 10, 12 and 14; the lord tasks stay locked. |
| **R609** | The hub's Quests page lists the real Vampirism and Werewolves tasks (taken with progress, offered at a master, done), read-only, under the Vampire and Werewolf tabs. |
| **R612** | Each werewolf level step on the hybrid ladders is also done by the same vampire side level or by 1, 2, 4, 6 or 7 vampire tasks completed. |
| **R613** | A hybrid's human-form Bite runs Keen Fangs and Predator's Thirst. |
| **R570** | With Tensura (and its addons) the start pool offers only the first stage of each line: the Ogre, Zombie, Dragonoid, Ascension Angel, Fledgling Bloodfiend, Whisper Djinn, Attuned Wyrm, Arachnid and Forgotten are no longer start races (44 -> 35). |
| **R571** | A merged race is the kept race: setting one (menu, command, evolution) gives its kept stage. A removed start picked in the menu gives the first stage of its line. |
| **R572** | Evolution lists show the kept stages, not the merged ones, and the nine broken Mysticism awakenings, the Tengu, the hobgoblin saint, the Mystic Fox and the fallen angels are in their right lines. |
| **R573** | Twelve groups of duplicate races are merged (Dragonoid, wyrms, arachnids, Bloodfiends, Kumodesu ogres, wolf fangs, insect savants, angels, fallen angels, djinn, kitsune, soul beast); Restricted Human, the wisps and the True Dragonoid are not. A group needs all its mods. |
| **R574** | The kept stage gains the skills and resistances of the stages merged into it; they are taken back only when the race is changed without evolving, or when the switch is off. Wyverns get fire or cold resistance. |
| **R575** | Server setting `race_merge` (default on) turns all of it off live. |
| **R576** | A merged race looks like the kept race; the race preview lists the same pool as the menu. |
| **R577** | At login a player on a merged race is moved to the kept stage with a chat line; EP, magicule, aura and skills are kept. |
| **R578** | With Tensura alone only the Ogre leaves the start pool; nothing else changes. |
| **R579** | Open: the wisps are a separate line, the client's pool follows its own switch, awakening targets are redirected but still listed. |
| **R580** | Mysticism's Forgotten line is the Phantom line: Forgotten, Remnant, Whole, Ascended and Divine Excelsius become Phantom, Field Officer, General, Staff Officer and Mystic Angel (and gain Relapse, spiritual attack resistance and the spirit body). Empty, Revenant and Divine Inferius stay as a second path: the Field Officer offers the General and the Empty (EP 200,000). Players on the merged stages are moved at login with EP and skills kept. |


## Hidden state and other mods (R640 to R645)

| Rule | In short |
|---|---|
| **R640** | The Rite of Cloaking's end time is synced to the clients that track the player, so a minimap radar can leave them out. |
| **R641** | Xaero's Minimap and World Map radar leaves out a player drawn as a creature, invisible (vampire invisibility, a potion) or cloaked; your own marker stays. |
| **R642** | Jade (and Jade Addons and any add-on) shows no tooltip for a player drawn as a creature or invisible. |
| **R643** | Ping Wheel: a ping by such a player is anonymous (no name, no head); a ping that follows an invisible player is removed. |
| **R644** | Chat Heads, SkinRestorer and Essential show the real skin and name (known leak, no hook; our looks never change a skin or name). |
| **R645** | One pure answer (`SeenAs`) decides who is seen as what; the adapters ask it and nothing else. Optional, no config. |

## Maps and Jade, the rest (R860 to R862)

| Rule | In short |
|---|---|
| **R860** | Xaero's Minimap and World Map tracked-player list (the party or team members a server syncs, drawn as a head) leaves out a player drawn as a creature, invisible or cloaked, with or without the Minimap; your own entry stays; one the client has no entity for stays. |
| **R861** | Ping to Map: the temporary waypoint of a ping by such a player is renamed "Ping" instead of carrying their name. |
| **R862** | Jade: no new provider; nothing about a Mountain Ash line's placer, a rite chalk or a Phoenix mark is ever read by Jade code (a scan test holds it). XaeroPlus, Waystones Compatibility, Compass to Map, Jade Addons and Mekanism Jade Upgrade have no leak. |

## Bite and Drain (R870 to R872)

| Rule | In short |
|---|---|
| **R870** | With Tensura and Vampirism, a vampire-like player who already has Tensura's Drain skill (it is not given): a bite that works (Vampirism's own key, the Bite key, a hybrid's feed) presses Drain on that target, and using Drain on a target also bites it (Vampirism's feeding for a vampire, our feed for a hybrid), under every bite rule (venom, turning, Ripper, vervain, claims, desiccation, rate limit, the gene kill). Setting `bite_drain_link`, on by default. |
| **R871** | Once per feed and no loop: one 40-tick window per biter and victim; the first of the three (our bite, Vampirism's feeding, Drain) fires the others once. |
| **R872** | Balance: Drain's hit (6) and a hybrid's bite (2) both land, 8 in all; blood and thirst come from the bite only, once. |
| **R873** | Every player is rolled once for a hidden witch family (Bennett, Mikaelson, Parker, Labonair, Claire or none). Dormant until a witch, siphoner, heretic or tribrid; the owner sees it on the Genes page from the first login, nobody else ever does. |
| **R874** | Four rare traits (First-born, Ancient magic, Necromancer, Potent magic), rolled once, with small configurable chances. |
| **R875** | What a family does: Bennett refills mana faster, Mikaelson a bigger pool, Parker siphons more, Labonair and the others favour a school of spells, Claire refills best beside an altar. |
| **R876** | What a trait does: First-born +50% pool, Potent magic +15% spell power, Necromancer shrugs off our curses, Ancient magic gives Desiccation. |
| **R877** | On a night of power (full moon, eclipse, blood, blue or harvest moon) the eight big rites cost 25% less altar power and witch mana refills twice as fast. |
| **R878** | Link magic: two witches (the other sneaks to agree) pool mana for a minute and cast 10% harder; one refusal line for every cause. |
| **R879** | Phasmatos Tribum: a 5-block dome for 30 seconds that holds what mountain ash holds, bosses too. |
| **R880** | Pain infliction: a 3-second stun and three pulses; PvP and claims answer each. |
| **R881** | Ostende mihi maleficas: the caster alone sees witch kinds within 24 blocks; never a hidden one. |
| **R882** | Revelio lunaris tells the moon; Desiccation withers a vampire and needs the Ancient magic trait. |

## Infinity Stones keys and Great Sage in the slots (R900 to R903)

| Rule | In short |
|---|---|
| **R900** | Infinity's own wheel key (`key.infinity.wheel`) is hidden whenever our wheel works (the default choice with his wheel readable, and the choice INFINITY). Only the choice without his button, or a version of his classes we cannot read, gives it back. Pray (no stone) is on our key (INFINITY) or in the Infinity Stones section (default). His two possession keys are never hidden. |
| **R901** | The Fear Dimension panel (Infinity 1.1.x) has an entry in the Infinity Stones section, shown only while his `FearClient.available()` says the player can use it (a Mind stone secret tier), and it opens the same panel his key opens. Its key (`key.infinity.fear_panel`) is hidden only while that entry shows. |
| **R902** | Great Sage's Assess, Scan, Magic Sense, Thought Acceleration and menu can be put in the six action slots (saved with the loadout, run on the client, no packet). Assess and Magic Sense toggle, Scan is held, the others are one press. |
| **R903** | A Tensura skill that is the same power as a Great Sage action (Magic Sense, Universal Perception and All-seeing Eye for Magic Sense; Thought Acceleration) also runs the action when used from the wheel or a slot, and the wheel then lists the skill, not a second Great Sage entry. Nothing is ever granted. |
## Food and world of the other mods (R700 to R705)

| Rule | What |
|---|---|
| **R700** | A vampire can feed on the animals of the pack's creature mods (148 creatures with blood on Vampirism's scale); undead, constructs, elementals, plants, candy and slimes (204) have none, with or without Tensura. |
| **R701** | The werewolf prey list and the ash line's list of spirits also name the pack's wild animals, spirits and risen dead, each optional. |
| **R702** | A vampire burns only under a sky with a sun and a day cycle: dimensions with a sky but a fixed time (Twilight Forest, Tensura's three, Mysticism's realms and others) do not burn; the Aether and the Ad Astra planets do. One tag (`no_sun_damage`) feeds Vampirism's own sun damage and ours. |
| **R703** | Seasonal day length changes no night window or moon phase; the werewolf moon warning counts real ticks. The Chaos Moon is not a full moon. |
| **R704** | A hybrid's blood is still its hunger with the other food mods: food they add is wasted, hunger they cause spends blood, blood from a bottle, bite or raw meat wins. |
| **R705** | A raw meat of another mod (tagged `c:foods/raw_meat`) fills one blood like a vanilla raw meat. |

## Compat wave 3: the other mods of the pack (R720 to R729)

| Rule | In one line |
|---|---|
| **R720** | On an airship a rite circle or altar is measured through Sable, so purification, the altar bonus and the nearest-on-centre pick work; Sable already shades `canSeeSky`. |
| **R721** | With voice chat a snapped, dying, downed or Desiccated player is silent; creature forms speak. |
| **R722** | With Better Combat our daggers swing as daggers, the stakes stab, the Valet Pike is a spear. |
| **R723** | A pack duel is refused while a duelist stands in a claim that is not theirs (Open Parties and Claims 0.34.1 / Team Claims 1.7.0 names checked). |
| **R724** | Machines (fake players, Create saws) earn no credit and cannot hurt bosses or the Hybrid mob; the capture lists of Supplementaries, Industrial Foregoing and Cyclic list them. |
| **R725** | The moon ring and moonstone recipes take our silver tag, and every rite and the silver poppet that asks for Werewolves silver takes any silver ingot or nugget of that tag, whatever AlmostUnified prefers. |
| **R726** | No bounty can name a boss or NPC Original (nothing to add). |
| **R727** | A Resurrection Ring save leaves no grave; a final death reaches Gravestone. |
| **R728** | Every effect has a JEED description; the rite advancements are invisible to advancement viewers. |
| **R729** | The hub tab in Tensura's menu steps over other mods' widgets. |
| **R740** | One dying state per kind, never two: Vampirism's own screen for the vampire faction it catches (vampire, heretic, Augustine, Ghoul, Original), ours for the rest (Original the sun or lava, Original hybrid, hybrid, tribrid). |
| **R741** | A hybrid and a tribrid go down like an Original hybrid. Final for them: the void, a plain kill, `bypasses_invulnerability`, a heart-rip, line death. White oak is final only for an Original and an Original hybrid. |
| **R742** | Give up on Vampirism's screen is a chosen death: the Elixir, the Resurrection Ring and totems cannot take it back, and an Original who gives up dies instead of going down again. |
| **R743** | The `/kill` command is a first blow: it puts these kinds in the dying state and a second `/kill` finishes them. A plain `kill()`, the void and a heart-rip stay final. |
| **R820** | A Phoenix Sword blow that leaves a vampire-blooded creature alive marks it with an X: one heart less for good, kept in world data. |
| **R821** | The marker senses their marks (glow 48 blocks, 128 with the sword in hand, a line naming the nearest); Herb Paste hides your own mark for 10 minutes. |
| **R822** | A killing sword blow traps the soul: an NPC drops a Phoenix Soul, a player comes back haunted for 10 minutes. An Original is never trapped. |
| **R823** | Eight Lives: 7 deaths are undone (burn, full health, stronger each time); the 8th is real. A chosen death, `/kill`, the void and a line death are never saved. |
| **R824** | `MagicResist.resists(entity)`: a holder cuts offensive magic by 75% (damage tag `offensive_magic`). The witch spells call it. |
| **R825** | A witch who siphons or bites a holder takes Poison II; the last death hurts everyone the holder marked for 70% of their health, never lethal. |
| **R826** | Killing a player hunter gives the killer 20 minutes of hallucinations, no damage. |
| **R827** | The Rite of the Phoenix Sword: a hunter forges it; anyone wields it. |
| **R828** | The Rite of Eight Lives: a hunter of level 5 or more, once per player. |
| **R829** | Eight Lives acts before the Resurrection Ring and the Elixir; no clash with the dying screens. |
| **R830** | An Original or an Original hybrid bottles their own blood through the free skill Bottled Blood: more than half of the blood or thirst bar, no health, a 20-minute cooldown (`original_bottle_blood_cooldown_seconds`), no daily limit; without the skill they hear the vague line. Plain vampire kinds keep R211. |
| **R780** | A witch, siphoner, heretic or tribrid can learn thirteen spells (Incendia, Motus, Scutum, Ah Sha Lana, Phasmatos Somnus, Fluctus inpulsa, Bulla, Vados, Healing, Stone Cannon, Quagmire, Deep Mist, Lightning) as free skill-map nodes (0 SP) and cast them from the wheel and the slots. They need Enchanted (no spell, node, mana, orb or Admin row without it); Tensura and Vampirism are not needed. Setting `witch_spells`. |
| **R781** | Witches have a mana pool (100, +25 per mastery tier, 2 a second) shown as ten blue orbs above the food bar; it is saved, kept on death and sent on an optional channel. |
| **R782** | One pool pays a cast: a siphoner or heretic's siphon meter (5 power per mana), else Tensura's magicule (10 per mana times its cost multiplier) when installed, else witch mana. A refused cast costs nothing. |
| **R783** | A spell masters by casts: Intermediate 20, Advanced 60, Saint 150; each tier +25 % power, +15 % area, +15 % cost. A Saint casts silently and recovers a quarter faster; everyone else says the incantation aloud. |
| **R784** | With Tensura a witch type's magic cost is cut 10 to 25 %, chanting and magicule regeneration are 10 to 40 % faster and five elements are 5 to 20 % stronger, by her best spell's tier; taken away when she is no longer a witch type. |
| **R785** | A spell never touches a spectator, a creative player, the caster's pet or a player with PvP off, and claims and duels answer its magic blow. `SpellTargets.resists` (tag `spell_resistant` or a registered predicate) lets a creature shrug off offensive magic; mountain ash is not consulted. |
| **R786** | The numbers of the thirteen spells at Beginner (cost, recovery, damage, duration, area). Vados does no block damage unless `witch_vados_destroys_blocks` is on. |
| **R787** | Seven settings with Admin rows (shown only with Enchanted): `witch_spells`, `witch_mana_max`, `witch_mana_regen_per_second`, `witch_siphon_per_mana`, `witch_magicule_per_mana`, `witch_tensura_boost`, `witch_vados_destroys_blocks`. |
| **R788** | The spell icons and bar orbs are placeholders awaiting the owner's approval; particles and sounds are vanilla. |
