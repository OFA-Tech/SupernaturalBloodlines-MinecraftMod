# Burnt and Smouldered compat (design note)

Optional. Without the mods nothing changes. Four ideas approved by the owner (a fifth, "a burning vampire ignites grass", is rejected: it would set a forest alight on every sunny day). All open calls are "lead's picks" with the reason.

## The mods (read from the jars: signatures, tags and ids only; nothing copied)

| Mod | Id and version | Where from | Licence |
|---|---|---|---|
| Burnt Basic (the fire engine) | `burnt` 1.10.5.4 (CurseForge project 1001031, file 9757225). The owner's `burnt-1.10.5.4-neoforge-1.21.1.jar` is `burnt_combined`, which jar-in-jars `burnt` and `burnt_additions` 0.1.6 | CurseMaven for build and tests | All Rights Reserved |
| Cloth Config | `cloth_config` 15.0.140, required by Burnt | `maven.shedaniel.me`, run classpath only | LGPL |
| Smouldered | `smouldered` 0.1.1 (project 1807773, file 9656513), **client side only** | CurseMaven | the jar carries an MIT licence file (the owner's note said All Rights Reserved; we connect through public classes either way) |

Burnt is MCreator-built: no event bus API. What it exposes: block tags (`burnt:will_not_burn`, `burnt:fire_resistant`, `burnt:burns_to_*`, `burnt:will_burn`), a block-to-block data map (`data/<ns>/burn_mappings`, destination must be a Burnt block), and `net.pixelbank.burnt.util.BurntProtection.register(BurnBlocker)` for claim mods. Its ash drop (`BurntAshDrops`) is charcoal and Supplementaries' ash from a broken burnt block; it knows nothing of where the block came from.

Smouldered keeps a client map `Tracker.BURNS` (entity id to `core.Burn`: `charge`, `heat`, `hold`) filled from what the client already sees: `LivingEntity.isOnFire`, lava, water, and `handleDamageEvent` with a damage source in `#minecraft:is_fire`. Public: `Tracker.hurt(LivingEntity, DamageSource)`, `Tracker.get(int)`, `Tracker.now()`. Its renderers read `Tracker.get(entity.getId())` for the entity being drawn.

## Idea 1: sun damage chars a vampire (Smouldered)

**Mechanism (lead's pick).** Smouldered has no server state and no packet, so there is nothing server-side to add to or sync. We read the same thing it reads: every client receives the damage event of a landed hit, and `handleDamageEvent` stores its source in `LivingEntity.getLastDamageSource()`. A client tick listener (`compat/smouldered/SunChar`) looks at each player's last damage source; a **new** source (identity, so one hit counts once) of type `vampirism:sun_damage` calls Smouldered's own `Tracker.hurt(player, inFire)` three times. Smouldered then grows the char, glows embers, washes it in water and fades it as it does for fire. No flames, no fire damage, no packet, no server change.

Why not the alternatives: tagging `vampirism:sun_damage` as `#minecraft:is_fire` also makes Fire Resistance and Fire Protection stop sun damage (a rules change); our own packet changes the protocol for every client without Smouldered; `igniteForSeconds` would show flames and add Vampirism's x3 fire damage.

**Who gets char:** follow the damage. A hit that Vampirism or we cancel (Sun Ring in any slot, hybrids, tribrids, Original hybrids, creative, shade, night) sends no damage event, so no char. The rule is pure (`SunHits`): a source of the sun type, not seen before. Weight: three `fireHit`s per sun hit (Smouldered's own fire adds 1/140 per tick, a hit adds 0.04): the sun hurts every 2 s, so a full char takes about 8 hits (16 s) instead of 25. Players only (Vampirism's vampire mobs already burn with real fire, which Smouldered handles).

## Idea 2: the creature body copy shows the char (Smouldered)

The hidden copy (`BodyRender`, used by true forms and Mimicry) is drawn through the vanilla entity renderer, which asks `Tracker.get(copy.getId())`; the copy is never in the level, so Smouldered never fills it. A `RenderPlayerEvent.Pre` listener at `HIGHEST` priority (so before `BodyRenderEvents` draws) mirrors the player's `Burn` onto the copy: `Tracker.hurt(copy, inFire)` makes the copy's `Burn` the first time, then `charge`, `heat`, `hold` are copied and `seen` refreshed every frame. A player with no char zeroes the copy's. A fire-immune creature type gets none (Smouldered refuses it). No edit to the render code. Our own model bodies (`ModelBodies`, the piece models) are not entity-drawn and stay uncharred.

## Idea 3: ash where Burnt leaves its burnt block (Burnt)

Burnt gives no burn-out hook and its destination map only accepts Burnt blocks, so the mechanism is a narrowly scoped block-change listener, in our own blocks: `White Oak log`, `White Oak planks` and the two wolfsbane crops override `onRemove` (two small block classes in `compat/burnt` and three lines in `WolfsbaneCropBlock`); when the new state is a block of namespace `burnt` or `burnt_additions` (Burnt took the block) and Burnt is loaded, the position goes in a small saved ledger (`BurntAshLedger`, one entry: position, ash item, count, tick). Every 40 ticks the server checks the ledger: a position that now holds a finished Burnt block (path starts with `burnt_` or contains `_burnt_`) or air leaves the ash item there; a position still in a smouldering, blazing or ember Burnt block waits; anything else, or 10 minutes, forgets it. Dropping the ash at the moment of ignition would burn it up (an item in fire dies).

| Burnt block | Ash left |
|---|---|
| `white_oak_log` | 1 `white_oak_ash` |
| `white_oak_planks` | 1 `white_oak_ash`, one time in four (a log makes four planks and smelts to one ash) |
| `yellow_wolfsbane` / `northern_blue_wolfsbane`, fully grown | `yellow_wolfsbane_ash` / `northern_blue_wolfsbane_ash` |
| `vervain` | **nothing**: the mod has no vervain ash item, and a new item is outside this task |

Burnt does not burn our blocks on its own: its destination map wants a Burnt block per source block, and its own example file points mod authors at its "burns to" tags instead. Two data tags in `data/burnt/tags/block/` (`burns_to_smoldering_log`: the log, `burns_to_smoldering_planks`: the planks; every entry optional) make them burn the way its wood does (a first GameTest run showed Burnt's burn call leaving the log alone until the log was in the tag). Its crop code names wheat, potatoes, carrots and beetroots in the code, so the "burns to crops" tag does nothing for a modded crop: the two wolfsbane crops burn through a `burn_mappings` file (to `burnt:smoldering_wheat`, which keeps the `age`) in a small data pack (`resourcepacks/burnt_wolfsbane`, `BurntPacks`) that is added only when Burnt is loaded and the crops are registered, because Burnt's loader logs a warning for a source block that does not exist. Wolf lichen is a one-pixel carpet and is left alone.

## Idea 4: our special blocks do not burn (Burnt)

Data only: `data/burnt/tags/block/will_not_burn.json` and `fire_resistant.json` (the two tags Burnt's ignition path asks first), every entry `required: false`: `mountain_ash_line`, `cocoon`, `blood_stone`, `condensed_magicule`, and Enchanted's `ritual_chalk`, `nether_chalk`, `otherwhere_chalk`, `golden_chalk`, `altar`. The dust is an item and rides on the line. Mountain Ash, White Oak logs, planks and leaves burn on purpose (they are trees); the sapling is not listed. No `BurnBlocker` is registered: nothing of ours is a claim. Honest limit: none of these blocks is flammable today (no vanilla fire odds, not in Burnt's `will_burn` list), so the tags are insurance for a pack or addon that makes one flammable, and the survive GameTest is a control (Burnt's burn call takes oak planks and leaves the ritual blocks) while the tag test is the one with teeth.

## Required-mods rule (`required-mods-rule.md`)

- Burnt ids (`burnt`; `burnt_combined` is the owner's outer jar, whose nested `burnt` is what `isLoaded` sees) and `smouldered` live in `isLoaded` checks; our code names no Burnt class at all outside `BurntGameTests` (ids and tags only). Smouldered classes are named in `compat/smouldered/` only (`TrackerBurns` and `BodyChar` behind `SmoulderedClient`'s `loaded()` gate; the GameTests behind `CompatGameTests`), with allow lines; `GatingScan` learns the packages `net.pixelbank.burnt`, `dev.vitral.smouldered` and the namespaces. The three known lists stay empty. Neither mod is in `neoforge.mods.toml`.
- Build: both are `compileOnly` always and `localRuntime` when kept (`keepOnly` ids `burnt`, `smouldered`; `-PnoBurnt`, `-PnoSmouldered`); Burnt brings Cloth Config. CI sets: `burnt`, `vampirism+enchanted+burnt`, `smouldered`, `vampirism+smouldered`, `all-noBurnt-noSmouldered` (30 to 35; `LogCheckMatrixTest` counts them).
- Without Burnt the ash blocks behave as before (the override returns on a flag); the tags in `data/burnt/` are read by nobody.

## Tests

- Unit: `SunHitsTest` (who gets char, one hit once, the weight), `BurntAshRulesTest` (which block gives which ash, finished-block names, namespaces), `BurntAshLedgerTest` (the waiting positions survive a save), `BurntProtectedTagsTest` (the tag files hold every ritual block our registries make, every entry optional, nothing replaced, only namespaces the gating table knows, the burn tags hold only what is meant to burn), the gating scans (`CompatSecrecyScanTest` now looks only at `compat/jade` and `compat/jei`, the code it was written for).
- GameTests: set `vampirism+smouldered` (`SmoulderedGameTests`): Smouldered's `Tracker` cannot load on a server (it draws particles), so the code reaches it through a two-method seam (`Burns`) and the tests run it on a map of Smouldered's real `Burn` class. Vampirism's own sun cycle on a vampire adds char and grows it on a second hit, one hit counts once, a Sun Ring wearer, a vampire at night and a plain hit get none; the body copy gets the player's char, loses it when the player does, and a fire-immune copy stays plain. What `Tracker.hurt` and the renderers do with it is in-game only. Set `vampirism+enchanted+burnt` (`BurntGameTests`, Burnt's own `BurnBabyProcedure` and tags): a White Oak log Burnt takes waits while it burns and leaves one ash when it ends, a log mined or replaced leaves none, a ripe wolfsbane crop leaves its ash (set with Werewolves), the ritual blocks are in the two tags and survive the burn call.
- Mutation checks (run, then undone): with the sun count returning 0 and the mirror reading no player char, both Smouldered tests fail; with `will_not_burn` emptied and `onReplaced` disabled, the tag test and the ash test fail.

## Not verified

No client run: how the char looks on a creature copy, the embers over it, and the speed of the sun char are not seen. Burnt's own stage names after `burnt_` were read from lang and tags, not from a long play. Only Burnt Basic 1.10.5.4 and Smouldered 0.1.1 were tested.
