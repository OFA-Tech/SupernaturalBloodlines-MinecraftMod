# Items and blocks

Every item and block this mod adds, with its in-game name, what it does and how to get it. Most things only exist when their [part](Parts-And-Compatibility) is on and its mods are installed. **Textures are placeholders** (generated 16x16 images) for most of them.

"Rite" means a circle-magic rite: see [Rites](Rites) for the exact ingredients and power.

## Species items (part `species`)

| In-game name | What it does | How to get it |
|---|---|---|
| **Vampire Blood** | The one bottle of vampire blood (32 ticks, stacks to 16, a glass bottle back). Its tooltip is only its name: nothing on it says whose blood it is or what kind, and a bottle that is not sealed with a source is common vampire blood. What a drink does depends on who drinks and on what the blood is (see [Vampires and Originals](Vampires-And-Originals#vampire-blood)): a human is marked (an Original's or an Original hybrid's blood also names the pending sire), a werewolf who dies with Original-hybrid blood in them starts the [hybrid transition](Hybrids-And-Original-Hybrids#the-transition), and blood of a hybrid kind cures werewolf venom. Old Original's Blood and Hybrid's Blood in a world turn into it by themselves. | Rite of Original's Blood (an Original on the circle), Rite of Hybrid's Blood (a hybrid type on the circle; needs Werewolves), Bottle my blood, an NPC Original's drop, Klaus. Needs Vampirism and Enchanted (the species part). |
| **Doppelgänger Blood** | Drink it during a stable hybrid transition to complete it. Only usable then. | Rite of Doppelgänger Blood (needs Werewolves) |
| *Hybrid's Blood* | No longer a separate item: the Rite of Hybrid's Blood fills a **Vampire Blood** sealed with a hybrid kind, and any such bottle cures werewolf venom. | |
| **Sire's Blood** | Bound to the one you hit (tooltip "Blood of <name>"). Ingredient of the [Rite of Severance](Rite-Of-Severance); only the blood of the target's own sire works. Can't be drunk. Stack size 1. | Hit a player or creature in melee with a **silver blade** while holding a **Glass Bottle in your off hand** (the bottle is used up) |
| **Silver Dagger** | A small silver blade (iron-tier sword, +1 attack, speed -1.8) for taking Sire's Blood. Any item in `#supernaturalbloodlines:silver_blades` works: also Werewolves' silver sword and Tensura's silver swords and katanas. | Craft: a silver ingot (`#supernaturalbloodlines:silver_ingots`: Werewolves', Tensura's or any `#c:ingots/silver`) over a Stick. Not craftable with no silver mod at all. |
| **Moonstone** | Ingredient of the Rite of the Moon and of Rite of Lineage (Awaken). | Craft: Amethyst Shard + Silver Ingot (Werewolves), shapeless |
| **Taser** | Hit a supernatural to give them **Shocked** for 30 s. 16 charges; every hit spends one; repair with redstone in an anvil. | Craft: Lightning Rod / Redstone / Iron Ingot, top to bottom |
| **Phoenix Sword** | Iron-tier sword. A wound that spares a vampire-blooded creature marks it with an X; a killing blow traps its soul. | Rite of the Phoenix Sword (hunters) |
| **Phoenix Stone** | Ingredient of the sword. | Craft: Totem of Undying, Ghast Tear, 2 Blaze Powder, shapeless |
| **Phoenix Soul** | What a stabbed NPC vampire leaves. Eight are the price of Eight Lives. | Dropped when the Phoenix Sword kills a vampire-blooded mob |
| **Herb Paste** | Rub it on your own scar: the mark is hidden for 10 minutes. | Craft: 2 Vervain + Clay Ball, makes 2 |
| **White Oak Stake** | The weapon that kills an Original at once. Wooden-sword stats. | Craft: 2 White Oak Planks over a Stick |
| **White Oak Log** | | Grows from a White Oak Sapling |
| **White Oak Planks** | | 1 White Oak Log makes 4 |
| **White Oak Sapling** | Grows a white oak tree (looks like an oak). Nothing drops it. | Craft: Oak Sapling + Amethyst Shard, shapeless |

Status effects of this part: **Shocked** (Slowness I, no natural regeneration, no form actions, 30 s), **Original's Blood**, **Unstable** (1 minute, ends in death), **Werewolf Venom** (10 minutes).

## Rings and wards

Part `artifacts`. Rings sit in an **Accessories slot** if Accessories is installed, a **Curios `ring` slot** if Curios is, or **anywhere in your inventory** (hotbar, armor, offhand). Both slot mods are optional; every artifact is read from all three places. All the rings are bound to **one player** by their rite; a ring bound to someone else, or unbound, does nothing. A ring's tooltip says "Bound to X" or "Not bound to anyone". Rings cannot be rebound. With Curios, a worn ring is drawn on your arm (a thin silver band with a stone: lapis for the Sun Ring, kyanite for the Moon Ring, onyx for the Resurrection Ring). Curios gives the ring slot one place unless your pack makes it bigger, so the ring shows on the right arm; a second slot shows on the left.

| In-game name | What it does | How to get it |
|---|---|---|
| **Sun Ring** | While the bound **vampire** wears it, Vampirism's sun damage is cancelled (and the sun kill and nausea). Weakness in the sun is **not** stopped. | Craft: 4 Gold Ingots around a Glowstone block, then bind it with the **Ward of Daylight** |
| **Moon Ring** | Moon control for a **werewolf**: skips the forced full-moon shift. Half forms at will, full forms from Werewolves level 8. Needs Werewolves. | Craft: 4 Silver Ingots around an Amethyst Shard, then bind with the **Ward of the Moon** |
| **Resurrection Ring** | For a **human-side** player (not a vampire or werewolf): a death caused by a **supernatural attacker** is cancelled, **3 charges**: full health and Regeneration II for 10 s. Tooltip shows "Charges: N". An empty ring does nothing. Deaths that Vampirism, the Original rules or a Totem already saved cost no charge. | **Ward of Return** (rite, no crafting) |

> In an **Accessories** slot the charge is taken from the ring in the slot itself, as with Curios (pinned by a GameTest). Not yet checked in a real client of the OFA pack; see [Known limits](Known-Limits).

## Clan Charter (part `species`)
| In-game name | What it does | How to get it |
|---|---|---|
| **Clan Charter** | The word of a clan. At midnight in a contest, the Day Walker who holds it leads. Only the clan can pick it up; it cannot be hurt and never despawns. In the SB: Relics creative tab (a bare one is dust). | The head of a clan of three forges it (`/supernaturalbloodlines group charter forge`: a book and quill and a gold block). A `/give` copy is dust. |

## Boss items (part `bosses`)

| In-game name | What it does | How to get it |
|---|---|---|
| Klaus's Blood | A legacy item. With the species part on, Klaus drops a **Vampire Blood** sealed with him (an Original hybrid's, so it starts the [hybrid transition](Hybrids-And-Original-Hybrids#the-transition) under either `hybrid_transition_blood`, and cures venom), and an old Klaus's Blood turns into one the first time you carry, open or use it. It has no tooltip and is hidden from recipe viewers. (The bosses part needs the species part, so it never exists without Vampire Blood.) | Dropped by Klaus the first time he is brought down. |
| The Elixir | Carry it (it does nothing in the hand): you come back from your next death that is not a line death, `/kill`, the white oak end of an Original, a death that is part of turning into something (vampire blood in your veins, an unstable hybrid transition) or the void, once, with half your health. A death the Resurrection Ring would save is left to the ring. Elijah's reward. |
| Kol's Grimoire | Right-click to read it, once: 5 skill points (a setting) into your one pool. A read one is the key of the Rite of Cloaking, which only a witch type can work, and which gives it back. Kol's reward. |
| Esther's Grimoire | Does nothing in the hand: the key of the Linking Spell (a witch-type rite), which always gives it back. Finn's reward. |
| The True Cure | Drink it (glass bottle back): you are human again, even an Original, with no rite and no desiccation; the ones you sired keep their line. Rebekah's reward. |
| Mikael's Stake | A white oak sword that never breaks. It kills an Original who is desiccated, like the White Oak Stake. | Dropped by Mikael the first time he is brought down. |

## Other artifacts (part `artifacts`)

| In-game name | What it does | How to get it |
|---|---|---|
| **Vampire Compass** | The needle points to the nearest vampire, hybrid or Original within **64 blocks** (not yourself), refreshed once a second. With nobody in range it spins. **Sneak + use** switches it to **Doppelgängers** mode (the tooltip shows the mode): the needle points at the nearest doppelgänger villager within `compass_doppelganger_range` (512 blocks, loaded chunks only) or a player who carries the doppelgänger gene anywhere in your dimension. Only you learn anything; the target gets no message, glow or sound and nothing is revealed on their page. The needle points only while the compass is in your **main hand or off hand**; put it away, drop it or put it in a chest and it forgets its target. | Rite of the Vampire Compass |
| **Hearing Device** | Right-click: **stuns** every supernatural within **5 blocks** for 5 s (Slowness V and Nausea). **60 s** cooldown. Works on mobs and on players you could hit with PvP on (not creative or spectators). You, humans and other mobs aren't affected. | Rite of the Hearing Device |
| **White Oak Ash** | Ingredient. | Smelt a White Oak Log |
| **White Oak Ash Dagger** | A hit on an **Original** (not an Original hybrid) leaves it in them as **Desiccated** (30 minutes: no moving, attacking or using items), until another player pulls it out (right-click), it times out or they die. **Anyone supernatural who wields it takes 10 damage per hit.** | Craft: White Oak Ash / Iron Ingot / Stick, top to bottom |
| **Cursed White Oak Ash Dagger** | The same, and it also works on an **Original hybrid**. Hits and hurts the wielder exactly like the plain one; when it does nothing it does not say why. | Only by the [Rite of the Cursed Dagger](Rites): a plain dagger, 2 white oak ash and an echo shard |
| **The Cure** | Drinking it removes every bloodline layer and the faction. A desiccated Original can't drink it by themselves: someone feeds it to them. | Rite of the Cure |

## Vervain

| In-game name | What it does | How to get it |
|---|---|---|
| **Vervain** (block, a crop with 8 stages, and the **herb** item) | Grows like wheat. The herb is what the tea, the Compass and the Cure use. | Harvest a **fully grown** crop (it also gives seeds; a young crop only gives its seeds back) |
| **Vervain Seeds** | Plants the crop. | **25%** in village house chests (plains, taiga, savanna, snowy, desert) |
| **Vervain Tea** | **10 minutes** of the `Vervain` effect. | Kettle: 2 Vervain + 1 Sugar with a bottle |

**While you have the Vervain effect, or hold vervain in your offhand:** a vampire who **bites** you or hits you **barehanded** takes **4 magic damage** and Weakness (a vervain bite gives no blood). A vampire who **eats** it takes **6**. Vervain also makes you **immune to compulsion**. A werewolf's bite doesn't burn (Werewolves gives no hook). **Limits:** vervain stops what Vampirism's bite and this mod's feeds do to your blood (a vampire using Tensura's vampire race ability on you still hurts you for 2 but gets no blood and takes none), and it does not stop a werewolf's bite (see above).

## Mountain ash

| In-game name | What it does | How to get it |
|---|---|---|
| **Mountain Ash Sapling** | Grows a mountain ash tree. | Drops from Mountain Ash Leaves, like an oak sapling (leaves drop themselves with shears or Silk Touch) |
| **Mountain Ash Log**, **Planks**, **Leaves** | Wood blocks. | The tree generates **rarely in forest biomes** |
| **Mountain Ash Dust** | Placed like redstone dust: lays a **Mountain Ash Line** (gives no power). | Stonecutter: 1 Log makes 4 Dust |
| **Mountain Ash Line** (block) | **A 1.5-block wall for supernaturals only.** Vampires, werewolves, hybrids, Originals, heretics and tribrids **cannot walk across it**. Witches, siphoners and humans pass. | placed from Dust |

How it works:

- They are stopped **by collision only** (no path-finding): mobs may stand pushing against it.
- Arrows and tridents they fire **stick** into the wall; other projectiles are discarded.
- They **cannot break it by hand**. Nothing can be placed or spawn on the line (it's not a floor).
- A line laid by a pack's [Emissary](Werewolves-And-Packs#emissary) also stops the mobs in `#supernaturalbloodlines:supernatural_mobs` (only the Vampirism ghost for now).
- **Explosions and pistons destroy it.** It has no flammability, leaf colour or potted sapling.
- **Ashwarden** (witch skill): the line remembers who laid it. While that player is online and has the skill, a vampire or werewolf type that touches the line is **pushed back** (away from it, and a little up) and gets Weakness I for 5 seconds. The one who laid it is never pushed. **Careful where you lay it:** a line at the edge of a cliff or next to lava can push creatures into danger. That is by design.

## Wolfsbane and wolf lichen

**Need Werewolves.** Nothing here is registered without it. They only affect werewolf types (werewolf faction, hybrids, Original hybrids, tribrids). For anyone else the plant is just food.

| In-game name | How to get it |
|---|---|
| **Yellow Wolfsbane** (block and plant), **Seeds**, **Ash** | seeds: **15%** in village house chests (plains, taiga, snowy) and pillager outposts; crop; ash: smelt the plant |
| **Northern Blue Wolfsbane** (block and plant), **Seeds**, **Ash** | seeds: **4%** in igloos, dungeons and mineshafts; crop; ash: smelt the plant |
| **Wolf Lichen** (a carpet), **Ash** | generates on stone in cold biomes (snowy slopes, grove, frozen and jagged peaks, taiga types, windswept hills and forest); ash: smelt the lichen |
| **Potions** of Yellow Wolfsbane, Northern Blue Wolfsbane and Wolf Lichen | brew a plant into an awkward potion; splash, lingering and tipped arrows follow |

Effects (see [Werewolves and packs](Werewolves-And-Packs#wolfsbane)):

- **Common** (purple): Weakness I and Nausea, 30 s.
- **Yellow:** 1 damage every 2 s for 60 s. Never kills.
- **Northern blue:** 1 damage every 5 s, **death after 5 minutes** (damage type "died of wolfsbane poison").
- **Wolf lichen:** no natural regeneration and no form changes (except back to human), 60 s.

Ways to be hit: **eating** the plant, an **anvil coating** (a sword or axe plus the plant: 8 hits on werewolf types), a **potion**. **Cure:** eat the **ash of the same strain**, or use it while sneaking. Other ashes do nothing.

Other recipes with wolfsbane: Enchanted and Werewolves wolfsbane convert into each other (see [Enchanted integration](Enchanted-Integration#plants-and-blood)).

## Poppets and altar blocks

| In-game name | What it does | How to get it |
|---|---|---|
| **Sun Poppet** | Absorbs a **lethal** hit of Vampirism sun damage. 1 durability. | Spinning wheel (see [Enchanted integration](Enchanted-Integration#poppets)) |
| **Silver Poppet** (needs Werewolves) | Absorbs a **lethal** hit by a silver weapon or silver ammunition, or a werewolf bite. | Spinning wheel |
| **Spirit Poppet** (needs Tensura) | Absorbs a **lethal** hit of Tensura soul damage. | Spinning wheel |
| **Blood Stone** | Altar power **25** (up to 16). | Rite of Blood Offering |
| **Condensed Magicule** | Altar power **30** (up to 16). | Rite of Magicule Offering |

## Where do I find it?

| Part | Items and blocks |
|---|---|
| `enchanted_tensura` | Condensed Magicule, Spirit Poppet |
| `vampirism_enchanted` | Blood Stone, Sun Poppet, Silver Poppet |
| `species` | Vampire Blood, Doppelgänger Blood, Sire's Blood, Silver Dagger, Moonstone, Taser, White Oak items |
| `artifacts` | rings, Vampire Compass, Hearing Device, White Oak Ash and Ash Dagger, The Cure, vervain, mountain ash, wolfsbane strains and wolf lichen |
| `vampirism_tensura`, `species_tensura` | none (data and Tensura races only) |

Items and blocks of a part that is switched off **vanish from existing worlds** when they load. See [For server owners](For-Server-Owners#switching-parts-off).
