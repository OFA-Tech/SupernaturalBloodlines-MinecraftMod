package net.ofatech.supernaturalbloodlines.parts.hud.net;

import net.ofatech.supernaturalbloodlines.core.hud.MoonCountdown;

/** The client's moon warning, as the server last sent it, counted down at the client's game time. Holds no client class, so a server may load it. */
public final class ClientMoonWarning {
    public static final MoonCountdown COUNTDOWN = new MoonCountdown();

    private ClientMoonWarning() {
    }

    static void accept(MoonWarningPayload payload, long gameTime) {
        COUNTDOWN.accept(payload.ticks(), payload.state(), gameTime);
    }
}
