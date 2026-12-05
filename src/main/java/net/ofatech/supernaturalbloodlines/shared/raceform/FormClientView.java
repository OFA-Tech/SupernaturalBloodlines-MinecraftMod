package net.ofatech.supernaturalbloodlines.shared.raceform;

import java.util.function.Consumer;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;

/**
 * The client's copy of what the server last said about the player's own forms, and the way to ask for a switch. The hub reads this and
 * never names the race forms part: with the part off (or no Tensura) nothing is ever set and the sender does nothing. Vanilla types only.
 */
public final class FormClientView {
    private static volatile FormStatePayload state = FormStatePayload.NONE;
    private static volatile long receivedAtMillis;
    private static volatile Consumer<Form> sender = f -> { };

    private FormClientView() {
    }

    public static FormStatePayload get() {
        return state;
    }

    public static void set(FormStatePayload payload) {
        state = payload;
        receivedAtMillis = System.currentTimeMillis();
    }

    public static void clear() {
        state = FormStatePayload.NONE;
    }

    /** Ticks left before the next switch, counted down from when the state arrived. */
    public static int cooldownLeftTicks() {
        long elapsedTicks = (System.currentTimeMillis() - receivedAtMillis) / 50;
        return (int) Math.max(0, state.cooldownLeft() - elapsedTicks);
    }

    /** The part installs the way to send a request. */
    public static void installSender(Consumer<Form> s) {
        sender = s == null ? f -> { } : s;
    }

    /** Asks the server for the form; the answer is the next state. Nothing happens when no part is listening. */
    public static void requestSwitch(Form form) {
        sender.accept(form);
    }
}
