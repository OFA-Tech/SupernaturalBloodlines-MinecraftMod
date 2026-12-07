# Compat wave 3: automation, voice, weapons, claims, lookups (I9, I10, I13, I14, I20, I21, I22, I23, I25, I26)

Plan: `docs/superpowers/plans/2026-12-07-compat-wave3.md`. Survey: `docs/superpowers/specs/2026-12-07-modpack-compat-survey.md`. Rules R720 to R729. Everything is optional: data sits behind the mod's own folder or `neoforge:mod_loaded`, code behind `isLoaded` or reflection. Creeper Overhaul and Enderman Overhaul blood data (missed in wave 2) rides in the same branch.

**Not verified in a client.** Nothing was booted with the real pack. Pack mods are not on our test classpath (only Vampirism, Werewolves and Tensura are), so the proof is: unit tests that read the pack jars (zip listing and class-file name checks only, nothing unpacked in any repo; they skip when the pack folder is absent), data tests, and GameTests with stand-ins.

## Item by item

| Item | Mod (jar read) | Finding | What we did |
|---|---|---|---|
| I6 follow-up | Creeper Overhaul 4.0.6, Enderman Overhaul 2.0.3 | 16 creepers, 21 endermen, 2 spirits/scarabs, 9 projectiles (pearls, bullet) | creepers 0, endermen 6, pet endermen 4, scarab 1, spirit 0, projectiles left out; each entry behind `mod_loaded` |
| I9 | Sable 2.0.6 (companion API 1.6.0) | entities stay in world coordinates; blocks of a ship are in a plot; Sable wraps `canSeeSky` (`SubLevelsBlockSkyMixin`) and box lookups (`entity_aabb_lookup`) | sky: nothing. Distance from an entity to a rite centre or altar: `SableWorld.distSqr` (reflection on `SableCompanion.distanceSquaredWithSubLevels`) in 8 sites (R720) |
| I10 | Simple Voice Chat 2.6.22 | plugin API is in the mod jar and published; `MicrophonePacketEvent.cancel()` drops a packet | `SbVoicechatPlugin`: snapped, dying, downed or Desiccated is silent (R721). New compile-only dependency `de.maxhenkel.voicechat:voicechat-api:2.6.0` (own maven). The cocoon is a block, not a player state: nothing to cut |
| I13 | Better Combat 2.4.0 | `data/<item ns>/weapon_attributes/<item>.json`, `parent` = `bettercombat:dagger` or `spear`; read only by Better Combat | six files (daggers, stakes, pike); stakes override the attack with the one-handed stab; Taser left out (R722) |
| I14 | Open Parties and Claims 0.34.1, Team Claims 1.7.0 (same mod id) | every reflected class and method still exists in both | `OpacApiNamesTest` pins the names; a duel in someone else's claim is refused (R723) |
| I20 | Create, Industrial Foregoing, Cyclic, Mob Grinding Utils, Supplementaries | capture tags: Supplementaries `capture_blacklist`, IF `mob_imprisonment_tool_blacklist`, `mob_crusher_blacklist`, `mob_duplicator_blacklist`, Cyclic `magicnet_blocked`; Mob Grinding Utils has none; the crops are Vampirism's and Werewolves' | `#supernaturalbloodlines:machine_proof`, `Machines`/`MachineGuard`, no ladder credit for a machine (R724) |
| I21 | AlmostUnified 1.4.2 (pack config: priorities minecraft, create, mekanism; `c:ingots/{material}` unified) | a recipe naming `werewolves:silver_ingot` is rewritten to the preferred silver | moon ring, moonstone take the tag; rites and the poppet name the Werewolves item (Enchanted's codec has only item ids) and `SilverIngredientMixin` makes any item of our silver tags fill it, so no pack setting is needed (R725) |
| I22 | Bountiful 8.0.0-beta.2, Bountiful NPC 1.1.0 | pools are explicit ids; entity objectives: zombie, spider, creeper | skipped as content (lead's pick); `BountifulPoolsTest` pins that no tag or boss can appear (R726) |
| I23 | Gravestone 1.0.40, Gravestone Curios Compat 4.2.1 | listens at LOWEST for death and drops | no code; ring (NORMAL) runs first; `GravestoneOrderTest` (R727) |
| I25 | JEED 2.3.6, Legendary Tooltips 1.5.5, Just Enough Advancements 21.1.1, Better Advancements | JEED needs `effect.<ns>.<id>.description`; our 118 rite advancements have no display; Just Enough Resources is not in the pack | 10 effect descriptions; advancements: nothing to hide; Legendary Tooltips skipped (polish) (R728) |
| I26 | Recipe Essentials 4.7, Inventory Essentials, Quark | we add no button to the vanilla inventory; the only placed widget is the Tensura menu tab | `TabSlot` steps over other widgets in the column (R729) |

## Pack settings that help (not ours to ship)

- AlmostUnified: nothing is needed for silver. (An earlier note asked the pack to add `werewolves:silver_ingot` to `ignored_items`; the rites and the silver poppet now take the unified silver, so keep it out of the unifier or not as you like.)
- Voice Physics and Simple Radio read the same players; they need nothing.

## Lead's picks (no review panel)

1. Creeper and Enderman Overhaul values (creepers none, endermen 6).
2. Sky checks left to Sable; only rite-centre distances go through its API.
3. A creature or mimic form may speak (no pitch change).
4. Stakes stab with one hand; the Taser has no swing.
5. A claim wins over a duel; bosses, the Alpha Trial and block placement are left to the claim mods.
6. A machine earns no credit and cannot harm the bosses or the Hybrid mob; our test players (`test-`) are people.
7. Recipes take the tag. Rites and the silver poppet still name the Werewolves ingot or nugget in their file (the codec needs an item id) and a mixin on Enchanted's `ItemUtils.isSameItemPartial` makes any item of `#supernaturalbloodlines:silver_ingots` / `silver_nuggets` fill it (owner's request after wave 3).
8. No bounty content; no Legendary Tooltips frames.

## Not checked

A client or server run with the pack; a rite on a real airship; voice chat packets in a real call; Better Combat swings with the stake rules; Team Claims and OPAC loaded together (both ship mod id `openpartiesandclaims`); Create deployer and crusher kills of the Hybrid mob; the tab with a real Tensura addon mixin.