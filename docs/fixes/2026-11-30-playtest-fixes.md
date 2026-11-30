# Playtest Bug Fixes - 2026-11-30

## Issue 1: Sun Vignette Not Hidden When Wearing Sun Ring

### Problem
The yellow sun damage vignette from Vampirism still appears even when the player is wearing the Sun Ring artifact or is a Hybrid/Tribrid.

### Root Cause
In `VampireBlood.registerAllOverlayHiding()` (lines 72-95), the logic is inverted:
- Line 78-90: Checks if player has Sun Ring or is Hybrid/Tribrid, and if so, cancels the overlay
- Line 93: Unconditionally cancels ALL other Vampirism overlays including SUN for ALL vampires
- This means the sun overlay is always suppressed, but the conditional logic at 78-90 never executes because line 93 catches it first

### Fix
```java
public static void registerAllOverlayHiding() {
    NeoForge.EVENT_BUS.addListener((RenderGuiLayerEvent.Pre e) -> {
        ResourceLocation name = e.getName();
        if (!HIDDEN_OVERLAYS.contains(name)) return;

        // Sun overlay: only suppress when player has protection (Sun Ring or Hybrid/Tribrid)
        if (VIngameOverlays.SUN.equals(name)) {
            Player p = Minecraft.getInstance().player;
            if (p != null) {
                boolean hasSunRing = ArtifactItems.isBoundWorn(p, ArtifactItems.SUN_RING.get());
                Species species = BloodlineAccess.get(p).species();
                boolean isHybridOrTribrid = species == Species.HYBRID || species == Species.TRIBRID
                        || species == Species.ORIGINAL_HYBRID;
                if (hasSunRing || isHybridOrTribrid) {
                    e.setCanceled(true);
                }
                // If no protection, let Vampirism's sun overlay render normally
            }
            return; // Exit early for sun overlay
        }

        // All other Vampirism overlays: always suppress (redirected to Hub)
        e.setCanceled(true);
    });
}
```

### Test Cases
1. Vampire without Sun Ring in sunlight → vignette shows
2. Vampire with Sun Ring in sunlight → no vignette
3. Hybrid in sunlight → no vignette
4. Tribrid in sunlight → no vignette

---

## Issue 2: Vampirism/Werewolves Inventory Buttons Still Visible

### Problem
The skill/appearance buttons from Vampirism and Werewolves mods still appear in the vanilla inventory screen despite `InventoryButtonHider` being registered.

### Root Cause
`InventoryButtonHider.java` uses reflection to identify buttons by checking if the class name contains "teamlapen", but:
1. The button removal happens at `LOWEST` priority, which may be too late
2. The class name matching may not catch all button types
3. Some buttons may be added after our listener runs

### Fix
Improve `InventoryButtonHider.java` to be more aggressive:

```java
public static void register() {
    NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, ScreenEvent.Init.Post.class, e -> {
        if (!(e.getScreen() instanceof InventoryScreen inv)) return;
        
        // Remove all non-vanilla buttons added by Vampirism/Werewolves
        inv.children().removeIf(child -> {
            if (!(child instanceof AbstractWidget widget)) return false;
            String className = child.getClass().getName();
            // Match Vampirism (de.teamlapen) and Werewolves (also teamlapen)
            return className.contains("teamlapen") || 
                   className.contains("vampirism") || 
                   className.contains("werewolves");
        });
    });
}
```

### Additional Safety
Also hide buttons by checking tooltip/message text:
```java
String tooltip = widget.getMessage() != null ? widget.getMessage().getString() : "";
if (tooltip.contains("Skill") || tooltip.contains("Appearance") || 
    tooltip.contains("vampirism") || tooltip.contains("werewolf")) {
    return true;
}
```

### Test Cases
1. Open inventory as vampire → no Vampirism button visible
2. Open inventory as werewolf → no Werewolves button visible
3. Open inventory as human → vanilla inventory unchanged

---

## Issue 3: Hybrid Transition Not Working (Major Refactor)

### Problem
Neither Klaus's blood nor hybrid blood triggers the hybrid transition when a werewolf dies with it in their system.

### Root Cause Analysis
1. `TransitionHandler.onDeath()` checks for `ORIGINAL_BLOOD_EFFECT` mob effect (line 103)
2. `BloodlineRules.diedWithOriginalBlood()` requires `c.faction() == BaseFaction.WEREWOLF` (line 270)
3. Multiple blood item types exist: `KlausBloodItem`, `HybridBloodItem`, possibly `OriginalBloodItem`
4. Each may apply effects differently or not at all

### Proposed Refactor: Unified Blood Bottle System

**Design Decision**: Consolidate all blood bottles into one item type with NBT metadata, compatible with Vampirism's fluid API.

#### Vampirism Compatibility Research
- Vampirism uses NeoForge `IFluidHandlerItem` for blood storage (fluid type: `vampirism:blood`)
- Blood amount stored via `ModDataComponents.BOTTLE_BLOOD` data component (0-9 units × FOOD_TO_FLUID_BLOOD)
- `BloodBottleFluidHandler` auto-converts empty bottles to glass (configurable)
- `VampireBloodBottleItem` is a separate quest/crafting item, NOT a consumable
- Our bottle must implement `IFluidHandlerItem` to work with Vampirism altars, containers, and feeding

#### New Item: `BloodBottleItem`
- Single item ID: `supernaturalbloodlines:blood_bottle`
- Implements `IFluidHandlerItem` (accepts `vampirism:blood` fluid)
- NBT tags store metadata alongside fluid amount:
  - `blood_type`: "original" | "hybrid" | "klaus" | "player" | "npc"
  - `source_uuid`: UUID of the blood source (player/NPC/boss)
  - `source_name`: Display name (if known, hidden as "?" until discovered for Originals)
  - `original_name`: Original's name (if blood_type is "original" or "klaus", hidden as "?" until discovered)
  - `blood_amount`: integer (0-9, mirrors Vampirism's BottleBlood scale)
- Fluid operations preserve NBT metadata (draining/filling doesn't lose source info)
- Player blood: created when vampire bites a player, stores biter's target UUID/name
- NPC blood: created when vampire bites an NPC villager/trader, stores NPC type

#### Tooltip System
```java
@Override
public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
    CompoundTag tag = stack.getTag();
    if (tag != null) {
        String bloodType = tag.getString("blood_type");
        String sourceName = tag.getString("source_name");
        String originalName = tag.getString("original_name");
        
        tooltip.add(Component.translatable("tooltip.supernaturalbloodlines.blood_type." + bloodType));
        if (!sourceName.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.supernaturalbloodlines.blood_source", sourceName));
        }
        if (!originalName.isEmpty() && !originalName.equals("?")) {
            tooltip.add(Component.translatable("tooltip.supernaturalbloodlines.original_blood", originalName));
        }
    }
}
```

#### Effect Application
All blood bottles apply the same `ORIGINAL_BLOOD_EFFECT` when drunk:
```java
@Override
public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
    if (entity instanceof ServerPlayer player) {
        // Apply the transition effect
        player.addEffect(new MobEffectInstance(SpeciesRegistries.ORIGINAL_BLOOD_EFFECT, 6000, 0, false, false));
        
        // Store blood source in player data for TransitionHandler
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.hasUUID("source_uuid")) {
            player.setData(SpeciesRegistries.BLOOD_SOURCE, tag.getUUID("source_uuid"));
        }
        if (tag != null && tag.contains("source_name")) {
            player.setData(SpeciesRegistries.BLOOD_SOURCE_SPECIES, tag.getString("source_name"));
        }
    }
    return super.finishUsingItem(stack, level, entity);
}
```

#### Migration Strategy
1. Keep old items (`KlausBloodItem`, `HybridBloodItem`) as deprecated
2. Add crafting recipes to convert old bottles → new unified bottle
3. Update loot tables and boss drops to use new bottle
4. Remove old item registrations after one release cycle

### Implementation Steps
1. Create `BloodBottleItem` class with NBT handling
2. Update `TransitionHandler.onDeath()` to check for unified effect
3. Replace Klaus boss drop with new bottle (NBT: blood_type="klaus", original_name="Klaus")
4. Update any existing blood bottle references in code
5. Add data migration for old bottles in player inventories

### Test Cases
1. Werewolf drinks Klaus blood bottle → tooltip shows "Klaus's blood"
2. Werewolf dies with Klaus blood in system → hybrid transition starts
3. Werewolf drinks hybrid blood bottle → transition starts
4. Old Klaus blood item converts to new bottle via crafting

---

## Issue 4: Hub Shows Stale "Omega Human" After Faction Change

### Problem
When a player transforms from werewolf back to human (or vice versa), the Hub's Bloodline page still shows the old faction rank ("Omega Human" when they're now just "Human").

### Root Cause
1. `BloodlineAccess.get(player)` caches the `BloodlineState` in player data
2. The cache is not invalidated when the player's Vampirism/Werewolves faction changes
3. The Hub reads from this stale cache

### Fix Strategy

#### Option A: Invalidate Cache on Faction Change (Recommended)
Listen for faction change events and clear the cached bloodline state:

```java
@SubscribeEvent
public static void onFactionChanged(VampirismAPI.FactionPlayerHandler.FactionChangedEvent event) {
    if (event.getEntity() instanceof ServerPlayer player) {
        // Clear cached bloodline state so it's re-synced on next access
        BloodlineAccess.clear(player);
        
        // Trigger a re-sync from current faction state
        BloodlineAccess.syncFromFaction(player);
    }
}
```

#### Option B: Always Re-Sync from Faction
Make `BloodlineAccess.get()` always check current faction state:

```java
public static BloodlineState get(Player player) {
    BloodlineState cached = player.getData(BLOODLINE_STATE);
    
    // Always sync wolf/vampire state from current faction
    WolfState wolf = syncWolfState(player, cached.wolf());
    VampireState vampire = syncVampireState(player, cached.vampire());
    
    return cached.toBuilder()
        .wolf(wolf)
        .vampire(vampire)
        .build();
}
```

### Implementation
1. Add faction change listener in `BloodlineAccess` or `RaceMapper`
2. Implement `BloodlineAccess.clear(player)` to remove cached data
3. Implement `BloodlineAccess.syncFromFaction(player)` to rebuild from current faction
4. Ensure Hub page refreshes when opened (may already do this)

### Test Cases
1. Werewolf (Omega) cured → becomes human → Hub shows "Human" not "Omega Human"
2. Human turned into vampire → Hub shows vampire faction level
3. Vampire cured → becomes human → Hub shows "Human"
4. Player logs out and back in → Hub shows correct current state

---

## Implementation Priority

1. **Fix 1 (Sun vignette)** - Quick win, 10 minutes
2. **Fix 2 (Inventory buttons)** - Quick win, 15 minutes
3. **Fix 4 (Stale Hub state)** - Medium effort, 30 minutes
4. **Fix 3 (Blood bottle refactor)** - Major refactor, 2-3 hours

## Files to Modify

### Fix 1: Sun Vignette
- `src/main/java/net/ofatech/supernaturalbloodlines/parts/hud/client/vampirism/VampireBlood.java`

### Fix 2: Inventory Buttons
- `src/main/java/net/ofatech/supernaturalbloodlines/parts/hud/client/vampirism/InventoryButtonHider.java`

### Fix 3: Blood Bottle Refactor
- NEW: `src/main/java/net/ofatech/supernaturalbloodlines/parts/species/item/BloodBottleItem.java`
- `src/main/java/net/ofatech/supernaturalbloodlines/parts/species/hybrid/TransitionHandler.java`
- `src/main/java/net/ofatech/supernaturalbloodlines/parts/bosses/entity/KlausEntity.java` (boss drop)
- `src/main/resources/assets/supernaturalbloodlines/lang/en_us.json` (new tooltips)
- `src/main/resources/data/supernaturalbloodlines/recipes/` (conversion recipes)

### Fix 4: Stale Hub State
- `src/main/java/net/ofatech/supernaturalbloodlines/core/BloodlineAccess.java`
- `src/main/java/net/ofatech/supernaturalbloodlines/parts/speciestensura/RaceMapper.java`

---

## Testing Checklist

- [ ] Sun vignette shows for unprotected vampires in sunlight
- [ ] Sun vignette hidden for vampires with Sun Ring
- [ ] Sun vignette hidden for Hybrids/Tribrids
- [ ] No Vampirism button in inventory for vampires
- [ ] No Werewolves button in inventory for werewolves
- [ ] Werewolf drinks Klaus blood → sees tooltip "Klaus's blood"
- [ ] Werewolf dies with Klaus blood → hybrid transition starts
- [ ] Werewolf cured → Hub shows "Human" not "Omega Human"
- [ ] All changes compile without errors
- [ ] No regressions in existing hybrid/vampire/werewolf mechanics