package net.ofatech.supernaturalbloodlines.core;

import java.util.Set;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/**
 * What core registers from the parts whatever parts are on, around {@link PartLoader#initAll}: the saved data of a part stays as it was while the part
 * is off (Minecraft drops an unknown attachment or component id on load, ManasCore throws on an unknown saved race, Enchanted drops an unknown curse
 * id), and the supernatural hooks every part asks. The order is the code below: with every part on, the registries come out in the same order as a
 * run in which the parts registered all of it themselves.
 */
public final class AlwaysRegistered {
    private AlwaysRegistered() {}

    public static void register(IEventBus modBus, Set<Part> parts, Runnable initParts) {
        ModList mods = ModList.get();
        if (mods.isLoaded("vampirism")) {
            // vampires and werewolves are prey and supernatural whichever parts are on (species, artifacts and bosses all ask)
            net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.VampirismSupernatural.register();
        }
        // before the parts: the species part's own registers come after these
        net.ofatech.supernaturalbloodlines.parts.species.SpeciesRegistries.registerSaved(modBus);
        initParts.run();
        // after the parts: the wolfsbane coating's ids come after the artifacts part's
        net.ofatech.supernaturalbloodlines.parts.artifacts.werewolves.WolfsbaneStrains.registerSaved(modBus);
        if (mods.isLoaded("tensura") && !parts.contains(Part.SPECIES_TENSURA)) {
            net.ofatech.supernaturalbloodlines.parts.speciestensura.apex.ApexRaces.register();
            SupernaturalBloodlines.LOGGER.info("Apex races registered without species_tensura (a saved player may still hold one)");
        }
        if (mods.isLoaded("enchanted") && !parts.contains(Part.ENCHANTED_TENSURA)) {
            net.ofatech.supernaturalbloodlines.shared.enchanted.DormantCurse.register(net.ofatech.supernaturalbloodlines.shared.enchanted.DormantCurse.IDS);
        }
        if (mods.isLoaded("enchanted") && !parts.contains(Part.VAMPIRISM_ENCHANTED)) {
            net.ofatech.supernaturalbloodlines.shared.enchanted.DormantCurse.register(net.ofatech.supernaturalbloodlines.shared.enchanted.DormantCurse.PLAGUE_IDS);
        }
    }
}
