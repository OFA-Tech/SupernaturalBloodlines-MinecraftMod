package net.ofatech.supernaturalbloodlines.parts.artifacts.rite;

import net.favouriteless.enchanted.api.circle_magic.RiteFactoryRegistry;
import net.ofatech.supernaturalbloodlines.parts.artifacts.ward.WardRiteFactory;

/** The artifacts part's Enchanted rites. Called only when Enchanted is loaded: the part itself needs only Vampirism. */
public final class ArtifactRites {
    private ArtifactRites() {
    }

    public static void register() {
        // before the datapacks load, so the rite JSONs can name these factories
        RiteFactoryRegistry.get().register(BindItemRiteFactory.ID, BindItemRiteFactory.CODEC);
        RiteFactoryRegistry.get().register(CovenForgeRiteFactory.ID, CovenForgeRiteFactory.CODEC);
        RiteFactoryRegistry.get().register(RequiresDesiccatedRiteFactory.ID, RequiresDesiccatedRiteFactory.CODEC);
        RiteFactoryRegistry.get().register(WardRiteFactory.ID, WardRiteFactory.CODEC);
        RiteFactoryRegistry.get().register(LocatorRiteFactory.ID, LocatorRiteFactory.CODEC);
        LocatorNotices.register();
    }
}
