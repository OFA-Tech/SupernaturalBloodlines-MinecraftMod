# Compat wave 1, part A: rules (Waystones, trinket slots, death savers, LetMeDespawn, bosses)

Plan: `docs/superpowers/plans/2026-12-07-compat-wave1-rules.md`. Source of the items: `docs/superpowers/specs/2026-12-07-modpack-compat-survey.md` (I1, I4, I5, I11, I15). Rules R620 to R624 in `docs/superpowers/specs/SPECIES-RULES.md`. Picks marked "lead's pick" were not in the survey. Only the jars of the OFA Holy Packs instance were read, with `javap` and zip listings: API, events, tags and reflection are used, no code and no asset is copied.

**Not verified in a client.** Nothing was booted with the real pack. Waystones is booted in the GameTest server (its event is real, its waystone a stand-in); Charm of Undying, Void Totem, Re:Zero Death, Re:Zero Tensura, LetMeDespawn and Accessorify were read, not run.

## What the pack's mods do, and what we do

| Item | Mod (version in the pack, licence) | Hook it uses | What we do |
|---|---|---|---|
| I1 | Aether, Cataclysm, BOMD, Mowzie's, Twilight Forest, Bosses'Rise, Tensura and others | data tags `#c:bosses`, `#twilightforest:bosses`, `#block_factorys_bosses:bf_boss` (Alex's Caves uses the Forge-era `forge:entity_types/bosses`, not read) | listed in `mimic_forbidden`; `mimic_allowed` keeps the Tensura Ifrit (R620) |
| I11 | LetMeDespawn 1.26.11.1 (LGPL-3) | mixins `MobMixin` and `ArmorItemMixin`: a mob that picked up gear loses its persistence unless it has a custom name or is listed in `mobNames` (config `letmedespawn.json5`; there is no tag and no event); `persistenceEnablers` is an item list | persistence is set on our entities (R621); no config of the pack is touched |
| I5 | Charm of Undying 9.1.0 (LGPL), Void Totem 4.0.0 | mixins in `LivingEntity` (`checkTotemDeathProtection`): after the damage and before any death event; no Neo event | `FinalDeath.run` finishes a victim a mixin saved (R622) |
| I5 | Re:Zero Tensura 2.0.0 (Return by Death) | `LivingDeathEvent`, priority HIGHEST, cancels and heals | already taken back at LOW and LOWEST (R622) |
| I5 | Re:Zero Death 1.0.1 (MIT) | a chat-triggered respawn sound, no save | nothing to do |
| I4 | Curios 9.6.1, Accessories 1.1.0-beta.54, Accessories Compatibility Layer 0.1.13, Accessorify 2.3.6 (MIT) | Curios `findCurios`; Accessories `AccessoriesCapability.getEquipped` (reflection); Accessorify only adds Accessories slots (data) | `ArtifactSlots.slotted` feeds the touch scan and the Charter scan (R623) |
| I15 | Waystones 21.1.48 (All Rights Reserved), Balm 21.0.68 | Balm event `WaystoneTeleportEvent.Pre` (cancellable); Waystones Teleport Pets and WaystonesSable teleport through the same manager | cancelled at HIGHEST by `compat/waystones` (R624) |
| I15 | other warp mods of the pack | none found with an event: Tensura's teleports and pearls are held by the barrier, Create Jetpack/Aeronautics are not teleports | not hooked |

## Dependencies added

`net.blay09.mods:waystones-neoforge:21.1.48+1.21.1` and `net.blay09.mods:balm-neoforge:21.0.68+1.21.1` from `https://maven.twelveiterations.com/repository/maven-public/` (group `net.blay09.mods` only). `compileOnly`, and `localRuntime` unless `-PnoWaystones`; `-PkeepOnly=waystones` keeps both (Balm comes with Waystones). Not in `neoforge.mods.toml`. Named only from `compat/waystones` (allow lines in `mod-refs-allow.txt`).

## Sets

`vampirism+enchanted+waystones` (all five GameTests, the ash ring and the rite), `waystones` (boots and refuses a boss fight), `all-noWaystones` in CI; `waystones` and `vampirism,enchanted,waystones` in `tools/gating-matrix.ps1`. The Curios and Accessories touch tests run in the existing `vampirism+enchanted+curios` and `vampirism+enchanted+accessories` sets.

## Limits

- Accessories mirrors a Curios slot into an Accessories one through the Compatibility Layer, so a stack is seen by both APIs; since wave 2 (R680) `SlotViews` lists Accessories only when the layer is present, and the Charter scan still counts one Charter id once.
- The rite check reads Enchanted's rite manager at the chalk and our live links (in memory: a restart ends it).
- A warp between dimensions counts as crossing a ring when the player is inside one or lands inside one or on a line.
- `Alex's Caves` boss tag (`forge:entity_types/bosses`) is not added: nothing in the pack reads it as `c:bosses`. Add the tag to `mimic_forbidden` if a bosses mod of the pack turns out to use only that.
