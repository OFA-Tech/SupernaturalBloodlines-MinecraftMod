package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub;

import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.ofatech.supernaturalbloodlines.core.appearance.LookChoices;
import net.ofatech.supernaturalbloodlines.core.appearance.ShowData;
import net.ofatech.supernaturalbloodlines.core.appearance.ShowLooks;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.core.raceform.FormView;
import net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved;
import net.ofatech.supernaturalbloodlines.shared.appearance.PreviewOverride;
import net.ofatech.supernaturalbloodlines.shared.raceform.FormClientView;
import net.ofatech.supernaturalbloodlines.shared.raceform.FormStatePayload;
import net.ofatech.supernaturalbloodlines.shared.raceform.RaceFormSaved;

/**
 * Development only: the Mysticism wolf lines for {@link DevScene}. {@code scene:grimoire:wolf_fang_red-close-side} draws the dev player as the race that starts on that
 * body (its true form); {@code scene:grimoire:real_wolf_fang_red} (DevScene's real_ scenes) makes the dev player that race for the gallery shots that follow ({@code appearance_real_body_true}).
 * Ranga's two bodies are not here (they are DevScene's {@code ranga}).
 */
final class WolfScenes {
    /** The field of view of the wolf scenes: the wolf fills about half the frame (vanilla's slider stops at 30). */
    static final int FOV = 52;

    /** The {@code -close} flag: the face fills the frame. */
    static final int CLOSE_FOV = 30;

    private WolfScenes() {
    }

    /** The race whose new-player default is this body, if the name is one of the line bodies. */
    static Optional<String> raceOf(String body) {
        // only the wolf line bodies: another race's body default (a pixie's) is its own scene's
        if (!body.startsWith("wolf_") || body.equals("wolf_tempest") || body.equals("wolf_star")) {
            return Optional.empty();
        }
        return ShowData.get().races().entrySet().stream()
                .filter(e -> e.getValue().of(Form.TRUE).set().contains(body)).map(java.util.Map.Entry::getKey).findFirst();
    }

    static boolean is(String name) {
        return raceOf(name).isPresent();
    }

    static void show(String name) {
        var p = Minecraft.getInstance().player;
        if (p == null) {
            return;
        }
        String race = raceOf(name).orElseThrow();
        p.setData(AppearanceSaved.LOOKS, ShowLooks.reset(LookChoices.EMPTY, race, Form.TRUE));
        p.setData(RaceFormSaved.VIEW, new FormView("wolf", Form.TRUE, Optional.empty()));
        FormClientView.set(new FormStatePayload(true, "wolf", Form.TRUE, true, "none", "", 0, ""));
        PreviewOverride.clearVampireHover(p.getUUID());
        PreviewOverride.set(p.getUUID(), new PreviewOverride.Spec(Optional.of("wolf"), Optional.of(race), Optional.of(Form.TRUE)));
    }

}
