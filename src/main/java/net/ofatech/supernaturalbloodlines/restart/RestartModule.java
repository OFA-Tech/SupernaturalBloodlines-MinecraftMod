package net.ofatech.supernaturalbloodlines.restart;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.minecraft.server.level.ServerPlayer;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalAccess;

/**
 * The restart command (R590-R596): {@code edit <targets> restart}. Not a part (it has no switch: it is a command); it is started when Vampirism, Tensura or Werewolves is
 * there, and each mod's side is installed only with that mod. Plan: {@code docs/superpowers/plans/2026-12-07-restart-command.md}.
 */
public final class RestartModule {
    private static final int POLL_TICKS = 100;

    private RestartModule() {
    }

    public static void init(IEventBus modBus) {
        ModList mods = ModList.get();
        Restart.install(new SupernaturalSystem());
        if (mods.isLoaded("vampirism")) {
            Restart.install(new VampirismSystem());
            VampirismSystem.listen();
        }
        if (mods.isLoaded("tensura")) {
            Restart.install(new TensuraSystem());
            TensuraSystem.listen();
        }
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> RestartCommand.register(e.getDispatcher()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                Restart.applyQueued(p);
                Restart.mark(p);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p && p.tickCount % POLL_TICKS == 13) {
                Restart.check(p);
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> Restart.flush(e.getServer()));
        BloodlineAccess.addListener((p, change) -> Restart.mark(p));
        SupernaturalAccess.addListener((p, change) -> Restart.mark(p));
        modBus.addListener((RegisterGameTestsEvent e) -> RestartTests.register(e, mods));
        SupernaturalBloodlines.LOGGER.info("Restart command ready");
    }
}
