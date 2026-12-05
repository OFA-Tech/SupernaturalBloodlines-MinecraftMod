package net.ofatech.supernaturalbloodlines.shared.mimicry;

import java.util.function.Consumer;

/**
 * The client's copy of what the server last said about the player's own Mimicry, the way to ask for a form and the way to show the panel. The hub reads
 * this and never names the mimicry part: with the part off (or no Tensura) nothing is ever set and the sender does nothing. Vanilla types only.
 */
public final class MimicClientView {
    private static volatile MimicStatePayload state = MimicStatePayload.NONE;
    private static volatile long receivedAtMillis;
    private static volatile Consumer<String> sender = k -> { };
    private static volatile Runnable opener = () -> { };

    private MimicClientView() {
    }

    public static MimicStatePayload get() {
        return state;
    }

    /** Takes what the server said; an open request shows the panel. */
    public static void set(MimicStatePayload payload) {
        state = payload;
        receivedAtMillis = System.currentTimeMillis();
        if (payload.open()) {
            opener.run();
        }
    }

    public static void clear() {
        state = MimicStatePayload.NONE;
    }

    /** Ticks left before another form can be taken, counted down from when the state arrived. */
    public static int cooldownLeftTicks() {
        long elapsedTicks = (System.currentTimeMillis() - receivedAtMillis) / 50;
        return (int) Math.max(0, state.cooldownLeft() - elapsedTicks);
    }

    /** The part installs the way to send a request. */
    public static void installSender(Consumer<String> s) {
        sender = s == null ? k -> { } : s;
    }

    /** The hub installs the way to open the Appearance panel. */
    public static void installOpener(Runnable r) {
        opener = r == null ? () -> { } : r;
    }

    /** Asks the server for the form (its text); an empty text asks to return to the own shape. The answer is the next state. */
    public static void request(String formText) {
        sender.accept(formText);
    }
}
