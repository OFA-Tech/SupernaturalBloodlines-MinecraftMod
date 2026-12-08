# Vampires and Originals

Needs Vampirism and Enchanted. (Parts: `species` and `vampirism_enchanted`; see [Parts and compatibility](Parts-And-Compatibility).) Only players whose Tensura race is human-like can take a bloodline; without Tensura, everyone can (R1).

## Plain vampires

You become a vampire through **Vampirism's normal infection** (sanguinare). Everything about the vampire faction, levels and blood is Vampirism's own. This mod adds:

- **With Tensura:** you keep your Tensura race; a human becomes `tensura:vampire`. See [Tensura integration](Tensura-Integration).
- **Sun:** only Vampirism's sun damage applies. A bound [Sun Ring](Items-And-Blocks#rings-and-wards) blocks it, and a [Sun Poppet](Enchanted-Integration#poppets) saves you from a lethal sun hit.
- **Compulsion** from level 10. See [Sirelines](Sirelines#compulsion).
- **Cure:** the [Rite of Cleansing Blood](Rites#species-and-cures) or The Cure.
- **Sire:** the vampire who infected you is recorded as your **sire** (see [Sirelines](Sirelines)). Vampire mobs are not recorded.
- **Hunted by hunters:** vampires are prey for [Hunters of the Five](Hunters-Of-The-Five). Killing one of the Five brings the hunter's curse.
- **Werewolf gene:** a vampire who has the hidden werewolf gene and kills a villager or a player becomes a bound **hybrid** (needs Werewolves; see [Hybrids](Hybrids-And-Original-Hybrids)). The Vampirism level carries over (capped).

**Weaknesses of vampires** (and of every other vampire-type species): [mountain ash](Items-And-Blocks#mountain-ash) lines, [vervain](Items-And-Blocks#vervain), werewolf venom, the White Oak Ash Dagger, the Hearing Device.

## The turning

Vampire blood, then death, then human blood (rules R20c and R20d, in the species part; no Werewolves needed).

1. **Vampire blood in you.** Use a Vampirism vampire blood bottle (right-click), or, as a Ghoul, bite a vampire. It stays in your system for `vampire_blood_ticks` (default 24,000 ticks, one Minecraft day).
2. **Die while it is there.** You come back in the **turning** for `transition_ticks` of online time (default 24,000). Dying after the blood has worn off is an ordinary death.
3. **Drink human blood in time.** A villager or trader, a hunter, a player with a human-like race (a Ghoul bites them), or a Vampirism blood bottle (right-click). Vampires, vampire-side species, werewolves and converted villagers don't count. You become a level 1 vampire. If the time runs out you die for good and come back as you were.

You can drink the human blood from a blood bottle, or **bite a villager, a trader, a hunter or a human-like player with the Bite action** of the [ability HUD](Ability-HUD) (slot 1 by default). A cow, a vampire or any other non-human is refused and the turning goes on.

A vampire, a werewolf or a hunter is not turned (if they join one of those during the turning, it just ends), and a player already in the hybrid transition keeps that transition. Nothing you earned is taken away.
## Ghouls

Since the turning (above), the quick routes no longer hand out a full vampire. If **Sanguinare finishes** on you (a bite, the Vampire Fang, a MedChair or a Totem), you join the vampires at level 1 as a **Ghoul**:

- You can't level up: Vampirism's level-up is refused and the **Altar of Infusion** and **Altar of Inspiration** don't answer (nothing is used, and a message says why).
- You have the level 1 skill points only.
- You stay a Ghoul until you finish the turning (die with vampire blood in you, then drink human blood in time), or leave the vampire faction.
- Vampires who joined before this update are **not** Ghouls.

**Biting a vampire** never feeds you and costs you 1 point of your own blood (config `bite_vampire_cost`).
## The Ripper gene

Some vampires carry a hidden **Ripper gene**, as Stefan and his mother Lily do in the show. It is passed down the sire line, it sleeps until the carrier's first feed on a human, and then it is a curse with a gift.

- **Who can carry it:** a plain vampire, an Augustine, a heretic, a hybrid or a tribrid. **Never an Original or an Original hybrid**, who neither carry nor pass it. It is rolled **once**, when you turn: **5%**, or **50%** when your sire carries it (an Original or a creature as sire counts as 5%; a Ripper sire never lowers the odds, so if an admin sets the base chance higher than the sire chance, the higher one is used). A cure and a new turning do not roll again. Changeable in [Configuration](Configuration).
- **Waking:** your **first feed on a human** (a villager, a trader, a hunter, a player) after turning wakes it. Drinking a bottle never does.
- **While it is awake,** every feed on a human drains the victim **completely** (they die) and gives you **Strength I for 10 seconds**. When the Strength ends comes **Remorse**: Weakness I and Slowness I for **60 seconds** (leaving the game does not skip it). Your Strength and Remorse show no particles, so nobody can read the gene off you. A held bite is **one** feed: the drain, the Strength and the Remorse happen once, however many sips the bite has. You cannot stop half way. A **player** is only brought down to 30% of their health when PvP is off, and is never killed that way; with PvP on they are drained whole.
- **Keeping it down:** **three in-game days of feeding only on animals** suppress it, so a human feed is an ordinary one (the whole bite, not just its first sip). Any feed on a human starts the count again.
- **Finding out:** your own message when it wakes (it names the gene and says that only animal blood calms it); the [Rite of Revelation](Rites#rite-of-revelation) tells you whether you carry it; a [Hunter of the Five's](Hunters-Of-The-Five#instinct) prey sense that picks you up tells **you**, once. Nobody else is told, ever: not the hunter, not a pack, not the caster of a rite, and it is not shown on the Bloodline page.
- If you are cured or leave the vampires it falls asleep again (you keep the gene). Switching the setting or the species part off stops all of it and keeps what you carry.

## Clans
A vampire-like leader (a vampire, an Original, an Augustine, a vampire-siphoner) leads a **clan**: Night Walkers and Day Walkers, shared feeding, a sire-line bonus and the Charter. See [Groups](Groups#clans). An Original who leads or joins a clan is a name like any other: nothing shows what they are.

## Originals

An Original is the first of their line: hard to kill and very strong.

### How to become one

Perform the **Rite of Immortality** on a medium circle (see [Rites](Rites#rite-of-immortality)):

- items: **White Oak Sapling, Golden Apple, Human Heart** (Vampirism)
- a **villager** standing in the circle is sacrificed
- **12,000** altar power, on a **full moon**
- the target (the player on the circle, or the caster) must be **human-like, with no faction and no species**
- refused if the world already has as many Originals as `max_originals_per_world` allows (default: unlimited, see [Configuration](Configuration#species-supernaturalbloodlines-speciestoml))

Without Werewolves this still works. The result is the vampire faction plus the Original species.

### What you get

- **+4 max health** and **+20% attack damage** (applies on top of weapon damage).
- **Lethal damage does not kill you**, unless it is from a **White Oak** weapon, the void, or `/kill`:
  - A vampire Original goes into **Vampirism's own dying state** (the *Give up / Wait* screen).
  - An Original **hybrid** goes into this mod's own **downed** state: 30 seconds on the ground, unable to move or act, then back up at half health. A screen offers **Give up** or **Wait**.
- You can make **Vampire Blood** that names you ([Rite of Original's Blood](Rites#species-and-cures)): a glass bottle on a small circle, 1000 power. Only Originals can do it; for anyone else the bottle comes back and the caster sees "Only an Original can do this." If someone else stands on the centre they must agree by **sneaking**: without that the caster only sees "The rite would change nothing." (the same for an Original and for anyone else, so the rite never tells who is an Original), and the one on the centre is asked to sneak.
- With the skill **Bottled Blood** (a free node in the Original and Original hybrid trees) you can also use the **Bottle my blood** action: it uses up a glass bottle and takes **more than half** of your blood bar (an Original hybrid: of the blood thirst), no health, and then needs **20 minutes** (`original_bottle_blood_cooldown_seconds`) before the next one; there is no daily limit. The bottle is sealed with your real kind, so it works in the old-blood rites. Without the skill, the action is not offered and trying it only says you have no blood to bottle.
- You can compel villagers and lesser vampires, and call your sired. See [Sirelines](Sirelines).
- With the Tensura part: skills `blood_mist`, `drain`, `charm`, `self_regeneration`, +20% max magicule, and **undead** treatment. See [Tensura integration](Tensura-Integration#the-species-layer-part-species_tensura).
- Tensura apex race: **Primordial Vampire** (needs saint tier or higher, 2,000,000 EP).

### Vampire Blood

There is one bottle, **Vampire Blood**, and its tooltip is only its name: nothing on it says whose blood it is or what kind (an Original's bottle looks like any other). What a drink does depends on who drinks it and on what the blood is. A **human** is marked with vampire blood (if they die within 5 minutes they start the turning); an Original's or an Original hybrid's blood also gives the `Original's Blood` effect (5 minutes) and the last one drunk before dying decides who becomes their sire. A human **already in the turning** is refused every vampire blood ("The turning already has you."). A **werewolf** who drinks Original-hybrid blood (any Original's, with `hybrid_transition_blood = original`) and **dies** starts the **hybrid transition**; any other bottle is used up and does nothing to them. A vampire or hunter keeps the bottle, and a refusal always says the same thing, whatever the blood. A bottle of a hybrid kind (hybrid, Original hybrid, tribrid) also cures werewolf venom. If the Original's line is dead (Klaus after white oak) the blood only cures, and says it has gone still. A second dose does nothing. With Vampirism installed its **vampire blood bottle** counts as common vampire blood, and its **blood bottle**, when it holds blood, counts as human blood (it finishes the turning and feeds a hybrid's thirst). See [Hybrids](Hybrids-And-Original-Hybrids#the-transition).

### How to kill an Original

- **White Oak Stake** (the only weapon that kills them at once; skips the dying state). Any weapon in the `supernaturalbloodlines:white_oak` item tag counts.
- Void damage and `/kill`.
- With **line death** on (the default), killing an Original with white oak also kills everyone in their line. See [Original Bloodlines](Original-Bloodlines) and [Sirelines](Sirelines#line-death).
- **White Oak Ash Dagger** (an Original hybrid needs the **Cursed** one, from the Rite of the Cursed Dagger): a hit leaves the dagger in them as the *Desiccated* effect for up to **30 minutes**: they cannot move, attack or use items until another player pulls it out (right click), it times out, it is removed, or they die.

### How to cure an Original

**Only The Cure works.** The Rite of Cleansing Blood and the Rite of the Silver Moon are refused ("An Original cannot be cured this way."). To make The Cure you need a *desiccated* Original (see [Rites](Rites#rite-of-the-cure)). A desiccated Original cannot drink it; someone feeds it to them. Drinking it removes every bloodline layer and the faction.

### World limit

`max_originals_per_world` counts every Original and Original hybrid ever made, **even ones who never log in again**.

### Switching off

`parts.species` off: Originals stay as vampires in Vampirism, but lose the protection, the bonuses and the rites. See [For server owners](For-Server-Owners#switching-parts-off).

Predator's Thirst (skill S-VAM-6, after the quest Hunter of Hunters) lifts that: biting a vampire then feeds you (3 blood by default, config `vampire_feed_blood`) and drains the victim of the same amount. A vampire mob also takes 2 damage (it is never killed by it) and Weakness I for 10 seconds.

**Your blood on screen.** With Tensura installed your blood is shown in Tensura's food spot (see [Ability HUD](Ability-HUD#blood)); without Tensura it stays in Vampirism's own bar.
