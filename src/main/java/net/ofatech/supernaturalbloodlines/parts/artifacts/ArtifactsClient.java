package net.ofatech.supernaturalbloodlines.parts.artifacts;

import net.minecraft.client.renderer.item.CompassItemPropertyFunction;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.component.LodestoneTracker;
import net.neoforged.fml.ModList;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.ofatech.supernaturalbloodlines.parts.artifacts.accessories.AccessoriesRingRenderer;
import net.ofatech.supernaturalbloodlines.parts.artifacts.client.FirstPersonRings;
import net.ofatech.supernaturalbloodlines.parts.artifacts.client.ItemShots;
import net.ofatech.supernaturalbloodlines.parts.artifacts.client.RingRenderers;
import net.ofatech.supernaturalbloodlines.parts.artifacts.curios.CuriosRingSource;

/** Client only: load it only when {@code FMLEnvironment.dist} is CLIENT. */
final class ArtifactsClient {
    private ArtifactsClient() {
    }

    /** Vanilla gives the {@code angle} property to its own compasses only; ours reads the same tracker the server fills. */
    static void onClientSetup(FMLClientSetupEvent event) {
        ItemShots.registerIfRequested(); // development only: a no-op unless the JVM property is set
        // Only register one ring renderer: prefer Curios (has proper slot-index-based left/right hand),
        // fall back to Accessories only when Curios is not loaded (avoids double-rendering on both hands)
        if (ModList.get().isLoaded("curios")) {
            event.enqueueWork(RingRenderers::register);
            event.enqueueWork(() -> FirstPersonRings.register(new CuriosRingSource()));
            if (ModList.get().isLoaded("modopedia")) {
                event.enqueueWork(net.ofatech.supernaturalbloodlines.parts.artifacts.client.BookRenderer::register);
            }
        } else if (ModList.get().isLoaded("accessories")) {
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
