# Compat: mods that look at players (Xaero, Jade Addons, Ping Wheel, Chat Heads, SkinRestorer, Essential)

Optional, none is a part, no config key, no `neoforge.mods.toml` block. Plan: `docs/superpowers/plans/2026-12-07-compat-wave1-leaks.md`; survey items I12, I19, I24 (`docs/superpowers/specs/2026-12-07-modpack-compat-survey.md`); rules R640 to R645.

**Not verified in a client.** The build has no client. The hooks compile (Ping Wheel against its jar, Jade against its API) and the decisions are unit tested; the radar, the tooltip and the ping labels have not been seen.

## The rule

A player is shown to a bystander only as the world shows them. `SeenAs` (pure) answers: `SHOWN`, `CREATURE` (a creature copy or a body of ours is drawn: race form, Mimicry), `INVISIBLE` (Vampirism's invisibility action, a potion; Tensura's spiritual form is invisible but the creature stands in, so it is `CREATURE`), `CLOAKED` (Rite of Cloaking, R172). `SeenClient.of(player)` feeds it from what the client already draws. The viewer is always `SHOWN` to themself. Vampirism's Disguise is drawn by Vampirism and is `SHOWN`: its look is what the world sees, and our mod never changes a name or skin.

| View | SHOWN | CREATURE | INVISIBLE | CLOAKED |
|---|---|---|---|---|
| Xaero radar (`onRadar`) | yes | no | no | no |
| Jade tooltip (`jadeTooltip`) | yes | no | no | yes |
| Ping label with name and head (`pingAuthorNamed`) | yes | no | no | no |
| Ping that follows the player (`pingFollows`) | yes | yes | no | yes |

## Per mod

| Mod | Licence | How | Done |
|---|---|---|---|
| Xaero's Minimap and World Map (`xaerominimap`; XaeroPlus, Waystones Compatibility, Ping to Map and Compass to Map draw no players of their own) | All Rights Reserved | reflection by name only: after Xaero's per-tick update (`ClientTickEvent.Post`, lowest priority) the hidden players are removed from `BuiltInHudModules.MINIMAP.getCurrentSession().getRadarSession().getState().getRadarLists()` | `compat/xaero/XaeroRadarCompat`, `shared/compat/RadarPrune`. Xaero has no filter hook and no per-entity icon, so a player is shown or not (lead's pick: hide). Xaero's own "hide invisible" setting is not needed. |
| Jade Addons 6.1.2 (`jadeaddons`) | ARR | Jade's own API only: one ray-trace callback, priority 5000 | `compat/jade/HideHiddenPlayers`. Its jar has providers only for Create, ComputerCraft, EnderIO, Lootr and Oritech blocks and target-modifier data for blocks (checked 2026-12-07), none for our entities or for players; the callback also covers any add-on that does. |
| Ping Wheel 1.12.2 (`pingwheel`) | MIT | compiled against (`compileOnly`), listener at the start of the GUI render | `compat/pingwheel/PingWheelCompat` + `PingWheelWork`, `shared/compat/PingRule`. Anonymous ping: its tab-list entry (`PingView.playerInfo`, private, by reflection) is cleared each frame. |
| Chat Heads 0.15.7, SkinRestorer 2.11.1, Essential 1.5.2 | MPL-2.0 / MIT / proprietary | none | **Known leak.** Chat Heads, SkinRestorer and Essential offer no API or event for the head or the name (mixins and config; Essential is closed). Our looks never change a skin or a name, so they show the player's real skin and name as vanilla does. A pack that wants disguises to hide the head turns Chat Heads' head off. |

The rest of the Xaero family (the World Map alone, its party list, XaeroPlus, Ping to Map, Compass to Map, Waystones Compatibility) and Jade's add-ons: `docs/compat/maps-and-jade.md` (R860 to R862).

## Known leaks left

- Chat Heads, SkinRestorer, Essential: real skin and name (above).
- Xaero: if its internals change, one warning is logged and its radar is left as it is.
- Ping Wheel: a ping from a player the client does not track (out of range) keeps the tab-list name, as the tab list itself shows it.
- Jade: a creature has no entity of its own, so Jade cannot say "this is a mimic"; it shows nothing for the player.
- Entity culling (I18) is not this: it hides things that should show, and is left to the survey's later wave.
- Not seen in a client: the radar, the tooltip, the ping labels, the order of Jade's callbacks with other add-ons.

## Tests

`SeenAsTest` (who sees what), `RadarPruneTest` (the lists are found by Xaero's method names, removal in order, an unchangeable list is a failure and not a silent leak, no session is no error), `PingRuleTest`, `CloakSyncSourceTest` (the cloak is synced), `CompatSecrecyScanTest` (the adapters ask `SeenClient` and read no raw state; Jade's callback is registered; the Jade lines name no hidden state), `ModRefsSourceTest` (allow lines for `HideHiddenPlayers` and `PingWheelWork`). No new GameTest and no new matrix set: the three mods are not on the test runtime (Xaero and Jade Addons are All Rights Reserved, Ping Wheel is compile only), so nothing here loads in a GameTest.
