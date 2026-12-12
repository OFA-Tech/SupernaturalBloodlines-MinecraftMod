package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub;

import java.util.Optional;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.core.raceform.FormView;
import net.ofatech.supernaturalbloodlines.shared.raceform.RaceFormSaved;

/**
 * Development only ({@code -Dsupernaturalbloodlines.devshots=grimoire:scene:crouch_lizard,...}): world shots of the dev player in third person from the front, with no
 * GUI, wearing a stand-in form. Names: {@code stand_lizard}, {@code crouch_lizard} (a creature copy of Tensura's lizardman), {@code stand_dragon},
 * {@code crouch_dragon} (one of our own bodies), the {@code crouch_} ones holding the sneak key.
 */
final class DevScene {
    private DevScene() {
    }

    static void apply(String name) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        mc.options.pauseOnLostFocus = false; // an unfocused window opens the pause menu over the shot and stops the world
        var server = mc.getSingleplayerServer();
        if (server != null) {
            server.execute(() -> {
                var p = server.getPlayerList().getPlayers().get(0);
                for (String c : new String[] {"time set noon", "weather clear 100000"}) {
                    server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4), c);
                }
            });
        }
        mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        mc.options.hideGui = true;
        boolean crouch = name.startsWith("crouch");
        mc.options.keyShift.setDown(crouch);
        if (name.startsWith("hybrid_human") && server != null) {
            // an Original hybrid whose dev-player werewolf side is in Werewolves' human form; "_glow" has the Glowing choice on
            boolean glow = name.endsWith("_glow");
            var look = new net.ofatech.supernaturalbloodlines.core.appearance.LookPreset.Vampire(2, 2, glow);
            mc.player.setData(net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved.HYBRID_FACE, look);
            server.execute(() -> {
                var sp = server.getPlayerList().getPlayers().get(0);
                sp.setData(net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved.HYBRID_FACE, look);
                net.ofatech.supernaturalbloodlines.core.BloodlineAccess.set(sp, net.ofatech.supernaturalbloodlines.core.BloodlineAccess.get(sp).toBuilder()
                        .species(net.ofatech.supernaturalbloodlines.core.bloodline.Species.ORIGINAL_HYBRID).build());
            });
            net.ofatech.supernaturalbloodlines.SupernaturalBloodlines.LOGGER.warn("DEVSCENE werewolf form = {}", net.ofatech.supernaturalbloodlines.shared.appearance.WolfLook.current(mc.player));
        }
        String family = name.endsWith("lizard") ? "lizardman" : name.endsWith("dragon") ? "dragon" : null;
        if (family != null && server != null) {
            // the server's player holds the view and syncs it back, so a later sync cannot undo it
            server.execute(() -> {
                var sp = server.getPlayerList().getPlayers().get(0);
                sp.setData(RaceFormSaved.VIEW, new FormView(family, Form.TRUE, Optional.empty()));
            });
        }
        if (family != null) {
            net.ofatech.supernaturalbloodlines.shared.raceform.FormClientView.set(new net.ofatech.supernaturalbloodlines.shared.raceform.FormStatePayload(true, family, Form.TRUE, true, "none", "", 0, ""));
            mc.player.setData(RaceFormSaved.VIEW, new FormView(family, Form.TRUE, Optional.empty()));
        }
    }
}
