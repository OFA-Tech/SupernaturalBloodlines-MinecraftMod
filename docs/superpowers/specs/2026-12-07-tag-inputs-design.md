# Tag inputs: design (2026-12-07, lead's picks)

Owner rule (2026-12-07): every rite, recipe and rule input that is not one of our unique items accepts its shared tag, so related items from other mods work. The audit is `2026-12-07-tag-audit.md`; this page is what was built.

## The rite item table

Enchanted's rite and spinning wheel slots are exact `ItemStack`s, with no tag form. `data/<ns>/rite_item_tags/*.json` maps an item id a rite file names to the tag(s) whose members may fill that slot:

```json
{
  "neoforge:conditions": [ { "type": "neoforge:mod_loaded", "modid": "werewolves" } ],
  "items": {
    "werewolves:silver_ingot": "supernaturalbloodlines:silver_ingots",
    "werewolves:wolfsbane": ["supernaturalbloodlines:wolfsbane/common"]
  }
}
```

- `RiteItemTagLoader` (a reload listener, `AddReloadListenerEvent`) reads every file in path order, honours `neoforge:conditions` the way `FamilyLoader` does (NeoForge does not apply them to a plain listener), merges the tags of an item across files, and keeps a problem list (one warning per bad line, the rest of the file still loads). `RiteItemTable.current()` holds the result.
- `SilverIngredientMixin` (on Enchanted's `ItemUtils.isSameItemPartial(have, need)`, which the rite, the wheel, the kettle and the distillery call) returns true when `need` carries no component patch, its item has an entry and `have` is in one of its tags. **One way**: a tag member fills the named item, never the reverse; a requirement with components (blood bottles) stays exact. The mixin now applies with Enchanted alone (it needed Werewolves only for silver).
- Silver moved into the table (`werewolves.json`). `SilverIngredients` keeps the two tag keys the tests use.
- `MasteryRiteFactory` consumes by item-id string; its offering kinds now go through `RiteItems.kindOf`, so a tag member counts as the kind the rite file names.

## Lead's picks

1. Files are split by mod (`vanilla.json`, `vampirism.json`, `werewolves.json`, `tensura.json`, `ours.json`) so `DataConditionsTest` sees a condition on each other-mod id. Entries of absent mods are skipped by the condition.
2. The mixin keeps its name and config file (`supernaturalbloodlines.silver.mixins.json`), so the silver tests and the AlmostUnified note stay valid.
3. The table applies to every Enchanted recipe that goes through `isSameItemPartial`, Enchanted's own included. That is the owner rule (a related item works) and it never narrows a match.
4. `#holy_water` holds only the normal tier, as the rite files name it; other mods add theirs. Higher tiers do not fill a lower-tier slot (balance).
5. `c:foods/raw_meat` also fills a beef slot (evolve_butcher, werewolf_brother): that is the owner's wish for the butcher's rite.
6. Items with no common tag in NeoForge 1.21.1 stay exact and are listed with a reason in `src/test/resources/rite_item_tags/exact-allow.txt` (phantom membrane, echo shard, bell, soul sand, and so on).
7. A Charter's cost line may be `#namespace:tag` (`charter_forge_cost`); the default is now `#c:storage_blocks/gold`. A stored config keeps what it has.
8. `sealed_wolfsbane_pouch_open` names wolfsbane as its **result**, not an input: left alone.
9. Not done: the Enchanted book page and the JEI plugin still show the exact item; `WolfsbaneStrains.COMMON_PLANTS` (loads before tags, cannot be a tag); `SparkHandler` effect ids; leads (vanilla mechanic).

## The scan

`RiteItemScanTest`: every item id a rite file, spinning/kettle recipe or crafting recipe of ours names is either ours (`supernaturalbloodlines:`, `enchanted:`), has a table entry (rites, wheel, kettle), is a crafting ingredient that uses a tag, or is in `exact-allow.txt` with a reason. A crafting recipe may not name an item that has a table entry or a common tag.
