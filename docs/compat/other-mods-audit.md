# Other mods' keys: audit for the Other mods page (2026-12-14)

Owner request (2026-12-14): check every hub, control panel and settings screen of the other mods in the pack that has a key of its own, hide the
key, and open the screen from the hub's Other mods page instead, to free up controls.

Source: the owner's client instance `OFA - Holy Packs (Client)\mods` (426 jars). Key ids come from each jar's `en_us.json` (389 rows) plus a scan of
every class that builds a `KeyMapping`, for mods that name keys outside `key.*` (Xaero, Open Parties and Claims, Better Mod List, Chunk Loaders).
Every opener was read from the mod's own key handler with `javap` on the real jar.

Rule (R354/R355): a key is hidden only while its badge works (mod loaded, the class or factory found, hub part on). A badge opens the screen itself
(or calls the mod's own key function); no menu is opened by faking a key press.

## A: brought to the Other mods page

| Mod (jar) | Key id | Badge | How it opens (same as the key) |
| --- | --- | --- | --- |
| Infinity Stones 1.3.2 | `key.infinity.codex` | infinity_codex | `new CodexScreen()` |
| Infinity Stones 1.3.2 | `key.infinity.control_panel` | infinity_panel | `new ControlPanelScreen()` |
| Jade 15.10.6 | `key.jade.config` | jade_config | NeoForge config factory: `HomeConfigScreen(parent)`, the key's screen. The key also reloads Jade's config file first; the badge does not. |
| Just Enough Structures 1.3.1 | `key.justenoughstructures.open` | jes_browser | `new JesScreen()`; greyed while the server keeps JES to commands (`ClientState.isCommandOnly()`), as the key opens nothing then |
| Ping Wheel 1.12.2 | `key.pingwheel.open_settings` | pingwheel_settings | config factory: `SettingsScreen` |
| Voice Physics 2.13.0 | `key.vc-audio-distance.open_settings` | voicephysics_settings | config factory: `AudioDistanceScreen` (the build for the running game version) |
| Iris 1.8.14 | `iris.keybind.shaderPackSelection` | iris_shaders | config factory: `ShaderPackScreen` |
| ModernFix 5.28.0 | `key.modernfix.config` | modernfix_config | config factory: `ModernFixConfigScreen` (key unbound by default) |
| Configured 2.6.3 | `key.configured.open_mod_list` | configured_mods | `new ModListScreen(null)` (NeoForge's list, which Configured fills) |
| Better Mod List 21.1.5 | `key.better_modlist.open_menu` (its lang file says `key.modmenu.open_menu`; the code registers this) | modmenu_mods | `new ModsScreen(null)` |
| Chunk Loaders 1.2.9 | `chunkloaders.keys.open_screen` | chunkloaders_map | `WidgetScreen.of(new ChunkLoaderScreen(chunk, uuid, y, 15, 11))`; greyed while the server's `canPlayersUseMap` is off |
| Xaero's Minimap 26.6.0 | `gui.xaero_minimap_settings` | xaero_minimap_settings | config factory: the main minimap settings screen |
| Xaero's Minimap 26.6.0 | `gui.xaero_waypoints_key` | xaero_waypoints | the key's own function `MinimapKeyMappingFunctions.WAYPOINT_MENU.onPress()` |
| Xaero's World Map 1.47.0 | `gui.xaero_open_settings` | xaero_worldmap_settings | config factory: `GuiWorldMapSettings` |
| Open Parties and Claims 0.34.1 | `gui.xaero_pac_key_open_menu` | opac_menu | `new MainMenu(null, null)` |
| Open Parties and Claims 0.34.1 | `gui.xaero_pac_key_open_party_screen` | opac_party | `new PartyScreen(null, null)` |
| OPAC: Team Claims 1.7.2 (same mod id) | `gui.xaero_pac_key_open_menu` and `gui.xaero_pac_key_open_hub_menu` | opac_menu (one badge hides both keys) | `HubTabs.openLast(mc, null, null)`, as both its keys do; the party badge stays off (no party key in this build) |
| OreExcavation 1.16.43 | `oreexcavation.key.shape_edit` | oreexcavation_shapes | `new GuiEditShapes()` |
| Simple Voice Chat 2.6.22 | `key.voice_chat`, `key.voice_chat_group`, `key.voice_chat_settings` | existing badges | the three badges were already there; their keys were not hidden. Now they are (KeyPlan.MENU). |

Already done before this audit: Tensura status, Vampirism menu, Ascension codex, Horizons journal (badges), Great Sage menu (skill wheel),
Infinity wheel and Fear Dimension panel (skill wheel), Tensura reload and magicule debug HUD (Admin toggles).

## B: left alone

| Mod | Key(s) | Reason |
| --- | --- | --- |
| Xaero's World Map | `gui.xaero_open_map` (M) | The map is a play tool opened all the time; a hub trip per look would be slower. Its settings moved. |
| Xaero's Minimap, XaeroPlus | zoom, toggles, new/instant waypoint, dimension switches, Baritone keys | In-play actions and quick toggles, not menus. |
| Xaero's Minimap | `gui.xaero_minimap_server_profiles` | Server-profile picker for admins; rarely used and its default is unbound. Could move later. |
| Xaero's World Map | `gui.xaero_world_map_server_settings` | The server's map settings, not the player's own. |
| Iris | `iris.keybind.toggleShaders`, `reload`, `wireframe` | Quick toggles used in play; the shader screen (moved) holds the same switch. |
| Jade | show overlay, toggle fluid, show details/recipes/uses, narrate | Quick toggles or held keys over a looked-at block. |
| Ping Wheel | `key.pingwheel.ping_location` | Gameplay action (ping). |
| Voice Physics | `key.vc-audio-distance.toggle_hud` | Quick HUD cycle; the settings screen (moved) has the same option. |
| Simple Voice Chat | push to talk, whisper, mute, disable, hide icons, recording, volumes | In-play voice actions. |
| FAUNA engine | `fauna_panel`, `fauna_debug`, `fauna_layer` | Debug overlays fed by the server's debug stream, not menus. |
| Infinity Stones | soul control, soul release | Owner's choice: possession keys stay visible. |
| Tensura | mode keys, slots, dodge, naming, race ability | Mode keys stay (Alt + scroll); the rest are on the wheel or slots already. |
| Vampirism | auto fill, blood potion crafting | Left alone by plan (KeyPlan.LEFT_ALONE). |
| Accessories, Curios, Aether, Artifacts | open accessories/curios screen | Inventory screens (owner: inventory keys stay). |
| JEI, JEB, JEI Structures, Inventory Essentials, Quark (inventory), Sophisticated Core, LegendaryTooltips | recipe, bookmark, sort, transfer, scroll keys | Used inside inventory screens or on a hovered item. |
| AE2 guide, GuideME, Modopedia | open guide for hovered item | Needs a hovered item. |
| Sophisticated Backpacks, Industrial Foregoing backpack | open backpack, toggles | Needs the backpack worn or carried. |
| AE2, AE2WTLib, Advanced AE, ME Requester, Simple Storage, Mekanism Curios | wireless/portable terminals, quantum armor, portable QIO/teleporter | Needs the item in hand, inventory or curio. |
| Mekanism | mode switches, boost, HUD, module tweaker | Needs MekaSuit or a Mekanism tool. |
| Doctor Who | sonic settings and use | Needs the sonic item. |
| Ad Astra, Lunar Transit | radio, suit flight, celestial navigation | Needs a vehicle, suit or transit height. |
| Book of Dragons, FAUNA ride, Simple Radio, Create Aeronautics Curios, Construction Wands, Rechiseled, Supplementaries quiver | riding, handheld, wand, chisel, quiver keys | Situational or needs an item. |
| Cataclysm, Alex's Caves, Deep Aether, Deeper Darker, Golem Overhaul, Call of Yucutan, Block Factory's Bosses, Better Combat, Ender IO, Twilight Forest, Create Vampirism, Advanced Peripherals | ability, armor, weapon and movement keys | Combat, movement or gear actions. |
| Structure Compass | hide HUD | Needs the compass. |
| Entity Culling | debug toggles | Debug tools, not menus. |
| Placebo | toggle trails, wings | Supporter cosmetics. |
| OpenTogether, OreExcavation (excavate, shape toggle), CB Multipart | gameplay modifiers | In-play actions. |
| SlimeThroneExtras, Tensura Trainer | config commands, trainer | Already hidden with no replacement (owner's choice). |
| Great Sage | menu, assess, scan, magic sense, thought acceleration, voice, panic | Already on the skill wheel and slots. |

## Not checked in game

Every class, constructor, field and method above is checked against the real jars by `PackScreensRealJarTest`, and every hidden key id is found
in its jar. Whether each screen draws correctly when opened from the hub (rather than from the world) was not checked in a client.

## Shots

The Other mods page in the three themes, GUI scale 2, with the pack's Jade, JES, Ping Wheel, Voice Chat, Voice Physics, Configured, Better Mod List, Chunk Loaders, Xaero's two maps, Parties and Claims and OreExcavation loaded (-PaddonJars): docs/compat/other-mods-shots/. Infinity Stones, Iris and ModernFix were not in that run (Infinity needs sable and simulated; Iris and ModernFix change rendering and loading), so their badges are not pictured.
