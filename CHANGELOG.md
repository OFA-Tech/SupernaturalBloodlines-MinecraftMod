# Changelog

## Unreleased

- **Fixed: the Group tab shows the kind of group you would lead, not only the pack.** A vampire with no clan saw the generic "Groups" icon and page while a werewolf saw the Pack; now the tab, icon and page header of a player in no group are those of the kind they would found: a vampire the Clan ("Your clan", with Invite and Ally working, so a vampire, witch or hunter can found a group from the hub as a typed `/group invite` always could), a witch the Coven, a hunter or a plain human the Brotherhood, a werewolf the Pack, and a hybrid, tribrid or heretic cycle their kinds' icons like a group of several types. Only kinds the server has switched on (and the pack only with Werewolves) count; a player who would lead none keeps the general Groups page, reachable from every kind's page as "How groups work". The page no longer shows a rank you do not hold. Founding by invite already made the right typed group and a leader who changes species already changed it (tests added for both). New rule R476; the hub protocol is unchanged (27). **Not seen in a client:** the tab and icon of each kind for a player in no group, the cycling icon of a hybrid, and the greyed Invite for a plain human.
- **Fixed: Sire's Blood taken from a vampire can be drunk, and the hybrid transition says it began.** A Sire's Blood (taken with a silver blade, and what Elijah's deal gives) is sealed with its source's real kind, and one from a vampire (Klaus, another Original, a vampire player or creature) is drunk exactly like Vampire Blood: a werewolf who drinks Klaus's and then dies starts the hybrid transition, a human who drinks it is marked and turns, and a drink that does nothing is used up. One from a human or a beast is still not drinkable, and every Sire's Blood still works in the Rite of Severance. The tooltip keeps the name and shows no kind. The transition itself was never missing, only silent: a werewolf who drinks blood that starts it is now told that dying with it begins a change, and the death that starts it says the change has begun, how long there is, and that only a doppelgänger's blood finishes it. New rule R475. **Not seen in a client:** the two messages in chat.
- **Changed: the effect shown after drinking vampire blood is called "Vampire Blood in You"** (was "Blood in you"), and says "Vampire blood is in you. If you turn while it lasts, its giver becomes your sire." It still names no kind.
- **Changed: the Ripper gene is a normal gene.** It is the third gene (after the werewolf and doppelgänger genes), so the **Genes page always shows a "Ripper gene" vial**: *Unknown ?* until you discover it (the Rite of Revelation, the first Ripper feed, or a hunter's sense), then *Yes* or *No*; under `gene_visibility = always` your own value shows. **Everyone is rolled once** at `ripper_base_chance` (0.05) at their first login (a saved player never rolled, at the next one), so it is dormant in a human, werewolf, witch or hunter and only wakes in a vampire-like who can carry it, by the same rules as before. A Ripper sire gives a non-carrier who missed one more roll when they are turned, so the whole chance is the higher of `ripper_sire_chance` and the base, never lower. An Original or Original hybrid never carries it (an old roll on one is cleared). The Rite of Revelation now reveals and reports it like the other genes. A Ripper who already knew stays one who knows. Nobody else's gene, and nothing of an undiscovered one, is ever sent to a client or shown by Jade, a profile or the Memory Claws. New rule R474; the vial's colour is a placeholder. **Not seen in a client:** the third vial's look and fit on each page that lists the genes.
- **Fixed: mountain ash joins up like redstone dust, and goes on walls and ceilings.** Dust on the floor is no longer a row of separate pale squares: each line is a thin grey-white trail that joins the lines next to it, climbs one block up a wall that has ash on its top or a wall coat on it, and steps down, with a dot when it stands alone (the same rules as redstone dust, with no power and no redstone particles). Dust used on the side of a block (or the underside of a ceiling) coats that face, like glow lichen; one cell can hold ash on several faces (floor plus walls), each face costs one dust and gives one back, and a face drops off when its block is removed. A cell with ash on any face stops vampires and werewolves the same way, so a doorway or a wall can be sealed with wall pieces that join the floor line. Lines laid before this update load as a floor line and join up the first time they tick. The placer and the Emissary flag stay with the first face laid. New placeholder textures (`tools/art/mountain_ash_line_placeholder.py`) are for your approval. **Not seen in a client:** how the trail, the dot, the wall coat and the climb look, and how placing on walls and ceilings feels.
- **Fixed: White Oak and Mountain Ash trees, blocks and saplings looked wrong.** White oak grew with vanilla oak leaves (biome-tinted, dull olive in a savanna) and a plain pale log; the mountain ash leaves were a solid bright-green square with no gaps. Both trees now have redrawn 16x16 pixel art (silvery-white bark with vertical grain, grey-brown rowan bark with light dashes, ring tops, board-line planks, leaves with see-through gaps, new sapling sprites; rowan leaves carry red berry clusters), made by `tools/art/tree_textures.py` (placeholders for the owner to approve). **New block: White Oak Leaves** (own soft-green leaves, no biome tint, drop the sapling and sticks, in the *Herbs & Blocks* tab and `#minecraft:leaves`). White oak now grows a big branching pale oak; mountain ash a taller, slimmer rowan. Leaf models use `minecraft:block/leaves` with `cutout_mipped`. Not seen in a client: the new art and tree shapes.

- **New, optional: Burnt and Smouldered compat.** Nothing changes without them; neither is required. **Smouldered** (client side only): a hit of Vampirism's sun damage chars the vampire the way fire does, with no flames and no damage (about eight hits give a full char; water, shade and time take it off as Smouldered does; a Sun Ring wearer, a hybrid or anyone the sun does not hurt gets none), and the creature or Mimicry body that stands in for a player shows the player's char. **Burnt**: the Mountain Ash line, Cocoon, Blood Stone, Condensed Magicule and Enchanted's chalk and altar are on its no-burn lists; White Oak logs and planks (one time in four) and ripe wolfsbane crops burn like its wood and crops and leave their ash item where the burn ends (vervain has no ash item, so it is left alone). Builds: Burnt Basic 1.10.5.4 and Smouldered 0.1.1 are compile-only and dev-run only (`-PkeepOnly=burnt,smouldered`, `-PnoBurnt`, `-PnoSmouldered`; Burnt brings Cloth Config 15.0.140); five new CI sets. Design: `docs/superpowers/specs/2026-12-06-burnt-smouldered-design.md`. **Not seen in a client:** how the char looks on a creature body, its embers, the sun char's speed, and a real fire reaching a White Oak log in a world.
- **Changed: four creative tabs of our own hold every item we add.** *SB: Weapons* (White Oak Stake icon), *SB: Relics* (Sun Ring), *SB: Blood & Cures* (Vampire Blood) and *SB: Herbs & Blocks* (Vervain) come after the vanilla tabs, and none of our items is in a vanilla tab any more. Vampire Blood, Doppelgänger Blood, Sire's Blood, the Augustine Syringe, Moonstone, the Cocoon and the Clan Charter (a bare one is dust until a clan's head forges it) were in no tab and now are; the rite pages and Spirit Contracts are in Relics. Klaus's Blood and the old Hybrid's Blood stay out (old saves only). An item of a part or mod that is off is not listed, a tab with no item is not offered, and a tab whose icon item is away shows its first item instead. JEI still hides what no tab lists. Nothing is saved, so no world is affected.

- **New: choose Infinity's own wheel.** With Infinity Stones installed, the Settings page has a **Wheel** choice that replaces the old on/off switch for the stones: *Ours, with the stones* (the default, as before), *Ours, without the stones* (what the old switch did when off: the stones are plain Tensura skills and Infinity's own wheel key and soul-control key come back) and *Infinity's* (our wheel key opens Infinity Stones' own wheel; Infinity's key stays hidden from Controls). It is your own client setting and changes at once, with no restart. An old `infinity_compat_enabled = false` moves to *Ours, without the stones* once; `true` keeps the default.
- **With Infinity's wheel, our powers are reached through the six action slots.** The Loadout tab and page say "Your wheel is Infinity's: fill your slots here." The things that have no slot (Great Sage's voice and panic, arrow type, naming, dodge, the Great Sage menu keys, Vampirism's vision) are not on any wheel then, so the keys our wheel had replaced are given back (with *Hide covered keys* on, and Infinity's soul-control key too). Our tap-or-hold timing does not apply: Infinity's wheel opens on the press and has its own tap.
- **Not seen in a client:** Infinity's wheel opening from our key, the hold-and-release and tap on it (the key it reads is lent ours while it is open), the Settings row, the Loadout line, and the keys coming back in Controls. Infinity Stones is not on the test classpath: only its class shapes are checked, when a copy of the jar is given (`-PinfinityJar`).
- **Fixed: the yellow sun vignette now goes away for a Sun Ring.** Vampirism's sun overlay is skipped for anyone wearing a Sun Ring in any slot (Accessories, Curios, inventory, offhand; bound or not) and for a hybrid, tribrid or Original hybrid; any other vampire keeps it. It no longer depends on Tensura being installed.
- **Changed: the general Groups page lists only the kinds the server has switched on.** A kind shows if its mod is installed and the server has it on (the pack is always on; clan, coven and brotherhood need `groups_enabled` and their own switch), and a hybrid line ("A leader of more than one kind leads one group that is all of them") shows while `multi_type_groups` is on. The group view the hub gets now carries the server's switches (a four-bit mask and one flag, nothing about other players or groups), so the hub protocol is now 27 (was 26). **Update client and server together.**
- **Changed: the Other mods page has two pages.** The description and the list of menus are on the left page, the badges on the right. Each badge is now a 24 px colour icon (placeholder art, pending approval) instead of a letter on a circle.
### race forms (playtest fixes)

- **Fix: the human form is exactly a normal player.** Every race that has one (not only those with the Shrink rite) is 0.6 x 1.8 with eyes at 1.62 in every pose (crouching and swimming as vanilla) and a scale of 1, whatever Tensura's size for the race says; the direwolf in human form was shorter than a player. The true form keeps the race's size.
- **Fix: the Arachne (Tensura Horizons) looks like one creature.** The player's legs are left out and the torso stands on a spider's thorax with the abdomen behind and eight legs on the flanks; the same goes for the serpentfolk and naga (snake body) and the spirits and ghosts (wisp), whose lower bodies the legs used to swing through. Armour on the legs is still drawn. Kumodesu's Arachne is drawn by Kumodesu itself and is unchanged.
- **Fix: the wolf's eyes sit on the face.** They are now a mask drawn over the player's own head (same cubes, same transform), so they follow the head wherever an animation or a face mod puts it, instead of a box in front of it. Punchy! Expressions (nested in Punchy Moves) draws its own face through the skin; Fluid & Foolish is animations only.
- **Not seen in a client:** the arachne, the wolf's eyes with Punchy! Expressions, the human sizes in first person.
Playtest fixes (groups and races). No save format change (the hub protocol is 27: see the Groups page entry above). Rolling back: the old build ignores nothing new; a rank cleared by the new rule is not restored.

- **Fixed: a Direwolf or Beastfolk race you were given did not make you a werewolf.** The race mapping reacted only to a race picked in the reincarnation menu; Tensura's `/tensura race` command (what the playtest used) sets the same race with no menu open, so nothing mapped. A race given either way now gives its kind (R470), unless it is an evolution or one of this mod's own race writes; hunters, vampires and werewolves are left as they are and the rule that keeps undead, daemon and no-blood races out of the werewolves still applies. The Guitar Wolf and Amped Guitar Wolf (Direwolf lines) are in the table now. Without Werewolves a wolf race gives no faction. Setting: the existing `race_map_*` switches.
- **Fixed: the Group tab only showed for werewolves.** It shows for everyone while the species part is on (R471): a human with no group sees "Groups" with a new neutral icon (placeholder art, to be approved) and a page that says what a pack, clan, coven and brotherhood are and which the player fits; a kind whose mod is not installed is left out. A werewolf still sees the Pack page, and a member of another kind of group their group's page.
- **Fixed: a pack rank stayed after leaving the werewolves.** Leaving the werewolf faction (level 0, the Vampirism menu, a cure) clears the rank and the lineage of a player with no wolf species (R472); a world that still holds such a rank is cleaned a tick after login. A True Alpha keeps theirs, dormant, and it is no longer drawn on the Home page while dormant (R473). The old "a cured Alpha ends as an Omega" is gone: they end with no rank.

### pre-release check-up fixes

- **Fixed: a Bloodfiend race pick no longer makes a player with another species a vampire.** An Original (or any species that is not a witch or a siphoner) with no faction who picks an Ascension Bloodfiend race is left as they are, like the Ghoul and wolf picks.
- **Fixed: a broken FoxAblaze hook can no longer let a second player take Raphael.** An owner check that cannot be read counts as "owned" and the learn is refused with the usual "not ready" line; a player who already holds a Raphael is told "not ready" too, instead of silence.
- **Fixed: a shunned witch could join a pack-led group that holds a coven.** The check reads the group's types, not only its main type.
- **Fixed: a group whose every type is switched off no longer takes new members** by invite or accept; it answers with the "switched off" line.
- **Fixed: a desiccated vampire can no longer start a bite from the bite key.** Vampirism's own bite key still starts one, and it drinks nothing.
- **Fixed: giving up while downed after a relog or a restart kills with the blow that downed you** (its damage type and attacker are saved), not a plain kill.
- **Fixed: a released wolf had pack id 0** and shared one hunt board with every other released wolf; each gets its own id.
- **Fixed: the notice of a member released from a group** no longer names the kind or the cause: "You have left this group."
- **Fixed: an Augustine counts as a vampire type for the apex race rule (R103).** The Hero Egg forge says it on the action bar only. An empty Vampirism bottle no longer counts as holding blood.
- **Fixed: the Rite of Severance only clears the custom name when it cleared a Tensura name.**
- **Note: `original_line_death` is on by default** (R122): when an Original dies for good, the line dies with them. Turn it off in the species config to keep the old behaviour.
- **Known gaps (not in this release):** plan 22 Fix 8; plan 23's Appearance and Minions buttons and the keys that are still bound; plan 24's spark profile; boss 17i's super-moon weight; the Beast fleeing from ash; the 20e audit tests. With Accessories alone (no Curios) the worn book slot takes any Modopedia book, not only the Art of Witchcraft. Vampirism's own bite key can still start a bite for a desiccated vampire.

## 0.3.0-beta (2026-12-05)

First beta. Back up worlds before updating: the group and pack save format changed (plan 24) and older builds cannot read it. Server and every client must run the same version (hub protocol changed).

### race cosmetics

- **Changed: every race is drawn as itself.** The 454 races were audited (docs/superpowers/specs/2026-12-05-race-cosmetics-audit.md): wolves, slimes, orcs, undead, centipedes and ants now show their own variant, colour and size; spirits, djinn, giants, golems, dolls, liches, dullahans, arachne, monkeys, frogs, dragonoids and nagas are no longer the Ifrit, the Bone Golem, a skeleton or a fox; kijin, oni, elves, harpies, tengu, beastfolk, merfolk and dragonewts wear their marks. Nine new bodies (dragon, beetle, mantis, scorpion, phoenix, chimera, treant, beholder, wisp) and 45 pieces were made in Blockbench (tools/art/blockbench/). Hitboxes were added for the families whose body is not a player's size. Needs the same mods as before. **Not seen in a client.**

### form animation and config screen

- **Fix: a creature body now animates.** In a race's true form and in a Mimicry form the body walked, jumped and swam as a statue: GeckoLib (every Tensura creature) reads the entity's delta movement to decide whether it is moving, and the hidden copy's was never set. The copy now takes the distance its player covered in the last tick (so it also works for other players, whose own delta is 0 on a client), plus the in-water, fall-flying and fall-distance state.
- **Fix: the mod-list "Config" button works.** It opens NeoForge's configuration screen for the mod's own files (one page per part's file; a part whose mods are absent registers none, so it shows no page).
- **Punchy (Punchy, Punchy Moves, Better Combat):** nothing to configure; a creature body hides the player model, so their third-person player animations are not drawn on it, and first-person hands are untouched.


### Relatively Placed Blocks compat

- **New: optional compat with Olaf's Relatively Placed Blocks** (unofficial NeoForge port 1.0.3, tested). Wolf lichen can share a block space with other small blocks; vervain, wolfsbane and Enchanted's garlic cannot (crops fill their patch, and the garlic hurt reads the block at a vampire's feet). Chalk, the Mountain Ash line, the Cocoon and the altar blocks are kept out by the mod's own rules. No new setting or required mod; design note `docs/superpowers/specs/2026-12-05-orpb-compat-design.md`.
- **Not checked in a client:** how a cluster and the lichen inside it look.

### Jade and JEI

- **New: optional Jade and JEI support** (neither is required; neither is a part, so there is no config key). **JEI** gets information pages for the items whose use is not a recipe (Vampire Blood, Wes's Syringe, the three rings, The Cure, The Elixir, The True Cure, the Vampire Compass, the Hearing Device, Mountain Ash Dust, Vervain, the Cocoon, Condensed Magicule and the six Spirit Contracts), hides the items no creative tab lists (Klaus's Blood, the old Hybrid's Blood, items of a mod that is not there), and, with Enchanted, keeps the rites a player has not learned off Enchanted's rite page until they are learned. **Jade** shows Blood: n / max on a mob to a viewer who is a vampire, and tells the viewer whether their own cocoon form is open.
- **Nothing hidden is shown.** Nothing about a player is ever sent to Jade; the only data on the wire is sb_blood, sb_max and sb_cocoon_open, written through one class that the tests hold to that list; no JEI page names a sire, a gene, a kind of blood or a sealed rite.
- **Build:** Jade 15.10.6 and JEI 19.64.0.455 are compile-only and dev-run only (-PkeepOnly=jade,jei, -PnoJade, -PnoJei); two new CI sets, jade+jei and ll-noJade-noJei. Guide: docs/compat/jade-jei.md; design: docs/superpowers/specs/2026-12-05-jade-jei-design.md.
- **Not checked in a client** (none is in the build): how the Jade lines look, the JEI pages, the item list and the rite page's hide and unhide.
### other mods page

- **Fixed: the Other mods page opens its menus.** Tensura's status, Vampirism's skills and menu, Vampirism's skill tree and Ascension's Codex did nothing; they now open the mod's own screen (or ask the mod's server side for it, as Vampirism's menu and the Horizons journal do) instead of pressing a hidden key, which only a mod that reads keys per tick ever saw. Enchanted's book is on the page too. Each menu is a round badge (the mod's letter on its colour, with the menu's name), grouped by mod; one that cannot open now (no book, Codex not awakened, no faction) is grey and says why.
- **Changed: the page's tab has its own icon** (a puzzle piece), no longer the Settings gear. Placeholder art, drawn by `tools/gen_icons.py` and the phase 2 icon kit.
- **Removed: the round E, T and V (and W) badges under the hub book**, their rail and list rows in the other two looks, and the return-to-hub after Esc. The Other mods page does their job.
- **Not checked in a client** (none is in the build): that each badge opens its screen, how the badges and the new icon look.
### copied abilities

- **New: copied abilities.** A player who holds a Mimicry form now gets what the creature gives: passive **traits** (fire immunity, water breathing, no fall damage, swimming, step height, jump, speed, and the drawbacks sunburn and water sensitivity) and up to two **abilities** (Fire Bolt, Spit, Web Shot, Venom Sting, Acid Touch, Coercion, Flap, Leap, Blink, Flame Aura). Abilities appear on the existing Supernatural slots and the wheel while the form is held and go when it ends; each costs magicules and has a cooldown. What each creature gives is data (`data/<ns>/copied_abilities/*.json`), so a datapack can add an addon's creatures. A race's true form gives nothing.
- **New: skill copying.** With Predator or Gluttony and an analysis skill on, analysing or eating a creature may teach one of its resistance or common skills (10% once per creature type and route, 5,000 magicules, at most 5 per player). Extra, unique and ultimate skills are off by default (settings).
- **New part `copiedAbilities`** (config key `copiedAbilities`; `supernaturalbloodlines-copied_abilities.toml`, Admin section "Copied abilities", 13 settings). It needs Tensura and the `mimicry` and `hud` parts. Part guide: `docs/parts/copied_abilities.md`.
- **Saved worlds:** two new attachments, `copied_state` (private, kept through death) and `copied_view` (synced), registered whether the part is on or off. An older jar drops them as unknown ids.
- **Protocol:** no new channel; the hub protocol is now 26 (new Admin rows). **Update client and server together.**
- **Not checked in a client** (none is in the build): the placeholder icons, how an ability looks in a slot or on the wheel, the look of the Tensura projectiles.
### mimicry

- **New: Mimicry.** Tensura's Predator (mode 3) and Gluttony (mode 2) list Mimicry but only send "Coming Soon". Now a player who owns either and has **eaten a creature with the mist and analysed it** can take its look, hitbox and eye height, pass as it (a mimicked human passes as human, a mimicked monster as that monster; monsters of the same kind leave the player alone) and gain a few physical traits (a small form falls softly, a heavy one is hard to knock back). Black mist soaks damage while the form is held; after it dissolves there is a short cooldown. The creature's abilities are not copied. Villagers' trades and babies are forms of their own. Forms are picked in the new **Mimicry** section of the hub's Appearance panel (search, one button per form, Return) or toggled with the Predator / Gluttony Mimicry key.
- **New part `mimicry`** (config key `mimicry`; `supernaturalbloodlines-mimicry.toml`, Admin section "Mimicry": `enabled`, `cooldown_ticks`, `mist_shield`, `max_forms`, `traits`, `kin_ignore`). It needs Tensura and the `raceForms` part (it reuses its body renderer, hitbox listener, perception seam and panel). Data tags `supernaturalbloodlines:mimic_forbidden` and `mimic_human` can be extended by a datapack. Part guide: `docs/parts/mimicry.md`.
- **Saved worlds:** three new attachments, `mimic_book` and `mimic_state` (private, kept through death) and `mimic_view` (public), registered whether the part is on or off, so a world keeps them while Tensura or the part is away. An older jar drops them as unknown ids.
- **Protocol:** a new optional channel `mimicry` (protocol 1); the hub protocol is now 25 (new Admin rows). **Update client and server together.** A client without the channel shows no Mimicry section.
- **Not checked in a client** (none is in the build): how the copy of a form looks, armor and held items on it, the panel's layout and search field.
### race forms

- **New: race forms.** A Tensura player is drawn as their race (a hidden copy of the creature for families that have one, shared pieces for the rest), reaches a human-like form by the show's route (naming and evolution, Possession into a Bone Golem, Beast Transformation, Kumodesu's Humanification, which now does something) or by a family rite, and switches only from the **Appearance** button of the Profile page (30 seconds between switches). In human form human NPCs (Tensura's Falmuth knights and Hinata) do not take you for a monster and your race's bonuses are 10% lower. Villagers and the Hunter's sense never looked at the race. Needs Tensura; the rites need Enchanted too; Vampirism, Werewolves and Kumodesu are not needed (Werewolves' forms, Vampirism's Disguise and Kumodesu's taratects are not drawn over).
- **New part `raceForms`** (config key `raceForms`; `supernaturalbloodlines-race_forms.toml`, Admin section "Race forms": `enabled`, `switch_cooldown_ticks`, `human_form_penalty`, `feast_hunger_factor`, `ep_<rite>`). Its data is `data/supernaturalbloodlines/race_forms/<mod>.json`, one file per mod (loaded only when the mod is): the 454 races of Tensura, Mysticism, Ascension, Horizons, SlimeThroneExtras and Kumodesu, and ours. A race in no file changes nothing. How an OP adds a race: `docs/parts/race_forms.md`.
- **New: eight family rites** in Enchanted's book (Moon-Bound, Feast, Cocoon, Carved Body, Flesh, Shrinking, Shed Skin, Second Shape; open to all, they refuse the wrong family and say why) and a **Cocoon** block. Catches: Moon-Bound wolves are held in true form from dusk of every full moon to dawn; orcs in human form hunger half as fast again; a Carved Body is lost if its log goes; a Cocoon opens after a night's sleep.
- **Saved worlds:** two new attachments, `race_form` (the public view) and `race_form_state` (private), registered whether the part is on or off, so a world keeps them while Tensura or the part is away. An older jar drops both as unknown ids.
- **Protocol:** a new optional channel `raceforms` (protocol 1); the hub protocol is now 24 and the Admin page lists up to 400 rows. **Update client and server together.** A client without the channel shows no Race form section.
- **Not checked in a client** (none is in the build): how the creature copy and the pieces look, the Appearance panel's layout and preview, first-person hands. The piece textures and the Cocoon texture are **placeholders** from `tools/art/` for the owner's approval; families with no mob (about 80 races) get pieces only. No mixin is added (the hitbox is NeoForge's `EntityEvent.Size`); one access transformer line opens a vanilla walk-animation field.
### batch G: plan 25, Greater Spirit Summoning

- **New: the Rite of Elemental Communion** (Enchanted and Tensura only; no Vampirism). Six rites call Ifrit, Undine, Sylphide, War Gnome, the Greater Light Spirit and the Greater Darkness Spirit into a medium circle, each with its own reagents (one High Quality Magic Crystal in every set), its own condition (day and clear sky; rain or water; height or thunder; underground; noon; a new-moon midnight) and a three-day cooldown per spirit. The spirit is a boss held in a 16-block arena for ten minutes; beat it and it drops its **Spirit Contract**, for the one who called it only. A caster must be a witch type **only when the species part is on**; the EP gate (50,000) takes nothing. The Light and Darkness Spirit are new creatures (Sylphide's and Undine's bodies, stats and EP, with their own texture).
- **New: the Rite of the Hero Egg.** Six contracts on one circle (3000 altar power) make the caster a Hero Egg (Tensura has no egg item; it is a state of the player, and the awakening is Tensura's). The contracts are shown in a grid on the hub's Bloodline page (pack and ender chest). All seven rites are sealed in the book until Finn's Notes are read (every rite is known at login when the species part is off).
- **New settings** (`supernaturalbloodlines-enchanted_tensura.toml`, Admin section "Elemental Communion"): `spirit_communion_enabled`, `_ep_cost`, `_cooldown_days`, `_arena_radius`, `_time_limit_ticks` and one condition toggle per spirit. **New command** `/bloodline spirit reset <player> [spirit]` (OP) and an Admin button.
- **Saved worlds:** the contracts and the cooldowns (`spirit_ready`, a new attachment) are registered whether the part is on or off, so they are kept while Enchanted, Tensura or the part is away and return with it. An older jar drops the contracts and the attachment as an unknown id.
- **Protocol:** the Admin page lists more rows (the cap is raised) and the hub protocol is 23; there are two new creatures and six new items. **Update client and server together.** The required payload protocol (`ModNetwork.PROTOCOL`) is unchanged: the contract grid uses an optional channel.
- **Placeholders:** the six contract icons and the two spirit textures are generated placeholders (`tools/art/spirit_contract_placeholder.py`, `tools/art/spirit_entity_placeholder.py`) until the owner approves real art.
- **Not checked in a client:** the look of the two new spirits and of the grid in the three hub themes (no client in the build); no real Tensura fight beyond the GameTests.
### batch F: plan 24, optimization

- **Saved worlds, the group file:** `supernaturalbloodlines_groups.dat` is now data version 2. The group ids, the group stamps, the marks and the curses are stored as flat number arrays (`ids_v2`, `type_since_v2`, `marks_v2`, `curses_v2`) and a list with no row is no longer written. A world saved by an earlier build loads with every row and is written in the new form at its next save. A group file of 500 busy groups is about 46 KB. The pack file (`supernaturalbloodlines_packs.dat`) only stops writing empty lists; an older build reads it as before.
- **Rolling back:** **an older build cannot read a data version 2 group file**: it finds no `ids`, so every group gets a new id and the votes, charters, contests and cooldowns that hang on the old ids are orphaned. Back up the world before updating; do not go back after the world has been saved by this build. If an older build did save a world, then this build loads the lists the older build wrote and ignores the compact rows it kept as unknown keys, so going forward again is safe.
- **Fix: the 200-tick group sweep no longer deletes rows that belong to a player.** Its deep prune (first built in the earlier optimization commits) removed a timed curse, a Code-breaker row, a consent level, notices, anchors and emissaries of any player who was in no pack; a killer cursed by the Brotherhood is usually in none, and with the row gone nothing lifted the curse. It now forgets only an expired cooldown, a channel meter that has had a whole refill window since it was stored (it is full for any capacity), and the strength, last-seen and joined-at stamps of people in no pack (recorded only for members).
- **Fix: the fight ledger.** The ten one-second buckets that replaced the size-triggered prune forgot a hit by the age of its second, so a hit four seconds old could be forgotten inside its ten-second window (a brother's "who struck whom" answered no), and the aggro and melee rows were never pruned. A second's rows are now pruned only once the whole second is past the window, and only if the row is itself expired; aggro and melee rows are pruned the same way.
- **Removed `TickScheduler`** (nothing used it; the tick listeners keep their own registration, so their order does not change) and the test that only re-implemented its arithmetic. `perfCheck` now runs the tests that bound the cost on real code (the ledger's bounded prune and early deletion, the two save sizes, the hub layout cache): `./gradlew perfCheck`.
- **Not built, on purpose:** the wheel catalogue revision skip (the wheel is built only for a player who has it open, and what it lists changes without any provider changing); the consolidated tick dispatcher; "drop unknown keys" from the group file (that would delete the rows of a type whose mod is missing, so an unknown key is kept and named once in the log). Not measured: the spark profile, tick time and heap rows of the plan (no live server here).
- **No protocol change.**
### batch E: plan 20e, multi-type groups

- **Upgrade note: groups now refuse and release members who fit none of their types.** On the first boot, every member of a clan, coven or brotherhood who fits none of its types (a human in a coven, a vampire in a brotherhood: earlier builds never refused anyone) is removed at the next sweep, 30 seconds after the group is judged, with one notice to them, no ban. Tensura subordinates a clan or brotherhood had bound as pack NPCs are released too. **Before upgrading a world with mixed groups, set `release_unfit_members` (or `join_rules_enabled`) to false** in `supernaturalbloodlines-groups.toml`. Also on first boot a group led by a race with no supernatural kind flips from coven to pack once (one notice, nobody released).
- **One group, several types.** A hybrid or Original hybrid leads a pack and clan, a tribrid a pack, clan and coven, a heretic or a vampire-siphoner a clan and coven, a witch-werewolf a pack and coven, a witch who is also a hunter a coven and brotherhood. A pack takes every kind, a clan vampire-like kinds, a coven witch-like kinds, a brotherhood humans and hunters; a mixed group takes anyone any of its types takes. Each member gets only the perks of the types they fit (a hybrid now fits a clan). A member who stops fitting every type is released quietly. Every type's succession works (the duel, the Game of Kings, the Regent election, the absence heir; the first to move the lead wins). Witch-like Tensura subordinates of coven members join the coven (the tag `coven_subordinates` is empty by default); a clan or brotherhood takes none.
- **Settings** (`supernaturalbloodlines-groups.toml`): `multi_type_groups`, `join_rules_enabled`, `release_unfit_members`, `release_grace_seconds` (30), `coven_npcs_enabled`, `circle_npcs_per_member` (1).
- **Network:** the group view carries the type set, the viewer's fit and a rank mask per member. **Update client and server together** (hub protocol 22).
- **Circle and hub.** A coven subordinate standing within 5.5 blocks of the chalk beside its linked owner (at most `circle_npcs_per_member` each, only in a circle of two or more players) adds to the circle's size for potency and the tier sizes 3 / 7 / 13; it never pays a share, takes strain or the anchor's death penalty. The Group page of a group with several types has a row of type pills (one type's cards at a time; a type you do not fit shows one line), the tab icon cycles through the types (the main only with Reduce motion) and the tab tooltip lists them; a group of one type looks as before.
- **Not done:** the hidden screenshots of the pill row in the three themes were not taken (no client in the build), so its look is unchecked.
- **Rolling back:** set `multi_type_groups` to false for the soft way (every group has only its main type, no row is lost). The rows `type_set` and `type_terms` stay in `supernaturalbloodlines_groups.dat`; an older jar keeps them as unknown keys and reads the `types` row, which is the main type, so a world saved with multi-type data is single-type there: a tribrid-led group is a pack, a heretic-led group a coven; members who fit only a dropped type stay with no perks; the join rules are gone; a Tensura subordinate of any group's member binds as a pack NPC again. Going forward again, a set row that does not hold the stored main type is ignored and re-derived. Back up the world and the groups config before changing builds; an older build can rewrite the config without the new keys. The old `type_lost_grace_seconds` and the draft keys of the superseded design are ignored.
### batch D: plan 23, playtest fixes

- **Race mapping, rebuilt.** A Tensura race picked in the reincarnation menu now gives its kind a tick later, and only if the pick stuck (a refusal by another mod leaves nothing granted). `tensura:ghoul` makes a **Ghoul in transition** (vampire faction level 1 plus the Ghoul flag, no blood given); the direwolf, divine wolf, the spirit, fang, star, tempest, frost and scorch wolves and the four Beastfolk races (`beastfolk`, `beast_lord`, `spirit_beast`, `divine_beast`) make an **Omega, born** (never a rank, Alpha or spark); the Beastfolk line is mapped only for the races that have blood: `spirit_beast` and `divine_beast` are spiritual (bloodless) races, which the existing werewolf rule already refuses, so a pick of one maps nothing; the five Ascension Bloodfiends join the vampires at their level floor and are never lowered. The table is an exact list of ids, not a name pattern. A hunter or a vampire who picks a wolf race gets no kind. (A Ghoul pick still takes a hunter out of the hunters, as any undead race already did.) A witch or a siphoner may take a wolf pick. A Ghoul may now take Tensura's evolution into the vampire line (it ends the Ghoul flag); every other evolution is still refused.
- **New settings** (`supernaturalbloodlines-species_tensura.toml`): `race_map_enabled`, `race_map_ghoul`, `race_map_wolves`, `race_map_beastfolk`, `race_map_login` (all on), next to the older `bloodfiend_to_vampire`, `direwolf_to_werewolf`, `spirit_wolf_to_werewolf`. **New command** `/racemap sync [player]` (OP) and an Admin button. At login, once per race, a player whose race maps and who lacks the kind is mapped with a message; the race is remembered, so a later cure is not undone.
- **One human-like set.** Tensura's `human_like` tag plus the races those evolve into, minus undead, daemon and the vampire line, plus our own human-like races, read when the server starts and after every tag reload (no stale cache). New settings `human_like_dynamic`, `human_like_extra`, `human_like_removed`; new OP command `/humanlike list|add|remove|reset` (and Admin buttons) whose edits are saved with the world (`supernaturalbloodlines_humanlike.dat`; an older jar ignores the file). The species check, the turning's blood check and the groups all read this one set.
- **Keys and menus.** The keys of other mods that our client covers are hidden from Controls on the title screen and on every server (no world or server condition any more). Their menus are buttons on a new hub page **Other mods** (only for mods that are installed and whose key exists), their contextual actions (arrow type, naming, dodge, Great Sage's voice and panic) are in a new **Context** group on the skill wheel (setting `contextual_wheel_actions`), their debug keys are OP toggles on the Admin page that change only your own client, and Vampirism's inventory skill button is hidden in memory while the hub can open the same menu (setting `hide_vampirism_inventory_button`; nothing is saved to its config). Changing a Tensura ability's mode no longer depends on Tensura's own mode keys: hold **Alt** with the slot key for the next mode and **Alt + Shift** for the previous one. Not done: Vampirism's minion-task key and Infinity's soul release stay bound; the Vampirism and Werewolves Appearance and Minions buttons are not on the Other mods page.
- **The Art of Witchcraft can be worn** in the charm slot of Curios or Accessories (that book only; any other Modopedia book is refused) and is drawn at the left hip. The `charm` slot now exists on the player.
- **Rites.** One rule says who is a werewolf for the book and for casting (the Werewolves faction, a wolf lineage or a hybrid species); a Tensura wolf race alone no longer adds the werewolf kind. The Night Watch rite's time window is the one night window of the moon rule (it said 13000 to 23000 beside it).
- **Icons.** Vision has its own (placeholder) icon in the four HUD sizes instead of the unknown picture.
- **Protocol:** the Admin page lists more rows, the hub has one more page and the wheel one more power source. **Update client and server together.**
- **Saved worlds:** the race memory is a new attachment (`race_map_last`) and the human-like edits a new world file; both are ignored by an older jar and kept while a mod is missing.
### batch C: plan 22, dynamic gating

- **New part `enchantedCurses` (Enchanted only).** The Curses of Insanity and Susceptibility and the Sun and Silver poppets no longer need Vampirism: they come with Enchanted alone (the Sun poppet still needs Vampirism, it guards against its sun damage; the Silver poppet still needs Werewolves; the Susceptibility rite still takes a Vampirism blood bottle). The part has its own switch, `parts.enchantedCurses` (default on).
- **Config moved:** the five curse settings (`insanity_enabled`, `insanity_interval_seconds`, `susceptibility_enabled`, `susceptibility_extra_percent`, `susceptibility_max_percent`) are now in `supernaturalbloodlines-enchanted_curses.toml` under `[enchanted_curses]`. Old values in `supernaturalbloodlines-vampirism_enchanted.toml` are not copied; set them again if you changed them. The Admin page section is now "Enchanted curses". **Update client and server together** (the Admin page rows changed).
- **Saved worlds:** a player's curses are kept in every case. With `enchantedCurses` off they are held and come back with it; the item and rite ids are unchanged.
- **The species part needs Vampirism only, and the rites moved to a new part `speciesRites` (Vampirism, Enchanted and the species part).** With Vampirism alone you now get sirelines, hunters, originals, turning, ghouls, downed, Augustines, blood bottles, Force-feed, Rip Heart, Neck Snap, the doppelganger gene, werewolf packs and the Ripper gene; what goes through Enchanted (every species rite, the witch altar bonus and siphoning, the coven circle) comes with `speciesRites`. With Vampirism and Enchanted nothing changes. **With Enchanted alone nothing changes either:** the plan's witches and covens on Enchanted only would need the species runtime without Vampirism, which is a separate, larger change. The four faction rites (Immortality, the Five, Augustine, the Moon) stay with `vampirismEnchanted`: with that part off and `species` on, the Rite of the Five is absent.
- **New switch `parts.speciesRites`** (default on). The Bosses and Evolution Rites parts need it too. **Data packs:** the rites of the species moved to the new part, so a pack that overrides one of them and copies its `part_enabled` condition must now name `speciesRites` instead of `species` (`grep -rl '"part": "species"' data/` lists the files; the 15 rites are `alpha_trial`, `ancestral_calling`, `doppelganger_blood`, `fete_des_benedictions`, `great_harvest`, `hybrid_blood`, `night_watch`, `original_blood`, `rite_of_lineage_awaken`, `rite_of_lineage_reveal`, `rite_of_revelation`, `rite_of_severance`, `rite_of_the_broken_line`, `rite_of_the_imprisoned_original`, `werewolf_brother`).
- **Mixins:** the three Enchanted mixins (witch altar range and rite cost, rite cancel) are now in `supernaturalbloodlines.species_rites.mixins.json`, applied only with `speciesRites`.
- **Saved worlds:** nothing a player carries moved. Learned rites are advancements that are always loaded, so they are kept with `speciesRites` off or Enchanted missing and come back with it. **Update client and server together** (the Admin page has two more part rows and a renamed section).
- **Not done (plan 22 fix 8):** Evolution Rites still need Vampirism: they use the species rite classes, which call into the species runtime.
### batch B2: the Ripper gene

- **A hidden Ripper gene for vampires (R390-R396),** like Stefan and his mother Lily in the show. A plain vampire, an Augustine, a heretic, a hybrid or a tribrid is rolled **once** when they turn: **5%**, or **50%** if their sire is a Ripper (a Ripper sire never lowers the odds). **Originals and Original hybrids never carry it and never pass it.** It follows the sire line (a Ripper sire is known even when offline). The odds are guesses, not the show's.
- **It wakes on the first feed on a human** after turning (not at the turning, and a bottle never wakes it). **Awake,** every feed on a human drains the victim completely and gives you Strength I for 10 seconds, then, when it ends, **Remorse**: Weakness I and Slowness I for 60 seconds (no particles on either, so no one else can read it). A held bite counts as one feed, however many sips it has. A **player** is left at 30% health (`force_feed_health_limit`) when PvP is off and is only killed with PvP on. A hybrid's HUD bite counts as a feed.
- **Three in-game days of feeding only on animals hold it down;** any feed on a human starts the count again. There is no HUD meter and no new HUD element.
- **Only the Ripper is told.** The Rite of Revelation tells its subject in a message of its own; a Hunter of the Five's prey sense tells the Ripper it picks up, once, and tells the hunter nothing. It is not one of the two genes on the Bloodline page and is never in a profile, a Memory Claws snapshot or a packet.
- **Three settings in the species Admin section:** `ripper_enabled` (on), `ripper_base_chance` (0.05) and `ripper_sire_chance` (0.5). Off, nothing is rolled or woken and what players carry stays saved.
- **Saved worlds:** old saves load unchanged. A vampire from before this update is rolled at their next login. A cure puts the gene to sleep and keeps it; it is not rolled again. **Going back to an older build drops the gene** when the world next saves (the older build does not know the field); if you update again, those vampires are rolled **again**, so some carriers change. **Back up the world before going back.**
- **Not changed:** no new item, rite, command, hub page or key; Vampirism's feeding itself is untouched. Not checked in a real client yet.
### batch B: unified blood

- **One bottle of vampire blood: Vampire Blood (R363).** Original's Blood, Hybrid's Blood and Klaus's Blood are replaced by `vampire_blood`. Its tooltip is its name and nothing else, on our bottle and on Vampirism's: the "Common vampire blood" / "Strange blood" lines and the `blood_label` are gone (a common bottle can no longer be told from a secret one by its tooltip). Needs the species part (Vampirism and Enchanted); without them the item is hidden. Placeholder art (a copy of Original's Blood's) until the owner approves new art.
- **Saved worlds keep their bottles (R367).** `original_blood` is a registry alias of `vampire_blood`, so stacks in inventories, chests, shulker boxes, bundles, item frames and on the ground load as Vampire Blood with their seal. **A bare old Original's Blood (no seal; only `/give` or creative made those) becomes common vampire blood.** `hybrid_blood` and `klaus_blood` stay as hidden legacy items and turn into Vampire Blood the first time they are carried, opened in a container, dropped or used: a sealed Hybrid's Blood keeps its seal, a bare one (the first release's rite output) becomes a hybrid's bottle that still cures venom, Klaus's becomes a Klaus-sealed one. Old tooltip labels are stripped the same way.
- **Back up your world before updating.** Rolling back to an older build loses every Vampire Blood bottle (it does not know the item), and may lose a shulker box that holds them.
- **One table for every drink (R364).** `BloodBottleRules.decide(Body, Drink)` decides our bottle, Vampirism's two bottles and a force-feed; one click listener replaces three. Three rule changes: a human already in the turning is **refused** every vampire blood (it used to rename the sire); a werewolf's bottle that does not start the transition is **used up for nothing** instead of kept with a line that named the kind (no free test of the kind); an **empty** Vampirism blood bottle is no longer human blood (R365).
- **Venom and dead lines (R366).** Blood of a hybrid kind cures werewolf venom (it was a separate item) and says "The venom leaves you."; Klaus's Blood still cures; a venomed drinker who drinks any other kind uses the bottle up for nothing, like a werewolf (no refusal that would tell the kind); a bottle of a dead line cures and says "The blood has gone still."
- **Force-feed (R368).** A force-fed target is never told by a refusal what kind the giver is (audit HIGH), and forced blood never ruins a werewolf's transition whatever the giver; a human in the turning is refused with the turning's line; a hybrid giver's blood cures a venomed target; the `give_blood` action has a placeholder icon.
- **Where bottles come from (R369).** Bottle my blood, the blood rites, NPC Original drops and Klaus give Vampire Blood. The Rite of the Moon takes any Vampire Blood. The two Locator rites that took a bottle are one, "Rite of the Locator: Blood" (`rite_of_the_locator_original_blood`); `rite_of_the_locator_hybrid_blood` is removed.
- **The drink warning is gone on purpose.** "Drinking it may harm or change you." and the other tooltip lines are removed (owner decision: the tooltip says only "Vampire Blood"; what a drink does is told when you drink). The effect that shows on the HUD is called "Blood in you" and no longer says it is an Original's. Every Vampire Blood (and the two legacy items) is fire resistant, as Klaus's Blood was: a flag only Klaus's bottle had would tell it apart. A drinker who loses werewolf venom to a hybrid-kind bottle is told "The venom leaves you." whatever else the drink did, and "does nothing" and the dead-line line also go to chat.
- **Not changed:** Doppelganger Blood and Sire's Blood are their own items; no recipe was added.

### batch A: bug fixes

- **Resurrection Ring with Accessories:** a ring (and every other artifact) worn in an Accessories slot is seen again; the Resurrection Ring there saves you and loses a charge, as it does from Curios. Before, nothing in an Accessories slot was ever found. Checked by a GameTest, not yet in a real client.
- **The skill wheel updates while it is open:** cooldowns starting and ending, toggles and powers that come and go reach an open wheel again.
- **Admin page:** "+" or "-" while typing in a number box steps the number you typed, and the box shows the result.
- **A drained mob stays drained:** a Tensura mob you bit dry no longer refills when its chunk reloads.
- **Brothers do not hunt inside claims:** an NPC pack member skips animals inside an Open Parties and Claims claim its owner is not part of.
- **Rite of Mastery:** when another mod fails during the rite, a skill still being learned keeps its progress instead of dropping to zero.
- **Hunter's Mark:** the attack bonus multiplies the base damage (your weapon included) instead of the final value. Existing marks switch over on the next login.
- **Enchanted garlic hurts vampires:** a vampire standing in grown Enchanted garlic takes the garlic effect, as with Vampirism's garlic (needs Vampirism and Enchanted).
- Great Sage 0.0.7 and FoxAblaze 1.0.6 no longer log an "untested version" warning.

### required-mods sweep

Every mod but NeoForge is optional: a feature loads and shows only when the mods it needs are installed.

- **The Cure needs Enchanted.** Without Enchanted it is not there.
- **The creative tab lists only items whose mods are installed.**
- **Admin page:** a row, a section chip and a player setting show only when the mods it needs are installed and its part is on, as the server says. The Debug buttons of a part that is off on the server stay, off, with a line saying why.
- **Saved data of a part that is off stays dormant** and comes back with the part: the species attachments and components, the wolfsbane coating, the apex races, and our Enchanted curses (Magicule Drain, Skill Seal, Insanity, Susceptibility), which Enchanted holds with a stand-in that does nothing and ends at death.
- **Known rites survive a part being off:** the rite advancements carry no load conditions any more.
- **A part that is off because its mod is missing logs a warning at startup:** its items, blocks and entities are removed from a world on its next save, so back up the world before removing a mod (see the README).
- **Hub channel changed: update client and server together** (LadderNet.PROTOCOL 21: the Admin snapshot carries the server's parts and mods). A client and server on different versions show a blank hub.

### Rolling back

Revert the commits, on the client and the server together: the hub channel goes back to protocol 20. A world saved with a part off keeps its dormant curses and rite advancements; an older build drops the curses of an off part on load (Enchanted does not know their ids) and the rite advancements whose conditions fail, as it did before. Back up the world before rolling back with a part off.

### plan 23 PR-1c: skills and HUD

- **The Loadout page lists only what a slot can hold.** Vampirism's Vision is not listed (it is a one-key cycle the wheel runs), and a right click on it in the wheel no longer tries a slot. Bite is offered only to a player who can bite, and the server refuses it to anyone else. A grey row now says on the page why: "Can't use now: <reason>".
- **A slot is freed when its power is gone** (a cure, a faction change, an Alpha who lost the rank): once, with one line on the action bar, and that power is offered again when it comes back. A power you cleared by hand still stays cleared. An old save that put Bite in a human's first slot has it freed.
- **The wheel's Vision entry needs a vision you have unlocked** (Vampirism's vision skills).
- **Pack ring:** a name cut beside its face ("Rim…") is drawn whole under or over the face when it fits there. For a pack's Alpha, "Accept an invitation" in the Tensura detail pane is a second button, not the main one (it still shows only with an invitation waiting).
- Home's kind chip: tested against the server for every way to become a level-1 vampire. The reported "Human" did not reproduce; see the PR.

### Rolling back

Revert the commits. The loadout save format is unchanged; slots freed by the new pass stay empty after a rollback.

### plan 23 PR-1b: rites

- **Every rite refusal now also goes to chat**, once, as well as the action bar, so a refusal is not lost when the bar fades. Successes stay on the action bar. A rite of the werewolves without the Werewolves mod says so. Three vague refusals now name what is missing (a closed evolution rite, the item a binding rite needs, the circle's experience levels).
- **An eclipse counts as a full moon** for every rite that needs one (the Rite of the Moon, the Silver Moon, Immortality, Severance, the Alpha Trial, the Valet Pike, the Frequency, and the evolution and mastery rites below Ultimate), between dusk and dawn.
- **One night for every rite:** the Night Watch now runs from dusk to dawn like the moon rites (12787 to 23215, was 13000 to 23000), and only in the Overworld: in the Nether and the End it refuses with "The Night Watch can only be raised at night (dusk to dawn), in the Overworld." An eclipse counts only at night, in the Overworld, for every rite (the evolution and mastery rites read it the same way now).
- **A rite worked on someone else tells its caster nothing about them** (owner, 2026-11-27): Cleansing Blood, the Silver Moon, Immortality, the Rite of the Five and the binding rites still need no consent, but a refusal about the one on the centre (their faction, an Original's cure, a faction that will not take them) gives the caster only "The rite would change nothing"; the one on the centre hears why.
- **Long refusals are short on the action bar** ("This rite needs a full moon (see chat).") and whole in chat, with "The next full moon is in N days." A request to sneak (to give blood, to accept) stays on the action bar, so bystanders' chat is not filled. The moon calendar's day labels no longer run together in a narrow column, and the one-time "Rites now live in The Art of Witchcraft" line also shows as a toast when a screen is open.
- **The rite texts say what a full moon is** (the moon full, dusk to dawn, the Overworld, an eclipse counts, the moon calendar shows the next), how an eclipse happens, the Moonstone recipe, and which rites need Werewolves. The book is regenerated. The wiki has a "What counts as a full moon" section and the `/time set` behaviour of Enhanced Celestials.

### Rolling back

Nothing is stored: revert the commit.

### plan 23 PR-1a: portraits

- **A player's face sits in a square frame everywhere** (Home, Profile, and the pack, clan, coven and brotherhood rings): the frame is the face plus 4 pixels, its four corner pixels cut, so no corner of the face sticks out of a round ring any more. The faces are 2 px larger inside the same footprint; Home's and Profile's frame no longer starts a pixel left of its column.
- A ring now keeps a pixel between the square frames of two neighbours, so it holds fewer faces at full size than before (for example 11 instead of 14 for 16 px faces on the widest ring): a big pack shows its faces a step smaller sooner, or counts one or two more under "+N more". Ring names keep 4 px of air from a frame and from each other.

### Rolling back

Nothing is stored: revert the commit.

### plan 23 PR-0: proofs

- No player-visible change. New game tests record what the race, human-like, menu and key hooks of the playtest fixes really do (`docs/superpowers/research/plan-23-hooks.md`), and a unit test checks every covered key id against the pack's key list.

### Rolling back

Nothing is stored: revert the commit.

### plan 20d: brotherhoods

- A plain human now leads a Brotherhood rather than a Coven. Founding still requires a hunter unless open founding is enabled. Members stay when a leader changes the group's type.
- The Code's "innocent" is a villager, or a player who did not deliberately damage the killer, or any brother of the killer's brotherhood, in the last 10 real seconds: a melee hit, or a projectile, potion or TNT of their own. Defending a brother does not count when that brother started the fight, and a prey player who started a fight with a brother is not shielded by that brother hitting back. A Hybrid Leap's blow counts like a punch. A willing feed or a skill's check is never a hit. A hit a shield or Resistance soaked up counts, a 0-damage snowball does not, and a hit on a brother's tamed pet counts as a hit on him. Thorns and the attacker's pets do not count. A brother is judged for their killing blow and their tamed pet's kill. A death by fire, lava, a fall, poison or drowning goes to whoever last landed a direct melee hit on the victim in the last 10 seconds; a sweep, TNT or stray arrow does not count. The void, /kill and kill credit alone are not judged. The werewolf spark's innocent kill uses the same hit rule.
- The highest eligible mark takes the lead; a tie keeps the incumbent. Nearby brothers add 3% attack damage each, up to 12%. Shared sight forwards the prey outline, not kills or mark progress.
- Killing an innocent costs part of the mark and starts a Code-breaker day. Three strikes in a week expel and bar a member for seven days; the leader cannot be expelled while leading.
- Killing an unmarked brother can bring the Hunter's Curse to a prey player for 48 real hours or until a Potential awakens. A curse in progress keeps its original end, except that killing a marked brother turns it into the untimed curse. A marked hunter's killer is found the same way (the blow, the pet's owner, or the last direct melee striker for a death by the world), so kill credit alone, the void and /kill neither cost the mark nor curse, and being in the same brotherhood spares no prey killer. Same-group prey killers are cursed too, and a prey player's tamed pet that kills a brother curses its owner; kill credit alone curses nobody. A killer is not cursed if that brotherhood had deliberately damaged them in the last 10 seconds; thorns or pets do not count. When Kol hunts a brother, fitting online brothers get a warning that names only the target.
- The Group page shows the viewer's mark, the First Brother's mark, the Map and the Code. Map and ring art are placeholders; the Map is not a route to the Cure. The attack bonus line reflects the last hub snapshot (requests are limited to once per 20 ticks).
- Sixteen settings are available from the operator-only Admin page. No command rows were added. The optional hub channel moved to protocol **19**: update client and server together.

### Rolling back

Turn `brotherhood_enabled` off to disable founding and perks without deleting rows; timed curses still expire. Before swapping jars, stop the server and back up the world and `supernaturalbloodlines-groups.toml`. A 20c jar preserves the unknown `marks`, `curses` and `code_breakers` rows in `supernaturalbloodlines_groups.dat`; the existing `bans` rows survive too. Human-led groups derive Coven again, with Brotherhood data dormant. A 20c jar (hub protocol 18) does not know the 48-hour deadline, so timed curses never expire after a rollback: let them expire on 20d or apply `HUNTER_CURSE_LIFTED` via `/sb debug` before downgrading. The `CODE_BROKEN` event itself is never saved. An older jar can rewrite the config without the new settings.

### plan 20c: clans

### Added
- **Clans have ranks.** A new member is a **Night Walker**; the head promotes a member to **Day Walker** (`group promote|demote <player>`), or the clock does after 14 real days (`daywalker_days`; 0 means only the head). A demoted member is promoted again only by the head.
- **Shared feeding.** A feed on a living creature gives each clanmate of the feeder within 16 blocks a little blood (10%, at least 1 and at most 2, 4 a minute for each mate). Bottles, blocks and bites between clanmates never share, and a share earns nothing else.
- **The sire-line bonus:** +3% attack for each online clanmate of your sireline within 32 blocks, up to 15%.
- **The Clan Charter** (`clan_charter`, not craftable, in no tab). The head forges it (`group charter forge`; a book and quill and a gold block, a clan of three) and reforges it when it is lost (`group charter reforge`, a day after). Only the clan can pick it up; it cannot be hurt and never despawns.
- **The Game of Kings.** A Day Walker with 7 days in the clan challenges for the Charter (`group challenge`); the head cannot refuse (`group challenge accept`); at the next in-game midnight the online Day Walker or head holding the Charter leads. One contest per clan per 7 days.
- **Exile** (`group exile <player>`): the head removes a member and bars them from that clan for 7 days. A kick has no bar.
- The Group page draws the rank, the Charter card, the contest and two counts for a clan; Home shows a contest as a request card; a clanmate's Profile offers Promote, Demote and Exile.
- 18 new settings in `supernaturalbloodlines-groups.toml` (`groups`), each with an Admin row; `AdminCommands` has seven more rows (`C11` to `C17`, 79 in all).

### Changed
- **The coven-forged Sun Ring is for a Day Walker or the head of a clan** by default (`sun_ring_day_walker_only` is now true for **new** config files; a server that ran the covens build keeps its stored value: set it in the Admin page).
- `HubRequests.Kind` has a new last kind, `CHARTER_CONTEST`.

- **Round 3 panel fixes:** a Charter row's "the head stored it" flag no longer outlives the head who set it (any lead change clears it); the head is told the rule of keeping the Charter on them and staying online until midnight (own `challenged_head` and `contest_started_head` lines); no contest is settled in the first 1200 ticks of a server (downtime cannot hand a win to whoever is there at the start).
- **Round 2 panel fixes:** a head who stores the Charter before a challenge (or in its accept window) forfeits it like one who stores it while it runs; a head who holds it while offline at midnight forfeits it; a party kick cannot remove a contest's challenger or Charter holder; a pending challenge whose challenger left is called off with no cooldown; a dropped Charter in a loaded chunk is seen again, so a long restart does not lose it; the Grimoire's faint rings meet 3:1 as drawn; waits say a unit (`45 s`, `12 min`, `5 h`) and the exile its days and its end; the hub says how many days a "not long enough" or a cooldown refusal lasts, and an invite refused over an exile says how many days remain. The Charter row gains an optional `by_head` flag (older saves read as false).
- **Round 1 panel fixes:** a contest's challenger and Charter holder cannot be removed while it is on; one Day Walker rule everywhere (a member who does not fit a clan is never promoted and never leads); the midnight says why nobody changed and that the cooldown began; a head who stored the Charter forfeits; a head who is away at the accept time is waited for; the exiled hear the days and the end; the Charter scan no longer rewrites and pushes every 2 seconds; a dropped Charter whose entity is gone goes lost; the hub shows why a button is grey, waits while it loads, and the sire-line bonus as a percent only; `charter_forge_cost` can no longer be empty.
- **Upgrade note:** on the first boot with clans on, every Night Walker who has been in a clan for `daywalker_days` (14) real days or more becomes a Day Walker at the next sweep. Set `daywalker_days` to 0 before the first boot to keep promotion in the head's hands.
- **With clans off,** the coven Sun Ring rule (`sun_ring_day_walker_only`) is off too, so a server that switches clans off can still forge the ring.

### Network
**The hub channel changed: update client and server together.** `LadderNet.PROTOCOL` is "18" (a new clan view payload and a new request kind).

### Rolling back
Set `clans_enabled` or `charter_enabled` to false for the soft way: Charters are inert, no shares, no bonus, no contest; ranks and rows are kept. The rows `charters` and `contests` stay in `supernaturalbloodlines_groups.dat`; a 20b jar keeps them as unknown keys; Day Walker rows are 20a's. **Pick every dropped Charter up first** (a dropped one is an item entity a 20b jar removes; the row then says dropped for good until `charter_lost_days` passes and the clan reforges). **The `clan_charter` item does not exist in a 20b jar: held Charters are removed when the world loads there, so before installing 20b put every Charter in a safe place you do not mind losing, or expect to reforge after the roll-forward** (the row still says held; the scan finds nothing, the row goes stored, then lost, and the head reforges). Let every running contest resolve (they end at the next midnight) before swapping jars: a 20b build does not know the row and would leave the head waiting on nothing. With the server stopped, back up the world and `supernaturalbloodlines-groups.toml` before changing builds; a 20b build can rewrite the file without the new keys.

### plan 20b: covens

### Added
- **Covens have a circle.** A coven member standing at a gold chalk opens a circle, calls the rest of the coven and the linked witches **split the cost of a rite**: 70% of the altar's bill (a share in `link_member_share`) and the rite's EP are shared out, so a rite too big for one witch can be worked by a coven. A witch's **channel meter** (3000 power, refilling in 10 minutes) says what she can give before it hurts; each member sets how much she accepts (**Strictly my meter**, **Allow a nosebleed**, **Allow pain**) and nobody can be linked against their will. A larger circle also makes a rite stronger (potency). If the anchor dies while the rite runs, the linked members are hurt.
- **Elders, votes, shunning and a new Regent** (`group elder add|remove`, `group shun`, `group vote yes|no <kind>`, the card names the vote it answers, and the Challenge button naming an Elder).
- **Three grand rites:** the Fete des Benedictions (a circle of 3), Night Watch (7) and the Great Harvest (13), each a rite file with its own items; a coven can cast the same one every 12 hours.
- **Two coven ring rites:** a circle of three forges a Moon Ring for a werewolf of a pack, or a Sun Ring at half the power, bound to whoever stands at the centre.
- **The Rite of Mastery's Ultimate needs a circle of seven** (`mastery_ultimate_circle`; 0 or `link_enabled` off waives it). *This changes the existing rite: a solo caster can no longer do it.*
- The Group page draws a coven's **tier, circle, meter, consent, share, votes and Elder actions**; the Home page shows a circle call and an open vote as cards; a member's Profile offers the Elder and shunning actions. 30 new settings, each on the Admin page.

### Changed
- **No linked mod can block the game any more:** the optional dependencies (Tensura, ManasCore, Vampirism, Werewolves, Enchanted, Curios, GeckoLib) have only a minimum version. A newer one loads with an "untested version" warning instead of stopping the game.
- EP now leaves a player in one place (`RiteEp`), which is what lets a circle split it.
- `AdminCommands` has ten more rows (`C1` to `C10`, 72 in all).

### Network
**The hub channel changed: update client and server together.** `LadderNet.PROTOCOL` is "17" (Home and Group ballots identify the exact proposal, and Group Join identifies the displayed circle call).

### Rolling back
Set `link_enabled` to false: no new circle, every rite is a solo cast and Mastery's Ultimate needs no circle again. Shares already paid are gone (a debt is never saved). Before installing 20a, end all active Night Watches on the 20b build: keep their chalks loaded through dawn and confirm the rites have ended. With the server stopped, back up the world and `supernaturalbloodlines-groups.toml`; restore the saved 20b groups TOML before starting 20b again, since the older build can rewrite it without the new settings. The rows `channel`, `consent`, `votes`, `bans` and `cooldowns` stay in `supernaturalbloodlines_groups.dat`, and a 20a jar keeps them as unknown keys; an Elder rank row stays dormant. The five new rite files (`fete_des_benedictions`, `night_watch`, `great_harvest`, `coven_moon_ring`, `coven_sun_ring`) vanish with their jar.
### skill wheel, phase W5b: Infinity's menus on our wheel

### Added
- **Infinity's own wheel key is covered again: every stone power, menus included, is on our wheel.** The menu powers open Infinity's own screens (his server stays the only authority); our wheel keeps left click = use and right click = slot picker, so his extra clicks sit on other inputs, and each one is a row in the side panel for that power:
  - **Middle click (or Ctrl + Enter)** is his middle click: the destination screen on the Teleport and Spatial Banishment powers (Banishment: choose, then aim at the target), Will Construct's quick slots, the choice menu of Suggestion, Reality Pet, Local Decree, Reality Shatter, Climate Zone and Area Heist.
  - **Shift + click (or Shift + Enter)** is his right click: Will Construct's construct menu; on a choice-menu power the second option is sent at once, with no aiming.
  - The **Teleport GUI**'s plain click (or Enter) opens the destination screen, as his left click does.
- **Pray** is an entry in the Infinity ring while you carry no stone (and are not locked in a Spiritual Gathering): his wheel key prays then, and it is covered now, so the prayer is on our wheel. It sends his own prayer packet.
- The narrator reads the extra inputs of a power after its description; it says that Will Construct's two screens need the mouse. The Ctrl key reads Cmd (Command) on a Mac.
- Notices on the wheel: "No menu on this power" for a middle click with nothing behind it, "Not available right now" when one of his screens could not open (also logged once).

### Fixed
- **Enter no longer confirms his destination screen at once:** a screen of his opened from a key opens when the key is let go, so the held key's repeat never reaches it (its default is the End).
- **If reading his wheel state fails at run time** the compat turns off (one warning) and his wheel key comes back, instead of an empty list with his key covered.
- **Help rows are cut to the side panel** (and "second option" is "2nd option"); a locked power with many help rows drops the lowest priority ones instead of running into the slot row.
- **Shift-click on the Teleport GUI opens its destination screen** (his right click does); a choice-menu power skips the aim on its second option only when it has one.
- **A confirmed aim fires the power that was aimed**, not whatever the stone was cycled to while aiming.
- **The stone entries are built when something they are made of changes** (his powers, our current power per stone, a running channel, a possession), not on every tick: his state is read once per update, not once per power per tick.
- **Names and descriptions of his powers are read again after a language or resource reload.**

### Known limits
- His wheel's favourites (H, then 1 to 4) go with his key; stone powers cannot be slotted on our wheel. Our wheel's quick tap repeats the last power used, stone powers included.

### Network
No payload changed (hud network version stays 4; `LadderNet.PROTOCOL` stays "15").

### Rolling back
Set `infinity_compat_enabled` to false: his wheel key and his own menus work as before. Nothing is saved or migrated.

### skill wheel, phase W5: Infinity Stones on the wheel

### Added
- **Infinity Stones on the skill wheel.** Each stone you carry is one entry in the Infinity Stones ring and its unlocked powers are its modes: left click uses (a switch flips and the wheel stays open, a power that needs aim aims first, a channel starts and the same click stops it), Shift + left click is the second option of a power that has one, Alt + click changes the power, scroll over a power with levels changes the level. **Soul control** is an entry next to the Soul stone while you are possessing something. Everything is read from Infinity Stones by reflection and his server checks every use. Setting `infinity_compat_enabled` (`hud`, default on).
- **Infinity's soul control key moves onto our wheel** while this works (his soul release key stays his own); his wheel key followed in W5b.

### Changed
- The Tensura ring no longer lists Infinity's skills (the stones are in their own ring); with the setting off, or if his mod changes in a way we cannot read (one warning in the log), they are plain Tensura skills again and his own wheel key works again.
- The Alt mode list of a power with many modes shows the three round the current one.

### Known limits
- Turning off Infinity's `soul.regen` clears every effect on the player, ours and other mods' too (a command in his tree). Not fixable from our side; a bug report for his mod is in `docs/superpowers/research/`.

### Rolling back
- Set `infinity_compat_enabled` to false: the stones return to the Tensura ring and his own keys work again. No payload changed (network version stays 4).
### skill wheel, phase W4b: round-2 notes on the screen

### Fixed
- **The side panel's lock box is as tall as what it says**, so a power locked for a one-line reason leaves the description a line more instead of being cut short; the narrator now reads the description after the name and what the power covers.
- **The lock on a cell is the lock sprite's own gold**, checked at 3:1 against each theme's cell (the old unused `lockOnCell` colour, which the sprite never used, is gone).
- **A wheel key bound by scan code** ends its pending press when the window stops being the active one (a release that went to another window never arrives).
- **A resting pointer follows a changed list:** when the catalogue changes under it the cell it is over is looked at again; a focus a key set is never taken back.

### Network
No payload changed (hud network version 4).

### Rolling back
Nothing is saved or migrated; reverting the build restores the old panel.
### plan 21: TVD rites

### Added
- **Rites of the Ward (R300 to R314, R325).** *Rite of the Ward* raises an **area ward** on the altar (`ward_radius`, default 10 blocks each way) and *Rite of the Door Ward* a ward of one **door, trapdoor or gate** within four blocks. A vampire of any kind who is not invited is pushed out with Ashwarden's push and, after `ward_expel_seconds` (5) inside, moved out; a closed door stays shut for them. Werewolves are not blocked (`ward_blocks_werewolves` turns that on). Witch-type casters; whoever sneaks on the circle's centre owns it (a standing player cancels it and everything comes back); **only a non-vampiric owner** can have one. It **falls when its owner dies or becomes a vampire**. Invite with the Path page's *Your ward* card, `/ward invite|uninvite|drop|info`, or by saying **"come in"** / **"get out"** near the ward; withdrawing an invitation throws the vampire out (`ward_expel_on_revoke`). Open Parties and Claims is only asked whether the ground may be built on.
- **Rites of the Locator (R315 to R319, R325).** A witch attunes a **Vampire Compass** to the owner of a taglock, or to whoever a bottle of Original's or Hybrid's Blood was taken from. Its new **third mode** points at the middle of a square around them (`locator_blur`, 32), the tooltip says how far in hundreds of blocks, and the needle spins the same way for every reason they cannot be found. The one looked for is told "Somebody is looking for you." once (`locator_tell_target`), and when it ends. 30 minutes, 2000 blocks, the same dimension.
- **Curse of Insanity and Curse of Susceptibility (R320 to R324).** Built like the two Tensura curses, for **Vampirism and Enchanted** (no Tensura). Insanity: a hallucination every half minute or so (shortens with strength). Susceptibility: 25% more damage per strength level plus one, never more than double; never raises a kill command or the void. Both end at death and sit with the other curses in the book.
- **Settings:** 13 `ward_*` keys in `supernaturalbloodlines-artifacts.toml`, 5 `locator_*` keys in the species file, and a new `supernaturalbloodlines-vampirism_enchanted.toml` (Admin > Vampirism x Enchanted); every one has an Admin row. Four `ward` rows (`W1` to `W4`) in the command table.
- **Book:** *Rite of the Ward*, *Rite of the Locator* (three forms) and the two curses are in the Art of Witchcraft; the *Rite of the Door Ward* has a new category, *Homes*.

### Changed
- `Species.hybridType()` and `Species.witchType()` are the one definition of those groups (the hybrid check in `StatePredicates` left out tribrids; no ladder read it for a tribrid, so nothing changed in play).

### Network
`LadderNet.PROTOCOL` is now `"15"` (main was on 14 after the groups payload; a new optional payload, `ward_view`, carries the viewer's own wards to the Path page). **Update the server and every client together**; a client on 12 and a server on 13 cannot talk, so the hub shows nothing from the server.

### Rolling back
A ward is kept in the world's `supernaturalbloodlines_wards` data and does nothing without the mod; the compass's new components are ignored by 12. **Protocol 15 to 14:** update all sides together.
### plan 20a: the groups base

### Added
- **Groups.** The pack system is now one system for four kinds of group, with the kind taken from the leader: a werewolf or hybrid-type leader leads a **pack**, a vampire a **clan**, a witch, siphoner, heretic or human a **coven**, a hunter a **brotherhood** (first match wins). Clan, coven and brotherhood have **no perks yet** (plans 20b to 20d): here they are a name, a founding gate, a leader title, ranks and a way to pass the lead on.
- **A leader who changes kind changes the type**, and nobody is removed and nothing deleted: what belongs to the old type stays, hidden, and returns if the leader goes back. Every member is told once.
- **Founding gate:** a pack needs an active Alpha (as before), a clan a vampire, a coven a witch, siphoner or heretic, a brotherhood a hunter. `open_founding` lifts it.
- **Commands:** `/group invite|accept|leave|kick|ally ...|info|challenge`, with `/clan`, `/coven`, `/brotherhood` and `/sb group` as the same tree. `/pack` is unchanged. A challenge in anything but a pack answers `wrong_type` until its own plan.
- **Leader absence by type** (7 days): a clan passes to its longest Day Walker who is here, a coven to its longest Elder, a brotherhood to the online member with the highest mark; the old leader stays one rank down.
- **Hub:** the Pack page is the **Group** page: its tab, title, ranks, legend and buttons say the group's own word in all three themes; the wolf-only parts (wolves, Roar, duels, anchor) show only for a pack. The Profile's pack fact is "Group" and names the type. The shared buttons run `/group` when the group is not a pack.
- **Admin page:** section "Groups", 5 settings (`supernaturalbloodlines-groups.toml`: `groups_enabled`, `clans_enabled`, `covens_enabled`, `open_founding`, `max_members`). `AdminEntries` is 206.
- Rules **R240 to R249** in `SPECIES-RULES.md`; wiki page "Groups".

### Changed
- **Without Werewolves** the parts of the pack stack that are not wolf-only now run: last-seen and login notices, the absence rule, the Open Parties and Claims link, alliance protection and the hub's group rows. Before, a coven (or any group) in such a world never noticed its leader was away.
- The hub's shared pack rows (P1 to P10) run as `/group` in a world that has no `/pack`.
- **Hub protocol 14** (was 13): a new server-to-client payload, `group_view` (the viewer's own group only). Update client and server together.

### Fixed (review of this plan)
- `max_members` is checked when somebody joins, not only when invited: two invitations sent at the last seat no longer both get in, and a leader who joins counts the members they bring.
- Without Werewolves a pack is still run: the shared hub buttons always send `/group` (there is no `/pack` there), and a pack's leader is fit when their kind derives a pack, since nobody can be an Alpha.
- Ranks are kept per member and per type: a switch and a switch back restores a Day Walker even if the member was made an Elder meanwhile. Members who come along when two groups merge no longer keep a rank of the group they left.
- The Profile names the person's own group type and shows the pack bonus only for a pack; the empty-state title wraps instead of being cut; every ring name finds a place at GUI scale 4; the leader is not offered Leave; a faction change (joining or leaving the vampires or hunters) switches the group at once.

### Rolling back
Delete `supernaturalbloodlines_groups.dat`. The pack file `supernaturalbloodlines_packs.dat` is never rewritten by this plan, so every pack, member and alliance stays exactly as it was; groups would be seeded again as packs, and the ranks and types of clans, covens and brotherhoods are lost with it (a clan or a coven that had members would come back as a pack of their leader). The hub channel number changed (13 to 14), so update client and server together when going back.

**Open Parties and Claims:** a group is mirrored into its party whenever the link is on. A world that once ran with Werewolves and now runs without it keeps the party records the pack link wrote in `supernaturalbloodlines_packs.dat`; the link now runs without Werewolves and carries on from those records (it was not run at all in such a world before, so a party may have drifted from its group meanwhile and is brought back in step at the next sync).

### Verified
- Unit tests 2,499 pass. The 12-run GameTest matrix passes in every run (1,994 with everything on; 1,456 with `-PnoWerewolves -PnoCurios`; 30 with `-PnoLinkedMods`; 494, 1,871, 1,826, 1,844, 1,984, 1,825, 1,978, 1,667 and 382 for the part-off runs). 16 mutants of the groups rules, all caught.
### plan 19d: the other Tensura addons and the race links

- **Four more evolution rites.** Each is a Unique and needs a full moon. A witch-type performer works it for a consenting target, and it costs 200,000 base Max EP, taken after the learn:
  - **Great Mage** and **King of Curses**, with Ascension installed. Ascension's own switch for each skill still decides.
  - **Butcher**, with Mysticism installed, for a werewolf.
  - **Imitator**, with Slime Throne Extras installed.

  Each rite exists only when its addon is installed. With Mysticism installed, its Soul Energy price still applies to the learn.
- **Race links for the rites.** Ascension's five Bloodfiend races count as vampires, and Mysticism's direwolf and its twelve spirit wolves count as werewolves. This covers who a rite accepts and which rites a player learns, but leaves faction and species alone. A Blood Noble (Ascension's third Bloodfiend tier) or higher is at the vampire apex tier, like a Vampire Lord.
- **Addon undead.** Ascension's lich, elder lich, lich king and undead skeleton follow our undead rules through our own race tag `supernaturalbloodlines:addon_undead`. Tensura's own undead tag is not changed. No other addon puts a race in `tensura:undead`.
- Mysticism 2.2, Slime Throne Extras 2.1, Tensura Horizons 0.31 and Kumo Desu ga 2.0.3 are now tested versions. Other versions load with a warning.
- No network protocol change and no new setting: the rites use the part's existing per-recipe switches.
- **Rolling back:** a granted skill is an ordinary Tensura skill and stays. The rite files and their unlock advancements go away.

### plan 19b: Raphael

- With FoxAblaze installed, learning Great Sage's Raphael redirects to FoxAblaze's, subject to its single-owner rule. The Rite of Raphael stays dormant until Great Sage opens its own road.
- A refused Great Sage evolution can reset the mastery of Great Sage and Degenerate: the redirect attempts to restore missing skills at default mastery.
- Disabling `evolutionRites` removes the redirect and rite. It does not undo prior login conversions. No network protocol change.

### skill wheel, phase W4: the wheel screen

### Added
- **The skill wheel.** Hold G (key `Skill wheel (hold)`, default G, in our key category) and the wheel opens: the mods in the inner ring (Bloodline, Vampirism, Werewolves, Tensura, Infinity Stones, Great Sage: only those that are installed and have a power), Tensura's groups (Skills, Magic, Battlewill) in the middle ring when it has at least two, and the powers of the open group in the outer ring, 12 to a page. Let go of G over a power to use it, or over nothing to keep it open (a click, G or Esc closes it). A tap shorter than `wheel_tap_ms` (default 200) opens nothing and repeats the last power. Left click uses; right click opens the slot picker (our Loadout, or Tensura's active and next preset, saved through Tensura); Alt + click or Alt + scroll cycles a power's mode; scroll turns the page; arrows, Tab and Enter work without a mouse and every state is read to the narrator in words. A held power is released wherever the pointer is, and when the screen closes, loses focus or the player dies. An aimed power closes the wheel and waits for a click at the crosshair (right click, Esc or a tap of G cancels).
- Three looks (Grimoire, Blood Moon, Tensura) in the hub's theme, on the art kit sprites of #81; the wheel follows `reduce_motion`.
- Great Sage's powers (Magic Sense, Assess, Scan, Thought Acceleration, its menu) are on the wheel through its client calls; they appear only when Great Sage allows the player to use it.
- Client settings (hub, Settings page): `wheel_tap_ms` (100 to 500) and `wheel_remember_last` (the tap's power is kept in `config/supernaturalbloodlines-wheel-last.json`).
- The hub's Loadout page offers the powers the wheel offers once the wheel has been opened in the session.
- Development: `-Dsupernaturalbloodlines.devshots=wheel:<look>:<open|alt|page|picker|aim|closed>`.

### Changed
- **Keys that moved onto the wheel are covered while the HUD works** (hidden and unbound, and put back when `hide_covered_keys` is off, `hud_enabled` is off or the server has no HUD channel): Vampirism's action wheel and vision key, Tensura's race-ability key, Great Sage's menu, assess, scan, magic sense and thought acceleration keys, and Infinity Stones' wheel and soul control keys. Great Sage's voice and panic keys and Infinity's soul release are left alone.
- **While the wheel is open every other on-screen layer is hidden**, ours, Vampirism's and Werewolves' overlays, the hotbar, health, chat and boss bars (only the camera overlays and the debug screen stay), through NeoForge's `RenderGuiLayerEvent.Pre`. Tensura draws its status and bars from its own mixin, not a layer, so its public `OverlayHandler.setShouldHudRender` is lowered while the wheel is open and given back as it was.
- The side panel shows the power's own description (Tensura's skill text, Vampirism's and Werewolves' `.desc` lang keys, our actions' notes, our lang file for Great Sage), wrapped and cut with an ellipsis.
- The hub's Loadout page asks the server for the catalogue when the hub opens (it shares one request with the wheel), so it lists the same powers as the wheel without the wheel having been opened.

### Fixed (review of the wheel screen)
- Letting go of G over a toggle or held power no longer leaves a wheel that only Esc can close: the gesture is open until the screen closes, so G again or a click outside closes it.
- A held power started by letting go of G, or by the tap, is pressed and released at once; one started by Enter or Space is released when that key goes up (the mouse still holds it while the button is down).
- Text is worked out once per input, not every frame: wrapped description, help rows, cut names, label widths, strings, slots (once per tick) and ring spans.
- The pointer decides the hot cell only when it moves; a key that moves the focus keeps it until the pointer moves again. The wheel key can be bound to a mouse button.
- The last power is not written again when it did not change; the subtitles stay on while the wheel is open; the lines and the rim read at 3:1 on the bands over a dark or a pale sky; the lock is drawn in the theme's own colour.
- An aimed power is cancelled when the HUD is hidden (F1) or after 20 seconds, with a line on the action bar. The slot picker follows its power across catalogue updates. The narrator no longer fails when a power has a cooldown and no world is loaded, and a power that covers another mod's says so (rule C): under its name in the side panel and in the narration.
### Network
W4 changes no payload (the hud network version is 4, from W2 round 3).

### Rolling back
Turn `hide_covered_keys` or `hud_enabled` off in the hub (Settings) and every covered key is back at once. The saved last power is one small file and can be deleted.
### skill wheel, phase W2: rule C, one entry per duplicated power

### Added
- **One entry for a power that several mods give.** The approved list (`data/supernaturalbloodlines/wheel/overlaps.json`: invisibility, night vision, bat form, flight, regeneration, rage, fear, teleport, sense, appraisal and bite) is shown once on the wheel, as the main side's. The tiers of one Tensura skill (the three regenerations) show only the highest tier owned. Nothing changes in either mod's unlocks, levels, costs or mastery. A skill with several modes is never merged, and no Infinity Stones power is in a group.
- **No stacking, one shared cooldown, from every key.** While one side of such a power is on, the other cannot be turned on from the wheel, our slots, Vampirism's or Werewolves' own keys or Tensura's own keys and screens. Using a side puts every side on **the main side's own cooldown**; a lasting side (rage, invisibility...) starts it when it ends, however it ends (turned off, ran out, death, logout). It survives a relog.
- Config (Admin rows): `wheel_dedup_enabled`, `wheel_stack_guard_enabled`.

### Changed
- **The hud network version is 4 (was 2). Update the server and every client together.** The wheel entry carries the id of its group (3) and a note of what else it covers (4: "Also covers: Vampirism Regeneration, locked while this is on", for the tooltip and the side panel); a client on another version is disconnected.
- The hold bracket for a Tensura skill started from the wheel is now open for every hold, not only for a skill in no slot: a held skill that leaves its slot while it is held is no longer cut off after a second.

### Rolling back
- **Roll the server and every client back together** (the network version goes back to 2). The saved `wheel_clock` is dropped by an older build, which is harmless: it only held a cooldown of at most a few minutes. With both settings off the wheel lists every side and no key is stopped.

### plan 19c: the Rite of the Blood Sovereign

### Added
- **Rite of the Blood Sovereign** (`evolve_blood_sovereign`, only with Ascension installed): on a night of the lunar eclipse a witch-type performer opens the road from **Deus Sanguis to Blood Sovereign** for the consenting target on the circle (or for herself). **Ascension's own requirements stand**, read live from the addon: the game rule `doAscensionUltimate`, Max EP at or above its threshold (5,000,000 by default), a true Hero or true Demon Lord, Deus Sanguis held and mastered, and the wait since the last awakening. It costs an Ultimate Catalyst, a nether star, a spirit of otherwhere and altar power; Deus Sanguis is given up, as the altar does. **It gives no bonus Max EP and no witness share**: those stay the altar's. Learned permanently (`GrantForm.PERMANENT`, remove time -1). Sealed in the book until the player has read Finn's Notes.
- **The rite and the Awakening Altar share one cooldown**: a completed rite writes the altar's own tag, so an awakening by either road makes the other wait.
- **`GrantForm.PERMANENT`** for the recipe data and two probe seams (`enabledIn` for a world switch such as a game rule, `onGranted` for what the addon's own road writes).
- A refusal says nothing about the target to the performer (a human, a hybrid, a vampire with no Deus Sanguis, a target short of EP all read the same); the game rule off closes the rite to the performer only.

### Changed
- Finn's Notes teach the Blood Sovereign too where Ascension is installed (two older tests counted two and four rites; they now follow the rite being there).
- No network version, payload or setting changed (the existing `ultimate_rites_enabled` and `disabled_recipes` govern it).

### Rolling back
- A granted Blood Sovereign is an ordinary Tensura skill and stays; the rite file and its two unlock advancements go away, so nothing is known or sealed. The awakening tag a rite wrote stays on the player and keeps the altar waiting for at most its own cooldown. Nothing to migrate.

### Not verified
- A real eclipse rite with a real Ascension altar next to it on a client (the book entry and the circle look), and Skill Books' price hooks on `ascension:blood_sovereign`.
### plan 19a: the evolution rites engine and the Rite of Mastery

### Added
- **New part `evolutionRites`** (needs Vampirism, Enchanted and Tensura; off by default only if you switch it off; `docs/parts/evolution_rites.md`). A witch-type performer (witch, siphoner, heretic, tribrid) opens a road to a skill that already exists, for the one on the circle who agrees by sneaking, or for herself. Uniques and below need a full-moon night, an Ultimate a lunar eclipse. Nothing is invented, and every refusal about the target is the same one line to the performer.
- **Rite of the Great Sage** (`evolve_great_sage`): Sage, mastered, to Great Sage, through Tensura's own learn (its price and any addon's veto still apply). Sage stays. Costs altar power, rare items and 100,000 base Max EP, spent only after the skill is learned.
- **Rite of Deus Sanguis** (`evolve_deus_sanguis`, only with Ascension installed): a vampire to Ascension's Deus Sanguis, if Ascension's own switch for the skill is on. 200,000 base Max EP.
- **Rite of Mastery** (four rites, one per tier: Common, Extra, Unique, Ultimate): masters the one skill the target has chosen, through the real mastery call, so a skill's own evolution happens. A resistance, which has no mastery, has its learning finished. Refuses (and gives everything back) for a skill that is mastered, lent, of another tier, one of Ascension's System skills, in Rebalanced's retired tag, vetoed by another mod, or when the target cannot pay. One per target every 7 days. Default costs: 100,000 / 300,000 / 750,000 / 2,000,000 base Max EP (a lunar eclipse for the last) and the items of each rite file.
- **Hub: Skills page, Mastery tab** (shown only with the part): choose, clear and show the skill for the rite. `/bloodline mastery`, `/bloodline mastery choose <skill>`, `/bloodline mastery clear`, with Admin rows B11 to B13. No payload changed, so the hub protocol number is the same.
- **Book:** category "Evolution Rites", six sealed entries, unlocked by kind (the three witch kinds; a vampire also learns Deus Sanguis).
- **Admin page:** section "Evolution rites", 15 settings (`supernaturalbloodlines-evolution_rites.toml`) and the part switch. `AdminEntries` is 186.
- **Hub protocol 13** (was 12): the Admin snapshot now holds up to 256 settings rows (was 192; the sum of the plans passed 192). The bytes of a snapshot do not change, but a client that accepts only 192 would refuse a longer one, so server and clients update together. No other payload changed.
- Ascension joins the tested series (`LinkedMods`: `ascension` 1.0, which is what its mods.toml declares for the 3.1.0 file).

### Fixed
- **A performer who left mid-rite no longer lets the target stand in for them** in the Rites of Augustine, Severance, Lineage, Hybrid Blood, Ancestral Calling, Original Blood, the bind-item wards and the two new rites: a rite that asks the target's consent only when performer and target differ used to change an unwilling target. Now it cancels and gives the ingredients back (unless the target IS the performer).

### Changed
- The Rite of Mastery's item counts are config (`mastery_sacrifice_<tier>`, Admin rows); the rite files name only the kinds.
- `RiteUnlocks` and `/bloodline rites` only count rites whose unlock advancements are in the datapacks, so a rite of a part that is off or an addon that is not installed is neither known nor sealed.
- The Rites book list label says "several kinds" for four kinds and "witch types" when a numeral would overflow the line.
- CI runs the GameTests with the part off (`-PpartsOff=evolutionRites`).

### Verified
- Unit tests 2,422 pass. The 13-run GameTest matrix passes in every run (1,944 GameTests with everything on), and so does the same suite with eight real addon jars (Ascension, Great Sage, FoxAblaze, Mysticism, Horizons, Kumo Desu ga, Slime Throne Extras and what they need) and with the pack set; a real dedicated server boots with them and with the part off. 28 mutants, all caught.
- Mysticism charges Soul Energy for every skill learned and vetoes when the player cannot pay: the rite keeps that rule and refuses cleanly (nothing taken).

### plan 18i: Vampirism tweaks

### Added
- **Four optional Vampirism tweaks (R213), all off by default**, COMMON keys in `supernaturalbloodlines-supernatural.toml` with Admin rows: `tweak_sunlight_ignites_vampires` (every time Vampirism's own sun damage hurts a player they are also set on fire for 4 s, so its level gate, grace period, Sun Ring, umbrella and creative all still apply), `tweak_cleansing_altar_disabled` (the cleansing altar refuses its click on the server and on every client, and the server refuses the altar's revert packet from any client, with or without this mod; Vampirism's med chair is untouched), `tweak_hostile_mobs_attack_vampires` (zombies, husks, drowned, zombie villagers, skeletons and strays also attack vampire players) and `tweak_skeletons_attack_werewolves` (skeletons and strays also attack werewolf players; needs Werewolves). The mob switches work at once, also on mobs already loaded, in both directions.
- **Limits:** a client that sends the altar's revert packet with the switch on is refused, but Vampirism's handler still kills a player outside hardcore, so **a cheater dies and stays a vampire**; zombified piglins, wither skeletons, bogged and creepers are unchanged.

### Network
`LadderNet.PROTOCOL` is now `"12"` (the pack moon gift took 11; a new optional payload carries the altar switch to clients). **Update the server and every client together**: a client on another number does not get the hub's data from the server.

### Rolling back
Turning a switch off, or rolling back, puts nothing permanent on a player, and the extra goals are not saved. Burning stops with the fire. **Protocol 12 to 11:** a build on 11 and a client on 12 (or the other way round) have no channel to each other, so the hub shows nothing from the server until both are on the same number; roll back the server and every client together. The old build does not know the four `tweak_*` keys in `supernaturalbloodlines-supernatural.toml` and removes them when it rewrites the file, so after rolling forward again they are back at `false`: set them again.
### plan 18h: staged venom

### Changed
- **Werewolf venom goes through stages (R206).** Mild, then sick, then death. For the first `venom_sick_after_ticks` (4000 of the 12000) the venom is only its 1 damage a pulse that cannot kill. After that the vampire is sick: Nausea and Slowness I are kept up at every pulse, the hallucinations start (every 600 ticks, as before) and a line on the action bar says so once. The last tick still kills a non-Original. Originals keep Weakness II only, with no stages; the Venom Fang's 5 s of Slowness is unchanged. Hybrid's Blood and Klaus's Blood cure it at every stage.
- **Downed and the turning.** Someone who cannot act (down for the turning or a Neck Snap, or in Vampirism's dying state) is spared the sickness, but the last tick is final: it ends the snap or the dying state with their death (no change for the kill itself; now pinned by tests).
- Config (with an Admin row, section `species`): `venom_sick_after_ticks` (0 sick from the start, 12000 never sick; default 4000).

### Fixed
- **The Elixir saves from the venom's last tick.** The kill that backs up the venom's blow now runs only while the venom is still on the player, so an Elixir (which clears every effect) is no longer undone by a second kill (vanilla's invulnerability window usually blocked that kill already; a mod that removes the window made it real). Downed and Vampirism's dying state still die.
- **An infinite venom** (`/effect give ... hybrid_venom infinite`) no longer kills within two seconds: it has no clock, so it pulses as a fresh venom and never reaches the end.
- **The "you feel sick" line** is shown at the first pulse where the sickness actually runs, also for someone who was down at the threshold or who logged in already past it (it is kept per player, not saved, and forgotten when the venom ends). Venom Slowness no longer has particles.

### Migration
A venom that is already running continues in the new stages: the clock is the effect's remaining time, so nothing was stored and nothing is converted. A vampire poisoned 9000 ticks ago is sick the moment they load this build. No network payload changed.

### Rolling back
Rolling back puts the old single stage back: the damage, the hallucinations from the first minute, and death at the end. Nothing is stored, so nothing is left on a player. The old build does not know `venom_sick_after_ticks` in `supernaturalbloodlines-species.toml` and removes the key when it rewrites the file: after rolling forward again it is back at the default (4000), so set your value again.
### pack moon gift

### Added
- **The pack's gift (R96, `hybrid_pack_moon_control`, default on; needs Werewolves).** As in The Originals: while the **current leader** of a pack is a hybrid, an Original hybrid or a tribrid (curse not bound), every **werewolf member** of that pack has moon control, as with a Moon Ring: half forms at will, full forms from Werewolves level 8 (`full_form_level`), and the forced full-moon shift is skipped. It is read from the pack each time, so leaving, a kick, a dissolved pack or the lead passing to someone who is not hybrid-like ends it at once. A hybrid co-Alpha who does not lead gives nothing; Packmates who are no werewolves are not changed. A member who loses it mid-shift keeps the form they are in until the next forced or normal change (as with a Moon Ring taken off).
- **Hub:** the Pack page shows the perk line "Your Alpha's blood frees you from the moon" while you have it (every theme; the server says so in the snapshot). The task "Control your shift under the full moon" follows it like any other control, as with the Moon Ring.
- **Messages:** one line when a member gains the gift and one when they lose it.
- **Admin:** `hybrid_pack_moon_control` has a row under Species.

### Changed (review of the pack gift)
- **The gift does not earn the rung "Controlled" (L-WOL-3a).** That task and the migration ask for the player's own control (Moon Ring, Free Will, an unbound hybrid, an Alpha, an anchor); the gift can be taken away at once, so it never completes the rung (`MoonControl.earned`).
- **A leader away for `absent_leader_days` (7) or more gives no gift** from that moment, before the pack passes the lead on (0 = off).
- **The "lost" line is only sent when the member has no other moon control left.** The "gained" line says what it gives: half forms now, full forms from the configured level (`full_form_level`).
- **The perk line is hidden while `moon_bound_werewolves` is off** (the server does not send it); its colour is tested at 4.5:1 on every theme.
- **The pack index hears the hybrid curse being lifted** (`BloodlineAccess` listeners now see a change of `hybridCurseBound`), and sets its hybrid-like flag before it refreshes the strength.
- **One definition of "hybrid type"** (`Species.hybridType()`), used by the control source, the gift, the ladder predicate and the bloodline rules. The `moon_unbound` predicate used to leave out the tribrid; no ladder read it for a tribrid, so nothing changed in play.

### Network
- The hub snapshot carries one more flag (the gift), so the protocol is **11** (was 10). Clients and servers must match.

### Migration
- The pack index remembers who was hybrid-like when last seen (saved with it, nothing else changes). A pack led by an offline hybrid gives the gift once its leader has logged in after the update.
### skill wheel, phase W1: catalogue and server path

Nothing is drawn yet: this phase is the server half of the skill wheel (`docs/superpowers/specs/2026-11-22-skill-wheel-design.md`). The wheel screen comes in a later phase.

### Added
- **A catalogue of every power a player has**, built on the server when the wheel opens and again only when it changes: ours (Bite and our actions), Vampirism's and Werewolves' unlocked actions, Vampirism's Vision, and Tensura's skills, spells, battlewill arts, passive switches and race ability. Each entry has a kind (instant, toggle, aimed, held), its state (on, cooldown, mode) and, when it cannot be used now, a reason.
- **Four payloads** on the hud channel: `WheelViewPayload` (the wheel opened or closed), `WheelCataloguePayload` (the list, at most 512 entries), `UsePowerPayload` (use a power, or end it) and `SetPowerModePayload` (next or previous mode). The server looks every power up in what the player really has, re-checks it, and gives the same refusal the slot or key would.
- **A cooldown is sent as an end time and its full length**, not as ticks left, so a running cooldown does not make the server resend the list; the client counts down on its own clock. The list is compared as a whole (not by hash code) before it is sent again.
- **Using a Tensura skill that is in no slot.** A small scope on the existing next-preset hook lets the server start (and keep running) the one skill the wheel is using; nothing is parked in a hidden slot. Held skills, arts and spells with a cast time run past Tensura's one-second limit for a skill that is not slotted. Toggles are flipped through Tensura's own toggle, so they never need a slot.
- **Modes from the wheel.** A Tensura skill in a slot changes mode through Tensura's own slot mode (every slot holding it); a skill in no slot keeps its mode in a new saved value (`wheel_modes`).
- **Covered-key ids for the wheel** (Vampirism's action wheel and vision key, Tensura's race-ability key, Great Sage's menu, assess, scan, magic sense and thought acceleration keys, Infinity's wheel and soul control keys). They are **not covered yet**: nothing is covered until a build has a wheel screen, so no player is left with a hidden key and no way to use it.
- Config (all with Admin rows): `wheel_enabled`, `wheel_catalogue_interval_ticks`, `wheel_unslotted_tensura`.

### Changed
- **The hud network version is 2. Update the server and every client together.** The payload registrar checks the version when a player joins, so a client on the old version is disconnected by a server on the new one (and the other way round); there is no half-working state to fall back to. The channel is optional only in the sense that a side that lacks it altogether (the hud part is off, or the mod is not there) still connects, and then nothing is sent to it and none of its keys is covered; a side that has it with another version does not.
- The "cannot act" rule (a player who is downed, snapped, dying, asleep, dead or a spectator) is one shared function for the slots and the wheel; the slots behave as before.

### Rolling back
- **Roll the server and every client back together** (the network version goes back to 1; a mixed pair cannot connect). The saved `wheel_modes` value is dropped by an older build, which is harmless: it only held the mode of a Tensura skill that was in no slot. With `wheel_enabled = false` the wheel's server side answers an empty list and refuses every use, and the six slots are untouched.

### art: the plan 18 icons
### plan 18g: the Cursed White Oak Ash Dagger

### Changed
- **R33: the plain White Oak Ash Dagger no longer desiccates an Original hybrid.** It still desiccates an Original. A new item, the **Cursed White Oak Ash Dagger**, desiccates both. The two blades hit the same (2 damage, same speed), cost the wielder the same backlash, lodge for the same 30 minutes and drop as the stack that was used.
- **No oracle:** a miss looks the same for everyone the dagger does not lodge in (the blow lands, the supernatural wielder takes the backlash, the dagger is kept, the wielder, a player too, is sent nothing), so a plain dagger that "does nothing" does not tell an Original hybrid from a human or a vampire; a lodge tells only what the rules make public.
- Each dagger has a grey tooltip line ("Lodges in an Original" / "Lodges in an Original or an Original hybrid"). The Cursed one does not burn.
- **NPC Original bosses (Klaus and the others) count a dagger only in a player's hand.** A mob holding one (a zombie) no longer desiccates a boss, which used to send the reward to nobody. Player Originals are unchanged.

### Added
- **Rite of the Cursed Dagger (R205, `cursed_dagger`).** A White Oak Ash Dagger, 2 white oak ash and an echo shard in a medium circle of ritual chalk (20,000 power) make a Cursed White Oak Ash Dagger. It is the only way to get one (no recipe, no loot; it is in the creative tab). The rite acts on nobody, so nothing needs a consent. Its book entry is sealed ("Unlocked by becoming a witch, a siphoner or a tribrid") and opens with the rite's unlock like the others. Needs the artifacts and species parts.
- Placeholder art: the Cursed dagger is a purple tint of the plain dagger's textures and models (note for Fable in `art/items/CURSED_DAGGER.md`). No new setting, so no new Admin row.

### Migration
- Plain daggers keep working on Originals and are **not converted**. A plain dagger already lodged in an Original hybrid stays lodged until it is pulled, runs out (30 minutes) or the player dies. Players who relied on the plain dagger against an Original hybrid now need the rite. NPC Original fights (Klaus, Mikael, Rebekah, Elijah, Kol, Finn) are unchanged for players: either dagger works on them (a mob's dagger no longer does, see above). No payload or save format changed (no network bump); a world saved with a Cursed dagger and rolled back to an older build loses the item (unknown item ids are dropped) and a Cursed dagger lodged in a player vanishes from them.

### UI overhaul phase 6: boss bars

- The nine bosses draw their own boss bar on the art kit, in the look of the hub's theme: a card with a portrait for each form, a name plate, the health bar with ticks, the health in numbers and the form chips (Klaus, Deucalion and Peter: HUMAN, SHIFTING, BEAST; the Beast of Gevaudan: HOST, BEAST, SPIRIT). The bar is one row, one card tall: the boss you hit last (else the nearest) is the full card and every other boss is a small token beside it with a health ring and a form mark, with a "+N" token when the width runs out. Narration and tooltips list every boss. Another mod's bar stays vanilla and starts under the row at every GUI scale, unless it came before ours in the overlay (then it stays above, and the row follows it); the row stays clear of the Tensura/Vampirism status corner.
- Network: the bosses part's payload version goes from "1" to "2", so **the server and every client must update together** (and roll back together): a client with the old bosses part is refused at login because the versions differ. A client with no bosses part at all still joins and keeps the vanilla bar. Two server-to-client payloads (`boss_bar_info`: the boss, its form chips, its health and its entity id; `boss_hit`: you have just hit this boss) are sent only to a player whose connection has their channel.
- `reduce_motion` also covers the bar: no health easing, no pulse on the shifting fill, no flash on the portrait seam.
- One access transformer line makes `BossHealthOverlay.events` public; the mod only reads it.
- Tensura's Path pane lists every task of the next step: one line each when the pane is short, and "+N more tasks" for the rest. A label on a kit button or surface reads on the pack's own picture, so a recoloured pack keeps its 4.5:1.
- The Grimoire's boss name plate has seven rows of leather for its text (the brass lines inside it were removed). The health on a card is rounded up (a boss that is alive never reads 0) and grouped by the player's language. A boss's card is taken from a player who changes dimension or logs out.

### plan 18f: Force-feed my blood

### Added
- **Force-feed my blood (R208).** A HUD / hub Slots action for **every vampire type** (whoever the mod counts as vampiric: plain vampires, a Ghoul as with Bottle my blood, hybrids, heretics, Originals, Augustines; no skill): put your blood in the player you look at. It does what a bottle of your kind does to them (a human is marked with vampire blood for `vampire_blood_ticks`; a werewolf follows the existing rules, so one in the transition goes unstable). **A sneaking target accepts** at any health, and is told so ("you accepted it by sneaking": **do not sneak near a vampire you do not trust**). Anyone else needs **PvP on** and to be **down** or at or under `force_feed_health_limit` (30%) of their health. Consent is checked before **vervain**, which blocks even a willing target, and a **claim, duel or protection** blocks it (asked as a blow, never as a click). **Blood forced on someone who did not accept it never names a sire:** an Original's forced blood marks a human as common vampire blood, leaves a player in the turning with the pending sire they had, and does not start or hold a werewolf's transition; only an accepted drink does. The giver hears the same "You give X your blood" line and starts the same cooldown (`give_blood_cooldown_seconds`, 120) **whatever the blood did**, and **every refusal after a target is found costs that cooldown too**, so it cannot be used to find out who is human, protected or carrying vervain. The target is told who gave it (an Original's name only as the "unknown Original" line until they know that line), then what is in them.
- **The blood's gifts (R207): Regeneration II for 90 seconds from the drink, once per `vampire_blood_regen_cooldown_seconds` (600), and a slower hunger for the whole 20-minute window.** This applies to **anyone the vampire blood marks, a plain Vampirism blood bottle included, not only to a forced feed**. Drinking more inside the ten minutes marks you again but does not renew the Regeneration. `vampire_blood_buff_enabled` (default on) turns both gifts off; the blood still marks.
- Config (all with Admin rows): `give_blood_cooldown_seconds` (120), `force_feed_health_limit` (0.30), `vampire_blood_buff_enabled` (true), `vampire_blood_regen_cooldown_seconds` (600).

### Changed
- `TargetChecks` (Rip Heart, Neck Snap) is public so the blood action can reuse it; `BiteProtection` has a victim-only guard (`registerVictim`) that vervain registers. The marked messages list the perks.
- **Known limit:** a claim mod that guards a player only through an interaction event (not the attack event) would not be asked.

### Network
- No payload changed: **no network version bump** (the action lists on the server and the hub from the installed `ExtraActions`).

### Rolling back
- The four config keys are ignored by an older build. A marked player keeps the `vampireBloodUntil` they already had (the same saved field as before) and simply loses the gifts. The action disappears from the Slots tab; a slot that held it is empty. The Regeneration clock is one extra entry in `action_ready`, which an older build ignores.

### Art needed
- `textures/gui/hud/give_blood.png` for Fable 5.2 (the action uses `unknown.png` until then).

### UI overhaul phase 7: transformation animations

### Added
- **Klaus, Deucalion, Peter Hale and the Beast of Gevaudan change body in a 2 second morph** (R161). For the first second the man bends (a pose table per boss, anticipation, a hunch that is not mirrored, a held breath) with a growl, dust climbing his body and two bone cracks; at the midpoint the wolf arrives (the same body swap as before, hidden by smoke) and plays a new `shift_in` clip, landing on its forepaws at 0.6 s with a puff of dust; then the howl clip plays, re-timed to 2.2 s. Everything is drawn from the form and ticks the server already syncs, and the shift itself (2 s, swap at 20, the same 64 tick howl) did not change.
- **The Beast changes like the others.** The Host becomes the Beast in a shift of its own instead of at once: a man in the tricorn for a second, then the wolf. It stands still and cannot Roar while it changes, can be hit all the time, and a Beast from an old save or `/summon` is whole as before. Its boss bar shows the Host chip for the man, the Beast from the swap and the Spirit when it falls; the three men's bars show Shifting from tick 0 and Beast from tick 40.
- `shift_out` is authored for Klaus, Deucalion and Peter and wired to nothing.
- Dev only: `-Dsupernaturalbloodlines.devshots.bosses=morph:<boss>` for hidden stills and clips of each morph.

### Changed
- The man's pose can lean up to 45 degrees: a lean about the shoulder carries the hips back and up (`ManPoseTable.hipShiftZ`, `hipLift`) and the legs go with them, so the body is not torn at the waist (the old limit was about 14).
- A boss cannot step or strike while he shifts, even with a target in front of him (`isImmobile`, which also stops every goal); the Beast cannot Roar while it changes or howls (to tick 84); a dying body is not counted or swapped; the shake at the swap is a damage event (the old entity event 2 does nothing on 1.21.1); a pose table is clamped to a body between 0.1 and 3 times and a squat of 2 blocks.
- Deucalion's `drop_to_fours` and Peter's `rise_up` clips are gone: `shift_in` replaces them. Reduce motion is not read by any of this (it is for the interface only), and player werewolf forms are the Werewolves mod's and are not drawn by us.

### Network
- **The network protocol is bumped from "1" to "2"** (`ModNetwork.PROTOCOL`), so a client of an older build is refused at login by NeoForge's version check, with its own screen. No payload changed, but the Beast has two more synced entity data entries (`FORM` and `SHIFT_TICKS`), and entity data ids are positional: an old client that is given an id it does not have reads past the end of its table and is kicked with an error nobody can read. **Update the server and every client together.**

### Rolling back
- Reverting the PR restores the old shift. Saves are fine: the Beast's `form` and `shift_ticks` tags are optional and ignored by the old build, and a Beast saved mid-change comes back a whole Beast. **A Beast saved during its first second still carries the Host's tricorn in its head slot** (it comes off at the swap, and on any load after the swap); the old build does not know the swap, so it keeps the hat on a wolf until the Beast is killed or collapses (the hat is never dropped: its drop chance is 0). Going back also puts the protocol back to "1".
### UI overhaul phase 8: logo, mod icon, store art

### Added
- **The mod icon is in the mod list.** `logoFile="logo.png"` (the 64 px "Drop" logo: a blood drop with the moon cut in, inside a red corona) and `logoBlur=false`, so the pixel art is drawn with hard edges. `pack.png` is the same picture.
- **Store art in `docs/store/`**, made by `docs/store/build.py` from the hand-drawn logo at whole-number sizes only (nearest neighbour; nothing redrawn or generated): `avatar.png` (512 x 512, the CurseForge project avatar: square, at least 400 x 400), `banner.png` (1536 x 432, the logo lockup as drawn) and `readme-header.png` (672 x 204). CurseForge states no size for a header banner, so the banner is a plain wide picture.
- The README and the wiki home start with the logo.

### Changed
- No in-game drawing changed: the design doc asks for the logo in the mod list and the store, not in the hub.

### plan 18e: Hybrid Leap

### Added
- **Hybrid Leap (R212, skill S-HYB-3, 1 SP).** A HUD action for the Hybrid and the Original hybrid (rung 3 of their trees): throw yourself at the creature you are looking at, up to `hybrid_leap_range` (12, at most 16) blocks away, from the ground only. If you reach it (and still see it) you strike it for `hybrid_leap_damage` (6, half hearts) and weaken it for `hybrid_leap_weakness_ticks` (100). It is an ordinary attack, so PvP, claims, duels, armour and totems apply, and an Original is hurt like anyone. It needs no werewolf form. The fall of the landing is eased for a moment (the first 8 blocks only). A refusal about the target says only that it cannot be done, whoever the target is, and costs nothing; a refusal about the leaper (riding, in the water, already leaping, not on the ground) says so; the cooldown is `hybrid_leap_cooldown_seconds` (20). Config (all with Admin rows): `hybrid_leap_range`, `hybrid_leap_damage`, `hybrid_leap_weakness_ticks`, `hybrid_leap_cooldown_seconds`.
- **The leap and the sprint-leap share one guard.** Jump while sprinting (Werewolves' own leap, R212) does not arm for 20 ticks after a Hybrid Leap is asked for. The Settings note for it says the two are separate.
- Slot actions can name a target farther than the bite reach (`ExtraActions.Action.targetReach`, `HudTargets.resolve(player, id, reach)`); every older action is untouched.

### Hardened
- **The server's PvP switch is asked directly** by every targeted skill (`TargetChecks.mayAttack`: Neck Snap, Rip Heart, Hybrid Leap). A real player's own `canHarmPlayer` already refuses with PvP off, so this is defence in depth for a player type that does not (the damage probe is an event, which never asks the switch). Nothing was exploitable before.

### Changed
- **The Hybrid's and the Original hybrid's first ladder rungs pay 1 SP more** (L-HYB-1 3, L-OHY-1 5), so that their trees, with the new skill, stay within 80% to 110% of what their ladders pay (24 of 22 and 27 of 25). Hybrid Leap costs 1 SP because no ladder can pay more than 25 SP and the Original hybrid's tree was already 26. Nothing already earned moves; a rung not yet claimed pays the new amount.

### Network
- No payload changed (the trigger carries the same target id), so no network version is bumped. The longer aim is a client choice: an old client keeps naming the 3-block target, and the server answers it with `no_target` or `too_far`, never a wrong blow.

### Migration
- No existing player changes. Rolled back to an older build the skill stays in the skills list, dormant.

### art: the plan 18 icons

### Changed
- **Rip Heart, Neck Snap, Bottle my blood, Garlic Ward and Blessed Skin have their own pictures** (the heart in a clawed hand, a head knocked off its neck, an open bottle filling with blood, a garlic bulb behind a shield, holy water under a halo) instead of a letter on a tile, the unknown rune or another skill's icon. One picture for a skill and its HUD action, drawn at 32 px for the hub and at 16 px for the slots (with the pale outline of the other slot icons). Hybrid Leap's picture (`s-hyb-3`, `hybrid_leap`) is in the kit for plan 18e.
- **Wes's Syringe** has its own item picture, and in the hand it is that picture (it was the bottle of Hybrid's Blood). The **Snapped** effect has its own icon (it was Shocked's).
- The icons come from `docs/superpowers/design/ui-overhaul/phase2/src/icons.py` (`build.py icons`), which now also writes the HUD's pale-outlined copies; the contact sheet is `docs/superpowers/design/art-icons/contact-sheet.png`.

### plan 18d: Rip Heart and Neck Snap

### Added
- **Rip Heart (R204, skill S-VAM-8, 2 SP).** A HUD action for every vampire-like (rung 4 of the tree for all seven vampiric types; the two Tensura rungs stay untouched): tear the heart out of the creature you look at, if it has `rip_heart_health` (default 10, half hearts) health or less. It is final (the Elixir, the Resurrection Ring and a Totem do not take it back, **nor does any other mod's revive**: whatever cancels the death event is overridden, though its own side effects, a charge or a teleport, still happen) and reaches a downed, dying or snapped target. An **Original is never killed by it, and neither is a boss**; the user gets the same "You tear into X" line and the same cooldown (`rip_heart_cooldown_seconds`, default 60) as for anyone, so nobody learns what the target is. A target that is too strong, a claim, PvP off, a creative player: one refusal line, no cooldown.
- **Neck Snap (R214, skill S-VAM-9, 2 SP).** A HUD action: break the neck of the creature you look at. A vampire-type (a vampire, an Augustine, a hybrid, an Original) lies as if dead and wakes on its own with the health it had; a mortal at or under `neck_snap_kill_health` (10) dies, a healthier one staggers (Slowness III and Weakness). A boss is not moved. The four wake times default to 60 s each (`neck_snap_*_seconds`), so how long a target lies down does not say what it is; the snapper gets the same line and cooldown (`neck_snap_cooldown_seconds`, 60, never shorter than the longest wake time) for every result. A snapped Original is open to white oak and a heart-rip for the time it lies (a plain Neck Snap on an Original exposes it, and says so to its line, like a downed Original).
- **The snapped state:** a player lies in the dying screen with a "Look around" button only (no Give up) and wakes at the health they had; a creature gets the new effect `snapped` (held by a transient modifier that is never saved). Bosses of the `bosses` part are in the new entity tag `supernaturalbloodlines:snap_immune`.
- **Extra actions have a target.** `ExtraActions.Action.trigger(player, target)` is given the creature the crosshair named (resolved on the server: same level, alive, in reach, in sight). Old actions are untouched. No extra action runs for a player who is downed, snapped or in Vampirism's dying state.
- Config (all with Admin rows): `rip_heart_health`, `rip_heart_cooldown_seconds`, `neck_snap_cooldown_seconds` (60), `neck_snap_grace_seconds`, `neck_snap_kill_health`, `neck_snap_stagger_ticks`, `neck_snap_vampire_seconds`, `neck_snap_augustine_seconds`, `neck_snap_hybrid_seconds`, `neck_snap_original_seconds`.

### Changed
- **Five ladders pay more SP** (heretic +1, original +3, original hybrid +3, hybrid +3, tribrid +2, spread over their rungs 1 to 5) so the two new skills fit the balance rule that a tree costs 80% to 110% of what its ladder pays. The plain vampire's and the Augustine's ladders are unchanged (their trees grow by 4 SP and fit). SP already earned is not touched; a rung not yet claimed pays the new amount.

### Fixed (review of plan 18d)
- **A snapped, downed or Vampirism-dying player can do nothing**, not even with Vampirism's and Werewolves' own keys (their action event is cancelled); everything they had going ends (a bat form, flying, a bite that is running): `ActionService.trigger` asks `ExtraActions.blocked` first, for every slot (Bite and the faction actions too, not only the extra ones). The blocker is registered by `Downed`, not by Rip Heart, so it also holds when the player has neither skill. A release still ends a held key.
- **No stun-lock.** When a snap ends (a player wakes, a creature's effect runs out or is removed) the same one cannot be snapped again for `neck_snap_grace_seconds` (default 30, Admin row, saved so a logout does not end it). The refusal is the same one as for every other reason. The Neck Snap cooldown is never shorter than the longest of the four wake times (a snap cannot be renewed while it lasts); the config comment and the Admin row say so.
- **A hit does not protect from Rip Heart (and does not tell an Original apart).** `rip_heart` and `neck_snap` are in `#minecraft:bypasses_cooldown`: before this, a target that had just been hit (i-frames) refused the heart-rip while an Original, which is never hurt, answered "done".
- **Vampirism's dying state:** Rip Heart kills a vampire who is in it (final), spares an Original there with the same line and cooldown, and finishes a vampire whose death Vampirism would only now catch (it used to leave them in the dying state). Neck Snap on a player in the dying state is refused. A user in the dying state gets "cannot act".
- **Probes leave no trace.** Asking "would this hit be allowed?" posts a real incoming-damage event while `DamageProbe` is active; our listeners that count a blow, desiccate an NPC Original, mark an attacker or count a Pike hit return early. The no-effect branch of Rip Heart probes with a tiny amount, not a lethal one. **Other mods see a pre-damage event of that amount that never lands.**
- **No more saved `NoAI`, and no saved hold.** A snapped creature is held by a **transient** speed modifier (an effect's own attribute templates are permanent modifiers, which are saved, so they are not used): added with the effect, put back when the creature joins a level again, taken away when the effect ends. Each tick its horizontal and upward movement is zeroed and its navigation stopped; it cannot take a target or teleport, nothing it strikes with lands, and milk does not cure it. Nothing is written on the creature that an older build or a lost effect could leave behind, and a creature that already had no AI keeps exactly what it had.
- **Waking from a snap** has the same safety as the turning's wake-up (fire out, air back, 5 s of Resistance, out of lava) and says "You wake." in chat as well.
- **A heart-rip is final everywhere:** it starts no turning in a mortal who has vampire blood (a Neck Snap that kills one still does, like any blow), and a Pack duel does not turn it into a defeat (the duel is called off and the death stands).
- Rip Heart says "Too healthy: weaken them first." for everyone who is above the limit, an Original at full health too; both skills' texts say bosses (and, for Rip Heart, Originals) are not moved, and show the kill limit in hearts from the config. A snapped player is told a heart-rip or white oak can still kill them. New Guide chapter "Out cold".
- The crosshair must be on the target (the look ray clips its box, a little inflated) and the target not under respawn protection. Neck Snap on a boss runs the same probe as on anyone.
- The snapped screen has a "Look around" button and is not re-opened every 5 seconds (an old client is told again on the action bar every 5 seconds); the dying screen's backing is darker. The Rip Heart task signal fires only if the target died. Rip Heart and Neck Snap have their own placeholder HUD icons (a letter on a tile); their skill-tree icons are the heart and the claw; `snapped` has a mob-effect icon (a copy of Shocked's).
- **An old client** (without the species channel) gets **no screen** for a snap; it is told on the action bar ("Your neck was snapped. You wake in N seconds...") instead.
- **Rollback:** `DOWNED_MODE` 2 (snapped) is read by an older build as the plain dying mode: the player lies down for the saved time and then wakes at half health, and Give up is available. The saved `snap_grace_until` is ignored.
- **Known limits.** Neck Snap is a short on-demand "invulnerability" for the target while it lies (nothing but a heart-rip, white oak, the void and /kill reaches it); the grace and the cooldown are what bound it, and a server that does not want it should raise `neck_snap_grace_seconds`. There is no claims check (this mod has no claims helper) beyond the attack event and the damage probe.

### Network
- The species network version is 3 (the downed screen has a third mode) and the hub protocol is 10 (the admin snapshot has room for 192 rows). **Update the server and every client together.** An old client that meets a snapped player gets no screen: it is told on the action bar.

### Migration
- No existing player changes. Rolled back to an older build, the two skills stay in the skills list, dormant, and a saved `snapped` effect is dropped with its mob.
### plan 18c: Augustine vampires

### Added
- **Augustines (R200 to R203).** A new species of the vampire side: a plain vampire who took Wes's serum is a little stronger (+10% attack, +2 health, configurable), takes triple blood from the first bite of a feed on a vampire (a vampire player who is bitten pays it, so two Augustines cannot feed each other) and a third from anyone else, a bottle or a station (rounded at random, so it is a third on average, never a floor of 1), and is not refused by R20f when it bites a vampire. Two skills of its own: Garlic Ward (no garlic effect, no blindness in strong garlic) and Blessed Skin (holy water halved). Its ladder is seven rungs; the last is a plain vampire's Tensura rung.
- **How to make one:** the Rite of Augustine (four garlic, a holy water, a human heart, a golden apple, a medium circle, 16,000 power) or **Wes's Syringe** (glass bottle, iron ingot, a vampire blood bottle, garlic; sneak and use it in the air, or twice within 5 seconds on a player who sneaks with a lead in their hand while PvP is on). A syringe that does nothing, and a Rite of Augustine on someone else who does not sneak, always say the same line: nothing is learnt about who is a vampire with no bloodline. The first time an Augustine's blood factor is not 1 a one-time action-bar note says so.
- **Tensura:** an Augustine gets a plain vampire's treatment (race on joining, layer, undead, apex race Elder Vampire, ladder).
- Config (with Admin rows): `augustine_attack_bonus`, `augustine_extra_health`, `augustine_blood_from_vampire_factor`, `augustine_blood_from_other_factor`.

### Fixed
- **Tensura addons of the Holy Packs pack (audit in `docs/compat/tensura-addons.md`).** A death the player chose (Give up) is no longer taken back by a death-cancelling skill of an addon (Return by Death, Immortality, Phoenix). Granting a Tensura skill works with Mysticism (a True Alpha got no Commander skill: Mysticism wants soul energy unless told otherwise). Tensura Horizons' rung between saint and divine counts as the saint tier for the apex offer and the ladders. Rip Heart and Neck Snap leave the bosses of other addons (`#c:bosses`, Milim, Leon, the vanilla dragon and wither) alone.
- **Rites no longer say what stands on the circle.** The Rite of Lineage: Awaken now needs the target's sneak when someone else casts it, and Awaken, Ancestral Calling, Severance and Doppelg├ñnger Blood (for a taglocked player) tell the caster only that it did nothing; the one on the circle hears the reason. The Rite of Augustine tells a consenting target "The Rite of Augustine takes you now". Wes's Syringe on another player ignores a second use less than 10 ticks after the first (the use key held down).
- The Pike rite and Mikael count an Augustine's own ladder (`SupernaturalState.vampireRung`). Leaving the vampire faction through Vampirism takes the Augustine bonuses at once and ends the species (like a Ghoul).

### Migration
- No existing player changes. A world saved with an Augustine and rolled back to an older build loads the Augustine as a player with no species (the codec reads an unknown species as none); their Augustine skills stay in the skills list, dormant. The attack and health modifiers an Augustine had are saved with the player: after a rollback they stay as two leftover attribute modifiers (`supernaturalbloodlines:augustine`) that nothing removes until the player is made an Augustine and cured again, or an operator clears them. No payload changed, so no network version is bumped.
- The placeholder art: the syringe uses Hybrid's Blood's icon and the two skills use the shield and sun icons, until the art lands.
### plan 18b: dying with vampire blood stands you up

### Changed
- **Update the server and every client together.** The "downed" payload of the species part carries a mode now, and the species part's network version is 2. A client on the old version would not understand the dying screen of the turning.
- **A lethal blow to someone with vampire blood in them no longer kills them (R209).** They lie where they fell for 30 seconds (the same dying state as an Original hybrid, 1 health, unable to act), the turning already begun and its clock standing still, and stand up at half health. **Give up** ends the turning and kills them with the original blow (they respawn as a plain human). **Wait** goes on into the turning: drink human blood in time, as before. A second real death after waking keeps the turning going, as before. The void, `/kill`, white oak and the `failed_transition` death are still real deaths at once (they respawn in the turning, as before). A Ghoul gets Vampirism's own dying state, and its Give up ends the turning too.
- The turning clock does not run while someone is dying, and a bottle cannot be drunk while dying.
- **Only the death that starts the turning is caught.** Vampire blood drunk while the turning already runs does nothing (the bottle is kept: "The turning already has you."), so no one can drink again after waking and be stood up a second time: the next lethal blow is a real death.
- **Give up is final.** The Elixir and the Resurrection Ring do not take back a death the player chose.
- **The dying screen says what Wait and Give up do**, with the seconds that are left (the payload carries them: the species network version stays 2, it is not released yet). Wait comes first and has the focus, and Give up asks twice (the first click arms it for 3 s). It fits a 1280x720 window at GUI scale 4.
- **Waking** tells you in chat how many minutes the turning has left and how to finish it (a bottle of human blood or a bite), gives 5 s of Resistance V, puts the fire out, brings the air back, and moves you out of lava (or another harmful fluid) to the nearest safe spot within 8 blocks.
- **A Ghoul** is told when Vampirism's dying state ends (and not a number of seconds that is Vampirism's). A blow Vampirism does not catch (a Neonatal Ghoul, a blow that kills vampires) is taken by our dying state instead. The turning of a mortal is caught before anything that counts deaths (kill credit, the mark, a duel) sees it.
- **Round 3:** a Ghoul is woken (and given Resistance) only when the dying state that began its turning ends, never for a later one, and logging out or dying forgets it. The blow Vampirism misses is caught at HIGH. A void or `/kill` death puts vampire blood into the turning only at the very end and only if nothing saved the player on the way (a Totem beats the turning; the Elixir and the Ring do not). The wake-up rescue looks at most 3 blocks up and moves with `teleportTo`; it has **no claims check** (the mod has no helper for one). The dying screen reserves the room of the longest text, so the countdown never reflows into the buttons.
- **An old client** (version 1 of the species network): the channel is optional and the versions do not match, so the server never sends it the dying screen. It has no buttons to press while dying: it waits the 30 s and wakes. Not verified with a real mixed-version pair.
- **A player who is mid-turning when the update lands** keeps their old clock; the new flow starts at their next lethal blow.

### Rolling back
Rolling back removes the dying of the turning: a lethal blow with vampire blood in the system kills and respawns them in the turning as before. Someone who is dying at that moment is left with a saved dying counter (`downed`, `downed_mode`) that the old build reads as a plain dying state: they wake at half health after the rest of their 30 s, and the turning goes on. The old build ignores the mode.
### fix: compatibility with big Tensura packs, from the OFA Holy Packs audit

### Fixed
- **No more loot and tag errors without Vampirism.** The Torn Page loot tables (`rite_page_curses`, `rite_page_old_rites`) carry the `species` part condition, so a pack without that part no longer logs "No component with type rite_lore". The `silver_ingots` and `silver_blades` tags list every entry as optional. `DataGatingTest` fails when a loot file names a part's item or component without that part's condition, or a tag has a required entry outside vanilla.
- **No more "non-existent data map type vampirism:entity_blood" warning.** The blood values are in a built-in data pack (`resourcepacks/vampirism_blood`) that is added only when Vampirism is loaded; a file condition cannot hide that warning, it is logged before conditions are read.
- **Curios 9.6 no longer warns "not a version this build was tested with".** Every Curios class this mod calls has the same public signatures in 9.5.1 and 9.6.0 (checked with javap); the tested list is 9.5 and 9.6.
- A startup WARN when `accessories_compat_layer` and Curios are both installed (a known crash pair; remove the compat layer). Nothing is blocked.
- The apex evolution offer (`ApexOffer.merged`) was refactored and is tested with immutable lists (`List.of`); duplicate ids are removed. Werewolf race following is by race id (Ascension's Beastfolk `kitsune` branch is never touched or chosen).

### plan 18a: blood bottles carry their source

### Changed
- **Update the server and every client together.** A bottle's source is now one sealed component, `blood_seal`, and the item component types changed. A client on the old version would read the new stacks wrongly.
- **A bottle's source is sealed, not just hidden.** The source (UUID, kind, mob flag, name) is never on the stack in the clear: it is AES-256-GCM ciphertext under a per-world key (kept in the world's saved data, `supernaturalbloodlines_blood_key.dat`). The saved item (a decorated pot, a block entity, a chat hover) and the wire carry only the ciphertext and a public label (a common vampire's name, or `?` for every other kind). A seal that does not open (another world, a lost key, a tampered or forged string) makes the bottle unstamped: common vampire blood. Copying a world without its key makes every Original's bottle in it common blood.
- **Old bottles are moved into a seal** when their owner logs in (inventory and ender chest) and whenever a drink or a rite reads them, wherever they were found; until then the plain source is still in a chest's saved data but is never sent to a client. If the world's key file has the wrong length an error naming the world is logged and every sealed bottle there reads as common blood. Sire's Blood is sealed the same way (its own public name stays, the Severance, the Pike and the line rites work as before).
- **A bottle of blood tells only what it may.** A common vampire's bottle (made with Bottle my blood) reads "Common vampire blood" and "From <name>"; every other kind reads "Strange blood" and "Drinking it may harm or change you."; a werewolf in the hybrid transition also reads "Only the right blood will hold your transition." on every blood bottle. A player-bottled common bottle shows a name and every other kind a `?`, so the label tells a common bottle from the rest (accepted). A vampire mob's own drop is not stamped, so it still stacks.
- **Drinking applies the kind's rules.** A human is marked with vampire blood by any bottle and is told how long it lasts and that dying with it starts the turning; an Original's or an Original hybrid's blood also names the pending sire, so **Original's Blood and Klaus's Blood now also put vampire blood in a human**. A sealed bottle that names a sire only counts while its source still is that Original (a cured Original's old bottle is common blood). A werewolf drinks Vampirism's vampire blood bottle for nothing, a werewolf in the transition goes unstable on it, a vampire or a hunter keeps it and is told "This blood does nothing for you right now.".
- Vampirism's `vampire_blood_bottle` has no drink of its own, for anyone: the click is taken over by this mod for humans (Ghouls included) and werewolves.

### Added
- **Bottle my blood**, a HUD / hub Slots action: a vampire of any kind except an Original or an Original hybrid fills a glass bottle with their own blood, for `bottle_blood_health_cost` health (default 3; at or below it the action refuses, it never kills), a `bottle_blood_cooldown_seconds` cooldown (default 60) and at most `bottle_blood_daily_limit` uses per game day (default 8; Vampirism's vampire blood bottle is an ingredient of pure blood and vampire blood oil and an item of its tasks). Each refusal says why (no glass bottle, too weak, resting, the day's limit); a full inventory drops the bottle and says so. An Original hears the same "no blood to bottle" line as someone who cannot bottle. The three numbers have hub Admin rows and are quoted in the action's note.
- `ActionClock`: one saved cooldown per action id (kept through death and relog) and a per-day use count, for the actions of this plan.

### Rolling back
Downgrading loses stamped blood bottles. Rolling back drops the stamps (an old build discards the unknown data components `blood_seal`, `blood_label` and the `action_ready` attachment, with some log noise the first time such a stack loads) and keeps every bottle drinkable. Bottles then count as unrecorded, that is common vampire blood, except old Original's Blood bottles that were not yet moved into a seal (they are exactly what they were). A sealed bottle loses its source for good, and a sealed Sire's Blood stops working with the Severance and the Pike (its public name stays). Bottle my blood disappears with the build.

### plan rites-unlock: rites live in Enchanted's book and unlock through species and lore

### Changed
- **The network protocol is now 9** (upgrade note: update the server and every client together; a client on 8 and a server on 9 cannot talk, so the hub shows nothing from the server). The hub snapshot no longer carries the rite list, and a Torn Page's lore is a synchronized item component.
- **The hub Rites page is gone.** Every rite is in Enchanted's *The Art of Witchcraft*, in the chapter "Supernatural Bloodlines". The hub keeps the rite links (Home's Alpha Trial notice, the Line, Pack and Profile actions): they open the book at the rite, and say "You need The Art of Witchcraft" when it is not in your inventory. The E seal for Enchanted says the same.
- **Rites are learned.** 8 rites are known to everyone; 13 unlock when you become that kind (vampire, werewolf, hunter, hybrid, Original, witch, siphoner, tribrid); 10 only from lore (3 of them also by kind). A rite you have not learned is a sealed entry, "???" with a hint, in the book: no name, circle or items. Performing a rite teaches it to the performer, so nobody in an existing world is sealed out of a rite they already work. Nothing refuses a rite: the lock is about the book.
- Lore: Kol's Grimoire (Cloaking) and Esther's Grimoire (Linking, Severance) teach when read, every time, and are not used up. Esther's Grimoire had no right-click before. Finn drops *Finn's Notes* (the Broken Line, the Imprisoned Original) and Elijah *Elijah's Letter* (the Cure), both a new Torn Page. An *Old Rite Page* (Immortality, Ward of Return) and, with Tensura, a *Cursebinder's Page* (the two curses) are found in ancient city, woodland mansion, stronghold library and Hale house chests.

### Added
- The **Torn Page** item (right-click to read, it crumbles), the loot, and the `/bloodline rites list|learn|forget <player> <rite|lore|all>` command (op 2) with a row on the hub Admin page for each.
- Two displayless advancements per learnable rite (`rites/known/<rite>`, `rites/sealed/<rite>`), exactly one done for a player; the book chapter, the sealed entries and the advancements are generated by the same test and a stale file fails the build.

- **Panel round of #57:** the study key opens no gated entry (no gated rite lists its item). Torn Pages are **not used up**: they teach every time, like the grimoires, and say what they teach in their tooltip; a blank page says it has nothing. Several rites learned at once are one chat line. A sealed entry's list line says how it is learned ("??? ┬╖ witch or Elijah's Letter") and its page says it in full, naming the Torn Page and the places it is found. The first login after the update says once that the rites moved into the book (seal E in the hub), and a world that already rewarded Kol, Finn or Elijah teaches each player that boss's lore once. A rite learned by being a kind says so on the action bar (not at login). The blocked E seal is dimmed and its click says why; every hub button that opens a sealed rite says it is sealed. A ladder rite task has an "Open in the book" link. With the `species` part off every rite counts as known.
- **Species part off and on again:** with `species` off every learnable rite counts as known, and turning it on again keeps that (knowledge is only added); `/bloodline rites forget <player> all` resets a player. The "rites moved" notice and the lore backfill are once per player and survive death (they are kept under the persisted part of the player data). Sealed list labels carry a numeral when two lines of one list would read alike, and the Tensura-only pages say "with Tensura".
- **The Beast's rites:** the Rite of the Frequency is a werewolf-type's rite (learned by being one); the Rite of the Valet Pike is a witch's, or learned from the **Valet's Notes**, a Torn Page the Beast of G├⌐vaudan leaves where it falls (once per fall; with the species part on). Both are in the book, sealed with hints until learned.
- **Upgrading and rolling back:** old players' rites are **not grandfathered** (no public release has had the Rites page): a rite is learned by being its kind, by lore or by performing it. Rolling back to a build without this loses the rite knowledge (the game drops the progress of an advancement it does not have at the next save); `/bloodline rites learn <player> all` gives a player every rite back, and `/bloodline rites forget <player> all` takes them away.
### Rolling back
Rolling back to a build without this loses the Torn Pages in inventories and chests, and the `rites/known` and `rites/sealed` advancement progress (the game drops the progress of an advancement it does not have at the next save). The hub Rites page comes back with the build.

### fix: the hitbox of a body that lies

### Fixed
- **A desiccated NPC Original (Mikael, Klaus, Elijah, Rebekah, Kol, Finn) can be hit where the body lies.** The body was drawn lying down but the box was the standing one, so the white oak stake had to be aimed where the Original would have stood. A desiccated Original now has a low, wide box (1.8 by 0.5) and is drawn on its back with its middle over that box; the standing box comes back when they get up (R184). It stays on the floor (vanilla's search for room used to put the lying body 0.725 above it), is not pushed and pushes nobody, and Klaus's wolf has a box of its own (3.0 by 1.0, measured from its death pose).
- **Test fix:** the Deucalion test `aHuntWhoseBlowsLandOnSomebodyElse...` kept its prey 30 blocks away, which is an unloaded chunk where some layouts put the test, so he left as stranded and CI failed in -PpartsOff=artifacts; the prey is 4 blocks away now.

### Rolling back
Nothing is stored: rolling back brings the old, standing box back.


### HUD mastery bars, side labels, Klaus's Blood sires

### Added
- **A mastery bar on every Tensura slot.** A bar along the bottom edge of the slot (a dark track, a fill 2 px tall) shows the skill's mastery, in the colour of the hub's theme (red for Grimoire, crimson for Blood Moon, teal for Tensura); a mastered skill has a full gold bar, and a resist skill that is still being learned has a grey-violet bar that fills up to the start of mastery. The key badge and the cooldown seconds that stood at the bottom move up 5 px to clear it. The numbers are the two ManasCore keeps on the skill instance and Tensura's own HUD reads on the client (`getMastery`, `getMaxMastery`); a skill with no maximum, an empty slot, and every Supernatural-mode slot show nothing. No setting: the bar follows `hud_enabled`.

### Changed
- **Hold Alt: each slot's label stands on the outer side of its slot** (left of the left column, right of the right column), level with the slot, in two lines: the skill's name (cut only if wider than the room), then its mastery ("42%" or "Mastered"), why it cannot be used or its cooldown, its mode and a short description, cut with an ellipsis. Nothing is stacked above the slots any more. A column with no room outside it (a 320 px wide GUI, 1280 x 720 at scale 4) shows no labels. Narration is unchanged.
- **Original's Blood and Klaus's Blood: the source is a pending sire.** Drinking records the source for as long as the blood is in the drinker (as before) and **sires nobody by itself**: a human who drank and never turned has no sire and no line. The source becomes the sire, and so the line's root (hidden "?" until discovered), when the blood leads to a turning and it completes: the hybrid transition (as before) or, new, the vampire turning (vampire blood, death, human blood). `BloodlineRules`: `DIED_WITH_VAMPIRE_BLOOD` keeps the context's blood source as `pendingSire`, `TURNING_FED` makes it the sire (the first sire wins, a severed one is replaced), a failed or quiet turning drops it. Line death is unchanged.
- **The pending sire, in detail (panel review).** If the source's line is gone when the turning or the transition completes (`LineIndex.isDead`), the pending sire is dropped, the player turns with no sire and is told "The blood in you belonged to a line that is gone." Original's or Klaus's Blood drunk **after** the death, during the turning, counts if its effect is still on (the last drink wins; `PendingSire.settle`). An effect that ran out before the death means no pending sire, and nothing is said when it simply ends. A refused join gives the previous sire back (and the line it gave); `humanAgain` clears `pendingSire`. **Plain Original's Blood** may be drunk by a human whatever `hybrid_transition_blood` says: the setting gates only the hybrid transition, which only a werewolf drinker starts.
- **What the drinker is told.** On a drink: "<Name>'s blood is in you for 5 minutes. If you turn while it lasts, they become your sire." When a turning completes with a sire whose line they have not discovered: "You now belong to a line you have not discovered. The Rite of Revelation can show it." The `original_blood` effect has a description, Klaus's Blood's tooltip says what it does for a werewolf and for a human and that it must be drunk before dying or during the turning, and the Bloodline page's "sire whose name is lost" now reads "A sire you have not discovered". The client is no longer sent the UUID of an undiscovered NPC Original as the player's sire (`BloodlineAccess.clientView`).
- **Second panel round.** The species of the blood's source is remembered with the drink (`blood_source_species`), so a human who drank a plain Original's Blood and later becomes a werewolf starts no hybrid transition under `hybrid_transition_blood = original_hybrid`; only a werewolf, someone with no faction, a Ghoul or someone in the turning may drink Original's Blood. A sire the hub cannot name (a creature, an undiscovered NPC Original, an unknown name) is an empty name in the snapshot, not an absent one, so the Bloodline page says "A sire you have not discovered" instead of "None". The drink message names the source only as far as the drinker has discovered the line (Klaus's Blood keeps his name), "the line is gone" is only said when the turning completes, and the Klaus's Blood tooltip takes its minutes from the effect and says a late drink counts for the vampire turning only.
- **Alt labels, second pass.** Line 2 is now: why the slot cannot be used or its cooldown, then the mastery ("42%", "Mastered", "Learning 60%", "Learned ┬╖ 42%" for a resist skill whose learning is done), the mode, the description. A blocked slot wraps its reason over up to three more lines instead of cutting it. A column with no room outside it falls back to the old panel above the column while Alt is held. Supernatural-mode labels show Vampirism's own one-line action descriptions (`action.<mod>.<action>.desc`), Bite's note and the Roar's note. The Grimoire mastery fill is lighter (3:1 against the track, tested for every bar colour).

### plan 17h: the Beast of G├⌐vaudan

### Added
- **The Beast of G├⌐vaudan** (part `bosses`; **needs Werewolves**; no Werewolves, no Beast): the **Host** (a man in an old soldier's coat and tricorn) is made once on a full moon night for an Alpha, a True Alpha or a Hunter of the Five (`beast_host_chance`, 0.25; the notice never names it), is invulnerable to everything but the void and `/kill`, and changes into the **Beast** (GeckoLib, 420 health) on a later full moon night. The Beast Roars (Alphas and True Alphas are immune), heals unless wolfsbane is on it, takes less from shots, and collapses at a quarter of its health or inside a closed ring of mountain ash. The **Spirit** that rises from it runs for `beast_spirit_seconds`: only the **Valet Pike** hurts it, and one blow ends the Beast for good. If it escapes it comes back once at half health, and the second time it is gone. The reward is the **Mantle of the Beast**, once, to the player who did the most damage over the whole encounter: no spark, no pike.
- **The Valet Pike** is made by the **Rite of the Valet Pike** (a witch type, a full moon night, iron, wolfsbane, mountain ash dust and sire's blood; a plain player's blood is not enough, and every refusal is the same message at the same cost). **The Rite of the Frequency** (a werewolf, the pike back, a Hearing Device and an echo shard) brings the Host near you once, or makes the waiting Host change now.
- **The Mantle of the Beast** wraps the enemies within 6 blocks in Weakness and Slowness for a shifted werewolf type who wears it (Curios back slot, or carried), every two minutes. **The Valet's Tricorn** is a cosmetic hat.
- Config (`supernaturalbloodlines-bosses.toml`): `beast_host_chance` (0.25), `beast_respects_ash` (true), `beast_returns_once` (true), `beast_spirit_seconds` (60), `beast_roar_range` (16), `beast_roar_seconds` (6), `beast_roar_cooldown_seconds` (20). Every one has an Admin row; the Admin page's Bosses section has a Change button for the Beast (command `boss beast_of_gevaudan change`, row X6).
- The Guide's bosses chapter has four paragraphs on it; the Rites page and the rites in Enchanted's book list the two new rites. `Supernatural.registerWerewolfLike`: a creature that wolfsbane works on though it has no werewolf faction.

### Panel review (round 1 of #55)
- **The pike counts only as a direct blow** (not a snowball, an arrow or a trident thrown while holding it). The **Rite of the Valet Pike** now checks the full moon itself (by day everything is given back), and the Valet Pike is **unbreakable** with a real tooltip. The **Rite of the Frequency** refuses a caster who is no werewolf and a circle outside the overworld, each with its own words and everything given back; a Host with no ground has its own answer; "busy", "over" and "no more hosts" are one: "The frequency is silent."
- **The Host cannot be leashed, ridden, pushed or sent to another dimension**; a hit that does nothing says "He does not feel it."; a Host made again after a failed night no longer forgets that the Spirit had been back.
- **The Mantle is kept for an absent top dealer** (never given to the striker) in the boss index and handed over at login; the striker and everyone near are told who it went to. Everyone who stood near when the Beast collapsed is told how it ends, wherever they are by then, and the first escape with `beast_returns_once` off has its own words.
- **Stuck encounters:** a Host or Beast the index has lost fails the night (those near are told); a Spirit nobody can find 200 ticks after its time is taken as escaped; the collapse is written to disk.
- **The Spirit** runs slower than a sprinting player and stops a second every four, looking back. **The Mantle's wrap** that finds no enemy is not spent and says nothing; it spares the wearer's pack and teammates, and players where PvP is off.
- Texts: the Host notice says "out there" and the hint points at the witches' Rite of the Valet Pike; the Guide gives the "a server can change" clauses; the rites' descriptions name every ingredient and the Echo Shard; the Admin Change button has a tooltip.

### Rolling back
Rolling back to a build without 17h loses the Host, the Beast and the Spirit (a Beast in the world is dropped), the Valet Pike and the Mantle in an inventory or a chest, and the encounter's record (its phase, how many Hosts were made, the damage tally) in the boss index; a Beast that was in the middle of the story is simply not there.

### plan 17g: Peter Hale and the Hale house

### Added
- **Peter Hale** (part `bosses`; **needs Werewolves**; no Werewolves, no Peter, no houses). He waits in a **burned Hale house**, a one-piece jigsaw structure (`structure/hale_house.nbt`, two storeys and a cellar, a cold fireplace, a charred chest) in forests and taigas, spacing 40. Many houses can generate and there is **one Peter**: he is made when a player in the overworld comes within 24 blocks of a piece of any house and he has not been seen; the other houses stay empty. He is a burned man until he has met a full moon, then a whole one (`peter_hale_burned.png`, `peter_hale.png`); at half health, or on a full moon night, he shifts into the quadruped Alpha (GeckoLib) for good. As the wolf on a full moon night he is **feral**: he attacks anything alive that is not a boss, and he pounces from 3 to 4 blocks away (R181).
- **His death pays once** (`boss_reward_on`): the **Memory Claws** lie where he fell, and his one Alpha spark goes to the player who did the most damage to him (a tie to the last blow; a pet counts for its owner), by the rules of a stolen spark: a True Alpha takes none, an open protected path destroys it, the cap holds, a player who is no werewolf is told so. A mob's hit never counts as a white oak kill (R182).
- **The Memory Claws** (R182, R183): right-click a player who agrees to learn their sire and genes, shown on their Profile page as far as that player knows them. It never names a line and never discovers a gene; the target must sneak with a lead in the main hand, PvP must be on and the user may hurt them, and the target is told. Every refusal reads the same and costs nothing. 12 uses, 30 seconds apart.
- Config (`supernaturalbloodlines-bosses.toml`): `peter_house_enabled` (true), `peter_house_chance` (0.5), `peter_feral_full_moon` (true), `peter_respawn` (false), `peter_respawn_days` (7). Every one is on the Admin page; `/boss peter_hale spawn|state|reset` works as for the others.
- **Panel review (round 1 of #53):** Peter pounces and bites only at what he can see (no pounce through a wall or a floor, and a wall put up mid-pounce saves its target); the player who calls him is told once that the house is not empty (never his name); the house chest holds a book about the fire and the Guide says how to find a house; the Memory Claws now need the target to **face** the user as well, give a **snapshot** (never a live feed; new saved data `supernaturalbloodlines_memory_snapshots`), say what is missing when refused, say so where PvP is off, tell the target in chat, show the seconds left, and the item keeps its own 30-second cooldown; his death pays at the last priority; houses are found by asking the chunks, not 290 points; the house is more burned and cleared of floating blocks.
- The Guide's bosses chapter has four paragraphs on him.

### Rolling back
Rolling back to a build without 17g loses the Peter entity (a Peter in the world is dropped), the Memory Claws in an inventory or a chest, the generated Hale houses (the blocks stay, the structure is forgotten), and `BossIndex` keeps a `peter_hale` entry that is ignored. The snapshots the claws saved (`supernaturalbloodlines_memory_snapshots`) are ignored, and a profile read of an older build shows what it did.

### PR #52: the rites in Enchanted's book

### Changed
- **The network protocol is now 8**: the hub snapshot's rites carry the chalk of their circle, the creatures they sacrifice, whether they need the full moon and their tick power. A client on 7 and a server on 8 (or the other way round) will not exchange hub data; update both.
- Rite of Severance and the Alpha Trial read `requires_full_moon` from their rite file (default true: a file or datapack override without the key keeps the rule). The Alpha Trial with the flag off still needs a night.
- A refusal of the Rite of the Moon that says something about the one on the circle goes to that player; a caster who is somebody else is told the rite would change nothing.
- **Original's Blood and Hybrid's Blood need the consent of someone else's blood** (R31a): when the one on the centre is not the caster they must sneak. Without it the caster is told only that the rite would change nothing (the same for an Original and for anyone else, with every ingredient back), and the one on the centre is asked to sneak; the bottle used to tell the caster who is an Original or a hybrid, and its species. A target who agreed but is of the wrong kind is told so in their own words.
- The Alpha Trial's "can be taken tonight" notice on Home and its night refusal follow the rite's own `requires_full_moon` (a trial that does not need the full moon says "at night").

### HUD polish

### Upgrading (read first)
- **Update the server and every client together.** With the HUD the Alpha Roar is an action in a slot and its key is hidden and unbound (it is registered always, and comes back when the HUD cannot take over, so a server without the HUD still has a key). An old client has no slot for the new action, and a new client on an old server has no Roar slot; the server keeps accepting the old `RoarPayload` (now rate-limited, and refusing a sleeper). Players who had bound the Roar key find the action in the hub, Slots tab.

### Changed
- **`hud_visibility`** (client, on the hub Settings page): `auto` (default) hides the whole HUD after ten idle seconds (no slot press, no cooldown, no active toggle, no mode switch, no Alt) and shows it again at once; `always`; `hidden` (draws nothing, so Tensura's own skill HUD shows instead). The fade is the transition.
- **A plain human never sees Supernatural mode**: no slots, no pill, and Caps Lock stays on Tensura. With no Tensura the HUD shows nothing. It appears when the player becomes supernatural (a Vampirism faction, a species, the turning, a ghoul).
- **Bite goes into slot 1 only for a player who can bite** (the `BiteRules` rule) and only if the slot is empty, once; a cleared Bite is never put back. A save from before this keeps its Bite as it is.
- **The mode pill shows only after a mode switch (about 3 seconds, then fades) and while Alt is held**. After a switch it gives way to an action bar message; with Alt held it shows anyway and lifts above the message. The "Slots: ..." action bar line on a switch is gone (it was drawn on the pill); the switch is said to the narrator instead.
- **Slots are square tiles in Tensura mode** (every Tensura skill icon is square), in the colours and key badge of the hub theme, with a teal frame and a small teal corner diamond in every theme so the mode reads without the pill; Supernatural mode keeps the theme shape. The cooldown seconds stand opposite the key badge (no overlap in the Tensura theme; 100 s or more shows in minutes); the Blood Moon key letter has a dark plate.
- **Alpha Roar is a HUD action** (no key of its own any more): icon, cooldown sweep, put in the first empty slot for an Alpha or True Alpha (after Bite) with the action bar line "Alpha Roar added to slot N (hub ΓÇ║ Slots)", never over a slot the player set. With every slot full it says to assign it in the hub and is not marked as offered, so it goes in as soon as a slot is free. Its cooldown reaches the slot from every path (slot, Pack button, `/pack roar`) and on login. The server checks are the species part's own. The unbound Roar key is always registered and hidden only while the HUD works.
- **Controls names**: "HUD: switch mode", "HUD slot 1" to "HUD slot 6".
- **Werewolf leap = jump while sprinting** (`sprint_leap`, on by default, hub Settings): Werewolves' own packet, cooldown and checks; its Left Control key is covered by the HUD like the others, but only while `sprint_leap` is on. The first auto-leap of a session says how to turn it off; a jump that never starts (a ceiling) does not leave the leap armed. Werewolves' own HUD already shows the leap cooldown.

### Fixed
- **Supernatural mode was forgotten on login, respawn and dimension change** while the player's standing was not synced yet: the client `mode` setting is now the only memory and reading it never writes (`ModeMemory`), so a change on the hub Settings page applies at once. The cooldown of a Roar you log in during now has its real total (the sweep starts at the right fraction). The Roar key's payload is rate-limited and a sleeping Alpha cannot roar.
- A human with Tensura who presses Caps Lock is told that Supernatural mode unlocks when they become supernatural ("Not available right now." while the player is new and the standing may not have arrived).
- **Tensura's skill HUD came back in the Status Menu** (and any Tensura screen): the flags were handed back while any `io.github.manasmods.*` screen was open; only Tensura's `SettingsScreen` needs them (javap: nothing else saves or previews `HudConfig`). No mixin.
- **Tensura skill cooldowns stuck at "1s".** ManasCore's `ManasSkillInstance.getCoolDown` counts seconds (`SkillStorage.checkSkillTimers` runs every 20 server ticks and lowers it by 1); the HUD treated it as ticks and showed `(n + 19) / 20`, which is 1 for any cooldown up to 20 s. It now shows the seconds (`SkillCooldown`).
- Two labels drawn on top of each other at the pill (the pill and the vanilla action bar line stand on the same pixels): they no longer show together. The pill, the mode panel and the slots do not overlap at GUI scales 2 to 4 (`HudLayoutTest`).

### plan 17f: Deucalion

### Added
- **Deucalion** (part `bosses`; **needs Werewolves**; no Werewolves, no Deucalion). On a full moon night, once per world, he comes for a **player Alpha who stacks at least `deucalion_min_sparks` (3) sparks**, in the overworld, and brings `deucalion_pack_alphas` (3) Alphas of his own pack. He walks as a man in glasses, drops to fours below three quarters of his health or when his target is within 8 blocks at night, and does not change back (R178). One entity with a synced form, like Klaus (GeckoLib wolf with a glow mask; the player model for the man). **The glasses are the only thing on the hat layer and go from the first tick of the shift** (`ShiftRules.hatVisible`). He leaves with the dawn (and his pack), or after a minute with nobody to hunt, or four minutes without a hit. The hunted Alpha is told with a howl for them alone.
- **His pack** are real NPC Alphas through `NpcPackSpawner`, marked `NpcMark.Kind.BOSS_PACK`: they hunt like wild wolves, give **no weak spark and no drops**, and go when he does. (`WeakSpark` skips them; no other rule of it changed.)
- **His death pays once** (`boss_reward_on`), to the player who did the most damage to him (a tie goes to the last blow; a pet counts for its owner; a mob or the environment for nobody). A player who is paid nothing is told why. A True Alpha counts as holding the full stack, so he comes for them too; their reward is the Roar only. That player takes `deucalion_sparks` (4) through the new `SparkHandler.grantFromBoss`, by the **same ladder as a stolen spark** (a True Alpha takes nothing, an open protected path destroys them, never above `max_stacked_sparks`, somebody who is no werewolf gets nothing), and a werewolf learns **the Demon Wolf Roar** (S-WOL-11, granted-only, R179). A mob's kill pays nothing to anybody and spends the reward; he is no Original, so no death of his touches a line.
- **The Demon Wolf Roar** (S-WOL-11, R180): on the Alpha Roar (from its slot, its key or /pack roar), after it, with a cooldown of its own (2400 ticks), the other player Alphas within 32 blocks who are not in your pack are forced to shift (not where PvP is off, in spectator mode, or on your team) (the beast form, else a half form, else the human form: whichever the Werewolves mod lets them take). It does not shift a Beta. It counts only while the holder is a werewolf and only with the `supernatural` part on (its skill catalogue); with that part off the skill is saved but inert.
- Config (`supernaturalbloodlines-bosses.toml`): `deucalion_min_sparks` (3), `deucalion_sparks` (4), `deucalion_pack_alphas` (3), `deucalion_respawn` (false), `deucalion_respawn_days` (7). With `deucalion_respawn` on he may come again, and pay again, that many in-game days after he died. All five are on the Admin page; `/supernaturalbloodlines boss deucalion spawn|state|reset` works with the rest (`desiccate` and `return` are for Originals).
- The Guide's bosses chapter has a paragraph on him; the Skills page lists the Roar once it is yours.

### Fixed
- Two flaky GameTests, in their own commit: `thePackHuntsTogether` (the wolves are up to 45 blocks apart, in a chunk the test world had not loaded) and `pointsAtGenePlayerAnywhereInDimension` (it read the real doppelganger index, which lists a villager the species part rolled one).

### Rolling back
Rolling back to a build without 17f loses the Deucalion entity (a Deucalion in the world is dropped), the skill `S-WOL-11` in a player's saved skills (ignored), and `BOSS_PACK` marks (a pack Alpha already in the world reads as a wild one). Nothing else of the world changes. A killer's sparks stay as they are.

### plan 17e: Kol and Finn

### Changed (PR #49, round 2)
- **A player Original can be linked** like anyone who agrees (Esther linked her children); only the NPC Originals, which are visibly bosses, are refused. It also removes the last way to learn who is an Original from a refusal.
- **Consent is a deliberate act**: sneaking **and** a lead in the main hand (and PvP on).
- A share is dealt **in the performer's name** (teams, claims, PvP logs and kill credit see them; to the performer herself it is plain magic damage); it still cannot loop.
- The circle is **5.5 blocks** (11 wide, as drawn) and only creatures with their feet within 2 blocks of the altar count. Links that ran out are cleared at the start of the rite (an old one used to answer for the cow in front of the new one).

### Changed (the PR #49 panel)
- **The Linking Spell asks consent and is a witch-type rite.** Another player must be sneaking inside the circle to agree, and only where PvP is on (the performer agrees by working it, so a witch can link herself to a creature). The circle is flat (6 blocks, 2 up and down), not a cube. A share never skips a player's own hit cooldown.
- **Every refusal is one message, "The link will not hold.", at one cost**: the lead, the amethyst and the altar's power are spent, the grimoire comes back. Originals, bosses, a linked creature, a wrong count and a player who does not agree can no longer be told apart. This is deliberate and written in the Guide.
- Nothing is owed for a player who is not loaded; a creature that loads takes at most half its maximum health of what it owed. Linked players are told when it begins and when it ends. Bosses cannot be linked.
- Finn's notice adds "Left alone, the ritual hurts no one. Hurt him badly and he will fight."; Kol's says "It knows how many you have hunted."; "Your cloak fades." when the Rite of Cloaking runs out; the Grimoires' tooltips say who can work the rites; the Rites page shows what each new rite does.
- The Guide: Kol and Finn are in short paragraphs, with the cloak's 30 minutes and the threshold of a fifth of Finn's health. **The bosses chapter could not scroll at all** (a link under it returned a width that the page took for a height): it does now, a page with more below says so, and the Contents gives the page the footer shows (it said "p. 25" on a spread numbered 15 and 16).
- `FinnRules.eligible` is what the director calls (it had a copy of the rule); Kol's leaving is written to the boss index like Finn's.

### Added
- **Kol** (part `bosses`). By night, once a night, he comes for a Hunter of the Five whose mark has `kol_min_mark` (12) kills; fast, with a leap, and nothing else. A hunted player is told something fast is coming (his name only if discovered) and that a pack Emissary's mountain ash line will hold him. He withdraws after a minute with nobody to hunt.
- **Kol's Grimoire.** Right-click reads it, once per copy: `kol_grimoire_sp` (5) skill points into the shared pool. The **Rite of Cloaking** (medium circle, 4000 power) needs a witch, siphoner, heretic or tribrid and a read grimoire, hides the performer from the Vampire Compass and from a Hunter of the Five's sense for `kol_cloak_minutes` (30), and gives the grimoire back. Two one-line checks (`VampireCompassItem`, `HunterInstinct.senses`), no mixin.
- **Finn.** Under a lunar eclipse, one roll a night (`finn_chance_per_eclipse`, 0.5), he comes to a witch type or a vampire and works a ritual in a ring of particles for `finn_ritual_seconds` (120). **The ritual hurts nobody**: left alone he finishes it, the people near are told, and he leaves until a later eclipse (a week). Hurt for a fifth of his health or pulled 24 blocks from the ring, he breaks it off and fights.
- **Esther's Grimoire** and the **Linking Spell** (medium circle, 5000 power): exactly two living creatures in the circle, never an Original, share damage for `link_seconds` (60) at `link_damage_share` (0.5), once and never in a loop; it ends with a death, a dimension change or its time. One answer for "an Original is there" and "already linked". Saved in `LinkIndex`; an unloaded partner takes what it owes when it loads (at most 20).
- Config (`supernaturalbloodlines-bosses.toml`, 30 keys now): `kol_min_mark`, `kol_cloak_minutes`, `kol_grimoire_sp`, `finn_chance_per_eclipse`, `finn_ritual_seconds`, `link_seconds`, `link_damage_share`; all seven are Admin rows. The boss buttons and `boss kol|finn` commands of the Admin page include both. The two rites are on the Rites page (for witch types: "you can perform it").
- Developer: `BossShots` takes `=kol` and `=finn`; `DevShots` takes `rites_cloaking` and `rites_linking`.

### Changed
- The Admin snapshot carries up to 160 rows (it was 128; the settings are 132 now).
- `RecordingPlayer` (GameTest helper) can count and list the messages it got.

### Upgrading
- Nothing to do. `CLOAK_UNTIL` is a new attachment; a world without it reads "never cloaked". The boss index and the link list are new saved data.
- **Rolling back to a version without Kol and Finn loses their entities, both grimoires and every running link**; the rites' data files are ignored.

### plan 17d: Elijah and Rebekah

### Added
- **Elijah** (part `bosses`). Calm. Once a day (`elijah_chance_per_day`, 0.05), by day or night, he comes to a player who has discovered an Original or carries an NPC Original's blood. **Right-click: the deal.** A small dialog offers the blood of one Original (never his own, and never the line you are in until you have discovered it) for an oath of `elijah_oath_days` (7): do not harm or desiccate any NPC Original but Mikael, and do not strike Elijah. One deal per player. Breaking the oath makes him hostile for good. His reward is **The Elixir**: carried, it brings you back from your next death that is not a line death, `/kill` or the white oak end of an Original, once (`elixir_heal_fraction`, 0.5); the Resurrection Ring goes first.
- **Rebekah**. The Rite of the Cure now fires `CureMadeEvent`; `rebekah_delay_seconds` (60) later she comes for whoever cast it and hunts them. A Cure that was given or dropped does not call her. Her reward is **The True Cure**: an Original drinks it with no rite and no desiccation and is human again; the ones they sired keep their line (new bloodline event `DRANK_THE_TRUE_CURE`).
- Config (`supernaturalbloodlines-bosses.toml`, 23 keys now): `elijah_chance_per_day`, `elijah_oath_days`, `elixir_heal_fraction`, `rebekah_delay_seconds`; all four are Admin rows. The boss buttons and commands of the Admin page now include both.
- Developer: `BossShots` takes `-Dsupernaturalbloodlines.devshots.bosses=elijah` (with the deal dialog) and `=rebekah`.

### Changed (the PR #48 panel)
- **Elijah's offer no longer leaks.** It lists every NPC Original but Elijah, the same for everybody: a player in Kol's line used to see four buttons, not five, and so could tell which line they were in before discovering it. Choosing your own line's Original is allowed (the vial just has a name on it). The answer is now the Original's id, checked against the list on the server, and every refusal says why on the action bar.
- **The dialog explains itself** and wears the hub's look: what you pick, the oath ("harm or desiccate no NPC Original but Mikael, and do not strike me"), "in-game days", and "Break your word and I turn on you for good. No second deal." It is drawn with the kit (the player's hub theme, `ChoiceLayout`, `ChoiceModel`), scrolls its buttons when they do not fit (GUI scale 4 at 720p), has the "No deal" button focused first so Enter alone swears nothing, and is read out by the narrator. Elijah stands still while the offer is open.
- **Your pets and minions count.** A tamed animal or a Vampirism minion that strikes an NPC Original breaks its owner's oath.
- **The Elixir** no longer undoes a turning or a transition (vampire blood in the veins, Original blood, an unstable hybrid transition) and does not rescue from the void.
- The chat line of the oath carries the full terms; the reminder is plural-aware ("1 in-game day"); the rite tells its caster that something noticed it, and Rebekah's arrival says she is here. The True Cure is now The Cure with its own event (one class, not a copy). A mountain ash line laid by a pack Emissary holds Elijah and Rebekah too, a plain one does not (tested).

### Fixed (round 2 of #47)
- A Klaus who is desiccated in the middle of the shift no longer swaps his body, howls or goes on counting until he gets up.
- A warned arrival of Klaus is dropped when the full moon night is over, like when the target stops being one.

### Upgrading
- Nothing to do. The boss index gains `hostile` and the list of oaths. New network messages (`elijah_offer`, `elijah_choice`) are optional: an older client is not refused, it just never sees the dialog.
- **Rolling back to a version without Elijah and Rebekah loses their entities, the Elixir and the True Cure**; Elijah's oaths and anger stay in the boss index and are ignored. Take a backup before you try the update.
### plan 17c: Klaus

### Changed
- A plain mountain ash line never held Mikael or Klaus (only a pack Emissary's line stops the mobs of `#supernatural_mobs`): the hints and the Guide now say so, instead of "Mountain ash will hold him."

### Added
- **Klaus** (part `bosses`; **needs Werewolves**). On a full moon night he comes for a doppelganger: a villager who is one with a player within 64 blocks, or a player who carries the gene (`klaus_hunts_players`). A hunted player gets a warning 90 seconds before he arrives (`klaus_warning_seconds`): the action bar, chat, and a howl only they hear, with reminders at 30 and 10 seconds. **Being hunted tells a doppelg├ñnger player that they carry the gene**, and the message says why. If the player dies, leaves or stops being a target, the hunt is called off and they are told the wolf lost the scent. A mountain ash line laid by a pack Emissary holds him (a plain one does not). He shifts into a hybrid wolf at half health or against a werewolf (the first GeckoLib creature of the mod, with a glowing-eyes layer); the wolf is faster and hits harder, and its bite is werewolf venom. He withdraws at dawn, after four minutes without landing a blow on his prey, or after a minute with nobody to hunt, and can come again. He never shifts while he lies desiccated; the swap from man to wolf has smoke, a howl and a shake.
- **Klaus's Blood**, his reward, the first time he is brought down: counts as the blood of an Original hybrid under either `hybrid_transition_blood` (so a werewolf who drinks it and dies starts the transition in Klaus's line) and cures werewolf venom (and says so in its tooltip). With Klaus's line dead it still cures but turns nobody.
- Config (`supernaturalbloodlines-bosses.toml`, 19 keys now): `klaus_chance_per_full_moon` (0.35), `klaus_hunts_players` (true), `klaus_warning_seconds` (90). All on the Admin page. `/supernaturalbloodlines boss klaus spawn|state|desiccate|return|reset`. The Guide's bosses chapter tells it.
- Developer: `BossShots` takes `-Dsupernaturalbloodlines.devshots.bosses=klaus` (the man, half way through the shift, the wolf).

### Upgrading
- Nothing to do. The boss index gains two fields (`arrive_at`, `reminded`); an old index reads as "nobody is coming".
- **Rolling back to a version without Klaus loses the Klaus entity and Klaus's Blood**: the world removes entities and items it does not know. The boss index entry for Klaus stays in the data and is ignored, and a Klaus who was out there is simply gone. Take a backup before you try the update.
### plan 17b: the first boss

### Added
- **Mikael** (new part `bosses`; needs Vampirism, Enchanted and GeckoLib, which Enchanted already needs). About once every few nights he comes for a vampire of rung 3 or higher who is on the ground outside a mountain ash ring, and tells them with a message. He feeds on the vampires he hits. A mountain ash line laid by a pack Emissary holds him (a plain one does not). He drops **Mikael's Stake** (a white oak sword that never breaks) the first time he is brought down.
- **NPC Originals** work like player Originals: any blow that would kill one only **desiccates** them (they fall, drop a bottle of their blood at most once per window, and their line is warned). They get up after 5 days (`original_return_days`). **White oak kills one only while they are down** (`npc_original_stake_needs_open`); that death is for good and the line dies with them. The Ash Dagger brings a standing one down. Each pays one reward, once (`boss_reward_on`).
- **Hub:** a Bosses section on the Admin page (spawn, state, desiccate, return, forget), a "The bosses" chapter in the Guide, and a line on Home when a boss is within 128 blocks. Commands: `/supernaturalbloodlines boss <boss> spawn|state|desiccate|return|reset`.
- Config file `supernaturalbloodlines-bosses.toml` (16 keys).

- **Changed (review of PR #46):** **a mob's white oak hit no longer counts as a white oak kill**: Mikael cannot kill a player Original or start line death, and he does not hunt Originals or Original hybrids (`mikael_stakes_originals`, off, restores it and warns the hunted player). The days a desiccated Original stays down are days of game time. New hints: "White oak only works on an Original who is down." on the action bar, a yellow "(desiccated)" boss bar, "...has risen. Your line is safe again." to the line, a louder hunt warning with "Mountain ash will hold him.", a Mikael who withdraws when his prey is gone, a Home line that names the boss (when you know it) and tells a fallen Original from a standing one, a Guide chapter that says your death follows your Original's. A lost boss is found again where it stands.

### Changed
- The hub's network protocol is now **7** (the Home snapshot says which boss is near and, when you may know it, its name). A client of the old version cannot join; update both sides.

### plan 17a: art lands, rings are worn

### Changed
- **Item art:** about 30 existing items and the Vampire Compass look different. Each item has a 16x16 sprite in the inventory and a small 3D model in the hand, on the ground and in frames. Ids, names and behaviour are unchanged; the compass still has its 32 needle frames.

### Added
- **Worn rings (needs Curios):** the Sun, Moon and Resurrection Rings are drawn on your arm. Classic and slim arms, right and left. Curios gives the ring slot one place unless a pack raises it, so the ring shows on the right arm.
- New art for the bosses (skins, GeckoLib models for Klaus's hybrid, Deucalion's Demon Wolf, Peter's Alpha and the Beast of G├⌐vaudan) is in the jar. No boss uses it yet.

### Developer
- `ItemShots` (hidden-window item and ring screenshots), `ItemModelCoverageTest` and `ItemModelCoverageGameTests` (every item model has an item, every item has a model and a lang key), `CompassModelTest`, `RingPoseTest`. The four superseded Werewolves-model boss textures moved to `art/legacy`. Plan 17 (the bosses) is in `docs/superpowers/plans/2026-11-19-bosses.md`; its 15 open questions are decided.

### cleanup 1

### Upgrading
- **The network protocol is now 5**: the hub snapshot carries whether an Alpha Trial can be taken tonight or is running (Home shows it). Update the client and the server together.
- Our lunar eclipse mirrored into Enhanced Celestials is ended when the server stops and when the link to Enhanced Celestials is dropped, and it is mirrored again at the next start if the eclipse is still on (a restart inside an eclipse night keeps the eclipse sky); a mirror left over from an eclipse that is over is ended at the start.

### Added
- **Home:** a line under the moon says when the Alpha Trial can be taken tonight (with a button to the Rites page) and when it is running. **Guide:** a chapter on the Alpha Trial for werewolves.

### Fixed
- A pinned almanac on the Path page that would take more than half of the page stays in the flow instead. A broken Enhanced Celestials call and a broken mirror each get their own warning in the log. The almanac ring contrast uses the hub's one contrast function.

### plan 15d: NPC pack members

### Upgrading
- **New rite, the Werewolf Brother** (`npc_recruit_enabled`, default on; needs Werewolves). Any werewolf may call a wild werewolf beast that stands in a small circle and has been wounded to half its health or less (never an Alpha, a trial boss or a wolf that already has a pack). **2 Brothers per player, 6 per pack** (`max_npc_members_per_player`, `max_npc_members_per_pack`). A Brother has Follow, Guard and Rest, can hunt on quiet nights (`npc_hunt_trips`) and tidy a chest (`npc_chest_sort`), counts as half a Beta toward the pack bonus (`npc_weight_brother`, its share of the bonus capped by `npc_bonus_share`), gets the pack's Regeneration, Roar and protection, and **never takes a spark**. A Brother keeps its bond and rests where it stands while its owner is offline or dead.
- **With Tensura (`species_tensura`):** the subordinates of every pack member (a Brother's too, one step only) join the pack as members, keep Tensura's own orders, and count `npc_weight_tensura` (default 0.25) each, up to `max_tensura_members_per_pack` (6). `tensura_subordinates_join = false` takes them out again; nothing else of them is touched.
- A pack's own Guards and its allies never attack each other.
- **The network protocol is now 4**: the hub snapshot carries the pack's wolves. A client on 3 and a server on 4 (or the other way round) will not exchange hub data; update both.
- Saves are read as before: a mob's `npc_bond` and the `supernaturalbloodlines_npc_index` file are new and optional.
- **Rolling back:** a Brother stays a plain wolf (its name tag stays) and its bond and the ledger are ignored. **A Brother that loads while the mod is rolled back (or while the part is off) loses its bond** the next time it is loaded with the update, so release the rows of your Brothers (Pack page, Release) before you go back; the ledger heals itself on the update (an entry for a wolf with no bond is removed, a bond with no entry is written again).
- **Brothers and containers:** a Brother only tidies and fills a plain chest, trapped chest or barrel that its owner could open (a claim or any protection mod that cancels the owner's right click on it keeps it out), never a furnace, hopper, shulker box or machine, and never drops what does not fit: leftovers stay where the animal fell. It does not hunt or tidy while its owner is offline.
- **Who may do what:** the pack's leader may give another member's Brother orders and toggle Hunt and Sort; only the owner releases it.
- **A wolf that transforms** (the Werewolves mod swaps the wolf and the human form for a new entity) keeps its bond, token and name; a Brother that leaves the world in any other way (discarded by another mod, `/kill`-like removal that is not a death) is forgotten and its owner told.
- **Chest checks need the owner near:** the "may its owner open it" check is made only while the owner is in the Brother's dimension and within 64 blocks of its post; otherwise the Brother stores and sorts nothing. A Brother loaded with a bond but no ledger entry (a wolf freed while unloaded, or a damaged save) is freed.
- **Over the cap:** when a player joins a pack and it goes over 6 Brothers, the newest rest where they stand and count for nothing until room is made.

### Added
- Pack page: a "Pack wolves" section (rows, an inline profile for the chosen one, orders, Hunt, Sort, Release, Recruit). Admin > Debug: list the pack wolves, release a player's. 11 new settings in Admin > Species and 2 in Admin > Species and Tensura.

### plan 15c: the Alpha Trial

### Upgrading
- **New rite, the Alpha Trial** (`alpha_trial_enabled`, default on; needs Werewolves). A transformed werewolf Beta or Omega of level 10 or more (`alpha_trial_min_level`) performs it on a full-moon night; a moon-crowned Alpha (`alpha_trial_hp_factor` times the health, default 3) answers. Winning gives the performer a spark of their own (a Beta becomes a second Alpha of their pack, an Omega the Alpha of a new pack), so it ends their path to True Alpha for good. A Beta or Omega whose path is still open is **refused once and shown the True Alpha warning in the hub** before anything is taken; the server then lets the rite start for two minutes. Set `alpha_trial_enabled = false` to take the rite away.
- **New network packets** (`trial_warn`, `trial_confirm`, both optional): a client without the mod simply misses the warning, and the rite stays refused for it.
- The rite's challenger is **the player who performs it** (the caster); if someone else stands on the circle's centre the rite is cancelled and the ingredients come back. A player who gave a spark up may take the trial again.
- Saves are read as before: the boss mark of a mob defaults to nothing.
- **Rolling back:** going back to a build before 15c leaves a running trial's boss as an ordinary Alpha with no bar and no end (it stays until killed, and then gives the weaker spark), and a player who won keeps their spark. The `alpha_trial.json` rite disappears with the build.

### Added
- Admin: 3 new settings (Admin > Species). The Rites page has the Alpha Trial card with what it asks and the warning.

### Plan 15b: NPC werewolf packs

### Upgrading
- **Wild werewolf packs now roam on full-moon nights** (`npc_packs_enabled`, default on): once per player per night an Alpha of the Werewolves mod and 3 to 5 wolves, and sometimes a lone wolf, appear 24 to 48 blocks away in the dark, away from villages, and hunt vampires first, then hunters, then players, then prey. A Blood Moon on another night does it at half the chance. Set `npc_packs_enabled = false` to keep the old world. Wild wolves bite like any wild werewolf (a bitten human becomes an Omega).
- **Killing an Alpha of the Werewolves mod now gives a werewolf a weaker spark** (`npc_alpha_spark_enabled`, default on, natural forest Alphas included). It grows into a normal spark while its holder is online (3 days), counts for nothing until then, cannot be stolen, and is lost on a cure. A Beta or Omega whose path to True Alpha is open and protected destroys it instead. Set `npc_alpha_spark_enabled = false` for the old behaviour.
- The Celestials config has a new `blood_moon_pack_chance_factor` (default 0.5; PR #37 had removed it).
- Saves are read as before: the new `weak` field of the wolf layer and the NPC mark of a mob default to nothing.
- **Rolling back:** going back to a build before 15b loses the `weak` field of every player (their weaker sparks, with the time they had grown) and the `npc_mark` of every mob (the wild wolves and Wolf Spirits of the night become ordinary mobs: Werewolves' own wolves stay, tamed spirit wolves stay as ordinary wolves, and nothing removes them at dawn or after three minutes). Nothing else in a world changes; the ledger file `supernaturalbloodlines_npc_pack_nights.dat` can be deleted.

### Added
- Moonblood Surge (a werewolf in a pack: a buff for the pack within 24 blocks, paid for afterwards) and Wolf Spirits (an Alpha: three spirit wolves for three minutes), as granted abilities on the Home page and `/sb pack surge` and `/sb pack spirits`.
- Admin: 17 new settings (Admin > Species) and a "Spawn NPC pack" debug button.
- **Limit:** a pack spawns once per player per night, so a night with a pack is a fact of the world for that player; there is no "leave the area" cancel. A weak spark grows with online time, not active time (an AFK holder grows it).

### plan 15a: the moon calendar

### Upgrading
- **A werewolf gene now awakens at dusk, not at once** (`delayed_awakening_nights`, default 1). A human with the hidden gene who kills a villager or a player is told "something stirs in your blood" and awakens at the next dusk (the overworld clock). The Rite of Lineage and a wild bite are not delayed. Set it to 0 for the old behaviour. The wait is kept through death and logout; joining a faction ends it. **Limit (shortcut):** a player who is offline at dusk awakens at their next login (the check runs only for online players).
- New `full_moon_sleep` (default `off`; `werewolves` or `everyone`): from dusk on a full-moon night the bed refuses the players it names. Nothing changes until an operator turns it on.
- **Server and clients must update together.** The hub snapshot gained two fields (the full-moon sleep rule and a waiting awakening), so the hub channel's protocol number went from 2 to 3. A client or server still on the old number cannot use the hub channel (the hub shows nothing from the server, and the game still connects: the channel is optional); update both sides.
- A frozen world clock (`doDaylightCycle` off) no longer holds a delayed awakening for ever: it also awakens after `delayed_awakening_nights` days of game time since the kill. A queue made by an earlier build of this branch (a single number) is not read; it was never released.

### Added
- The hub's **moon calendar**: the next 16 days of moons with the full moons marked and Enhanced Celestials events ringed. Click the almanac on the Path page, or "Moon calendar" on Home; Esc goes back. Home's "The world now" also says what tonight is, and tells you when the sleep rule applies to you or an awakening is waiting. Both settings have Admin rows.

### spark rules

### Upgrading
- **Alpha and True Alpha are now two separate paths.** Anyone who has ever held a normal spark can never become a True Alpha, however they got it (stolen, inherited, won in the Alpha Trial). The old rule only looked at stolen sparks. **Migration:** everyone who is an Alpha when you update counts as having held a spark (it is read from the rank on load, so nothing is rewritten and nothing to run); existing True Alphas are unchanged. A Beta or Omega who has never held a spark keeps their path. An ex-Alpha the pack index still has a tombstone for is marked at their next login. **Limit (shortcut):** an ex-Alpha who lost the spark before this version and has no tombstone in the pack index is not caught: they count as never having held one, and nothing can recover it because the history was never recorded.
- **Back up `playerdata` before updating and do not roll back.** The wolf layer gains three fields (`held_spark`, `protect_path`, `pre_apex`); an older version drops them on its next save, which would reopen the True Alpha path for every ex-Alpha.
- A True Alpha now counts as holding `max_stacked_sparks` while active (full bonus and the top Roar tier), cannot steal a spark, and cannot have one stolen. Sparks they stacked before this version are absorbed into the full count.
- Giving up a spark to heal now destroys it: the healed player stays what they were (no new Alpha). If the healer led the pack, the strongest other Alpha leads it; with none the pack dissolves.
- New player setting "protect my True Alpha path" (on by default while the path is open; `/pack protect on`, and `/pack protect off confirm` to turn it off, which the hub asks to confirm). Protection covers **kills only**: a kill that would steal a spark destroys it instead. A pack inheritance (the leader is cured or leaves) still passes the spark to the strongest Beta, protected or not, and that closes their path; protection never dissolves a pack. A kill cannot ask, so it never shows the warning; **the Alpha Trial warning ("Taking a spark ends your path to True Alpha for good", with "Keep my path" focused first) waits for plan 15**, when the trial exists. A protected kill of someone who was not fighting you still turns the eyes blue and closes the path, and says so.
- `alpha_primeval` is offered only to a werewolf who holds a spark (an Alpha, or a True Alpha who is active), so a Beta who fell back cannot evolve again.
- An `alpha_primeval` who loses their spark (or a True Alpha who goes dormant) goes back to the race they had before; the race and its skills return when the spark does.

### Removed
- The per-person Call action on a Profile (the Call button of the Bloodline page does the same for the whole line).

### Changed
- The "+N more" of the Invite picker is a plain line with its reason, a cut label that only fits the ellipsis shows it, and a pack request from an offline sender says "request" for invites and alliances alike.

### celestials: Enhanced Celestials 2

### Upgrading
- **Nothing changes unless Enhanced Celestials 2 is installed.** There is a new part switch `parts.celestials` (on by default, restart required) and a new file `supernaturalbloodlines-celestials.toml`. Enhanced Celestials is optional (any version loads; 2.0.3.x is the tested one) and is never bundled.

### Added
- New part `celestials`, reading Enhanced Celestials 2 lunar events by reflection (no mixin, no dependency). An event is a second layer on top of the real moon: rites, the Werewolves forced shift and moon control keep following the real full moon.
- Blood Moon: a vampire's bite gives x1.25 blood (`blood_moon_bite_bonus`). Blue Moon: every rite costs x0.8 altar power (`blue_moon_rite_cost`). Super moons: the Rite of the Moon, the Silver Moon and Immortality cost x0.75 (`super_moon_rite_cost`). Super Blue Moon: the Werewolves forced shift is skipped for everybody (`super_blue_skips_forced_shift`). Harvest Moon: vervain and the wolfsbane strains drop double (they are in EC's `harvest_moon_crops` tag).
- Our lunar eclipse is shown as an Enhanced Celestials event (moon colour and light; our own chat notice is always sent). Our own roll, chance and gameplay are unchanged; with another event already running nothing is mirrored and our own notice is sent.
- The hub's almanac (all three looks) rings the days that have an event and says "Blood Moon in 3 days."
- `-PecJars=<folder>` (build): puts Enhanced Celestials' jars, downloaded by hand, on the dev run classpath (`runServer`, `runGameTestServer`). Off by default. With it, a headless server and the game tests were run against the real Enhanced Celestials 2 Core 2.0.3.4 and Default Lunar Events 2.0.1.4 (our datapack event decodes, and starting and ending it works).

### Changed
- `EclipseClient` no longer draws its own moon disc when Enhanced Celestials already colours the moon for our eclipse (the fog and sky tint stay).
- The Admin page has a section Celestials, and the Parts list one more switch.

### UI first: the hub pages

### Upgrading
- **Update the server and every client together.** The hub payloads moved to protocol `2`: a client and a server on different versions have no channel to each other (nothing breaks, but the hub shows no server data).
- **The Admin page writes the COMMON tomls.** An operator (permission level 2 or more) can change COMMON config keys from the hub; the change is saved to the server's file at once. Client files (`*-client.toml`) are never written by Admin. A key that needs a restart says so.
- **There is a new save file:** `supernaturalbloodlines_profile_knowledge` (what each player has discovered about others, and each pack's pool). It is created on first use; nothing to migrate. The pack index also records when each member joined (days in the pack); members who were already in a pack before this version start counting from the first world load on this version.
- **A pack's discoveries belong to the pack while you are in it.** What anyone in a pack finds out about someone is shared with every member, but only as long as you are a member: if you leave, are kicked or the pack dissolves, you keep only what you discovered yourself. (The discoveries are read from the pack's pool, not copied into each player, so nothing to clean up; a world that already held copies made during the unreleased builds keeps them as the player's own.)
- **Pack invitations:** an invitation or alliance request is voided when the player it was sent TO logs out. One whose sender is only offline stays open until it runs out; answering it then says the sender is offline and keeps it.
- **Back the world up before updating.** A downgrade is safe for the rest of the world but not lossless: an older version does not know the join times in the pack index, so its next save drops them, and re-upgrading starts the day counts again. The discoveries file `supernaturalbloodlines_profile_knowledge` is left untouched and unused by an older version, so the discoveries are back when you upgrade again.

### plan 17a, Original bloodlines

### Upgrading
- Line death is now ON by default, offline players included. Set `original_line_death = false` to keep the old behaviour. `sireline_death` is ignored. The server logs one warning at start if its species config still has the old key.
- Deaths the old rule still owed offline players are paid at their next login as deaths of their new line. With `original_line_death = false` they are dropped (and logged), not paid.

### Added
- Every vampire belongs to the line of an Original (players and NPC vampires; a creature turned by a player takes theirs). Config: `original_visibility`, `npc_line_weights`, `line_rites_enabled`, `imprisonment_ring_max_radius`, `imprisonment_rite_seconds`.
- The Rite of Revelation also reveals the Original of your line; the Bloodline page shows it as "?" until then.
- Rite of the Broken Line (frees the target only) and Rite of the Imprisoned Original (frees the target's branch; the Original must stay inside a closed mountain ash circle for 30 s). Both need a witch-type performer and a lunar eclipse (which needs Werewolves).
- A warning to the line when a player Original is desiccated, in the dying state or downed (NPC Originals arrive with the boss update).
- The Bloodline page in the three themes: the line as a tree with the crowned Original, a broken link and an open padlock for the freed, and the five states.

### Changed
- `original_line_death` (on by default) replaces `sireline_death`: a white oak kill of an Original kills their whole line, not only the ones the sire tree reaches.

### Removed
- `sireline_death` (it was off by default; the old key is ignored, and an offline death it owed turns into one of the new line at the player's next login).

### plan 16b, Grimoire v2

### Changed

- **The Rite of Severance clears the Tensura name (R101b, owner ruling).** When the severed sire is the player's Tensura owner, the player's Tensura "named" status is cleared too, so someone else can name them later; the EP and stats the naming gave stay. An owner who is not the severed sire is left alone, and so is the name. New COMMON config `severance_clears_name` (default on; off keeps the name) in `supernaturalbloodlines-species_tensura.toml`. Re-siring after a severance names the player again and pays Tensura's naming reward again; the new COMMON config `resire_naming_reward` (default on) turns that reward off (the new sire still pays Tensura's cost and the player is still named). The name goes whoever gave it, as long as the severed sire is the owner; the player is told in one line (`supernaturalbloodlines.rite.name_cleared`) and the visible custom name goes too. The recorded ex-sire of a severed player cannot evolve them by hand: their naming is forced to LOW. After a cure the old sire can sire and name them again like a new sire. The sever, re-sire and re-name loop is accepted as the cost of the rite (owner ruling): it is capped by Tensura's `maxEPGain` and `lack_EP`, and each re-naming also refills magicule and aura. No mixin. Fixes the order in `SubordinateLink` (the owner was already cleared when the severance looked for it, so a name clear would never have run).

### Added

- **Plan 14, review round 8.** A duelist who logs in late (after their own window) while the other one is still away with time left no longer forfeits at once: the duel keeps waiting for the other and tells the late one so; they forfeit when the other returns in time, and nobody wins when the other's window ends too. A result that could not be applied tells each online player once (it was told twice).
- **Plan 14, review round 7.** Leaving right after the other duelist dropped no longer wins the duel (the rule that the first to leave loses is gone): each duelist has their own reconnect window, the duel stays paused while either is away, somebody still away at the end of their own window forfeits, and if both stay away past both windows nobody wins, the pair is barred and both get a notice. The duelist who is away is told when a death ended the duel, and a winner who is away is told when a result could not be applied. A challenge that was only asked and ends because of another dimension no longer mentions a 10 minute bar.
- **Plan 14, review round 6.** A duel called off because one of them changed dimension bars the pair again. Each duelist gets one wait per duel (a second disconnect is a forfeit), and when the other one leaves while somebody is away the first to leave loses it; both read the outcome at their next login. You cannot remove the player you are dueling (`/pack kick` refuses; leaving the party mid-duel waits until it ends). A death while the duel waits for somebody ends it instead of settling it, a late return is told straight away how it ended, and the returning duelist is welcomed back.
- **Plan 14, a reconnect window for a duel (owner ruling).** Losing the connection in a leadership duel that is on no longer forfeits it at once: the duel pauses, its 2 minute clock stops and the other duelist is told they have `duel_reconnect_seconds` (60, 0 = the old instant forfeit) to come back; if they do, both are told and it goes on, and if the wait runs out it is a forfeit with a notice at the next login. If the other one leaves too, the duel is called off.
- **Plan 14, review round 5.** **Leaving the pack:** a werewolf Beta who ran `/pack leave` got no kill grace (the state change took them out of the index first) and the old pack's party was synced from the wrong pack; now the pack and the grace are noted first, and leaving the pack's party counts as leaving by choice too. The grace follows a pack that changes hands. **Duel:** the credit for a blow is given only when it landed (`LivingDamageEvent.Post`); a death of something else, a kill by a third player, and walking out of range all bar the pair, with their own messages (a pair that called a duel off is told so, not that it fought); the board is cleared when the server begins to stop and a shutdown settles nothing; somebody who logged out of a duel is told at the next login how it ended; the refusal after a cooldown no longer overflows. **Alive time** is written even with the absence check off and when the clock went back, a shifted time never lands in the future, and the stop handler survives a missing overworld. The Grimoire row keeps its crown on a stacked row unless the rank would not fit beside it, and the selection tint covers the whole row.
- **Plan 14, review round 4.** **Absence:** a restart no longer erases it: the world keeps the last time it knew the server was running and at the start moves every recorded time forward by exactly the downtime; every online pack member is renewed hourly, not only leaders. **Leaving the pack:** the grace is for `/pack leave` only (a kick or a dissolved pack gets none), it survives joining another pack and a change of leader of the old one, and the killer is told when the grace is why there is no spark. **Duel:** the server keeps the tick of the opponent's last blow (vanilla forgets it after 5 s), the void is a death, no teleport out of a wall and lava rescue only to a spot in line of sight, logging out while it is on is a defeat, and walking out of range ends it and bars the pair. A True Alpha victim is told only about the sparks stacked on theirs. The Decline link goes under Accept when it does not fit, and "Alpha ├ùN" is never cut.
- **Plan 14, review round 3.** **Absence:** the successor must be online or seen within the window, so two absent Alphas never pass the lead back and forth; a server start resets every recorded time and an online leader's time is renewed (a crash leaves no logout); the new leader is told they lead; the notice for the old leader is never dropped for room. **Duel:** a challenge that ran out no longer keeps a leader busy; a duel that ran out bars the pair like a settled one; a death by lava, a fall or a mob is a defeat only if the opponent hit them in the last 10 seconds (otherwise the duel is off and the death stands), with 5 seconds of Fire Resistance and a way out of the lava; the board is cleared when the world stops; refusals say the minutes left. **Leaving the pack just before a kill gains nothing** (`left_pack_grace_minutes`, 10). A kill inside the pack awakens no gene and makes no blue eyes. A True Alpha who leaves hands the pack to a second Alpha first. Spark messages (gained, capped, lost, reset). A party removal that fails is tried again. The hub: Accept and Decline name the challenger, the leader row says Leader, and the rank is never the part that is cut.
- **Plan 14, stacked Alpha sparks (the Deucalion factor, owner ruling).** An Alpha who kills an Alpha from **outside their pack** keeps their own spark and takes **every spark the victim had** on top (up to `max_stacked_sparks`, default 5); a werewolf who was no Alpha becomes one with the victim's count. Each spark past the first adds **+10%** to the Alpha rank's attack and health bonuses and **one tier of Strength** to the Alpha Roar. A True Alpha's own spark is never taken, only the stacked ones. The cure, `/pack heal`, losing the faction and being robbed drop every stacked spark with the rank. The hub shows "Alpha ├ù3" on the Alpha's row in all three themes, in the Pack page's rank line and on the Bloodline page. Old saves have one spark.
- **Plan 14, the leader (owner rulings).** An ordinary death of the leader changes nothing. **A kill inside the pack, outside a duel, changes nothing at all** (this replaces "killing an Alpha of your own pack steals the spark": no spark, no lead, no rank, whoever kills whom). A leader offline for **`absent_leader_days` (7, 0 = off)** real days loses the lead to the strongest second Alpha at the next check, keeps their spark and stays a second Alpha; the pack is told and the party moves. A True Alpha's spark is never stolen.
- **Plan 14, review round 2.** **Duels:** the loser gets a 5 second guard against the winner only (no more Resistance), the same two wait 10 minutes after a duel and a refused or ignored challenger waits 5, the leader can decline (`/pack challenge decline`, and in the hub), any death of a duelist is his defeat (a kill by another player still calls it off), both must be within 64 blocks in one dimension, a pack that changed during the fight is not promoted, and every way a duel ends tells the two why. **Packs:** only a member can be named an Emissary, a stale Emissary is dropped when they leave, parties of packs that dissolved or changed hands are cleaned up (our mirrored members leave, the owner's party stays), a refused party add is told once, notices are a short list per player, a damaged entry of the pack file is skipped instead of losing the file, and a member who takes the spark of their own leader stays in the pack as a second Alpha. **Party link:** five failures in a row switch it off (tested), a single one does not. **Hub:** the challenged leader can accept or decline, the Tensura ledger puts a long rank under the name, and the detail buttons are short with the name in the confirmation. **Upgrading:** packs that exist already get a party on the first run; set `opac_link_enabled=false` before upgrading to opt out.
- **Plan 14, leadership (owner ruling).** **A joining Alpha never takes over:** the sitting leader stays leader whatever the newcomer's level or rank, and a level-up does not move the lead. The strongest Alpha is only the **successor** when the leader leaves, is cured, loses the spark or gives it up. The lead otherwise changes in a **leadership duel**: `/pack challenge <leader>` by a second Alpha (or the hub's **Challenge for leadership**, with a confirm), `/pack challenge accept` by the leader, a fight to the first defeat in which the loser is left at 1 HP, the winner leads and nobody loses the spark. It runs out after 2 minutes and is called off by either leaving, logging out or being killed by someone else. Allied packs' PvP immunity covers Packmates too (documented).
- **Plan 14: packs.** **Anyone can join a pack** (a non-werewolf is a Packmate with every perk of the pack, the pack has no size limit) and **/pack kick <player>** removes a member, online or not. **Alpha Packs:** a pack can have several Alphas, the strongest leads (True Alpha, then Werewolves level; the sitting leader on a tie), only the leader invites and kicks, and when the leader loses the spark the strongest other Alpha takes the pack before any Beta does; killing an Alpha of your own pack still steals the spark. **Allied packs** (/pack ally invite|accept|remove) cannot hurt each other and the Roar spares them; they share no perks. **Open Parties and Claims** (and Team Claims): the pack is the party (the leader owns it and everyone else is a plain member) and leaving the party leaves the pack; it is optional, reached by reflection, and not yet seen with the real mod. The hub's Pack page shows the leader's crown, Alphas, Packmates and allies in all three themes, with confirmed Remove and End-the-alliance actions. /sb pack is the same command tree. The Alpha Trial hook (AlphaTrial.win) is in place for plan 15. Old pack files load as they were.
- **The Grimoire is a real open book now.** A leather cover with a gold line, two parchment pages with spine shading and stacked page edges and page numbers, index tabs out of the right edge (with their icons), wax seals on cords below the book, a brass clasp (the look button) and a close mark, SP and EP as a red ink margin note on the left page, and on the Path page an almanac of the next six moons ("the full moon rises in 3 days") and an ink sigil with the live player model (drag it to turn) and your ladder's progress as a ring of ticks.
- **Two new pages in every look: Guide and Loadout.** The Guide has chapters for what you are (your creature, then your magic race) and for how the hub, the path, skills, quests, rites, the bloodline, the pack, the loadout and the moon work. The Loadout page is the Loadout tab of the Skills page on a page of its own (the tab stays), and it shows only with the ability HUD. A Ghoul can read the Guide while the other pages wait. Keys 1 to 8 now reach them.
- The three looks draw their page icons from the new icon atlas.

### The finished hub and HUD (16g)

- **The tracked task** shows at the top centre, under the boss bars, instead of on top of Tensura's status (client setting `tracker_anchor`).
- **The slot columns** stand 3 pixels above the bottom edge, so no slot is cut at any GUI scale. **Bite** has its own fang icon, a rune stands in for an icon a mod does not have, the cooldown is a small "4s" label over the dimmed icon, and the Alt panels wrap their text.
- **Contrast:** the Blood Moon's red buttons were 3.6:1 and are darker now; the check covers the floating bar, the Tensura title bar and info pane and the HUD.
- **Skill names** on the radial tree no longer split in the middle of a word.

### The ability HUD in the hub's look (16f)

- **The slots follow the hub's theme:** inked tiles with wax key badges (Grimoire), round slots with gold key letters (Blood Moon), hexagons with key tabs (Tensura). Real icons, a clockwise cooldown pie with the seconds, a gold glow while a skill is active, a lock on actions you have not unlocked, and a ring of blood round Bite.
- **Caps Lock now switches the mode** (it was Alt + Caps Lock) on a new install. It works with Alt held too, and it can be rebound in Controls. **Upgrading:** a game that has run an earlier version (v0.2.0) keeps the HUD mode key it saved, Alt + Caps Lock; a new install gets plain Caps Lock. To switch, set "HUD mode" in Controls (or delete the `key_key.supernaturalbloodlines.hud_mode` line from `options.txt` while the game is closed).
- **Hold Alt** for the other mode's six slots and one panel per column with what each slot is. A werewolf sees the full moon's forced-shift countdown for the last five minutes. After ten idle seconds the slots fade to 40 percent.
- **Track on HUD works:** pick a task on the hub's Path or Quests page and its line and progress bar show at the top centre, under the boss bars.

### States of the hub (16e)

- **Ghoul:** Path and Guide only; a grey moon with the time left, the other tabs locked. **Two ladders:** a bookmark per ladder with a ready dot. **Empty pages:** one line and a button to what explains it. **The look button** is a menu; Tensura is greyed without Tensura. Clearing a slot asks first. The Tensura look's title strip and ladder labels no longer overlap at any size, and its page list is icons only on a narrow window.

### Tensura v2 (16d)

- **Tensura's window is a status window:** a title bar ("Status ┬╖ Path"), the stats line and a Theme button, a page list with Other mods under it, a teal magic circle with hexagon rings and a hexagon ladder, and an info pane on the right that holds the selection, its tasks and its buttons. Skills are hexagon nodes. No bottom bar.
- **Blood Moon's Quests, Rites, Guide and Loadout** are now pill pages (source filters, task cards, a grid of rite cards, a chapter list, round slots), its actions are pills in the floating bar, and the moon glows.
- Wax seals are never cut by the page number any more, at any GUI scale.

### Blood Moon v2 (16c) and the Grimoire follow-ups

- **Blood Moon is redrawn:** the moon is the emblem and fills as you climb (rung gems down its left, an almanac under them), a round icon rail on the left and a round launcher rail on the right, SP and EP and a round look button top right, task cards on the right of Path, and a floating bar along the bottom for the chosen rung, skill or pack member. Skills is a radial tree round the moon with tab pills; Pack is the portrait ring round the moon with the ledger in a card. Quests, Rites, Bloodline and Guide use the book pages in two dark cards.
- **Skill nodes have icons** (a boot, an eye, a fang, a shield...) and three states: owned is filled, available has a gold ring, locked is a faint dotted ring. Radial names wrap to two lines and stay inside the page.
- The Grimoire's clasp stays on the book's corner at every scale, lists clip above the page number, and a dev screenshot flag (`.demo=true`) fills the hub with a pack, a family, rite items and learned skills.

### The Grimoire pages (16b, second part)

- **Skills:** the chosen skill is written on the left page (name, one learned-or-not pip, a drop-cap description, leaders for cost, requirement and source, the LEARN wax seal and a red "Put in a HUD slot" link that opens the Loadout), and a radial tree is on the right page, the sigil with your model in the middle and a medallion per skill round it (arrow keys move through it). A mod's own tree and the loadout slots are still reached from the tab row above the tree. Skills have no ranks in this mod, so each shows one pip.
- **Quests:** a filter row (All and one per mod), tasks grouped under the rung they belong to, the chosen task on the facing page with its mod tag, progress circles, the reward by a leader, a "Hide finished" link and the CLAIM seal.
- **Rites:** an index with the altar power and whether you can perform each rite; the facing page has the ink circle, the ingredients by leaders (in hand when you carry them, missing when not) and a link into Enchanted's book.
- **Bloodline:** a family tree with player faces (their own skin when the client knows them) and genes in stoppered vials.
- **Pack:** a ledger with leaders, the pack's portrait ring round the sigil (Alphas red, Betas gold, Packmates blue, Brothers brown, the rest small and pale), the ACCEPT seal, and a leave link that asks first.
- **Guide:** contents in roman numerals with leaders to the page, the chapter with a drop cap, and a "Turn the page" link.
- **Loadout:** "Your Hand" (the slots) and "Abilities you know", in every look.
- The book is bigger on a big screen (up to 496 x 300 GUI pixels).
- A development screenshot driver (see docs/hub-ui-kit.md) can photograph every page without a click.

### Not yet in the Grimoire (after this)

Skill ranks (there is one pip per skill), the Counts and Resets lines of a quest, the pack's name, its attack bonus and Anchor, "Bite into a Beta" and "Remove from pack" (no server command for them yet), the family tree's roles and "you cannot harm him" note, and the eclipse in the almanac need data that does not exist yet. The tab labels under the icons are tooltips. "Track on HUD" works with the ability HUD (see 16f).

### plan 16a, hub UI kit

### Added

- **A button in the hub switches the look** (Grimoire, Blood Moon, Tensura) and saves it to the same setting as the config. Tensura's window gets a title strip for it.
- **Number keys 1 to 8 jump to a page** in the hub (not with Ctrl, Alt, Shift or Super held, and the hub key wins if it is bound to a digit). Tab goes through the navigation (page tabs, launchers, the look button) before the page; the buttons of a page's detail come last once a page uses the new detail contract.
- **The UI kit for plan 16** (docs/hub-ui-kit.md; pages ask first for keys and drags, themes own the emblem and the counters): a model-in-ring emblem, tick progress ring, radial layout with arrow navigation, rank pips, source tags (SB, VMP, WW, ENC, TEN), round and hex medallions, the pack portrait ring (ready for plans 14 and 15), a shared detail contract each theme draws in its own place, a confirm dialog (Esc cancels, Enter alone never confirms) and a 36-sprite icon atlas drawn by `tools/gen_icons.py`. The Grimoire, the Blood Moon and Tensura's status window are built on them (16b to 16d).

### plan 13d, compatibility hardening

Checked against Vampirism 1.10.13, Werewolves 2.0.3.4, Tensura 2.0.1.5 and Enchanted 4.2.7.

### Fixed

- **Werewolves' Free Will skill is moon control.** Its owners could not shift at will under the moon gate (`moon_bound_werewolves`, still on by default). It now counts as full control.
- **Ladder-skill modifiers are stripped with their part.** The `skill/<id>` attribute modifiers belong to the supernatural part, so switching it off removes them at the next login. `For-Server-Owners` has a "Before removing the mod" section with the exact `/attribute ... modifier remove` commands for every modifier id this mod adds.
- **Covered keys are taken only where the HUD works.** The HUD takes other mods' keys only while `hud_enabled` is on and you are in a world whose server has the HUD. Leaving the world, joining a server without the mod and `hud_enabled = false` give every key back.
- **The vampire line and other factions.** A hunter or a werewolf (or anyone who cannot join the vampire faction) can no longer evolve into Tensura's vampire line, which pulled them into the vampire faction. A player with no faction still can: the evolution drives the race and the mod joins them to the vampire faction.
- **A cured werewolf gets back the race this mod replaced** (a human is human again), unless they evolved to another race themselves.
- **`undead_treatment_enabled = false` also stops Tensura's undead and holy-exposure answers for our apex races** (the tag entries cannot be made conditional in this NeoForge; a datapack override is documented).
- **`only_alphas_turn`** (default on) can be switched off to give back Werewolves' own rule that any werewolf's bite infects.
- **Enchanted mixins that did not apply are in the log as warnings**, and the hub shows rite tasks as unavailable instead of leaving them at 0 when the hook that sees a rite finish is missing.
- **Optional dependency ranges** are wider (Tensura `[2.0.1,2.1)`): FML stops the whole game when an optional mod is present but out of range. A version outside the tested series loads with a warning.
- **A sneaking siphoner can still trade** with a villager or a trader.
- **The Tensura race feed** takes blood from a victim only as far as the vampire really got it (no drain for a full vampire, a vervain victim, or a Vampirism vampire victim).
- `venom`, `sireline` and `rejected_bite` damage no longer bypasses creative invulnerability.

### Changed

- **Elder's Skin (S-VAM-7) enables Vampirism's own `less_sundamage` skill** instead of our own x0.75 on the sun damage. The skill is taken back when S-VAM-7 stops being active (a respec, a lost race) or the supernatural part is off, but only if this mod enabled it: one you had or bought yourself stays. The hub shows S-VAM-7 as covered (and the server refuses to sell it) when you already have the Vampirism skill.
- `/sb pack` and `/sb bloodline` work like `/pack` and `/bloodline`.

### Docs

- Documentation drift fixed (parts count, mixin counts, versions, the mixin notes, the HUD settings).

## 0.2.0-alpha (2026-11-15)

### The six HUD slots (plan 13, phase 13b)

- **Balance pass (the designer's drafts are final).** Every value marked draft is settled and the marks are gone; the table with the reason for each is docs/balance.md, and BalanceInvariantsTest keeps the rules (apex rung 5 SP / 100,000 EP everywhere, costs rise with the rungs, a tree costs 80% to 110% of its ladder, no wait over 60 days). Changed: Old Blood 2 SP rung 1 to 3 SP rung 2, Primordial Mind 5 to 4 SP, Pack Heart 3 to 4 SP, the Alpha rung 6 to 5 SP, the Primeval rung's werewolf days 100 to 60, lpha_primeval health 1000 to 900. Everything the owner set stays.
- **13c review fixes.** The race feed no longer drains a victim for blood a full vampire cannot take, nor a Vampirism vampire victim (the species and supernatural parts decide that bite), a failed blood draw keeps the originals for the whole session, and the docs now say that Vampirism draws its own blood bar only in survival and adventure.
- **Player-ready defaults (13c Task 3).** Every setting of the hud part starts on, the HUD needs no setup, and switching the part off puts every hidden key back (checked in a real client). `HudPartOffGameTests` and `DefaultsTest` keep it that way.
- **Tensura's race feed fills Vampirism blood (13c Task 2).** A Vampirism vampire who uses Tensura's vampire race ability on a creature gets 2 Vampirism blood, taken from the creature, and can use it when thirsty even at full health (one mixin, `tensura_feed_fills_blood`; the hud part is now at 2 of 3 mixins).
- **One blood value (13c Task 1).** With Tensura installed a Vampirism vampire's blood is shown in Tensura's food spot, with Vampirism's blood bar and Tensura's food number hidden while it is (`blood_in_food_spot`, on by default; both come back when it is off or when you are not a vampire). Without Tensura, Vampirism's bar stays.
- **HUD review fixes.** Nothing is sent to a server without the mod's channel or after a disconnect; a slot key pressed as a screen closes is ignored; Tensura's own HUD setting is handed back whenever a Tensura or ManasCore screen is open, on logout and on shutdown, so it can never be saved as off; a window that is too narrow lifts a slot column above the hotbar; a logged out player's held key is forgotten and a release always ends a feeding.
- **Vampirism and Werewolves slots, and the Bite key press (13b Task 3).** In Supernatural mode (the mode key, Caps Lock since 16f) a slot key now uses the action in that slot: a lasting action toggles like Vampirism's own key (and for a hybrid, Werewolves' actions too), and **Bite does what your form does**: hold the key to keep drinking as a vampire. The server checks everything: the action comes from your own loadout, it must be unlocked in your faction, and every key press (a refused one too) counts against `rate_limit_per_second`. The six slots now know their cooldown and state; the boxes that show them are still to come.
- **Tensura slots (13b Task 2).** (Mixin budget of the hud part: 1 of 3.) With Tensura installed the six slot keys (R F V Z X C) work again: slots 1 to 3 are your active preset and 4 to 6 the next one, like Tensura Slots, and they send what Tensura's own keys send (hold Alt to change a skill's mode). A skill in the next preset now fires without Tensura Slots (one mixin, off with `next_preset_active = false`). Tensura's own HUD is not hidden yet and nothing is drawn by us yet: the layer comes in Task 4.

- **The loadout (13b Task 1).** The six Supernatural-mode slots are saved per player (kept on death). A new player has **Bite** in slot 1; you can move it or clear it and it is never put back. The server decides what can go in a slot: Bite, or an action your current faction has unlocked. Every request counts against `rate_limit_per_second`, refused ones too. Nothing shows it yet; the hub's Loadout tab and the HUD itself come in the next tasks.

### The supernatural HUD, the Bite action (plan 13, phase 13a Tasks 1 to 3)

Spec `docs/superpowers/specs/2026-11-14-supernatural-hud-design.md`. New part: **hud** (needs no mod; Tensura, Vampirism and Werewolves are optional extras). No mixin yet (0 of 3, three reserved).

- **The `hud` part.** Config key `hud`, files `supernaturalbloodlines-hud.toml` (rate limit, bite reach, three reserved mixin switches) and `supernaturalbloodlines-hud-client.toml` (HUD on, hide covered keys, hide Tensura's skill HUD, blood in the food spot, mode). `-PpartsOff=hud` switches it off.
- **The Bite action (R110).** What a bite does by form: the Werewolves bite in a transformed wolf form, Vampirism's blood drinking for a vampire, **our own feeding for a hybrid, Original hybrid or tribrid in human form** (+5 blood thirst, the victim takes 2 damage so venom still poisons a vampire), the turning bite, and nothing for anyone else. The server checks the target (same world, in reach, in sight, alive) and a 20-tick cooldown, and every refusal says why. Nothing fires it yet: it gets its slot with the ability HUD in the next phase (no new key).
- **The turning bite (R20e).** A human in the turning can finish it by biting a human-like creature (new damage type `turning_bite`).
- **Review fixes.** The hybrid feed and the turning bite respect claim and PvP mods (they fire the attack event first). A spectator, a dead or a sleeping player cannot bite. Vampirism's drinking is limited to the player's interaction range (3), so a bite it ignores is refused instead of counted. The hybrid feed drains the victim's Vampirism blood (2), so a drained creature gives nothing, and it needs the werewolf faction.
- **One keymap and covered keys (13a Task 4).** New keys, all in game: **Slot 1 to 6** (R F V Z X C) and **HUD mode** (Alt + Caps Lock then, Caps Lock since 16f); they do nothing until the HUD arrives. The keys of other mods that the HUD replaces (Tensura's Ability 1 to 3, Tensura Slots' 4 to 6, Vampirism's Suck blood and Toggle action 1 to 9, Werewolves' Bite) are unbound and hidden from Controls, also from Controlling and its search. Your own binds are first saved in `config/supernaturalbloodlines-hud-keys.json` and come back when you turn `hide_covered_keys` off or the `hud` part off. A key you rebound yourself in the meantime is not overwritten. No mixin.
- **Final review fixes.** The record of your original keys is written before any key is unbound (and nothing is unbound if it cannot be saved), replaced in one step, and never overwritten when unreadable: it is kept as `.bad-<time>` and covering waits until you remove it (recovery steps in the wiki). Ids that left the covered list are given back. A bite on a player who is not a vampire takes their food level, like Vampirism's own. Vampirism's drinking refuses a dying or bat-form biter.
- **Hooks for it.** `HybridFeed`, `TurningFeed` and `BloodlessPlayers` (shared); `BloodThirst.addThirst`; `TurningHandler.wouldComplete` is public.

### Hub themes (plan 12, phase 12f)

- **Two more looks for the hub**, picked with `hub_theme` in `supernaturalbloodlines-hub-client.toml` (it can be changed while the hub is open). **Blood Moon**: a dark screen with a red moon that fills as you climb, rungs as gems around it, pages and other mods on rails at either side. **Tensura**: Tensura's menu style, wider, with pages and mods as two lists; only with Tensura, otherwise the Grimoire. Same pages, actions and keys in every theme. Some of the Grimoire's tag colours are darker so all text is readable.

### The hub (plan 12, phase 12e)

Spec `docs/superpowers/specs/2026-11-14-supernatural-system-design.md` (The hub). Part: supernatural (and species for the names). No new mixin.

- **The hub screen (Tasks 1 and 2).** Press Home to open it (and to close it). One screen model with themes as skins; the theme is a client setting (`hub_theme`), and the **Grimoire** (an open book with ribbon bookmarks) is the default and the only one so far. **Path** shows your story and each ladder you climb, rung by rung, and the next rung's tasks with their source tags and a wax stamp to claim a done one. **Quests** lists every active task and open skill quest, with the chosen one in full (progress, the mod's own hint). A Ghoul sees the turning. Keyboard: Tab, arrows, Enter. Skills, Rites, Bloodline and Pack come in the next tasks.
- **The rest of the hub (Tasks 3 to 5).** Skills: learn our skills with SP and unlock your Vampirism or Werewolves skills with that mod's points (the Loadout tab comes with the ability HUD). Rites (your rite tasks, and every rite of ours the server has with power, circle and items, yours first), Bloodline (the family tree up and down, a call button, genes as Unknown ? until discovered, Tensura EP) and Pack (only for werewolves and hybrid types; accept and leave). Path shows the Tensura race and EP. Wax seals open Tensura's status menu, Enchanted's book and your Vampirism or Werewolves skill tree unchanged, and Esc brings you back to the same page. Tensura's menu has a fifth tab for the hub (no mixin). The hub key is now **Home** (J is JourneyMap's), and it also closes the hub. Level steps show your current level.
- **Hub snapshot.** Opening the hub asks the server for the names it shows (sire, sired, pack members and ranks, the Five's count, severance) and your own genes as your client may know them. Nothing of other players' state is sent.
### Apex additions (plan 12, phase 12d)

Spec `docs/superpowers/specs/2026-11-14-supernatural-system-design.md` (Apex races, D1 and D2). Parts: species_tensura, supernatural_tensura. No new mixin (species_tensura stays at 2 of 3).

- **Two new apex races (D1).** `elder_vampire` for a plain Vampire (undead, bitable) and `alpha_primeval` for a plain Werewolf (not undead, R103; bitable). 2,000,000 EP each. Stats and signature skills are final (balance pass, see `docs/balance.md`). They are registered whenever Tensura is installed, even with `species_tensura` off, like the other seven. **Before removing the mod, reset players on any of the nine apex races** with Tensura's race command.
- **Offered from every Tensura line (D2).** The apex race appears at the third tier of the line your Tensura race is on: a saint of the human, dwarf, elf or merfolk lines (as before), **Vampire Lord** on Tensura's vampire line (vampire, overcomer, lord, divine: the overcomer is the tier below, checked in Tensura 2.0.1.5) for vampire, Original, hybrid, Original hybrid and heretic, and **Spirit Beast** on Beastfolk for werewolf, hybrid and tribrid, and for a witch or siphoner who is also a werewolf (a werewolf is on Beastfolk and the magic ladder stacks on it). A witch- or siphoner-werewolf can be offered two apex races. **Beastfolk is now a line of its own:** a heretic, Original, Original hybrid or hunter on Spirit Beast or Divine Beast, and a witch or siphoner who is not a werewolf, is no longer offered an apex race from there (they still are from a saint). A witch or siphoner vampire is a Heretic, which has its own apex, so the vampire line is unchanged. Also recorded in `docs/parts/species_tensura.md`: with no apex rung on the ladder the gate is open; S-WOL-8 uses Roar's Echo's cooldown and buffs the Betas the roar reaches; a race change is noticed on the 200-tick pass.
- **The apex rung gate.** With the ladders on, the offer also needs the top rung of that race's ladder (L-VAM-6, L-ORI-5, L-WOL-6 and the rest). Without the supernatural part, for a player who has not been migrated yet, or when the ladder has no apex rung (no Tensura, or `supernatural_tensura` off), nothing changes.
- **`tensura_tier`** works: the apex task of each ladder is done while your Tensura race is at the apex tier of a line your race may be on, read for each of your races (so a werewolf witch on Beastfolk finishes the werewolf's task and not the witch's).
- **True Alpha on `alpha_primeval`.** A True Alpha who is a werewolf now has the apex race's stat bonuses x1.5, and is granted S-WOL-8 Primeval Roar the moment they become a True Alpha on that race: the Alpha Roar with Roar's Echo's cooldown, twice the range (64 and 32 blocks), and +10% attack for 30 s for the Betas it reaches. A dormant True Alpha (cured or out of the werewolves) has neither until they rejoin; a normal Alpha never has them. The numbers are final.

### Skills (plan 12, phase 12c)

Spec `docs/superpowers/specs/2026-11-14-supernatural-system-design.md` (Skills). Parts: supernatural, supernatural_tensura. No new mixin (supernatural stays at 1 of 3).

- **Skill trees (Task 1).** Skill points now buy skills: 40 skills in 11 trees (one per race, none for a Ghoul), as datapack files (`supernatural/skill`, `supernatural/tree`). A skill has a cost, a rung, sometimes a skill to learn first or a quest. It works only while your race's tree lists it; otherwise it is dormant and comes back with the race, and nothing bought is ever lost. Attribute skills (health, speed, attack, armor, some only at night or on a full-moon night) add a modifier with our id; Tensura skills are granted through `SkillOwners` and only the ones the mod granted are taken back. The server checks every purchase (`BuySkillPayload`). Primeval Roar (S-WOL-8) is in the catalogue as granted-only; its grant comes in phase 12d.
- **Skill-tuned rules (Task 2).** 26 of the 40 skills change a number of an existing rule through `LadderQuery.value`: compulsion length and discount, Original's Blood bottles, the call cooldown, blood thirst, venom slowness, the forced shift, the pack bonus, the Roar cooldown, rite cost and altar range, the siphoner, the hunter, vervain tea, the common wolfsbane strain, sun damage, and the layer's magicule and aura. Without the skill, or with the supernatural part off, nothing changes. Silver Tongue (S-VAM-3) makes compulsion last 1.5 times as long (the discount and Follow); the old longer reach could not be reached in vanilla. A villager caps the discount gossip, so its bigger discount is +25 reputation on the 100 (not +50). No new mixin; the existing species `RiteCostMixin` also reads the rite on the circle.
- **Keen Fangs (Task 3).** A vampire with Keen Fangs (S-VAM-1) gets 1 more Vampirism blood per **feed** on human-like blood (a villager, a trader, a player or a mob the species part counts as human-like), not per bite: bites on the same victim within 5 seconds are one feed. Nothing is added to a feed that gave nothing, such as a feed on someone protected by vervain.
- **Ashwarden (S-WIT-3).** A mountain ash line now remembers who placed it. Vampires and werewolves that touch a line whose placer is online and has Ashwarden are pushed back and get Weakness I for 5 seconds. Older lines have no placer and only block. The line's own placer is never pushed, the placer is found in the server's player list (any dimension), and a line placed at a cliff or next to lava can push prey into danger (by design, noted in the wiki).
- **Predator's Thirst respects empty bites.** A bite something emptied on purpose (a desiccated biter, a vervain-protected victim) stays empty: no fallback blood and no drain (a shared BiteProtection check that the artifacts part fills in).
- **Datapack files too big to sync are skipped.** Ladder, skill, tree and quest files over the size the sync packet allows (or over 900,000 bytes together) are skipped at load with one log line, instead of disconnecting players when the table is sent.
- **Predator's Thirst and the quest Hunter of Hunters (Task 4).** New skill quests (supernatural/quest): Q-VAM-6 asks for 10 vampire kills, 3 refused bites on a vampire and 25 feeds, once the tree's rung is reached, and lets you buy Predator's Thirst (S-VAM-6). With it, biting a vampire feeds you (config vampire_feed_blood, default 3) and drains the victim; a vampire mob takes 2 damage (never killed) and Weakness I for 10 s, and an Original cannot be killed by the drain. The skill table, trees and quests are now sent to the client like the ladders (for the hub).
- **Unlocking Vampirism and Werewolves skills (Task 5).** A new server-validated packet unlocks a skill of your faction's own tree through that mod's skill handler (it takes that mod's points; refused for Ghouls and with the mod's own reason).

### Doppelg├ñngers, genes and blood (plan 12, phase 12b)

Spec `docs/superpowers/specs/2026-11-14-supernatural-system-design.md` (owner decisions D5 to D8). Rules R10a, R10b, R14, R14a and R40a in `SPECIES-RULES.md`. Part: species. No new mixin.

- **The doppelg├ñnger gene (Task 1).** Every player rolls a second hidden gene once, at the first login after the update (`doppelganger_gene_chance`, default 5%). It can sit next to the werewolf gene and does nothing by itself. `/bloodline gene doppelganger <player> <true|false>` (level 2) sets it. `BloodlineState` gains `doppelganger_gene`, `doppelganger_rolled` and `revealed_genes` (old saves load with the defaults).
- **Genes are discovered, not shown (Task 1).** New `gene_visibility` (`discovered`, default, or `always`). The client is only ever sent a gene the player has discovered (the Rite of Lineage (Reveal) or a werewolf awakening for the werewolf gene) and never anyone else's; otherwise it is told "unknown". A player who was already an awakened born werewolf or a bound hybrid counts as having discovered the werewolf gene.
- **Doppelg├ñnger villagers (Task 2).** Each villager has a 0.5% chance (`doppelganger_villager_chance`) of being a doppelg├ñnger, rolled once the first time it is loaded (new spawns, breeding, village villagers, and old villagers after the update), never again. Unlimited per world; it looks and trades like any villager. The loaded ones are indexed per dimension for the compass (a later task). A villager that is zombified and cured keeps its roll and its place in the index.
- **The Rite of Revelation and the Doppelg├ñnger Blood taglock (Task 3).** New Rite of Revelation (small circle, 1,000 power, a player's own filled taglock): discovers every gene of the owner and tells them. The Rite of Doppelg├ñnger Blood now checks the taglock (`doppelganger_rite_taglock`: `doppelganger`, the default, takes a doppelg├ñnger villager or a player with the gene; `human` is the old behaviour), refuses with the reason, and a success with a player's taglock discovers their doppelg├ñnger gene and tells them. The taglock's owner must be online or loaded; otherwise the rite is refused and the ingredients come back.
- **The Vampire Compass finds doppelg├ñngers (Task 4).** Sneak + use switches the compass between Vampires (today's mode) and Doppelg├ñngers; the tooltip shows the mode. In Doppelg├ñngers mode the needle points at the nearest doppelg├ñnger villager within `compass_doppelganger_range` (new file `supernaturalbloodlines-artifacts.toml`, default 512, loaded chunks only) or at a player with the gene anywhere in your dimension. Only the holder learns anything: the needle is kept up to date only while the compass is in the main hand or the off hand, and its target is cleared as soon as it is put in the inventory, dropped or put in a container (both modes), so a player's position is never left in a stored compass. No world scan: the villagers come from the species part's index through a shared hook.
- **Original's Blood remembers whose it is (Task 5).** New `hybrid_transition_blood` (`original_hybrid`, the default, or `original`). By default only Original's Blood taken from an **Original hybrid** starts the hybrid transition; `original` keeps the old behaviour (any Original or Original hybrid). The Rite of Original's Blood now records the source's species on the bottle (data component `blood_source_species`). A bottle with no record, made before the update, is accepted under either setting. A refused drink tells the player why and keeps the bottle.

### The supernatural race system, foundation (plan 12, phase 12a)

Spec `docs/superpowers/specs/2026-11-14-supernatural-system-design.md`. Two new parts, `supernatural` (needs Vampirism) and `supernatural_tensura` (needs Vampirism and Tensura), each with a mixin budget of 0 of 3. Nothing a player has is removed.

- **The supernatural race.** Every player has a creature race (Human, Ghoul, Vampire, Original, Hybrid, Original hybrid, Tribrid, Heretic, Hunter, Werewolf) and a witch or a siphoner also a magic race. It is worked out from the bloodline state and the Vampirism faction, never stored.
- **A new player attachment** `supernaturalbloodlines:supernatural`: ladder progress (a rung once reached is never lost), skill points, skills, kept on death and sent to the owning player once per tick.
- **Ladders as datapack JSON.** One ladder per race in `data/supernaturalbloodlines/supernatural/ladder/<race>.json`, with every rung and task of the design (ids `L-VAM-3`, `L-VAM-3a`, ...). A bad file is rejected with one log line and the others load. Tasks of a missing mod are dropped and a rung left empty is reached on its own. L-WOL-5 is "Alpha": rank ALPHA or TRUE_ALPHA (a True Alpha is still only made the R91 way). Tasks are dropped when the part that fires their signal is off (`part` per task), not only when a mod is missing; a datapack file needs no `part_enabled` condition (the loader only exists while the part is on).
- **Task detectors (phase 12a Task 3).** Level steps, state, feeding human-like blood, kills, rites, vervain tea, sired, days as a race, thirst and pack time now move the ladders, through one door that freezes Ghouls. The parts tell the supernatural part with `TaskSignals` (compel, siphon power and entity, venom hit, dying survived, forced shift, Sun Ring bound, mountain ash placed, the plan 11 bite refusal, and every rite of ours as performer or target). "In total" tasks (the siphon totals, L-WIT-3b and 4b) count from the moment the player has the race, in a new `lifetime` field. New detector `pack_days` (days in the pack as a Beta, Alpha or True Alpha, for L-HYB-4a). Only rites made by our own rite types count; Enchanted's own types fire nothing.
- **Claims, EP and layer slices (phase 12a Task 4).** A done task can be claimed (one client packet, the server decides): it pays its share of the rung's skill points, and Tensura EP when the supernatural_tensura part is on, and the last claim reaches the rung. A rung with no tasks left is reached on its own. Each species layer now arrives rung by rung (Original: Drain, then Self-Regeneration, Charm, Blood Mist; the magicule and aura bonus grow with it); the whole layer applies once the layer rung is reached, and a player who was a species before the update keeps all of it. The ladder files are sent to the client on login and after a reload.
- **Migration and debug commands (phase 12a Task 5).** A player who had a race before the ladders gets what it proves on their first login: days as their race from when they turned, the rungs their level and state prove, the species layer rung (so no layer is lost), Alpha rank, and the apex rung of an apex race, with the skill points of those rungs and no EP. New `debug supernatural` commands show, reset and adjust ladder state.
- **Rites count at last (phase 12a).** One mixin on Enchanted's `Rite` tells a rite that worked from a cancelled one, so ladder tasks that need Enchanted's own rites (the Ward of Return and the others) count.

### Automatic sire naming

Owner decisions of 2026-11-14 (SPECIES-RULES R101). Part: species_tensura.

- **Siring names the sired player in Tensura, automatically.** The name is the sired's own current name (never a new one); it is only the compatibility link between the two mods. No consent. It uses Tensura's own `RequestNamingMenuPacket.name`, so the sire pays Tensura's magicule cost and the sired gets Tensura's EP and stats. The type is LOW, so a sired player is never evolved by their sire (R100). `playerNaming=false` does not block it (the rule and the sired's naming toggle are lifted for that one call and given back). `sire_naming_enabled` stays default on, and now needs `sire_subordinate_link_enabled`.
- **A sire who is offline or short of magicules** leaves the sired unnamed (still linked); the attempt is repeated whenever the sired or the sire logs in. No timer: one try per login and pair, so the sire sees Tensura's refusal (`lack_magicule`) once per login. A sired player with more EP than the sire is never named (`lack_EP`), and the sire sees that at each login too.
- **The manual route is gone.** The sire's exception to `playerNaming`, the hand-made max-magicule loss roll and the "grants EP and stats only" chat line were removed; a small `NAMING_EVENT` handler (no mixin) still forces a sire's hand naming of their bound sired to LOW, so a sire never evolves their sired (R100). **`SireNamingMixin` is removed**: species_tensura has 2 mixins now (a free slot). Otherwise a hand naming follows Tensura's normal rules.
- **Side effects of the naming on the sired** are Tensura's own and are listed in `docs/parts/species_tensura.md`: full heal, harmful effects removed, Glowing, particles, a custom name, the tracked evolution cleared (also at a later login try). Sired players named by hand before this change keep their old custom name (no migration), and a later account-name change is not followed.
- Tests: `SirelineTensuraGameTests` reworked (automatic name, own name, cost and reward, no evolution with a control, `playerNaming=false`, switch off, offline or broke sire).

### Turning the show's way (plan 11)

Spec `docs/superpowers/specs/2026-11-14-show-turning-design.md`. Rules R20c and R20d in `SPECIES-RULES.md`. Parts: species and species_tensura.

- **The turning (species).** Vampire blood, then death, then human blood. Drinking vampire blood (a Ghoul biting a vampire, or an item in `#supernaturalbloodlines:vampire_blood`, which holds `vampirism:vampire_blood_bottle`) marks you for `vampire_blood_ticks` (new, default 24,000). Dying while marked starts the **turning**: `transition_ticks` (24,000) of online time to drink human-like blood (villagers and traders, Vampirism hunters, human-like players, a Vampirism blood bottle). Doing so makes you a level 1 vampire; running out of time kills you for good and you come back as you were. A player already in the hybrid transition, a vampire, a werewolf or a hunter is not affected. Works without Werewolves.
- **State.** `BloodlineState` gains `ghoul`, `vampire_blood_until` and `turning_ticks_left` (old saves load with the defaults); new rules `SANGUINARE_FINISHED`, `DRANK_VAMPIRE_BLOOD`, `DIED_WITH_VAMPIRE_BLOOD`, `TURNING_FED` and `TURNING_FAILED`. The vampire-blood timer is not sent to clients.
- **Ghouls (R20e).** A Sanguinare that finishes (bite, fang, MedChair, Totem) leaves a **Ghoul**: a level 1 vampire who cannot level up (the level change is refused, the Altars of Infusion and Inspiration do nothing, and the player is told why) until the turning is done. Existing vampires are not Ghouls; leaving the vampire faction ends the state. Hooked on Vampirism's `FactionLevelChangePre`, no mixin.
- **Biting a vampire (R20f)** never fills the biter and costs `bite_vampire_cost` (new, default 1) of their own blood.
- **Turning review fixes.** A hunter or werewolf in the turning is no longer switched into the vampires or killed when it ends (it just ends, and their bottle is not used). Human blood no longer includes converted villagers, vampires, vampire-side species or werewolves, with or without Tensura. A refused join and a failed turning now tell the player (`turning.join_refused`, `turning.failed`); a refused join leaves the bottle used up.
- **The Tensura side of the Ghoul (species_tensura, R20e).** A Ghoul whose race is `tensura:human` shows `tensura:ghoul`, then `tensura:vampire` when the turning is done; every other race is kept. **No Tensura evolution goes through while a Ghoul** (`turning.ghoul_no_evolve`): done on ManasCore's `SET_RACE` event, which `RaceHelper.evolveRace` reaches, so no mixin. EP keeps accruing.
- **No new mixin.** The hybrid transition and the turning share one clock (`TransitionTimer`).
### Balance pass (plan 10)

Owner decisions of 2026-11-14, applied to existing parts. Spec `docs/superpowers/specs/2026-11-14-balance-pass-design.md`.

- **Apex races cost 2,000,000 EP** (was 1,000,000), the same as a divine human. Players already on an apex race keep it.
- **The evolution boost speeds up EP gain only.** A player with a species is credited 25% more EP (`evolution_progress_multiplier`, default 1.25, 1.0 = off; the key keeps its old name). It no longer scales the evolution progress, so a boss, an item or an awakening can't be skipped. Done through Tensura's own `AURA_GAIN`/`MAGICULE_GAIN` attributes (Tensura has no EP-gain event): a permanent modifier `supernaturalbloodlines:ep_boost`, refreshed with the species layer. The `getEvolutionProgress` injection of `RaceInstanceMixin` is gone; the class stays for the apex offer (still 3 mixins in the part). The setting is server-side only now. A player who had the old progress bonus loses it; EP already gained is kept.
- **No apex race is bloodless.** All seven carry the new race tag `supernaturalbloodlines:bitable`. The vampire bite block and the bloodless part of the werewolf-join check skip it, so every apex race can be bitten. The vampire-type ones stay undead (holy damage unchanged). Tensura's own `RaceUtils.isBloodless` is answered false for them too (a second injection in the existing `RaceUtilsMixin`, no new mixin class), so Tensura's Drain, Blood Mist and VampireRace feeding reach them.

- **True Alphas keep the spark.** Killing a True Alpha is just a death: nobody steals the spark and the victim stays True Alpha. A True Alpha who is cured or leaves the werewolves stays True Alpha, dormant while they are not a werewolf (no attack or health perk, no `/pack invite|heal|emissary`, no Tensura rank skills). Their pack dissolves as for any Alpha, no Beta inherits, and the pack is not restored when they rejoin; the perks come back at once. A True Alpha cannot give up the spark with `/pack heal` (`true_alpha_keeps_spark`). A plain Alpha is unchanged. Saves: only events after the update follow this; a True Alpha already made an Omega by an earlier cure stays an Omega.

- **Werewolves follow Tensura's Beastfolk line (R20b, vampirism_tensura, needs Werewolves).** A player whose Tensura race is exactly `tensura:human` becomes `tensura:beastfolk` when they become a werewolf (as R20a does for vampires). An Alpha already on the line is a `beast_lord`, a True Alpha a `spirit_beast`. The race is never lowered, `divine_beast` stays a Tensura evolution, and every other race (an elf, a vampire-raced hybrid, any player with a bloodline species) is kept. Config `werewolf_beastfolk_enabled` (default on, in `supernaturalbloodlines-vampirism_tensura.toml`). Existing werewolves keep their race: only a join or a rank change after the update counts.

- **Review round (plan 10).**
  - Tensura's `RaceUtils.isBloodless` is answered false for the apex races, so its Drain, Blood Mist and VampireRace feeding reach them (second injection in `RaceUtilsMixin`; the known limit is gone). The mixin plugin's hook check now covers it.
  - A dormant True Alpha's Tensura rank skills go dormant too: they are released on leaving the werewolves and granted again on rejoining.
  - Tests: `ep_boost` is stripped when `species_tensura` is off, a vampire-type apex race is affected by holy exposure.

- **Full-moon rites need the night (plan 10).** The Rite of the Moon, the Rite of Immortality and the Rite of the Silver Moon are refused at noon of the full-moon day, like the Rite of Severance (`MoonRule.isFullMoonNight`); the refusal says "This rite can only be performed on a full-moon night." Nothing changes for a rite already running.
- **The lunar eclipse tints the sky and the moon (plan 10).** Besides the red fog and horizon, a translucent red disc is drawn over the sky and the moon is drawn dark orange (`0xB4501E`), both on the client after the vanilla sky (`RenderLevelStageEvent`, no mixin; `EclipseClient.SKY_TINT` and `MOON_TINT`). Checked in a real client (`.superpowers/sdd/10-balance-pass/eclipse-final.png`).

- **Holy damage explained (plan 10, docs only).** `undead_treatment_enabled` on (default): vampires take x3 Tensura holy damage plus Tensura's undead rules. Off: x1.5 through `tensura_holy_vs_vampire`. No code change.

- **Review round 2 (plan 10, species).**
  - The Cure and the Rite of the Silver Moon no longer wipe a True Alpha's rank: they stay True Alpha (dormant), with their lineage and tracked rank skills; every other rank is cleared as before. Their pack dissolves and nobody inherits.
  - A cured plain Alpha now passes the spark to the best online Beta, or dissolves the pack, like leaving the werewolves does (before, the cure left the pack behind).
  - A dormant True Alpha's pending bite makes an Omega with no pack. `SPARK_GIVEN_UP` is refused for a True Alpha.
  - R20b rulings recorded: a True Alpha rejoining as a human goes straight to `spirit_beast`; witch and siphoner werewolves on the human race keep their race.

- **Review round 3 (plan 10).** A dormant True Alpha who is offline no longer counts as an active Alpha: a bite that lands after the cure makes an Omega with no pack (the tombstone stays until they rejoin). The eclipse sky and moon are not drawn under water, in lava or powder snow, or while blinded, and the moon fades with the rain. Docs corrected (rank skills need the faction, the silver moon needs night, R100 is +25% EP gain, the `isBloodless` mixin row).

### Rite of Severance (R101b, species part)

Needs the species part (Vampirism and Enchanted). Details in `docs/parts/species.md`, rule R101b in `SPECIES-RULES.md`.

- **Rite of Severance:** a witch-type (witch, siphoner, heretic, tribrid) breaks the whole sire bond of a sired player standing in the circle. Full moon night only, 6000 altar power, Sire's Blood of the sired's own sire and one `enchanted:spirit_of_otherwhere`. A clear message says why when it is refused.
- **What a severed bond turns off:** the hybrid's "cannot hurt the sire" (R43), `/bloodline call` for that player, the sire's compelled creatures sparing them, and (species_tensura) the Tensura owner link and the sire's naming exception. **What stays:** the sire is still recorded, the family tree shows it, and the sireline death still applies (blood, not bond). A new sire replaces the old one and ends the severance (a severed player can be sired again).
- **Sire's Blood:** hit a player or creature with a silver blade (`#supernaturalbloodlines:silver_blades`: the new Silver Dagger, Werewolves' silver sword, Tensura's silver swords) while holding a glass bottle in the off hand to get a bottle bound to the one hit (UUID and name in the tooltip).
- **Silver Dagger:** crafted from a silver ingot (`#supernaturalbloodlines:silver_ingots`: `#c:ingots/silver`, Werewolves' and Tensura's silver ingots) and a stick. `#c:ingots/silver` is filled only by Werewolves: with neither Werewolves nor Tensura nor another silver mod the dagger cannot be crafted.
- **Owner points:**
  - A severance also clears the Tensura owner a real naming set, but only when it is the severed sire (someone else's owner stays, and so does the name).
  - The rite needs the night of a full moon (the phase-0 day and Werewolves' night window, 12786 to 23216): noon on the full-moon day is refused. The faction rites (`requires_full_moon`, e.g. the Rite of the Moon) still only check the phase.
  - A sired witch-type can sever herself: when she is the caster and the circle centre is empty, she is the target.
  - A witch-type can sever an unwilling player standing in the circle: there is no consent check.
  - Re-siring replaces the blood sire too: from then on the new sire's tree and sireline death apply, not the old one's.
  - Placeholder art for both items. A player can be hit for blood by anyone with a silver blade and a bottle; only the rite checks it was the right sire.
- Pending (manual, in a real client): the altar and chalk with the real ingredients (the GameTests start the rite directly and check the altar cost separately), the tooltip, the item models.

### Species_tensura (species layer)

Needs Vampirism, Enchanted and Tensura (and the species part). Details in `docs/parts/species_tensura.md`.

- A species is a layer on the player's Tensura race (the race is never replaced): skills (granted free of magicule cost and tracked, so only those are ever taken back), +% max magicule/aura (`supernaturalbloodlines:layer_magicule` / `layer_aura`) and Tensura's undead treatment. Defaults and the config are in `supernaturalbloodlines-species_tensura.toml` (`layers`, `undead_treatment_enabled`). It is a common config: keep it equal on the server and the clients.
- **Owner balance point (please rule on it):** a species whose layer says undead, and a plain Vampirism vampire (`VAMPIRE` entry), now count as undead for Tensura. This is wider than R100's "holy damage and sunlight":
  - a plain faction vampire goes from x1.5 (`tensura_holy_vs_vampire`) to Tensura's x3 holy and light damage; `tensura_holy_vs_vampire` has no effect on a vampire whose layer is undead (the two multipliers would stack to x4.5, so the bridge steps aside, and only when the mixin on `RaceUtils` really applied);
  - Tensura's other undead rules apply too: infection immunity, Enervation on food, holy exposure, and the rest of what Tensura asks `RaceUtils.isUndead` / `isAffectedByHolyExposure`;
  - options: keep it (default), switch it off with `undead_treatment_enabled=false` (skills and bonuses stay, the bridge's x1.5 returns), or narrow the `treatAsUndead` flags of the VAMPIRE / species entries in `layers`.
- R103: the exemption from the undead/daemon denial for hunters and werewolves only holds for an apex race (race id in the `supernaturalbloodlines` namespace) of a vampire-type species (Original, Original hybrid, Hybrid, Heretic, Tribrid). An Original with a Tensura ghoul race is ejected from the hunters like anyone else.
- A skill two sources grant (godwolf_sense from the layer and from the werewolf max level) is kept until the last source lets go (`shared/tensura/SkillOwners`); a skill the player had before is never taken.
- Human-like for species (plan 04's check): the `tensura:human_like` tag only has the five base races, so the evolved races of those lines count too.
- Apex evolutions: from saint tier of a human-like Tensura line, a player with a species may pick one apex race in Tensura's evolution screen (`primordial_vampire`, `primordial_hybrid`, `moonblood_hybrid`, `ancestral_witch`, `void_siphon`, `tribrid_ascendant`, `eternal_hunter`; names, stats and signature skills are placeholders). Config: `apex_evolutions_enabled`, `evolution_progress_multiplier` (1.25).
- **Warning before removing the mod:** reset players on an apex race with Tensura's race command first. ManasCore throws for a saved race that is not registered, so such a player cannot load at all. With only `species_tensura` switched off the races stay registered and nothing breaks; an Original hunter on `primordial_vampire` is then ejected from the hunters (R103 has no exemption without the part).
- **Warning before rolling back:** rolling back to a build before `species_tensura`: first reset apex-race players with Tensura's race command; back up the world before the first deploy. An older build also forgets severances (Rite of Severance), so severed bonds come back there.
- **Skills granted by this mod stay when the part is switched off:** the layer, rank and sire-link code only runs while `species_tensura` is on, so skills it already granted (and their tracking) stay on the player, and so do the sire links and their one-way friendly fire, until the part is on again or they are removed by hand. To clean up first: remove the species from the players (or set the `layers` / `rank_skills` entries to empty and let everyone log in), then switch the part off.
- **Owner decision (naming):** `sire_naming_enabled` (default on) lets a sire name their own sired even with Tensura's `playerNaming` game rule off. The server rule does not beat that exception; it bypasses the rule for a sire and their own sired only, nobody else. Siring needs no consent (it comes from blood or an Alpha bite).
- **Config mismatch (known gap):** the apex option is added in `getNextEvolutions` on the client and the server. If `apex_evolutions_enabled` differs (on for the client, off for the server), the client shows the apex race and the server silently refuses the pick. A refusal cannot be told apart from a plain query of the list without a fourth mixin on Tensura's evolution packet (the part's budget is three), so nothing is logged: keep the common config equal on both sides.
- **Owner point (evolution bonus):** `evolution_progress_multiplier` scales Tensura's weighted TOTAL progress, not each requirement. At 1.25 up to 20% of the requirement weight can stay unmet, so non-EP conditions (a boss, an item, an awakening) can be skipped once the EP part is high enough. It applies to every evolution of a player with a species. Set it to 1.0 to turn it off. Common config: keep the client and server values equal.
- **Owner point (bloodless):** the four vampire-type apex races (all but `void_siphon`, which is not undead) are tagged `tensura:undead`, and Tensura's `no_blood` includes `#tensura:undead`, so they are bloodless too: nobody can bite them. That reaches past the Original (R100 says bloodless for Originals): hybrids, original hybrids and tribrids get it as well.
- **Owner point (balance):** an apex race needs 1,000,000 EP (a divine human needs 2,000,000) and gives more max health (1000 against 980) than the divine tier: cheaper and stronger. All values are placeholders.
- **Owner point (mastery):** when a species is lost, its layer skills go dormant (forgotten, tracked) and come back when it returns, but the mastery of those skills is lost. Keeping it needs a new per-skill field in the bloodline state (the codec is at its 16-field cap).
- Sireline as Tensura subordinates (R101): the sire becomes the Tensura permanent owner of the sired (players while they are supernatural, creatures, tamed when they are `ISubordinate` and the sire is online) and can name them through Tensura's menu, even with `playerNaming` off, if the sired switched their own naming on. A sired player named this way gets Tensura's stats but never its race evolution. Config: `sire_subordinate_link_enabled`, `sire_naming_enabled`. Third and last mixin of the part (`SireNamingMixin`). A sire naming a sired player is told in chat that it grants EP and stats only, never an evolution.
- **Owner point (friendly fire):** as Tensura subordinates, a sired player (a werewolf-bitten one too, the sire is the Alpha) cannot hurt their sire or the sire's other sired through Tensura's hurt handler; the sire can still hurt them. `sire_subordinate_link_enabled=false` removes it. A demon lord sire's harvest festival also gifts its sired.
- **Owner point (Tensura skills):** Starved and Usurper do not check for subordinates, so a sire can drain max EP, plunder or rob skills from a sired player with them, and Usurper's takeover masks the sire as owner while it lasts (bytecode only). Nothing was changed; say if sireline members should be exempt.
- **Removing the links:** set `sire_subordinate_link_enabled=false` and have everyone log in once, then disable the part. With the part off nothing runs and the links stay.
- Werewolf rank skills (Werewolves only): an Alpha gets `beast_transformation` and `godwolf_sense`, a True Alpha also `commander`, a born werewolf of level 5 gets `godwolf_sense`. Config `rank_skills` (`"RANK=skill,skill"`; a bad entry is ignored, logged at ERROR and told to ops in chat on login). The race never changes; only skills this mod granted are taken back, and a skill another source (the species layer, the werewolf level grants) still wants stays (`SkillOwners`). The rank skills need the werewolf faction (see the plan 10 section: a cured True Alpha keeps the rank, dormant).
- **Owner point (checks):** apex races stay registered whenever Tensura is present, even with `species_tensura` off, because ManasCore has no fallback for an unregistered saved race (NPE in `Entity.load`; see the removal warning above). So the "turn the part off with an apex player" check is: the player loads, the apex race stays, the layer does nothing.
- Checks run: client launched with Vampirism, Werewolves, Enchanted, Tensura, Curios; no error or warning from this mod, `species_tensura` mixin config applied, `RaceInstanceMixin` and `RaceUtilsMixin` report "hooks in place" and `SireNamingMixin` applies (no "hook is not in place" warning). All GameTests pass with all mods, `-PnoWerewolves -PnoCurios`, `-PnoLinkedMods`, `-PpartsOff=species` and `-PpartsOff=speciesTensura`.
- Pending (manual, in a real client): an elf taken to the Original apex offer in the evolution screen; a human to the witch apex; a sire naming a sired player through the real naming menu; an Alpha getting the skills in the skill list; the evolution screen, skill list and analysis screen of a layered player; the race icon of the apex races (no texture exists).
### Werewolf packs

Needs Werewolves, except Shocked and the Taser (any supernatural). Details per task are in `docs/parts/species.md`.

- Lineage and the gene: every player rolls the hidden werewolf gene once (`latent_gene_chance`, default 0.15). A human with the gene who kills a villager or a player awakens as a born werewolf; a vampire with it becomes a bound hybrid (it switches to the werewolf faction and keeps the vampire layer); a hunter's gene stays latent. Rite of Lineage (reveal / awaken). A bound hybrid has no forms until the Rite of the Moon.
- Only Alphas turn people: an Alpha's bite makes a Beta of their pack (and records the sire), with `alpha_bite_death_chance` (default 0.10) of killing the victim; a Beta or Omega bite does not infect; a wild werewolf makes an Omega. A bitten Beta bitten again by another Alpha, or invited by one, stays in their pack until `/pack leave`. `/pack invite|accept|leave|info|emissary|anchor|heal|roar`.
- Spark, True Alpha, ranks and eyes: see the next section.
- Pack bonus: with 3 or more Betas within 64 blocks of an online Alpha, +5% attack per Beta counted (bitten Betas twice, up to +25%) and Regeneration I for those Betas. An offline or distant Alpha keeps the pack but not the bonus.
- Alpha Roar (unbound keybind "Alpha Roar", `/pack roar`, 60 s): pack Betas within 32 blocks get Strength I, Speed I and may shift at will for 30 s; other werewolves within 16 blocks drop their form and get Slowness II for 5 s. The roarer's eyes glow.
- Emissary: a named witch, siphoner, heretic or tribrid pays 10% less for rites near the pack; their mountain ash lines are the Emissary's.
- Moon control (R96, `moon_bound_werewolves` default on): a werewolf shifts at will only with control (Alpha and True Alpha, the Moon Ring, an unbound hybrid; a born wolf with an anchor has half). Anchors (`#supernaturalbloodlines:anchor` items, or a player named with `/pack anchor`) halve the forced shift.
- Lunar eclipse: each full-moon night has `lunar_eclipse_chance` (default 0.03, rolled once per night at dusk when someone is online) of being an eclipse, until dawn. The server announces start and end, the overworld's fog and horizon turn red, and werewolves lose every form action (the full moon's shift too; a form already on is dropped within a second), the Alpha perks (the Omega penalty stays) and the pack bonus, and nobody can roar. The window is Werewolves' own full-moon window (12786 to 23216). It is stored as one night number in SavedData and is never active past dawn, so a restart cannot make it last. `/supernaturalbloodlines debug eclipse start|stop`.
- Electricity: a lightning strike on a supernatural, or within 3 blocks of one, gives Shocked (30 s: Slowness I, no natural regeneration, no Werewolves form actions). The Taser (durability 16, repaired with redstone in an anvil; crafted from a lightning rod over redstone over an iron ingot) shocks a supernatural it hits; every hit spends a charge. A shocked wolf also drops a form it is already in. A visual-only bolt shocks nobody. A witch can be the Emissary of one Alpha only. Shocked works without Werewolves, only its form lock needs it.
- Known debts: the eclipse tints the fog and horizon only (NeoForge 1.21.1 has no sky colour event, and no new mixins were allowed), not the zenith; the eclipse is one flag for the whole server, whatever the dimension; the Taser has placeholder art; the `lupus_sanguinem` biter is tracked by us, not by Werewolves (it records none); Werewolves has no four-legged unlock for players, so "five levels sooner" is not possible; the eye render layer on the model is not done; the Taser spends a charge on any hit, not only on supernaturals (owner to rule); Shocked's regeneration block recognises only vanilla food-bar healing (`FoodData`): a vampire's own blood regeneration is not blocked, and a mod that heals through `FoodData.tick` is blocked too; `-PnoLinkedMods` is checked locally only (CI does not run it).
- Owner design point (farming): `DefenderKills` counts any `Enemy` mob that targeted a villager or a pack mate, so a player can farm the 300 kills for True Alpha at a spawner or a monster farm next to a villager. Possible fixes: a daily cap, or ignoring mobs that came from a spawner.
- Owner design point: with the artifacts part off, a bitten (non-Alpha) wolf has no way to shift at will (R96 needs control and there is no Moon Ring); only the full moon moves it. Say if you want a fallback (for example an anchor or the beast shift at the highest level).
- Pending (manual, two real clients): a pack of 1 Alpha and 3 Betas (the bonus and its Regeneration), the roar (buff, submit, eye glow seen by the other client), the eyes, and the eclipse sky (`/supernaturalbloodlines debug eclipse start`: red fog and horizon, the announcement, the form lock on a real werewolf). `runClient` loaded the mod with no error from it.

### Werewolf packs (spark and ranks)

- The Alpha spark: a werewolf player who kills an Alpha takes it (and the pack: a Beta who kills their own Alpha leads it afterwards; a killer who already leads a pack adopts the Betas), the old Alpha is an Omega. Ordinary deaths keep rank and spark. When an Alpha leaves the werewolves or is cured, the spark goes to the highest-level online Beta; with none online the pack dissolves and its Betas become Omegas when they next log in.
- `/pack heal <player>`: an Alpha within 4 blocks of the target gives up the spark to fully heal them and cure hybrid venom and wolfsbane (Werewolves' and the artifacts strains); the Alpha stays in the pack as a Beta.
- True Alpha: checked every 1200 ticks for Betas: Werewolves' highest level, 30 days as a Beta, 300 defender kills (a hostile mob killed while it targeted a villager or a pack mate), no innocent kill, never stole a spark. No cap.
- Ranks: Omega -10% attack and speed, Alpha +20% attack and +4 max health, True Alpha +22% and +4.4 (modifier `supernaturalbloodlines:wolf_rank`). Born wolves are spared half of the forced full-moon shifts (a coin per wolf and night).
- Eyes: gold (Beta, Omega), red (Alpha), blue after killing an innocent (a villager, or a player who was not attacking you). Werewolves in a wolf form show two glowing dust particles at eye height every 10 ticks. The render layer on the model is not done.
- A bitten player whose Alpha lost the spark before the bite took becomes an Omega with no pack (the sire is still recorded).
- Pending (manual): the two-client check of the eye particles.

### Sirelines

- Compulsion: an Original, hybrid, tribrid or a vampire of level 10 or more can sneak and click with an empty hand on a villager or a lesser vampire (not advanced vampires, bosses or converted creatures) within 4 blocks and eye to eye (the target looks within 30 degrees of the caster, the caster within 15 of the target). Players, vervain users and hunters are immune.
- Compelled villager: a 5 second choice in chat, `[Discount]` (a cure-sized discount, major positive gossip 20, for a day; what it added is taken back exactly when it ends, it does not stack, and a villager holds one discount at a time) or `[Follow]` (walks to you for 5 minutes). The buttons run `/bloodline compel <token> discount|follow`.
- Compelled lesser vampire: becomes your sired, does not despawn, and never targets you or anyone below you in your sireline (everyone else is still prey). A vampire already sired by another stays theirs.
- Optional sireline death (`sireline_death` in the species config, default off): when an Original or Original hybrid is killed with white oak, everyone they sired, and everyone those sired, dies too (damage type `supernaturalbloodlines:sireline`, which gets past armor, invulnerability, effects and totems). A sired vampire in Vampirism's dying state is killed too, and a sireline death gives a hunter no mark kill. Offline players die once on their next login (only if they still have a sire), loaded creatures are removed, unloaded ones when their chunk loads (nothing is force-loaded). A sired Original and their line survive. The dead leave the sireline tree.
- `/bloodline call`: a dead sired player cannot accept; if the caller is in the air or in water the sired land on the ground below (up to 8 blocks) and the call is refused when there is none.
- Fixed a flaky GameTest (`senseSendsPreyInRange`: two of its mobs stood outside the test structure).
- Pending (manual): the two-client check of `/bloodline call` and compulsion (chat buttons, the trade screen not opening, a real walk to the caller).

### Hunters

- Rite of the Five (a slot counts for a Hunter, a live potential and an owed potential alike; medium circle, 10000 power: 5 candles, iron ingot, book, taglock): turns a hunter-faction human into a Hunter of the Five. The Five are kept in a roster (`max_five` in the species config, default 5); leaving the hunter faction frees the slot, logging out does not.
- Hunter's Mark: a prey kill (vampire and werewolf types; never witches or siphoners) grows the mark, up to 20 kills: +1% attack damage and +0.5% movement speed per kill. A potential who leaves the hunters owes a new one like a lost mark. A marked hunter killed by prey loses the mark, and an online human hunter (random) becomes a potential; with nobody online the choice waits for the next hunter to join. A potential's first prey kill completes the Five. Kill credit survives Vampirism's dying state (a player attacker is found again by UUID).
- Hunter's Curse: a prey killer of a marked hunter hallucinates (phantom zombie, whisper or darkness, every 600 +- 200 ticks, only that player sees it) until a potential completes the Five. It does not stack, and humans are not cursed. Werewolf venom sends the same hallucinations.
- Instinct: a Hunter of the Five with no prey kill for 3 days (72000 ticks; the clock starts when the mark is gained, by any path) gets Weakness I, checked every 1200 ticks, unless on a scoreboard team with an online prey player.
- Vampire sense (5 kills or more): every 40 ticks the server tells the hunter which prey (no witches, siphoners or spectators) are within 24 blocks, and the hunter's client outlines them. Only that client sees it; the server sets no glow.
- `HunterRules.immuneToCompulsion(Player)` (potentials and Hunters of the Five) for the compulsion in plan 8.
- Access transformer `META-INF/accesstransformer.cfg` (`Entity.setSharedFlag` and `getSharedFlag` public) for the client-only outline, which puts back the glow flag it found (a glow that starts while an entity is outlined is lost when the outline ends), because the species part's mixin budget is used.
- Known debts: the outline is the team colour (white without a team); a vampire that dies of the dying state's timer after more than 10 minutes, or whose killer logged out, is no kill; no Vampirism hunter skin on the phantom zombie.
- Pending (manual): the two-client check that the outline is visible only to the hunter; how the hallucinations look in a running client; kill credit through the dying state with a real vampire (kill it, let it give up or time out, and see the mark grow).

### Artifacts

- Sun Ring (craft: 4 gold ingots around glowstone; rite *Ward of Daylight*: ring, 2 sunflowers, 4 glowstone dust, medium circle, 6000 power): bound to the vampire on the circle (data component `supernaturalbloodlines:bound_to`). While they wear it (Curios `ring` slot or inventory) Vampirism's sun damage is cancelled, and a hidden sunscreen effect also stops the sun kill and nausea (Vampirism has no sun hook). Weakness in the sun is not stopped. A ring bound to someone else, or unbound, does nothing.
- Moon Ring (needs Werewolves; craft: 4 silver ingots around an amethyst shard; rite *Ward of the Moon*: ring, 2 amethyst shards, 2 silver ingots, medium circle, 6000 power; bound to a werewolf): moon control (R96). The forced full-moon shift is skipped for the owner. Half forms at will, full forms from Werewolves level 8 (`werewolves.full_form_level` in the common config).
- Shared `MoonControl` and `ForcedShift` (package `shared.werewolves`): the hybrids' forced-shift cancelling moved there; hybrids are one control source, the Moon Ring another. No new mixin.
- A rite factory `supernaturalbloodlines:bind_item` (input, output, optional faction): binds the person on the circle to the output item; wrong faction, a missing input or an already bound input refunds the ingredients and says why.
- Curios is optional: the rings are in the tag `curios:ring`; without Curios they work from the inventory.
- Placeholder textures for both rings.
- Vampire Compass (rite *Rite of the Vampire Compass*: compass + vervain, medium circle, 2000 power): the needle points at the nearest vampire, hybrid or Original within 64 blocks (not yourself), refreshed once a second on the server through the vanilla lodestone tracker; with nobody in range it spins. Client: an `angle` item property with 32 placeholder needle frames.
- Hearing Device (rite *Rite of the Hearing Device*: note block, 2 iron ingots, amethyst shard, medium circle, 3000 power): right click stuns every supernatural (vampire, werewolf, species; mob, or a player the user could hit with PvP on and who is not creative or spectating) within 5 blocks for 5 seconds (Slowness V + Nausea), 60 second cooldown. The user, humans and other mobs are not affected.
- Mountain ash: sapling, log, leaves and planks (the tree grows from the sapling and generates rarely in forest biomes through a biome modifier), and *mountain ash dust* (stonecutter: 1 log -> 4 dust). Dust is placed like redstone dust and lays a line that gives no power. Vampires, werewolves, hybrids, Originals, heretics and tribrids cannot walk across it (a 1.5 block wall for them only; witches, siphoners and humans pass), they are stopped by collision only (no path planning), arrows and tridents they fire stick into the wall, other projectiles are discarded on contact, and they cannot break it by hand. The line is not a floor: nothing can be placed or spawn on it. A line flagged as laid by a pack Emissary (the flag exists, plan 9 sets it) also stops the mobs in `#supernaturalbloodlines:supernatural_mobs` (only the Vampirism ghost for now).
- Resurrection Ring (rite *Ward of Return*: totem of undying, 4 gold ingots, diamond; medium circle, 8000 power): for a human-side player (no vampire or werewolf), a death caused by a supernatural attacker is cancelled once per charge (3 charges): full health, Regeneration II for 10 seconds. An empty ring does nothing. Deaths that Vampirism, the Original rules or a Totem already saved cost no charge.
- Vervain: crop (8 ages), seeds (village house chests, 25%), herb and Vervain Tea (2 vervain + sugar in a kettle; 10 minutes of the `vervain` effect). Wearing the effect or holding it in the offhand: vampires who bite you or hit you barehanded take 4 magic damage and Weakness (a vervain bite gives no blood), and vampires who eat it take 6. It is also the compulsion immunity rule for plan 8 (`VervainRules.protects`). A werewolf's bite does not burn (Werewolves has no hook).
- White Oak Ash Dagger (white oak log smelted into ash; the dagger is ash over iron over a stick) and The Cure: a dagger hit on an Original or Original hybrid leaves it in them as the `desiccated` effect (30 minutes: no moving, attacking or using items) until another player pulls it (right click), it times out, is removed or they die. Anyone supernatural who wields it takes 10 damage per hit. *Rite of the Cure* (2 white oak ash, 4 vervain, enchanted golden apple; needs a desiccated Original within 6 blocks) makes The Cure; drinking it removes every layer and the faction (`DRANK_THE_CURE`). A desiccated Original cannot drink it: someone feeds it to them.
- Wolfsbane strains (R95, needs Werewolves; nothing is registered without it): yellow (uncommon) and northern blue (rare) wolfsbane with seeds and a wheat-like crop, wolf lichen (a carpet that generates on stone in cold biomes), and an ash of each (smelt the plant). They only affect werewolf types (werewolf faction, hybrids, Original hybrids, tribrids); for everyone else the plant is just food. Common (purple, Werewolves' and Enchanted's plant, now edible): Weakness I + Nausea 30 s. Yellow: 1 damage every 2 s for 60 s (never kills). Northern blue: 1 damage every 5 s and death after 5 minutes (6000 ticks, damage type `wolfsbane_poison`). Lichen: no natural regeneration and no werewolf form changes (except back to human) for 60 s. Sources: eating the plant, an anvil coating (sword or axe + plant: `wolfsbane_coating`, 8 hits on werewolf types), potions (brew a plant into an awkward potion; splash, lingering and arrows follow). Cure: eat the ash of the same strain, or use it while sneaking; other ashes do nothing. Seeds from chests (yellow 15% in village houses and outposts, northern blue 4% in igloos, dungeons and mineshafts).
- Known debts: a desiccated vampire can still start a Vampirism bite (it drinks nothing, but the victim still takes the bite); no grey screen tint; mountain ash lines are found by prey mobs only through collision (no path planning), and explosions and pistons destroy them; no flammability, leaf tint or potted sapling for mountain ash; the Sun Ring does not stop Weakness in the sun; rings cannot be rebound; wolfsbane: the lichen does not spread, the wild crops do not generate, the common strain has no ash or potion, the coated weapon has no tooltip, and the lichen's regeneration block works by reading the call stack for `FoodData` (a mod that heals through `FoodData.tick` is blocked too).
- Pending (manual, see `docs/parts/artifacts.md`): the Accessories ring slots in the OFA pack, every rite at a real circle, the compass needle and the mountain ash and wolfsbane visuals in a running client, real sunlight for the Sun Ring, a real full-moon shift. The Taser needs the packs part.
- Test template `tall` (16x10x16) for tests whose entities are taller than a block.

### Species

- Originals: the Rite of Immortality makes one (needs a full moon, a white oak sapling, a golden apple, a human heart and a villager). +4 max health, +20% attack, and lethal damage that is not white oak, the void or `/kill` cannot kill them (vampires use Vampirism's dying state, Original hybrids a downed state of 30 seconds with a Give up / Wait screen).
- White oak: log, planks, sapling (grows a white oak tree) and the White Oak Stake, the only weapon that kills an Original.
- Original's Blood: Rite of Original's Blood fills a glass bottle (Originals only); drinking it gives the `original_blood` effect, and a werewolf who dies with it in them starts the hybrid transition. The last blood drunk before death is the sire.
- Hybrid transition (24000 online ticks, config): Doppelg├ñnger Blood completes it, any other blood makes it unstable and then kills, running out of time kills. The timer survives a relog and a respawn.
- Hybrid traits: movement speed and attack damage that grow over 50 in-game days (1,200,000 ticks), blood thirst (Weakness at 0, Strength from 15), hybrid shifts at will (the forced full-moon shift is cancelled), and the sire bond (a hybrid cannot hurt their sire, directly or by projectile, cloud or pet).
- Venom and Hybrid's Blood: a werewolf's melee hit on a vampire poisons them for 10 minutes (1 damage pulses, hallucinations, death at the end; Originals are weakened instead); Hybrid's Blood (a rite, one glass bottle) cures it.
- Original hybrid: the Rite of the Moon turns an Original with the werewolf gene into one. Original hybrids cannot be cured.
- The R24 gene kill: a vampire or Original with the hidden gene who kills a villager or a player becomes a bound hybrid; the faction level carries over (capped) when the base faction changes.
- Witches and siphoners: the Rite of Ancestral Calling (25% siphoner by default). Witches widen an altar's range x1.5 and pay x0.75 for rites (mixins into Enchanted, each with `require = 0`, a missing one only turns the bonus off). Siphoners drain altar-power blocks and creatures for siphoned power (cap 1000, reset on death) and can pay a rite's start cost with it.
- Heretics (a siphoner who joins the vampires) keep siphoning and the witch bonus. Tribrids (a witch who completes the hybrid transition) are hybrids with the witch bonus and siphoning. A siphoner cannot start the hybrid transition.
- Hybrid-type species and their rites need Werewolves; without it they are refused and the rites are not loaded.
- Fixed flaky GameTests: the test template was 1x1x1, so cells next to a chunk edge had entities in chunks that do not tick. It is 16x1x16 now.
- Known pending (manual): the two-client playthrough (Original, Original's Blood, a werewolf friend turned hybrid, Original hybrid, witch, tribrid), the forced-shift check on a real full moon, the downed screen, placeholder textures. The moonstone is crafted from Werewolves silver, which spawns as ore. The Werewolves bite as a source of thirst and venom is not hooked (no hook exists).

### Vampirism_enchanted

- Plant parity (data): Enchanted garlic is in the `c:crops/garlic` tag, so all Vampirism recipes that use garlic (and the cauldron colour) accept it. **Limitation:** the tag is only read by recipes. The garlic crop's effect on vampires and the garlic diffusers do not read it, so an `enchanted:garlic` crop does not hurt a vampire.
- Enchanted wolfsbane converts to and from Werewolves' wolfsbane (two shapeless recipes; Werewolves has no tag): 1 Enchanted flower gives 1 Werewolves wolfsbane, 2 Werewolves wolfsbane give 2 Enchanted flowers (a single wolfsbane is Werewolves' own purple dye recipe, so a 1:1 recipe would collide with it). Only with Werewolves.
- Altar power: Vampirism garlic and vampire orchid, Werewolves wolfsbane and wolf berry bush (8 per block, up to 20).
- Blood data: `entity_blood` entries for the Enchanted familiar cat (3) and mandrake (0).
- A rite factory `supernaturalbloodlines:faction_rite` (event, faction requirement, optional full moon) that applies a bloodline event to the person on the circle through `BloodlineRules`; a failure refunds the ingredients and says why.
- Rite of Cleansing Blood (garlic, holy water, golden apple): cures vampirism. Rite of the Silver Moon (2 silver ingots, wolfsbane, full moon; Werewolves only): cures lycanthropy. Originals and hybrids follow the bloodline rules.
- Rite of Blood Offering: 4 full Vampirism blood bottles and a stone make a `blood_stone` block (altar power 25, up to 16). Empty bottles are not accepted.
- Sun Poppet: protects its bound player from a lethal hit of Vampirism's sun damage. Silver Poppet (Werewolves only, not registered without it): protects from a lethal hit by a silver item (`werewolves:type/silver`), a silver bolt or other silver ammunition shot at the player, or a werewolf bite. Both follow Enchanted's rule (poppets are only consulted on a lethal hit) and are made at the spinning wheel from an Enchanted poppet, anointing paste and glowstone dust or a silver ingot.
- Known pending: manual in-game checks of the rites at a real chalk circle, the poppets at a real spinning wheel, and the placeholder textures (block and poppets).

### Enchanted_tensura

- Altar power (data): Tensura magic ore, magic blocks, crystal blocks, magisteel and magic metal blocks power Enchanted altars (6 per ore up to 20, 10 per block up to 10).
- EP data (`entity_existence`) for the Enchanted mandrake and familiar cat. Numbers are first guesses.
- Two curses: *Magicule Drain* (slowly lowers magicules, never below 0) and *Skill Seal* (one random learned skill can't be activated or toggled on). Both are lifted by Enchanted's remove-curse rite and cleared on death.
- Two rites: *Purification* (holy damage to Tensura-undead races and undead mobs in 8 blocks; living things are spared) and *Magicule Offering* (the caster's magicules become a `condensed_magicule` block; fails with a message and takes nothing if the caster has too few).
- New block `condensed_magicule` (altar power 30, up to 16), new damage type `holy_purification` (counts as holy for Tensura).
- Spirit Poppet: protects the player it is bound to from lethal damage of the `tensura:is_spiritual` types (soul scatter, soul consumed, synthesise), following Enchanted's rule (poppets are only consulted on a lethal hit). Spinning wheel recipe from the Enchanted poppet, a medium magic crystal and soul sand.
- Known pending: manual in-game checks of the rites at a real chalk circle, the curses on a cursed player, the Tensura analysis screen for Enchanted mobs, and the placeholder textures (block and poppet).
### Vampirism_tensura

- Unified vampire sync: a Tensura race in the vampire line joins the Vampirism vampire faction at a level floor (`vampire` 1, `vampire_overcomer` and `vampire_lord` 7, `divine_vampire` max; `ghoul` no faction change). The floor never lowers an existing level. Joining Vampirism keeps the Tensura race, except an exact `tensura:human` becomes `tensura:vampire` automatically (R20a); a cure resets the race to `cure_race` (default `tensura:human`) only if it is in the vampire line.
- Single sun burn: Tensura's own vampire burn and sun debuffs are disabled for faction vampires (2 mixins, see `docs/mixins.md`); Vampirism's sun handling wins.
- Hunter and werewolf faction rules by Tensura race tags: `tensura:undead` and `daemon` can't be hunters (and leave the faction if they become one); `undead`, `daemon` and `no_blood` can't be werewolves.
- Tensura holy damage hurts Vampirism vampires x1.5 (`tensura_holy_vs_vampire`). Vampirism holy water already counts as Tensura holy damage.
- Bloodless races can't be bitten: a bite mixin for `tensura:no_blood` race players and an `entity_blood` data map (blood 0) for Tensura bloodless mobs.
- Werewolf skill grants: werewolf levels grant configured Tensura skills (default `tensura:godwolf_sense` at max level).
- EP data (`entity_existence`) for Vampirism and Werewolves mobs. Numbers are first guesses, to tune after playtesting.
- New config file `supernaturalbloodlines-vampirism_tensura.toml`.
- Known pending: manual check in game that the Tensura analysis screen shows the EP of Vampirism and Werewolves mobs (covered only by registry GameTests).

## 0.1.0-alpha (2026-11-12)

- Project created from the NeoForge 1.21.1 ModDevGradle template.
