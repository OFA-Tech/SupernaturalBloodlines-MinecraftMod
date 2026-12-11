# Part: mimicry

Requires: `tensura` and the part `raceForms` (config key `mimicry`, class `parts/mimicry/MimicryPart`). Plan: `docs/superpowers/plans/2026-12-05-mimicry.md`; design and spike answers: `docs/superpowers/specs/2026-12-05-mimicry-design.md`; rules R430-R437 in `docs/superpowers/specs/SPECIES-RULES.md`.

**Not verified in a client.** The build has no client. The copy draw (it reuses Race Forms' hidden copy), the equipment mirror on humanoid copies, the default held-item spot, the Appearance panel's Mimicry section (layout, the search field, typing and Backspace) and the "open the panel" request have only been compiled and read, never seen. The rules, the data, the saved fields, the channel, the key hook and everything server side are tested.

## What it does

Tensura's Predator (mode 3) and Gluttony (mode 2) list Mimicry, and 2.0.1.5 only sends "Coming Soon". With this part a player who owns Predator or Gluttony can take the **look, size, eye height, the "passes as" perception and a few physical traits** of a creature they have **eaten with the mist and analysed**. Black mist soaks damage while the form is held; once it dissolves there is a short cooldown before another form. The abilities of the creature are given by the part ``copiedAbilities`` (`docs/parts/copied_abilities.md`), not by this one. See R430-R437.

## How a creature becomes a form

- **Absorbed:** it dies of `tensura:devoured` damage whose entity is the player (Predator's and Gluttony's mist).
- **Analysed:** an analysis skill is on (`ANALYSIS_LEVEL` 1 or more; Great Sage, Analyst, Creator, Mathematician, Analytical Appraisal, an addon's Raphael, Farsight, Dragon Eye) and the creature is under the crosshair within `ANALYSIS_DISTANCE`; or it is eaten while the analysis covers it.
- Both, in either order. Forms are a type plus a variant (`baby=1`, `profession=<id>`). `supernaturalbloodlines:mimic_forbidden` lists what nobody may become (the player, the dragon, the wither, the armor stand and, since compat wave 1 (R620), the bosses of other mods: `#c:bosses`, `#twilightforest:bosses`, `#block_factorys_bosses:bf_boss`, each optional; `mimic_allowed` is the exception list, the Tensura Ifrit); a boss is not copied from either (`SkillCopy`); `supernaturalbloodlines:mimic_human` lists what passes as human. Both are data tags a datapack may extend.

## Using a form

The Appearance panel of the hub's Profile (the Appearance button) has a **Mimicry** section: search, one button per form, Return. Predator mode 3 / Gluttony mode 2 toggles: return, or take the last form, or open the panel. Without the supernatural part there is no panel: the key still toggles the last form.

## Packages

| Package | Holds |
|---|---|
| `core/mimicry/` | pure rules, no game classes: `MimicKey`, `MimicBook`, `MimicView`, `MimicState`, `MimicRules`, `MimicSearch`, `MimicTraits`, `MimicVariants`, `FormBox`, `BodyChoice`, `HeldSpotDefault` |
| `shared/mimicry/` | vanilla types only: `MimicSaved` (the three attachments, registered by core), `MimicStatePayload`, `MimicClientView` |
| `parts/mimicry/` | `MimicryPart`, `MimicryConfig`, `Acquisition`, `MimicService`, `MimicEvents`, `MistShield`, `PhysicalTraits`, `PredatorKey`, `MimicTags`, `net/MimicNet`, `client/MimicryClient`, `gametest/` |
| in `raceforms` | the body draw reads `MimicSaved.VIEW` first (`FormLookSync`, `BodyRenderEvents`, `BodyEquipment`), `FormSizing` answers the form's box first, `PassAsHumanEvents` installs the form's answer for `LooksHuman` |
| hub | `GalleryParts.mimicry` (the section of the Appearance gallery), `shared/hub/profile/MimicryModel` (what it shows), `HubHooks.openAppearance` |

## Settings (`supernaturalbloodlines-mimicry.toml`, Admin section "Mimicry")

`enabled` (true), `cooldown_ticks` (400), `mist_shield` (10.0), `max_forms` (256), `traits` (true), `kin_ignore` (true). See `docs/balance.md`.

## Saved data

`mimic_book`, `mimic_state` (private, kept through death) and `mimic_view` (public, synced) are registered by core whether the part is on or off. With the part off nothing reads them.

## Checklist

- [x] Rules, book, view, state, variants, box, traits (R431, R433)
- [x] Acquisition by devoured death and analysis (R430)
- [x] Assume, return, mist, cooldown, drops (R432)
- [x] Passing as the form and kin (R434)
- [x] The channel and the Predator / Gluttony key (R435)
- [x] Saved data dormant and back (R436)
- [x] Required mods, protocol, CI set (R437)
- [ ] The copy draw, the equipment mirror, the held spot and the Appearance section checked in a client
