# NPC force-feed and hybrid mobs (design, owner 2026-12-07)

Owner: "NPCs/mobs can be hybrids for Klaus as well, and force-feed should work on NPCs and mobs, so I can turn NPCs/werewolves into hybrids, or villagers into vampires." Approved; no questions. Open calls are marked **lead's pick**. Rules R540-R543 in SPECIES-RULES.md.

## Force-feed on a creature (R540)
- `give_blood` (R208) now also takes a creature in view: **villagers and wandering traders** (any `AbstractVillager` Vampirism can turn) and the **Werewolves mod's werewolf mobs** (`werewolves:werewolf_beast`, `werewolf_survivalist`, `human_werewolf`, `alpha_werewolf`; found by entity id, no class link). Any other creature is still "not a player" (free misclick). Lead's pick: no vanilla wolves, no Vampirism hunters, no our-pack wolves unless they are one of those werewolf types (Brothers are, and count as restrained).
- **Cannot resist** (lead's pick): health at or under `force_feed_health_limit`, or leashed, or a pack Brother (bonded), or snapped. A healthy free creature is refused like a healthy player ("they do not accept"), costing the cooldown. Sneaking does not apply to a creature. PvP does not apply; claims and duels do (`TargetChecks.mayAttack` as a blow).
- The blood is the giver's own, as for a player: a cooldown, no bottle. The creature then **carries** the blood for `vampire_blood_ticks` (the same window as a player's). Secrecy (R368) is unchanged: the giver hears the same line whatever it does; nothing about a player leaks.
- Admin switch `npc_force_feed` (default on). Off: a creature is "not a player" again.

## What rises (R541)
Decided in `core/blood/NpcFeedRules` from the creature's kind and the blood's kind:
- Villager + any vampire blood: **if it dies carrying the blood** it is turned into Vampirism's own converted villager at once (`ExtendedCreature.makeVampire`, the path sanguinare's end takes), the death cancelled. Lead's pick: immediate on death, no waiting for sanguinare. No sire is written (forced blood never names a sire, R208).
- Werewolf mob + blood that a werewolf's transition accepts (`TransitionBlood.accepts`: Klaus's / an Original hybrid's, or any Original's when `hybrid_transition_blood` says so): **if it dies carrying it** it rises as a **Hybrid mob**, sired to the blood's source (the sire attachment and the sireline index).
- Plain vampire blood, or any non-accepted kind, on a werewolf: **nothing** (lead's pick). The blood is carried and expires.

## The Hybrid mob (R542)
`supernaturalbloodlines:hybrid_mob`, a `Monster` (always registered, species part: it links no other mod, and only a werewolf's conversion makes one, so without Werewolves it can only be summoned by command). Placeholder art: the player model with an existing boss skin (`peter_hale.png`). Melee, attacks players who are not its sire (or in its sire's pack) and werewolf hunters' side is not modelled; **neutral to its sire and the sire's pack**, a mob hit by the sire's group never retaliates against the sire. It keeps its sire's UUID in the `sire` attachment (R-sireline), and it is persistent. Lead's pick: not called, no follow orders, no weakness model (Klaus's vervain/silver) beyond the hybrid venom it does not carry.

## Klaus makes hybrids (R543)
Switch `klaus_makes_hybrids` (default on). A werewolf mob **killed by Klaus** (the boss, found by entity id `supernaturalbloodlines:klaus`) rises as a Hybrid mob sired to Klaus's root id (`NpcOriginal.KLAUS`). Cheap form of "Klaus feeds and kills": no change to the bosses part. Not built: Klaus offering blood to a nearby wolf without killing it.

## Gating
Villager conversion needs Vampirism (species part already does). Werewolf rising needs only the entity ids: with Werewolves absent no such creature exists. Hybrid mob renderer is registered client side by the species part.

## Tests
`NpcFeedRulesTest` (unit); `NpcForceFeedGameTests` (needs Vampirism): healthy refused, switch off refused, villager rises as a converted villager; `NpcForceFeedWerewolfGameTests` (needs Werewolves): Klaus's blood then kill gives a hybrid mob with the sire recorded, plain vampire blood does nothing, the hybrid does not target its player sire, Klaus's kill rises one.
