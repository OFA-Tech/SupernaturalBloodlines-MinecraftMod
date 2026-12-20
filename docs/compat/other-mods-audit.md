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

## C: Forgematica and Forgematica Printer (2026-12-20)

Owner request (2026-12-20): Forgematica compatibility in the hub and in our keybind controls. Jars in the owner's client pack:
`forgematica-0.4.3+mc1.21.1.jar` (mod ids `forgematica` and a `litematica` stub), `NeoForgematicaPrinter-0.1.0+mc1.21.1.jar` (mod id
`forgematica_printer`) and the library `mafglib-0.4.3+mc1.21.1.jar` (MaFgLib, the malilib port; mod ids `mafglib` and a `malilib` stub). MaFgLib is
its own jar, not bundled in Forgematica (no jar-in-jar); both Forgematica and the printer require it.

Read with `javap` from `fi.dy.masa.litematica.config.Hotkeys` (78 hotkeys), `me.aleksilassila.litematica.printer.config.Hotkeys` (2) and the
key callbacks. **No hotkey is a vanilla KeyMapping**: neither jar registers a key (`RegisterKeyMappingsEvent` is in neither); they only read vanilla
use/attack/screenshot to match them. Every hotkey is a MaFgLib `ConfigHotkey`, saved in `config/litematica.json` (the printer's two are added to
Forgematica's Hotkeys list by a mixin). So nothing of theirs is in Key Binds, our cover cannot free it, and hiding one would mean rewriting
`litematica.json`, which our pattern never does for another mod's own config.

**Owner decision (2026-12-20): turn off the main menu key and the clashing keys, through MaFgLib.** At the first client tick of every start (MaFgLib
loads `litematica.json` at the end of Minecraft's constructor, before it) and after each world join (MaFgLib loads the file again there, in
`WorldLoadHandler.onWorldLoadPost`, before its post listeners; ours is one), `ForgematicaHotkeys` clears through MaFgLib's own
`ConfigHotkey.setValueFromString("")`, then calls `updateUsedKeys()`. The bound keys are the client's live key mappings, so what is turned off follows
the player's own Controls (the dev client, with no Xaero and JEI on Page Up/Down, turns off a different set than the pack does):
- `openGuiMainMenu`, always: the Schematics badge is the only way into the main menu;
- every hotkey whose current bind has a key that a bound key mapping (the pack's or ours) is on (`ForgematicaClashes`). The modifiers held with the
  tool (Ctrl, Alt, Shift) and mouse buttons never count, so a tool's mouse button or a held modifier alone is never turned off.

We never write the file. MaFgLib saves the empty binds on quit; a restored file is turned off again at the next start. A key the player later binds
to a free key stays. No Forgematica key gets a mapping of ours (the takeover was dropped the same day), so there is no Forgematica category in Controls.
The clash list is derived from the real defaults and the pack's bound keys (`src/test/resources/plan23/pack-bound-keys.txt`, read from the owner's
`options.txt`, since the pack key list has ids, not binds): `ForgematicaHotkeysTest` and the real-jar test pin it, so a new clash fails a test.

All 80 hotkeys, with their defaults, are in `src/test/resources/plan23/pack-key-ids.txt` (rows `malilib:litematica.<name>`); the real-jar test checks
each row against the jar and that the count matches. `ForgematicaHotkeysTest` checks their single-key defaults against ours.

### Menus (screens a hotkey opens)

| Hotkey (config name) | Default | Vanilla KeyMapping | Opens | Kind | Done |
| --- | --- | --- | --- | --- | --- |
| `openGuiMainMenu` | M (on release, alone) | no | `GuiMainMenu` (the main menu: load, placements, area editor, configs, ...) | menu | **badge `litematica_menu` "Schematics"**: `new GuiMainMenu()`, as the hotkey does (`GuiBase.openGui`) |
| `openGuiSettings` | M+C | no | `GuiConfigs` (Generic, Info overlays, Visuals, Colors, Hotkeys; the printer's options are in it) | menu | left: one click from the main menu's Configuration button |
| `openGuiLoadedSchematics` | none | no | loaded schematics list | menu | left: a main menu button |
| `openGuiSchematicPlacements` | M+P | no | schematic placements list | menu | left: a main menu button |
| `openGuiSchematicProjects` | none | no | schematic projects (version control) | menu | left: a main menu button |
| `openGuiSelectionManager` | M+S | no | area selection browser | menu | left: a main menu button |
| `openGuiMaterialList` | M+L | no | material list of the selected placement | menu, needs a placement | left: situational |
| `openGuiSchematicVerifier` | M+V | no | verifier of the selected placement | menu, needs a placement | left: situational |
| `openGuiAreaSettings` | numpad * | no | area editor of the current selection | menu, needs a selection | left: situational |
| `openGuiPlacementSettings` | numpad - | no | settings of the selected placement | menu, needs a placement | left: situational |

One badge only, the owner's pick: the main menu reaches every menu above. Schematic browser, loaded schematics, placements and area editor are
buttons of the main menu.

**Printer:** it has **no screen of its own** (no `Screen` class in the jar; its options `printingMode`, `printingInterval`, `printingRange`, ... are
added to Forgematica's `GuiConfigs` by `GuiConfigsMixin`). So no printer badge; its settings are main menu, Configuration. The real-jar test fails if
a later printer adds a screen.

### Quick toggles, hold keys and tool keys (no badge; which are turned off is below)

| Hotkeys | Defaults | Kind |
| --- | --- | --- |
| printer `togglePrintingMode` | Caps Lock | quick toggle (printing mode on/off) |
| printer `print` | V | hold to print |
| `toggleAllRendering`, `toggleSchematicRendering`, `toolEnabledToggle`, `pickBlockToggle`, `easyPlaceToggle`, `togglePlacementRestriction`, `toggleSignTextPaste`, the other `toggle*` and `invert*` keys | M+R, M+G, M+T, M+middle click, others none | quick toggles |
| `renderInfoOverlay`, `renderOverlayThroughBlocks` | I, Right Ctrl | hold to show |
| `layerNext/Previous`, `layerModeNext/Previous`, `layerSetHere`, `selectionModeCycle`, `addSelectionBox`, `deleteSelectionBox`, `setSelectionBoxPosition1/2`, `setAreaOrigin`, `nudgeSelection*`, `moveEntireSelection`, `selectionGrow/Shrink`, `cloneSelection`, `executeOperation`, `saveAreaAs*`, `unloadCurrentSchematic`, `rerenderSchematic`, `schematicVersionCycle*`, `schematicVCSDeleteByPlacement` | Page Up/Down, M+Page Up/Down, Ctrl+M, M+A, Ctrl+Alt+S, F3+M, others none | tool and selection actions |
| `toolPlaceCorner1/2`, `toolSelectElements`, `easyPlaceUseKey`, `pickBlockFirst/Last`, `easyPlaceFirst` | left/right/middle click | tool keys (with the tool item or easy place) |
| `operationModeChangeModifier`, `selectionNudgeModifier`, `toolSelectModifierBlock1/2`, `selectionGrab/GrowModifier`, `schematicEdit*`, `schematicPlacementRotation/Mirror`, `schematicVersionCycleModifier` | Left Ctrl, Left Alt, Left Shift, others none | modifiers held with the tool |

### Turned off at each start (2026-12-20)

| Hotkey | Default | Why |
| --- | --- | --- |
| `openGuiMainMenu` | M | the hub badge is the only way in (and M is Xaero's World Map) |
| `addSelectionBox`, `layerModeNext`, `layerModePrevious`, `openGuiMaterialList`, `openGuiSchematicPlacements`, `openGuiSchematicVerifier`, `openGuiSelectionManager`, `openGuiSettings`, `pickBlockToggle`, `rerenderSchematic`, `selectionModeCycle`, `toggleAllRendering`, `toggleSchematicRendering`, `toolEnabledToggle` | M+A, M+Page Up/Down, M+L, M+P, M+V, M+S, M+C, M+middle click, F3+M, Ctrl+M, M+R, M+G, M+T | M is Xaero's World Map (some second keys clash too: A, S, T, V, C, R, G) |
| `saveAreaAsSchematicToFile` | Ctrl+Alt+S | S is walk back (found by the rule; not in the owner's list) |
| printer `print` | V | our slot 3 |
| printer `togglePrintingMode` | Caps Lock | our HUD mode key |

### Kept (checked, no clash)

| Hotkey | Default | Why kept |
| --- | --- | --- |
| `renderInfoOverlay` | I | I is free in the pack |
| `layerNext`, `layerPrevious` | Page Up, Page Down | free in the pack |
| `openGuiAreaSettings`, `openGuiPlacementSettings` | numpad *, numpad - | free in the pack |
| `renderOverlayThroughBlocks`, `operationModeChangeModifier`, `selectionNudgeModifier`, `toolSelectModifierBlock1/2` | Right Ctrl, Left Ctrl, Left Alt, Left Alt, Left Shift | held modifiers: act only while held with the tool |
| `toolPlaceCorner1/2`, `toolSelectElements`, `easyPlaceUseKey`, `pickBlockFirst` | left/right/middle click | the tool's mouse buttons |

## Not checked in game

Every class, constructor, field and method above is checked against the real jars by `PackScreensRealJarTest`, and every hidden key id is found
in its jar. Whether each screen draws correctly when opened from the hub (rather than from the world) was not checked in a client.

## Shots

The Other mods page in the three themes, GUI scale 2, with the pack's Jade, JES, Ping Wheel, Voice Chat, Voice Physics, Configured, Better Mod List, Chunk Loaders, Xaero's two maps, Parties and Claims and OreExcavation loaded (-PaddonJars): docs/compat/other-mods-shots/. Infinity Stones, Iris and ModernFix were not in that run (Infinity needs sable and simulated; Iris and ModernFix change rendering and loading), so their badges are not pictured.
