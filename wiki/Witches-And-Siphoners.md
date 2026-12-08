# Witches and siphoners

Needs Vampirism and Enchanted (parts `species`, `vampirism_enchanted`). **Not** Werewolves. Witches and siphoners are on **nature's side**: they are never *prey* for hunters, and they walk through [mountain ash](Items-And-Blocks#mountain-ash) lines.

## How to become one: Rite of Ancestral Calling

A small circle, **4000** power. Items: a **Bone**, an **Amethyst Shard**, **Lapis Lazuli**. See [Rites](Rites#rite-of-ancestral-calling).

The player standing on the circle (else the caster) becomes:

- a **witch** (75% by default), or
- a **siphoner** (25%; the chance is `siphoner_chance`, see [Configuration](Configuration#species-supernaturalbloodlines-speciestoml)).

The rite is refused if the target:

| Refusal message | Why |
|---|---|
| "Your race (Slime) cannot take a bloodline. Only human-like races can: ..." | not human-like (Tensura) |
| "A vampire cannot take up magic." | in the vampire faction |
| "You already belong to a faction." | a hunter |
| "You already carry a bloodline." | already has a species |

A player with no faction, or in the **werewolf** faction, can take it. A witch who is also a werewolf can later become a [tribrid](Heretics-And-Tribrids).

## Witch

- **Altar range x1.5.** When a witch stands within the altar's normal range as the altar loads, the altar's range is 1.5 times larger. The range is decided once, when the altar loads: a witch who arrives later does not widen it, one who leaves does not narrow it.
- **Rite cost x0.75** (rounded up). The caster, or the player on the circle's centre, must be a witch type near a linked altar.
- Both bonuses can be switched off with `witch_bonus_enabled`.
- **Joining the vampires removes their magic**: the witch becomes a plain vampire.
- Tensura (needs the Tensura part): no skills, **+30% max magicule and +10% max aura**. Apex race: **Ancestral Witch**.

## Siphoner

A siphoner drains power from the world and keeps it.

- **How:** **sneak + empty main hand + right-click** on:
  - a **block with altar power** (Enchanted's own entries, or this mod's, such as garlic, magic ore, Blood Stone), or
  - a **living creature**.
- **Gain:** **+50 siphoned power** per use, up to a **cap of 1000**. At the cap: "You cannot hold any more siphoned power."
- **Blocks:** each block gives power once per **30 seconds per player**. Too soon: "This block has nothing left to give yet."
- **Creatures:** a creature takes **2 magic damage** and gives power only if the hit lands (so its damage immunity frames limit the rate). Once per 30 seconds per creature. The damage follows PvP rules and claims: a refused hit gives no power.
- **Spend it on rites:** the **start cost** of a rite is paid from siphoned power first, and the altar pays the rest. **If the siphoned power covers the whole cost, no altar is needed.** Per-tick costs never use siphoned power. If the rite refuses its target (wrong faction and so on), the siphoned power is not taken.
- **It resets on death** (R65). Species stays.
- A siphoner **cannot start the hybrid transition**.
- A siphoner who **joins the vampires** becomes a **heretic**. See [Heretics and Tribrids](Heretics-And-Tribrids).
- Tensura: skill `drain`, +10% max magicule. Apex race: **Void Siphon** (not undead).

Witch bonuses (range and cost) apply to witch, heretic and tribrid. Siphoning applies to siphoner, heretic and tribrid. A plain **witch does not siphon** and a plain **siphoner does not get the witch bonus**.

## Emissary of a werewolf pack

An Alpha may name a **witch, siphoner, heretic or tribrid** as their **Emissary** (`/supernaturalbloodlines pack emissary <player>`). The Emissary pays **10% less** for rites while the Alpha or a Beta of the pack is within 16 blocks. Their mountain ash lines also block more creatures. A witch can be the Emissary of **only one** Alpha. See [Werewolves and packs](Werewolves-And-Packs#emissary).

## Rite of Severance

A witch, siphoner, heretic or tribrid can perform the [Rite of Severance](Rite-Of-Severance), which breaks the sire bond of a sired player on the circle (or their own, if the circle is empty).

## Weaknesses

Witches and siphoners have no special weakness of their own. They are not prey, and pass mountain ash. They lose their magic if they join the vampires (witch) or become heretics (siphoner).

## Ending it

- The Cure removes the bloodline.
- Joining the vampires: witch becomes nothing; siphoner becomes a heretic.
- A witch who is also a werewolf: the Rite of the Silver Moon cures only the lycanthropy.

## Mixins

The witch bonus uses three mixins into Enchanted (`AltarRangeMixin`, `RiteCostMixin`, `RiteCancelMixin`; all `require = 0`). If an Enchanted update breaks one, that bonus is missing and the log says so; nothing crashes. See [Parts and compatibility](Parts-And-Compatibility#mixins).

## In a coven
A witch in a coven can work rites **together** with it: the linked witches share the cost of a rite, a bigger circle makes it stronger, and the coven's grand rites are open to a large enough circle. Your **channel meter** says how much you can give before it hurts, and you choose how much you accept. See [Groups](Groups#covens) and [Rites](Rites#coven-rites).

## Spells

A witch, siphoner, heretic or tribrid learns spells on the skill map (thirteen at first, five more below) (no skill points: each is free once you reach its rung and have its parent). Put them on the wheel or in a slot. **They need the Enchanted mod** (without it there are no spells, no mana, and no spell settings); they need neither Tensura nor Vampirism.

| Spell | Does | Mana |
|---|---|---|
| Incendia | Sets a cone ahead alight | 8 |
| Motus | Throws the creature you look at | 10 |
| Scutum | A shield that turns missiles back for 4 seconds | 15 |
| Healing | Mends you or the creature you look at | 15 |
| Ah Sha Lana | Pain: slows and withers; stuns a vampire or werewolf | 20 |
| Phasmatos Somnus | Sleep for 5 seconds; a blow wakes it | 18 |
| Fluctus inpulsa | A shock wave around you | 20 |
| Bulla | A bubble no one can cross for 5 seconds | 25 |
| Stone Cannon | A stone that ignores armour | 12 |
| Quagmire | Mud that holds everything in it | 22 |
| Deep Mist | A fog that hides players in it | 25 |
| Lightning | A bolt that paralyses | 28 |
| Vados | An explosion that hurts creatures, not blocks | 50 |

**Mana** refills by itself (2 a second, 100 at most, 25 more for each mastery tier). A siphoner or heretic pays with the power they have siphoned instead, and with Tensura a witch pays with magicule. **Mastery:** every spell counts its casts: Intermediate at 20, Advanced at 60, Saint at 150. A higher tier hits harder and wider and costs more; a Saint casts in silence and recovers sooner. Everyone else says the words aloud, and players within 24 blocks hear them. With Tensura a witch's own magic also grows stronger and cheaper with her mastery.

Spells never touch a spectator, a creative player, your pets or a player with PvP off. Setting: `witch_spells` (Configuration).

## Families and traits

Every player is rolled once, in secret, for a **witch family** (Bennett, Mikaelson, Parker, Labonair, Claire, or none) and four rare **traits** (First-born, Ancient magic, Necromancer, Potent magic). Your own Genes page shows yours from the first day, marked *dormant* until you are a witch, a siphoner, a heretic or a tribrid; nobody else can ever see them. They are a gift, not a lock: they never decide who becomes a witch.

| Family | A witch of this family |
|---|---|
| Bennett | refills mana 50% faster; Healing, Motus, Bulla and Phasmatos Tribum hit 15% harder and cost 15% less |
| Mikaelson | has a pool 25% bigger; Incendia, Ah Sha Lana, Lightning and Pain infliction hit 15% harder and cost 15% less |
| Parker | takes 25% more power with each siphon, and is likelier to carry the Siphoner gene |
| Labonair | Fluctus inpulsa and Vados hit 15% harder and cost 15% less (the werewolf gene is untouched) |
| Claire | refills mana 10% faster, 75% faster within 8 blocks of an Enchanted altar |

| Trait | Does |
|---|---|
| First-born | the mana pool is 50% bigger |
| Ancient magic | gives you the ancient spell, Desiccation |
| Necromancer | the Curses of Insanity and Susceptibility do not take |
| Potent magic | every spell hits 15% harder |

An operator tests them with `/supernaturalbloodlines edit <player> gene family <name>` and `gene trait <name> <true|false>`; the chances are settings (`witch_family_<name>_chance`, `witch_trait_<name>_chance`).

## Nights of power

On the night of the full moon, a lunar eclipse, or (with Enhanced Celestials) a blood, blue or harvest moon, the big rites (Immortality, both Rites of Lineage, the Old Blood, the Moon, Hybrid's Blood, the Phoenix Sword forge, Eight Lives) cost 25% less altar power and witch mana refills twice as fast. The Moon page and Home say when one is on.

## Link magic

Aim at another witch who is **sneaking** (that is her yes) within 8 blocks. For a minute your mana is one pool (yours is spent first) and you both cast 10% harder. It ends if you are 16 blocks apart, if either dies, if either uses Link magic again, or when the minute is up. Five minutes to recover. If it does not work you get one line, whatever the reason.

## The second set of spells

| Spell | Does | Mana |
|---|---|---|
| Phasmatos Tribum | a 5-block dome for 30 seconds that vampires, werewolves and every creature mountain ash holds (bosses too) cannot cross; witches and humans pass | 30 |
| Pain infliction | stuns a creature for 3 seconds and hurts it in three pulses (twice as much if supernatural); follows PvP and claim rules | 18 |
| Ostende mihi maleficas | for 10 seconds you alone see witches within 24 blocks outlined; never one who is cloaked, in mist or invisible | 10 |
| Revelio lunaris | tells you the moon's phase and the days to the full moon | 1 |
| Desiccation | **Ancient magic only.** Withers a vampire for 20 seconds (never an Original) | 60 |

All of them need Enchanted. The four learned ones are free nodes of the witch branch of the skill map. Their icons are placeholders until the art is approved.