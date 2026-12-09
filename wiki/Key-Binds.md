# Key binds

The mod's key binds are on the client only. First the hub and the Alpha Roar (which the HUD hides, see below); the [HUD keys](#the-hud-keys-hud-part) are below.

| Key bind | Category in Controls | Default | Does |
|---|---|---|---|
| **Supernatural hub** | Supernatural Bloodlines | **Home** | Opens the [Supernatural hub](Supernatural-Hub); in the hub it closes it. Only exists with the supernatural part on. J was not used: it is JourneyMap's map, and = and - are map zoom keys. |
| **Alpha Roar** | Supernatural Bloodlines | **unbound**; always registered when **Werewolves** is installed, but **hidden and unbound while the HUD works** (the Roar is then an action in a slot; the key comes back with `hide_covered_keys` off, with the HUD off, or on a server without the HUD) | The [Alpha Roar](Werewolves-And-Packs#alpha-roar) for a game or server without the HUD. Only an Alpha or True Alpha can use it; the server checks. Same as `/supernaturalbloodlines pack roar`. |

Bind it in **Options > Controls > Key Binds**, under **Supernatural Bloodlines**.

## The HUD keys (hud part)

All in the **Supernatural Bloodlines** category, in game only.

| Key bind | Default | Does |
|---|---|---|
| **Slot 1, 2, 3** | **R, F, V** | The left column of the [ability HUD](Ability-HUD). Slot 1 is where the Bite action sits by default |
| **Slot 4, 5, 6** | **Z, X, C** | The right column |
| **HUD mode** | **Caps Lock** | Switches between Tensura mode and Supernatural mode (a Caps press with Alt, Ctrl or Shift held also works). **Upgrading:** a game that has run an earlier version (v0.2.0) keeps the HUD mode key it saved, Alt + Caps Lock; a new install gets plain Caps Lock. To switch, set "HUD mode" in Controls (or delete the `key_key.supernaturalbloodlines.hud_mode` line from `options.txt` while the game is closed). If another mod uses Caps Lock, rebind one of them in Controls; in the OFA pack the held radio moved to Backslash |
| Supernatural hub | **Home** | (above, supernatural part) |

There is **no Bite key**: Bite is an action in a slot. The slots do nothing until the HUD arrives in the next phase.

### Covered keys, and how to get them back

With the HUD part, `hud_enabled`, and `hide_covered_keys` enabled, the client unbinds the selected keys and hides them from Controls, including Controlling's search. This applies on the title screen and in every world. Covered keys include:

- Tensura's Ability 1 to 3 activation
- Tensura Slots' Ability 4 to 6 activation
- Vampirism's Suck blood and Toggle action 1 to 9
- Werewolves' Bite

Minecraft persists those changes when it saves options normally. The mod does not save `options.txt` or read or write the old `config/supernaturalbloodlines-hud-keys.json` backup. If you choose **Reset All** in Controls, covered keys are unbound again after you close it.

To bind the keys again, disable `hide_covered_keys` or the HUD, or remove the mod. The controls become visible, and you can assign the keys manually. Tensura's Next/Previous Ability Mode bindings are never covered.

The server checks the roar itself (from a slot, the key or the command): a use by someone who isn't an Alpha, or during a **lunar eclipse**, or during the **60 second** cooldown, does nothing but show a message in the action bar ("Only an Alpha can do that.", "You cannot roar for another N seconds.", "The eclipse swallows your roar.").

## Actions that use ordinary keys

These are not key binds, only things you do with the normal keys:

| Action | What you do | Who |
|---|---|---|
| **Compulsion** | **Sneak** + **right-click** with an **empty main hand** on a villager or a lesser vampire, within 4 blocks, eye to eye | Original, hybrid types, or a vampire of level 10+ |
| **Siphon** | **Sneak** + **right-click** with an **empty main hand** on a block with altar power, or on a creature | siphoner, heretic, tribrid |
| **Drink blood** | **Right-click** a Vampirism blood bottle | a hybrid (adds thirst; a werewolf-faction player can't use Vampirism's bottle) |
| **Pull the dagger** | **Right-click** a desiccated Original | any other player |
| **Hearing Device** | **Right-click** | whoever holds it |
| **Accept a call or an invitation** | click the **[Accept]** button in chat | the sired, or the invited werewolf |
| **Choose a compulsion** | click **[Discount]** or **[Follow]** in chat | the caster |
| **Downed screen** | click **Give up** or **Wait** | an Original hybrid at lethal damage |
