package net.ofatech.supernaturalbloodlines;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.MapCodec;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.ofatech.supernaturalbloodlines.core.Config;
import net.ofatech.supernaturalbloodlines.core.EarlySwitches;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.core.Part;
import net.ofatech.supernaturalbloodlines.core.PartEnabledCondition;
import net.ofatech.supernaturalbloodlines.core.PartLoader;
import net.ofatech.supernaturalbloodlines.core.StalePartModifiers;
import net.ofatech.supernaturalbloodlines.core.attachment.ModAttachments;
import net.ofatech.supernaturalbloodlines.core.network.ModNetwork;
import net.ofatech.supernaturalbloodlines.parts.hud.bite.MobBloodInitializer;

import org.slf4j.Logger;

@Mod(SupernaturalBloodlines.MODID)
public final class SupernaturalBloodlines {
    public static final String MODID = "supernaturalbloodlines";
    public static final Logger LOGGER = LogUtils.getLogger();
    private static final DeferredRegister<MapCodec<? extends ICondition>> CONDITIONS =
            DeferredRegister.create(NeoForgeRegistries.Keys.CONDITION_CODECS, MODID);

    public SupernaturalBloodlines(IEventBus modBus, ModContainer container) {
        LOGGER.info("Supernatural Bloodlines loading");
        container.registerConfig(ModConfig.Type.COMMON, Config.COMMON);
        net.ofatech.supernaturalbloodlines.shared.admin.AdminSpecs.register(Config.FILE, Config.COMMON);

        // always registered (not in a part): data of a disabled part must still decode its conditions
        CONDITIONS.register(modBus);
        CONDITIONS.register("part_enabled", () -> PartEnabledCondition.CODEC);
        ModAttachments.register(modBus);
        net.ofatech.supernaturalbloodlines.core.tint.CoreTint.register(modBus);
        net.ofatech.supernaturalbloodlines.core.SbTabs.register(modBus);
        ModNetwork.register(modBus);
        ModList mods = ModList.get();
        if (mods.isLoaded("vampirism") && mods.isLoaded("tensura")) {
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(MobBloodInitializer::onEntityJoin);
        }
        // the restart command (R590): not a part, it has no switch; each mod's side is installed inside only with that mod
        if (mods.isLoaded("vampirism") || mods.isLoaded("tensura") || mods.isLoaded("werewolves")) {
            net.ofatech.supernaturalbloodlines.restart.RestartModule.init(modBus);
        }
        if (mods.isLoaded("bookofdragons")) {
            net.ofatech.supernaturalbloodlines.compat.bookofdragons.DragonBlood.register(modBus);
        }
        if (mods.isLoaded("create_vampirism")) {
            net.ofatech.supernaturalbloodlines.compat.bloodaddons.CreateOrganFoods.register(modBus);
        }
        StalePartModifiers.register();
        net.ofatech.supernaturalbloodlines.core.rite.RiteUnlockFallback.register();
        net.ofatech.supernaturalbloodlines.core.death.FinalDeath.register();
        // a data map file for a map type that does not exist logs a WARN before any condition is read, so Vampirism's blood values ride in a pack that exists only with Vampirism
        if (mods.isLoaded("vampirism")) {
            modBus.addListener((net.neoforged.neoforge.event.AddPackFindersEvent e) -> e.addPackFinders(
                    ResourceLocation.fromNamespaceAndPath(MODID, "resourcepacks/vampirism_blood"), PackType.SERVER_DATA,
                    Component.translatable("pack.supernaturalbloodlines.vampirism_blood.title"), PackSource.BUILT_IN, true, Pack.Position.BOTTOM));
        }
        // Config.COMMON is not loaded yet at construction, so read the file directly (see EarlySwitches)
        net.ofatech.supernaturalbloodlines.core.LinkedMods.warnUntested(id -> mods.getModContainerById(id).map(c -> c.getModInfo().getVersion().toString()).orElse(null), LOGGER);
        net.ofatech.supernaturalbloodlines.core.LinkedMods.warnCrashPair(mods::isLoaded, id -> mods.getModContainerById(id).map(c -> c.getModInfo().getVersion().toString()).orElse(null), LOGGER);
        Set<Part> switches = EarlySwitches.enabled();
        Set<Part> parts = PartLoader.enabledParts(mods::isLoaded, switches::contains);
        for (Part p : Part.values()) {
            LOGGER.info("Part {}: {}", p, PartLoader.status(p, mods::isLoaded, switches::contains));
            String missing = PartLoader.missingMods(p, mods::isLoaded);
            if (switches.contains(p) && !missing.isEmpty()) {
                // the part's switch is on, so this is not a choice: its registry entries are gone, and Minecraft deletes them from a world it saves
                LOGGER.warn("Part {} is off because a mod it needs is missing ({}): any items, blocks and entities of this part are removed from a world on its next save;"
                        + " restore the mod or back up the world first", p, missing);
            }
        }
        EnabledParts.set(parts);
        AlwaysRegistered.register(modBus, parts, () -> PartLoader.initAll(parts, modBus, container));
        if (FMLEnvironment.dist == Dist.CLIENT) {
            // The atlas loads even when the artifacts part is disabled.
            modBus.addListener(net.ofatech.supernaturalbloodlines.parts.artifacts.client.ItemRampsSource::register);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.ofatech.supernaturalbloodlines.shared.client.TintProperties::register);
            net.ofatech.supernaturalbloodlines.shared.hub.kit.client.KitClient.register(modBus);
            net.ofatech.supernaturalbloodlines.shared.hub.kit.client.ConfigScreenClient.register(container);
        }
    }
}
