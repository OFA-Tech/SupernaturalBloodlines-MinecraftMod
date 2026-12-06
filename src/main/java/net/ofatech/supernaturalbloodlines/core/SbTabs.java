package net.ofatech.supernaturalbloodlines.core;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/**
 * Our four creative tabs. Core registers them whether any part is on or not; each part adds its own items from its own
 * {@code BuildCreativeModeTabContentsEvent} listener, so a part that is off, or whose mod is missing, adds nothing, and a tab with no item is not offered
 * (vanilla's {@code CreativeModeTab.shouldDisplay}). They come after the vanilla tabs, in the order of {@link #IDS}.
 */
public final class SbTabs {
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, SupernaturalBloodlines.MODID);

    public static final List<String> IDS = List.of("weapons", "relics", "blood_and_cures", "herbs_and_blocks");

    public static final ResourceKey<CreativeModeTab> WEAPONS = key("weapons");
    public static final ResourceKey<CreativeModeTab> RELICS = key("relics");
    public static final ResourceKey<CreativeModeTab> BLOOD_AND_CURES = key("blood_and_cures");
    public static final ResourceKey<CreativeModeTab> HERBS_AND_BLOCKS = key("herbs_and_blocks");
    public static final List<ResourceKey<CreativeModeTab>> ALL = List.of(WEAPONS, RELICS, BLOOD_AND_CURES, HERBS_AND_BLOCKS);

    static {
        tab(WEAPONS, "white_oak_stake", null);
        tab(RELICS, "sun_ring", WEAPONS);
        tab(BLOOD_AND_CURES, "vampire_blood", RELICS);
        tab(HERBS_AND_BLOCKS, "vervain", BLOOD_AND_CURES);
    }

    private SbTabs() {
    }

    private static ResourceKey<CreativeModeTab> key(String id) {
        return ResourceKey.create(Registries.CREATIVE_MODE_TAB, ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, id));
    }

    private static void tab(ResourceKey<CreativeModeTab> key, String iconItem, ResourceKey<CreativeModeTab> after) {
        String id = key.location().getPath();
        TABS.register(id, () -> {
            CreativeModeTab.Builder builder = CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + SupernaturalBloodlines.MODID + "." + id))
                    .icon(() -> icon(key, iconItem));
            return (after == null ? builder : builder.withTabsBefore(after)).build();
        });
    }

    public static void register(IEventBus modBus) {
        TABS.register(modBus);
    }

    /** The tab's own icon item; when that item is not registered (its mod or part is away), the first item the tab lists; else a book. */
    public static ItemStack icon(ResourceKey<CreativeModeTab> tab, String iconItem) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, iconItem);
        return pick(
                BuiltInRegistries.ITEM.containsKey(id) ? Optional.of(new ItemStack(BuiltInRegistries.ITEM.get(id))) : Optional.empty(),
                () -> BuiltInRegistries.CREATIVE_MODE_TAB.getOptional(tab).flatMap(t -> t.getDisplayItems().stream().findFirst()).map(ItemStack::copy),
                () -> new ItemStack(Items.BOOK));
    }

    static <T> T pick(Optional<T> own, Supplier<Optional<T>> first, Supplier<T> fallback) {
        return own.or(first).orElseGet(fallback);
    }
}
