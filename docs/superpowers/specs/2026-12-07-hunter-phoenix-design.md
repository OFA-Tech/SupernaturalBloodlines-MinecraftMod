# Hunter powers: the Phoenix Sword, Eight Lives and the Hunter's Curse (R820 to R829)

Owner-approved design 2026-12-07 (branch `feature/hunter-phoenix`, from main b05e03ac). Sources: `2026-12-07-witch-hunter-lore.md` (Phoenix Sword, Rayna Cruz, Hunter's Curse, Armory) and `2026-12-07-witch-hunter-recon.md` (hunter features today). Every choice the owner left open is marked **lead's pick**.

## What exists, what is new

Today a hunter has the Vampirism faction, the Rite of the Five, Hunter's Mark (`MarkTracker`), the prey sense (`HunterInstinct`, `GlowPayload`), the Brotherhood, S-HUN-1..5, the ash dagger and the Taser. Nothing is a weapon of the hunters' own, and nothing lets a hunter outlive a death. Three new features, each behind a switch in `supernaturalbloodlines-species.toml` (default on, Admin row, translated name): `phoenix_sword`, `eight_lives`, `hunters_curse`. All of it needs the **species part** (Vampirism); the two rites also need **Enchanted** (`speciesRites` part). With Vampirism absent nothing loads (the `none` set stays green).

## 1. The Phoenix Sword (R820 to R822)

- **Items (species part):** `phoenix_stone` (rare, crafted), `phoenix_sword` (rare, iron-tier sword, 250 durability), `phoenix_soul` (a trophy dropped by a stabbed NPC vampire), `herb_paste` (stack 16). Lead's pick: one sword, always complete (the stone is spent in the forge; there is no stoneless blade).
- **Forging (R827):** the Rite of the Phoenix Sword, a circle rite (medium circle, 25,000 power): 1 Phoenix Stone, 3 iron ingots, 1 blaze rod, 4 blaze powder. The person on the centre (the caster if nobody stands there) must be in the **Vampirism hunter faction** or the rite is refused and gives the ingredients back. Lead's pick: **anyone may wield and use** a forged sword; only hunters forge. The Phoenix Stone is crafted (shapeless): Totem of Undying + Ghast Tear + 2 Blaze Powder. The herb paste is crafted (shapeless): 2 Vervain + 1 Clay Ball (vervain: our `vervain`).
- **The mark (R820):** a hit with the sword that leaves the victim alive and whose victim is **vampire-blooded** (`Supernatural.isVampiric`: vampires, heretics, Augustines, hybrids, tribrids, Originals and their hybrids, Vampirism's vampire mobs; lead's pick) leaves the X mark. The mark is stored per target in world data (`PhoenixData`: target id -> marker id, hidden-until), so it survives logouts and chunk unloads and a second stab by another marker changes the owner. The target gets the infinite `phoenix_scar` effect (the visible X, icon in the effect bar): -2 max health (one heart) that no healing, milk or Vampirism blood removes (the effect is put back every 2 seconds while the mark is in the book). Lead's pick on "never heals": the permanent -1 heart, plus the effect cannot be cleared.
- **Tracking (R821):** the marker senses their marked targets (not hidden, same dimension) every 40 ticks: glowing outline through the existing prey-sense channel (`GlowPayload`) within 48 blocks, or 128 blocks while holding the sword, and, holding the sword, an action-bar line every second with the name, distance and compass direction of the nearest one. Lead's pick: no new HUD, reuse of the glow and the action bar.
- **Herb paste (R821):** use it on yourself (right click): for 10 minutes the mark you carry is hidden: no glow, no line, and the effect's icon is hidden. The mark itself stays. Lead's pick on the herbs: vervain and clay.
- **The killing stab (R822):** a lethal sword blow on a vampire-blooded target **traps the soul**. An NPC vampire dies and drops one `phoenix_soul`. A player is recorded as trapped for 10 minutes (12,000 ticks, the length of Vampirism's dying state with room to spare); when that player really dies (after Vampirism's or our dying screen, or at once) they respawn **haunted**: the `haunted` effect for 10 minutes (Weakness II, Slowness I, and a hallucination every 30 seconds through `HallucinationPayload`). Lead's pick: no vampire ability is blocked (the debuff is the price). **Originals (a player Original or Original hybrid, an NPC Original) are never trapped**: the sword marks them but a killing stab is an ordinary blow, the white oak rule is untouched. A mark ends when the target dies.

## 2. Eight Lives (R823 to R825)

- **The rite (R828):** the Rite of Eight Lives (circle rite, medium circle, 40,000 power): 8 Phoenix Souls, 1 Totem of Undying, 1 Vervain Tea (the tea of protection). Gate: the person on the centre is in the Vampirism hunter faction at **level 5 or more** (lead's pick) and does not already hold Eight Lives (one per player). It gives 8 lives. Saved attachment `eight_lives` (lives left, 0 = none), kept through death.
- **A death (R823):** a death that is not final and is not the 8th is cancelled: the hunter burns (flame particles, a blaze sound, 3 seconds of Resistance V and Fire Resistance), is put back at the spot with **full health**, and a life is spent. Each life used gives a stacking bonus: +6% attack damage, +2% speed (both multiplied base) and +2 max health. The **8th death is final**: the state is cleared (lead's pick: Eight Lives ends and they die normally), and what R825 says happens. Not saved: a chosen death (`FinalDeath.is`), a `/kill` command, the void and any line death or turning death (`ElixirRules.classify` != OTHER), exactly what the Elixir leaves alone.
- **Order with the Elixir and the Ring (R829, lead's pick):** Eight Lives acts first, at HIGH priority, before the Resurrection Ring and the Elixir (both NORMAL and blind to a cancelled death), so a hunter spends a life and keeps the consumables. Hunters are human, so Vampirism's dying state (HIGHEST, vampire faction level 1 or more) and our `Downed` (hybrids and vampire blood) never apply to a holder; a holder who is somehow in either is not revived by this rule (their dying state comes first).
- **Magic resistance (R824):** `core/hunter/MagicResist` is the shared predicate: `MagicResist.resists(LivingEntity)` is true for an Eight Lives holder (when the switch is on) and for anything another feature registers through `MagicResist.register(Predicate<LivingEntity>)`; `MagicResist.reduce(entity, amount)` returns the amount after the cut. Damage in the tag `supernaturalbloodlines:offensive_magic` (minecraft `magic` and `indirect_magic`; the witch spells branch adds its types to the tag, or calls the predicate itself) is cut by **75%** (lead's pick for X). The witch spells branch should call `MagicResist.resists(target)` before applying a curse or a spell effect and `MagicResist.reduce` on spell damage.
- **Blood (R825):** a witch type (witch, siphoner, heretic, tribrid) who **siphons** a holder or **drinks** their blood by a bite takes Poison II for 15 seconds (Poison II 300 ticks). The Siphoning hook (`speciesrites`) and Vampirism's `BloodDrinkEvent` carry it.
- **The final death (R825):** every vampire-blooded target the holder still has marked takes heavy damage: 70% of its max health, never lethal (capped at health minus 1). A target that is offline or in an unloaded chunk takes it when it next appears (a queue in `PhoenixData`, 3 days of game time). All the holder's marks end. A holder's death by `FinalDeath` or any other route that ends their lives counts as final.

## 3. The Hunter's Curse, wider (R826)

R83 already curses a prey killer of a Hunter of the Five until a potential awakens. New: **killing a player in the Vampirism hunter faction** (a hunter who is not a Hunter of the Five; lead's pick: player hunters only, not hunter NPCs, and the killer is a player who is not a hunter themself) gives the killer hallucinations for 20 minutes (24,000 ticks): a phantom, a whisper or a darkness through `HallucinationPayload` every 400 ± 100 ticks. No real damage. Saved per killer (`PhoenixData.cursedUntil`), so a logout does not end it. Reuses the death attribution of `MarkTracker.onDeathResolved`. Switch `hunters_curse`.

## Switches and what they stop

| Switch | Off |
|---|---|
| `phoenix_sword` | no new marks, no tracking, no soul trap, no haunting; the items and rites stay, the sword is a plain sword; existing marks are kept dormant (the effect lapses) |
| `eight_lives` | no revive, no resistance, no poison; the rite refuses; the attachment is kept; the bonus is stripped |
| `hunters_curse` | no new curse; a running one ends at its time |

## Integration

- **Rite unlock rule (R610):** both rites are in `RiteUnlockTable` for hunters and the witch types (whoever works a rite can learn it); sealed and known advancements, the book (`RitesBook`, category Vampires and Hunters), hub description lines and names are added the way every rite has them.
- **Required mods:** items, effects, marks, curse, lives need Vampirism (species part); the rite files carry `part_enabled speciesRites` (Vampirism and Enchanted).
- **Death screens (R740 to R743):** no conflict, see R829. **FinalDeath:** respected.
- **Tag inputs (branch `feature/tag-inputs`):** the rite files name items by id; that branch turns them into tags. Merge additively.
- **Witch spells (branch `feature/witch-spells`):** call `core/hunter/MagicResist` (documented above).

## Art

Placeholder generators in `tools/art/hunter_phoenix_placeholder.py` (stdlib only, `_png.py`): sword, stone, soul, paste, and the two effect icons. The sword's held model is a Blockbench model (`art/blockbench/items/item_phoenix_sword.bbmodel`) if the Blockbench MCP allows; otherwise a sprite with `item/handheld`. Placeholder until the owner approves.

## Not done on purpose

A stoneless blade; a hunter-only wield; a vampire ability block while haunted; blood bottled from a hunter (no such item exists); Tensura magic damage types in the resistance tag (their ids were not verified; the tag is additive).
