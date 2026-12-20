package net.ofatech.supernaturalbloodlines;

import java.util.Set;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.core.Part;
import net.ofatech.supernaturalbloodlines.core.PartLoader;
import net.ofatech.supernaturalbloodlines.parts.artifacts.werewolves.WolfsbaneStrains;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesRegistries;
import net.ofatech.supernaturalbloodlines.parts.speciestensura.apex.ApexRaces;
import net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.VampirismSupernatural;
import net.ofatech.supernaturalbloodlines.shared.enchanted.DormantCurse;
import net.ofatech.supernaturalbloodlines.shared.spirit.SpiritSaved;

/**
 * What the mod registers from the parts whatever parts are on, around {@link PartLoader#initAll}: the saved data of a part stays as it was while the part
 * is off (Minecraft drops an unknown attachment or component id on load, ManasCore throws on an unknown saved race, Enchanted drops an unknown curse
 * id), and the supernatural hooks every part asks. The order is the code below: with every part on, the registries come out in the same order as a
 * run in which the parts registered all of it themselves. It names parts, so it sits next to {@link SupernaturalBloodlines}, not in core.
 */
public final class AlwaysRegistered {
    private AlwaysRegistered() {}

    public static void register(IEventBus modBus, Set<Part> parts, Runnable initParts) {
        ModList mods = ModList.get();
        if (mods.isLoaded("vampirism")) {
            // vampires and werewolves are prey and supernatural whichever parts are on (species, artifacts and bosses all ask)
            VampirismSupernatural.register();
        }
        // before the parts: the species part's own registers come after these
        SpeciesRegistries.registerSaved(modBus);
        net.ofatech.supernaturalbloodlines.parts.species.phoenix.PhoenixRegistries.registerSaved(modBus);
        SpiritSaved.register(modBus);
        net.ofatech.supernaturalbloodlines.shared.raceform.RaceFormSaved.register(modBus);
        net.ofatech.supernaturalbloodlines.shared.mimicry.MimicSaved.register(modBus);
        net.ofatech.supernaturalbloodlines.shared.copied.CopiedSaved.register(modBus);
        net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved.register(modBus);
        net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceNet.register(modBus);
        initParts.run();
        // after the parts: the wolfsbane coating's ids come after the artifacts part's
        WolfsbaneStrains.registerSaved(modBus);
        net.ofatech.supernaturalbloodlines.shared.factionguide.FactionGuideSaved.register(modBus);
        net.ofatech.supernaturalbloodlines.shared.factionguide.BestiarySaved.register(modBus);
        if (mods.isLoaded("tensura") && !parts.contains(Part.SPECIES_TENSURA)) {
            ApexRaces.register();
            SupernaturalBloodlines.LOGGER.info("Apex races registered without species_tensura (a saved player may still hold one)");
        }
        if (mods.isLoaded("enchanted") && !parts.contains(Part.ENCHANTED_TENSURA)) {
            DormantCurse.register(DormantCurse.IDS);
        }
        if (mods.isLoaded("enchanted") && !parts.contains(Part.ENCHANTED_CURSES)) {
            DormantCurse.register(DormantCurse.PLAGUE_IDS);
        }
    }
}
