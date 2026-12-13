package net.ofatech.supernaturalbloodlines.parts.artifacts;

import net.minecraft.client.renderer.item.CompassItemPropertyFunction;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.component.LodestoneTracker;
import net.neoforged.fml.ModList;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.parts.artifacts.item.BoundRingItem;
import net.ofatech.supernaturalbloodlines.parts.artifacts.item.ResurrectionRingItem;
import net.ofatech.supernaturalbloodlines.parts.artifacts.accessories.AccessoriesRingRenderer;
import net.ofatech.supernaturalbloodlines.parts.artifacts.client.FirstPersonRings;
import net.ofatech.supernaturalbloodlines.parts.artifacts.client.ItemShots;
import net.ofatech.supernaturalbloodlines.parts.artifacts.client.RingRenderers;
import net.ofatech.supernaturalbloodlines.parts.artifacts.curios.CuriosRingSource;

/** Client only: load it only when {@code FMLEnvironment.dist} is CLIENT. */
final class ArtifactsClient {
    private ArtifactsClient() {
    }

    private static void registerMetals() {
        var tint = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "tint");
        var metal = BuiltInRegistries.DATA_COMPONENT_TYPE.get(tint.withPath("metal"));
        if (metal == null) return;
        for (var item : BuiltInRegistries.ITEM) {
            if (item instanceof BoundRingItem || item instanceof ResurrectionRingItem) {
                ItemProperties.register(item, tint, (stack, level, entity, seed) ->
                        stack.get(metal) instanceof Enum<?> value ? (value.ordinal() + 1) / 5f : 0f);
            }
        }
    }

    /** Vanilla gives the {@code angle} property to its own compasses only; ours reads the same tracker the server fills. */
    static void onClientSetup(FMLClientSetupEvent event) {
        ItemShots.registerIfRequested(); // development only: a no-op unless the JVM property is set
        event.enqueueWork(ArtifactsClient::registerMetals);
        // SlotViews: with the Accessories Compatibility Layer the Curios renderer is mirrored into Accessories and Curios' own layer is cancelled, so the Curios
        // path alone draws each ring once; without the layer a ring in an Accessories slot has its own renderer (one first-person listener draws one ring per hand)
        SlotViews views = SlotViews.current();
        if (views.curiosRing() && ModList.get().isLoaded("curios")) {
            event.enqueueWork(RingRenderers::register);
            event.enqueueWork(() -> FirstPersonRings.register(new CuriosRingSource()));
            if (ModList.get().isLoaded("modopedia")) {
                event.enqueueWork(net.ofatech.supernaturalbloodlines.parts.artifacts.client.BookRenderer::register);
            }
        }
        if (views.accessoriesRing() && ModList.get().isLoaded("accessories")) {
            event.enqueueWork(AccessoriesRingRenderer::register);
        }
        event.enqueueWork(() -> ItemProperties.register(ArtifactItems.VAMPIRE_COMPASS.get(), ResourceLocation.withDefaultNamespace("angle"),
                new CompassItemPropertyFunction((level, stack, entity) -> {
                    LodestoneTracker tracker = stack.get(DataComponents.LODESTONE_TRACKER);
                    // no tracker, or an empty one, is no target: the needle spins
                    return tracker == null ? null : tracker.target().orElse(null);
                })));
    }
}
