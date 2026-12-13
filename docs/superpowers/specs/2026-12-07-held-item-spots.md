# Held item spots (2026-12-07)

Owner playtest 2026-12-07: as a slime, a held sword is drawn huge and standing in the middle of the screen behind the creature in the third person.

## Root cause

`HeldItemSpot.draw` put the item at the spot of the family's look in the frame of the body (`180 - bodyYaw` about Y, like the vanilla renderer). In that frame the front of a creature is **-z**; the spots in looks.json are written as if +z were the front (the Mimicry default `HeldSpotDefault` says "in front of the body" too), so every item that has no hand was drawn **behind** the creature. The slime's spot was also `rot 90` about X, which turns the item's blade from standing up toward the back, and the item is drawn at the size of a held sword (about 1 block) whatever the creature, a 0.5 block slime included. From behind (third person) the sword is between the camera and the slime, near the camera: huge and vertical. Found by reading the code and the models (not reproduced in a client): the lizardman's old fallback spot had the same sign.

## What changed

- A spot is now `{anchor, x, y, z, yaw, rot, scale, grip, off}` (looks.json `held`); z is **forward** (the frame draws it at -z), the item points forward like a hand-held item (`rot` 0), `yaw` 90 turns it across the body (a stick in a mouth), `scale` is the size of the item (1 = as in a hand) and is clamped to 0.6 of the creature's height at draw time, `grip` shifts the item back along its own axis so it is held by its middle, `off` is `mirror` (the off-hand item on the other side) or `hide`.
- `anchor`: `hand` (the creature's hand bone or arm; this spot is the fallback when none is found), `head` (the head bone, found by name: head, rotatinghead, jaw, mouth, neck; the item sits at the front of the head box so it follows head motion; no head bone: the `body` spot), `body` (a spot on the body: x and z in units of the creature's width, y in units of its height, z forward).

- The class is what the creature has, the spot says what is used: an `army_wasp` has a leg bone that matches a hand, but its look says `head`, so the item is in its mandibles; a creature that draws its own items (lizardman, orcs, daemons, goblin, skeleton, zombie) draws both hands itself and ignores the spot.
- Held by the first anchor that works: the creature's own item layer, then `head` when the look says so and a head bone exists, then the hand bone, then the spot on the body.

## Counts (462 races)

| class | races | what |
|---|---|---|
| (a) humanoid model with an arm | 259 | the player's own body (pieces, plain, worn marks, races drawn by another mod) and creatures with a vanilla-style arm model (goblin, zombie, skeleton) |
| (b) GeckoLib creature with a hand bone | 27 | the item goes on the creature's own hand bone (HandBones) |
| (c) neither | 176 | the item goes to the family's spot below |

## Per family

| family | a | b | c | held spot (anchor x y z yaw rot scale off) | classes |
|---|---|---|---|---|---|
| angel | 23 | 0 | 0 | hand 0.35 0.5 0.3 0 0 1.0 mirror | the player's own body (23) |
| ant | 0 | 0 | 5 | head 0.0 -0.06 0.05 90 0 0.45 hide | tensura:giant_ant: no hand bone (5) |
| apex | 9 | 0 | 0 | - | drawn as the player (or by another mod) (9) |
| arachne | 1 | 0 | 0 | hand 0.35 0.5 0.3 0 0 1.0 mirror | the player's own body (1) |
| automaton | 0 | 0 | 2 | hand 0.35 0.5 0.3 0 0 1.0 mirror | our body automaton (no hand bone is drawn on) (2) |
| beast_misc | 9 | 0 | 0 | hand 0.35 0.5 0.3 0 0 1.0 mirror | the player's own body (9) |
| beastfolk | 4 | 0 | 0 | - | drawn as the player (or by another mod) (4) |
| beholder | 0 | 0 | 6 | body 0.55 0.5 0.3 0 0 0.3 hide | our body beholder (no hand bone is drawn on) (6) |
| centipede | 0 | 0 | 7 | head 0.0 -0.06 0.05 90 0 0.2 hide | tensura:evil_centipede: no hand bone (7) |
| chimera | 0 | 0 | 25 | head 0.0 -0.06 0.05 90 0 0.45 hide | our body chimera (no hand bone is drawn on) (25) |
| daemon | 0 | 5 | 0 | hand 0.35 0.5 0.3 0 0 1.0 mirror | tensura:arch_daemon: hand bone rightItem (3); tensura:greater_daemon: hand bone right_item (1); tensura:lesser_daemon: hand bone right_item (1) |
| deity | 5 | 0 | 0 | hand 0.35 0.5 0.3 0 0 1.0 mirror | the player's own body (5) |
| doll | 6 | 0 | 0 | hand 0.35 0.5 0.3 0 0 1.0 mirror | the player's own body (6) |
| dragon | 0 | 1 | 39 | head 0.0 -0.06 0.05 90 0 0.5 hide | our body dragon (no hand bone is drawn on) (33); tensura:armorsaurus: no hand bone (1); tensura:basilisk: no hand bone (1); tensura:charybdis: no hand bone (2); tensura:feathered_serpent: no hand bone (2); tensura:salamander: hand bone RightArm (1) |
| dragonkin | 3 | 0 | 0 | hand 0.35 0.5 0.3 0 0 1.0 mirror | the player's own body (3) |
| evolved | 15 | 0 | 0 | - | drawn as the player (or by another mod) (15) |
| frog | 0 | 7 | 0 | hand 0.35 0.5 0.3 0 0 0.6 mirror | tensura:aqua_frog: hand bone RightHand (7) |
| giant | 5 | 0 | 0 | hand 0.35 0.5 0.3 0 0 1.0 mirror | the player's own body (5) |
| goblin | 1 | 0 | 0 | hand 0.35 0.5 0.3 0 0 1.0 mirror | a humanoid model with an arm (tensura:goblin) (1) |
| golem | 0 | 0 | 6 | body 0.6 0.5 0.3 0 0 1.0 mirror | our body golem (no hand bone is drawn on) (6) |
| harpy | 5 | 0 | 0 | - | drawn as the player (or by another mod) (5) |
| human_like | 31 | 0 | 0 | - | drawn as the player (or by another mod) (31) |
| insect_other | 0 | 0 | 15 | head 0.0 -0.06 0.05 90 0 0.2 hide | our body beetle (no hand bone is drawn on) (5); our body mantis (no hand bone is drawn on) (5); our body scorpion (no hand bone is drawn on) (5) |
| insectar | 44 | 0 | 0 | hand 0.35 0.5 0.3 0 0 1.0 mirror | the player's own body (44) |
| kitsune | 10 | 0 | 0 | hand 0.35 0.5 0.3 0 0 1.0 mirror | the player's own body (10) |
| lizardman | 0 | 1 | 0 | hand 0.35 0.5 0.3 0 0 1.0 mirror | tensura:lizardman: hand bone rightItem (1) |
| ogre | 6 | 0 | 0 | hand 0.35 0.5 0.3 0 0 1.0 mirror | the player's own body (6) |
| orc | 0 | 6 | 0 | hand 0.35 0.5 0.3 0 0 1.0 mirror | tensura:orc: hand bone RightHand (3); tensura:orc_disaster: hand bone RightItem (2); tensura:orc_lord: hand bone RightItem (1) |
| phoenix | 0 | 0 | 9 | head 0.0 -0.06 0.05 90 0 0.3 hide | our body phoenix (no hand bone is drawn on) (9) |
| plant | 4 | 0 | 0 | hand 0.35 0.5 0.3 0 0 1.0 mirror | the player's own body (4) |
| sculk | 6 | 0 | 0 | hand 0.35 0.5 0.3 0 0 1.0 mirror | the player's own body (6) |
| serpentfolk | 3 | 0 | 0 | hand 0.35 0.5 0.3 0 0 1.0 mirror | the player's own body (3) |
| slime | 0 | 0 | 5 | body 0.0 0.45 0.42 0 0 0.3 hide | tensura:metal_slime: no hand bone (1); tensura:slime: no hand bone (4) |
| spider | 0 | 0 | 7 | head 0.0 -0.06 0.05 90 0 0.5 hide | our body spider (no hand bone is drawn on) (7) |
| spirit | 18 | 2 | 4 | body 0.6 0.55 0.25 0 0 0.3 mirror | our body wisp (no hand bone is drawn on) (4); tensura:sylphide: hand bone RightItem (2); the player's own body (18) |
| taratect | 17 | 0 | 0 | - | drawn as the player (or by another mod) (17) |
| tengu | 3 | 0 | 0 | - | drawn as the player (or by another mod) (3) |
| treant | 0 | 0 | 3 | body 0.6 0.5 0.3 0 0 0.8 mirror | our body treant (no hand bone is drawn on) (3) |
| undead | 22 | 0 | 0 | hand 0.35 0.5 0.3 0 0 1.0 mirror | a humanoid model with an arm (tensura:skeleton) (19); a humanoid model with an arm (tensura:zombie) (1); the player's own body (2) |
| vampire | 9 | 0 | 0 | - | drawn as the player (or by another mod) (9) |
| warden | 0 | 0 | 5 | body 0.6 0.5 0.3 0 0 1.0 mirror | minecraft:warden: no arm model, no hand bone (5) |
| wasp | 0 | 5 | 0 | head 0.0 -0.06 0.05 90 0 0.4 hide | tensura:army_wasp: hand bone Right.Hand3 (5) |
| wolf | 0 | 0 | 38 | head 0.0 -0.06 0.05 90 0 0.45 hide | tensura:direwolf: no hand bone (38) |

## Races of class (c)

- `ascension:beholder` (beholder): our body beholder (no hand bone is drawn on)
- `ascension:chaos_dragon` (dragon): our body dragon (no hand bone is drawn on)
- `ascension:corrupted_dragon` (dragon): our body dragon (no hand bone is drawn on)
- `ascension:cursed_dragon` (dragon): our body dragon (no hand bone is drawn on)
- `ascension:death_tyrant` (beholder): our body beholder (no hand bone is drawn on)
- `ascension:demon_dragon_god` (dragon): our body dragon (no hand bone is drawn on)
- `ascension:demonic_dragon` (dragon): our body dragon (no hand bone is drawn on)
- `ascension:gauth` (beholder): our body beholder (no hand bone is drawn on)
- `ascension:gazer` (beholder): our body beholder (no hand bone is drawn on)
- `ascension:mindwitness` (beholder): our body beholder (no hand bone is drawn on)
- `ascension:spectator_gazer` (beholder): our body beholder (no hand bone is drawn on)
- `mysticism:amped_guitar_wolf` (wolf): tensura:direwolf: no hand bone
- `mysticism:ant` (ant): tensura:giant_ant: no hand bone
- `mysticism:antumbra_spirit_wolf` (wolf): tensura:direwolf: no hand bone
- `mysticism:attuned_wyrm` (dragon): our body dragon (no hand bone is drawn on)
- `mysticism:beetle` (insect_other): our body beetle (no hand bone is drawn on)
- `mysticism:black_fang` (wolf): tensura:direwolf: no hand bone
- `mysticism:blazing_scorch_wolf` (wolf): tensura:direwolf: no hand bone
- `mysticism:blue_centipede` (centipede): tensura:evil_centipede: no hand bone
- `mysticism:blue_fang` (wolf): tensura:direwolf: no hand bone
- `mysticism:brown_fang` (wolf): tensura:direwolf: no hand bone
- `mysticism:centipede` (centipede): tensura:evil_centipede: no hand bone
- `mysticism:darkness_fang` (wolf): tensura:direwolf: no hand bone
- `mysticism:direwolf` (wolf): tensura:direwolf: no hand bone
- `mysticism:divine_blue_centipede` (centipede): tensura:evil_centipede: no hand bone
- `mysticism:divine_drone_beetle` (insect_other): our body beetle (no hand bone is drawn on)
- `mysticism:divine_fire_ant` (ant): tensura:giant_ant: no hand bone
- `mysticism:divine_hardshell_ant` (ant): tensura:giant_ant: no hand bone
- `mysticism:divine_lixivant_mantis` (insect_other): our body mantis (no hand bone is drawn on)
- `mysticism:divine_loxodrome_scorpion` (insect_other): our body scorpion (no hand bone is drawn on)
- `mysticism:divine_preying_mantis` (insect_other): our body mantis (no hand bone is drawn on)
- `mysticism:divine_purple_centipede` (centipede): tensura:evil_centipede: no hand bone
- `mysticism:divine_singularity_scorpion` (insect_other): our body scorpion (no hand bone is drawn on)
- `mysticism:divine_stag_beetle` (insect_other): our body beetle (no hand bone is drawn on)
- `mysticism:divine_wolf` (wolf): tensura:direwolf: no hand bone
- `mysticism:divine_yellow_centipede` (centipede): tensura:evil_centipede: no hand bone
- `mysticism:drone_beetle` (insect_other): our body beetle (no hand bone is drawn on)
- `mysticism:enflamed_aberration` (warden): minecraft:warden: no arm model, no hand bone
- `mysticism:fire_ant` (ant): tensura:giant_ant: no hand bone
- `mysticism:frost_wolf` (wolf): tensura:direwolf: no hand bone
- `mysticism:frostcoil_sea_serpent` (dragon): our body dragon (no hand bone is drawn on)
- `mysticism:frostwrought_leviathan` (dragon): tensura:charybdis: no hand bone
- `mysticism:gale_spirit_wolf` (wolf): tensura:direwolf: no hand bone
- `mysticism:glacier_spirit_wolf` (wolf): tensura:direwolf: no hand bone
- `mysticism:greater_glacier_wyrm` (dragon): our body dragon (no hand bone is drawn on)
- `mysticism:greater_pyre_wyrm` (dragon): our body dragon (no hand bone is drawn on)
- `mysticism:green_fang` (wolf): tensura:direwolf: no hand bone
- `mysticism:guitar_wolf` (wolf): tensura:direwolf: no hand bone
- `mysticism:hardshell_ant` (ant): tensura:giant_ant: no hand bone
- `mysticism:lesser_elemental` (spirit): our body wisp (no hand bone is drawn on)
- `mysticism:lesser_glacier_wyrm` (dragon): our body dragon (no hand bone is drawn on)
- `mysticism:lesser_pyre_wyrm` (dragon): our body dragon (no hand bone is drawn on)
- `mysticism:light_fang` (wolf): tensura:direwolf: no hand bone
- `mysticism:lightning_aberration` (warden): minecraft:warden: no arm model, no hand bone
- `mysticism:lixivant_mantis` (insect_other): our body mantis (no hand bone is drawn on)
- `mysticism:loxodrome_scorpion` (insect_other): our body scorpion (no hand bone is drawn on)
- `mysticism:magic_spirit_wolf` (wolf): tensura:direwolf: no hand bone
- `mysticism:mantis` (insect_other): our body mantis (no hand bone is drawn on)
- `mysticism:medium_elemental` (spirit): our body wisp (no hand bone is drawn on)
- `mysticism:molten_spirit_wolf` (wolf): tensura:direwolf: no hand bone
- `mysticism:mountain_spirit_wolf` (wolf): tensura:direwolf: no hand bone
- `mysticism:mystical_black_fang` (wolf): tensura:direwolf: no hand bone
- `mysticism:mystical_blue_fang` (wolf): tensura:direwolf: no hand bone
- `mysticism:mystical_brown_fang` (wolf): tensura:direwolf: no hand bone
- `mysticism:mystical_darkness_fang` (wolf): tensura:direwolf: no hand bone
- `mysticism:mystical_green_fang` (wolf): tensura:direwolf: no hand bone
- `mysticism:mystical_light_fang` (wolf): tensura:direwolf: no hand bone
- `mysticism:mystical_purple_fang` (wolf): tensura:direwolf: no hand bone
- `mysticism:mystical_red_fang` (wolf): tensura:direwolf: no hand bone
- `mysticism:nivalis_frost_wolf` (wolf): tensura:direwolf: no hand bone
- `mysticism:ocean_spirit_wolf` (wolf): tensura:direwolf: no hand bone
- `mysticism:penumbra_spirit_wolf` (wolf): tensura:direwolf: no hand bone
- `mysticism:planet_spirit_wolf` (wolf): tensura:direwolf: no hand bone
- `mysticism:preying_mantis` (insect_other): our body mantis (no hand bone is drawn on)
- `mysticism:purple_centipede` (centipede): tensura:evil_centipede: no hand bone
- `mysticism:purple_fang` (wolf): tensura:direwolf: no hand bone
- `mysticism:reaper_aberration` (warden): minecraft:warden: no arm model, no hand bone
- `mysticism:red_fang` (wolf): tensura:direwolf: no hand bone
- `mysticism:rimeblight_hydra` (dragon): our body dragon (no hand bone is drawn on)
- `mysticism:rimefang_drake` (dragon): our body dragon (no hand bone is drawn on)
- `mysticism:scorch_wolf` (wolf): tensura:direwolf: no hand bone
- `mysticism:scorchtalon_wyvern` (dragon): our body dragon (no hand bone is drawn on)
- `mysticism:scorpion` (insect_other): our body scorpion (no hand bone is drawn on)
- `mysticism:singularity_scorpion` (insect_other): our body scorpion (no hand bone is drawn on)
- `mysticism:soul_aberration` (warden): minecraft:warden: no arm model, no hand bone
- `mysticism:stag_beetle` (insect_other): our body beetle (no hand bone is drawn on)
- `mysticism:star_wolf` (wolf): tensura:direwolf: no hand bone
- `mysticism:storm_spirit_wolf` (wolf): tensura:direwolf: no hand bone
- `mysticism:string_spirit_wolf` (wolf): tensura:direwolf: no hand bone
- `mysticism:sundeity_loong` (dragon): tensura:feathered_serpent: no hand bone
- `mysticism:sunfire_lindwurm` (dragon): our body dragon (no hand bone is drawn on)
- `mysticism:tempest_star_wolf` (wolf): tensura:direwolf: no hand bone
- `mysticism:volcanic_spirit_wolf` (wolf): tensura:direwolf: no hand bone
- `mysticism:warden` (warden): minecraft:warden: no arm model, no hand bone
- `mysticism:yellow_centipede` (centipede): tensura:evil_centipede: no hand bone
- `stextras:divine_wisp` (spirit): our body wisp (no hand bone is drawn on)
- `stextras:wispfolk` (spirit): our body wisp (no hand bone is drawn on)
- `tensura:demon_slime` (slime): tensura:slime: no hand bone
- `tensura:divine_dragon` (dragon): our body dragon (no hand bone is drawn on)
- `tensura:god_slime` (slime): tensura:slime: no hand bone
- `tensura:metal_slime` (slime): tensura:metal_slime: no hand bone
- `tensura:slime` (slime): tensura:slime: no hand bone
- `tensurahorizons:abyss_chimera` (chimera): our body chimera (no hand bone is drawn on)
- `tensurahorizons:adamant_chimera` (chimera): our body chimera (no hand bone is drawn on)
- `tensurahorizons:adamant_colossus` (golem): our body golem (no hand bone is drawn on)
- `tensurahorizons:adaptive_chimeran` (chimera): our body chimera (no hand bone is drawn on)
- `tensurahorizons:ancient_dragon` (dragon): our body dragon (no hand bone is drawn on)
- `tensurahorizons:ancient_nature_spirit` (treant): our body treant (no hand bone is drawn on)
- `tensurahorizons:apex_chimera` (chimera): our body chimera (no hand bone is drawn on)
- `tensurahorizons:arachnid` (spider): our body spider (no hand bone is drawn on)
- `tensurahorizons:arcane_chimera` (chimera): our body chimera (no hand bone is drawn on)
- `tensurahorizons:aspect_dragon` (dragon): our body dragon (no hand bone is drawn on)
- `tensurahorizons:astral_chimera` (chimera): our body chimera (no hand bone is drawn on)
- `tensurahorizons:balanced_dragon` (dragon): our body dragon (no hand bone is drawn on)
- `tensurahorizons:blazing_phoenix` (phoenix): our body phoenix (no hand bone is drawn on)
- `tensurahorizons:brood_sovereign` (spider): our body spider (no hand bone is drawn on)
- `tensurahorizons:calamity_chimera` (chimera): our body chimera (no hand bone is drawn on)
- `tensurahorizons:carapace_chimeran` (chimera): our body chimera (no hand bone is drawn on)
- `tensurahorizons:celestial_dragon` (dragon): our body dragon (no hand bone is drawn on)
- `tensurahorizons:chimera_overlord` (chimera): our body chimera (no hand bone is drawn on)
- `tensurahorizons:chimeran` (chimera): our body chimera (no hand bone is drawn on)
- `tensurahorizons:clay_golem` (golem): our body golem (no hand bone is drawn on)
- `tensurahorizons:coil_guardian` (dragon): our body dragon (no hand bone is drawn on)
- `tensurahorizons:crowned_basilisk` (dragon): tensura:basilisk: no hand bone
- `tensurahorizons:dawn_phoenix` (phoenix): our body phoenix (no hand bone is drawn on)
- `tensurahorizons:divine_automaton` (automaton): our body automaton (no hand bone is drawn on)
- `tensurahorizons:dragon` (dragon): our body dragon (no hand bone is drawn on)
- `tensurahorizons:eclipse_broodmother` (spider): our body spider (no hand bone is drawn on)
- `tensurahorizons:elder_dragon` (dragon): our body dragon (no hand bone is drawn on)
- `tensurahorizons:empyrean_chimera` (chimera): our body chimera (no hand bone is drawn on)
- `tensurahorizons:eternal_behemoth` (dragon): tensura:armorsaurus: no hand bone
- `tensurahorizons:eternal_colossus` (golem): our body golem (no hand bone is drawn on)
- `tensurahorizons:eternal_phoenix` (phoenix): our body phoenix (no hand bone is drawn on)
- `tensurahorizons:ether_chimera` (chimera): our body chimera (no hand bone is drawn on)
- `tensurahorizons:fate_weaver` (spider): our body spider (no hand bone is drawn on)
- `tensurahorizons:feral_chimeran` (chimera): our body chimera (no hand bone is drawn on)
- `tensurahorizons:flame_dragon` (dragon): our body dragon (no hand bone is drawn on)
- `tensurahorizons:frost_dragon` (dragon): our body dragon (no hand bone is drawn on)
- `tensurahorizons:grand_automaton` (automaton): our body automaton (no hand bone is drawn on)
- `tensurahorizons:greater_arachnid` (spider): our body spider (no hand bone is drawn on)
- `tensurahorizons:greater_phoenix` (phoenix): our body phoenix (no hand bone is drawn on)
- `tensurahorizons:greater_slime` (slime): tensura:slime: no hand bone
- `tensurahorizons:greater_wyvern` (dragon): our body dragon (no hand bone is drawn on)
- `tensurahorizons:ice_dragon` (dragon): our body dragon (no hand bone is drawn on)
- `tensurahorizons:inferno_phoenix` (phoenix): our body phoenix (no hand bone is drawn on)
- `tensurahorizons:iron_colossus` (golem): our body golem (no hand bone is drawn on)
- `tensurahorizons:lesser_phoenix` (phoenix): our body phoenix (no hand bone is drawn on)
- `tensurahorizons:lesser_wyvern` (dragon): our body dragon (no hand bone is drawn on)
- `tensurahorizons:leviathan_chimera` (chimera): our body chimera (no hand bone is drawn on)
- `tensurahorizons:lightning_dragon` (dragon): our body dragon (no hand bone is drawn on)
- `tensurahorizons:living_construct` (golem): our body golem (no hand bone is drawn on)
- `tensurahorizons:magic_golem` (golem): our body golem (no hand bone is drawn on)
- `tensurahorizons:mystic_chimeran` (chimera): our body chimera (no hand bone is drawn on)
- `tensurahorizons:phoenix` (phoenix): our body phoenix (no hand bone is drawn on)
- `tensurahorizons:plague_chimera` (chimera): our body chimera (no hand bone is drawn on)
- `tensurahorizons:predator_chimera` (chimera): our body chimera (no hand bone is drawn on)
- `tensurahorizons:primordial_chimera` (chimera): our body chimera (no hand bone is drawn on)
- `tensurahorizons:radiant_phoenix` (phoenix): our body phoenix (no hand bone is drawn on)
- `tensurahorizons:regenerator_chimera` (chimera): our body chimera (no hand bone is drawn on)
- `tensurahorizons:scorch_dragon` (dragon): our body dragon (no hand bone is drawn on)
- `tensurahorizons:siege_chimera` (chimera): our body chimera (no hand bone is drawn on)
- `tensurahorizons:silk_sovereign` (spider): our body spider (no hand bone is drawn on)
- `tensurahorizons:sky_chimera` (chimera): our body chimera (no hand bone is drawn on)
- `tensurahorizons:sky_dragon` (dragon): our body dragon (no hand bone is drawn on)
- `tensurahorizons:solar_phoenix` (phoenix): our body phoenix (no hand bone is drawn on)
- `tensurahorizons:soul_chimera` (chimera): our body chimera (no hand bone is drawn on)
- `tensurahorizons:star_king_dragon` (dragon): our body dragon (no hand bone is drawn on)
- `tensurahorizons:storm_dragon` (dragon): our body dragon (no hand bone is drawn on)
- `tensurahorizons:tempest_chimera` (chimera): our body chimera (no hand bone is drawn on)
- `tensurahorizons:tempest_leviathan` (dragon): tensura:charybdis: no hand bone
- `tensurahorizons:treant` (treant): our body treant (no hand bone is drawn on)
- `tensurahorizons:undying_chimera` (chimera): our body chimera (no hand bone is drawn on)
- `tensurahorizons:venom_chimera` (chimera): our body chimera (no hand bone is drawn on)
- `tensurahorizons:venom_sovereign` (spider): our body spider (no hand bone is drawn on)
- `tensurahorizons:world_serpent` (dragon): tensura:feathered_serpent: no hand bone
- `tensurahorizons:world_tree_guardian` (treant): our body treant (no hand bone is drawn on)

Generated by `python tools/race_forms/held_report.py report`; the bones are in `src/test/resources/fixtures/race_creature_bones.json` (made from the jars by `fixture`).
