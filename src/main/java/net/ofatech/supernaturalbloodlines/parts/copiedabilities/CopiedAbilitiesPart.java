package net.ofatech.supernaturalbloodlines.parts.copiedabilities;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.parts.copiedabilities.gametest.AbilityLoaderGameTests;
import net.ofatech.supernaturalbloodlines.parts.copiedabilities.gametest.ActionRulesGameTests;
import net.ofatech.supernaturalbloodlines.parts.copiedabilities.gametest.ActionWheelGameTests;
import net.ofatech.supernaturalbloodlines.parts.copiedabilities.gametest.CopiedServiceGameTests;
import net.ofatech.supernaturalbloodlines.parts.copiedabilities.gametest.KindGameTests;
import net.ofatech.supernaturalbloodlines.parts.copiedabilities.gametest.SkillCopyGameTests;
import net.ofatech.supernaturalbloodlines.parts.copiedabilities.gametest.TraitGameTests;
import net.ofatech.supernaturalbloodlines.shared.admin.AdminSpecs;

/**
 * Copied abilities: a player who holds a Mimicry form gets that creature's passive traits and up to two active abilities on the Supernatural slots and
 * the wheel, paid in magicules; analysing or eating a creature may teach one resistance or common skill. Needs Tensura and the mimicry and hud parts.
 */
public final class CopiedAbilitiesPart {
    private static boolean loaded;

    private CopiedAbilitiesPart() {
    }

    /** Whether the part was initialised: it is exactly while the part is on. */
    public static boolean loaded() {
        return loaded;
    }

    public static void init(IEventBus modBus, ModContainer container) {
        loaded = true;
        container.registerConfig(ModConfig.Type.COMMON, CopiedConfig.SPEC, CopiedConfig.FILE);
        AdminSpecs.register(CopiedConfig.FILE, CopiedConfig.SPEC);
        NeoForge.EVENT_BUS.addListener((AddReloadListenerEvent e) -> e.addListener(new AbilityLoader(e.getConditionContext())));
        CopiedEvents.register();
        Traits.register();
        CopiedActions.install();
        SkillCopy.register();
        modBus.addListener((RegisterGameTestsEvent e) -> {
            e.register(AbilityLoaderGameTests.class);
            e.register(CopiedServiceGameTests.class);
            e.register(TraitGameTests.class);
            e.register(ActionRulesGameTests.class);
            e.register(KindGameTests.class);
            e.register(ActionWheelGameTests.class);
            e.register(SkillCopyGameTests.class);
        });
        SupernaturalBloodlines.LOGGER.info("CopiedAbilitiesPart enabled");
    }
}
