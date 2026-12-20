package net.ofatech.supernaturalbloodlines.compat.burnt;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/**
 * Burnt burns a crop through a destination map (data {@code burn_mappings}) because its crop code names wheat, potatoes, carrots and beetroots only. Its
 * loader logs a warning for a source block that does not exist, so the file for the wolfsbane crops rides in a pack that is added only when Burnt is loaded
 * and the crops are registered (they need Werewolves).
 */
@EventBusSubscriber(modid = SupernaturalBloodlines.MODID)
public final class BurntPacks {
    private static final ResourceLocation WOLFSBANE = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "yellow_wolfsbane");

    private BurntPacks() {
    }

    @SubscribeEvent
    public static void onPackFinders(AddPackFindersEvent e) {
        if (e.getPackType() == PackType.SERVER_DATA && ModList.get().isLoaded("burnt") && BuiltInRegistries.BLOCK.containsKey(WOLFSBANE)) {
            e.addPackFinders(ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "resourcepacks/burnt_wolfsbane"), PackType.SERVER_DATA,
                    Component.translatable("pack.supernaturalbloodlines.burnt_wolfsbane.title"), PackSource.BUILT_IN, true, Pack.Position.BOTTOM);
        }
    }
}
